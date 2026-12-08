package com.zmy.classbuddy;

import com.zmy.classbuddy.common.ApiException;
import com.zmy.classbuddy.common.Status;
import com.zmy.classbuddy.entity.HomeworkEntity;
import com.zmy.classbuddy.entity.HomeworkSubmissionEntity;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HomeworkDomainTest {

    @Test
    void assistantCreatedHomeworkStartsPendingApproval() {
        HomeworkEntity homework = HomeworkEntity.create(1L, 2L, "听写", "语文",
                "第 8 课", LocalDateTime.now().plusDays(1), "image", true);
        assertEquals(Status.PENDING_APPROVAL, homework.getStatus());
        assertFalse(homework.isVisibleToStudent());
    }

    @Test
    void publishedHomeworkCanOnlyBeApprovedOnce() {
        HomeworkEntity homework = HomeworkEntity.create(1L, 2L, "听写", "语文",
                "第 8 课", LocalDateTime.now().plusDays(1), "image", true);
        homework.review(true, 3L, "通过", LocalDateTime.now());
        assertEquals(Status.PUBLISHED, homework.getStatus());
        assertEquals(3L, homework.getReviewedBy());
        assertTrue(homework.isVisibleToStudent());
        assertEquals(HttpStatus.CONFLICT, assertThrows(ApiException.class,
                () -> homework.review(true, 3L, "再次通过", LocalDateTime.now())).getStatus());
    }

    @Test
    void deadlineBlocksSubmission() {
        HomeworkEntity homework = HomeworkEntity.create(1L, 2L, "听写", "语文",
                "第 8 课", LocalDateTime.now().minusMinutes(1), "image", false);
        assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ApiException.class,
                () -> homework.checkSubmittable(LocalDateTime.now())).getStatus());
    }

    @Test
    void resubmitClearsPreviousGrade() {
        HomeworkSubmissionEntity submission = new HomeworkSubmissionEntity();
        submission.grade("优秀", "很好", 3L, LocalDateTime.now());
        assertEquals(Status.GRADED, submission.getStatus());

        submission.submit("重新提交", "[]", LocalDateTime.now());
        assertEquals(Status.SUBMITTED, submission.getStatus());
        assertNull(submission.getGrade());
        assertNull(submission.getComment());
        assertNull(submission.getGradedBy());
        assertNull(submission.getGradedAt());
    }
}
