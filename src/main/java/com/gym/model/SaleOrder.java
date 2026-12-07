package com.gym.model;

/**
 * 销售订单实体类 - 对应数据库 sale_order 表
 * 支持零售、办卡、买课、散客门票
 */
public class SaleOrder {
    private int id;                 // 订单ID
    private String orderNo;         // 订单号
    private String orderType;       // 订单类型（商品零售/办卡/买课/散客门票/综合）
    private Integer memberId;       // 关联会员ID（可空）
    private String memberName;      // 会员姓名（可空）
    private double totalAmount;     // 订单金额
    private String payMethod;       // 支付方式（微信/支付宝/现金/银行卡）
    private String status;          // 状态
    private String operator;        // 收银员
    private String staffName;       // 教练 / 会籍姓名（办卡订单）
    private String staffPosition;   // 教练 / 会籍岗位（教练/会籍）
    private String remark;          // 备注
    private String createTime;      // 下单时间
    private String itemSummary;     // 明细摘要（列表展示用，非表字段）

    public SaleOrder() {}

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getOrderNo() { return orderNo; }
    public void setOrderNo(String orderNo) { this.orderNo = orderNo; }

    public String getOrderType() { return orderType; }
    public void setOrderType(String orderType) { this.orderType = orderType; }

    public Integer getMemberId() { return memberId; }
    public void setMemberId(Integer memberId) { this.memberId = memberId; }

    public String getMemberName() { return memberName; }
    public void setMemberName(String memberName) { this.memberName = memberName; }

    public double getTotalAmount() { return totalAmount; }
    public void setTotalAmount(double totalAmount) { this.totalAmount = totalAmount; }

    public String getPayMethod() { return payMethod; }
    public void setPayMethod(String payMethod) { this.payMethod = payMethod; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getOperator() { return operator; }
    public void setOperator(String operator) { this.operator = operator; }

    public String getStaffName() { return staffName; }
    public void setStaffName(String staffName) { this.staffName = staffName; }

    public String getStaffPosition() { return staffPosition; }
    public void setStaffPosition(String staffPosition) { this.staffPosition = staffPosition; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }

    public String getItemSummary() { return itemSummary; }
    public void setItemSummary(String itemSummary) { this.itemSummary = itemSummary; }
}
