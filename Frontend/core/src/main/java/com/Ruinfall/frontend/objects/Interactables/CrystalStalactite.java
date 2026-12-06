package com.Ruinfall.frontend.objects.Interactables;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.Ruinfall.frontend.PlayerController;
import com.Ruinfall.frontend.objects.Collidable;
import com.Ruinfall.frontend.objects.GameObject;
import com.Ruinfall.frontend.objects.bullets.Bullet;
import com.Ruinfall.frontend.objects.enemies.DragonSegment;
import com.Ruinfall.frontend.objects.enemies.FakeDragon;
import com.Ruinfall.frontend.objects.items.Item;
import com.Ruinfall.frontend.objects.items.ItemType;
import com.Ruinfall.frontend.systems.AssetManager;
import com.Ruinfall.frontend.systems.GameEventBus;
import com.Ruinfall.frontend.world.SolidBlock;

import java.util.List;

/**
 * CrystalStalactite: Variant of Stalactite that blocks & refracts projectiles
 * and drops when knocked down to deal heavy damage to FakeDragon without stunning it.
 */
public class CrystalStalactite extends Stalactite {
    private float refractionFlashTimer = 0f;
    private int reflectCount = 0;

    public CrystalStalactite() {
        this(0, 0);
    }

    public CrystalStalactite(float x, float y) {
        super(x, y, 0.7f, 1.4f, Color.CYAN);
        this.shakeDuration = 0.2f; // Detaches faster when disturbed
        this.fallGravity = 20.0f;
    }

    @Override
    public void update(float delta, List<SolidBlock> solids) {
        super.update(delta, solids);
        if (refractionFlashTimer > 0f) {
            refractionFlashTimer = Math.max(0f, refractionFlashTimer - delta);
        }
    }

    @Override
    public void onEntityHit(GameObject entity) {
        if (!active) return;

        System.out.println("[CrystalStalactite] Hit entity: " + entity.getClass().getSimpleName());

        if (entity instanceof PlayerController player) {
            player.takeDamage(1);
            player.getVelocity().set(player.getVelocity().x * 0.5f, 0);
        } else if (entity instanceof FakeDragon boss) {
            boss.takeDamage(30, FakeDragon.DamageSource.STALACTITE, x + width * 0.5f, y + height * 0.5f, 0f, -1f);
        } else if (entity instanceof DragonSegment seg) {
            seg.takeDamage(30, FakeDragon.DamageSource.STALACTITE, x + width * 0.5f, y + height * 0.5f, 0f, -1f);
        }

        Item drop = createSafeDropItem(ItemType.SHIELD);
        GameEventBus.getInstance().publish(GameEventBus.GameEvent.CRYSTAL_SHATTERED, drop);
        GameEventBus.getInstance().publish(GameEventBus.GameEvent.STALACTITE_LANDED, this);
        destroy();
    }

    @Override
    public void onGroundHit() {
        if (!active) return;
        System.out.println("[CrystalStalactite] Shattered on ground impact!");

        ItemType dropType = Math.random() < 0.5 ? ItemType.SHIELD : ItemType.LIFE;
        Item drop = createSafeDropItem(dropType);
        GameEventBus.getInstance().publish(GameEventBus.GameEvent.CRYSTAL_SHATTERED, drop);
        GameEventBus.getInstance().publish(GameEventBus.GameEvent.STALACTITE_LANDED, this);
        destroy();
    }

    @Override
    public void onCollision(Collidable other) {
        if (!active) return;

        if (other instanceof Bullet bullet) {
            reflectBullet(bullet);
            return;
        }

        super.onCollision(other);
    }

    public void reflectBullet(Bullet bullet) {
        if (bullet == null || bullet.isDestroyed()) return;
        // Reflect/refract incoming enemy projectiles
        bullet.setVx(-bullet.getVx());
        bullet.setVy(-bullet.getVy());
        bullet.setAngle(bullet.getAngle() + 180f);
        if (!bullet.getIsPlayerBullet()) {
            bullet.setVisualStyle(Bullet.VisualStyle.WATER_REFRACTED);
        }
        refractionFlashTimer = 0.25f;
        reflectCount++;
        GameEventBus.getInstance().publish(GameEventBus.GameEvent.CRYSTAL_SHATTERED, this);
    }

    public int getReflectCount() {
        return reflectCount;
    }

    public float getRefractionFlashTimer() {
        return refractionFlashTimer;
    }

    @Override
    public void reset() {
        super.reset();
        refractionFlashTimer = 0f;
        reflectCount = 0;
    }

    @Override
    public void render(SpriteBatch batch, Texture blockTexture) {
        if (batch == null || !active) {
            return;
        }
        prevBatchColor.set(batch.getColor());
        float pulse = 0.5f + 0.5f * MathUtils.sin(stateTime * 5.0f + x);
        float flash = refractionFlashTimer > 0f ? (refractionFlashTimer / 0.25f) : 0f;

        if (blockTexture != null) {
            batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
            batch.setColor(0.32f + 0.5f * flash, 0.90f, 1.0f, 0.22f + 0.14f * pulse + 0.35f * flash);
            batch.draw(blockTexture, x - 0.18f, y - 0.12f, width + 0.36f, height + 0.24f);
            batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        }

        TextureRegion crystalReg = AssetManager.getInstance().getCrystalStalactiteRegion(spriteVariant);
        if (crystalReg != null) {
            float drawW = width * 1.24f;
            float drawX = x + (width - drawW) * 0.5f;
            if (flash > 0.01f) {
                batch.setColor(0.86f + 0.14f * flash, 0.96f + 0.04f * flash, 1.0f, 1.0f);
            } else {
                batch.setColor(0.88f, 0.96f, 1.0f, 1.0f);
            }
            batch.draw(crystalReg, drawX, y, drawW, height);
            if (flash > 0.05f) {
                batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
                batch.setColor(0.75f, 0.98f, 1.0f, flash * 0.65f);
                batch.draw(crystalReg, drawX, y, drawW, height);
                batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
            }
            batch.setColor(prevBatchColor);
            return;
        }

        if (blockTexture == null) {
            batch.setColor(prevBatchColor);
            return;
        }

        // Stepped crystalline spire fallback (wide base near ceiling tapering to bright prism tip)
        batch.setColor(0.26f + 0.55f * flash, 0.78f + 0.22f * flash, 0.96f, 0.95f);
        batch.draw(blockTexture, x, y + height * 0.45f, width, height * 0.55f);
        batch.setColor(0.62f + 0.38f * flash, 0.96f, 1.0f, 0.98f);
        batch.draw(blockTexture, x + width * 0.18f, y + height * 0.14f, width * 0.64f, height * 0.42f);
        batch.setColor(Color.WHITE);
        batch.draw(blockTexture, x + width * 0.32f, y, width * 0.36f, height * 0.20f);
        batch.setColor(prevBatchColor);
    }
}
