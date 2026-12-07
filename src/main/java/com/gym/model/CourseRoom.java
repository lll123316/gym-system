package com.gym.model;

/**
 * 教室/场地实体类 - 对应数据库 course_room 表
 * 用于教练排课与场地时间冲突校验
 */
public class CourseRoom {
    private int id;             // 场地ID
    private String name;        // 场地名称
    private String type;        // 场地类型（瑜伽室/拳击房/私教室）
    private int status;         // 状态(1启用 0停用)
    private String remark;      // 备注

    public CourseRoom() {}

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public int getStatus() { return status; }
    public void setStatus(int status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
