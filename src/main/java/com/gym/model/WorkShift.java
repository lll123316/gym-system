package com.gym.model;

/**
 * 班次实体类 - 对应数据库 work_shift 表
 * 记录健身房员工的排班信息（前台/店长/教练）
 */
public class WorkShift {
    private int id;                 // 班次ID
    private String staffName;       // 人员姓名
    private String position;        // 职位
    private String shiftDate;       // 上班日期
    private String startTime;       // 上班时间
    private String endTime;         // 下班时间
    private String status;          // 状态（在岗/已下班/休息）
    private String remark;          // 备注
    private String createTime;      // 创建时间

    public WorkShift() {}

    // Getters and Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getStaffName() { return staffName; }
    public void setStaffName(String staffName) { this.staffName = staffName; }

    public String getPosition() { return position; }
    public void setPosition(String position) { this.position = position; }

    public String getShiftDate() { return shiftDate; }
    public void setShiftDate(String shiftDate) { this.shiftDate = shiftDate; }

    public String getStartTime() { return startTime; }
    public void setStartTime(String startTime) { this.startTime = startTime; }

    public String getEndTime() { return endTime; }
    public void setEndTime(String endTime) { this.endTime = endTime; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }
}
