package org.ruoyi.chat.controller.gemini;

import okhttp3.*;
import org.ruoyi.chat.controller.gemini.request.ImageGenRequest;
import org.ruoyi.chat.controller.gemini.response.ImageGenResponse;
import org.springframework.stereotype.Service;
import com.alibaba.fastjson2.JSON;
import java.io.IOException;
import java.util.Map;

@Service
public class ImageGenService {

    private final OkHttpClient client = new OkHttpClient();
    private final String API_KEY = "Bearer sk-你自己的Token";
    private final String SUBMIT_URL = "https://api.apimart.ai/v1/images/generations";
    private final String STATUS_URL_PREFIX = "https://api.apimart.ai/v1/tasks/";

    /**
     * 提交图像生成任务
     */
    public String submitImageGen(ImageGenRequest req) throws IOException {
        String jsonReq = JSON.toJSONString(Map.of(
                "model", req.getModel(),
                "prompts", req.getPrompt(),
                "size", req.getSize(),
                "n", req.getN(),
                "resolution", req.getResolution(),
                "image_urls", req.getImageUrls()
        ));

        RequestBody body = RequestBody.create(
                jsonReq,
                MediaType.parse("application/json")
        );

        Request request = new Request.Builder()
                .url(SUBMIT_URL)
                .addHeader("Authorization", API_KEY)
                .post(body)
                .build();

        try (Response response = client.newCall(request).execute()) {
            Map respMap = JSON.parseObject(response.body().string(), Map.class);
            Map data0 = ((java.util.List<Map>)respMap.get("data")).get(0);
            return (String) data0.get("task_id");
        }
    }

    /**
     * 根据 taskId 轮询状态
     */
    public ImageGenResponse queryStatus(String taskId) throws IOException {
        Request request = new Request.Builder()
                .url(STATUS_URL_PREFIX + taskId)
                .addHeader("Authorization", API_KEY)
                .get()
                .build();

        try (Response response = client.newCall(request).execute()) {
            Map respMap = JSON.parseObject(response.body().string(), Map.class);
            Map data = (Map) respMap.get("data");

            ImageGenResponse result = new ImageGenResponse();
            result.setStatus((String) data.get("status"));
            result.setProgress((Integer)((Map) data.get("progress") == null ? Map.of("progress",0) : data.get("progress")));

            if(data.get("result") != null){
                Map resultData = (Map) data.get("result");
                java.util.List<Map> imgs = (java.util.List<Map>)resultData.get("images");
                if(imgs != null && !imgs.isEmpty()){
                    String[] urls = ((java.util.List<String>) imgs.get(0).get("url")).toArray(new String[0]);
                    result.setImageUrls(urls);
                }
            }
            return result;
        }
    }
}
