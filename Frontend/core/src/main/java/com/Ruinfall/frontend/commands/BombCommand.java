package com.Ruinfall.frontend.commands;

import com.Ruinfall.frontend.PlayerController;
import com.Ruinfall.frontend.objects.Interactables.PlayerBomb;
import com.Ruinfall.frontend.systems.GameEventBus;
import com.badlogic.gdx.math.Vector2;

/**
 * Command pattern — encapsulates dropping a {@link PlayerBomb} at the player's current position.
 */
public class BombCommand implements Command {
    private final PlayerController player;
    private PlayerBomb spawnedBomb;

    public BombCommand(PlayerController player) {
        this.player = player;
    }

    @Override
    public void execute() {
        Vector2 pos = player.getPosition();
        Vector2 vel = player.getVelocity();
        float spawnX = pos.x - 0.34f;
        float spawnY = pos.y + 0.15f;
        float initialVx = vel.x * 0.35f;
        float initialVy = Math.min(2.0f, vel.y * 0.15f);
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
