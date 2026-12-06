package com.Ruinfall.frontend.objects.Interactables;

import com.Ruinfall.frontend.PlayerController;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;

/**
 * In-world Ancient Pickaxe discovery pickup placed in Stage 1 Room 6 (Whispering Grotto).
 * Unlocks the player's melee swing/mining ability upon collection.
 */
public class PickaxePickup {
    public static final float HITBOX_SIZE = 1.25f;

    private final float x;
    private final float y;
    private final Rectangle bounds;
    private boolean collected = false;
    private float bobTimer = 0f;

    public PickaxePickup(float x, float y) {
        this.x = x;
        this.y = y;
        this.bounds = new Rectangle(
                x - HITBOX_SIZE * 0.5f,
                y - HITBOX_SIZE * 0.5f,
                HITBOX_SIZE,
                HITBOX_SIZE
        );
    }

    public void update(float dt) {
        if (dt <= 0f) return;
        bobTimer += dt;
    }

    public boolean isCollected() {
        return collected;
    }

    public boolean tryCollect(PlayerController player) {
        if (collected || player == null) {
            return false;
        }
        if (!bounds.overlaps(player.getCoreHitbox())) {
            return false;
        }
        collected = true;
        player.setHasPickaxe(true);
        return true;
    }

    public void reset() {
        collected = false;
        bobTimer = 0f;
    }

    public float getX() {
        return x;
    }

    public float getY() {
        return y;
    }

    public float getBobOffset() {
        return MathUtils.sin(bobTimer * 3.2f) * 0.14f;
    }

    public Rectangle getBounds() {
        return bounds;
    }
}
