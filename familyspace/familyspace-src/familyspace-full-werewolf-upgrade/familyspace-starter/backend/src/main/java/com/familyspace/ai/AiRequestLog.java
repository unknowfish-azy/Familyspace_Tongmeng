package com.familyspace.ai;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "ai_request_log", indexes = {
        @Index(name = "idx_ai_request_user_time", columnList = "user_id,created_at"),
        @Index(name = "idx_ai_request_scene", columnList = "scene")
})
public class AiRequestLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id")
    private Long userId;

    @Column(length = 32)
    private String role;

    @Column(length = 64)
    private String scene;

    @Column(length = 64)
    private String provider;

    @Column(name = "prompt_preview", length = 500)
    private String promptPreview;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    public void prePersist() {
        createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getScene() { return scene; }
    public void setScene(String scene) { this.scene = scene; }
    public String getProvider() { return provider; }
    public void setProvider(String provider) { this.provider = provider; }
    public String getPromptPreview() { return promptPreview; }
    public void setPromptPreview(String promptPreview) { this.promptPreview = promptPreview; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
