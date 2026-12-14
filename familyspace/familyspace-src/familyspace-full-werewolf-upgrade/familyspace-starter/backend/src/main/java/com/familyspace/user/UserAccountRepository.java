package com.familyspace.user;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface UserAccountRepository extends JpaRepository<UserAccount, Long> {
    Optional<UserAccount> findByEmail(String email);
    Optional<UserAccount> findByPublicId(String publicId);
    Optional<UserAccount> findByQqAccount(String qqAccount);
    Optional<UserAccount> findByWechatAccount(String wechatAccount);
    boolean existsByEmail(String email);
    boolean existsByPublicId(String publicId);
    boolean existsByQqAccount(String qqAccount);
    boolean existsByWechatAccount(String wechatAccount);
    List<UserAccount> findTop100ByOrderByCreatedAtDesc();
    List<UserAccount> findByRoleIn(List<String> roles);
    List<UserAccount> findByStatus(Integer status);
    boolean existsByEmailAndStatus(String email, Integer status);
}
