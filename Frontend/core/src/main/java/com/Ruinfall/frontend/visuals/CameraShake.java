package com.Ruinfall.frontend.visuals;

import com.badlogic.gdx.math.MathUtils;

/**
 * Trauma-based decaying camera shake.
 * Uses quadratic trauma (trauma^2) for smooth, tactile impact decay.
 */
public class CameraShake {
    public static final float MAX_TRAUMA = 0.72f;
    private static final float TRAUMA_THROTTLE_WINDOW = 0.16f;

    private float trauma;
    private float traumaDecay = 3.4f;
    private float maxOffset = 0.28f;
    private float elapsed;
    private float throttleTimer = 0f;

    private float offsetX;
    private float offsetY;

    public void addTrauma(float amount) {
        if (amount <= 0f) {
            return;
        }
        if (throttleTimer > 0f) {
            trauma = Math.min(MAX_TRAUMA, Math.max(trauma, amount * 0.65f));
            return;
        }
        trauma = MathUtils.clamp(Math.max(trauma, trauma * 0.45f + amount), 0f, MAX_TRAUMA);
        throttleTimer = TRAUMA_THROTTLE_WINDOW;
    }

    public void update(float dt) {
        elapsed += dt;
        if (throttleTimer > 0f) {
            throttleTimer = Math.max(0f, throttleTimer - dt);
        }
        if (trauma <= 0f) {
            offsetX = 0f;
            offsetY = 0f;
            return;
        }

        float shake = trauma * trauma;
        float angle = elapsed * 44.0f;
        offsetX = MathUtils.sin(angle) * maxOffset * shake;
        offsetY = MathUtils.cos(angle * 1.37f) * maxOffset * shake;

        trauma = Math.max(0f, trauma - traumaDecay * dt);
    }

    public float getTrauma() {
        return trauma;
    }

    public float getMaxOffset() {
        return maxOffset;
    }

    public float getTraumaDecay() {
        return traumaDecay;
    }

    public float getOffsetX() {
        return offsetX;
    }

    public float getOffsetY() {
        return offsetY;
    }

    public void reset() {
        trauma = 0f;
        throttleTimer = 0f;
        offsetX = 0f;
        offsetY = 0f;
    }
}
