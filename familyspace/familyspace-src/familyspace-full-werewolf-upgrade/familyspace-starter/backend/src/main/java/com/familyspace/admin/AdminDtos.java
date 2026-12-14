package com.familyspace.admin;

import java.time.LocalDateTime;

public class AdminDtos {
    public record UserAdminView(Long id, String publicId, String email, String role, Integer status, String banReason, LocalDateTime mutedUntil, LocalDateTime createdAt) {}
    public record AssignAdminRequest(String publicId, String email, String password) {}
    public record ChangePasswordRequest(String oldPassword, String newPassword, String confirmPassword) {}
    public record BanRequest(String publicId, String reason) {}
    public record MuteRequest(String publicId, Integer minutes, String reason) {}
    public record AppealRequest(String reason) {}
    public record AppealHandleRequest(String status, String reply) {}
    public record AiChatRequest(String scene, String message) {}
    public record AiChatResponse(String provider, String reply) {}
}
