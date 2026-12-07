package com.gym.model;

/**
 * 会员实体类 - 对应数据库 member 表
 * 健身房会员：扩展持卡类型与到期日期
 */
public class Member {
    private int id;                 // 会员ID
    private String memberNo;        // 会员编号
    private String name;            // 会员姓名
    private String phone;           // 联系电话
    private String cardType;        // 持卡类型（次卡/月卡/季卡/年卡/私教课包）
    private String expireDate;      // 卡到期日期
    private int remainingTimes;     // 剩余次数（次卡/私教课包）
    private String coachName;       // 教练姓名（可不填）
    private String consultantName;  // 会籍姓名（可不填）
    private String remark;          // 备注
    private String createTime;      // 创建时间

    public Member() {}

    // Getters and Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getMemberNo() { return memberNo; }
    public void setMemberNo(String memberNo) { this.memberNo = memberNo; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getCardType() { return cardType; }
    public void setCardType(String cardType) { this.cardType = cardType; }

    public String getExpireDate() { return expireDate; }
    public void setExpireDate(String expireDate) { this.expireDate = expireDate; }

    public int getRemainingTimes() { return remainingTimes; }
    public void setRemainingTimes(int remainingTimes) { this.remainingTimes = remainingTimes; }

    public String getCoachName() { return coachName; }
    public void setCoachName(String coachName) { this.coachName = coachName; }

    public String getConsultantName() { return consultantName; }
    public void setConsultantName(String consultantName) { this.consultantName = consultantName; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }
}
