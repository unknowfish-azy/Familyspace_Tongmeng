package com.familyspace.admin;

import com.familyspace.common.BizException;
import com.familyspace.game.*;
import com.familyspace.user.UserAccount;
import com.familyspace.user.UserAccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class AdminRoomService {
    private final UserAccountRepository accountRepository;
    private final GameRoomRepository roomRepository;
    private final GamePlayerRepository playerRepository;
    private final GameActionLogRepository actionLogRepository;

    public AdminRoomService(UserAccountRepository accountRepository, GameRoomRepository roomRepository,
                            GamePlayerRepository playerRepository, GameActionLogRepository actionLogRepository) {
        this.accountRepository = accountRepository;
        this.roomRepository = roomRepository;
        this.playerRepository = playerRepository;
        this.actionLogRepository = actionLogRepository;
    }

    private void requireAdmin(Long userId) {
        UserAccount u = accountRepository.findById(userId).orElseThrow(() -> new BizException("未登录"));
        if (!"ADMIN".equals(u.getRole()) && !"SUPER_ADMIN".equals(u.getRole()))
            throw new BizException("需要管理员权限");
    }

    /** 获取所有房间统计：总数、各状态数量、闲置房间列表 */
    public Map<String, Object> getRoomStats(Long userId) {
        requireAdmin(userId);
        List<GameRoom> all = roomRepository.findTop50ByOrderByCreatedAtDesc();
        long total = all.size();
        long waiting = all.stream().filter(r -> "WAITING".equals(r.getStatus())).count();
        long playing = all.stream().filter(r -> "PLAYING".equals(r.getStatus())).count();
        long finished = all.stream().filter(r -> "FINISHED".equals(r.getStatus())).count();

        // 闲置房间：WAITING 超过 30 分钟 或 FINISHED
        long idleThreshold = System.currentTimeMillis() - 30 * 60 * 1000;
        List<Map<String, Object>> idleRooms = new ArrayList<>();
        for (GameRoom r : all) {
            boolean idle = "FINISHED".equals(r.getStatus());
            if ("WAITING".equals(r.getStatus()) && r.getCreatedAt() != null) {
                long createdMs = r.getCreatedAt().atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli();
                if (createdMs < idleThreshold) idle = true;
            }
            if (idle || "PLAYING".equals(r.getStatus())) {
                Map<String, Object> info = new LinkedHashMap<>();
                info.put("id", r.getId());
                info.put("roomCode", r.getRoomCode());
                info.put("roomName", r.getRoomName());
                info.put("gameCode", r.getGameCode());
                info.put("status", r.getStatus());
                info.put("players", r.getCurrentPlayers());
                info.put("idle", idle);
                info.put("createdAt", r.getCreatedAt());
                idleRooms.add(info);
            }
        }

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("total", total);
        stats.put("waiting", waiting);
        stats.put("playing", playing);
        stats.put("finished", finished);
        stats.put("idleRooms", idleRooms);
        return stats;
    }

    /** 批量清理指定类型的闲置房间 */
    @Transactional
    public Map<String, Object> cleanupRooms(Long userId, Map<String, Object> params) {
        requireAdmin(userId);
        String mode = params.getOrDefault("mode", "finished").toString();
        int deleted = 0;

        List<GameRoom> all = roomRepository.findTop50ByOrderByCreatedAtDesc();
        long idleThreshold = System.currentTimeMillis() - 30 * 60 * 1000;

        for (GameRoom r : all) {
            boolean shouldDelete = false;
            if ("finished".equals(mode) && "FINISHED".equals(r.getStatus())) {
                shouldDelete = true;
            } else if ("idle".equals(mode) && "WAITING".equals(r.getStatus())) {
                if (r.getCreatedAt() != null) {
                    long createdMs = r.getCreatedAt().atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli();
                    if (createdMs < idleThreshold) shouldDelete = true;
                }
            } else if ("all-idle".equals(mode)) {
                if ("FINISHED".equals(r.getStatus())) shouldDelete = true;
                else if ("WAITING".equals(r.getStatus()) && r.getCreatedAt() != null) {
                    long createdMs = r.getCreatedAt().atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli();
                    if (createdMs < idleThreshold) shouldDelete = true;
                }
            }

            if (shouldDelete) {
                actionLogRepository.deleteByRoomId(r.getId());
                playerRepository.deleteByRoomId(r.getId());
                roomRepository.delete(r);
                deleted++;
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("deleted", deleted);
        result.put("mode", mode);
        result.put("message", "已清理 " + deleted + " 个" + ("finished".equals(mode) ? "已结束" : "闲置") + "房间");
        return result;
    }

    /** 管理员删除指定房间 */
    @Transactional
    public Map<String, Object> adminDeleteRoom(Long userId, Long roomId) {
        requireAdmin(userId);
        GameRoom room = roomRepository.findById(roomId).orElseThrow(() -> new BizException("房间不存在"));
        actionLogRepository.deleteByRoomId(roomId);
        playerRepository.deleteByRoomId(roomId);
        roomRepository.delete(room);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("deleted", 1);
        result.put("roomCode", room.getRoomCode());
        result.put("message", "已删除房间 " + room.getRoomCode());
        return result;
    }
}
