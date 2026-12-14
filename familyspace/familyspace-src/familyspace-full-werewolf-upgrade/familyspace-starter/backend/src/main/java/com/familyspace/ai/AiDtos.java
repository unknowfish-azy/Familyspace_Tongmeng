package com.familyspace.ai;

import jakarta.validation.constraints.NotBlank;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public class AiDtos {
    public record ChatRequest(
            @NotBlank String message,
            String page,
            String scene,
            Long roomId,
            String gameCode,
            String mode,
            String provider,
            String contextJson
    ) {}

    public record ChatResponse(
            String assistantName,
            String reply,
            String provider,
            String scene,
            String mode,
            Integer remainingToday,
            List<String> quickActions,
            List<OverlayHint> overlays,
            Map<String, Object> meta
    ) {}

    public record GameHintRequest(
            String gameCode,
            Long roomId,
            String phase,
            String botLevel,
            String userSide,
            String lastMoveJson,
            String boardJson,
            String publicStateJson,
            String question,
            String provider
    ) {}

    public record GameHintResponse(
            String gameCode,
            String reply,
            String provider,
            List<OverlayHint> overlays,
            List<String> quickActions,
            Map<String, Object> meta
    ) {}

    public record ReplayRequest(
            String gameCode,
            Long roomId,
            String replayJson,
            String question,
            String provider
    ) {}

    public record GroupSummaryRequest(
            Long groupId,
            String messagesJson,
            String question,
            String provider
    ) {}

    public record WerewolfJudgeRequest(
            Long roomId,
            String phase,
            String publicStateJson,
            String question,
            String provider
    ) {}

    public record OverlayHint(
            String type,
            Integer row,
            Integer col,
            String color,
            String text,
            String target
    ) {}

    public record AiUsageView(Long userId, String role, Long usedToday, Long dailyLimit, LocalDateTime serverTime) {}
}
