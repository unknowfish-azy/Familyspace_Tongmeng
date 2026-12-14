package com.familyspace.game;

import com.familyspace.common.BizException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Random;

@Service
public class GameService {
    private static final int GOMOKU_SIZE = 15;
    private static final String GAME_GOMOKU = "GOMOKU";
    private static final String GAME_CHINESE_CHESS = "CHINESE_CHESS";
    private static final String GAME_DOUDIZHU = "DOUDIZHU";
    private static final String GAME_MAHJONG = "MAHJONG";
    private static final String GAME_WEREWOLF = "WEREWOLF";
    private static final List<String> SUPPORTED_GAME_CODES = List.of(GAME_GOMOKU, GAME_CHINESE_CHESS, GAME_DOUDIZHU, GAME_MAHJONG, GAME_WEREWOLF);
    private static final String STATUS_WAITING = "WAITING";
    private static final String STATUS_PLAYING = "PLAYING";
    private static final String STATUS_FINISHED = "FINISHED";
    private static final String BLACK = "BLACK";
    private static final String WHITE = "WHITE";
    private static final String DRAW = "DRAW";
    private static final String ACTION_GOMOKU_MOVE = "GOMOKU_MOVE";
    private static final String ACTION_GOMOKU_RESET = "GOMOKU_RESET";
    private static final String ACTION_GOMOKU_END = "GOMOKU_END";
    private static final String ACTION_MAHJONG_RESET = "MAHJONG_RESET";
    private static final String ACTION_MAHJONG_DRAW = "MAHJONG_DRAW";
    private static final String ACTION_MAHJONG_DISCARD = "MAHJONG_DISCARD";
    private static final String ACTION_MAHJONG_END = "MAHJONG_END";
    private static final List<String> ACTIONS_MAHJONG = List.of(ACTION_MAHJONG_RESET, ACTION_MAHJONG_DRAW, ACTION_MAHJONG_DISCARD, ACTION_MAHJONG_END);
    private static final String ACTION_UNDO_REQUEST = "UNDO_REQUEST";
    private static final String ACTION_UNDO_ACCEPT = "UNDO_ACCEPT";
    private static final String ACTION_UNDO_REJECT = "UNDO_REJECT";
    private static final int MAX_ROOMS_PER_PLAYER = 5;
    private final Random random = new Random();

    private final GameRoomRepository roomRepository;
    private final GamePlayerRepository playerRepository;
    private final GameActionLogRepository actionLogRepository;
    private final GameReplayRepository gameReplayRepository;

    public GameService(
            GameRoomRepository roomRepository,
            GamePlayerRepository playerRepository,
            GameActionLogRepository actionLogRepository,
            GameReplayRepository gameReplayRepository
    ) {
        this.roomRepository = roomRepository;
        this.playerRepository = playerRepository;
        this.actionLogRepository = actionLogRepository;
        this.gameReplayRepository = gameReplayRepository;
    }

    private String normalizeGameCode(String rawCode) {
        String code = rawCode == null ? "" : rawCode.trim();
        String upper = code.toUpperCase();
        String normalized = switch (upper) {
            case "GOMOKU", "GOBANG", "WUZIQI", "FIVE_IN_A_ROW" -> GAME_GOMOKU;
            case "CHINESE_CHESS", "CHINESECHESS", "XIANGQI" -> GAME_CHINESE_CHESS;
            case "DOUDIZHU", "LANDLORD", "FIGHT_LANDLORD" -> GAME_DOUDIZHU;
            case "MAHJONG", "MAJIANG" -> GAME_MAHJONG;
            case "WEREWOLF", "WEREWOLF_KILL", "LANGRENSHA" -> GAME_WEREWOLF;
            default -> upper;
        };
        if (!SUPPORTED_GAME_CODES.contains(normalized)) {
            throw new BizException("不支持的游戏类型：" + rawCode);
        }
        return normalized;
    }

    private String gameName(String gameCode) {
        return switch (normalizeGameCode(gameCode)) {
            case GAME_GOMOKU -> "五子棋";
            case GAME_CHINESE_CHESS -> "中国象棋";
            case GAME_DOUDIZHU -> "斗地主";
            case GAME_MAHJONG -> "大众麻将";
            case GAME_WEREWOLF -> "狼人杀";
            default -> "游戏";
        };
    }

    private String defaultRoomName(String gameCode) {
        return switch (normalizeGameCode(gameCode)) {
            case GAME_GOMOKU -> "云朵五子棋房间";
            case GAME_CHINESE_CHESS -> "云朵象棋房间";
            case GAME_DOUDIZHU -> "云朵斗地主房间";
            case GAME_MAHJONG -> "云朵麻将房间";
            case GAME_WEREWOLF -> "云朵狼人杀房间";
            default -> "FamilySpace 游戏房间";
        };
    }

    private int defaultMaxPlayers(String gameCode) {
        return switch (normalizeGameCode(gameCode)) {
            case GAME_DOUDIZHU -> 3;
            case GAME_MAHJONG -> 4;
            case GAME_WEREWOLF -> 8;
            default -> 2;
        };
    }

    private boolean isSystemDefaultRoomName(String name) {
        if (name == null) return false;
        String trimmed = name.trim();
        return trimmed.equals("云朵五子棋房间")
                || trimmed.equals("云朵象棋房间")
                || trimmed.equals("云朵中国象棋房间")
                || trimmed.equals("云朵斗地主房间")
                || trimmed.equals("云朵麻将房间")
                || trimmed.equals("云朵大众麻将房间")
                || trimmed.equals("云朵狼人杀房间");
    }

    private String normalizeRoomName(String gameCode, String rawName) {
        String fixedGameCode = normalizeGameCode(gameCode);
        String fallback = defaultRoomName(fixedGameCode);
        String name = rawName == null ? "" : rawName.trim();
        if (name.isBlank()) return fallback;
        if (name.length() > 30) throw new BizException("房间名最多 30 个字符");

        // 兼容旧版本硬编码：如果用户没有真正自定义，只是沿用了其他游戏的系统默认名，按真实游戏类型自动修正。
        if (isSystemDefaultRoomName(name) && !name.equals(fallback)) {
            return fallback;
        }
        return name;
    }

    private String normalizeBotLevel(String botLevel) {
        String level = botLevel == null ? "SIMPLE" : botLevel.trim().toUpperCase();
        return switch (level) {
            case "SIMPLE", "MEDIUM", "HARD", "MASTER" -> level;
            default -> "SIMPLE";
        };
    }

    private void normalizeRoomForOutput(GameRoom room) {
        String gameCode = normalizeGameCode(room.getGameCode());
        room.setGameCode(gameCode);
        room.setRoomName(normalizeRoomName(gameCode, room.getRoomName()));
        if (room.getMaxPlayers() == null || room.getMaxPlayers() < 2) {
            room.setMaxPlayers(defaultMaxPlayers(gameCode));
        }
        List<GamePlayer> players = playerRepository.findByRoomIdOrderBySeatNoAsc(room.getId());
        int botCount = (int) players.stream().filter(p -> Boolean.TRUE.equals(p.getBot())).count();
        room.setBotCount(botCount);
        room.setHumanCount(players.size() - botCount);
        room.setCurrentPlayers(players.size());
    }

    @Transactional
    public GameDtos.RoomDetail createRoom(Long userId, GameDtos.CreateRoomRequest req) {
        // 检查房间数量限制
        long activeCount = roomRepository.countByCreatedByAndStatusIn(userId, List.of(STATUS_WAITING, STATUS_PLAYING));
        if (activeCount >= MAX_ROOMS_PER_PLAYER) {
            throw new BizException("每位玩家最多创建 " + MAX_ROOMS_PER_PLAYER + " 个游戏房间，请先结束或删除已有房间");
        }

        String gameCode = normalizeGameCode(req.gameCode());
        Integer maxPlayers = req.maxPlayers() == null ? defaultMaxPlayers(gameCode) : req.maxPlayers();
        if (maxPlayers < 2 || maxPlayers > 15) throw new BizException("人数必须在 2 到 15 之间");

        GameRoom room = new GameRoom();
        room.setRoomCode(generateRoomCode());
        room.setGameCode(gameCode);
        room.setRoomName(normalizeRoomName(gameCode, req.roomName()));
        room.setMaxPlayers(maxPlayers);
        room.setCurrentPlayers(0);
        room.setBotLevel(normalizeBotLevel(req.botLevel()));
        room.setStatus(STATUS_WAITING);
        room.setCreatedBy(userId);
        room.setIsPrivate(Boolean.TRUE.equals(req.isPrivate()));
        room = roomRepository.save(room);
        joinInternal(room, userId, false, "玩家" + userId);
        return detail(room.getId());
    }

    @Transactional
    public GameDtos.RoomDetail join(Long userId, Long roomId) {
        GameRoom room = roomRepository.findById(roomId).orElseThrow(() -> new BizException("房间不存在"));
        if (STATUS_FINISHED.equals(room.getStatus())) throw new BizException("房间已结束，不能加入");
        if (Boolean.TRUE.equals(room.getIsPrivate()) && !room.getCreatedBy().equals(userId)) {
            throw new BizException("这是私人游戏空间，无法加入");
        }
        if (playerRepository.existsByRoomIdAndUserId(roomId, userId)) return detail(roomId);
        if (playerRepository.countByRoomId(roomId) >= room.getMaxPlayers()) throw new BizException("房间已满");
        joinInternal(room, userId, false, "玩家" + userId);
        saveMarker(roomId, userId, "ROOM_JOIN", "玩家加入房间。支持手机端、电脑端共用同一个房间号进入同一局。");
        return detail(roomId);
    }

    @Transactional
    public GameDtos.RoomDetail start(Long userId, Long roomId) {
        return start(userId, roomId, null);
    }

    @Transactional
    public GameDtos.RoomDetail start(Long userId, Long roomId, GameDtos.StartRoomRequest req) {
        GameRoom room = roomRepository.findById(roomId).orElseThrow(() -> new BizException("房间不存在"));
        if (!room.getCreatedBy().equals(userId)) throw new BizException("只有房主可以开始游戏");
        if (!STATUS_WAITING.equals(room.getStatus())) throw new BizException("房间已经开始，不能重复开始；结束后请在对局页点击重新开始");

        int seat = (int) playerRepository.countByRoomId(roomId);
        int missing = room.getMaxPlayers() - seat;
        int botCount = req == null || req.botCount() == null ? missing : req.botCount();
        if (botCount < 0 || botCount > missing) throw new BizException("Bot 数量不能超过空余座位，当前最多可补 " + missing + " 个");
        for (int i = 0; i < botCount; i++) {
            seat++;
            joinInternal(room, null, true, "Bot-" + room.getBotLevel() + "-" + seat);
        }
        room.setCurrentPlayers((int) playerRepository.countByRoomId(roomId));
        if (room.getCurrentPlayers() >= 2) {
            room.setStatus(STATUS_PLAYING);
        } else {
            throw new BizException("至少需要 2 个座位。可以邀请真人输入房间号加入，也可以由房主补 Bot 后开始。 ");
        }
        roomRepository.save(room);
        return detail(roomId);
    }

    public List<GameRoom> rooms() {
        List<GameRoom> rooms = roomRepository.findTop50ByOrderByCreatedAtDesc();
        rooms.forEach(this::normalizeRoomForOutput);
        return rooms;
    }

    /** 仅返回公开房间（排除私人空间） */
    public List<GameRoom> publicRooms() {
        List<GameRoom> rooms = roomRepository.findTop50ByIsPrivateFalseOrderByCreatedAtDesc();
        rooms.forEach(this::normalizeRoomForOutput);
        return rooms;
    }

    /** 返回指定用户创建的房间 */
    public List<GameRoom> myRooms(Long userId) {
        List<GameRoom> rooms = roomRepository.findByCreatedByOrderByCreatedAtDesc(userId);
        rooms.forEach(this::normalizeRoomForOutput);
        return rooms;
    }

    /** 查询玩家当前活跃房间数 */
    public long myRoomCount(Long userId) {
        return roomRepository.countByCreatedByAndStatusIn(userId, List.of(STATUS_WAITING, STATUS_PLAYING));
    }

    @Transactional
    public void deleteRoom(Long userId, Long roomId) {
        GameRoom room = roomRepository.findById(roomId).orElseThrow(() -> new BizException("房间不存在"));
        if (!room.getCreatedBy().equals(userId)) {
            throw new BizException("只有房主可以删除房间");
        }
        actionLogRepository.deleteByRoomId(roomId);
        playerRepository.deleteByRoomId(roomId);
        roomRepository.delete(room);
    }

    public GameDtos.RoomDetail detail(Long roomId) {
        GameRoom room = roomRepository.findById(roomId).orElseThrow(() -> new BizException("房间不存在"));
        normalizeRoomForOutput(room);
        return new GameDtos.RoomDetail(room, playerRepository.findByRoomIdOrderBySeatNoAsc(roomId));
    }

    public GameDtos.RoomDetail detailByCode(String roomCode) {
        GameRoom room = roomRepository.findByRoomCode(roomCode.toUpperCase()).orElseThrow(() -> new BizException("房间号不存在"));
        return detail(room.getId());
    }

    @Transactional
    public GameDtos.RoomDetail joinByCode(Long userId, String roomCode) {
        GameRoom room = roomRepository.findByRoomCode(roomCode.toUpperCase()).orElseThrow(() -> new BizException("房间号不存在"));
        return join(userId, room.getId());
    }

    @Transactional
    public GameDtos.RoomDetail addBots(Long userId, Long roomId, GameDtos.BotCountRequest req) {
        GameRoom room = roomRepository.findById(roomId).orElseThrow(() -> new BizException("房间不存在"));
        if (!room.getCreatedBy().equals(userId)) throw new BizException("只有房主可以补 Bot");
        if (!STATUS_WAITING.equals(room.getStatus())) throw new BizException("房间已开始，不能再补 Bot");
        int count = req == null || req.botCount() == null ? 1 : req.botCount();
        if (count <= 0) throw new BizException("补 Bot 数量必须大于 0");
        int seat = (int) playerRepository.countByRoomId(roomId);
        int missing = room.getMaxPlayers() - seat;
        if (count > missing) throw new BizException("Bot 数量不能超过空余座位，当前最多可补 " + missing + " 个");
        for (int i = 0; i < count; i++) {
            seat++;
            joinInternal(room, null, true, "Bot-" + normalizeBotLevel(room.getBotLevel()) + "-" + seat);
        }
        room.setCurrentPlayers((int) playerRepository.countByRoomId(roomId));
        roomRepository.save(room);
        saveMarker(roomId, userId, "BOT_ADD", "房主补充 Bot × " + count + "，当前 Bot 难度：" + normalizeBotLevel(room.getBotLevel()));
        return detail(roomId);
    }

    @Transactional
    public GameDtos.RoomDetail removeBots(Long userId, Long roomId, GameDtos.BotCountRequest req) {
        GameRoom room = roomRepository.findById(roomId).orElseThrow(() -> new BizException("房间不存在"));
        if (!room.getCreatedBy().equals(userId)) throw new BizException("只有房主可以删除 Bot");
        if (!STATUS_WAITING.equals(room.getStatus())) throw new BizException("房间已开始，不能删除 Bot");
        int count = req == null || req.botCount() == null ? 1 : req.botCount();
        if (count <= 0) throw new BizException("删除 Bot 数量必须大于 0");
        List<GamePlayer> bots = playerRepository.findByRoomIdAndBotOrderBySeatNoDesc(roomId, true);
        if (bots.isEmpty()) throw new BizException("当前房间没有可删除的 Bot");
        int removed = Math.min(count, bots.size());
        for (int i = 0; i < removed; i++) {
            playerRepository.delete(bots.get(i));
        }
        room.setCurrentPlayers((int) playerRepository.countByRoomId(roomId));
        roomRepository.save(room);
        saveMarker(roomId, userId, "BOT_REMOVE", "房主删除 Bot × " + removed);
        return detail(roomId);
    }

    @Transactional
    public GameRoom updateBotLevel(Long userId, Long roomId, String botLevel) {
        GameRoom room = roomRepository.findById(roomId).orElseThrow(() -> new BizException("房间不存在"));
        if (!room.getCreatedBy().equals(userId)) throw new BizException("只有房主可以修改 Bot 难度");
        if (STATUS_FINISHED.equals(room.getStatus())) throw new BizException("房间已结束，不能修改 Bot 难度");
        String level = normalizeBotLevel(botLevel);
        room.setBotLevel(level);
        GameRoom saved = roomRepository.save(room);

        // 已补入房间的 Bot 也同步改名，避免大厅看到旧难度。
        List<GamePlayer> bots = playerRepository.findByRoomIdAndBotOrderBySeatNoDesc(roomId, true);
        for (GamePlayer bot : bots) {
            bot.setNickname("Bot-" + level + "-" + bot.getSeatNo());
            playerRepository.save(bot);
        }
        saveMarker(roomId, userId, "BOT_LEVEL_UPDATE", "房主把 Bot 难度改为：" + level);
        return saved;
    }

    @Transactional
    public GameActionLog action(Long userId, Long roomId, GameDtos.ActionRequest req) {
        roomRepository.findById(roomId).orElseThrow(() -> new BizException("房间不存在"));
        GameActionLog log = new GameActionLog();
        log.setRoomId(roomId);
        log.setUserId(userId);
        log.setActionType(req.actionType());
        log.setActionPayload(req.payloadJson());
        return actionLogRepository.save(log);
    }

    public List<GameActionLog> actions(Long roomId) {
        roomRepository.findById(roomId).orElseThrow(() -> new BizException("房间不存在"));
        return actionLogRepository.findByRoomIdOrderByIdAsc(roomId);
    }

    @Transactional
    public GameDtos.RoomDetail finishRoom(Long userId, Long roomId) {
        GameRoom room = roomRepository.findById(roomId).orElseThrow(() -> new BizException("房间不存在"));
        if (!room.getCreatedBy().equals(userId)) throw new BizException("只有房主可以结束对局");
        room.setStatus(STATUS_FINISHED);
        roomRepository.save(room);
        saveMarker(roomId, userId, "ROOM_FINISH", "房主结束通用对局");
        return detail(roomId);
    }

    public GameDtos.MahjongState mahjongState(Long userId, Long roomId) {
        GameRoom room = getMahjongRoom(roomId);
        ensurePlayer(roomId, userId);
        return toMahjongState(room, mahjongPhase(roomId), mahjongMessage(roomId));
    }

    @Transactional
    public GameDtos.MahjongState mahjongReset(Long userId, Long roomId) {
        GameRoom room = getMahjongRoom(roomId);
        if (!room.getCreatedBy().equals(userId)) throw new BizException("只有房主可以重新开局");
        ensurePlayer(roomId, userId);
        room.setStatus(STATUS_PLAYING);
        roomRepository.save(room);
        saveMarker(roomId, userId, ACTION_MAHJONG_RESET, "大众麻将重新开局，进入等待摸牌阶段");
        return toMahjongState(room, "WAITING_DRAW", "新局开始：必须先摸牌，再出牌");
    }

    @Transactional
    public GameDtos.MahjongState mahjongDraw(Long userId, Long roomId) {
        GameRoom room = getMahjongRoom(roomId);
        ensurePlayer(roomId, userId);
        if (!STATUS_PLAYING.equals(room.getStatus())) throw new BizException("对局未开始或已经结束");
        String phase = mahjongPhase(roomId);
        if (!"WAITING_DRAW".equals(phase)) throw new BizException("当前不能摸牌：请先完成出牌或等待回合流转");
        saveMarker(roomId, userId, ACTION_MAHJONG_DRAW, "玩家完成摸牌");
        return toMahjongState(room, "DRAWN_CAN_DISCARD", "已摸牌：现在可以选择一张牌打出");
    }

    @Transactional
    public GameDtos.MahjongState mahjongDiscard(Long userId, Long roomId, GameDtos.MahjongDiscardRequest req) {
        GameRoom room = getMahjongRoom(roomId);
        ensurePlayer(roomId, userId);
        if (!STATUS_PLAYING.equals(room.getStatus())) throw new BizException("对局未开始或已经结束");
        String phase = mahjongPhase(roomId);
        if (!"DRAWN_CAN_DISCARD".equals(phase)) throw new BizException("当前不能出牌：必须先摸牌，且单回合只能出一张牌");
        String tile = req.tile() == null ? "" : req.tile().trim();
        if (tile.isBlank()) throw new BizException("出牌不能为空");
        saveMarker(roomId, userId, ACTION_MAHJONG_DISCARD, "玩家打出：" + tile + "；Bot 完成一轮自动摸打，回到玩家摸牌阶段");
        return toMahjongState(room, "WAITING_DRAW", "本回合已出牌，Bot 摸打完成，轮到你继续摸牌");
    }

    @Transactional
    public GameDtos.MahjongState mahjongEnd(Long userId, Long roomId) {
        GameRoom room = getMahjongRoom(roomId);
        if (!room.getCreatedBy().equals(userId)) throw new BizException("只有房主可以结束麻将对局");
        ensurePlayer(roomId, userId);
        room.setStatus(STATUS_FINISHED);
        roomRepository.save(room);
        saveMarker(roomId, userId, ACTION_MAHJONG_END, "房主结束大众麻将对局");
        saveLastReplay(room, "大众麻将上一局回放已更新，下一局结束会顶替当前回放");
        return toMahjongState(room, "FINISHED", "对局已结束，仅保留上一局回放");
    }


    public GameDtos.GomokuState gomokuState(Long userId, Long roomId) {
        GameRoom room = getGomokuRoom(roomId);
        ensurePlayer(roomId, userId);
        GomokuRuntime runtime = buildGomokuRuntime(room);
        return toGomokuState(room, runtime, defaultGomokuMessage(room, runtime));
    }

    @Transactional
    public GameDtos.GomokuState gomokuMove(Long userId, Long roomId, GameDtos.GomokuMoveRequest req) {
        GameRoom room = getGomokuRoom(roomId);
        ensurePlayer(roomId, userId);

        if (!STATUS_PLAYING.equals(room.getStatus())) {
            throw new BizException("游戏未开始：人数不够时可以补 Bot，真人在线时也可以输入房间号联机对战");
        }

        GomokuRuntime runtime = buildGomokuRuntime(room);
        if (runtime.winner != null) {
            throw new BizException("对局已结束，可以点击重新开始");
        }

        GamePlayer actor = actorForTurn(roomId, runtime.currentTurn());
        if (actor == null) {
            throw new BizException("当前座位不足，请邀请第二位真人加入，或由房主补 Bot 后再开始");
        }
        if (Boolean.TRUE.equals(actor.getBot())) {
            throw new BizException("当前轮到 Bot，请刷新等待 Bot 落子");
        }
        if (!userId.equals(actor.getUserId())) {
            throw new BizException("现在轮到 " + actor.getNickname() + " 落子");
        }

        int row = req.row();
        int col = req.col();
        if (!inside(row, col)) throw new BizException("落子位置超出棋盘");
        if (runtime.board[row][col] != null) throw new BizException("这里已经有棋子了");

        saveGomokuMove(roomId, userId, false, actor.getNickname(), row, col, runtime.currentTurn());
        runtime = buildGomokuRuntime(room);

        if (runtime.winner != null) {
            finishRoomIfNeeded(room, runtime);
            return toGomokuState(room, runtime, actor.getNickname() + " 获胜，复盘已保存");
        }

        GamePlayer nextActor = actorForTurn(roomId, runtime.currentTurn());
        if (nextActor != null && Boolean.TRUE.equals(nextActor.getBot())) {
            int[] botMove = chooseBotMove(runtime.board, room.getBotLevel(), runtime.currentTurn());
            if (botMove != null) {
                saveGomokuMove(roomId, nextActor.getUserId(), true, nextActor.getNickname(), botMove[0], botMove[1], runtime.currentTurn());
            }
            runtime = buildGomokuRuntime(room);
            finishRoomIfNeeded(room, runtime);

            if (runtime.winner != null) {
                return toGomokuState(room, runtime, winnerText(roomId, runtime.winner));
            }
            return toGomokuState(room, runtime, "Bot 已落子，轮到你继续");
        }

        return toGomokuState(room, runtime, nextActor == null ? "等待第二位玩家加入" : "轮到 " + nextActor.getNickname() + " 落子");
    }

    public GameDtos.GomokuHint gomokuHint(Long userId, Long roomId) {
        GameRoom room = getGomokuRoom(roomId);
        ensurePlayer(roomId, userId);
        GomokuRuntime runtime = buildGomokuRuntime(room);
        if (!STATUS_PLAYING.equals(room.getStatus())) {
            GameDtos.GomokuCell last = lastMove(runtime);
            return new GameDtos.GomokuHint(null, null, runtime.currentTurn(), "游戏未开始，先开始游戏后再请求提示", "LOCAL_RULE_AI", last == null ? null : last.row(), last == null ? null : last.col(), last == null ? null : last.color());
        }
        if (runtime.winner != null) {
            GameDtos.GomokuCell last = lastMove(runtime);
            return new GameDtos.GomokuHint(null, null, runtime.currentTurn(), "对局已结束，请先重新开始", "LOCAL_RULE_AI", last == null ? null : last.row(), last == null ? null : last.col(), last == null ? null : last.color());
        }
        GamePlayer actor = actorForTurn(roomId, runtime.currentTurn());
        if (actor == null) {
            GameDtos.GomokuCell last = lastMove(runtime);
            return new GameDtos.GomokuHint(null, null, runtime.currentTurn(), "当前缺少对手：邀请好友加入或补 Bot", "LOCAL_RULE_AI", last == null ? null : last.row(), last == null ? null : last.col(), last == null ? null : last.color());
        }
        if (Boolean.TRUE.equals(actor.getBot())) {
            GameDtos.GomokuCell last = lastMove(runtime);
            return new GameDtos.GomokuHint(null, null, runtime.currentTurn(), "当前轮到 Bot，无需你落子", "LOCAL_RULE_AI", last == null ? null : last.row(), last == null ? null : last.col(), last == null ? null : last.color());
        }
        if (!userId.equals(actor.getUserId())) {
            GameDtos.GomokuCell last = lastMove(runtime);
            return new GameDtos.GomokuHint(null, null, runtime.currentTurn(), "现在轮到 " + actor.getNickname() + "，请等待对方落子。对方最后落子会在棋盘上显示红圈", "LOCAL_RULE_AI", last == null ? null : last.row(), last == null ? null : last.col(), last == null ? null : last.color());
        }
        List<int[]> empties = emptyCells(runtime.board);
        if (empties.isEmpty()) {
            GameDtos.GomokuCell last = lastMove(runtime);
            return new GameDtos.GomokuHint(null, null, runtime.currentTurn(), "棋盘已满，没有可推荐位置", "LOCAL_RULE_AI", last == null ? null : last.row(), last == null ? null : last.col(), last == null ? null : last.color());
        }
        int[] move = bestScoreMove(runtime.board, empties, runtime.currentTurn());
        GameDtos.GomokuCell last = lastMove(runtime);
        return new GameDtos.GomokuHint(move[0], move[1], runtime.currentTurn(), "建议落在第 " + (move[0] + 1) + " 行、第 " + (move[1] + 1) + " 列：优先成五、堵四、连三和抢占中心；红圈标记对方最后落子", "LOCAL_RULE_AI 可外接 DeepSeek/豆包", last == null ? null : last.row(), last == null ? null : last.col(), last == null ? null : last.color());
    }

    @Transactional
    public GameDtos.GomokuState gomokuReset(Long userId, Long roomId) {
        GameRoom room = getGomokuRoom(roomId);
        if (!room.getCreatedBy().equals(userId)) throw new BizException("只有房主可以重新开始");
        ensurePlayer(roomId, userId);

        saveLastReplay(room, "五子棋上一局回放已更新，系统只保留上一局");
        actionLogRepository.deleteByRoomId(roomId);
        saveMarker(roomId, userId, ACTION_GOMOKU_RESET, "重新开始，本局会顶替上一局回放");
        room.setStatus(STATUS_PLAYING);
        roomRepository.save(room);

        GomokuRuntime runtime = buildGomokuRuntime(room);
        return toGomokuState(room, runtime, "新的一局开始了，你执黑先手");
    }

    @Transactional
    public GameDtos.GomokuState gomokuEnd(Long userId, Long roomId) {
        GameRoom room = getGomokuRoom(roomId);
        if (!room.getCreatedBy().equals(userId)) {
            throw new BizException("只有房主可以结束对局");
        }
        ensurePlayer(roomId, userId);

        room.setStatus(STATUS_FINISHED);
        roomRepository.save(room);
        saveMarker(roomId, userId, ACTION_GOMOKU_END, "房主结束对局");
        saveLastReplay(room, "五子棋上一局回放已更新，下一局结束会顶替当前回放");

        GomokuRuntime runtime = buildGomokuRuntime(room);
        return toGomokuState(room, runtime, "房主已结束本局对局");
    }

    private GameRoom getMahjongRoom(Long roomId) {
        GameRoom room = roomRepository.findById(roomId).orElseThrow(() -> new BizException("房间不存在"));
        if (!GAME_MAHJONG.equals(room.getGameCode())) {
            throw new BizException("当前房间不是大众麻将");
        }
        return room;
    }

    private String mahjongPhase(Long roomId) {
        GameRoom room = roomRepository.findById(roomId).orElseThrow(() -> new BizException("房间不存在"));
        if (STATUS_FINISHED.equals(room.getStatus())) return "FINISHED";
        List<GameActionLog> logs = actionLogRepository.findByRoomIdAndActionTypeInOrderByIdAsc(roomId, ACTIONS_MAHJONG);
        if (logs.isEmpty()) return "WAITING_DRAW";
        GameActionLog last = logs.get(logs.size() - 1);
        if (ACTION_MAHJONG_END.equals(last.getActionType())) return "FINISHED";
        if (ACTION_MAHJONG_DRAW.equals(last.getActionType())) return "DRAWN_CAN_DISCARD";
        return "WAITING_DRAW";
    }

    private String mahjongMessage(Long roomId) {
        return switch (mahjongPhase(roomId)) {
            case "FINISHED" -> "大众麻将对局已结束";
            case "DRAWN_CAN_DISCARD" -> "已摸牌：请选择一张牌打出";
            default -> "等待摸牌：必须先摸牌，再出牌";
        };
    }

    private GameDtos.MahjongState toMahjongState(GameRoom room, String phase, String message) {
        return new GameDtos.MahjongState(
                room,
                playerRepository.findByRoomIdOrderBySeatNoAsc(room.getId()),
                phase,
                1,
                message,
                actionLogRepository.findByRoomIdAndActionTypeInOrderByIdAsc(room.getId(), ACTIONS_MAHJONG)
                        .stream().map(l -> new GameDtos.ReplayAction(l.getId(), l.getActionType(), l.getActionPayload(), l.getCreatedAt())).toList(),
                lastReplay(room.getId())
        );
    }

    private GameRoom getGomokuRoom(Long roomId) {
        GameRoom room = roomRepository.findById(roomId).orElseThrow(() -> new BizException("房间不存在"));
        if (!GAME_GOMOKU.equals(room.getGameCode())) {
            throw new BizException("当前只实现了五子棋对局页面，其他游戏后续扩展");
        }
        return room;
    }

    private void ensurePlayer(Long roomId, Long userId) {
        boolean ok = playerRepository.findByRoomIdOrderBySeatNoAsc(roomId).stream()
                .anyMatch(p -> Boolean.FALSE.equals(p.getBot()) && userId.equals(p.getUserId()));
        if (!ok) throw new BizException("你还没有加入这个房间");
    }

    private void finishRoomIfNeeded(GameRoom room, GomokuRuntime runtime) {
        if (runtime.winner != null && !STATUS_FINISHED.equals(room.getStatus())) {
            room.setStatus(STATUS_FINISHED);
            roomRepository.save(room);
            saveMarker(room.getId(), room.getCreatedBy(), ACTION_GOMOKU_END, "系统判定胜负，自动结束对局");
            saveLastReplay(room, "五子棋上一局回放已更新，下一局结束会顶替当前回放");
        }
    }

    private void saveGomokuMove(Long roomId, Long userId, boolean bot, String nickname, int row, int col, String color) {
        GameActionLog log = new GameActionLog();
        log.setRoomId(roomId);
        log.setUserId(userId);
        log.setActionType(ACTION_GOMOKU_MOVE);
        log.setActionPayload(writePayload(row, col, color, nickname, bot));
        actionLogRepository.save(log);
    }

    private GomokuRuntime buildGomokuRuntime(GameRoom room) {
        String[][] board = new String[GOMOKU_SIZE][GOMOKU_SIZE];
        List<GameDtos.GomokuCell> moves = new ArrayList<>();
        List<GameActionLog> allLogs = actionLogRepository.findByRoomIdAndActionTypeInOrderByIdAsc(
                room.getId(),
                List.of(ACTION_GOMOKU_MOVE, ACTION_GOMOKU_RESET, ACTION_GOMOKU_END)
        );
        int startIndex = 0;
        for (int i = 0; i < allLogs.size(); i++) {
            if (ACTION_GOMOKU_RESET.equals(allLogs.get(i).getActionType())) startIndex = i + 1;
        }
        List<GameActionLog> logs = allLogs.subList(startIndex, allLogs.size());

        for (GameActionLog log : logs) {
            if (!ACTION_GOMOKU_MOVE.equals(log.getActionType())) continue;
            try {
                MovePayload payload = readPayload(log.getActionPayload());
                int row = payload.row();
                int col = payload.col();
                String color = payload.color();
                String nickname = payload.nickname();
                boolean bot = payload.bot();

                if (inside(row, col) && board[row][col] == null && (BLACK.equals(color) || WHITE.equals(color))) {
                    board[row][col] = color;
                    moves.add(new GameDtos.GomokuCell(row, col, color, nickname, bot));
                }
            } catch (Exception ignored) {
                // 遇到坏日志跳过，不影响页面展示。
            }
        }

        WinResult win = findWinner(board);
        String winner = win.winner;
        List<GameDtos.GomokuCell> winningCells = win.cells;

        if (winner == null && moves.size() >= GOMOKU_SIZE * GOMOKU_SIZE) {
            winner = DRAW;
        }

        return new GomokuRuntime(board, moves, winner, winningCells);
    }

    private GameDtos.GomokuState toGomokuState(GameRoom room, GomokuRuntime runtime, String message) {
        List<List<String>> boardRows = new ArrayList<>();
        for (int r = 0; r < GOMOKU_SIZE; r++) {
            List<String> row = new ArrayList<>();
            for (int c = 0; c < GOMOKU_SIZE; c++) {
                row.add(runtime.board[r][c] == null ? "" : runtime.board[r][c]);
            }
            boardRows.add(row);
        }

        return new GameDtos.GomokuState(
                room,
                playerRepository.findByRoomIdOrderBySeatNoAsc(room.getId()),
                boardRows,
                runtime.moves,
                runtime.currentTurn(),
                runtime.winner,
                runtime.winningCells,
                message,
                replay(room.getId()),
                lastReplay(room.getId())
        );
    }

    private String defaultGomokuMessage(GameRoom room, GomokuRuntime runtime) {
        if (!STATUS_PLAYING.equals(room.getStatus()) && !STATUS_FINISHED.equals(room.getStatus())) {
            return "请先开始游戏；人数不足时可以补 Bot，也可以让真人用房间号加入联机对战";
        }
        if (runtime.winner != null) return winnerText(room.getId(), runtime.winner);
        GamePlayer actor = actorForTurn(room.getId(), runtime.currentTurn());
        if (actor == null) return "等待第二位玩家加入，或由房主补 Bot";
        return Boolean.TRUE.equals(actor.getBot()) ? "Bot 思考中" : "轮到 " + actor.getNickname() + " 落子";
    }

    private GamePlayer actorForTurn(Long roomId, String color) {
        List<GamePlayer> players = playerRepository.findByRoomIdOrderBySeatNoAsc(roomId);
        if (players.isEmpty()) return null;
        int index = WHITE.equals(color) ? 1 : 0;
        if (index >= players.size()) return null;
        return players.get(index);
    }

    private String winnerText(Long roomId, String winner) {
        if (DRAW.equals(winner)) return "棋盘已满，平局，复盘已保存";
        GamePlayer winnerPlayer = actorForTurn(roomId, winner);
        if (winnerPlayer == null) return winner + " 获胜";
        return (Boolean.TRUE.equals(winnerPlayer.getBot()) ? "Bot" : winnerPlayer.getNickname()) + " 获胜，复盘已保存";
    }

    private String oppositeColor(String color) {
        return BLACK.equals(color) ? WHITE : BLACK;
    }

    private void saveMarker(Long roomId, Long userId, String actionType, String text) {
        GameActionLog log = new GameActionLog();
        log.setRoomId(roomId);
        log.setUserId(userId);
        log.setActionType(actionType);
        log.setActionPayload(text);
        actionLogRepository.save(log);
    }

    private List<GameDtos.ReplayAction> replay(Long roomId) {
        return actionLogRepository.findByRoomIdAndActionTypeInOrderByIdAsc(roomId, List.of(ACTION_GOMOKU_MOVE, ACTION_GOMOKU_RESET, ACTION_GOMOKU_END))
                .stream().map(l -> new GameDtos.ReplayAction(l.getId(), l.getActionType(), l.getActionPayload(), l.getCreatedAt())).toList();
    }

    private GameDtos.LastReplay lastReplay(Long roomId) {
        return gameReplayRepository.findByRoomId(roomId)
                .map(r -> new GameDtos.LastReplay(r.getRoomId(), r.getGameCode(), r.getReplayJson(), r.getSummary(), r.getUpdatedAt()))
                .orElse(null);
    }

    private void saveLastReplay(GameRoom room, String summary) {
        List<GameActionLog> logs = actionLogRepository.findByRoomIdOrderByIdAsc(room.getId());
        if (logs.isEmpty()) return;
        StringBuilder json = new StringBuilder();
        json.append("{\"roomCode\":\"").append(room.getRoomCode()).append("\",\"gameCode\":\"").append(room.getGameCode()).append("\",\"actions\":[");
        for (int i = 0; i < logs.size(); i++) {
            GameActionLog l = logs.get(i);
            if (i > 0) json.append(',');
            json.append("{\"id\":").append(l.getId())
                    .append(",\"type\":\"").append(escape(l.getActionType())).append("\"")
                    .append(",\"payload\":\"").append(escape(l.getActionPayload())).append("\"")
                    .append(",\"time\":\"").append(l.getCreatedAt()).append("\"}");
        }
        json.append("]}");
        GameReplay replay = gameReplayRepository.findByRoomId(room.getId()).orElseGet(GameReplay::new);
        replay.setRoomId(room.getId());
        replay.setGameCode(room.getGameCode());
        replay.setReplayJson(json.toString());
        replay.setSummary(summary);
        gameReplayRepository.save(replay);
    }

    private String escape(String s) {
        return (s == null ? "" : s).replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ").replace("\r", " ");
    }

    private GameDtos.GomokuCell lastMove(GomokuRuntime runtime) {
        return runtime.moves == null || runtime.moves.isEmpty() ? null : runtime.moves.get(runtime.moves.size() - 1);
    }

    private String generateRoomCode() {
        String chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        for (int t = 0; t < 100; t++) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 6; i++) sb.append(chars.charAt(random.nextInt(chars.length())));
            String code = sb.toString();
            if (!roomRepository.existsByRoomCode(code)) return code;
        }
        throw new BizException("生成房间号失败，请重试");
    }

    private String writePayload(int row, int col, String color, String nickname, boolean bot) {
        String safeNickname = URLEncoder.encode(nickname == null ? color : nickname, StandardCharsets.UTF_8);
        return row + "|" + col + "|" + color + "|" + safeNickname + "|" + bot;
    }

    private MovePayload readPayload(String payload) {
        String[] parts = payload == null ? new String[0] : payload.split("\\|", -1);
        if (parts.length < 5) {
            throw new IllegalArgumentException("Bad gomoku payload");
        }
        int row = Integer.parseInt(parts[0]);
        int col = Integer.parseInt(parts[1]);
        String color = parts[2];
        String nickname = URLDecoder.decode(parts[3], StandardCharsets.UTF_8);
        boolean bot = Boolean.parseBoolean(parts[4]);
        return new MovePayload(row, col, color, nickname, bot);
    }

    private boolean inside(int row, int col) {
        return row >= 0 && row < GOMOKU_SIZE && col >= 0 && col < GOMOKU_SIZE;
    }

    private WinResult findWinner(String[][] board) {
        int[][] dirs = new int[][]{{1, 0}, {0, 1}, {1, 1}, {1, -1}};
        for (int r = 0; r < GOMOKU_SIZE; r++) {
            for (int c = 0; c < GOMOKU_SIZE; c++) {
                String color = board[r][c];
                if (color == null) continue;

                for (int[] dir : dirs) {
                    int prevR = r - dir[0];
                    int prevC = c - dir[1];
                    if (inside(prevR, prevC) && color.equals(board[prevR][prevC])) continue;

                    List<GameDtos.GomokuCell> line = new ArrayList<>();
                    int nr = r;
                    int nc = c;
                    while (inside(nr, nc) && color.equals(board[nr][nc])) {
                        line.add(new GameDtos.GomokuCell(nr, nc, color, color, WHITE.equals(color)));
                        nr += dir[0];
                        nc += dir[1];
                    }
                    if (line.size() >= 5) {
                        return new WinResult(color, line.subList(0, 5));
                    }
                }
            }
        }
        return new WinResult(null, Collections.emptyList());
    }

    private int[] chooseBotMove(String[][] board, String level, String botColor) {
        List<int[]> empties = emptyCells(board);
        if (empties.isEmpty()) return null;

        int[] win = findOneMoveToWin(board, botColor);
        if (win != null) return win;

        int[] block = findOneMoveToWin(board, oppositeColor(botColor));
        if (block != null && ("MEDIUM".equals(level) || "HARD".equals(level))) return block;

        if ("MASTER".equals(level)) return masterMove(board, empties, botColor);
        if ("HARD".equals(level)) return bestScoreMove(board, empties, botColor);
        if ("MEDIUM".equals(level)) return nearestMove(board, empties);
        return simpleMove(board, empties);
    }

    private List<int[]> emptyCells(String[][] board) {
        List<int[]> list = new ArrayList<>();
        for (int r = 0; r < GOMOKU_SIZE; r++) {
            for (int c = 0; c < GOMOKU_SIZE; c++) {
                if (board[r][c] == null) list.add(new int[]{r, c});
            }
        }
        return list;
    }

    private int[] findOneMoveToWin(String[][] board, String color) {
        for (int[] cell : emptyCells(board)) {
            board[cell[0]][cell[1]] = color;
            boolean win = color.equals(findWinner(board).winner);
            board[cell[0]][cell[1]] = null;
            if (win) return cell;
        }
        return null;
    }

    private int[] simpleMove(String[][] board, List<int[]> empties) {
        List<int[]> near = empties.stream().filter(cell -> hasNeighbor(board, cell[0], cell[1])).toList();
        List<int[]> pool = near.isEmpty() ? empties : near;
        return pool.get((int) (Math.random() * pool.size()));
    }

    private int[] nearestMove(String[][] board, List<int[]> empties) {
        int center = GOMOKU_SIZE / 2;
        int[] best = null;
        int bestScore = Integer.MIN_VALUE;
        for (int[] cell : empties) {
            int score = hasNeighbor(board, cell[0], cell[1]) ? 100 : 0;
            score -= Math.abs(cell[0] - center) + Math.abs(cell[1] - center);
            if (score > bestScore) {
                bestScore = score;
                best = cell;
            }
        }
        return best == null ? empties.get(0) : best;
    }

    private int[] masterMove(String[][] board, List<int[]> empties, String color) {
        int[] win = findOneMoveToWin(board, color);
        if (win != null) return win;
        int[] block = findOneMoveToWin(board, oppositeColor(color));
        if (block != null) return block;
        // “大师级”本地策略：攻防权重更高，先堵活四/冲四，再抢中心和连三。生产可在此处替换为 DeepSeek/豆包/其他 AI 返回的坐标。
        return bestScoreMove(board, empties, color);
    }

    private int[] bestScoreMove(String[][] board, List<int[]> empties, String color) {
        int[] best = null;
        int bestScore = Integer.MIN_VALUE;
        int center = GOMOKU_SIZE / 2;

        for (int[] cell : empties) {
            int r = cell[0];
            int c = cell[1];
            int score = lineScore(board, r, c, color) * 3 + lineScore(board, r, c, oppositeColor(color)) * 2;
            score += 20 - Math.abs(r - center) - Math.abs(c - center);
            if (score > bestScore) {
                bestScore = score;
                best = cell;
            }
        }
        return best == null ? empties.get(0) : best;
    }

    private int lineScore(String[][] board, int row, int col, String color) {
        int[][] dirs = new int[][]{{1, 0}, {0, 1}, {1, 1}, {1, -1}};
        int score = 0;
        for (int[] dir : dirs) {
            int count = 1;
            count += countOneDirection(board, row, col, dir[0], dir[1], color);
            count += countOneDirection(board, row, col, -dir[0], -dir[1], color);
            score += count * count * 10;
        }
        return score;
    }

    private int countOneDirection(String[][] board, int row, int col, int dr, int dc, String color) {
        int count = 0;
        int nr = row + dr;
        int nc = col + dc;
        while (inside(nr, nc) && color.equals(board[nr][nc])) {
            count++;
            nr += dr;
            nc += dc;
        }
        return count;
    }

    private boolean hasNeighbor(String[][] board, int row, int col) {
        for (int dr = -1; dr <= 1; dr++) {
            for (int dc = -1; dc <= 1; dc++) {
                if (dr == 0 && dc == 0) continue;
                int nr = row + dr;
                int nc = col + dc;
                if (inside(nr, nc) && board[nr][nc] != null) return true;
            }
        }
        return false;
    }

    private void joinInternal(GameRoom room, Long userId, boolean bot, String nickname) {
        int seatNo = (int) playerRepository.countByRoomId(room.getId()) + 1;
        GamePlayer player = new GamePlayer();
        player.setRoomId(room.getId());
        // Bot 玩家分配负值 userId 以确保引擎中各方法能正常按 ID 查找
        player.setUserId(bot ? -(long) seatNo : userId);
        player.setBot(bot);
        player.setNickname(nickname);
        player.setSeatNo(seatNo);
        playerRepository.save(player);
        room.setCurrentPlayers((int) playerRepository.countByRoomId(room.getId()));
        roomRepository.save(room);
    }

    /** 发起悔棋请求 */
    @Transactional
    public GameDtos.UndoState undoRequest(Long userId, Long roomId, GameDtos.UndoRequest req) {
        GameRoom room = roomRepository.findById(roomId).orElseThrow(() -> new BizException("房间不存在"));
        if (!STATUS_PLAYING.equals(room.getStatus())) throw new BizException("游戏未在进行中");
        // 验证目标用户在房间内
        List<GamePlayer> players = playerRepository.findByRoomIdOrderBySeatNoAsc(roomId);
        boolean targetExists = players.stream().anyMatch(p -> req.targetUserId().equals(p.getUserId()));
        if (!targetExists) throw new BizException("目标玩家不在此房间");

        int steps = req.steps() == null ? 1 : req.steps();
        if (steps < 1 || steps > 10) throw new BizException("悔棋步数必须在 1-10 之间");

        // 记录悔棋请求
        saveMarker(roomId, userId, ACTION_UNDO_REQUEST, userId + ":" + req.targetUserId() + ":" + steps);

        return new GameDtos.UndoState(userId, userId, "玩家" + userId, steps, "PENDING", room.getGameCode());
    }

    /** 响应悔棋请求（同意/拒绝） */
    @Transactional
    public GameDtos.UndoState undoRespond(Long userId, Long roomId, GameDtos.UndoRespond req) {
        GameRoom room = roomRepository.findById(roomId).orElseThrow(() -> new BizException("房间不存在"));

        if (Boolean.TRUE.equals(req.accept())) {
            saveMarker(roomId, userId, ACTION_UNDO_ACCEPT, "同意悔棋");
            return new GameDtos.UndoState(req.requestId(), userId, "玩家" + userId, 1, "ACCEPTED", room.getGameCode());
        } else {
            saveMarker(roomId, userId, ACTION_UNDO_REJECT, "拒绝悔棋");
            return new GameDtos.UndoState(req.requestId(), userId, "玩家" + userId, 0, "REJECTED", room.getGameCode());
        }
    }

    private record MovePayload(int row, int col, String color, String nickname, boolean bot) {}

    private record WinResult(String winner, List<GameDtos.GomokuCell> cells) {}

    private record GomokuRuntime(
            String[][] board,
            List<GameDtos.GomokuCell> moves,
            String winner,
            List<GameDtos.GomokuCell> winningCells
    ) {
        String currentTurn() {
            return moves.size() % 2 == 0 ? BLACK : WHITE;
        }
    }
}
