package com.gym.servlet;

import com.gym.model.*;
import com.gym.service.DataService;

import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * API接口Servlet - 处理前端AJAX请求
 * 提供入场核销、零售结算、课程排期、会员/商品/套餐管理、排班等JSON接口
 */
@WebServlet("/api/*")
public class ApiServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        response.setContentType("application/json;charset=UTF-8");
        response.setCharacterEncoding("UTF-8");

        String pathInfo = request.getPathInfo();
        if (pathInfo == null) pathInfo = "";
        PrintWriter out = response.getWriter();

        try {
            if ("/dbstatus".equals(pathInfo)) {
                DataService.checkDbConnection();
                out.print("{\"dbAvailable\":" + DataService.isDbAvailable() + "}");

            } else if ("/dashboard".equals(pathInfo)) {
                out.print(dashboardToJson());

            } else if ("/members".equals(pathInfo)) {
                String keyword = trim(request.getParameter("keyword"));
                List<Member> members = keyword.isEmpty()
                        ? DataService.getMembers() : DataService.searchMembers(keyword);
                out.print(membersToJson(members));

            } else if ("/member/records".equals(pathInfo)) {
                // 会员卡记录：该会员的订单流水 + 入场核销记录
                int memberId = intParam(request, "memberId", 0);
                Member member = DataService.getMemberById(memberId);
                if (member == null) {
                    out.print(error("会员不存在"));
                    return;
                }
                int limit = intParam(request, "limit", 50);
                if (limit <= 0 || limit > 200) limit = 50;
                List<SaleOrder> orders = DataService.getSaleOrdersByMember(memberId, limit);
                List<CheckInRecord> checkIns = DataService.getCheckInsByMember(memberId, limit);
                List<CourseBooking> bookings = DataService.getCourseBookingsByMember(memberId, limit);
                out.print(memberRecordsToJson(member, orders, checkIns, bookings));

            } else if ("/products".equals(pathInfo)) {
                out.print(productsToJson(DataService.getProducts(), false));

            } else if ("/manage/products".equals(pathInfo)) {
                out.print(productsToJson(DataService.getAllProducts(), true));

            } else if ("/packages".equals(pathInfo)) {
                out.print(packagesToJson(DataService.getCardPackages(), false));

            } else if ("/manage/packages".equals(pathInfo)) {
                out.print(packagesToJson(DataService.getAllCardPackages(), true));

            } else if ("/packages/items".equals(pathInfo)) {
                int packageId = intParam(request, "packageId", 0);
                out.print(packageItemsToJson(DataService.getCardPackageItems(packageId)));

            } else if ("/rooms".equals(pathInfo)) {
                out.print(roomsToJson(DataService.getCourseRooms()));

            } else if ("/manage/rooms".equals(pathInfo)) {
                out.print(roomsToJson(DataService.getAllCourseRooms()));

            } else if ("/bookings".equals(pathInfo)) {
                String date = trim(request.getParameter("date"));
                if (date.isEmpty()) {
                    date = LocalDate.now().toString();
                }
                out.print(bookingsToJson(DataService.getCourseBookings(date)));

            } else if ("/bookings/search".equals(pathInfo)) {
                // 课程学员查询：date 为空查全部日期；keyword 模糊匹配课程/教练/场地/学员
                String date = trim(request.getParameter("date"));
                String keyword = trim(request.getParameter("keyword"));
                out.print(bookingsToJson(DataService.searchCourseBookings(date, keyword)));

            } else if ("/bookings/members".equals(pathInfo)) {
                // 会员选课查询：会员资料（含剩余次数）+ 所报课程（多个会员同上一门课按会员归组）
                // keyword 模糊匹配姓名/编号/手机/卡类型/所选课程/教练/场地；cardFilter 按卡类型筛选（次数卡/有剩余/次卡/私教课包）
                String keyword = trim(request.getParameter("keyword"));
                boolean onlyBooked = "1".equals(request.getParameter("onlyBooked"));
                String cardFilter = trim(request.getParameter("cardFilter"));
                out.print(memberBookingsToJson(keyword, onlyBooked, cardFilter));

            } else if ("/checkins/today".equals(pathInfo)) {
                out.print(checkInsToJson(DataService.getTodayCheckIns()));

            } else if ("/checkins".equals(pathInfo)) {
                // 入场核销记录查询：日期范围 + 关键字 + 入场类型
                String startDate = trim(request.getParameter("startDate"));
                String endDate = trim(request.getParameter("endDate"));
                String keyword = trim(request.getParameter("keyword"));
                String entryType = trim(request.getParameter("entryType"));
                int limit = intParam(request, "limit", 500);
                if (limit <= 0 || limit > 1000) limit = 500;

                if (startDate.isEmpty() && endDate.isEmpty()) {
                    startDate = LocalDate.now().toString();
                    endDate = startDate;
                } else if (startDate.isEmpty()) {
                    startDate = endDate;
                } else if (endDate.isEmpty()) {
                    endDate = startDate;
                }
                try {
                    LocalDate start = LocalDate.parse(startDate);
                    LocalDate end = LocalDate.parse(endDate);
                    if (start.isAfter(end)) {
                        String temp = startDate;
                        startDate = endDate;
                        endDate = temp;
                    }
                } catch (Exception e) {
                    out.print(error("日期格式不正确，应为 yyyy-MM-dd"));
                    return;
                }
                out.print(checkInsToJson(DataService.getCheckInRecords(startDate, endDate, keyword, entryType, limit)));

            } else if ("/checkins/pending".equals(pathInfo)) {
                // 今日仍在场（已入场未退场）的记录
                out.print(checkInsToJson(DataService.getPendingCheckIns()));

            } else if ("/checkouts".equals(pathInfo)) {
                // 退场记录查询：按退场日期范围 + 关键字 + 入场类型
                String startDate = trim(request.getParameter("startDate"));
                String endDate = trim(request.getParameter("endDate"));
                String keyword = trim(request.getParameter("keyword"));
                String entryType = trim(request.getParameter("entryType"));
                int limit = intParam(request, "limit", 500);
                if (limit <= 0 || limit > 1000) limit = 500;

                if (startDate.isEmpty() && endDate.isEmpty()) {
                    startDate = LocalDate.now().toString();
                    endDate = startDate;
                } else if (startDate.isEmpty()) {
                    startDate = endDate;
                } else if (endDate.isEmpty()) {
                    endDate = startDate;
                }
                try {
                    LocalDate start = LocalDate.parse(startDate);
                    LocalDate end = LocalDate.parse(endDate);
                    if (start.isAfter(end)) {
                        String temp = startDate;
                        startDate = endDate;
                        endDate = temp;
                    }
                } catch (Exception e) {
                    out.print(error("日期格式不正确，应为 yyyy-MM-dd"));
                    return;
                }
                out.print(checkInsToJson(DataService.getCheckoutRecords(startDate, endDate, keyword, entryType, limit)));

            } else if ("/orders".equals(pathInfo)) {
                String keyword = trim(request.getParameter("keyword"));
                int limit = intParam(request, "limit", 50);
                if (limit <= 0 || limit > 500) limit = 50;
                List<SaleOrder> orders = keyword.isEmpty()
                        ? DataService.getRecentSaleOrders(limit)
                        : DataService.searchSaleOrders(keyword, limit);
                out.print(ordersToJson(orders));

            } else if ("/orders/staffs".equals(pathInfo)) {
                // 订单可关联的员工：仅员工排班中岗位为「教练」或「会籍」的员工，keyword 模糊匹配姓名/岗位
                String keyword = trim(request.getParameter("keyword"));
                out.print(orderStaffsToJson(DataService.getOrderStaffs(keyword)));

            } else if ("/orders/items".equals(pathInfo)) {
                int orderId = intParam(request, "orderId", 0);
                out.print(orderItemsToJson(DataService.getSaleOrderItems(orderId)));

            } else if ("/orders/refund".equals(pathInfo)) {
                // 退款 / 撤销订单
                handleOrderRefund(intParam(request, "orderId", 0), out);

            } else if ("/orders/stats".equals(pathInfo)) {
                // 营收统计：period=day 按日（date=yyyy-MM-dd），period=month 按月（month=yyyy-MM）
                String period = trim(request.getParameter("period"));
                boolean monthly = "month".equals(period);
                String label;
                String month = "";
                String startDate;
                String endDate;
                if (monthly) {
                    String monthParam = trim(request.getParameter("month"));
                    YearMonth ym;
                    try {
                        ym = monthParam.isEmpty() ? YearMonth.now() : YearMonth.parse(monthParam);
                    } catch (Exception e) {
                        out.print(error("月份格式不正确，应为 yyyy-MM"));
                        return;
                    }
                    startDate = ym.atDay(1).toString();
                    endDate = ym.plusMonths(1).atDay(1).toString();
                    label = ym.toString();
                    month = ym.toString();
                } else {
                    period = "day";
                    String dateParam = trim(request.getParameter("date"));
                    LocalDate date;
                    try {
                        date = dateParam.isEmpty() ? LocalDate.now() : LocalDate.parse(dateParam);
                    } catch (Exception e) {
                        out.print(error("日期格式不正确，应为 yyyy-MM-dd"));
                        return;
                    }
                    startDate = date.toString();
                    endDate = date.plusDays(1).toString();
                    label = date.toString();
                }
                RevenueStat summary = DataService.getRevenueSummary(startDate, endDate);
                List<RevenueStat> byType = DataService.getRevenueByType(startDate, endDate);
                List<RevenueStat> byPayMethod = DataService.getRevenueByPayMethod(startDate, endDate);
                List<RevenueStat> days = monthly
                        ? DataService.getRevenueByDay(startDate, endDate) : new ArrayList<RevenueStat>();
                out.print(revenueStatsToJson(period, label, month, summary, byType, byPayMethod, days));

            } else if ("/orders/item-sales".equals(pathInfo)) {
                // 商品 / 套餐（单品）销售统计：按 date=yyyy-MM-dd 与 month=yyyy-MM 统计每个单品的销量与销售额
                // 可选 itemType + itemName 单独筛选某个单品，此时额外返回该单品当月每日明细
                String dateParam = trim(request.getParameter("date"));
                LocalDate date;
                try {
                    date = dateParam.isEmpty() ? LocalDate.now() : LocalDate.parse(dateParam);
                } catch (Exception e) {
                    out.print(error("日期格式不正确，应为 yyyy-MM-dd"));
                    return;
                }
                String monthParam = trim(request.getParameter("month"));
                YearMonth ym;
                try {
                    ym = monthParam.isEmpty() ? YearMonth.from(date) : YearMonth.parse(monthParam);
                } catch (Exception e) {
                    out.print(error("月份格式不正确，应为 yyyy-MM"));
                    return;
                }
                String itemType = trim(request.getParameter("itemType"));
                String itemName = trim(request.getParameter("itemName"));
                if (itemName.isEmpty()) itemType = "";
                String dayStart = date.toString();
                String dayEnd = date.plusDays(1).toString();
                String monthStart = ym.atDay(1).toString();
                String monthEnd = ym.plusMonths(1).atDay(1).toString();
                String rangeStart = dayStart.compareTo(monthStart) < 0 ? dayStart : monthStart;
                String rangeEnd = dayEnd.compareTo(monthEnd) > 0 ? dayEnd : monthEnd;
                List<ItemSalesStat> options = buildItemSalesOptions(DataService.getSoldItems());
                List<ItemSalesStat> items = DataService.getItemSales(dayStart, ym.toString(),
                        rangeStart, rangeEnd, itemType, itemName);
                List<ItemSalesStat> itemDays = itemName.isEmpty() ? new ArrayList<ItemSalesStat>()
                        : DataService.getItemSalesByDay(monthStart, monthEnd, itemType, itemName);
                out.print(itemSalesToJson(dayStart, ym.toString(), itemType, itemName, options, items, itemDays));

            } else if ("/workshifts".equals(pathInfo)) {
                String keyword = trim(request.getParameter("keyword"));
                List<WorkShift> shifts = keyword.isEmpty()
                        ? DataService.getWorkShifts() : DataService.searchWorkShifts(keyword);
                out.print(shiftsToJson(shifts));

            } else {
                out.print("{\"error\":\"未知API路径\"}");
            }
        } catch (Exception e) {
            e.printStackTrace();
            out.print("{\"error\":\"" + escapeJson(e.getMessage()) + "\"}");
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        response.setContentType("application/json;charset=UTF-8");
        response.setCharacterEncoding("UTF-8");

        String pathInfo = request.getPathInfo();
        if (pathInfo == null) pathInfo = "";
        PrintWriter out = response.getWriter();
        String username = (String) request.getSession().getAttribute("username");
        if (username == null || username.trim().isEmpty()) {
            // 未登录不允许调用业务接口
            out.print(error("未登录或登录已过期，请重新登录"));
            return;
        }
        // 业务记录中展示注册姓名，未填写姓名时回退为登录账号
        String operatorName = (String) request.getSession().getAttribute("realName");
        if (operatorName == null || operatorName.trim().isEmpty()) operatorName = username;

        try {
            if ("/checkin/member".equals(pathInfo)) {
                // 会员入场核销
                int memberId = intParam(request, "memberId", 0);
                Member member = DataService.getMemberById(memberId);
                if (member == null) {
                    out.print(error("会员不存在"));
                    return;
                }
                if (trim(member.getCardType()).isEmpty()) {
                    out.print(error("该会员尚未办卡，请先办理会员卡"));
                    return;
                }
                if (!trim(member.getExpireDate()).isEmpty()) {
                    try {
                        LocalDate expire = LocalDate.parse(member.getExpireDate());
                        if (expire.isBefore(LocalDate.now())) {
                            out.print(error("会员卡已过期（" + member.getExpireDate() + "），请先续费"));
                            return;
                        }
                    } catch (Exception ignore) {
                        // 日期格式异常时不阻断核销
                    }
                }
                // 次卡 / 私教课包按次扣减；月卡、季卡、年卡、储值卡没有入场次数限制
                String cardType = trim(member.getCardType());
                boolean limited = "次卡".equals(cardType) || "私教课包".equals(cardType);
                if (limited && member.getRemainingTimes() <= 0) {
                    out.print(error("该会员" + cardType + "剩余次数为 0，请先续费或充值次数"));
                    return;
                }
                // 仅对需扣次的卡限制「在场未退场」时重复入场；不限次卡可随时再次入场
                if (limited && DataService.hasPendingCheckInToday(memberId)) {
                    out.print(error("该会员今日入场后尚未退场，请先在「退场记录」中办理退场后再入场"));
                    return;
                }
                if (limited && !DataService.decrementMemberTimes(memberId)) {
                    out.print(error("扣减次数失败，请刷新后重试"));
                    return;
                }
                int remaining = limited ? member.getRemainingTimes() - 1 : 0;

                CheckInRecord record = new CheckInRecord();
                record.setMemberId(memberId);
                record.setMemberName(member.getName());
                record.setMemberNo(member.getMemberNo());
                record.setPhone(member.getPhone());
                record.setEntryType("会员核销");
                record.setCardType(member.getCardType());
                record.setRemainingTimes(remaining);
                record.setAmount(0);
                record.setPayMethod("");
                record.setOperator(operatorName);
                record.setRemark(trim(request.getParameter("remark")));
                boolean success = DataService.addCheckInRecord(record);

                out.print("{\"success\":" + success + ",\"memberName\":\"" + escapeJson(member.getName())
                        + "\",\"remainingTimes\":" + remaining + ",\"limited\":" + limited + "}");


            } else if ("/checkin/walkin".equals(pathInfo)) {
                // 散客门票入场
                String name = trim(request.getParameter("name"));
                String phone = trim(request.getParameter("phone"));
                double amount = doubleParam(request, "amount", 50);
                String payMethod = trim(request.getParameter("payMethod"));
                String remark = trim(request.getParameter("remark"));
                if (name.isEmpty()) {
                    out.print(error("散客姓名不能为空"));
                    return;
                }
                if (amount <= 0) {
                    out.print(error("门票金额必须大于0"));
                    return;
                }
                if (payMethod.isEmpty()) payMethod = "现金";

                SaleOrder order = new SaleOrder();
                order.setOrderNo(generateOrderNo());
                order.setOrderType("散客门票");
                order.setMemberName(name);
                order.setTotalAmount(amount);
                order.setPayMethod(payMethod);
                order.setStatus("已支付");
                order.setOperator(operatorName);
                order.setRemark(remark);

                List<SaleOrderItem> items = new ArrayList<>();
                SaleOrderItem item = new SaleOrderItem();
                item.setItemType("门票");
                item.setItemName("单次门票");
                item.setPrice(amount);
                item.setQty(1);
                item.setSubtotal(amount);
                items.add(item);

                boolean success = DataService.createSaleOrder(order, items);
                if (success) {
                    CheckInRecord record = new CheckInRecord();
                    record.setMemberName(name);
                    record.setPhone(phone);
                    record.setEntryType("散客门票");
                    record.setCardType("");
                    record.setRemainingTimes(0);
                    record.setAmount(amount);
                    record.setPayMethod(payMethod);
                    record.setOperator(operatorName);
                    record.setRemark(remark);
                    DataService.addCheckInRecord(record);
                }
                out.print("{\"success\":" + success + ",\"orderNo\":\"" + escapeJson(order.getOrderNo()) + "\"}");

            } else if ("/checkin/checkout".equals(pathInfo)) {
                // 入场记录办理退场（会员 / 散客通用）
                int recordId = intParam(request, "recordId", 0);
                CheckInRecord record = DataService.getCheckInById(recordId);
                if (record == null) {
                    out.print(error("入场记录不存在，请刷新后重试"));
                    return;
                }
                if (trim(record.getCheckOutTime()).length() > 0) {
                    out.print(error("该记录已办理退场，请勿重复操作"));
                    return;
                }
                boolean success = DataService.checkoutCheckIn(recordId, operatorName);
                out.print("{\"success\":" + success + ",\"recordId\":" + recordId + "}");

            } else if ("/orders/checkout".equals(pathInfo)) {
                // 快捷零售 / 综合结算（购物车）
                int itemCount = intParam(request, "itemCount", 0);
                List<SaleOrderItem> items = new ArrayList<>();
                double total = 0;
                for (int i = 0; i < itemCount; i++) {
                    String type = trim(request.getParameter("item" + i + "Type"));
                    String name = trim(request.getParameter("item" + i + "Name"));
                    double clientPrice = doubleParam(request, "item" + i + "Price", 0);
                    int qty = intParam(request, "item" + i + "Qty", 0);
                    int itemId = intParam(request, "item" + i + "Id", 0);
                    if (name.isEmpty() || qty <= 0) continue;
                    // 服务端重新定价：商品按数据库价格，避免前端篡改价格
                    double price = clientPrice;
                    String resolvedName = name;
                    String resolvedType = type.isEmpty() ? "商品" : type;
                    if ("商品".equals(resolvedType) && itemId > 0) {
                        Product p = DataService.getProductById(itemId);
                        if (p == null) {
                            out.print(error("商品不存在或已下架：" + name + "，请刷新后重试"));
                            return;
                        }
                        price = p.getPrice();
                        resolvedName = p.getName();
                    } else if (price < 0) {
                        out.print(error("商品价格不能为负数"));
                        return;
                    }
                    SaleOrderItem item = new SaleOrderItem();
                    item.setItemType(resolvedType);
                    item.setItemId(itemId > 0 ? itemId : null);
                    item.setItemName(resolvedName);
                    item.setPrice(price);
                    item.setQty(qty);
                    item.setSubtotal(round2(price * qty));
                    items.add(item);
                    total += round2(price * qty);
                }
                if (items.isEmpty()) {
                    out.print(error("购物车为空，请先选择商品"));
                    return;
                }
                total = round2(total);

                String orderType = trim(request.getParameter("orderType"));
                if (orderType.isEmpty()) orderType = "商品零售";
                String payMethod = trim(request.getParameter("payMethod"));
                if (payMethod.isEmpty()) payMethod = "微信";
                int memberId = intParam(request, "memberId", 0);
                String memberName = trim(request.getParameter("memberName"));
                if (memberId > 0) {
                    Member member = DataService.getMemberById(memberId);
                    if (member != null) memberName = member.getName();
                }

                SaleOrder order = new SaleOrder();
                order.setOrderNo(generateOrderNo());
                order.setOrderType(orderType);
                order.setMemberId(memberId > 0 ? memberId : null);
                order.setMemberName(memberName);
                order.setTotalAmount(total);
                order.setPayMethod(payMethod);
                order.setStatus("已支付");
                order.setOperator(operatorName);
                order.setRemark(trim(request.getParameter("remark")));
                boolean success = DataService.createSaleOrder(order, items);
                out.print("{\"success\":" + success + ",\"orderId\":" + order.getId()
                        + ",\"orderNo\":\"" + escapeJson(order.getOrderNo())
                        + "\",\"totalAmount\":" + total + "}");


            } else if ("/orders/staff".equals(pathInfo)) {
                // 办卡订单关联教练 / 会籍：校验订单类型与员工排班岗位（教练、会籍），staffName 为空表示清除
                int orderId = intParam(request, "orderId", 0);
                SaleOrder order = DataService.getSaleOrderById(orderId);
                if (order == null) {
                    out.print(error("订单不存在"));
                    return;
                }
                if (!"办卡".equals(order.getOrderType())) {
                    out.print(error("仅「办卡」类型的订单可以添加教练或会籍"));
                    return;
                }
                String staffName = trim(request.getParameter("staffName"));
                String staffPosition = trim(request.getParameter("staffPosition"));
                if (!staffName.isEmpty()) {
                    if (!"教练".equals(staffPosition) && !"会籍".equals(staffPosition)) {
                        out.print(error("只能选择岗位为教练或会籍的员工"));
                        return;
                    }
                    if (!DataService.orderStaffExists(staffName, staffPosition)) {
                        out.print(error("员工排班中没有岗位为「" + staffPosition + "」的员工：" + staffName));
                        return;
                    }
                } else {
                    staffPosition = "";
                }
                boolean staffSaved = DataService.updateSaleOrderStaff(orderId, staffName, staffPosition);
                out.print("{\"success\":" + staffSaved + "}");

            } else if ("/orders/refund".equals(pathInfo)) {
                // 退款 / 撤销订单（POST 提交）
                handleOrderRefund(intParam(request, "orderId", 0), out);

            } else if ("/member/renew".equals(pathInfo)) {
                // 办卡 / 续费 / 买课
                int memberId = intParam(request, "memberId", 0);
                int packageId = intParam(request, "packageId", 0);
                Member member = DataService.getMemberById(memberId);
                CardPackage pkg = DataService.getCardPackageById(packageId);
                if (member == null) {
                    out.print(error("会员不存在"));
                    return;
                }
                if (pkg == null) {
                    out.print(error("套餐不存在"));
                    return;
                }

                LocalDate base = LocalDate.now();
                if (!trim(member.getExpireDate()).isEmpty()) {
                    try {
                        LocalDate current = LocalDate.parse(member.getExpireDate());
                        if (current.isAfter(base)) base = current;
                    } catch (Exception ignore) {
                        // 旧日期格式异常时从今天计算
                    }
                }
                String expireDate = base.plusDays(Math.max(1, pkg.getValidDays())).toString();
                int remainingTimes = pkg.getTimes() > 0
                        ? member.getRemainingTimes() + pkg.getTimes() : 0;
                boolean success = DataService.updateMemberCard(memberId, pkg.getCardType(), expireDate, remainingTimes);

                if (success) {
                    String payMethod = trim(request.getParameter("payMethod"));
                    if (payMethod.isEmpty()) payMethod = "微信";
                    boolean course = "私教课包".equals(pkg.getCardType());
                    SaleOrder order = new SaleOrder();
                    order.setOrderNo(generateOrderNo());
                    order.setOrderType(course ? "买课" : "办卡");
                    order.setMemberId(memberId);
                    order.setMemberName(member.getName());
                    order.setTotalAmount(pkg.getPrice());
                    order.setPayMethod(payMethod);
                    order.setStatus("已支付");
                    order.setOperator(operatorName);
                    order.setRemark(pkg.getName());

                    List<SaleOrderItem> items = new ArrayList<>();
                    SaleOrderItem item = new SaleOrderItem();
                    item.setItemType(course ? "课程" : "会员卡");
                    item.setItemId(pkg.getId());
                    item.setItemName(pkg.getName());
                    item.setPrice(pkg.getPrice());
                    item.setQty(1);
                    item.setSubtotal(pkg.getPrice());
                    items.add(item);
                    DataService.createSaleOrder(order, items);

                    out.print("{\"success\":true,\"expireDate\":\"" + expireDate
                            + "\",\"remainingTimes\":" + remainingTimes
                            + ",\"orderNo\":\"" + escapeJson(order.getOrderNo()) + "\"}");
                } else {
                    out.print(error("办卡失败，请稍后重试"));
                }

            } else if ("/member/add".equals(pathInfo)) {
                // 新增会员
                String memberNo = trim(request.getParameter("memberNo"));
                String name = trim(request.getParameter("name"));
                if (memberNo.isEmpty()) memberNo = "M" + System.currentTimeMillis() % 1000000;
                if (name.isEmpty()) {
                    out.print(error("会员姓名不能为空"));
                    return;
                }
                Member member = new Member();
                member.setMemberNo(memberNo);
                member.setName(name);
                member.setPhone(trim(request.getParameter("phone")));
                member.setCardType(trim(request.getParameter("cardType")));
                member.setExpireDate(trim(request.getParameter("expireDate")));
                member.setRemainingTimes(intParam(request, "remainingTimes", 0));
                member.setCoachName(trim(request.getParameter("coachName")));
                member.setConsultantName(trim(request.getParameter("consultantName")));
                member.setRemark(trim(request.getParameter("remark")));
                boolean success = DataService.addMember(member);
                // 新增会员时若选择了卡类型，同步生成一条办卡（私教课包为买课）订单流水
                String orderNo = "";
                if (success && member.getCardType() != null && !member.getCardType().isEmpty()) {
                    CardPackage pkg = DataService.getCardPackageForCard(member.getCardType(), member.getRemainingTimes());
                    boolean course = "私教课包".equals(member.getCardType());
                    double price = pkg != null ? pkg.getPrice() : 0;
                    String itemName = pkg != null ? pkg.getName() : member.getCardType();
                    String payMethod = trim(request.getParameter("payMethod"));
                    if (payMethod.isEmpty()) payMethod = "微信";
                    SaleOrder order = new SaleOrder();
                    order.setOrderNo(generateOrderNo());
                    order.setOrderType(course ? "买课" : "办卡");
                    order.setMemberId(member.getId());
                    order.setMemberName(member.getName());
                    order.setTotalAmount(price);
                    order.setPayMethod(payMethod);
                    order.setStatus("已支付");
                    order.setOperator(operatorName);
                    order.setRemark(itemName);
                    // 会员已选教练 / 会籍时，同步写入办卡订单
                    if (member.getCoachName() != null && !member.getCoachName().isEmpty()) {
                        order.setStaffName(member.getCoachName());
                        order.setStaffPosition("教练");
                    } else if (member.getConsultantName() != null && !member.getConsultantName().isEmpty()) {
                        order.setStaffName(member.getConsultantName());
                        order.setStaffPosition("会籍");
                    }
                    List<SaleOrderItem> items = new ArrayList<>();
                    SaleOrderItem item = new SaleOrderItem();
                    item.setItemType(course ? "课程" : "会员卡");
                    item.setItemId(pkg != null ? pkg.getId() : null);
                    item.setItemName(itemName);
                    item.setPrice(price);
                    item.setQty(1);
                    item.setSubtotal(price);
                    items.add(item);
                    if (DataService.createSaleOrder(order, items)) orderNo = order.getOrderNo();
                }
                out.print("{\"success\":" + success + ",\"id\":" + member.getId()
                        + ",\"orderNo\":\"" + escapeJson(orderNo) + "\"}");

            } else if ("/member/update".equals(pathInfo)) {
                // 编辑会员基本信息
                int id = intParam(request, "id", 0);
                Member existing = id > 0 ? DataService.getMemberById(id) : null;
                if (existing == null) {
                    out.print(error("会员不存在，请刷新后重试"));
                    return;
                }
                String name = trim(request.getParameter("name"));
                if (name.isEmpty()) {
                    out.print(error("会员姓名不能为空"));
                    return;
                }
                String memberNo = trim(request.getParameter("memberNo"));
                if (memberNo.isEmpty()) memberNo = existing.getMemberNo();
                Member member = new Member();
                member.setId(id);
                member.setMemberNo(memberNo);
                member.setName(name);
                member.setPhone(trim(request.getParameter("phone")));
                // 持卡信息默认保留原值；仅当显式传入时才更新（避免误改卡状态）
                String cardType = trim(request.getParameter("cardType"));
                member.setCardType(cardType.isEmpty() ? existing.getCardType() : cardType);
                String expireDate = request.getParameter("expireDate");
                member.setExpireDate(expireDate == null ? existing.getExpireDate() : trim(expireDate));
                int remainingTimes = intParam(request, "remainingTimes", existing.getRemainingTimes());
                member.setRemainingTimes(remainingTimes);
                // 教练 / 会籍可不填；未传参数时保留原值
                String coachParam = request.getParameter("coachName");
                member.setCoachName(coachParam == null ? existing.getCoachName() : coachParam.trim());
                String consultantParam = request.getParameter("consultantName");
                member.setConsultantName(consultantParam == null ? existing.getConsultantName() : consultantParam.trim());
                // 会员表单已移除「备注」输入：未传 remark 时保留原备注，避免编辑时被清空
                String remarkParam = request.getParameter("remark");
                member.setRemark(remarkParam == null ? existing.getRemark() : remarkParam.trim());
                boolean success = DataService.updateMember(member);
                out.print("{\"success\":" + success + "}");

            } else if ("/member/delete".equals(pathInfo)) {
                int id = intParam(request, "id", 0);
                out.print("{\"success\":" + DataService.deleteMember(id) + "}");


            } else if ("/bookings/add".equals(pathInfo)) {
                // 教练排课 / 场地预约
                int roomId = intParam(request, "roomId", 0);
                String courseName = trim(request.getParameter("courseName"));
                String coachName = trim(request.getParameter("coachName"));
                String date = trim(request.getParameter("bookingDate"));
                String startTime = trim(request.getParameter("startTime"));
                String endTime = trim(request.getParameter("endTime"));
                CourseRoom room = DataService.getCourseRoomById(roomId);
                if (room == null) {
                    out.print(error("请选择教室/场地"));
                    return;
                }
                if (courseName.isEmpty() || coachName.isEmpty()) {
                    out.print(error("课程名称和教练姓名不能为空"));
                    return;
                }
                if (date.isEmpty()) date = LocalDate.now().toString();
                if (startTime.isEmpty() || endTime.isEmpty() || startTime.compareTo(endTime) >= 0) {
                    out.print(error("请填写正确的开始/结束时间"));
                    return;
                }
                String conflictMsg = DataService.getCourseConflictMessage(roomId, room.getName(), date,
                        startTime, endTime, courseName, coachName, 0);
                if (conflictMsg != null) {
                    out.print(error(conflictMsg));
                    return;
                }
                // 会员关联：优先按会员ID（前端从会员列表选择），否则按姓名唯一匹配
                int memberId = intParam(request, "memberId", 0);
                String memberName = trim(request.getParameter("memberName"));
                if (memberId > 0) {
                    Member member = DataService.getMemberById(memberId);
                    if (member == null) {
                        out.print(error("所选会员不存在，请重新选择"));
                        return;
                    }
                    memberName = member.getName() == null ? "" : member.getName().trim();
                } else if (!memberName.isEmpty()) {
                    memberId = DataService.findUniqueMemberIdByName(memberName);
                }
                double amount = doubleParam(request, "amount", 0);
                if (amount < 0) {
                    out.print(error("课程金额不能为负数"));
                    return;
                }
                CourseBooking booking = new CourseBooking();
                booking.setRoomId(roomId);
                booking.setRoomName(room.getName());
                booking.setCourseName(courseName);
                booking.setCoachName(coachName);
                booking.setBookingDate(date);
                booking.setStartTime(startTime);
                booking.setEndTime(endTime);
                booking.setMemberName(memberName);
                booking.setMemberId(memberId);
                booking.setAmount(amount);
                booking.setStatus("已预约");
                booking.setRemark(trim(request.getParameter("remark")));
                CourseCheckoutResult addResult = DataService.addCourseBookingWithDeduction(booking);
                if (!addResult.isSuccess()) {
                    out.print(error(addResult.getError().isEmpty() ? "预约保存失败，请重试" : addResult.getError()));
                    return;
                }
                out.print("{\"success\":true,\"id\":" + booking.getId()
                        + ",\"memberId\":" + memberId
                        + ",\"deducted\":" + addResult.isDeducted()
                        + ",\"deductedMemberName\":\"" + escapeJson(addResult.getMemberName())
                        + "\",\"remainingTimes\":" + addResult.getRemainingTimes() + "}");

            } else if ("/bookings/price".equals(pathInfo)) {
                // 自定义课程价格：修改同一课程场次全部学员的课程金额
                int bookingId = intParam(request, "bookingId", 0);
                double amount = doubleParam(request, "amount", -1);
                if (amount < 0) {
                    out.print(error("请输入正确的课程金额"));
                    return;
                }
                int updated = DataService.updateCourseSessionAmount(bookingId, amount);
                if (updated <= 0) {
                    out.print(error("未找到对应的课程场次，请刷新后重试"));
                    return;
                }
                out.print("{\"success\":true,\"updated\":" + updated + ",\"amount\":" + round2(amount) + "}");

            } else if ("/bookings/batch-add".equals(pathInfo)) {
                // 批量添加上课学员：勾选的会员按会员ID加入，手填姓名按姓名加入
                int bookingId = intParam(request, "bookingId", 0);
                String rawIds = trim(request.getParameter("memberIds"));
                String rawNames = trim(request.getParameter("memberNames"));
                CourseBooking target = DataService.getCourseBookingById(bookingId);
                if (target == null) {
                    out.print(error("未找到对应的课程场次，请刷新后重试"));
                    return;
                }
                // 已有学员判重：
                // existingIds  —— 已关联会员ID的记录（按ID判重，同名不同人互不影响）
                // legacyNames  —— 未关联会员ID的历史记录姓名（只能按姓名判重）
                // allNames     —— 本场次全部姓名，仅用于手填姓名（无法确认具体会员）时判重
                Set<Integer> existingIds = new HashSet<>();
                Set<String> legacyNames = new HashSet<>();
                Set<String> allNames = new HashSet<>();
                for (CourseBooking b : DataService.getCourseBookingsBySession(target.getRoomId(), target.getCourseName(),
                        target.getCoachName(), target.getBookingDate(), target.getStartTime(), target.getEndTime())) {
                    String n = b.getMemberName() == null ? "" : b.getMemberName().trim();
                    if (!n.isEmpty()) allNames.add(n);
                    if (b.getMemberId() > 0) {
                        existingIds.add(b.getMemberId());
                    } else if (!n.isEmpty()) {
                        legacyNames.add(n);
                    }
                }
                int added = 0;
                int skipped = 0;
                StringBuilder skippedNames = new StringBuilder();

                // 1) 勾选的会员：按会员ID加入，姓名以会员表为准，同名也不会张冠李戴
                Set<Integer> pickedIds = new LinkedHashSet<>();
                if (!rawIds.isEmpty()) {
                    for (String part : rawIds.split("[,，\\s]+")) {
                        try {
                            int v = Integer.parseInt(part.trim());
                            if (v > 0) pickedIds.add(v);
                        } catch (NumberFormatException ignore) {
                        }
                    }
                }
                for (int mid : pickedIds) {
                    Member m = DataService.getMemberById(mid);
                    String n = m == null || m.getName() == null ? "" : m.getName().trim();
                    if (m == null || n.isEmpty()) {
                        skipped++;
                        appendSkipped(skippedNames, m == null ? ("#" + mid) : n);
                        continue;
                    }
                    if (existingIds.contains(mid) || legacyNames.contains(n)) {
                        skipped++;
                        appendSkipped(skippedNames, n);
                        continue;
                    }
                    CourseBooking nb = buildStudentBooking(target, n, mid);
                    CourseCheckoutResult ar = DataService.addCourseBookingWithDeduction(nb);
                    if (ar.isSuccess()) {
                        added++;
                        existingIds.add(mid);
                        allNames.add(n);
                    } else {
                        skipped++;
                        appendSkipped(skippedNames, n + "（" + shortAddFailReason(ar.getError()) + "）");
                    }
                }

                // 2) 手填姓名（可为未建档学员；姓名在会员表中唯一时自动关联会员ID）
                if (!rawNames.isEmpty()) {
                    Set<String> names = new LinkedHashSet<>();
                    for (String part : rawNames.split("[\\n\\r,，、;；]+")) {
                        String n = part.trim();
                        if (!n.isEmpty()) names.add(n);
                    }
                    for (String n : names) {
                        if (allNames.contains(n)) {
                            skipped++;
                            appendSkipped(skippedNames, n);
                            continue;
                        }
                        int mid = DataService.findUniqueMemberIdByName(n);
                        if (mid > 0 && existingIds.contains(mid)) {
                            skipped++;
                            appendSkipped(skippedNames, n);
                            continue;
                        }
                        CourseBooking nb = buildStudentBooking(target, n, mid);
                        CourseCheckoutResult ar = DataService.addCourseBookingWithDeduction(nb);
                        if (ar.isSuccess()) {
                            added++;
                            allNames.add(n);
                            if (mid > 0) existingIds.add(mid);
                        } else {
                            skipped++;
                            appendSkipped(skippedNames, n + "（" + shortAddFailReason(ar.getError()) + "）");
                        }
                    }
                }
                if (added == 0 && skipped == 0) {
                    out.print(error("请勾选会员或填写要添加的学员姓名"));
                    return;
                }
                out.print("{\"success\":true,\"added\":" + added + ",\"skipped\":" + skipped
                        + ",\"skippedNames\":\"" + escapeJson(skippedNames.toString()) + "\"}");

            } else if ("/bookings/status".equals(pathInfo)) {
                int id = intParam(request, "id", 0);
                String status = trim(request.getParameter("status"));
                if (!"已预约".equals(status) && !"已核销".equals(status) && !"已取消".equals(status)) {
                    out.print(error("无效的状态"));
                    return;
                }
                boolean manual = "1".equals(trim(request.getParameter("manual")));
                // 备注：未传 remark 参数时保持原备注不变；传入则更新（允许传空字符串清空）
                String remarkParam = request.getParameter("remark");
                String remark = remarkParam == null ? null : remarkParam.trim();
                if (remark != null && remark.length() > 255) {
                    out.print(error("备注最多 255 个字符"));
                    return;
                }
                // 统一状态流转：预约时已扣私教课包次数的，改为已取消返还 1 次；
                // 从已取消恢复（已预约/已核销）重新扣 1 次；其他情况（含正常核销）不扣不返
                int memberId = intParam(request, "memberId", 0);
                CourseCheckoutResult r = DataService.changeCourseBookingStatus(id, status, memberId, manual, remark);
                if (!r.isSuccess()) {
                    StringBuilder sb = new StringBuilder("{\"success\":false,\"error\":\"")
                            .append(escapeJson(r.getError().isEmpty() ? "状态更新失败，请刷新后重试" : r.getError()))
                            .append("\"");
                    if (r.getCandidates() != null && !r.getCandidates().isEmpty()) {
                        sb.append(",\"candidates\":").append(candidatesToJson(r.getCandidates()));
                    }
                    sb.append("}");
                    out.print(sb.toString());
                    return;
                }
                out.print("{\"success\":true,\"deducted\":" + r.isDeducted()
                        + ",\"refunded\":" + r.isRefunded()
                        + ",\"memberName\":\"" + escapeJson(r.getMemberName())
                        + "\",\"remainingTimes\":" + r.getRemainingTimes() + "}");

            } else if ("/bookings/delete".equals(pathInfo)) {
                int id = intParam(request, "id", 0);
                out.print("{\"success\":" + DataService.deleteCourseBooking(id) + "}");


            } else if ("/workshifts".equals(pathInfo)) {
                String action = trim(request.getParameter("action"));
                if ("delete".equals(action)) {
                    int id = intParam(request, "id", 0);
                    out.print("{\"success\":" + DataService.deleteWorkShift(id) + "}");
                } else if ("update".equals(action)) {
                    WorkShift ws = new WorkShift();
                    ws.setId(intParam(request, "id", 0));
                    ws.setStaffName(trim(request.getParameter("staffName")));
                    ws.setPosition(trim(request.getParameter("position")));
                    ws.setShiftDate(trim(request.getParameter("shiftDate")));
                    ws.setStartTime(trim(request.getParameter("startTime")));
                    ws.setEndTime(trim(request.getParameter("endTime")));
                    ws.setStatus(trim(request.getParameter("status")));
                    ws.setRemark(trim(request.getParameter("remark")));
                    out.print("{\"success\":" + DataService.updateWorkShift(ws) + "}");
                } else {
                    WorkShift ws = new WorkShift();
                    ws.setStaffName(trim(request.getParameter("staffName")));
                    ws.setPosition(trim(request.getParameter("position")));
                    ws.setShiftDate(trim(request.getParameter("shiftDate")));
                    ws.setStartTime(trim(request.getParameter("startTime")));
                    ws.setEndTime(trim(request.getParameter("endTime")));
                    ws.setStatus(trim(request.getParameter("status")));
                    ws.setRemark(trim(request.getParameter("remark")));
                    out.print("{\"success\":" + DataService.addWorkShift(ws) + "}");
                }

            } else if ("/manage/product/add".equals(pathInfo) || "/manage/product/update".equals(pathInfo)) {
                boolean update = pathInfo.endsWith("/update");
                String name = trim(request.getParameter("name"));
                if (name.isEmpty()) {
                    out.print(error("商品名称不能为空"));
                    return;
                }
                Product item = new Product();
                item.setId(intParam(request, "id", 0));
                item.setName(name);
                item.setPrice(doubleParam(request, "price", 0));
                item.setUnit(trim(request.getParameter("unit")));
                if (item.getUnit().isEmpty()) item.setUnit("件");
                item.setCategory(trim(request.getParameter("category")));
                if (item.getCategory().isEmpty()) item.setCategory("饮料");
                item.setHot(intParam(request, "hot", 0));
                boolean success = update ? DataService.updateProduct(item) : DataService.addProduct(item);
                out.print("{\"success\":" + success + ",\"id\":" + item.getId() + "}");

            } else if ("/manage/product/delete".equals(pathInfo)) {
                int id = intParam(request, "id", 0);
                out.print("{\"success\":" + DataService.deleteProduct(id) + "}");

            } else if ("/manage/product/status".equals(pathInfo)) {
                int id = intParam(request, "id", 0);
                int status = intParam(request, "status", 1);
                out.print("{\"success\":" + DataService.updateProductStatus(id, status) + "}");

            } else if ("/manage/room/add".equals(pathInfo) || "/manage/room/update".equals(pathInfo)) {
                boolean update = pathInfo.endsWith("/update");
                String name = trim(request.getParameter("name"));
                if (name.isEmpty()) {
                    out.print(error("场地名称不能为空"));
                    return;
                }
                CourseRoom room = new CourseRoom();
                room.setId(intParam(request, "id", 0));
                room.setName(name);
                room.setType(trim(request.getParameter("type")));
                int status = intParam(request, "status", 1);
                room.setStatus(status == 0 ? 0 : 1);
                room.setRemark(trim(request.getParameter("remark")));
                boolean success = update ? DataService.updateCourseRoom(room) : DataService.addCourseRoom(room);
                out.print("{\"success\":" + success + ",\"id\":" + room.getId() + "}");

            } else if ("/manage/room/delete".equals(pathInfo)) {
                int id = intParam(request, "id", 0);
                if (DataService.countCourseRoomBookings(id) > 0) {
                    out.print(error("该场地存在课程排期记录，无法删除，可改为停用"));
                    return;
                }
                out.print("{\"success\":" + DataService.deleteCourseRoom(id) + "}");


            } else if ("/manage/package/add".equals(pathInfo) || "/manage/package/update".equals(pathInfo)) {
                boolean update = pathInfo.endsWith("/update");
                int id = intParam(request, "id", 0);
                String name = trim(request.getParameter("name"));
                if (name.isEmpty()) {
                    out.print(error("套餐名称不能为空"));
                    return;
                }
                CardPackage pkg = new CardPackage();
                pkg.setId(id);
                pkg.setName(name);
                pkg.setCardType(trim(request.getParameter("cardType")));
                pkg.setPrice(doubleParam(request, "price", 0));
                pkg.setValidDays(intParam(request, "validDays", 30));
                pkg.setTimes(intParam(request, "times", 0));
                pkg.setSuitableCrowd(trim(request.getParameter("suitableCrowd")));
                pkg.setDescription(trim(request.getParameter("description")));
                boolean success = update ? DataService.updateCardPackage(pkg) : DataService.addCardPackage(pkg);
                String items = trim(request.getParameter("items"));
                if (success) {
                    if (update) DataService.clearCardPackageItems(id);
                    if (!items.isEmpty()) savePackageItems(update ? id : pkg.getId(), items);
                }
                out.print("{\"success\":" + success + ",\"id\":" + pkg.getId() + "}");

            } else if ("/manage/package/delete".equals(pathInfo)) {
                int id = intParam(request, "id", 0);
                out.print("{\"success\":" + DataService.deleteCardPackage(id) + "}");

            } else if ("/manage/package/status".equals(pathInfo)) {
                int id = intParam(request, "id", 0);
                int status = intParam(request, "status", 1);
                out.print("{\"success\":" + DataService.updateCardPackageStatus(id, status) + "}");

            } else {
                out.print("{\"error\":\"未知API路径\"}");
            }
        } catch (Exception e) {
            e.printStackTrace();
            out.print("{\"success\":false,\"error\":\"" + escapeJson(e.getMessage()) + "\"}");
        }
    }

    private void handleOrderRefund(int orderId, PrintWriter out) {
        SaleOrder order = DataService.getSaleOrderById(orderId);
        if (order == null) {
            out.print(error("订单不存在"));
            return;
        }
        if (!"已支付".equals(order.getStatus())) {
            out.print(error("仅「已支付」状态的订单可退款（当前状态：" + order.getStatus() + "）"));
            return;
        }
        boolean success = DataService.refundSaleOrder(orderId);
        out.print("{\"success\":" + success + "}");
    }

    private String error(String message) {
        return "{\"success\":false,\"error\":\"" + escapeJson(message) + "\"}";
    }

    private String generateOrderNo() {
        String date = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String time = java.time.LocalTime.now().format(DateTimeFormatter.ofPattern("HHmmss"));
        int random = ThreadLocalRandom.current().nextInt(10, 100);
        return "SO" + date + time + random;
    }

    /**
     * 保存套餐明细，格式：运动毛巾×1,矿泉水×2
     */
    private void savePackageItems(int packageId, String itemsStr) {
        String[] parts = itemsStr.split(",");
        for (String part : parts) {
            part = part.trim();
            if (part.isEmpty()) continue;
            String name = part;
            int qty = 1;
            int xIndex = part.lastIndexOf("×");
            if (xIndex > 0) {
                try {
                    qty = Integer.parseInt(part.substring(xIndex + 1).trim());
                    name = part.substring(0, xIndex).trim();
                } catch (NumberFormatException ignore) {
                    // 解析失败时按数量1处理
                }
            }
            if (!name.isEmpty()) {
                CardPackageItem item = new CardPackageItem();
                item.setPackageId(packageId);
                item.setItemName(name);
                item.setQty(qty);
                DataService.addCardPackageItem(item);
            }
        }
    }


    // ==================== JSON 序列化 ====================

    private String dashboardToJson() {
        List<CourseBooking> bookings = DataService.getCourseBookings(LocalDate.now().toString());
        List<CheckInRecord> checkIns = DataService.getTodayCheckIns();
        List<SaleOrder> orders = DataService.getRecentSaleOrders(5);
        StringBuilder sb = new StringBuilder("{");
        sb.append("\"dbAvailable\":").append(DataService.isDbAvailable()).append(",");
        sb.append("\"todayCheckIns\":").append(DataService.countTodayCheckIns()).append(",");
        sb.append("\"todayWalkIns\":").append(DataService.countTodayWalkIns()).append(",");
        sb.append("\"pendingCourses\":").append(DataService.countPendingCoursesToday()).append(",");
        sb.append("\"todayRevenue\":").append(round2(DataService.getTodayRevenue())).append(",");
        sb.append("\"todayNewMembers\":").append(DataService.countTodayNewMembers()).append(",");
        sb.append("\"totalMembers\":").append(DataService.getMembers().size()).append(",");
        sb.append("\"bookings\":").append(bookingsToJson(bookings)).append(",");
        sb.append("\"checkIns\":").append(checkInsToJson(checkIns)).append(",");
        sb.append("\"recentOrders\":").append(ordersToJson(orders));
        sb.append("}");
        return sb.toString();
    }

    private String memberRecordsToJson(Member member, List<SaleOrder> orders, List<CheckInRecord> checkIns,
                                       List<CourseBooking> bookings) {
        StringBuilder sb = new StringBuilder("{");
        sb.append("\"member\":{");
        sb.append("\"id\":").append(member.getId())
          .append(",\"name\":\"").append(escapeJson(member.getName()))
          .append("\",\"memberNo\":\"").append(escapeJson(member.getMemberNo()))
          .append("\",\"phone\":\"").append(escapeJson(member.getPhone()))
          .append("\",\"cardType\":\"").append(escapeJson(member.getCardType()))
          .append("\",\"expireDate\":\"").append(escapeJson(member.getExpireDate()))
          .append("\",\"remainingTimes\":").append(member.getRemainingTimes())
          .append("},");
        sb.append("\"orders\":").append(ordersToJson(orders)).append(",");
        sb.append("\"checkIns\":").append(checkInsToJson(checkIns)).append(",");
        sb.append("\"bookings\":").append(bookingsToJson(bookings));
        sb.append("}");
        return sb.toString();
    }

    private String membersToJson(List<Member> members) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < members.size(); i++) {
            Member m = members.get(i);
            if (i > 0) sb.append(",");
            sb.append("{\"id\":").append(m.getId())
              .append(",\"memberNo\":\"").append(escapeJson(m.getMemberNo()))
              .append("\",\"name\":\"").append(escapeJson(m.getName()))
              .append("\",\"phone\":\"").append(escapeJson(m.getPhone()))
              .append("\",\"cardType\":\"").append(escapeJson(m.getCardType()))
              .append("\",\"expireDate\":\"").append(escapeJson(m.getExpireDate()))
              .append("\",\"remainingTimes\":").append(m.getRemainingTimes())
              .append(",\"coachName\":\"").append(escapeJson(m.getCoachName() == null ? "" : m.getCoachName()))
              .append("\",\"consultantName\":\"").append(escapeJson(m.getConsultantName() == null ? "" : m.getConsultantName()))
              .append("\",\"remark\":\"").append(escapeJson(m.getRemark()))
              .append("\",\"createTime\":\"").append(escapeJson(m.getCreateTime()))
              .append("\"}");
        }
        return sb.append("]").toString();
    }

    private String productsToJson(List<Product> products, boolean admin) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < products.size(); i++) {
            Product p = products.get(i);
            if (i > 0) sb.append(",");
            sb.append("{\"id\":").append(p.getId())
              .append(",\"name\":\"").append(escapeJson(p.getName()))
              .append("\",\"price\":").append(round2(p.getPrice()))
              .append(",\"unit\":\"").append(escapeJson(p.getUnit()))
              .append("\",\"category\":\"").append(escapeJson(p.getCategory()))
              .append("\",\"hot\":").append(p.getHot());
            if (admin) sb.append(",\"status\":").append(p.getStatus());
            sb.append("}");
        }
        return sb.append("]").toString();
    }

    private String packagesToJson(List<CardPackage> packages, boolean admin) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < packages.size(); i++) {
            CardPackage p = packages.get(i);
            if (i > 0) sb.append(",");
            sb.append("{\"id\":").append(p.getId())
              .append(",\"name\":\"").append(escapeJson(p.getName()))
              .append("\",\"cardType\":\"").append(escapeJson(p.getCardType()))
              .append("\",\"price\":").append(round2(p.getPrice()))
              .append(",\"validDays\":").append(p.getValidDays())
              .append(",\"times\":").append(p.getTimes())
              .append(",\"suitableCrowd\":\"").append(escapeJson(p.getSuitableCrowd()))
              .append("\",\"description\":\"").append(escapeJson(p.getDescription()))
              .append("\"");
            if (admin) sb.append(",\"status\":").append(p.getStatus());
            sb.append("}");
        }
        return sb.append("]").toString();
    }

    private String packageItemsToJson(List<CardPackageItem> items) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < items.size(); i++) {
            CardPackageItem item = items.get(i);
            if (i > 0) sb.append(",");
            sb.append("{\"id\":").append(item.getId())
              .append(",\"packageId\":").append(item.getPackageId())
              .append(",\"itemName\":\"").append(escapeJson(item.getItemName()))
              .append("\",\"productId\":").append(item.getProductId() == null ? "null" : item.getProductId())
              .append(",\"qty\":").append(item.getQty())
              .append("}");
        }
        return sb.append("]").toString();
    }


    private String roomsToJson(List<CourseRoom> rooms) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < rooms.size(); i++) {
            CourseRoom r = rooms.get(i);
            if (i > 0) sb.append(",");
            sb.append("{\"id\":").append(r.getId())
              .append(",\"name\":\"").append(escapeJson(r.getName()))
              .append("\",\"type\":\"").append(escapeJson(r.getType()))
              .append("\",\"status\":").append(r.getStatus())
              .append(",\"remark\":\"").append(escapeJson(r.getRemark()))
              .append("\"}");
        }
        return sb.append("]").toString();
    }

    /**
     * 会员选课查询JSON：按会员姓名归组其所有课程预约，并带上会员资料与剩余次数
     * keyword 支持模糊查询：
     * 1) 空格 / 逗号 / 顿号分隔多个关键词，需全部命中（AND）；
     * 2) 每个关键词在 姓名 / 编号 / 手机 / 卡类型 / 备注 以及所报课程 / 教练 / 场地 / 状态 / 日期 / 时间 / 备注
     *    中做不区分大小写的包含匹配；姓名、课程、教练、场地、备注等文字字段还支持按字符顺序的模糊匹配
     *    （如「张哲」可匹配「张信哲」、「瑜伽私」可匹配「瑜伽私教课」）；
     * 3) 按课程类关键词命中时，仅返回命中的课程记录（totalBookingCount 保留该会员全部课程数）；
     *    关键词查询按相关度排序（姓名命中优先，其次课程/教练/场地等），无关键词时保持原顺序；
     * cardFilter：次数卡（次卡+私教课包）/ 有剩余（次数卡且剩余>0）/ 次卡 / 私教课包
     * 仅有课程记录但未建档的姓名也会列出（isMember=false）；onlyBooked=true 时只返回至少选了一门课的会员
     */
    private String memberBookingsToJson(String keyword, boolean onlyBooked, String cardFilter) {
        List<CourseBooking> all = DataService.getAllCourseBookings();
        Map<String, List<CourseBooking>> byName = new LinkedHashMap<>();
        for (CourseBooking b : all) {
            String name = b.getMemberName() == null ? "" : b.getMemberName().trim();
            if (name.isEmpty()) continue;
            List<CourseBooking> list = byName.get(name);
            if (list == null) {
                list = new ArrayList<>();
                byName.put(name, list);
            }
            list.add(b);
        }
        List<Member> members = DataService.getMembers();
        Map<String, Member> memberByName = new LinkedHashMap<>();
        for (Member m : members) {
            String name = m.getName() == null ? "" : m.getName().trim();
            if (!name.isEmpty() && !memberByName.containsKey(name)) memberByName.put(name, m);
        }
        List<String> tokens = splitFuzzyTokens(keyword);
        String filter = cardFilter == null ? "" : cardFilter.trim();
        // 先处理有选课记录的姓名（byName 已按最近上课日期倒序），再补充尚未选课的会员
        List<MemberCourseHit> hits = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        int order = 0;
        for (Map.Entry<String, List<CourseBooking>> entry : byName.entrySet()) {
            String name = entry.getKey();
            Member m = memberByName.get(name);
            if (!filter.isEmpty() && !memberMatchesCard(m, filter)) continue;
            MemberCourseHit hit = buildMemberCourseHit(name, m, entry.getValue(), tokens, order++);
            if (hit != null) {
                hits.add(hit);
                seen.add(name);
            }
        }
        if (!onlyBooked) {
            List<CourseBooking> none = new ArrayList<>();
            for (Member m : members) {
                String name = m.getName() == null ? "" : m.getName().trim();
                if (name.isEmpty() || seen.contains(name)) continue;
                if (!filter.isEmpty() && !memberMatchesCard(m, filter)) continue;
                MemberCourseHit hit = buildMemberCourseHit(name, m, none, tokens, order++);
                if (hit != null) {
                    hits.add(hit);
                    seen.add(name);
                }
            }
        }
        if (!tokens.isEmpty()) {
            Collections.sort(hits, new Comparator<MemberCourseHit>() {
                @Override
                public int compare(MemberCourseHit a, MemberCourseHit b) {
                    if (a.score != b.score) return b.score - a.score;
                    return a.order - b.order;
                }
            });
        }
        StringBuilder sb = new StringBuilder("[");
        boolean first = true;
        for (MemberCourseHit hit : hits) {
            String name = hit.name;
            Member m = hit.member;
            boolean isMember = m != null;
            List<CourseBooking> list = hit.matched;
            if (!first) sb.append(",");
            first = false;
            String cardType = isMember && m.getCardType() != null ? m.getCardType().trim() : "";
            boolean privateCard = isMember && "私教课包".equals(cardType);
            boolean timesCard = isMember && "次卡".equals(cardType);
            // 仅私教课包计入课程次数；次卡仅用于入场核销，不作为课程扣次来源
            boolean limited = privateCard;
            sb.append("{\"memberId\":").append(isMember ? m.getId() : 0)
              .append(",\"memberNo\":\"").append(escapeJson(isMember ? m.getMemberNo() : ""))
              .append("\",\"name\":\"").append(escapeJson(name))
              .append("\",\"phone\":\"").append(escapeJson(isMember ? m.getPhone() : ""))
              .append("\",\"cardType\":\"").append(escapeJson(cardType))
              .append("\",\"expireDate\":\"").append(escapeJson(isMember ? m.getExpireDate() : ""))
              .append("\",\"remainingTimes\":").append(isMember ? m.getRemainingTimes() : 0)
              .append(",\"isMember\":").append(isMember)
              .append(",\"privateCourse\":").append(privateCard)
              .append(",\"timesCard\":").append(timesCard)
              .append(",\"limited\":").append(limited)
              .append(",\"bookingCount\":").append(list.size())
              .append(",\"totalBookingCount\":").append(hit.total)
              .append(",\"bookings\":").append(bookingsToJson(list))
              .append("}");
        }
        return sb.append("]").toString();
    }

    /** 会员课程模糊查询命中结果 */
    private static class MemberCourseHit {
        String name;
        Member member;
        List<CourseBooking> matched = new ArrayList<>();
        int total;
        int score;
        int order;
    }

    /**
     * 计算单个会员的模糊命中：所有关键词都必须命中（会员资料或所报课程），
     * 未命中返回 null；命中课程类关键词时仅保留命中的课程记录
     */
    private MemberCourseHit buildMemberCourseHit(String name, Member m, List<CourseBooking> bookings,
                                                 List<String> tokens, int order) {
        MemberCourseHit hit = new MemberCourseHit();
        hit.name = name;
        hit.member = m;
        hit.order = order;
        hit.total = bookings == null ? 0 : bookings.size();
        if (tokens == null || tokens.isEmpty()) {
            if (bookings != null) hit.matched.addAll(bookings);
            hit.score = 0;
            return hit;
        }
        int n = tokens.size();
        int[] infoScore = new int[n];
        int[] finalScore = new int[n];
        boolean needBookingFilter = false;
        for (int i = 0; i < n; i++) {
            infoScore[i] = matchMemberField(name, m, tokens.get(i));
            finalScore[i] = infoScore[i];
        }
        // 逐条课程记录匹配关键词
        List<CourseBooking> matchedBookings = new ArrayList<>();
        boolean[] bookingOnlyToken = new boolean[n];
        for (int i = 0; i < n; i++) {
            bookingOnlyToken[i] = infoScore[i] <= 0;
            if (bookingOnlyToken[i]) needBookingFilter = true;
        }
        List<CourseBooking> source = bookings == null ? new ArrayList<CourseBooking>() : bookings;
        for (CourseBooking b : source) {
            boolean bookingHit = false;
            for (int i = 0; i < n; i++) {
                int s = matchBookingField(b, tokens.get(i));
                if (s > finalScore[i]) finalScore[i] = s;
                if (s > 0 && bookingOnlyToken[i]) {
                    bookingHit = true;
                }
            }
            if (bookingHit) matchedBookings.add(b);
        }
        int totalScore = 0;
        for (int i = 0; i < n; i++) {
            if (finalScore[i] <= 0) return null;
            totalScore += finalScore[i];
        }
        hit.score = totalScore;
        if (needBookingFilter) {
            // 存在仅由课程记录命中的关键词：只展示命中的课程
            hit.matched.addAll(matchedBookings);
        } else if (bookings != null) {
            hit.matched.addAll(bookings);
        }
        return hit;
    }

    /** 拆分模糊查询关键词：支持空格（含全角）、逗号、顿号、分号分隔，自动去重 */
    private List<String> splitFuzzyTokens(String keyword) {
        List<String> tokens = new ArrayList<>();
        if (keyword == null) return tokens;
        for (String part : keyword.trim().split("[\\s\\u3000,，、;；]+")) {
            String t = part.trim().toLowerCase();
            if (!t.isEmpty() && !tokens.contains(t)) tokens.add(t);
        }
        return tokens;
    }

    /** 会员资料字段模糊匹配得分，0 表示未命中 */
    private int matchMemberField(String name, Member m, String token) {
        int best = fuzzyScore(matchLevel(name, token, true), 100);
        if (m != null) {
            best = Math.max(best, fuzzyScore(matchLevel(m.getMemberNo(), token, false), 60));
            best = Math.max(best, fuzzyScore(matchLevel(m.getPhone(), token, false), 55));
            String digits = digitsOnly(m.getPhone());
            if (!digits.isEmpty()) {
                best = Math.max(best, fuzzyScore(matchLevel(digits, digitsOnly(token), false), 55));
            }
            best = Math.max(best, fuzzyScore(matchLevel(m.getCardType(), token, false), 45));
            best = Math.max(best, fuzzyScore(matchLevel(m.getRemark(), token, true), 25));
        }
        return best;
    }

    /** 课程记录字段模糊匹配得分，0 表示未命中 */
    private int matchBookingField(CourseBooking b, String token) {
        int best = 0;
        best = Math.max(best, fuzzyScore(matchLevel(b.getCourseName(), token, true), 70));
        best = Math.max(best, fuzzyScore(matchLevel(b.getCoachName(), token, true), 65));
        best = Math.max(best, fuzzyScore(matchLevel(b.getRoomName(), token, true), 55));
        best = Math.max(best, fuzzyScore(matchLevel(b.getStatus(), token, false), 40));
        best = Math.max(best, fuzzyScore(matchLevel(b.getBookingDate(), token, false), 35));
        best = Math.max(best, fuzzyScore(matchLevel(b.getStartTime(), token, false), 30));
        best = Math.max(best, fuzzyScore(matchLevel(b.getEndTime(), token, false), 30));
        best = Math.max(best, fuzzyScore(matchLevel(b.getRemark(), token, true), 20));
        return best;
    }

    /**
     * 文本匹配等级：4 完全相等 / 3 前缀匹配 / 2 包含匹配 / 1 字符顺序模糊匹配（允许跳字）/ 0 未命中
     */
    private int matchLevel(String value, String token, boolean allowSubseq) {
        if (value == null || token == null) return 0;
        String raw = value.toLowerCase().trim();
        String tk = token.toLowerCase().trim();
        if (tk.isEmpty()) return 0;
        if (raw.equals(tk)) return 4;
        String norm = normalizeFuzzy(raw);
        String ntk = normalizeFuzzy(tk);
        if (ntk.isEmpty()) return 0;
        if (norm.equals(ntk)) return 4;
        if (norm.startsWith(ntk)) return 3;
        if (norm.contains(ntk)) return 2;
        if (allowSubseq && ntk.length() >= 2 && isSubsequence(ntk, norm)) return 1;
        return 0;
    }

    /** 去掉空白与常见分隔符，便于手机号、编号等带分隔符输入时命中 */
    private String normalizeFuzzy(String s) {
        return s == null ? "" : s.replaceAll("[\\s\\u3000\\-_/·.]+", "");
    }

    private String digitsOnly(String s) {
        return s == null ? "" : s.replaceAll("[^0-9]", "");
    }

    /** 判断 token 的字符是否按顺序出现在 value 中（允许中间跳过若干字符） */
    private boolean isSubsequence(String token, String value) {
        int i = 0;
        for (int j = 0; j < value.length() && i < token.length(); j++) {
            if (value.charAt(j) == token.charAt(i)) i++;
        }
        return i == token.length();
    }

    private int fuzzyScore(int level, int weight) {
        if (level <= 0) return 0;
        return level * weight;
    }

    /**
     * 卡类型筛选：私教课包 / 有剩余（私教课包且剩余次数>0）/ 次卡（仅入场）
     */
    private boolean memberMatchesCard(Member m, String filter) {
        if (m == null) return false;
        String cardType = m.getCardType() == null ? "" : m.getCardType().trim();
        boolean privateCard = "私教课包".equals(cardType);
        if ("次卡".equals(filter)) return "次卡".equals(cardType);
        if ("私教课包".equals(filter)) return privateCard;
        if ("次数卡".equals(filter)) return privateCard;
        if ("有剩余".equals(filter)) return privateCard && m.getRemainingTimes() > 0;
        return true;
    }

    /**
     * 以目标课程场次为模板构造一条新的学员排课记录
     */
    private CourseBooking buildStudentBooking(CourseBooking target, String memberName, int memberId) {
        CourseBooking nb = new CourseBooking();
        nb.setRoomId(target.getRoomId());
        nb.setRoomName(target.getRoomName());
        nb.setCourseName(target.getCourseName());
        nb.setCoachName(target.getCoachName());
        nb.setBookingDate(target.getBookingDate());
        nb.setStartTime(target.getStartTime());
        nb.setEndTime(target.getEndTime());
        nb.setMemberName(memberName);
        nb.setMemberId(memberId);
        nb.setAmount(target.getAmount());
        nb.setStatus("已预约");
        nb.setRemark(target.getRemark());
        return nb;
    }

    private void appendSkipped(StringBuilder skippedNames, String name) {
        if (skippedNames.length() > 0) skippedNames.append("、");
        skippedNames.append(name);
    }

    private String shortAddFailReason(String error) {
        if (error == null || error.trim().isEmpty()) return "保存失败";
        if (error.contains("剩余次数")) return "私教课包次数不足";
        return error.trim();
    }

    /**
     * 同名会员候选列表（核销选择会员弹窗用）
     */
    private String candidatesToJson(List<Member> candidates) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < candidates.size(); i++) {
            Member m = candidates.get(i);
            if (i > 0) sb.append(",");
            sb.append("{\"id\":").append(m.getId())
              .append(",\"memberNo\":\"").append(escapeJson(m.getMemberNo()))
              .append("\",\"name\":\"").append(escapeJson(m.getName()))
              .append("\",\"phone\":\"").append(escapeJson(m.getPhone()))
              .append("\",\"cardType\":\"").append(escapeJson(m.getCardType()))
              .append("\",\"remainingTimes\":").append(m.getRemainingTimes())
              .append("}");
        }
        return sb.append("]").toString();
    }

    private String bookingsToJson(List<CourseBooking> bookings) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < bookings.size(); i++) {
            CourseBooking b = bookings.get(i);
            if (i > 0) sb.append(",");
            sb.append("{\"id\":").append(b.getId())
              .append(",\"roomId\":").append(b.getRoomId())
              .append(",\"roomName\":\"").append(escapeJson(b.getRoomName()))
              .append("\",\"courseName\":\"").append(escapeJson(b.getCourseName()))
              .append("\",\"coachName\":\"").append(escapeJson(b.getCoachName()))
              .append("\",\"bookingDate\":\"").append(escapeJson(b.getBookingDate()))
              .append("\",\"startTime\":\"").append(escapeJson(b.getStartTime()))
              .append("\",\"endTime\":\"").append(escapeJson(b.getEndTime()))
              .append("\",\"memberName\":\"").append(escapeJson(b.getMemberName()))
              .append("\",\"memberId\":").append(b.getMemberId())
              .append(",\"amount\":").append(round2(b.getAmount()))
              .append(",\"status\":\"").append(escapeJson(b.getStatus()))
              .append("\",\"remark\":\"").append(escapeJson(b.getRemark()))
              .append("\",\"createTime\":\"").append(escapeJson(b.getCreateTime()))
              .append("\"}");
        }
        return sb.append("]").toString();
    }

    private String checkInsToJson(List<CheckInRecord> records) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < records.size(); i++) {
            CheckInRecord c = records.get(i);
            if (i > 0) sb.append(",");
            sb.append("{\"id\":").append(c.getId())
              .append(",\"memberId\":").append(c.getMemberId() == null ? "null" : c.getMemberId())
              .append(",\"memberName\":\"").append(escapeJson(c.getMemberName()))
              .append("\",\"memberNo\":\"").append(escapeJson(c.getMemberNo()))
              .append("\",\"phone\":\"").append(escapeJson(c.getPhone()))
              .append("\",\"entryType\":\"").append(escapeJson(c.getEntryType()))
              .append("\",\"cardType\":\"").append(escapeJson(c.getCardType()))
              .append("\",\"remainingTimes\":").append(c.getRemainingTimes())
              .append(",\"amount\":").append(round2(c.getAmount()))
              .append(",\"payMethod\":\"").append(escapeJson(c.getPayMethod()))
              .append("\",\"operator\":\"").append(escapeJson(c.getOperator()))
              .append("\",\"checkInTime\":\"").append(escapeJson(c.getCheckInTime()))
              .append("\",\"checkOutTime\":\"").append(escapeJson(c.getCheckOutTime()))
              .append("\",\"checkOutOperator\":\"").append(escapeJson(c.getCheckOutOperator()))
              .append("\",\"remark\":\"").append(escapeJson(c.getRemark()))
              .append("\"}");
        }
        return sb.append("]").toString();
    }


    private String ordersToJson(List<SaleOrder> orders) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < orders.size(); i++) {
            SaleOrder o = orders.get(i);
            if (i > 0) sb.append(",");
            sb.append("{\"id\":").append(o.getId())
              .append(",\"orderNo\":\"").append(escapeJson(o.getOrderNo()))
              .append("\",\"orderType\":\"").append(escapeJson(o.getOrderType()))
              .append("\",\"memberId\":").append(o.getMemberId() == null ? "null" : o.getMemberId())
              .append(",\"memberName\":\"").append(escapeJson(o.getMemberName()))
              .append("\",\"totalAmount\":").append(round2(o.getTotalAmount()))
              .append(",\"payMethod\":\"").append(escapeJson(o.getPayMethod()))
              .append("\",\"status\":\"").append(escapeJson(o.getStatus()))
              .append("\",\"operator\":\"").append(escapeJson(o.getOperator()))
              .append("\",\"staffName\":\"").append(escapeJson(o.getStaffName()))
              .append("\",\"staffPosition\":\"").append(escapeJson(o.getStaffPosition()))
              .append("\",\"createTime\":\"").append(escapeJson(o.getCreateTime()))
              .append("\",\"itemSummary\":\"").append(escapeJson(o.getItemSummary()))
              .append("\"}");
        }
        return sb.append("]").toString();
    }

    /**
     * 员工排班中的教练 / 会籍列表（去重）：[{name, position}]
     */
    private String orderStaffsToJson(List<WorkShift> staffs) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < staffs.size(); i++) {
            WorkShift s = staffs.get(i);
            if (i > 0) sb.append(",");
            sb.append("{\"name\":\"").append(escapeJson(s.getStaffName()))
              .append("\",\"position\":\"").append(escapeJson(s.getPosition()))
              .append("\"}");
        }
        return sb.append("]").toString();
    }

    private String orderItemsToJson(List<SaleOrderItem> items) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < items.size(); i++) {
            SaleOrderItem item = items.get(i);
            if (i > 0) sb.append(",");
            sb.append("{\"id\":").append(item.getId())
              .append(",\"orderId\":").append(item.getOrderId())
              .append(",\"itemType\":\"").append(escapeJson(item.getItemType()))
              .append("\",\"itemId\":").append(item.getItemId() == null ? "null" : item.getItemId())
              .append(",\"itemName\":\"").append(escapeJson(item.getItemName()))
              .append("\",\"price\":").append(round2(item.getPrice()))
              .append(",\"qty\":").append(item.getQty())
              .append(",\"subtotal\":").append(round2(item.getSubtotal()))
              .append("}");
        }
        return sb.append("]").toString();
    }

    private String revenueStatsToJson(String period, String label, String month, RevenueStat summary,
            List<RevenueStat> byType, List<RevenueStat> byPayMethod, List<RevenueStat> byDay) {
        int orderCount = summary == null ? 0 : summary.getOrderCount();
        double totalAmount = summary == null ? 0 : summary.getTotalAmount();
        double avgAmount = orderCount > 0 ? totalAmount / orderCount : 0;
        StringBuilder sb = new StringBuilder("{");
        sb.append("\"period\":\"").append(escapeJson(period)).append("\",");
        sb.append("\"label\":\"").append(escapeJson(label)).append("\",");
        sb.append("\"month\":\"").append(escapeJson(month)).append("\",");
        sb.append("\"totalRevenue\":").append(round2(totalAmount)).append(",");
        sb.append("\"orderCount\":").append(orderCount).append(",");
        sb.append("\"avgAmount\":").append(round2(avgAmount)).append(",");
        sb.append("\"byType\":").append(revenueStatListToJson(byType)).append(",");
        sb.append("\"byPayMethod\":").append(revenueStatListToJson(byPayMethod)).append(",");
        sb.append("\"days\":").append(revenueStatListToJson(byDay));
        sb.append("}");
        return sb.toString();
    }

    private String revenueStatListToJson(List<RevenueStat> list) {
        StringBuilder sb = new StringBuilder("[");
        if (list != null) {
            for (int i = 0; i < list.size(); i++) {
                RevenueStat stat = list.get(i);
                if (i > 0) sb.append(",");
                sb.append("{\"label\":\"").append(escapeJson(stat.getLabel()))
                  .append("\",\"orderCount\":").append(stat.getOrderCount())
                  .append(",\"totalAmount\":").append(round2(stat.getTotalAmount()))
                  .append("}");
            }
        }
        return sb.append("]").toString();
    }

    /**
     * 单品筛选下拉选项：已售单品 + 在售但尚未售出的商品/套餐（统一按 类型|名称 去重）
     */
    private List<ItemSalesStat> buildItemSalesOptions(List<ItemSalesStat> sold) {
        List<ItemSalesStat> options = new ArrayList<>();
        java.util.Set<String> seen = new java.util.HashSet<>();
        if (sold != null) {
            for (ItemSalesStat stat : sold) {
                seen.add(stat.getItemType() + "|" + stat.getItemName());
                options.add(stat);
            }
        }
        for (Product p : DataService.getProducts()) {
            if (seen.add("商品|" + p.getName())) {
                options.add(newItemSalesOption("商品", p.getName()));
            }
        }
        for (CardPackage pkg : DataService.getCardPackages()) {
            String type = "私教课包".equals(pkg.getCardType()) ? "课程" : "会员卡";
            if (seen.add(type + "|" + pkg.getName())) {
                options.add(newItemSalesOption(type, pkg.getName()));
            }
        }
        return options;
    }

    private ItemSalesStat newItemSalesOption(String itemType, String itemName) {
        ItemSalesStat stat = new ItemSalesStat();
        stat.setItemType(itemType);
        stat.setItemName(itemName);
        return stat;
    }

    private String itemSalesToJson(String date, String month, String itemType, String itemName,
            List<ItemSalesStat> options, List<ItemSalesStat> items, List<ItemSalesStat> days) {
        StringBuilder sb = new StringBuilder("{");
        sb.append("\"date\":\"").append(escapeJson(date)).append("\",");
        sb.append("\"month\":\"").append(escapeJson(month)).append("\",");
        sb.append("\"itemType\":\"").append(escapeJson(itemType)).append("\",");
        sb.append("\"itemName\":\"").append(escapeJson(itemName)).append("\",");
        sb.append("\"options\":").append(itemSalesListToJson(options)).append(",");
        sb.append("\"items\":").append(itemSalesListToJson(items)).append(",");
        sb.append("\"days\":").append(itemSalesListToJson(days));
        sb.append("}");
        return sb.toString();
    }

    private String itemSalesListToJson(List<ItemSalesStat> list) {
        StringBuilder sb = new StringBuilder("[");
        if (list != null) {
            for (int i = 0; i < list.size(); i++) {
                ItemSalesStat stat = list.get(i);
                if (i > 0) sb.append(",");
                sb.append("{\"itemType\":\"").append(escapeJson(stat.getItemType()))
                  .append("\",\"itemName\":\"").append(escapeJson(stat.getItemName()))
                  .append("\",\"label\":\"").append(escapeJson(stat.getLabel()))
                  .append("\",\"qty\":").append(stat.getQty())
                  .append(",\"totalAmount\":").append(round2(stat.getTotalAmount()))
                  .append(",\"dayQty\":").append(stat.getDayQty())
                  .append(",\"dayAmount\":").append(round2(stat.getDayAmount()))
                  .append(",\"monthQty\":").append(stat.getMonthQty())
                  .append(",\"monthAmount\":").append(round2(stat.getMonthAmount()))
                  .append("}");
            }
        }
        return sb.append("]").toString();
    }

    private String shiftsToJson(List<WorkShift> shifts) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < shifts.size(); i++) {
            WorkShift s = shifts.get(i);
            if (i > 0) sb.append(",");
            sb.append("{\"id\":").append(s.getId())
              .append(",\"staffName\":\"").append(escapeJson(s.getStaffName()))
              .append("\",\"position\":\"").append(escapeJson(s.getPosition()))
              .append("\",\"shiftDate\":\"").append(escapeJson(s.getShiftDate()))
              .append("\",\"startTime\":\"").append(escapeJson(s.getStartTime()))
              .append("\",\"endTime\":\"").append(escapeJson(s.getEndTime()))
              .append("\",\"status\":\"").append(escapeJson(s.getStatus()))
              .append("\",\"remark\":\"").append(escapeJson(s.getRemark()))
              .append("\",\"createTime\":\"").append(escapeJson(s.getCreateTime()))
              .append("\"}");
        }
        return sb.append("]").toString();
    }

    private double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }


    private String trim(String value) {
        return value == null ? "" : value.trim();
    }

    private int intParam(HttpServletRequest request, String name, int defaultValue) {
        try {
            return Integer.parseInt(trim(request.getParameter(name)));
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    private double doubleParam(HttpServletRequest request, String name, double defaultValue) {
        try {
            return Double.parseDouble(trim(request.getParameter(name)));
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    private String escapeJson(String str) {
        if (str == null) return "";
        return str.replace("\\", "\\\\")
                  .replace("\"", "\\\"")
                  .replace("\n", "\\n")
                  .replace("\r", "\\r")
                  .replace("\t", "\\t");
    }
}
