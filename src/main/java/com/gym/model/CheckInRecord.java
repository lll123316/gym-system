package com.gym.model;

/**
 * 入场核销记录实体类 - 对应数据库 check_in_record 表
 * 记录会员签到或散客门票入场
 */
public class CheckInRecord {
    private int id;                 // 记录ID
    private Integer memberId;       // 会员ID（散客为空）
    private String memberName;      // 会员/散客姓名
    private String memberNo;        // 会员编号
    private String phone;           // 联系电话
    private String entryType;       // 入场类型（会员核销/散客门票）
    private String cardType;        // 核销时的卡类型
    private int remainingTimes;     // 核销后剩余次数
    private double amount;          // 本次金额（散客门票）
    private String payMethod;       // 支付方式
    private String operator;        // 操作员
    private String checkInTime;     // 入场时间
    private String checkOutTime;    // 退场时间（为空表示在场）
    private String checkOutOperator; // 退场操作员
    private String remark;          // 备注

    public CheckInRecord() {}

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public Integer getMemberId() { return memberId; }
    public void setMemberId(Integer memberId) { this.memberId = memberId; }

    public String getMemberName() { return memberName; }
    public void setMemberName(String memberName) { this.memberName = memberName; }

    public String getMemberNo() { return memberNo; }
    public void setMemberNo(String memberNo) { this.memberNo = memberNo; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getEntryType() { return entryType; }
    public void setEntryType(String entryType) { this.entryType = entryType; }

    public String getCardType() { return cardType; }
    public void setCardType(String cardType) { this.cardType = cardType; }

    public int getRemainingTimes() { return remainingTimes; }
    public void setRemainingTimes(int remainingTimes) { this.remainingTimes = remainingTimes; }

    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }

    public String getPayMethod() { return payMethod; }
    public void setPayMethod(String payMethod) { this.payMethod = payMethod; }

    public String getOperator() { return operator; }
    public void setOperator(String operator) { this.operator = operator; }

    public String getCheckInTime() { return checkInTime; }
    public void setCheckInTime(String checkInTime) { this.checkInTime = checkInTime; }

    public String getCheckOutTime() { return checkOutTime; }
    public void setCheckOutTime(String checkOutTime) { this.checkOutTime = checkOutTime; }

    public String getCheckOutOperator() { return checkOutOperator; }
    public void setCheckOutOperator(String checkOutOperator) { this.checkOutOperator = checkOutOperator; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
