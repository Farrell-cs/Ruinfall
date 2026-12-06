package com.Ruinfall.frontend.commands;

import com.Ruinfall.frontend.PlayerController;
import com.Ruinfall.frontend.objects.Interactables.GrapplePoint;
import com.badlogic.gdx.math.Vector2;

/**
 * Command pattern — encapsulates grapple-hook engagement onto the nearest eligible anchor.
 */
public class GrappleCommand implements Command {
    private final PlayerController player;
    private final Vector2 savedVelocity = new Vector2();
    private GrapplePoint latchedPoint;
    private boolean started;

    public GrappleCommand(PlayerController player) {
        this.player = player;
    }

    @Override
    public void execute() {
        savedVelocity.set(player.getVelocity());
        player.getInput().triggerGrappleForTest(true);
        started = player.tryStartGrapple();
        latchedPoint = started ? player.getGrappleState().getActiveTarget() : null;
    }

    @Override
    public void undo() {
        player.getInput().triggerGrappleForTest(false);
        player.setVelocity(savedVelocity.x, savedVelocity.y);
        if (started && player.getStateMachine().getCurrentState() == player.getGrappleState()) {
            player.getStateMachine().changeState(player.getNormalState());
        }
        latchedPoint = null;
        started = false;
    }

    public boolean didStart() {
        return started;
    }

    public GrapplePoint getLatchedPoint() {
        return latchedPoint;
    }
}
