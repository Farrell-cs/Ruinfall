package com.Ruinfall.frontend.objects.items;

import com.badlogic.gdx.graphics.Color;
import com.Ruinfall.frontend.PlayerController;
import com.Ruinfall.frontend.objects.Collidable;
import com.Ruinfall.frontend.objects.GameObject;
import com.Ruinfall.frontend.systems.GameEventBus;

/**
 * Item: Represents collectible floating items dropped by destructibles or enemies
 * that grant upgrades/resources on pickup.
 */
public class Item extends GameObject {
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
            default -> Color.GOLD;
        };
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
                case POWER -> System.out.println("[Item] Collected POWER! +Power level");
                case POINT -> System.out.println("[Item] Collected POINT! +" + scoreValue + " score");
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
}
