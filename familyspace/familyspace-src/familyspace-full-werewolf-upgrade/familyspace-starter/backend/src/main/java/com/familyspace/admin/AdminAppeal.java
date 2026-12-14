package com.familyspace.admin;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "admin_appeal")
public class AdminAppeal {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "user_id") private Long userId;
    @Column(name = "public_id", length = 20) private String publicId;
    @Column(length = 120) private String email;
    @Column(length = 1200) private String reason;
    @Column(length = 32) private String status = "PENDING";
    @Column(length = 1200) private String reply;
    @Column(name = "handled_by") private Long handledBy;
    @Column(name = "created_at") private LocalDateTime createdAt;
    @Column(name = "handled_at") private LocalDateTime handledAt;
    @PrePersist public void prePersist(){ createdAt = LocalDateTime.now(); }
    public Long getId(){return id;} public void setId(Long id){this.id=id;}
    public Long getUserId(){return userId;} public void setUserId(Long userId){this.userId=userId;}
    public String getPublicId(){return publicId;} public void setPublicId(String publicId){this.publicId=publicId;}
    public String getEmail(){return email;} public void setEmail(String email){this.email=email;}
    public String getReason(){return reason;} public void setReason(String reason){this.reason=reason;}
    public String getStatus(){return status;} public void setStatus(String status){this.status=status;}
    public String getReply(){return reply;} public void setReply(String reply){this.reply=reply;}
    public Long getHandledBy(){return handledBy;} public void setHandledBy(Long handledBy){this.handledBy=handledBy;}
    public LocalDateTime getCreatedAt(){return createdAt;} public void setCreatedAt(LocalDateTime createdAt){this.createdAt=createdAt;}
    public LocalDateTime getHandledAt(){return handledAt;} public void setHandledAt(LocalDateTime handledAt){this.handledAt=handledAt;}
}
