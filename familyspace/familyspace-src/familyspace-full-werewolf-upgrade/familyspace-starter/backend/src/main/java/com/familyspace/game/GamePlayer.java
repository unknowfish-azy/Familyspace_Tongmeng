package com.familyspace.game;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "game_player")
public class GamePlayer {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "room_id") private Long roomId;
    @Column(name = "user_id") private Long userId;
    private String nickname;
    private Boolean bot = false;
    @Column(name = "seat_no") private Integer seatNo;
    private Integer score = 0;
    @Column(name = "joined_at") private LocalDateTime joinedAt;
    @PrePersist public void prePersist(){ joinedAt = LocalDateTime.now(); }
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getRoomId() { return roomId; }
    public void setRoomId(Long roomId) { this.roomId = roomId; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getNickname() { return nickname; }
    public void setNickname(String nickname) { this.nickname = nickname; }
    public Boolean getBot() { return bot; }
    public void setBot(Boolean bot) { this.bot = bot; }
    public Integer getSeatNo() { return seatNo; }
    public void setSeatNo(Integer seatNo) { this.seatNo = seatNo; }
    public Integer getScore() { return score; }
    public void setScore(Integer score) { this.score = score; }
    public LocalDateTime getJoinedAt() { return joinedAt; }
    public void setJoinedAt(LocalDateTime joinedAt) { this.joinedAt = joinedAt; }
}
