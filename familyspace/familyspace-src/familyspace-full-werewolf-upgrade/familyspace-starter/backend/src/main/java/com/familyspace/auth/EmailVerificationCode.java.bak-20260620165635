package com.familyspace.auth;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "email_verification_code", indexes = {
        @Index(name = "idx_evc_email_purpose", columnList = "email,purpose"),
        @Index(name = "idx_evc_expires", columnList = "expires_at")
})
public class EmailVerificationCode {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 120) private String email;
    @Column(nullable = false, length = 12) private String code;
    @Column(nullable = false, length = 32) private String purpose;
    @Column(name = "expires_at", nullable = false) private LocalDateTime expiresAt;
    @Column(name = "used_at") private LocalDateTime usedAt;
    @Column(name = "created_at") private LocalDateTime createdAt;
    @Column(name = "request_ip", length = 80) private String requestIp;
    @Column(name = "device_hint", length = 120) private String deviceHint;

    @PrePersist public void prePersist(){ createdAt = LocalDateTime.now(); }
    public Long getId(){return id;} public void setId(Long id){this.id=id;}
    public String getEmail(){return email;} public void setEmail(String email){this.email=email;}
    public String getCode(){return code;} public void setCode(String code){this.code=code;}
    public String getPurpose(){return purpose;} public void setPurpose(String purpose){this.purpose=purpose;}
    public LocalDateTime getExpiresAt(){return expiresAt;} public void setExpiresAt(LocalDateTime expiresAt){this.expiresAt=expiresAt;}
    public LocalDateTime getUsedAt(){return usedAt;} public void setUsedAt(LocalDateTime usedAt){this.usedAt=usedAt;}
    public LocalDateTime getCreatedAt(){return createdAt;} public void setCreatedAt(LocalDateTime createdAt){this.createdAt=createdAt;}
    public String getRequestIp(){return requestIp;} public void setRequestIp(String requestIp){this.requestIp=requestIp;}
    public String getDeviceHint(){return deviceHint;} public void setDeviceHint(String deviceHint){this.deviceHint=deviceHint;}
}
