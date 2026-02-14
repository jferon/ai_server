package org.ruoyi.chat.controller.chat;

import cn.dev33.satoken.annotation.SaIgnore;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.ruoyi.chat.service.chat.GeminiImageAnalyseService;
import org.ruoyi.common.chat.utils.AjaxResult;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Api(tags = "Gemini图片分析")
@RestController
@RequestMapping("/ai/image")
public class GeminiImageAnalyseController {

    @Autowired
    private GeminiImageAnalyseService geminiImageAnalyseService;

    @ApiOperation("上传图片到OSS")
    @PostMapping("/upload")
    @SaIgnore
    public AjaxResult uploadImage(@RequestParam("file") MultipartFile file) {
        return geminiImageAnalyseService.uploadImage(file);
    }

    @ApiOperation("分析图片")
    @PostMapping("/analyze")
    @SaIgnore
    public AjaxResult analyzeImage(@RequestBody AnalyzeImageRequest request) {
        return geminiImageAnalyseService.analyzeImage(request);
    }

    @ApiOperation("并行生成图片")
    @PostMapping("/generate-parallel")
    @SaIgnore
    public AjaxResult generateParallel(@RequestBody GenerateParallelRequest request) {
        return geminiImageAnalyseService.generateParallel(request);
    }

    @ApiOperation("垂直合并图片")
    @PostMapping("/merge-vertical")
    @SaIgnore
    public AjaxResult mergeVertical(@RequestBody MergeVerticalRequest request) {
        return geminiImageAnalyseService.mergeVertical(request);
    }

    /**
     * 图片分析请求对象
     */
    public static class AnalyzeImageRequest {
        private List<String> imageUrls;
        private String imageUrl; // 兼容旧版本单图片URL
        private String promptType;
        private int industry;

        public List<String> getImageUrls() {
            return imageUrls;
        }

        public void setImageUrls(List<String> imageUrls) {
            this.imageUrls = imageUrls;
        }

        public String getImageUrl() {
            return imageUrl;
        }

        public void setImageUrl(String imageUrl) {
            this.imageUrl = imageUrl;
        }

        public String getPromptType() {
            return promptType;
        }

        public void setPromptType(String promptType) {
            this.promptType = promptType;
        }

        public int getIndustry() {
            return industry;
        }

        public void setIndustry(int industry) {
            this.industry = industry;
        }
    }

    /**
     * 并行生成图片请求对象
     */
    public static class GenerateParallelRequest {
        private String prompt;
        private String size;
        private String resolution;
        private List<String> imageUrls;

        public String getPrompt() {
            return prompt;
        }

        public void setPrompt(String prompt) {
            this.prompt = prompt;
        }

        public String getSize() {
            return size;
        }

        public void setSize(String size) {
            this.size = size;
        }

        public String getResolution() {
            return resolution;
        }

        public void setResolution(String resolution) {
            this.resolution = resolution;
        }

        public List<String> getImageUrls() {
            return imageUrls;
        }

        public void setImageUrls(List<String> imageUrls) {
            this.imageUrls = imageUrls;
        }
    }

    /**
     * 合并图片请求对象
     */
    public static class MergeVerticalRequest {
        private List<String> imageUrls;

        public List<String> getImageUrls() {
            return imageUrls;
        }

        public void setImageUrls(List<String> imageUrls) {
            this.imageUrls = imageUrls;
        }
    }
}