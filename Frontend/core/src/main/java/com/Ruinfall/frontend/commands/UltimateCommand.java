package com.Ruinfall.frontend.commands;

import com.Ruinfall.frontend.PlayerController;

/**
 * Command pattern — encapsulates Shockwave Ultimate activation.
 */
public class UltimateCommand implements Command {
    private final PlayerController player;
    private float savedCooldown;
    private boolean triggered;
    private boolean forceUnlocked = true;

    public UltimateCommand(PlayerController player) {
        this.player = player;
    }

    public void setForceUnlocked(boolean forceUnlocked) {
        this.forceUnlocked = forceUnlocked;
    }

    @Override
    public void execute() {
        savedCooldown = player.getUltimateCooldownRemaining();
        player.getInput().triggerUltimateForTest(true);
        triggered = player.tryTriggerShockwaveUltimate(forceUnlocked);
    }

    @Override
    public void undo() {
        player.getInput().triggerUltimateForTest(false);
        player.setUltimateCooldownRemaining(savedCooldown);
        triggered = false;
    }

    public boolean wasTriggered() {
        return triggered;
    }
}
