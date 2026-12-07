package com.gym.model;

/**
 * 营收统计项 - 用于按日/按月统计的分组汇总（日期 / 订单类型 / 支付方式）
 */
public class RevenueStat {
    private String label;        // 统计项名称（日期 / 订单类型 / 支付方式）
    private int orderCount;      // 订单数
    private double totalAmount;  // 营收金额

    public RevenueStat() {}

    public RevenueStat(String label, int orderCount, double totalAmount) {
        this.label = label;
        this.orderCount = orderCount;
        this.totalAmount = totalAmount;
    }

    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }

    public int getOrderCount() { return orderCount; }
    public void setOrderCount(int orderCount) { this.orderCount = orderCount; }

    public double getTotalAmount() { return totalAmount; }
    public void setTotalAmount(double totalAmount) { this.totalAmount = totalAmount; }
}
