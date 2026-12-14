package com.familyspace.user;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "user_account")
public class UserAccount {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "public_id", unique = true, length = 6)
    private String publicId;

    @Column(unique = true, length = 100)
    private String email;

    @Column(name = "qq_account", unique = true, length = 80)
    private String qqAccount;

    @Column(name = "wechat_account", unique = true, length = 80)
    private String wechatAccount;

    @Column(name = "password_hash")
    private String passwordHash;

    /**
     * USER 普通用户；ADMIN 分派管理员；SUPER_ADMIN 终极管理员。
     */
    @Column(length = 32)
    private String role = "USER";

    private String phone;

    /**
     * 1 正常；0 禁用/封禁。封禁用户不能登录，邮箱也不能再次注册。
     */
    private Integer status = 1;

    @Column(name = "email_verified")
    private Boolean emailVerified = false;

    @Column(name = "ban_reason", length = 500)
    private String banReason;

    @Column(name = "muted_until")
    private LocalDateTime mutedUntil;

    @Column(name = "banned_at")
    private LocalDateTime bannedAt;
    @Column(name = "created_at")
    private LocalDateTime createdAt;
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    public void prePersist() {
        createdAt = LocalDateTime.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    public void preUpdate() { updatedAt = LocalDateTime.now(); }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getPublicId() { return publicId; }
    public void setPublicId(String publicId) { this.publicId = publicId; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getQqAccount() { return qqAccount; }
    public void setQqAccount(String qqAccount) { this.qqAccount = qqAccount; }
    public String getWechatAccount() { return wechatAccount; }
    public void setWechatAccount(String wechatAccount) { this.wechatAccount = wechatAccount; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
    public Boolean getEmailVerified() { return emailVerified; }
    public void setEmailVerified(Boolean emailVerified) { this.emailVerified = emailVerified; }
    public String getBanReason() { return banReason; }
    public void setBanReason(String banReason) { this.banReason = banReason; }
    public LocalDateTime getMutedUntil() { return mutedUntil; }
    public void setMutedUntil(LocalDateTime mutedUntil) { this.mutedUntil = mutedUntil; }
    public LocalDateTime getBannedAt() { return bannedAt; }
    public void setBannedAt(LocalDateTime bannedAt) { this.bannedAt = bannedAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
