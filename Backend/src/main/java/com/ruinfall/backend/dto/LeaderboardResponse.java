package com.ruinfall.backend.dto;

import java.util.List;

public class LeaderboardResponse {
    private String levelId;
    private List<LeaderboardEntryDto> entries;
    private PersonalBestDto playerBest;

    public LeaderboardResponse() {
    }

    public LeaderboardResponse(String levelId, List<LeaderboardEntryDto> entries, PersonalBestDto playerBest) {
        this.levelId = levelId;
        this.entries = entries;
        this.playerBest = playerBest;
    }

    public String getLevelId() {
        return levelId;
    }

    public void setLevelId(String levelId) {
        this.levelId = levelId;
    }

    public List<LeaderboardEntryDto> getEntries() {
        return entries;
    }

    public void setEntries(List<LeaderboardEntryDto> entries) {
        this.entries = entries;
    }

    public PersonalBestDto getPlayerBest() {
        return playerBest;
    }

    public void setPlayerBest(PersonalBestDto playerBest) {
        this.playerBest = playerBest;
    }
}
