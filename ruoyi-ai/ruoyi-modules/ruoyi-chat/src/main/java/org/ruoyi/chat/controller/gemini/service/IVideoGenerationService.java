package org.ruoyi.chat.controller.gemini.service;


import org.ruoyi.chat.controller.gemini.dto.VideoGenerationDTO;
import org.ruoyi.chat.controller.gemini.vo.VideoGenerationVO;
import java.util.List;

/**
 * AI视频生成Service接口
 */
public interface IVideoGenerationService {

    /**
     * 提交视频生成任务
     * @param dto 请求参数
     * @return 任务信息
     */
    VideoGenerationVO submitGenerationTask(VideoGenerationDTO dto);

    /**
     * 查询任务状态
     * @param taskId 任务ID
     * @return 任务信息
     */
    VideoGenerationVO queryTaskStatus(String taskId);

    /**
     * 取消任务
     * @param taskId 任务ID
     */
    void cancelTask(String taskId);

    /**
     * 获取历史记录
     * @return 历史记录列表
     */
    List<VideoGenerationVO> getHistoryList();
}