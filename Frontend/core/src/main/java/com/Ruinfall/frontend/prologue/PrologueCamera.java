package com.Ruinfall.frontend.prologue;

import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;

/**
 * 320x180 (40x22.5 world unit) pixel-snapped camera for the Cave Prologue.
 * Handles smooth room-boundary pans (freezing simulation), subtle horizontal
 * look-ahead, room clamping, and directional dash/death screen shake.
 */
public class PrologueCamera {
    public static final float VIEW_W = 40.0f;
    public static final float VIEW_H = 22.5f;
    private static final float PAN_DURATION = 0.35f;

    private final OrthographicCamera camera;
    private PrologueRoom currentRoom;

    private final Vector2 currentPos = new Vector2();
    private final Vector2 panStart = new Vector2();
    private final Vector2 panEnd = new Vector2();
    private boolean panning = false;
    private float panElapsed = 0f;

    private float lookAheadX = 0f;
    private final Vector2 shakeOffset = new Vector2();
    private float shakeTimer = 0f;
    private float shakeDuration = 0.15f;
    private float shakeMagX = 0f;
    private float shakeMagY = 0f;

    public PrologueCamera() {
        camera = new OrthographicCamera(VIEW_W, VIEW_H);
        camera.update();
    }

    public void snapToRoom(PrologueRoom room, float playerX, float playerY, int facing) {
        this.currentRoom = room;
        this.panning = false;
        this.panElapsed = 0f;
        this.lookAheadX = facing * 1.5f;
        Vector2 target = clampTarget(room, playerX + lookAheadX, playerY + 1.5f);
        currentPos.set(target);
        applySnappedCamera();
    }

    public void startRoomTransition(PrologueRoom nextRoom, float playerX, float playerY, int facing) {
        this.currentRoom = nextRoom;
        this.panStart.set(currentPos);
        this.lookAheadX = facing * 1.5f;
        this.panEnd.set(clampTarget(nextRoom, playerX + lookAheadX, playerY + 1.5f));
        this.panning = true;
        this.panElapsed = 0f;
    }

    public void triggerDirectionalShake(float dirX, float dirY, float pixelStrength, float duration) {
        float len = (float) Math.sqrt(dirX * dirX + dirY * dirY);
        float nx = len > 0.001f ? dirX / len : 0f;
        float ny = len > 0.001f ? dirY / len : 1f;
        float worldMag = pixelStrength / 8.0f;
        this.shakeMagX = nx * worldMag;
        this.shakeMagY = ny * worldMag;
        this.shakeDuration = Math.max(0.01f, duration);
        this.shakeTimer = this.shakeDuration;
    }

    public void update(float dt, float playerX, float playerY, int facing) {
        if (currentRoom == null) return;

        if (shakeTimer > 0f) {
            shakeTimer = Math.max(0f, shakeTimer - dt);
            float t = shakeTimer / shakeDuration;
            float osc = MathUtils.sin(shakeTimer * 95.0f);
            shakeOffset.set(shakeMagX * t * osc, shakeMagY * t * osc);
        } else {
            shakeOffset.setZero();
        }

        if (panning) {
            panElapsed += dt;
            float t = MathUtils.clamp(panElapsed / PAN_DURATION, 0f, 1f);
            // Smoothstep easing
            float ease = t * t * (3f - 2f * t);
            currentPos.x = MathUtils.lerp(panStart.x, panEnd.x, ease);
            currentPos.y = MathUtils.lerp(panStart.y, panEnd.y, ease);
            if (t >= 1f) {
                panning = false;
                currentPos.set(panEnd);
            }
        } else {
            float desiredLook = facing * 1.5f;
            lookAheadX = MathUtils.lerp(lookAheadX, desiredLook, Math.min(1f, dt * 4.5f));
            Vector2 target = clampTarget(currentRoom, playerX + lookAheadX, playerY + 1.5f);
            float followSpeed = Math.min(1f, dt * 10.0f);
            currentPos.x = MathUtils.lerp(currentPos.x, target.x, followSpeed);
            currentPos.y = MathUtils.lerp(currentPos.y, target.y, followSpeed);
            Vector2 clamped = clampTarget(currentRoom, currentPos.x, currentPos.y);
            currentPos.set(clamped);
        }

        applySnappedCamera();
    }

    private Vector2 clampTarget(PrologueRoom room, float x, float y) {
        float halfW = VIEW_W * 0.5f;
        float halfH = VIEW_H * 0.5f;

        float minX = room.minX() + halfW;
        float maxX = room.maxX() - halfW;
        float cx = (minX > maxX) ? (room.minX() + room.bounds.width * 0.5f) : MathUtils.clamp(x, minX, maxX);

        float minY = room.minY() + halfH;
        float maxY = room.maxY() - halfH;
        float cy = (minY > maxY) ? (room.minY() + room.bounds.height * 0.5f) : MathUtils.clamp(y, minY, maxY);

        return new Vector2(cx, cy);
    }

    private void applySnappedCamera() {
        float sx = snapToPixel(currentPos.x + shakeOffset.x);
        float sy = snapToPixel(currentPos.y + shakeOffset.y);
        if (currentRoom != null) {
            float halfW = VIEW_W * 0.5f;
            float halfH = VIEW_H * 0.5f;
            if (currentRoom.bounds.width >= VIEW_W) {
                sx = MathUtils.clamp(sx, currentRoom.minX() + halfW, currentRoom.maxX() - halfW);
            }
            if (currentRoom.bounds.height >= VIEW_H) {
                sy = MathUtils.clamp(sy, currentRoom.minY() + halfH, currentRoom.maxY() - halfH);
            }
        }
        camera.position.set(sx, sy, 0f);
        camera.update();
    }

    public static float snapToPixel(float worldCoord) {
        return Math.round(worldCoord * 8.0f) / 8.0f;
    }

    public boolean isPanning() { return panning; }
    public PrologueRoom getCurrentRoom() { return currentRoom; }
    public OrthographicCamera getCamera() { return camera; }
}
