package com.familyspace.game.werewolf;

import com.familyspace.common.BizException;
import com.familyspace.game.GameActionLog;
import com.familyspace.game.GameActionLogRepository;
import com.familyspace.game.GamePlayer;
import com.familyspace.game.GamePlayerRepository;
import com.familyspace.game.GameRoom;
import com.familyspace.game.GameRoomRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class WerewolfGameEngine {

    // ── Phase constants ──────────────────────────────────────────────
    public static final String PHASE_WAIT_READY     = "WAIT_READY";
    public static final String PHASE_DEAL_IDENTITY  = "DEAL_IDENTITY";
    public static final String PHASE_NIGHT_WOLF     = "NIGHT_WOLF";
    public static final String PHASE_NIGHT_GUARD    = "NIGHT_GUARD";
    public static final String PHASE_NIGHT_SEER     = "NIGHT_SEER";
    public static final String PHASE_NIGHT_WITCH    = "NIGHT_WITCH";
    public static final String PHASE_DAY_OPEN       = "DAY_OPEN";
    public static final String PHASE_ELECT_SHERIFF  = "ELECT_SHERIFF";
    public static final String PHASE_SPEECH_ROUND   = "SPEECH_ROUND";
    public static final String PHASE_VOTE_ROUND     = "VOTE_ROUND";
    public static final String PHASE_LAST_WORDS     = "LAST_WORDS";
    public static final String PHASE_JUDGE_WIN      = "JUDGE_WIN";
    public static final String PHASE_GAME_OVER      = "GAME_OVER";

    // ── Action constants ─────────────────────────────────────────────
    public static final String ACTION_WEREWOLF_INIT           = "WEREWOLF_INIT";
    public static final String ACTION_WEREWOLF_WOLF_KILL      = "WEREWOLF_WOLF_KILL";
    public static final String ACTION_WEREWOLF_GUARD_PROTECT  = "WEREWOLF_GUARD_PROTECT";
    public static final String ACTION_WEREWOLF_SEER_CHECK     = "WEREWOLF_SEER_CHECK";
    public static final String ACTION_WEREWOLF_WITCH_SAVE     = "WEREWOLF_WITCH_SAVE";
    public static final String ACTION_WEREWOLF_WITCH_POISON   = "WEREWOLF_WITCH_POISON";
    public static final String ACTION_WEREWOLF_SHERIFF_VOTE   = "WEREWOLF_SHERIFF_VOTE";
    public static final String ACTION_WEREWOLF_SPEECH         = "WEREWOLF_SPEECH";
    public static final String ACTION_WEREWOLF_VOTE           = "WEREWOLF_VOTE";
    public static final String ACTION_WEREWOLF_SELF_EXPLODE   = "WEREWOLF_SELF_EXPLODE";
    public static final String ACTION_WEREWOLF_HUNTER_SHOOT   = "WEREWOLF_HUNTER_SHOOT";
    public static final String ACTION_WEREWOLF_LAST_WORDS     = "WEREWOLF_LAST_WORDS";
    public static final String ACTION_WEREWOLF_PHASE_CHANGE   = "WEREWOLF_PHASE_CHANGE";

    // ── Role constants ───────────────────────────────────────────────
    public static final String ROLE_WOLF      = "WOLF";
    public static final String ROLE_VILLAGER  = "VILLAGER";
    public static final String ROLE_SEER      = "SEER";
    public static final String ROLE_WITCH     = "WITCH";
    public static final String ROLE_HUNTER    = "HUNTER";
    public static final String ROLE_GUARD     = "GUARD";
    public static final String ROLE_IDIOT     = "IDIOT";

    private static final String GOOD = "GOOD";
    private static final String EVIL = "EVIL";

    private final Random random = new Random();

    private final GameRoomRepository roomRepository;
    private final GamePlayerRepository playerRepository;
    private final GameActionLogRepository actionLogRepository;

    public WerewolfGameEngine(
            GameRoomRepository roomRepository,
            GamePlayerRepository playerRepository,
            GameActionLogRepository actionLogRepository
    ) {
        this.roomRepository = roomRepository;
        this.playerRepository = playerRepository;
        this.actionLogRepository = actionLogRepository;
    }

    // ══════════════════════════════════════════════════════════════════
    // 1. initGame
    // ══════════════════════════════════════════════════════════════════

    @Transactional
    public Map<String, Object> initGame(Long roomId, Long userId) {
        GameRoom room = getRoom(roomId);
        List<GamePlayer> players = playerRepository.findByRoomIdOrderBySeatNoAsc(roomId);
        if (players.size() < 6) {
            throw new BizException("狼人杀至少需要6名玩家，请补充Bot后再开始");
        }
        if (players.size() > 12) {
            throw new BizException("狼人杀最多支持12名玩家");
        }

        // 清除旧日志，重新开始
        actionLogRepository.deleteByRoomId(roomId);

        List<String> rolePool = buildRolePool(players.size());
        Collections.shuffle(rolePool, random);

        // 构建角色分配 payload: seatNo|role|seatNo|role|...
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < players.size(); i++) {
            if (i > 0) sb.append("|");
            sb.append(players.get(i).getSeatNo()).append("|").append(rolePool.get(i));
        }
        saveMarker(roomId, userId, ACTION_WEREWOLF_INIT, sb.toString());

        // 第一阶段：进入首夜狼人阶段
        savePhaseChange(roomId, userId, PHASE_NIGHT_WOLF, 1);

        return getGameState(roomId, userId);
    }

    // ══════════════════════════════════════════════════════════════════
    // 2. submitWolfKill
    // ══════════════════════════════════════════════════════════════════

    @Transactional
    public Map<String, Object> submitWolfKill(Long roomId, Long userId, Long targetId) {
        GameRoom room = getRoom(roomId);
        ensureStatus(room, "PLAYING");
        ensurePhase(roomId, PHASE_NIGHT_WOLF);

        String role = getRoleForPlayer(userId, roomId);
        if (!ROLE_WOLF.equals(role)) {
            throw new BizException("只有狼人可以在夜晚杀人");
        }
        ensureAlive(roomId, userId);

        String targetRole = getRoleForPlayer(targetId, roomId);
        if (targetRole == null) {
            throw new BizException("目标玩家不存在");
        }
        if (ROLE_WOLF.equals(targetRole)) {
            throw new BizException("不能击杀狼人队友");
        }
        ensureAlive(roomId, targetId);

        saveMarker(roomId, userId, ACTION_WEREWOLF_WOLF_KILL, targetId.toString());

        return advanceFromWolfKill(roomId, userId);
    }

    private Map<String, Object> advanceFromWolfKill(Long roomId, Long userId) {
        int dayNumber = getDayNumber(roomId);
        List<GamePlayer> players = playerRepository.findByRoomIdOrderBySeatNoAsc(roomId);

        // 检查守卫是否存在且存活，若存在则进入守卫阶段
        if (hasAliveRole(roomId, ROLE_GUARD)) {
            savePhaseChange(roomId, userId, PHASE_NIGHT_GUARD, dayNumber);
        } else if (hasAliveRole(roomId, ROLE_SEER)) {
            savePhaseChange(roomId, userId, PHASE_NIGHT_SEER, dayNumber);
        } else if (hasAliveRole(roomId, ROLE_WITCH)) {
            savePhaseChange(roomId, userId, PHASE_NIGHT_WITCH, dayNumber);
        } else {
            return resolveNight(roomId);
        }
        return getGameState(roomId, userId);
    }

    // ══════════════════════════════════════════════════════════════════
    // 3. submitGuardProtect
    // ══════════════════════════════════════════════════════════════════

    @Transactional
    public Map<String, Object> submitGuardProtect(Long roomId, Long userId, Long targetId) {
        getRoom(roomId);
        ensurePhase(roomId, PHASE_NIGHT_GUARD);

        String role = getRoleForPlayer(userId, roomId);
        if (!ROLE_GUARD.equals(role)) {
            throw new BizException("只有守卫可以守护");
        }
        ensureAlive(roomId, userId);
        ensureAlive(roomId, targetId);

        // 不能连续两晚守护同一目标（不能与上一晚相同）
        Long lastProtect = getLastGuardTarget(roomId);
        if (lastProtect != null && lastProtect.equals(targetId)) {
            throw new BizException("不能连续两晚守护同一名玩家");
        }

        saveMarker(roomId, userId, ACTION_WEREWOLF_GUARD_PROTECT, targetId.toString());

        int dayNumber = getDayNumber(roomId);
        if (hasAliveRole(roomId, ROLE_SEER)) {
            savePhaseChange(roomId, userId, PHASE_NIGHT_SEER, dayNumber);
        } else if (hasAliveRole(roomId, ROLE_WITCH)) {
            savePhaseChange(roomId, userId, PHASE_NIGHT_WITCH, dayNumber);
        } else {
            return resolveNight(roomId);
        }
        return getGameState(roomId, userId);
    }

    // ══════════════════════════════════════════════════════════════════
    // 4. submitSeerCheck
    // ══════════════════════════════════════════════════════════════════

    @Transactional
    public Map<String, Object> submitSeerCheck(Long roomId, Long userId, Long targetId) {
        getRoom(roomId);
        ensurePhase(roomId, PHASE_NIGHT_SEER);

        String role = getRoleForPlayer(userId, roomId);
        if (!ROLE_SEER.equals(role)) {
            throw new BizException("只有预言家可以查验");
        }
        ensureAlive(roomId, userId);
        ensureAlive(roomId, targetId);

        // 不能重复查验同一目标
        if (hasAlreadyChecked(roomId, targetId)) {
            throw new BizException("已经查验过该玩家，不能重复查验");
        }

        String targetRole = getRoleForPlayer(targetId, roomId);
        String faction = isGoodRole(targetRole) ? GOOD : EVIL;
        // payload: targetId|faction|role (role info only visible to seer via state reconstruction)
        saveMarker(roomId, userId, ACTION_WEREWOLF_SEER_CHECK, targetId + "|" + faction + "|" + targetRole);

        int dayNumber = getDayNumber(roomId);
        if (hasAliveRole(roomId, ROLE_WITCH)) {
            savePhaseChange(roomId, userId, PHASE_NIGHT_WITCH, dayNumber);
        } else {
            return resolveNight(roomId);
        }
        return getGameState(roomId, userId);
    }

    // ══════════════════════════════════════════════════════════════════
    // 5. submitWitchAction
    // ══════════════════════════════════════════════════════════════════

    @Transactional
    public Map<String, Object> submitWitchAction(Long roomId, Long userId, boolean useSave, boolean usePoison, Long poisonTargetId) {
        getRoom(roomId);
        ensurePhase(roomId, PHASE_NIGHT_WITCH);

        String role = getRoleForPlayer(userId, roomId);
        if (!ROLE_WITCH.equals(role)) {
            throw new BizException("只有女巫可以执行夜晚行动");
        }
        ensureAlive(roomId, userId);

        if (useSave && usePoison) {
            throw new BizException("同一晚不能同时使用解药和毒药");
        }

        if (useSave && hasWitchUsedSave(roomId)) {
            throw new BizException("解药已经使用过，每局只能使用一次");
        }

        if (usePoison && hasWitchUsedPoison(roomId)) {
            throw new BizException("毒药已经使用过，每局只能使用一次");
        }

        if (useSave) {
            Long killTarget = getWolfKillTarget(roomId);
            if (killTarget == null) {
                throw new BizException("今晚没有人被狼人杀害，无需使用解药");
            }
            saveMarker(roomId, userId, ACTION_WEREWOLF_WITCH_SAVE, killTarget.toString());
        }

        if (usePoison) {
            if (poisonTargetId == null) {
                throw new BizException("请选择毒杀目标");
            }
            ensureAlive(roomId, poisonTargetId);
            saveMarker(roomId, userId, ACTION_WEREWOLF_WITCH_POISON, poisonTargetId.toString());
        }

        if (!useSave && !usePoison) {
            // 女巫跳过行动
            saveMarker(roomId, userId, ACTION_WEREWOLF_WITCH_SAVE, "SKIP|SKIP");
        }

        return resolveNight(roomId);
    }

    // ══════════════════════════════════════════════════════════════════
    // 6. resolveNight
    // ══════════════════════════════════════════════════════════════════

    @Transactional
    public Map<String, Object> resolveNight(Long roomId) {
        GameRoom room = getRoom(roomId);
        int dayNumber = getDayNumber(roomId);

        Long wolfKillTarget = getWolfKillTarget(roomId);
        Long guardTarget = getLastGuardTarget(roomId);
        Long witchSaveTarget = getWitchSaveTarget(roomId);
        Long witchPoisonTarget = getWitchPoisonTarget(roomId);

        Set<Long> deaths = new HashSet<>();
        Map<Long, String> deathReasons = new LinkedHashMap<>();

        // 狼刀结算：守卫守了或女巫救了则不死
        if (wolfKillTarget != null) {
            boolean savedByGuard = guardTarget != null && guardTarget.equals(wolfKillTarget);
            boolean savedByWitch = witchSaveTarget != null && witchSaveTarget.equals(wolfKillTarget);
            if (!savedByGuard && !savedByWitch) {
                deaths.add(wolfKillTarget);
                deathReasons.put(wolfKillTarget, "WOLF_KILL");
            } else if (savedByGuard) {
                // 守卫成功
                deathReasons.put(wolfKillTarget, "GUARD_SAVED");
            } else {
                deathReasons.put(wolfKillTarget, "WITCH_SAVED");
            }
        }

        // 毒杀结算（守卫守不住毒）
        if (witchPoisonTarget != null && !witchPoisonTarget.equals(wolfKillTarget)) {
            deaths.add(witchPoisonTarget);
            deathReasons.put(witchPoisonTarget, "POISONED");
        } else if (witchPoisonTarget != null) {
            // 毒和刀同一人 -> 仍死亡
            deaths.add(witchPoisonTarget);
            deathReasons.put(witchPoisonTarget, "WOLF_KILL_AND_POISONED");
        }

        // 记录死亡
        boolean hunterDied = false;
        Long hunterId = null;
        for (Long deadId : deaths) {
            String deadRole = getRoleForPlayer(deadId, roomId);
            saveMarker(roomId, deadId, "WEREWOLF_DEATH",
                    deadId + "|" + deadRole + "|" + deathReasons.getOrDefault(deadId, "UNKNOWN"));
            if (ROLE_HUNTER.equals(deadRole)) {
                hunterDied = true;
                hunterId = deadId;
            }
        }

        // 推进到白天
        dayNumber++;
        savePhaseChange(roomId, room.getCreatedBy(), PHASE_DAY_OPEN, dayNumber);

        // 第一天先选警长
        if (dayNumber == 1) {
            savePhaseChange(roomId, room.getCreatedBy(), PHASE_ELECT_SHERIFF, dayNumber);
        } else {
            // 检查是否有狼人自爆
            savePhaseChange(roomId, room.getCreatedBy(), PHASE_SPEECH_ROUND, dayNumber);
        }

        // 检查胜负
        String winner = checkWinCondition(roomId);
        if (winner != null) {
            savePhaseChange(roomId, room.getCreatedBy(), PHASE_GAME_OVER, dayNumber);
        }

        return getGameState(roomId, room.getCreatedBy());
    }

    // ══════════════════════════════════════════════════════════════════
    // 7. submitSheriffVote
    // ══════════════════════════════════════════════════════════════════

    @Transactional
    public Map<String, Object> submitSheriffVote(Long roomId, Long userId, Long candidateId) {
        getRoom(roomId);
        ensurePhase(roomId, PHASE_ELECT_SHERIFF);
        ensureAlive(roomId, userId);
        ensureAlive(roomId, candidateId);

        if (hasVotedInPhase(roomId, userId, ACTION_WEREWOLF_SHERIFF_VOTE)) {
            throw new BizException("你已经投过警长票了");
        }

        saveMarker(roomId, userId, ACTION_WEREWOLF_SHERIFF_VOTE, candidateId.toString());

        // 检查是否所有存活玩家都投了票
        List<GamePlayer> alivePlayers = getAlivePlayers(roomId);
        long votedCount = countVotesInCurrentPhase(roomId, ACTION_WEREWOLF_SHERIFF_VOTE);

        if (votedCount >= alivePlayers.size()) {
            return resolveSheriffElection(roomId);
        }

        return getGameState(roomId, userId);
    }

    @Transactional
    public Map<String, Object> resolveSheriffElection(Long roomId) {
        int dayNumber = getDayNumber(roomId);

        // 统计警长票（每人一票）
        List<GameActionLog> voteLogs = getActionLogsByType(roomId, ACTION_WEREWOLF_SHERIFF_VOTE);
        Map<Long, Long> voteCount = new HashMap<>();
        for (GameActionLog log : voteLogs) {
            Long targetId = parseLongSafe(log.getActionPayload());
            if (targetId != null) {
                voteCount.merge(targetId, 1L, Long::sum);
            }
        }

        // 找出最高票
        Long sheriffId = resolveElection(voteCount, roomId);

        if (sheriffId != null) {
            // 记录警长
            saveMarker(roomId, sheriffId, "WEREWOLF_SHERIFF_ELECTED", sheriffId + "|" + dayNumber);
        }

        // 进入发言阶段
        savePhaseChange(roomId, roomRepository.findById(roomId).orElseThrow().getCreatedBy(),
                PHASE_SPEECH_ROUND, dayNumber);

        return getGameState(roomId, roomRepository.findById(roomId).orElseThrow().getCreatedBy());
    }

    // ══════════════════════════════════════════════════════════════════
    // 8. selfExplode
    // ══════════════════════════════════════════════════════════════════

    @Transactional
    public Map<String, Object> selfExplode(Long roomId, Long userId) {
        GameRoom room = getRoom(roomId);
        String currentPhase = getCurrentPhase(roomId);

        if (!PHASE_SPEECH_ROUND.equals(currentPhase) && !PHASE_VOTE_ROUND.equals(currentPhase)) {
            throw new BizException("只能在白天发言或投票阶段自爆");
        }

        String role = getRoleForPlayer(userId, roomId);
        if (!ROLE_WOLF.equals(role)) {
            throw new BizException("只有狼人可以自爆");
        }
        ensureAlive(roomId, userId);

        int dayNumber = getDayNumber(roomId);
        saveMarker(roomId, userId, ACTION_WEREWOLF_SELF_EXPLODE, userId + "|" + dayNumber);

        // 自爆狼死亡
        saveMarker(roomId, userId, "WEREWOLF_DEATH", userId + "|" + ROLE_WOLF + "|SELF_EXPLODE");

        // 直接跳过白天，进入下一夜
        savePhaseChange(roomId, userId, PHASE_NIGHT_WOLF, dayNumber);

        return getGameState(roomId, userId);
    }

    // ══════════════════════════════════════════════════════════════════
    // 9. submitVote
    // ══════════════════════════════════════════════════════════════════

    @Transactional
    public Map<String, Object> submitVote(Long roomId, Long userId, Long targetId) {
        getRoom(roomId);
        ensurePhase(roomId, PHASE_VOTE_ROUND);
        ensureAlive(roomId, userId);
        ensureAlive(roomId, targetId);

        if (hasVotedInPhase(roomId, userId, ACTION_WEREWOLF_VOTE)) {
            throw new BizException("你已经投过票了");
        }

        // 记录票数权重（警长1.5票）
        double weight = isSheriff(roomId, userId) ? 1.5 : 1.0;
        saveMarker(roomId, userId, ACTION_WEREWOLF_VOTE, targetId + "|" + weight);

        List<GamePlayer> alivePlayers = getAlivePlayers(roomId);
        long votedCount = countVotesInCurrentPhase(roomId, ACTION_WEREWOLF_VOTE);

        if (votedCount >= alivePlayers.size()) {
            return resolveDayVote(roomId);
        }

        return getGameState(roomId, userId);
    }

    @Transactional
    public Map<String, Object> resolveDayVote(Long roomId) {
        int dayNumber = getDayNumber(roomId);

        List<GameActionLog> voteLogs = getActionLogsByType(roomId, ACTION_WEREWOLF_VOTE);
        Map<Long, Double> voteCount = new HashMap<>();
        for (GameActionLog log : voteLogs) {
            String[] parts = log.getActionPayload().split("\\|");
            Long targetId = parseLongSafe(parts[0]);
            double weight = parts.length > 1 ? parseDoubleSafe(parts[1], 1.0) : 1.0;
            if (targetId != null) {
                voteCount.merge(targetId, weight, Double::sum);
            }
        }

        // 找出最高票
        Map.Entry<Long, Double> maxEntry = null;
        boolean tie = false;
        for (Map.Entry<Long, Double> e : voteCount.entrySet()) {
            if (maxEntry == null || e.getValue() > maxEntry.getValue()) {
                maxEntry = e;
                tie = false;
            } else if (e.getValue().equals(maxEntry.getValue())) {
                tie = true;
            }
        }

        if (tie || maxEntry == null) {
            // 平票：无人出局
            saveMarker(roomId, roomRepository.findById(roomId).orElseThrow().getCreatedBy(),
                    "WEREWOLF_VOTE_RESULT", "TIE|" + dayNumber);
        } else {
            Long eliminatedId = maxEntry.getKey();
            String eliminatedRole = getRoleForPlayer(eliminatedId, roomId);
            saveMarker(roomId, eliminatedId, "WEREWOLF_DEATH",
                    eliminatedId + "|" + eliminatedRole + "|VOTE_OUT");
            saveMarker(roomId, roomRepository.findById(roomId).orElseThrow().getCreatedBy(),
                    "WEREWOLF_VOTE_RESULT", eliminatedId + "|" + eliminatedRole + "|" + dayNumber);

            // 好人阵营的淘汰玩家遗言
            if (isGoodRole(eliminatedRole)) {
                savePhaseChange(roomId, eliminatedId, PHASE_LAST_WORDS, dayNumber);
                // 猎人开枪
                if (ROLE_HUNTER.equals(eliminatedRole)) {
                    // 标记猎人待开枪状态
                    saveMarker(roomId, eliminatedId, "WEREWOLF_HUNTER_PENDING",
                            eliminatedId + "|" + dayNumber);
                }
                return getGameState(roomId, eliminatedId);
            }
        }

        return afterVoteResolution(roomId, dayNumber);
    }

    @Transactional
    public Map<String, Object> afterVoteResolution(Long roomId, int dayNumber) {
        String winner = checkWinCondition(roomId);
        if (winner != null) {
            savePhaseChange(roomId, roomRepository.findById(roomId).orElseThrow().getCreatedBy(),
                    PHASE_GAME_OVER, dayNumber);
        } else {
            savePhaseChange(roomId, roomRepository.findById(roomId).orElseThrow().getCreatedBy(),
                    PHASE_NIGHT_WOLF, dayNumber);
        }
        return getGameState(roomId, roomRepository.findById(roomId).orElseThrow().getCreatedBy());
    }

    @Transactional
    public Map<String, Object> submitHunterShoot(Long roomId, Long userId, Long targetId) {
        getRoom(roomId);

        String role = getRoleForPlayer(userId, roomId);
        if (!ROLE_HUNTER.equals(role)) {
            throw new BizException("只有猎人可以开枪");
        }
        // 检查猎人是否待开枪
        if (!isHunterPending(roomId, userId)) {
            throw new BizException("当前不需要猎人开枪");
        }
        ensureAlive(roomId, targetId);

        String targetRole = getRoleForPlayer(targetId, roomId);
        saveMarker(roomId, userId, ACTION_WEREWOLF_HUNTER_SHOOT,
                targetId + "|" + targetRole);
        saveMarker(roomId, targetId, "WEREWOLF_DEATH",
                targetId + "|" + targetRole + "|HUNTER_SHOT");

        // 清除猎人待开枪标记
        saveMarker(roomId, userId, "WEREWOLF_HUNTER_PENDING", "RESOLVED|" + getDayNumber(roomId));

        int dayNumber = getDayNumber(roomId);
        return afterVoteResolution(roomId, dayNumber);
    }

    @Transactional
    public Map<String, Object> skipHunterShoot(Long roomId, Long userId) {
        String role = getRoleForPlayer(userId, roomId);
        if (!ROLE_HUNTER.equals(role)) {
            throw new BizException("只有猎人可以跳过开枪");
        }
        if (!isHunterPending(roomId, userId)) {
            throw new BizException("当前不需要猎人开枪");
        }

        saveMarker(roomId, userId, "WEREWOLF_HUNTER_PENDING", "SKIPPED|" + getDayNumber(roomId));

        int dayNumber = getDayNumber(roomId);
        return afterVoteResolution(roomId, dayNumber);
    }

    // ══════════════════════════════════════════════════════════════════
    // 10. checkWinCondition
    // ══════════════════════════════════════════════════════════════════

    public String checkWinCondition(Long roomId) {
        List<GamePlayer> allPlayers = playerRepository.findByRoomIdOrderBySeatNoAsc(roomId);
        Set<Long> deadIds = getDeadPlayerIds(roomId);

        List<String> wolfRoles = List.of(ROLE_WOLF);
        int aliveWolves = 0;
        int aliveGood = 0;

        for (GamePlayer p : allPlayers) {
            if (deadIds.contains(p.getUserId())) continue;
            String role = getRoleForPlayer(p.getUserId(), roomId);
            if (wolfRoles.contains(role)) {
                aliveWolves++;
            } else {
                aliveGood++;
            }
        }

        if (aliveWolves == 0) {
            return GOOD;  // 村民阵营获胜
        }
        if (aliveWolves >= aliveGood) {
            return EVIL;  // 狼人阵营获胜
        }
        return null;  // 游戏继续
    }

    // ══════════════════════════════════════════════════════════════════
    // 11. getGameState
    // ══════════════════════════════════════════════════════════════════

    public Map<String, Object> getGameState(Long roomId, Long userId) {
        GameRoom room = getRoom(roomId);
        String currentPhase = getCurrentPhase(roomId);
        int dayNumber = getDayNumber(roomId);
        String myRole = getRoleForPlayer(userId, roomId);
        boolean amDead = isDead(roomId, userId);

        Map<String, Object> state = new LinkedHashMap<>();
        state.put("roomId", roomId);
        state.put("phase", currentPhase);
        state.put("dayNumber", dayNumber);
        state.put("myRole", myRole);
        state.put("amDead", amDead);
        state.put("winner", checkWinCondition(roomId));

        // 玩家列表
        List<GamePlayer> players = playerRepository.findByRoomIdOrderBySeatNoAsc(roomId);
        List<Map<String, Object>> playerStates = new ArrayList<>();
        Set<Long> deadIds = getDeadPlayerIds(roomId);
        Long sheriffId = getSheriffId(roomId);
        Set<Long> wolfTeam = getWolfTeamIds(roomId);
        Set<Long> checkedTargets = getSeerCheckedTargets(roomId);

        for (GamePlayer p : players) {
            Map<String, Object> ps = new LinkedHashMap<>();
            ps.put("userId", p.getUserId());
            ps.put("nickname", p.getNickname());
            ps.put("seatNo", p.getSeatNo());
            ps.put("bot", p.getBot());
            ps.put("alive", !deadIds.contains(p.getUserId()));

            // 角色可见性
            String playerRole = getRoleForPlayer(p.getUserId(), roomId);
            boolean roleVisible = false;
            if (amDead) {
                roleVisible = true;  // 死人看所有人
            } else if (p.getUserId().equals(userId)) {
                roleVisible = true;  // 自己的角色
            } else if (ROLE_WOLF.equals(myRole) && wolfTeam.contains(p.getUserId())) {
                roleVisible = true;  // 狼人看狼队友
            } else if (ROLE_SEER.equals(myRole) && checkedTargets.contains(p.getUserId())) {
                roleVisible = true;  // 预言家看查验过的玩家
            }
            ps.put("role", roleVisible ? playerRole : null);
            ps.put("isSheriff", p.getUserId().equals(sheriffId));
            ps.put("sheriffVoteWeight", p.getUserId().equals(sheriffId) ? 1.5 : 1.0);

            playerStates.add(ps);
        }
        state.put("players", playerStates);

        // 夜晚信息
        if (PHASE_NIGHT_WOLF.equals(currentPhase)
                || PHASE_NIGHT_GUARD.equals(currentPhase)
                || PHASE_NIGHT_SEER.equals(currentPhase)
                || PHASE_NIGHT_WITCH.equals(currentPhase)) {

            Map<String, Object> nightInfo = new LinkedHashMap<>();

            if (ROLE_WOLF.equals(myRole) || amDead) {
                nightInfo.put("wolfKillTarget", getWolfKillTarget(roomId));
                nightInfo.put("wolfTeammates", getWolfTeammatesInfo(roomId));
            }

            if ((ROLE_WITCH.equals(myRole) || amDead) && !hasWitchUsedSave(roomId)) {
                nightInfo.put("witchSaveAvailable", true);
                nightInfo.put("currentKillTarget", getWolfKillTarget(roomId));
            }

            if ((ROLE_WITCH.equals(myRole) || amDead) && !hasWitchUsedPoison(roomId)) {
                nightInfo.put("witchPoisonAvailable", true);
            }

            if (ROLE_GUARD.equals(myRole) || amDead) {
                nightInfo.put("lastGuardTarget", getLastGuardTarget(roomId));
            }

            if (!nightInfo.isEmpty()) {
                state.put("nightInfo", nightInfo);
            }
        }

        // 次日信息
        if (PHASE_DAY_OPEN.equals(currentPhase) || PHASE_SPEECH_ROUND.equals(currentPhase)
                || PHASE_VOTE_ROUND.equals(currentPhase) || PHASE_ELECT_SHERIFF.equals(currentPhase)) {
            Map<String, Object> dayInfo = new LinkedHashMap<>();
            dayInfo.put("sheriffId", sheriffId);
            dayInfo.put("deadLastNight", getDeathsFromLastNight(roomId));
            state.put("dayInfo", dayInfo);
        }

        // 投票信息
        if (PHASE_VOTE_ROUND.equals(currentPhase)) {
            state.put("voteCounts", getCurrentVoteCounts(roomId, ACTION_WEREWOLF_VOTE));
        }
        if (PHASE_ELECT_SHERIFF.equals(currentPhase)) {
            state.put("sheriffVoteCounts", getCurrentVoteCounts(roomId, ACTION_WEREWOLF_SHERIFF_VOTE));
        }

        return state;
    }

    // ══════════════════════════════════════════════════════════════════
    // 12. getRoleForPlayer
    // ══════════════════════════════════════════════════════════════════

    public String getRoleForPlayer(Long userId, Long roomId) {
        List<GameActionLog> initLogs = getActionLogsByType(roomId, ACTION_WEREWOLF_INIT);
        if (initLogs.isEmpty()) return null;

        // payload: seatNo|role|seatNo|role|...
        String[] parts = initLogs.get(0).getActionPayload().split("\\|");
        List<GamePlayer> players = playerRepository.findByRoomIdOrderBySeatNoAsc(roomId);
        for (int i = 0; i < parts.length; i += 2) {
            int seatNo = Integer.parseInt(parts[i]);
            for (GamePlayer p : players) {
                if (p.getSeatNo() == seatNo) {
                    // userId 为 null 时（Bot），用 seatNo 匹配
                    if (userId == null || (p.getUserId() != null && p.getUserId().equals(userId))) {
                        return parts[i + 1];
                    }
                    break;
                }
            }
        }
        return null;
    }

    /** 按 seatNo 查角色（Bot 玩家 userId 为 null） */
    private String getRoleBySeatNo(int seatNo, Long roomId) {
        List<GameActionLog> initLogs = getActionLogsByType(roomId, ACTION_WEREWOLF_INIT);
        if (initLogs.isEmpty()) return null;
        String[] parts = initLogs.get(0).getActionPayload().split("\\|");
        for (int i = 0; i < parts.length; i += 2) {
            if (Integer.parseInt(parts[i]) == seatNo) {
                return parts[i + 1];
            }
        }
        return null;
    }

    // ══════════════════════════════════════════════════════════════════
    // 13. getWolfTeammates
    // ══════════════════════════════════════════════════════════════════

    public List<Map<String, Object>> getWolfTeammates(Long roomId) {
        List<Map<String, Object>> result = new ArrayList<>();
        Set<Long> wolfIds = getWolfTeamIds(roomId);
        List<GamePlayer> players = playerRepository.findByRoomIdOrderBySeatNoAsc(roomId);
        Set<Long> deadIds = getDeadPlayerIds(roomId);

        for (GamePlayer p : players) {
            if (wolfIds.contains(p.getUserId())) {
                Map<String, Object> info = new LinkedHashMap<>();
                info.put("userId", p.getUserId());
                info.put("nickname", p.getNickname());
                info.put("seatNo", p.getSeatNo());
                info.put("alive", !deadIds.contains(p.getUserId()));
                result.add(info);
            }
        }
        return result;
    }

    // ══════════════════════════════════════════════════════════════════
    // Helper: role pool
    // ══════════════════════════════════════════════════════════════════

    private List<String> buildRolePool(int playerCount) {
        return switch (playerCount) {
            case 6 -> new ArrayList<>(List.of(
                    ROLE_WOLF, ROLE_WOLF,
                    ROLE_SEER, ROLE_WITCH, ROLE_HUNTER,
                    ROLE_VILLAGER));
            case 7 -> new ArrayList<>(List.of(
                    ROLE_WOLF, ROLE_WOLF,
                    ROLE_SEER, ROLE_WITCH, ROLE_HUNTER, ROLE_GUARD,
                    ROLE_VILLAGER));
            case 8 -> new ArrayList<>(List.of(
                    ROLE_WOLF, ROLE_WOLF, ROLE_WOLF,
                    ROLE_SEER, ROLE_WITCH, ROLE_HUNTER, ROLE_GUARD,
                    ROLE_VILLAGER));
            case 9 -> new ArrayList<>(List.of(
                    ROLE_WOLF, ROLE_WOLF, ROLE_WOLF,
                    ROLE_SEER, ROLE_WITCH, ROLE_HUNTER, ROLE_GUARD, ROLE_IDIOT,
                    ROLE_VILLAGER));
            case 10 -> new ArrayList<>(List.of(
                    ROLE_WOLF, ROLE_WOLF, ROLE_WOLF,
                    ROLE_SEER, ROLE_WITCH, ROLE_HUNTER, ROLE_GUARD, ROLE_IDIOT,
                    ROLE_VILLAGER, ROLE_VILLAGER));
            case 11 -> new ArrayList<>(List.of(
                    ROLE_WOLF, ROLE_WOLF, ROLE_WOLF, ROLE_WOLF,
                    ROLE_SEER, ROLE_WITCH, ROLE_HUNTER, ROLE_GUARD, ROLE_IDIOT,
                    ROLE_VILLAGER, ROLE_VILLAGER));
            case 12 -> new ArrayList<>(List.of(
                    ROLE_WOLF, ROLE_WOLF, ROLE_WOLF, ROLE_WOLF,
                    ROLE_SEER, ROLE_WITCH, ROLE_HUNTER, ROLE_GUARD, ROLE_IDIOT,
                    ROLE_VILLAGER, ROLE_VILLAGER, ROLE_VILLAGER));
            default -> throw new BizException("不支持 " + playerCount + " 人的狼人杀配置（支持6-12人）");
        };
    }

    // ══════════════════════════════════════════════════════════════════
    // Helpers: phase / phase transitions
    // ══════════════════════════════════════════════════════════════════

    private String getCurrentPhase(Long roomId) {
        List<GameActionLog> phaseLogs = getActionLogsByType(roomId, ACTION_WEREWOLF_PHASE_CHANGE);
        if (phaseLogs.isEmpty()) return PHASE_WAIT_READY;
        return parsePhaseFromPayload(phaseLogs.get(phaseLogs.size() - 1).getActionPayload());
    }

    private int getDayNumber(Long roomId) {
        List<GameActionLog> phaseLogs = getActionLogsByType(roomId, ACTION_WEREWOLF_PHASE_CHANGE);
        if (phaseLogs.isEmpty()) return 0;
        // payload: phase|dayNumber
        String[] parts = phaseLogs.get(phaseLogs.size() - 1).getActionPayload().split("\\|");
        if (parts.length > 1) {
            return Integer.parseInt(parts[1]);
        }
        return 0;
    }

    private String parsePhaseFromPayload(String payload) {
        if (payload == null) return PHASE_WAIT_READY;
        String[] parts = payload.split("\\|");
        return parts.length > 0 ? parts[0] : PHASE_WAIT_READY;
    }

    private void savePhaseChange(Long roomId, Long userId, String phase, int dayNumber) {
        saveMarker(roomId, userId, ACTION_WEREWOLF_PHASE_CHANGE, phase + "|" + dayNumber);
    }

    private void ensurePhase(Long roomId, String expectedPhase) {
        String cur = getCurrentPhase(roomId);
        if (!expectedPhase.equals(cur)) {
            String phaseName = switch (expectedPhase) {
                case PHASE_NIGHT_WOLF -> "狼人行动";
                case PHASE_NIGHT_GUARD -> "守卫行动";
                case PHASE_NIGHT_SEER -> "预言家行动";
                case PHASE_NIGHT_WITCH -> "女巫行动";
                case PHASE_DAY_OPEN -> "天亮";
                case PHASE_ELECT_SHERIFF -> "警长竞选";
                case PHASE_SPEECH_ROUND -> "发言";
                case PHASE_VOTE_ROUND -> "投票";
                case PHASE_LAST_WORDS -> "遗言";
                default -> expectedPhase;
            };
            throw new BizException("当前阶段不是「" + phaseName + "」，请刷新页面");
        }
    }

    // ══════════════════════════════════════════════════════════════════
    // Helpers: role queries
    // ══════════════════════════════════════════════════════════════════

    private boolean isGoodRole(String role) {
        return !ROLE_WOLF.equals(role);
    }

    private boolean hasAliveRole(Long roomId, String role) {
        Set<Long> deadIds = getDeadPlayerIds(roomId);
        Set<Long> roleIds = getPlayerIdsByRole(roomId, role);
        return roleIds.stream().anyMatch(id -> !deadIds.contains(id));
    }

    private Set<Long> getPlayerIdsByRole(Long roomId, String role) {
        Set<Long> ids = new HashSet<>();
        List<GameActionLog> initLogs = getActionLogsByType(roomId, ACTION_WEREWOLF_INIT);
        if (initLogs.isEmpty()) return ids;

        String[] parts = initLogs.get(0).getActionPayload().split("\\|");
        List<GamePlayer> players = playerRepository.findByRoomIdOrderBySeatNoAsc(roomId);
        for (int i = 0; i < parts.length; i += 2) {
            int seatNo = Integer.parseInt(parts[i]);
            String r = parts[i + 1];
            if (role.equals(r)) {
                for (GamePlayer p : players) {
                    if (p.getSeatNo() == seatNo && p.getUserId() != null) {
                        ids.add(p.getUserId());
                        break;
                    }
                }
            }
        }
        return ids;
    }

    // ══════════════════════════════════════════════════════════════════
    // Helpers: alive / dead
    // ══════════════════════════════════════════════════════════════════

    private void ensureAlive(Long roomId, Long userId) {
        if (isDead(roomId, userId)) {
            throw new BizException("你已经出局，无法执行此操作");
        }
    }

    private boolean isDead(Long roomId, Long userId) {
        return getDeadPlayerIds(roomId).contains(userId);
    }

    private Set<Long> getDeadPlayerIds(Long roomId) {
        Set<Long> deadIds = new HashSet<>();
        List<GameActionLog> deathLogs = getActionLogsByType(roomId, "WEREWOLF_DEATH");

        // 去重——取每个玩家最后一次死亡记录
        Map<Long, GameActionLog> latestDeaths = new LinkedHashMap<>();
        for (GameActionLog log : deathLogs) {
            String[] parts = log.getActionPayload().split("\\|");
            if (parts.length >= 2) {
                Long deadId = parseLongSafe(parts[0]);
                if (deadId != null) {
                    latestDeaths.put(deadId, log);
                }
            }
        }

        for (Long deadId : latestDeaths.keySet()) {
            deadIds.add(deadId);
        }
        return deadIds;
    }

    private List<GamePlayer> getAlivePlayers(Long roomId) {
        Set<Long> deadIds = getDeadPlayerIds(roomId);
        return playerRepository.findByRoomIdOrderBySeatNoAsc(roomId).stream()
                .filter(p -> p.getUserId() != null && !deadIds.contains(p.getUserId()))
                .collect(Collectors.toList());
    }

    // ══════════════════════════════════════════════════════════════════
    // Helpers: sheriff
    // ══════════════════════════════════════════════════════════════════

    private Long getSheriffId(Long roomId) {
        List<GameActionLog> sheriffLogs = getActionLogsByType(roomId, "WEREWOLF_SHERIFF_ELECTED");
        if (sheriffLogs.isEmpty()) return null;

        // 取最新的警长记录
        GameActionLog last = sheriffLogs.get(sheriffLogs.size() - 1);
        String[] parts = last.getActionPayload().split("\\|");
        return parts.length > 0 ? parseLongSafe(parts[0]) : null;
    }

    private boolean isSheriff(Long roomId, Long userId) {
        Long sheriffId = getSheriffId(roomId);
        return sheriffId != null && sheriffId.equals(userId);
    }

    // ══════════════════════════════════════════════════════════════════
    // Helpers: night actions
    // ══════════════════════════════════════════════════════════════════

    private Long getWolfKillTarget(Long roomId) {
        List<GameActionLog> logs = getActionLogsByType(roomId, ACTION_WEREWOLF_WOLF_KILL);
        if (logs.isEmpty()) return null;
        // 取当前夜晚（两个PHASE_CHANGE之间）最后一次狼刀
        return parseLongSafe(logs.get(logs.size() - 1).getActionPayload());
    }

    private Long getLastGuardTarget(Long roomId) {
        List<GameActionLog> logs = getActionLogsByType(roomId, ACTION_WEREWOLF_GUARD_PROTECT);
        if (logs.isEmpty()) return null;
        return parseLongSafe(logs.get(logs.size() - 1).getActionPayload());
    }

    private Long getWitchSaveTarget(Long roomId) {
        List<GameActionLog> logs = getActionLogsByType(roomId, ACTION_WEREWOLF_WITCH_SAVE);
        if (logs.isEmpty()) return null;
        String payload = logs.get(logs.size() - 1).getActionPayload();
        if (payload.startsWith("SKIP")) return null;
        return parseLongSafe(payload);
    }

    private Long getWitchPoisonTarget(Long roomId) {
        List<GameActionLog> logs = getActionLogsByType(roomId, ACTION_WEREWOLF_WITCH_POISON);
        if (logs.isEmpty()) return null;
        return parseLongSafe(logs.get(logs.size() - 1).getActionPayload());
    }

    private boolean hasWitchUsedSave(Long roomId) {
        List<GameActionLog> logs = getActionLogsByType(roomId, ACTION_WEREWOLF_WITCH_SAVE);
        return logs.stream().anyMatch(log -> {
            String p = log.getActionPayload();
            return p != null && !p.startsWith("SKIP");
        });
    }

    private boolean hasWitchUsedPoison(Long roomId) {
        return !getActionLogsByType(roomId, ACTION_WEREWOLF_WITCH_POISON).isEmpty();
    }

    private boolean hasAlreadyChecked(Long roomId, Long targetId) {
        List<GameActionLog> logs = getActionLogsByType(roomId, ACTION_WEREWOLF_SEER_CHECK);
        return logs.stream().anyMatch(log -> {
            String[] parts = log.getActionPayload().split("\\|");
            return parts.length > 0 && targetId.toString().equals(parts[0]);
        });
    }

    private Set<Long> getSeerCheckedTargets(Long roomId) {
        Set<Long> targets = new HashSet<>();
        List<GameActionLog> logs = getActionLogsByType(roomId, ACTION_WEREWOLF_SEER_CHECK);
        for (GameActionLog log : logs) {
            String[] parts = log.getActionPayload().split("\\|");
            if (parts.length > 0) {
                Long id = parseLongSafe(parts[0]);
                if (id != null) targets.add(id);
            }
        }
        return targets;
    }

    private boolean hasVotedInPhase(Long roomId, Long userId, String actionType) {
        // 获取当前阶段开始的日志ID
        List<GameActionLog> phaseLogs = getActionLogsByType(roomId, ACTION_WEREWOLF_PHASE_CHANGE);
        long lastPhaseChangeId = phaseLogs.isEmpty() ? 0 : phaseLogs.get(phaseLogs.size() - 1).getId();

        List<GameActionLog> actionLogs = actionLogRepository.findByRoomIdOrderByIdAsc(roomId);
        return actionLogs.stream().anyMatch(log ->
                log.getId() > lastPhaseChangeId
                        && actionType.equals(log.getActionType())
                        && userId.equals(log.getUserId())
        );
    }

    // ══════════════════════════════════════════════════════════════════
    // Helpers: voting
    // ══════════════════════════════════════════════════════════════════

    private long countVotesInCurrentPhase(Long roomId, String actionType) {
        List<GameActionLog> phaseLogs = getActionLogsByType(roomId, ACTION_WEREWOLF_PHASE_CHANGE);
        long lastPhaseChangeId = phaseLogs.isEmpty() ? 0 : phaseLogs.get(phaseLogs.size() - 1).getId();

        List<GameActionLog> actionLogs = actionLogRepository.findByRoomIdOrderByIdAsc(roomId);
        return actionLogs.stream()
                .filter(log -> log.getId() > lastPhaseChangeId && actionType.equals(log.getActionType()))
                .count();
    }

    private Long resolveElection(Map<Long, Long> voteCount, Long roomId) {
        if (voteCount.isEmpty()) return null;

        // 找出最高票
        long maxVotes = 0;
        List<Long> topCandidates = new ArrayList<>();
        for (Map.Entry<Long, Long> e : voteCount.entrySet()) {
            if (e.getValue() > maxVotes) {
                maxVotes = e.getValue();
                topCandidates.clear();
                topCandidates.add(e.getKey());
            } else if (e.getValue() == maxVotes) {
                topCandidates.add(e.getKey());
            }
        }

        if (topCandidates.size() == 1) return topCandidates.get(0);

        // 平票：随机选择
        return topCandidates.get(random.nextInt(topCandidates.size()));
    }

    private Map<Long, Double> getCurrentVoteCounts(Long roomId, String actionType) {
        Map<Long, Double> counts = new LinkedHashMap<>();
        List<GameActionLog> phaseLogs = getActionLogsByType(roomId, ACTION_WEREWOLF_PHASE_CHANGE);
        long lastPhaseChangeId = phaseLogs.isEmpty() ? 0 : phaseLogs.get(phaseLogs.size() - 1).getId();

        List<GameActionLog> actionLogs = actionLogRepository.findByRoomIdOrderByIdAsc(roomId);
        for (GameActionLog log : actionLogs) {
            if (log.getId() <= lastPhaseChangeId) continue;
            if (!actionType.equals(log.getActionType())) continue;

            String[] parts = log.getActionPayload().split("\\|");
            Long targetId = parseLongSafe(parts[0]);
            double weight = (parts.length > 1) ? parseDoubleSafe(parts[1], 1.0) : 1.0;
            if (targetId != null) {
                counts.merge(targetId, weight, Double::sum);
            }
        }
        return counts;
    }

    // ══════════════════════════════════════════════════════════════════
    // Helpers: death / day settlement
    // ══════════════════════════════════════════════════════════════════

    private List<Map<String, Object>> getDeathsFromLastNight(Long roomId) {
        List<Map<String, Object>> result = new ArrayList<>();
        List<GameActionLog> deathLogs = getActionLogsByType(roomId, "WEREWOLF_DEATH");

        // 获取当前天数的PHASE_CHANGE之后的所有死亡
        int currentDayNumber = getDayNumber(roomId);
        // 找到上一次NIGHT阶段的phase change
        List<GameActionLog> phaseLogs = getActionLogsByType(roomId, ACTION_WEREWOLF_PHASE_CHANGE);
        long startId = 0;
        for (int i = phaseLogs.size() - 1; i >= 0; i--) {
            String phase = parsePhaseFromPayload(phaseLogs.get(i).getActionPayload());
            if (PHASE_DAY_OPEN.equals(phase) || PHASE_ELECT_SHERIFF.equals(phase)
                    || PHASE_SPEECH_ROUND.equals(phase) || PHASE_VOTE_ROUND.equals(phase)) {
                startId = phaseLogs.get(i).getId();
                break;
            }
        }

        for (GameActionLog log : deathLogs) {
            if (log.getId() > startId) {
                String[] parts = log.getActionPayload().split("\\|");
                if (parts.length >= 3) {
                    Map<String, Object> deathInfo = new LinkedHashMap<>();
                    deathInfo.put("userId", parseLongSafe(parts[0]));
                    deathInfo.put("role", parts[1]);
                    deathInfo.put("reason", parts[2]);
                    result.add(deathInfo);
                }
            }
        }
        return result;
    }

    // ══════════════════════════════════════════════════════════════════
    // Helpers: wolf teammates
    // ══════════════════════════════════════════════════════════════════

    private Set<Long> getWolfTeamIds(Long roomId) {
        return getPlayerIdsByRole(roomId, ROLE_WOLF);
    }

    private List<Map<String, Object>> getWolfTeammatesInfo(Long roomId) {
        return getWolfTeammates(roomId);
    }

    // ══════════════════════════════════════════════════════════════════
    // Helpers: hunter
    // ══════════════════════════════════════════════════════════════════

    private boolean isHunterPending(Long roomId, Long userId) {
        List<GameActionLog> logs = getActionLogsByType(roomId, "WEREWOLF_HUNTER_PENDING");
        if (logs.isEmpty()) return false;
        GameActionLog last = logs.get(logs.size() - 1);
        String[] parts = last.getActionPayload().split("\\|");
        if (parts.length < 2) return false;
        Long pendingUserId = parseLongSafe(parts[0]);
        return userId.equals(pendingUserId) && !"RESOLVED".equals(parts[1]) && !"SKIPPED".equals(parts[1]);
    }

    // ══════════════════════════════════════════════════════════════════
    // Helpers: state traversal
    // ══════════════════════════════════════════════════════════════════

    @Transactional
    public Map<String, Object> advanceSpeechRound(Long roomId, Long userId) {
        getRoom(roomId);
        ensurePhase(roomId, PHASE_SPEECH_ROUND);
        int dayNumber = getDayNumber(roomId);
        savePhaseChange(roomId, userId, PHASE_VOTE_ROUND, dayNumber);
        return getGameState(roomId, userId);
    }

    @Transactional
    public Map<String, Object> advanceLastWords(Long roomId, Long userId) {
        getRoom(roomId);
        ensurePhase(roomId, PHASE_LAST_WORDS);
        int dayNumber = getDayNumber(roomId);
        saveMarker(roomId, userId, ACTION_WEREWOLF_LAST_WORDS, "FINISHED|" + dayNumber);
        return afterVoteResolution(roomId, dayNumber);
    }

    // ══════════════════════════════════════════════════════════════════
    // Core helpers
    // ══════════════════════════════════════════════════════════════════

    private GameRoom getRoom(Long roomId) {
        return roomRepository.findById(roomId)
                .orElseThrow(() -> new BizException("房间不存在"));
    }

    private void ensureStatus(GameRoom room, String expectedStatus) {
        if (!expectedStatus.equals(room.getStatus())) {
            throw new BizException("当前房间状态不允许此操作，请检查房间是否已开始");
        }
    }

    private List<GameActionLog> getActionLogsByType(Long roomId, String actionType) {
        return actionLogRepository.findByRoomIdOrderByIdAsc(roomId).stream()
                .filter(log -> actionType.equals(log.getActionType()))
                .collect(Collectors.toList());
    }

    private void saveMarker(Long roomId, Long userId, String actionType, String text) {
        GameActionLog log = new GameActionLog();
        log.setRoomId(roomId);
        log.setUserId(userId);
        log.setActionType(actionType);
        log.setActionPayload(text);
        actionLogRepository.save(log);
    }

    // ══════════════════════════════════════════════════════════════════
    // Parsing utilities
    // ══════════════════════════════════════════════════════════════════

    private Long parseLongSafe(String s) {
        if (s == null || s.isBlank()) return null;
        try {
            return Long.parseLong(s.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private double parseDoubleSafe(String s, double defaultVal) {
        if (s == null || s.isBlank()) return defaultVal;
        try {
            return Double.parseDouble(s.trim());
        } catch (NumberFormatException e) {
            return defaultVal;
        }
    }
}
