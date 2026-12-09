package com.zmy.classbuddy.service;

import com.zmy.classbuddy.common.ApiException;
import com.zmy.classbuddy.dto.IssueDtos;
import com.zmy.classbuddy.entity.CheckinRecordEntity;
import com.zmy.classbuddy.entity.CheckinTaskEntity;
import com.zmy.classbuddy.entity.PronunciationIssueEntity;
import com.zmy.classbuddy.entity.StudentEntity;
import com.zmy.classbuddy.entity.UserRole;
import com.zmy.classbuddy.mapper.CheckinRecordMapper;
import com.zmy.classbuddy.mapper.PronunciationIssueMapper;
import com.zmy.classbuddy.mapper.StudentMapper;
import com.zmy.classbuddy.security.AccessControl;
import com.zmy.classbuddy.security.AuthUser;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

/** 错词标注：老师听录音后人工录入；学生只能看自己记录的标注。 */
@Service
@Transactional(readOnly = true)
public class PronunciationIssueService {

    private final PronunciationIssueMapper issueMapper;
    private final CheckinRecordMapper recordMapper;
    private final StudentMapper studentMapper;
    private final CheckinQueryService checkinQueryService;
    private final AccessControl accessControl;

    public PronunciationIssueService(PronunciationIssueMapper issueMapper,
                                     CheckinRecordMapper recordMapper,
                                     StudentMapper studentMapper,
                                     CheckinQueryService checkinQueryService,
                                     AccessControl accessControl) {
        this.issueMapper = issueMapper;
        this.recordMapper = recordMapper;
        this.studentMapper = studentMapper;
        this.checkinQueryService = checkinQueryService;
        this.accessControl = accessControl;
    }

    public List<IssueDtos.IssueResponse> listByRecord(AuthUser user, Long recordId) {
        CheckinRecordEntity record = checkinQueryService.requireRecord(recordId);
        CheckinTaskEntity task = checkinQueryService.requireTask(record.getTaskId());
        accessControl.requireClassAccess(user, task.getClassId());
        if (user.role() == UserRole.STUDENT) {
            Long own = ownStudentId(user);
            if (!Objects.equals(own, record.getStudentId())) {
                throw new ApiException(HttpStatus.FORBIDDEN, "只能查看自己录音的标注");
            }
        }
        return issueMapper.findByRecord(recordId).stream().map(IssueDtos.IssueResponse::from).toList();
    }

    @Transactional
    public IssueDtos.IssueResponse addIssue(AuthUser user, Long recordId,
                                            IssueDtos.CreateIssueRequest request) {
        accessControl.requireStaff(user);
        CheckinRecordEntity record = checkinQueryService.requireRecord(recordId);
        CheckinTaskEntity task = checkinQueryService.requireTask(record.getTaskId());
        accessControl.requireClassManager(user, task.getClassId());
        PronunciationIssueEntity issue = PronunciationIssueEntity.create(
                recordId, request.word().trim(), request.issueType(),
                request.suggestion() == null ? null : request.suggestion().trim(), user.id());
        return IssueDtos.IssueResponse.from(issueMapper.save(issue));
    }

    /** 老师更新转写文本（一期人工录入，二期 ASR 回填复用）。 */
    @Transactional
    public void updateTranscript(AuthUser user, Long recordId, IssueDtos.UpdateTranscriptRequest request) {
        accessControl.requireStaff(user);
        CheckinRecordEntity record = checkinQueryService.requireRecord(recordId);
        CheckinTaskEntity task = checkinQueryService.requireTask(record.getTaskId());
        accessControl.requireClassManager(user, task.getClassId());
        record.setTranscript(request.transcript());
        if (request.durationSec() != null) record.setDurationSec(request.durationSec());
        record.setRecognizeStatus("MANUAL");
        recordMapper.save(record);
    }

    @Transactional
    public void deleteIssue(AuthUser user, Long issueId) {
        accessControl.requireStaff(user);
        PronunciationIssueEntity issue = issueMapper.selectById(issueId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "标注不存在"));
        CheckinRecordEntity record = checkinQueryService.requireRecord(issue.getRecordId());
        CheckinTaskEntity task = checkinQueryService.requireTask(record.getTaskId());
        accessControl.requireClassManager(user, task.getClassId());
        issueMapper.deleteById(issueId);
    }

    private Long ownStudentId(AuthUser user) {
        return studentMapper.findByUserId(user.id()).map(StudentEntity::getId).orElse(null);
    }
}
