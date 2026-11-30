package com.Ruinfall.frontend.objects.enemies;

import com.badlogic.gdx.math.Rectangle;

/**
 * Compatibility alias extending {@link FakeDragon} (Eocaecilia).
 * Preserved so legacy callers referencing WormBoss continue to work seamlessly.
 */
public class WormBoss extends FakeDragon {
    public WormBoss(String name, int hp) {
        super(name, hp);
    }

    public WormBoss(float x, float y, String name, int hp) {
        super(x, y, name, hp);
    }

    public WormBoss(
        float x,
        float y,
        String name,
        int hp,
        Rectangle mapBounds,
        int segmentCount,
        float segmentSpacing
    ) {
        super(x, y, name, hp, mapBounds, segmentCount, segmentSpacing);
    }
}
