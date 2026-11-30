package com.Ruinfall.frontend.objects.patterns.entityStrategy;

import com.Ruinfall.frontend.core.MovementMath;
import com.Ruinfall.frontend.objects.GameObject;
import com.Ruinfall.frontend.objects.enemies.FakeDragon;
import com.badlogic.gdx.math.MathUtils;

/**
 * Stage 1 EntityMovementPattern for FakeDragon:
 * Terrain-dependent burrowing rush with randomized acceleration curves
 * and burst-surge variance on each pass/wall-turn.
 */
public class DragonBurrowMovement implements EntityMovementPattern {
    private float baseSpeed = 16.5f;
    private float baseAccel = 26.0f;
    private float currentSpeed = 14.0f;
    private float targetSpeed = 16.5f;
    private float accelMultiplier = 1.0f;
    private float cycleTimer = 0f;
    private float cycleDuration = 1.65f;
    private boolean wasInside = true;

    public DragonBurrowMovement() {
        rerollSurge();
    }

    public void rerollSurge() {
        this.accelMultiplier = MathUtils.random(0.75f, 1.45f);
        this.targetSpeed = baseSpeed * MathUtils.random(0.80f, 1.35f);
        this.cycleDuration = MathUtils.random(0.95f, 1.75f);
        this.cycleTimer = 0f;
    }

    @Override
    public void move(GameObject entity, float delta) {
        if (!(entity instanceof FakeDragon dragon)) {
            return;
        }

        boolean insideNow = dragon.isInsideMapBounds();
        cycleTimer += delta;
        if (insideNow != wasInside || cycleTimer >= cycleDuration) {
            wasInside = insideNow;
            rerollSurge();
        }

        currentSpeed = MovementMath.computeVariableSpeed(
            currentSpeed, targetSpeed, baseAccel, accelMultiplier, delta
        );

        dragon.steerTerrainDependent(
            dragon.getTargetX(),
            dragon.getTargetY(),
            currentSpeed,
            delta
        );
    }

    public float getCurrentSpeed() {
        return currentSpeed;
    }

    public float getAccelMultiplier() {
        return accelMultiplier;
    }
}
