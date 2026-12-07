package com.gym.model;

/**
 * 套餐明细实体类 - 对应数据库 card_package_item 表
 * 存储每个套餐包含的具体商品和数量（如赠毛巾、赠饮）
 */
public class CardPackageItem {
    private int id;             // 明细ID
    private int packageId;      // 套餐ID
    private String itemName;    // 商品名称（冗余显示字段）
    private Integer productId;  // 商品ID（引用product.id）
    private int qty;            // 数量

    public CardPackageItem() {}

    // Getters and Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getPackageId() { return packageId; }
    public void setPackageId(int packageId) { this.packageId = packageId; }

    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }

    public Integer getProductId() { return productId; }
    public void setProductId(Integer productId) { this.productId = productId; }

    public int getQty() { return qty; }
    public void setQty(int qty) { this.qty = qty; }
}
