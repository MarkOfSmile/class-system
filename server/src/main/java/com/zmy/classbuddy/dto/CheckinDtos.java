package com.zmy.classbuddy.dto;

import com.zmy.classbuddy.common.JsonLists;
import com.zmy.classbuddy.entity.CheckinRecordEntity;
import com.zmy.classbuddy.entity.CheckinTaskEntity;
import com.zmy.classbuddy.entity.PronunciationCorrectionEntity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class CheckinDtos {

    private CheckinDtos() {
    }

    public record CreateTaskRequest(
            @NotNull(message = "classId 不能为空") Long classId,
            @NotBlank(message = "标题不能为空") @Size(max = 200) String title,
            @Size(max = 32) String taskType,
            @Size(max = 2000) String requirement,
            @Size(max = 32) String submitType,
            @Size(max = 32) String cycle) {
    }

    public record TaskResponse(Long id, Long classId, Long creatorId, String title, String taskType,
                               String requirement, String submitType, String cycle, String status,
                               LocalDateTime createdAt) {
        public static TaskResponse from(CheckinTaskEntity entity) {
            return new TaskResponse(entity.getId(), entity.getClassId(), entity.getCreatorId(),
                    entity.getTitle(), entity.getTaskType(), entity.getRequirement(),
                    entity.getSubmitType(), entity.getCycle(), entity.getStatus(), entity.getCreatedAt());
        }
    }

    public record CreateRecordRequest(
            @NotNull(message = "taskId 不能为空") Long taskId,
            LocalDate checkinDate,
            @Size(max = 512) String audioUrl,
            List<String> imageUrls,
            @Size(max = 2000) String note,
            Long parentRecordId) {
    }

    public record RecordResponse(Long id, Long taskId, Long studentId, LocalDate checkinDate,
                                 String audioUrl, List<String> imageUrls, String note,
                                 Long parentRecordId, Integer round, String status,
                                 LocalDateTime createdAt, String studentName) {
        public static RecordResponse from(CheckinRecordEntity entity) {
            return new RecordResponse(entity.getId(), entity.getTaskId(), entity.getStudentId(),
                    entity.getCheckinDate(), entity.getAudioUrl(), JsonLists.fromJson(entity.getImageUrls()),
                    entity.getNote(), entity.getParentRecordId(), entity.getRound(), entity.getStatus(),
                    entity.getCreatedAt(), entity.getStudentName());
        }
    }

    public record CreateCorrectionRequest(
            @Size(max = 512) String audioUrl,
            @NotBlank(message = "tip 不能为空") @Size(max = 2000) String tip) {
    }

    public record CorrectionResponse(Long id, Long recordId, Long correctorId, String audioUrl,
                                     String tip, Integer round, Boolean read, LocalDateTime createdAt) {
        public static CorrectionResponse from(PronunciationCorrectionEntity entity) {
            return new CorrectionResponse(entity.getId(), entity.getRecordId(), entity.getCorrectorId(),
                    entity.getAudioUrl(), entity.getTip(), entity.getRound(), entity.getRead(),
                    entity.getCreatedAt());
        }
    }

    /** 重录链：按 round 升序返回同一任务/学生/日期下的全部记录及其纠正。 */
    public record ChainResponse(Long rootRecordId, Long taskId, Long studentId, LocalDate checkinDate,
                                List<ChainNode> nodes) {
    }

    public record ChainNode(RecordResponse record, List<CorrectionResponse> corrections) {
    }

    public record DailyStat(LocalDate date, long taskCount, long expectedCount,
                            long submittedCount, long missingCount) {
    }

    public record WeeklyResponse(Long classId, LocalDate weekStart, LocalDate weekEnd,
                                 long studentCount, List<DailyStat> days) {
    }
}
