package com.familyspace.ai;

import java.util.List;
import java.util.Map;

public class GenericGameAiPlugin implements GameAiPlugin {
    @Override
    public boolean supports(String gameCode) { return false; }

    @Override
    public AiDtos.GameHintResponse hint(AiDtos.GameHintRequest request) {
        String gameCode = request.gameCode() == null ? "UNKNOWN" : request.gameCode().toUpperCase();
        return new AiDtos.GameHintResponse(
                gameCode,
                "小梦：我已进入当前游戏场景。现在先检查规则、回合、人数和公开信息；如果你把当前局面发给我，我可以给出下一步建议。",
                "LOCAL_RULE_AI",
                List.of(),
                List.of("解释规则", "分析局势", "提醒下一步", "复盘上一局"),
                Map.of("plugin", "generic")
        );
    }
}
