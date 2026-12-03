package com.zmy.classbuddy.dto;

import com.zmy.classbuddy.entity.ClassEntity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public final class ClassDtos {

    private ClassDtos() {
    }

    public record CreateClassRequest(
            @NotBlank(message = "班级名称不能为空") @Size(max = 128) String name,
            @Size(max = 128) String schoolName) {
    }

    public record AddMemberRequest(
            @NotNull(message = "userId 不能为空") Long userId,
            @NotBlank(message = "roleInClass 不能为空") String roleInClass) {
    }

    public record ClassResponse(Long id, String name, String schoolName, String status,
                                LocalDateTime createdAt) {
        public static ClassResponse from(ClassEntity entity) {
            return new ClassResponse(entity.getId(), entity.getName(), entity.getSchoolName(),
                    entity.getStatus(), entity.getCreatedAt());
        }
    }

    public record ClassMemberResponse(Long id, Long classId, Long userId, String displayName,
                                      String roleInClass, String status) {
    }
}
