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
    private static final float VIEW_EXIT_PAD = 1.0f;
    private static final float ARRIVAL_VIEW_MARGIN = 4.5f;
    private static final float EXIT_BURROW_SPEED = 72.0f;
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
    private boolean retreatingToExitView = false;
    private float exitTargetX = 0f;
    private float exitTargetY = 0f;
    private boolean turnaroundBurstFired = false;
    private final Rectangle scratchExitBounds = new Rectangle();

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
        retreatingToExitView = false;
        turnaroundBurstFired = false;
    }

    @Override
    public void move(GameObject entity, float delta) {
        if (!(entity instanceof FakeDragon dragon)) {
            return;
        }
        Rectangle bounds = dragon.getMapBounds();

        switch (phase) {
            case POSITION_AT_EDGE: {
                if (waitTimer > 0f) {
                    waitTimer -= delta;
                    if (!blitzActive) {
                        updateProwlMotion(dragon, bounds, delta);
                    } else if (!dragon.isCompletelyOutOfPlayerView(VIEW_EXIT_PAD)) {
                        float step = BLITZ_BASE_DART_SPEED * delta;
                        dragon.setHeadCenter(
                            dragon.getHeadCenterX() + dartDirX * step,
                            dragon.getHeadCenterY() + dartDirY * step
                        );
                    }
                } else if (dragon.isCompletelyOutOfPlayerView(VIEW_EXIT_PAD)) {
                    retreatingToExitView = false;
                    executeSpontaneousTeleport(dragon, bounds);
                } else {
                    if (!retreatingToExitView) {
                        retreatingToExitView = true;
                        chooseOffscreenExitTarget(dragon);
                    }
                    float exitSpeed = blitzActive ? BLITZ_BASE_DART_SPEED : EXIT_BURROW_SPEED;
                    dragon.steerWithTurnRate(exitTargetX, exitTargetY, exitSpeed, 16.0f, delta);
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
                    turnaroundBurstFired = false;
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

                if (dartTraveledDistance >= plannedDartDistance && !turnaroundBurstFired) {
                    turnaroundBurstFired = true;
                    if (blitzActive) {
                        dragon.onStage2BlitzTurn(currentDashDir);
                    } else {
                        dragon.onStage2WallTurnaround(currentDashDir);
                    }
                }

                boolean dashDone = dartTraveledDistance >= plannedDartDistance
                    && (dragon.isCompletelyOutOfPlayerView(VIEW_EXIT_PAD)
                        || dartTraveledDistance >= plannedDartDistance + 85.0f);

                if (dashDone) {
                    if (blitzActive) {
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

    private void chooseOffscreenExitTarget(FakeDragon dragon) {
        if (blitzActive) {
            exitTargetX = dragon.getHeadCenterX() + dartDirX * 120.0f;
            exitTargetY = dragon.getHeadCenterY() + dartDirY * 120.0f;
            return;
        }
        Rectangle bounds = dragon.getMapBounds();
        Rectangle view = dragon.getEffectivePlayerViewBounds();
        float hx = dragon.getHeadCenterX();
        float hy = dragon.getHeadCenterY();
        float heading = dragon.getCurrentHeadingRad();

        float leftTurn = angleDiff(MathUtils.PI, heading);
        float rightTurn = angleDiff(0f, heading);
        float topTurn = angleDiff(MathUtils.PI * 0.5f, heading);
        float bottomTurn = angleDiff(-MathUtils.PI * 0.5f, heading);

        float viewMidX = view.x + view.width * 0.5f;
        // Slight tie-breaker toward nearest side if heading points downward
        if (hx < viewMidX) {
            leftTurn -= 0.08f;
        } else {
            rightTurn -= 0.08f;
        }

        if (view.y > bounds.y + 4.0f
            && bottomTurn < leftTurn
            && bottomTurn < rightTurn
            && bottomTurn < topTurn) {
            exitTargetX = hx;
            exitTargetY = view.y - 120.0f;
        } else if (leftTurn <= rightTurn && leftTurn <= topTurn) {
            exitTargetX = view.x - 120.0f;
            exitTargetY = hy;
        } else if (rightTurn <= leftTurn && rightTurn <= topTurn) {
            exitTargetX = view.x + view.width + 120.0f;
            exitTargetY = hy;
        } else {
            exitTargetX = hx;
            exitTargetY = view.y + view.height + 120.0f;
        }
    }

    private static float angleDiff(float a, float b) {
        float d = a - b;
        while (d > MathUtils.PI) d -= MathUtils.PI2;
        while (d < -MathUtils.PI) d += MathUtils.PI2;
        return Math.abs(d);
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
        roamTargetY = bounds.y + bounds.height * MathUtils.random(0.24f, 0.88f);
        hasRoamTarget = true;
    }

    private void executeSpontaneousTeleport(FakeDragon dragon, Rectangle bounds) {
        Rectangle view = dragon.getEffectivePlayerViewBounds();
        float px = MathUtils.clamp(dragon.getTargetX(), bounds.x + 1.5f, bounds.x + bounds.width - 1.5f);
        float py = MathUtils.clamp(dragon.getTargetY(), bounds.y + 1.4f, bounds.y + bounds.height - 1.4f);

        float leftX = view.x - ARRIVAL_VIEW_MARGIN;
        float rightX = view.x + view.width + ARRIVAL_VIEW_MARGIN;
        float topY = view.y + view.height + ARRIVAL_VIEW_MARGIN;
        float bottomY = view.y - ARRIVAL_VIEW_MARGIN;
        float lowerCornerY = Math.max(bounds.y + 2.2f, view.y + 2.2f);
        float upperCornerY = Math.min(bounds.y + bounds.height - 1.5f, view.y + view.height - 1.5f);
        upperCornerY = Math.max(lowerCornerY + 1.0f, upperCornerY);

        if (blitzActive) {
            // Alternate across Horizontal Sweep (0), Steep Diagonal (1), Vertical Dive/Ascent (2)
            lastBlitzAxis = (lastBlitzAxis + 1) % 3;
            switch (lastBlitzAxis) {
                case 0 -> { // Horizontal flank sweep
                    boolean fromLeft = (currentDashDir < 0);
                    anchorX = fromLeft ? leftX : rightX;
                    anchorY = MathUtils.clamp(py + MathUtils.random(-1.4f, 1.4f), lowerCornerY, upperCornerY);
                    aimTargetX = px;
                    aimTargetY = anchorY + MathUtils.random(-0.8f, 0.8f);
                }
                case 1 -> { // Steep diagonal corner/sky strike
                    int[] diagChoices = {0, 1, 2, 3, 6, 7};
                    int diag = diagChoices[MathUtils.random(diagChoices.length - 1)];
                    selectStandardAnchor(diag, bounds, view, px, py, leftX, rightX, topY, bottomY, upperCornerY, lowerCornerY);
                    aimTargetX = px;
                    aimTargetY = py;
                }
                default -> { // High-speed vertical dive or high-altitude upward ambush through player X
                    anchorX = MathUtils.clamp(px + MathUtils.random(-2.2f, 2.2f), bounds.x + 4.0f, bounds.x + bounds.width - 4.0f);
                    if (py > bounds.y + bounds.height * 0.42f && MathUtils.randomBoolean(0.45f)) {
                        anchorY = bottomY;
                        aimTargetX = px;
                        aimTargetY = Math.min(bounds.y + bounds.height - 1.5f, view.y + view.height - 1.5f);
                    } else {
                        anchorY = topY;
                        aimTargetX = px;
                        aimTargetY = Math.max(bounds.y + 1.5f, view.y + 1.5f);
                    }
                }
            }
        } else {
            int anchorIdx = MathUtils.random(0, 7);
            if (anchorIdx == lastAnchorIndex) {
                anchorIdx = (anchorIdx + MathUtils.random(1, 7)) % 8;
            }
            lastAnchorIndex = anchorIdx;
            selectStandardAnchor(anchorIdx, bounds, view, px, py, leftX, rightX, topY, bottomY, upperCornerY, lowerCornerY);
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

        // Guarantee off-screen arrival for head AND every trailing segment
        float px1 = view.x - ARRIVAL_VIEW_MARGIN;
        float px2 = view.x + view.width + ARRIVAL_VIEW_MARGIN;
        float py1 = view.y - ARRIVAL_VIEW_MARGIN;
        float py2 = view.y + view.height + ARRIVAL_VIEW_MARGIN;
        float tx = (dartDirX > 0.0001f) ? (aimTargetX - px1) / dartDirX
                 : (dartDirX < -0.0001f) ? (px2 - aimTargetX) / (-dartDirX)
                 : Float.POSITIVE_INFINITY;
        float ty = (dartDirY > 0.0001f) ? (aimTargetY - py1) / dartDirY
                 : (dartDirY < -0.0001f) ? (py2 - aimTargetY) / (-dartDirY)
                 : Float.POSITIVE_INFINITY;
        float minBackDist = Math.min(tx, ty);
        if (Float.isFinite(minBackDist) && len < minBackDist + 1.0f) {
            float pushDist = minBackDist + 1.0f;
            anchorX = aimTargetX - dartDirX * pushDist;
            anchorY = aimTargetY - dartDirY * pushDist;
            len = pushDist;
        }

        aimAngleRad = MathUtils.atan2(dartDirY, dartDirX);
        currentDashDir = (dartDirX >= 0f) ? 1 : -1;

        float visMinX = Math.max(bounds.x + 0.8f, view.x + 0.8f);
        float visMaxX = Math.min(bounds.x + bounds.width - 0.8f, view.x + view.width - 0.8f);
        if (visMinX > visMaxX) {
            visMinX = bounds.x + 0.8f;
            visMaxX = bounds.x + bounds.width - 0.8f;
        }
        float visMinY = Math.max(bounds.y + 0.8f, view.y + 0.8f);
        float visMaxY = Math.min(bounds.y + bounds.height - 0.8f, view.y + view.height - 0.8f);
        if (visMinY > visMaxY) {
            visMinY = bounds.y + 0.8f;
            visMaxY = bounds.y + bounds.height - 0.8f;
        }

        float tEnter = 0f;
        if (Math.abs(dartDirX) > 0.0001f) {
            float tx1 = (visMinX - anchorX) / dartDirX;
            float tx2 = (visMaxX - anchorX) / dartDirX;
            tEnter = Math.max(tEnter, Math.min(tx1, tx2));
        }
        if (Math.abs(dartDirY) > 0.0001f) {
            float ty1 = (visMinY - anchorY) / dartDirY;
            float ty2 = (visMaxY - anchorY) / dartDirY;
            tEnter = Math.max(tEnter, Math.min(ty1, ty2));
        }
        if (!Float.isFinite(tEnter) || tEnter <= 0f || tEnter > len) {
            tEnter = len * 0.5f;
        }
        riftX = MathUtils.clamp(anchorX + dartDirX * tEnter, visMinX, visMaxX);
        riftY = MathUtils.clamp(anchorY + dartDirY * tEnter, visMinY, visMaxY);

        scratchExitBounds.set(
            view.x - 4.0f,
            view.y - 4.0f,
            view.width + 8.0f,
            view.height + 8.0f
        );
        plannedDartDistance = computeRayExitDistance(anchorX, anchorY, dartDirX, dartDirY, scratchExitBounds);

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
        Rectangle view,
        float px,
        float py,
        float leftX,
        float rightX,
        float topY,
        float bottomY,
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
                anchorY = MathUtils.clamp(py + MathUtils.random(-2.4f, 2.4f), lowerCornerY, upperCornerY);
            }
            case 5 -> {
                anchorX = rightX;
                anchorY = MathUtils.clamp(py + MathUtils.random(-2.4f, 2.4f), lowerCornerY, upperCornerY);
            }
            case 6 -> {
                float minX6 = view.x + view.width * 0.12f;
                float maxX6 = view.x + view.width * 0.36f;
                anchorX = MathUtils.clamp(MathUtils.random(minX6, maxX6), bounds.x + 2.0f, bounds.x + bounds.width - 2.0f);
                anchorY = topY;
            }
            default -> {
                if (py > bounds.y + bounds.height * 0.45f && MathUtils.randomBoolean(0.5f)) {
                    float minX7 = view.x + view.width * 0.18f;
                    float maxX7 = view.x + view.width * 0.82f;
                    anchorX = MathUtils.clamp(MathUtils.random(minX7, maxX7), bounds.x + 2.0f, bounds.x + bounds.width - 2.0f);
                    anchorY = bottomY;
                } else {
                    float minX7 = view.x + view.width * 0.64f;
                    float maxX7 = view.x + view.width * 0.88f;
                    anchorX = MathUtils.clamp(MathUtils.random(minX7, maxX7), bounds.x + 2.0f, bounds.x + bounds.width - 2.0f);
                    anchorY = topY;
                }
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
