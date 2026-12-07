package com.gym.model;

/**
 * 会员卡套餐实体类 - 对应数据库 card_package 表
 */
public class CardPackage {
    private int id;                 // 套餐ID
    private String name;            // 套餐名称（如：畅练月卡、尊享年卡）
    private String cardType;        // 卡类别（次卡/月卡/季卡/年卡/私教课包）
    private double price;           // 套餐价格
    private int validDays;          // 有效天数
    private int times;              // 包含次数（次卡/私教课包，0为不限次）
    private String suitableCrowd;   // 适用人群
    private String description;     // 套餐简介
    private int status;             // 状态(1上架 0下架)

    public CardPackage() {}

    // Getters and Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getCardType() { return cardType; }
    public void setCardType(String cardType) { this.cardType = cardType; }

    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }

    public int getValidDays() { return validDays; }
    public void setValidDays(int validDays) { this.validDays = validDays; }

    public int getTimes() { return times; }
    public void setTimes(int times) { this.times = times; }

    public String getSuitableCrowd() { return suitableCrowd; }
    public void setSuitableCrowd(String suitableCrowd) { this.suitableCrowd = suitableCrowd; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public int getStatus() { return status; }
    public void setStatus(int status) { this.status = status; }
}
