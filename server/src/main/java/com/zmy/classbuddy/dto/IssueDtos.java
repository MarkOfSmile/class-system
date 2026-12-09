package com.zmy.classbuddy.dto;

import com.zmy.classbuddy.entity.PronunciationIssueEntity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;

public final class IssueDtos {

    private IssueDtos() {
    }

    public record CreateIssueRequest(
            @NotBlank(message = "错词不能为空") @Size(max = 128) String word,
            @Size(max = 20) String issueType,
            @Size(max = 255) String suggestion) {
    }

    public record IssueResponse(Long id, Long recordId, String word, String issueType,
                                String suggestion, Boolean read, LocalDateTime createdAt,
                                Long studentId) {
        public static IssueResponse from(PronunciationIssueEntity entity) {
            return new IssueResponse(entity.getId(), entity.getRecordId(), entity.getWord(),
                    entity.getIssueType(), entity.getSuggestion(), entity.getRead(),
                    entity.getCreatedAt(), entity.getStudentId());
        }
    }

    /**  transcript 更新：一期老师听录入，二期 ASR 回填也走这里。 */
    public record UpdateTranscriptRequest(@Size(max = 4000) String transcript,
                                          Integer durationSec) {
    }
}
