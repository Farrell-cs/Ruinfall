package com.Ruinfall.frontend.objects.Interactables;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.Ruinfall.frontend.PlayerController;
import com.Ruinfall.frontend.objects.Collidable;
import com.Ruinfall.frontend.objects.GameObject;
import com.Ruinfall.frontend.objects.hazards.LavaHazard;
import com.Ruinfall.frontend.objects.hazards.SpikeHazard;
import com.Ruinfall.frontend.objects.items.Item;
import com.Ruinfall.frontend.objects.items.ItemType;
import com.Ruinfall.frontend.objects.patterns.FallBehavior;
import com.Ruinfall.frontend.objects.patterns.StandardFallBehavior;
import com.Ruinfall.frontend.systems.AssetManager;
import com.Ruinfall.frontend.systems.EntityFactory;
import com.Ruinfall.frontend.systems.GameEventBus;
import com.Ruinfall.frontend.world.BoxRoom;
import com.Ruinfall.frontend.world.SolidBlock;

import java.util.List;

/**
 * Stalactite (Abstract): Base ceiling hazard that detaches and falls downward
 * when triggered, damaging entities below.
 */
public abstract class Stalactite extends GameObject {
    protected boolean triggered = false;
    protected boolean falling = false;
    protected float fallSpeed = 0f;
    protected float fallGravity = 300f;
    protected float shakeTimer = 0f;
    protected float shakeDuration = 0.4f;
    protected float initialX;
    protected float initialY;
    protected float minFloorY = 0f;
    protected final int spriteVariant;
    protected boolean volcanicTint = false;
    protected final Color prevBatchColor = new Color();
    protected BoxRoom dropRoom;
    protected List<SpikeHazard> dropSpikes;
    protected List<LavaHazard> dropLavas;
    protected final Vector2 scratchDropPos = new Vector2();

    protected FallBehavior fallBehavior;

    public Stalactite(float x, float y, float width, float height, Color color) {
        super(x, y, width, height, 0f, color != null ? color : Color.GRAY);
        this.initialX = x;
        this.initialY = y;
        this.spriteVariant = Math.floorMod(Math.round(x * 11.0f + y * 5.0f), AssetManager.ROCK_VARIANT_COUNT);
        this.fallBehavior = new StandardFallBehavior();
    }

    public void trigger() {
        if (!triggered) {
            triggered = true;
            shakeTimer = shakeDuration;
            GameEventBus.getInstance().publish(GameEventBus.GameEvent.STALACTITE_TRIGGERED, this);
            System.out.println("[Stalactite] Triggered at (" + x + ", " + y + ")");
        }
    }

    @Override
    public void update(float delta) {
        update(delta, null);
    }

    public void update(float delta, List<SolidBlock> solids) {
        super.update(delta);

        if (!active) return;

        if (triggered && !falling) {
            shakeTimer -= delta;
            // Visual jitter while shaking (world-unit scale)
            x = initialX + (float) ((Math.random() - 0.5) * 0.14);
            if (shakeTimer <= 0f) {
                falling = true;
                x = initialX; // Reset to original x
            }
        } else if (falling) {
            float prevY = y;
            if (fallBehavior != null) {
                fallBehavior.onFall(this, delta);
            } else {
                applyStandardGravity(delta);
            }

            if (solids != null && !solids.isEmpty()) {
                float hitTopY = Float.NEGATIVE_INFINITY;
                for (SolidBlock solid : solids) {
                    if (solid == null) continue;
                    Rectangle b = solid.getBounds();
                    if (x + width <= b.x || x >= b.x + b.width) {
                        continue;
                    }
                    float blockTop = b.y + b.height;
                    // Ignore ceiling solids anchored above the stalactite's starting bottom
                    if (blockTop > initialY + 0.05f) {
                        continue;
                    }
                    boolean crossedTop = prevY >= blockTop - 0.05f && y <= blockTop;
                    boolean overlapsSolid = y <= blockTop && (y + height) > b.y;
                    if ((crossedTop || overlapsSolid) && blockTop > hitTopY) {
                        hitTopY = blockTop;
                    }
                }
                if (hitTopY != Float.NEGATIVE_INFINITY) {
                    y = hitTopY;
                    onGroundHit();
                } else if (y < initialY - 60f) {
                    onGroundHit();
                }
            } else if (y <= minFloorY) {
                y = minFloorY;
                onGroundHit();
            }
        }
    }

    public void setFloorY(float floorY) {
        this.minFloorY = floorY;
    }

    public float getFloorY() {
        return minFloorY;
    }

    public void applyStandardGravity(float delta) {
        fallSpeed += fallGravity * delta;
        y -= fallSpeed * delta;
    }

    public void applyGravityMultiplied(float delta, float multiplier) {
        fallSpeed += fallGravity * multiplier * delta;
        y -= fallSpeed * delta;
    }

    public abstract void onEntityHit(GameObject entity);
    public abstract void onGroundHit();

    public boolean isPogoable() {
        return true;
    }

    @Override
    public void onCollision(Collidable other) {
        if (!active) return;

        if (other instanceof PlayerController player) {
            onEntityHit(player);
        } else if (other instanceof GameObject obj && !(other instanceof Stalactite)) {
            onEntityHit(obj);
        }
    }

    public void reset() {
        this.active = true;
        this.triggered = false;
        this.falling = false;
        this.fallSpeed = 0f;
        this.shakeTimer = 0f;
        this.x = initialX;
        this.y = initialY;
    }

    public void reinitialize(float x, float y) {
        this.initialX = x;
        this.initialY = y;
        this.x = x;
        this.y = y;
        reset();
    }

    public boolean isTriggered() { return triggered; }
    public boolean isFalling() { return falling; }
    public float getFallSpeed() { return fallSpeed; }
    public float getInitialX() { return initialX; }
    public float getInitialY() { return initialY; }
    public float getMinFloorY() { return minFloorY; }
    public void setMinFloorY(float minFloorY) { this.minFloorY = minFloorY; }
    public int getSpriteVariant() { return spriteVariant; }
    public boolean isVolcanicTint() { return volcanicTint; }
    public void setVolcanicTint(boolean volcanicTint) { this.volcanicTint = volcanicTint; }

    public void setDropRoomContext(BoxRoom room, List<SpikeHazard> spikes, List<LavaHazard> lavas) {
        this.dropRoom = room;
        this.dropSpikes = spikes;
        this.dropLavas = lavas;
    }

    protected Item createSafeDropItem(ItemType type) {
        float desiredX = x + Math.max(0f, (width - 0.6f) * 0.5f);
        float desiredY = y + BoxRoom.ITEM_SURFACE_CLEARANCE;
        if (dropRoom != null) {
            return EntityFactory.createSafeItem(
                dropRoom, desiredX, desiredY, type, dropSpikes, dropLavas, scratchDropPos
            );
        }
        return EntityFactory.createItem(desiredX, desiredY, type);
    }
    public void setFallBehavior(FallBehavior fallBehavior) { this.fallBehavior = fallBehavior; }
    public FallBehavior getFallBehavior() { return fallBehavior; }

    public void render(SpriteBatch batch, Texture blockTexture) {
        if (!active || batch == null) return;
        prevBatchColor.set(batch.getColor());
        TextureRegion reg = AssetManager.getInstance().getStoneStalactiteRegion(spriteVariant, volcanicTint);
        if (reg != null) {
            if (volcanicTint) {
                batch.setColor(1.0f, 0.84f, 0.72f, 1.0f);
            } else {
                batch.setColor(Color.WHITE);
            }
            float drawW = width * 1.16f;
            float drawX = x + (width - drawW) * 0.5f;
            batch.draw(reg, drawX, y, drawW, height);
            batch.setColor(prevBatchColor);
            return;
        }
        if (blockTexture != null) {
            batch.setColor(color != null ? color : Color.GRAY);
            batch.draw(blockTexture, x, y, width, height);
        }
        batch.setColor(prevBatchColor);
    }
}
