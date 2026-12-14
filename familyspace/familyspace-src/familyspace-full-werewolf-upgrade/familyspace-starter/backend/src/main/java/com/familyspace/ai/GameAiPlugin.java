package com.familyspace.ai;

public interface GameAiPlugin {
    boolean supports(String gameCode);
    AiDtos.GameHintResponse hint(AiDtos.GameHintRequest request);
}
