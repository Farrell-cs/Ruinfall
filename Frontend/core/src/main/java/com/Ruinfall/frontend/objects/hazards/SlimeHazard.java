package com.Ruinfall.frontend.objects.hazards;

import com.Ruinfall.frontend.PlayerController;
import com.Ruinfall.frontend.core.ISolid;
import com.Ruinfall.frontend.objects.Collidable;
import com.Ruinfall.frontend.objects.GameObject;
import com.Ruinfall.frontend.systems.AssetManager;
import com.Ruinfall.frontend.visuals.EffectManager;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;

import java.util.List;

/**
 * Gravity-driven slime hazard dropped by FakeDragon during Stage 2.
 * Falls downward under gravity until landing on a SolidBlock floor/platform,
 * then flattens and expands into a wide, elongated slowing puddle that disables dashing.
 */
public class SlimeHazard extends GameObject {
    public static final float PUDDLE_WIDTH = 4.6f;
    public static final float PUDDLE_HEIGHT = 0.36f;

    private final float speedMultiplier;
    private final float maxLifetime;
    private float age;
    private float landedAge = 0f;

    private float vy = 0f;
    private final float gravity = 28.0f;
    private boolean landed = false;
    private List<? extends ISolid> solids;
    private final Color prevBatchColor = new Color();

    public SlimeHazard(float x, float y, float width, float height) {
        this(x, y, width, height, 0.45f, -1f);
    }

    public SlimeHazard(float x, float y, float width, float height, float speedMultiplier, float maxLifetime) {
        super(x, y, width, height, 0f, new Color(0.35f, 0.90f, 0.25f, 0.80f));
        this.speedMultiplier = Math.max(0.1f, Math.min(1.0f, speedMultiplier));
        this.maxLifetime = maxLifetime;
    }

    public void setSolids(List<? extends ISolid> solids) {
        this.solids = solids;
    }

    @Override
    public void update(float delta) {
        super.update(delta);
        if (!active) {
            return;
        }
        age += delta;
        if (maxLifetime > 0f && age >= maxLifetime) {
            destroy();
            return;
        }

        if (!landed) {
            float prevY = y;
            vy -= gravity * delta;
            float nextY = y + vy * delta;
            float centerX = x + width * 0.5f;

            float landingY = Float.NEGATIVE_INFINITY;
            Rectangle landingSurface = null;

            if (solids != null) {
                for (ISolid solid : solids) {
                    Rectangle sb = solid.getBounds();
                    float topY = sb.y + sb.height;
                    if (centerX >= sb.x && centerX <= sb.x + sb.width
                        && prevY >= topY - 0.15f && nextY <= topY) {
                        if (topY > landingY) {
                            landingY = topY;
                            landingSurface = sb;
                        }
                    }
                }
            }

            if (landingSurface != null) {
                landOnSurface(landingY, landingSurface);
            } else if (nextY <= 0f) {
                landOnSurface(0f, null);
            } else {
                y = nextY;
            }
        } else {
            landedAge += delta;
        }
    }

    private void landOnSurface(float surfaceY, Rectangle surfaceBounds) {
        landed = true;
        landedAge = 0f;
        vy = 0f;
        float centerX = x + width * 0.5f;
        float targetW = PUDDLE_WIDTH;
        if (surfaceBounds != null) {
            targetW = Math.min(PUDDLE_WIDTH, Math.max(1.4f, surfaceBounds.width - 0.3f));
        }
        this.width = targetW;
        this.height = PUDDLE_HEIGHT;
        float newX = centerX - this.width * 0.5f;
        if (surfaceBounds != null) {
            newX = Math.max(surfaceBounds.x + 0.1f, Math.min(newX, surfaceBounds.x + surfaceBounds.width - this.width - 0.1f));
        }
        this.x = newX;
        this.y = surfaceY;
        EffectManager.getInstance().onSlimeSplash(this.x + this.width * 0.5f, surfaceY);
    }

    public void render(SpriteBatch batch, Texture fallbackTexture) {
        if (!active || batch == null) return;
        prevBatchColor.set(batch.getColor());
        AssetManager assets = AssetManager.getInstance();

        if (!landed) {
            Animation<TextureRegion> blobAnim = assets.getAcidBlobAnimation();
            if (blobAnim != null) {
                TextureRegion frame = blobAnim.getKeyFrame(Math.max(0f, stateTime), true);
                if (frame != null) {
                    float cx = x + width * 0.5f;
                    float cy = y + height * 0.5f;
                    float drawW = Math.max(width * 1.15f, 0.95f);
                    float drawH = Math.max(height * 1.35f, 0.95f);
                    batch.setColor(Color.WHITE);
                    batch.draw(frame, cx - drawW * 0.5f, cy - drawH * 0.5f, drawW, drawH);
                    batch.setColor(prevBatchColor);
                    return;
                }
            }
        } else {
            Animation<TextureRegion> loopAnim = assets.getAcidPuddleAnimation();
            if (loopAnim != null) {
                Animation<TextureRegion> endAnim = assets.getAcidPuddleEndAnimation();
                TextureRegion frame;
                if (maxLifetime > 0f && endAnim != null && (maxLifetime - age) <= endAnim.getAnimationDuration()) {
                    float fadeTime = Math.max(0f, endAnim.getAnimationDuration() - Math.max(0f, maxLifetime - age));
                    frame = endAnim.getKeyFrame(fadeTime, false);
                } else {
                    frame = loopAnim.getKeyFrame(Math.max(0f, landedAge), true);
                }
                if (frame != null) {
                    if (fallbackTexture != null) {
                        batch.setColor(0.26f, 0.88f, 0.22f, 0.34f);
                        batch.draw(fallbackTexture, x + 0.08f, y, Math.max(0.2f, width - 0.16f), 0.14f);
                    }
                    float centerX = x + width * 0.5f;
                    float halfW = width * 0.5f;
                    float drawH = MathUtils.clamp(halfW / 2.5f, 0.68f, 0.94f);
                    float drawY = y - 0.04f;
                    batch.setColor(Color.WHITE);
                    // Draw mirrored halves from center outward so rounded acid core merges seamlessly at center
                    batch.draw(frame, centerX, drawY, -halfW, drawH);
                    batch.draw(frame, centerX, drawY, halfW, drawH);
                    batch.setColor(prevBatchColor);
                    return;
                }
            }
        }

        if (fallbackTexture != null) {
            batch.setColor(color);
            batch.draw(fallbackTexture, x, y, width, height);
        }
        batch.setColor(prevBatchColor);
    }

    public boolean isLanded() {
        return landed;
    }

    public boolean overlaps(Collidable other) {
        if (!active || other == null) {
            return false;
        }
        return getCoreHitbox().overlaps(other.getCoreHitbox());
    }

    @Override
    public void onCollision(Collidable other) {
        if (other instanceof PlayerController player) {
            applyTo(player);
        }
    }

    public void applyTo(PlayerController player) {
        if (player == null || player.isDashInvulnerable()) {
            return;
        }
        player.setMovementSpeedMultiplier(speedMultiplier);
        player.setCanDash(false);
    }

    public static void clearFrom(PlayerController player) {
        if (player == null) {
            return;
        }
        player.setMovementSpeedMultiplier(1.0f);
        player.setCanDash(true);
    }

    public float getSpeedMultiplier() {
        return speedMultiplier;
    }
}
