package com.Ruinfall.frontend.network;

/**
 * Tracks the active player authentication and backend connectivity status across screens.
 */
public class PlayerSession {
    private String playerId;
    private String username;
    private boolean loggedIn;
    private boolean offlineMode;
    private String statusMessage = "";

    public void login(String playerId, String username) {
        this.playerId = playerId;
        this.username = username;
        this.loggedIn = playerId != null && !playerId.isBlank() && username != null && !username.isBlank();
        this.offlineMode = false;
        this.statusMessage = this.loggedIn ? ("Logged in as: " + username) : "";
    }

    public void logout() {
        this.playerId = null;
        this.username = null;
        this.loggedIn = false;
        if (!offlineMode) {
            this.statusMessage = "";
        }
    }

    public void continueAsGuest() {
        logout();
    }

    public void markOnline() {
        this.offlineMode = false;
        if (loggedIn) {
            this.statusMessage = "Logged in as: " + username;
        } else {
            this.statusMessage = "";
        }
    }

    public void markOffline(String message) {
        this.offlineMode = true;
        this.statusMessage = (message != null && !message.isBlank())
                ? message
                : "Offline mode - scores won't be saved";
    }

    public String getPlayerId() {
        return playerId;
    }

    public String getUsername() {
        return username;
    }

    public boolean isLoggedIn() {
        return loggedIn;
    }

    public boolean isOfflineMode() {
        return offlineMode;
    }

    public String getStatusMessage() {
        return statusMessage;
    }
}
