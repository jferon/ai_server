package org.ruoyi.service.impl;

import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;
import org.ruoyi.domain.AiChatRecord;
import org.ruoyi.mapper.SysAiWorkMapper;
import org.ruoyi.service.ISysAiWorkService;
import org.ruoyi.system.domain.bo.AiCharRecordBo;
import org.ruoyi.system.domain.vo.AiChatRecordVo;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.List;

/**
 * sys_ai_work Service 实现类
 *
 * @author
 * @date 2026-01-29
 */
@RequiredArgsConstructor
@Service
public class SysAiWorkServiceImpl implements ISysAiWorkService {

    private final SysAiWorkMapper sysAiWorkMapper;

    @Override
    public List<AiChatRecordVo> queryList(String workType, Long userId) {
        if (userId == null) {
            return new ArrayList<>();
        }
        List<AiChatRecordVo> aiChatRecordVos = sysAiWorkMapper.selectList(workType, userId);
        if (CollectionUtils.isEmpty(aiChatRecordVos)) {
            return new ArrayList<>();
        }
        for (AiChatRecordVo aiChatRecordVo : aiChatRecordVos) {
            fillTimeText(aiChatRecordVo);
        }
        return aiChatRecordVos;
    }

    @Override
    public AiChatRecordVo queryById(Long id) {
        if (id == null) {
            return null;
        }
        AiChatRecordVo vo = sysAiWorkMapper.selectById(id);
        if (vo == null) {
            return null;
        }
        fillTimeText(vo);
        return vo;
    }

    private void fillTimeText(AiChatRecordVo vo) {
        if (vo == null) {
            return;
        }
        if (vo.getCreateTime() != null) {
            vo.setCreateTimeText(DateUtil.formatDateTime(vo.getCreateTime()));
        }
        if (vo.getUpdateTime() != null) {
            vo.setUpdateTimeText(DateUtil.formatDateTime(vo.getUpdateTime()));
        }
    }

    @Override
    public Long insert(AiCharRecordBo aiCharRecordBo) {
        AiChatRecord aiChatRecord = buildAiChatRecordForInsert(aiCharRecordBo);
        aiChatRecord.setStatus("1");
        aiChatRecord.setDelFlag("0");
        aiChatRecord.setCreateTime(new Date());
        aiChatRecord.setUpdateTime(new Date());
        if (sysAiWorkMapper.insert(aiChatRecord) > 0) {
            return aiChatRecord.getWorkId();
        }
        return null;
    }

    @NotNull
    private AiChatRecord buildAiChatRecordForInsert(AiCharRecordBo aiCharRecordBo) {
        AiChatRecord aiChatRecord = new AiChatRecord();
        aiChatRecord.setUserId(aiCharRecordBo.getUserId());
        aiChatRecord.setWorkType(aiCharRecordBo.getWorkType());
        aiChatRecord.setWorkTitle(aiCharRecordBo.getWorkTitle());
        aiChatRecord.setFileUrl(aiCharRecordBo.getFileUrl());
        aiChatRecord.setThumbnailUrl(aiCharRecordBo.getThumbnailUrl());
        aiChatRecord.setPromptText(aiCharRecordBo.getPromptText());
        aiChatRecord.setCreateBy(aiCharRecordBo.getCreateBy());
        aiChatRecord.setUpdateBy(aiCharRecordBo.getUpdateBy());
        return aiChatRecord;
    }

    @Override
    public boolean updateById(AiCharRecordBo aiCharRecordBo) {
        AiChatRecord aiChatRecord = buildAiChatRecordForUpdate(aiCharRecordBo);
        aiChatRecord.setUpdateTime(new Date());
        aiChatRecord.setStatus(aiCharRecordBo.getStatus());
        aiChatRecord.setDelFlag(aiCharRecordBo.getDelFlag());
        return sysAiWorkMapper.updateById(aiChatRecord) > 0;
    }

    @NotNull
    private AiChatRecord buildAiChatRecordForUpdate(AiCharRecordBo aiCharRecordBo) {
        AiChatRecord aiChatRecord = buildAiChatRecordForInsert(aiCharRecordBo);
        // bo.id 对应表主键 work_id（更新时需要）
        aiChatRecord.setWorkId(aiCharRecordBo.getId());
        return aiChatRecord;
    }

    @Override
    public boolean deleteByIds(Collection<Long> ids) {
        return sysAiWorkMapper.deleteByIds(ids.stream().toList()) > 0;
    }

    @Override
    public int expireByCreateTime(Date expireTime) {
        return sysAiWorkMapper.expireByCreateTime(expireTime);
    }
}

