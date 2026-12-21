package com.gym.servlet.api;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.gym.servlet.api.ApiUtil.*;

/**
 * 收银结账（库存/优惠券/抹零/储值余额）与退款
 */
public class OrderApi {

    /** 收银台结账：服务端取价、扣库存、核销优惠券、支持储值余额支付，全部在一个事务内 */
    public static String checkout(Ctx ctx) throws Exception {
        if (!ctx.can("admin", "staff")) return error("当前账号无收银权限");
        int count = pi(ctx.req, "itemCount", 0);
        if (count <= 0) return error("购物车为空");
        if (count > 50) return error("单笔商品种类过多");
        final int memberId = pi(ctx.req, "memberId", 0);
        String payMethod = p(ctx.req, "payMethod");
        if (payMethod.isEmpty()) payMethod = "微信";
        final String pm = payMethod;
        if (!"微信".equals(pm) && !"支付宝".equals(pm) && !"现金".equals(pm) && !"银行卡".equals(pm) && !"储值余额".equals(pm)) {
            return error("不支持的支付方式：" + pm);
        }
        final String couponCode = p(ctx.req, "couponCode").toUpperCase();
        final BigDecimal manualDiscount = maxZero(pbd(ctx.req, "discount", BigDecimal.ZERO)).setScale(2, RoundingMode.HALF_UP);
        final String remark = p(ctx.req, "remark");

        // 明细类型：商品（按 product 取价并扣库存）/ 课程（按 course_booking 的课程名称与金额收款，不扣库存）
        final List<Object[]> reqItems = new ArrayList<Object[]>();
        for (int i = 0; i < count; i++) {
            String itype = p(ctx.req, "item" + i + "Type");
            if (itype.isEmpty()) itype = "商品";
            int iid = pi(ctx.req, "item" + i + "Id", 0);
            int qty = pi(ctx.req, "item" + i + "Qty", 0);
            if (iid <= 0 || qty <= 0) return error("商品明细不完整");
            if (qty > 999) return error("单个商品数量过大");
            if ("课程".equals(itype)) {
                if (qty != 1) return error("课程明细每次仅能结算 1 人");
            } else if (!"商品".equals(itype)) {
                return error("不支持的明细类型：" + itype);
            }
            reqItems.add(new Object[]{itype, iid, qty});
        }

        Object r = tx(c -> {
            List<Map<String, Object>> lines = new ArrayList<Map<String, Object>>();
            BigDecimal original = BigDecimal.ZERO;
            boolean hasCourse = false, hasGoods = false;
            for (Object[] it : reqItems) {
                String itype = (String) it[0];
                int iid = (int) it[1];
                int qty = (int) it[2];
                if ("课程".equals(itype)) {
                    Map<String, Object> cb = one(c, "SELECT id, course_name, amount, status, member_id, booking_date, start_time FROM course_booking WHERE id=?", iid);
                    if (cb == null) throw new BizException("课程预约记录不存在（ID " + iid + "）");
                    String cbName = str(cb.get("courseName"));
                    if ("已取消".equals(str(cb.get("status")))) throw new BizException("课程「" + cbName + "」的预约已取消，无法收款");
                    int cbMemberId = intv(cb.get("memberId"));
                    if (memberId > 0 && cbMemberId > 0 && cbMemberId != memberId) {
                        throw new BizException("课程「" + cbName + "」不属于当前会员，请更换收银台会员或移除该课程");
                    }
                    BigDecimal price = dec(cb.get("amount")).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
                    original = original.add(price);
                    Map<String, Object> line = new LinkedHashMap<String, Object>();
                    line.put("itemType", "课程");
                    line.put("itemId", iid);
                    line.put("name", cbName);
                    line.put("price", price);
                    line.put("qty", 1);
                    line.put("subtotal", price);
                    lines.add(line);
                    hasCourse = true;
                } else {
                    Map<String, Object> prod = one(c, "SELECT * FROM product WHERE id=? FOR UPDATE", iid);
                    if (prod == null) throw new BizException("商品不存在（ID " + iid + "）");
                    if (intv(prod.get("status")) != 1) throw new BizException("「" + str(prod.get("name")) + "」已下架，无法售卖");
                    int stock = intv(prod.get("stock"));
                    if (stock < qty) throw new BizException("「" + str(prod.get("name")) + "」库存不足（剩余 " + stock + " " + str(prod.get("unit")) + "）");
                    BigDecimal price = dec(prod.get("price"));
                    BigDecimal sub = price.multiply(new BigDecimal(qty));
                    original = original.add(sub);
                    Map<String, Object> line = new LinkedHashMap<String, Object>();
                    line.put("itemType", "商品");
                    line.put("itemId", intv(prod.get("id")));
                    line.put("name", str(prod.get("name")));
                    line.put("price", price);
                    line.put("qty", qty);
                    line.put("subtotal", sub);
                    line.put("stock", stock);
                    lines.add(line);
                    hasGoods = true;
                }
            }
            original = original.setScale(2, RoundingMode.HALF_UP);

            // 优惠券
            BigDecimal couponDiscount = BigDecimal.ZERO;
            String couponName = "";
            Map<String, Object> coupon = null;
            if (!couponCode.isEmpty()) {
                coupon = one(c, "SELECT * FROM coupon WHERE code=? FOR UPDATE", couponCode);
                if (coupon == null) throw new BizException("优惠券「" + couponCode + "」不存在");
                if (intv(coupon.get("status")) != 1) throw new BizException("优惠券「" + str(coupon.get("name")) + "」已停用");
                String today = today();
                String from = ds(coupon.get("validFrom"));
                String to = ds(coupon.get("validTo"));
                if (!from.isEmpty() && today.compareTo(from) < 0) throw new BizException("优惠券尚未生效（" + from + " 起）");
                if (!to.isEmpty() && today.compareTo(to) > 0) throw new BizException("优惠券已过期（" + to + " 止）");
                if (intv(coupon.get("usedQty")) >= intv(coupon.get("totalQty"))) throw new BizException("优惠券已被领完");
                BigDecimal min = dec(coupon.get("minAmount"));
                if (original.compareTo(min) < 0) throw new BizException("未达到优惠券使用门槛（满 ¥" + min.toPlainString() + " 可用）");
                BigDecimal val = dec(coupon.get("value"));
                if ("折扣".equals(str(coupon.get("type")))) {
                    BigDecimal rate = val.divide(new BigDecimal("10"), 4, RoundingMode.HALF_UP);
                    if (rate.compareTo(BigDecimal.ZERO) > 0 && rate.compareTo(BigDecimal.ONE) <= 0) {
                        couponDiscount = original.multiply(BigDecimal.ONE.subtract(rate)).setScale(2, RoundingMode.HALF_UP);
                    }
                } else {
                    couponDiscount = val.min(original).setScale(2, RoundingMode.HALF_UP);
                }
                couponName = str(coupon.get("name"));
            }

            BigDecimal maxManual = original.subtract(couponDiscount).max(BigDecimal.ZERO);
            if (manualDiscount.compareTo(maxManual) > 0) throw new BizException("手工优惠 " + manualDiscount.toPlainString() + " 元超过可优惠上限 " + maxManual.toPlainString() + " 元");
            BigDecimal totalDiscount = couponDiscount.add(manualDiscount).setScale(2, RoundingMode.HALF_UP);
            BigDecimal total = original.subtract(totalDiscount).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);

            // 储值余额支付
            if ("储值余额".equals(pm) && total.compareTo(BigDecimal.ZERO) > 0) {
                if (memberId <= 0) throw new BizException("使用储值余额支付需先关联会员");
                Map<String, Object> balCard = one(c, "SELECT * FROM member_card WHERE member_id=? AND card_type='储值卡' AND status='生效' AND balance >= ? ORDER BY balance DESC LIMIT 1 FOR UPDATE", memberId, total);
                if (balCard == null) throw new BizException("储值卡余额不足，无法支付 ¥" + total.toPlainString());
                BigDecimal after = dec(balCard.get("balance")).subtract(total);
                update(c, "UPDATE member_card SET balance=? WHERE id=?", after, intv(balCard.get("id")));
                insert(c, "INSERT INTO card_flow (card_id, member_id, flow_type, amount, times_delta, balance_after, times_after, operator, remark) VALUES (?,?, '消费', ?, 0, ?, ?, ?, ?)",
                        intv(balCard.get("id")), memberId, total.negate(), after, intv(balCard.get("remainingTimes")), ctx.operator, "商品消费 ¥" + total.toPlainString());
            }

            String memberName = "";
            if (memberId > 0) {
                Map<String, Object> m = one(c, "SELECT name FROM member WHERE id=?", memberId);
                if (m == null) throw new BizException("关联的会员不存在");
                memberName = str(m.get("name"));
            }
            String orderNo = newOrderNo();
            String orderType = hasCourse ? (hasGoods ? "综合" : "课程") : "商品零售";
            int orderId = insert(c, "INSERT INTO sale_order (order_no, order_type, member_id, member_name, total_amount, discount_amount, coupon_code, coupon_name, pay_method, status, operator, remark, create_time)"
                            + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, '已支付', ?, ?, NOW())",
                    orderNo, orderType, memberId > 0 ? memberId : null, memberName, total, totalDiscount, couponCode, couponName, pm, ctx.operator, remark);
            StringBuilder itemDesc = new StringBuilder();
            for (Map<String, Object> line : lines) {
                String ltype = str(line.get("itemType"));
                int lqty = intv(line.get("qty"));
                int lid = intv(line.get("itemId"));
                String lname = str(line.get("name"));
                BigDecimal price = dec(line.get("price"));
                BigDecimal sub = dec(line.get("subtotal"));
                insert(c, "INSERT INTO sale_order_item (order_id, item_type, item_id, item_name, price, qty, subtotal) VALUES (?, ?, ?, ?, ?, ?, ?)",
                        orderId, ltype, lid, lname, price, lqty, sub);
                if ("商品".equals(ltype)) {
                    int afterStock = intv(line.get("stock")) - lqty;
                    update(c, "UPDATE product SET stock=? WHERE id=?", afterStock, lid);
                    insert(c, "INSERT INTO stock_record (product_id, product_name, type, change_qty, stock_after, operator, remark) VALUES (?,?, '销售', ?, ?, ?, ?)",
                            lid, lname, -lqty, afterStock, ctx.operator, "订单 " + orderNo);
                }
                if (itemDesc.length() > 0) itemDesc.append("、");
                itemDesc.append(lname).append("×").append(lqty);
            }
            if (coupon != null) {
                update(c, "UPDATE coupon SET used_qty=used_qty+1 WHERE id=?", intv(coupon.get("id")));
            }
            ctx.log(c, "收银", "结账", orderNo, "¥" + total.toPlainString() + "（原价 " + original.toPlainString() + "，优惠 " + totalDiscount.toPlainString()
                    + (coupon != null ? "，券 " + couponName : "") + "）" + pm + " " + itemDesc);
            Map<String, Object> res = new LinkedHashMap<String, Object>();
            res.put("success", true);
            res.put("orderId", orderId);
            res.put("orderNo", orderNo);
            res.put("originalAmount", original);
            res.put("totalAmount", total);
            res.put("discountAmount", totalDiscount);
            res.put("couponName", couponName);
            return res;
        });
        return toJson(r);
    }

    /** 退款：仅店长；回退库存/储值余额/未使用卡，记录退款原因、操作人与时间 */
    public static String refundOrder(Ctx ctx) throws Exception {
        if (!ctx.isAdmin()) return error("仅店长可执行退款");
        int orderId = pi(ctx.req, "orderId", 0);
        String reason = p(ctx.req, "reason");
        if (reason.isEmpty()) return error("请填写退款原因");
        Object r = tx(c -> {
            Map<String, Object> order = one(c, "SELECT * FROM sale_order WHERE id=? FOR UPDATE", orderId);
            if (order == null) throw new BizException("订单不存在");
            String status = str(order.get("status"));
            if (!"已支付".equals(status)) throw new BizException("仅「已支付」订单可退款（当前状态：" + status + "）");
            BigDecimal total = dec(order.get("totalAmount"));
            int memberId = intv(order.get("memberId"));
            String payMethod = str(order.get("payMethod"));
            String orderType = str(order.get("orderType"));
            int cardId = intv(order.get("cardId"));
            String orderNo = str(order.get("orderNo"));

            if (cardId > 0) {
                // 办卡/买课/充值相关订单
                if ("充值".equals(orderType)) {
                    Map<String, Object> card = one(c, "SELECT * FROM member_card WHERE id=? FOR UPDATE", cardId);
                    if (card != null && dec(card.get("balance")).compareTo(total) < 0) {
                        throw new BizException("储值卡余额已被消费（当前余额 ¥" + dec(card.get("balance")).toPlainString() + "），不足退款 ¥" + total.toPlainString());
                    }
                    if (card != null) {
                        BigDecimal after = dec(card.get("balance")).subtract(total);
                        update(c, "UPDATE member_card SET balance=? WHERE id=?", after, cardId);
                        insert(c, "INSERT INTO card_flow (card_id, member_id, flow_type, amount, times_delta, balance_after, times_after, ref_order_id, operator, remark) VALUES (?,?, '退款', ?, 0, ?, ?, ?, ?, ?)",
                                cardId, memberId, total.negate(), after, intv(card.get("remainingTimes")), orderId, ctx.operator, "充值退款：" + reason);
                    }
                } else {
                    Map<String, Object> card = one(c, "SELECT * FROM member_card WHERE id=? FOR UPDATE", cardId);
                    if (card != null) {
                        if ("已退".equals(str(card.get("status")))) throw new BizException("该订单对应的会员卡已退，不能重复退款");
                        String type = str(card.get("cardType"));
                        int totalTimes = intv(card.get("totalTimes"));
                        int remaining = intv(card.get("remainingTimes"));
                        if (!"储值卡".equals(type) && totalTimes > 0 && remaining < totalTimes) {
                            throw new BizException("会员卡已使用（剩余 " + remaining + "/" + totalTimes + " 次），不能整单退款");
                        }
                        update(c, "UPDATE member_card SET status='已退', remaining_times=0, balance=0 WHERE id=?", cardId);
                        insert(c, "INSERT INTO card_flow (card_id, member_id, flow_type, amount, times_delta, balance_after, times_after, ref_order_id, operator, remark) VALUES (?,?, '退款', ?, 0, 0, 0, ?, ?, ?)",
                                cardId, memberId, total.negate(), orderId, ctx.operator, "订单退款：" + reason);
                        // 储值余额支付的，退回余额
                        if ("储值余额".equals(payMethod) && total.compareTo(BigDecimal.ZERO) > 0) {
                            Map<String, Object> balCard = one(c, "SELECT * FROM member_card WHERE member_id=? AND card_type='储值卡' AND status='生效' ORDER BY balance DESC LIMIT 1 FOR UPDATE", memberId);
                            if (balCard != null) {
                                BigDecimal after = dec(balCard.get("balance")).add(total);
                                update(c, "UPDATE member_card SET balance=? WHERE id=?", after, intv(balCard.get("id")));
                                insert(c, "INSERT INTO card_flow (card_id, member_id, flow_type, amount, times_delta, balance_after, times_after, ref_order_id, operator, remark) VALUES (?,?, '退款回余额', ?, 0, ?, ?, ?, ?, ?)",
                                        intv(balCard.get("id")), memberId, total, after, intv(balCard.get("remainingTimes")), orderId, ctx.operator, "订单 " + orderNo + " 退回储值余额");
                            }
                        }
                    }
                }
            } else {
                // 商品零售 / 其他
                List<Map<String, Object>> items = list(c, "SELECT * FROM sale_order_item WHERE order_id=?", orderId);
                for (Map<String, Object> item : items) {
                    if (!"商品".equals(str(item.get("itemType"))) || item.get("itemId") == null) continue;
                    int pid = intv(item.get("itemId"));
                    int qty = intv(item.get("qty"));
                    Map<String, Object> prod = one(c, "SELECT * FROM product WHERE id=? FOR UPDATE", pid);
                    if (prod == null) continue;
                    int afterStock = intv(prod.get("stock")) + qty;
                    update(c, "UPDATE product SET stock=? WHERE id=?", afterStock, pid);
                    insert(c, "INSERT INTO stock_record (product_id, product_name, type, change_qty, stock_after, operator, remark) VALUES (?,?, '退款回库', ?, ?, ?, ?)",
                            pid, str(prod.get("name")), qty, afterStock, ctx.operator, "退款订单 " + orderNo);
                }
                if ("储值余额".equals(payMethod) && total.compareTo(BigDecimal.ZERO) > 0 && memberId > 0) {
                    Map<String, Object> balCard = one(c, "SELECT * FROM member_card WHERE member_id=? AND card_type='储值卡' AND status='生效' ORDER BY balance DESC LIMIT 1 FOR UPDATE", memberId);
                    if (balCard != null) {
                        BigDecimal after = dec(balCard.get("balance")).add(total);
                        update(c, "UPDATE member_card SET balance=? WHERE id=?", after, intv(balCard.get("id")));
                        insert(c, "INSERT INTO card_flow (card_id, member_id, flow_type, amount, times_delta, balance_after, times_after, ref_order_id, operator, remark) VALUES (?,?, '退款回余额', ?, 0, ?, ?, ?, ?, ?)",
                                intv(balCard.get("id")), memberId, total, after, intv(balCard.get("remainingTimes")), orderId, ctx.operator, "订单 " + orderNo + " 退回储值余额");
                    }
                }
                String couponCode = str(order.get("couponCode"));
                if (!couponCode.isEmpty()) {
                    update(c, "UPDATE coupon SET used_qty=GREATEST(used_qty-1,0) WHERE code=?", couponCode);
                }
            }

            update(c, "UPDATE sale_order SET status='已退款', refund_amount=?, refund_reason=?, refund_operator=?, refund_time=NOW() WHERE id=?",
                    total, reason, ctx.operator, orderId);
            if (memberId > 0) MemberApi.syncSummary(c, memberId);
            ctx.log(c, "订单", "退款", orderNo, str(order.get("orderType")) + " ¥" + total.toPlainString() + " " + str(order.get("memberName")) + " 原因：" + reason);
            Map<String, Object> res = new LinkedHashMap<String, Object>();
            res.put("success", true);
            res.put("orderNo", orderNo);
            res.put("refundAmount", total);
            return res;
        });
        return toJson(r);
    }

    private static BigDecimal maxZero(BigDecimal v) {
        if (v == null) return BigDecimal.ZERO;
        return v.compareTo(BigDecimal.ZERO) < 0 ? BigDecimal.ZERO : v;
    }
}
