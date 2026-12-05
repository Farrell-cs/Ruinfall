package com.Ruinfall.frontend.prologue;

import com.badlogic.gdx.math.Vector2;

/**
 * 5-node follow/verlet trailing hair/scarf chain in pixel space (1 world unit = 8 px).
 * Headless-safe so segment constraints can be unit-tested without an OpenGL context.
 */
public class HairChain {
    public static final int NODE_COUNT = 5;
    public static final float MAX_SEG_LEN_PX = 1.5f;
    private static final float GRAVITY_PX_PER_FRAME_SQ = 0.5f;

    private final Vector2[] nodesPx = new Vector2[NODE_COUNT];
    private float whiteFlashTimer = 0f;
    private int lastDashes = 0;

    public HairChain() {
        for (int i = 0; i < NODE_COUNT; i++) {
            nodesPx[i] = new Vector2();
        }
    }

    public void reset(float anchorWorldX, float anchorWorldY) {
        float ax = anchorWorldX * 8.0f;
        float ay = anchorWorldY * 8.0f;
        for (int i = 0; i < NODE_COUNT; i++) {
            nodesPx[i].set(ax - i * MAX_SEG_LEN_PX, ay);
        }
    }

    public void update(float dt, float anchorWorldX, float anchorWorldY, float velWorldX, float velWorldY, int facing, int dashes) {
        if (dashes > 0 && lastDashes == 0) {
            whiteFlashTimer = 0.12f;
        }
        lastDashes = dashes;

        if (whiteFlashTimer > 0f) {
            whiteFlashTimer = Math.max(0f, whiteFlashTimer - dt);
        }

        nodesPx[0].set(anchorWorldX * 8.0f, anchorWorldY * 8.0f);

        float frameFactor = dt * 60.0f;
        float dragVxPx = -velWorldX * 8.0f * dt * 0.45f;
        float dragVyPx = -velWorldY * 8.0f * dt * 0.45f;
        float gravStep = GRAVITY_PX_PER_FRAME_SQ * frameFactor;
        float idleDrift = -facing * 0.28f * frameFactor;

        for (int i = 1; i < NODE_COUNT; i++) {
            Vector2 prev = nodesPx[i - 1];
            Vector2 curr = nodesPx[i];

            curr.x += dragVxPx + idleDrift;
            curr.y += dragVyPx - gravStep;

            float dx = curr.x - prev.x;
            float dy = curr.y - prev.y;
            float dist = (float) Math.sqrt(dx * dx + dy * dy);
            if (dist > MAX_SEG_LEN_PX && dist > 0.0001f) {
                float scale = MAX_SEG_LEN_PX / dist;
                curr.x = prev.x + dx * scale;
                curr.y = prev.y + dy * scale;
            }
        }
    }

    public Vector2 getNodeWorld(int idx) {
        return new Vector2(nodesPx[idx].x / 8.0f, nodesPx[idx].y / 8.0f);
    }

    public float getNodeWorldX(int idx) {
        return nodesPx[idx].x / 8.0f;
    }

    public float getNodeWorldY(int idx) {
        return nodesPx[idx].y / 8.0f;
    }

    public float getNodePxX(int idx) { return nodesPx[idx].x; }
    public float getNodePxY(int idx) { return nodesPx[idx].y; }

    public boolean isWhiteFlash() {
        return whiteFlashTimer > 0f;
    }
}
