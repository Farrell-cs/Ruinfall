package com.Ruinfall.frontend.network;

public class AuthResult {
    public String playerId;
    public String username;

    public AuthResult() {
    }

    public AuthResult(String playerId, String username) {
        this.playerId = playerId;
        this.username = username;
    }
}
