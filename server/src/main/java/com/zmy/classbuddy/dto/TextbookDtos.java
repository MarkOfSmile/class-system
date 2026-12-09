package com.zmy.classbuddy.dto;

import com.zmy.classbuddy.entity.TextbookAudioEntity;
import com.zmy.classbuddy.entity.TextbookEntity;
import com.zmy.classbuddy.entity.TextbookUnitEntity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public final class TextbookDtos {

    private TextbookDtos() {
    }

    public record CreateTextbookRequest(
            @NotBlank(message = "教材名称不能为空") @Size(max = 128) String name,
            @Size(max = 64) String publisher,
            @Size(max = 32) String grade,
            @Size(max = 16) String term) {
    }

    public record TextbookResponse(Long id, String name, String publisher, String grade,
                                   String term, String status, List<UnitResponse> units) {
        public static TextbookResponse from(TextbookEntity entity, List<UnitResponse> units) {
            return new TextbookResponse(entity.getId(), entity.getName(), entity.getPublisher(),
                    entity.getGrade(), entity.getTerm(), entity.getStatus(), units);
        }
    }

    public record CreateUnitRequest(
            @NotNull(message = "textbookId 不能为空") Long textbookId,
            @NotBlank(message = "单元标题不能为空") @Size(max = 128) String title,
            @Size(max = 16) String pageFrom,
            @Size(max = 16) String pageTo,
            Integer sortNo) {
    }

    public record UnitResponse(Long id, Long textbookId, String title, String pageFrom,
                               String pageTo, String pageRange, Integer sortNo,
                               String status, List<AudioResponse> audio) {
        public static UnitResponse from(TextbookUnitEntity entity, List<AudioResponse> audio) {
            return new UnitResponse(entity.getId(), entity.getTextbookId(), entity.getTitle(),
                    entity.getPageFrom(), entity.getPageTo(), entity.pageRange(),
                    entity.getSortNo(), entity.getStatus(), audio);
        }
    }

    public record CreateAudioRequest(
            @NotNull(message = "unitId 不能为空") Long unitId,
            @NotBlank(message = "音频标题不能为空") @Size(max = 128) String title,
            @NotBlank(message = "audioUrl 不能为空") @Size(max = 512) String audioUrl,
            @Size(max = 16) String skill,
            @Size(max = 32) String pageRef,
            @Size(max = 4000) String transcript,
            Integer durationSec,
            Integer sortNo) {
    }

    public record AudioResponse(Long id, Long unitId, String title, String audioUrl,
                                Integer durationSec, String skill, String pageRef,
                                String transcript, Integer sortNo, String status) {
        public static AudioResponse from(TextbookAudioEntity entity) {
            return new AudioResponse(entity.getId(), entity.getUnitId(), entity.getTitle(),
                    entity.getAudioUrl(), entity.getDurationSec(), entity.getSkill(),
                    entity.getPageRef(), entity.getTranscript(), entity.getSortNo(), entity.getStatus());
        }
    }
}
