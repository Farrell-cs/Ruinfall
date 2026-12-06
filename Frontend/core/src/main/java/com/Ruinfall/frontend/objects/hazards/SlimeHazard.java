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
    private List<SpikeHazard> spikeHazards;
    private List<LavaHazard> lavaHazards;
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

    public void setHazardLists(List<SpikeHazard> spikes, List<LavaHazard> lavas) {
        this.spikeHazards = spikes;
        this.lavaHazards = lavas;
    }

    public void setSpikeHazards(List<SpikeHazard> spikes) {
        this.spikeHazards = spikes;
    }

    public void setLavaHazards(List<LavaHazard> lavas) {
        this.lavaHazards = lavas;
    }

    private boolean overlapsHazardAt(float left, float bottom, float right, float top) {
        if (spikeHazards != null) {
            for (int i = 0, n = spikeHazards.size(); i < n; i++) {
                SpikeHazard s = spikeHazards.get(i);
                if (s == null || !s.isActive()) continue;
                if (right > s.getX() - 0.10f && left < s.getX() + s.getWidth() + 0.10f
                    && top > s.getY() - 0.15f && bottom < s.getY() + s.getHeight() + 0.15f) {
                    return true;
                }
            }
        }
        if (lavaHazards != null) {
            for (int i = 0, n = lavaHazards.size(); i < n; i++) {
                LavaHazard l = lavaHazards.get(i);
                if (l == null || !l.isActive()) continue;
                if (right > l.getX() - 0.10f && left < l.getX() + l.getWidth() + 0.10f
                    && top > l.getY() - 0.15f && bottom < l.getY() + l.getHeight() + 0.15f) {
                    return true;
                }
            }
        }
        return false;
    }

    private void fizzleAndDestroy(float fx, float fy) {
        EffectManager.getInstance().onSlimeFizzle(fx, fy);
        destroy();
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

            if (overlapsHazardAt(x, Math.min(prevY, nextY), x + width, prevY + height)) {
                fizzleAndDestroy(centerX, nextY);
                return;
            }

            float landingY = Float.NEGATIVE_INFINITY;
            Rectangle landingSurface = null;

            if (solids != null) {
                for (int i = 0, n = solids.size(); i < n; i++) {
                    ISolid solid = solids.get(i);
                    if (solid == null) continue;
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
            } else if ((solids == null || solids.isEmpty()) && nextY <= 0f) {
                landOnSurface(0f, null);
            } else {
                y = nextY;
            }
        } else {
            landedAge += delta;
        }
    }

    private void landOnSurface(float surfaceY, Rectangle surfaceBounds) {
        float centerX = x + width * 0.5f;
        if (overlapsHazardAt(centerX - 0.18f, surfaceY - 0.15f, centerX + 0.18f, surfaceY + PUDDLE_HEIGHT + 0.15f)) {
            fizzleAndDestroy(centerX, surfaceY);
            return;
        }

        float targetW = PUDDLE_WIDTH;
        float finalX = centerX - targetW * 0.5f;

        if (surfaceBounds != null) {
            float minAllowedX = surfaceBounds.x + 0.12f;
            float maxAllowedX = surfaceBounds.x + surfaceBounds.width - 0.12f;

            if (solids != null) {
                for (int i = 0, n = solids.size(); i < n; i++) {
                    ISolid solid = solids.get(i);
                    if (solid == null || solid.isOneWay()) continue;
                    Rectangle sb = solid.getBounds();
                    if (sb == surfaceBounds) continue;
                    // Check neighboring vertical walls / stepped plateaus rising above this landing surface
                    if (sb.y < surfaceY + PUDDLE_HEIGHT + 0.05f && sb.y + sb.height > surfaceY + 0.05f) {
                        if (centerX >= sb.x && centerX <= sb.x + sb.width) {
                            fizzleAndDestroy(centerX, surfaceY);
                            return;
                        }
                        if (sb.x + sb.width <= centerX + 0.01f) {
                            minAllowedX = Math.max(minAllowedX, sb.x + sb.width + 0.08f);
                        } else if (sb.x >= centerX - 0.01f) {
                            maxAllowedX = Math.min(maxAllowedX, sb.x - 0.08f);
                        }
                    }
                }
            }

            if (spikeHazards != null) {
                for (int i = 0, n = spikeHazards.size(); i < n; i++) {
                    SpikeHazard s = spikeHazards.get(i);
                    if (s == null || !s.isActive()) continue;
                    if (s.getY() < surfaceY + PUDDLE_HEIGHT + 0.35f && s.getY() + s.getHeight() > surfaceY - 0.55f) {
                        if (s.getX() + s.getWidth() <= centerX + 0.01f) {
                            minAllowedX = Math.max(minAllowedX, s.getX() + s.getWidth() + 0.15f);
                        } else if (s.getX() >= centerX - 0.01f) {
                            maxAllowedX = Math.min(maxAllowedX, s.getX() - 0.15f);
                        }
                    }
                }
            }

            if (lavaHazards != null) {
                for (int i = 0, n = lavaHazards.size(); i < n; i++) {
                    LavaHazard l = lavaHazards.get(i);
                    if (l == null || !l.isActive()) continue;
                    if (l.getY() < surfaceY + PUDDLE_HEIGHT + 0.35f && l.getY() + l.getHeight() > surfaceY - 0.55f) {
                        if (l.getX() + l.getWidth() <= centerX + 0.01f) {
                            minAllowedX = Math.max(minAllowedX, l.getX() + l.getWidth() + 0.15f);
                        } else if (l.getX() >= centerX - 0.01f) {
                            maxAllowedX = Math.min(maxAllowedX, l.getX() - 0.15f);
                        }
                    }
                }
            }

            float availW = maxAllowedX - minAllowedX;
            if (availW < 0.85f) {
                fizzleAndDestroy(centerX, surfaceY);
                return;
            }
            targetW = Math.min(PUDDLE_WIDTH, availW);
            finalX = MathUtils.clamp(centerX - targetW * 0.5f, minAllowedX, maxAllowedX - targetW);
        }

        landed = true;
        landedAge = 0f;
        vy = 0f;
        this.width = targetW;
        this.height = PUDDLE_HEIGHT;
        this.x = finalX;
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
