package org.ruoyi.chat.controller.gemini.response;

import lombok.Data;

@Data
public class ImageGenResponse {
    private String status;
    private int progress;
    private String[] imageUrls;
}
