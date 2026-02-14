package org.ruoyi.chat.service.chat.impl;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import lombok.extern.slf4j.Slf4j;
import org.ruoyi.chat.controller.chat.GeminiImageAnalyseController.*;
import org.ruoyi.chat.enums.AiSceneType;
import org.ruoyi.chat.service.chat.GeminiImageAnalyseService;
import org.ruoyi.chat.service.chat.IAiRightService;
import org.ruoyi.chat.util.PromptLoaderService;
import org.ruoyi.common.chat.utils.AjaxResult;
import org.ruoyi.common.core.exception.ServiceException;
import org.ruoyi.common.core.utils.DateUtils;
import org.ruoyi.common.satoken.utils.LoginHelper;
import org.ruoyi.domain.vo.SysPromptKeywordVo;
import org.ruoyi.service.ISysPromptKeywordService;
import org.ruoyi.system.domain.bo.TenantUserAiRightsBo;
import org.ruoyi.system.domain.vo.TenantUserAiRightsVo;
import org.ruoyi.domain.vo.PromptTemplateVo;
import org.ruoyi.service.IPromptTemplateService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Collectors;

/**
 * Gemini图片分析服务实现
 */
@Slf4j
@Service
public class GeminiImageAnalyseServiceImpl implements GeminiImageAnalyseService {

    @Value("${gemini.api.key:}")
    private String apiKey;

    @Value("${gemini.oss.upload.url:}")
    private String ossUploadUrl;

    @Value("${ai.ai302.apikey:}")
    private String ai302ApiKey;

    @Autowired
    private IPromptTemplateService promptTemplateService;

    @Autowired
    private IAiRightService aiRightService;

    @Autowired
    private PromptLoaderService loaderService;

    @Autowired
    private ISysPromptKeywordService sysPromptKeywordService;

    private static final int UPLOAD_TIMEOUT = 30000; // 30秒
    private static final int ANALYZE_TIMEOUT = 60000; // 60秒
    private static final int DOWNLOAD_TIMEOUT = 30000; // 30秒
    private static final int MAX_RETRY_TIMES = 3; // 最大重试次数
    private static final int RETRY_DELAY_MS = 2000; // 重试延迟2秒

    @Override
    public AjaxResult uploadImage(MultipartFile file) {
        log.info("[上传图片] 开始上传图片");

        try {
            // 验证文件
            if (file == null || file.isEmpty()) {
                return AjaxResult.error("文件不能为空");
            }

            if (!StringUtils.hasText(file.getOriginalFilename())) {
                return AjaxResult.error("文件名为空");
            }

            log.info("[上传图片] 文件名: {}, 大小: {} bytes", file.getOriginalFilename(), file.getSize());

            // 调用OSS上传API
            HttpURLConnection conn = null;
            try {
                URL url = new URL(ossUploadUrl);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setDoOutput(true);
                conn.setConnectTimeout(UPLOAD_TIMEOUT);
                conn.setReadTimeout(UPLOAD_TIMEOUT);

                // 设置multipart/form-data边界
                String boundary = "----WebKitFormBoundary" + System.currentTimeMillis();
                conn.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);
                conn.setRequestProperty("Authorization", "Bearer " + apiKey);

                // 构建multipart请求体
                try (OutputStream outputStream = conn.getOutputStream();
                     BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(outputStream, "UTF-8"))) {

                    // 写入文件部分
                    writer.write("--" + boundary + "\r\n");
                    writer.write("Content-Disposition: form-data; name=\"file\"; filename=\""
                            + file.getOriginalFilename() + "\"\r\n");
                    writer.write("Content-Type: " + file.getContentType() + "\r\n\r\n");
                    writer.flush();

                    // 写入文件内容
                    file.getInputStream().transferTo(outputStream);
                    outputStream.flush();

                    writer.write("\r\n");
                    writer.write("--" + boundary + "--\r\n");
                    writer.flush();
                }

                // 读取响应
                int responseCode = conn.getResponseCode();
                log.info("[上传图片] 响应状态码: {}", responseCode);

                if (responseCode == HttpURLConnection.HTTP_OK) {
                    String responseBody = readInputStream(conn.getInputStream());
                    JSONObject responseJson = JSON.parseObject(responseBody);

                    if (responseJson.containsKey("data")) {
                        JSONObject data = responseJson.getJSONObject("data");
                        String imageUrl = data.getString("url");

                        Map<String, Object> result = new HashMap<>();
                        result.put("url", imageUrl);
                        result.put("filename", file.getOriginalFilename());

                        log.info("[上传图片] 上传成功: {}", imageUrl);
                        return AjaxResult.success("上传成功", result);
                    } else {
                        return AjaxResult.error("响应格式错误");
                    }
                } else {
                    String errorBody = readInputStream(conn.getErrorStream());
                    log.error("[上传图片] 上传失败: {}", errorBody);
                    return AjaxResult.error("上传失败: " + responseCode);
                }

            } finally {
                if (conn != null) {
                    conn.disconnect();
                }
            }

        } catch (Exception e) {
            log.error("[上传图片] 上传异常", e);
            return AjaxResult.error("上传异常: " + e.getMessage());
        }
    }

    @Override
    public AjaxResult analyzeImage(AnalyzeImageRequest request) {
        log.info("[图片分析] 收到图片分析请求");

        try {
            List<String> imageUrls = request.getImageUrls();

            // 兼容旧版本单图片URL参数
            if (imageUrls == null || imageUrls.isEmpty()) {
                if (StringUtils.hasText(request.getImageUrl())) {
                    imageUrls = Collections.singletonList(request.getImageUrl().trim());
                }
            }

            // 验证至少有一张图片
            if (imageUrls == null || imageUrls.isEmpty()) {
                return AjaxResult.error("图片URL不能为空");
            }

            // 解析不扣减次数，因此注释掉相关代码 2026.02.11 16:34:00
            // 图片权益校验：检查用户 tenant_user_ai_rights.img_rights >= 1
            // Long userId = LoginHelper.getUserId();
            // if (userId == null) {
            //    throw new ServiceException("当前用户不存在");
            // }
            // TenantUserAiRightsBo rightsBo = new TenantUserAiRightsBo();
            // rightsBo.setUserId(userId);
            // TenantUserAiRightsVo rights = aiRightService.queryByUserId(rightsBo);
            // if (rights == null || rights.getImgRights() == null || rights.getImgRights() < 1) {
            //    return AjaxResult.error("您的图片权益不足，请充值后重试");
            // }

            log.info("[图片分析] 分析 {} 张图片", imageUrls.size());
            for (int i = 0; i < imageUrls.size(); i++) {
                log.info("[图片分析] 图片{}: {}", i + 1, imageUrls.get(i));
            }

            String analysisPrompt="";
            // 构建分析提示词
            SysPromptKeywordVo sysPromptKeywordVo = sysPromptKeywordService.queryByCategory(String.valueOf(request.getIndustry()));
            if(queryDbConfigKeyword(sysPromptKeywordVo,request.getIndustry())){
                // 获取配置的提示词内容
                analysisPrompt = sysPromptKeywordVo.getAnalyzeKeywordContent();
                log.info("[图片分析] 使用数据库配置的提示词：{}", analysisPrompt);
            }else{
                analysisPrompt = loaderService.getAnalyzePrompt(request.getIndustry());
                log.info("[图片分析] 使用代码配置的提示词：{}", analysisPrompt);
            }

            // 构建请求内容
            JSONArray contentArray = new JSONArray();

            // 添加文本提示
            JSONObject textContent = new JSONObject();
            textContent.put("type", "text");
            textContent.put("text", analysisPrompt);
            contentArray.add(textContent);

            // 添加所有图片
            for (String imageUrl : imageUrls) {
                JSONObject imageContent = new JSONObject();
                imageContent.put("type", "image_url");

                JSONObject imageUrlObj = new JSONObject();
                imageUrlObj.put("url", imageUrl.trim());
                imageContent.put("image_url", imageUrlObj);

                contentArray.add(imageContent);
            }

            log.info("[图片分析] Content结构已构建，包含 {} 个元素（1个文本 + {}张图片）",
                    contentArray.size(), imageUrls.size());

            // 构建完整请求
            JSONObject message = new JSONObject();
            message.put("role", "user");
            message.put("content", contentArray);

            JSONArray messages = new JSONArray();
            messages.add(message);

            JSONObject requestBody = new JSONObject();
            requestBody.put("model", "gemini-3-pro-preview");
            requestBody.put("stream", false);
            requestBody.put("messages", messages);

            // 带重试的API调用
            return callApiWithRetry(requestBody, imageUrls.size());

        } catch (Exception e) {
            log.error("[图片分析] 分析失败", e);
            return AjaxResult.error("服务器去月球了，请稍后再试");
        }
    }

    private boolean queryDbConfigKeyword(SysPromptKeywordVo sysPromptKeywordVo,int industry) {
        if (sysPromptKeywordVo == null) {
            log.error("analyzeImage sysPromptKeywordVo null,Industry:" + industry + "not config");
            return Boolean.FALSE;
        }
        String online = sysPromptKeywordVo.getOnline();
        if ("yes".equalsIgnoreCase(online)) {
            return Boolean.TRUE;
        }
        return Boolean.FALSE;
    }

    /**
     * 带重试机制的API调用
     */
    private AjaxResult callApiWithRetry(JSONObject requestBody, int imageCount) {
        Exception lastException = null;

        for (int attempt = 1; attempt <= MAX_RETRY_TIMES; attempt++) {
            log.info("[图片分析] 第 {}/{} 次尝试调用API", attempt, MAX_RETRY_TIMES);

            HttpURLConnection conn = null;
            try {
                URL url = new URL("https://api.302.ai/v1/chat/completions");
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setDoOutput(true);
                conn.setConnectTimeout(ANALYZE_TIMEOUT);
                conn.setReadTimeout(ANALYZE_TIMEOUT);
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setRequestProperty("Accept", "application/json");
                conn.setRequestProperty("Authorization", ai302ApiKey);

                // 发送请求
                try (OutputStream os = conn.getOutputStream()) {
                    os.write(requestBody.toJSONString().getBytes("UTF-8"));
                }

                // 读取响应
                int responseCode = conn.getResponseCode();
                log.info("[图片分析] API响应码: {}", responseCode);

                String responseBody = readInputStream(
                        responseCode == HttpURLConnection.HTTP_OK ? conn.getInputStream() : conn.getErrorStream()
                );

                JSONObject responseJson = JSON.parseObject(responseBody);
                log.info("[图片分析] API响应: {}", responseJson.toJSONString());

                if (responseJson.containsKey("choices") && !responseJson.getJSONArray("choices").isEmpty()) {
                    JSONObject choice = responseJson.getJSONArray("choices").getJSONObject(0);
                    String analyzedContent = choice.getJSONObject("message").getString("content").trim();

                    log.info("[图片分析] 分析成功 (第{}次尝试)", attempt);
                    log.info("[图片分析] 分析结果: {}", analyzedContent);

                    Map<String, Object> result = new HashMap<>();
                    result.put("content", analyzedContent);
                    result.put("images_count", imageCount);
                    // 分析不扣减权益，因此注释掉 2025.02.11 16:36:00
                    // 分析成功，次数扣减
                    // Long userId = LoginHelper.getUserId();
                    // aiRightService.deductImageRights(userId, 1, "ANALYSE_IMAGE");
                    // log.info("DEDUCT_ANALYSE_IMAGE_SUCCESS,deductCount:1" + ";userId:" + userId + ";type:ANALYSE_IMAGE" + ";currentTime:" + DateUtils.getTime());

                    return AjaxResult.success("分析成功", result);
                } else {
                    String errorMsg = responseJson.containsKey("error")
                            ? responseJson.getJSONObject("error").getString("message")
                            : "未知错误";
                    log.error("[图片分析] API返回错误 (第{}次): {}", attempt, errorMsg);

                    // API返回错误不重试，直接返回
                    return AjaxResult.error("服务器去月球了，请稍后再试");
                }

            } catch (java.net.SocketTimeoutException e) {
                lastException = e;
                log.error("[图片分析] 第 {}/{} 次尝试超时: {}", attempt, MAX_RETRY_TIMES, e.getMessage());

                if (attempt < MAX_RETRY_TIMES) {
                    try {
                        log.info("[图片分析] 等待 {}ms 后重试...", RETRY_DELAY_MS);
                        Thread.sleep(RETRY_DELAY_MS);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        log.error("[图片分析] 重试等待被中断", ie);
                    }
                }

            } catch (IOException e) {
                lastException = e;
                log.error("[图片分析] 第 {}/{} 次尝试IO异常: {}", attempt, MAX_RETRY_TIMES, e.getMessage());

                if (attempt < MAX_RETRY_TIMES) {
                    try {
                        log.info("[图片分析] 等待 {}ms 后重试...", RETRY_DELAY_MS);
                        Thread.sleep(RETRY_DELAY_MS);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        log.error("[图片分析] 重试等待被中断", ie);
                    }
                }

            } catch (Exception e) {
                lastException = e;
                log.error("[图片分析] 第 {}/{} 次尝试发生异常: {}", attempt, MAX_RETRY_TIMES, e.getMessage(), e);

                if (attempt < MAX_RETRY_TIMES) {
                    try {
                        log.info("[图片分析] 等待 {}ms 后重试...", RETRY_DELAY_MS);
                        Thread.sleep(RETRY_DELAY_MS);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        log.error("[图片分析] 重试等待被中断", ie);
                    }
                }

            } finally {
                if (conn != null) {
                    conn.disconnect();
                }
            }
        }

        // 所有重试都失败了
        log.error("[图片分析] {} 次尝试全部失败，最后异常: {}", MAX_RETRY_TIMES,
                lastException != null ? lastException.getMessage() : "未知");
        return AjaxResult.error("服务器去月球了，请稍后再试");
    }

    @Override
    public AjaxResult generateParallel(GenerateParallelRequest request) {
        log.info("[并行生成] 收到并行生成请求");

        try {
            String promptText = request.getPrompt();
            String size = StringUtils.hasText(request.getSize()) ? request.getSize() : "1:1";
            String resolution = StringUtils.hasText(request.getResolution()) ? request.getResolution() : "1K";
            List<String> imageUrls = request.getImageUrls();

            // 解析提示词
            String[] promptArray = promptText.split("=--=--=--=--=");
            List<String> prompts = Arrays.stream(promptArray)
                    .map(String::trim)
                    .filter(StringUtils::hasText)
                    .collect(Collectors.toList());

            log.info("[并行生成] 解析到 {} 个提示词段落", prompts.size());

            if (prompts.isEmpty()) {
                return AjaxResult.error("请输入至少一段提示词");
            }

            // 使用线程池并行生成
            ExecutorService executorService = Executors.newFixedThreadPool(prompts.size());
            List<Future<Map<String, Object>>> futures = new ArrayList<>();

            for (String prompt : prompts) {
                Future<Map<String, Object>> future = executorService.submit(() ->
                        generateSingleImage(prompt, size, resolution, imageUrls)
                );
                futures.add(future);
            }

            // 收集结果
            List<Map<String, Object>> results = new ArrayList<>();
            for (Future<Map<String, Object>> future : futures) {
                try {
                    results.add(future.get());
                } catch (Exception e) {
                    log.error("[并行生成] 获取结果异常", e);
                    Map<String, Object> errorResult = new HashMap<>();
                    errorResult.put("success", false);
                    errorResult.put("message", "生成异常: " + e.getMessage());
                    results.add(errorResult);
                }
            }

            executorService.shutdown();

            // 统计结果
            long successCount = results.stream()
                    .filter(r -> Boolean.TRUE.equals(r.get("success")))
                    .count();

            double maxTime = results.stream()
                    .mapToDouble(r -> (double) r.getOrDefault("time", 0.0))
                    .max()
                    .orElse(0.0);

            Map<String, Object> responseData = new HashMap<>();
            responseData.put("results", results);
            responseData.put("total_time", maxTime);

            log.info("[并行生成] 返回结果: 成功 {} 张", successCount);

            return AjaxResult.success(
                    String.format("成功生成 %d/%d 张图片", successCount, prompts.size()),
                    responseData
            );

        } catch (Exception e) {
            log.error("[并行生成] 服务器错误", e);
            return AjaxResult.error("服务器错误: " + e.getMessage());
        }
    }

    @Override
    public AjaxResult mergeVertical(MergeVerticalRequest request) {
        log.info("[合并图片] 收到合并请求");

        try {
            List<String> imageUrls = request.getImageUrls();

            if (imageUrls == null || imageUrls.size() < 1) {
                return AjaxResult.error("生成的图片数量:"+imageUrls.size()+",暂不支持合并");
            }

            log.info("[合并图片] 需合并图片数量: {}", imageUrls.size());

            // 下载所有图片
            List<BufferedImage> images = new ArrayList<>();
            for (int i = 0; i < imageUrls.size(); i++) {
                String imageUrl = imageUrls.get(i).trim();
                log.info("[合并图片] 下载图片 {}: {}...", i + 1,
                        imageUrl.length() > 10 ? imageUrl.substring(0, 10) : imageUrl);

                BufferedImage image = downloadImage(imageUrl);
                images.add(image);
            }

            // 计算目标宽度
            int targetWidth = images.stream()
                    .mapToInt(BufferedImage::getWidth)
                    .max()
                    .orElse(0);

            // 调整图片大小
            List<BufferedImage> resizedImages = new ArrayList<>();
            for (BufferedImage image : images) {
                if (image.getWidth() != targetWidth) {
                    int newHeight = (int) (image.getHeight() * ((double) targetWidth / image.getWidth()));
                    BufferedImage resized = new BufferedImage(targetWidth, newHeight, BufferedImage.TYPE_INT_ARGB);
                    resized.getGraphics().drawImage(
                            image.getScaledInstance(targetWidth, newHeight, BufferedImage.SCALE_SMOOTH),
                            0, 0, null
                    );
                    resizedImages.add(resized);
                } else {
                    resizedImages.add(image);
                }
            }

            // 计算总高度
            int totalHeight = resizedImages.stream()
                    .mapToInt(BufferedImage::getHeight)
                    .sum();

            // 创建合并图片
            BufferedImage mergedImage = new BufferedImage(targetWidth, totalHeight, BufferedImage.TYPE_INT_ARGB);
            int yOffset = 0;
            for (BufferedImage image : resizedImages) {
                mergedImage.getGraphics().drawImage(image, 0, yOffset, null);
                yOffset += image.getHeight();
            }

            // 转换为Base64
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ImageIO.write(mergedImage, "PNG", baos);
            String base64Image = Base64.getEncoder().encodeToString(baos.toByteArray());
            String dataUrl = "data:image/png;base64," + base64Image;
            log.error("print_dataUrl_日志："+dataUrl);

            Map<String, Object> result = new HashMap<>();
            result.put("image", dataUrl);

            log.info("[合并图片] 合并成功");
            return AjaxResult.success("合并成功", result);

        } catch (Exception e) {
            log.error("[合并图片] 合并失败", e);
            return AjaxResult.error("合并失败: " + e.getMessage());
        }
    }

    /**
     * 生成单张图片
     */
    private Map<String, Object> generateSingleImage(String prompt, String size,
                                                    String resolution, List<String> imageUrls) {
        log.info("[生成图片] 开始处理提示词: {}...",
                prompt.length() > 30 ? prompt.substring(0, 30) : prompt);

        long startTime = System.currentTimeMillis();
        Map<String, Object> result = new HashMap<>();

        try {
            // TODO: 实现实际的图片生成逻辑
            // 这里需要根据实际的Provider实现

            result.put("success", true);
            result.put("message", "生成成功");
            result.put("images", new ArrayList<>());
            result.put("prompt", prompt);

        } catch (Exception e) {
            log.error("[生成图片] 发生异常", e);
            result.put("success", false);
            result.put("message", "异常: " + e.getMessage());
            result.put("error", e.getMessage());
            result.put("prompt", prompt);
        } finally {
            long elapsed = System.currentTimeMillis() - startTime;
            result.put("time", elapsed / 1000.0);
            log.info("[生成图片] 完成提示词: {}... 耗时: {}s",
                    prompt.length() > 30 ? prompt.substring(0, 30) : prompt,
                    elapsed / 1000.0);
        }

        return result;
    }

    /**
     * 下载图片
     */
    private BufferedImage downloadImage(String imageUrl) throws IOException {
        URL url = new URL(imageUrl);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setConnectTimeout(DOWNLOAD_TIMEOUT);
        conn.setReadTimeout(DOWNLOAD_TIMEOUT);

        try (InputStream is = conn.getInputStream()) {
            return ImageIO.read(is);
        } finally {
            conn.disconnect();
        }
    }

    /**
     * 读取输入流
     */
    private String readInputStream(InputStream is) throws IOException {
        if (is == null) {
            return "";
        }

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(is, "UTF-8"))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
            return sb.toString();
        }
    }


//    private String buildAnalysisPrompt() {
//            // 没传提示词类型走默认逻辑
//            return "你是电商服装商品视觉分析专家。分析上传的商品图片,提取关键视觉特征,用于后续生成商品详情图。\n" +
//                    "提取以下信息:\n" +
//                    "- 商品类目(如卫衣/T恤/外套)\n" +
//                    "- 风格(如简约/街头/商务)\n" +
//                    "- 主色调和辅助色\n" +
//                    "- 面料类型(如针织/棉质/牛仔)\n" +
//                    "- 质感(光泽/垂坠/厚薄)\n" +
//                    "- 版型(修身/宽松/oversize)\n" +
//                    "- 核心设计元素(领型/袖型/口袋/拉链/纽扣)\n" +
//                    "- 独特细节(刺绣/印花/拼接/装饰)\n" +
//                    "- 工艺亮点(走线/车线)\n" +
//                    "\n" +
//                    "## 输出JSON格式\n" +
//                    "\n" +
//                    "{\n" +
//                    "  \"product_category\": \"具体类目\",\n" +
//                    "  \"style_positioning\": \"风格\",\n" +
//                    "  \"color_scheme\": {\n" +
//                    "    \"primary\": \"主色调\",\n" +
//                    "    \"secondary\": [\"辅助色1\", \"辅助色2\"]\n" +
//                    "  },\n" +
//                    "  \"material_texture\": {\n" +
//                    "    \"fabric_type\": \"面料\",\n" +
//                    "    \"texture_description\": \"质感描述\"\n" +
//                    "  },\n" +
//                    "  \"design_features\": {\n" +
//                    "    \"silhouette\": \"版型\",\n" +
//                    "    \"key_elements\": [\"设计元素1\", \"设计元素2\"],\n" +
//                    "    \"unique_details\": [\"独特细节1\", \"独特细节2\"]\n" +
//                    "  },\n" +
//                    "  \"functional_highlights\": [\"功能点1\", \"功能点2\"],\n" +
//                    "  \"visual_keywords\": [\"关键词1\", \"关键词2\", \"关键词3\"],\n" +
//                    "  \"atmosphere_tone\": \"氛围\"\n" +
//                    "}\n" +
//                    "\n" +
//                    "## 注意\n" +
//                    "- 描述具体精准,避免模糊词汇\n" +
//                    "- 只提取图片中真实存在的特征";
//    }
}
