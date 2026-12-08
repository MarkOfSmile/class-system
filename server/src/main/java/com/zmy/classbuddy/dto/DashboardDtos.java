package com.zmy.classbuddy.dto;

public final class DashboardDtos {

    private DashboardDtos() {
    }

    /**
     * 首页统计响应。按角色返回不同结构，避免 Controller 使用无类型的 Object。
     */
    public sealed interface DashboardResponse permits StaffDashboard, StudentDashboard {
    }

    public record StaffDashboard(long studentCount, long activeHomeworkCount, long pendingGradingCount,
                                 long todayCheckinCount, long weekCheckinCount) implements DashboardResponse {
    }

    public record StudentDashboard(long pendingHomeworkCount, long todayTaskCount,
                                   long todayCheckedTaskCount, int currentStreakDays)
            implements DashboardResponse {
    }
}
