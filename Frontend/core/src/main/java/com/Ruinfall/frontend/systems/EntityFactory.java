package com.Ruinfall.frontend.systems;

import com.Ruinfall.frontend.objects.enemies.Enemy;
import com.Ruinfall.frontend.objects.enemies.Fairy;
import com.Ruinfall.frontend.objects.enemies.FakeDragon;
import com.Ruinfall.frontend.objects.enemies.WaveMantis;
import com.Ruinfall.frontend.objects.items.Item;
import com.Ruinfall.frontend.objects.items.ItemType;
import com.badlogic.gdx.math.Rectangle;

/**
 * Factory for instantiating enemy and boss entities cleanly.
 */
public final class EntityFactory {
    private EntityFactory() {}

    public static FakeDragon createFakeDragon(
        float x,
        float y,
        String name,
        int hp,
        Rectangle arenaBounds
    ) {
        return new FakeDragon(
            x, y, name, hp, arenaBounds,
            FakeDragon.DEFAULT_SEGMENT_COUNT,
            FakeDragon.DEFAULT_SEGMENT_SPACING
        );
    }

    public static FakeDragon createFakeDragon(
        float x,
        float y,
        String name,
        int hp,
        Rectangle arenaBounds,
        int segmentCount,
        float segmentSpacing
    ) {
        return new FakeDragon(x, y, name, hp, arenaBounds, segmentCount, segmentSpacing);
    }

    public static WaveMantis createWaveMantis(float x, float y) {
        return new WaveMantis(x, y);
    }

    public static Enemy createFairy(String name, int hp) {
        return new Fairy(name, hp);
    }

    public static Item createItem(float x, float y, ItemType type) {
        return ItemFactory.createItem(x, y, type);
    }
}
