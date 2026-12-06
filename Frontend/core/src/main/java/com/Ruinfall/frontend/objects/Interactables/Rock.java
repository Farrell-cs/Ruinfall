package com.Ruinfall.frontend.objects.Interactables;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.Ruinfall.frontend.PlayerController;
import com.Ruinfall.frontend.core.ISolid;
import com.Ruinfall.frontend.objects.Collidable;
import com.Ruinfall.frontend.objects.GameObject;
import com.Ruinfall.frontend.objects.bullets.Bullet;
import com.Ruinfall.frontend.objects.hazards.LavaHazard;
import com.Ruinfall.frontend.objects.hazards.SpikeHazard;
import com.Ruinfall.frontend.objects.items.Item;
import com.Ruinfall.frontend.objects.items.ItemType;
import com.Ruinfall.frontend.objects.patterns.BreakBehavior;
import com.Ruinfall.frontend.objects.patterns.StandardBreakBehavior;
import com.Ruinfall.frontend.states.SwingState;
import com.Ruinfall.frontend.systems.AssetManager;
import com.Ruinfall.frontend.systems.EntityFactory;
import com.Ruinfall.frontend.systems.GameEventBus;
import com.Ruinfall.frontend.world.BoxRoom;

import java.util.ArrayList;
import java.util.List;

/**
 * Rock: Breakable container that reacts to directional player swings or projectiles,
 * applying knockback and dropping items upon destruction.
 */
public class Rock extends GameObject {
    protected final float initialX;
    protected final float initialY;
    protected final int initialHealth;
    protected int health = 2;
    protected ItemType dropType;
    protected BreakBehavior breakBehavior;
    protected float knockbackVx = 0f;
    protected float knockbackVy = 0f;
    protected final int spriteVariant;
    protected final Color prevBatchColor = new Color();
    protected final List<Item> drops = new ArrayList<>();
    protected List<? extends ISolid> solids;
    protected BoxRoom dropRoom;
    protected List<SpikeHazard> dropSpikes;
    protected List<LavaHazard> dropLavas;
    protected final Vector2 scratchDropPos = new Vector2();

    public Rock() {
        this(0, 0);
    }

    public Rock(float x, float y) {
        this(x, y, ItemType.LIFE);
    }

    public Rock(float x, float y, ItemType dropType) {
        this(x, y, 1.2f, 1.2f, 2, dropType, new Color(0.45f, 0.45f, 0.45f, 1f));
    }

    public Rock(float x, float y, float width, float height, int health, ItemType dropType, Color color) {
        super(x, y, width, height, 0f, color);
        this.initialX = x;
        this.initialY = y;
        this.initialHealth = health;
        this.health = health;
        this.dropType = dropType;
        this.breakBehavior = new StandardBreakBehavior();
        this.spriteVariant = Math.floorMod(Math.round(x * 7.0f + y * 13.0f), AssetManager.ROCK_VARIANT_COUNT);
    }

    public void reset() {
        this.active = true;
        this.x = initialX;
        this.y = initialY;
        this.health = initialHealth;
        this.knockbackVx = 0f;
        this.knockbackVy = 0f;
        this.drops.clear();
    }

    public float getInitialX() { return initialX; }
    public float getInitialY() { return initialY; }
    public int getSpriteVariant() { return spriteVariant; }

    public void render(SpriteBatch batch, Texture blockTexture) {
        if (!active || batch == null) return;
        prevBatchColor.set(batch.getColor());
        TextureRegion rockReg = AssetManager.getInstance().getRockRegion(spriteVariant);
        if (rockReg != null) {
            if (health < initialHealth) {
                batch.setColor(0.82f, 0.78f, 0.76f, 1.0f);
            } else {
                batch.setColor(Color.WHITE);
            }
            float drawW = width * 1.08f;
            float drawH = height * 1.08f;
            float drawX = x + (width - drawW) * 0.5f;
            batch.draw(rockReg, drawX, y, drawW, drawH);
            batch.setColor(prevBatchColor);
            return;
        }
        if (blockTexture != null) {
            batch.setColor(color != null ? color : Color.DARK_GRAY);
            batch.draw(blockTexture, x, y, width, height);
        }
        batch.setColor(prevBatchColor);
    }

    public void setSolids(List<? extends ISolid> solids) {
        this.solids = solids;
    }

    public List<? extends ISolid> getSolids() {
        return solids;
    }

    public void setDropRoomContext(BoxRoom room, List<SpikeHazard> spikes, List<LavaHazard> lavas) {
        this.dropRoom = room;
        this.dropSpikes = spikes;
        this.dropLavas = lavas;
    }

    private float findSupportingSurfaceTopY() {
        if (solids == null) {
            return Float.NEGATIVE_INFINITY;
        }
        float bestTop = Float.NEGATIVE_INFINITY;
        for (int i = 0, n = solids.size(); i < n; i++) {
            ISolid solid = solids.get(i);
            if (solid == null) continue;
            Rectangle sb = solid.getBounds();
            if (x + width <= sb.x + 0.001f || x >= sb.x + sb.width - 0.001f) {
                continue;
            }
            float topY = sb.y + sb.height;
            if (Math.abs(y - topY) <= 0.08f && topY > bestTop) {
                bestTop = topY;
            }
        }
        return bestTop;
    }

    public boolean isRestingOnSolid() {
        return findSupportingSurfaceTopY() != Float.NEGATIVE_INFINITY;
    }

    @Override
    public void update(float delta) {
        super.update(delta);

        if (!active) return;

        // Apply knockback with horizontal/vertical SolidBlock & OneWayPlatform collision resolution
        if (Math.abs(knockbackVx) > 0.05f || Math.abs(knockbackVy) > 0.05f) {
            float dx = knockbackVx * delta;
            float nextX = x + dx;
            if (solids != null && Math.abs(dx) > 0.0001f) {
                for (int i = 0, n = solids.size(); i < n; i++) {
                    ISolid solid = solids.get(i);
                    if (solid == null || solid.isOneWay()) continue;
                    Rectangle sb = solid.getBounds();
                    if (y + height <= sb.y + 0.02f || y >= sb.y + sb.height - 0.02f) {
                        continue;
                    }
                    if (nextX + width > sb.x && nextX < sb.x + sb.width) {
                        if (dx > 0f && x + width <= sb.x + 0.12f) {
                            nextX = sb.x - width;
                            knockbackVx = 0f;
                        } else if (dx < 0f && x >= sb.x + sb.width - 0.12f) {
                            nextX = sb.x + sb.width;
                            knockbackVx = 0f;
                        }
                    }
                }
            }
            x = nextX;

            float prevY = y;
            float dy = knockbackVy * delta;
            float nextY = y + dy;
            if (solids != null) {
                if (dy <= 0f) {
                    float landingTop = Float.NEGATIVE_INFINITY;
                    for (int i = 0, n = solids.size(); i < n; i++) {
                        ISolid solid = solids.get(i);
                        if (solid == null) continue;
                        Rectangle sb = solid.getBounds();
                        if (x + width <= sb.x + 0.001f || x >= sb.x + sb.width - 0.001f) {
                            continue;
                        }
                        float topY = sb.y + sb.height;
                        boolean crossedTop = prevY >= topY - 0.08f && nextY <= topY;
                        boolean overlapsSolid = !solid.isOneWay() && nextY < topY && nextY + height > sb.y;
                        if ((crossedTop || overlapsSolid) && topY > landingTop) {
                            landingTop = topY;
                        }
                    }
                    if (landingTop != Float.NEGATIVE_INFINITY) {
                        nextY = Math.max(nextY, landingTop);
                        knockbackVy = Math.max(0f, knockbackVy);
                    }
                } else {
                    for (int i = 0, n = solids.size(); i < n; i++) {
                        ISolid solid = solids.get(i);
                        if (solid == null || solid.isOneWay()) continue;
                        Rectangle sb = solid.getBounds();
                        if (x + width <= sb.x + 0.001f || x >= sb.x + sb.width - 0.001f) {
                            continue;
                        }
                        if (prevY + height <= sb.y + 0.08f && nextY + height >= sb.y) {
                            nextY = Math.min(nextY, sb.y - height);
                            knockbackVy = 0f;
                        }
                    }
                }
            }
            y = nextY;

            float decay = (float) Math.pow(0.1, delta);
            knockbackVx *= decay;
            knockbackVy *= decay;
            if (Math.abs(knockbackVx) <= 0.05f) knockbackVx = 0f;
            if (Math.abs(knockbackVy) <= 0.05f) knockbackVy = 0f;
        }

        if (knockbackVy < 0f && solids != null) {
            float supportTop = findSupportingSurfaceTopY();
            if (supportTop != Float.NEGATIVE_INFINITY) {
                y = Math.max(y, supportTop);
                knockbackVy = 0f;
            }
        }
    }

    public void onSwingHit(SwingState.SwingDirection direction, int facingDir) {
        if (!active) return;

        float knockForce = 8.0f;
        boolean supported = isRestingOnSolid();
        switch (direction) {
            case FRONT -> knockbackVx = facingDir * knockForce;
            case UP -> knockbackVy = knockForce;
            case DOWN -> knockbackVy = supported ? Math.max(0f, knockbackVy) : -knockForce;
            case DIAGONAL_UP -> {
                knockbackVx = facingDir * (knockForce * 0.7f);
                knockbackVy = knockForce * 0.7f;
            }
            case DIAGONAL_DOWN -> {
                knockbackVx = facingDir * (knockForce * 0.7f);
                knockbackVy = supported ? Math.max(0f, knockbackVy) : -(knockForce * 0.7f);
            }
        }

        takeHit(1);
    }

    public void takeHit(int damage) {
        health -= damage;
        if (breakBehavior != null) {
            breakBehavior.onHit(this, damage);
        }

        if (health <= 0) {
            if (breakBehavior != null) {
                breakBehavior.onDestroy(this);
            }
            spawnDrops();
            destroy();
        }
    }

    protected Vector2 resolveSafeDropPosition(float desiredX, float desiredY, float itemW, float itemH) {
        if (dropRoom != null) {
            return dropRoom.findSafeItemSpawn(desiredX, desiredY, itemW, itemH, dropSpikes, dropLavas, scratchDropPos);
        }
        float supportTop = findSupportingSurfaceTopY();
        float safeY = (supportTop != Float.NEGATIVE_INFINITY)
            ? Math.max(desiredY, supportTop + BoxRoom.ITEM_SURFACE_CLEARANCE)
            : desiredY;
        return scratchDropPos.set(desiredX, safeY);
    }

    protected void spawnDrops() {
        drops.clear();
        Vector2 dropPos = resolveSafeDropPosition(
            x + Math.max(0f, (width - 0.6f) * 0.5f),
            y + BoxRoom.ITEM_SURFACE_CLEARANCE,
            0.6f, 0.6f
        );
        Item item = EntityFactory.createItem(dropPos.x, dropPos.y, dropType != null ? dropType : ItemType.LIFE);
        drops.add(item);
        GameEventBus.getInstance().publish(GameEventBus.GameEvent.ROCK_BROKEN, this);
        System.out.println("[Rock] Destroyed and dropped " + (dropType != null ? dropType : ItemType.LIFE));
    }

    public boolean isPogoable() {
        return true;
    }

    @Override
    public void onCollision(Collidable other) {
        if (!active) return;

        if (other instanceof Bullet bullet) {
            takeHit(bullet.getDamage());
            bullet.destroy();
        } else if (other instanceof PlayerController player) {
            // Only register a single hit per player swing
            SwingState swingState = player.getSwingState();
            if (swingState != null
                && player.getStateMachine().getCurrentState() == swingState
                && !swingState.hasHitThisSwing()) {
                onSwingHit(swingState.getCurrentDirection(), player.getFacingDirection());
                swingState.onSwingHit(isPogoable());
            }
        }
    }

    public int getHealth() { return health; }
    public void setHealth(int health) { this.health = health; }
    public BreakBehavior getBreakBehavior() { return breakBehavior; }
    public void setBreakBehavior(BreakBehavior breakBehavior) { this.breakBehavior = breakBehavior; }
    public List<Item> getDrops() { return drops; }
}
