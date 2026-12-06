package com.Ruinfall.frontend.objects.bullets;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.Ruinfall.frontend.PlayerController;
import com.Ruinfall.frontend.objects.Collidable;
import com.Ruinfall.frontend.objects.GameObject;
import com.Ruinfall.frontend.objects.Player;
import com.Ruinfall.frontend.objects.enemies.Enemy;
import com.Ruinfall.frontend.objects.enemies.WormSegment;
import com.Ruinfall.frontend.objects.patterns.bulletStrategy.BulletMovementPattern;
import com.Ruinfall.frontend.objects.patterns.projectile.BubbleBullet;
import com.Ruinfall.frontend.objects.patterns.projectile.IBulletBehavior;
import com.Ruinfall.frontend.systems.BulletManager;
import com.Ruinfall.frontend.systems.GameEventBus;
import com.Ruinfall.frontend.visuals.EffectManager;
import com.badlogic.gdx.math.MathUtils;

public class Bullet extends GameObject {
    public enum VisualStyle {
        DEFAULT,
        GREEN_CRESCENT,
        GREEN_ORB,
        PURPLE_SHOT,
        PURPLE_HOMING,
        WATER_BUBBLE,
        WATER_REFRACTED,
        FIRE_ORB,
        FIRE_STAR,
        FIRE_STREAK,
        FIRE_RING,
        PLAYER_CYAN_BOLT
    }

    public static final float DEFAULT_BULLET_SIZE = 0.45f;
    private static final Color CONVERTED_CYAN_COLOR = new Color(0.32f, 0.96f, 1.0f, 1.0f);

    private BulletType bulletType;
    private VisualStyle visualStyle = VisualStyle.DEFAULT;
    private int damage;
    private float vx = 20, vy = 20;
    private float angle = 90f;
    private float scale = 1.0f;
    public boolean isPlayerBullet;
    private boolean convertedByUltimate;
    private boolean grazed;
    private BulletMovementPattern movementPattern;
    private IBulletBehavior behavior;
    private boolean destroyHookInvoked;

    /**
     * Resets all pooled state so recycled bullets never retain stale size, scale,
     * sprite, or behavior values from previous uses.
     */
    public void reset() {
        this.width = DEFAULT_BULLET_SIZE;
        this.height = DEFAULT_BULLET_SIZE;
        this.scale = 1.0f;
        this.visualStyle = VisualStyle.DEFAULT;
        this.sprite = null;
        this.animation = null;
        this.color = Color.YELLOW;
        this.movementPattern = null;
        this.behavior = null;
        this.destroyHookInvoked = false;
        this.convertedByUltimate = false;
        this.grazed = false;
        this.stateTime = 0f;
        this.vx = 0f;
        this.vy = 0f;
        this.speed = 0f;
        this.angle = 90f;
        this.active = false;
    }

    // Pool Re-initialization untuk Object Pool Pattern
    public void init(float x, float y, float vx, float vy, BulletType bulletType, int damage, boolean isPlayerBullet) {
        reset();
        this.x = x;
        this.y = y;
        this.vx = vx;
        this.vy = vy;

        this.angle = (float) Math.toDegrees(Math.atan2(vy, vx)) + 90f;
        this.speed = (float) Math.hypot(vx, vy);

        this.bulletType = bulletType;
        this.damage = damage;
        this.isPlayerBullet = isPlayerBullet;

        this.active = true;
    }

    // Konstruktor dengan kecepatan default (speed = 400f)
    public Bullet(float x, float y, BulletType bulletType, int damage) {
        super(x, y, DEFAULT_BULLET_SIZE, DEFAULT_BULLET_SIZE, 400f, Color.YELLOW);
        this.bulletType = bulletType;
        this.damage = damage;
        this.vx = 0;
        this.vy = 400f;
        this.angle = 90f;
        this.scale = 1.0f;
        this.isPlayerBullet = true;
        this.grazed = false;
    }

    // Konstruktor overload dengan kecepatan custom
    public Bullet(float x, float y, float speed, BulletType bulletType, int damage) {
        super(x, y, DEFAULT_BULLET_SIZE, DEFAULT_BULLET_SIZE, speed, Color.YELLOW);
        this.bulletType = bulletType;
        this.damage = damage;
        this.vx = 0;
        this.vy = speed;
        this.angle = (speed < 0) ? 270f : 90f;
        this.scale = 1.0f;
        this.isPlayerBullet = true;
        this.grazed = false;
    }


    @Override
    public void update(float delta) {
        super.update(delta);

        if (behavior != null) {
            behavior.update(this, delta);
        } else if (movementPattern != null) {
            movementPattern.move(this, delta);
        } else {
            setX(getX() + vx * delta);
            setY(getY() + vy * delta);
        }
    }

    public void notifyDestroyed(BulletManager bulletManager) {
        if (!destroyHookInvoked && behavior != null) {
            destroyHookInvoked = true;
            behavior.onDestroy(this, bulletManager);
        }
    }

    public int getDamage() {
        return damage;
    }

    public BulletType getBulletType() {
        return bulletType;
    }

    public boolean getIsPlayerBullet() {
        return isPlayerBullet;
    }

    public boolean isPlayerOwned() {
        return isPlayerBullet;
    }

    public boolean isConvertedByUltimate() {
        return convertedByUltimate;
    }

    /**
     * Converts an active enemy projectile into a high-velocity player-owned projectile
     * cleanly stripped of enemy tracking or split behaviors.
     */
    public void convertToPlayerOwned(float newVx, float newVy, int newDamage, IBulletBehavior replacementBehavior) {
        this.isPlayerBullet = true;
        this.convertedByUltimate = true;
        this.bulletType = BulletType.AMULET;
        this.vx = newVx;
        this.vy = newVy;
        updateAngleAndSpeedFromVelocity();
        this.damage = Math.max(1, newDamage);
        this.movementPattern = null;
        this.behavior = replacementBehavior;
        this.destroyHookInvoked = false;
        this.grazed = true;
        this.visualStyle = VisualStyle.PLAYER_CYAN_BOLT;
        this.color = CONVERTED_CYAN_COLOR;
        this.scale = Math.max(this.scale, 1.25f);
    }

    public VisualStyle getVisualStyle() {
        return visualStyle;
    }

    public void setVisualStyle(VisualStyle visualStyle) {
        this.visualStyle = (visualStyle != null) ? visualStyle : VisualStyle.DEFAULT;
    }

    public static float computeVelocityAngleDeg(float vx, float vy, float fallbackDeg) {
        return (vx * vx + vy * vy > 0.0001f)
            ? (MathUtils.atan2(vy, vx) * MathUtils.radiansToDegrees)
            : fallbackDeg;
    }

    public float getVx() {
        return vx;
    }

    public void setVx(float vx) {
        this.vx = vx;
        updateAngleAndSpeedFromVelocity();
    }

    public float getVy() {
        return vy;
    }

    public void setVy(float vy) {
        this.vy = vy;
        updateAngleAndSpeedFromVelocity();
    }

    private void updateAngleAndSpeedFromVelocity() {
        this.speed = (float) Math.hypot(vx, vy);
        if (this.speed > 0.0001f) {
            this.angle = (float) Math.toDegrees(Math.atan2(vy, vx)) + 90f;
        }
    }

    public void setSize(float width, float height) {
        if (width > 0f) this.width = width;
        if (height > 0f) this.height = height;
    }

    public float getScale() {
        return scale;
    }

    public void setScale(float scale) {
        if (scale > 0f) {
            this.scale = Math.min(3.0f, Math.max(0.1f, scale));
        }
    }

    @Override
    public com.badlogic.gdx.math.Rectangle getCoreHitbox() {
        float scaledW = width * scale;
        float scaledH = height * scale;
        float offsetX = (width - scaledW) * 0.5f;
        float offsetY = (height - scaledH) * 0.5f;
        cachedCoreHitbox.set(x + offsetX, y + offsetY, scaledW, scaledH);
        return cachedCoreHitbox;
    }

    public float getAngle() {
        return angle;
    }

    public boolean isPlayerBullet() {
        return isPlayerBullet;
    }

    public void setAngle(float angle) {
        this.angle =  angle;
    }

    public void setGrazed(boolean grazed) {
        this.grazed =  grazed;
    }

    public boolean hasBeenGrazed() {
        return grazed;
    }

    public BulletMovementPattern getMovementPattern() { return movementPattern; }
    public void setMovementPattern(BulletMovementPattern movementPattern) { this.movementPattern = movementPattern; }

    public IBulletBehavior getBehavior() { return behavior; }
    public void setBehavior(IBulletBehavior behavior) {
        this.behavior = behavior;
        this.destroyHookInvoked = false;
    }

    // TODO:
    // 1. Buat getter untuk isPlayerBullet, vx, dan vy
    // 2. Buat getter dan setter untuk angle
    // 3. Buat getter hasBeenGrazed() yang mengembalikan nilai atribut grazed
    // 4. Buat setter setGrazed(boolean grazed)

    @Override
    public void render(SpriteBatch batch) {
        if (batch != null && active) {
            if (sprite != null) {
                float drawW = width * scale;
                float drawH = height * scale;
                float drawX = x + (width - drawW) * 0.5f;
                float drawY = y + (height - drawH) * 0.5f;
                batch.draw(sprite, drawX, drawY, drawW * 0.5f, drawH * 0.5f, drawW, drawH, 1f, 1f, angle - 90f);
            } else {
                super.render(batch);
            }
        }
    }

    @Override
    public void onCollision(Collidable other) {
        if (isDestroyed()) {
            return;
        }
        if (isPlayerBullet && other instanceof Enemy enemy) {
            // 1. Tampilkan pesan bahwa Bullet mengenai Enemy dalam format:
            //    Bullet hit [EnemyName] for [damage] DMG!
            System.out.println("Bullet hit " + enemy.getName() + " for " + damage + " DMG!");

            // 2. Panggil takeDamage() milik Enemy dengan damage milik Bullet ini.
            enemy.takeDamage(damage);

            // 3. Bikin si bullet hancur (destroy) setelah mengenai Enemy, apapun hasilnya
            //    (baik enemy kalah atau masih hidup), krn satu bullet cuma boleh kena satu target.
            emitHitVfx();
            destroy();
        } else if (isPlayerBullet && other instanceof WormSegment segment) {
            segment.takeDamage(damage);
            emitHitVfx();
            destroy();
        } else if (!isPlayerBullet && other instanceof Player player) {
            if (player instanceof PlayerController pc && pc.isDashInvulnerable()) {
                return;
            }
            player.takeDamage(damage);
            emitHitVfx();
            destroy();
        }
    }

    private void emitHitVfx() {
        GameEventBus.getInstance().publish(
            GameEventBus.GameEvent.BULLET_HIT,
            new EffectManager.BulletVfxPayload(
                x + width * 0.5f,
                y + height * 0.5f,
                vx,
                vy,
                behavior instanceof BubbleBullet,
                isPlayerBullet
            )
        );
    }
}
