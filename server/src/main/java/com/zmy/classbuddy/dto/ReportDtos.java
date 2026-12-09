package com.zmy.classbuddy.dto;

import com.zmy.classbuddy.entity.WeeklyReportEntity;
import com.zmy.classbuddy.entity.WeeklyReportItemEntity;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class ReportDtos {

    private ReportDtos() {
    }

    public record GenerateRequest(@Size(max = 128) String title) {
    }

    public record FinalizeRequest(@Size(max = 2000) String summary) {
    }

    public record ItemUpdateRequest(
            String listenResult, String readResult, String reciteResult,
            @Size(max = 500) String listenNote,
            @Size(max = 500) String readNote,
            @Size(max = 500) String reciteNote,
            Integer rankNo) {
    }

    public record ItemResponse(Long id, Long studentId, String studentName,
                               String listenResult, String readResult, String reciteResult,
                               String listenNote, String readNote, String reciteNote,
                               Integer rankNo, Boolean manual) {
        public static ItemResponse from(WeeklyReportItemEntity entity, String studentName) {
            return new ItemResponse(entity.getId(), entity.getStudentId(), studentName,
                    entity.getListenResult(), entity.getReadResult(), entity.getReciteResult(),
                    entity.getListenNote(), entity.getReadNote(), entity.getReciteNote(),
                    entity.getRankNo(), entity.getManual());
        }
    }

    public record ReportResponse(Long id, Long classId, LocalDate weekStart, LocalDate weekEnd,
                                 String title, String status, LocalDateTime draftAt,
                                 LocalDateTime finalAt, String finalByName,
                                 LocalDateTime reopenedAt, Integer reopenCount, String summary,
                                 List<ItemResponse> items) {
        public static ReportResponse from(WeeklyReportEntity entity, String finalByName,
                                          List<ItemResponse> items) {
            return new ReportResponse(entity.getId(), entity.getClassId(), entity.getWeekStart(),
                    entity.getWeekEnd(), entity.getTitle(), entity.getStatus(), entity.getDraftAt(),
                    entity.getFinalAt(), finalByName, entity.getReopenedAt(), entity.getReopenCount(),
                    entity.getSummary(), items);
        }
    }
}
