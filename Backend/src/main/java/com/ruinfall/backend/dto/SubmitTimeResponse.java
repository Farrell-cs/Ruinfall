package com.ruinfall.backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.UUID;

public class SubmitTimeResponse {
    private UUID entryId;
    private String levelId;
    private long completionTimeMs;
    private long personalBestMs;

    @JsonProperty("isNewPersonalBest")
    private boolean isNewPersonalBest;

    private int rank;

    public SubmitTimeResponse() {
    }

    public SubmitTimeResponse(
            UUID entryId,
            String levelId,
            long completionTimeMs,
            long personalBestMs,
            boolean isNewPersonalBest,
            int rank
    ) {
        this.entryId = entryId;
        this.levelId = levelId;
        this.completionTimeMs = completionTimeMs;
        this.personalBestMs = personalBestMs;
        this.isNewPersonalBest = isNewPersonalBest;
        this.rank = rank;
    }

    public UUID getEntryId() {
        return entryId;
    }

    public void setEntryId(UUID entryId) {
        this.entryId = entryId;
    }

    public String getLevelId() {
        return levelId;
    }

    public void setLevelId(String levelId) {
        this.levelId = levelId;
    }

    public long getCompletionTimeMs() {
        return completionTimeMs;
    }

    public void setCompletionTimeMs(long completionTimeMs) {
        this.completionTimeMs = completionTimeMs;
    }

    public long getPersonalBestMs() {
        return personalBestMs;
    }

    public void setPersonalBestMs(long personalBestMs) {
        this.personalBestMs = personalBestMs;
    }

    @JsonProperty("isNewPersonalBest")
    public boolean getIsNewPersonalBest() {
        return isNewPersonalBest;
    }

    @JsonProperty("isNewPersonalBest")
    public void setIsNewPersonalBest(boolean isNewPersonalBest) {
        this.isNewPersonalBest = isNewPersonalBest;
    }

    public int getRank() {
        return rank;
    }

    public void setRank(int rank) {
        this.rank = rank;
    }
}
