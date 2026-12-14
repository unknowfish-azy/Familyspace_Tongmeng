package com.familyspace.ai;

import org.springframework.stereotype.Component;
import java.util.List;
import java.util.Map;

@Component
public class ChineseChessAiPlugin implements GameAiPlugin {
    @Override
    public boolean supports(String gameCode) {
        return "CHINESE_CHESS".equalsIgnoreCase(gameCode) || "XIANGQI".equalsIgnoreCase(gameCode);
    }

    @Override
    public AiDtos.GameHintResponse hint(AiDtos.GameHintRequest request) {
        return new AiDtos.GameHintResponse(
                "CHINESE_CHESS",
                "小梦象棋提示：先看是否被将军；再看对方上一步棋子的攻击范围。红圈标记对方最后走子，优先处理将军、兑车、压马、抽将等战术点。",
                "LOCAL_RULE_AI",
                List.of(new AiDtos.OverlayHint("LAST_MOVE_RING", null, null, "red", "标红对方最后走子", "lastMove")),
                List.of("检查将军", "推荐走法", "防守提示", "复盘棋局"),
                Map.of("plugin", "chinese-chess")
        );
    }
}
