package com.gym.servlet.api;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.gym.servlet.api.ApiUtil.*;

/**
 * 经营看板、经营报表、交班日结
 */
public class ReportApi {

    // ==================== 经营看板 / 提醒中心 ====================
    public static String overview(Ctx ctx) throws Exception {
        try (Connection c = com.gym.util.DBUtil.getConnection()) {
            Map<String, Object> res = new LinkedHashMap<String, Object>();
            String today = today();
            double todayRevenue = dbl(c, "SELECT COALESCE(SUM(total_amount),0) FROM sale_order WHERE status='已支付' AND DATE(create_time)=CURDATE()");
            double todayRefund = dbl(c, "SELECT COALESCE(SUM(refund_amount),0) FROM sale_order WHERE status='已退款' AND DATE(refund_time)=CURDATE()");
            res.put("todayRevenue", round2(todayRevenue));
            res.put("todayRefund", round2(todayRefund));
            res.put("todayNet", round2(todayRevenue - todayRefund));
            res.put("todayCheckIns", integer(c, "SELECT COUNT(*) FROM check_in_record WHERE DATE(check_in_time)=CURDATE()"));
            res.put("todayWalkIns", integer(c, "SELECT COUNT(*) FROM check_in_record WHERE entry_type='散客门票' AND DATE(check_in_time)=CURDATE()"));
            res.put("inGym", integer(c, "SELECT COUNT(*) FROM check_in_record WHERE check_out_time IS NULL"));
            res.put("todayNewMembers", integer(c, "SELECT COUNT(*) FROM member WHERE DATE(create_time)=CURDATE()"));
            res.put("totalMembers", integer(c, "SELECT COUNT(*) FROM member"));
            res.put("todayCourses", integer(c, "SELECT COUNT(DISTINCT CONCAT(course_name,'|',booking_date,'|',start_time,'|',coach_name)) FROM course_booking WHERE booking_date=? AND status<>'已取消'", today));
            res.put("pendingCourses", integer(c, "SELECT COUNT(*) FROM course_booking WHERE status='已预约' AND booking_date>=CURDATE()"));
            res.put("lowStockCount", integer(c, "SELECT COUNT(*) FROM product WHERE status=1 AND stock<=stock_warn"));
            res.put("overdueLeads", integer(c, "SELECT COUNT(*) FROM crm_lead WHERE next_follow_time IS NOT NULL AND next_follow_time<=NOW() AND status NOT IN ('已成交','已流失')"));

            // 即将到期（30 天内）
            res.put("expiring", list(c,
                    "SELECT c.id AS cardId, c.member_id AS memberId, m.name, m.phone, c.card_type AS cardType, c.package_name AS packageName,"
                    + " DATE_FORMAT(c.expire_date,'%Y-%m-%d') AS expireDate, DATEDIFF(c.expire_date, CURDATE()) AS daysLeft"
                    + " FROM member_card c JOIN member m ON m.id=c.member_id"
                    + " WHERE c.status='生效' AND c.expire_date BETWEEN CURDATE() AND DATE_ADD(CURDATE(), INTERVAL 30 DAY)"
                    + " ORDER BY c.expire_date ASC, c.id ASC LIMIT 100"));
            // 已过期
            res.put("expired", list(c,
                    "SELECT c.id AS cardId, c.member_id AS memberId, m.name, m.phone, c.card_type AS cardType, c.package_name AS packageName,"
                    + " DATE_FORMAT(c.expire_date,'%Y-%m-%d') AS expireDate, DATEDIFF(CURDATE(), c.expire_date) AS overdueDays"
                    + " FROM member_card c JOIN member m ON m.id=c.member_id"
                    + " WHERE c.status IN ('生效','已过期') AND c.expire_date IS NOT NULL AND c.expire_date < CURDATE()"
                    + " ORDER BY c.expire_date DESC, c.id DESC LIMIT 100"));
            // 次数不足
            res.put("lowTimes", list(c,
                    "SELECT c.id AS cardId, c.member_id AS memberId, m.name, m.phone, c.card_type AS cardType, c.package_name AS packageName,"
                    + " c.remaining_times AS remainingTimes, c.total_times AS totalTimes, DATE_FORMAT(c.expire_date,'%Y-%m-%d') AS expireDate"
                    + " FROM member_card c JOIN member m ON m.id=c.member_id"
                    + " WHERE c.status='生效' AND c.card_type IN ('次卡','私教课包') AND c.remaining_times <= 2 AND (c.expire_date IS NULL OR c.expire_date >= CURDATE())"
                    + " ORDER BY c.remaining_times ASC, c.id ASC LIMIT 100"));
            // 余额不足
            res.put("lowBalance", list(c,
                    "SELECT c.id AS cardId, c.member_id AS memberId, m.name, m.phone, c.balance"
                    + " FROM member_card c JOIN member m ON m.id=c.member_id"
                    + " WHERE c.status='生效' AND c.card_type='储值卡' AND c.balance < 100"
                    + " ORDER BY c.balance ASC LIMIT 100"));
            // 30 天未到店
            res.put("inactive", list(c,
                    "SELECT m.id AS memberId, m.name, m.phone, m.card_type AS cardType, m.expire_date AS expireDate,"
                    + " DATE_FORMAT((SELECT MAX(ci.check_in_time) FROM check_in_record ci WHERE ci.member_id=m.id),'%Y-%m-%d') AS lastVisit"
                    + " FROM member m WHERE m.create_time < DATE_SUB(NOW(), INTERVAL 30 DAY)"
                    + " AND EXISTS (SELECT 1 FROM member_card c WHERE c.member_id=m.id AND c.status='生效')"
                    + " AND NOT EXISTS (SELECT 1 FROM check_in_record ci WHERE ci.member_id=m.id AND ci.check_in_time >= DATE_SUB(NOW(), INTERVAL 30 DAY))"
                    + " ORDER BY m.id DESC LIMIT 100"));
            // 本月生日
            res.put("birthdays", list(c,
                    "SELECT id AS memberId, name, phone, DATE_FORMAT(birthday,'%Y-%m-%d') AS birthday, DAY(birthday) AS day, card_type AS cardType"
                    + " FROM member WHERE birthday IS NOT NULL AND MONTH(birthday)=MONTH(CURDATE())"
                    + " ORDER BY DAY(birthday) ASC LIMIT 100"));
            // 待跟进线索
            res.put("dueLeads", list(c,
                    "SELECT id, name, phone, owner, status, intention, DATE_FORMAT(next_follow_time,'%Y-%m-%d %H:%i') AS nextFollowTime,"
                    + " TIMESTAMPDIFF(HOUR, next_follow_time, NOW()) AS overdueHours"
                    + " FROM crm_lead WHERE next_follow_time IS NOT NULL AND next_follow_time<=NOW() AND status NOT IN ('已成交','已流失')"
                    + " ORDER BY next_follow_time ASC LIMIT 20"));

            // 近 7 日趋势
            List<String> labels = new ArrayList<String>();
            List<Double> revenue = new ArrayList<Double>();
            List<Integer> checkins = new ArrayList<Integer>();
            for (int i = 6; i >= 0; i--) {
                String d = LocalDate.now().minusDays(i).toString();
                labels.add(d.length() >= 10 ? d.substring(5) : d);
                revenue.add(round2(dbl(c, "SELECT COALESCE(SUM(total_amount),0) FROM sale_order WHERE status='已支付' AND DATE(create_time)=?", d)));
                checkins.add(integer(c, "SELECT COUNT(*) FROM check_in_record WHERE DATE(check_in_time)=?", d));
            }
            res.put("trendLabels", labels);
            res.put("trendRevenue", revenue);
            res.put("trendCheckins", checkins);

            // 周统计：近 12 周（周一~周日），用于周对比
            LocalDate todayDate = LocalDate.now();
            LocalDate thisMonday = todayDate.minusDays(todayDate.getDayOfWeek().getValue() - 1);
            LocalDate firstMonday = thisMonday.minusWeeks(11);
            Map<String, Map<String, Object>> weekRev = aggByKey(c,
                    "SELECT DATE_FORMAT(DATE_SUB(create_time, INTERVAL WEEKDAY(create_time) DAY),'%Y-%m-%d') AS k, COUNT(*) AS orders, COALESCE(SUM(total_amount),0) AS revenue"
                    + " FROM sale_order WHERE status='已支付' AND create_time>=? GROUP BY k", firstMonday.toString());
            Map<String, Map<String, Object>> weekChk = aggByKey(c,
                    "SELECT DATE_FORMAT(DATE_SUB(check_in_time, INTERVAL WEEKDAY(check_in_time) DAY),'%Y-%m-%d') AS k, COUNT(*) AS checkins"
                    + " FROM check_in_record WHERE check_in_time>=? GROUP BY k", firstMonday.toString());
            Map<String, Map<String, Object>> weekMem = aggByKey(c,
                    "SELECT DATE_FORMAT(DATE_SUB(create_time, INTERVAL WEEKDAY(create_time) DAY),'%Y-%m-%d') AS k, COUNT(*) AS new_members"
                    + " FROM member WHERE create_time>=? GROUP BY k", firstMonday.toString());
            List<Map<String, Object>> weeks = new ArrayList<Map<String, Object>>();
            DateTimeFormatter mdFmt = DateTimeFormatter.ofPattern("MM-dd");
            for (int i = 11; i >= 0; i--) {
                LocalDate ws = thisMonday.minusWeeks(i), we = ws.plusDays(6);
                String k = ws.toString();
                Map<String, Object> row = new LinkedHashMap<String, Object>();
                row.put("key", k);
                row.put("label", ws.format(mdFmt));
                row.put("range", ws.format(mdFmt) + "~" + we.format(mdFmt));
                row.put("startDate", k);
                row.put("endDate", we.toString());
                row.put("revenue", round2(aggNum(weekRev.get(k), "revenue")));
                row.put("orders", (int) aggNum(weekRev.get(k), "orders"));
                row.put("checkins", (int) aggNum(weekChk.get(k), "checkins"));
                row.put("newMembers", (int) aggNum(weekMem.get(k), "newMembers"));
                weeks.add(row);
            }
            res.put("weekStats", weeks);

            // 月统计：近 12 个月，用于月度对比
            LocalDate thisMonth = todayDate.withDayOfMonth(1);
            String firstMonth = thisMonth.minusMonths(11).toString().substring(0, 7);
            String monthStart = firstMonth + "-01";
            Map<String, Map<String, Object>> monRev = aggByKey(c,
                    "SELECT DATE_FORMAT(create_time,'%Y-%m') AS k, COUNT(*) AS orders, COALESCE(SUM(total_amount),0) AS revenue"
                    + " FROM sale_order WHERE status='已支付' AND create_time>=? GROUP BY k", monthStart);
            Map<String, Map<String, Object>> monChk = aggByKey(c,
                    "SELECT DATE_FORMAT(check_in_time,'%Y-%m') AS k, COUNT(*) AS checkins"
                    + " FROM check_in_record WHERE check_in_time>=? GROUP BY k", monthStart);
            Map<String, Map<String, Object>> monMem = aggByKey(c,
                    "SELECT DATE_FORMAT(create_time,'%Y-%m') AS k, COUNT(*) AS new_members"
                    + " FROM member WHERE create_time>=? GROUP BY k", monthStart);
            List<Map<String, Object>> months = new ArrayList<Map<String, Object>>();
            for (int i = 11; i >= 0; i--) {
                String k = thisMonth.minusMonths(i).toString().substring(0, 7);
                Map<String, Object> row = new LinkedHashMap<String, Object>();
                row.put("key", k);
                row.put("label", k);
                row.put("range", k);
                row.put("revenue", round2(aggNum(monRev.get(k), "revenue")));
                row.put("orders", (int) aggNum(monRev.get(k), "orders"));
                row.put("checkins", (int) aggNum(monChk.get(k), "checkins"));
                row.put("newMembers", (int) aggNum(monMem.get(k), "newMembers"));
                months.add(row);
            }
            res.put("monthStats", months);
            return toJson(res);
        }
    }

    private static double round2(double v) { return BigDecimal.valueOf(v).setScale(2, RoundingMode.HALF_UP).doubleValue(); }

    // 按分组键（k 列）整理聚合结果
    private static Map<String, Map<String, Object>> aggByKey(Connection c, String sql, Object... args) throws Exception {
        Map<String, Map<String, Object>> m = new LinkedHashMap<String, Map<String, Object>>();
        for (Map<String, Object> row : list(c, sql, args)) m.put(String.valueOf(row.get("k")), row);
        return m;
    }

    private static double aggNum(Map<String, Object> row, String key) {
        if (row == null) return 0d;
        Object v = row.get(key);
        if (v instanceof Number) return ((Number) v).doubleValue();
        try { return v == null ? 0d : Double.parseDouble(String.valueOf(v)); } catch (Exception e) { return 0d; }
    }

    // ==================== 经营报表（日期区间） ====================
    public static String report(Ctx ctx) throws Exception {
        String start = p(ctx.req, "start");
        String end = p(ctx.req, "end");
        LocalDate s, e;
        try {
            s = start.isEmpty() ? LocalDate.now().withDayOfMonth(1) : LocalDate.parse(start);
            e = end.isEmpty() ? LocalDate.now() : LocalDate.parse(end);
        } catch (Exception ex) { return error("日期格式应为 yyyy-MM-dd"); }
        if (s.isAfter(e)) { LocalDate t = s; s = e; e = t; }
        String st = s + " 00:00:00", et = e.plusDays(1) + " 00:00:00";
        final String stF = st, etF = et, sd = s.toString(), ed = e.toString();
        try (Connection c = com.gym.util.DBUtil.getConnection()) {
            Map<String, Object> res = new LinkedHashMap<String, Object>();
            res.put("start", sd);
            res.put("end", ed);
            double revenue = dbl(c, "SELECT COALESCE(SUM(total_amount),0) FROM sale_order WHERE status='已支付' AND create_time>=? AND create_time<?", stF, etF);
            double refund = dbl(c, "SELECT COALESCE(SUM(refund_amount),0) FROM sale_order WHERE status='已退款' AND refund_time>=? AND refund_time<?", stF, etF);
            int orderCount = integer(c, "SELECT COUNT(*) FROM sale_order WHERE status='已支付' AND create_time>=? AND create_time<?", stF, etF);
            Map<String, Object> summary = new LinkedHashMap<String, Object>();
            summary.put("revenue", round2(revenue));
            summary.put("refund", round2(refund));
            summary.put("net", round2(revenue - refund));
            summary.put("orderCount", orderCount);
            summary.put("avgOrder", orderCount > 0 ? round2(revenue / orderCount) : 0);
            summary.put("newMembers", integer(c, "SELECT COUNT(*) FROM member WHERE create_time>=? AND create_time<?", stF, etF));
            summary.put("checkIns", integer(c, "SELECT COUNT(*) FROM check_in_record WHERE check_in_time>=? AND check_in_time<?", stF, etF));
            summary.put("cardRevenue", round2(dbl(c, "SELECT COALESCE(SUM(total_amount),0) FROM sale_order WHERE status='已支付' AND order_type='办卡' AND create_time>=? AND create_time<?", stF, etF)));
            summary.put("courseRevenue", round2(dbl(c, "SELECT COALESCE(SUM(total_amount),0) FROM sale_order WHERE status='已支付' AND order_type='买课' AND create_time>=? AND create_time<?", stF, etF)));
            summary.put("rechargeRevenue", round2(dbl(c, "SELECT COALESCE(SUM(total_amount),0) FROM sale_order WHERE status='已支付' AND order_type='充值' AND create_time>=? AND create_time<?", stF, etF)));
            summary.put("goodsRevenue", round2(dbl(c, "SELECT COALESCE(SUM(total_amount),0) FROM sale_order WHERE status='已支付' AND order_type='商品零售' AND create_time>=? AND create_time<?", stF, etF)));
            res.put("summary", summary);

            res.put("byType", list(c, "SELECT order_type AS name, COUNT(*) AS count, COALESCE(SUM(total_amount),0) AS amount FROM sale_order WHERE status='已支付' AND create_time>=? AND create_time<? GROUP BY order_type ORDER BY amount DESC", stF, etF));
            res.put("byPay", list(c, "SELECT pay_method AS name, COUNT(*) AS count, COALESCE(SUM(total_amount),0) AS amount FROM sale_order WHERE status='已支付' AND create_time>=? AND create_time<? GROUP BY pay_method ORDER BY amount DESC", stF, etF));

            // 商品毛利
            double goodsRev = dbl(c, "SELECT COALESCE(SUM(total_amount),0) FROM sale_order WHERE status='已支付' AND order_type='商品零售' AND create_time>=? AND create_time<?", stF, etF);
            double goodsCost = dbl(c, "SELECT COALESCE(SUM(i.qty * COALESCE(p.cost_price,0)),0) FROM sale_order_item i JOIN sale_order o ON o.id=i.order_id LEFT JOIN product p ON p.id=i.item_id WHERE o.status='已支付' AND o.order_type='商品零售' AND i.item_type='商品' AND o.create_time>=? AND o.create_time<?", stF, etF);
            Map<String, Object> profit = new LinkedHashMap<String, Object>();
            profit.put("goodsRevenue", round2(goodsRev));
            profit.put("goodsCost", round2(goodsCost));
            profit.put("goodsProfit", round2(goodsRev - goodsCost));
            res.put("profit", profit);

            // 员工业绩（会籍办卡/买课业绩 + 教练核销课时）
            Map<String, Map<String, Object>> perf = new LinkedHashMap<String, Map<String, Object>>();
            List<Map<String, Object>> orderPerf = list(c, "SELECT staff_position AS position, staff_name AS name, COUNT(*) AS order_count, COALESCE(SUM(total_amount),0) AS amount FROM sale_order WHERE status='已支付' AND order_type IN ('办卡','买课') AND staff_name<>'' AND create_time>=? AND create_time<? GROUP BY staff_position, staff_name", stF, etF);
            for (Map<String, Object> row : orderPerf) {
                String key = str(row.get("position")) + "|" + str(row.get("name"));
                Map<String, Object> p = perf.get(key);
                if (p == null) { p = new LinkedHashMap<String, Object>(); p.put("position", str(row.get("position"))); p.put("name", str(row.get("name"))); p.put("orderCount", 0); p.put("orderAmount", 0d); p.put("classCount", 0); p.put("classAmount", 0d); perf.put(key, p); }
                p.put("orderCount", intv(row.get("orderCount")));
                p.put("orderAmount", round2(dec(row.get("amount")).doubleValue()));
            }
            List<Map<String, Object>> classPerf = list(c, "SELECT coach_name AS name, COUNT(*) AS class_count, COALESCE(SUM(amount),0) AS class_amount FROM course_booking WHERE status='已核销' AND booking_date>=? AND booking_date<=? GROUP BY coach_name", sd, ed);
            for (Map<String, Object> row : classPerf) {
                String key = "教练|" + str(row.get("name"));
                Map<String, Object> p = perf.get(key);
                if (p == null) { p = new LinkedHashMap<String, Object>(); p.put("position", "教练"); p.put("name", str(row.get("name"))); p.put("orderCount", 0); p.put("orderAmount", 0d); p.put("classCount", 0); p.put("classAmount", 0d); perf.put(key, p); }
                p.put("classCount", intv(row.get("classCount")));
                p.put("classAmount", round2(dec(row.get("classAmount")).doubleValue()));
            }
            List<Map<String, Object>> perfList = new ArrayList<Map<String, Object>>(perf.values());
            java.util.Collections.sort(perfList, new java.util.Comparator<Map<String, Object>>() {
                public int compare(Map<String, Object> a, Map<String, Object> b) {
                    double va = dec(a.get("orderAmount")).doubleValue() + dec(a.get("classAmount")).doubleValue() * 0;
                    double vb = dec(b.get("orderAmount")).doubleValue() + dec(b.get("classAmount")).doubleValue() * 0;
                    return Double.compare(vb, va);
                }
            });
            res.put("staffPerf", perfList);

            // 商品销量排行
            res.put("productRank", list(c, "SELECT i.item_name AS name, SUM(i.qty) AS qty, COALESCE(SUM(i.subtotal),0) AS amount, COALESCE(SUM(i.qty * COALESCE(p.cost_price,0)),0) AS cost FROM sale_order_item i JOIN sale_order o ON o.id=i.order_id LEFT JOIN product p ON p.id=i.item_id WHERE o.status='已支付' AND i.item_type='商品' AND o.create_time>=? AND o.create_time<? GROUP BY i.item_name ORDER BY amount DESC LIMIT 12", stF, etF));

            // 退款记录
            res.put("refunds", list(c, "SELECT id, order_no, order_type, member_name, total_amount, refund_amount, pay_method, refund_reason, refund_operator, refund_time, create_time FROM sale_order WHERE status='已退款' AND refund_time>=? AND refund_time<? ORDER BY refund_time DESC LIMIT 100", stF, etF));
            return toJson(res);
        }
    }

    // ==================== 交班日结 ====================
    private static Map<String, Object> computeHandover(Connection c, String operator, String remark) throws Exception {
        Map<String, Object> res = new LinkedHashMap<String, Object>();
        String lastEnd = "";
        Object o = scalar(c, "SELECT MAX(end_time) FROM shift_handover WHERE operator=?", operator);
        if (o != null) lastEnd = String.valueOf(o);
        String start;
        if (lastEnd.isEmpty()) {
            start = today() + " 00:00:00";
        } else {
            start = lastEnd.length() > 19 ? lastEnd.substring(0, 19) : lastEnd;
        }
        // 若上次交班在今天之前，本次班次从今天 0 点起（避免把隔天数据算进来；跨天夜班可由管理员看报表）
        if (start.compareTo(today() + " 00:00:00") < 0) start = today() + " 00:00:00";
        String end = now();
        res.put("operator", operator);
        res.put("startTime", start);
        res.put("endTime", end);
        res.put("remark", remark == null ? "" : remark);

        List<Map<String, Object>> byPay = list(c, "SELECT pay_method AS name, COUNT(*) AS count, COALESCE(SUM(total_amount),0) AS amount FROM sale_order WHERE operator=? AND status='已支付' AND create_time>=? AND create_time<=? GROUP BY pay_method ORDER BY amount DESC", operator, start, end);
        List<Map<String, Object>> byType = list(c, "SELECT order_type AS name, COUNT(*) AS count, COALESCE(SUM(total_amount),0) AS amount FROM sale_order WHERE operator=? AND status='已支付' AND create_time>=? AND create_time<=? GROUP BY order_type ORDER BY amount DESC", operator, start, end);
        int orderCount = integer(c, "SELECT COUNT(*) FROM sale_order WHERE operator=? AND status='已支付' AND create_time>=? AND create_time<=?", operator, start, end);
        double total = dbl(c, "SELECT COALESCE(SUM(total_amount),0) FROM sale_order WHERE operator=? AND status='已支付' AND create_time>=? AND create_time<=?", operator, start, end);
        int refundCount = integer(c, "SELECT COUNT(*) FROM sale_order WHERE status='已退款' AND refund_operator=? AND refund_time>=? AND refund_time<=?", operator, start, end);
        double refund = dbl(c, "SELECT COALESCE(SUM(refund_amount),0) FROM sale_order WHERE status='已退款' AND refund_operator=? AND refund_time>=? AND refund_time<=?", operator, start, end);
        double cash = 0, wechat = 0, alipay = 0, bank = 0, balance = 0;
        for (Map<String, Object> row : byPay) {
            String n = str(row.get("name"));
            double a = dec(row.get("amount")).doubleValue();
            if ("现金".equals(n)) cash = a;
            else if ("微信".equals(n)) wechat = a;
            else if ("支付宝".equals(n)) alipay = a;
            else if ("银行卡".equals(n)) bank = a;
            else if ("储值余额".equals(n)) balance = a;
        }
        res.put("byPay", byPay);
        res.put("byType", byType);
        res.put("orderCount", orderCount);
        res.put("totalAmount", round2(total));
        res.put("refundCount", refundCount);
        res.put("refundAmount", round2(refund));
        res.put("netAmount", round2(total - refund));
        res.put("cashAmount", round2(cash));
        res.put("wechatAmount", round2(wechat));
        res.put("alipayAmount", round2(alipay));
        res.put("bankAmount", round2(bank));
        res.put("balanceAmount", round2(balance));
        return res;
    }

    public static String handoverPreview(Ctx ctx) throws Exception {
        try (Connection c = com.gym.util.DBUtil.getConnection()) {
            return toJson(computeHandover(c, ctx.operator, ""));
        }
    }

    public static String handoverSave(Ctx ctx) throws Exception {
        if (!ctx.can("admin", "staff")) return error("当前账号无交班权限");
        final String remark = p(ctx.req, "remark");
        Object r = tx(c -> {
            Map<String, Object> h = computeHandover(c, ctx.operator, remark);
            String detail = toJson(h.get("byType"));
            int id = insert(c, "INSERT INTO shift_handover (operator, start_time, end_time, order_count, total_amount, refund_count, refund_amount, net_amount,"
                            + " cash_amount, wechat_amount, alipay_amount, bank_amount, balance_amount, detail, remark) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                    ctx.operator, str(h.get("startTime")), str(h.get("endTime")), intv(h.get("orderCount")), dec(h.get("totalAmount")),
                    intv(h.get("refundCount")), dec(h.get("refundAmount")), dec(h.get("netAmount")),
                    dec(h.get("cashAmount")), dec(h.get("wechatAmount")), dec(h.get("alipayAmount")), dec(h.get("bankAmount")), dec(h.get("balanceAmount")),
                    cut(detail, 1000), remark);
            ctx.log(c, "交班", "日结", ctx.operator, "订单 " + intv(h.get("orderCount")) + " 笔，收款 ¥" + dec(h.get("totalAmount")).toPlainString()
                    + "，退款 ¥" + dec(h.get("refundAmount")).toPlainString() + "，实收 ¥" + dec(h.get("netAmount")).toPlainString());
            Map<String, Object> res = new LinkedHashMap<String, Object>();
            res.putAll(h);
            res.put("success", true);
            res.put("id", id);
            return res;
        });
        return toJson(r);
    }

    public static String handoverList(Ctx ctx) throws Exception {
        int limit = pi(ctx.req, "limit", 30);
        if (limit <= 0 || limit > 200) limit = 30;
        try (Connection c = com.gym.util.DBUtil.getConnection()) {
            List<Map<String, Object>> rows;
            if (ctx.isAdmin()) {
                rows = list(c, "SELECT * FROM shift_handover ORDER BY id DESC LIMIT ?", limit);
            } else {
                rows = list(c, "SELECT * FROM shift_handover WHERE operator=? ORDER BY id DESC LIMIT ?", ctx.operator, limit);
            }
            return toJson(rows);
        }
    }
}
