package com.Ruinfall.frontend.objects.patterns.bulletStrategy;

import com.Ruinfall.frontend.PlayerController;
import com.Ruinfall.frontend.objects.bullets.Bullet;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;

/**
 * World-space BulletMovementPattern for Stage 2 HomingOrb TRACKING projectiles.
 * Smoothly steers toward the player with capped angular turn rate and expires after maxLifetime.
 */
public class TrackingBulletMovement implements BulletMovementPattern {
    private final PlayerController target;
    private final float turnRateRad;
    private final float speed;
    private final float maxLifetime;
    private final Rectangle bounds;
    private float elapsed = 0f;

    public TrackingBulletMovement(
        PlayerController target,
        float speed,
        float turnRateRad,
        float maxLifetime,
        Rectangle bounds
    ) {
        this.target = target;
        this.speed = Math.max(1.0f, speed);
        this.turnRateRad = Math.max(0.2f, turnRateRad);
        this.maxLifetime = Math.max(0.5f, maxLifetime);
        this.bounds = bounds != null ? new Rectangle(bounds) : null;
    }

    @Override
    public void move(Bullet bullet, float delta) {
        if (bullet == null || bullet.isDestroyed()) {
            return;
        }
        elapsed += delta;
        if (elapsed >= maxLifetime) {
            bullet.destroy();
            return;
        }

        float currentAngleRad = MathUtils.atan2(bullet.getVy(), bullet.getVx());
        if (target != null && elapsed <= maxLifetime * 0.72f) {
            float tx = target.getPosition().x;
            float ty = target.getPosition().y + target.getStats().normalColliderSize.y * 0.5f;
            float bx = bullet.getX() + bullet.getWidth() * 0.5f;
            float by = bullet.getY() + bullet.getHeight() * 0.5f;
            float desired = MathUtils.atan2(ty - by, tx - bx);
            float diff = desired - currentAngleRad;
            while (diff > MathUtils.PI) diff -= MathUtils.PI2;
            while (diff < -MathUtils.PI) diff += MathUtils.PI2;
            float maxStep = turnRateRad * delta;
            currentAngleRad += MathUtils.clamp(diff, -maxStep, maxStep);
        }

        float vx = MathUtils.cos(currentAngleRad) * speed;
        float vy = MathUtils.sin(currentAngleRad) * speed;
        bullet.setVx(vx);
        bullet.setVy(vy);
        bullet.setX(bullet.getX() + vx * delta);
        bullet.setY(bullet.getY() + vy * delta);

        if (bounds != null) {
            float margin = 4.0f;
            if (bullet.getX() < bounds.x - margin || bullet.getX() > bounds.x + bounds.width + margin
                || bullet.getY() < bounds.y - margin || bullet.getY() > bounds.y + bounds.height + margin) {
                bullet.destroy();
            }
        }
    }
}
