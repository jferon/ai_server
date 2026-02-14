package org.ruoyi.chat.controller.chat;

import cn.dev33.satoken.annotation.SaIgnore;
import io.swagger.annotations.Api;
import org.ruoyi.chat.controller.gemini.service.AiChatService;
import org.ruoyi.chat.domain.dto.PromptRequestDTO;
import org.ruoyi.common.chat.utils.AjaxResult;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@Api(tags = "AI提示词优化")
@RestController
@RequestMapping("/ai/prompt")
public class PromptOptimizeController {
    @Autowired
    private AiChatService aiChatService;

    @PostMapping("/optimize")
    @SaIgnore
    public AjaxResult optimizePrompt(@RequestBody PromptRequestDTO request){
        String content = aiChatService.optimizePrompt(request.getPrompt(), request.getIndustry());
        return AjaxResult.success(content);
    }

}

