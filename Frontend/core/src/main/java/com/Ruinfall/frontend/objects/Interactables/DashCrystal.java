package com.Ruinfall.frontend.objects.Interactables;

import com.Ruinfall.frontend.PlayerController;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;

/**
 * Celeste Chapter 6 style Dash-Refill Crystal.
 * Refills the player's dashes and climb stamina upon contact when depleted,
 * then shatters and regenerates after a short cooldown.
 */
public class DashCrystal {
    public static final float HITBOX_SIZE = 1.1f;
    public static final float RESPAWN_DURATION = 2.5f;
    public static final float STAMINA_REFILL_THRESHOLD = 20.0f;

    private final float x;
    private final float y;
    private final Rectangle bounds;

    private boolean available = true;
    private float respawnTimer = 0f;
    private float bobTimer = 0f;

    public DashCrystal(float x, float y) {
        this.x = x;
        this.y = y;
        float half = HITBOX_SIZE * 0.5f;
        this.bounds = new Rectangle(x - half, y - half, HITBOX_SIZE, HITBOX_SIZE);
    }

    public void update(float dt) {
        if (dt <= 0f) {
            return;
        }
        bobTimer += dt;
        if (!available) {
            respawnTimer -= dt;
            if (respawnTimer <= 0f) {
                respawnTimer = 0f;
                available = true;
            }
        }
    }

    public boolean isAvailable() {
        return available;
    }

    /**
     * Attempts to collect this crystal for the given player.
     * Follows Celeste's exact Refill rule: triggers only when available, overlapping
     * the player's core hitbox, and the player has fewer than max dashes or low stamina (&lt; 20).
     * Refills dashes to max and restores full climb stamina.
     */
    public boolean tryCollect(PlayerController player) {
        if (!available || player == null) {
            return false;
        }
        if (!bounds.overlaps(player.getCoreHitbox())) {
            return false;
        }
        boolean needsRefill = !player.hasFullDashes()
                || player.getStamina().getCurrentStamina() < STAMINA_REFILL_THRESHOLD;
        if (!needsRefill) {
            return false;
        }

        player.refillDashAndStamina();
        available = false;
        respawnTimer = RESPAWN_DURATION;
        return true;
    }

    public void reset() {
        available = true;
        respawnTimer = 0f;
    }

    public float getX() {
        return x;
    }

    public float getY() {
        return y;
    }

    public float getBobOffset() {
        return MathUtils.sin(bobTimer * 3.0f) * 0.12f;
    }

    /**
     * Returns respawn progress in [0, 1], where 0 is just consumed and 1 is fully available.
     */
    public float getRespawnProgress() {
        if (available) {
            return 1.0f;
        }
        return MathUtils.clamp(1.0f - (respawnTimer / RESPAWN_DURATION), 0.0f, 1.0f);
    }

    public Rectangle getBounds() {
        return bounds;
    }
}
