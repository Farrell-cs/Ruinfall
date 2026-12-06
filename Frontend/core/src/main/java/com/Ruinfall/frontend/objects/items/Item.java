package com.Ruinfall.frontend.objects.items;

import com.Ruinfall.frontend.PlayerController;
import com.Ruinfall.frontend.objects.Collidable;
import com.Ruinfall.frontend.objects.GameObject;
import com.Ruinfall.frontend.systems.AssetManager;
import com.Ruinfall.frontend.systems.GameEventBus;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;

/**
 * Item: Represents collectible floating items dropped by destructibles or enemies
 * that grant upgrades/resources on pickup.
 */
public class Item extends GameObject {
    private static final Color GLOW_LIFE = new Color(1.0f, 0.34f, 0.40f, 1.0f);
    private static final Color GLOW_SHIELD = new Color(0.32f, 0.88f, 1.0f, 1.0f);
    private static final Color GLOW_BOMB = new Color(0.40f, 0.76f, 1.0f, 1.0f);
    private static final Color GLOW_CLAW = new Color(0.35f, 1.0f, 0.72f, 1.0f);

    private final Color prevBatchColor = new Color();
    private String itemType;
    private long scoreValue;
    private ItemType itemTypeEnum;
    private boolean collected = false;
    private float floatTimer = 0f;
    private float initialY;

    public Item(float x, float y, String itemType) {
        super(x, y, 0.6f, 0.6f, 20f, Color.YELLOW);
        this.itemType = itemType;
        this.initialY = y;
        try {
            this.itemTypeEnum = ItemType.valueOf(itemType);
            this.scoreValue = itemTypeEnum.getScoreValue();
            this.color = colorForType(itemTypeEnum);
        } catch (Exception ignored) {}
    }

    public Item(float x, float y, float width, float height, float speed, String itemType) {
        super(x, y, width, height, speed, Color.YELLOW);
        this.itemType = itemType;
        this.initialY = y;
        try {
            this.itemTypeEnum = ItemType.valueOf(itemType);
            this.scoreValue = itemTypeEnum.getScoreValue();
            this.color = colorForType(itemTypeEnum);
        } catch (Exception ignored) {}
    }

    public Item(float x, float y, float width, float height, float speed, String itemType, long scoreValue) {
        super(x, y, width, height, speed, Color.YELLOW);
        this.itemType = itemType;
        this.scoreValue = scoreValue;
        this.initialY = y;
        try {
            this.itemTypeEnum = ItemType.valueOf(itemType);
            this.color = colorForType(itemTypeEnum);
        } catch (Exception ignored) {}
    }

    public Item(float x, float y, ItemType itemTypeEnum) {
        super(x, y, 0.6f, 0.6f, 20f, colorForType(itemTypeEnum));
        this.itemTypeEnum = itemTypeEnum;
        this.scoreValue = itemTypeEnum.getScoreValue();
        this.itemType = itemTypeEnum.name();
        this.initialY = y;
    }

    public Item(float x, float y, float width, float height, float speed, ItemType itemTypeEnum, long scoreValue) {
        super(x, y, width, height, speed, colorForType(itemTypeEnum));
        this.itemTypeEnum = itemTypeEnum;
        this.scoreValue = scoreValue;
        this.itemType = itemTypeEnum.name();
        this.initialY = y;
    }

    private static Color colorForType(ItemType type) {
        if (type == null) return Color.GOLD;
        return switch (type) {
            case LIFE -> new Color(0.32f, 0.96f, 0.48f, 1.0f);
            case SHIELD -> new Color(0.32f, 0.88f, 1.0f, 1.0f);
            case BOMB -> new Color(1.0f, 0.68f, 0.18f, 1.0f);
            case MANTIS_CLAW -> new Color(0.35f, 1.0f, 0.72f, 1.0f);
        };
    }

    public static String getSpriteAssetKey(ItemType type) {
        if (type == null) return null;
        return switch (type) {
            case LIFE -> "item_strawberry_life";
            case SHIELD -> "item_strawberry_shield";
            case BOMB -> "item_bomb";
            case MANTIS_CLAW -> "item_mantis_claw";
        };
    }

    public void setSpawnPosition(float newX, float newY) {
        this.x = newX;
        this.y = newY;
        this.initialY = newY;
    }

    public float getInitialY() {
        return initialY;
    }

    @Override
    public void update(float delta) {
        super.update(delta);
        floatTimer += delta * 3f;
        // Subtle floating bob motion
        this.y = initialY + (float) Math.sin(floatTimer) * 0.15f;
    }

    public String getItemType() {
        return itemType;
    }

    public ItemType getItemTypeEnum() {
        return itemTypeEnum;
    }

    public long getScoreValue() {
        return scoreValue;
    }

    public boolean isCollected() {
        return collected;
    }

    public void applyBonus(PlayerController player) {
        if (itemTypeEnum != null) {
            switch (itemTypeEnum) {
                case BOMB -> {
                    player.addBombAmmo(Math.max(1, itemTypeEnum.getSpecialBonus()));
                    System.out.println("[Item] Collected BOMB! Ammo: " + player.getBombAmmo() + "/" + player.getMaxBombs());
                }
                case LIFE -> {
                    if (player != null) {
                        player.heal(Math.max(1, itemTypeEnum.getHpBonus()));
                    }
                    System.out.println("[Item] Collected LIFE! +" + itemTypeEnum.getHpBonus() + " HP");
                }
                case SHIELD -> {
                    if (player != null) {
                        player.activateShield();
                    }
                    System.out.println("[Item] Collected SHIELD! Shield barrier active");
                }
                case MANTIS_CLAW -> System.out.println("[Item] Collected MANTIS CLAW! Wall-reach upgraded");
            }
        }
    }

    @Override
    public void onCollision(Collidable other) {
        if (!active || collected) return;

        if (other instanceof PlayerController player) {
            collectItem(this, player);
        }
    }

    public void collectItem(Item item, PlayerController player) {
        if (item.isDestroyed() || collected) return;
        collected = true;
        applyBonus(player);
        GameEventBus.getInstance().publish(GameEventBus.GameEvent.ITEM_COLLECTED, this);
        destroy();
    }

    public void collectItem(Item item) {
        if (item.isDestroyed() || collected) return;
        collected = true;
        GameEventBus.getInstance().publish(GameEventBus.GameEvent.ITEM_COLLECTED, this);
        destroy();
    }

    public void render(SpriteBatch batch, Texture blockTexture) {
        if (batch == null || !active) return;

        prevBatchColor.set(batch.getColor());
        float pulse = 0.5f + 0.5f * MathUtils.sin(stateTime * 6.0f);
        float cx = x + width * 0.5f;
        float cy = y + height * 0.5f;

        Color glow = switch (itemTypeEnum != null ? itemTypeEnum : ItemType.LIFE) {
            case LIFE -> GLOW_LIFE;
            case SHIELD -> GLOW_SHIELD;
            case BOMB -> GLOW_BOMB;
            case MANTIS_CLAW -> GLOW_CLAW;
        };

        if (blockTexture != null) {
            float haloPad = 0.14f + 0.06f * pulse;
            batch.setColor(glow.r, glow.g, glow.b, 0.24f + 0.14f * pulse);
            batch.draw(blockTexture, x - haloPad, y - haloPad, width + haloPad * 2f, height + haloPad * 2f);
        }

        AssetManager assets = AssetManager.getInstance();
        TextureRegion drawnRegion = null;
        float sampleTime = Math.max(0f, stateTime);
        float heightScale = 1.25f;
        if (itemTypeEnum == ItemType.LIFE) {
            Animation<TextureRegion> anim = assets.getItemAnimation("item_strawberry_life");
            if (anim != null) drawnRegion = anim.getKeyFrame(sampleTime, true);
        } else if (itemTypeEnum == ItemType.SHIELD) {
            Animation<TextureRegion> anim = assets.getItemAnimation("item_strawberry_shield");
            if (anim != null) drawnRegion = anim.getKeyFrame(sampleTime, true);
        } else if (itemTypeEnum == ItemType.BOMB) {
            drawnRegion = assets.getItemRegion("item_bomb");
        } else if (itemTypeEnum == ItemType.MANTIS_CLAW) {
            Animation<TextureRegion> anim = assets.getItemAnimation("item_mantis_claw");
            if (anim != null) {
                drawnRegion = anim.getKeyFrame(sampleTime, true);
                heightScale = 1.45f;
            }
        }

        if (drawnRegion != null) {
            float aspect = drawnRegion.getRegionWidth() / (float) Math.max(1, drawnRegion.getRegionHeight());
            float drawH = height * heightScale;
            float drawW = drawH * aspect;
            batch.setColor(Color.WHITE);
            batch.draw(drawnRegion, cx - drawW * 0.5f, cy - drawH * 0.5f, drawW, drawH);
        } else if (blockTexture != null) {
            batch.setColor(glow);
            batch.draw(blockTexture, x, y, width, height);
        }

        batch.setColor(prevBatchColor);
    }
}
