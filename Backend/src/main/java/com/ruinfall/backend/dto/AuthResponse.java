package com.ruinfall.backend.dto;

import java.util.UUID;

public class AuthResponse {
    private UUID playerId;
    private String username;

    public AuthResponse() {
    }

    public AuthResponse(UUID playerId, String username) {
        this.playerId = playerId;
        this.username = username;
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
}
