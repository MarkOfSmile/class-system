package com.zmy.classbuddy;

import com.zmy.classbuddy.entity.PronunciationIssueEntity;
import com.zmy.classbuddy.entity.TextbookAudioEntity;
import com.zmy.classbuddy.entity.WeeklyReportEntity;
import com.zmy.classbuddy.entity.WeeklyReportItemEntity;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** P1 领域规则：技能归一化、判预填是否覆盖手工改判、周报定稿/重开留痕。 */
class LearningReportTest {

    @Test
    void skillNormalizationIsUppercaseAndFallsBackToRead() {
        assertEquals("LISTEN", TextbookAudioEntity.normalizeSkill("listen"));
        assertEquals("RECITE", TextbookAudioEntity.normalizeSkill(" Recite "));
        assertEquals("READ", TextbookAudioEntity.normalizeSkill("unknown"));
        assertEquals("READ", TextbookAudioEntity.normalizeSkill(null));
    }

    @Test
    void issueTypeNormalizationFallsBackToMisread() {
        assertEquals("MISSING", PronunciationIssueEntity.normalizeType("missing"));
        assertEquals("MISREAD", PronunciationIssueEntity.normalizeType("??"));
        assertEquals("EXTRA", PronunciationIssueEntity.normalizeType("EXTRA"));
    }

    @Test
    void autoFillDoesNotOverwriteManualJudgement() {
        WeeklyReportItemEntity item = WeeklyReportItemEntity.create(1L, 7L);
        item.setReadResult(WeeklyReportItemEntity.FAIL);
        item.setManual(true);

        item.autoFill("READ", WeeklyReportItemEntity.PASS, "leaves.");

        assertEquals(WeeklyReportItemEntity.FAIL, item.getReadResult());
        assertNull(item.getReadNote());
    }

    @Test
    void autoFillWritesSkillColumnAndIgnoresWrite() {
        WeeklyReportItemEntity item = WeeklyReportItemEntity.create(1L, 7L);
        item.autoFill("LISTEN", WeeklyReportItemEntity.PASS, null);
        item.autoFill("RECITE", WeeklyReportItemEntity.FAIL, "少个 Where");
        item.autoFill("WRITE", WeeklyReportItemEntity.PASS, "抄写完成");

        assertEquals(WeeklyReportItemEntity.PASS, item.getListenResult());
        assertEquals(WeeklyReportItemEntity.FAIL, item.getReciteResult());
        assertEquals("少个 Where", item.getReciteNote());
        assertNull(item.getReadResult()); // WRITE 不进周报三列
    }

    @Test
    void finalizeThenReopenKeepsAuditTrail() {
        WeeklyReportEntity report = WeeklyReportEntity.create(1L, LocalDate.of(2026, 12, 7), "五上同步");
        assertFalse(report.isFinal());
        assertTrue(report.isDraft());

        report.finalize(2L, "本周重点：leaves");
        assertTrue(report.isFinal());
        assertEquals(2L, report.getFinalBy());
        assertEquals("本周重点：leaves", report.getSummary());

        report.reopen(3L);
        assertFalse(report.isFinal());
        assertEquals(1, report.getReopenCount());
        assertEquals(3L, report.getReopenedBy());
        assertTrue(report.getReopenedAt() != null);
    }
}
