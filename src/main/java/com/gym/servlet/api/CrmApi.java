package com.gym.servlet.api;

import java.sql.Connection;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static com.gym.servlet.api.ApiUtil.*;

/**
 * 会籍线索（CRM）与跟进
 */
public class CrmApi {

    private static final String[] STATUSES = {"新线索", "已联系", "已到店", "体验中", "已成交", "已流失"};

    private static String normTime(String v) {
        if (v == null) return "";
        v = v.trim();
        if (v.isEmpty()) return "";
        if (v.length() == 16 && v.indexOf('T') > 0) return v.replace('T', ' ') + ":00";
        if (v.length() == 10) return v + " 09:00:00";
        return v;
    }

    private static boolean closed(String status) {
        return "已成交".equals(status) || "已流失".equals(status);
    }

    public static String listLeads(Ctx ctx) throws Exception {
        String status = p(ctx.req, "status");
        String keyword = p(ctx.req, "keyword");
        String owner = p(ctx.req, "owner");
        String due = p(ctx.req, "due");
        StringBuilder sql = new StringBuilder();
        sql.append("SELECT l.*, ")
           .append(" (SELECT COUNT(*) FROM crm_follow f WHERE f.lead_id=l.id) AS follow_count,")
           .append(" (SELECT MAX(f.create_time) FROM crm_follow f WHERE f.lead_id=l.id) AS last_follow,")
           .append(" (SELECT f.content FROM crm_follow f WHERE f.lead_id=l.id ORDER BY f.id DESC LIMIT 1) AS last_follow_content")
           .append(" FROM crm_lead l WHERE 1=1");
        List<Object> args = new ArrayList<Object>();
        if (!status.isEmpty() && !"全部".equals(status)) { sql.append(" AND l.status=?"); args.add(status); }
        if (!keyword.isEmpty()) {
            sql.append(" AND (l.name LIKE ? OR l.phone LIKE ? OR l.intention LIKE ? OR l.owner LIKE ?)");
            String like = "%" + keyword + "%";
            args.add(like); args.add(like); args.add(like); args.add(like);
        }
        if (!owner.isEmpty()) { sql.append(" AND l.owner=?"); args.add(owner); }
        if ("1".equals(due)) {
            sql.append(" AND l.next_follow_time IS NOT NULL AND l.next_follow_time <= NOW() AND l.status NOT IN ('已成交','已流失')");
        }
        sql.append(" ORDER BY CASE l.status WHEN '新线索' THEN 0 WHEN '已联系' THEN 1 WHEN '已到店' THEN 2 WHEN '体验中' THEN 3 WHEN '已流失' THEN 5 ELSE 4 END,")
           .append(" (l.next_follow_time IS NULL), l.next_follow_time ASC, l.id DESC");
        try (Connection c = com.gym.util.DBUtil.getConnection()) {
            List<Map<String, Object>> rows = list(c, sql.toString(), args.toArray());
            String now = now();
            for (Map<String, Object> l : rows) {
                Object nt = l.get("nextFollowTime");
                String ns = nt == null ? "" : String.valueOf(nt);
                l.put("overdue", !ns.isEmpty() && ns.compareTo(now) <= 0 && !closed(str(l.get("status"))));
            }
            return toJson(rows);
        }
    }

    public static String follows(Ctx ctx) throws Exception {
        int leadId = pi(ctx.req, "leadId", 0);
        try (Connection c = com.gym.util.DBUtil.getConnection()) {
            List<Map<String, Object>> rows = list(c, "SELECT * FROM crm_follow WHERE lead_id=? ORDER BY create_time DESC, id DESC", leadId);
            return toJson(rows);
        }
    }

    public static String save(Ctx ctx) throws Exception {
        if (!ctx.can("admin", "staff", "consultant")) return error("当前账号无线索编辑权限");
        int id = pi(ctx.req, "id", 0);
        String name = p(ctx.req, "name");
        if (name.isEmpty()) return error("请填写线索姓名");
        String phone = p(ctx.req, "phone");
        String gender = p(ctx.req, "gender");
        String source = p(ctx.req, "source");
        String intention = p(ctx.req, "intention");
        String owner = p(ctx.req, "owner");
        String status = p(ctx.req, "status");
        if (status.isEmpty() || !java.util.Arrays.asList(STATUSES).contains(status)) status = "新线索";
        final String fStatus = status;
        String nextTime = normTime(p(ctx.req, "nextFollowTime"));
        String remark = p(ctx.req, "remark");
        final String nt = nextTime;
        if (id > 0 && ctx.can("consultant") && !ctx.can("admin", "staff")) {
            // 会籍可编辑；权限统一放行
        }
        Object r = tx(c -> {
            if (id > 0) {
                Map<String, Object> old = one(c, "SELECT * FROM crm_lead WHERE id=? FOR UPDATE", id);
                if (old == null) throw new BizException("线索不存在");
                update(c, "UPDATE crm_lead SET name=?, phone=?, gender=?, source=?, intention=?, status=?, owner=?, next_follow_time=?, remark=? WHERE id=?",
                        name, phone, gender, source, intention, fStatus, owner, nt.isEmpty() ? null : nt, remark, id);
                ctx.log(c, "线索", "编辑", name + "(" + id + ")", "状态 " + fStatus + " 归属 " + owner);
                return map("success", true, "id", id);
            }
            int newId = insert(c, "INSERT INTO crm_lead (name, phone, gender, source, intention, status, owner, next_follow_time, remark) VALUES (?,?,?,?,?,?,?,?,?)",
                    name, phone, gender, source, intention, fStatus, owner, nt.isEmpty() ? null : nt, remark);
            ctx.log(c, "线索", "新增", name + "(" + newId + ")", "来源 " + source + " 意向 " + intention + " 归属 " + owner);
            return map("success", true, "id", newId);
        });
        return toJson(r);
    }

    public static String addFollow(Ctx ctx) throws Exception {
        if (!ctx.can("admin", "staff", "consultant")) return error("当前账号无跟进权限");
        int leadId = pi(ctx.req, "leadId", 0);
        String content = p(ctx.req, "content");
        if (content.isEmpty()) return error("请填写跟进内容");
        String nextTime = normTime(p(ctx.req, "nextTime"));
        final String nt = nextTime;
        Object r = tx(c -> {
            Map<String, Object> lead = one(c, "SELECT * FROM crm_lead WHERE id=? FOR UPDATE", leadId);
            if (lead == null) throw new BizException("线索不存在");
            int fid = insert(c, "INSERT INTO crm_follow (lead_id, content, next_time, operator) VALUES (?,?,?,?)",
                    leadId, content, nt.isEmpty() ? null : nt, ctx.operator);
            String status = str(lead.get("status"));
            String newStatus = status;
            if ("新线索".equals(status)) newStatus = "已联系";
            update(c, "UPDATE crm_lead SET next_follow_time=?, status=? WHERE id=?", nt.isEmpty() ? null : nt, newStatus, leadId);
            ctx.log(c, "线索", "跟进", str(lead.get("name")) + "(" + leadId + ")", cut(content, 80) + (nt.isEmpty() ? "" : "；下次 " + nt));
            return map("success", true, "id", fid, "status", newStatus);
        });
        return toJson(r);
    }

    public static String setStatus(Ctx ctx) throws Exception {
        if (!ctx.can("admin", "staff", "consultant")) return error("当前账号无权限");
        int id = pi(ctx.req, "id", 0);
        String status = p(ctx.req, "status");
        if (!java.util.Arrays.asList(STATUSES).contains(status)) return error("不支持的状态：" + status);
        Object r = tx(c -> {
            Map<String, Object> lead = one(c, "SELECT * FROM crm_lead WHERE id=? FOR UPDATE", id);
            if (lead == null) throw new BizException("线索不存在");
            update(c, "UPDATE crm_lead SET status=? WHERE id=?", status, id);
            if (closed(status)) update(c, "UPDATE crm_lead SET next_follow_time=NULL WHERE id=?", id);
            ctx.log(c, "线索", "状态变更", str(lead.get("name")) + "(" + id + ")", str(lead.get("status")) + " → " + status);
            return map("success", true, "status", status);
        });
        return toJson(r);
    }

    /** 线索转为会员档案（基本信息），再引导到会员档案办卡 */
    public static String convert(Ctx ctx) throws Exception {
        if (!ctx.can("admin", "staff", "consultant")) return error("当前账号无权限");
        int id = pi(ctx.req, "id", 0);
        Object r = tx(c -> {
            Map<String, Object> lead = one(c, "SELECT * FROM crm_lead WHERE id=? FOR UPDATE", id);
            if (lead == null) throw new BizException("线索不存在");
            if (lead.get("memberId") != null && intv(lead.get("memberId")) > 0) throw new BizException("该线索已转为会员");
            if ("已流失".equals(str(lead.get("status")))) throw new BizException("已流失线索不能转会员，请先修改状态");
            long next = 1;
            Object mx = scalar(c, "SELECT MAX(CAST(SUBSTRING(member_no, 2) AS UNSIGNED)) FROM member WHERE member_no REGEXP '^M[0-9]+$'");
            if (mx != null) next = Long.parseLong(String.valueOf(mx)) + 1;
            String no = String.format("M%04d", next);
            int newId = insert(c, "INSERT INTO member (member_no, name, phone, card_type, expire_date, remaining_times, coach_name, consultant_name, remark, gender, source, create_time)"
                            + " VALUES (?,?,?,'','',0,'',?,?,?,?,NOW())",
                    no, str(lead.get("name")), str(lead.get("phone")), str(lead.get("owner")),
                    "线索转入：" + str(lead.get("intention")), str(lead.get("gender")), str(lead.get("source")));
            update(c, "UPDATE crm_lead SET status='已成交', member_id=?, next_follow_time=NULL WHERE id=?", newId, id);
            insert(c, "INSERT INTO crm_follow (lead_id, member_id, content, operator) VALUES (?,?,?,?)",
                    id, newId, "线索转为会员档案（" + no + "）", ctx.operator);
            ctx.log(c, "线索", "转会员", str(lead.get("name")) + "(" + id + ")", "新会员 #" + newId + " " + no);
            return map("success", true, "memberId", newId, "memberNo", no);
        });
        return toJson(r);
    }

    public static String delete(Ctx ctx) throws Exception {
        if (!ctx.can("admin", "staff", "consultant")) return error("当前账号无删除权限");
        int id = pi(ctx.req, "id", 0);
        Object r = tx(c -> {
            Map<String, Object> lead = one(c, "SELECT * FROM crm_lead WHERE id=? FOR UPDATE", id);
            if (lead == null) throw new BizException("线索不存在");
            update(c, "DELETE FROM crm_follow WHERE lead_id=?", id);
            update(c, "DELETE FROM crm_lead WHERE id=?", id);
            ctx.log(c, "线索", "删除", str(lead.get("name")) + "(" + id + ")", "电话 " + str(lead.get("phone")));
            return map("success", true);
        });
        return toJson(r);
    }
}
