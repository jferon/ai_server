package org.ruoyi.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.ruoyi.domain.AiChatRecord;
import org.ruoyi.system.domain.vo.AiChatRecordVo;

import java.util.Date;
import java.util.List;

/**
 * sys_ai_work Mapper
 * @author
 * @date 2026-01-29
 */
@Mapper
public interface SysAiWorkMapper {

    List<AiChatRecordVo> selectList(@Param("workType") String workType, @Param("userId") Long userId);

    /**
     * 按主键查询单条记录（work_id）
     *
     * @param workId 主键 work_id
     */
    AiChatRecordVo selectById(@Param("workId") Long workId);

    /**
     * 新增记录
     */
    int insert(@Param("record") AiChatRecord record);

    /**
     * 修改记录（基于主键 work_id）
     */
    int updateById(@Param("record") AiChatRecord record);

    /**
     * 逻辑删除记录（批量）：del_flag = '2'
     */
    int deleteByIds(@Param("ids") List<Long> ids);

    /**
     * 逻辑删除过期记录：将 create_time 早于指定时间的数据置为 del_flag = '2'
     *
     * @param expireTime 过期时间（早于该时间的记录会被逻辑删除）
     * @return 影响行数
     */
    int expireByCreateTime(@Param("expireTime") Date expireTime);
}

