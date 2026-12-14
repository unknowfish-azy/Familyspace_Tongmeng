package com.familyspace.friend;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface FriendRequestRepository extends JpaRepository<FriendRequest, Long> {
    List<FriendRequest> findByToUserIdAndStatusOrderByCreatedAtDesc(Long toUserId, String status);
    Optional<FriendRequest> findFirstByFromUserIdAndToUserIdAndStatus(Long fromUserId, Long toUserId, String status);
}
