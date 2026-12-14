package com.familyspace.group;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface GroupInfoRepository extends JpaRepository<GroupInfo, Long> {
    List<GroupInfo> findByOwnerIdOrderByCreatedAtDesc(Long ownerId);
    Optional<GroupInfo> findByGroupCode(String groupCode);
    boolean existsByGroupCode(String groupCode);
}
