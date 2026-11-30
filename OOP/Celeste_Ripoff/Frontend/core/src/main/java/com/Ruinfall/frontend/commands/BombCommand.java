package com.Ruinfall.frontend.commands;

import com.Ruinfall.frontend.PlayerController;
import com.Ruinfall.frontend.objects.Interactables.PlayerBomb;
import com.Ruinfall.frontend.systems.GameEventBus;

/**
 * Command pattern — encapsulates dropping a {@link PlayerBomb} at the player's position.
 */
public class BombCommand implements Command {
    private final PlayerController player;
    private final float spawnX;
    private final float spawnY;
    private final float initialVx;
    private final float initialVy;
    private PlayerBomb spawnedBomb;

    public BombCommand(PlayerController player) {
        this.player = player;
        this.spawnX = player.getPosition().x - 0.34f;
        this.spawnY = player.getPosition().y + 0.15f;
        this.initialVx = player.getVelocity().x * 0.35f;
        this.initialVy = Math.min(2.0f, player.getVelocity().y * 0.15f);
    }

    @Override
    public void execute() {
        spawnedBomb = new PlayerBomb(spawnX, spawnY, initialVx, initialVy);
        GameEventBus.getInstance().publish(GameEventBus.GameEvent.BOMB_DROPPED, spawnedBomb);
    }

    @Override
    public void undo() {
        if (spawnedBomb != null) {
            spawnedBomb.destroy();
        }
        player.addBombAmmo(1);
        player.resetBombCooldown();
    }

    public PlayerBomb getSpawnedBomb() {
        return spawnedBomb;
    }
}
