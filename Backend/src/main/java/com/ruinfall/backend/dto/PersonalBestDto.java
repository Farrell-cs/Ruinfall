package com.ruinfall.backend.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public class PersonalBestDto {
    private UUID playerId;
    private String username;
    private long completionTimeMs;
    private int rank;
    private LocalDateTime achievedAt;

    public PersonalBestDto() {
    }

    public PersonalBestDto(UUID playerId, String username, long completionTimeMs, int rank, LocalDateTime achievedAt) {
        this.playerId = playerId;
        this.username = username;
        this.completionTimeMs = completionTimeMs;
        this.rank = rank;
        this.achievedAt = achievedAt;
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

    public int getRank() {
        return rank;
    }

    public void setRank(int rank) {
        this.rank = rank;
    }

    public LocalDateTime getAchievedAt() {
        return achievedAt;
    }

    public void setAchievedAt(LocalDateTime achievedAt) {
        this.achievedAt = achievedAt;
    }
}
