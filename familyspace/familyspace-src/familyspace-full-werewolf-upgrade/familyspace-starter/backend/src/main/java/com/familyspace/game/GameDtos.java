package com.familyspace.game;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;
import java.util.List;

public class GameDtos {
    public record CreateRoomRequest(@NotBlank String gameCode, String roomName, @NotNull @Min(2) @Max(15) Integer maxPlayers, String botLevel, Boolean isPrivate) {}
    public record StartRoomRequest(@Min(0) @Max(14) Integer botCount) {}
    public record BotCountRequest(@NotNull @Min(1) @Max(14) Integer botCount) {}
    public record UpdateBotLevelRequest(@NotBlank String botLevel) {}
    public record ActionRequest(@NotBlank String actionType, @NotBlank String payloadJson) {}
    public record RoomDetail(GameRoom room, java.util.List<GamePlayer> players) {}
    public record GomokuMoveRequest(@NotNull @Min(0) @Max(14) Integer row, @NotNull @Min(0) @Max(14) Integer col) {}
    public record GomokuCell(Integer row, Integer col, String color, String nickname, Boolean bot) {}
    public record ReplayAction(Long id, String actionType, String actionPayload, LocalDateTime createdAt) {}
    public record LastReplay(Long roomId, String gameCode, String replayJson, String summary, LocalDateTime updatedAt) {}
    public record QuickChatRequest(@NotBlank String message, String scene) {}
    public record GomokuState(GameRoom room, List<GamePlayer> players, List<List<String>> board, List<GomokuCell> moves, String currentTurn, String winner, List<GomokuCell> winningCells, String message, List<ReplayAction> replay, LastReplay lastReplay) {}
    public record GomokuHint(Integer row, Integer col, String color, String message, String source, Integer lastRow, Integer lastCol, String lastColor) {}
    public record MahjongDiscardRequest(@NotBlank String tile) {}
    public record MahjongState(GameRoom room, List<GamePlayer> players, String phase, Integer currentPlayerSeat, String message, List<ReplayAction> replay, LastReplay lastReplay) {}
    public record UndoRequest(@NotNull Long targetUserId, Integer steps) {}
    public record UndoRespond(@NotNull Long requestId, @NotNull Boolean accept) {}
    public record UndoState(Long requestId, Long fromUserId, String fromNickname, Integer steps, String status, String gameCode) {}
}
