package com.familyspace.ai;

import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;

public interface AiRequestLogRepository extends JpaRepository<AiRequestLog, Long> {
    long countByUserIdAndCreatedAtAfter(Long userId, LocalDateTime createdAt);
}
