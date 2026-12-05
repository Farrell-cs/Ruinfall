package com.Ruinfall.frontend.commands;

import com.Ruinfall.frontend.PlayerController;

/**
 * Command pattern — encapsulates horizontal/vertical directional movement input.
 */
public class MoveCommand implements Command {
    private final PlayerController player;
    private final int dirX;
    private final int dirY;

    private int savedMoveX;
    private int savedMoveY;
    private int savedFacing;

    public MoveCommand(PlayerController player, int dirX, int dirY) {
        this.player = player;
        this.dirX = Integer.compare(dirX, 0);
        this.dirY = Integer.compare(dirY, 0);
    }

    @Override
    public void execute() {
        savedMoveX = player.getInput().getMoveX();
        savedMoveY = player.getInput().getMoveY();
        savedFacing = player.getFacingDirection();
        player.getInput().setMoveInputForTest(dirX, dirY);
        if (dirX != 0) {
            player.setFacing(dirX);
        }
    }

    @Override
    public void undo() {
        player.getInput().setMoveInputForTest(savedMoveX, savedMoveY);
        player.setFacing(savedFacing);
    }

    public int getDirX() {
        return dirX;
    }

    public int getDirY() {
        return dirY;
    }
}
