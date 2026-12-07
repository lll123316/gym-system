package com.gym.model;

/**
 * 销售订单明细实体类 - 对应数据库 sale_order_item 表
 * itemType：商品 / 会员卡 / 课程 / 门票
 */
public class SaleOrderItem {
    private int id;             // 明细ID
    private int orderId;        // 订单ID
    private String itemType;    // 明细类型（商品/会员卡/课程/门票）
    private Integer itemId;     // 商品ID或套餐ID
    private String itemName;    // 名称
    private double price;       // 单价
    private int qty;            // 数量
    private double subtotal;    // 小计

    public SaleOrderItem() {}

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getOrderId() { return orderId; }
    public void setOrderId(int orderId) { this.orderId = orderId; }

    public String getItemType() { return itemType; }
    public void setItemType(String itemType) { this.itemType = itemType; }

    public Integer getItemId() { return itemId; }
    public void setItemId(Integer itemId) { this.itemId = itemId; }

    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }

    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }

    public int getQty() { return qty; }
    public void setQty(int qty) { this.qty = qty; }

    public double getSubtotal() { return subtotal; }
    public void setSubtotal(double subtotal) { this.subtotal = subtotal; }
}
