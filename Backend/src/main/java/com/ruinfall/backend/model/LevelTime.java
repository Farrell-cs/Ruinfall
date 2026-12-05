package com.ruinfall.backend.model;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(
    name = "level_times",
    indexes = {
        @Index(name = "idx_level_times_level_time", columnList = "level_id, completion_time_ms"),
        @Index(name = "idx_level_times_player_level", columnList = "player_id, level_id")
    }
)
public class LevelTime {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id")
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "player_id", nullable = false)
    private Player player;

    @Column(name = "level_id", nullable = false, length = 64)
    private String levelId;

    @Column(name = "completion_time_ms", nullable = false)
    private Long completionTimeMs;

    @CreationTimestamp
    @Column(name = "achieved_at", nullable = false, updatable = false)
    private LocalDateTime achievedAt;

    public LevelTime() {
    }

    public LevelTime(Player player, String levelId, Long completionTimeMs) {
        this.player = player;
        this.levelId = levelId;
        this.completionTimeMs = completionTimeMs;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public Player getPlayer() {
        return player;
    }

    public void setPlayer(Player player) {
        this.player = player;
    }

    public UUID getPlayerId() {
        return player != null ? player.getId() : null;
    }

    public String getLevelId() {
        return levelId;
    }

    public void setLevelId(String levelId) {
        this.levelId = levelId;
    }

    public Long getCompletionTimeMs() {
        return completionTimeMs;
    }

    public void setCompletionTimeMs(Long completionTimeMs) {
        this.completionTimeMs = completionTimeMs;
    }

    public LocalDateTime getAchievedAt() {
        return achievedAt;
    }

    public void setAchievedAt(LocalDateTime achievedAt) {
        this.achievedAt = achievedAt;
    }
}
