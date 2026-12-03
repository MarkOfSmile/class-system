package com.zmy.classbuddy;

import com.zmy.classbuddy.common.ApiException;
import com.zmy.classbuddy.common.CheckinRounds;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CheckinRoundsTest {

    @Test
    void firstRoundIsOne() {
        assertEquals(1, CheckinRounds.firstRound());
    }

    @Test
    void nextRoundIncrements() {
        assertEquals(2, CheckinRounds.nextRound(1));
        assertEquals(3, CheckinRounds.nextRound(2));
    }

    @Test
    void rejectsFourthRound() {
        ApiException exception = assertThrows(ApiException.class, () -> CheckinRounds.nextRound(3));
        assertEquals("同一天同一任务最多可重录 3 轮", exception.getMessage());
    }

    @Test
    void rejectsIllegalParentRound() {
        assertThrows(ApiException.class, () -> CheckinRounds.nextRound(0));
    }
}
