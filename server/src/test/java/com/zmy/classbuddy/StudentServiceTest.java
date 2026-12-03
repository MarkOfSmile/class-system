package com.zmy.classbuddy;

import com.zmy.classbuddy.common.ApiException;
import com.zmy.classbuddy.common.JsonLists;
import com.zmy.classbuddy.common.Status;
import com.zmy.classbuddy.dto.StudentDtos;
import com.zmy.classbuddy.entity.StudentEntity;
import com.zmy.classbuddy.entity.UserRole;
import com.zmy.classbuddy.repository.StudentRepository;
import com.zmy.classbuddy.security.AccessControl;
import com.zmy.classbuddy.security.AuthUser;
import com.zmy.classbuddy.service.StudentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StudentServiceTest {

    @Mock
    private StudentRepository repository;
    @Mock
    private AccessControl accessControl;
    private StudentService service;

    @BeforeEach
    void setUp() {
        service = new StudentService(repository, accessControl);
    }

    @Test
    void studentUpdatesOwnProfileAndDeduplicatesParentsInOrder() {
        when(repository.findByUserId(1L)).thenReturn(Optional.of(student()));
        when(repository.save(any(StudentEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));
        StudentDtos.StudentResponse result = service.updateMe(new AuthUser(1L, UserRole.STUDENT, "学生"),
                new StudentDtos.UpdateStudentRequest("001", List.of("a", "b", "a")));
        assertEquals(List.of("a", "b"), result.parentOpenids());
        assertEquals("001", result.studentNo());
        verify(accessControl, org.mockito.Mockito.never()).requireClassAccess(any(), any());
    }

    @Test
    void nonStudentGets403() {
        ApiException error = assertThrows(ApiException.class,
                () -> service.me(new AuthUser(2L, UserRole.TEACHER, "老师")));
        assertEquals(HttpStatus.FORBIDDEN, error.getStatus());
        verifyNoInteractions(repository);
    }

    @Test
    void missingOwnProfileGets404() {
        when(repository.findByUserId(1L)).thenReturn(Optional.empty());
        ApiException error = assertThrows(ApiException.class,
                () -> service.me(new AuthUser(1L, UserRole.STUDENT, "学生")));
        assertEquals(HttpStatus.NOT_FOUND, error.getStatus());
    }

    @Test
    void rejectsTooManyOrInvalidParents() {
        when(repository.findByUserId(1L)).thenReturn(Optional.of(student()));
        AuthUser user = new AuthUser(1L, UserRole.STUDENT, "学生");
        assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ApiException.class,
                () -> service.updateMe(user, new StudentDtos.UpdateStudentRequest(null,
                        List.of("1", "2", "3", "4", "5", "6", "7", "8", "9", "10", "11")))).getStatus());
        assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ApiException.class,
                () -> service.updateMe(user, new StudentDtos.UpdateStudentRequest(null, List.of(" ")))).getStatus());
        assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ApiException.class,
                () -> service.updateMe(user, new StudentDtos.UpdateStudentRequest(null,
                        List.of("x".repeat(129))))).getStatus());
    }

    @Test
    void staffCanReadButStudentCannotReadOtherProfile() {
        when(repository.findById(10L)).thenReturn(Optional.of(student()));
        service.get(new AuthUser(2L, UserRole.TEACHER, "老师"), 10L);
        verify(accessControl).requireClassAccess(any(), org.mockito.ArgumentMatchers.eq(5L));
        verify(accessControl).requireStaff(any());

        doThrow(new ApiException(HttpStatus.FORBIDDEN, "学生无权"))
                .when(accessControl).requireStaff(any());
        ApiException error = assertThrows(ApiException.class,
                () -> service.get(new AuthUser(1L, UserRole.STUDENT, "学生"), 10L));
        assertEquals(HttpStatus.FORBIDDEN, error.getStatus());
    }

    private StudentEntity student() {
        StudentEntity entity = new StudentEntity();
        entity.setId(10L);
        entity.setUserId(1L);
        entity.setClassId(5L);
        entity.setStudentNo("old");
        entity.setParentOpenids(JsonLists.toJson(List.of()));
        entity.setStatus(Status.ACTIVE);
        return entity;
    }
}
