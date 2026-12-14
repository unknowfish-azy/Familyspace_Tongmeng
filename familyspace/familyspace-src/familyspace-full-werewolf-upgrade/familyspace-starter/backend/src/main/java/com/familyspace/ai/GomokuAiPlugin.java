package com.familyspace.ai;

import org.springframework.stereotype.Component;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
public class GomokuAiPlugin implements GameAiPlugin {
    @Override
    public boolean supports(String gameCode) {
        return "GOMOKU".equalsIgnoreCase(gameCode) || "WUZIQI".equalsIgnoreCase(gameCode) || "GOBANG".equalsIgnoreCase(gameCode);
    }

    @Override
    public AiDtos.GameHintResponse hint(AiDtos.GameHintRequest request) {
        List<AiDtos.OverlayHint> overlays = new ArrayList<>();
        // 前端若传入 lastMoveJson，可以继续精确解析；当前版本先提供最后落子红圈协议，由前端已有 last move 样式承接。
        overlays.add(new AiDtos.OverlayHint("LAST_MOVE_RING", null, null, "red", "标红对方最后落子，优先观察其周围 8 个方向。", "lastMove"));
        overlays.add(new AiDtos.OverlayHint("RECOMMEND_AREA", null, null, "blue", "优先搜索活三、冲四、连四和中心优势点。", "candidate"));
        String level = request.botLevel() == null ? "SIMPLE" : request.botLevel().toUpperCase();
        String reply = switch (level) {
            case "MASTER" -> "小梦大师级提示：先判断双方是否已有冲四或活三，优先堵对手必胜点；如果没有必堵点，选择能同时形成两个威胁的交叉点。";
            case "HARD" -> "小梦困难提示：优先堵四，再造活三；注意对手最后一子附近的斜线和横线。";
            case "MEDIUM" -> "小梦中等提示：先看对方最后一手周围是否形成三连，再选择靠近中心的延伸点。";
            default -> "小梦提示：红圈是对方最后落子。下一步建议优先堵住对方连续棋子旁边的空位。";
        };
        return new AiDtos.GameHintResponse(
                "GOMOKU",
                reply,
                "LOCAL_RULE_AI",
                overlays,
                List.of("标红最后落子", "推荐落子", "检查活三", "检查冲四", "复盘失误"),
                Map.of("plugin", "gomoku", "botLevel", level)
        );
    }
}
