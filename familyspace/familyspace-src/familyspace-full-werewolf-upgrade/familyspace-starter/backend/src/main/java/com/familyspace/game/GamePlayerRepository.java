package com.familyspace.game;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface GamePlayerRepository extends JpaRepository<GamePlayer, Long> {
    List<GamePlayer> findByRoomIdOrderBySeatNoAsc(Long roomId);
    boolean existsByRoomIdAndUserId(Long roomId, Long userId);
    long countByRoomId(Long roomId);
    java.util.List<GamePlayer> findByRoomIdAndBotOrderBySeatNoDesc(Long roomId, Boolean bot);
    void deleteByRoomId(Long roomId);
}
