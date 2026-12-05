package com.Ruinfall.frontend.prologue;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;

import java.util.List;

/**
 * Pooled pixel-snapped particle system for the Bioluminescent Cave Prologue:
 * dust puffs, wall flakes, sweat drops, dash spores, ambient spores,
 * stalactite water drips with surface ripple rings, and collapsing bridge pebbles.
 */
public class PixelParticles {
    private static final int MAX_PARTICLES = 320;
    private static final int MAX_DRIPS = 12;
    private static final int MAX_RIPPLES = 16;

    private static class Particle {
        boolean active;
        float x, y, vx, vy, gravity;
        float life, maxLife;
        int pixelSize = 1;
        boolean additive;
        final Color color = new Color();
    }

    private static class WaterDrip {
        boolean active;
        float x, y, vy, targetY;
    }

    private static class RippleRing {
        boolean active;
        float x, y, age, maxAge;
    }

    private final Particle[] pool = new Particle[MAX_PARTICLES];
    private final WaterDrip[] drips = new WaterDrip[MAX_DRIPS];
    private final RippleRing[] ripples = new RippleRing[MAX_RIPPLES];

    private float ambientSporeAccum = 0f;
    private float shaftMoteAccum = 0f;
    private float dripTimer = 1.4f;
    private boolean dripLandedThisFrame = false;

    public PixelParticles() {
        for (int i = 0; i < MAX_PARTICLES; i++) pool[i] = new Particle();
        for (int i = 0; i < MAX_DRIPS; i++) drips[i] = new WaterDrip();
        for (int i = 0; i < MAX_RIPPLES; i++) ripples[i] = new RippleRing();
    }

    public void clear() {
        for (Particle p : pool) p.active = false;
        for (WaterDrip d : drips) d.active = false;
        for (RippleRing r : ripples) r.active = false;
    }

    public boolean consumeDripLanded() {
        boolean v = dripLandedThisFrame;
        dripLandedThisFrame = false;
        return v;
    }

    private Particle alloc() {
        for (Particle p : pool) {
            if (!p.active) return p;
        }
        return null;
    }

    public void spawn(float x, float y, float vx, float vy, float gravity, float life, int pixelSize, Color col, boolean additive) {
        Particle p = alloc();
        if (p == null) return;
        p.active = true;
        p.x = x;
        p.y = y;
        p.vx = vx;
        p.vy = vy;
        p.gravity = gravity;
        p.life = life;
        p.maxLife = Math.max(0.01f, life);
        p.pixelSize = pixelSize;
        p.color.set(col);
        p.additive = additive;
    }

    public void emitDustPuff(float x, float y, int count, float spreadVx) {
        for (int i = 0; i < count; i++) {
            float vx = spreadVx + MathUtils.random(-2.2f, 2.2f);
            float vy = MathUtils.random(0.6f, 2.6f);
            Color col = MathUtils.randomBoolean(0.45f) ? ProloguePalette.MOSS_MID : ProloguePalette.LIME_MID;
            spawn(x + MathUtils.random(-0.25f, 0.25f), y + 0.05f, vx, vy, -4.0f, MathUtils.random(0.18f, 0.34f), MathUtils.randomBoolean(0.3f) ? 2 : 1, col, false);
        }
    }

    public void emitTurnDust(float x, float y, int newDir) {
        for (int i = 0; i < 4; i++) {
            float vx = -newDir * MathUtils.random(1.2f, 3.2f);
            float vy = MathUtils.random(0.8f, 2.2f);
            spawn(x, y + 0.08f, vx, vy, -3.5f, MathUtils.random(0.18f, 0.28f), 1, ProloguePalette.LIME_LIGHT, false);
        }
    }

    public void emitWallFlake(float x, float y, int wallDir) {
        Color col = MathUtils.randomBoolean(0.4f) ? ProloguePalette.MOSS_DARK : ProloguePalette.LIME_MID;
        spawn(x, y, -wallDir * MathUtils.random(0.6f, 1.8f), MathUtils.random(-1.5f, 0.4f), -12.0f, MathUtils.random(0.20f, 0.36f), 1, col, false);
    }

    public void emitSweatDrop(float x, float y, int facing) {
        Color sweat = new Color(0.70f, 0.92f, 1.0f, 0.95f);
        spawn(x + facing * 0.25f, y, facing * MathUtils.random(1.2f, 2.4f), MathUtils.random(2.4f, 3.8f), -18.0f, 0.38f, 1, sweat, false);
    }

    public void emitDashBurst(float x, float y, float dirX, float dirY) {
        float baseAng = MathUtils.atan2(dirY, dirX);
        for (int i = 0; i < 14; i++) {
            float ang = baseAng + MathUtils.random(-0.6f, 0.6f);
            float spd = MathUtils.random(3.5f, 9.5f);
            Color c = (i % 3 == 0) ? ProloguePalette.FLASH_WHITE : ProloguePalette.BIO_TEAL;
            spawn(x + MathUtils.random(-0.2f, 0.2f), y + MathUtils.random(-0.2f, 0.2f),
                MathUtils.cos(ang) * spd, MathUtils.sin(ang) * spd, -2.0f, MathUtils.random(0.22f, 0.42f),
                i % 4 == 0 ? 2 : 1, c, true);
        }
    }

    public void emitPebbles(float x, float y, int count) {
        for (int i = 0; i < count; i++) {
            Color c = MathUtils.randomBoolean(0.5f) ? ProloguePalette.EARTH_ROOT : ProloguePalette.LIME_MID;
            spawn(x + MathUtils.random(0.1f, 0.9f), y + MathUtils.random(0f, 0.4f),
                MathUtils.random(-1.5f, 1.5f), MathUtils.random(-1.5f, 0.8f), -24.0f,
                MathUtils.random(0.28f, 0.55f), MathUtils.randomBoolean(0.35f) ? 2 : 1, c, false);
        }
    }

    public void emitSparkles(float x, float y, Color col, int count) {
        for (int i = 0; i < count; i++) {
            float ang = i * (MathUtils.PI2 / count) + MathUtils.random(-0.2f, 0.2f);
            float spd = MathUtils.random(2.5f, 6.5f);
            spawn(x, y, MathUtils.cos(ang) * spd, MathUtils.sin(ang) * spd, -3.0f,
                MathUtils.random(0.25f, 0.48f), (i % 2 == 0) ? 2 : 1, col, true);
        }
    }

    public void update(float dt, float camX, float camY, PrologueLevel level) {
        dripLandedThisFrame = false;

        // Ambient bioluminescent spores across visible view
        float left = camX - PrologueCamera.VIEW_W * 0.5f - 1f;
        float right = camX + PrologueCamera.VIEW_W * 0.5f + 1f;
        float bottom = camY - PrologueCamera.VIEW_H * 0.5f - 1f;
        float top = camY + PrologueCamera.VIEW_H * 0.5f + 1f;

        ambientSporeAccum += dt * 10.0f;
        while (ambientSporeAccum >= 1.0f) {
            ambientSporeAccum -= 1.0f;
            float sx = MathUtils.random(left, right);
            float sy = MathUtils.random(bottom, top);
            Color col = MathUtils.randomBoolean(0.70f) ? ProloguePalette.BIO_TEAL : ProloguePalette.BIO_VIOLET;
            spawn(sx, sy, MathUtils.random(-0.4f, 0.4f), MathUtils.random(0.35f, 0.9f), 0f,
                MathUtils.random(1.8f, 3.2f), 1, col, true);
        }

        // Dust motes inside visible light shafts
        shaftMoteAccum += dt * 4.5f;
        while (shaftMoteAccum >= 1.0f) {
            shaftMoteAccum -= 1.0f;
            List<PrologueLevel.LightShaft> shafts = level.getLightShafts();
            if (!shafts.isEmpty()) {
                PrologueLevel.LightShaft s = shafts.get(MathUtils.random(shafts.size() - 1));
                if (s.x + s.width >= left && s.x <= right) {
                    float t = MathUtils.random(0.1f, 0.9f);
                    float mx = s.x + t * 2.5f + MathUtils.random(0f, s.width);
                    float my = MathUtils.lerp(s.topY, s.bottomY, t);
                    spawn(mx, my, MathUtils.random(-0.2f, 0.3f), MathUtils.random(-0.2f, 0.25f), 0f,
                        MathUtils.random(1.5f, 2.8f), 1, new Color(1.0f, 0.92f, 0.68f, 0.65f), true);
                }
            }
        }

        // Periodic ceiling water drips
        dripTimer -= dt;
        if (dripTimer <= 0f) {
            dripTimer = MathUtils.random(1.5f, 2.8f);
            List<PrologueLevel.DripSource> sources = level.getDripSources();
            if (!sources.isEmpty()) {
                PrologueLevel.DripSource src = sources.get(MathUtils.random(sources.size() - 1));
                for (WaterDrip d : drips) {
                    if (!d.active) {
                        d.active = true;
                        d.x = src.x + MathUtils.random(-0.3f, 0.3f);
                        d.y = src.y;
                        d.vy = -1.5f;
                        d.targetY = src.waterSurfaceY;
                        break;
                    }
                }
            }
        }

        for (WaterDrip d : drips) {
            if (!d.active) continue;
            d.vy -= 22.0f * dt;
            d.y += d.vy * dt;
            if (d.y <= d.targetY) {
                d.active = false;
                dripLandedThisFrame = true;
                spawnRipple(d.x, d.targetY);
                spawn(d.x, d.targetY + 0.1f, -1.2f, 2.2f, -18f, 0.22f, 1, ProloguePalette.WATER_TOP, false);
                spawn(d.x, d.targetY + 0.1f, 1.2f, 2.2f, -18f, 0.22f, 1, ProloguePalette.WATER_TOP, false);
            }
        }

        for (RippleRing r : ripples) {
            if (!r.active) continue;
            r.age += dt;
            if (r.age >= r.maxAge) r.active = false;
        }

        for (Particle p : pool) {
            if (!p.active) continue;
            p.life -= dt;
            if (p.life <= 0f) {
                p.active = false;
                continue;
            }
            p.vy += p.gravity * dt;
            p.x += p.vx * dt;
            p.y += p.vy * dt;
        }
    }

    private void spawnRipple(float x, float y) {
        for (RippleRing r : ripples) {
            if (!r.active) {
                r.active = true;
                r.x = x;
                r.y = y;
                r.age = 0f;
                r.maxAge = 0.55f;
                return;
            }
        }
    }

    public void render(SpriteBatch batch, Texture whitePixel, boolean additivePass) {
        if (whitePixel == null) return;
        final float px = 1.0f / 8.0f;

        if (!additivePass) {
            for (WaterDrip d : drips) {
                if (!d.active) continue;
                batch.setColor(ProloguePalette.WATER_TOP);
                batch.draw(whitePixel, PrologueCamera.snapToPixel(d.x), PrologueCamera.snapToPixel(d.y), px, px * 2);
            }
            for (RippleRing r : ripples) {
                if (!r.active) continue;
                float t = r.age / r.maxAge;
                float a = 1.0f - t;
                batch.setColor(ProloguePalette.WATER_TOP.r, ProloguePalette.WATER_TOP.g, ProloguePalette.WATER_TOP.b, a);
                // Expanding 1-px pixel ripple rings (2 rings)
                float r1 = t * 1.4f;
                drawPixelEllipse(batch, whitePixel, r.x, r.y, r1, r1 * 0.35f, px);
                if (t > 0.2f) {
                    float r2 = (t - 0.2f) * 1.1f;
                    drawPixelEllipse(batch, whitePixel, r.x, r.y, r2, r2 * 0.35f, px);
                }
            }
        }

        for (Particle p : pool) {
            if (!p.active || p.additive != additivePass) continue;
            float a = MathUtils.clamp(p.life / p.maxLife, 0f, 1f) * p.color.a;
            batch.setColor(p.color.r, p.color.g, p.color.b, a);
            float sz = p.pixelSize * px;
            batch.draw(whitePixel, PrologueCamera.snapToPixel(p.x), PrologueCamera.snapToPixel(p.y), sz, sz);
        }
        batch.setColor(Color.WHITE);
    }

    private void drawPixelEllipse(SpriteBatch batch, Texture whitePixel, float cx, float cy, float rx, float ry, float px) {
        int steps = 12;
        for (int i = 0; i < steps; i++) {
            float a = i * (MathUtils.PI2 / steps);
            float x = PrologueCamera.snapToPixel(cx + MathUtils.cos(a) * rx);
            float y = PrologueCamera.snapToPixel(cy + MathUtils.sin(a) * ry);
            batch.draw(whitePixel, x, y, px, px);
        }
    }
}
