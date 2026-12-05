package com.Ruinfall.frontend.visuals;

import com.Ruinfall.frontend.systems.AssetManager;
import com.Ruinfall.frontend.world.BoxRoom;
import com.Ruinfall.frontend.world.LushCaveStage;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Procedural Lush Mossy Caverns / Reflection-inspired background renderer (zero external assets):
 * - Deep forest-teal parallax cavern rock silhouettes & pillars
 * - Warm golden-amber diagonal light shafts filtering through ceiling cracks
 * - Glowing jade-amber cave crystals with soft pulsing halos
 * - Gently swaying mossy hanging vines from the cavern ceiling
 * - Camera-culled Celeste-style ambient moss spores, light-shaft motes, water drips/splashes & lava embers
 * - Shared environmental emitters layered across both Stage 1 and the Stage 2 FakeDragon crystal cavern
 */
public class CaveAtmosphereRenderer {

    private static final class CeilingDroplet {
        boolean inUse;
        float x, y, vy, targetY;
        boolean foreground;
    }

    private static final int DROPLET_POOL_CAPACITY = 32;

    private static final Color MIST_START = new Color(0.42f, 0.94f, 0.82f, 0.42f);
    private static final Color MIST_END = new Color(0.65f, 1.0f, 0.92f, 0.0f);
    private static final Color DRIP_START = new Color(0.58f, 0.95f, 0.92f, 0.72f);
    private static final Color DRIP_END = new Color(0.58f, 0.95f, 0.92f, 0.0f);
    private static final Color SPLASH_START = new Color(0.65f, 0.98f, 0.92f, 0.85f);
    private static final Color SPLASH_END = new Color(0.32f, 0.85f, 0.78f, 0.0f);
    private static final Color CRYS_SPARK_S = new Color(0.55f, 1.0f, 0.82f, 0.85f);
    private static final Color CRYS_SPARK_E = new Color(1.0f, 0.86f, 0.38f, 0.0f);
    private static final Color EMBER_END = new Color(1.0f, 0.25f, 0.05f, 0.0f);
    private static final Color BOSS_MIST_S = new Color(0.42f, 0.94f, 0.84f, 0.32f);
    private static final Color BOSS_ROCK_MOTE = new Color(0.54f, 0.64f, 0.74f, 0.58f);
    private static final Color BOSS_ROCK_END = new Color(0.54f, 0.64f, 0.74f, 0.0f);
    private static final Color VOLC_EMBER_END = new Color(0.85f, 0.10f, 0.04f, 0.0f);
    private static final Color VOLC_CINDER_S = new Color(1.0f, 0.42f, 0.12f, 0.72f);
    private static final Color VOLC_CINDER_E = new Color(0.65f, 0.12f, 0.04f, 0.0f);
    private static final Color SHAFT_BOT_COL = new Color(0.95f, 0.78f, 0.35f, 0.0f);
    private static final Color BG_TINT_STAGE1 = new Color(0.76f, 0.84f, 0.90f, 1.0f);
    private static final Color BG_TINT_STAGE2 = new Color(0.74f, 0.82f, 0.92f, 1.0f);
    private static final Color BG_TINT_STAGE3_VOLCANIC = new Color(1.0f, 0.42f, 0.32f, 1.0f);

    private float time = 0f;
    private float sporeAccum = 0f;
    private float shaftMoteAccum = 0f;
    private float mistAccum = 0f;
    private float dripAccum = 0f;
    private float crystalAccum = 0f;
    private float emberAccum = 0f;

    // Stage 2 FakeDragon crystal cavern accumulators (reusing Stage 1 particle shapes/emitters)
    private float bossBgSporeAccum = 0f;
    private float bossFgSporeAccum = 0f;
    private float bossShaftMoteAccum = 0f;
    private float bossCrystalAccum = 0f;
    private float bossEmberAccum = 0f;
    private float bossRockMoteAccum = 0f;
    private float bossDripAccum = 0f;
    private float bossMistAccum = 0f;

    private final CeilingDroplet[] droplets = new CeilingDroplet[DROPLET_POOL_CAPACITY];
    private final CeilingDroplet[] bossDroplets = new CeilingDroplet[DROPLET_POOL_CAPACITY];
    private final List<LushCaveStage.WaterPool> visiblePools = new ArrayList<>();
    private final Color scratchStartCol = new Color();
    private final Color scratchShaftTopCol = new Color();
    private final Color prevBatchColor = new Color();
    private ShapeRenderer shapeRenderer;

    public CaveAtmosphereRenderer() {
        for (int i = 0; i < DROPLET_POOL_CAPACITY; i++) {
            droplets[i] = new CeilingDroplet();
            bossDroplets[i] = new CeilingDroplet();
        }
    }

    // Lush Mossy Caverns palette (deep forest teal stone + bright jade moss + warm golden-amber rays)
    private final Color farRockColor = new Color(0.04f, 0.10f, 0.12f, 1.0f);
    private final Color midRockColor = new Color(0.07f, 0.15f, 0.17f, 1.0f);
    private final Color vineColor = new Color(0.18f, 0.48f, 0.30f, 0.88f);
    private final Color vineTipColor = new Color(0.36f, 0.78f, 0.48f, 0.90f);
    private final Color crystalCore = new Color(0.42f, 0.94f, 0.72f, 0.92f);
    private final Color crystalGlow = new Color(0.88f, 0.72f, 0.28f, 0.14f);

    // Stage 2 Crystal Cavern backdrop palette (deep slate-indigo pillars + luminous cyan-jade crystals)
    private final Color bossFarRockColor = new Color(0.05f, 0.08f, 0.13f, 1.0f);
    private final Color bossMidRockColor = new Color(0.07f, 0.11f, 0.18f, 1.0f);
    private final Color bossCrystalCore = new Color(0.38f, 0.90f, 0.96f, 0.75f);
    private final Color bossCrystalGlow = new Color(0.32f, 0.78f, 0.95f, 0.11f);
    private boolean volcanicTheme = false;

    public void setVolcanicTheme(boolean volcanicTheme) {
        this.volcanicTheme = volcanicTheme;
    }

    public boolean isVolcanicTheme() {
        return volcanicTheme;
    }

    public void reset() {
        volcanicTheme = false;
        sporeAccum = 0f;
        shaftMoteAccum = 0f;
        mistAccum = 0f;
        dripAccum = 0f;
        crystalAccum = 0f;
        emberAccum = 0f;
        bossBgSporeAccum = 0f;
        bossFgSporeAccum = 0f;
        bossShaftMoteAccum = 0f;
        bossCrystalAccum = 0f;
        bossEmberAccum = 0f;
        bossRockMoteAccum = 0f;
        bossDripAccum = 0f;
        bossMistAccum = 0f;
        for (int i = 0; i < DROPLET_POOL_CAPACITY; i++) {
            droplets[i].inUse = false;
            bossDroplets[i].inUse = false;
        }
    }

    private static CeilingDroplet obtainDroplet(CeilingDroplet[] arr) {
        for (int i = 0; i < arr.length; i++) {
            if (!arr[i].inUse) {
                return arr[i];
            }
        }
        return null;
    }

    public void update(float dt) {
        time += dt;
    }

    public void updateParticles(float dt, OrthographicCamera camera, LushCaveStage stage, ParticleSystem particles) {
        if (dt <= 0f || camera == null || stage == null || particles == null) return;

        float camX = camera.position.x;
        float camY = camera.position.y;
        float halfW = camera.viewportWidth * 0.5f;
        float halfH = camera.viewportHeight * 0.5f;
        float left = camX - halfW - 1.5f;
        float right = camX + halfW + 1.5f;
        float bottom = camY - halfH - 1.5f;
        float top = camY + halfH + 1.5f;

        // 1. Bioluminescent moss spores (Rooms 1-4 and cool cavern edges)
        if (left < 96.0f) {
            sporeAccum += dt * 14.0f;
            while (sporeAccum >= 1.0f) {
                sporeAccum -= 1.0f;
                float sx = MathUtils.random(left, Math.min(right, 96.0f));
                float sy = MathUtils.random(Math.max(-2.0f, bottom), Math.min(12.8f, top));
                boolean teal = MathUtils.randomBoolean(0.68f);
                if (teal) {
                    scratchStartCol.set(0.28f, 0.92f, 0.68f, MathUtils.random(0.38f, 0.68f));
                } else {
                    scratchStartCol.set(0.55f, 0.96f, 0.52f, MathUtils.random(0.32f, 0.58f));
                }
                particles.emitSpore(
                        sx, sy,
                        MathUtils.random(-0.35f, 0.35f),
                        MathUtils.random(0.25f, 0.75f),
                        MathUtils.random(0.07f, 0.14f),
                        MathUtils.random(2.2f, 3.8f),
                        scratchStartCol
                );
            }
        }

        // 2. Warm golden dust motes drifting through visible light shafts
        shaftMoteAccum += dt * 9.0f;
        while (shaftMoteAccum >= 1.0f) {
            shaftMoteAccum -= 1.0f;
            int startRay = (int) Math.floor(left / 14.0f) - 1;
            int endRay = (int) Math.ceil(right / 14.0f) + 1;
            if (endRay >= startRay) {
                int rayIdx = MathUtils.random(startRay, endRay);
                float topX = rayIdx * 14.0f + MathUtils.sin(rayIdx * 2.9f) * 3.0f;
                float tY = MathUtils.random(0.05f, 0.92f);
                float mx = topX + tY * 4.5f + MathUtils.random(-0.2f, 2.2f);
                if (mx >= left && mx <= right) {
                    float my = MathUtils.lerp(13.2f, -1.5f, tY);
                    scratchStartCol.set(1.0f, 0.88f, 0.48f, MathUtils.random(0.30f, 0.56f));
                    particles.emitSpore(
                            mx, my,
                            MathUtils.random(-0.2f, 0.3f),
                            MathUtils.random(-0.18f, 0.25f),
                            MathUtils.random(0.06f, 0.12f),
                            MathUtils.random(2.0f, 3.4f),
                            scratchStartCol
                    );
                }
            }
        }

        // 3. WaterPool surface shimmer mist + ceiling droplet spawns
        visiblePools.clear();
        for (LushCaveStage.WaterPool pool : stage.getWaterPools()) {
            if (pool.x + pool.width >= left && pool.x <= right) {
                visiblePools.add(pool);
            }
        }

        if (!visiblePools.isEmpty()) {
            mistAccum += dt * 8.0f;
            while (mistAccum >= 1.0f) {
                mistAccum -= 1.0f;
                LushCaveStage.WaterPool pool = visiblePools.get(MathUtils.random(visiblePools.size() - 1));
                float mx = MathUtils.random(Math.max(pool.x + 0.2f, left), Math.min(pool.x + pool.width - 0.2f, right));
                float surfaceY = pool.y + pool.height;
                particles.spawnFull(
                        mx, surfaceY + 0.04f,
                        MathUtils.random(-0.25f, 0.25f), MathUtils.random(0.35f, 0.80f),
                        0f, 0.1f, 0.8f,
                        MathUtils.random(1.0f, 1.8f),
                        MathUtils.random(0.10f, 0.18f), 0.03f,
                        1.0f, 45f, 0f,
                        MIST_START,
                        MIST_END,
                        0.28f, 2.5f, true, ParticleSystem.Shape.DIAMOND
                );
            }

            dripAccum += dt * 2.2f;
            while (dripAccum >= 1.0f) {
                dripAccum -= 1.0f;
                LushCaveStage.WaterPool pool = visiblePools.get(MathUtils.random(visiblePools.size() - 1));
                float dx = MathUtils.random(Math.max(pool.x + 0.4f, left), Math.min(pool.x + pool.width - 0.4f, right));
                float startY = Math.min(top, 11.4f);
                float targetY = pool.y + pool.height;
                if (startY > targetY + 1.5f) {
                    CeilingDroplet d = obtainDroplet(droplets);
                    if (d != null) {
                        d.inUse = true;
                        d.x = dx;
                        d.y = startY;
                        d.vy = -1.2f;
                        d.targetY = targetY;
                    }
                }
            }
        }

        // Update falling ceiling water droplets & emit splash on pool impact
        for (int i = 0; i < DROPLET_POOL_CAPACITY; i++) {
            CeilingDroplet d = droplets[i];
            if (!d.inUse) continue;
            d.vy -= 18.0f * dt;
            d.y += d.vy * dt;
            particles.spawn(
                    d.x, d.y,
                    0f, d.vy * 0.15f,
                    0f, 0f, 0f,
                    0.06f, 0.07f, 0.03f,
                    DRIP_START,
                    DRIP_END,
                    false, ParticleSystem.Shape.STREAK
            );
            if (d.y <= d.targetY) {
                for (int s = 0; s < 5; s++) {
                    float svx = MathUtils.random(-2.2f, 2.2f);
                    float svy = MathUtils.random(1.4f, 3.2f);
                    particles.spawn(
                            d.x, d.targetY + 0.03f,
                            svx, svy,
                            0f, -18.0f, 1.0f,
                            MathUtils.random(0.22f, 0.36f),
                            0.08f, 0.02f,
                            SPLASH_START,
                            SPLASH_END,
                            true, ParticleSystem.Shape.DIAMOND
                    );
                }
                d.inUse = false;
            }
        }

        // 4. Crystal cluster ambient sparkles
        crystalAccum += dt * 6.0f;
        while (crystalAccum >= 1.0f) {
            crystalAccum -= 1.0f;
            int startCrys = (int) Math.floor(left / 12.0f) - 1;
            int endCrys = (int) Math.ceil(right / 12.0f) + 1;
            if (endCrys >= startCrys) {
                int i = MathUtils.random(startCrys, endCrys);
                float cx = i * 12.0f + MathUtils.sin(i * 4.3f) * 2.2f + MathUtils.random(-0.4f, 0.5f);
                float cy = Math.abs(MathUtils.cos(i * 2.7f)) * 2.0f + MathUtils.random(0.2f, 1.4f);
                if (cx >= left && cx <= right) {
                    particles.emitSpark(
                            cx, cy,
                            MathUtils.random(-0.3f, 0.3f), MathUtils.random(0.4f, 1.1f),
                            MathUtils.random(0.07f, 0.13f),
                            MathUtils.random(0.45f, 0.85f),
                            CRYS_SPARK_S,
                            CRYS_SPARK_E,
                            false
                    );
                }
            }
        }

        // 5. Room 5 / Lava Shaft rising embers & tense boss-lair heat motes
        if (right >= 74.0f) {
            float emberRate = (right >= LushCaveStage.LAVA_SHAFT_X - 2.0f) ? 24.0f : 7.0f;
            emberAccum += dt * emberRate;
            while (emberAccum >= 1.0f) {
                emberAccum -= 1.0f;
                boolean inShaft = (right >= LushCaveStage.LAVA_SHAFT_X - 1.0f) && MathUtils.randomBoolean(0.75f);
                float ex = inShaft
                        ? MathUtils.random(LushCaveStage.LAVA_SHAFT_X - 0.5f, LushCaveStage.LAVA_SHAFT_X + LushCaveStage.LAVA_SHAFT_WIDTH)
                        : MathUtils.random(Math.max(74.0f, left), right);
                float ey = inShaft
                        ? (stage.isLavaShaftOpen() ? MathUtils.random(-8.5f, 0.5f) : MathUtils.random(-0.2f, 2.5f))
                        : MathUtils.random(Math.max(-1.0f, bottom), 5.0f);
                boolean crimson = MathUtils.randomBoolean(0.32f);
                if (crimson) {
                    scratchStartCol.set(1.0f, 0.32f, 0.14f, MathUtils.random(0.65f, 0.95f));
                } else {
                    scratchStartCol.set(1.0f, 0.72f, 0.22f, MathUtils.random(0.60f, 0.90f));
                }
                particles.emitEmber(
                        ex, ey,
                        MathUtils.random(-0.6f, 0.6f),
                        inShaft ? MathUtils.random(2.0f, 4.4f) : MathUtils.random(0.9f, 2.2f),
                        MathUtils.random(0.08f, 0.17f),
                        MathUtils.random(1.4f, 2.9f),
                        scratchStartCol, EMBER_END
                );
            }
        }
    }

    /**
     * Reuses Stage 1's exact environmental particle emitters across background and foreground
     * ParticleSystem layers in the Stage 2 FakeDragon crystal cavern (zero duplicated assets).
     */
    public void updateBossCavernParticles(
        float dt,
        OrthographicCamera camera,
        Rectangle arenaBounds,
        ParticleSystem bgParticles,
        ParticleSystem fgParticles
    ) {
        if (dt <= 0f || camera == null || arenaBounds == null) return;
        float halfW = camera.viewportWidth * 0.5f;
        float halfH = camera.viewportHeight * 0.5f;
        updateBossCavernParticles(
            dt,
            camera.position.x - halfW - 2.0f,
            camera.position.x + halfW + 2.0f,
            camera.position.y - halfH - 2.0f,
            camera.position.y + halfH + 2.0f,
            arenaBounds,
            bgParticles,
            fgParticles
        );
    }

    /**
     * Camera-bounds overload (headless-testable) emitting Stage 1 cave spores, glowing crystal dust,
     * light-shaft motes, rising embers, and falling ceiling water/rock motes into background and
     * foreground ParticleSystem layers.
     */
    public void updateBossCavernParticles(
        float dt,
        float viewLeft,
        float viewRight,
        float viewBottom,
        float viewTop,
        Rectangle arenaBounds,
        ParticleSystem bgParticles,
        ParticleSystem fgParticles
    ) {
        if (dt <= 0f || arenaBounds == null || (bgParticles == null && fgParticles == null)) return;

        ParticleSystem bg = bgParticles != null ? bgParticles : fgParticles;
        ParticleSystem fg = fgParticles != null ? fgParticles : bgParticles;

        float left = Math.max(arenaBounds.x, viewLeft);
        float right = Math.min(arenaBounds.x + arenaBounds.width, viewRight);
        float bottom = Math.max(arenaBounds.y, viewBottom);
        float top = Math.min(arenaBounds.y + arenaBounds.height, viewTop);
        if (right <= left || top <= bottom) {
            return;
        }

        if (volcanicTheme) {
            updateVolcanicBossParticles(dt, left, right, bottom, top, arenaBounds, bg, fg);
            return;
        }

        // 1a. Background bioluminescent cave spores
        bossBgSporeAccum += dt * 11.0f;
        while (bossBgSporeAccum >= 1.0f) {
            bossBgSporeAccum -= 1.0f;
            float sx = MathUtils.random(left, right);
            float sy = MathUtils.random(bottom, top);
            boolean teal = MathUtils.randomBoolean(0.70f);
            if (teal) {
                scratchStartCol.set(0.28f, 0.90f, 0.72f, MathUtils.random(0.26f, 0.48f));
            } else {
                scratchStartCol.set(0.45f, 0.86f, 1.0f, MathUtils.random(0.24f, 0.44f));
            }
            bg.emitSpore(
                sx, sy,
                MathUtils.random(-0.28f, 0.28f),
                MathUtils.random(0.20f, 0.58f),
                MathUtils.random(0.06f, 0.12f),
                MathUtils.random(2.4f, 4.0f),
                scratchStartCol
            );
        }

        // 1b. Foreground bioluminescent cave spores
        bossFgSporeAccum += dt * 7.5f;
        while (bossFgSporeAccum >= 1.0f) {
            bossFgSporeAccum -= 1.0f;
            float sx = MathUtils.random(left, right);
            float sy = MathUtils.random(bottom, top);
            boolean jade = MathUtils.randomBoolean(0.62f);
            if (jade) {
                scratchStartCol.set(0.32f, 0.94f, 0.68f, MathUtils.random(0.30f, 0.54f));
            } else {
                scratchStartCol.set(0.55f, 0.96f, 0.52f, MathUtils.random(0.26f, 0.48f));
            }
            fg.emitSpore(
                sx, sy,
                MathUtils.random(-0.35f, 0.35f),
                MathUtils.random(0.25f, 0.72f),
                MathUtils.random(0.08f, 0.15f),
                MathUtils.random(2.2f, 3.6f),
                scratchStartCol
            );
        }

        // 2. Drifting golden-crystal light-shaft dust motes
        bossShaftMoteAccum += dt * 8.0f;
        while (bossShaftMoteAccum >= 1.0f) {
            bossShaftMoteAccum -= 1.0f;
            int startRay = (int) Math.floor(left / 14.0f) - 1;
            int endRay = (int) Math.ceil(right / 14.0f) + 1;
            if (endRay >= startRay) {
                int rayIdx = MathUtils.random(startRay, endRay);
                float topX = rayIdx * 14.0f + MathUtils.sin(rayIdx * 2.9f) * 3.0f;
                float tY = MathUtils.random(0.05f, 0.95f);
                float mx = topX + tY * 4.5f + MathUtils.random(-0.4f, 2.4f);
                if (mx >= left && mx <= right) {
                    float my = MathUtils.lerp(Math.min(arenaBounds.y + arenaBounds.height - 0.5f, top), bottom, tY);
                    ParticleSystem targetLayer = MathUtils.randomBoolean(0.65f) ? bg : fg;
                    scratchStartCol.set(1.0f, 0.88f, 0.48f, MathUtils.random(0.26f, 0.48f));
                    targetLayer.emitSpore(
                        mx, my,
                        MathUtils.random(-0.22f, 0.30f),
                        MathUtils.random(-0.18f, 0.25f),
                        MathUtils.random(0.06f, 0.12f),
                        MathUtils.random(2.0f, 3.4f),
                        scratchStartCol
                    );
                }
            }
        }

        // 3. Glowing crystal cluster sparkles & floor shimmer mist
        bossCrystalAccum += dt * 7.5f;
        while (bossCrystalAccum >= 1.0f) {
            bossCrystalAccum -= 1.0f;
            float cx = MathUtils.random(left, right);
            float cy = MathUtils.randomBoolean(0.55f)
                ? MathUtils.random(bottom, Math.min(top, arenaBounds.y + 7.5f))
                : MathUtils.random(bottom, top);
            ParticleSystem targetLayer = MathUtils.randomBoolean(0.5f) ? bg : fg;
            targetLayer.emitSpark(
                cx, cy,
                MathUtils.random(-0.32f, 0.32f),
                MathUtils.random(0.40f, 1.15f),
                MathUtils.random(0.07f, 0.13f),
                MathUtils.random(0.45f, 0.88f),
                CRYS_SPARK_S,
                CRYS_SPARK_E,
                false
            );
        }

        bossMistAccum += dt * 4.5f;
        while (bossMistAccum >= 1.0f) {
            bossMistAccum -= 1.0f;
            float mx = MathUtils.random(left, right);
            float floorY = arenaBounds.y + 1.55f;
            if (floorY >= bottom - 1.0f && floorY <= top) {
                fg.spawnFull(
                    mx, floorY + 0.05f,
                    MathUtils.random(-0.25f, 0.25f), MathUtils.random(0.32f, 0.75f),
                    0f, 0.08f, 0.8f,
                    MathUtils.random(1.0f, 1.8f),
                    MathUtils.random(0.09f, 0.16f), 0.03f,
                    1.0f, 45f, 0f,
                    BOSS_MIST_S,
                    MIST_END,
                    0.28f, 2.5f, true, ParticleSystem.Shape.DIAMOND
                );
            }
        }

        // 4. Falling ceiling water droplets & ceiling rock/dust motes
        bossRockMoteAccum += dt * 5.0f;
        while (bossRockMoteAccum >= 1.0f) {
            bossRockMoteAccum -= 1.0f;
            float rx = MathUtils.random(left, right);
            float ry = MathUtils.random(Math.max(bottom, top - 3.5f), top);
            ParticleSystem targetLayer = MathUtils.randomBoolean(0.55f) ? bg : fg;
            targetLayer.spawnFull(
                rx, ry,
                MathUtils.random(-0.35f, 0.35f), MathUtils.random(-1.8f, -0.7f),
                0f, -2.6f, 1.1f,
                MathUtils.random(1.1f, 2.1f),
                MathUtils.random(0.08f, 0.14f), 0.03f,
                1.0f, MathUtils.random(0f, 360f), MathUtils.random(-110f, 110f),
                BOSS_ROCK_MOTE,
                BOSS_ROCK_END,
                0f, 0f, false, ParticleSystem.Shape.SQUARE
            );
        }

        bossDripAccum += dt * 2.0f;
        while (bossDripAccum >= 1.0f) {
            bossDripAccum -= 1.0f;
            float dy = Math.min(top, arenaBounds.y + arenaBounds.height - 0.5f);
            float targetY = arenaBounds.y + 1.55f;
            if (dy > targetY + 2.0f) {
                CeilingDroplet d = obtainDroplet(bossDroplets);
                if (d != null) {
                    d.inUse = true;
                    d.x = MathUtils.random(left, right);
                    d.y = dy;
                    d.vy = -1.4f;
                    d.targetY = targetY;
                    d.foreground = MathUtils.randomBoolean(0.45f);
                }
            }
        }

        for (int i = 0; i < DROPLET_POOL_CAPACITY; i++) {
            CeilingDroplet d = bossDroplets[i];
            if (!d.inUse) continue;
            d.vy -= 18.0f * dt;
            d.y += d.vy * dt;
            ParticleSystem layer = d.foreground ? fg : bg;
            layer.spawn(
                d.x, d.y,
                0f, d.vy * 0.15f,
                0f, 0f, 0f,
                0.06f, 0.07f, 0.03f,
                DRIP_START,
                DRIP_END,
                false, ParticleSystem.Shape.STREAK
            );
            if (d.y <= d.targetY) {
                for (int s = 0; s < 5; s++) {
                    float svx = MathUtils.random(-2.0f, 2.0f);
                    float svy = MathUtils.random(1.3f, 2.9f);
                    layer.spawn(
                        d.x, d.targetY + 0.03f,
                        svx, svy,
                        0f, -18.0f, 1.0f,
                        MathUtils.random(0.20f, 0.34f),
                        0.08f, 0.02f,
                        SPLASH_START,
                        SPLASH_END,
                        true, ParticleSystem.Shape.DIAMOND
                    );
                }
                d.inUse = false;
            }
        }

        // 5. Rising deep-cavern boss-lair embers
        bossEmberAccum += dt * 5.5f;
        while (bossEmberAccum >= 1.0f) {
            bossEmberAccum -= 1.0f;
            float ex = MathUtils.random(left, right);
            float ey = MathUtils.random(bottom, Math.min(top, bottom + 6.5f));
            boolean crimson = MathUtils.randomBoolean(0.32f);
            if (crimson) {
                scratchStartCol.set(1.0f, 0.32f, 0.14f, MathUtils.random(0.52f, 0.78f));
            } else {
                scratchStartCol.set(1.0f, 0.72f, 0.22f, MathUtils.random(0.50f, 0.76f));
            }
            ParticleSystem targetLayer = MathUtils.randomBoolean(0.6f) ? bg : fg;
            targetLayer.emitEmber(
                ex, ey,
                MathUtils.random(-0.55f, 0.55f),
                MathUtils.random(0.95f, 2.3f),
                MathUtils.random(0.08f, 0.15f),
                MathUtils.random(1.4f, 2.8f),
                scratchStartCol, EMBER_END
            );
        }
    }

    private void updateVolcanicBossParticles(
        float dt,
        float left,
        float right,
        float bottom,
        float top,
        Rectangle arenaBounds,
        ParticleSystem bg,
        ParticleSystem fg
    ) {
        bossEmberAccum += dt * 22.0f;
        while (bossEmberAccum >= 1.0f) {
            bossEmberAccum -= 1.0f;
            float ex = MathUtils.random(left, right);
            float ey = MathUtils.random(bottom, Math.min(top, arenaBounds.y + 8.5f));
            boolean whiteHot = MathUtils.randomBoolean(0.24f);
            if (whiteHot) {
                scratchStartCol.set(1.0f, 0.88f, 0.35f, MathUtils.random(0.65f, 0.92f));
            } else {
                scratchStartCol.set(1.0f, MathUtils.random(0.22f, 0.48f), 0.08f, MathUtils.random(0.60f, 0.92f));
            }
            ParticleSystem layer = MathUtils.randomBoolean(0.55f) ? bg : fg;
            layer.emitEmber(
                ex, ey,
                MathUtils.random(-0.9f, 0.9f),
                MathUtils.random(1.8f, 4.8f),
                MathUtils.random(0.09f, 0.18f),
                MathUtils.random(1.4f, 3.0f),
                scratchStartCol, VOLC_EMBER_END
            );
        }

        bossBgSporeAccum += dt * 12.0f;
        while (bossBgSporeAccum >= 1.0f) {
            bossBgSporeAccum -= 1.0f;
            float ax = MathUtils.random(left, right);
            float ay = MathUtils.random(bottom, top);
            ParticleSystem layer = MathUtils.randomBoolean(0.6f) ? bg : fg;
            scratchStartCol.set(0.55f, 0.24f, 0.16f, MathUtils.random(0.32f, 0.55f));
            layer.emitSpore(
                ax, ay,
                MathUtils.random(-0.65f, 0.45f),
                MathUtils.random(-0.35f, 0.55f),
                MathUtils.random(0.06f, 0.13f),
                MathUtils.random(1.8f, 3.2f),
                scratchStartCol
            );
        }

        bossRockMoteAccum += dt * 4.5f;
        while (bossRockMoteAccum >= 1.0f) {
            bossRockMoteAccum -= 1.0f;
            float cx = MathUtils.random(left, right);
            float cy = MathUtils.random(Math.max(bottom, top - 3.0f), top);
            bg.spawnFull(
                cx, cy,
                MathUtils.random(-0.4f, 0.4f), MathUtils.random(-2.2f, -0.8f),
                0f, -3.0f, 0.8f,
                MathUtils.random(0.9f, 1.8f),
                MathUtils.random(0.08f, 0.15f), 0.03f,
                1.0f, 45f, MathUtils.random(-90f, 90f),
                VOLC_CINDER_S,
                VOLC_CINDER_E,
                0f, 0f, true, ParticleSystem.Shape.DIAMOND
            );
        }
    }

    /**
     * Draws a cropped stage background texture with aspect-preserving cover scaling and subtle
     * bounded camera parallax strictly covering the active camera viewport with zero exposed edges.
     */
    public void renderStageBackground(
        SpriteBatch batch,
        TextureRegion bgRegion,
        OrthographicCamera camera,
        Rectangle parallaxBounds,
        Color tint,
        float alpha
    ) {
        if (batch == null || bgRegion == null || camera == null || alpha <= 0.001f) {
            return;
        }
        float viewW = camera.viewportWidth * camera.zoom;
        float viewH = camera.viewportHeight * camera.zoom;
        if (viewW <= 0f || viewH <= 0f) {
            return;
        }
        float regionAspect = bgRegion.getRegionWidth() / (float) Math.max(1, bgRegion.getRegionHeight());
        float overscan = 1.18f;
        float minW = viewW * overscan;
        float minH = viewH * overscan;
        float drawW = minW;
        float drawH = drawW / regionAspect;
        if (drawH < minH) {
            drawH = minH;
            drawW = drawH * regionAspect;
        }

        float slackX = (drawW - viewW) * 0.45f;
        float slackY = (drawH - viewH) * 0.45f;
        float normX = 0f;
        float normY = 0f;
        if (parallaxBounds != null && parallaxBounds.width > 1f && parallaxBounds.height > 1f) {
            float cx = parallaxBounds.x + parallaxBounds.width * 0.5f;
            float cy = parallaxBounds.y + parallaxBounds.height * 0.5f;
            normX = MathUtils.clamp((camera.position.x - cx) / (parallaxBounds.width * 0.5f), -1f, 1f);
            normY = MathUtils.clamp((camera.position.y - cy) / (parallaxBounds.height * 0.5f), -1f, 1f);
        } else {
            normX = MathUtils.clamp((camera.position.x - 45f) / 60f, -1f, 1f);
            normY = MathUtils.clamp((camera.position.y - 5f) / 14f, -1f, 1f);
        }

        float drawX = camera.position.x - drawW * 0.5f - normX * slackX;
        float drawY = camera.position.y - drawH * 0.5f - normY * slackY;

        prevBatchColor.set(batch.getColor());
        Color effTint = tint != null ? tint : Color.WHITE;
        batch.setColor(effTint.r, effTint.g, effTint.b, effTint.a * alpha);
        batch.draw(bgRegion, drawX, drawY, drawW, drawH);
        batch.setColor(prevBatchColor);
    }

    /**
     * Smoothly blends source and destination stage backgrounds during physical Boss-Carry transitions.
     */
    public void renderBossTransitionBackdrop(
        SpriteBatch batch,
        Texture blockTexture,
        OrthographicCamera camera,
        BoxRoom boxRoom
    ) {
        if (batch == null || camera == null || boxRoom == null) {
            return;
        }
        BoxRoom.ArenaLayout toLayout = boxRoom.getTransitionToLayout();
        BoxRoom.ArenaLayout fromLayout = (toLayout == BoxRoom.ArenaLayout.STAGE_3_VOLCANIC_SANCTUM)
            ? BoxRoom.ArenaLayout.STAGE_2_CRYSTAL_CHAMBER
            : BoxRoom.ArenaLayout.STAGE_1_CRYSTAL_CAVERN;

        AssetManager assets = AssetManager.getInstance();
        int fromIdx = (fromLayout == BoxRoom.ArenaLayout.STAGE_2_CRYSTAL_CHAMBER) ? 2 : 1;
        int toIdx = (toLayout == BoxRoom.ArenaLayout.STAGE_3_VOLCANIC_SANCTUM) ? 3 : 2;
        TextureRegion fromBg = assets.getStageBackground(fromIdx);
        TextureRegion toBg = assets.getStageBackground(toIdx);

        if (fromBg != null && toBg != null) {
            Rectangle srcBounds = boxRoom.getTransitionSourceArenaBounds();
            Rectangle dstBounds = boxRoom.getTransitionDestArenaBounds();
            float blend;
            if (toLayout == BoxRoom.ArenaLayout.STAGE_3_VOLCANIC_SANCTUM) {
                blend = MathUtils.clamp((srcBounds.y + 8.0f - camera.position.y) / 16.0f, 0f, 1f);
            } else {
                float seamX = srcBounds.x + srcBounds.width;
                blend = MathUtils.clamp((camera.position.x - (seamX - 12.0f)) / 24.0f, 0f, 1f);
            }
            Color fromTint = (fromIdx == 2) ? BG_TINT_STAGE2 : BG_TINT_STAGE1;
            Color toTint = (toIdx == 3) ? BG_TINT_STAGE3_VOLCANIC : BG_TINT_STAGE2;
            renderStageBackground(batch, fromBg, camera, srcBounds, fromTint, 1.0f);
            renderStageBackground(batch, toBg, camera, dstBounds, toTint, blend);
            if (toIdx == 3 && blend > 0.05f && blockTexture != null) {
                float heatPulse = 0.5f + 0.5f * MathUtils.sin(time * 3.2f);
                prevBatchColor.set(batch.getColor());
                batch.setColor(0.95f, 0.22f, 0.06f, (0.14f + 0.06f * heatPulse) * blend);
                batch.draw(blockTexture, dstBounds.x, dstBounds.y, dstBounds.width, 5.5f);
                batch.setColor(prevBatchColor);
            }
            return;
        }

        boolean savedVolc = volcanicTheme;
        volcanicTheme = false;
        renderBossCavernBackdrop(batch, blockTexture, camera, boxRoom.getTransitionSourceArenaBounds(), fromLayout);
        volcanicTheme = (toLayout == BoxRoom.ArenaLayout.STAGE_3_VOLCANIC_SANCTUM);
        renderBossCavernBackdrop(batch, blockTexture, camera, boxRoom.getTransitionDestArenaBounds(), toLayout);
        volcanicTheme = savedVolc;
    }

    public void renderBossCavernBackdrop(
        SpriteBatch batch,
        Texture blockTexture,
        OrthographicCamera camera,
        Rectangle arenaBounds
    ) {
        renderBossCavernBackdrop(
            batch,
            blockTexture,
            camera,
            arenaBounds,
            volcanicTheme ? BoxRoom.ArenaLayout.STAGE_3_VOLCANIC_SANCTUM : BoxRoom.ArenaLayout.STAGE_1_CRYSTAL_CAVERN
        );
    }

    /**
     * Renders the active boss stage's cropped crystal/volcanic cavern artwork behind BoxRoom terrain,
     * falling back cleanly to procedural parallax pillars in headless/unloaded test runs.
     */
    public void renderBossCavernBackdrop(
        SpriteBatch batch,
        Texture blockTexture,
        OrthographicCamera camera,
        Rectangle arenaBounds,
        BoxRoom.ArenaLayout layout
    ) {
        if (batch == null || blockTexture == null || camera == null || arenaBounds == null) return;

        int stageIdx = (layout == BoxRoom.ArenaLayout.STAGE_3_VOLCANIC_SANCTUM || volcanicTheme)
            ? 3
            : (layout == BoxRoom.ArenaLayout.STAGE_2_CRYSTAL_CHAMBER ? 2 : 1);
        TextureRegion bgRegion = AssetManager.getInstance().getStageBackground(stageIdx);
        if (bgRegion != null) {
            Color tint = (stageIdx >= 3)
                ? BG_TINT_STAGE3_VOLCANIC
                : (stageIdx == 2 ? BG_TINT_STAGE2 : BG_TINT_STAGE1);
            renderStageBackground(batch, bgRegion, camera, arenaBounds, tint, 1.0f);
            if (stageIdx >= 3) {
                float heatPulse = 0.5f + 0.5f * MathUtils.sin(time * 3.2f);
                prevBatchColor.set(batch.getColor());
                batch.setColor(0.95f, 0.22f, 0.06f, 0.16f + 0.06f * heatPulse);
                batch.draw(blockTexture, arenaBounds.x, arenaBounds.y, arenaBounds.width, 5.5f);
                batch.setColor(prevBatchColor);
            }
            return;
        }

        float camX = camera.position.x;
        float viewW = camera.viewportWidth;
        float left = Math.max(arenaBounds.x, camX - viewW * 0.65f);
        float right = Math.min(arenaBounds.x + arenaBounds.width, camX + viewW * 0.65f);
        float botY = arenaBounds.y;
        float topY = arenaBounds.y + arenaBounds.height;

        // Far parallax stone pillars
        if (volcanicTheme) {
            batch.setColor(0.11f, 0.04f, 0.05f, 1.0f);
        } else {
            batch.setColor(bossFarRockColor);
        }
        float farShift = camX * 0.75f;
        int startFar = (int) Math.floor((left - farShift) / 11.0f) - 1;
        int endFar = (int) Math.ceil((right - farShift) / 11.0f) + 1;
        for (int i = startFar; i <= endFar; i++) {
            float px = farShift + i * 11.0f;
            float w = 3.6f + Math.abs(MathUtils.sin(i * 1.7f)) * 2.8f;
            if (px + w < arenaBounds.x || px > arenaBounds.x + arenaBounds.width) continue;
            batch.draw(blockTexture, px, botY, w, arenaBounds.height);
        }

        // Mid parallax stalagmites & ceiling arches
        if (volcanicTheme) {
            batch.setColor(0.16f, 0.06f, 0.06f, 1.0f);
        } else {
            batch.setColor(bossMidRockColor);
        }
        float midShift = camX * 0.50f;
        int startMid = (int) Math.floor((left - midShift) / 8.0f) - 1;
        int endMid = (int) Math.ceil((right - midShift) / 8.0f) + 1;
        for (int i = startMid; i <= endMid; i++) {
            float px = midShift + i * 8.0f;
            float w = 2.1f + Math.abs(MathUtils.cos(i * 2.3f)) * 1.8f;
            if (px + w < arenaBounds.x || px > arenaBounds.x + arenaBounds.width) continue;
            float baseH = 4.0f + Math.abs(MathUtils.sin(i * 3.1f)) * 6.5f;
            batch.draw(blockTexture, px, botY, w, baseH);
            float ceilH = 2.5f + Math.abs(MathUtils.cos(i * 1.9f)) * 4.5f;
            batch.draw(blockTexture, px + 2.0f, topY - ceilH, w * 0.75f, ceilH);
        }

        // Subtle background glowing crystal clusters / molten magma veins along cavern base
        if (volcanicTheme) {
            float heatPulse = 0.5f + 0.5f * MathUtils.sin(time * 3.2f);
            batch.setColor(0.95f, 0.22f, 0.06f, 0.14f + 0.06f * heatPulse);
            batch.draw(blockTexture, arenaBounds.x, botY, arenaBounds.width, 5.2f);
        }
        int startCrys = (int) Math.floor(left / 14.0f) - 1;
        int endCrys = (int) Math.ceil(right / 14.0f) + 1;
        for (int i = startCrys; i <= endCrys; i++) {
            float cx = i * 14.0f + MathUtils.sin(i * 4.3f) * 2.5f;
            if (cx < arenaBounds.x + 2.0f || cx > arenaBounds.x + arenaBounds.width - 2.0f) continue;
            float cy = botY + 1.4f + Math.abs(MathUtils.cos(i * 2.7f)) * 1.6f;
            float pulse = 0.85f + 0.15f * MathUtils.sin(time * 2.2f + i * 1.3f);

            if (volcanicTheme) {
                batch.setColor(1.0f, 0.26f, 0.06f, 0.20f * pulse);
                batch.draw(blockTexture, cx - 1.2f, cy - 0.5f, 2.8f, 3.2f);
                batch.setColor(1.0f, 0.45f, 0.12f, 0.86f * pulse);
            } else {
                batch.setColor(bossCrystalGlow.r, bossCrystalGlow.g, bossCrystalGlow.b, bossCrystalGlow.a * pulse);
                batch.draw(blockTexture, cx - 1.2f, cy - 0.5f, 2.8f, 3.2f);
                batch.setColor(bossCrystalCore.r, bossCrystalCore.g, bossCrystalCore.b, bossCrystalCore.a * pulse);
            }
            batch.draw(blockTexture, cx, cy, 0.34f, 1.45f);
            batch.draw(blockTexture, cx + 0.40f, cy, 0.24f, 0.95f);
            batch.draw(blockTexture, cx - 0.28f, cy, 0.22f, 0.74f);
        }

        batch.setColor(Color.WHITE);
    }

    public void render(SpriteBatch batch, Texture blockTexture, OrthographicCamera camera) {
        if (batch == null || camera == null) return;
        TextureRegion stage1Bg = AssetManager.getInstance().getStageBackground(1);
        if (stage1Bg != null) {
            renderStageBackground(batch, stage1Bg, camera, null, BG_TINT_STAGE1, 1.0f);
            return;
        }
        float camX = camera.position.x;
        float camY = camera.position.y;
        float viewW = camera.viewportWidth;
        float viewH = camera.viewportHeight;
        float left = camX - viewW * 0.65f;
        float right = camX + viewW * 0.65f;

        // --- Layer 1: Far parallax cavern pillars (0.25x scroll) ---
        batch.setColor(farRockColor);
        float farShift = camX * 0.75f;
        int startFar = (int) Math.floor((left - farShift) / 9.0f) - 1;
        int endFar = (int) Math.ceil((right - farShift) / 9.0f) + 1;
        for (int i = startFar; i <= endFar; i++) {
            float px = farShift + i * 9.0f;
            float w = 3.2f + Math.abs(MathUtils.sin(i * 1.7f)) * 2.5f;
            float h = 18.0f;
            batch.draw(blockTexture, px, camY - viewH * 0.65f, w, h);
        }

        // --- Layer 2: Mid parallax mossy stalagmites & ceiling arches (0.5x scroll) ---
        batch.setColor(midRockColor);
        float midShift = camX * 0.50f;
        int startMid = (int) Math.floor((left - midShift) / 6.5f) - 1;
        int endMid = (int) Math.ceil((right - midShift) / 6.5f) + 1;
        for (int i = startMid; i <= endMid; i++) {
            float px = midShift + i * 6.5f;
            float w = 1.9f + Math.abs(MathUtils.cos(i * 2.3f)) * 1.6f;
            float baseH = 3.5f + Math.abs(MathUtils.sin(i * 3.1f)) * 5.0f;
            batch.draw(blockTexture, px, -4.0f, w, baseH);
            float topH = 2.0f + Math.abs(MathUtils.cos(i * 1.9f)) * 3.6f;
            batch.draw(blockTexture, px + 1.8f, 14.0f - topH, w * 0.75f, topH);
        }

        // --- Layer 3: World-space glowing jade-amber crystal clusters ---
        int startCrys = (int) Math.floor(left / 12.0f) - 1;
        int endCrys = (int) Math.ceil(right / 12.0f) + 1;
        for (int i = startCrys; i <= endCrys; i++) {
            float cx = i * 12.0f + MathUtils.sin(i * 4.3f) * 2.2f;
            float cy = 0.0f + Math.abs(MathUtils.cos(i * 2.7f)) * 2.0f;
            float pulse = 0.85f + 0.15f * MathUtils.sin(time * 2.2f + i * 1.3f);

            // Warm golden-amber outer glow halo
            batch.setColor(crystalGlow.r, crystalGlow.g, crystalGlow.b, crystalGlow.a * pulse);
            batch.draw(blockTexture, cx - 1.2f, cy - 0.5f, 2.8f, 3.2f);

            // Jade crystal shards
            batch.setColor(crystalCore.r, crystalCore.g, crystalCore.b, crystalCore.a * pulse);
            batch.draw(blockTexture, cx, cy, 0.34f, 1.4f);
            batch.draw(blockTexture, cx + 0.40f, cy, 0.24f, 0.92f);
            batch.draw(blockTexture, cx - 0.28f, cy, 0.22f, 0.72f);
        }

        // --- Layer 4: Swaying mossy hanging vines from ceiling ---
        int startVine = (int) Math.floor(left / 5.0f) - 1;
        int endVine = (int) Math.ceil(right / 5.0f) + 1;
        for (int i = startVine; i <= endVine; i++) {
            float vx = i * 5.0f + MathUtils.cos(i * 3.7f) * 1.3f;
            float length = 2.0f + Math.abs(MathUtils.sin(i * 2.1f)) * 3.4f;
            int segments = 5;
            float segH = length / segments;
            for (int s = 0; s < segments; s++) {
                float sway = MathUtils.sin(time * 1.6f + i + s * 0.45f) * (0.08f * s);
                float segY = 13.6f - (s + 1) * segH;
                batch.setColor(s == segments - 1 ? vineTipColor : vineColor);
                batch.draw(blockTexture, vx + sway, segY, 0.12f, segH + 0.03f);
            }
        }

        batch.setColor(Color.WHITE);
    }

    /**
     * Renders soft warm golden-amber diagonal light shafts filtering down from ceiling cracks.
     * Call outside SpriteBatch.begin()/end().
     */
    public void renderLightShafts(OrthographicCamera camera) {
        float camX = camera.position.x;
        float viewW = camera.viewportWidth;
        float left = camX - viewW * 0.7f;
        float right = camX + viewW * 0.7f;

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        if (shapeRenderer == null) {
            shapeRenderer = new ShapeRenderer();
        }
        shapeRenderer.setProjectionMatrix(camera.combined);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

        int startRay = (int) Math.floor(left / 14.0f) - 1;
        int endRay = (int) Math.ceil(right / 14.0f) + 1;

        for (int i = startRay; i <= endRay; i++) {
            float topX = i * 14.0f + MathUtils.sin(i * 2.9f) * 3.0f;
            float topW = 1.6f + Math.abs(MathUtils.cos(i * 1.7f)) * 1.4f;
            float slant = 4.5f;
            float topY = 14.0f;
            float botY = -2.5f;
            float pulse = 0.055f + 0.025f * MathUtils.sin(time * 0.9f + i * 1.4f);

            // Warm golden-amber light shaft quad (2 triangles)
            scratchShaftTopCol.set(1.0f, 0.86f, 0.45f, pulse * 1.4f);

            float x1 = topX;
            float x2 = topX + topW;
            float x3 = topX + slant + topW * 1.75f;
            float x4 = topX + slant;

            shapeRenderer.triangle(x1, topY, x2, topY, x3, botY, scratchShaftTopCol, scratchShaftTopCol, SHAFT_BOT_COL);
            shapeRenderer.triangle(x1, topY, x3, botY, x4, botY, scratchShaftTopCol, SHAFT_BOT_COL, SHAFT_BOT_COL);
        }

        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    public void dispose() {
        if (shapeRenderer != null) {
            shapeRenderer.dispose();
            shapeRenderer = null;
        }
    }
}
