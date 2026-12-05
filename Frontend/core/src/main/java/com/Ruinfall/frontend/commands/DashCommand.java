package com.Ruinfall.frontend.commands;

import com.Ruinfall.frontend.PlayerController;
import com.badlogic.gdx.math.Vector2;

/**
 * Command pattern — encapsulates directional dash initiation.
 */
public class DashCommand implements Command {
    private final PlayerController player;
    private final Vector2 savedVelocity = new Vector2();
    private boolean crouchDash;
    private boolean started;

    public DashCommand(PlayerController player) {
        this(player, false);
    }

    public DashCommand(PlayerController player, boolean crouchDash) {
        this.player = player;
        this.crouchDash = crouchDash;
    }

    @Override
    public void execute() {
        savedVelocity.set(player.getVelocity());
        player.getInput().triggerDashForTest(crouchDash);
        started = player.tryStartDashFromBuffer();
    }

    @Override
    public void undo() {
        player.setVelocity(savedVelocity.x, savedVelocity.y);
        player.setDashInvulnerable(false);
        player.getDashes().forceRefill();
        if (started && player.getStateMachine().getCurrentState() == player.getDashState()) {
            player.getStateMachine().changeState(player.getNormalState());
        }
        started = false;
    }

    public boolean didStart() {
        return started;
    }
}
