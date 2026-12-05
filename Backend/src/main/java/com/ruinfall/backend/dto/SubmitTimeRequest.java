package com.ruinfall.backend.dto;

import java.util.UUID;

public class SubmitTimeRequest {
    private UUID playerId;
    private String levelId;
    private Long completionTimeMs;

    public SubmitTimeRequest() {
    }

    public SubmitTimeRequest(UUID playerId, String levelId, Long completionTimeMs) {
        this.playerId = playerId;
        this.levelId = levelId;
        this.completionTimeMs = completionTimeMs;
    }

    public UUID getPlayerId() {
        return playerId;
    }

    public void setPlayerId(UUID playerId) {
        this.playerId = playerId;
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
}
