package com.Ruinfall.frontend.visuals;

import com.Ruinfall.frontend.systems.GameSettings;
import com.Ruinfall.frontend.world.LushCaveStage;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;

import java.util.List;

/**
 * Pooled, zero-allocation-per-frame procedural LibGDX particle engine.
 * Renders crisp squares, 45-degree diamonds, and velocity-aligned streaks
 * using {@link com.Ruinfall.frontend.systems.AssetManager#getWhitePixel()} (zero external image assets).
 */
public class ParticleSystem {

    public enum Shape {
        SQUARE,
        DIAMOND,
        STREAK
    }

    private static final class Particle {
        float x, y;
        float vx, vy;
        float ax, ay;
        float drag;
        float life, maxLife;
        float startSize, endSize;
        float streakLengthMult = 1.0f;
        float rotation, rotSpeed;
        float startR, startG, startB, startA;
        float endR, endG, endB, endA;
        float wobbleAmp, wobbleFreq, wobblePhase;
        float pulseFreq, pulsePhase;
        boolean additive;
        Shape shape = Shape.SQUARE;

        void reset() {
            x = y = vx = vy = ax = ay = drag = life = maxLife = 0f;
            startSize = endSize = 0f;
            streakLengthMult = 1.0f;
            rotation = rotSpeed = 0f;
            startR = startG = startB = startA = 0f;
            endR = endG = endB = endA = 0f;
            wobbleAmp = wobbleFreq = wobblePhase = 0f;
            pulseFreq = pulsePhase = 0f;
            additive = false;
            shape = Shape.SQUARE;
        }
    }

    public static final int MAX_PARTICLES = 1024;
    private static final int MAX_RINGS = 64;

    // Hoisted zero-allocation Color palettes for torches, light-cone motes, and biome-blended ambient VFX
    private static final Color TORCH_EMBER_AMBER = new Color(1.00f, 0.78f, 0.28f, 0.96f);
    private static final Color TORCH_EMBER_RED_FADE = new Color(0.78f, 0.14f, 0.04f, 0.0f);
    private static final Color BRAZIER_EMBER_CYAN = new Color(0.36f, 0.94f, 1.00f, 0.95f);
    private static final Color BRAZIER_EMBER_VIOLET_FADE = new Color(0.58f, 0.26f, 0.96f, 0.0f);
    private static final Color TORCH_SMOKE_START = new Color(0.20f, 0.14f, 0.28f, 0.24f);
    private static final Color TORCH_SMOKE_END = new Color(0.14f, 0.10f, 0.22f, 0.0f);
    private static final Color MOTE_WARM_LIGHT = new Color(1.00f, 0.88f, 0.56f, 0.62f);
    private static final Color MOTE_COOL_LIGHT = new Color(0.56f, 0.94f, 1.00f, 0.60f);

    private static final Color LUSH_EMERALD_SPORE = new Color(0.34f, 0.96f, 0.70f, 0.52f);
    private static final Color LUSH_MOSS_SPECK = new Color(0.28f, 0.74f, 0.42f, 0.64f);
    private static final Color TRANSITION_TEAL_SPORE = new Color(0.28f, 0.88f, 0.86f, 0.52f);
    private static final Color TRANSITION_GLOW_DUST = new Color(0.68f, 0.94f, 0.82f, 0.46f);
    private static final Color CRYSTAL_CYAN_MOTE = new Color(0.34f, 0.92f, 1.00f, 0.60f);
    private static final Color CRYSTAL_AMETHYST_MOTE = new Color(0.72f, 0.44f, 1.00f, 0.56f);
    private static final Color CRYSTAL_CAVERN_MIST = new Color(0.22f, 0.28f, 0.56f, 0.22f);

    private final Particle[] pool = new Particle[MAX_PARTICLES];
    private int activeCount = 0;
    private int overwriteCursor = 0;

    private static final class SimpleRing {
        boolean inUse;
        float life;
    }

    private final SimpleRing[] ringPool = new SimpleRing[MAX_RINGS];
    private int activeRingCount = 0;
    private final Color scratchColor = new Color();
    private final Color scratchEndColor = new Color();
    private final Color prevBatchColor = new Color();

    private float biomeBlend = 0f;
    private float ambientAccum = 0f;
    private float torchEmberAccum = 0f;
    private float torchSmokeAccum = 0f;
    private float torchMoteAccum = 0f;
    private float skylightMoteAccum = 0f;

    public ParticleSystem() {
        for (int i = 0; i < MAX_PARTICLES; i++) {
            pool[i] = new Particle();
        }
        for (int i = 0; i < MAX_RINGS; i++) {
            ringPool[i] = new SimpleRing();
        }
    }

    public void clear() {
        for (int i = 0; i < activeCount; i++) {
            pool[i].reset();
        }
        activeCount = 0;
        overwriteCursor = 0;
        for (int i = 0; i < MAX_RINGS; i++) {
            ringPool[i].inUse = false;
            ringPool[i].life = 0f;
        }
        activeRingCount = 0;
        ambientAccum = 0f;
        torchEmberAccum = 0f;
        torchSmokeAccum = 0f;
        torchMoteAccum = 0f;
        skylightMoteAccum = 0f;
    }

    public void setBiomeBlend(float biomeBlend) {
        this.biomeBlend = MathUtils.clamp(biomeBlend, 0f, 1f);
    }

    public float getBiomeBlend() {
        return biomeBlend;
    }

    public int getActiveCount() {
        return activeCount;
    }

    public int getActiveParticleCount() {
        return activeCount;
    }

    public int getPooledParticleCount() {
        return MAX_PARTICLES - activeCount;
    }

    public int getActiveRingCount() {
        return activeRingCount;
    }

    public void emitBurst(float x, float y, int count, float minSpeed, float maxSpeed,
                          float drag, float gravity, float minLife, float maxLife,
                          float minSize, float maxSize, Color color) {
        Color c = (color != null) ? color : Color.WHITE;
        scratchEndColor.set(c.r, c.g, c.b, 0f);
        for (int i = 0; i < count; i++) {
            float angle = MathUtils.random(0f, MathUtils.PI2);
            float spd = MathUtils.random(minSpeed, maxSpeed);
            float life = MathUtils.random(minLife, maxLife);
            float size = MathUtils.random(minSize, maxSize);
            spawn(x, y,
                MathUtils.cos(angle) * spd, MathUtils.sin(angle) * spd,
                0f, -gravity, drag, life,
                size, size * 0.2f,
                c, scratchEndColor, false, Shape.SQUARE);
        }
    }

    public void emitDirectional(float x, float y, float centerAngleDeg, float spreadDeg, int count,
                                float minSpeed, float maxSpeed, float drag, float gravity,
                                float minLife, float maxLife, Color color) {
        Color c = (color != null) ? color : Color.WHITE;
        scratchEndColor.set(c.r, c.g, c.b, 0f);
        for (int i = 0; i < count; i++) {
            float angleRad = (centerAngleDeg + MathUtils.random(-spreadDeg * 0.5f, spreadDeg * 0.5f)) * MathUtils.degreesToRadians;
            float spd = MathUtils.random(minSpeed, maxSpeed);
            float life = MathUtils.random(minLife, maxLife);
            spawn(x, y,
                MathUtils.cos(angleRad) * spd, MathUtils.sin(angleRad) * spd,
                0f, -gravity, drag, life,
                0.14f, 0.03f,
                c, scratchEndColor, false, Shape.STREAK);
        }
    }

    public void emitRing(float x, float y, float startRadius, float maxRadius, float life, float thickness, Color color) {
        float clampedLife = Math.max(0.05f, life);
        for (int i = 0; i < MAX_RINGS; i++) {
            if (!ringPool[i].inUse) {
                ringPool[i].inUse = true;
                ringPool[i].life = clampedLife;
                activeRingCount++;
                break;
            }
        }
        int sparks = 14;
        Color c = (color != null) ? color : Color.WHITE;
        scratchEndColor.set(c.r, c.g, c.b, 0f);
        float speed = (maxRadius - startRadius) / Math.max(0.08f, life);
        for (int i = 0; i < sparks; i++) {
            float a = (i / (float) sparks) * MathUtils.PI2;
            spawn(x + MathUtils.cos(a) * startRadius, y + MathUtils.sin(a) * startRadius,
                MathUtils.cos(a) * speed, MathUtils.sin(a) * speed,
                0f, 0f, 2.5f, life,
                Math.max(0.10f, thickness), 0.02f,
                c, scratchEndColor, true, Shape.DIAMOND);
        }
    }

    public void emitShockwave(float x, float y, float startRadius, float maxRadius, float thickness, float duration, Color color) {
        emitRing(x, y, startRadius, maxRadius, duration, thickness, color);
    }

    public void emit(float x, float y, float vx, float vy, float drag, float gravity,
                     float size, float endScale, float life, Color color) {
        Color c = (color != null) ? color : Color.WHITE;
        scratchEndColor.set(c.r, c.g, c.b, 0f);
        spawn(x, y, vx, vy, 0f, -gravity, drag, life, size, size * Math.max(0.05f, endScale), c, scratchEndColor, false, Shape.SQUARE);
    }

    private Particle obtain() {
        if (activeCount < MAX_PARTICLES) {
            return pool[activeCount++];
        }
        Particle recycled = pool[overwriteCursor];
        overwriteCursor = (overwriteCursor + 1) % MAX_PARTICLES;
        recycled.reset();
        return recycled;
    }

    private void free(int index) {
        activeCount--;
        if (index < activeCount) {
            Particle dead = pool[index];
            pool[index] = pool[activeCount];
            pool[activeCount] = dead;
        }
        pool[activeCount].reset();
    }

    public void spawn(
            float x, float y,
            float vx, float vy,
            float ax, float ay,
            float drag,
            float life,
            float startSize, float endSize,
            Color startColor, Color endColor,
            boolean additive,
            Shape shape
    ) {
        spawnFull(x, y, vx, vy, ax, ay, drag, life, startSize, endSize,
                1.0f, 0f, 0f, startColor, endColor, 0f, 0f, additive, shape);
    }

    public void spawnFull(
            float x, float y,
            float vx, float vy,
            float ax, float ay,
            float drag,
            float life,
            float startSize, float endSize,
            float streakLengthMult,
            float rotation, float rotSpeed,
            Color startColor, Color endColor,
            float wobbleAmp, float wobbleFreq,
            boolean additive,
            Shape shape
    ) {
        if (life <= 0f || !Float.isFinite(life)) return;
        Color sc = (startColor != null) ? startColor : Color.WHITE;
        Particle p = obtain();
        p.x = x;
        p.y = y;
        p.vx = vx;
        p.vy = vy;
        p.ax = ax;
        p.ay = ay;
        p.drag = drag;
        p.life = life;
        p.maxLife = life;
        p.startSize = startSize;
        p.endSize = endSize;
        p.streakLengthMult = streakLengthMult;
        p.rotation = rotation;
        p.rotSpeed = rotSpeed;
        p.startR = sc.r;
        p.startG = sc.g;
        p.startB = sc.b;
        p.startA = sc.a;
        if (endColor != null) {
            p.endR = endColor.r;
            p.endG = endColor.g;
            p.endB = endColor.b;
            p.endA = endColor.a;
        } else {
            p.endR = sc.r;
            p.endG = sc.g;
            p.endB = sc.b;
            p.endA = 0f;
        }
        p.wobbleAmp = wobbleAmp;
        p.wobbleFreq = wobbleFreq;
        p.wobblePhase = MathUtils.random(0f, MathUtils.PI2);
        p.pulseFreq = 0f;
        p.pulsePhase = 0f;
        p.additive = additive;
        p.shape = shape;
    }

    public void emitDust(float x, float y, float vx, float vy, float size, float life, Color color) {
        Color c = (color != null) ? color : Color.WHITE;
        scratchEndColor.set(c.r, c.g, c.b, 0f);
        spawnFull(
                x, y, vx, vy,
                0f, 1.8f, 4.5f,
                life, size, size * 0.25f,
                1.0f, MathUtils.random(0f, 360f), MathUtils.random(-90f, 90f),
                c, scratchEndColor,
                0f, 0f, false, Shape.SQUARE
        );
    }

    public void emitSpark(float x, float y, float vx, float vy, float size, float life, Color startCol, Color endCol, boolean streak) {
        spawnFull(
                x, y, vx, vy,
                0f, -6.0f, 2.8f,
                life, size, size * 0.1f,
                streak ? 3.2f : 1.0f,
                45f, 0f,
                startCol, endCol,
                0f, 0f, true,
                streak ? Shape.STREAK : Shape.DIAMOND
        );
    }

    public void emitDebris(float x, float y, float vx, float vy, float size, float life, Color color) {
        Color c = (color != null) ? color : Color.WHITE;
        scratchEndColor.set(c.r, c.g, c.b, 0f);
        spawnFull(
                x, y, vx, vy,
                0f, -34.0f, 0.8f,
                life, size, size * 0.6f,
                1.0f, MathUtils.random(0f, 360f), MathUtils.random(-320f, 320f),
                c, scratchEndColor,
                0f, 0f, false, Shape.SQUARE
        );
    }

    public void emitSpore(float x, float y, float vx, float vy, float size, float life, Color color) {
        Color c = (color != null) ? color : Color.WHITE;
        scratchEndColor.set(c.r, c.g, c.b, 0f);
        spawnFull(
                x, y, vx, vy,
                0f, 0.12f, 0.2f,
                life, size * 0.7f, size,
                1.0f, 45f, MathUtils.random(-35f, 35f),
                c, scratchEndColor,
                MathUtils.random(0.25f, 0.65f), MathUtils.random(1.8f, 3.4f),
                true, Shape.DIAMOND
        );
    }

    public void emitEmber(float x, float y, float vx, float vy, float size, float life, Color startCol, Color endCol) {
        spawnFull(
                x, y, vx, vy,
                0f, 1.4f, 0.4f,
                life, size, size * 0.2f,
                2.2f, 45f, 0f,
                startCol, endCol,
                MathUtils.random(0.5f, 1.3f), MathUtils.random(3.5f, 6.5f),
                true, Shape.DIAMOND
        );
    }

    /**
     * Emits a rising torch ember with subtle horizontal sine sway:
     * amber -> deep red -> transparent for warm torches, or cyan -> violet -> transparent for crystal braziers.
     */
    public void emitTorchEmbers(float x, float y, boolean isCrystalBrazier) {
        Color startCol = isCrystalBrazier ? BRAZIER_EMBER_CYAN : TORCH_EMBER_AMBER;
        Color endCol = isCrystalBrazier ? BRAZIER_EMBER_VIOLET_FADE : TORCH_EMBER_RED_FADE;
        spawnFull(
                x + MathUtils.random(-0.14f, 0.14f),
                y + MathUtils.random(-0.04f, 0.10f),
                MathUtils.random(-0.22f, 0.22f),
                MathUtils.random(0.95f, 1.95f),
                0f, 0.45f, 0.35f,
                MathUtils.random(0.65f, 1.35f),
                MathUtils.random(0.055f, 0.105f),
                0.015f,
                1.0f, 45f, MathUtils.random(-60f, 60f),
                startCol, endCol,
                MathUtils.random(0.28f, 0.65f), MathUtils.random(4.0f, 7.2f),
                true, Shape.DIAMOND
        );
    }

    /**
     * Emits a faint rising dark-violet smoke wisp above a torch or brazier.
     */
    public void emitTorchSmoke(float x, float y) {
        spawnFull(
                x + MathUtils.random(-0.12f, 0.12f),
                y + MathUtils.random(0.08f, 0.22f),
                MathUtils.random(-0.18f, 0.18f),
                MathUtils.random(0.45f, 0.92f),
                0f, 0.15f, 0.65f,
                MathUtils.random(1.0f, 1.8f),
                MathUtils.random(0.16f, 0.26f),
                MathUtils.random(0.30f, 0.46f),
                1.0f, MathUtils.random(0f, 360f), MathUtils.random(-28f, 28f),
                TORCH_SMOKE_START, TORCH_SMOKE_END,
                MathUtils.random(0.18f, 0.42f), MathUtils.random(1.8f, 3.2f),
                false, Shape.SQUARE
        );
    }

    /**
     * Emits an illuminated dust mote that pulses brighter as it drifts through torch or ceiling light cones.
     */
    public void emitIlluminatedMote(float x, float y, float vx, float vy, float size, float life, Color color) {
        if (life <= 0f) return;
        Color c = (color != null) ? color : MOTE_WARM_LIGHT;
        scratchEndColor.set(c.r, c.g, c.b, 0f);
        Particle p = obtain();
        p.x = x;
        p.y = y;
        p.vx = vx;
        p.vy = vy;
        p.ax = 0f;
        p.ay = 0.08f;
        p.drag = 0.25f;
        p.life = life;
        p.maxLife = life;
        p.startSize = size * 0.75f;
        p.endSize = size;
        p.streakLengthMult = 1.0f;
        p.rotation = 45f;
        p.rotSpeed = MathUtils.random(-25f, 25f);
        p.startR = c.r;
        p.startG = c.g;
        p.startB = c.b;
        p.startA = c.a;
        p.endR = scratchEndColor.r;
        p.endG = scratchEndColor.g;
        p.endB = scratchEndColor.b;
        p.endA = 0f;
        p.wobbleAmp = MathUtils.random(0.18f, 0.45f);
        p.wobbleFreq = MathUtils.random(1.6f, 3.2f);
        p.wobblePhase = MathUtils.random(0f, MathUtils.PI2);
        p.pulseFreq = MathUtils.random(4.2f, 7.5f);
        p.pulsePhase = MathUtils.random(0f, MathUtils.PI2);
        p.additive = true;
        p.shape = Shape.DIAMOND;
    }

    /**
     * Updates torch ember, smoke wisp, and illuminated light-cone dust mote emission for visible torches.
     * Intended for foreground particle layers (`fgParticles`) so embers & light motes render in front of terrain.
     */
    public void updateTorchParticles(float dt, OrthographicCamera camera, List<StageDecorHelper.TorchLight> torches) {
        if (dt <= 0f || !Float.isFinite(dt) || camera == null || torches == null || torches.isEmpty()) return;
        float scale = GameSettings.getInstance().getVfxIntensity().getAmbientParticleScale();
        if (scale <= 0f) return;
        float clampedDt = Math.min(dt, 0.1f);

        float halfW = camera.viewportWidth * 0.5f + 2.5f;
        float halfH = camera.viewportHeight * 0.5f + 2.5f;
        float left = camera.position.x - halfW;
        float right = camera.position.x + halfW;
        float bottom = camera.position.y - halfH;
        float top = camera.position.y + halfH;

        int visibleCount = 0;
        for (int i = 0, n = torches.size(); i < n; i++) {
            StageDecorHelper.TorchLight t = torches.get(i);
            if (t != null && t.worldX >= left && t.worldX <= right && t.flameY >= bottom && t.flameY <= top) {
                visibleCount++;
            }
        }
        if (visibleCount == 0) return;

        float cappedVisible = Math.min(visibleCount, 8);
        torchEmberAccum += clampedDt * scale * (3.2f * cappedVisible);
        torchSmokeAccum += clampedDt * scale * (0.85f * cappedVisible);
        torchMoteAccum += clampedDt * scale * (2.6f * cappedVisible);

        while (torchEmberAccum >= 1.0f) {
            torchEmberAccum -= 1.0f;
            StageDecorHelper.TorchLight t = pickVisibleTorch(torches, left, right, bottom, top, visibleCount);
            if (t != null) {
                emitTorchEmbers(t.worldX, t.flameY, t.isCrystalBrazier);
            }
        }

        while (torchSmokeAccum >= 1.0f) {
            torchSmokeAccum -= 1.0f;
            StageDecorHelper.TorchLight t = pickVisibleTorch(torches, left, right, bottom, top, visibleCount);
            if (t != null) {
                emitTorchSmoke(t.worldX, t.flameY);
            }
        }

        while (torchMoteAccum >= 1.0f) {
            torchMoteAccum -= 1.0f;
            StageDecorHelper.TorchLight t = pickVisibleTorch(torches, left, right, bottom, top, visibleCount);
            if (t != null) {
                float dist = MathUtils.random(0.5f, 3.8f);
                float angleDeg = t.rayAngle + MathUtils.random(-36f, 36f);
                float angleRad = angleDeg * MathUtils.degreesToRadians;
                float mx = t.worldX + MathUtils.cos(angleRad) * dist;
                float my = t.flameY + MathUtils.sin(angleRad) * dist;
                scratchColor.set(MOTE_WARM_LIGHT).lerp(MOTE_COOL_LIGHT, t.isCrystalBrazier ? 1.0f : t.biomeBlend);
                scratchColor.a = MathUtils.random(0.32f, 0.64f);
                emitIlluminatedMote(
                        mx, my,
                        MathUtils.random(-0.22f, 0.22f),
                        MathUtils.random(0.12f, 0.42f),
                        MathUtils.random(0.055f, 0.105f),
                        MathUtils.random(1.4f, 2.6f),
                        scratchColor
                );
            }
        }
    }

    private StageDecorHelper.TorchLight pickVisibleTorch(
            List<StageDecorHelper.TorchLight> torches,
            float left, float right, float bottom, float top,
            int visibleCount
    ) {
        int target = MathUtils.random(visibleCount - 1);
        int seen = 0;
        for (int i = 0, n = torches.size(); i < n; i++) {
            StageDecorHelper.TorchLight t = torches.get(i);
            if (t != null && t.worldX >= left && t.worldX <= right && t.flameY >= bottom && t.flameY <= top) {
                if (seen == target) return t;
                seen++;
            }
        }
        return null;
    }

    /**
     * Emits pulsing illuminated dust motes inside visible ceiling skylight cones.
     */
    public void updateSkylightMotes(float dt, OrthographicCamera camera, List<LushCaveStage.Skylight> skylights, float visibility) {
        if (dt <= 0f || !Float.isFinite(dt) || camera == null || skylights == null || skylights.isEmpty() || visibility <= 0.05f) return;
        float scale = GameSettings.getInstance().getVfxIntensity().getAmbientParticleScale();
        if (scale <= 0f) return;
        float clampedDt = Math.min(dt, 0.1f);

        float halfW = camera.viewportWidth * 0.5f + 1.5f;
        float halfH = camera.viewportHeight * 0.5f + 1.5f;
        float left = camera.position.x - halfW;
        float right = camera.position.x + halfW;
        float bottom = camera.position.y - halfH;
        float top = camera.position.y + halfH;

        int visibleCount = 0;
        for (int i = 0, n = skylights.size(); i < n; i++) {
            LushCaveStage.Skylight ray = skylights.get(i);
            float minX = Math.min(ray.topX, ray.topX + ray.slant);
            float maxX = Math.max(ray.topX + ray.width, ray.topX + ray.slant + ray.width * 1.6f);
            if (maxX >= left && minX <= right && ray.topY >= bottom && ray.bottomY <= top) {
                visibleCount++;
            }
        }
        if (visibleCount == 0) return;

        skylightMoteAccum += clampedDt * scale * (7.5f * visibility);
        while (skylightMoteAccum >= 1.0f) {
            skylightMoteAccum -= 1.0f;
            int target = MathUtils.random(visibleCount - 1);
            int seen = 0;
            LushCaveStage.Skylight chosen = null;
            for (int i = 0, n = skylights.size(); i < n; i++) {
                LushCaveStage.Skylight ray = skylights.get(i);
                float minX = Math.min(ray.topX, ray.topX + ray.slant);
                float maxX = Math.max(ray.topX + ray.width, ray.topX + ray.slant + ray.width * 1.6f);
                if (maxX >= left && minX <= right && ray.topY >= bottom && ray.bottomY <= top) {
                    if (seen == target) {
                        chosen = ray;
                        break;
                    }
                    seen++;
                }
            }
            if (chosen == null) continue;
            float tY = MathUtils.random(0.05f, 0.92f);
            float my = MathUtils.lerp(chosen.topY, chosen.bottomY, tY);
            float beamW = MathUtils.lerp(chosen.width, chosen.width * 1.65f, tY);
            float mx = chosen.topX + chosen.slant * tY + MathUtils.random(0f, beamW);
            if (mx >= left && mx <= right && my >= bottom && my <= top) {
                scratchColor.set(MOTE_WARM_LIGHT).lerp(MOTE_COOL_LIGHT, biomeBlend);
                scratchColor.a = MathUtils.random(0.30f, 0.58f) * visibility * chosen.intensity;
                emitIlluminatedMote(
                        mx, my,
                        MathUtils.random(-0.18f, 0.24f),
                        MathUtils.random(-0.16f, 0.22f),
                        MathUtils.random(0.06f, 0.11f),
                        MathUtils.random(1.9f, 3.2f),
                        scratchColor
                );
            }
        }
    }

    /**
     * Continuously blends ambient biome particle spawn weights from Lush Cave (0.0f)
     * through mixed teal transition (0.5f) to Deep Crystal Cavern (1.0f).
     * Call on `bgParticles` with {@code backgroundLayer = true} so ambient particles render strictly behind terrain.
     */
    public void updateAmbientBiomeParticles(float dt, OrthographicCamera camera, float blend, boolean backgroundLayer) {
        if (dt <= 0f || !Float.isFinite(dt) || camera == null) return;
        float scale = GameSettings.getInstance().getVfxIntensity().getAmbientParticleScale();
        if (scale <= 0f) return;
        float clampedDt = Math.min(dt, 0.1f);

        float b = Float.isFinite(blend) ? MathUtils.clamp(blend, 0f, 1f) : 0f;
        this.biomeBlend = b;

        float halfW = camera.viewportWidth * 0.55f;
        float halfH = camera.viewportHeight * 0.55f;
        float left = camera.position.x - halfW;
        float right = camera.position.x + halfW;
        float bottom = camera.position.y - halfH;
        float top = camera.position.y + halfH;

        float rate = backgroundLayer ? 12.0f : 5.5f;
        ambientAccum += clampedDt * scale * rate;

        // Smooth triangle/ramp weights across [0.0, 0.5, 1.0]
        float lushWeight = MathUtils.clamp(1.0f - b * 1.6f, 0f, 1f);
        float midWeight = MathUtils.clamp(1.0f - Math.abs(b - 0.5f) * 2.2f, 0f, 1f);
        float crystalWeight = MathUtils.clamp((b - 0.35f) * 1.55f, 0f, 1f);
        float totalWeight = Math.max(0.001f, lushWeight + midWeight + crystalWeight);

        float alphaDepthMult = backgroundLayer ? 0.80f : 1.0f;
        float sizeDepthMult = backgroundLayer ? 0.90f : 1.05f;

        while (ambientAccum >= 1.0f) {
            ambientAccum -= 1.0f;
            float sx = MathUtils.random(left, right);
            float sy = MathUtils.random(bottom, top);
            float roll = MathUtils.random(totalWeight);

            if (roll < lushWeight) {
                if (MathUtils.randomBoolean(0.65f)) {
                    // Lush Cave emerald spore
                    scratchColor.set(LUSH_EMERALD_SPORE);
                    scratchColor.a *= MathUtils.random(0.65f, 1.0f) * alphaDepthMult;
                    emitSpore(
                            sx, sy,
                            MathUtils.random(-0.30f, 0.30f),
                            MathUtils.random(0.18f, 0.58f),
                            MathUtils.random(0.06f, 0.12f) * sizeDepthMult,
                            MathUtils.random(2.2f, 3.6f),
                            scratchColor
                    );
                } else {
                    // Gently falling leaf / moss speck
                    scratchColor.set(LUSH_MOSS_SPECK);
                    scratchColor.a *= MathUtils.random(0.65f, 1.0f) * alphaDepthMult;
                    scratchEndColor.set(scratchColor.r, scratchColor.g, scratchColor.b, 0f);
                    spawnFull(
                            sx, sy,
                            MathUtils.random(-0.25f, 0.25f),
                            MathUtils.random(-0.75f, -0.32f),
                            0f, -0.10f, 0.30f,
                            MathUtils.random(2.4f, 4.0f),
                            MathUtils.random(0.08f, 0.14f) * sizeDepthMult,
                            0.04f,
                            1.0f, MathUtils.random(0f, 360f), MathUtils.random(-55f, 55f),
                            scratchColor, scratchEndColor,
                            MathUtils.random(0.35f, 0.75f), MathUtils.random(1.6f, 2.8f),
                            false, Shape.SQUARE
                    );
                }
            } else if (roll < lushWeight + midWeight) {
                if (MathUtils.randomBoolean(0.55f)) {
                    // Mixed teal spore
                    scratchColor.set(TRANSITION_TEAL_SPORE);
                    scratchColor.a *= MathUtils.random(0.65f, 1.0f) * alphaDepthMult;
                    emitSpore(
                            sx, sy,
                            MathUtils.random(-0.28f, 0.28f),
                            MathUtils.random(0.12f, 0.48f),
                            MathUtils.random(0.06f, 0.11f) * sizeDepthMult,
                            MathUtils.random(2.0f, 3.4f),
                            scratchColor
                    );
                } else {
                    // Glowing transitional dust
                    scratchColor.set(TRANSITION_GLOW_DUST);
                    scratchColor.a *= MathUtils.random(0.60f, 1.0f) * alphaDepthMult;
                    emitIlluminatedMote(
                            sx, sy,
                            MathUtils.random(-0.22f, 0.22f),
                            MathUtils.random(-0.10f, 0.34f),
                            MathUtils.random(0.055f, 0.10f) * sizeDepthMult,
                            MathUtils.random(1.8f, 3.0f),
                            scratchColor
                    );
                }
            } else {
                float cRoll = MathUtils.random();
                if (cRoll < 0.46f) {
                    // Crisp cyan crystal refraction mote
                    scratchColor.set(CRYSTAL_CYAN_MOTE);
                    scratchColor.a *= MathUtils.random(0.65f, 1.0f) * alphaDepthMult;
                    emitIlluminatedMote(
                            sx, sy,
                            MathUtils.random(-0.24f, 0.24f),
                            MathUtils.random(0.16f, 0.56f),
                            MathUtils.random(0.06f, 0.11f) * sizeDepthMult,
                            MathUtils.random(1.7f, 2.9f),
                            scratchColor
                    );
                } else if (cRoll < 0.82f) {
                    // Crisp amethyst crystal refraction mote
                    scratchColor.set(CRYSTAL_AMETHYST_MOTE);
                    scratchColor.a *= MathUtils.random(0.65f, 1.0f) * alphaDepthMult;
                    emitIlluminatedMote(
                            sx, sy,
                            MathUtils.random(-0.22f, 0.22f),
                            MathUtils.random(0.14f, 0.50f),
                            MathUtils.random(0.06f, 0.115f) * sizeDepthMult,
                            MathUtils.random(1.8f, 3.0f),
                            scratchColor
                    );
                } else {
                    // Subtle deep cavern mist wisp
                    scratchColor.set(CRYSTAL_CAVERN_MIST);
                    scratchColor.a *= MathUtils.random(0.65f, 1.0f) * alphaDepthMult;
                    scratchEndColor.set(scratchColor.r, scratchColor.g, scratchColor.b, 0f);
                    spawnFull(
                            sx, sy,
                            MathUtils.random(-0.35f, 0.35f),
                            MathUtils.random(0.08f, 0.28f),
                            0f, 0.04f, 0.45f,
                            MathUtils.random(2.4f, 3.8f),
                            MathUtils.random(0.26f, 0.44f) * sizeDepthMult,
                            MathUtils.random(0.40f, 0.62f) * sizeDepthMult,
                            1.0f, 0f, MathUtils.random(-12f, 12f),
                            scratchColor, scratchEndColor,
                            0.22f, 1.4f,
                            true, Shape.DIAMOND
                    );
                }
            }
        }
    }

    public void update(float dt) {
        if (dt <= 0f || !Float.isFinite(dt)) return;
        int ringAlive = 0;
        for (int i = 0; i < MAX_RINGS; i++) {
            SimpleRing r = ringPool[i];
            if (!r.inUse) continue;
            r.life -= dt;
            if (r.life <= 0f) {
                r.inUse = false;
                r.life = 0f;
            } else {
                ringAlive++;
            }
        }
        activeRingCount = ringAlive;
        int i = 0;
        while (i < activeCount) {
            Particle p = pool[i];
            p.life -= dt;
            if (p.life <= 0f) {
                free(i);
                continue;
            }

            p.vx += p.ax * dt;
            p.vy += p.ay * dt;
            if (p.drag > 0f) {
                float damp = (float) Math.exp(-p.drag * dt);
                p.vx *= damp;
                p.vy *= damp;
            }

            float wobbleVx = 0f;
            if (p.wobbleAmp > 0f) {
                float elapsed = p.maxLife - p.life;
                wobbleVx = MathUtils.cos(elapsed * p.wobbleFreq + p.wobblePhase) * p.wobbleAmp;
            }

            p.x += (p.vx + wobbleVx) * dt;
            p.y += p.vy * dt;
            p.rotation += p.rotSpeed * dt;
            i++;
        }
    }

    public void render(SpriteBatch batch, OrthographicCamera camera) {
        if (activeCount == 0 || batch == null || camera == null) return;

        Texture whitePixel = ProceduralTextures.getWhitePixel();
        if (whitePixel == null) return;
        float halfW = camera.viewportWidth * 0.5f + 1.5f;
        float halfH = camera.viewportHeight * 0.5f + 1.5f;
        float minX = camera.position.x - halfW;
        float maxX = camera.position.x + halfW;
        float minY = camera.position.y - halfH;
        float maxY = camera.position.y + halfH;

        prevBatchColor.set(batch.getColor());

        // Pass 1: Standard alpha-blended particles (dust, stone chips, water droplets)
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        drawPass(batch, whitePixel, false, minX, maxX, minY, maxY);

        // Pass 2: Additive-blended glowing particles (spores, sparks, embers, soul orbs)
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
        drawPass(batch, whitePixel, true, minX, maxX, minY, maxY);

        // Restore default blend state
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        batch.setColor(prevBatchColor);
    }

    private void drawPass(SpriteBatch batch, Texture tex, boolean additivePass,
                          float minX, float maxX, float minY, float maxY) {
        for (int i = 0; i < activeCount; i++) {
            Particle p = pool[i];
            if (p.additive != additivePass) continue;
            if (p.x < minX || p.x > maxX || p.y < minY || p.y > maxY) continue;

            if (p.maxLife <= 0f) continue;
            float t = 1.0f - MathUtils.clamp(p.life / p.maxLife, 0f, 1f);
            float size = MathUtils.lerp(p.startSize, p.endSize, t);
            if (size <= 0.002f) continue;

            float r = MathUtils.lerp(p.startR, p.endR, t);
            float g = MathUtils.lerp(p.startG, p.endG, t);
            float b = MathUtils.lerp(p.startB, p.endB, t);
            float a = MathUtils.lerp(p.startA, p.endA, t);
            if (p.pulseFreq > 0f) {
                float elapsed = p.maxLife - p.life;
                float pulse = 0.55f + 0.45f * MathUtils.sin(elapsed * p.pulseFreq + p.pulsePhase);
                a *= pulse;
            }
            if (a <= 0.005f) continue;

            batch.setColor(r, g, b, a);

            float w = size;
            float h = size;
            float angle = p.rotation;

            if (p.shape == Shape.DIAMOND) {
                angle = p.rotation + 45f;
            } else if (p.shape == Shape.STREAK) {
                float speed = (float) Math.hypot(p.vx, p.vy);
                w = Math.max(size, Math.min(size * p.streakLengthMult, size + speed * 0.025f));
                h = size * 0.55f;
                angle = MathUtils.atan2(p.vy, p.vx) * MathUtils.radiansToDegrees;
            }

            float originX = w * 0.5f;
            float originY = h * 0.5f;
            batch.draw(
                    tex,
                    p.x - originX,
                    p.y - originY,
                    originX,
                    originY,
                    w,
                    h,
                    1f, 1f,
                    angle,
                    0, 0,
                    1, 1,
                    false, false
            );
        }
    }
}
