package com.familyspace.ai;

import org.springframework.stereotype.Component;
import java.util.List;
import java.util.Map;

@Component
public class DoudizhuAiPlugin implements GameAiPlugin {
    @Override
    public boolean supports(String gameCode) {
        return "DOUDIZHU".equalsIgnoreCase(gameCode) || "LANDLORD".equalsIgnoreCase(gameCode);
    }

    @Override
    public AiDtos.GameHintResponse hint(AiDtos.GameHintRequest request) {
        return new AiDtos.GameHintResponse(
                "DOUDIZHU",
                "小梦斗地主提示：先走顺子、连对等长牌减少手数；炸弹不要太早交，优先记 2、王和炸弹。农民局要配合队友压地主。",
                "LOCAL_RULE_AI",
                List.of(),
                List.of("是否抢地主", "推荐出牌", "记牌提醒", "是否加倍", "复盘本局"),
                Map.of("plugin", "doudizhu")
        );
    }
}
