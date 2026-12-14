package com.familyspace.ai;

import org.springframework.stereotype.Component;
import java.util.List;
import java.util.Map;

@Component
public class MahjongAiPlugin implements GameAiPlugin {
    @Override
    public boolean supports(String gameCode) {
        return "MAHJONG".equalsIgnoreCase(gameCode) || "MAJIANG".equalsIgnoreCase(gameCode);
    }

    @Override
    public AiDtos.GameHintResponse hint(AiDtos.GameHintRequest request) {
        return new AiDtos.GameHintResponse(
                "MAHJONG",
                "小梦麻将提示：先保留顺子、对子和搭子；孤张优先出。真人局只根据公开信息分析，不读取其他玩家暗牌。危险牌、碰杠吃建议会结合当前阶段给出。",
                "LOCAL_RULE_AI",
                List.of(new AiDtos.OverlayHint("TEXT_BADGE", null, null, "orange", "留顺拆孤，注意危险牌", "mahjong-panel")),
                List.of("推荐出牌", "是否碰", "是否杠", "听牌方向", "快捷交流"),
                Map.of("plugin", "mahjong")
        );
    }
}
