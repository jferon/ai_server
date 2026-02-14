package org.ruoyi.chat.controller.gemini.controller;


import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.ruoyi.chat.controller.gemini.dto.ImageGenerationDTO;
import org.ruoyi.chat.controller.gemini.service.IImageGenerationService;
import org.ruoyi.chat.controller.gemini.vo.ImageGenerationVO;
import org.ruoyi.common.chat.utils.AjaxResult;
import org.ruoyi.service.ISysAiWorkService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/**
 * AI图片生成Controller
 *
 * @author ruoyi
 */
@Api(tags = "AI图片生成")
@RestController
@RequestMapping("/ai/image")
public class ImageGenerationController {

    @Autowired
    private IImageGenerationService imageGenerationService;

    /**    @SaIgnore
     * 提交图片生成任务
     */
    @ApiOperation("提交图片生成任务")
    @PostMapping("/generate")
    public AjaxResult generate(@Validated @RequestBody ImageGenerationDTO dto) {
        try {
            ImageGenerationVO result = imageGenerationService.submitGenerationTask(dto);
            return AjaxResult.success(result);
        } catch (Exception e) {
//            logger.error("提交图片生成任务失败", e);
            return AjaxResult.error("提交任务失败: " + e.getMessage());
        }
    }

    /**
     * 查询任务状态（HTTP轮询方式）
     */
    @ApiOperation("查询任务状态")
    @GetMapping("/task/{taskId}")
    public AjaxResult getTaskStatus(@PathVariable String taskId) {
        try {
            ImageGenerationVO result = imageGenerationService.queryTaskStatus(taskId);
            return AjaxResult.success(result);
        } catch (Exception e) {
//            logger.error("查询任务状态失败", e);
            return AjaxResult.error("查询失败: " + e.getMessage());
        }
    }

    /**
     * 取消任务
     */
    @ApiOperation("取消任务")
    @DeleteMapping("/task/{taskId}")
    public AjaxResult cancelTask(@PathVariable String taskId) {
        try {
            imageGenerationService.cancelTask(taskId);
            return AjaxResult.success("任务已取消");
        } catch (Exception e) {
//            logger.error("取消任务失败", e);
            return AjaxResult.error("取消失败: " + e.getMessage());
        }
    }

//    /**
//     * 查询历史记录
//     */
//    @ApiOperation("查询历史记录")
//    @GetMapping("/history")
//    public TableDataInfo getHistory() {
//        startPage();
//        return getDataTable(imageGenerationService.getHistoryList());
//    }
}