package com.gym.model;

/**
 * 商品实体类 - 对应数据库 product 表
 * 由原KTV酒水商品改造：运动饮料/补剂/训练用品
 */
public class Product {
    private int id;             // 商品ID
    private String name;        // 商品名称
    private double price;       // 单价
    private String unit;        // 单位（瓶/罐/份/件）
    private String category;    // 分类（饮料/补剂/用品）
    private int hot;            // 是否高频商品(1是 0否)
    private int status;         // 状态(1上架 0下架)

    public Product() {}

    public Product(int id, String name, double price, String unit) {
        this.id = id;
        this.name = name;
        this.price = price;
        this.unit = unit;
    }

    // Getters and Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }

    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public int getHot() { return hot; }
    public void setHot(int hot) { this.hot = hot; }

    public int getStatus() { return status; }
    public void setStatus(int status) { this.status = status; }
}
