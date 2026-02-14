package org.ruoyi.service;


import org.ruoyi.system.domain.bo.AiCharRecordBo;
import org.ruoyi.system.domain.vo.AiChatRecordVo;

import java.util.Collection;
import java.util.Date;
import java.util.List;

/**
 * sys_ai_work Service
 *
 * @author
 * @date 2026-01-29
 */
public interface ISysAiWorkService {

    /**
     * 查询 sys_ai_work 列表（不分页）
     *
     * @param workType 可选，按 workType 过滤
     * @param userId 当前登录用户 id（必传）
     */
    List<AiChatRecordVo> queryList(String workType, Long userId);

    /**
     * 按主键查询单条记录
     *
     * @param id 主键（对应表 work_id）
     */
    AiChatRecordVo queryById(Long id);

    /**
     * 新增记录
     */
    Long insert(AiCharRecordBo aiCharRecordBo);

    /**
     * 修改记录（基于 id）
     */
    boolean updateById(AiCharRecordBo aiCharRecordBo);

    /**
     * 批量删除（基于 id）
     */
    boolean deleteByIds(Collection<Long> ids);

    /**
     * 逻辑删除过期记录（按 createTime 判断）
     *
     * @param expireTime 过期时间（早于该时间的记录会被逻辑删除）
     * @return 影响行数
     */
    int expireByCreateTime(Date expireTime);
}

