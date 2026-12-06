package com.Ruinfall.frontend.objects.Interactables;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.Ruinfall.frontend.world.BoxRoom;
import com.Ruinfall.frontend.objects.Collidable;
import com.Ruinfall.frontend.objects.bullets.Bullet;
import com.Ruinfall.frontend.objects.enemies.DragonSegment;
import com.Ruinfall.frontend.objects.enemies.FakeDragon;
import com.Ruinfall.frontend.objects.items.Item;
import com.Ruinfall.frontend.objects.items.ItemType;
import com.Ruinfall.frontend.states.SwingState;
import com.Ruinfall.frontend.systems.AssetManager;
import com.Ruinfall.frontend.systems.BulletManager;
import com.Ruinfall.frontend.systems.EntityFactory;
import com.Ruinfall.frontend.systems.GameEventBus;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

import java.util.List;

/**
 * Barrel — a heavy stationary explosive container anchored to its floor or platform slot.
 *
 * <p>Extends {@link Rock} with:
 * <ul>
 *   <li>Anchored drop-in-place physics (zero bounce, slide, or knockback drift)</li>
 *   <li>Higher durability (3 hits from player slashes, instant detonation on heavy impact)</li>
 *   <li>Visual crack states, hit-flash, and wood/metal spark feedback on non-lethal hits</li>
 *   <li>Drops 2 items cleanly in place on break</li>
 *   <li>Publishes {@link GameEventBus.GameEvent#BARREL_HIT} and {@link GameEventBus.GameEvent#BARREL_EXPLODED}</li>
 * </ul>
 */
public class Barrels extends Rock {
    private static final float HIT_FLASH_DURATION = 0.14f;
    private static final float HIT_SHAKE_DURATION = 0.10f;
    private static final float BREAK_ANIM_DURATION = 0.28f;
    public static final float MIN_RESPAWN_DELAY = 8.0f;
    public static final float MAX_RESPAWN_DELAY = 12.0f;
    public static final float STAGE2_MIN_RESPAWN_DELAY = 3.0f;
    public static final float STAGE2_MAX_RESPAWN_DELAY = 5.0f;

    private static final Color FLASH_BAND_COLOR = new Color(1.0f, 0.96f, 0.85f, 1.0f);
    private static final Color IRON_BAND_COLOR = new Color(0.22f, 0.24f, 0.28f, 1.0f);
    private static final Color EMBER_CRACK_COLOR = new Color(1.0f, 0.52f, 0.12f, 0.95f);
    private static final Color DARK_CRACK_COLOR = new Color(0.14f, 0.08f, 0.04f, 0.92f);

    private float initialX;
    private float initialY;
    private final int maxHealth = 3;
    private float explosionRadius = 4.5f;
    private int explosionDamage = 100;
    private boolean detonated = false;

    private float hitFlashTimer = 0f;
    private float hitShakeTimer = 0f;
    private float breakAnimTimer = -1f;
    private final Color prevBatchColor = new Color();
    private boolean respawnPending = false;
    private float respawnTimer = 0f;
    private float minRespawnDelay = MIN_RESPAWN_DELAY;
    private float maxRespawnDelay = MAX_RESPAWN_DELAY;
    private boolean bossStage = false;

    // ------------------------------------------------------------------ //
    //  Constructor
    // ------------------------------------------------------------------ //

    public Barrels(float x, float y) {
        this(x, y, false);
    }

    public Barrels(float x, float y, boolean bossStage) {
        super(x, y, 1.4f, 1.6f, 3,
              ItemType.BOMB,
              new Color(0.52f, 0.31f, 0.13f, 1f));  // warm wood brown
        this.initialX = x;
        this.initialY = y;
        this.bossStage = bossStage;
        this.knockbackVx = 0f;
        this.knockbackVy = 0f;
    }

    public void setBossStage(boolean bossStage) {
        this.bossStage = bossStage;
    }

    public boolean isBossStage() {
        return bossStage;
    }

    public void reset() {
        this.x = initialX;
        this.y = initialY;
        this.health = maxHealth;
        this.active = true;
        this.detonated = false;
        this.knockbackVx = 0f;
        this.knockbackVy = 0f;
        this.hitFlashTimer = 0f;
        this.hitShakeTimer = 0f;
        this.breakAnimTimer = -1f;
        this.respawnPending = false;
        this.respawnTimer = 0f;
        this.drops.clear();
    }

    /**
     * Ticks the post-destruction respawn timer (8s-12s).
     * Returns true once the barrel is ready to be placed at a fresh random anchor.
     */
    public boolean tickRespawn(float delta) {
        tickBreakAnim(delta);
        if (active || !respawnPending) {
            return false;
        }
        respawnTimer -= delta;
        return respawnTimer <= 0f;
    }

    public void tickBreakAnim(float delta) {
        if (breakAnimTimer >= 0f) {
            breakAnimTimer += delta;
            if (breakAnimTimer >= BREAK_ANIM_DURATION) {
                breakAnimTimer = -1f;
            }
        }
    }

    public boolean isPlayingBreakAnim() {
        return !active && breakAnimTimer >= 0f && breakAnimTimer < BREAK_ANIM_DURATION;
    }

    /**
     * Respawns the barrel at a new valid platform or floor anchor with a spawn-in VFX burst.
     */
    public void respawnAt(float newX, float newY) {
        this.initialX = newX;
        this.initialY = newY;
        reset();
        GameEventBus.getInstance().publish(
            GameEventBus.GameEvent.BARREL_RESPAWNED,
            new com.Ruinfall.frontend.visuals.EffectManager.PointPayload(newX + width * 0.5f, newY + height * 0.5f)
        );
    }

    public boolean isRespawnPending() {
        return respawnPending;
    }

    public float getRespawnTimer() {
        return respawnTimer;
    }

    public void setRespawnTimer(float seconds) {
        this.respawnTimer = Math.max(0f, seconds);
    }

    public void setRespawnDelayRange(float minDelay, float maxDelay) {
        this.minRespawnDelay = Math.max(0.5f, minDelay);
        this.maxRespawnDelay = Math.max(this.minRespawnDelay, maxDelay);
    }

    public float getMinRespawnDelay() {
        return minRespawnDelay;
    }

    public float getMaxRespawnDelay() {
        return maxRespawnDelay;
    }

    @Override
    public void update(float delta) {
        stateTime += delta;
        if (!active) {
            tickBreakAnim(delta);
            return;
        }

        // Keep barrel strictly anchored in place — no sliding, bouncing, or horizontal drift
        this.x = initialX;
        this.y = initialY;
        this.knockbackVx = 0f;
        this.knockbackVy = 0f;

        if (hitFlashTimer > 0f) {
            hitFlashTimer = Math.max(0f, hitFlashTimer - delta);
        }
        if (hitShakeTimer > 0f) {
            hitShakeTimer = Math.max(0f, hitShakeTimer - delta);
        }
    }

    @Override
    public void onSwingHit(SwingState.SwingDirection direction, int facingDir) {
        if (!active) return;
        // Barrels stay anchored in place and do not slide or bounce on player slashes
        this.knockbackVx = 0f;
        this.knockbackVy = 0f;
        takeHit(1);
    }

    /**
     * Heavy impact (falling stalactite or boss collision) detonates the barrel immediately.
     */
    public void onHeavyImpact() {
        if (!active) return;
        takeHit(Math.max(1, health));
    }

    @Override
    public void takeHit(int damage) {
        if (!active || damage <= 0) return;

        int previousHp = health;
        super.takeHit(damage);

        // Non-lethal hit: trigger hit-flash, micro-shake, and spark/splinter burst
        if (active && health > 0 && health < previousHp) {
            hitFlashTimer = HIT_FLASH_DURATION;
            hitShakeTimer = HIT_SHAKE_DURATION;
            GameEventBus.getInstance().publish(
                GameEventBus.GameEvent.BARREL_HIT,
                new BarrelHitPayload(x + width * 0.5f, y + height * 0.5f, health, maxHealth)
            );
        } else if (!active) {
            if (breakAnimTimer < 0f) {
                breakAnimTimer = 0f;
            }
            if (!respawnPending) {
                respawnPending = true;
                respawnTimer = MathUtils.random(minRespawnDelay, maxRespawnDelay);
            }
        }
    }

    @Override
    public void onCollision(Collidable other) {
        if (!active) return;

        if (other instanceof FakeDragon || other instanceof DragonSegment || other instanceof Stalactite) {
            onHeavyImpact();
            return;
        }
        super.onCollision(other);
    }

    /**
     * Returns visual crack stage:
     * 0 = intact (full HP), 1 = lightly cracked, 2 = heavily cracked / critical (1 hit left).
     */
    public int getDamageStage() {
        if (health >= maxHealth) return 0;
        if (health == 1) return 2;
        return 1;
    }

    public float getHitFlashTimer() {
        return hitFlashTimer;
    }

    public int getMaxHealth() {
        return maxHealth;
    }

    @Override
    public void render(SpriteBatch batch, Texture blockTexture) {
        if (batch == null) return;
        AssetManager assets = AssetManager.getInstance();
        if (!active) {
            if (isPlayingBreakAnim()) {
                Animation<TextureRegion> breakAnim = assets.getBarrelBreakAnimation();
                if (breakAnim != null) {
                    prevBatchColor.set(batch.getColor());
                    TextureRegion frame = breakAnim.getKeyFrame(breakAnimTimer, false);
                    float progress = breakAnimTimer / BREAK_ANIM_DURATION;
                    float alpha = progress > 0.70f ? MathUtils.clamp((1.0f - progress) / 0.30f, 0f, 1f) : 1.0f;
                    float drawW = width * 2.55f;
                    float drawH = height * 2.10f;
                    float drawX = initialX + (width - drawW) * 0.5f;
                    float drawY = initialY - 0.16f;
                    batch.setColor(1.0f, 0.92f, 0.85f, alpha);
                    batch.draw(frame, drawX, drawY, drawW, drawH);
                    batch.setColor(prevBatchColor);
                }
            }
            return;
        }

        float shakeX = hitShakeTimer > 0f ? MathUtils.sin(hitShakeTimer * 160f) * 0.06f : 0f;
        float drawX = x + shakeX;
        float drawY = y;
        int damageStage = getDamageStage();

        TextureRegion barrelReg = assets.getBarrelRegion(damageStage);
        if (barrelReg != null) {
            prevBatchColor.set(batch.getColor());
            float pulse = 0.5f + 0.5f * MathUtils.sin(stateTime * (damageStage == 2 ? 12.0f : 4.5f) + initialX);
            if (blockTexture != null) {
                float auraAlpha = damageStage == 2 ? (0.18f + 0.14f * pulse) : (0.10f + 0.06f * pulse);
                batch.setColor(1.0f, damageStage == 2 ? 0.38f : 0.48f, 0.14f, auraAlpha);
                batch.draw(blockTexture, drawX - 0.14f, drawY - 0.08f, width + 0.28f, height + 0.18f);
            }

            if (hitFlashTimer > 0f) {
                batch.setColor(1.0f, 0.94f, 0.72f, 1.0f);
            } else if (damageStage == 2) {
                batch.setColor(1.0f, 0.72f + 0.18f * pulse, 0.52f + 0.14f * pulse, 1.0f);
            } else {
                batch.setColor(Color.WHITE);
            }
            float spriteW = width * 1.12f;
            float spriteH = height * 1.12f;
            float sx = drawX + (width - spriteW) * 0.5f;
            batch.draw(barrelReg, sx, drawY, spriteW, spriteH);

            if (blockTexture != null) {
                batch.setColor(1.0f, damageStage == 2 ? 0.92f : 0.74f, 0.24f, 0.68f + 0.30f * pulse);
                batch.draw(blockTexture, drawX + width * 0.42f, drawY + height * 0.94f, width * 0.16f, 0.14f);
            }
            batch.setColor(prevBatchColor);
            return;
        }

        if (blockTexture == null) return;

        // 1. Base barrel body (warms slightly when heavily cracked, flashes bright white/gold on hit)
        if (hitFlashTimer > 0f) {
            batch.setColor(1.0f, 0.94f, 0.72f, 1.0f);
        } else if (damageStage == 2) {
            float emberPulse = 0.5f + 0.5f * MathUtils.sin(stateTime * 12.0f);
            batch.setColor(0.62f + 0.14f * emberPulse, 0.28f + 0.06f * emberPulse, 0.12f, 1.0f);
        } else if (damageStage == 1) {
            batch.setColor(0.55f, 0.30f, 0.13f, 1.0f);
        } else {
            batch.setColor(color);
        }
        batch.draw(blockTexture, drawX, drawY, width, height);

        // 2. Iron reinforcement bands (top & bottom hoops)
        batch.setColor(hitFlashTimer > 0f ? FLASH_BAND_COLOR : IRON_BAND_COLOR);
        float bandH = height * 0.11f;
        batch.draw(blockTexture, drawX - 0.03f, drawY + height * 0.16f, width + 0.06f, bandH);
        batch.draw(blockTexture, drawX - 0.03f, drawY + height * 0.73f, width + 0.06f, bandH);

        // 3. Visual crack overlays based on damage stage
        if (damageStage >= 1) {
            batch.setColor(damageStage == 2 ? EMBER_CRACK_COLOR : DARK_CRACK_COLOR);

            // Primary diagonal crack across center
            drawCrackLine(batch, blockTexture, drawX + width * 0.25f, drawY + height * 0.72f, width * 0.48f, 0.07f, -38f);
            drawCrackLine(batch, blockTexture, drawX + width * 0.52f, drawY + height * 0.45f, width * 0.34f, 0.06f, 28f);

            if (damageStage >= 2) {
                // Secondary deep fracture lines + hot inner seam
                drawCrackLine(batch, blockTexture, drawX + width * 0.22f, drawY + height * 0.30f, width * 0.54f, 0.075f, 34f);
                drawCrackLine(batch, blockTexture, drawX + width * 0.44f, drawY + height * 0.58f, width * 0.38f, 0.065f, -62f);

                float glow = 0.55f + 0.45f * MathUtils.sin(stateTime * 14.0f);
                batch.setColor(1.0f, 0.85f, 0.30f, 0.75f * glow);
                drawCrackLine(batch, blockTexture, drawX + width * 0.34f, drawY + height * 0.56f, width * 0.36f, 0.045f, -38f);
            }
        }

        batch.setColor(Color.WHITE);
    }

    private static void drawCrackLine(
        SpriteBatch batch,
        Texture tex,
        float startX,
        float startY,
        float length,
        float thickness,
        float angleDeg
    ) {
        batch.draw(
            tex,
            startX,
            startY,
            0f,
            thickness * 0.5f,
            length,
            thickness,
            1f, 1f,
            angleDeg,
            0, 0,
            tex.getWidth(),
            tex.getHeight(),
            false, false
        );
    }

    /**
     * Applies AoE damage to nearby FakeDragon hitboxes and knocks back nearby enemy projectiles.
     */
    public void detonate(FakeDragon boss, BulletManager bulletManager) {
        if (detonated) {
            return;
        }
        detonated = true;

        float cx = x + width * 0.5f;
        float cy = y + height * 0.5f;
        float radiusSq = explosionRadius * explosionRadius;

        if (boss != null && boss.isActive() && boss.isAlive()) {
            Rectangle broad = boss.getBroadPhaseBounds();
            if (broad != null) {
                float nearestX = MathUtils.clamp(cx, broad.x, broad.x + broad.width);
                float nearestY = MathUtils.clamp(cy, broad.y, broad.y + broad.height);
                float bdx = nearestX - cx;
                float bdy = nearestY - cy;
                if (bdx * bdx + bdy * bdy <= radiusSq) {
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
                            break;
                        }
                    }
                }
            }
            boss.accelerateStage3Phase(0.75f);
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
    }

    public boolean hasDetonated() {
        return detonated;
    }

    public float getExplosionRadius() {
        return explosionRadius;
    }

    public int getExplosionDamage() {
        return explosionDamage;
    }

    // ------------------------------------------------------------------ //
    //  Drops — 2 items
    // ------------------------------------------------------------------ //

    /**
     * Rolls the secondary barrel pickup drop. In the FakeDragon boss stage, LIFE (60%) and
     * SHIELD (35%) probabilities are boosted so players can sustain multi-phase bullet patterns.
     */
    public static ItemType rollDrop(boolean bossStage, double roll) {
        if (bossStage) {
            if (roll < 0.60) return ItemType.LIFE;
            if (roll < 0.95) return ItemType.SHIELD;
            return ItemType.BOMB;
        }
        if (roll < 0.45) return ItemType.LIFE;
        if (roll < 0.70) return ItemType.SHIELD;
        return ItemType.BOMB;
    }

    @Override
    protected void spawnDrops() {
        drops.clear();

        // Spawn drops cleanly in place at the barrel's anchor coordinates using safe drop placement
        Vector2 dropPos = resolveSafeDropPosition(
            initialX + width * 0.55f,
            initialY + BoxRoom.ITEM_SURFACE_CLEARANCE,
            0.6f, 0.6f
        );

        ItemType item = rollDrop(bossStage, Math.random());
        Item itemDrop = EntityFactory.createItem(dropPos.x, dropPos.y, item);
        drops.add(itemDrop);

        // Notify: barrel exploded (visual effect hook)
        GameEventBus.getInstance().publish(
                GameEventBus.GameEvent.BARREL_EXPLODED,
                new BarrelExplosionPayload(drops, initialX, initialY));

        System.out.println("[Barrel] EXPLODED — dropped BOMB + " + item
                + " at (" + dropPos.x + ", " + dropPos.y + ")");
    }

    // ------------------------------------------------------------------ //
    //  Payloads
    // ------------------------------------------------------------------ //

    public static class BarrelHitPayload {
        public final float x, y;
        public final int remainingHp;
        public final int maxHp;

        public BarrelHitPayload(float x, float y, int remainingHp, int maxHp) {
            this.x = x;
            this.y = y;
            this.remainingHp = remainingHp;
            this.maxHp = maxHp;
        }
    }

    public static class BarrelExplosionPayload {
        public final List<Item> items;
        public final float x, y;

        public BarrelExplosionPayload(List<Item> items, float x, float y) {
            this.items = items;
            this.x     = x;
            this.y     = y;
        }
    }
}
