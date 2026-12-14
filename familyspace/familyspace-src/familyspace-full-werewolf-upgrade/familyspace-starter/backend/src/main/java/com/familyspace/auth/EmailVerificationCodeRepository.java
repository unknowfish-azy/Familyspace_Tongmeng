package com.familyspace.auth;

import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface EmailVerificationCodeRepository extends JpaRepository<EmailVerificationCode, Long> {
    Optional<EmailVerificationCode> findFirstByEmailAndPurposeAndUsedAtIsNullOrderByIdDesc(String email, String purpose);
    long countByEmailAndCreatedAtAfter(String email, LocalDateTime after);
    List<EmailVerificationCode> findByExpiresAtBefore(LocalDateTime time);
}
