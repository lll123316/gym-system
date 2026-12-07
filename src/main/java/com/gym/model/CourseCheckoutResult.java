package com.gym.model;

import java.util.List;

/**
 * 课程核销结果 - 事务性核销（扣次 + 状态更新在同一事务内完成）的返回对象
 */
public class CourseCheckoutResult {
    private boolean success;       // 是否核销成功
    private String error = "";     // 失败原因（成功时为空）
    private boolean deducted;      // 是否扣减了剩余次数
    private boolean refunded;      // 是否返还了剩余次数（状态改为已取消）
    private String memberName = ""; // 被扣次/返还的会员姓名
    private int remainingTimes = -1; // 扣次后的剩余次数（未扣次为 -1）
    private List<Member> candidates; // 同名会员候选（需用户选择时返回）

    public boolean isSuccess() { return success; }
    public void setSuccess(boolean success) { this.success = success; }

    public String getError() { return error; }
    public void setError(String error) { this.error = error == null ? "" : error; }

    public boolean isDeducted() { return deducted; }
    public void setDeducted(boolean deducted) { this.deducted = deducted; }

    public boolean isRefunded() { return refunded; }
    public void setRefunded(boolean refunded) { this.refunded = refunded; }

    public String getMemberName() { return memberName; }
    public void setMemberName(String memberName) { this.memberName = memberName == null ? "" : memberName; }

    public int getRemainingTimes() { return remainingTimes; }
    public void setRemainingTimes(int remainingTimes) { this.remainingTimes = remainingTimes; }

    public List<Member> getCandidates() { return candidates; }
    public void setCandidates(List<Member> candidates) { this.candidates = candidates; }
}
