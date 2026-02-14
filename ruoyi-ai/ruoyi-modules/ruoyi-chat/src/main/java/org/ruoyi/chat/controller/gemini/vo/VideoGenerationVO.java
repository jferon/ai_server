package org.ruoyi.chat.controller.gemini.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.Date;
import java.util.List;

/**
 * 视频生成结果VO
 */
@Data
@ApiModel("视频生成结果")
public class VideoGenerationVO {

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

    @ApiModelProperty("生成的视频列表")
    private List<GeneratedVideo> videos;

    @ApiModelProperty("错误信息")
    private String errorMessage;

    /**
     * 生成的视频内部类
     */
    @Data
    @ApiModel("生成的视频")
    public static class GeneratedVideo {
        @ApiModelProperty("视频URL")
        private String url;

        @ApiModelProperty("缩略图URL")
        private String thumbnailUrl;

        @ApiModelProperty("视频时长(秒)")
        private Integer duration;

        @ApiModelProperty("视频宽高比")
        private String aspectRatio;

        @ApiModelProperty("过期时间")
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        private Date expiresAt;
    }
}
