package com.Ruinfall.frontend.objects.patterns.entityStrategy;

import com.Ruinfall.frontend.objects.GameObject;
import com.Ruinfall.frontend.objects.enemies.FakeDragon;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;

/**
 * Stage 3 EntityMovementPattern for FakeDragon:
 * Aligns the elongated dragon into a vertical bullet-hell column, then periodically performs a
 * blink rush: a 0.60s spatial-rift telegraph is shown near the player's current position before
 * relocating, with 4.5s-6.5s cooldown windows between blinks so the player can hunt shield pillars.
 */
public class DragonCoreColumnMovement implements EntityMovementPattern {
    public enum BlinkPhase {
        IDLE,
        TELEGRAPH
    }

    public static final float TELEGRAPH_MIN = 0.60f;
    public static final float TELEGRAPH_MAX = 0.60f;
    public static final float FIRST_BLINK_DELAY = 4.5f;
    public static final float BLINK_INTERVAL_MIN = 4.5f;
    public static final float BLINK_INTERVAL_MAX = 6.5f;
    public static final float OFFSET_MIN = 3.5f;
    public static final float OFFSET_MAX = 6.0f;
    public static final float MIN_SEPARATION = 3.0f;
    private static final float EDGE_MARGIN = 4.0f;

    private boolean aligned = false;
    private float moveSpeed = 30.0f;

    private float columnCenterX = Float.NaN;
    private BlinkPhase phase = BlinkPhase.IDLE;
    private float blinkCooldown = FIRST_BLINK_DELAY;
    private float telegraphTimer = 0f;
    private float telegraphDuration = 0.60f;
    private float destX = 0f;
    private float destY = 0f;
    private int blinkCount = 0;

    public void reset() {
        aligned = false;
        columnCenterX = Float.NaN;
        phase = BlinkPhase.IDLE;
        blinkCooldown = FIRST_BLINK_DELAY;
        telegraphTimer = 0f;
        blinkCount = 0;
    }

    /**
     * Immediately marks the column aligned at {@code x} inside active arena bounds so
     * Stage 3 entry/restart never starts off-bounds or collapsed.
     */
    public void snapAlignedAt(float x) {
        this.columnCenterX = x;
        this.aligned = true;
        this.phase = BlinkPhase.IDLE;
        this.blinkCooldown = FIRST_BLINK_DELAY;
        this.telegraphTimer = 0f;
    }

    @Override
    public void move(GameObject entity, float delta) {
        if (!(entity instanceof FakeDragon dragon)) {
            return;
        }
        Rectangle bounds = dragon.getMapBounds();
        float centerX = getColumnCenterX(bounds.x + bounds.width * 0.5f);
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
            return;
        }

        switch (phase) {
            case IDLE:
                blinkCooldown -= delta;
                if (blinkCooldown <= 0f) {
                    beginTelegraph(dragon, bounds);
                }
                break;
            case TELEGRAPH:
                telegraphTimer -= delta;
                if (telegraphTimer <= 0f) {
                    executeBlink(dragon);
                }
                break;
        }
    }

    private void beginTelegraph(FakeDragon dragon, Rectangle bounds) {
        float px = dragon.getTargetX();
        float py = dragon.getTargetY();
        float minX = bounds.x + EDGE_MARGIN;
        float maxX = bounds.x + bounds.width - EDGE_MARGIN;
        float arenaCenter = bounds.x + bounds.width * 0.5f;

        float offset = MathUtils.random(OFFSET_MIN, OFFSET_MAX);
        float side = MathUtils.randomBoolean() ? 1f : -1f;
        float candidate = px + side * offset;
        if (candidate < minX || candidate > maxX) {
            side = -side;
            candidate = px + side * offset;
        }
        candidate = MathUtils.clamp(candidate, minX, maxX);
        if (Math.abs(candidate - px) < MIN_SEPARATION) {
            candidate = MathUtils.clamp(px + (px > arenaCenter ? -offset : offset), minX, maxX);
        }

        destX = candidate;
        destY = MathUtils.clamp(py, bounds.y + 2.0f, bounds.y + bounds.height - 2.0f);
        telegraphDuration = MathUtils.random(TELEGRAPH_MIN, TELEGRAPH_MAX);
        telegraphTimer = telegraphDuration;
        phase = BlinkPhase.TELEGRAPH;
        dragon.onStage3BlinkTelegraph(destX, destY);
    }

    private void executeBlink(FakeDragon dragon) {
        float fromX = getColumnCenterX(dragon.getMapBounds().x + dragon.getMapBounds().width * 0.5f);
        columnCenterX = destX;
        phase = BlinkPhase.IDLE;
        blinkCooldown = MathUtils.random(BLINK_INTERVAL_MIN, BLINK_INTERVAL_MAX);
        blinkCount++;
        dragon.onStage3BlinkArrive(fromX, destX, destY);
    }

    /**
     * Horizontal center of the Stage 3 vertical column (arena center until the first blink).
     */
    public float getColumnCenterX(float fallbackCenterX) {
        if (Float.isNaN(columnCenterX)) {
            columnCenterX = fallbackCenterX;
        }
        return columnCenterX;
    }

    public void setColumnCenterX(float x) {
        this.columnCenterX = x;
        this.aligned = true;
    }

    public boolean isAligned() {
        return aligned;
    }

    public BlinkPhase getBlinkPhase() {
        return phase;
    }

    public boolean isTelegraphing() {
        return phase == BlinkPhase.TELEGRAPH;
    }

    public float getTelegraphProgress() {
        if (phase != BlinkPhase.TELEGRAPH || telegraphDuration <= 0f) {
            return 0f;
        }
        return MathUtils.clamp(1f - telegraphTimer / telegraphDuration, 0f, 1f);
    }

    public float getTelegraphDuration() {
        return telegraphDuration;
    }

    public float getDestX() {
        return destX;
    }

    public float getDestY() {
        return destY;
    }

    public int getBlinkCount() {
        return blinkCount;
    }

    public float getBlinkCooldown() {
        return blinkCooldown;
    }
}
