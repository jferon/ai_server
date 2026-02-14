package org.ruoyi.chat.controller.gemini.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import java.util.List;

/**
 * 视频生成请求DTO
 */
@Data
@ApiModel("视频生成请求参数")
public class VideoGenerationDTO {

    @ApiModelProperty(value = "模型名称", required = true, example = "veo3.1-fast")
    @NotBlank(message = "模型名称不能为空")
    private String model;

    @ApiModelProperty(value = "提示词", required = true, example = "海豚在碧蓝海洋中跳跃")
    @NotBlank(message = "提示词不能为空")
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