package com.familyspace.game;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "game_room")
public class GameRoom {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "room_code", unique = true, length = 8) private String roomCode;
    @Column(name = "game_code") private String gameCode;
    @Column(name = "room_name") private String roomName;
    @Column(name = "max_players") private Integer maxPlayers;
    @Column(name = "current_players") private Integer currentPlayers = 0;
    private String status = "WAITING";
    @Column(name = "bot_level") private String botLevel = "SIMPLE";
    @Column(name = "created_by") private Long createdBy;
    @Column(name = "is_private") private Boolean isPrivate = false;
    @Transient private Integer botCount = 0;
    @Transient private Integer humanCount = 0;
    @Column(name = "created_at") private LocalDateTime createdAt;
    @PrePersist public void prePersist(){ createdAt = LocalDateTime.now(); }
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getRoomCode() { return roomCode; }
    public void setRoomCode(String roomCode) { this.roomCode = roomCode; }
    public String getGameCode() { return gameCode; }
    public void setGameCode(String gameCode) { this.gameCode = gameCode; }
    public String getRoomName() { return roomName; }
    public void setRoomName(String roomName) { this.roomName = roomName; }
    public Integer getMaxPlayers() { return maxPlayers; }
    public void setMaxPlayers(Integer maxPlayers) { this.maxPlayers = maxPlayers; }
    public Integer getCurrentPlayers() { return currentPlayers; }
    public void setCurrentPlayers(Integer currentPlayers) { this.currentPlayers = currentPlayers; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getBotLevel() { return botLevel; }
    public void setBotLevel(String botLevel) { this.botLevel = botLevel; }
    public Long getCreatedBy() { return createdBy; }
    public void setCreatedBy(Long createdBy) { this.createdBy = createdBy; }
    public Boolean getIsPrivate() { return isPrivate; }
    public void setIsPrivate(Boolean isPrivate) { this.isPrivate = isPrivate; }
    public Integer getBotCount() { return botCount; }
    public void setBotCount(Integer botCount) { this.botCount = botCount; }
    public Integer getHumanCount() { return humanCount; }
    public void setHumanCount(Integer humanCount) { this.humanCount = humanCount; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
