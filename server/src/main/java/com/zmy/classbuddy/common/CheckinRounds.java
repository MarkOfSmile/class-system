package com.zmy.classbuddy.common;

import org.springframework.http.HttpStatus;

/** 打卡重录轮次规则：同一任务同一天最多 3 轮。 */
public final class CheckinRounds {

    public static final int MAX_ROUNDS = 3;

    private CheckinRounds() {
    }

    public static int firstRound() {
        return 1;
    }

    public static int nextRound(int parentRound) {
        if (parentRound < 1) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "父记录的轮次非法");
        }
        if (parentRound >= MAX_ROUNDS) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "同一天同一任务最多可重录 " + MAX_ROUNDS + " 轮");
        }
        return parentRound + 1;
    }
}
