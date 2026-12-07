package com.gym.model;

/**
 * 单品销售统计项 - 用于营收页「商品 / 套餐销售统计」
 * itemType：商品 / 会员卡 / 课程 / 门票（会员卡、课程明细均来自卡套餐）
 * qty、totalAmount 用于已售单品列表（累计）与每日明细（当日）；
 * dayQty/dayAmount、monthQty/monthAmount 用于按日、按月统计单品的销量与销售额。
 */
public class ItemSalesStat {
    private String itemType;    // 明细类型（商品/会员卡/课程/门票）
    private String itemName;    // 单品名称
    private String label;       // 统计项标签（每日明细中的日期 yyyy-MM-dd）
    private int qty;            // 销量（已售列表累计 / 每日明细当日）
    private double totalAmount; // 销售额（已售列表累计 / 每日明细当日）
    private int dayQty;         // 当日销量
    private double dayAmount;   // 当日销售额
    private int monthQty;       // 当月销量
    private double monthAmount; // 当月销售额

    public String getItemType() { return itemType; }
    public void setItemType(String itemType) { this.itemType = itemType; }

    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }

    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }

    public int getQty() { return qty; }
    public void setQty(int qty) { this.qty = qty; }

    public double getTotalAmount() { return totalAmount; }
    public void setTotalAmount(double totalAmount) { this.totalAmount = totalAmount; }

    public int getDayQty() { return dayQty; }
    public void setDayQty(int dayQty) { this.dayQty = dayQty; }

    public double getDayAmount() { return dayAmount; }
    public void setDayAmount(double dayAmount) { this.dayAmount = dayAmount; }

    public int getMonthQty() { return monthQty; }
    public void setMonthQty(int monthQty) { this.monthQty = monthQty; }

    public double getMonthAmount() { return monthAmount; }
    public void setMonthAmount(double monthAmount) { this.monthAmount = monthAmount; }
}
