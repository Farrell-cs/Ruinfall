package com.Ruinfall.frontend.objects.patterns.entityStrategy;

import com.Ruinfall.frontend.objects.GameObject;
import com.Ruinfall.frontend.objects.enemies.FakeDragon;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;

/**
 * Stage 3 EntityMovementPattern for FakeDragon:
 * Aligns the elongated dragon into a central vertical bullet-hell column.
 */
public class DragonCoreColumnMovement implements EntityMovementPattern {
    private boolean aligned = false;
    private float moveSpeed = 30.0f;

    public void reset() {
        aligned = false;
    }

    @Override
    public void move(GameObject entity, float delta) {
        if (!(entity instanceof FakeDragon dragon)) {
            return;
        }
        Rectangle bounds = dragon.getMapBounds();
        float centerX = bounds.x + bounds.width * 0.5f;
        float maxSpan = Math.max(6.0f, bounds.height - 5.0f);
        float effectiveSpacing = Math.min(dragon.getSegmentSpacing(), maxSpan / Math.max(1, dragon.getSegments().size()));
        float columnHeight = dragon.getSegments().size() * effectiveSpacing;
        float topY = Math.min(bounds.y + bounds.height - 1.5f, bounds.y + 2.0f + columnHeight);

        if (!aligned) {
            float dx = centerX - dragon.getHeadCenterX();
            float dy = topY - dragon.getHeadCenterY();
            float dist = (float) Math.hypot(dx, dy);
            float step = moveSpeed * delta;
            if (dist <= step || dist < 0.15f) {
                dragon.setHeadCenter(centerX, topY);
                dragon.setCurrentHeadingRad(MathUtils.PI * 0.5f);
                aligned = true;
            } else {
                dragon.steerWithTurnRate(centerX, topY, moveSpeed, dragon.getOutsideTurnRateRad(), delta);
            }
        }
    }

    public boolean isAligned() {
        return aligned;
    }
}
