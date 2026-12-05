package com.Ruinfall.frontend.commands;

import com.Ruinfall.frontend.PlayerController;
import com.badlogic.gdx.math.Vector2;

/**
 * Command pattern — encapsulates ground jump / double jump execution.
 */
public class JumpCommand implements Command {
    private final PlayerController player;
    private final Vector2 savedVelocity = new Vector2();
    private int savedAirJumps;

    public JumpCommand(PlayerController player) {
        this.player = player;
    }

    @Override
    public void execute() {
        savedVelocity.set(player.getVelocity());
        savedAirJumps = player.getCurrentAirJumps();
        player.getInput().triggerJumpForTest(true);
        if (player.isGrounded() || player.getCoyoteTimer() > 0.0f) {
            player.performGroundJump();
        } else if (player.canAirJump()) {
            player.performAirDoubleJump();
        }
    }

    @Override
    public void undo() {
        player.setVelocity(savedVelocity.x, savedVelocity.y);
        player.cancelVarJump();
        if (player.getCurrentAirJumps() < savedAirJumps) {
            player.refillAirJumps();
        }
        player.getInput().triggerJumpForTest(false);
    }

    public Vector2 getSavedVelocity() {
        return savedVelocity;
    }
}
