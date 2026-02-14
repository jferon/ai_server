package org.ruoyi.chat.controller.gemini.service;

import org.ruoyi.chat.controller.gemini.dto.ImageGenerationDTO;
import org.ruoyi.chat.controller.gemini.vo.ImageGenerationVO;
import java.util.List;

/**
 * AI图片生成Service接口
 */
public interface IImageGenerationService {

    /**
     * 提交图片生成任务
     */
    ImageGenerationVO submitGenerationTask(ImageGenerationDTO dto);

    /**
     * 查询任务状态
     */
    ImageGenerationVO queryTaskStatus(String taskId);

    /**
     * 取消任务
     */
    void cancelTask(String taskId);

    /**
     * 获取历史记录
     */
    List<ImageGenerationVO> getHistoryList();
}
