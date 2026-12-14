package com.familyspace.chat;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {
    List<ChatMessage> findTop100ByGroupIdOrderByCreatedAtDesc(Long groupId);
    List<ChatMessage> findTop50ByGroupIdOrderByCreatedAtDesc(Long groupId);
    void deleteByGroupId(Long groupId);
}
