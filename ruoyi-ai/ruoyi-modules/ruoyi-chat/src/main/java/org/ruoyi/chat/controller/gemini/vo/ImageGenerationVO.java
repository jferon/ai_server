package org.ruoyi.chat.controller.gemini.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.Date;
import java.util.List;

/**
 * 图片生成结果VO
 */
@Data
@ApiModel("图片生成结果")
public class ImageGenerationVO {

    @ApiModelProperty("任务ID")
    private String taskId;

    @ApiModelProperty("状态: submitted, processing, completed, failed")
    private String status;

    @ApiModelProperty("进度 0-100")
    private Integer progress;

    @ApiModelProperty("预估时间(秒)")
    private Integer estimatedTime;

    @ApiModelProperty("实际耗时(秒)")
    private Integer actualTime;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date created;

    @ApiModelProperty("完成时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date completed;

    @ApiModelProperty("生成的图片列表")
    private List<GeneratedImage> images;

    @ApiModelProperty("错误信息")
    private String errorMessage;

    @ApiModelProperty("作品表id")
    private Long workId;

    @ApiModelProperty("权益返回内容")
    private String rightsContent;

    /**
     * 生成的图片内部类
     */
    @Data
    @ApiModel("生成的图片")
    public static class GeneratedImage {
        @ApiModelProperty("图片URL")
        private String url;

        @ApiModelProperty("过期时间")
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        private Date expiresAt;
    }
}