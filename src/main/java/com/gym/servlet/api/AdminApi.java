package com.gym.servlet.api;

import com.gym.util.PasswordUtil;

import java.math.BigDecimal;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static com.gym.servlet.api.ApiUtil.*;

/**
 * 后台管理接口：员工账号、员工主档、优惠券、库存、操作日志、商品（含库存）
 */
public class AdminApi {

    private static final List<String> ROLES = Arrays.asList("admin", "staff", "coach", "consultant");

    // ==================== 商品（含库存/成本） ====================
    public static String products(Ctx ctx) throws Exception {
        boolean all = "1".equals(p(ctx.req, "all"));
        String kw = p(ctx.req, "keyword");
        StringBuilder sql = new StringBuilder("SELECT id, name, price, cost_price, unit, category, hot, status, stock, stock_warn FROM product WHERE 1=1");
        List<Object> args = new ArrayList<Object>();
        if (!all) sql.append(" AND status=1");
        if (!kw.isEmpty()) { sql.append(" AND (name LIKE ? OR category LIKE ?)"); String like = "%" + kw + "%"; args.add(like); args.add(like); }
        sql.append(all ? " ORDER BY status DESC, id ASC" : " ORDER BY hot DESC, id ASC");
        try (Connection c = com.gym.util.DBUtil.getConnection()) {
            List<Map<String, Object>> rows = list(c, sql.toString(), args.toArray());
            for (Map<String, Object> r : rows) {
                int stock = intv(r.get("stock")), warn = intv(r.get("stockWarn"));
                r.put("lowStock", stock <= warn);
            }
            return toJson(rows);
        }
    }

    // ==================== 员工账号 ====================
    public static String users(Ctx ctx) throws Exception {
        if (!ctx.isAdmin()) return error("仅店长可管理账号");
        try (Connection c = com.gym.util.DBUtil.getConnection()) {
            List<Map<String, Object>> rows = list(c,
                    "SELECT u.id, u.username, u.real_name, u.role, u.status, u.staff_id, u.create_time, s.name AS staff_name, s.position AS staff_position"
                    + " FROM sys_user u LEFT JOIN staff s ON s.id=u.staff_id ORDER BY u.id");
            for (Map<String, Object> u : rows) {
                String r = str(u.get("role"));
                u.put("roleLabel", roleLabel(r));
            }
            return toJson(rows);
        }
    }

    public static String roleLabel(String role) {
        if ("admin".equals(role)) return "店长";
        if ("coach".equals(role)) return "教练";
        if ("consultant".equals(role)) return "会籍";
        return "前台";
    }

    public static String saveUser(Ctx ctx) throws Exception {
        if (!ctx.isAdmin()) return error("仅店长可管理账号");
        int id = pi(ctx.req, "id", 0);
        String username = p(ctx.req, "username");
        String password = p(ctx.req, "password");
        String realName = p(ctx.req, "realName");
        String role = p(ctx.req, "role");
        if (role.isEmpty()) role = "staff";
        if (!ROLES.contains(role)) return error("不支持的角色：" + role);
        int staffId = pi(ctx.req, "staffId", 0);
        int status = pi(ctx.req, "status", 1) == 0 ? 0 : 1;
        if (username.isEmpty()) return error("请填写登录账号");
        if (realName.isEmpty()) realName = username;
        if (id == 0 && password.isEmpty()) password = "123456";
        if (!password.isEmpty() && password.length() < 6) return error("密码至少 6 位");
        final String fUsername = username, fRealName = realName, fPassword = password, fRole = role;
        Object r = tx(c -> {
            int selfId = integer(c, "SELECT id FROM sys_user WHERE username=?", ctx.username);
            if (id > 0) {
                Map<String, Object> old = one(c, "SELECT * FROM sys_user WHERE id=? FOR UPDATE", id);
                if (old == null) throw new BizException("账号不存在");
                if (id == selfId) {
                    if (!"admin".equals(fRole)) throw new BizException("不能修改自己的店长角色");
                    if (status == 0) throw new BizException("不能停用当前登录账号");
                }
                if (integer(c, "SELECT COUNT(*) FROM sys_user WHERE username=? AND id<>?", fUsername, id) > 0) {
                    throw new BizException("登录账号「" + fUsername + "」已存在");
                }
                if (!fPassword.isEmpty()) {
                    update(c, "UPDATE sys_user SET username=?, password=?, real_name=?, role=?, status=?, staff_id=? WHERE id=?",
                            fUsername, PasswordUtil.hash(fPassword), fRealName, fRole, status, staffId > 0 ? staffId : null, id);
                } else {
                    update(c, "UPDATE sys_user SET username=?, real_name=?, role=?, status=?, staff_id=? WHERE id=?",
                            fUsername, fRealName, fRole, status, staffId > 0 ? staffId : null, id);
                }
                update(c, "UPDATE staff SET user_id=NULL WHERE user_id=? AND id<>?", id, staffId > 0 ? staffId : 0);
                if (staffId > 0) update(c, "UPDATE staff SET user_id=? WHERE id=?", id, staffId);
                ctx.log(c, "账号", "编辑", fUsername + "(" + id + ")", "角色 " + roleLabel(fRole) + " 状态 " + (status == 1 ? "启用" : "停用") + (fPassword.isEmpty() ? "" : " 重置了密码"));
                return map("success", true, "id", id);
            }
            if (integer(c, "SELECT COUNT(*) FROM sys_user WHERE username=?", fUsername) > 0) {
                throw new BizException("登录账号「" + fUsername + "」已存在");
            }
            int newId = insert(c, "INSERT INTO sys_user (username, password, real_name, role, status, staff_id) VALUES (?,?,?,?,?,?)",
                    fUsername, PasswordUtil.hash(fPassword), fRealName, fRole, status, staffId > 0 ? staffId : null);
            if (staffId > 0) update(c, "UPDATE staff SET user_id=? WHERE id=?", newId, staffId);
            ctx.log(c, "账号", "新增", fUsername + "(" + newId + ")", "角色 " + roleLabel(fRole));
            return map("success", true, "id", newId);
        });
        return toJson(r);
    }

    public static String userStatus(Ctx ctx) throws Exception {
        if (!ctx.isAdmin()) return error("仅店长可管理账号");
        int id = pi(ctx.req, "id", 0);
        int status = pi(ctx.req, "status", 1) == 0 ? 0 : 1;
        Object r = tx(c -> {
            Map<String, Object> old = one(c, "SELECT * FROM sys_user WHERE id=? FOR UPDATE", id);
            if (old == null) throw new BizException("账号不存在");
            if (str(old.get("username")).equals(ctx.username) && status == 0) throw new BizException("不能停用当前登录账号");
            update(c, "UPDATE sys_user SET status=? WHERE id=?", status, id);
            ctx.log(c, "账号", status == 1 ? "启用" : "停用", str(old.get("username")) + "(" + id + ")", "");
            return map("success", true, "status", status);
        });
        return toJson(r);
    }

    public static String resetPassword(Ctx ctx) throws Exception {
        if (!ctx.isAdmin()) return error("仅店长可重置密码");
        int id = pi(ctx.req, "id", 0);
        String pwd = p(ctx.req, "password");
        if (pwd.isEmpty()) pwd = "123456";
        final String np = pwd;
        if (np.length() < 6) return error("密码至少 6 位");
        Object r = tx(c -> {
            Map<String, Object> old = one(c, "SELECT * FROM sys_user WHERE id=? FOR UPDATE", id);
            if (old == null) throw new BizException("账号不存在");
            update(c, "UPDATE sys_user SET password=? WHERE id=?", PasswordUtil.hash(np), id);
            ctx.log(c, "账号", "重置密码", str(old.get("username")) + "(" + id + ")", "");
            return map("success", true);
        });
        return toJson(r);
    }

    // ==================== 员工主档 ====================
    public static String staffs(Ctx ctx) throws Exception {
        String kw = p(ctx.req, "keyword").trim();
        try (Connection c = com.gym.util.DBUtil.getConnection()) {
            List<Map<String, Object>> rows = list(c, "SELECT * FROM staff ORDER BY FIELD(position,'店长','前台','教练','会籍','保洁'), status DESC, name ASC");
            // 今日排班状态：只取当天记录，未来日期的排班不影响当前状态
            Map<Integer, Map<String, Object>> todayShift = new java.util.HashMap<Integer, Map<String, Object>>();
            for (Map<String, Object> ws : list(c, "SELECT * FROM work_shift WHERE shift_date=? AND staff_id IS NOT NULL ORDER BY id ASC", today())) {
                todayShift.put(intv(ws.get("staffId")), ws);
            }
            for (Map<String, Object> s : rows) {
                Map<String, Object> ws = todayShift.get(intv(s.get("id")));
                s.put("todayStatus", ws == null ? "在岗" : normShiftStatus(str(ws.get("status"))));
                s.put("todayStart", ws == null ? "" : hhmm(ws.get("startTime")));
                s.put("todayEnd", ws == null ? "" : hhmm(ws.get("endTime")));
            }
            if (kw.isEmpty()) return toJson(rows);
            List<Map<String, Object>> hit = new ArrayList<Map<String, Object>>();
            for (Map<String, Object> s : rows) {
                String text = str(s.get("name")) + " " + str(s.get("position")) + " " + str(s.get("phone"))
                        + " " + (intv(s.get("status")) != 0 ? "在职" : "离职") + " " + str(s.get("todayStatus"));
                if (text.contains(kw)) hit.add(s);
            }
            return toJson(hit);
        }
    }

    // 员工排班记录（用于员工管理中的排班弹窗）
    public static String staffSchedules(Ctx ctx) throws Exception {
        int staffId = pi(ctx.req, "staffId", 0);
        if (staffId <= 0) return error("参数错误");
        try (Connection c = com.gym.util.DBUtil.getConnection()) {
            List<Map<String, Object>> rows = list(c, "SELECT * FROM work_shift WHERE staff_id=? ORDER BY shift_date DESC, start_time ASC LIMIT 30", staffId);
            for (Map<String, Object> ws : rows) {
                ws.put("shiftDate", ds(ws.get("shiftDate")));
                ws.put("startTime", hhmm(ws.get("startTime")));
                ws.put("endTime", hhmm(ws.get("endTime")));
                ws.put("status", normShiftStatus(str(ws.get("status"))));
            }
            return toJson(rows);
        }
    }

    // 每日排班汇总：按日期查看所有在职员工当天的排班安排（未来日期只展示已排班次，不影响今天状态）
    public static String staffDailySummary(Ctx ctx) throws Exception {
        String date = p(ctx.req, "date");
        if (!date.matches("\\d{4}-\\d{2}-\\d{2}")) date = today();
        final String d = date;
        try (Connection c = com.gym.util.DBUtil.getConnection()) {
            List<Map<String, Object>> staff = list(c, "SELECT * FROM staff ORDER BY FIELD(position,'店长','前台','教练','会籍','保洁'), status DESC, name ASC");
            List<Map<String, Object>> shifts = list(c, "SELECT * FROM work_shift WHERE shift_date=? ORDER BY start_time ASC, id ASC", d);
            Map<Integer, Boolean> staffIds = new java.util.HashMap<Integer, Boolean>();
            for (Map<String, Object> s : staff) staffIds.put(intv(s.get("id")), true);
            Map<Integer, Map<String, Object>> byStaff = new java.util.HashMap<Integer, Map<String, Object>>();
            List<Map<String, Object>> orphans = new ArrayList<Map<String, Object>>();
            for (Map<String, Object> ws : shifts) {
                int sid = intv(ws.get("staffId"));
                if (sid > 0 && staffIds.containsKey(sid)) byStaff.put(sid, ws);
                else orphans.add(ws);
            }
            boolean isToday = d.equals(today());
            List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
            int on = 0, off = 0, rest = 0, none = 0;
            for (Map<String, Object> s : staff) {
                int sid = intv(s.get("id"));
                Map<String, Object> ws = byStaff.get(sid);
                // 离职且当天没有排班的员工不纳入汇总
                if (intv(s.get("status")) == 0 && ws == null) continue;
                String st = ws != null ? normShiftStatus(str(ws.get("status"))) : (isToday ? "在岗" : "未排班");
                if ("在岗".equals(st)) on++;
                else if ("下班".equals(st)) off++;
                else if ("休息".equals(st)) rest++;
                else none++;
                rows.add(map(
                        "staffId", sid,
                        "name", str(s.get("name")),
                        "position", str(s.get("position")),
                        "phone", str(s.get("phone")),
                        "active", intv(s.get("status")) != 0,
                        "scheduled", ws != null,
                        "shiftId", ws == null ? 0 : intv(ws.get("id")),
                        "status", st,
                        "startTime", ws == null ? "" : hhmm(ws.get("startTime")),
                        "endTime", ws == null ? "" : hhmm(ws.get("endTime")),
                        "remark", ws == null ? "" : str(ws.get("remark")),
                        "unmatched", false));
            }
            for (Map<String, Object> ws : orphans) {
                String st = normShiftStatus(str(ws.get("status")));
                if ("在岗".equals(st)) on++;
                else if ("下班".equals(st)) off++;
                else if ("休息".equals(st)) rest++;
                rows.add(map(
                        "staffId", 0,
                        "name", str(ws.get("staffName")),
                        "position", str(ws.get("position")),
                        "phone", "",
                        "active", true,
                        "scheduled", true,
                        "shiftId", intv(ws.get("id")),
                        "status", st,
                        "startTime", hhmm(ws.get("startTime")),
                        "endTime", hhmm(ws.get("endTime")),
                        "remark", str(ws.get("remark")),
                        "unmatched", true));
            }
            // 按 在岗 → 下班 → 休息 → 未排班 分组，同组保持员工原顺序
            final List<String> order = Arrays.asList("在岗", "下班", "休息", "未排班");
            java.util.Collections.sort(rows, new java.util.Comparator<Map<String, Object>>() {
                public int compare(Map<String, Object> a, Map<String, Object> b) {
                    int ia = order.indexOf(str(a.get("status")));
                    int ib = order.indexOf(str(b.get("status")));
                    if (ia < 0) ia = 99;
                    if (ib < 0) ib = 99;
                    return ia - ib;
                }
            });
            Map<String, Object> result = map(
                    "date", d,
                    "today", today(),
                    "isToday", isToday,
                    "total", rows.size(),
                    "counts", map("on", on, "off", off, "rest", rest, "none", none),
                    "rows", rows);
            return toJson(result);
        }
    }

    // 按日期排班：同一员工同一天已排则更新；未来日期保存后只在当天生效
    public static String saveStaffSchedule(Ctx ctx) throws Exception {
        if (!ctx.can("admin", "staff")) return error("当前账号无维护员工权限");
        int staffId = pi(ctx.req, "staffId", 0);
        String shiftDate = p(ctx.req, "shiftDate");
        String startTime = p(ctx.req, "startTime");
        String endTime = p(ctx.req, "endTime");
        String status = normShiftStatus(p(ctx.req, "status"));
        String remark = p(ctx.req, "remark");
        if (staffId <= 0) return error("请选择员工");
        if (!shiftDate.matches("\\d{4}-\\d{2}-\\d{2}")) return error("请选择排班日期");
        if (startTime.isEmpty()) startTime = "09:00";
        if (endTime.isEmpty()) endTime = "18:00";
        if (!startTime.matches("\\d{2}:\\d{2}") || !endTime.matches("\\d{2}:\\d{2}")) return error("请填写正确的班次时间");
        if (startTime.compareTo(endTime) >= 0) return error("结束时间需晚于开始时间");
        final String d = shiftDate, st = startTime, et = endTime, ss = status, rm = remark;
        Object r = tx(c -> {
            Map<String, Object> staff = one(c, "SELECT * FROM staff WHERE id=? FOR UPDATE", staffId);
            if (staff == null) throw new BizException("员工不存在");
            String name = str(staff.get("name")), pos = str(staff.get("position"));
            Map<String, Object> ex = one(c, "SELECT * FROM work_shift WHERE staff_id=? AND shift_date=? ORDER BY id DESC LIMIT 1", staffId, d);
            if (ex != null) {
                update(c, "UPDATE work_shift SET staff_name=?, position=?, start_time=?, end_time=?, status=?, remark=? WHERE id=?",
                        name, pos, st, et, ss, rm, intv(ex.get("id")));
            } else {
                insert(c, "INSERT INTO work_shift (staff_name, position, shift_date, start_time, end_time, status, remark, staff_id) VALUES (?,?,?,?,?,?,?,?)",
                        name, pos, d, st, et, ss, rm, staffId);
            }
            ctx.log(c, "员工", "排班", name + "(" + staffId + ")", d + " " + st + "-" + et + " " + ss + (d.compareTo(today()) > 0 ? "（未来日期，当天生效）" : ""));
            return map("success", true);
        });
        return toJson(r);
    }

    // 修改今日状态（在岗 / 下班 / 休息）
    public static String setStaffStatus(Ctx ctx) throws Exception {
        if (!ctx.can("admin", "staff")) return error("当前账号无维护员工权限");
        int staffId = pi(ctx.req, "staffId", 0);
        String status = normShiftStatus(p(ctx.req, "status"));
        if (staffId <= 0) return error("请选择员工");
        final String ss = status;
        Object r = tx(c -> {
            Map<String, Object> staff = one(c, "SELECT * FROM staff WHERE id=? FOR UPDATE", staffId);
            if (staff == null) throw new BizException("员工不存在");
            String name = str(staff.get("name")), pos = str(staff.get("position"));
            String today = today();
            Map<String, Object> ex = one(c, "SELECT * FROM work_shift WHERE staff_id=? AND shift_date=? ORDER BY id DESC LIMIT 1", staffId, today);
            if (ex != null) {
                update(c, "UPDATE work_shift SET status=? WHERE id=?", ss, intv(ex.get("id")));
            } else {
                insert(c, "INSERT INTO work_shift (staff_name, position, shift_date, start_time, end_time, status, remark, staff_id) VALUES (?,?,?,?,?,?,?,?)",
                        name, pos, today, "09:00", "18:00", ss, "状态调整", staffId);
            }
            ctx.log(c, "员工", "状态", name + "(" + staffId + ")", "今日状态改为 " + ss);
            return map("success", true);
        });
        return toJson(r);
    }

    public static String deleteStaffSchedule(Ctx ctx) throws Exception {
        if (!ctx.can("admin", "staff")) return error("当前账号无维护员工权限");
        int id = pi(ctx.req, "id", 0);
        if (id <= 0) return error("参数错误");
        Object r = tx(c -> {
            Map<String, Object> old = one(c, "SELECT * FROM work_shift WHERE id=? FOR UPDATE", id);
            if (old == null) throw new BizException("排班记录不存在");
            update(c, "DELETE FROM work_shift WHERE id=?", id);
            ctx.log(c, "员工", "删除排班", str(old.get("staffName")) + "(" + intv(old.get("staffId")) + ")", ds(old.get("shiftDate")) + " " + str(old.get("status")));
            return map("success", true);
        });
        return toJson(r);
    }

    // 批量管理：批量排班 / 批量改今日状态 / 批量调整在职状态 / 批量删除
    public static String batchStaff(Ctx ctx) throws Exception {
        if (!ctx.can("admin", "staff")) return error("当前账号无维护员工权限");
        String action = p(ctx.req, "action");
        String idsRaw = p(ctx.req, "staffIds");
        final List<Integer> ids = new ArrayList<Integer>();
        if (!idsRaw.isEmpty()) {
            for (String part : idsRaw.split(",")) {
                String t = part.trim();
                if (!t.matches("\\d+")) continue;
                int v = Integer.parseInt(t);
                if (v > 0 && !ids.contains(v)) ids.add(v);
            }
        }
        if (ids.isEmpty()) return error("请先选择员工");
        if (ids.size() > 200) return error("一次最多操作 200 名员工");

        if ("schedule".equals(action)) {
            String shiftDate = p(ctx.req, "shiftDate");
            String startTime = p(ctx.req, "startTime");
            String endTime = p(ctx.req, "endTime");
            String status = normShiftStatus(p(ctx.req, "status"));
            String remark = p(ctx.req, "remark");
            if (!shiftDate.matches("\\d{4}-\\d{2}-\\d{2}")) return error("请选择排班日期");
            if (startTime.isEmpty()) startTime = "09:00";
            if (endTime.isEmpty()) endTime = "18:00";
            if (!startTime.matches("\\d{2}:\\d{2}") || !endTime.matches("\\d{2}:\\d{2}")) return error("请填写正确的班次时间");
            if (startTime.compareTo(endTime) >= 0) return error("结束时间需晚于开始时间");
            final String d = shiftDate, st = startTime, et = endTime, ss = status, rm = remark;
            final boolean future = d.compareTo(today()) > 0;
            Object r = tx(c -> {
                List<String> names = new ArrayList<String>();
                for (Integer id : ids) {
                    Map<String, Object> staff = one(c, "SELECT * FROM staff WHERE id=? FOR UPDATE", id);
                    if (staff == null) throw new BizException("员工不存在（ID " + id + "）");
                    String name = str(staff.get("name")), pos = str(staff.get("position"));
                    names.add(name);
                    Map<String, Object> ex = one(c, "SELECT * FROM work_shift WHERE staff_id=? AND shift_date=? ORDER BY id DESC LIMIT 1", id, d);
                    if (ex != null) {
                        update(c, "UPDATE work_shift SET staff_name=?, position=?, start_time=?, end_time=?, status=?, remark=? WHERE id=?",
                                name, pos, st, et, ss, rm, intv(ex.get("id")));
                    } else {
                        insert(c, "INSERT INTO work_shift (staff_name, position, shift_date, start_time, end_time, status, remark, staff_id) VALUES (?,?,?,?,?,?,?,?)",
                                name, pos, d, st, et, ss, rm, id);
                    }
                }
                ctx.log(c, "员工", "批量排班", batchNames(names), d + " " + st + "-" + et + " " + ss
                        + (future ? "（未来日期，当天生效）" : "") + "，共 " + names.size() + " 人");
                return map("success", true, "count", names.size(), "future", future);
            });
            return toJson(r);
        }

        if ("status".equals(action)) {
            final String ss = normShiftStatus(p(ctx.req, "status"));
            Object r = tx(c -> {
                List<String> names = new ArrayList<String>();
                String today = today();
                for (Integer id : ids) {
                    Map<String, Object> staff = one(c, "SELECT * FROM staff WHERE id=? FOR UPDATE", id);
                    if (staff == null) throw new BizException("员工不存在（ID " + id + "）");
                    String name = str(staff.get("name")), pos = str(staff.get("position"));
                    names.add(name);
                    Map<String, Object> ex = one(c, "SELECT * FROM work_shift WHERE staff_id=? AND shift_date=? ORDER BY id DESC LIMIT 1", id, today);
                    if (ex != null) {
                        update(c, "UPDATE work_shift SET status=? WHERE id=?", ss, intv(ex.get("id")));
                    } else {
                        insert(c, "INSERT INTO work_shift (staff_name, position, shift_date, start_time, end_time, status, remark, staff_id) VALUES (?,?,?,?,?,?,?,?)",
                                name, pos, today, "09:00", "18:00", ss, "批量状态调整", id);
                    }
                }
                ctx.log(c, "员工", "批量状态", batchNames(names), "今日状态改为 " + ss + "，共 " + names.size() + " 人");
                return map("success", true, "count", names.size());
            });
            return toJson(r);
        }

        if ("enable".equals(action) || "disable".equals(action)) {
            final int st = "enable".equals(action) ? 1 : 0;
            Object r = tx(c -> {
                List<String> names = new ArrayList<String>();
                for (Integer id : ids) {
                    Map<String, Object> staff = one(c, "SELECT * FROM staff WHERE id=? FOR UPDATE", id);
                    if (staff == null) throw new BizException("员工不存在（ID " + id + "）");
                    names.add(str(staff.get("name")));
                    update(c, "UPDATE staff SET status=? WHERE id=?", st, id);
                }
                ctx.log(c, "员工", "批量在职状态", batchNames(names), "设为" + (st == 1 ? "在职" : "离职") + "，共 " + names.size() + " 人");
                return map("success", true, "count", names.size());
            });
            return toJson(r);
        }

        if ("delete".equals(action)) {
            Object r = tx(c -> {
                List<String> names = new ArrayList<String>();
                List<String> blocked = new ArrayList<String>();
                for (Integer id : ids) {
                    Map<String, Object> staff = one(c, "SELECT * FROM staff WHERE id=? FOR UPDATE", id);
                    if (staff == null) throw new BizException("员工不存在（ID " + id + "）");
                    String name = str(staff.get("name"));
                    if (integer(c, "SELECT COUNT(*) FROM sys_user WHERE staff_id=?", id) > 0) {
                        blocked.add(name);
                    } else {
                        names.add(name);
                    }
                }
                if (!blocked.isEmpty()) {
                    throw new BizException("以下员工已关联登录账号，请先在员工账号中解除关联：" + joinStr(blocked));
                }
                for (Integer id : ids) {
                    update(c, "UPDATE work_shift SET staff_id=NULL WHERE staff_id=?", id);
                    update(c, "DELETE FROM staff WHERE id=?", id);
                }
                ctx.log(c, "员工", "批量删除", batchNames(names), "共 " + names.size() + " 人");
                return map("success", true, "count", names.size());
            });
            return toJson(r);
        }

        return error("不支持的批量操作");
    }

    private static String batchNames(List<String> names) {
        int limit = Math.min(names.size(), 5);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < limit; i++) {
            if (i > 0) sb.append("、");
            sb.append(names.get(i));
        }
        if (names.size() > limit) sb.append("等");
        sb.append("(").append(names.size()).append("人)");
        return sb.toString();
    }

    private static String joinStr(List<String> list) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append("、");
            sb.append(list.get(i));
        }
        return sb.toString();
    }

    private static String normShiftStatus(String s) {
        if ("休息".equals(s)) return "休息";
        if ("下班".equals(s) || "已下班".equals(s)) return "下班";
        return "在岗";
    }

    private static String hhmm(Object o) {
        String t = str(o);
        return t.length() >= 5 ? t.substring(0, 5) : t;
    }

    public static String deleteStaff(Ctx ctx) throws Exception {
        if (!ctx.can("admin", "staff")) return error("当前账号无维护员工权限");
        int id = pi(ctx.req, "id", 0);
        if (id <= 0) return error("参数错误");
        Object r = tx(c -> {
            Map<String, Object> old = one(c, "SELECT * FROM staff WHERE id=? FOR UPDATE", id);
            if (old == null) throw new BizException("员工不存在");
            if (integer(c, "SELECT COUNT(*) FROM sys_user WHERE staff_id=?", id) > 0) {
                throw new BizException("该员工已关联登录账号，请先在员工账号中解除关联");
            }
            update(c, "UPDATE work_shift SET staff_id=NULL WHERE staff_id=?", id);
            update(c, "DELETE FROM staff WHERE id=?", id);
            ctx.log(c, "员工", "删除", str(old.get("name")) + "(" + id + ")", "岗位 " + str(old.get("position")));
            return map("success", true);
        });
        return toJson(r);
    }

    public static String saveStaff(Ctx ctx) throws Exception {
        if (!ctx.can("admin", "staff")) return error("当前账号无维护员工权限");
        int id = pi(ctx.req, "id", 0);
        String name = p(ctx.req, "name");
        String position = p(ctx.req, "position");
        String phone = p(ctx.req, "phone");
        int status = pi(ctx.req, "status", 1) == 0 ? 0 : 1;
        if (name.isEmpty()) return error("请填写员工姓名");
        if (position.isEmpty()) position = "教练";
        final String pos = position;
        Object r = tx(c -> {
            if (id > 0) {
                Map<String, Object> old = one(c, "SELECT * FROM staff WHERE id=? FOR UPDATE", id);
                if (old == null) throw new BizException("员工不存在");
                if (integer(c, "SELECT COUNT(*) FROM staff WHERE name=? AND position=? AND id<>?", name, pos, id) > 0) throw new BizException("同岗位已存在同名员工");
                update(c, "UPDATE staff SET name=?, position=?, phone=?, status=? WHERE id=?", name, pos, phone, status, id);
                ctx.log(c, "员工", "编辑", name + "(" + id + ")", "岗位 " + pos);
                return map("success", true, "id", id);
            }
            if (integer(c, "SELECT COUNT(*) FROM staff WHERE name=? AND position=?", name, pos) > 0) throw new BizException("同岗位已存在同名员工");
            int nid = insert(c, "INSERT INTO staff (name, position, phone, status) VALUES (?,?,?,?)", name, pos, phone, status);
            ctx.log(c, "员工", "新增", name + "(" + nid + ")", "岗位 " + pos);
            return map("success", true, "id", nid);
        });
        return toJson(r);
    }

    // ==================== 优惠券 ====================
    public static String coupons(Ctx ctx) throws Exception {
        try (Connection c = com.gym.util.DBUtil.getConnection()) {
            List<Map<String, Object>> rows = list(c, "SELECT * FROM coupon ORDER BY status DESC, id DESC");
            String today = today();
            for (Map<String, Object> cp : rows) {
                cp.put("validFrom", ds(cp.get("validFrom")));
                cp.put("validTo", ds(cp.get("validTo")));
                String state = "启用中";
                if (intv(cp.get("status")) != 1) state = "已停用";
                else if (!ds(cp.get("validTo")).isEmpty() && today.compareTo(ds(cp.get("validTo"))) > 0) state = "已过期";
                else if (!ds(cp.get("validFrom")).isEmpty() && today.compareTo(ds(cp.get("validFrom"))) < 0) state = "未开始";
                else if (intv(cp.get("usedQty")) >= intv(cp.get("totalQty"))) state = "已领完";
                cp.put("state", state);
                cp.put("typeLabel", "折扣".equals(str(cp.get("type"))) ? (dec(cp.get("value")).stripTrailingZeros().toPlainString() + " 折") : ("减 ¥" + dec(cp.get("value")).toPlainString()));
            }
            return toJson(rows);
        }
    }

    public static String saveCoupon(Ctx ctx) throws Exception {
        if (!ctx.isAdmin()) return error("仅店长可管理优惠券");
        int id = pi(ctx.req, "id", 0);
        String code = p(ctx.req, "code").toUpperCase();
        String name = p(ctx.req, "name");
        String type = p(ctx.req, "type");
        BigDecimal value = pbd(ctx.req, "value", BigDecimal.ZERO);
        BigDecimal minAmount = pbd(ctx.req, "minAmount", BigDecimal.ZERO);
        String validFrom = p(ctx.req, "validFrom");
        String validTo = p(ctx.req, "validTo");
        int totalQty = pi(ctx.req, "totalQty", 100);
        int status = pi(ctx.req, "status", 1) == 0 ? 0 : 1;
        if (code.isEmpty() || !code.matches("[A-Z0-9_-]{2,30}")) return error("券码需为 2-30 位字母、数字、下划线或减号");
        if (name.isEmpty()) name = code;
        if (!"满减".equals(type) && !"折扣".equals(type)) return error("券类型仅支持满减/折扣");
        if ("满减".equals(type) && value.compareTo(BigDecimal.ZERO) <= 0) return error("满减金额必须大于 0");
        if ("折扣".equals(type) && (value.compareTo(BigDecimal.ZERO) <= 0 || value.compareTo(new BigDecimal("10")) >= 0)) return error("折扣需在 0~10 之间，例如 8.8 表示 8.8 折");
        if (minAmount.compareTo(BigDecimal.ZERO) < 0) return error("最低消费不能为负");
        if (totalQty <= 0) return error("发放数量必须大于 0");
        if (!validFrom.isEmpty() && !validTo.isEmpty() && validFrom.compareTo(validTo) > 0) return error("失效日期不能早于生效日期");
        final String fType = type, fCode = code, fName = name, fFrom = validFrom, fTo = validTo;
        final BigDecimal fVal = value, fMin = minAmount;
        final int fQty = totalQty, fStatus = status;
        Object r = tx(c -> {
            if (id > 0) {
                Map<String, Object> old = one(c, "SELECT * FROM coupon WHERE id=? FOR UPDATE", id);
                if (old == null) throw new BizException("优惠券不存在");
                if (integer(c, "SELECT COUNT(*) FROM coupon WHERE code=? AND id<>?", fCode, id) > 0) throw new BizException("券码「" + fCode + "」已存在");
                update(c, "UPDATE coupon SET code=?, name=?, type=?, value=?, min_amount=?, valid_from=?, valid_to=?, total_qty=?, status=? WHERE id=?",
                        fCode, fName, fType, fVal, fMin, fFrom.isEmpty() ? null : fFrom, fTo.isEmpty() ? null : fTo, fQty, fStatus, id);
                ctx.log(c, "优惠券", "编辑", fCode, fName + " " + fType + " " + fVal.toPlainString());
                return map("success", true, "id", id);
            }
            if (integer(c, "SELECT COUNT(*) FROM coupon WHERE code=?", fCode) > 0) throw new BizException("券码「" + fCode + "」已存在");
            int nid = insert(c, "INSERT INTO coupon (code, name, type, value, min_amount, valid_from, valid_to, total_qty, used_qty, status) VALUES (?,?,?,?,?,?,?,?,0,?)",
                    fCode, fName, fType, fVal, fMin, fFrom.isEmpty() ? null : fFrom, fTo.isEmpty() ? null : fTo, fQty, fStatus);
            ctx.log(c, "优惠券", "新增", fCode, fName + " " + fType + " " + fVal.toPlainString());
            return map("success", true, "id", nid);
        });
        return toJson(r);
    }

    public static String couponStatus(Ctx ctx) throws Exception {
        if (!ctx.isAdmin()) return error("仅店长可管理优惠券");
        int id = pi(ctx.req, "id", 0);
        int status = pi(ctx.req, "status", 1) == 0 ? 0 : 1;
        Object r = tx(c -> {
            Map<String, Object> old = one(c, "SELECT * FROM coupon WHERE id=? FOR UPDATE", id);
            if (old == null) throw new BizException("优惠券不存在");
            update(c, "UPDATE coupon SET status=? WHERE id=?", status, id);
            ctx.log(c, "优惠券", status == 1 ? "启用" : "停用", str(old.get("code")), "");
            return map("success", true, "status", status);
        });
        return toJson(r);
    }

    // ==================== 库存 ====================
    public static String adjustStock(Ctx ctx) throws Exception {
        if (!ctx.can("admin", "staff")) return error("当前账号无库存调整权限");
        int productId = pi(ctx.req, "productId", 0);
        String type = p(ctx.req, "type");
        int qty = pi(ctx.req, "qty", -1);
        String remark = p(ctx.req, "remark");
        if (qty < 0) return error("请填写正确的数量");
        if (!"入库".equals(type) && !"出库".equals(type) && !"报损".equals(type) && !"盘点".equals(type)) return error("不支持的库存操作");
        final String fType = type;
        Object r = tx(c -> {
            Map<String, Object> prod = one(c, "SELECT * FROM product WHERE id=? FOR UPDATE", productId);
            if (prod == null) throw new BizException("商品不存在");
            int oldStock = intv(prod.get("stock"));
            int newStock;
            if ("入库".equals(fType)) newStock = oldStock + qty;
            else if ("盘点".equals(fType)) newStock = qty;
            else {
                if (oldStock < qty) throw new BizException("库存不足：当前 " + oldStock + "，无法" + fType + " " + qty);
                newStock = oldStock - qty;
            }
            int change = newStock - oldStock;
            update(c, "UPDATE product SET stock=? WHERE id=?", newStock, productId);
            insert(c, "INSERT INTO stock_record (product_id, product_name, type, change_qty, stock_after, operator, remark) VALUES (?,?,?,?,?,?,?)",
                    productId, str(prod.get("name")), fType, change, newStock, ctx.operator, remark);
            ctx.log(c, "库存", fType, str(prod.get("name")) + "(" + productId + ")", fType + " " + qty + "，库存 " + oldStock + " → " + newStock + (remark.isEmpty() ? "" : " " + remark));
            return map("success", true, "stock", newStock, "change", change);
        });
        return toJson(r);
    }

    public static String stockRecords(Ctx ctx) throws Exception {
        int productId = pi(ctx.req, "productId", 0);
        int limit = pi(ctx.req, "limit", 100);
        if (limit <= 0 || limit > 300) limit = 100;
        try (Connection c = com.gym.util.DBUtil.getConnection()) {
            if (productId > 0) return toJson(list(c, "SELECT * FROM stock_record WHERE product_id=? ORDER BY id DESC LIMIT ?", productId, limit));
            return toJson(list(c, "SELECT * FROM stock_record ORDER BY id DESC LIMIT ?", limit));
        }
    }

    // ==================== 操作日志 ====================
    public static String logs(Ctx ctx) throws Exception {
        if (!ctx.isAdmin()) return error("仅店长可查看操作日志");
        String module = p(ctx.req, "module");
        String keyword = p(ctx.req, "keyword");
        int limit = pi(ctx.req, "limit", 100);
        if (limit <= 0 || limit > 300) limit = 100;
        StringBuilder sql = new StringBuilder("SELECT * FROM oper_log WHERE 1=1");
        List<Object> args = new ArrayList<Object>();
        if (!module.isEmpty()) { sql.append(" AND module=?"); args.add(module); }
        if (!keyword.isEmpty()) {
            sql.append(" AND (operator LIKE ? OR action LIKE ? OR target LIKE ? OR detail LIKE ?)");
            String like = "%" + keyword + "%";
            args.add(like); args.add(like); args.add(like); args.add(like);
        }
        sql.append(" ORDER BY id DESC LIMIT ?");
        args.add(limit);
        try (Connection c = com.gym.util.DBUtil.getConnection()) {
            return toJson(list(c, sql.toString(), args.toArray()));
        }
    }
}
