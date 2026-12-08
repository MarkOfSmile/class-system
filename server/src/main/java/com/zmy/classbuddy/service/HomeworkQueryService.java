package com.zmy.classbuddy.service;

import com.zmy.classbuddy.common.ApiException;
import com.zmy.classbuddy.dto.HomeworkDtos;
import com.zmy.classbuddy.entity.HomeworkEntity;
import com.zmy.classbuddy.entity.UserRole;
import com.zmy.classbuddy.repository.HomeworkRepository;
import com.zmy.classbuddy.security.AccessControl;
import com.zmy.classbuddy.security.AuthUser;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Locale;
import java.util.Set;

/** 作业只读查询：列表、详情与作业实体查找。 */
@Service
@Transactional(readOnly = true)
public class HomeworkQueryService {

    private final HomeworkRepository homeworkRepository;
    private final AccessControl accessControl;

    public HomeworkQueryService(HomeworkRepository homeworkRepository, AccessControl accessControl) {
        this.homeworkRepository = homeworkRepository;
        this.accessControl = accessControl;
    }

    public List<HomeworkDtos.HomeworkResponse> list(AuthUser user, Long classId, String status) {
        Set<Long> accessible = accessControl.accessibleClassIds(user);
        if (classId != null && !accessible.contains(classId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "无权查看该班级作业");
        }
        Set<Long> targets = classId == null ? accessible : Set.of(classId);
        if (targets.isEmpty()) {
            return List.of();
        }
        List<HomeworkEntity> items = StringUtils.hasText(status)
                ? homeworkRepository.findByClassIdsAndStatus(targets, status.trim().toLowerCase(Locale.ROOT))
                : homeworkRepository.findByClassIds(targets);
        if (user.role() == UserRole.STUDENT) {
            items = items.stream().filter(this::visibleToStudent).toList();
        }
        return items.stream().map(HomeworkDtos.HomeworkResponse::from).toList();
    }

    public HomeworkDtos.HomeworkResponse get(AuthUser user, Long homeworkId) {
        HomeworkEntity homework = requireHomework(homeworkId);
        accessControl.requireClassAccess(user, homework.getClassId());
        if (user.role() == UserRole.STUDENT && !visibleToStudent(homework)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "作业不存在或尚未发布");
        }
        return HomeworkDtos.HomeworkResponse.from(homework);
    }

    /**
     * 查找作业，不存在时抛出 404。供本服务与 {@link HomeworkCommandService} 复用，
     * 避免写服务重复实现查询与异常语义。
     */
    public HomeworkEntity requireHomework(Long homeworkId) {
        return homeworkRepository.findById(homeworkId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "作业不存在"));
    }

    private boolean visibleToStudent(HomeworkEntity homework) {
        return homework.isVisibleToStudent();
    }
}
