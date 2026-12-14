package com.familyspace.ai;

import com.familyspace.common.ApiResponse;
import com.familyspace.security.SecurityUtils;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ai")
public class AiController {
    private final AiService aiService;

    public AiController(AiService aiService) {
        this.aiService = aiService;
    }

    @GetMapping("/usage")
    public ApiResponse<AiDtos.AiUsageView> usage(Authentication authentication) {
        return ApiResponse.ok(aiService.usage(SecurityUtils.currentUserId(authentication)));
    }

    @PostMapping("/chat")
    public ApiResponse<AiDtos.ChatResponse> chat(Authentication authentication, @Valid @RequestBody AiDtos.ChatRequest request) {
        return ApiResponse.ok(aiService.chat(SecurityUtils.currentUserId(authentication), request));
    }

    @PostMapping("/game/hint")
    public ApiResponse<AiDtos.GameHintResponse> gameHint(Authentication authentication, @RequestBody AiDtos.GameHintRequest request) {
        return ApiResponse.ok(aiService.gameHint(SecurityUtils.currentUserId(authentication), request));
    }

    @PostMapping("/game/replay")
    public ApiResponse<AiDtos.ChatResponse> replay(Authentication authentication, @RequestBody AiDtos.ReplayRequest request) {
        return ApiResponse.ok(aiService.replay(SecurityUtils.currentUserId(authentication), request));
    }

    @PostMapping("/group/summary")
    public ApiResponse<AiDtos.ChatResponse> groupSummary(Authentication authentication, @RequestBody AiDtos.GroupSummaryRequest request) {
        return ApiResponse.ok(aiService.groupSummary(SecurityUtils.currentUserId(authentication), request));
    }

    @PostMapping("/werewolf/judge")
    public ApiResponse<AiDtos.ChatResponse> werewolfJudge(Authentication authentication, @RequestBody AiDtos.WerewolfJudgeRequest request) {
        return ApiResponse.ok(aiService.werewolfJudge(SecurityUtils.currentUserId(authentication), request));
    }
}
