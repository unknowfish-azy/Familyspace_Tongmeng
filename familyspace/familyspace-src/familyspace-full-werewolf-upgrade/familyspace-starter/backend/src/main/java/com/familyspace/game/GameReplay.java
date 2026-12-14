package com.familyspace.game;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "game_replay", indexes = { @Index(name = "idx_replay_room", columnList = "room_id") })
public class GameReplay {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "room_id", unique = true) private Long roomId;
    @Column(name = "game_code", length = 40) private String gameCode;
    @Lob @Column(name = "replay_json", columnDefinition = "LONGTEXT") private String replayJson;
    @Column(name = "summary", length = 500) private String summary;
    @Column(name = "created_at") private LocalDateTime createdAt;
    @Column(name = "updated_at") private LocalDateTime updatedAt;
    @PrePersist public void prePersist(){ createdAt=LocalDateTime.now(); updatedAt=createdAt; }
    @PreUpdate public void preUpdate(){ updatedAt=LocalDateTime.now(); }
    public Long getId(){return id;} public void setId(Long id){this.id=id;}
    public Long getRoomId(){return roomId;} public void setRoomId(Long roomId){this.roomId=roomId;}
    public String getGameCode(){return gameCode;} public void setGameCode(String gameCode){this.gameCode=gameCode;}
    public String getReplayJson(){return replayJson;} public void setReplayJson(String replayJson){this.replayJson=replayJson;}
    public String getSummary(){return summary;} public void setSummary(String summary){this.summary=summary;}
    public LocalDateTime getCreatedAt(){return createdAt;} public void setCreatedAt(LocalDateTime createdAt){this.createdAt=createdAt;}
    public LocalDateTime getUpdatedAt(){return updatedAt;} public void setUpdatedAt(LocalDateTime updatedAt){this.updatedAt=updatedAt;}
}
