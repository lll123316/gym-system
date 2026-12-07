package com.gym.model;

/**
 * 课程/场地预约实体类 - 对应数据库 course_booking 表
 * 状态：已预约 / 已核销 / 已取消
 */
public class CourseBooking {
    private int id;             // 预约ID
    private int roomId;         // 教室/场地ID
    private String roomName;    // 场地名称
    private String courseName;  // 课程名称
    private String coachName;   // 教练姓名
    private String bookingDate; // 上课日期（yyyy-MM-dd）
    private String startTime;   // 开始时间（HH:mm）
    private String endTime;     // 结束时间（HH:mm）
    private String memberName;  // 预约会员姓名
    private int memberId;       // 预约会员ID（0 表示未关联会员，如未建档学员）
    private double amount;      // 课程费用（可0）
    private String status;      // 状态（已预约/已核销/已取消）
    private String remark;      // 备注
    private String createTime;  // 登记时间

    public CourseBooking() {}

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getRoomId() { return roomId; }
    public void setRoomId(int roomId) { this.roomId = roomId; }

    public String getRoomName() { return roomName; }
    public void setRoomName(String roomName) { this.roomName = roomName; }

    public String getCourseName() { return courseName; }
    public void setCourseName(String courseName) { this.courseName = courseName; }

    public String getCoachName() { return coachName; }
    public void setCoachName(String coachName) { this.coachName = coachName; }

    public String getBookingDate() { return bookingDate; }
    public void setBookingDate(String bookingDate) { this.bookingDate = bookingDate; }

    public String getStartTime() { return startTime; }
    public void setStartTime(String startTime) { this.startTime = startTime; }

    public String getEndTime() { return endTime; }
    public void setEndTime(String endTime) { this.endTime = endTime; }

    public String getMemberName() { return memberName; }
    public void setMemberName(String memberName) { this.memberName = memberName; }

    public int getMemberId() { return memberId; }
    public void setMemberId(int memberId) { this.memberId = memberId; }

    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }
}
