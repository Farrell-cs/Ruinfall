package com.Ruinfall.frontend.objects.hazards;

import com.Ruinfall.frontend.PlayerController;
import com.Ruinfall.frontend.objects.Collidable;
import com.Ruinfall.frontend.objects.GameObject;
import com.Ruinfall.frontend.systems.GameEventBus;
import com.Ruinfall.frontend.visuals.EffectManager;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;

/**
 * Animated molten Lava Pit hazard ignited during Stage 3 Volcanic Awakening.
 * Replaces floor spikes in boss arena pits and instantly kills the player on contact.
 */
public class LavaHazard extends GameObject implements Collidable {
    private final Color prevBatchColor = new Color();

    public LavaHazard(float x, float y, float width, float height) {
        super(x, y, Math.max(0.5f, width), Math.max(0.25f, height), 0f, new Color(1.0f, 0.34f, 0.08f, 1.0f));
    }

    @Override
    public Rectangle getCoreHitbox() {
        // Forgiving inset on X and top molten surface so skimming above bubbles feels fair
        float insetX = Math.min(0.16f, width * 0.16f);
        float insetTopY = Math.min(0.18f, height * 0.20f);
        cachedCoreHitbox.set(
            x + insetX,
            y,
            Math.max(0.2f, width - insetX * 2f),
            Math.max(0.15f, height - insetTopY)
        );
        return cachedCoreHitbox;
    }

    public boolean overlaps(PlayerController player) {
        if (!active || player == null || !player.isAlive()) {
            return false;
        }
        return getCoreHitbox().overlaps(player.getCoreHitbox());
    }

    @Override
    public void onCollision(Collidable other) {
        if (!active) return;
        if (other instanceof PlayerController player) {
            applyTo(player);
        }
    }

    /**
     * Lava pits are instantly lethal on touch.
     */
    public boolean applyTo(PlayerController player) {
        if (!active || player == null || !player.isAlive()) {
            return false;
        }
        player.die();
        float hitX = player.getPosition().x;
        float hitY = y + height * 0.7f;
        GameEventBus.getInstance().publish(
            GameEventBus.GameEvent.PLAYER_HIT_LAVA,
            new EffectManager.PointPayload(hitX, hitY)
        );
        return true;
    }

    public boolean isPogoable() {
        return false;
    }

    public void render(SpriteBatch batch, Texture blockTexture) {
        if (batch == null || blockTexture == null || !active) {
            return;
        }
        prevBatchColor.set(batch.getColor());
        float pulse = 0.5f + 0.5f * MathUtils.sin(stateTime * 6.5f + x * 0.4f);

        // Deep molten crimson body
        batch.setColor(0.78f, 0.14f, 0.04f, 0.98f);
        batch.draw(blockTexture, x, y, width, height);

        // Undulating bright magma surface ribbon & bubbles
        int segs = Math.max(6, Math.round(width / 0.48f));
        float segW = width / segs;
        for (int i = 0; i < segs; i++) {
            float sx = x + i * segW;
            float wave = MathUtils.sin(stateTime * 7.5f + i * 0.9f);
            float crustH = height * (0.28f + 0.08f * wave);
            batch.setColor(1.0f, 0.46f + 0.24f * (wave * 0.5f + 0.5f), 0.10f, 0.98f);
            batch.draw(blockTexture, sx, y + height - crustH, segW + 0.02f, crustH);

            // Animated rising magma bubbles
            float bubbleCycle = ((stateTime * 1.35f + i * 0.37f) % 1.0f);
            if (bubbleCycle < 0.75f) {
                float bSize = MathUtils.lerp(0.10f, 0.26f, bubbleCycle / 0.75f);
                float by = y + height * 0.52f + bubbleCycle * (height * 0.65f);
                batch.setColor(1.0f, 0.84f, 0.32f, 0.92f * (1.0f - bubbleCycle * 0.8f));
                batch.draw(blockTexture, sx + segW * 0.35f, by, bSize, bSize);
            }
        }

        // Additive molten heat glow above surface
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
        batch.setColor(1.0f, 0.38f, 0.08f, 0.22f + 0.14f * pulse);
        batch.draw(blockTexture, x - 0.15f, y + height * 0.65f, width + 0.30f, height * 0.85f);
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        batch.setColor(prevBatchColor);
    }
}
