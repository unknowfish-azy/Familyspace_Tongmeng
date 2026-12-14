package com.familyspace.game;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface GameReplayRepository extends JpaRepository<GameReplay, Long> {
    Optional<GameReplay> findByRoomId(Long roomId);
}
