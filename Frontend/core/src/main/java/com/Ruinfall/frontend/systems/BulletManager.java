package com.Ruinfall.frontend.systems;

import com.Ruinfall.frontend.objects.bullets.Bullet;
import com.Ruinfall.frontend.objects.bullets.BulletType;
import com.Ruinfall.frontend.objects.patterns.projectile.LinearBullet;
import com.Ruinfall.frontend.visuals.EffectManager;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;

/**
 * Object Pool + Manager for bullets.
 */
public class BulletManager {
    private static final int DEFAULT_PREWARM_COUNT = 280;
    private final List<Bullet> activeBullets = new ArrayList<>();
    private final Queue<Bullet> bulletPool = new LinkedList<>();

    public BulletManager() {
        prewarm(DEFAULT_PREWARM_COUNT);
    }

    public final void prewarm(int count) {
        for (int i = 0; i < count; i++) {
            Bullet b = new Bullet(0, 0, BulletType.DANMAKU, 1);
            b.destroy();
            bulletPool.offer(b);
        }
    }

    public int getPooledCount() {
        return bulletPool.size();
    }

    public Bullet spawnPlayerBullet(float x, float y, float vx, float vy, int damage) {
        return spawnPlayerBullet(x, y, vx, vy, damage, null);
    }

    public Bullet spawnPlayerBullet(float x, float y, float vx, float vy, int damage, String spriteKey) {
        Bullet bullet = obtain();
        bullet.init(x, y, vx, vy, BulletType.AMULET, damage, true);
        bullet.setVisualStyle(Bullet.VisualStyle.PLAYER_CYAN_BOLT);
        activeBullets.add(bullet);
        return bullet;
    }

    public Bullet spawnEnemyBullet(float x, float y, float vx, float vy, int damage) {
        return spawnEnemyBullet(x, y, vx, vy, damage, null);
    }

    public Bullet spawnEnemyBullet(float x, float y, float vx, float vy, int damage, String spriteKey) {
        Bullet bullet = obtain();
        bullet.init(x, y, vx, vy, BulletType.DANMAKU, damage, false);
        activeBullets.add(bullet);
        return bullet;
    }

    public Bullet spawnTrackingBullet(float x, float y, float vx, float vy, int damage) {
        Bullet bullet = obtain();
        bullet.init(x, y, vx, vy, BulletType.TRACKING, damage, false);
        bullet.setVisualStyle(Bullet.VisualStyle.PURPLE_HOMING);
        activeBullets.add(bullet);
        return bullet;
    }

    /**
     * Explicit Object Pool acquire method: reuses an inactive Bullet from the pool
     * (or instantiates only if pool capacity is exhausted).
     */
    public Bullet obtain() {
        if (!bulletPool.isEmpty()) {
            return bulletPool.poll();
        }
        return new Bullet(0, 0, BulletType.DANMAKU, 1);
    }

    /**
     * Explicit Object Pool release method: resets all mutable state and returns the Bullet to pool.
     */
    public void free(Bullet bullet) {
        if (bullet != null) {
            bullet.reset();
            bulletPool.offer(bullet);
        }
    }

    public void recycleBullet(Bullet bullet) {
        free(bullet);
    }

    public void update(float delta) {
        for (int i = activeBullets.size() - 1; i >= 0; i--) {
            Bullet b = activeBullets.get(i);
            b.update(delta);
            if (b.isDestroyed()) {
                activeBullets.remove(i);
                b.notifyDestroyed(this);
                recycleBullet(b);
            }
        }
    }

    /**
     * Converts every active enemy bullet inside the circular shockwave radius into a boosted,
     * redirected player-owned projectile (toward {@code targetX/targetY} when {@code hasTarget} is true,
     * or radially outward from the player origin otherwise).
     *
     * @return number of enemy bullets converted by this pulse
     */
    public int applyShockwaveConversion(
            float originX,
            float originY,
            float radius,
            float targetX,
            float targetY,
            boolean hasTarget,
            Rectangle arenaBounds
    ) {
        if (radius <= 0f) {
            return 0;
        }
        float radiusSq = radius * radius;
        int converted = 0;
        for (int i = 0; i < activeBullets.size(); i++) {
            Bullet b = activeBullets.get(i);
            if (b.isDestroyed() || b.getIsPlayerBullet()) {
                continue;
            }
            float bx = b.getX() + b.getWidth() * 0.5f;
            float by = b.getY() + b.getHeight() * 0.5f;
            float dxOrigin = bx - originX;
            float dyOrigin = by - originY;
            if (dxOrigin * dxOrigin + dyOrigin * dyOrigin > radiusSq) {
                continue;
            }

            float oldSpeed = (float) Math.hypot(b.getVx(), b.getVy());
            float boostedSpeed = Math.max(20.0f, Math.min(34.0f, oldSpeed * 1.65f));

            float dirX;
            float dirY;
            if (hasTarget) {
                float tx = targetX - bx;
                float ty = targetY - by;
                float tLen = (float) Math.hypot(tx, ty);
                if (tLen > 0.001f) {
                    float baseAngle = MathUtils.atan2(ty, tx);
                    float spreadRad = ((converted % 5) - 2) * (3.5f * MathUtils.degreesToRadians);
                    dirX = MathUtils.cos(baseAngle + spreadRad);
                    dirY = MathUtils.sin(baseAngle + spreadRad);
                } else {
                    dirX = 1f;
                    dirY = 0f;
                }
            } else {
                float oLen = (float) Math.hypot(dxOrigin, dyOrigin);
                if (oLen > 0.001f) {
                    dirX = dxOrigin / oLen;
                    dirY = dyOrigin / oLen;
                } else {
                    float angle = (converted * 37.0f) * MathUtils.degreesToRadians;
                    dirX = MathUtils.cos(angle);
                    dirY = MathUtils.sin(angle);
                }
            }

            int newDamage = Math.max(b.getDamage() * 4, 4);
            b.convertToPlayerOwned(
                dirX * boostedSpeed,
                dirY * boostedSpeed,
                newDamage,
                arenaBounds != null ? new LinearBullet(arenaBounds, 3.2f) : new LinearBullet()
            );
            converted++;
        }
        return converted;
    }

    /**
     * Deletes every enemy-owned projectile overlapping {@code swingRect} via a reverse indexed loop,
     * returning each cut bullet directly to the Object Pool without triggering BubbleBullet child
     * splits and emitting slash-cut spark feedback while strictly preserving player-owned bullets.
     */
    public int clearEnemyBulletsInRect(Rectangle swingRect) {
        if (swingRect == null || activeBullets.isEmpty()) {
            return 0;
        }
        int sliced = 0;
        for (int i = activeBullets.size() - 1; i >= 0; i--) {
            Bullet b = activeBullets.get(i);
            if (b.isDestroyed() || b.isPlayerOwned()) {
                continue;
            }
            if (swingRect.overlaps(b.getCoreHitbox())) {
                float cx = b.getX() + b.getWidth() * 0.5f;
                float cy = b.getY() + b.getHeight() * 0.5f;
                activeBullets.remove(i);
                free(b);
                EffectManager.getInstance().onBulletSliced(cx, cy);
                sliced++;
            }
        }
        return sliced;
    }

    /**
     * Immediately removes all active pooled TRACKING bullets without triggering timeout/death bursts.
     */
    public void clearTrackingBullets() {
        for (int i = activeBullets.size() - 1; i >= 0; i--) {
            Bullet b = activeBullets.get(i);
            if (b.getBulletType() == BulletType.TRACKING) {
                activeBullets.remove(i);
                recycleBullet(b);
            }
        }
    }

    /**
     * Immediately removes all active enemy bullets without triggering timeout/death bursts.
     */
    public void clearEnemyBullets() {
        for (int i = activeBullets.size() - 1; i >= 0; i--) {
            Bullet b = activeBullets.get(i);
            if (!b.getIsPlayerBullet()) {
                activeBullets.remove(i);
                recycleBullet(b);
            }
        }
    }

    /**
     * Immediately removes all active bullets without triggering timeout/death bursts.
     */
    public void clearAll() {
        for (int i = activeBullets.size() - 1; i >= 0; i--) {
            Bullet b = activeBullets.remove(i);
            recycleBullet(b);
        }
    }

    public List<Bullet> getActiveBullets() {
        return activeBullets;
    }
}
