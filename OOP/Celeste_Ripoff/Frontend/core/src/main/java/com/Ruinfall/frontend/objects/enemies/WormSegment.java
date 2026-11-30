package com.Ruinfall.frontend.objects.enemies;

import com.badlogic.gdx.graphics.Color;

/**
 * Compatibility alias extending {@link DragonSegment}.
 */
public class WormSegment extends DragonSegment {
    public WormSegment(WormBoss owner, int segmentIndex, float x, float y, float width, float height, Color color) {
        super(owner, segmentIndex, x, y, width, height, color, false);
    }
}
