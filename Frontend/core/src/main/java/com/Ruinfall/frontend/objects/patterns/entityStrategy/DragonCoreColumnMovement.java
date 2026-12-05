package com.Ruinfall.frontend.objects.patterns.entityStrategy;

import com.Ruinfall.frontend.objects.GameObject;
import com.Ruinfall.frontend.objects.enemies.FakeDragon;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;

/**
 * Stage 3 EntityMovementPattern for FakeDragon:
 * 1) On scripted Stage 2 -> Stage 3 release, keeps serpentine movement while diving swiftly away until
 *    completely outside the player's camera view ({@link BlinkPhase#EXITING_VIEW_BEFORE_VERTICAL}).
 * 2) Once off-screen, aligns the elongated dragon vertically and rises smoothly into the sanctum
 *    ({@link BlinkPhase#EMERGING_VERTICAL}).
 * 3) Once aligned, periodically performs a blink rush: a 0.60s spatial-rift telegraph near the player's
 *    position before relocating when completely out of view.
 */
public class DragonCoreColumnMovement implements EntityMovementPattern {
    public enum BlinkPhase {
        EXITING_VIEW_BEFORE_VERTICAL,
        EMERGING_VERTICAL,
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
    public static final float EXIT_VIEW_SPEED = 78.0f;
    public static final float EXIT_VIEW_TURN_RATE = 14.0f;
    public static final float EMERGE_DURATION = 0.42f;
    public static final float OUT_OF_VIEW_PAD = 0.5f;
    private static final float EDGE_MARGIN = 4.0f;

    private boolean aligned = false;
    private float moveSpeed = 30.0f;

    private float columnCenterX = Float.NaN;
    private BlinkPhase phase = BlinkPhase.IDLE;
    private float blinkCooldown = FIRST_BLINK_DELAY;
    private float telegraphTimer = 0f;
    private float telegraphDuration = 0.60f;
    private float emergeTimer = 0f;
    private float exitDirX = 0.58f;
    private float exitDirY = -0.82f;
    private float destX = 0f;
    private float destY = 0f;
    private int blinkCount = 0;

    public void reset() {
        aligned = false;
        columnCenterX = Float.NaN;
        phase = BlinkPhase.IDLE;
        blinkCooldown = FIRST_BLINK_DELAY;
        telegraphTimer = 0f;
        emergeTimer = 0f;
        exitDirX = 0.58f;
        exitDirY = -0.82f;
        blinkCount = 0;
    }

    /**
     * Enters continuous serpentine exit movement away from the player's view before converting
     * FakeDragon into a Stage 3 vertical column.
     */
    public void beginExitBeforeVertical(FakeDragon dragon) {
        this.aligned = false;
        this.columnCenterX = Float.NaN;
        this.phase = BlinkPhase.EXITING_VIEW_BEFORE_VERTICAL;
        this.blinkCooldown = FIRST_BLINK_DELAY;
        this.telegraphTimer = 0f;
        this.emergeTimer = 0f;
        if (dragon != null) {
            Rectangle view = dragon.getEffectivePlayerViewBounds();
            Rectangle bounds = dragon.getMapBounds();
            float viewCx = view.x + view.width * 0.5f;
            float arenaCx = bounds.x + bounds.width * 0.5f;
            float signX = (Math.abs(dragon.getHeadCenterX() - viewCx) >= 1.0f)
                ? (dragon.getHeadCenterX() >= viewCx ? 1f : -1f)
                : (viewCx <= arenaCx ? 1f : -1f);
            float dx = signX * 0.58f;
            float dy = -0.82f;
            float len = (float) Math.hypot(dx, dy);
            this.exitDirX = dx / len;
            this.exitDirY = dy / len;
        }
    }

    /**
     * Advances continuous serpentine exit motion away from camera view.
     */
    public void stepSerpentineExit(FakeDragon dragon, float delta) {
        if (dragon == null) {
            return;
        }
        dragon.steerWithTurnRate(
            dragon.getHeadCenterX() + exitDirX * 60.0f,
            dragon.getHeadCenterY() + exitDirY * 60.0f,
            EXIT_VIEW_SPEED,
            EXIT_VIEW_TURN_RATE,
            delta
        );
    }

    /**
     * Immediately marks the column aligned at {@code x} inside active arena bounds so
     * direct Stage 3 checkpoint respawns never start off-bounds or collapsed.
     */
    public void snapAlignedAt(float x) {
        this.columnCenterX = x;
        this.aligned = true;
        this.phase = BlinkPhase.IDLE;
        this.blinkCooldown = FIRST_BLINK_DELAY;
        this.telegraphTimer = 0f;
        this.emergeTimer = 0f;
    }

    @Override
    public void move(GameObject entity, float delta) {
        if (!(entity instanceof FakeDragon dragon)) {
            return;
        }
        Rectangle bounds = dragon.getMapBounds();
        float topY = computeColumnTopY(dragon, bounds);

        if (phase == BlinkPhase.EXITING_VIEW_BEFORE_VERTICAL) {
            if (!dragon.isCompletelyOutOfPlayerView(OUT_OF_VIEW_PAD)) {
                stepSerpentineExit(dragon, delta);
                return;
            }
            float targetX = bounds.x + bounds.width * 0.5f;
            this.columnCenterX = targetX;
            this.aligned = true;
            this.emergeTimer = 0f;
            this.phase = BlinkPhase.EMERGING_VERTICAL;
            this.blinkCooldown = FIRST_BLINK_DELAY;
            dragon.onStage3OffscreenVerticalAlign(targetX, topY);
            return;
        }

        float centerX = getColumnCenterX(bounds.x + bounds.width * 0.5f);

        if (phase == BlinkPhase.EMERGING_VERTICAL) {
            emergeTimer += delta;
            float t = MathUtils.clamp(emergeTimer / EMERGE_DURATION, 0f, 1f);
            float u = t * t * (3f - 2f * t);
            float emergedY = MathUtils.lerp(bounds.y + 2.5f, topY, u);
            dragon.setCurrentHeadingRad(MathUtils.PI * 0.5f);
            dragon.alignVerticalColumn(centerX, emergedY, t < 1f);
            if (emergeTimer >= EMERGE_DURATION) {
                phase = BlinkPhase.IDLE;
                blinkCooldown = FIRST_BLINK_DELAY;
            }
            return;
        }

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
                blinkCooldown = Math.max(0f, blinkCooldown - delta);
                if (blinkCooldown <= 0f && dragon.isCompletelyOutOfPlayerView(OUT_OF_VIEW_PAD)) {
                    beginTelegraph(dragon, bounds);
                }
                break;
            case TELEGRAPH:
                telegraphTimer -= delta;
                if (telegraphTimer <= 0f) {
                    if (dragon.isCompletelyOutOfPlayerView(OUT_OF_VIEW_PAD)) {
                        executeBlink(dragon);
                    } else {
                        phase = BlinkPhase.IDLE;
                        blinkCooldown = 0.4f;
                    }
                }
                break;
            default:
                break;
        }
    }

    private float computeColumnTopY(FakeDragon dragon, Rectangle bounds) {
        float maxSpan = Math.max(6.0f, bounds.height - 5.0f);
        float effectiveSpacing = Math.min(dragon.getSegmentSpacing(), maxSpan / Math.max(1, dragon.getSegments().size()));
        float columnHeight = dragon.getSegments().size() * effectiveSpacing;
        return Math.min(bounds.y + bounds.height - 1.5f, bounds.y + 2.0f + columnHeight);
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

    public boolean isExitingViewBeforeVertical() {
        return phase == BlinkPhase.EXITING_VIEW_BEFORE_VERTICAL;
    }

    public boolean isEmergingVertical() {
        return phase == BlinkPhase.EMERGING_VERTICAL;
    }

    public float getEmergeProgress() {
        if (phase != BlinkPhase.EMERGING_VERTICAL || EMERGE_DURATION <= 0f) {
            return phase == BlinkPhase.EXITING_VIEW_BEFORE_VERTICAL ? 0f : 1f;
        }
        return MathUtils.clamp(emergeTimer / EMERGE_DURATION, 0f, 1f);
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
