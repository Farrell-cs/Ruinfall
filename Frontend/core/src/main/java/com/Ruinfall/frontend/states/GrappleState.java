package com.Ruinfall.frontend.states;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.Ruinfall.frontend.PlayerController;
import com.Ruinfall.frontend.core.KinematicMotor2D;
import com.Ruinfall.frontend.data.PlayerMovementStats;
import com.Ruinfall.frontend.objects.Interactables.GrapplePoint;
import com.Ruinfall.frontend.systems.GameEventBus;
import com.Ruinfall.frontend.visuals.EffectManager;

public class GrappleState extends PlayerState {
    private GrapplePoint targetPoint;
    private float grappleTimer;
    private boolean jumpCancelRequested;

    private final Vector2 direction = new Vector2();
    private final Vector2 biasedDirection = new Vector2();
    private final Vector2 playerCenter = new Vector2();

    private float releaseDistance = 0.80f;
    private float maxGrappleTime = 1.2f;

    public GrappleState(PlayerController player, PlayerStateMachine stateMachine) {
        super(player, stateMachine);
    }

    @Override
    public String getStateName() {
        return "Grapple";
    }

    public void prepareGrapple(GrapplePoint point) {
        this.targetPoint = point;
    }

    @Override
    public void enter() {
        grappleTimer = maxGrappleTime;
        jumpCancelRequested = false;

        player.cancelVarJump();
        player.clearPendingUltra();
        player.getMotor().setDucking(false);

        if (targetPoint != null) {
            targetPoint.engage();
            player.refillAirJumps();
            updateDirection();
            applyDirectionalPullVelocity();
            if (Math.abs(biasedDirection.x) > 0.01f) {
                player.setFacing(biasedDirection.x > 0.0f ? 1 : -1);
            }
            Vector2 anchor = targetPoint.getCenter();
            GameEventBus.getInstance().publish(
                GameEventBus.GameEvent.GRAPPLE_LATCHED,
                new EffectManager.PointPayload(anchor.x, anchor.y)
            );
        } else {
            player.getVelocity().setZero();
        }
    }

    @Override
    public void exit() {
        if (targetPoint != null) {
            GrapplePoint released = targetPoint;
            targetPoint = null;
            released.release();
            released.markRecentlyUsed();
            player.onGrappleReleased(released);
        }
    }

    @Override
    public void logicUpdate(float dt) {
        if (player.getInput().hasBufferedJump()) {
            jumpCancelRequested = true;
        }
    }

    @Override
    public void physicsUpdate(float dt) {
        KinematicMotor2D motor = player.getMotor();

        // 1. Validate target still exists
        if (targetPoint == null || !targetPoint.isActive()) {
            finishGrapple(false);
            return;
        }

        // 2. Jump cancel out of grapple (directional momentum slingshot)
        if (jumpCancelRequested || player.getInput().hasBufferedJump()) {
            performGrappleJump();
            return;
        }

        // 3. Recalculate vector from player center to grapple point center
        float distance = updateDirection();

        // 4. Arrived at the grapple point
        if (distance <= releaseDistance) {
            finishGrapple(true);
            return;
        }

        // 5. Face direction of pull & apply directional pull momentum with input bias
        applyDirectionalPullVelocity();
        if (Math.abs(biasedDirection.x) > 0.01f) {
            player.setFacing(biasedDirection.x > 0.0f ? 1 : -1);
        }

        // 6. Check if player slammed into a wall mid-pull
        if (Math.abs(biasedDirection.x) > 0.1f && motor.checkWall((int) Math.signum(biasedDirection.x), 0.05f)) {
            finishGrapple(false);
            return;
        }

        // 7. Failsafe timeout
        grappleTimer -= dt;
        if (grappleTimer <= 0.0f) {
            finishGrapple(false);
        }
    }

    private float updateDirection() {
        KinematicMotor2D motor = player.getMotor();
        PlayerMovementStats stats = player.getStats();

        Vector2 size = motor.isDucking() ? stats.duckColliderSize : stats.normalColliderSize;

        playerCenter.set(
            motor.getPosition().x,
            motor.getPosition().y + size.y * 0.5f
        );

        direction.set(targetPoint.getCenter()).sub(playerCenter);
        float distance = direction.len();

        if (distance > 0.0001f) {
            direction.scl(1.0f / distance);
        } else {
            direction.setZero();
        }

        int moveX = player.getInput().getMoveX();
        biasedDirection.set(direction.x + moveX * stats.grappleInputBias, direction.y);
        if (biasedDirection.len2() > 0.0001f) {
            biasedDirection.nor();
        } else {
            biasedDirection.set(direction);
        }

        return distance;
    }

    private void applyDirectionalPullVelocity() {
        PlayerMovementStats stats = player.getStats();
        float vx = MathUtils.clamp(biasedDirection.x * stats.grapplePullSpeed, -stats.grappleMaxLaunchSpeedX, stats.grappleMaxLaunchSpeedX);
        float vy = MathUtils.clamp(biasedDirection.y * stats.grapplePullSpeed, -stats.maxFall, stats.grappleMaxLaunchSpeedY);
        player.getVelocity().set(vx, vy);
    }

    private void performGrappleJump() {
        player.getInput().consumeJumpBuffer();

        PlayerMovementStats stats = player.getStats();
        Vector2 lift = player.getMotor().getClampedLiftBoost();
        int moveX = player.getInput().getMoveX();

        float baseVx = Math.abs(player.getVelocity().x) > 0.1f
            ? player.getVelocity().x * 0.85f
            : biasedDirection.x * stats.grapplePullSpeed * 0.72f;
        float vx = MathUtils.clamp(baseVx + moveX * 4.5f + lift.x, -stats.grappleMaxLaunchSpeedX, stats.grappleMaxLaunchSpeedX);
        float vy = MathUtils.clamp(
            Math.max(biasedDirection.y * stats.grapplePullSpeed * 0.65f, stats.grappleJumpBoostY) + lift.y,
            -stats.maxFall,
            stats.grappleMaxLaunchSpeedY
        );

        player.getVelocity().set(vx, vy);
        player.setGrappleMomentumActive(true);
        transitionOut();
    }

    private void finishGrapple(boolean reachedTarget) {
        PlayerMovementStats stats = player.getStats();
        if (reachedTarget) {
            int moveX = player.getInput().getMoveX();
            float pullVx = biasedDirection.x * stats.grapplePullSpeed * 0.88f;
            float prevVx = player.getVelocity().x * 0.92f;
            float bestVx = Math.abs(prevVx) >= Math.abs(pullVx) ? prevVx : pullVx;
            float vx = MathUtils.clamp(bestVx + moveX * 3.0f, -stats.grappleMaxLaunchSpeedX, stats.grappleMaxLaunchSpeedX);
            float vy = biasedDirection.y * stats.grapplePullSpeed * 0.72f;
            if (vy >= -0.01f) {
                vy = Math.max(vy, stats.grappleJumpBoostY * 0.78f);
            }
            vy = MathUtils.clamp(vy, -stats.maxFall, stats.grappleMaxLaunchSpeedY);
            player.getVelocity().set(vx, vy);
            player.setGrappleMomentumActive(true);
        } else {
            // Preserve partial directional momentum instead of zeroing
            float vx = MathUtils.clamp(player.getVelocity().x * 0.75f, -stats.grappleMaxLaunchSpeedX, stats.grappleMaxLaunchSpeedX);
            float vy = MathUtils.clamp(player.getVelocity().y * 0.75f, -stats.maxFall, stats.grappleMaxLaunchSpeedY);
            player.getVelocity().set(vx, vy);
            player.setGrappleMomentumActive(Math.abs(vx) > stats.maxRun);
        }

        transitionOut();
    }

    private void transitionOut() {
        if (player.getInput().isGrabActive() && !player.getStamina().isExhausted() &&
            player.getMotor().checkWall(player.getFacingDirection(), 0.08f)) {
            stateMachine.changeState(player.getClimbState());
        } else {
            stateMachine.changeState(player.getNormalState());
        }
    }

    public GrapplePoint getActiveTarget() {
        return targetPoint;
    }
}
