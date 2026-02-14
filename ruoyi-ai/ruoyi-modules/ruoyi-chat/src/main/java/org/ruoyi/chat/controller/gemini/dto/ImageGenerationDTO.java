package org.ruoyi.chat.controller.gemini.dto;

//import lombok.Data;
//import lombok.NoArgsConstructor;
//
//import java.util.List;
//
///**
// * 图片生成请求DTO
// */
//@Data
//@NoArgsConstructor
//public class ImageGenerationDTO {
//
//    private String model;
//
//    private String prompt;
//
//    private String size;
//
//    private Integer n;
//
//    private String resolution;
//
//    private List<String> imageUrls;
//
//    private Boolean useWebSocket = true;
//}

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import java.util.List;

/**
 * 图片生成请求DTO
 */
@Data
@ApiModel("图片生成请求参数")
public class ImageGenerationDTO {

    @ApiModelProperty(value = "模型名称", required = true, example = "gemini-3-pro-image-preview")
    @NotBlank(message = "模型名称不能为空")
    private String model;

    @ApiModelProperty(value = "提示词", required = true, example = "A bamboo forest path under moonlight")
    @NotBlank(message = "提示词不能为空")
    private String prompt;

    @ApiModelProperty(value = "图片尺寸", example = "1:1")
    private String size;

    @ApiModelProperty(value = "生成数量", example = "1")
    private Integer n;

    @ApiModelProperty(value = "分辨率", example = "1K")
    private String resolution;

    @ApiModelProperty(value = "参考图片URL列表")
    private List<String> imageUrls;

    @ApiModelProperty(value = "是否使用WebSocket通知", example = "true")
    private Boolean useWebSocket = true;

    private String workType;

    private String userId;

    /**
     * 视频生成请求DTO
     */
    @Data
    @ApiModel("视频生成请求参数")
    public static class VideoGenerationDTO {

        @ApiModelProperty(value = "模型名称", required = true, example = "veo3.1-fast")
        @javax.validation.constraints.NotBlank(message = "模型名称不能为空")
        private String model;

        @ApiModelProperty(value = "提示词", required = true, example = "海豚在碧蓝海洋中跳跃")
        @javax.validation.constraints.NotBlank(message = "提示词不能为空")
        private String prompt;

        @ApiModelProperty(value = "视频时长(秒)", example = "8")
        @Min(value = 1, message = "视频时长最小为1秒")
        @Max(value = 60, message = "视频时长最大为60秒")
        private Integer duration;

        @ApiModelProperty(value = "视频宽高比", example = "16:9")
        private String aspectRatio;

        @ApiModelProperty(value = "参考图片URL列表")
        private List<String> imageUrls;

        @ApiModelProperty(value = "是否使用WebSocket通知", example = "true")
        private Boolean useWebSocket = true;
    }
}