package com.Ruinfall.frontend.objects.patterns.entityStrategy;

import com.Ruinfall.frontend.core.MovementMath;
import com.Ruinfall.frontend.objects.GameObject;
import com.Ruinfall.frontend.objects.enemies.FakeDragon;
import com.Ruinfall.frontend.systems.GameEventBus;
import com.Ruinfall.frontend.visuals.EffectManager;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;

/**
 * Stage 2 EntityMovementPattern for FakeDragon:
 * Aggressive edge-coiling telegraph (0.35s-0.5s) followed by an explosive,
 * hyper-fast horizontal/diagonal dash across the arena with randomized peak acceleration.
 */
public class DragonDashSweepMovement implements EntityMovementPattern {
    public enum Phase {
        POSITION_AT_EDGE,
        TELEGRAPH,
        HYPER_DASH
    }

    private Phase phase = Phase.POSITION_AT_EDGE;
    private int dashDirection = 1; // +1 = left-to-right, -1 = right-to-left
    private float sideMargin = 5.5f;

    private float positionSpeed = 30.0f;
    private float dashPeakSpeed = 48.0f;
    private float dashBaseAccel = 135.0f;
    private float currentDashSpeed = 0f;
    private float accelMultiplier = 1.0f;

    private float telegraphDuration = 0.42f;
    private float telegraphTimer = 0f;
    private float dashTargetY = 8.0f;

    public void reset() {
        phase = Phase.POSITION_AT_EDGE;
        currentDashSpeed = 0f;
        telegraphTimer = 0f;
        rerollDashParameters();
    }

    private void rerollDashParameters() {
        this.accelMultiplier = MathUtils.random(0.75f, 1.45f);
        this.telegraphDuration = MathUtils.random(0.35f, 0.50f);
        this.dashPeakSpeed = 46.0f * MathUtils.random(0.92f, 1.15f);
    }

    @Override
    public void move(GameObject entity, float delta) {
        if (!(entity instanceof FakeDragon dragon)) {
            return;
        }
        Rectangle bounds = dragon.getMapBounds();
        float leftStagingX = bounds.x - sideMargin;
        float rightStagingX = bounds.x + bounds.width + sideMargin;

        switch (phase) {
            case POSITION_AT_EDGE: {
                float destX = (dashDirection > 0) ? leftStagingX : rightStagingX;
                float destY = MathUtils.clamp(dragon.getTargetY(), bounds.y + 1.4f, bounds.y + bounds.height - 1.4f);
                dragon.steerWithTurnRate(destX, destY, positionSpeed, dragon.getOutsideTurnRateRad(), delta);

                if (Math.hypot(destX - dragon.getHeadCenterX(), destY - dragon.getHeadCenterY()) < 1.1f) {
                    phase = Phase.TELEGRAPH;
                    rerollDashParameters();
                    telegraphTimer = telegraphDuration;
                    currentDashSpeed = 6.0f;
                    // Aim slightly diagonally toward player's current elevation on exit
                    float minExitY = bounds.y + 1.5f;
                    float maxExitY = bounds.y + bounds.height - 1.5f;
                    dashTargetY = MathUtils.clamp(dragon.getTargetY() + MathUtils.random(-1.6f, 1.6f), minExitY, maxExitY);
                    dragon.setCurrentHeadingRad((dashDirection > 0) ? 0f : MathUtils.PI);
                    GameEventBus.getInstance().publish(
                        GameEventBus.GameEvent.BOSS_STAGE2_TELEGRAPH,
                        new EffectManager.PointPayload(dragon.getHeadCenterX(), dragon.getHeadCenterY())
                    );
                }
                break;
            }

            case TELEGRAPH: {
                telegraphTimer -= delta;
                dragon.setTelegraphing(true);
                // Slight coiling vibration while telegraphing
                float jitterY = MathUtils.sin(telegraphTimer * 48f) * 0.04f;
                dragon.setHeadCenter(dragon.getHeadCenterX(), dragon.getHeadCenterY() + jitterY);
                if (telegraphTimer <= 0f) {
                    dragon.setTelegraphing(false);
                    phase = Phase.HYPER_DASH;
                    dragon.onStage2DashLaunch();
                }
                break;
            }

            case HYPER_DASH: {
                dragon.setTelegraphing(false);
                currentDashSpeed = MovementMath.computeVariableSpeed(
                    currentDashSpeed, dashPeakSpeed, dashBaseAccel, accelMultiplier, delta
                );
                float exitTargetX = (dashDirection > 0) ? rightStagingX : leftStagingX;
                dragon.steerWithTurnRate(exitTargetX, dashTargetY, currentDashSpeed, 2.2f, delta);

                if ((dashDirection > 0 && dragon.getHeadCenterX() >= rightStagingX)
                    || (dashDirection < 0 && dragon.getHeadCenterX() <= leftStagingX)) {
                    dragon.onStage2WallTurnaround(dashDirection);
                    dashDirection = -dashDirection;
                    phase = Phase.POSITION_AT_EDGE;
                    currentDashSpeed = 0f;
                }
                break;
            }
        }
    }

    public Phase getPhase() {
        return phase;
    }

    public float getCurrentDashSpeed() {
        return currentDashSpeed;
    }
}
