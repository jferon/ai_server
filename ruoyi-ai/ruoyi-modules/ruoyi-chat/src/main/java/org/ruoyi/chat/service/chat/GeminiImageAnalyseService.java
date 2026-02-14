package org.ruoyi.chat.service.chat;

import org.ruoyi.chat.controller.chat.GeminiImageAnalyseController.*;
import org.ruoyi.common.chat.utils.AjaxResult;
import org.springframework.web.multipart.MultipartFile;

/**
 * Gemini图片分析服务接口
 */
public interface GeminiImageAnalyseService {

    /**
     * 上传图片到OSS服务器
     *
     * @param file 文件
     * @return 上传结果
     */
    AjaxResult uploadImage(MultipartFile file);

    /**
     * 分析图片（支持多张图片）
     *
     * @param request 分析请求
     * @return 分析结果
     */
    AjaxResult analyzeImage(AnalyzeImageRequest request);

    /**
     * 并行生成N张图片
     *
     * @param request 生成请求
     * @return 生成结果
     */
    AjaxResult generateParallel(GenerateParallelRequest request);

    /**
     * 垂直合并图片
     *
     * @param request 合并请求
     * @return 合并结果
     */
    AjaxResult mergeVertical(MergeVerticalRequest request);
}
