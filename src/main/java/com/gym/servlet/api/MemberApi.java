package com.gym.servlet.api;

import java.math.BigDecimal;
import java.sql.Connection;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.gym.servlet.api.ApiUtil.*;

/**
 * 会员 / 多卡 / 余额 / 入场 / 体测 / 跟进 接口
 */
public class MemberApi {

    // ==================== 会员列表（筛选 / 排序） ====================
    public static String listMembers(Ctx ctx) throws Exception {
        String keyword = p(ctx.req, "keyword");
        String filter = p(ctx.req, "filter");
        String cardType = p(ctx.req, "cardType");
        String coach = p(ctx.req, "coachName");
        String consultant = p(ctx.req, "consultantName");
        String sort = p(ctx.req, "sort");
        int limit = pi(ctx.req, "limit", 1000);
        if (limit <= 0 || limit > 2000) limit = 1000;

        StringBuilder sql = new StringBuilder();
        sql.append("SELECT m.id, m.member_no, m.name, m.phone, m.gender, m.birthday, m.source, m.card_type, m.expire_date,")
           .append(" m.remaining_times, m.coach_name, m.consultant_name, m.remark, m.create_time,")
           .append(" (SELECT COUNT(*) FROM member_card c WHERE c.member_id=m.id AND c.status='生效' AND (c.expire_date IS NULL OR c.expire_date >= CURDATE())) AS active_cards,")
           .append(" (SELECT COUNT(*) FROM member_card c WHERE c.member_id=m.id AND c.status='冻结') AS frozen_cards,")
           .append(" (SELECT GROUP_CONCAT(DISTINCT c.card_type ORDER BY c.id SEPARATOR ' / ') FROM member_card c WHERE c.member_id=m.id AND c.status IN ('生效','冻结','已过期')) AS card_summary,")
           .append(" (SELECT COALESCE(SUM(c.balance),0) FROM member_card c WHERE c.member_id=m.id AND c.status='生效') AS total_balance,")
           .append(" (SELECT MIN(c.expire_date) FROM member_card c WHERE c.member_id=m.id AND c.status='生效' AND c.expire_date >= CURDATE()) AS nearest_expire,")
           .append(" (SELECT MAX(ci.check_in_time) FROM check_in_record ci WHERE ci.member_id=m.id) AS last_visit,")
           .append(" (SELECT COUNT(*) FROM member_card c WHERE c.member_id=m.id AND c.status IN ('生效','已过期') AND c.expire_date IS NOT NULL AND c.expire_date < CURDATE()) AS expired_cards")
           .append(" FROM member m WHERE 1=1");
        List<Object> args = new ArrayList<Object>();
        if (!keyword.isEmpty()) {
            sql.append(" AND (m.name LIKE ? OR m.phone LIKE ? OR m.member_no LIKE ?)");
            String like = "%" + keyword + "%";
            args.add(like); args.add(like); args.add(like);
        }
        if (!cardType.isEmpty()) {
            sql.append(" AND EXISTS (SELECT 1 FROM member_card c WHERE c.member_id=m.id AND c.card_type=? AND c.status IN ('生效','冻结'))");
            args.add(cardType);
        }
        if (!coach.isEmpty()) { sql.append(" AND m.coach_name=?"); args.add(coach); }
        if (!consultant.isEmpty()) { sql.append(" AND m.consultant_name=?"); args.add(consultant); }
        if ("expiring".equals(filter)) {
            sql.append(" AND EXISTS (SELECT 1 FROM member_card c WHERE c.member_id=m.id AND c.status='生效' AND c.expire_date BETWEEN CURDATE() AND DATE_ADD(CURDATE(), INTERVAL 30 DAY))");
        } else if ("expired".equals(filter)) {
            sql.append(" AND EXISTS (SELECT 1 FROM member_card c WHERE c.member_id=m.id AND c.status IN ('生效','已过期') AND c.expire_date IS NOT NULL AND c.expire_date < CURDATE())");
        } else if ("active".equals(filter)) {
            sql.append(" AND EXISTS (SELECT 1 FROM member_card c WHERE c.member_id=m.id AND c.status='生效' AND (c.expire_date IS NULL OR c.expire_date >= CURDATE()))");
        } else if ("low_times".equals(filter)) {
            sql.append(" AND EXISTS (SELECT 1 FROM member_card c WHERE c.member_id=m.id AND c.status='生效' AND c.card_type IN ('次卡','私教课包') AND c.remaining_times <= 2 AND (c.expire_date IS NULL OR c.expire_date >= CURDATE()))");
        } else if ("low_balance".equals(filter)) {
            sql.append(" AND EXISTS (SELECT 1 FROM member_card c WHERE c.member_id=m.id AND c.status='生效' AND c.card_type='储值卡' AND c.balance < 100)");
        } else if ("inactive".equals(filter)) {
            sql.append(" AND m.create_time < DATE_SUB(NOW(), INTERVAL 30 DAY)")
               .append(" AND NOT EXISTS (SELECT 1 FROM check_in_record ci WHERE ci.member_id=m.id AND ci.check_in_time >= DATE_SUB(NOW(), INTERVAL 30 DAY))");
        } else if ("birthday".equals(filter)) {
            sql.append(" AND m.birthday IS NOT NULL AND MONTH(m.birthday)=MONTH(CURDATE())");
        } else if ("no_card".equals(filter)) {
            sql.append(" AND NOT EXISTS (SELECT 1 FROM member_card c WHERE c.member_id=m.id AND c.status IN ('生效','冻结'))");
        }
        if ("expire".equals(sort)) {
            sql.append(" ORDER BY (nearest_expire IS NULL), nearest_expire ASC, m.id DESC");
        } else if ("created".equals(sort)) {
            sql.append(" ORDER BY m.create_time DESC, m.id DESC");
        } else if ("visit".equals(sort)) {
            sql.append(" ORDER BY (last_visit IS NULL), last_visit DESC, m.id DESC");
        } else if ("times".equals(sort)) {
            sql.append(" ORDER BY m.remaining_times ASC, m.id DESC");
        } else if ("name".equals(sort)) {
            sql.append(" ORDER BY m.name ASC, m.id ASC");
        } else {
            sql.append(" ORDER BY m.id DESC");
        }
        sql.append(" LIMIT ?");
        args.add(limit);

        try (Connection c = com.gym.util.DBUtil.getConnection()) {
            List<Map<String, Object>> rows = list(c, sql.toString(), args.toArray());
            String today = today();
            for (Map<String, Object> m : rows) {
                String exp = ds(m.get("expireDate"));
                m.put("expireDate", exp);
                m.put("birthday", ds(m.get("birthday")));
                m.put("lastVisit", m.get("lastVisit") == null ? "" : m.get("lastVisit"));
                int active = intv(m.get("activeCards"));
                int frozen = intv(m.get("frozenCards"));
                int expiredCards = intv(m.get("expiredCards"));
                m.put("hasExpiredCard", expiredCards > 0);
                m.put("cardType", str(m.get("cardType")));
                String state;
                if (active > 0) state = "正常";
                else if (frozen > 0) state = "已冻结";
                else if (expiredCards > 0) state = "已过期";
                else state = "未办卡";
                m.put("status", state);
                m.put("nearestExpire", ds(m.get("nearestExpire")));
                m.put("totalBalance", dec(m.get("totalBalance")));
            }
            return toJson(rows);
        }
    }

    // ==================== 会员档案（360） ====================
    public static String profile(Ctx ctx) throws Exception {
        int memberId = pi(ctx.req, "memberId", 0);
        try (Connection c = com.gym.util.DBUtil.getConnection()) {
            Map<String, Object> member = one(c, "SELECT * FROM member WHERE id=?", memberId);
            if (member == null) return error("会员不存在");
            member.put("birthday", ds(member.get("birthday")));
            member.put("expireDate", str(member.get("expireDate")));
            List<Map<String, Object>> cards = decorateCards(list(c,
                    "SELECT * FROM member_card WHERE member_id=? ORDER BY FIELD(status,'生效','冻结','已过期','已退'), (expire_date IS NULL), expire_date ASC, id DESC", memberId));
            List<Map<String, Object>> orders = list(c,
                    "SELECT o.id, o.order_no, o.order_type, o.total_amount, o.discount_amount, o.pay_method, o.status, o.operator,"
                    + " o.staff_name, o.staff_position, o.card_id, o.coupon_code, o.coupon_name, o.refund_amount, o.refund_reason, o.refund_operator, o.refund_time, o.remark, o.create_time,"
                    + " (SELECT GROUP_CONCAT(CONCAT(i.item_name,'×',i.qty) SEPARATOR '、') FROM sale_order_item i WHERE i.order_id=o.id) AS item_summary"
                    + " FROM sale_order o WHERE o.member_id=? ORDER BY o.create_time DESC, o.id DESC LIMIT 80", memberId);
            List<Map<String, Object>> checkIns = list(c,
                    "SELECT id, entry_type, card_type, remaining_times, amount, pay_method, operator, check_in_time, check_out_time, remark"
                    + " FROM check_in_record WHERE member_id=? ORDER BY check_in_time DESC, id DESC LIMIT 80", memberId);
            List<Map<String, Object>> bookings = list(c,
                    "SELECT id, course_name, coach_name, room_name, booking_date, start_time, end_time, amount, status, remark"
                    + " FROM course_booking WHERE member_id=? ORDER BY booking_date DESC, start_time DESC, id DESC LIMIT 80", memberId);
            List<Map<String, Object>> measures = list(c,
                    "SELECT * FROM member_measure WHERE member_id=? ORDER BY measure_date DESC, id DESC LIMIT 50", memberId);
            for (Map<String, Object> mm : measures) mm.put("measureDate", ds(mm.get("measureDate")));
            List<Map<String, Object>> follows = list(c,
                    "SELECT * FROM crm_follow WHERE member_id=? ORDER BY create_time DESC, id DESC LIMIT 50", memberId);
            List<Map<String, Object>> cardFlows = list(c,
                    "SELECT f.*, m.card_type FROM card_flow f LEFT JOIN member_card m ON m.id=f.card_id WHERE f.member_id=? ORDER BY f.create_time DESC, f.id DESC LIMIT 50", memberId);
            Map<String, Object> res = new LinkedHashMap<String, Object>();
            res.put("success", true);
            res.put("member", member);
            res.put("cards", cards);
            res.put("orders", orders);
            res.put("checkIns", checkIns);
            res.put("bookings", bookings);
            res.put("measures", measures);
            res.put("follows", follows);
            res.put("cardFlows", cardFlows);
            return toJson(res);
        }
    }

    /** 给卡实例补充 effectiveStatus / daysLeft / usable 字段 */
    @SuppressWarnings("unchecked")
    public static List<Map<String, Object>> decorateCards(List<Map<String, Object>> cards) {
        String today = today();
        for (Map<String, Object> card : cards) {
            String st = str(card.get("status"));
            String exp = ds(card.get("expireDate"));
            card.put("expireDate", exp);
            String start = ds(card.get("startDate"));
            card.put("startDate", start);
            card.put("freezeDate", ds(card.get("freezeDate")));
            String eff = st;
            long daysLeft = Long.MAX_VALUE;
            if (!exp.isEmpty()) daysLeft = ChronoUnit.DAYS.between(LocalDate.parse(today), LocalDate.parse(exp));
            if ("生效".equals(st) && daysLeft < 0) eff = "已过期";
            card.put("effectiveStatus", eff);
            card.put("daysLeft", exp.isEmpty() || "已退".equals(st) ? null : daysLeft);
            boolean usable = "生效".equals(eff);
            String type = str(card.get("cardType"));
            if (usable && ("次卡".equals(type) || "私教课包".equals(type)) && intv(card.get("remainingTimes")) <= 0) usable = false;
            if (usable && "储值卡".equals(type) && dec(card.get("balance")).compareTo(BigDecimal.ZERO) <= 0) usable = false;
            card.put("usable", usable);
        }
        return cards;
    }

    public static List<Map<String, Object>> activeCards(Connection c, int memberId) throws Exception {
        List<Map<String, Object>> cards = list(c,
                "SELECT * FROM member_card WHERE member_id=? AND status='生效' ORDER BY (expire_date IS NULL), expire_date DESC, id DESC", memberId);
        return decorateCards(cards);
    }

    /** 把主卡信息回写到 member 冗余字段（列表/旧接口展示用） */
    public static void syncSummary(Connection c, int memberId) throws Exception {
        List<Map<String, Object>> cards = decorateCards(list(c,
                "SELECT * FROM member_card WHERE member_id=? AND status IN ('生效','冻结','已过期') ORDER BY id DESC", memberId));
        Map<String, Object> primary = null;
        for (Map<String, Object> card : cards) {
            if ("生效".equals(card.get("effectiveStatus")) && Boolean.TRUE.equals(card.get("usable"))) { primary = card; break; }
        }
        if (primary == null) {
            for (Map<String, Object> card : cards) {
                if ("生效".equals(str(card.get("status"))) && "生效".equals(card.get("effectiveStatus"))) { primary = card; break; }
            }
        }
        if (primary == null) {
            for (Map<String, Object> card : cards) {
                if ("生效".equals(str(card.get("status"))) || "冻结".equals(str(card.get("status")))) { primary = card; break; }
            }
        }
        if (primary == null && !cards.isEmpty()) primary = cards.get(0);
        if (primary == null) {
            update(c, "UPDATE member SET card_type='', expire_date='', remaining_times=0 WHERE id=?", memberId);
        } else {
            update(c, "UPDATE member SET card_type=?, expire_date=?, remaining_times=? WHERE id=?",
                    str(primary.get("cardType")), ds(primary.get("expireDate")), intv(primary.get("remainingTimes")), memberId);
        }
    }

    // ==================== 新增 / 编辑会员 ====================
    public static String saveMember(Ctx ctx) throws Exception {
        if (!ctx.can("admin", "staff", "consultant")) return error("当前账号无会员编辑权限");
        int id = pi(ctx.req, "id", 0);
        String name = p(ctx.req, "name");
        if (name.isEmpty()) return error("请填写会员姓名");
        String phone = p(ctx.req, "phone");
        String memberNo = p(ctx.req, "memberNo");
        String gender = p(ctx.req, "gender");
        String birthday = p(ctx.req, "birthday");
        if (!birthday.isEmpty() && !birthday.matches("\\d{4}-\\d{2}-\\d{2}")) return error("生日格式应为 yyyy-MM-dd");
        String source = p(ctx.req, "source");
        String coach = p(ctx.req, "coachName");
        String consultant = p(ctx.req, "consultantName");
        int packageId = pi(ctx.req, "packageId", 0);
        String payMethod = p(ctx.req, "payMethod");
        if (payMethod.isEmpty()) payMethod = "微信";
        final String fPay = payMethod;
        String remark = p(ctx.req, "remark");

        Object result = tx(c -> {
            if (id > 0) {
                Map<String, Object> old = one(c, "SELECT * FROM member WHERE id=? FOR UPDATE", id);
                if (old == null) throw new BizException("会员不存在");
                String no = memberNo.isEmpty() ? str(old.get("memberNo")) : memberNo;
                Integer dup = integer(c, "SELECT COUNT(*) FROM member WHERE member_no=? AND id<>?", no, id);
                if (dup > 0) throw new BizException("会员编号「" + no + "」已被使用");
                update(c, "UPDATE member SET member_no=?, name=?, phone=?, gender=?, birthday=?, source=?, coach_name=?, consultant_name=?, remark=? WHERE id=?",
                        no, name, phone, gender, birthday.isEmpty() ? null : birthday, source, coach, consultant,
                        remark.isEmpty() ? str(old.get("remark")) : remark, id);
                ctx.log(c, "会员", "编辑", name + "(" + id + ")", "资料修改");
                Map<String, Object> res = new LinkedHashMap<String, Object>();
                res.put("success", true);
                res.put("id", id);
                return res;
            }
            // 新增
            String no = memberNo;
            if (no.isEmpty()) {
                long next = 1;
                Object mx = scalar(c, "SELECT MAX(CAST(SUBSTRING(member_no, 2) AS UNSIGNED)) FROM member WHERE member_no REGEXP '^M[0-9]+$'");
                if (mx != null) next = Long.parseLong(String.valueOf(mx)) + 1;
                no = String.format("M%04d", next);
            } else if (integer(c, "SELECT COUNT(*) FROM member WHERE member_no=?", no) > 0) {
                throw new BizException("会员编号「" + no + "」已被使用");
            }
            final String fno = no;
            int newId = insert(c, "INSERT INTO member (member_no, name, phone, card_type, expire_date, remaining_times, coach_name, consultant_name, remark, gender, birthday, source, create_time)"
                            + " VALUES (?, ?, ?, '', '', 0, ?, ?, ?, ?, ?, ?, NOW())",
                    fno, name, phone, coach, consultant, remark, gender, birthday.isEmpty() ? null : birthday, source);
            ctx.log(c, "会员", "新增", name + "(" + newId + ")", "编号 " + fno + (packageId > 0 ? "，同时办卡" : ""));
            Map<String, Object> res = new LinkedHashMap<String, Object>();
            res.put("success", true);
            res.put("id", newId);
            res.put("memberNo", fno);
            if (packageId > 0) {
                Map<String, Object> pkg = one(c, "SELECT * FROM card_package WHERE id=?", packageId);
                if (pkg == null) throw new BizException("所选办卡套餐不存在");
                Map<String, Object> r = doRenew(c, ctx, newId, pkg, fPay, remark);
                res.put("orderNo", r.get("orderNo"));
                res.put("cardId", r.get("cardId"));
                res.put("expireDate", r.get("expireDate"));
            }
            return res;
        });
        return toJson(result);
    }

    public static String deleteMember(Ctx ctx) throws Exception {
        if (!ctx.can("admin", "staff")) return error("当前账号无删除会员权限");
        int id = pi(ctx.req, "id", 0);
        Object r = tx(c -> {
            Map<String, Object> m = one(c, "SELECT * FROM member WHERE id=? FOR UPDATE", id);
            if (m == null) throw new BizException("会员不存在");
            int cardCount = integer(c, "SELECT COUNT(*) FROM member_card WHERE member_id=?", id);
            int orderCount = integer(c, "SELECT COUNT(*) FROM sale_order WHERE member_id=?", id);
            if (orderCount > 0 || cardCount > 0) {
                throw new BizException("该会员已有卡或消费记录，不能删除（可改为停卡/退卡处理）");
            }
            update(c, "DELETE FROM member_card WHERE member_id=?", id);
            update(c, "DELETE FROM card_flow WHERE member_id=?", id);
            update(c, "DELETE FROM member_measure WHERE member_id=?", id);
            update(c, "DELETE FROM crm_follow WHERE member_id=?", id);
            update(c, "UPDATE crm_lead SET member_id=NULL WHERE member_id=?", id);
            update(c, "DELETE FROM member WHERE id=?", id);
            ctx.log(c, "会员", "删除", str(m.get("name")) + "(" + id + ")", "编号 " + str(m.get("memberNo")));
            return ok("");
        });
        return String.valueOf(r);
    }

    // ==================== 办卡 / 续费 / 买课（事务） ====================
    public static String renew(Ctx ctx) throws Exception {
        if (!ctx.can("admin", "staff", "consultant")) return error("当前账号无办卡/续费权限");
        final int memberId = pi(ctx.req, "memberId", 0);
        final int packageId = pi(ctx.req, "packageId", 0);
        String payMethod = p(ctx.req, "payMethod");
        if (payMethod.isEmpty()) payMethod = "微信";
        final String pm = payMethod;
        final String remark = p(ctx.req, "remark");
        Object r = tx(c -> {
            Map<String, Object> member = one(c, "SELECT * FROM member WHERE id=? FOR UPDATE", memberId);
            if (member == null) throw new BizException("会员不存在");
            Map<String, Object> pkg = one(c, "SELECT * FROM card_package WHERE id=?", packageId);
            if (pkg == null) throw new BizException("套餐不存在");
            return doRenew(c, ctx, memberId, pkg, pm, remark);
        });
        return toJson(r);
    }

    /**
     * 办卡/续费/买课核心（须在事务中调用）：同类型生效卡则叠加有效期与次数，否则新建卡实例；
     * 写卡流水 + 订单 + 明细，支持储值余额支付，最后同步会员主卡信息
     */
    public static Map<String, Object> doRenew(Connection c, Ctx ctx, int memberId, Map<String, Object> pkg, String payMethod, String remark) throws Exception {
        if (!"微信".equals(payMethod) && !"支付宝".equals(payMethod) && !"现金".equals(payMethod)
                && !"银行卡".equals(payMethod) && !"储值余额".equals(payMethod)) {
            throw new BizException("不支持的支付方式：" + payMethod);
        }
        Map<String, Object> member = one(c, "SELECT * FROM member WHERE id=?", memberId);
        if (member == null) throw new BizException("会员不存在");
        String cardType = str(pkg.get("cardType"));
        String pkgName = str(pkg.get("name"));
        BigDecimal price = dec(pkg.get("price"));
        int times = intv(pkg.get("times"));
        int validDays = intv(pkg.get("validDays"));
        if (validDays <= 0) validDays = 30;
        boolean course = "私教课包".equals(cardType);
        boolean stored = "储值卡".equals(cardType);
        String today = today();
        String newExpire;
        int cardId;
        boolean isNewCard = false;
        int newTotal = times;
        int newRemaining = times;
        BigDecimal newBalance = BigDecimal.ZERO;

        Map<String, Object> existing = one(c, "SELECT * FROM member_card WHERE member_id=? AND card_type=? AND status='生效' ORDER BY id DESC LIMIT 1 FOR UPDATE", memberId, cardType);

        if (stored) {
            // 储值卡套餐：视作充值到储值卡余额
            if (existing != null) {
                cardId = intv(existing.get("id"));
                newBalance = dec(existing.get("balance")).add(price);
                String exp = ds(existing.get("expireDate"));
                newExpire = exp.isEmpty() ? "" : exp;
                update(c, "UPDATE member_card SET balance=?, expire_date=?, package_name=?, package_id=? WHERE id=?",
                        newBalance, exp.isEmpty() ? null : exp, pkgName, intv(pkg.get("id")), cardId);
                newTotal = intv(existing.get("totalTimes"));
                newRemaining = intv(existing.get("remainingTimes"));
            } else {
                isNewCard = true;
                newExpire = LocalDate.now().plusDays(validDays).toString();
                cardId = insert(c, "INSERT INTO member_card (member_id, card_type, package_id, package_name, total_times, remaining_times, balance, start_date, expire_date, status, created_days) VALUES (?,?,?,?,0,0,?,?,?, '生效', ?)",
                        memberId, cardType, intv(pkg.get("id")), pkgName, price, today, newExpire, validDays);
            }
        } else if (existing != null) {
            cardId = intv(existing.get("id"));
            String oldExp = ds(existing.get("expireDate"));
            LocalDate base = LocalDate.now();
            if (!oldExp.isEmpty()) {
                LocalDate oldDate = LocalDate.parse(oldExp);
                if (oldDate.isAfter(base)) base = oldDate;
            }
            newExpire = base.plusDays(validDays).toString();
            newTotal = intv(existing.get("totalTimes")) + (times > 0 ? times : 0);
            newRemaining = intv(existing.get("remainingTimes")) + (times > 0 ? times : 0);
            newBalance = dec(existing.get("balance"));
            update(c, "UPDATE member_card SET package_id=?, package_name=?, total_times=?, remaining_times=?, expire_date=?, created_days=? WHERE id=?",
                    intv(pkg.get("id")), pkgName, newTotal, newRemaining, newExpire, validDays, cardId);
        } else {
            isNewCard = true;
            newExpire = LocalDate.now().plusDays(validDays).toString();
            cardId = insert(c, "INSERT INTO member_card (member_id, card_type, package_id, package_name, total_times, remaining_times, balance, start_date, expire_date, status, created_days) VALUES (?,?,?,?,?,?,0,?,?, '生效', ?)",
                    memberId, cardType, intv(pkg.get("id")), pkgName, times, newRemaining, today, newExpire, validDays);
        }

        // 储值余额支付：从储值卡扣款
        if ("储值余额".equals(payMethod) && price.compareTo(BigDecimal.ZERO) > 0) {
            Map<String, Object> balCard = one(c, "SELECT * FROM member_card WHERE member_id=? AND card_type='储值卡' AND status='生效' AND balance >= ? ORDER BY balance DESC LIMIT 1 FOR UPDATE", memberId, price);
            if (balCard == null) throw new BizException("储值卡余额不足，无法用余额支付 " + price.toPlainString() + " 元，请先充值或更换支付方式");
            BigDecimal after = dec(balCard.get("balance")).subtract(price);
            update(c, "UPDATE member_card SET balance=? WHERE id=?", after, intv(balCard.get("id")));
            insert(c, "INSERT INTO card_flow (card_id, member_id, flow_type, amount, times_delta, balance_after, times_after, operator, remark) VALUES (?,?,?,?,0,?,?,?,?)",
                    intv(balCard.get("id")), memberId, "消费", price.negate(), after, intv(balCard.get("remainingTimes")), ctx.operator, "购买 " + pkgName);
        }

        // 员工归属：买课归教练，办卡归会籍
        String coach = str(member.get("coachName"));
        String consultant = str(member.get("consultantName"));
        String staffName = "";
        String staffPosition = "";
        if (course) {
            if (!coach.isEmpty()) { staffName = coach; staffPosition = "教练"; }
            else if (!consultant.isEmpty()) { staffName = consultant; staffPosition = "会籍"; }
        } else {
            if (!consultant.isEmpty()) { staffName = consultant; staffPosition = "会籍"; }
            else if (!coach.isEmpty()) { staffName = coach; staffPosition = "教练"; }
        }

        String orderNo = newOrderNo();
        String orderType = course ? "买课" : "办卡";
        int orderId = insert(c, "INSERT INTO sale_order (order_no, order_type, member_id, member_name, total_amount, pay_method, status, operator, staff_name, staff_position, remark, card_id, create_time)"
                        + " VALUES (?,?,?,?,?,?, '已支付', ?,?,?,?,?, NOW())",
                orderNo, orderType, memberId, str(member.get("name")), price, payMethod, ctx.operator, staffName, staffPosition,
                remark.isEmpty() ? pkgName : pkgName + " · " + remark, cardId);
        insert(c, "INSERT INTO sale_order_item (order_id, item_type, item_id, item_name, price, qty, subtotal) VALUES (?,?,?,?,?,1,?)",
                orderId, course ? "课程" : "会员卡", intv(pkg.get("id")), pkgName, price, price);
        update(c, "UPDATE member_card SET source_order_id = COALESCE(source_order_id, ?) WHERE id=?", orderId, cardId);

        String flowType = stored ? "充值" : (course ? "买课" : (isNewCard ? "办卡" : "续费"));
        insert(c, "INSERT INTO card_flow (card_id, member_id, flow_type, amount, times_delta, balance_after, times_after, ref_order_id, operator, remark) VALUES (?,?,?,?,?,?,?,?,?,?)",
                cardId, memberId, flowType, stored ? price : price, stored ? 0 : times, stored ? newBalance : BigDecimal.ZERO,
                newRemaining, orderId, ctx.operator, pkgName + (remark.isEmpty() ? "" : " · " + remark));
        syncSummary(c, memberId);
        ctx.log(c, "会员卡", flowType, str(member.get("name")) + "(" + memberId + ")", pkgName + " ¥" + price.toPlainString() + " " + payMethod + " 卡#" + cardId + " 订单 " + orderNo);

        Map<String, Object> r = new LinkedHashMap<String, Object>();
        r.put("success", true);
        r.put("orderId", orderId);
        r.put("orderNo", orderNo);
        r.put("cardId", cardId);
        r.put("newCard", isNewCard);
        r.put("cardType", cardType);
        r.put("expireDate", stored ? newExpire : newExpire);
        r.put("remainingTimes", newRemaining);
        r.put("totalTimes", newTotal);
        r.put("balance", newBalance);
        r.put("totalAmount", price);
        r.put("payMethod", payMethod);
        return r;
    }

    // ==================== 储值卡充值 ====================
    public static String recharge(Ctx ctx) throws Exception {
        if (!ctx.can("admin", "staff")) return error("当前账号无充值权限");
        int memberId = pi(ctx.req, "memberId", 0);
        BigDecimal amount = pbd(ctx.req, "amount", BigDecimal.ZERO);
        BigDecimal bonus = pbd(ctx.req, "bonus", BigDecimal.ZERO);
        String payMethod = p(ctx.req, "payMethod");
        if (payMethod.isEmpty()) payMethod = "微信";
        if ("储值余额".equals(payMethod)) return error("充值不能使用储值余额支付");
        final String pm = payMethod;
        if (amount.compareTo(BigDecimal.ZERO) <= 0) return error("充值金额必须大于 0");
        if (bonus.compareTo(BigDecimal.ZERO) < 0) return error("赠送金额不能为负");
        BigDecimal totalAdd = amount.add(bonus);
        Object r = tx(c -> {
            Map<String, Object> member = one(c, "SELECT * FROM member WHERE id=? FOR UPDATE", memberId);
            if (member == null) throw new BizException("会员不存在");
            Map<String, Object> card = one(c, "SELECT * FROM member_card WHERE member_id=? AND card_type='储值卡' AND status='生效' ORDER BY id DESC LIMIT 1 FOR UPDATE", memberId);
            int cardId;
            BigDecimal after;
            if (card == null) {
                cardId = insert(c, "INSERT INTO member_card (member_id, card_type, package_name, total_times, remaining_times, balance, start_date, expire_date, status, created_days) VALUES (?, '储值卡', '储值卡', 0, 0, 0, ?, NULL, '生效', 0)",
                        memberId, today());
                after = totalAdd;
                update(c, "UPDATE member_card SET balance=? WHERE id=?", after, cardId);
            } else {
                cardId = intv(card.get("id"));
                after = dec(card.get("balance")).add(totalAdd);
                update(c, "UPDATE member_card SET balance=? WHERE id=?", after, cardId);
            }
            String orderNo = newOrderNo();
            String remark = "储值卡充值 " + amount.toPlainString() + (bonus.compareTo(BigDecimal.ZERO) > 0 ? "（赠 " + bonus.toPlainString() + "）" : "");
            int orderId = insert(c, "INSERT INTO sale_order (order_no, order_type, member_id, member_name, total_amount, pay_method, status, operator, remark, card_id, create_time) VALUES (?, '充值', ?, ?, ?, ?, '已支付', ?, ?, ?, NOW())",
                    orderNo, memberId, str(member.get("name")), amount, pm, ctx.operator, remark, cardId);
            insert(c, "INSERT INTO sale_order_item (order_id, item_type, item_id, item_name, price, qty, subtotal) VALUES (?, '储值卡', ?, '储值卡充值', ?, 1, ?)",
                    orderId, cardId, amount, amount);
            insert(c, "INSERT INTO card_flow (card_id, member_id, flow_type, amount, times_delta, balance_after, times_after, ref_order_id, operator, remark) VALUES (?,?, '充值', ?, 0, ?, 0, ?, ?, ?)",
                    cardId, memberId, amount, after, orderId, ctx.operator, remark);
            if (bonus.compareTo(BigDecimal.ZERO) > 0) {
                insert(c, "INSERT INTO card_flow (card_id, member_id, flow_type, amount, times_delta, balance_after, times_after, ref_order_id, operator, remark) VALUES (?,?, '赠送', ?, 0, ?, 0, ?, ?, ?)",
                        cardId, memberId, bonus, after, orderId, ctx.operator, "充值赠送");
            }
            update(c, "UPDATE member_card SET source_order_id = COALESCE(source_order_id, ?) WHERE id=?", orderId, cardId);
            syncSummary(c, memberId);
            ctx.log(c, "会员卡", "充值", str(member.get("name")) + "(" + memberId + ")", "充 " + amount.toPlainString() + " 赠 " + bonus.toPlainString() + " " + pm + " 订单 " + orderNo);
            Map<String, Object> res = new LinkedHashMap<String, Object>();
            res.put("success", true);
            res.put("cardId", cardId);
            res.put("orderNo", orderNo);
            res.put("balance", after);
            return res;
        });
        return toJson(r);
    }

    // ==================== 停卡 / 恢复（冻结顺延） ====================
    public static String freezeCard(Ctx ctx) throws Exception {
        if (!ctx.can("admin", "staff")) return error("当前账号无停卡/恢复权限");
        int cardId = pi(ctx.req, "cardId", 0);
        String action = p(ctx.req, "action");
        String remark = p(ctx.req, "remark");
        Object r = tx(c -> {
            Map<String, Object> card = one(c, "SELECT * FROM member_card WHERE id=? FOR UPDATE", cardId);
            if (card == null) throw new BizException("会员卡不存在");
            int memberId = intv(card.get("memberId"));
            String type = str(card.get("cardType"));
            if ("储值卡".equals(type) && "freeze".equals(action)) throw new BizException("储值卡不支持停卡");
            String st = str(card.get("status"));
            Map<String, Object> res = new LinkedHashMap<String, Object>();
            if ("freeze".equals(action)) {
                if ("已退".equals(st)) throw new BizException("已退卡不能冻结");
                if ("冻结".equals(st)) throw new BizException("该卡已在冻结中");
                update(c, "UPDATE member_card SET status='冻结', freeze_date=CURDATE() WHERE id=?", cardId);
                insert(c, "INSERT INTO card_flow (card_id, member_id, flow_type, amount, times_delta, balance_after, times_after, operator, remark) VALUES (?,?, '冻结', 0, 0, ?, ?, ?, ?)",
                        cardId, memberId, dec(card.get("balance")), intv(card.get("remainingTimes")), ctx.operator, remark.isEmpty() ? "停卡冻结" : remark);
                ctx.log(c, "会员卡", "停卡", "卡#" + cardId, "会员#" + memberId + " " + str(card.get("packageName")));
                res.put("success", true);
                res.put("status", "冻结");
                syncSummary(c, memberId);
                return res;
            } else if ("resume".equals(action)) {
                if (!"冻结".equals(st)) throw new BizException("该卡当前不是冻结状态");
                String fz = ds(card.get("freezeDate"));
                long days = 0;
                if (!fz.isEmpty()) days = Math.max(0, ChronoUnit.DAYS.between(LocalDate.parse(fz), LocalDate.now()));
                String exp = ds(card.get("expireDate"));
                String newExp = exp;
                if (!exp.isEmpty()) newExp = LocalDate.parse(exp).plusDays(days).toString();
                update(c, "UPDATE member_card SET status='生效', freeze_date=NULL, expire_date=? WHERE id=?", newExp.isEmpty() ? null : newExp, cardId);
                insert(c, "INSERT INTO card_flow (card_id, member_id, flow_type, amount, times_delta, balance_after, times_after, operator, remark) VALUES (?,?, '恢复', 0, 0, ?, ?, ?, ?)",
                        cardId, memberId, dec(card.get("balance")), intv(card.get("remainingTimes")), ctx.operator, "恢复并顺延 " + days + " 天");
                ctx.log(c, "会员卡", "恢复", "卡#" + cardId, "会员#" + memberId + "，顺延 " + days + " 天，到期 " + newExp);
                res.put("success", true);
                res.put("status", "生效");
                res.put("extendedDays", days);
                res.put("expireDate", newExp);
                syncSummary(c, memberId);
                return res;
            }
            throw new BizException("未知操作");
        });
        return toJson(r);
    }

    // ==================== 转卡 ====================
    public static String transferCard(Ctx ctx) throws Exception {
        if (!ctx.isAdmin()) return error("仅店长可办理转卡");
        int cardId = pi(ctx.req, "cardId", 0);
        int targetMemberId = pi(ctx.req, "targetMemberId", 0);
        Object r = tx(c -> {
            Map<String, Object> card = one(c, "SELECT * FROM member_card WHERE id=? FOR UPDATE", cardId);
            if (card == null) throw new BizException("会员卡不存在");
            if ("已退".equals(str(card.get("status")))) throw new BizException("已退卡不能转卡");
            int fromId = intv(card.get("memberId"));
            if (fromId == targetMemberId) throw new BizException("不能转给原持卡人");
            Map<String, Object> from = one(c, "SELECT * FROM member WHERE id=?", fromId);
            Map<String, Object> target = one(c, "SELECT * FROM member WHERE id=? FOR UPDATE", targetMemberId);
            if (target == null) throw new BizException("接收会员不存在");
            update(c, "UPDATE member_card SET member_id=? WHERE id=?", targetMemberId, cardId);
            insert(c, "INSERT INTO card_flow (card_id, member_id, flow_type, amount, times_delta, balance_after, times_after, operator, remark) VALUES (?,?, '转卡', 0, 0, ?, ?, ?, ?)",
                    cardId, targetMemberId, dec(card.get("balance")), intv(card.get("remainingTimes")), ctx.operator,
                    "由 " + (from == null ? ("#" + fromId) : str(from.get("name"))) + "(" + fromId + ") 转入 " + str(target.get("name")) + "(" + targetMemberId + ")");
            syncSummary(c, fromId);
            syncSummary(c, targetMemberId);
            ctx.log(c, "会员卡", "转卡", "卡#" + cardId, (from == null ? fromId : str(from.get("name"))) + " → " + str(target.get("name")) + "(" + targetMemberId + ")");
            Map<String, Object> res = new LinkedHashMap<String, Object>();
            res.put("success", true);
            res.put("targetMemberId", targetMemberId);
            res.put("targetMemberName", str(target.get("name")));
            return res;
        });
        return toJson(r);
    }

    // ==================== 退卡 ====================
    public static String refundCard(Ctx ctx) throws Exception {
        if (!ctx.isAdmin()) return error("仅店长可办理退卡");
        int cardId = pi(ctx.req, "cardId", 0);
        String reason = p(ctx.req, "reason");
        if (reason.isEmpty()) return error("请填写退卡原因");
        Object r = tx(c -> {
            Map<String, Object> card = one(c, "SELECT * FROM member_card WHERE id=? FOR UPDATE", cardId);
            if (card == null) throw new BizException("会员卡不存在");
            if ("已退".equals(str(card.get("status")))) throw new BizException("该卡已退");
            int memberId = intv(card.get("memberId"));
            Map<String, Object> member = one(c, "SELECT * FROM member WHERE id=?", memberId);
            String type = str(card.get("cardType"));
            int total = intv(card.get("totalTimes"));
            int remaining = intv(card.get("remainingTimes"));
            BigDecimal balance = dec(card.get("balance"));
            BigDecimal refundAmount;
            if ("储值卡".equals(type)) {
                refundAmount = balance;
            } else {
                if (total > 0 && remaining < total) {
                    throw new BizException("该卡已使用（剩余 " + remaining + "/" + total + " 次），不能直接退卡");
                }
                Map<String, Object> srcOrder = null;
                if (card.get("sourceOrderId") != null) srcOrder = one(c, "SELECT * FROM sale_order WHERE id=? FOR UPDATE", intv(card.get("sourceOrderId")));
                refundAmount = srcOrder != null ? dec(srcOrder.get("totalAmount")) : BigDecimal.ZERO;
            }
            update(c, "UPDATE member_card SET status='已退', remaining_times=0, balance=0 WHERE id=?", cardId);
            insert(c, "INSERT INTO card_flow (card_id, member_id, flow_type, amount, times_delta, balance_after, times_after, operator, remark) VALUES (?,?, '退款', ?, 0, 0, 0, ?, ?)",
                    cardId, memberId, refundAmount.negate(), ctx.operator, "退卡：" + reason);
            // 回退来源订单
            if (card.get("sourceOrderId") != null) {
                Map<String, Object> srcOrder = one(c, "SELECT * FROM sale_order WHERE id=? FOR UPDATE", intv(card.get("sourceOrderId")));
                if (srcOrder != null && "已支付".equals(str(srcOrder.get("status")))) {
                    update(c, "UPDATE sale_order SET status='已退款', refund_amount=?, refund_reason=?, refund_operator=?, refund_time=NOW() WHERE id=?",
                            dec(srcOrder.get("totalAmount")), "退卡：" + reason, ctx.operator, intv(srcOrder.get("id")));
                }
            }
            syncSummary(c, memberId);
            ctx.log(c, "会员卡", "退卡", str(member == null ? memberId : member.get("name")) + "(" + memberId + ")", "卡#" + cardId + " " + type + " 退款 " + refundAmount.toPlainString() + " 原因：" + reason);
            Map<String, Object> res = new LinkedHashMap<String, Object>();
            res.put("success", true);
            res.put("refundAmount", refundAmount);
            return res;
        });
        return toJson(r);
    }

    // ==================== 会员入场核销（事务） ====================
    public static String checkinMember(Ctx ctx) throws Exception {
        if (!ctx.can("admin", "staff")) return error("当前账号无入场核销权限");
        int memberId = pi(ctx.req, "memberId", 0);
        String remark = p(ctx.req, "remark");
        Object r = tx(c -> {
            Map<String, Object> member = one(c, "SELECT * FROM member WHERE id=? FOR UPDATE", memberId);
            if (member == null) throw new BizException("会员不存在");
            List<Map<String, Object>> cards = activeCards(c, memberId);
            boolean hasAny = false, hasExpired = false;
            for (Map<String, Object> card : cards) {
                if ("生效".equals(card.get("effectiveStatus"))) hasAny = true;
                if ("已过期".equals(card.get("effectiveStatus")) || "已过期".equals(str(card.get("status")))) hasExpired = true;
            }
            if (!hasAny) {
                if (hasExpired) throw new BizException("会员卡已过期，请先续费后再入场");
                throw new BizException("该会员没有可用会员卡，请先办理会员卡");
            }
            // 规则：先找不限次卡（月/季/年/储值），有则不扣次；否则用次卡扣 1 次；私教课包不含入场权益
            Map<String, Object> chosen = null;
            boolean deduct = false;
            for (Map<String, Object> card : cards) {
                if (!"生效".equals(card.get("effectiveStatus"))) continue;
                String type = str(card.get("cardType"));
                if ("月卡".equals(type) || "季卡".equals(type) || "年卡".equals(type) || "储值卡".equals(type)) {
                    if (!Boolean.TRUE.equals(card.get("usable"))) continue;
                    chosen = card;
                    break;
                }
            }
            if (chosen == null) {
                for (Map<String, Object> card : cards) {
                    if (!"生效".equals(card.get("effectiveStatus"))) continue;
                    if ("次卡".equals(str(card.get("cardType"))) && intv(card.get("remainingTimes")) > 0) {
                        chosen = card;
                        deduct = true;
                        break;
                    }
                }
            }
            if (chosen == null) {
                boolean hasPt = false, hasZeroTimes = false;
                for (Map<String, Object> card : cards) {
                    if (!"生效".equals(card.get("effectiveStatus"))) continue;
                    if ("私教课包".equals(str(card.get("cardType")))) hasPt = true;
                    if ("次卡".equals(str(card.get("cardType"))) && intv(card.get("remainingTimes")) <= 0) hasZeroTimes = true;
                }
                if (hasZeroTimes) throw new BizException("次卡剩余次数为 0，请先续费或充值次数");
                if (hasPt) throw new BizException("私教课包仅用于私教课程核销，不含入场权益，请办理入场卡或次卡");
                throw new BizException("没有可用于入场的会员卡（月卡/季卡/年卡/储值卡/次卡）");
            }
            int cardId = intv(chosen.get("id"));
            int remaining = intv(chosen.get("remainingTimes"));
            // 扣次卡时不允许在场未退场重复入场
            if (deduct) {
                int pending = integer(c, "SELECT COUNT(*) FROM check_in_record WHERE member_id=? AND check_out_time IS NULL", memberId);
                if (pending > 0) throw new BizException("该会员入场后尚未退场，请先办理退场后再入场");
            }
            BigDecimal balanceAfter = dec(chosen.get("balance"));
            if (deduct) {
                remaining = remaining - 1;
                update(c, "UPDATE member_card SET remaining_times=? WHERE id=?", remaining, cardId);
                insert(c, "INSERT INTO card_flow (card_id, member_id, flow_type, amount, times_delta, balance_after, times_after, operator, remark) VALUES (?,?, '入场扣次', 0, -1, ?, ?, ?, ?)",
                        cardId, memberId, balanceAfter, remaining, ctx.operator, remark.isEmpty() ? "入场核销" : remark);
            }
            int checkinId = insert(c, "INSERT INTO check_in_record (member_id, member_name, member_no, phone, entry_type, card_type, remaining_times, amount, pay_method, operator, check_in_time, remark, card_id) VALUES (?,?,?,?, '会员核销', ?, ?, 0, '', ?, NOW(), ?, ?)",
                    memberId, str(member.get("name")), str(member.get("memberNo")), str(member.get("phone")),
                    str(chosen.get("cardType")), remaining, ctx.operator, remark, cardId);
            syncSummary(c, memberId);
            Map<String, Object> res = new LinkedHashMap<String, Object>();
            res.put("success", true);
            res.put("checkinId", checkinId);
            res.put("memberName", str(member.get("name")));
            res.put("cardType", str(chosen.get("cardType")));
            res.put("remainingTimes", remaining);
            res.put("limited", deduct);
            res.put("cardId", cardId);
            return res;
        });
        return toJson(r);
    }

    // ==================== 体测记录 ====================
    public static String addMeasure(Ctx ctx) throws Exception {
        if (!ctx.can("admin", "staff", "coach")) return error("当前账号无体测录入权限");
        int memberId = pi(ctx.req, "memberId", 0);
        String date = p(ctx.req, "measureDate");
        if (date.isEmpty()) date = today();
        if (!date.matches("\\d{4}-\\d{2}-\\d{2}")) return error("测量日期格式应为 yyyy-MM-dd");
        final String d = date;
        Object r = tx(c -> {
            Map<String, Object> member = one(c, "SELECT * FROM member WHERE id=?", memberId);
            if (member == null) throw new BizException("会员不存在");
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            m.put("id", insert(c, "INSERT INTO member_measure (member_id, measure_date, weight, body_fat, height, waist, chest, hip, arm, remark, coach) VALUES (?,?,?,?,?,?,?,?,?,?,?)",
                    memberId, d, nullable(pbd(ctx.req, "weight", null)), nullable(pbd(ctx.req, "bodyFat", null)),
                    nullableInt(pi(ctx.req, "height", 0)), nullable(pbd(ctx.req, "waist", null)), nullable(pbd(ctx.req, "chest", null)),
                    nullable(pbd(ctx.req, "hip", null)), nullable(pbd(ctx.req, "arm", null)), p(ctx.req, "remark"), ctx.operator));
            ctx.log(c, "会员", "体测录入", str(member.get("name")) + "(" + memberId + ")", "日期 " + d);
            m.put("success", true);
            return m;
        });
        return toJson(r);
    }

    private static Object nullable(BigDecimal v) { return v == null || v.compareTo(BigDecimal.ZERO) == 0 ? null : v; }
    private static Object nullableInt(int v) { return v == 0 ? null : v; }

    // ==================== 会员跟进记录 ====================
    public static String addMemberFollow(Ctx ctx) throws Exception {
        if (!ctx.can("admin", "staff", "consultant")) return error("当前账号无跟进权限");
        int memberId = pi(ctx.req, "memberId", 0);
        String content = p(ctx.req, "content");
        if (content.isEmpty()) return error("请填写跟进内容");
        String nextTime = p(ctx.req, "nextTime");
        if (!nextTime.isEmpty() && nextTime.length() == 16) nextTime = nextTime.replace('T', ' ') + ":00";
        final String nt = nextTime;
        Object r = tx(c -> {
            Map<String, Object> member = one(c, "SELECT * FROM member WHERE id=?", memberId);
            if (member == null) throw new BizException("会员不存在");
            int id = insert(c, "INSERT INTO crm_follow (member_id, content, next_time, operator) VALUES (?,?,?,?)",
                    memberId, content, nt.isEmpty() ? null : nt, ctx.operator);
            ctx.log(c, "会员", "跟进", str(member.get("name")) + "(" + memberId + ")", cut(content, 80));
            return map("success", true, "id", id);
        });
        return toJson(r);
    }
}
