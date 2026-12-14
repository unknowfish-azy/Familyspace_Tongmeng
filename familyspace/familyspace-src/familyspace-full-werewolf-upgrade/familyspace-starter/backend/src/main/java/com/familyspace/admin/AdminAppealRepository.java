package com.familyspace.admin;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AdminAppealRepository extends JpaRepository<AdminAppeal, Long> {
    List<AdminAppeal> findTop100ByOrderByCreatedAtDesc();
    List<AdminAppeal> findByUserIdOrderByCreatedAtDesc(Long userId);
}
