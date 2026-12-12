package com.gym.servlet.api;

import com.gym.util.DBUtil;

import javax.servlet.http.HttpServletRequest;
import java.io.PrintWriter;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 新接口层公共工具：参数解析、统一 JSON 序列化、JDBC 查询/事务、操作日志
 */
public class ApiUtil {

    /** 业务异常：抛出后回滚事务，并把 message 作为 error 返回给前端 */
    public static class BizException extends RuntimeException {
        private static final long serialVersionUID = 1L;
        public BizException(String message) { super(message); }
    }

    /** 单次请求上下文 */
    public static class Ctx {
        public HttpServletRequest req;
        public PrintWriter out;
        public String username;
        public String operator;
        public String role;

        public Ctx(HttpServletRequest req, PrintWriter out) {
            this.req = req;
            this.out = out;
            this.username = str(req.getSession().getAttribute("username"));
            this.operator = str(req.getSession().getAttribute("realName"));
            if (this.operator.isEmpty()) this.operator = this.username;
            this.role = str(req.getSession().getAttribute("role"));
            if (this.role.isEmpty()) this.role = "staff";
        }

        public boolean can(String... roles) {
            for (String r : roles) if (r.equals(this.role)) return true;
            return false;
        }

        public boolean isAdmin() { return "admin".equals(role); }

        /** 写操作日志（在事务连接中执行，与业务同提交） */
        public void log(Connection c, String module, String action, String target, String detail) {
            try {
                update(c, "INSERT INTO oper_log (operator, role, module, action, target, detail) VALUES (?,?,?,?,?,?)",
                        operator, role, module, action, cut(target, 100), cut(detail, 500));
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    // ==================== 参数 ====================
    public static String p(HttpServletRequest r, String name) { return trim(r.getParameter(name)); }

    public static int pi(HttpServletRequest r, String name, int def) {
        try {
            String v = trim(r.getParameter(name));
            if (v.isEmpty()) return def;
            return (int) Math.round(Double.parseDouble(v));
        } catch (Exception e) { return def; }
    }

    public static double pd(HttpServletRequest r, String name, double def) {
        try {
            String v = trim(r.getParameter(name));
            if (v.isEmpty()) return def;
            return Double.parseDouble(v);
        } catch (Exception e) { return def; }
    }

    public static BigDecimal pbd(HttpServletRequest r, String name, BigDecimal def) {
        try {
            String v = trim(r.getParameter(name));
            if (v.isEmpty()) return def;
            return new BigDecimal(v);
        } catch (Exception e) { return def; }
    }

    public static String str(Object o) { return o == null ? "" : String.valueOf(o).trim(); }

    public static String trim(String s) { return s == null ? "" : s.trim(); }

    public static String cut(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max);
    }

    // ==================== 响应 ====================
    public static String error(String msg) {
        return "{\"success\":false,\"error\":\"" + esc(msg) + "\"}";
    }

    public static String ok(String extraJsonFields) {
        return "{\"success\":true" + (extraJsonFields == null || extraJsonFields.isEmpty() ? "" : "," + extraJsonFields) + "}";
    }

    public static String esc(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder(s.length() + 16);
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            switch (ch) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (ch < 0x20) sb.append(String.format("\\u%04x", (int) ch));
                    else sb.append(ch);
            }
        }
        return sb.toString();
    }

    /** 通用 JSON 序列化：Map / Iterable / 数组 / 数字 / 布尔 / 日期 / 字符串 */
    public static String toJson(Object o) {
        StringBuilder sb = new StringBuilder(256);
        writeJson(sb, o);
        return sb.toString();
    }

    @SuppressWarnings("unchecked")
    private static void writeJson(StringBuilder sb, Object o) {
        if (o == null) { sb.append("null"); return; }
        if (o instanceof String) { sb.append('"').append(esc((String) o)).append('"'); return; }
        if (o instanceof Boolean) { sb.append(o.toString()); return; }
        if (o instanceof BigDecimal) { sb.append(((BigDecimal) o).toPlainString()); return; }
        if (o instanceof Number) {
            double d = ((Number) o).doubleValue();
            if (d == Math.rint(d) && !(o instanceof Double) && !(o instanceof Float)) sb.append(((Number) o).longValue());
            else {
                String s = String.valueOf(o);
                sb.append(s);
            }
            return;
        }
        if (o instanceof java.sql.Date) { sb.append('"').append(o.toString()).append('"'); return; }
        if (o instanceof Timestamp) {
            sb.append('"').append(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format((Timestamp) o)).append('"');
            return;
        }
        if (o instanceof java.util.Date) {
            sb.append('"').append(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format((java.util.Date) o)).append('"');
            return;
        }
        if (o instanceof Map) {
            sb.append('{');
            boolean first = true;
            for (Map.Entry<?, ?> e : ((Map<?, ?>) o).entrySet()) {
                if (!first) sb.append(',');
                first = false;
                sb.append('"').append(esc(String.valueOf(e.getKey()))).append("\":");
                writeJson(sb, e.getValue());
            }
            sb.append('}');
            return;
        }
        if (o instanceof Iterable) {
            sb.append('[');
            boolean first = true;
            for (Object item : (Iterable<?>) o) {
                if (!first) sb.append(',');
                first = false;
                writeJson(sb, item);
            }
            sb.append(']');
            return;
        }
        if (o instanceof Object[]) {
            sb.append('[');
            Object[] arr = (Object[]) o;
            for (int i = 0; i < arr.length; i++) {
                if (i > 0) sb.append(',');
                writeJson(sb, arr[i]);
            }
            sb.append(']');
            return;
        }
        sb.append('"').append(esc(String.valueOf(o))).append('"');
    }

    /** 构造单条记录（按 add 顺序输出） */
    public static Map<String, Object> map(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        for (int i = 0; i + 1 < kv.length; i += 2) m.put(String.valueOf(kv[i]), kv[i + 1]);
        return m;
    }

    // ==================== JDBC ====================
    private static String toCamel(String col) {
        StringBuilder sb = new StringBuilder();
        boolean up = false;
        for (int i = 0; i < col.length(); i++) {
            char ch = col.charAt(i);
            if (ch == '_') { up = true; continue; }
            sb.append(up ? Character.toUpperCase(ch) : ch);
            up = false;
        }
        return sb.toString();
    }

    private static void bind(PreparedStatement ps, Object[] args) throws SQLException {
        if (args == null) return;
        for (int i = 0; i < args.length; i++) {
            Object a = args[i];
            if (a == null) ps.setNull(i + 1, java.sql.Types.NULL);
            else if (a instanceof Integer) ps.setInt(i + 1, (Integer) a);
            else if (a instanceof Long) ps.setLong(i + 1, (Long) a);
            else if (a instanceof Double) ps.setDouble(i + 1, (Double) a);
            else if (a instanceof BigDecimal) ps.setBigDecimal(i + 1, (BigDecimal) a);
            else if (a instanceof Boolean) ps.setBoolean(i + 1, (Boolean) a);
            else ps.setString(i + 1, String.valueOf(a));
        }
    }

    public static List<Map<String, Object>> list(Connection c, String sql, Object... args) throws SQLException {
        List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, args);
            try (ResultSet rs = ps.executeQuery()) {
                ResultSetMetaData md = rs.getMetaData();
                int n = md.getColumnCount();
                while (rs.next()) {
                    Map<String, Object> row = new LinkedHashMap<String, Object>();
                    for (int i = 1; i <= n; i++) {
                        Object v = rs.getObject(i);
                        row.put(toCamel(md.getColumnLabel(i)), v);
                    }
                    rows.add(row);
                }
            }
        }
        return rows;
    }

    public static Map<String, Object> one(Connection c, String sql, Object... args) throws SQLException {
        List<Map<String, Object>> rows = list(c, sql, args);
        return rows.isEmpty() ? null : rows.get(0);
    }

    public static int update(Connection c, String sql, Object... args) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, args);
            return ps.executeUpdate();
        }
    }

    /** 执行 INSERT 并返回自增主键；无自增返回 0 */
    public static int insert(Connection c, String sql, Object... args) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(ps, args);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) return rs.getInt(1);
            }
        }
        return 0;
    }

    public interface TxWork { Object run(Connection c) throws Exception; }

    /** 事务执行：抛任何异常都回滚（BizException 的消息返回前端） */
    public static Object tx(TxWork work) throws Exception {
        Connection c = DBUtil.getConnection();
        boolean oldAuto = true;
        try {
            oldAuto = c.getAutoCommit();
            c.setAutoCommit(false);
            Object r = work.run(c);
            c.commit();
            return r;
        } catch (Exception e) {
            try { c.rollback(); } catch (Exception ignore) { }
            throw e;
        } finally {
            try { c.setAutoCommit(oldAuto); } catch (Exception ignore) { }
            try { c.close(); } catch (Exception ignore) { }
        }
    }

    /** 单值查询 */
    public static Object scalar(Connection c, String sql, Object... args) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, args);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getObject(1) : null;
            }
        }
    }

    public static double dbl(Connection c, String sql, Object... args) throws SQLException {
        Object o = scalar(c, sql, args);
        if (o == null) return 0d;
        if (o instanceof Number) return ((Number) o).doubleValue();
        try { return Double.parseDouble(String.valueOf(o)); } catch (Exception e) { return 0d; }
    }

    public static int integer(Connection c, String sql, Object... args) throws SQLException {
        Object o = scalar(c, sql, args);
        if (o == null) return 0;
        if (o instanceof Number) return ((Number) o).intValue();
        try { return Integer.parseInt(String.valueOf(o)); } catch (Exception e) { return 0; }
    }

    public static BigDecimal dec(Object o) {
        if (o == null) return BigDecimal.ZERO;
        if (o instanceof BigDecimal) return (BigDecimal) o;
        try { return new BigDecimal(String.valueOf(o)); } catch (Exception e) { return BigDecimal.ZERO; }
    }

    public static int intv(Object o) {
        if (o == null) return 0;
        if (o instanceof Number) return ((Number) o).intValue();
        try { return (int) Math.round(Double.parseDouble(String.valueOf(o))); } catch (Exception e) { return 0; }
    }

    /** 日期列取字符串（yyyy-MM-dd），无值返回空串 */
    public static String ds(Object o) {
        if (o == null) return "";
        if (o instanceof java.sql.Date) return o.toString();
        if (o instanceof Timestamp) return new SimpleDateFormat("yyyy-MM-dd").format((Timestamp) o);
        String s = String.valueOf(o);
        return s.length() > 10 && s.charAt(4) == '-' && s.charAt(7) == '-' ? s.substring(0, 10) : s;
    }

    // ==================== 业务辅助 ====================
    public static String today() {
        return java.time.LocalDate.now().toString();
    }

    public static String now() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date());
    }

    /** 生成订单号：SO + 年月日时分秒 + 3位随机 */
    public static String newOrderNo() {
        SimpleDateFormat f = new SimpleDateFormat("yyyyMMddHHmmss");
        int rnd = 100 + new java.util.Random().nextInt(900);
        return "SO" + f.format(new java.util.Date()) + rnd;
    }
}
