package com.familyspace.game;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface GameRoomRepository extends JpaRepository<GameRoom, Long> {
    List<GameRoom> findTop50ByOrderByCreatedAtDesc();
    List<GameRoom> findTop50ByIsPrivateFalseOrderByCreatedAtDesc();
    List<GameRoom> findByCreatedByOrderByCreatedAtDesc(Long createdBy);
    long countByCreatedByAndStatusIn(Long createdBy, List<String> statuses);
    Optional<GameRoom> findByRoomCode(String roomCode);
    boolean existsByRoomCode(String roomCode);
}
