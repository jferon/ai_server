package org.ruoyi.chat.service.chat.impl;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.collection.CollectionUtil;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import okhttp3.ResponseBody;
import org.ruoyi.chat.enums.AiSceneType;
import org.ruoyi.chat.enums.promptTemplateEnum;
import org.ruoyi.chat.factory.ChatServiceFactory;
import org.ruoyi.chat.service.chat.IChatCostService;
import org.ruoyi.chat.service.chat.IChatService;
import org.ruoyi.chat.service.chat.IAiRightService;
import org.ruoyi.chat.service.chat.ISseService;
import org.ruoyi.chat.support.DelegatingEmitter;
import org.ruoyi.chat.support.ChatRetryHelper;
import org.ruoyi.chat.support.RetryNotifier;
import org.ruoyi.chat.util.ImageUrlChecker;
import org.ruoyi.chat.util.SSEUtil;
import org.ruoyi.common.chat.entity.Tts.TextToSpeech;
import org.ruoyi.common.chat.entity.chat.Message;
import org.ruoyi.common.chat.entity.files.UploadFileResponse;
import org.ruoyi.common.chat.entity.whisper.WhisperResponse;
import org.ruoyi.common.chat.openai.OpenAiStreamClient;
import org.ruoyi.common.chat.request.ChatRequest;
import org.ruoyi.common.core.utils.DateUtils;
import org.ruoyi.common.core.utils.StringUtils;
import org.ruoyi.common.core.utils.file.FileUtils;
import org.ruoyi.common.core.utils.file.MimeTypeUtils;
import org.ruoyi.common.satoken.utils.LoginHelper;
import org.ruoyi.domain.bo.ChatSessionBo;
import org.ruoyi.domain.bo.QueryVectorBo;
import org.ruoyi.domain.vo.ChatModelVo;
import org.ruoyi.domain.vo.KnowledgeInfoVo;
import org.ruoyi.domain.vo.PromptTemplateVo;
import org.ruoyi.service.IChatModelService;
import org.ruoyi.service.IChatSessionService;
import org.ruoyi.service.IKnowledgeInfoService;
import org.ruoyi.service.IPromptTemplateService;
import org.ruoyi.service.VectorStoreService;
import org.ruoyi.system.domain.bo.TenantUserAiRightsBo;
import org.ruoyi.system.domain.vo.TenantUserAiRightsVo;
import org.ruoyi.system.service.TenantUserRightsService;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * @author ageer
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class SseServiceImpl implements ISseService {

    private final OpenAiStreamClient openAiStreamClient;

    private final VectorStoreService vectorStoreService;

    private final IChatCostService chatCostService;

    private final IChatModelService chatModelService;

    private final ChatServiceFactory chatServiceFactory;

    private final IChatSessionService chatSessionService;

    private final IKnowledgeInfoService knowledgeInfoService;

    private ChatModelVo chatModelVo;

    // 提示词模板服务
    private final IPromptTemplateService promptTemplateService;

    private final TenantUserRightsService tenantUserRightsService;

    private final IAiRightService aiRightService;


    @Override
    public SseEmitter sseChat(ChatRequest chatRequest, HttpServletRequest request) {

        /**
         * 判断当前用户有没有问答权益
         */
//        boolean userRights
//                = tenantUserRightsService.isUserRights(LoginHelper.getUserId(), 1);
//        if (!userRights) {
//            throw new RuntimeException("您暂未获得权益，请充值后重试！");
//        }
        List<String> fileUrls = chatRequest.getFileUrls();
        String type = chatRequest.getType();
        final int imageDeductCount = fileUrls == null ? 0 : fileUrls.size();
        if (imageDeductCount > 0) {
            // 检查用户是否拥有足够的图片权益
            if (!hasSufficientImageRights(imageDeductCount)) {
                // 权益不足，直接返回错误信息或抛出异常
                SseEmitter emitter = new SseEmitter(0L);
                if(StringUtils.isNotBlank(type)){
                    if("8".equals(type)){
                        SSEUtil.sendErrorEvent(emitter, "简历分析权益已使用完，请充值后重试");
                    }else{
                        SSEUtil.sendErrorEvent(emitter, "图片权益已使用完，请充值后重试");
                    }
                }
                return emitter;
            }
        } else {
            // 文件不存在，聊天字数扣费
            Message message = chatRequest.getMessages().get(0);
            String content = (String) message.getContent();
            SseEmitter errorEmitter = deductChatRightsIfNeeded(content, chatRequest.getType());
            if (errorEmitter != null) {
                return errorEmitter;
            }
        }


        SseEmitter sseEmitter = new SseEmitter(0L);
        try {
            // 记录当前会话令牌，供异步线程使用
            try {
                chatRequest.setToken(StpUtil.getTokenValue());
            } catch (Exception ignore) {
                // 保底：无token场景下忽略
            }

            // ========== ✅ 修复点1: 调整代码顺序和逻辑 ==========
            List<Message> messages = chatRequest.getMessages();

            // 先设置用户消息(在messages被修改之前)
            setPrompt(chatRequest, messages);

            // 检查是否已有系统消息
            boolean hasSystemMessage = messages.stream()
                    .anyMatch(m -> Message.Role.SYSTEM.getName().equals(m.getRole()));

            // 设置系统消息
            setSysPrompt(chatRequest, messages);

            // ✅ 修复点2: 总是设置为USER角色,因为saveMessage保存的是用户消息
            chatRequest.setRole(Message.Role.USER.getName());
            // ========== 修复结束 ==========


            if (LoginHelper.isLogin()) {

                // 设置用户id
                chatRequest.setUserId(LoginHelper.getUserId());

                // 设置会话id
                if (chatRequest.getSessionId() == null) {
                    ChatSessionBo chatSessionBo = new ChatSessionBo();
                    chatSessionBo.setUserId(chatCostService.getUserId());
                    chatSessionBo.setSessionTitle(getFirst10Characters(chatRequest.getPrompt()));
                    chatSessionBo.setSessionContent(chatRequest.getPrompt());
                    chatSessionBo.setChatType(chatRequest.getType());
                    chatSessionBo.setUuid(chatRequest.getUuid());
                    chatSessionService.insertByBo(chatSessionBo);
                    chatRequest.setSessionId(chatSessionBo.getId());
                }

                // 保存用户消息
                chatCostService.saveMessage(chatRequest);
            }
            // 自动选择模型并获取对应的聊天服务
            IChatService chatService = autoSelectModelAndGetService(chatRequest);

            // 仅当"有图片附件"且"已登录"时才考虑扣减图片权益
            SseEmitter emitterForChat = sseEmitter;
            if (chatRequest.getUserId() != null && imageDeductCount > 0) {
                String aiSceneType = AiSceneType.getCodeByValue(chatRequest.getType());
                emitterForChat = new RightsDeductingSseEmitter(
                        sseEmitter,
                        chatRequest.getUserId(),
                        imageDeductCount,
                        aiRightService,
                        StringUtils.isEmpty(aiSceneType) ? getPromptTemplateName("AI" + chatRequest.getType()) : aiSceneType
                );
            }
            final SseEmitter emitterForChatFinal = emitterForChat;

            // 用户消息只保存不计费，AI回复由BillingChatServiceProxy自动处理计费
            // chatCostService.publishBillingEvent(chatRequest); // 用户输入不计费
            if (Boolean.TRUE.equals(chatRequest.getAutoSelectModel())) {
                ChatModelVo currentModel = this.chatModelVo;
                String currentCategory = currentModel.getCategory();
                ChatRetryHelper.executeWithRetry(
                        currentModel,
                        currentCategory,
                        chatModelService,
                        emitterForChatFinal,
                        (modelForTry, onFailure) -> {
                            // 替换请求中的模型名称
                            chatRequest.setModel(modelForTry.getModelName());
                            // 以 emitter 实例为唯一键注册失败回调
                            RetryNotifier.setFailureCallback(emitterForChatFinal, onFailure);
                            try {
                                autoSelectServiceByCategoryAndInvoke(chatRequest, emitterForChatFinal,
                                        modelForTry.getCategory());
                            } finally {
                                // 不在此处清理，待下游结束/失败时清理
                            }
                        }
                );
            } else {
                // 不重试不降级，直接调用
                chatService.chat(chatRequest, emitterForChatFinal);
            }
        } catch (Exception e) {
            log.error(e.getMessage(), e);
            SSEUtil.sendErrorEvent(sseEmitter, e.getMessage());
        }
        return sseEmitter;
    }

    /**
     * 检查用户是否拥有足够的图片权益
     *
     * @param requiredCount 所需扣除的图片数量
     * @return 是否拥有足够权益
     */
    private boolean hasSufficientImageRights(int requiredCount) {
        TenantUserAiRightsBo tenantUserAiRightsBo = new TenantUserAiRightsBo();
        tenantUserAiRightsBo.setUserId(LoginHelper.getUserId());
        TenantUserAiRightsVo tenantUserAiRightsVo = aiRightService.queryByUserId(tenantUserAiRightsBo);

        // 判断权益是否存在且足够
        return tenantUserAiRightsVo != null
                && tenantUserAiRightsVo.getImgRights() != null
                && tenantUserAiRightsVo.getImgRights() >= requiredCount;
    }

    /**
     * 检查并扣减对话权益
     *
     * @param content 消息内容
     * @return 如果扣减失败返回错误的SseEmitter，成功返回null
     */
    private SseEmitter deductChatRightsIfNeeded(String content, String type) {
        if (content == null || content.isEmpty()) {
            return null;
        }
        int chatDeductCount = content.length();

        // 检查用户是否登录且拥有足够的对话权益
        if (LoginHelper.isLogin() && chatDeductCount > 0) {
            Long userId = LoginHelper.getUserId();
            if (!aiRightService.hasSufficientChatRights(userId, chatDeductCount)) {
                // 权益不足，直接返回错误信息
                SseEmitter emitter = new SseEmitter(0L);
                SSEUtil.sendErrorEvent(emitter, "对话权益已使用完，请充值后重试");
                return emitter;
            }
            // 扣减对话权益并记录
            try {
                String remark = AiSceneType.getCodeByValue(type);
                String transferRemark = StringUtils.isEmpty(remark) ? getPromptTemplateName("AI" + type)  : remark;
                aiRightService.deductChatRights(userId, chatDeductCount,transferRemark , content);
                log.info("DEDUCT_CHAT_SUCCESS,deductChatCount:" + chatDeductCount + ";userId:" + userId + ";type:" + transferRemark + ";currentTime:" + DateUtils.getTime());
            } catch (Exception ex) {
                log.error("扣减对话权益失败: userId={}, count={}, err={}", userId, chatDeductCount, ex.getMessage(), ex);
                SseEmitter emitter = new SseEmitter(0L);
                SSEUtil.sendErrorEvent(emitter, "扣减对话权益失败：" + ex.getMessage());
                return emitter;
            }
        }
        return null;
    }

    /**
     * 包装一个 SseEmitter：只在成功 complete() 时扣减图片权益；
     * 任何 completeWithError() 都不扣（满足"接口失败不扣权益"）。
     */
    private static class RightsDeductingSseEmitter extends SseEmitter implements DelegatingEmitter {
        private final SseEmitter delegate;
        private final Long userId;
        private final int imageCount;
        private final IAiRightService aiRightService;
        private final String remark;
        private final AtomicBoolean deducted = new AtomicBoolean(false);

        RightsDeductingSseEmitter(SseEmitter delegate,
                                  Long userId,
                                  int imageCount,
                                  IAiRightService aiRightService,
                                  String remark) {
            super(delegate.getTimeout());
            this.delegate = delegate;
            this.userId = userId;
            this.imageCount = imageCount;
            this.aiRightService = aiRightService;
            this.remark = remark;
        }

        @Override
        public void send(Object object) throws IOException {
            delegate.send(object);
        }

        @Override
        public void complete() {
            try {
                // 仅成功完成时扣减，且保证只扣一次
                if (userId != null && imageCount > 0 && deducted.compareAndSet(false, true)) {
                    try {
                        aiRightService.deductImageRights(userId, imageCount, remark);
                        log.info("DEDUCT_IMAGE_SUCCESS,deductCount:" + imageCount + ";userId:" + userId + ";type:" + remark + ";currentTime:" + DateUtils.getTime());
                    } catch (Exception ex) {
                        // 不影响 SSE 正常关闭：扣减失败只记录日志
                        log.error("扣减图片权益失败: userId={}, imageCount={}, remark={}, err={}",
                                userId, imageCount, remark, ex.getMessage(), ex);
                    }
                }
            } finally {
                delegate.complete();
            }
        }

        @Override
        public void completeWithError(Throwable ex) {
            // 失败场景不扣权益
            delegate.completeWithError(ex);
        }

        @Override
        public void onCompletion(Runnable callback) {
            delegate.onCompletion(callback);
        }

        @Override
        public void onError(java.util.function.Consumer<Throwable> callback) {
            delegate.onError(callback);
        }

        @Override
        public void onTimeout(Runnable callback) {
            delegate.onTimeout(callback);
        }

        @Override
        public Object getDelegate() {
            return delegate;
        }
    }

    /**
     * 自动选择模型并获取对应的聊天服务
     */
    private IChatService autoSelectModelAndGetService(ChatRequest chatRequest) {
        try {
            if (Boolean.TRUE.equals(chatRequest.getHasAttachment())) {
                chatModelVo = selectModelByCategory("image");
            } else if (Boolean.TRUE.equals(chatRequest.getAutoSelectModel())) {
                chatModelVo = selectModelByCategory("chat");
            } else {
                chatModelVo = chatModelService.selectModelByName(chatRequest.getModel());
            }

            if (chatModelVo == null) {
                throw new IllegalStateException("未找到模型名称：" + chatRequest.getModel());
            }
            // 自动设置请求参数中的模型名称
            chatRequest.setModel(chatModelVo.getModelName());
            // 直接返回对应的聊天服务
            return chatServiceFactory.getChatService(chatModelVo.getCategory());
        } catch (Exception e) {
            log.error("模型选择和服务获取失败: {}", e.getMessage(), e);
            throw new IllegalStateException("模型选择和服务获取失败: " + e.getMessage());
        }
    }

    /**
     * 根据给定分类获取服务并发起调用（避免在降级时重复选择模型）
     */
    private void autoSelectServiceByCategoryAndInvoke(ChatRequest chatRequest, SseEmitter sseEmitter, String category) {
        IChatService service = chatServiceFactory.getChatService(category);
        service.chat(chatRequest, sseEmitter);
    }

    /**
     * 根据分类选择优先级最高的模型
     */
    private ChatModelVo selectModelByCategory(String category) {
        ChatModelVo model = chatModelService.selectModelByCategoryWithHighestPriority(category);
        if (model == null) {
            throw new IllegalStateException("未找到" + category + "分类的模型配置");
        }
        return model;
    }

    /**
     * 获取对话标题
     *
     * @param str 原字符
     * @return 截取后的字符
     */
    public static String getFirst10Characters(String str) {
        // 判断字符串长度
        if (str.length() > 10) {
            // 如果长度大于10，截取前10个字符
            return str.substring(0, 10);
        } else {
            // 如果长度不足10，返回整个字符串
            return str;
        }
    }

    /**
     * 设置系统提示词
     * @param chatRequest 聊天请求对象
     * @param messages 消息列表
     */
    private void setSysPrompt(ChatRequest chatRequest, List<Message> messages) {
        // 处理知识库相关逻辑
        String sysPrompt = processKnowledgeBase(chatRequest, messages);

        // 构建系统消息
        Message sysMessage = Message.builder()
                .content(sysPrompt)
                .role(Message.Role.SYSTEM)
                .build();
        messages.add(0, sysMessage);

        // 设置系统提示词
        chatRequest.setSysPrompt(sysPrompt);

        log.debug("setSysPrompt->设置系统提示词完成, 长度: {}", sysPrompt.length());
    }

    /**
     * ✅ 修复后的方法: 设置用户提示词 - 只从用户消息中获取
     * @param chatRequest 聊天请求对象
     * @param messages 消息列表
     */
    private void setPrompt(ChatRequest chatRequest, List<Message> messages) {
        String chatString = null;

        // 从消息列表中找到第一条用户消息(role=user)
        for (Message message : messages) {
            if (Message.Role.USER.getName().equals(message.getRole())) {
                Object content = message.getContent();
                if (content instanceof List<?> listContent) {
                    if (CollectionUtil.isNotEmpty(listContent)) {
                        chatString = listContent.get(0).toString();
                    }
                } else {
                    chatString = content.toString();
                }

                log.debug("setPrompt->找到用户消息: {}", chatString);
                break;  // 找到第一条用户消息后退出
            }
        }

        // 参数校验
        if (chatString == null) {
            log.warn("setPrompt->未找到用户消息, messages size: {}", messages.size());
        }

        // 设置用户提示词
        chatRequest.setPrompt(chatString);
    }

    /**
     * 处理知识库相关逻辑
     */
    private String processKnowledgeBase(ChatRequest chatRequest, List<Message> messages) {
        /*if (StringUtils.isEmpty(chatRequest.getKid()) && StringUtils.isNotEmpty(chatRequest.getType())) {
            String name = AgentType.fromCode(Integer.parseInt(chatRequest.getType())).getName();
            return getPromptTemplatePrompt(name);
        }*/
        if (StringUtils.isEmpty(chatRequest.getKid()) && StringUtils.isNotEmpty(chatRequest.getType())) {
            String name = "AI" + chatRequest.getType();
            return getPromptTemplatePrompt(name);
        }

        try {
            // 查询知识库信息
            KnowledgeInfoVo knowledgeInfoVo = knowledgeInfoService.queryById(Long.valueOf(chatRequest.getKid()));
            if (knowledgeInfoVo == null) {
                log.warn("知识库信息不存在，kid: {}", chatRequest.getKid());
                return getPromptTemplatePrompt(promptTemplateEnum.VECTOR.getDesc());
            }

            // 查询向量模型配置信息
            ChatModelVo chatModel = chatModelService.selectModelByName(knowledgeInfoVo.getEmbeddingModelName());
            if (chatModel == null) {
                log.warn("向量模型配置不存在，模型名称: {}", knowledgeInfoVo.getEmbeddingModelName());
                return getPromptTemplatePrompt(promptTemplateEnum.VECTOR.getDesc());
            }

            // 构建向量查询参数
            QueryVectorBo queryVectorBo = buildQueryVectorBo(chatRequest, knowledgeInfoVo, chatModel);

            // 获取向量查询结果
            List<String> nearestList = vectorStoreService.getQueryVector(queryVectorBo);

            // 添加知识库消息到上下文
            addKnowledgeMessages(messages, nearestList);

            // 返回知识库系统提示词
            return getKnowledgeSystemPrompt(knowledgeInfoVo);

        } catch (Exception e) {
            log.error("处理知识库信息失败: {}", e.getMessage(), e);
            return getPromptTemplatePrompt(promptTemplateEnum.VECTOR.getDesc());
        }
    }

    /**
     * 构建向量查询参数
     */
    private QueryVectorBo buildQueryVectorBo(ChatRequest chatRequest, KnowledgeInfoVo knowledgeInfoVo,
                                             ChatModelVo chatModel) {
        String content = chatRequest.getMessages().get(chatRequest.getMessages().size() - 1).getContent().toString();

        QueryVectorBo queryVectorBo = new QueryVectorBo();
        queryVectorBo.setQuery(content);
        queryVectorBo.setKid(chatRequest.getKid());
        queryVectorBo.setApiKey(chatModel.getApiKey());
        queryVectorBo.setBaseUrl(chatModel.getApiHost());
        queryVectorBo.setVectorModelName(knowledgeInfoVo.getVectorModelName());
        queryVectorBo.setEmbeddingModelName(knowledgeInfoVo.getEmbeddingModelName());
        queryVectorBo.setMaxResults(knowledgeInfoVo.getRetrieveLimit());

        return queryVectorBo;
    }

    /**
     * 添加知识库消息到上下文
     */
    private void addKnowledgeMessages(List<Message> messages, List<String> nearestList) {
        for (String prompt : nearestList) {
            Message userMessage = Message.builder()
                    .content(prompt)
                    .role(Message.Role.USER)
                    .build();
            messages.add(userMessage);
        }
    }

    /**
     * 获取知识库系统提示词
     */
    private String getKnowledgeSystemPrompt(KnowledgeInfoVo knowledgeInfoVo) {
        String sysPrompt = knowledgeInfoVo.getSystemPrompt();
        if (StringUtils.isEmpty(sysPrompt)) {
            sysPrompt = "###角色设定\n" +
                    "你是一个智能知识助手，专注于利用上下文中的信息来提供准确和相关的回答。\n" +
                    "###指令\n" +
                    "当用户的问题与上下文知识匹配时，利用上下文信息进行回答。如果问题与上下文不匹配，运用自身的推理能力生成合适的回答。\n" +
                    "###限制\n" +
                    "确保回答清晰简洁，避免提供不必要的细节。始终保持语气友好\n" +
                    "当前时间：" + DateUtils.getDate();
        }
        return sysPrompt;
    }


    /**
     * 获取提示词模板提示词
     */
    private String getPromptTemplatePrompt(String category) {
        PromptTemplateVo promptTemplateVo = promptTemplateService.queryByCategory(category);
        if (Objects.isNull(promptTemplateVo) || StringUtils.isEmpty(promptTemplateVo.getTemplateContent())) {
            return getDefaultSystemPrompt();
        }
        return promptTemplateVo.getTemplateContent();
    }

    private String getPromptTemplateName(String category) {
        PromptTemplateVo promptTemplateVo = promptTemplateService.queryByCategory(category);
        if (Objects.isNull(promptTemplateVo) || StringUtils.isEmpty(promptTemplateVo.getTemplateContent())) {
            // 新对话聊天，因为前端传递的时候新对话没有type值
            return "NEW_CHAT_TALK";
        }
        return promptTemplateVo.getTemplateName();
    }

    /**
     * 获取默认系统提示词
     */
    private String getDefaultSystemPrompt() {
        String sysPrompt = chatModelVo != null ? chatModelVo.getSystemPrompt() : null;
        if (StringUtils.isEmpty(sysPrompt)) {
            sysPrompt = "你是一个由淘金树AI开发的人工智能助手，名字叫淘金树人工智能助手。"
                    + "你擅长中英文对话，能够理解并处理各种问题，提供安全、有帮助、准确的回答。"
                    + "当前时间：" + DateUtils.getDate()
                    + "#注意：回复之前注意结合上下文和工具返回内容进行回复。";
        }
        return sysPrompt;
    }


    /**
     * 文字转语音
     */
    @Override
    public ResponseEntity<Resource> textToSpeed(TextToSpeech textToSpeech) {
        ResponseBody body = openAiStreamClient.textToSpeech(textToSpeech);
        if (body != null) {
            // 将ResponseBody转换为InputStreamResource
            InputStreamResource resource = new InputStreamResource(body.byteStream());
            // 创建并返回ResponseEntity
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType("audio/mpeg"))
                    .body(resource);
        } else {
            // 如果ResponseBody为空，返回404状态码
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * 语音转文字
     */
    @Override
    public WhisperResponse speechToTextTranscriptionsV2(MultipartFile file) {
        // 确保文件不为空
        if (file.isEmpty()) {
            throw new IllegalStateException("Cannot convert an empty MultipartFile");
        }
        if (!FileUtils.isValidFileExtention(file, MimeTypeUtils.AUDIO__EXTENSION)) {
            throw new IllegalStateException("File Extention not supported");
        }
        // 创建一个文件对象
        File fileA = new File(System.getProperty("java.io.tmpdir") + File.separator + file.getOriginalFilename());
        try {
            // 将 MultipartFile 的内容写入文件
            file.transferTo(fileA);
        } catch (IOException e) {
            throw new RuntimeException("Failed to convert MultipartFile to File", e);
        }
        return openAiStreamClient.speechToTextTranscriptions(fileA);
    }


    @Override
    public UploadFileResponse upload(MultipartFile file) {
        if (file.isEmpty()) {
            throw new IllegalStateException("Cannot upload an empty MultipartFile");
        }
        if (!FileUtils.isValidFileExtention(file, MimeTypeUtils.DEFAULT_ALLOWED_EXTENSION)) {
            throw new IllegalStateException("File Extention not supported");
        }
        return openAiStreamClient.uploadFile("fine-tune", convertMultiPartToFile(file));
    }

    private File convertMultiPartToFile(MultipartFile multipartFile) {
        File file = null;
        try {
            // 获取原始文件名
            String originalFileName = multipartFile.getOriginalFilename();
            // 默认扩展名
            String extension = ".tmp";
            // 尝试从原始文件名中获取扩展名
            if (originalFileName != null && originalFileName.contains(".")) {
                extension = originalFileName.substring(originalFileName.lastIndexOf("."));
            }

            // 使用原始文件的扩展名创建临时文件
            Path tempFile = Files.createTempFile(null, extension);
            file = tempFile.toFile();

            // 将MultipartFile的内容写入文件
            try (InputStream inputStream = multipartFile.getInputStream();
                 FileOutputStream outputStream = new FileOutputStream(file)) {
                int read;
                byte[] bytes = new byte[1024];
                while ((read = inputStream.read(bytes)) != -1) {
                    outputStream.write(bytes, 0, read);
                }
            } catch (IOException e) {
                // 处理文件写入异常
                e.printStackTrace();
            }
        } catch (IOException e) {
            // 处理临时文件创建异常
            e.printStackTrace();
        }
        return file;
    }

}