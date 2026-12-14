package com.familyspace.game;

import com.familyspace.common.ApiResponse;
import com.familyspace.game.werewolf.WerewolfGameEngine;
import com.familyspace.security.SecurityUtils;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/games")
public class GameController {
    private final GameService gameService;
    private final WerewolfGameEngine werewolfEngine;
    private final GameWsController wsController;
    public GameController(GameService gameService, WerewolfGameEngine werewolfEngine, GameWsController wsController) {
        this.gameService = gameService;
        this.werewolfEngine = werewolfEngine;
        this.wsController = wsController;
    }

    @GetMapping("/rooms") public ApiResponse<List<GameRoom>> rooms() { return ApiResponse.ok(gameService.rooms()); }
    @GetMapping("/rooms/public") public ApiResponse<List<GameRoom>> publicRooms() { return ApiResponse.ok(gameService.publicRooms()); }
    @GetMapping("/rooms/my") public ApiResponse<List<GameRoom>> myRooms(Authentication authentication) { return ApiResponse.ok(gameService.myRooms(SecurityUtils.currentUserId(authentication))); }
    @PostMapping("/rooms") public ApiResponse<GameDtos.RoomDetail> createRoom(Authentication authentication, @Valid @RequestBody GameDtos.CreateRoomRequest req) { return ApiResponse.ok(gameService.createRoom(SecurityUtils.currentUserId(authentication), req)); }
    @GetMapping("/rooms/{id}") public ApiResponse<GameDtos.RoomDetail> detail(@PathVariable Long id) { return ApiResponse.ok(gameService.detail(id)); }
    @GetMapping("/rooms/code/{roomCode}") public ApiResponse<GameDtos.RoomDetail> detailByCode(@PathVariable String roomCode) { return ApiResponse.ok(gameService.detailByCode(roomCode)); }
    @PostMapping("/rooms/{id}/join") public ApiResponse<GameDtos.RoomDetail> join(Authentication authentication, @PathVariable Long id) { return ApiResponse.ok(gameService.join(SecurityUtils.currentUserId(authentication), id)); }
    @PostMapping("/rooms/code/{roomCode}/join") public ApiResponse<GameDtos.RoomDetail> joinByCode(Authentication authentication, @PathVariable String roomCode) { return ApiResponse.ok(gameService.joinByCode(SecurityUtils.currentUserId(authentication), roomCode)); }
    @PostMapping("/rooms/{id}/start") public ApiResponse<GameDtos.RoomDetail> start(Authentication authentication, @PathVariable Long id, @RequestBody(required = false) GameDtos.StartRoomRequest req) { return ApiResponse.ok(gameService.start(SecurityUtils.currentUserId(authentication), id, req)); }
    @PostMapping("/rooms/{id}/bots/add") public ApiResponse<GameDtos.RoomDetail> addBots(Authentication authentication, @PathVariable Long id, @Valid @RequestBody GameDtos.BotCountRequest req) { return ApiResponse.ok(gameService.addBots(SecurityUtils.currentUserId(authentication), id, req)); }
    @PostMapping("/rooms/{id}/bots/remove") public ApiResponse<GameDtos.RoomDetail> removeBots(Authentication authentication, @PathVariable Long id, @Valid @RequestBody GameDtos.BotCountRequest req) { return ApiResponse.ok(gameService.removeBots(SecurityUtils.currentUserId(authentication), id, req)); }
    @PutMapping("/rooms/{id}/bot-level") public ApiResponse<GameRoom> updateBotLevel(Authentication authentication, @PathVariable Long id, @Valid @RequestBody GameDtos.UpdateBotLevelRequest req) { return ApiResponse.ok(gameService.updateBotLevel(SecurityUtils.currentUserId(authentication), id, req.botLevel())); }
    @DeleteMapping("/rooms/{id}") public ApiResponse<Void> deleteRoom(Authentication authentication, @PathVariable Long id) { gameService.deleteRoom(SecurityUtils.currentUserId(authentication), id); return ApiResponse.ok(null); }
    @PostMapping("/rooms/{id}/action") public ApiResponse<GameActionLog> action(Authentication authentication, @PathVariable Long id, @Valid @RequestBody GameDtos.ActionRequest req) { return ApiResponse.ok(gameService.action(SecurityUtils.currentUserId(authentication), id, req)); }
    @GetMapping("/rooms/{id}/actions") public ApiResponse<List<GameActionLog>> actions(@PathVariable Long id) { return ApiResponse.ok(gameService.actions(id)); }
    @PostMapping("/rooms/{id}/quick-chat") public ApiResponse<GameActionLog> quickChat(Authentication authentication, @PathVariable Long id, @Valid @RequestBody GameDtos.QuickChatRequest req) { return ApiResponse.ok(gameService.action(SecurityUtils.currentUserId(authentication), id, new GameDtos.ActionRequest("QUICK_CHAT", req.message()))); }
    @PostMapping("/rooms/{id}/finish") public ApiResponse<GameDtos.RoomDetail> finishRoom(Authentication authentication, @PathVariable Long id) { return ApiResponse.ok(gameService.finishRoom(SecurityUtils.currentUserId(authentication), id)); }
    @GetMapping("/rooms/{id}/mahjong/state") public ApiResponse<GameDtos.MahjongState> mahjongState(Authentication authentication, @PathVariable Long id) { return ApiResponse.ok(gameService.mahjongState(SecurityUtils.currentUserId(authentication), id)); }
    @PostMapping("/rooms/{id}/mahjong/reset") public ApiResponse<GameDtos.MahjongState> mahjongReset(Authentication authentication, @PathVariable Long id) { return ApiResponse.ok(gameService.mahjongReset(SecurityUtils.currentUserId(authentication), id)); }
    @PostMapping("/rooms/{id}/mahjong/draw") public ApiResponse<GameDtos.MahjongState> mahjongDraw(Authentication authentication, @PathVariable Long id) { return ApiResponse.ok(gameService.mahjongDraw(SecurityUtils.currentUserId(authentication), id)); }
    @PostMapping("/rooms/{id}/mahjong/discard") public ApiResponse<GameDtos.MahjongState> mahjongDiscard(Authentication authentication, @PathVariable Long id, @Valid @RequestBody GameDtos.MahjongDiscardRequest req) { return ApiResponse.ok(gameService.mahjongDiscard(SecurityUtils.currentUserId(authentication), id, req)); }
    @PostMapping("/rooms/{id}/mahjong/end") public ApiResponse<GameDtos.MahjongState> mahjongEnd(Authentication authentication, @PathVariable Long id) { return ApiResponse.ok(gameService.mahjongEnd(SecurityUtils.currentUserId(authentication), id)); }
    @GetMapping("/rooms/{id}/gomoku/state") public ApiResponse<GameDtos.GomokuState> gomokuState(Authentication authentication, @PathVariable Long id) { return ApiResponse.ok(gameService.gomokuState(SecurityUtils.currentUserId(authentication), id)); }
    @PostMapping("/rooms/{id}/gomoku/move") public ApiResponse<GameDtos.GomokuState> gomokuMove(Authentication authentication, @PathVariable Long id, @Valid @RequestBody GameDtos.GomokuMoveRequest req) { return ApiResponse.ok(gameService.gomokuMove(SecurityUtils.currentUserId(authentication), id, req)); }
    @GetMapping("/rooms/{id}/gomoku/hint") public ApiResponse<GameDtos.GomokuHint> gomokuHint(Authentication authentication, @PathVariable Long id) { return ApiResponse.ok(gameService.gomokuHint(SecurityUtils.currentUserId(authentication), id)); }
    @PostMapping("/rooms/{id}/gomoku/reset") public ApiResponse<GameDtos.GomokuState> gomokuReset(Authentication authentication, @PathVariable Long id) { return ApiResponse.ok(gameService.gomokuReset(SecurityUtils.currentUserId(authentication), id)); }
    @PostMapping("/rooms/{id}/gomoku/end") public ApiResponse<GameDtos.GomokuState> gomokuEnd(Authentication authentication, @PathVariable Long id) { return ApiResponse.ok(gameService.gomokuEnd(SecurityUtils.currentUserId(authentication), id)); }
    @PostMapping("/rooms/{id}/undo-request") public ApiResponse<GameDtos.UndoState> undoRequest(Authentication authentication, @PathVariable Long id, @Valid @RequestBody GameDtos.UndoRequest req) { return ApiResponse.ok(gameService.undoRequest(SecurityUtils.currentUserId(authentication), id, req)); }
    @PostMapping("/rooms/{id}/undo-respond") public ApiResponse<GameDtos.UndoState> undoRespond(Authentication authentication, @PathVariable Long id, @Valid @RequestBody GameDtos.UndoRespond req) { return ApiResponse.ok(gameService.undoRespond(SecurityUtils.currentUserId(authentication), id, req)); }
    @GetMapping("/rooms/my-count") public ApiResponse<Long> myRoomCount(Authentication authentication) { return ApiResponse.ok(gameService.myRoomCount(SecurityUtils.currentUserId(authentication))); }

    // ═══════════════════════════════════════════════════════
    //  Werewolf-specific endpoints  (狼人杀专属接口)
    //  Each state-changing endpoint broadcasts via WebSocket
    // ═══════════════════════════════════════════════════════
    @PostMapping("/rooms/{id}/werewolf/init") public ApiResponse<Map<String, Object>> werewolfInit(Authentication authentication, @PathVariable Long id) {
        Map<String, Object> state = werewolfEngine.initGame(id, SecurityUtils.currentUserId(authentication));
        wsController.broadcastGameState(id, state);
        return ApiResponse.ok(state);
    }
    @GetMapping("/rooms/{id}/werewolf/state") public ApiResponse<Map<String, Object>> werewolfState(Authentication authentication, @PathVariable Long id) {
        return ApiResponse.ok(werewolfEngine.getGameState(id, SecurityUtils.currentUserId(authentication)));
    }
    @PostMapping("/rooms/{id}/werewolf/wolf-kill") public ApiResponse<Map<String, Object>> werewolfWolfKill(Authentication authentication, @PathVariable Long id, @RequestBody Map<String, Long> body) {
        Map<String, Object> state = werewolfEngine.submitWolfKill(id, SecurityUtils.currentUserId(authentication), body.get("targetId"));
        wsController.broadcastGameState(id, state);
        return ApiResponse.ok(state);
    }
    @PostMapping("/rooms/{id}/werewolf/guard-protect") public ApiResponse<Map<String, Object>> werewolfGuardProtect(Authentication authentication, @PathVariable Long id, @RequestBody Map<String, Long> body) {
        Map<String, Object> state = werewolfEngine.submitGuardProtect(id, SecurityUtils.currentUserId(authentication), body.get("targetId"));
        wsController.broadcastGameState(id, state);
        return ApiResponse.ok(state);
    }
    @PostMapping("/rooms/{id}/werewolf/seer-check") public ApiResponse<Map<String, Object>> werewolfSeerCheck(Authentication authentication, @PathVariable Long id, @RequestBody Map<String, Long> body) {
        Map<String, Object> state = werewolfEngine.submitSeerCheck(id, SecurityUtils.currentUserId(authentication), body.get("targetId"));
        wsController.broadcastGameState(id, state);
        // 仅向预言家本人推送查验结果的私有信息
        wsController.sendPrivateInfo(id, SecurityUtils.currentUserId(authentication),
            Map.of("checkResult", state.getOrDefault("seerCheckResult", "unknown")));
        return ApiResponse.ok(state);
    }
    @PostMapping("/rooms/{id}/werewolf/witch-action") public ApiResponse<Map<String, Object>> werewolfWitchAction(Authentication authentication, @PathVariable Long id, @RequestBody Map<String, Object> body) {
        boolean useSave = Boolean.TRUE.equals(body.get("useSave"));
        boolean usePoison = Boolean.TRUE.equals(body.get("usePoison"));
        Long poisonTargetId = body.get("poisonTargetId") != null ? ((Number) body.get("poisonTargetId")).longValue() : null;
        Map<String, Object> state = werewolfEngine.submitWitchAction(id, SecurityUtils.currentUserId(authentication), useSave, usePoison, poisonTargetId);
        wsController.broadcastGameState(id, state);
        return ApiResponse.ok(state);
    }
    @PostMapping("/rooms/{id}/werewolf/sheriff-vote") public ApiResponse<Map<String, Object>> werewolfSheriffVote(Authentication authentication, @PathVariable Long id, @RequestBody Map<String, Long> body) {
        Map<String, Object> state = werewolfEngine.submitSheriffVote(id, SecurityUtils.currentUserId(authentication), body.get("candidateId"));
        wsController.broadcastGameState(id, state);
        return ApiResponse.ok(state);
    }
    @PostMapping("/rooms/{id}/werewolf/vote") public ApiResponse<Map<String, Object>> werewolfVote(Authentication authentication, @PathVariable Long id, @RequestBody Map<String, Long> body) {
        Map<String, Object> state = werewolfEngine.submitVote(id, SecurityUtils.currentUserId(authentication), body.get("targetId"));
        wsController.broadcastGameState(id, state);
        return ApiResponse.ok(state);
    }
    @PostMapping("/rooms/{id}/werewolf/self-explode") public ApiResponse<Map<String, Object>> werewolfSelfExplode(Authentication authentication, @PathVariable Long id) {
        Map<String, Object> state = werewolfEngine.selfExplode(id, SecurityUtils.currentUserId(authentication));
        wsController.broadcastGameState(id, state);
        wsController.broadcastPhaseChange(id, WerewolfGameEngine.PHASE_NIGHT_WOLF, Map.of("trigger", "SELF_EXPLODE"));
        return ApiResponse.ok(state);
    }
    @PostMapping("/rooms/{id}/werewolf/hunter-shoot") public ApiResponse<Map<String, Object>> werewolfHunterShoot(Authentication authentication, @PathVariable Long id, @RequestBody Map<String, Long> body) {
        Map<String, Object> state = werewolfEngine.submitHunterShoot(id, SecurityUtils.currentUserId(authentication), body.get("targetId"));
        wsController.broadcastGameState(id, state);
        return ApiResponse.ok(state);
    }
    @PostMapping("/rooms/{id}/werewolf/hunter-skip") public ApiResponse<Map<String, Object>> werewolfHunterSkip(Authentication authentication, @PathVariable Long id) {
        Map<String, Object> state = werewolfEngine.skipHunterShoot(id, SecurityUtils.currentUserId(authentication));
        wsController.broadcastGameState(id, state);
        return ApiResponse.ok(state);
    }
    @PostMapping("/rooms/{id}/werewolf/speech") public ApiResponse<Map<String, Object>> werewolfSpeech(Authentication authentication, @PathVariable Long id, @RequestBody Map<String, String> body) {
        Map<String, Object> state = werewolfEngine.advanceSpeechRound(id, SecurityUtils.currentUserId(authentication));
        wsController.broadcastGameState(id, state);
        return ApiResponse.ok(state);
    }
    @PostMapping("/rooms/{id}/werewolf/last-words") public ApiResponse<Map<String, Object>> werewolfLastWords(Authentication authentication, @PathVariable Long id, @RequestBody Map<String, String> body) {
        Map<String, Object> state = werewolfEngine.advanceLastWords(id, SecurityUtils.currentUserId(authentication));
        wsController.broadcastGameState(id, state);
        return ApiResponse.ok(state);
    }
    @GetMapping("/rooms/{id}/werewolf/my-role") public ApiResponse<String> werewolfMyRole(Authentication authentication, @PathVariable Long id) {
        return ApiResponse.ok(werewolfEngine.getRoleForPlayer(SecurityUtils.currentUserId(authentication), id));
    }
    @GetMapping("/rooms/{id}/werewolf/wolf-teammates") public ApiResponse<List<Map<String, Object>>> werewolfWolfTeammates(Authentication authentication, @PathVariable Long id) {
        return ApiResponse.ok(werewolfEngine.getWolfTeammates(id));
    }
}
