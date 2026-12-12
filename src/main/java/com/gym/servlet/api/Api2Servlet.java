package com.gym.servlet.api;

import com.gym.servlet.api.ApiUtil.Ctx;

import java.io.IOException;
import java.io.PrintWriter;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * 升级版业务接口（/api2/*）：会员多卡、储值、退款、收银库存、CRM、报表、交班、后台账号等
 */
@WebServlet("/api2/*")
public class Api2Servlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        dispatch(request, response, false);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        dispatch(request, response, true);
    }

    private void dispatch(HttpServletRequest request, HttpServletResponse response, boolean post) throws IOException {
        request.setCharacterEncoding("UTF-8");
        response.setContentType("application/json;charset=UTF-8");
        response.setCharacterEncoding("UTF-8");
        PrintWriter out = response.getWriter();
        String path = request.getPathInfo();
        if (path == null) path = "";
        Ctx ctx = new Ctx(request, out);
        if (ctx.username == null || ctx.username.trim().isEmpty()) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            out.print("{\"success\":false,\"error\":\"未登录或登录已过期，请重新登录\",\"unauthorized\":true}");
            return;
        }
        try {
            String result;
            if (!post) {
                if ("/overview".equals(path)) result = ReportApi.overview(ctx);
                else if ("/members".equals(path)) result = MemberApi.listMembers(ctx);
                else if ("/member/profile".equals(path)) result = MemberApi.profile(ctx);
                else if ("/products".equals(path)) result = AdminApi.products(ctx);
                else if ("/staffs".equals(path)) result = AdminApi.staffs(ctx);
                else if ("/staff/schedules".equals(path)) result = AdminApi.staffSchedules(ctx);
                else if ("/staff/schedule/summary".equals(path)) result = AdminApi.staffDailySummary(ctx);
                else if ("/users".equals(path)) result = AdminApi.users(ctx);
                else if ("/coupons".equals(path)) result = AdminApi.coupons(ctx);
                else if ("/logs".equals(path)) result = AdminApi.logs(ctx);
                else if ("/stock/records".equals(path)) result = AdminApi.stockRecords(ctx);
                else if ("/leads".equals(path)) result = CrmApi.listLeads(ctx);
                else if ("/lead/follows".equals(path)) result = CrmApi.follows(ctx);
                else if ("/report".equals(path)) result = ReportApi.report(ctx);
                else if ("/handover/preview".equals(path)) result = ReportApi.handoverPreview(ctx);
                else if ("/handover/list".equals(path)) result = ReportApi.handoverList(ctx);
                else result = ApiUtil.error("未知API路径");
            } else {
                if ("/member/save".equals(path)) result = MemberApi.saveMember(ctx);
                else if ("/member/delete".equals(path)) result = MemberApi.deleteMember(ctx);
                else if ("/member/renew".equals(path)) result = MemberApi.renew(ctx);
                else if ("/member/recharge".equals(path)) result = MemberApi.recharge(ctx);
                else if ("/card/freeze".equals(path)) result = MemberApi.freezeCard(ctx);
                else if ("/card/transfer".equals(path)) result = MemberApi.transferCard(ctx);
                else if ("/card/refund".equals(path)) result = MemberApi.refundCard(ctx);
                else if ("/checkin/member".equals(path)) result = MemberApi.checkinMember(ctx);
                else if ("/member/measure/add".equals(path)) result = MemberApi.addMeasure(ctx);
                else if ("/member/follow/add".equals(path)) result = MemberApi.addMemberFollow(ctx);
                else if ("/orders/checkout".equals(path)) result = OrderApi.checkout(ctx);
                else if ("/orders/refund".equals(path)) result = OrderApi.refundOrder(ctx);
                else if ("/lead/save".equals(path)) result = CrmApi.save(ctx);
                else if ("/lead/follow".equals(path)) result = CrmApi.addFollow(ctx);
                else if ("/lead/status".equals(path)) result = CrmApi.setStatus(ctx);
                else if ("/lead/convert".equals(path)) result = CrmApi.convert(ctx);
                else if ("/lead/delete".equals(path)) result = CrmApi.delete(ctx);
                else if ("/user/save".equals(path)) result = AdminApi.saveUser(ctx);
                else if ("/user/status".equals(path)) result = AdminApi.userStatus(ctx);
                else if ("/user/reset".equals(path)) result = AdminApi.resetPassword(ctx);
                else if ("/staff/save".equals(path)) result = AdminApi.saveStaff(ctx);
                else if ("/staff/delete".equals(path)) result = AdminApi.deleteStaff(ctx);
                else if ("/staff/schedule".equals(path)) result = AdminApi.saveStaffSchedule(ctx);
                else if ("/staff/status".equals(path)) result = AdminApi.setStaffStatus(ctx);
                else if ("/staff/schedule/delete".equals(path)) result = AdminApi.deleteStaffSchedule(ctx);
                else if ("/staff/batch".equals(path)) result = AdminApi.batchStaff(ctx);
                else if ("/coupon/save".equals(path)) result = AdminApi.saveCoupon(ctx);
                else if ("/coupon/status".equals(path)) result = AdminApi.couponStatus(ctx);
                else if ("/stock/adjust".equals(path)) result = AdminApi.adjustStock(ctx);
                else result = ApiUtil.error("未知API路径");
            }
            out.print(result);
        } catch (ApiUtil.BizException e) {
            out.print(ApiUtil.error(e.getMessage()));
        } catch (Exception e) {
            e.printStackTrace();
            out.print(ApiUtil.error("系统错误：" + e.getMessage()));
        }
    }
}
