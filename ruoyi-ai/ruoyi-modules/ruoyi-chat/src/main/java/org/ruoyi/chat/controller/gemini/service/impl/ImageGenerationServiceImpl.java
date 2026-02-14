package org.ruoyi.chat.controller.gemini.service.impl;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import lombok.extern.slf4j.Slf4j;
import org.ruoyi.chat.controller.gemini.dto.ImageGenerationDTO;
import org.ruoyi.chat.controller.gemini.service.IImageGenerationService;
import org.ruoyi.chat.controller.gemini.vo.ImageGenerationVO;
import org.ruoyi.chat.service.chat.IAiRightService;
import org.ruoyi.common.core.exception.ServiceException;
import org.ruoyi.common.core.utils.DateUtils;
import org.ruoyi.service.ISysAiWorkService;
import org.ruoyi.system.domain.bo.AiCharRecordBo;
import org.ruoyi.system.domain.bo.TenantUserAiRightsBo;
import org.ruoyi.system.domain.vo.AiChatRecordVo;
import org.ruoyi.system.domain.vo.TenantUserAiRightsVo;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * AI图片生成Service实现类
 */
@Slf4j
@Service
public class ImageGenerationServiceImpl implements IImageGenerationService {

    @Value("${ai.apimart.url:https://api.apimart.ai}")
    private String apimartUrl;

    @Value("${ai.apimart.apikey}")
    private String apiKey;

    @Autowired
    private RestTemplate restTemplate;

    @Autowired
    private ISysAiWorkService sysAiWorkService;

    @Autowired
    private IAiRightService aiRightService;

//    @Autowired(required = false)
//    private ImageGenerationWebSocket webSocketHandler;

    // 缓存任务信息
    private final Map<String, ImageGenerationVO> taskCache = new ConcurrentHashMap<>();

    @Override
    public ImageGenerationVO submitGenerationTask(ImageGenerationDTO dto) {
        String url = apimartUrl + "/v1/images/generations";

        Long userId = Long.parseLong(dto.getUserId());
        int imageCount = dto.getN() != null ? dto.getN() : 1;

        ImageGenerationVO result = new ImageGenerationVO();
        // 图片权益校验：剩余 img_rights >= n(默认1)
        TenantUserAiRightsBo rightsBo = new TenantUserAiRightsBo();
        rightsBo.setUserId(userId);
        TenantUserAiRightsVo rights = aiRightService.queryByUserId(rightsBo);
        if (rights == null || rights.getImgRights() == null) {
            result.setRightsContent("图片权益不存在");
            return result;
        }
        if (rights.getImgRights() < imageCount) {
            result.setRightsContent("图片权益次数不足，请充值后再试");
            return result;
        }

        // 构建请求体
        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("model", dto.getModel());
        requestBody.put("prompt", dto.getPrompt());
        requestBody.put("size", dto.getSize() != null ? dto.getSize() : "1:1");
        requestBody.put("n", dto.getN() != null ? dto.getN() : 1);
        requestBody.put("resolution", dto.getResolution() != null ? dto.getResolution() : "1K");


        if (dto.getImageUrls() != null && !dto.getImageUrls().isEmpty()) {
            requestBody.put("image_urls", dto.getImageUrls());
        }

        //System.out.println(requestBody);
        // 设置请求头
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(apiKey);

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

        try {
            log.info("提交图片生成任务, 请求参数: {}", JSON.toJSONString(requestBody));

            // 设置超时时间，避免长时间卡住
            ResponseEntity<String> response = restTemplate.postForEntity(url, entity, String.class);

            log.info("API返回结果: {}", response.getBody());

            JSONObject jsonResponse = JSON.parseObject(response.getBody());

            if (jsonResponse == null) {
                throw new ServiceException("API响应为空");
            }

            Integer code = jsonResponse.getInteger("code");
            String message = jsonResponse.getString("message");

            if (code == null || code != 200) {
                String errorMsg = message != null ? message : "未知错误";
                throw new ServiceException("API调用失败: " + errorMsg);
            }

            // 解析返回的任务ID
            JSONObject data = jsonResponse.getJSONArray("data").getJSONObject(0);
            String taskId = data.getString("task_id");
            String status = data.getString("status");


            AiCharRecordBo aiCharRecordBo = new AiCharRecordBo();
            aiCharRecordBo.setWorkTitle(taskId);
            aiCharRecordBo.setStatus("0");
            aiCharRecordBo.setUserId(userId);
            aiCharRecordBo.setWorkType(dto.getWorkType());
            aiCharRecordBo.setCreateTime(DateUtils.getTime());
            aiCharRecordBo.setUpdateTime(DateUtils.getTime());
            Long workId = sysAiWorkService.insert(aiCharRecordBo);


            result.setTaskId(taskId);
            result.setStatus(status);
            result.setWorkId(workId);
            result.setProgress(0);
            result.setCreated(new Date());

            // 缓存任务信息
            taskCache.put(taskId, result);

            log.info("任务提交成功, taskId: {}", taskId);
            // 图片权益扣减，并写入 tenant_user_ai_rights_record(type=2)
            aiRightService.deductImageRights(userId, imageCount, dto.getWorkType());
            log.info("DEDUCT_IMAGE_SUCCESS,deductCount:" + imageCount + ";userId:" + userId + ";type:" + dto.getWorkType() + ";currentTime:" + DateUtils.getTime());
            // 🔥 关键：立即返回，不等待任务完成
            return result;

        } catch (Exception e) {
            log.error("提交图片生成任务失败", e);
            throw new ServiceException("提交任务失败: " + e.getMessage());
        }
    }

    @Override
    public ImageGenerationVO queryTaskStatus(String taskId) {
        String url = apimartUrl + "/v1/tasks/" + taskId + "?language=en";

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(apiKey);

        HttpEntity<Void> entity = new HttpEntity<>(headers);

        try {
            ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.GET, entity, String.class);
            JSONObject jsonResponse = JSON.parseObject(response.getBody());

            if (jsonResponse.getInteger("code") != 200) {
                throw new ServiceException("API调用失败: " + jsonResponse.getString("message"));
            }

            JSONObject data = jsonResponse.getJSONObject("data");
            ImageGenerationVO result = parseTaskData(data);

            try {
                // 添加详细日志
                log.info("开始处理任务结果, taskId: {}, result: {}", taskId, result);

                List<ImageGenerationVO.GeneratedImage> images = result.getImages();

                // 提前验证
                if (images == null || images.isEmpty()) {
                    log.warn("任务 {} 的图片列表为空", taskId);
                    return result;
                }

                log.info("获取到 {} 张图片", images.size());

                // 获取缓存
                ImageGenerationVO historyVO = (ImageGenerationVO) taskCache.get(taskId);
                if (historyVO == null) {
                    log.warn("任务 {} 在缓存中不存在", taskId);
                    return result;
                }

                log.info("从缓存获取到 historyVO, workId: {}", historyVO.getWorkId());

                // 查询记录
                AiChatRecordVo recordVo = sysAiWorkService.queryById(historyVO.getWorkId());
                if (recordVo == null) {
                    log.warn("未找到 workId 为 {} 的记录", historyVO.getWorkId());
                    return result;
                }

                String imageUrl = images.get(0).getUrl();
                log.info("准备更新记录图片, url: {}", imageUrl);

                // 更新记录
                updateRecordImage(recordVo, imageUrl);

                // 清理缓存
                taskCache.remove(taskId);
                log.info("任务 {} 处理完成并清理缓存", taskId);

                return result;

            } catch (Exception e) {
                log.error("查询任务状态失败, taskId: {}", taskId, e);
                throw new ServiceException("查询失败: " + e.getMessage());
            }
        } catch (Exception e) {
            log.error("查询任务状态失败", e);
            throw new ServiceException("查询失败: " + e.getMessage());
        }
    }

    private void updateRecordImage(AiChatRecordVo recordVo, String imageUrl) {
        AiCharRecordBo bo = new AiCharRecordBo();
        BeanUtils.copyProperties(recordVo, bo);
        bo.setFileUrl(imageUrl);
        System.out.println("bo.setFileUrl>>>>>>>>>>>>>>>>>>>>>>>"+imageUrl);
        sysAiWorkService.updateById(bo);
    }

    @Override
    public void cancelTask(String taskId) {
        // 从缓存中移除
        taskCache.remove(taskId);
        // 如果API支持取消，可以调用取消接口
    }

    @Override
    public List<ImageGenerationVO> getHistoryList() {
        return new ArrayList<>(taskCache.values());
    }

    /**
     * 异步轮询任务状态
     */
    @Async
    public void pollTaskStatusAsync(String taskId) {
        int maxRetries = 60; // 最多轮询60次
        int retryCount = 0;
        int interval = 5000; // 5秒轮询一次

        while (retryCount < maxRetries) {
            try {
                Thread.sleep(interval);

                ImageGenerationVO status = queryTaskStatus(taskId);

                // 通过WebSocket推送状态更新
//                if (webSocketHandler != null) {
//                    webSocketHandler.sendTaskUpdate(taskId, status);
//                }

                // 如果任务完成或失败，停止轮询
                if ("completed".equals(status.getStatus()) || "failed".equals(status.getStatus())) {
                    break;
                }

                retryCount++;
            } catch (Exception e) {
                log.error("轮询任务状态异常: taskId={}", taskId, e);
                retryCount++;
            }
        }
    }

    /**
     * 解析任务数据
     */
    private ImageGenerationVO parseTaskData(JSONObject data) {
        ImageGenerationVO result = new ImageGenerationVO();
        result.setTaskId(data.getString("id"));
        result.setStatus(data.getString("status"));
        result.setProgress(data.getInteger("progress"));
        result.setEstimatedTime(data.getInteger("estimated_time"));
        result.setActualTime(data.getInteger("actual_time"));
        result.setCreated(new Date(data.getLong("created") * 1000));

        if (data.containsKey("completed") && data.getLong("completed") != null) {
            result.setCompleted(new Date(data.getLong("completed") * 1000));
        }

        // 解析生成的图片
        if ("completed".equals(result.getStatus()) && data.containsKey("result")) {
            JSONObject resultData = data.getJSONObject("result");
            if (resultData.containsKey("images")) {
                List<ImageGenerationVO.GeneratedImage> images = new ArrayList<>();
                resultData.getJSONArray("images").forEach(item -> {
                    JSONObject imageObj = (JSONObject) item;
                    ImageGenerationVO.GeneratedImage image = new ImageGenerationVO.GeneratedImage();
                    image.setUrl(imageObj.getJSONArray("url").getString(0));
                    if (imageObj.containsKey("expires_at")) {
                        image.setExpiresAt(new Date(imageObj.getLong("expires_at") * 1000));
                    }
                    images.add(image);
                });
                result.setImages(images);
            }
        }

        return result;
    }
}
