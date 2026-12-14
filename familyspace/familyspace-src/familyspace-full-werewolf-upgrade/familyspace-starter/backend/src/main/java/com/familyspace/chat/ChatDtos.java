package com.familyspace.chat;

import jakarta.validation.constraints.NotBlank;

import java.time.LocalDateTime;

public class ChatDtos {
    public record ChatPayload(Long fromUserId, String messageType, String content, String mediaUrl) {}
    public record SendMessageRequest(String messageType, String content, String mediaUrl) {}
    public record ChatMessageView(Long id, Long groupId, Long fromUserId, String publicId, String nickname, String avatarUrl, String messageType, String content, String mediaUrl, LocalDateTime createdAt, boolean mine) {}
}
