package com.familyspace.ai;

import org.springframework.stereotype.Component;
import java.util.List;

@Component
public class GameAiPluginRegistry {
    private final List<GameAiPlugin> plugins;

    public GameAiPluginRegistry(List<GameAiPlugin> plugins) {
        this.plugins = plugins;
    }

    public GameAiPlugin resolve(String gameCode) {
        String code = gameCode == null ? "" : gameCode.trim().toUpperCase();
        return plugins.stream()
                .filter(p -> p.supports(code))
                .findFirst()
                .orElseGet(GenericGameAiPlugin::new);
    }
}
