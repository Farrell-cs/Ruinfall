package com.Ruinfall.frontend.objects.enemies;

import com.Ruinfall.frontend.PlayerController;
import com.Ruinfall.frontend.objects.EntityShooter;
import com.Ruinfall.frontend.objects.bullets.Bullet;
import com.Ruinfall.frontend.objects.patterns.bulletStrategy.TrackingBulletMovement;
import com.Ruinfall.frontend.systems.BulletManager;
import com.Ruinfall.frontend.systems.GameEventBus;
import com.Ruinfall.frontend.visuals.EffectManager;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;

/**
 * Destructible floating Stage 2 homing-spawner sphere (EntityShooter subclass).
 * Periodically emits pooled BulletType.TRACKING projectiles toward the player until destroyed.
 */
public class HomingOrb extends EntityShooter {
    private final float anchorY;
    private final Rectangle arenaBounds;
    private int hp = 2;
    private final int maxHp = 2;
    private float fireTimer = 1.0f;
    private final float fireInterval = 2.15f;
    private float hitFlashTimer = 0f;

    public HomingOrb(float x, float y, Rectangle arenaBounds) {
        super(x, y, 1.15f, 1.15f, 0f, new Color(0.86f, 0.24f, 0.88f, 1.0f));
        this.anchorY = y;
        this.arenaBounds = arenaBounds != null ? new Rectangle(arenaBounds) : null;
    }

    public void updateOrb(float delta, PlayerController player, BulletManager bulletManager) {
        if (!active) return;
        super.update(delta);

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
            destroy();
            return true;
        }
        return false;
    }

    public void render(SpriteBatch batch, Texture blockTexture) {
        if (!active || batch == null || blockTexture == null) return;
        Color prev = batch.getColor();
        float pulse = 0.5f + 0.5f * MathUtils.sin(stateTime * 6.0f);
        float cx = x + width * 0.5f;
        float cy = y + height * 0.5f;

        // Outer aura
        float aura = width * (1.35f + 0.14f * pulse);
        batch.setColor(0.90f, 0.30f, 1.0f, 0.25f);
        batch.draw(blockTexture, cx - aura * 0.5f, cy - aura * 0.5f, aura, aura);

        // Sphere shell
        batch.setColor(hitFlashTimer > 0f ? Color.WHITE : color);
        batch.draw(blockTexture, x, y, width, height);

        // Glowing inner core
        float core = width * 0.45f;
        batch.setColor(hitFlashTimer > 0f ? Color.WHITE : new Color(1.0f, 0.86f, 1.0f, 0.95f));
        batch.draw(blockTexture, cx - core * 0.5f, cy - core * 0.5f, core, core);
        batch.setColor(prev);
    }

    public int getHp() {
        return hp;
    }

    public int getMaxHp() {
        return maxHp;
    }
}
