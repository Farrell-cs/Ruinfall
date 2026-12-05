package com.Ruinfall.frontend.prologue;

import com.Ruinfall.frontend.core.ISolid;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;

/**
 * A 1x1 collapsing tile (root-bridge plank or crumbling ledge lip) that shakes,
 * turns non-solid, falls with gravity, and resets on room respawn. Headless-safe.
 */
public class CollapsingTile implements ISolid {
    public enum State {
        IDLE,
        SHAKING,
        FALLING,
        GONE
    }

    public enum Style {
        ROOT_BRIDGE_A,
        ROOT_BRIDGE_B,
        CRUMBLE_LIP
    }

    private final int tileX;
    private final int tileY;
    private final int roomIndex;
    private final Style style;
    private final float shakeDuration;
    private final Rectangle bounds;
    private final Vector2 zeroLift = new Vector2();

    private State state = State.IDLE;
    private float stateTimer = 0f;
    private float fallOffsetY = 0f;
    private float fallVy = 0f;
    private float alpha = 1.0f;
    private float jitterX = 0f;
    private float jitterY = 0f;
    private boolean solidityChanged = false;
    private boolean justStartedFalling = false;
    private boolean justStartedShaking = false;

    public CollapsingTile(int tileX, int tileY, int roomIndex, Style style, float shakeDuration) {
        this.tileX = tileX;
        this.tileY = tileY;
        this.roomIndex = roomIndex;
        this.style = style;
        this.shakeDuration = shakeDuration;
        this.bounds = new Rectangle(tileX, tileY, 1.0f, 1.0f);
    }

    public void trigger() {
        if (state == State.IDLE) {
            state = State.SHAKING;
            stateTimer = shakeDuration;
            justStartedShaking = true;
        }
    }

    public void update(float dt) {
        solidityChanged = false;
        justStartedFalling = false;
        justStartedShaking = false;

        if (state == State.SHAKING) {
            stateTimer -= dt;
            // +/- 1 px (0.125 world unit) pixel jitter
            int phase = (int) (stateTimer * 48f);
            jitterX = ((phase & 1) == 0 ? 1f : -1f) * 0.125f;
            jitterY = (((phase >> 1) & 1) == 0 ? 1f : -1f) * 0.0625f;
            if (stateTimer <= 0f) {
                state = State.FALLING;
                stateTimer = 0f;
                fallVy = -1.5f;
                jitterX = 0f;
                jitterY = 0f;
                solidityChanged = true;
                justStartedFalling = true;
            }
        } else if (state == State.FALLING) {
            fallVy -= 28.0f * dt;
            fallOffsetY += fallVy * dt;
            alpha = Math.max(0f, alpha - 1.8f * dt);
            if (alpha <= 0f || fallOffsetY < -10.0f) {
                state = State.GONE;
                alpha = 0f;
            }
        }
    }

    public void reset() {
        boolean wasNonSolid = !isSolid();
        state = State.IDLE;
        stateTimer = 0f;
        fallOffsetY = 0f;
        fallVy = 0f;
        alpha = 1.0f;
        jitterX = 0f;
        jitterY = 0f;
        solidityChanged = wasNonSolid;
        justStartedFalling = false;
        justStartedShaking = false;
    }

    public boolean isSolid() {
        return state == State.IDLE || state == State.SHAKING;
    }

    public boolean consumeSolidityChanged() {
        boolean v = solidityChanged;
        solidityChanged = false;
        return v;
    }

    public boolean consumeJustStartedFalling() {
        boolean v = justStartedFalling;
        justStartedFalling = false;
        return v;
    }

    public boolean consumeJustStartedShaking() {
        boolean v = justStartedShaking;
        justStartedShaking = false;
        return v;
    }

    public int getTileX() { return tileX; }
    public int getTileY() { return tileY; }
    public int getRoomIndex() { return roomIndex; }
    public Style getStyle() { return style; }
    public State getState() { return state; }
    public float getFallOffsetY() { return fallOffsetY; }
    public float getAlpha() { return alpha; }
    public float getJitterX() { return jitterX; }
    public float getJitterY() { return jitterY; }

    @Override
    public Rectangle getBounds() {
        return bounds;
    }

    @Override
    public Vector2 getLiftSpeed() {
        return zeroLift;
    }
}
