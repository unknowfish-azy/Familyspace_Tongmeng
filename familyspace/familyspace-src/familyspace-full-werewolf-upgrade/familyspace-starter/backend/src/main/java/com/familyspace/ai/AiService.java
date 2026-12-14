package com.familyspace.ai;

import com.familyspace.user.UserAccount;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
public class AiService {
    private final AiPolicyService policyService;
    private final AiExternalClient externalClient;
    private final GameAiPluginRegistry pluginRegistry;

    public AiService(AiPolicyService policyService, AiExternalClient externalClient, GameAiPluginRegistry pluginRegistry) {
        this.policyService = policyService;
        this.externalClient = externalClient;
        this.pluginRegistry = pluginRegistry;
    }

    public AiDtos.ChatResponse chat(Long userId, AiDtos.ChatRequest request) {
        UserAccount user = policyService.requireEnabledUser(userId);
        policyService.checkLimit(user);
        String scene = normalizeScene(request.scene(), request.page(), request.gameCode());
        String system = systemPrompt(scene, user.getRole());
        String userPrompt = buildUserPrompt(request.message(), request.page(), request.gameCode(), request.contextJson());
        String provider = externalClient.preferredProvider(request.provider());
        String reply = externalClient.chat(provider, system, userPrompt).orElseGet(() -> localReply(scene, request.message(), request.gameCode()));
        policyService.record(user, scene, provider, request.message());
        return new AiDtos.ChatResponse(
                "小梦",
                reply,
                provider == null || provider.isBlank() ? "LOCAL_RULE_AI" : provider,
                scene,
                request.mode() == null ? "CHAT" : request.mode(),
                policyService.remainingToday(user),
                quickActions(scene, request.gameCode()),
                List.of(),
                Map.of("page", request.page() == null ? "" : request.page(), "serverTime", LocalDateTime.now().toString())
        );
    }

    public AiDtos.GameHintResponse gameHint(Long userId, AiDtos.GameHintRequest request) {
        UserAccount user = policyService.requireEnabledUser(userId);
        policyService.checkLimit(user);
        AiDtos.GameHintResponse local = pluginRegistry.resolve(request.gameCode()).hint(request);
        String provider = externalClient.preferredProvider(request.provider());
        String system = systemPrompt("game", user.getRole());
        String prompt = "游戏：" + request.gameCode() + "\n阶段：" + safe(request.phase()) + "\n问题：" + safe(request.question()) + "\n公开局面：" + safe(request.publicStateJson());
        String reply = externalClient.chat(provider, system, prompt).orElse(local.reply());
        policyService.record(user, "game:" + safe(request.gameCode()), provider, prompt);
        return new AiDtos.GameHintResponse(local.gameCode(), reply, provider == null ? local.provider() : provider, local.overlays(), local.quickActions(), local.meta());
    }

    public AiDtos.ChatResponse replay(Long userId, AiDtos.ReplayRequest request) {
        UserAccount user = policyService.requireEnabledUser(userId);
        policyService.checkLimit(user);
        String prompt = "请复盘上一局，只总结关键转折、失误和下一局建议。游戏=" + safe(request.gameCode()) + " 回放=" + safe(request.replayJson()) + " 问题=" + safe(request.question());
        String provider = externalClient.preferredProvider(request.provider());
        String reply = externalClient.chat(provider, systemPrompt("replay", user.getRole()), prompt)
                .orElse("小梦复盘：系统只保留上一局回放。建议先看胜负手、第一处失误、最后三步是否有更优选择。下一局结束后当前回放会被自动顶替。 ");
        policyService.record(user, "replay", provider, prompt);
        return response(user, reply, provider, "replay", List.of("查看胜负手", "总结失误", "下一局建议"));
    }

    public AiDtos.ChatResponse groupSummary(Long userId, AiDtos.GroupSummaryRequest request) {
        UserAccount user = policyService.requireEnabledUser(userId);
        policyService.checkLimit(user);
        String prompt = "请用温和家庭语气总结群聊内容，提取待办、提醒和情绪风险。消息=" + safe(request.messagesJson()) + " 问题=" + safe(request.question());
        String provider = externalClient.preferredProvider(request.provider());
        String reply = externalClient.chat(provider, systemPrompt("group", user.getRole()), prompt)
                .orElse("小梦群聊总结：我可以帮你总结聊天、提取待办、写通知、讲故事，也可以在群聊里用 @小梦 让我参与。 ");
        policyService.record(user, "group", provider, prompt);
        return response(user, reply, provider, "group", List.of("总结群聊", "提取待办", "写家庭通知", "讲睡前故事"));
    }

    public AiDtos.ChatResponse werewolfJudge(Long userId, AiDtos.WerewolfJudgeRequest request) {
        UserAccount user = policyService.requireEnabledUser(userId);
        policyService.checkLimit(user);
        String phase = safe(request.phase());
        String local = switch (phase.toUpperCase()) {
            case "WOLF_NIGHT", "NIGHT_WOLF" -> "小梦法官：天黑请闭眼，狼人请睁眼。狼人请选择今晚袭击目标。狼人队友右侧战术窗已开启。";
            case "PROPHET_NIGHT", "NIGHT_PROPHET" -> "小梦法官：狼人请闭眼，预言家请睁眼。预言家请选择一名玩家查验身份。";
            case "WITCH_NIGHT", "NIGHT_WITCH" -> "小梦法官：预言家请闭眼，女巫请睁眼。今晚有人倒下，是否使用解药或毒药？";
            case "DAY_SPEECH" -> "小梦法官：天亮了，请玩家依次发言。注意发言时间和投票逻辑。";
            default -> "小梦法官：我可以播报狼人杀流程，也可以静音，只在你点击小喇叭时发声。";
        };
        String provider = externalClient.preferredProvider(request.provider());
        String reply = externalClient.chat(provider, systemPrompt("werewolf", user.getRole()), local + "\n公开信息=" + safe(request.publicStateJson())).orElse(local);
        policyService.record(user, "werewolf", provider, request.phase());
        return response(user, reply, provider, "werewolf", List.of("播报流程", "静音", "狼人战术", "发言分析", "投票复盘"));
    }

    public AiDtos.AiUsageView usage(Long userId) {
        UserAccount user = policyService.requireEnabledUser(userId);
        return new AiDtos.AiUsageView(user.getId(), user.getRole(), policyService.usedToday(userId), policyService.dailyLimit(user), LocalDateTime.now());
    }

    private AiDtos.ChatResponse response(UserAccount user, String reply, String provider, String scene, List<String> actions) {
        return new AiDtos.ChatResponse("小梦", reply, provider == null ? "LOCAL_RULE_AI" : provider, scene, "CHAT", policyService.remainingToday(user), actions, List.of(), Map.of("serverTime", LocalDateTime.now().toString()));
    }

    private String systemPrompt(String scene, String role) {
        return "你是 FamilySpace 的全站智能助手小梦。你要用温暖、清晰、简短的中文回答。你能帮助用户理解网站、游戏、群聊、复盘和管理员规则。不得泄露他人隐私、邮箱、密码、IP。真人竞技局只基于公开信息给建议。当前场景=" + scene + "，用户角色=" + role;
    }

    private String buildUserPrompt(String message, String page, String gameCode, String contextJson) {
        return "页面=" + safe(page) + "\n游戏=" + safe(gameCode) + "\n上下文=" + safe(contextJson) + "\n用户问题=" + safe(message);
    }

    private String localReply(String scene, String message, String gameCode) {
        String msg = message == null ? "" : message;
        if (scene.contains("game")) return pluginRegistry.resolve(gameCode).hint(new AiDtos.GameHintRequest(gameCode, null, null, null, null, null, null, null, msg, null)).reply();
        if (scene.contains("admin")) return "小梦：管理员可以处理封禁、禁言、申诉、分派管理员和用户管理。终极管理员权限最高，分派管理员不能撤回其他管理员。";
        if (scene.contains("group")) return "小梦：我可以总结群聊、提取待办、写通知、讲故事，也可以用 @小梦 在群里叫我。";
        return "小梦：我在。你可以问我怎么注册、登录、创建房间、联机、补 Bot、导出复盘、管理账号，或者让我分析当前游戏局势。";
    }

    private List<String> quickActions(String scene, String gameCode) {
        if (scene.contains("game")) return pluginRegistry.resolve(gameCode).hint(new AiDtos.GameHintRequest(gameCode, null, null, null, null, null, null, null, "", null)).quickActions();
        if (scene.contains("admin")) return List.of("封禁说明", "查看申诉", "分派管理员", "重置密码");
        if (scene.contains("group")) return List.of("总结群聊", "写通知", "讲故事", "提醒待办");
        return List.of("怎么玩", "怎么联机", "账号帮助", "找回密码", "联系客服");
    }

    private String normalizeScene(String scene, String page, String gameCode) {
        if (scene != null && !scene.isBlank()) return scene.toLowerCase();
        if (gameCode != null && !gameCode.isBlank()) return "game:" + gameCode.toLowerCase();
        if (page != null && page.contains("admin")) return "admin";
        if (page != null && page.contains("chat")) return "group";
        if (page != null && page.contains("games")) return "game";
        return "home";
    }

    private String safe(String value) { return value == null ? "" : value; }
}
