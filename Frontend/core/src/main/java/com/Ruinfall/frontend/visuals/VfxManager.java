package com.Ruinfall.frontend.visuals;

import com.Ruinfall.frontend.systems.GameSettings;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;

/**
 * Procedural special effects manager (Object Pool + zero-allocation runtime):
 * - Hit-stop (freeze frames on dash, parry, stalactite crush, and boss defeat)
 * - Pooled expanding rings & parry starbursts
 * - Celeste dash ripple & spike death burst
 * Headless-safe when Gdx.graphics is null.
 */
public class VfxManager {

    private static final Color DEATH_FLASH_COLOR = new Color(1.0f, 0.35f, 0.35f, 1.0f);
    private static final Color DASH_RIPPLE_START = new Color(0.28f, 0.94f, 1.0f, 1.0f);
    private static final Color PARRY_FLASH_COLOR = new Color(1.0f, 0.96f, 0.78f, 1.0f);
    private static final Color PARRY_RING_START = new Color(1.0f, 0.95f, 0.55f, 1.0f);

    private static final int RING_POOL_CAPACITY = 32;

    private static final class ExpandingRing {
        boolean inUse;
        float x, y;
        float radius;
        float maxRadius;
        float timer;
        float duration;
        final Color startColor = new Color(Color.WHITE);
        final Color endColor = new Color(Color.WHITE);
        boolean starburst;

        void init(float x, float y, Color start, Color end, float maxRadius, float duration, boolean starburst) {
            this.inUse = true;
            this.x = x;
            this.y = y;
            this.radius = 0.25f;
            this.maxRadius = maxRadius;
            this.duration = Math.max(0.01f, duration);
            this.timer = this.duration;
            this.startColor.set(start != null ? start : Color.WHITE);
            this.endColor.set(end != null ? end : this.startColor);
            this.starburst = starburst;
        }

        void reset() {
            this.inUse = false;
            this.radius = 0f;
            this.timer = 0f;
            this.starburst = false;
        }
    }

    private ShapeRenderer shapeRenderer;
    private final Matrix4 screenProjection = new Matrix4();
    private final ExpandingRing[] ringPool = new ExpandingRing[RING_POOL_CAPACITY];
    private int activeRingCount = 0;

    private float hitStopTimer = 0f;

    // Screen flash state
    private final Color flashColor = new Color(1f, 1f, 1f, 0f);
    private float flashTimer = 0f;
    private float flashDuration = 0.15f;
    private float flashStartAlpha = 0f;

    // Celeste death burst + wipe state
    private boolean deathActive = false;
    private float deathX, deathY;
    private float deathTimer = 0f;
    private float deathDuration = 0.42f;
    private boolean respawnFired = false;
    private Runnable onDeathRespawn;

    public VfxManager() {
        for (int i = 0; i < RING_POOL_CAPACITY; i++) {
            ringPool[i] = new ExpandingRing();
        }
    }

    private ShapeRenderer ensureShapeRenderer() {
        if (Gdx.graphics == null) {
            return null;
        }
        if (shapeRenderer == null) {
            shapeRenderer = new ShapeRenderer();
        }
        return shapeRenderer;
    }

    private void spawnPooledRing(float x, float y, Color startColor, Color endColor, float maxRadius, float duration, boolean starburst) {
        for (int i = 0; i < RING_POOL_CAPACITY; i++) {
            if (!ringPool[i].inUse) {
                ringPool[i].init(x, y, startColor, endColor, maxRadius, duration, starburst);
                activeRingCount++;
                return;
            }
        }
        // Pool saturated: recycle lowest remaining timer slot without allocation
        int oldestIdx = 0;
        float minTimer = ringPool[0].timer;
        for (int i = 1; i < RING_POOL_CAPACITY; i++) {
            if (ringPool[i].timer < minTimer) {
                minTimer = ringPool[i].timer;
                oldestIdx = i;
            }
        }
        ringPool[oldestIdx].init(x, y, startColor, endColor, maxRadius, duration, starburst);
    }

    public int getActiveRingCount() {
        return activeRingCount;
    }

    public int getPooledRingCount() {
        return RING_POOL_CAPACITY - activeRingCount;
    }

    public void triggerHitStop(float seconds) {
        GameSettings.VfxIntensity intensity = GameSettings.getInstance().getVfxIntensity();
        if (!intensity.isHitstopEnabled()) return;
        float scaled = seconds * intensity.getHitstopScale();
        if (scaled > 0f) {
            hitStopTimer = Math.max(hitStopTimer, scaled);
        }
    }

    /**
     * @return true if the simulation should remain frozen this frame.
     */
    public boolean updateHitStop(float dt) {
        if (hitStopTimer > 0f) {
            hitStopTimer -= dt;
            return true;
        }
        return false;
    }

    public boolean isDeathActive() {
        return deathActive;
    }

    public void triggerDeathBurst(float worldX, float worldY, Runnable onRespawn) {
        triggerDeathBurst(worldX, worldY, 0.42f, onRespawn);
    }

    public void triggerDeathBurst(float worldX, float worldY, float duration, Runnable onRespawn) {
        if (deathActive) return;
        this.deathActive = true;
        this.deathX = worldX;
        this.deathY = worldY;
        this.deathDuration = Math.max(0.25f, duration);
        this.deathTimer = 0f;
        this.respawnFired = false;
        this.onDeathRespawn = onRespawn;
        triggerScreenFlash(DEATH_FLASH_COLOR, 0.35f, 0.14f);
    }

    public void triggerDashRipple(float worldX, float worldY) {
        triggerHitStop(0.042f);
        spawnPooledRing(worldX, worldY, DASH_RIPPLE_START, Color.WHITE, 2.1f, 0.22f, false);
    }

    public void triggerParryFlash(float worldX, float worldY) {
        triggerHitStop(0.11f);
        triggerScreenFlash(PARRY_FLASH_COLOR, 0.48f, 0.18f);
        spawnPooledRing(worldX, worldY, PARRY_RING_START, Color.WHITE, 3.8f, 0.28f, true);
        spawnPooledRing(worldX, worldY, Color.WHITE, Color.WHITE, 2.2f, 0.18f, false);
    }

    public void triggerImpactRing(float worldX, float worldY, Color color, float maxRadius, float duration) {
        spawnPooledRing(worldX, worldY, color, color, maxRadius, duration, false);
    }

    public void triggerScreenFlash(Color color, float alpha, float duration) {
        if (color != null) {
            flashColor.set(color);
        } else {
            flashColor.set(Color.WHITE);
        }
        flashStartAlpha = alpha;
        flashDuration = Math.max(0.01f, duration);
        flashTimer = flashDuration;
    }

    public void clearRings() {
        for (int i = 0; i < RING_POOL_CAPACITY; i++) {
            ringPool[i].reset();
        }
        activeRingCount = 0;
    }

    public void update(float dt) {
        if (flashTimer > 0f) {
            flashTimer = Math.max(0f, flashTimer - dt);
        }

        if (deathActive) {
            deathTimer += dt;
            if (!respawnFired && deathTimer >= deathDuration * 0.58f) {
                respawnFired = true;
                if (onDeathRespawn != null) {
                    onDeathRespawn.run();
                }
            }
            if (deathTimer >= deathDuration) {
                deathActive = false;
                onDeathRespawn = null;
            }
        }

        int alive = 0;
        for (int i = 0; i < RING_POOL_CAPACITY; i++) {
            ExpandingRing ring = ringPool[i];
            if (!ring.inUse) continue;
            ring.timer -= dt;
            if (ring.timer <= 0f) {
                ring.reset();
            } else {
                float progress = 1.0f - (ring.timer / ring.duration);
                float eased = 1.0f - (1.0f - progress) * (1.0f - progress);
                ring.radius = MathUtils.lerp(0.25f, ring.maxRadius, eased);
                alive++;
            }
        }
        activeRingCount = alive;
    }

    public void renderWorld(OrthographicCamera worldCamera) {
        if ((activeRingCount == 0 && !deathActive) || worldCamera == null) return;
        ShapeRenderer sr = ensureShapeRenderer();
        if (sr == null) return;

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        sr.setProjectionMatrix(worldCamera.combined);

        if (activeRingCount > 0) {
            sr.begin(ShapeRenderer.ShapeType.Line);
            for (int i = 0; i < RING_POOL_CAPACITY; i++) {
                ExpandingRing ring = ringPool[i];
                if (!ring.inUse) continue;
                float progress = 1.0f - MathUtils.clamp(ring.timer / ring.duration, 0f, 1f);
                float alpha = MathUtils.clamp(ring.timer / ring.duration, 0f, 1f);
                float r = MathUtils.lerp(ring.startColor.r, ring.endColor.r, progress);
                float g = MathUtils.lerp(ring.startColor.g, ring.endColor.g, progress);
                float b = MathUtils.lerp(ring.startColor.b, ring.endColor.b, progress);

                sr.setColor(r, g, b, alpha);
                sr.circle(ring.x, ring.y, ring.radius, 32);

                if (ring.starburst) {
                    float ray = ring.radius * 1.15f;
                    sr.line(ring.x - ray, ring.y, ring.x + ray, ring.y);
                    sr.line(ring.x, ring.y - ray, ring.x, ring.y + ray);
                    float diag = ray * 0.65f;
                    sr.line(ring.x - diag, ring.y - diag, ring.x + diag, ring.y + diag);
                    sr.line(ring.x - diag, ring.y + diag, ring.x + diag, ring.y - diag);
                }
            }
            sr.end();
        }

        if (deathActive && !respawnFired) {
            float t = MathUtils.clamp(deathTimer / (deathDuration * 0.58f), 0f, 1f);
            float dist = MathUtils.lerp(0.15f, 2.4f, 1f - (1f - t) * (1f - t));
            float orbRadius = MathUtils.lerp(0.32f, 0.04f, t);

            sr.begin(ShapeRenderer.ShapeType.Filled);
            for (int i = 0; i < 8; i++) {
                float angle = i * (MathUtils.PI2 / 8f) + t * 0.4f;
                float ox = deathX + MathUtils.cos(angle) * dist;
                float oy = deathY + MathUtils.sin(angle) * dist;
                sr.setColor(0.35f, 0.95f, 0.90f, 1.0f - t * 0.4f);
                sr.circle(ox, oy, orbRadius, 16);
                sr.setColor(1.0f, 1.0f, 1.0f, 1.0f - t * 0.5f);
                sr.circle(ox, oy, orbRadius * 0.55f, 12);
            }
            sr.end();
        }

        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    public void renderScreenOverlay() {
        boolean hasFlash = flashTimer > 0f;
        boolean hasWipe = deathActive;
        if (!hasFlash && !hasWipe) return;

        ShapeRenderer sr = ensureShapeRenderer();
        if (sr == null) return;

        int w = Gdx.graphics.getWidth();
        int h = Gdx.graphics.getHeight();
        screenProjection.setToOrtho2D(0, 0, w, h);

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        sr.setProjectionMatrix(screenProjection);
        sr.begin(ShapeRenderer.ShapeType.Filled);

        if (hasFlash) {
            float alpha = flashStartAlpha * MathUtils.clamp(flashTimer / flashDuration, 0f, 1f);
            sr.setColor(flashColor.r, flashColor.g, flashColor.b, alpha);
            sr.rect(0, 0, w, h);
        }

        if (hasWipe) {
            float half = deathDuration * 0.5f;
            float wipeAlpha = (deathTimer < half)
                ? MathUtils.clamp(deathTimer / half, 0f, 1f)
                : MathUtils.clamp(1f - (deathTimer - half) / half, 0f, 1f);
            sr.setColor(0.03f, 0.05f, 0.07f, wipeAlpha * 0.92f);
            sr.rect(0, 0, w, h);
        }

        sr.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    public void dispose() {
        if (shapeRenderer != null) {
            shapeRenderer.dispose();
            shapeRenderer = null;
        }
    }
}
