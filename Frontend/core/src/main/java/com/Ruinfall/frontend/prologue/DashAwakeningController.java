package com.Ruinfall.frontend.prologue;

import com.Ruinfall.frontend.core.MovementMath;
import com.badlogic.gdx.math.MathUtils;

/**
 * Headless-safe controller for the Room 4 Dash Awakening slow-motion sequence.
 * Triggers when airborne past CHASM_AWAKENING_X before crossing the chasm, eases
 * timeScale -> 0.25 over 0.10s, and ends on dash or after 1.2 real seconds (easing back over 0.15s).
 */
public class DashAwakeningController {
    private boolean dashUnlocked = false;
    private boolean crossedChasm = false;
    private boolean awakeningActive = false;
    private boolean triggeredThisAttempt = false;
    private float realElapsed = 0f;
    private float timeScale = 1.0f;
    private boolean justTriggered = false;

    public void update(float rawDt, float playerX, boolean playerGrounded, boolean isDashing) {
        justTriggered = false;

        if (playerGrounded) {
            triggeredThisAttempt = false;
            if (playerX >= PrologueLevel.CHASM_LANDING_X) {
                crossedChasm = true;
                awakeningActive = false;
            }
        }

        if (!crossedChasm && !awakeningActive && !triggeredThisAttempt && !playerGrounded && !isDashing && playerX > PrologueLevel.CHASM_AWAKENING_X) {
            awakeningActive = true;
            triggeredThisAttempt = true;
            dashUnlocked = true;
            realElapsed = 0f;
            justTriggered = true;
        }

        if (awakeningActive) {
            realElapsed += rawDt;
            timeScale = MathUtils.clamp(MovementMath.approach(timeScale, 0.25f, (0.75f / 0.10f) * rawDt), 0.25f, 1.0f);
            if (isDashing || realElapsed >= 1.20f) {
                awakeningActive = false;
            }
        } else {
            timeScale = MathUtils.clamp(MovementMath.approach(timeScale, 1.0f, (0.75f / 0.15f) * rawDt), 0.25f, 1.0f);
        }
    }

    public void resetOnDeath() {
        awakeningActive = false;
        triggeredThisAttempt = false;
        realElapsed = 0f;
        timeScale = 1.0f;
        justTriggered = false;
    }

    public boolean isDashUnlocked() { return dashUnlocked; }
    public boolean isCrossedChasm() { return crossedChasm; }
    public boolean isAwakeningActive() { return awakeningActive; }
    public float getTimeScale() { return timeScale; }
    public boolean consumeJustTriggered() { boolean v = justTriggered; justTriggered = false; return v; }
}
