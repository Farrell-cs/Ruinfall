package com.Ruinfall.frontend.objects.enemies;

import com.Ruinfall.frontend.PlayerController;
import com.Ruinfall.frontend.objects.EntityShooter;
import com.Ruinfall.frontend.objects.bullets.Bullet;
import com.Ruinfall.frontend.objects.patterns.bulletStrategy.TrackingBulletMovement;
import com.Ruinfall.frontend.systems.AssetManager;
import com.Ruinfall.frontend.systems.BulletManager;
import com.Ruinfall.frontend.systems.GameEventBus;
import com.Ruinfall.frontend.visuals.EffectManager;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;

/**
 * Destructible floating Stage 2 & Stage 3 homing-spawner sphere (EntityShooter subclass).
 * Periodically emits pooled BulletType.TRACKING projectiles toward the player and
 * automatically dissipates with a pop particle burst once its 6.0s lifespan expires.
 */
public class HomingOrb extends EntityShooter {
    public static final float DEFAULT_LIFESPAN = 6.0f;
    public static final float DEFAULT_FIRE_INTERVAL = 2.4f;
    private static final Color CORE_GLOW_COLOR = new Color(1.0f, 0.86f, 1.0f, 0.95f);

    private final Color prevBatchColor = new Color();
    private final float anchorY;
    private final Rectangle arenaBounds;
    private boolean volcanic = false;
    private int hp = 2;
    private final int maxHp = 2;
    private float lifeTimer = DEFAULT_LIFESPAN;
    private float fireTimer = 1.0f;
    private float fireInterval = DEFAULT_FIRE_INTERVAL;
    private float hitFlashTimer = 0f;

    public HomingOrb(float x, float y, Rectangle arenaBounds) {
        super(x, y, 1.15f, 1.15f, 0f, new Color(0.86f, 0.24f, 0.88f, 1.0f));
        this.anchorY = y;
        this.arenaBounds = arenaBounds != null ? new Rectangle(arenaBounds) : null;
    }

    public void updateOrb(float delta, PlayerController player, BulletManager bulletManager) {
        if (!active) return;
        super.update(delta);

        lifeTimer -= delta;
        if (lifeTimer <= 0f) {
            lifeTimer = 0f;
            despawnWithPop(false);
            return;
        }

        // Gentle floating bob
        this.y = anchorY + MathUtils.sin(stateTime * 2.6f) * 0.35f;

        if (hitFlashTimer > 0f) {
            hitFlashTimer = Math.max(0f, hitFlashTimer - delta);
        }

        fireTimer -= delta;
        if (fireTimer <= 0f && bulletManager != null) {
            fireTimer = fireInterval;
            spawnTrackingProjectile(player, bulletManager);
        }
    }

    private void spawnTrackingProjectile(PlayerController player, BulletManager bulletManager) {
        float cx = x + width * 0.5f;
        float cy = y + height * 0.5f;
        float tx = player != null ? player.getPosition().x : cx;
        float ty = player != null ? (player.getPosition().y + 0.7f) : (cy - 4.0f);
        float angle = MathUtils.atan2(ty - cy, tx - cx);
        float speed = 9.5f;

        Bullet b = bulletManager.spawnTrackingBullet(
            cx - Bullet.DEFAULT_BULLET_SIZE * 0.5f,
            cy - Bullet.DEFAULT_BULLET_SIZE * 0.5f,
            MathUtils.cos(angle) * speed,
            MathUtils.sin(angle) * speed,
            1
        );
        if (b != null) {
            b.setSize(0.50f, 0.50f);
            b.setVisualStyle(volcanic ? Bullet.VisualStyle.FIRE_STAR : Bullet.VisualStyle.PURPLE_HOMING);
            b.setMovementPattern(new TrackingBulletMovement(player, speed, 2.6f, 4.2f, arenaBounds));
        }
    }

    public boolean takeDamage(int damage) {
        if (!active || damage <= 0) return false;
        hp = Math.max(0, hp - damage);
        hitFlashTimer = 0.12f;
        if (hp <= 0) {
            GameEventBus.getInstance().publish(
                GameEventBus.GameEvent.BOSS_HIT,
                new EffectManager.BossHitPayload(x + width * 0.5f, y + height * 0.5f, 0f, 1f, damage, true)
            );
            despawnWithPop(true);
            return true;
        }
        return false;
    }

    /**
     * Cleanly despawns this orb with a brief dissipate/pop particle effect.
     */
    public void despawnWithPop(boolean destroyedByPlayer) {
        if (!active) return;
        float cx = x + width * 0.5f;
        float cy = y + height * 0.5f;
        EffectManager.getInstance();
        GameEventBus.getInstance().publish(
            GameEventBus.GameEvent.HOMING_ORB_POPPED,
            new EffectManager.OrbPopPayload(cx, cy, destroyedByPlayer)
        );
        destroy();
    }

    public float getCenterX() {
        return x + width * 0.5f;
    }

    public float getCenterY() {
        return y + height * 0.5f;
    }

    public boolean isVolcanic() {
        return volcanic;
    }

    public void setVolcanic(boolean volcanic) {
        this.volcanic = volcanic;
    }

    public void render(SpriteBatch batch, Texture blockTexture) {
        if (!active || batch == null) return;
        prevBatchColor.set(batch.getColor());
        float pulseSpeed = lifeTimer < 1.2f ? 14.0f : 6.0f;
        float pulse = 0.5f + 0.5f * MathUtils.sin(stateTime * pulseSpeed);
        float fadeScale = lifeTimer < 0.35f ? MathUtils.clamp(lifeTimer / 0.35f, 0.25f, 1.0f) : 1.0f;
        float cx = x + width * 0.5f;
        float cy = y + height * 0.5f;
        float drawW = width * fadeScale;
        float drawH = height * fadeScale;

        AssetManager assets = AssetManager.getInstance();
        if (assets.hasBulletSprites()) {
            Animation<TextureRegion> ringAnim = assets.getBulletAnimation(volcanic ? "bullet_fire_ring" : "bullet_purple_ring");
            Animation<TextureRegion> vortexAnim = assets.getBulletAnimation(volcanic ? "bullet_fire_vortex" : "bullet_purple_vortex");
            Animation<TextureRegion> orbAnim = assets.getBulletAnimation(volcanic ? "bullet_fire_orb" : "bullet_purple_orb");

            if (ringAnim != null) {
                TextureRegion ringFrame = ringAnim.getKeyFrame(stateTime, true);
                float ringSize = drawW * (1.55f + 0.14f * pulse);
                batch.setColor(1.0f, 1.0f, 1.0f, 0.72f * fadeScale);
                batch.draw(
                    ringFrame,
                    cx - ringSize * 0.5f, cy - ringSize * 0.5f,
                    ringSize * 0.5f, ringSize * 0.5f,
                    ringSize, ringSize,
                    1f, 1f, stateTime * 95f
                );
            }
            if (vortexAnim != null) {
                TextureRegion vortexFrame = vortexAnim.getKeyFrame(stateTime, true);
                float vortexSize = drawW * 1.32f;
                batch.setColor(hitFlashTimer > 0f ? Color.WHITE : Color.WHITE);
                batch.draw(
                    vortexFrame,
                    cx - vortexSize * 0.5f, cy - vortexSize * 0.5f,
                    vortexSize * 0.5f, vortexSize * 0.5f,
                    vortexSize, vortexSize,
                    1f, 1f, -stateTime * 140f
                );
            }
            if (orbAnim != null) {
                TextureRegion orbFrame = orbAnim.getKeyFrame(stateTime, true);
                float coreSize = drawW * 0.92f;
                batch.setColor(hitFlashTimer > 0f ? Color.WHITE : Color.WHITE);
                batch.draw(orbFrame, cx - coreSize * 0.5f, cy - coreSize * 0.5f, coreSize, coreSize);
            }
            batch.setColor(prevBatchColor);
            return;
        }

        if (blockTexture == null) {
            batch.setColor(prevBatchColor);
            return;
        }

        // Outer aura
        float aura = drawW * (1.35f + 0.14f * pulse);
        batch.setColor(0.90f, 0.30f, 1.0f, 0.25f * fadeScale);
        batch.draw(blockTexture, cx - aura * 0.5f, cy - aura * 0.5f, aura, aura);

        // Sphere shell
        batch.setColor(hitFlashTimer > 0f ? Color.WHITE : color);
        batch.draw(blockTexture, cx - drawW * 0.5f, cy - drawH * 0.5f, drawW, drawH);

        // Glowing inner core
        float core = drawW * 0.45f;
        batch.setColor(hitFlashTimer > 0f ? Color.WHITE : CORE_GLOW_COLOR);
        batch.draw(blockTexture, cx - core * 0.5f, cy - core * 0.5f, core, core);
        batch.setColor(prevBatchColor);
    }

    public float getLifeTimer() {
        return lifeTimer;
    }

    public void setLifeTimer(float lifeTimer) {
        this.lifeTimer = Math.max(0f, lifeTimer);
    }

    public void setFireTimer(float fireTimer) {
        this.fireTimer = Math.max(0.05f, fireTimer);
    }

    public float getFireInterval() {
        return fireInterval;
    }

    public void setFireInterval(float fireInterval) {
        this.fireInterval = Math.max(0.25f, fireInterval);
    }

    public int getHp() {
        return hp;
    }

    public int getMaxHp() {
        return maxHp;
    }
}
