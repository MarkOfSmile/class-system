package com.zmy.classbuddy.dto;

import com.zmy.classbuddy.common.JsonLists;
import com.zmy.classbuddy.entity.HomeworkEntity;
import com.zmy.classbuddy.entity.HomeworkSubmissionEntity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;

public final class HomeworkDtos {

    private HomeworkDtos() {
    }

    public record CreateHomeworkRequest(
            @NotNull(message = "classId 不能为空") Long classId,
            @NotBlank(message = "标题不能为空") @Size(max = 200) String title,
            @Size(max = 64) String subject,
            @Size(max = 5000) String content,
            LocalDateTime deadlineAt,
            @Size(max = 32) String submitType,
            Long textbookAudioId,
            @Size(max = 16) String skill) {
        /** 兼容旧调用方（未关联教材音频的作业）。 */
        public CreateHomeworkRequest(Long classId, String title, String subject, String content,
                                     LocalDateTime deadlineAt, String submitType) {
            this(classId, title, subject, content, deadlineAt, submitType, null, null);
        }
    }

    public record ReviewHomeworkRequest(@NotNull(message = "approve 不能为空") Boolean approve,
                                        @Size(max = 1000) String comment) {
    }

    public record HomeworkResponse(Long id, Long classId, Long creatorId, String title,
                                   String subject, String content, LocalDateTime deadlineAt,
                                   String submitType, String status, LocalDateTime createdAt,
                                   String reviewComment, Long reviewedBy, LocalDateTime reviewedAt,
                                   Long textbookAudioId, String skill) {
        public static HomeworkResponse from(HomeworkEntity entity) {
            return new HomeworkResponse(entity.getId(), entity.getClassId(), entity.getCreatorId(),
                    entity.getTitle(), entity.getSubject(), entity.getContent(), entity.getDeadlineAt(),
                    entity.getSubmitType(), entity.getStatus(), entity.getCreatedAt(),
                    entity.getReviewComment(), entity.getReviewedBy(), entity.getReviewedAt(),
                    entity.getTextbookAudioId(), entity.getSkill());
        }
    }

    public record SubmitHomeworkRequest(@Size(max = 5000) String content, List<String> imageUrls) {
    }

    public record GradeRequest(
            @NotBlank(message = "grade 不能为空") @Size(max = 32) String grade,
            @Size(max = 2000) String comment) {
    }

    public record SubmissionResponse(Long id, Long homeworkId, Long studentId, String content,
                                     List<String> imageUrls, String status, String grade, String comment,
                                     Long gradedBy, LocalDateTime submittedAt, LocalDateTime gradedAt) {
        public static SubmissionResponse from(HomeworkSubmissionEntity entity) {
            return new SubmissionResponse(entity.getId(), entity.getHomeworkId(), entity.getStudentId(),
                    entity.getContent(), JsonLists.fromJson(entity.getImageUrls()), entity.getStatus(),
                    entity.getGrade(), entity.getComment(), entity.getGradedBy(),
                    entity.getSubmittedAt(), entity.getGradedAt());
        }
    }
}
