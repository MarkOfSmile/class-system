package com.zmy.classbuddy.dto;

public final class DashboardDtos {

    private DashboardDtos() {
    }

    public record StaffDashboard(long studentCount, long activeHomeworkCount, long pendingGradingCount,
                                 long todayCheckinCount, long weekCheckinCount) {
    }

    public record StudentDashboard(long pendingHomeworkCount, long todayTaskCount,
                                   long todayCheckedTaskCount, int currentStreakDays) {
    }
}
