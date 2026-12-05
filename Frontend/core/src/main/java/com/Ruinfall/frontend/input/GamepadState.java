package com.Ruinfall.frontend.input;

import com.badlogic.gdx.controllers.Controller;
import com.badlogic.gdx.controllers.ControllerMapping;
import com.badlogic.gdx.controllers.Controllers;

/**
 * Safely polls the active gamepad (via gdx-controllers) with edge detection for
 * jump, dash, grab, pause, and debug toggle. Headless-safe.
 */
public class GamepadState {
    private static final float DEADZONE = 0.35f;

    private int moveX;
    private int moveY;

    private boolean jumpHeld;
    private boolean jumpJustPressed;
    private boolean prevJumpHeld;

    private boolean dashHeld;
    private boolean dashJustPressed;
    private boolean prevDashHeld;

    private boolean grabHeld;

    private boolean pauseJustPressed;
    private boolean prevPauseHeld;

    private boolean debugJustPressed;
    private boolean prevDebugHeld;

    private boolean lastInputWasGamepad;
    private boolean anyGamepadActiveThisFrame;

    public void update() {
        moveX = 0;
        moveY = 0;
        jumpHeld = false;
        jumpJustPressed = false;
        dashHeld = false;
        dashJustPressed = false;
        grabHeld = false;
        pauseJustPressed = false;
        debugJustPressed = false;
        anyGamepadActiveThisFrame = false;

        try {
            Controller pad = Controllers.getCurrent();
            if (pad == null || !pad.isConnected()) {
                prevJumpHeld = false;
                prevDashHeld = false;
                prevPauseHeld = false;
                prevDebugHeld = false;
                return;
            }

            ControllerMapping map = pad.getMapping();
            if (map == null) {
                return;
            }

            float axX = safeAxis(pad, map.axisLeftX);
            float axY = safeAxis(pad, map.axisLeftY);

            int stickX = axX > DEADZONE ? 1 : (axX < -DEADZONE ? -1 : 0);
            // Controller Y axis is typically -1 up, +1 down
            int stickY = axY < -DEADZONE ? 1 : (axY > DEADZONE ? -1 : 0);

            boolean dLeft = safeButton(pad, map.buttonDpadLeft);
            boolean dRight = safeButton(pad, map.buttonDpadRight);
            boolean dUp = safeButton(pad, map.buttonDpadUp);
            boolean dDown = safeButton(pad, map.buttonDpadDown);

            int dpadX = (dRight ? 1 : 0) - (dLeft ? 1 : 0);
            int dpadY = (dUp ? 1 : 0) - (dDown ? 1 : 0);

            moveX = dpadX != 0 ? dpadX : stickX;
            moveY = dpadY != 0 ? dpadY : stickY;

            jumpHeld = safeButton(pad, map.buttonA);
            dashHeld = safeButton(pad, map.buttonX) || safeButton(pad, map.buttonB);
            grabHeld = safeButton(pad, map.buttonR1) || safeButton(pad, map.buttonR2)
                || safeButton(pad, map.buttonL1) || safeButton(pad, map.buttonL2);

            boolean pauseHeld = safeButton(pad, map.buttonStart);
            boolean debugHeld = safeButton(pad, map.buttonBack);

            jumpJustPressed = jumpHeld && !prevJumpHeld;
            dashJustPressed = dashHeld && !prevDashHeld;
            pauseJustPressed = pauseHeld && !prevPauseHeld;
            debugJustPressed = debugHeld && !prevDebugHeld;

            prevJumpHeld = jumpHeld;
            prevDashHeld = dashHeld;
            prevPauseHeld = pauseHeld;
            prevDebugHeld = debugHeld;

            anyGamepadActiveThisFrame = moveX != 0 || moveY != 0 || jumpHeld || dashHeld
                || grabHeld || pauseHeld || debugHeld;
            if (anyGamepadActiveThisFrame) {
                lastInputWasGamepad = true;
            }
        } catch (Throwable ignored) {
            prevJumpHeld = false;
            prevDashHeld = false;
            prevPauseHeld = false;
            prevDebugHeld = false;
        }
    }

    private static float safeAxis(Controller pad, int axis) {
        if (axis == ControllerMapping.UNDEFINED || axis < 0) return 0f;
        try {
            return pad.getAxis(axis);
        } catch (Throwable ignored) {
            return 0f;
        }
    }

    private static boolean safeButton(Controller pad, int button) {
        if (button == ControllerMapping.UNDEFINED || button < 0) return false;
        try {
            return pad.getButton(button);
        } catch (Throwable ignored) {
            return false;
        }
    }

    public int getMoveX() { return moveX; }
    public int getMoveY() { return moveY; }
    public boolean isJumpHeld() { return jumpHeld; }
    public boolean isJumpJustPressed() { return jumpJustPressed; }
    public boolean isDashJustPressed() { return dashJustPressed; }
    public boolean isGrabHeld() { return grabHeld; }
    public boolean isPauseJustPressed() { return pauseJustPressed; }
    public boolean isDebugJustPressed() { return debugJustPressed; }
    public boolean isLastInputWasGamepad() { return lastInputWasGamepad; }
    public void clearGamepadFlag() { lastInputWasGamepad = false; }
}
