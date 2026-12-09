package com.zmy.classbuddy.service;

import com.zmy.classbuddy.common.ApiException;
import com.zmy.classbuddy.common.Status;
import com.zmy.classbuddy.dto.TextbookDtos;
import com.zmy.classbuddy.entity.TextbookAudioEntity;
import com.zmy.classbuddy.entity.TextbookEntity;
import com.zmy.classbuddy.entity.TextbookUnitEntity;
import com.zmy.classbuddy.mapper.TextbookAudioMapper;
import com.zmy.classbuddy.mapper.TextbookMapper;
import com.zmy.classbuddy.mapper.TextbookUnitMapper;
import com.zmy.classbuddy.security.AccessControl;
import com.zmy.classbuddy.security.AuthUser;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** 教材库：教材 → 单元 → 音频三级维护，老师/助教/管理员可写，学生只读。 */
@Service
@Transactional(readOnly = true)
public class TextbookService {

    private final TextbookMapper textbookMapper;
    private final TextbookUnitMapper unitMapper;
    private final TextbookAudioMapper audioMapper;
    private final AccessControl accessControl;

    public TextbookService(TextbookMapper textbookMapper, TextbookUnitMapper unitMapper,
                           TextbookAudioMapper audioMapper, AccessControl accessControl) {
        this.textbookMapper = textbookMapper;
        this.unitMapper = unitMapper;
        this.audioMapper = audioMapper;
        this.accessControl = accessControl;
    }

    public List<TextbookDtos.TextbookResponse> listTextbooks() {
        return textbookMapper.selectAll().stream()
                .map(book -> TextbookDtos.TextbookResponse.from(book, unitsOf(book.getId())))
                .toList();
    }

    public TextbookDtos.TextbookResponse requireTextbook(Long id) {
        TextbookEntity book = textbookMapper.selectById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "教材不存在"));
        return TextbookDtos.TextbookResponse.from(book, unitsOf(id));
    }

    @Transactional
    public TextbookDtos.TextbookResponse createTextbook(AuthUser user, TextbookDtos.CreateTextbookRequest request) {
        accessControl.requireStaff(user);
        TextbookEntity book = textbookMapper.save(TextbookEntity.create(
                request.name(), request.publisher(), request.grade(), request.term()));
        return TextbookDtos.TextbookResponse.from(book, List.of());
    }

    @Transactional
    public TextbookDtos.TextbookResponse createUnit(AuthUser user, TextbookDtos.CreateUnitRequest request) {
        accessControl.requireStaff(user);
        requireTextbook(request.textbookId());
        TextbookUnitEntity unit = unitMapper.save(TextbookUnitEntity.create(
                request.textbookId(), request.title(), request.pageFrom(),
                request.pageTo(), request.sortNo()));
        return requireTextbook(request.textbookId());
    }

    @Transactional
    public TextbookDtos.TextbookResponse createAudio(AuthUser user, TextbookDtos.CreateAudioRequest request) {
        accessControl.requireStaff(user);
        requireUnit(request.unitId());
        TextbookAudioEntity audio = TextbookAudioEntity.create(
                request.unitId(), request.title(), request.audioUrl(), request.skill(),
                request.pageRef(), request.transcript(), request.durationSec(), request.sortNo());
        audioMapper.save(audio);
        return requireTextbook(unitOf(request.unitId()).getTextbookId());
    }

    /** 下架音频：被作业或打卡任务引用时禁止删除，避免历史作业丢失素材。 */
    @Transactional
    public void archiveAudio(AuthUser user, Long audioId) {
        accessControl.requireStaff(user);
        TextbookAudioEntity audio = audioMapper.selectById(audioId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "音频不存在"));
        if (audioMapper.countReferences(audioId) > 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "该音频已被作业或打卡任务引用，不能下架");
        }
        audio.setStatus(Status.INACTIVE);
        audioMapper.save(audio);
    }

    /** 供作业/打卡创建时校验音频可用。 */
    public TextbookAudioEntity requireActiveAudio(Long audioId) {
        TextbookAudioEntity audio = audioMapper.selectById(audioId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "教材音频不存在"));
        if (!audio.isActive()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "教材音频已下架");
        }
        return audio;
    }

    private List<TextbookDtos.UnitResponse> unitsOf(Long textbookId) {
        return unitMapper.findByTextbook(textbookId).stream()
                .map(unit -> TextbookDtos.UnitResponse.from(unit, audiosOf(unit.getId())))
                .toList();
    }

    private List<TextbookDtos.AudioResponse> audiosOf(Long unitId) {
        return audioMapper.findByUnit(unitId).stream()
                .map(TextbookDtos.AudioResponse::from)
                .toList();
    }

    private TextbookUnitEntity requireUnit(Long id) {
        return unitMapper.selectById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "单元不存在"));
    }

    private TextbookUnitEntity unitOf(Long id) {
        return requireUnit(id);
    }
}
