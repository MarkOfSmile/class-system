package com.zmy.classbuddy.dto;

import com.zmy.classbuddy.common.JsonLists;
import com.zmy.classbuddy.entity.StudentEntity;
import jakarta.validation.constraints.Size;

import java.util.List;

public final class StudentDtos {

    private StudentDtos() {
    }

    public record StudentResponse(Long id, Long userId, Long classId, String studentNo,
                                  List<String> parentOpenids, String status) {
        public static StudentResponse from(StudentEntity entity) {
            return new StudentResponse(entity.getId(), entity.getUserId(), entity.getClassId(),
                    entity.getStudentNo(), JsonLists.fromJson(entity.getParentOpenids()), entity.getStatus());
        }
    }

    public record UpdateStudentRequest(@Size(max = 32, message = "studentNo 不能超过 32 个字符") String studentNo,
                                       List<String> parentOpenids) {
    }
}
