package com.gym.service;

import com.gym.dao.*;
import com.gym.model.*;
import com.gym.util.DBUtil;

import java.util.ArrayList;
import java.util.List;

/**
 * 数据服务类 - 统一数据访问入口
 * 所有数据均从数据库读取，数据库不可用时返回空数据
 */
public class DataService {

    private static ProductDAO productDAO = new ProductDAO();
    private static CardPackageDAO cardPackageDAO = new CardPackageDAO();
    private static WorkShiftDAO workShiftDAO = new WorkShiftDAO();
    private static MemberDAO memberDAO = new MemberDAO();
    private static CourseRoomDAO courseRoomDAO = new CourseRoomDAO();
    private static CourseBookingDAO courseBookingDAO = new CourseBookingDAO();
    private static CheckInRecordDAO checkInRecordDAO = new CheckInRecordDAO();
    private static SaleOrderDAO saleOrderDAO = new SaleOrderDAO();

    private static boolean dbAvailable = false;

    static {
        dbAvailable = DBUtil.testConnection();
        if (dbAvailable) {
            System.out.println("【健身房管理系统】数据库连接成功，使用数据库模式");
        } else {
            System.out.println("【健身房管理系统】数据库连接失败！");
        }
    }

    public static boolean isDbAvailable() {
        return dbAvailable;
    }

    public static void checkDbConnection() {
        dbAvailable = DBUtil.testConnection();
    }

    // ==================== 会员卡套餐操作 ====================

    public static List<CardPackage> getCardPackages() {
        if (dbAvailable) {
            try {
                return cardPackageDAO.findAll();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return new ArrayList<>();
    }

    public static CardPackage getCardPackageById(int id) {
        if (dbAvailable) {
            try {
                return cardPackageDAO.findById(id);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return null;
    }

    /**
     * 按卡类型查找上架套餐（新增会员自动生成办卡流水用）
     */
    public static CardPackage getCardPackageForCard(String cardType, int times) {
        if (dbAvailable) {
            try {
                return cardPackageDAO.findForCard(cardType, times);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return null;
    }

    public static List<CardPackageItem> getCardPackageItems(int packageId) {
        if (dbAvailable) {
            try {
                return cardPackageDAO.findItemsByPackageId(packageId);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return new ArrayList<>();
    }

    public static List<CardPackage> getAllCardPackages() {
        if (dbAvailable) {
            try {
                return cardPackageDAO.findAllWithOff();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return new ArrayList<>();
    }

    public static boolean addCardPackage(CardPackage mp) {
        if (dbAvailable) {
            try {
                return cardPackageDAO.insert(mp);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return false;
    }

    public static boolean updateCardPackage(CardPackage mp) {
        if (dbAvailable) {
            try {
                return cardPackageDAO.update(mp);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return false;
    }

    public static boolean addCardPackageItem(CardPackageItem item) {
        if (dbAvailable) {
            try {
                return cardPackageDAO.insertItem(item);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return false;
    }

    public static boolean clearCardPackageItems(int packageId) {
        if (dbAvailable) {
            try {
                return cardPackageDAO.deleteItemsByPackageId(packageId);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return false;
    }

    public static boolean deleteCardPackage(int id) {
        if (dbAvailable) {
            try {
                return cardPackageDAO.delete(id);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return false;
    }

    /**
     * 切换套餐上下架状态
     */
    public static boolean updateCardPackageStatus(int id, int status) {
        if (dbAvailable) {
            try {
                return cardPackageDAO.updateStatus(id, status);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return false;
    }

    // ==================== 商品操作 ====================

    public static List<Product> getProducts() {
        if (dbAvailable) {
            try {
                return productDAO.findAll();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return new ArrayList<>();
    }

    public static List<Product> getAllProducts() {
        if (dbAvailable) {
            try {
                return productDAO.findAllWithOff();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return new ArrayList<>();
    }

    public static boolean addProduct(Product item) {
        if (dbAvailable) {
            try {
                return productDAO.insert(item);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return false;
    }

    public static boolean updateProduct(Product item) {
        if (dbAvailable) {
            try {
                return productDAO.update(item);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return false;
    }

    public static boolean deleteProduct(int id) {
        if (dbAvailable) {
            try {
                return productDAO.delete(id);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return false;
    }

    /**
     * 切换商品上下架状态
     */
    public static boolean updateProductStatus(int id, int status) {
        if (dbAvailable) {
            try {
                return productDAO.updateStatus(id, status);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return false;
    }

    /**
     * 按ID查询在售商品（结算服务端定价用，下架商品返回 null）
     */
    public static Product getProductById(int id) {
        if (dbAvailable) {
            try {
                Product p = productDAO.findById(id);
                if (p != null && p.getStatus() == 1) return p;
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return null;
    }

    // ==================== 会员操作 ====================

    public static List<Member> getMembers() {
        if (dbAvailable) {
            try {
                return memberDAO.findAll();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return new ArrayList<>();
    }

    public static List<Member> searchMembers(String keyword) {
        if (dbAvailable) {
            try {
                return memberDAO.search(keyword);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return new ArrayList<>();
    }

    public static Member getMemberById(int id) {
        if (dbAvailable) {
            try {
                return memberDAO.findById(id);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return null;
    }

    /**
     * 按姓名查询会员（同名时取最早建档的一条，仅用于兼容展示；课程核销扣次已改为按会员ID）
     */
    public static Member getMemberByName(String name) {
        if (dbAvailable && name != null && !name.trim().isEmpty()) {
            try {
                return memberDAO.findByName(name.trim());
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return null;
    }

    /**
     * 按姓名解析唯一会员ID：姓名在会员表中恰好匹配一位会员时返回其ID，否则返回 0
     * （未建档或同名多人不自动关联，避免核销时张冠李戴）
     */
    public static int findUniqueMemberIdByName(String name) {
        if (dbAvailable && name != null && !name.trim().isEmpty()) {
            try {
                List<Integer> ids = memberDAO.findIdsByName(name.trim());
                if (ids.size() == 1) return ids.get(0);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return 0;
    }

    public static boolean addMember(Member member) {
        if (dbAvailable) {
            try {
                return memberDAO.insert(member);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return false;
    }

    /**
     * 更新会员基本信息
     */
    public static boolean updateMember(Member member) {
        if (dbAvailable) {
            try {
                return memberDAO.update(member);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return false;
    }

    /**
     * 更新会员持卡信息（办卡/续费/买课）
     */
    public static boolean updateMemberCard(int id, String cardType, String expireDate, int remainingTimes) {
        if (dbAvailable) {
            try {
                return memberDAO.updateCardInfo(id, cardType, expireDate, remainingTimes);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return false;
    }

    /**
     * 核销一次会员次数
     */
    public static boolean decrementMemberTimes(int id) {
        if (dbAvailable) {
            try {
                return memberDAO.decrementRemainingTimes(id);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return false;
    }

    /**
     * 回补一次会员次数（课程核销状态更新失败时使用）
     */
    public static boolean incrementMemberTimes(int id) {
        if (dbAvailable) {
            try {
                return memberDAO.incrementRemainingTimes(id);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return false;
    }

    public static int countTodayNewMembers() {
        if (dbAvailable) {
            try {
                return memberDAO.countTodayNew();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return 0;
    }

    public static boolean deleteMember(int id) {
        if (dbAvailable) {
            try {
                return memberDAO.delete(id);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return false;
    }

    // ==================== 教室/场地操作 ====================

    public static List<CourseRoom> getCourseRooms() {
        if (dbAvailable) {
            try {
                return courseRoomDAO.findAll();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return new ArrayList<>();
    }

    public static CourseRoom getCourseRoomById(int id) {
        if (dbAvailable) {
            try {
                return courseRoomDAO.findById(id);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return null;
    }

    /**
     * 查询所有场地（含停用，后台管理用）
     */
    public static List<CourseRoom> getAllCourseRooms() {
        if (dbAvailable) {
            try {
                return courseRoomDAO.findAllWithOff();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return new ArrayList<>();
    }

    public static boolean addCourseRoom(CourseRoom room) {
        if (dbAvailable) {
            try {
                return courseRoomDAO.insert(room);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return false;
    }

    public static boolean updateCourseRoom(CourseRoom room) {
        if (dbAvailable) {
            try {
                return courseRoomDAO.update(room);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return false;
    }

    /**
     * 删除场地（存在课程排期记录时不允许删除）
     */
    public static boolean deleteCourseRoom(int id) {
        if (dbAvailable) {
            try {
                if (courseBookingDAO.countByRoom(id) > 0) return false;
                return courseRoomDAO.delete(id);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return false;
    }

    /**
     * 统计场地关联的课程排期记录数
     */
    public static int countCourseRoomBookings(int id) {
        if (dbAvailable) {
            try {
                return courseBookingDAO.countByRoom(id);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return 0;
    }


    // ==================== 课程预约操作 ====================

    public static List<CourseBooking> getCourseBookings(String date) {
        if (dbAvailable) {
            try {
                return courseBookingDAO.findByDate(date);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return new ArrayList<>();
    }

    /**
     * 查询全部课程预约记录（会员选课查询用）
     */
    public static List<CourseBooking> getAllCourseBookings() {
        if (dbAvailable) {
            try {
                return courseBookingDAO.findAll();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return new ArrayList<>();
    }

    /**
     * 查询某位会员的课程预约记录（会员卡记录弹窗用）
     */
    public static List<CourseBooking> getCourseBookingsByMember(int memberId, int limit) {
        if (dbAvailable) {
            try {
                return courseBookingDAO.findByMemberId(memberId, limit);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return new ArrayList<>();
    }

    /**
     * 按日期（可空=全部日期）与关键字模糊查询课程预约
     */
    public static List<CourseBooking> searchCourseBookings(String date, String keyword) {
        if (dbAvailable) {
            try {
                return courseBookingDAO.search(date, keyword);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return new ArrayList<>();
    }

    /**
     * 查询同一课程场次下未取消的学员记录（批量添加学员去重用）
     */
    public static List<CourseBooking> getCourseBookingsBySession(int roomId, String courseName, String coachName,
                                                                 String date, String startTime, String endTime) {
        if (dbAvailable) {
            try {
                return courseBookingDAO.findBySession(roomId, courseName, coachName, date, startTime, endTime);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return new ArrayList<>();
    }

    public static CourseBooking getCourseBookingById(int id) {
        if (dbAvailable) {
            try {
                return courseBookingDAO.findById(id);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return null;
    }

    public static boolean hasCourseConflict(int roomId, String date, String startTime, String endTime,
                                            String courseName, String coachName) {
        return getCourseConflictMessage(roomId, "", date, startTime, endTime, courseName, coachName, 0) != null;
    }

    /**
     * 课程冲突校验（同一场地或同一教练同一时段已有其他课程），返回冲突说明；无冲突返回 null
     */
    public static String getCourseConflictMessage(int roomId, String roomName, String date, String startTime,
                                                  String endTime, String courseName, String coachName, int excludeId) {
        if (dbAvailable) {
            try {
                return courseBookingDAO.findConflict(roomId, roomName, date, startTime, endTime, courseName, coachName, excludeId);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return null;
    }

    /**
     * 修改同一课程场次全部学员的课程金额（自定义课程价格），返回更新条数
     */
    public static int updateCourseSessionAmount(int bookingId, double amount) {
        if (dbAvailable) {
            try {
                return courseBookingDAO.updateSessionAmount(bookingId, amount);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return 0;
    }

    public static boolean addCourseBooking(CourseBooking booking) {
        if (dbAvailable) {
            try {
                return courseBookingDAO.insert(booking);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return false;
    }

    /**
     * 新增课程预约并同步扣减私教课包次数（同一事务）
     */
    public static CourseCheckoutResult addCourseBookingWithDeduction(CourseBooking booking) {
        CourseCheckoutResult result = new CourseCheckoutResult();
        if (dbAvailable) {
            try {
                return courseBookingDAO.addBookingWithDeduction(booking);
            } catch (Exception e) {
                e.printStackTrace();
                result.setError("预约失败：" + e.getMessage());
                return result;
            }
        }
        result.setError("数据库不可用，无法预约");
        return result;
    }

    /**
     * 统一状态流转：按规则扣减/返还私教课包次数并更新状态、备注
     */
    public static CourseCheckoutResult changeCourseBookingStatus(int id, String status, int memberId,
                                                                 boolean manual, String remark) {
        CourseCheckoutResult result = new CourseCheckoutResult();
        if (dbAvailable) {
            try {
                return courseBookingDAO.changeBookingStatus(id, status, memberId, manual, remark);
            } catch (Exception e) {
                e.printStackTrace();
                result.setError("状态更新失败：" + e.getMessage());
                return result;
            }
        }
        result.setError("数据库不可用，无法更新状态");
        return result;
    }

    /**
     * 自动核销已过结束时间的预约课程，返回更新条数
     */
    public static int autoCompleteExpiredBookings() {
        if (dbAvailable) {
            try {
                return courseBookingDAO.autoCompleteExpiredBookings();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return 0;
    }

    public static boolean updateCourseBookingStatus(int id, String status) {
        if (dbAvailable) {
            try {
                return courseBookingDAO.updateStatus(id, status);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return false;
    }

    /**
     * 同时更新课程预约状态与备注
     */
    public static boolean updateCourseBookingStatusAndRemark(int id, String status, String remark) {
        if (dbAvailable) {
            try {
                return courseBookingDAO.updateStatusAndRemark(id, status, remark);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return false;
    }

    /**
     * 事务性核销课程：按会员ID扣次 + 更新课程状态在同一事务内完成
     */
    public static CourseCheckoutResult completeCourseBooking(int id) {
        return completeCourseBooking(id, 0);
    }

    /**
     * 事务性核销课程，memberId > 0 时按用户选择的会员（同名冲突场景）核销
     */
    public static CourseCheckoutResult completeCourseBooking(int id, int memberId) {
        return completeCourseBooking(id, memberId, null);
    }

    /**
     * 事务性核销课程，remark 非 null 时在同一事务内写入备注
     */
    public static CourseCheckoutResult completeCourseBooking(int id, int memberId, String remark) {
        CourseCheckoutResult result = new CourseCheckoutResult();
        if (dbAvailable) {
            try {
                return courseBookingDAO.completeBooking(id, memberId, remark);
            } catch (Exception e) {
                e.printStackTrace();
                result.setError("核销失败：" + e.getMessage());
                return result;
            }
        }
        result.setError("数据库不可用，无法核销");
        return result;
    }

    public static boolean deleteCourseBooking(int id) {
        if (dbAvailable) {
            try {
                return courseBookingDAO.delete(id);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return false;
    }

    public static int countPendingCoursesToday() {
        if (dbAvailable) {
            try {
                return courseBookingDAO.countPendingToday();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return 0;
    }

    // ==================== 入场核销操作 ====================

    public static boolean addCheckInRecord(CheckInRecord record) {
        if (dbAvailable) {
            try {
                return checkInRecordDAO.insert(record);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return false;
    }

    public static int countTodayCheckIns() {
        if (dbAvailable) {
            try {
                return checkInRecordDAO.countToday();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return 0;
    }

    public static int countTodayWalkIns() {
        if (dbAvailable) {
            try {
                return checkInRecordDAO.countTodayWalkIns();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return 0;
    }

    public static List<CheckInRecord> getTodayCheckIns() {
        if (dbAvailable) {
            try {
                return checkInRecordDAO.findToday();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return new ArrayList<>();
    }

    /**
     * 按日期范围、关键字和入场类型查询入场核销记录
     */
    public static List<CheckInRecord> getCheckInRecords(String startDate, String endDate,
                                                        String keyword, String entryType, int limit) {
        if (dbAvailable) {
            try {
                return checkInRecordDAO.findByFilter(startDate, endDate, keyword, entryType, limit);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return new ArrayList<>();
    }

    public static boolean hasPendingCheckInToday(int memberId) {
        if (dbAvailable) {
            try {
                return checkInRecordDAO.existsPendingTodayByMember(memberId);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return false;
    }

    public static CheckInRecord getCheckInById(int id) {
        if (dbAvailable) {
            try {
                return checkInRecordDAO.findById(id);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return null;
    }

    /**
     * 查询某会员的入场核销记录
     */
    public static List<CheckInRecord> getCheckInsByMember(int memberId, int limit) {
        if (dbAvailable) {
            try {
                return checkInRecordDAO.findByMemberId(memberId, limit);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return new ArrayList<>();
    }

    /**
     * 办理退场：记录退场时间与退场操作员
     */
    public static boolean checkoutCheckIn(int recordId, String operator) {
        if (dbAvailable) {
            try {
                return checkInRecordDAO.checkout(recordId, operator);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return false;
    }

    /**
     * 今日仍在场（已入场未退场）的记录
     */
    public static List<CheckInRecord> getPendingCheckIns() {
        if (dbAvailable) {
            try {
                return checkInRecordDAO.findPendingToday();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return new ArrayList<>();
    }

    /**
     * 按退场日期范围、关键字和入场类型查询退场记录
     */
    public static List<CheckInRecord> getCheckoutRecords(String startDate, String endDate,
                                                         String keyword, String entryType, int limit) {
        if (dbAvailable) {
            try {
                return checkInRecordDAO.findCheckedOut(startDate, endDate, keyword, entryType, limit);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return new ArrayList<>();
    }


    // ==================== 销售订单操作 ====================

    public static boolean createSaleOrder(SaleOrder order, List<SaleOrderItem> items) {
        if (dbAvailable) {
            try {
                return saleOrderDAO.create(order, items);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return false;
    }

    public static List<SaleOrder> getRecentSaleOrders(int limit) {
        if (dbAvailable) {
            try {
                return saleOrderDAO.findRecent(limit);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return new ArrayList<>();
    }

    public static List<SaleOrder> searchSaleOrders(String keyword, int limit) {
        if (dbAvailable) {
            try {
                return saleOrderDAO.search(keyword, limit);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return new ArrayList<>();
    }

    /**
     * 查询某会员的订单流水
     */
    public static List<SaleOrder> getSaleOrdersByMember(int memberId, int limit) {
        if (dbAvailable) {
            try {
                return saleOrderDAO.findByMemberId(memberId, limit);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return new ArrayList<>();
    }

    public static List<SaleOrderItem> getSaleOrderItems(int orderId) {
        if (dbAvailable) {
            try {
                return saleOrderDAO.findItemsByOrderId(orderId);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return new ArrayList<>();
    }

    /**
     * 根据ID查询订单
     */
    public static SaleOrder getSaleOrderById(int orderId) {
        if (dbAvailable) {
            try {
                return saleOrderDAO.findById(orderId);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return null;
    }

    /**
     * 退款 / 撤销订单
     */
    public static boolean refundSaleOrder(int orderId) {
        if (dbAvailable) {
            try {
                return saleOrderDAO.refund(orderId);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return false;
    }

    /**
     * 设置办卡订单关联的教练 / 会籍（staffName 为空表示清除关联）
     */
    public static boolean updateSaleOrderStaff(int orderId, String staffName, String staffPosition) {
        if (dbAvailable) {
            try {
                return saleOrderDAO.updateStaff(orderId, staffName, staffPosition);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return false;
    }

    public static double getTodayRevenue() {
        if (dbAvailable) {
            try {
                return saleOrderDAO.sumTodayRevenue();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return 0;
    }

    /**
     * 统计时间区间内已支付订单汇总（startDate 含，endDate 不含）
     */
    public static RevenueStat getRevenueSummary(String startDate, String endDate) {
        if (dbAvailable) {
            try {
                return saleOrderDAO.sumPaidOrders(startDate, endDate);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return new RevenueStat(null, 0, 0);
    }

    /**
     * 按订单类型统计已支付订单
     */
    public static List<RevenueStat> getRevenueByType(String startDate, String endDate) {
        if (dbAvailable) {
            try {
                return saleOrderDAO.sumPaidByType(startDate, endDate);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return new ArrayList<>();
    }

    /**
     * 按支付方式统计已支付订单
     */
    public static List<RevenueStat> getRevenueByPayMethod(String startDate, String endDate) {
        if (dbAvailable) {
            try {
                return saleOrderDAO.sumPaidByPayMethod(startDate, endDate);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return new ArrayList<>();
    }

    /**
     * 按天统计已支付订单
     */
    public static List<RevenueStat> getRevenueByDay(String startDate, String endDate) {
        if (dbAvailable) {
            try {
                return saleOrderDAO.sumPaidByDay(startDate, endDate);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return new ArrayList<>();
    }

    /**
     * 查询全部已售单品（商品/套餐/门票），用于营收页单品筛选
     */
    public static List<ItemSalesStat> getSoldItems() {
        if (dbAvailable) {
            try {
                return saleOrderDAO.findSoldItems();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return new ArrayList<>();
    }

    /**
     * 按单品统计指定日期与月份的销量、销售额
     */
    public static List<ItemSalesStat> getItemSales(String date, String month, String rangeStart, String rangeEnd,
            String itemType, String itemName) {
        if (dbAvailable) {
            try {
                return saleOrderDAO.sumItemSales(date, month, rangeStart, rangeEnd, itemType, itemName);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return new ArrayList<>();
    }

    /**
     * 按天统计某单品的销量与销售额
     */
    public static List<ItemSalesStat> getItemSalesByDay(String startDate, String endDate,
            String itemType, String itemName) {
        if (dbAvailable) {
            try {
                return saleOrderDAO.sumItemSalesByDay(startDate, endDate, itemType, itemName);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return new ArrayList<>();
    }

    // ==================== 班次操作 ====================

    public static List<WorkShift> getWorkShifts() {
        if (dbAvailable) {
            try {
                return workShiftDAO.findAll();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return new ArrayList<>();
    }

    public static List<WorkShift> searchWorkShifts(String keyword) {
        if (dbAvailable) {
            try {
                return workShiftDAO.search(keyword);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return new ArrayList<>();
    }

    /**
     * 员工排班中的教练 / 会籍（去重，仅「教练」「会籍」岗位）
     */
    public static List<WorkShift> getOrderStaffs(String keyword) {
        if (dbAvailable) {
            try {
                return workShiftDAO.findStaff(keyword);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return new ArrayList<>();
    }

    /**
     * 员工排班中是否存在该岗位（教练/会籍）的该员工
     */
    public static boolean orderStaffExists(String staffName, String position) {
        if (dbAvailable) {
            try {
                return workShiftDAO.staffExists(staffName, position);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return false;
    }

    public static boolean addWorkShift(WorkShift ws) {
        if (dbAvailable) {
            try {
                return workShiftDAO.insert(ws);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return false;
    }

    public static boolean updateWorkShift(WorkShift ws) {
        if (dbAvailable) {
            try {
                return workShiftDAO.update(ws);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return false;
    }

    public static boolean deleteWorkShift(int id) {
        if (dbAvailable) {
            try {
                return workShiftDAO.delete(id);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return false;
    }
}

