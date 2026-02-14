package org.ruoyi.chat.controller.gemini.request;

import lombok.Data;

@Data
public class ImageGenRequest {
    private String prompt;
    private String model;
    private String size;
    private Integer n;
    private String resolution;
    private String[] imageUrls;
}
