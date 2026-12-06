package com.Ruinfall.frontend.objects.hazards;

import com.Ruinfall.frontend.PlayerController;
import com.Ruinfall.frontend.objects.Collidable;
import com.Ruinfall.frontend.objects.GameObject;
import com.Ruinfall.frontend.systems.AssetManager;
import com.Ruinfall.frontend.systems.GameEventBus;
import com.Ruinfall.frontend.visuals.EffectManager;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;

/**
 * Static spike strip hazard placed along arena floor sections and platform edges/undersides.
 * Deals contact damage + knockback + i-frames to the player, while WormBoss passes through unaffected.
 */
public class SpikeHazard extends GameObject {
    public enum Orientation {
        UP,
        DOWN,
        LEFT,
        RIGHT
    }

    private final Orientation orientation;
    private final int contactDamage;
    private final float invulnerabilityDuration = 0.85f;
    private final float knockbackSpeedX = 9.0f;
    private final float knockbackSpeedY = 11.5f;
    private final Color prevBatchColor = new Color();

    public SpikeHazard(float x, float y, float width, float height, Orientation orientation) {
        this(x, y, width, height, orientation, 1);
    }

    public SpikeHazard(float x, float y, float width, float height, Orientation orientation, int contactDamage) {
        super(x, y, width, height, 0f, new Color(0.78f, 0.20f, 0.24f, 1.0f));
        this.orientation = orientation != null ? orientation : Orientation.UP;
        this.contactDamage = Math.max(1, contactDamage);
    }

    @Override
    public Rectangle getCoreHitbox() {
        // Forgiving ~18-20% inset so near-misses on spike tips feel heroic instead of cheap
        float insetX = Math.min(0.18f, width * 0.18f);
        float insetY = Math.min(0.16f, height * 0.20f);
        switch (orientation) {
            case DOWN -> cachedCoreHitbox.set(
                x + insetX,
                y + insetY,
                Math.max(0.1f, width - insetX * 2f),
                Math.max(0.1f, height - insetY)
            );
            case LEFT -> cachedCoreHitbox.set(
                x + insetX,
                y + insetY * 0.5f,
                Math.max(0.1f, width - insetX),
                Math.max(0.1f, height - insetY)
            );
            case RIGHT -> cachedCoreHitbox.set(
                x,
                y + insetY * 0.5f,
                Math.max(0.1f, width - insetX),
                Math.max(0.1f, height - insetY)
            );
            case UP -> cachedCoreHitbox.set(
                x + insetX,
                y,
                Math.max(0.1f, width - insetX * 2f),
                Math.max(0.1f, height - insetY)
            );
        }
        return cachedCoreHitbox;
    }

    public boolean overlaps(PlayerController player) {
        if (!active || player == null) {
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
        // WormBoss / WormSegment intentionally pass through spikes unaffected
    }

    public boolean applyTo(PlayerController player) {
        if (!active || player == null || player.isInvulnerable()) {
            return false;
        }

        player.takeDamage(contactDamage);
        player.triggerInvulnerability(invulnerabilityDuration);

        float spikeCenterX = x + width * 0.5f;
        float playerX = player.getPosition().x;
        int pushDir = switch (orientation) {
            case LEFT -> -1;
            case RIGHT -> 1;
            default -> (playerX >= spikeCenterX) ? 1 : -1;
        };

        float knockVy = (orientation == Orientation.DOWN) ? -4.5f : knockbackSpeedY;
        player.setVelocity(pushDir * knockbackSpeedX, knockVy);
        player.forceMoveX(pushDir, 0.14f);
        player.cancelVarJump();

        float hitX = playerX;
        float hitY = player.getPosition().y + player.getStats().normalColliderSize.y * 0.4f;
        GameEventBus.getInstance().publish(
            GameEventBus.GameEvent.PLAYER_HIT_SPIKES,
            new EffectManager.PointPayload(hitX, hitY)
        );
        return true;
    }

    public void render(SpriteBatch batch, Texture blockTexture) {
        if (batch == null || !active) return;

        prevBatchColor.set(batch.getColor());
        TextureRegion[] variants = AssetManager.getInstance().getSpikeRegions(orientation);
        if (variants != null && variants.length > 0) {
            batch.setColor(Color.WHITE);
            if (orientation == Orientation.LEFT || orientation == Orientation.RIGHT) {
                int count = Math.max(1, Math.round(height / Math.max(0.35f, width * 0.9f)));
                float cellH = height / count;
                for (int i = 0; i < count; i++) {
                    batch.draw(variants[i % variants.length], x, y + i * cellH, width, cellH);
                }
            } else {
                int count = Math.max(1, Math.round(width / Math.max(0.35f, height * 0.9f)));
                float cellW = width / count;
                for (int i = 0; i < count; i++) {
                    batch.draw(variants[i % variants.length], x + i * cellW, y, cellW, height);
                }
            }
            batch.setColor(prevBatchColor);
            return;
        }

        if (blockTexture == null) {
            batch.setColor(prevBatchColor);
            return;
        }
        float baseH = height * 0.24f;
        float toothH = height - baseH;
        float baseY = (orientation == Orientation.UP) ? y : (y + height - baseH);

        // Dark iron base strip
        batch.setColor(0.16f, 0.18f, 0.24f, 1.0f);
        batch.draw(blockTexture, x, baseY, width, baseH);

        // Stepped metallic-crimson spike teeth
        int toothCount = Math.max(2, Math.round(width / 0.35f));
        float cellW = width / toothCount;
        for (int i = 0; i < toothCount; i++) {
            float tx = x + i * cellW;
            float wideW = cellW * 0.72f;
            float tipW = cellW * 0.32f;
            float wideH = toothH * 0.55f;
            float tipH = toothH * 0.45f;

            if (orientation == Orientation.UP) {
                float startY = y + baseH;
                batch.setColor(0.58f, 0.18f, 0.22f, 1.0f);
                batch.draw(blockTexture, tx + (cellW - wideW) * 0.5f, startY, wideW, wideH);
                batch.setColor(0.92f, 0.30f, 0.32f, 1.0f);
                batch.draw(blockTexture, tx + (cellW - tipW) * 0.5f, startY + wideH, tipW, tipH);
            } else {
                float topStart = y + height - baseH;
                batch.setColor(0.58f, 0.18f, 0.22f, 1.0f);
                batch.draw(blockTexture, tx + (cellW - wideW) * 0.5f, topStart - wideH, wideW, wideH);
                batch.setColor(0.92f, 0.30f, 0.32f, 1.0f);
                batch.draw(blockTexture, tx + (cellW - tipW) * 0.5f, topStart - wideH - tipH, tipW, tipH);
            }
        }

        batch.setColor(prevBatchColor);
    }

    public Orientation getOrientation() {
        return orientation;
    }

    public boolean isPogoable() {
        return true;
    }

    public int getContactDamage() {
        return contactDamage;
    }
}
