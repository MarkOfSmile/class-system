package com.zmy.classbuddy;

import com.zmy.classbuddy.common.Status;
import com.zmy.classbuddy.entity.CheckinRecordEntity;
import com.zmy.classbuddy.entity.CheckinTaskEntity;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CheckinDomainTest {

    @Test
    void createTaskAppliesDefaults() {
        CheckinTaskEntity task = CheckinTaskEntity.create(5L, 2L, "朗读", null, "读课文", null, null);
        assertEquals("reading", task.getTaskType());
        assertEquals("audio", task.getSubmitType());
        assertEquals("DAILY", task.getCycle());
        assertEquals(Status.ACTIVE, task.getStatus());
        assertTrue(task.isActive());
    }

    @Test
    void createTaskNormalizesCycleAndKeepsExplicitValues() {
        CheckinTaskEntity task = CheckinTaskEntity.create(5L, 2L, "背诵", "recite", "背诗", "text", "weekly");
        assertEquals("recite", task.getTaskType());
        assertEquals("text", task.getSubmitType());
        assertEquals("WEEKLY", task.getCycle());
    }

    @Test
    void inactiveTaskIsNotActive() {
        CheckinTaskEntity task = CheckinTaskEntity.create(5L, 2L, "朗读", null, null, null, null);
        task.setStatus(Status.INACTIVE);
        assertFalse(task.isActive());
    }

    @Test
    void submitSetsSubmittedStatusAndContent() {
        CheckinRecordEntity record = CheckinRecordEntity.create(1L, 7L, LocalDate.of(2026, 12, 8), null, 1);
        LocalDateTime now = LocalDateTime.of(2026, 12, 8, 9, 30);
        record.submit("a.mp3", "[\"p.png\"]", "备注", now);
        assertEquals(Status.SUBMITTED, record.getStatus());
        assertEquals("a.mp3", record.getAudioUrl());
        assertEquals("[\"p.png\"]", record.getImageUrls());
        assertEquals("备注", record.getNote());
        assertEquals(now, record.getCreatedAt());
        assertEquals(1, record.getRound());
    }

    @Test
    void correctSetsSubmittedStatusForNewRound() {
        CheckinRecordEntity record = CheckinRecordEntity.create(1L, 7L, LocalDate.of(2026, 12, 8), 3L, 2);
        record.correct("b.mp3", "[]", null, LocalDateTime.of(2026, 12, 8, 10, 0));
        assertEquals(Status.SUBMITTED, record.getStatus());
        assertEquals("b.mp3", record.getAudioUrl());
        assertEquals(2, record.getRound());
        assertEquals(3L, record.getParentRecordId());
    }

    @Test
    void supersedeMarksRecordSuperseded() {
        CheckinRecordEntity record = CheckinRecordEntity.create(1L, 7L, LocalDate.of(2026, 12, 8), null, 1);
        record.submit("a.mp3", "[]", null, LocalDateTime.now());
        record.supersede();
        assertEquals(Status.SUPERSEDED, record.getStatus());
    }
}
