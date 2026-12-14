package com.familyspace.game;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface GameActionLogRepository extends JpaRepository<GameActionLog, Long> {
    List<GameActionLog> findByRoomIdOrderByIdAsc(Long roomId);
    List<GameActionLog> findByRoomIdAndActionTypeInOrderByIdAsc(Long roomId, Collection<String> actionTypes);

    void deleteByRoomIdAndActionTypeIn(Long roomId, Collection<String> actionTypes);

    void deleteByRoomId(Long roomId);
}
