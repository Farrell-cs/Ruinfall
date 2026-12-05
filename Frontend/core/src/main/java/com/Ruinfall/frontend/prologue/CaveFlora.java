package com.Ruinfall.frontend.prologue;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;

import java.util.ArrayList;
import java.util.List;

/**
 * Interactive cave flora: hanging verlet vine strings from ceilings and
 * spring-bent moss tuft blades on floors that sway dynamically when the
 * player runs or dashes through them.
 */
public class CaveFlora {
    private static class HangingVine {
        final float anchorX, anchorY;
        final float[] nx, ny, px, py;
        final int count;
        final float segLen = 0.375f; // 3 px per segment

        HangingVine(float anchorX, float anchorY, int segments) {
            this.anchorX = anchorX;
            this.anchorY = anchorY;
            this.count = Math.max(4, segments);
            nx = new float[count];
            ny = new float[count];
            px = new float[count];
            py = new float[count];
            for (int i = 0; i < count; i++) {
                nx[i] = anchorX;
                ny[i] = anchorY - i * segLen;
                px[i] = nx[i];
                py[i] = ny[i];
            }
        }
    }

    private static class MossTuft {
        final float x, y;
        float bend = 0f;
        float bendVel = 0f;
        final int bladeCount;
        final float seed;

        MossTuft(float x, float y, int bladeCount, float seed) {
            this.x = x;
            this.y = y;
            this.bladeCount = bladeCount;
            this.seed = seed;
        }
    }

    private final List<HangingVine> vines = new ArrayList<>();
    private final List<MossTuft> tufts = new ArrayList<>();
    private float time = 0f;

    public CaveFlora(PrologueLevel level) {
        for (PrologueLevel.VineAnchor va : level.getVines()) {
            vines.add(new HangingVine(va.x, va.topY, va.segments));
        }
        int idx = 0;
        for (PrologueLevel.PointAnchor ta : level.getMossTufts()) {
            tufts.add(new MossTuft(ta.x, ta.y, 3 + (idx % 3), idx * 1.73f));
            idx++;
        }
    }

    public void update(float dt, float playerX, float playerY, float playerVx, float playerVy) {
        time += dt;
        float pCenterY = playerY + 0.7f;
        float speed = (float) Math.sqrt(playerVx * playerVx + playerVy * playerVy);

        // Update hanging verlet vines
        for (HangingVine v : vines) {
            v.nx[0] = v.anchorX;
            v.ny[0] = v.anchorY;
            float ambientSway = MathUtils.sin(time * 1.8f + v.anchorX * 0.5f) * 0.004f;

            for (int i = 1; i < v.count; i++) {
                float vx = (v.nx[i] - v.px[i]) * 0.92f;
                float vy = (v.ny[i] - v.py[i]) * 0.92f;
                v.px[i] = v.nx[i];
                v.py[i] = v.ny[i];
                v.nx[i] += vx + ambientSway;
                v.ny[i] += vy - 14.0f * dt * dt;

                // Push away from moving player
                float dx = v.nx[i] - playerX;
                float dy = v.ny[i] - pCenterY;
                if (Math.abs(dx) < 0.85f && Math.abs(dy) < 0.95f) {
                    float push = (playerVx * 0.025f + Math.signum(dx) * 0.03f) * Math.min(2.0f, 0.5f + speed * 0.08f);
                    v.nx[i] += push;
                }
            }

            // Distance constraints
            for (int iter = 0; iter < 3; iter++) {
                v.nx[0] = v.anchorX;
                v.ny[0] = v.anchorY;
                for (int i = 1; i < v.count; i++) {
                    float dx = v.nx[i] - v.nx[i - 1];
                    float dy = v.ny[i] - v.ny[i - 1];
                    float d = (float) Math.sqrt(dx * dx + dy * dy);
                    if (d > 0.0001f) {
                        float diff = (v.segLen - d) / d;
                        if (i == 1) {
                            v.nx[i] += dx * diff;
                            v.ny[i] += dy * diff;
                        } else {
                            v.nx[i - 1] -= dx * diff * 0.35f;
                            v.ny[i - 1] -= dy * diff * 0.35f;
                            v.nx[i] += dx * diff * 0.65f;
                            v.ny[i] += dy * diff * 0.65f;
                        }
                    }
                }
            }
        }

        // Update spring-bent floor moss tufts
        for (MossTuft t : tufts) {
            float dx = playerX - t.x;
            float dy = playerY - t.y;
            if (Math.abs(dx) < 0.9f && Math.abs(dy) < 1.1f && speed > 0.5f) {
                float dir = Math.abs(playerVx) > 0.5f ? Math.signum(playerVx) : -Math.signum(dx);
                float impulse = dir * Math.min(1.6f, 0.35f + speed * 0.06f);
                t.bendVel += impulse * 28.0f * dt;
            }
            float target = MathUtils.sin(time * 2.1f + t.seed) * 0.08f;
            float force = (target - t.bend) * 95.0f - t.bendVel * 8.5f;
            t.bendVel += force * dt;
            t.bend = MathUtils.clamp(t.bend + t.bendVel * dt, -0.5f, 0.5f);
        }
    }

    public void render(SpriteBatch batch, Texture whitePixel, float camX) {
        if (whitePixel == null) return;
        final float px = 1.0f / 8.0f;
        float minX = camX - PrologueCamera.VIEW_W * 0.6f;
        float maxX = camX + PrologueCamera.VIEW_W * 0.6f;

        // Render hanging vines
        for (HangingVine v : vines) {
            if (v.anchorX < minX || v.anchorX > maxX) continue;
            for (int i = 0; i < v.count - 1; i++) {
                float x0 = v.nx[i];
                float y0 = v.ny[i];
                float x1 = v.nx[i + 1];
                float y1 = v.ny[i + 1];
                boolean tip = (i == v.count - 2);
                batch.setColor(tip ? ProloguePalette.MOSS_LIGHT : (i % 2 == 0 ? ProloguePalette.MOSS_DARK : ProloguePalette.MOSS_MID));
                for (int s = 0; s < 3; s++) {
                    float t = s / 3.0f;
                    float sx = PrologueCamera.snapToPixel(MathUtils.lerp(x0, x1, t));
                    float sy = PrologueCamera.snapToPixel(MathUtils.lerp(y0, y1, t));
                    batch.draw(whitePixel, sx, sy, px, px);
                }
                if (i % 2 == 1) {
                    batch.setColor(ProloguePalette.MOSS_LIGHT);
                    batch.draw(whitePixel, PrologueCamera.snapToPixel(x1 + px), PrologueCamera.snapToPixel(y1), px, px);
                }
            }
        }

        // Render floor moss tuft blades
        for (MossTuft t : tufts) {
            if (t.x < minX || t.x > maxX) continue;
            for (int b = 0; b < t.bladeCount; b++) {
                float bx = t.x - (t.bladeCount * 0.5f) * px + b * px;
                int hPx = 3 + ((b + (int) t.seed) % 3);
                for (int h = 0; h < hPx; h++) {
                    float frac = (float) h / hPx;
                    float sx = PrologueCamera.snapToPixel(bx + t.bend * frac * frac * 0.6f);
                    float sy = PrologueCamera.snapToPixel(t.y + h * px);
                    batch.setColor(h == hPx - 1 ? ProloguePalette.MOSS_LIGHT : (h == 0 ? ProloguePalette.MOSS_DARK : ProloguePalette.MOSS_MID));
                    batch.draw(whitePixel, sx, sy, px, px);
                }
            }
        }
        batch.setColor(Color.WHITE);
    }
}
