package com.Ruinfall.frontend.objects.patterns.entityStrategy;

import com.Ruinfall.frontend.objects.GameObject;
import com.Ruinfall.frontend.objects.enemies.FakeDragon;
import com.Ruinfall.frontend.systems.GameEventBus;
import com.Ruinfall.frontend.visuals.EffectManager;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;

/**
 * Stage 2 EntityMovementPattern for FakeDragon:
 * Ultra-fast teleport-dart sweeps (~2.1x-2.5x speed) combined with a Multi-Directional Blitz Sub-Phase
 * chaining 3-5 rapid consecutive teleport-darts (~0.25s telegraph -> lightning dash -> instant re-teleport)
 * across alternating horizontal, steep diagonal, and vertical dive axes.
 */
public class DragonDashSweepMovement implements EntityMovementPattern {
    public enum Phase {
        POSITION_AT_EDGE,
        TELEGRAPH,
        HYPER_DASH
    }

    public static final float MIN_TELEPORT_INTERVAL = 1.4f;
    public static final float MAX_TELEPORT_INTERVAL = 2.8f;
    public static final float MIN_TELEGRAPH_DURATION = 0.35f;
    public static final float MAX_TELEGRAPH_DURATION = 0.45f;
    public static final float BLITZ_TELEGRAPH_DURATION = 0.25f;
    public static final float BLITZ_RETELEPORT_DELAY = 0.06f;
    public static final int MIN_BLITZ_CHAIN = 3;
    public static final int MAX_BLITZ_CHAIN = 5;

    private static final float INITIAL_TELEPORT_DELAY_MIN = 0.45f;
    private static final float INITIAL_TELEPORT_DELAY_MAX = 0.72f;

    private static final float PERIPHERAL_MARGIN = 2.8f;
    private static final float PROWL_SPEED = 22.0f;
    private static final float BASE_DART_SPEED = 68.0f;
    private static final float MAX_DART_SPEED = 98.0f;
    private static final float DART_ACCEL = 95.0f;

    private static final float BLITZ_BASE_DART_SPEED = 80.0f;
    private static final float BLITZ_MAX_DART_SPEED = 112.0f;
    private static final float BLITZ_DART_ACCEL = 120.0f;

    private Phase phase = Phase.POSITION_AT_EDGE;
    private int currentDashDir = 1; // +1 rightward component, -1 leftward component
    private float currentDashSpeed = 0f;

    private float waitTimer = 0.55f;
    private float roamTargetX = 0f;
    private float roamTargetY = 8f;
    private boolean hasRoamTarget = false;

    private float anchorX;
    private float anchorY;
    private float riftX;
    private float riftY;
    private float aimTargetX;
    private float aimTargetY;
    private float dartDirX = 1f;
    private float dartDirY = 0f;
    private float aimAngleRad = 0f;
    private float plannedDartDistance = 40f;
    private float dartTraveledDistance = 0f;

    private float telegraphDuration = 0.40f;
    private float telegraphTimer = 0f;
    private int lastAnchorIndex = -1;
    private int teleportDartCount = 0;

    // Multi-Directional Blitz Sub-Phase state
    private boolean blitzActive = false;
    private int blitzShotsRemaining = 0;
    private int completedBlitzChains = 0;
    private int totalBlitzDarts = 0;
    private int normalDartsSinceBlitz = 0;
    private int lastBlitzAxis = -1; // 0 = horizontal sweep, 1 = steep diagonal, 2 = vertical dive

    public void reset() {
        phase = Phase.POSITION_AT_EDGE;
        currentDashSpeed = 0f;
        waitTimer = MathUtils.random(INITIAL_TELEPORT_DELAY_MIN, INITIAL_TELEPORT_DELAY_MAX);
        telegraphDuration = MathUtils.random(MIN_TELEGRAPH_DURATION, MAX_TELEGRAPH_DURATION);
        telegraphTimer = 0f;
        dartTraveledDistance = 0f;
        hasRoamTarget = false;
        lastAnchorIndex = -1;
        teleportDartCount = 0;
        blitzActive = false;
        blitzShotsRemaining = 0;
        completedBlitzChains = 0;
        totalBlitzDarts = 0;
        normalDartsSinceBlitz = 0;
        lastBlitzAxis = -1;
    }

    @Override
    public void move(GameObject entity, float delta) {
        if (!(entity instanceof FakeDragon dragon)) {
            return;
        }
        Rectangle bounds = dragon.getMapBounds();

        switch (phase) {
            case POSITION_AT_EDGE: {
                if (!blitzActive) {
                    updateProwlMotion(dragon, bounds, delta);
                }
                waitTimer -= delta;
                if (waitTimer <= 0f) {
                    executeSpontaneousTeleport(dragon, bounds);
                }
                break;
            }

            case TELEGRAPH: {
                telegraphTimer -= delta;
                dragon.setTelegraphing(true);
                dragon.setCurrentHeadingRad(aimAngleRad);
                float vib = MathUtils.sin(telegraphTimer * 68f) * 0.06f;
                dragon.setHeadCenter(anchorX - dartDirY * vib, anchorY + dartDirX * vib);
                if (telegraphTimer <= 0f) {
                    dragon.setTelegraphing(false);
                    dragon.setHeadCenter(anchorX, anchorY);
                    phase = Phase.HYPER_DASH;
                    currentDashSpeed = blitzActive ? BLITZ_BASE_DART_SPEED : BASE_DART_SPEED;
                    dartTraveledDistance = 0f;
                    teleportDartCount++;
                    if (blitzActive) {
                        totalBlitzDarts++;
                    }
                    dragon.onStage2DashLaunch();
                }
                break;
            }

            case HYPER_DASH: {
                dragon.setTelegraphing(false);
                float accel = blitzActive ? BLITZ_DART_ACCEL : DART_ACCEL;
                float peak = blitzActive ? BLITZ_MAX_DART_SPEED : MAX_DART_SPEED;
                currentDashSpeed = Math.min(peak, currentDashSpeed + accel * delta);
                float step = currentDashSpeed * delta;
                float nx = dragon.getHeadCenterX() + dartDirX * step;
                float ny = dragon.getHeadCenterY() + dartDirY * step;
                dragon.setHeadCenter(nx, ny);
                dragon.setCurrentHeadingRad(aimAngleRad);
                dartTraveledDistance += step;

                if (blitzActive) {
                    dragon.onStage2BlitzDashTick(delta);
                }

                if (dartTraveledDistance >= plannedDartDistance) {
                    if (blitzActive) {
                        dragon.onStage2BlitzTurn(currentDashDir);
                        blitzShotsRemaining--;
                        if (blitzShotsRemaining > 0) {
                            phase = Phase.POSITION_AT_EDGE;
                            currentDashSpeed = 0f;
                            waitTimer = BLITZ_RETELEPORT_DELAY;
                        } else {
                            blitzActive = false;
                            completedBlitzChains++;
                            normalDartsSinceBlitz = 0;
                            phase = Phase.POSITION_AT_EDGE;
                            currentDashSpeed = 0f;
                            waitTimer = MathUtils.random(MIN_TELEPORT_INTERVAL, MAX_TELEPORT_INTERVAL);
                            pickRoamTarget(bounds);
                        }
                    } else {
                        dragon.onStage2WallTurnaround(currentDashDir);
                        normalDartsSinceBlitz++;
                        phase = Phase.POSITION_AT_EDGE;
                        currentDashSpeed = 0f;
                        if (normalDartsSinceBlitz >= 1) {
                            blitzActive = true;
                            blitzShotsRemaining = MathUtils.random(MIN_BLITZ_CHAIN, MAX_BLITZ_CHAIN);
                            waitTimer = 0.35f;
                        } else {
                            waitTimer = MathUtils.random(MIN_TELEPORT_INTERVAL, MAX_TELEPORT_INTERVAL);
                            pickRoamTarget(bounds);
                        }
                    }
                }
                break;
            }
        }
    }

    private void updateProwlMotion(FakeDragon dragon, Rectangle bounds, float delta) {
        if (!hasRoamTarget
            || Math.hypot(roamTargetX - dragon.getHeadCenterX(), roamTargetY - dragon.getHeadCenterY()) < 2.4f) {
            pickRoamTarget(bounds);
        }
        float turnRate = dragon.isInsideMapBounds()
            ? dragon.getInsideTurnRateRad() * 1.65f
            : dragon.getOutsideTurnRateRad();
        dragon.steerWithTurnRate(roamTargetX, roamTargetY, PROWL_SPEED, turnRate, delta);
    }

    private void pickRoamTarget(Rectangle bounds) {
        roamTargetX = bounds.x + bounds.width * MathUtils.random(0.18f, 0.82f);
        roamTargetY = bounds.y + bounds.height * MathUtils.random(0.35f, 0.82f);
        hasRoamTarget = true;
    }

    private void executeSpontaneousTeleport(FakeDragon dragon, Rectangle bounds) {
        float px = MathUtils.clamp(dragon.getTargetX(), bounds.x + 1.5f, bounds.x + bounds.width - 1.5f);
        float py = MathUtils.clamp(dragon.getTargetY(), bounds.y + 1.4f, bounds.y + bounds.height - 1.4f);

        float leftX = bounds.x - PERIPHERAL_MARGIN;
        float rightX = bounds.x + bounds.width + PERIPHERAL_MARGIN;
        float topY = bounds.y + bounds.height + PERIPHERAL_MARGIN;
        float upperCornerY = bounds.y + bounds.height - 2.0f;
        float lowerCornerY = bounds.y + 2.6f;

        if (blitzActive) {
            // Alternate across Horizontal Sweep (0), Steep Diagonal (1), Vertical Dive (2)
            lastBlitzAxis = (lastBlitzAxis + 1) % 3;
            switch (lastBlitzAxis) {
                case 0 -> { // Horizontal flank sweep
                    boolean fromLeft = (currentDashDir < 0);
                    anchorX = fromLeft ? leftX : rightX;
                    anchorY = MathUtils.clamp(py + MathUtils.random(-1.4f, 1.4f), bounds.y + 2.2f, bounds.y + bounds.height - 2.0f);
                    aimTargetX = px;
                    aimTargetY = anchorY + MathUtils.random(-0.8f, 0.8f);
                }
                case 1 -> { // Steep diagonal corner/sky strike
                    int[] diagChoices = {0, 1, 2, 3, 6, 7};
                    int diag = diagChoices[MathUtils.random(diagChoices.length - 1)];
                    selectStandardAnchor(diag, bounds, px, py, leftX, rightX, topY, upperCornerY, lowerCornerY);
                    aimTargetX = px;
                    aimTargetY = py;
                }
                default -> { // High-speed vertical dive straight down through player X
                    anchorX = MathUtils.clamp(px + MathUtils.random(-2.2f, 2.2f), bounds.x + 4.0f, bounds.x + bounds.width - 4.0f);
                    anchorY = topY;
                    aimTargetX = px;
                    aimTargetY = bounds.y + 1.5f;
                }
            }
        } else {
            int anchorIdx = MathUtils.random(0, 7);
            if (anchorIdx == lastAnchorIndex) {
                anchorIdx = (anchorIdx + MathUtils.random(1, 7)) % 8;
            }
            lastAnchorIndex = anchorIdx;
            selectStandardAnchor(anchorIdx, bounds, px, py, leftX, rightX, topY, upperCornerY, lowerCornerY);
            aimTargetX = px;
            aimTargetY = py;
        }

        float dx = aimTargetX - anchorX;
        float dy = aimTargetY - anchorY;
        float len = (float) Math.hypot(dx, dy);
        if (len < 0.001f) {
            dartDirX = 1f;
            dartDirY = 0f;
        } else {
            dartDirX = dx / len;
            dartDirY = dy / len;
        }

        aimAngleRad = MathUtils.atan2(dartDirY, dartDirX);
        currentDashDir = (dartDirX >= 0f) ? 1 : -1;

        float riftT = Math.min(len * 0.5f, PERIPHERAL_MARGIN + 0.6f);
        riftX = MathUtils.clamp(anchorX + dartDirX * riftT, bounds.x + 0.5f, bounds.x + bounds.width - 0.5f);
        riftY = MathUtils.clamp(anchorY + dartDirY * riftT, bounds.y + 0.5f, bounds.y + bounds.height - 0.5f);

        Rectangle exitBounds = new Rectangle(
            bounds.x - 6.5f,
            bounds.y - 5.0f,
            bounds.width + 13.0f,
            bounds.height + 11.5f
        );
        plannedDartDistance = computeRayExitDistance(anchorX, anchorY, dartDirX, dartDirY, exitBounds);

        dragon.onStage2TeleportToAnchor(anchorX, anchorY, riftX, riftY, aimAngleRad);

        telegraphDuration = blitzActive
            ? BLITZ_TELEGRAPH_DURATION
            : MathUtils.random(MIN_TELEGRAPH_DURATION, MAX_TELEGRAPH_DURATION);
        telegraphTimer = telegraphDuration;
        phase = Phase.TELEGRAPH;
        currentDashSpeed = 0f;
        dragon.setTelegraphing(true);

        GameEventBus.getInstance().publish(
            GameEventBus.GameEvent.BOSS_STAGE2_TELEGRAPH,
            new EffectManager.PointPayload(riftX, riftY)
        );
    }

    private void selectStandardAnchor(
        int anchorIdx,
        Rectangle bounds,
        float px,
        float py,
        float leftX,
        float rightX,
        float topY,
        float upperCornerY,
        float lowerCornerY
    ) {
        switch (anchorIdx) {
            case 0 -> {
                anchorX = leftX;
                anchorY = upperCornerY - MathUtils.random(0f, 1.5f);
            }
            case 1 -> {
                anchorX = rightX;
                anchorY = upperCornerY - MathUtils.random(0f, 1.5f);
            }
            case 2 -> {
                anchorX = leftX;
                anchorY = lowerCornerY + MathUtils.random(0f, 1.8f);
            }
            case 3 -> {
                anchorX = rightX;
                anchorY = lowerCornerY + MathUtils.random(0f, 1.8f);
            }
            case 4 -> {
                anchorX = leftX;
                anchorY = MathUtils.clamp(py + MathUtils.random(-2.4f, 2.4f), bounds.y + 2.5f, bounds.y + bounds.height - 2.2f);
            }
            case 5 -> {
                anchorX = rightX;
                anchorY = MathUtils.clamp(py + MathUtils.random(-2.4f, 2.4f), bounds.y + 2.5f, bounds.y + bounds.height - 2.2f);
            }
            case 6 -> {
                anchorX = bounds.x + bounds.width * MathUtils.random(0.14f, 0.36f);
                anchorY = topY;
            }
            default -> {
                anchorX = bounds.x + bounds.width * MathUtils.random(0.64f, 0.86f);
                anchorY = topY;
            }
        }
    }

    private static float computeRayExitDistance(float ox, float oy, float dx, float dy, Rectangle box) {
        float tMaxX = Float.POSITIVE_INFINITY;
        if (Math.abs(dx) > 0.0001f) {
            float tx1 = (box.x - ox) / dx;
            float tx2 = (box.x + box.width - ox) / dx;
            tMaxX = Math.max(tx1, tx2);
        }
        float tMaxY = Float.POSITIVE_INFINITY;
        if (Math.abs(dy) > 0.0001f) {
            float ty1 = (box.y - oy) / dy;
            float ty2 = (box.y + box.height - oy) / dy;
            tMaxY = Math.max(ty1, ty2);
        }
        float exit = Math.min(tMaxX, tMaxY);
        if (!Float.isFinite(exit) || exit < 12f) {
            return Math.max(box.width, box.height) + 12f;
        }
        return exit;
    }

    public Phase getPhase() {
        return phase;
    }

    public float getCurrentDashSpeed() {
        return currentDashSpeed;
    }

    public int getCurrentDashDir() {
        return currentDashDir;
    }

    public boolean isAimTelegraphActive() {
        return phase == Phase.TELEGRAPH;
    }

    public boolean isBlitzActive() {
        return blitzActive;
    }

    public boolean isBlitzTelegraph() {
        return phase == Phase.TELEGRAPH && blitzActive;
    }

    public int getBlitzShotsRemaining() {
        return blitzShotsRemaining;
    }

    public int getCompletedBlitzChains() {
        return completedBlitzChains;
    }

    public int getTotalBlitzDarts() {
        return totalBlitzDarts;
    }

    public float getTelegraphProgress() {
        if (telegraphDuration <= 0f) return 1f;
        return 1f - MathUtils.clamp(telegraphTimer / telegraphDuration, 0f, 1f);
    }

    public float getTelegraphDuration() {
        return telegraphDuration;
    }

    public float getRiftX() {
        return riftX;
    }

    public float getRiftY() {
        return riftY;
    }

    public float getAimTargetX() {
        return aimTargetX;
    }

    public float getAimTargetY() {
        return aimTargetY;
    }

    public float getDartDirX() {
        return dartDirX;
    }

    public float getDartDirY() {
        return dartDirY;
    }

    public int getTeleportDartCount() {
        return teleportDartCount;
    }

    public float getWaitTimer() {
        return waitTimer;
    }
}
