package com.familyspace.ai;

import org.springframework.stereotype.Component;
import java.util.List;
import java.util.Map;

@Component
public class WerewolfAiPlugin implements GameAiPlugin {
    @Override
    public boolean supports(String gameCode) {
        return "WEREWOLF".equalsIgnoreCase(gameCode) || "LANGRENSHA".equalsIgnoreCase(gameCode);
    }

    @Override
    public AiDtos.GameHintResponse hint(AiDtos.GameHintRequest request) {
        String phase = request.phase() == null ? "UNKNOWN" : request.phase().toUpperCase();
        String reply = phase.contains("NIGHT")
                ? "小梦狼人杀夜晚提示：狼人阶段可打开右侧队友战术窗，只对狼人可见；优先判断强神、预言家和白天发言强势玩家。"
                : "小梦狼人杀白天提示：整理发言矛盾点、投票异常和身份收益。不要只看情绪，要看逻辑链和站边变化。";
        return new AiDtos.GameHintResponse(
                "WEREWOLF",
                reply,
                "LOCAL_RULE_AI",
                List.of(new AiDtos.OverlayHint("WEREWOLF_PHASE_TIP", null, null, "purple", "当前流程 AI 法官可播报，可静音", "werewolf-stage")),
                List.of("AI法官台词", "狼人战术", "发言分析", "投票复盘", "静音/播报"),
                Map.of("plugin", "werewolf", "phase", phase)
        );
    }
}
