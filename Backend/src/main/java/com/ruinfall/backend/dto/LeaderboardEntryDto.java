package com.ruinfall.backend.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public class LeaderboardEntryDto {
    private int rank;
    private UUID playerId;
    private String username;
    private long completionTimeMs;
    private LocalDateTime achievedAt;

    public LeaderboardEntryDto() {
    }

    public LeaderboardEntryDto(int rank, UUID playerId, String username, long completionTimeMs, LocalDateTime achievedAt) {
        this.rank = rank;
        this.playerId = playerId;
        this.username = username;
        this.completionTimeMs = completionTimeMs;
        this.achievedAt = achievedAt;
    }

    public int getRank() {
        return rank;
    }

    public void setRank(int rank) {
        this.rank = rank;
    }

    public UUID getPlayerId() {
        return playerId;
    }

    public void setPlayerId(UUID playerId) {
        this.playerId = playerId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public long getCompletionTimeMs() {
        return completionTimeMs;
    }

    public void setCompletionTimeMs(long completionTimeMs) {
        this.completionTimeMs = completionTimeMs;
    }

    public LocalDateTime getAchievedAt() {
        return achievedAt;
    }

    public void setAchievedAt(LocalDateTime achievedAt) {
        this.achievedAt = achievedAt;
    }
}
