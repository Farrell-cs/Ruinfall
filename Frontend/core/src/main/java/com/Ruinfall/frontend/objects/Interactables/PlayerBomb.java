package com.Ruinfall.frontend.objects.Interactables;

import com.Ruinfall.frontend.core.ISolid;
import com.Ruinfall.frontend.objects.Collidable;
import com.Ruinfall.frontend.objects.GameObject;
import com.Ruinfall.frontend.objects.bullets.Bullet;
import com.Ruinfall.frontend.objects.enemies.DragonSegment;
import com.Ruinfall.frontend.objects.enemies.FakeDragon;
import com.Ruinfall.frontend.systems.AssetManager;
import com.Ruinfall.frontend.systems.BulletManager;
import com.Ruinfall.frontend.systems.GameEventBus;
import com.Ruinfall.frontend.visuals.EffectManager;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;

import java.util.List;

/**
 * Player-dropped explosive bomb with gravity, platform/floor settling,
 * accelerating fuse flash + tick sparks, and direct-contact or timed AoE detonation.
 */
public class PlayerBomb extends GameObject {
    public static final float DEFAULT_FUSE_DURATION = 1.65f;
    public static final float DEFAULT_EXPLOSION_RADIUS = 4.2f;
    public static final int DEFAULT_EXPLOSION_DAMAGE = 45;

    private static final Color FUSE_IDLE_COLOR = new Color(1.0f, 0.35f, 0.10f, 1.0f);
    private static final Color FLASH_RED_COLOR = new Color(1.0f, 0.24f, 0.14f, 1.0f);

    private final Color prevBatchColor = new Color();
    private float vx;
    private float vy;
    private final float gravity = 28.0f;
    private float fuseTimer;
    private final float fuseDuration;
    private final float explosionRadius;
    private final int explosionDamage;
    private boolean detonated = false;
    private boolean grounded = false;
    private float sparkTimer = 0f;
    private List<? extends ISolid> solids;

    public PlayerBomb(float x, float y, float initialVx, float initialVy) {
        this(x, y, initialVx, initialVy, DEFAULT_FUSE_DURATION, DEFAULT_EXPLOSION_RADIUS, DEFAULT_EXPLOSION_DAMAGE);
    }

    public PlayerBomb(
        float x,
        float y,
        float initialVx,
        float initialVy,
        float fuseDuration,
        float explosionRadius,
        int explosionDamage
    ) {
        super(x, y, 0.68f, 0.68f, 0f, new Color(0.18f, 0.22f, 0.28f, 1.0f));
        this.vx = MathUtils.clamp(initialVx, -7.5f, 7.5f);
        this.vy = Math.max(-12.0f, initialVy);
        this.fuseDuration = Math.max(0.4f, fuseDuration);
        this.fuseTimer = this.fuseDuration;
        this.explosionRadius = Math.max(1.0f, explosionRadius);
        this.explosionDamage = Math.max(1, explosionDamage);
    }

    public void setSolids(List<? extends ISolid> solids) {
        this.solids = solids;
    }

    @Override
    public void update(float delta) {
        super.update(delta);
        if (!active || detonated) {
            return;
        }

        // 1. Physics integration & platform/floor settling
        if (!grounded) {
            vy -= gravity * delta;
        }

        float nextX = x + vx * delta;
        float prevY = y;
        float nextY = y + vy * delta;

        if (solids != null) {
            for (ISolid solid : solids) {
                Rectangle sb = solid.getBounds();
                if (!solid.isOneWay()) {
                    // Wall clamping
                    if (nextY + height > sb.y + 0.05f && nextY < sb.y + sb.height - 0.05f) {
                        if (nextX < sb.x + sb.width && x >= sb.x + sb.width) {
                            nextX = sb.x + sb.width;
                            vx = 0f;
                        } else if (nextX + width > sb.x && x + width <= sb.x) {
                            nextX = sb.x - width;
                            vx = 0f;
                        }
                    }
                    // Floor / ceiling landing
                    if (nextX + width > sb.x + 0.02f && nextX < sb.x + sb.width - 0.02f) {
                        if (vy <= 0f && prevY >= sb.y + sb.height - 0.08f && nextY <= sb.y + sb.height) {
                            nextY = sb.y + sb.height;
                            vy = 0f;
                            grounded = true;
                        } else if (vy > 0f && prevY + height <= sb.y + 0.08f && nextY + height >= sb.y) {
                            nextY = sb.y - height;
                            vy = 0f;
                        }
                    }
                } else {
                    // One-way platform landing from above
                    if (vy <= 0f
                        && nextX + width > sb.x + 0.02f
                        && nextX < sb.x + sb.width - 0.02f
                        && prevY >= sb.y + sb.height - 0.08f
                        && nextY <= sb.y + sb.height) {
                        nextY = sb.y + sb.height;
                        vy = 0f;
                        grounded = true;
                    }
                }
            }
        } else if (nextY <= 0f) {
            nextY = 0f;
            vy = 0f;
            grounded = true;
        }

        x = nextX;
        y = nextY;

        if (grounded) {
            vx *= (float) Math.pow(0.02, delta);
            if (Math.abs(vx) < 0.05f) {
                vx = 0f;
            }
        } else {
            vx *= (float) Math.pow(0.4, delta);
        }

        // 2. Fuse countdown + periodic spark ticks
        fuseTimer -= delta;
        sparkTimer -= delta;
        if (sparkTimer <= 0f) {
            float progress = getFuseProgress();
            sparkTimer = MathUtils.lerp(0.14f, 0.045f, progress);
            EffectManager.getInstance().onBombFuseTick(x + width * 0.5f, y + height + 0.06f, progress);
        }

        if (fuseTimer <= 0f) {
            fuseTimer = 0f;
            // Ready for detonation in Main loop (or call detonate directly)
        }
    }

    public boolean isReadyToDetonate() {
        return active && !detonated && fuseTimer <= 0f;
    }

    @Override
    public void onCollision(Collidable other) {
        if (!active || detonated) return;
        if (other instanceof FakeDragon || other instanceof DragonSegment) {
            fuseTimer = 0f;
        }
    }

    /**
     * Explodes the bomb: deals AoE damage to FakeDragon, cracks/detonates nearby barrels,
     * knocks back enemy projectiles, and never harms the player.
     */
    public void detonate(FakeDragon boss, List<Rock> breakables, BulletManager bulletManager) {
        if (detonated) {
            return;
        }
        detonated = true;
        active = false;

        float cx = x + width * 0.5f;
        float cy = y + height * 0.5f;
        float radiusSq = explosionRadius * explosionRadius;

        boolean triggeredTransition = false;
        if (boss != null && boss.isActive() && boss.isAlive()) {
            boolean wasInTransition = boss.isInBossTransition();
            List<Rectangle> bossBoxes = boss.getActiveHitboxes();
            for (int i = 0; i < bossBoxes.size(); i++) {
                Rectangle box = bossBoxes.get(i);
                float bx = box.x + box.width * 0.5f;
                float by = box.y + box.height * 0.5f;
                float dx = bx - cx;
                float dy = by - cy;
                if (dx * dx + dy * dy <= radiusSq) {
                    float dist = (float) Math.sqrt(Math.max(0.0001f, dx * dx + dy * dy));
                    boss.takeDamage(explosionDamage, FakeDragon.DamageSource.EXPLOSION, bx, by, dx / dist, dy / dist);
                    triggeredTransition = !wasInTransition && boss.isInBossTransition();
                    break;
                }
            }
        }

        if (breakables != null && !triggeredTransition) {
            for (int i = 0; i < breakables.size(); i++) {
                Rock r = breakables.get(i);
                if (!r.isActive()) continue;
                float rx = r.getX() + r.getWidth() * 0.5f;
                float ry = r.getY() + r.getHeight() * 0.5f;
                float dx = rx - cx;
                float dy = ry - cy;
                if (dx * dx + dy * dy <= radiusSq) {
                    if (r instanceof Barrels barrel) {
                        barrel.onHeavyImpact();
                    } else {
                        r.takeHit(2);
                    }
                }
            }
        }

        if (bulletManager != null) {
            List<Bullet> activeBullets = bulletManager.getActiveBullets();
            for (int i = 0; i < activeBullets.size(); i++) {
                Bullet b = activeBullets.get(i);
                if (b.isDestroyed() || b.getIsPlayerBullet()) continue;
                float bx = b.getX() + b.getWidth() * 0.5f;
                float by = b.getY() + b.getHeight() * 0.5f;
                float dx = bx - cx;
                float dy = by - cy;
                float distSq = dx * dx + dy * dy;
                if (distSq <= radiusSq) {
                    float dist = (float) Math.sqrt(Math.max(0.0001f, distSq));
                    float speed = Math.max(12.0f, (float) Math.hypot(b.getVx(), b.getVy()) * 1.4f);
                    b.setVx((dx / dist) * speed);
                    b.setVy((dy / dist) * speed);
                }
            }
        }

        GameEventBus.getInstance().publish(
            GameEventBus.GameEvent.PLAYER_BOMB_EXPLODED,
            new BombExplosionPayload(cx, cy, explosionRadius)
        );
    }

    public void render(SpriteBatch batch, Texture blockTexture) {
        if (batch == null || !active || detonated) return;

        prevBatchColor.set(batch.getColor());
        float progress = getFuseProgress();
        float blinkFreq = MathUtils.lerp(7.0f, 30.0f, progress);
        boolean flashOn = MathUtils.sin(stateTime * blinkFreq) > 0f;

        AssetManager assets = AssetManager.getInstance();
        TextureRegion bombReg = assets.getItemRegion("item_bomb");
        if (bombReg != null) {
            float scale = 1.0f + (flashOn ? 0.12f * progress : 0f);
            float drawW = width * 1.18f * scale;
            float drawH = height * 1.18f * scale;
            float drawX = x + (width - drawW) * 0.5f;
            float drawY = y;

            batch.setColor(Color.WHITE);
            batch.draw(bombReg, drawX, drawY, drawW, drawH);

            TextureRegion bombWhite = assets.getItemRegion("item_bomb_white");
            if (flashOn && bombWhite != null) {
                boolean redFlash = ((int) (stateTime * blinkFreq * 0.5f)) % 2 == 0;
                float flashAlpha = 0.55f + 0.38f * progress;
                if (redFlash) {
                    batch.setColor(FLASH_RED_COLOR.r, FLASH_RED_COLOR.g, FLASH_RED_COLOR.b, flashAlpha);
                } else {
                    batch.setColor(1.0f, 1.0f, 1.0f, flashAlpha);
                }
                batch.draw(bombWhite, drawX, drawY, drawW, drawH);
            }

            batch.setColor(prevBatchColor);
            return;
        }

        if (blockTexture == null) {
            batch.setColor(prevBatchColor);
            return;
        }

        // Subtle pulse scale right before detonation
        float scale = 1.0f + (flashOn ? 0.08f * progress : 0f);
        float drawW = width * scale;
        float drawH = height * scale;
        float drawX = x + (width - drawW) * 0.5f;
        float drawY = y;

        // Outer casing
        if (flashOn) {
            batch.setColor(1.0f, 0.58f, 0.16f, 1.0f);
        } else {
            batch.setColor(0.18f, 0.22f, 0.30f, 1.0f);
        }
        batch.draw(blockTexture, drawX, drawY, drawW, drawH);

        // Glowing fuse core & top wick
        batch.setColor(flashOn ? Color.YELLOW : FUSE_IDLE_COLOR);
        float coreW = drawW * 0.44f;
        float coreH = drawH * 0.44f;
        batch.draw(blockTexture, drawX + (drawW - coreW) * 0.5f, drawY + (drawH - coreH) * 0.5f, coreW, coreH);
        batch.draw(blockTexture, drawX + drawW * 0.42f, drawY + drawH, drawW * 0.16f, 0.14f);

        batch.setColor(prevBatchColor);
    }

    public float getFuseProgress() {
        return MathUtils.clamp(1.0f - (fuseTimer / fuseDuration), 0f, 1f);
    }

    public float getFuseTimer() {
        return fuseTimer;
    }

    public boolean hasDetonated() {
        return detonated;
    }

    public boolean isGrounded() {
        return grounded;
    }

    public float getExplosionRadius() {
        return explosionRadius;
    }

    public int getExplosionDamage() {
        return explosionDamage;
    }

    public static final class BombExplosionPayload {
        public final float x;
        public final float y;
        public final float radius;

        public BombExplosionPayload(float x, float y, float radius) {
            this.x = x;
            this.y = y;
            this.radius = radius;
        }
    }
}
