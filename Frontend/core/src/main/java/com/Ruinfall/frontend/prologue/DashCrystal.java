package com.Ruinfall.frontend.prologue;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;

/**
 * Glowing cave crystal that refills the player's air dash on touch and respawns
 * after 2.5 seconds (or immediately on player respawn). Headless-safe logic.
 */
public class DashCrystal {
    private static final float RESPAWN_DELAY = 2.5f;

    private final float x;
    private final float y;
    private final Rectangle hitbox;

    private boolean active = true;
    private float respawnTimer = 0f;
    private float animTime = 0f;
    private boolean justCollected = false;
    private boolean justRespawned = false;

    public DashCrystal(float x, float y) {
        this.x = x;
        this.y = y;
        this.hitbox = new Rectangle(x - 0.6f, y - 0.6f, 1.2f, 1.2f);
    }

    public boolean update(float dt, Rectangle playerHitbox, int currentDashes, int maxDashes) {
        animTime += dt;
        justCollected = false;
        justRespawned = false;

        if (!active) {
            respawnTimer -= dt;
            if (respawnTimer <= 0f) {
                active = true;
                respawnTimer = 0f;
                justRespawned = true;
            }
            return false;
        }

        if (playerHitbox != null && playerHitbox.overlaps(hitbox) && currentDashes < maxDashes) {
            active = false;
            respawnTimer = RESPAWN_DELAY;
            justCollected = true;
            return true;
        }
        return false;
    }

    public void reset() {
        active = true;
        respawnTimer = 0f;
        justCollected = false;
        justRespawned = false;
    }

    public void render(SpriteBatch batch, PrologueArt art) {
        if (!active || art == null) return;
        int frame = ((int) (animTime * 4.0f)) % 2;
        Texture tex = art.getDashCrystalFrame(frame);
        if (tex == null) return;
        float bob = MathUtils.sin(animTime * 3.0f) * 0.15f;
        float w = 10.0f / 8.0f;
        float h = 12.0f / 8.0f;
        batch.setColor(Color.WHITE);
        batch.draw(tex, PrologueCamera.snapToPixel(x - w * 0.5f), PrologueCamera.snapToPixel(y - h * 0.5f + bob), w, h);
    }

    public boolean isActive() { return active; }
    public float getX() { return x; }
    public float getY() { return y; }
    public boolean consumeJustCollected() { boolean v = justCollected; justCollected = false; return v; }
    public boolean consumeJustRespawned() { boolean v = justRespawned; justRespawned = false; return v; }
}
