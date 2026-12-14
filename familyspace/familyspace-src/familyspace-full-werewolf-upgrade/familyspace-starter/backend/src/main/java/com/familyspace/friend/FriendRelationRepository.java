package com.familyspace.friend;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface FriendRelationRepository extends JpaRepository<FriendRelation, Long> {
    List<FriendRelation> findByUserIdOrderByCreatedAtDesc(Long userId);
    boolean existsByUserIdAndFriendUserId(Long userId, Long friendUserId);
    Optional<FriendRelation> findByUserIdAndFriendUserId(Long userId, Long friendUserId);
    void deleteByUserIdAndFriendUserId(Long userId, Long friendUserId);
}
