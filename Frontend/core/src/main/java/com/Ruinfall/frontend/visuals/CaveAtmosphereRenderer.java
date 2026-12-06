package com.Ruinfall.frontend.visuals;

import com.Ruinfall.frontend.objects.Interactables.DashCrystal;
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
 * Lush Caves atmospheric styleground renderer modeled directly on Celeste Chapter 6's
 * 13-layer Stylegrounds architecture:
 *   BG: bg0 (0.02), bg1 (0.10), additive fx0 far (0.30), bg2 (0.20), additive fx0 near (0.30),
 *       room-driven background waterfalls, room-ceiling swaying glow-berry vines.
 *   FG: room-driven foreground waterfalls, skylight god-rays (fading out in boss/plunge),
 *       soft vignette, additive unifying mist/ember wash (0.50).
 *
 * Fully data-driven from {@link LushCaveStage} (zero hardcoded room coordinates) and supports
 * seamless horizontal + vertical parallax across tall chimneys and deep plunges.
 */
public class CaveAtmosphereRenderer {

    private static final class CeilingDroplet {
        boolean inUse;
        float x, y, vy, targetY;
        boolean foreground;
    }

    private static final int DROPLET_POOL_CAPACITY = 32;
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
    private static final Color BG_TINT_STAGE1 = new Color(0.76f, 0.84f, 0.90f, 1.0f);
    private static final Color BG_TINT_STAGE2 = new Color(0.74f, 0.82f, 0.92f, 1.0f);
    private static final Color BG_TINT_STAGE3_VOLCANIC = new Color(1.0f, 0.42f, 0.32f, 1.0f);

    // Continuous biome transition colors (Lush mossy teal -> Deep crystal indigo-violet)
    private static final Color BIOME_MIST_LUSH = new Color(0.14f, 0.46f, 0.42f, 0.22f);
    private static final Color BIOME_MIST_CRYSTAL = new Color(0.14f, 0.12f, 0.36f, 0.28f);
    private static final Color BIOME_VIGNETTE_LUSH = new Color(0.88f, 1.0f, 0.96f, 1.0f);
    private static final Color BIOME_VIGNETTE_CRYSTAL = new Color(0.76f, 0.78f, 1.0f, 1.0f);

    private float time = 0f;
    private float biomeBlend = 0f;
    private float sporeAccum = 0f;
    private float shaftMoteAccum = 0f;
    private float mistAccum = 0f;
    private float wfMistAccum = 0f;
    private float dripAccum = 0f;
    private float crystalAccum = 0f;
    private float emberAccum = 0f;
    private boolean godraysRenderedThisFrame = false;

    // Stage 2 FakeDragon crystal cavern accumulators & droplet pool
    private float bossBgSporeAccum = 0f;
    private float bossFgSporeAccum = 0f;
    private float bossShaftMoteAccum = 0f;
    private float bossCrystalAccum = 0f;
    private float bossEmberAccum = 0f;
    private float bossRockMoteAccum = 0f;
    private float bossDripAccum = 0f;
    private float bossMistAccum = 0f;
    private final CeilingDroplet[] bossDroplets = new CeilingDroplet[DROPLET_POOL_CAPACITY];

    private final List<CeilingDroplet> droplets = new ArrayList<>();
    private ShapeRenderer shapeRenderer;
    private final float[] quadVerts = new float[20];
    private final Color tmpColor = new Color();
    private final Color tmpColor2 = new Color();
    private final Color scratchStartCol = new Color();
    private final Color prevBatchColor = new Color();

    // Lush Cavern hanging vine & berry colors (crimson + golden cave berries)
    private final Color vineColor = new Color(0.10f, 0.36f, 0.20f, 0.90f);
    private final Color vineTipColor = new Color(0.24f, 0.62f, 0.32f, 0.92f);
    private final Color berryGlow = new Color(0.98f, 0.88f, 0.46f, 0.92f);
    private final Color berryCrimson = new Color(0.92f, 0.18f, 0.26f, 0.94f);

    // Stage 2 Crystal Cavern backdrop palette (re-shaded darker obsidian/amethyst for crisp foreground contrast)
    private final Color bossFarRockColor = new Color(0.05f, 0.08f, 0.13f, 1.0f);
    private final Color bossMidRockColor = new Color(0.07f, 0.11f, 0.18f, 1.0f);
    private final Color bossCrystalCore = new Color(0.32f, 0.24f, 0.54f, 0.72f);
    private final Color bossCrystalGlow = new Color(0.20f, 0.28f, 0.56f, 0.09f);
    private boolean volcanicTheme = false;

    public CaveAtmosphereRenderer() {
        for (int i = 0; i < DROPLET_POOL_CAPACITY; i++) {
            bossDroplets[i] = new CeilingDroplet();
        }
    }

    public void setVolcanicTheme(boolean volcanicTheme) {
        this.volcanicTheme = volcanicTheme;
    }

    public boolean isVolcanicTheme() {
        return volcanicTheme;
    }

    public void setBiomeBlend(float biomeBlend) {
        this.biomeBlend = MathUtils.clamp(biomeBlend, 0f, 1f);
    }

    public float getBiomeBlend() {
        return biomeBlend;
    }

    /**
     * Renders all pre-computed stage {@link StageDecorHelper.TorchLight}s in ONE batched additive pass.
     * Call after opaque terrain/props and before foreground mist/vignette. Zero per-frame allocations.
     */
    public void renderTorchLights(
            SpriteBatch batch,
            OrthographicCamera camera,
            List<StageDecorHelper.TorchLight> torches
    ) {
        if (batch == null || camera == null || torches == null || torches.isEmpty()) return;
        float halfW = camera.viewportWidth * camera.zoom * 0.56f;
        float halfH = camera.viewportHeight * camera.zoom * 0.56f;
        StageDecorHelper.renderTorchLightingAdditive(
                batch,
                torches,
                time,
                camera.position.x - halfW,
                camera.position.x + halfW,
                camera.position.y - halfH,
                camera.position.y + halfH
        );
    }

    public void reset() {
        volcanicTheme = false;
        biomeBlend = 0f;
        sporeAccum = 0f;
        shaftMoteAccum = 0f;
        mistAccum = 0f;
        wfMistAccum = 0f;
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
        droplets.clear();
        for (int i = 0; i < DROPLET_POOL_CAPACITY; i++) {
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
        godraysRenderedThisFrame = false;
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

        float bossBlend = MathUtils.clamp(stage.getBossAtmosphereBlend(camX, camY), 0f, 1f);
        float plungeBlend = MathUtils.clamp(stage.getPlungeAtmosphereBlend(camX, camY), 0f, 1f);
        float lushFactor = MathUtils.clamp((1f - plungeBlend * 0.90f) * (1f - bossBlend * 0.35f), 0f, 1f);

        // 1. Drifting sunlit amber motes, rose crystal specks & emerald spores (fading in deep magma plunge)
        if (lushFactor > 0.08f) {
            sporeAccum += dt * (15.0f * lushFactor);
            while (sporeAccum >= 1.0f) {
                sporeAccum -= 1.0f;
                float sx = MathUtils.random(left, right);
                float sy = MathUtils.random(bottom, top);
                float roll = MathUtils.random();
                Color col;
                if (roll < 0.48f) {
                    // Warm golden sunlit cavern dust
                    col = new Color(1.00f, 0.86f, 0.46f, MathUtils.random(0.32f, 0.60f) * lushFactor);
                } else if (roll < 0.72f) {
                    // Delicate rose-pink crystal glint (matches reference floating pink specks)
                    col = new Color(1.00f, 0.58f, 0.78f, MathUtils.random(0.30f, 0.56f) * lushFactor);
                } else {
                    // Cool aqua-emerald cave spore
                    col = new Color(0.36f, 0.96f, 0.78f, MathUtils.random(0.30f, 0.58f) * lushFactor);
                }
                particles.emitSpore(
                        sx, sy,
                        MathUtils.random(-0.35f, 0.35f),
                        MathUtils.random(0.22f, 0.72f),
                        MathUtils.random(0.06f, 0.13f),
                        MathUtils.random(2.2f, 3.8f),
                        col
                );
            }
        }

        // 2. Warm sunlit dust motes inside visible stage Skylights (fading cleanly in boss & plunge)
        float rayVisibility = MathUtils.clamp((1f - bossBlend) * (1f - plungeBlend), 0f, 1f);
        List<LushCaveStage.Skylight> skylights = stage.getSkylights();
        if (rayVisibility > 0.08f && skylights != null && !skylights.isEmpty()) {
            List<LushCaveStage.Skylight> visibleRays = new ArrayList<>();
            for (LushCaveStage.Skylight ray : skylights) {
                float minX = Math.min(ray.topX, ray.topX + ray.slant);
                float maxX = Math.max(ray.topX + ray.width, ray.topX + ray.slant + ray.width * 1.6f);
                if (maxX >= left && minX <= right && ray.topY >= bottom && ray.bottomY <= top) {
                    visibleRays.add(ray);
                }
            }
            if (!visibleRays.isEmpty()) {
                shaftMoteAccum += dt * (10.0f * rayVisibility);
                while (shaftMoteAccum >= 1.0f) {
                    shaftMoteAccum -= 1.0f;
                    LushCaveStage.Skylight ray = visibleRays.get(MathUtils.random(visibleRays.size() - 1));
                    float tY = MathUtils.random(0.04f, 0.94f);
                    float my = MathUtils.lerp(ray.topY, ray.bottomY, tY);
                    float beamW = MathUtils.lerp(ray.width, ray.width * 1.65f, tY);
                    float mx = ray.topX + ray.slant * tY + MathUtils.random(0f, beamW);
                    if (mx >= left && mx <= right && my >= bottom && my <= top) {
                        particles.emitSpore(
                                mx, my,
                                MathUtils.random(-0.18f, 0.28f),
                                MathUtils.random(-0.20f, 0.22f),
                                MathUtils.random(0.06f, 0.11f),
                                MathUtils.random(2.0f, 3.3f),
                                new Color(0.98f, 0.94f, 0.62f, MathUtils.random(0.28f, 0.52f) * rayVisibility * ray.intensity)
                        );
                    }
                }
            }
        }

        // 3. WaterPool surface shimmer mist + room-ceiling water droplets
        List<LushCaveStage.WaterPool> visiblePools = new ArrayList<>();
        for (LushCaveStage.WaterPool pool : stage.getWaterPools()) {
            if (pool.x + pool.width >= left && pool.x <= right
                    && pool.y + pool.height >= bottom - 2f && pool.y <= top + 2f) {
                visiblePools.add(pool);
            }
        }

        if (!visiblePools.isEmpty()) {
            mistAccum += dt * 8.5f;
            while (mistAccum >= 1.0f) {
                mistAccum -= 1.0f;
                LushCaveStage.WaterPool pool = visiblePools.get(MathUtils.random(visiblePools.size() - 1));
                float minX = Math.max(pool.x + 0.2f, left);
                float maxX = Math.min(pool.x + pool.width - 0.2f, right);
                if (maxX > minX) {
                    float mx = MathUtils.random(minX, maxX);
                    float surfaceY = pool.y + pool.height;
                    particles.spawnFull(
                            mx, surfaceY + 0.04f,
                            MathUtils.random(-0.25f, 0.25f), MathUtils.random(0.32f, 0.78f),
                            0f, 0.1f, 0.8f,
                            MathUtils.random(1.0f, 1.8f),
                            MathUtils.random(0.09f, 0.17f), 0.03f,
                            1.0f, 45f, 0f,
                            new Color(0.42f, 0.94f, 0.82f, 0.40f),
                            new Color(0.65f, 1.0f, 0.92f, 0.0f),
                            0.28f, 2.5f, true, ParticleSystem.Shape.DIAMOND
                    );
                }
            }

            dripAccum += dt * 2.4f;
            while (dripAccum >= 1.0f) {
                dripAccum -= 1.0f;
                LushCaveStage.WaterPool pool = visiblePools.get(MathUtils.random(visiblePools.size() - 1));
                float minX = Math.max(pool.x + 0.4f, left);
                float maxX = Math.min(pool.x + pool.width - 0.4f, right);
                if (maxX > minX) {
                    float dx = MathUtils.random(minX, maxX);
                    float surfaceY = pool.y + pool.height;
                    LushCaveStage.Room room = stage.findRoomAt(dx, surfaceY + 0.5f);
                    float ceilingY = (room != null) ? Math.min(top, room.maxY - 0.8f) : top;
                    if (ceilingY > surfaceY + 1.8f) {
                        CeilingDroplet d = new CeilingDroplet();
                        d.x = dx;
                        d.y = ceilingY;
                        d.vy = -1.2f;
                        d.targetY = surfaceY;
                        droplets.add(d);
                    }
                }
            }
        }

        // Update falling ceiling water droplets & emit splash on pool impact
        Iterator<CeilingDroplet> it = droplets.iterator();
        while (it.hasNext()) {
            CeilingDroplet d = it.next();
            d.vy -= 18.0f * dt;
            d.y += d.vy * dt;
            particles.spawn(
                    d.x, d.y,
                    0f, d.vy * 0.15f,
                    0f, 0f, 0f,
                    0.06f, 0.07f, 0.03f,
                    new Color(0.58f, 0.95f, 0.92f, 0.70f),
                    new Color(0.58f, 0.95f, 0.92f, 0.0f),
                    false, ParticleSystem.Shape.STREAK
            );
            if (d.y <= d.targetY) {
                for (int s = 0; s < 4; s++) {
                    particles.spawn(
                            d.x, d.targetY + 0.03f,
                            MathUtils.random(-2.0f, 2.0f), MathUtils.random(1.3f, 2.9f),
                            0f, -18.0f, 1.0f,
                            MathUtils.random(0.20f, 0.34f),
                            0.08f, 0.02f,
                            new Color(0.65f, 0.98f, 0.92f, 0.82f),
                            new Color(0.32f, 0.85f, 0.78f, 0.0f),
                            true, ParticleSystem.Shape.DIAMOND
                    );
                }
                it.remove();
            }
        }

        // 4. Waterfall splash mist puffs (data-driven from stage.getWaterfalls())
        List<LushCaveStage.Waterfall> waterfalls = stage.getWaterfalls();
        if (waterfalls != null && !waterfalls.isEmpty()) {
            List<LushCaveStage.Waterfall> visibleWf = new ArrayList<>();
            for (LushCaveStage.Waterfall wf : waterfalls) {
                if (wf.x + wf.width >= left && wf.x <= right && wf.topY >= bottom && wf.bottomY <= top) {
                    visibleWf.add(wf);
                }
            }
            if (!visibleWf.isEmpty()) {
                wfMistAccum += dt * 11.0f;
                while (wfMistAccum >= 1.0f) {
                    wfMistAccum -= 1.0f;
                    LushCaveStage.Waterfall wf = visibleWf.get(MathUtils.random(visibleWf.size() - 1));
                    float mx = wf.x + MathUtils.random(0f, wf.width);
                    float my = wf.bottomY + MathUtils.random(0f, 0.35f);
                    if (my >= bottom && my <= top) {
                        Color mistStart = new Color(
                                MathUtils.lerp(0.54f, 0.96f, plungeBlend),
                                MathUtils.lerp(0.95f, 0.64f, plungeBlend),
                                MathUtils.lerp(0.92f, 0.34f, plungeBlend),
                                0.45f
                        );
                        particles.spawnFull(
                                mx, my,
                                MathUtils.random(-1.1f, 1.1f), MathUtils.random(0.6f, 1.8f),
                                0f, -1.2f, 2.0f,
                                MathUtils.random(0.45f, 0.85f),
                                MathUtils.random(0.12f, 0.22f), 0.04f,
                                1.0f, 45f, 0f,
                                mistStart, new Color(mistStart.r, mistStart.g, mistStart.b, 0f),
                                0.15f, 3.0f, true, ParticleSystem.Shape.DIAMOND
                        );
                    }
                }
            }
        }

        // 5. DashCrystal ambient emerald sparkles
        List<DashCrystal> crystals = stage.getDashCrystals();
        if (crystals != null && !crystals.isEmpty()) {
            crystalAccum += dt * 7.0f;
            while (crystalAccum >= 1.0f) {
                crystalAccum -= 1.0f;
                DashCrystal c = crystals.get(MathUtils.random(crystals.size() - 1));
                if (c.isAvailable()) {
                    float cx = c.getX();
                    float cy = c.getY() + c.getBobOffset();
                    if (cx >= left && cx <= right && cy >= bottom && cy <= top) {
                        particles.emitSpark(
                                cx + MathUtils.random(-0.45f, 0.45f),
                                cy + MathUtils.random(-0.45f, 0.45f),
                                MathUtils.random(-0.35f, 0.35f),
                                MathUtils.random(0.35f, 0.95f),
                                MathUtils.random(0.06f, 0.11f),
                                MathUtils.random(0.35f, 0.70f),
                                new Color(0.55f, 1.0f, 0.82f, 0.85f),
                                new Color(0.88f, 1.0f, 0.75f, 0.0f),
                                false
                        );
                    }
                }
            }
        }

        // 6. Boss Sanctum tension motes & Abyssal Chasm Plunge volcanic embers (stage-driven)
        boolean nearChasm = (right >= stage.getChasmMinX() - 3.0f && left <= stage.getChasmMaxX() + 3.0f);
        if (bossBlend > 0.25f || plungeBlend > 0.05f || (stage.isLavaShaftOpen() && nearChasm)) {
            float emberRate = 4.0f * bossBlend + 28.0f * plungeBlend + (stage.isLavaShaftOpen() && nearChasm ? 14.0f : 0f);
            emberAccum += dt * emberRate;
            while (emberAccum >= 1.0f) {
                emberAccum -= 1.0f;
                boolean inChasm = (plungeBlend > 0.15f || (stage.isLavaShaftOpen() && nearChasm && MathUtils.randomBoolean(0.75f)));
                float ex = inChasm
                        ? MathUtils.random(Math.max(left, stage.getChasmMinX() - 0.5f), Math.min(right, stage.getChasmMaxX() + 0.5f))
                        : MathUtils.random(left, right);
                float ey = inChasm
                        ? MathUtils.random(Math.max(bottom, stage.getChasmBottomY()), top)
                        : MathUtils.random(bottom, Math.min(top, stage.getArenaFloorY() + 6.5f));
                boolean crimson = MathUtils.randomBoolean(0.35f + 0.25f * plungeBlend);
                Color startCol = crimson
                        ? new Color(1.0f, 0.30f, 0.12f, MathUtils.random(0.65f, 0.95f))
                        : new Color(1.0f, 0.74f, 0.24f, MathUtils.random(0.58f, 0.88f));
                Color endCol = new Color(1.0f, 0.22f, 0.04f, 0.0f);
                particles.emitEmber(
                        ex, ey,
                        MathUtils.random(-0.65f, 0.65f),
                        inChasm ? MathUtils.random(2.4f, 5.2f) : MathUtils.random(0.9f, 2.2f),
                        MathUtils.random(0.08f, 0.16f),
                        MathUtils.random(1.3f, 2.7f),
                        startCol, endCol
                );
            }
        }
    }

    /**
     * Backward-compatible render entry point (renders background without stage metadata).
     */
    public void render(SpriteBatch batch, Texture blockTexture, OrthographicCamera camera) {
        renderBackground(batch, camera, null);
    }

    /**
     * Backward-compatible overload with stage metadata.
     */
    public void render(SpriteBatch batch, Texture blockTexture, OrthographicCamera camera, LushCaveStage stage) {
        renderBackground(batch, camera, stage);
    }

    /**
     * Renders Celeste Chapter 6's background Styleground stack (Layers 1–7):
     *   1. bg0 (0.02 X/Y parallax) — deep mossy cenote cavern atmosphere
     *   2. bg1 (0.10 X/Y parallax) — far limestone cavern arches & karst columns
     *   3. fx0 far (0.30 X/Y parallax, +speed, additive) — slow drifting spore-mist
     *   4. bg2 (0.20 X/Y parallax) — midground mossy pillars, vine curtains, distant waterfalls
     *   5. fx0 near (0.30 X/Y parallax, faster +speed, additive) — near volumetric bioluminescent mist
     *   6. Stage-driven background waterfalls
     *   7. Room-ceiling swaying glow-berry vines
     *
     * Call inside {@code batch.begin() ... batch.end()} before rendering stage terrain.
     */
    public void renderBackground(SpriteBatch batch, OrthographicCamera camera, LushCaveStage stage) {
        LushCaveParallaxTextures.ensureLoaded();
        Texture whitePixel = ProceduralTextures.getWhitePixel();

        float camX = camera.position.x;
        float camY = camera.position.y;
        float viewW = camera.viewportWidth;
        float viewH = camera.viewportHeight;
        float left = camX - viewW * 0.56f;
        float right = camX + viewW * 0.56f;
        float bottom = camY - viewH * 0.56f;
        float top = camY + viewH * 0.56f;

        float bossBlend = (stage != null) ? MathUtils.clamp(stage.getBossAtmosphereBlend(camX, camY), 0f, 1f) : 0f;
        float plungeBlend = (stage != null) ? MathUtils.clamp(stage.getPlungeAtmosphereBlend(camX, camY), 0f, 1f) : 0f;

        // --- Layer 1: bg0 @ 0.02 X/Y parallax (Warm Golden-Amber Sunlit Cenote Atmosphere) ---
        computeBackdropTint(tmpColor, bossBlend, plungeBlend, 1.0f);
        batch.setColor(tmpColor);
        drawParallaxLayer(batch, LushCaveParallaxTextures.bg0, camX, camY, left, right, bottom, top,
                viewW * 1.25f, viewH * 1.45f, 0.02f, 0.02f, 0f, 0f, false);

        // --- Layer 2: bg1 @ 0.10 X/Y parallax (Cavern Silhouettes & Giant Burgundy Crystal Clusters) ---
        computeBackdropTint(tmpColor, bossBlend, plungeBlend, 0.94f);
        // Deepen far crystal silhouettes in boss sanctum for crisp foreground separation
        tmpColor.r *= (1f - 0.16f * bossBlend);
        tmpColor.g *= (1f - 0.22f * bossBlend);
        tmpColor.b *= (1f - 0.12f * bossBlend);
        batch.setColor(tmpColor);
        drawParallaxLayer(batch, LushCaveParallaxTextures.bg1, camX, camY, left, right, bottom, top,
                viewW * 1.18f, viewH * 1.38f, 0.10f, 0.10f, 0f, 0f, false);

        // --- Layer 3: fx0 far @ 0.30 X/Y parallax (Additive Warm Sunlit Dust & Mist) ---
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
        computeMistTint(tmpColor, bossBlend, plungeBlend, 0.16f);
        batch.setColor(tmpColor);
        drawParallaxLayer(batch, LushCaveParallaxTextures.fx0, camX, camY, left, right, bottom, top,
                viewW * 1.15f, viewH * 1.15f, 0.30f, 0.30f, time * 0.55f, time * 0.08f, true);
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        // --- Layer 4: bg2 @ 0.20 X/Y parallax (Deep Forest-Emerald Canopy Arches & Vines) ---
        computeBackdropTint(tmpColor, bossBlend, plungeBlend, 0.98f);
        batch.setColor(tmpColor);
        drawParallaxLayer(batch, LushCaveParallaxTextures.bg2, camX, camY, left, right, bottom, top,
                viewW * 1.18f, viewH * 1.38f, 0.20f, 0.20f, 0f, 0f, false);

        // --- Layer 5: fx0 near @ 0.30 X/Y parallax (Additive Near Sunlit Mist in front of bg2) ---
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
        computeMistTint(tmpColor, bossBlend, plungeBlend, 0.22f);
        batch.setColor(tmpColor);
        drawParallaxLayer(batch, LushCaveParallaxTextures.fx0, camX, camY, left, right, bottom, top,
                viewW * 1.15f, viewH * 1.15f, 0.30f, 0.30f, time * 1.15f + 5.2f, time * 0.18f + 2.4f, true);
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        // --- Layer 6: Stage-driven Background Waterfalls ---
        if (stage != null) {
            renderWaterfalls(batch, whitePixel, stage.getWaterfalls(), left, right, bottom, top, false, plungeBlend);
            // --- Layer 7: Room-ceiling swaying glow-berry vines ---
            renderRoomVines(batch, whitePixel, stage.getRooms(), left, right, bottom, top, bossBlend, plungeBlend);
        }

        batch.setColor(Color.WHITE);
    }

    /**
     * Renders Celeste Chapter 6's foreground Styleground stack (Layers 9–13):
     *   9. Stage-driven Foreground Waterfalls
     *  11. Sunlit Cenote Volumetric God-Rays from {@link LushCaveStage#getSkylights()}
     *      (fades out cleanly in boss approach/sanctum and magma plunge!)
     *  12. Soft Screen-Edge Vignette
     *  13. Subtle Additive Unifying Mist / Magma-Shimmer Wash (0.50 parallax)
     *
     * Call inside {@code batch.begin() ... batch.end()} AFTER terrain, entities, player, and particles.
     */
    public void renderForeground(SpriteBatch batch, OrthographicCamera camera, LushCaveStage stage) {
        LushCaveParallaxTextures.ensureLoaded();
        Texture whitePixel = ProceduralTextures.getWhitePixel();

        float camX = camera.position.x;
        float camY = camera.position.y;
        float viewW = camera.viewportWidth;
        float viewH = camera.viewportHeight;
        float left = camX - viewW * 0.56f;
        float right = camX + viewW * 0.56f;
        float bottom = camY - viewH * 0.56f;
        float top = camY + viewH * 0.56f;

        float bossBlend = (stage != null) ? MathUtils.clamp(stage.getBossAtmosphereBlend(camX, camY), 0f, 1f) : 0f;
        float plungeBlend = (stage != null) ? MathUtils.clamp(stage.getPlungeAtmosphereBlend(camX, camY), 0f, 1f) : 0f;

        // --- Layer 9: Foreground Waterfalls ---
        if (stage != null) {
            renderWaterfalls(batch, whitePixel, stage.getWaterfalls(), left, right, bottom, top, true, plungeBlend);
        }

        // --- Layer 11: Volumetric Sunlit Cenote God-Rays (Additive, disabled in boss/plunge) ---
        float rayFade = MathUtils.clamp((1f - bossBlend) * (1f - plungeBlend), 0f, 1f);
        if (stage != null && rayFade > 0.01f) {
            renderSkylightGodRaysBatch(batch, whitePixel, stage.getSkylights(), left, right, bottom, top, rayFade);
            godraysRenderedThisFrame = true;
        }

        // --- Layer 12: Subtle Magma Glow From Below during Abyssal Chasm Plunge ---
        if (plungeBlend > 0.02f) {
            batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
            float pulse = 0.85f + 0.15f * MathUtils.sin(time * 3.1f);
            tmpColor.set(1.0f, 0.34f, 0.08f, 0.30f * plungeBlend * pulse);
            tmpColor2.set(1.0f, 0.18f, 0.04f, 0.0f);
            drawVerticalGradientQuad(batch, whitePixel, left, right, bottom, bottom + viewH * 0.55f, tmpColor, tmpColor2);
            batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        }

        // --- Layer 12a: Continuous bottom-of-screen cavern mist (damp mossy teal -> deep indigo-violet) ---
        if (plungeBlend < 0.85f && whitePixel != null) {
            tmpColor.set(BIOME_MIST_LUSH).lerp(BIOME_MIST_CRYSTAL, biomeBlend);
            tmpColor.a *= (1f - plungeBlend);
            tmpColor2.set(tmpColor.r, tmpColor.g, tmpColor.b, 0f);
            drawVerticalGradientQuad(batch, whitePixel, left, right, bottom, bottom + viewH * 0.24f, tmpColor, tmpColor2);
        }

        // --- Layer 12b: Screen-Space Edge Vignette (interpolated by biomeBlend) ---
        if (LushCaveParallaxTextures.vignette != null) {
            float vigAlpha = MathUtils.clamp(0.50f + 0.18f * bossBlend + 0.12f * plungeBlend, 0f, 0.85f);
            tmpColor.set(BIOME_VIGNETTE_LUSH).lerp(BIOME_VIGNETTE_CRYSTAL, biomeBlend);
            batch.setColor(
                    tmpColor.r,
                    MathUtils.clamp(tmpColor.g - 0.22f * plungeBlend, 0f, 1f),
                    MathUtils.clamp(tmpColor.b - 0.30f * plungeBlend, 0f, 1f),
                    vigAlpha
            );
            batch.draw(LushCaveParallaxTextures.vignette, camX - viewW * 0.52f, camY - viewH * 0.52f, viewW * 1.04f, viewH * 1.04f);
        }

        // --- Layer 13: Additive Unifying Atmospheric Wash (Ch. 6 darkswamp @ 0.50 parallax) ---
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
        computeMistTint(tmpColor, bossBlend, plungeBlend, 0.14f + 0.10f * plungeBlend);
        batch.setColor(tmpColor);
        drawParallaxLayer(batch, LushCaveParallaxTextures.fx0, camX, camY, left, right, bottom, top,
                viewW * 1.15f, viewH * 1.15f, 0.50f, 0.50f, time * 1.65f, time * 0.45f, true);
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        batch.setColor(Color.WHITE);
    }

    /**
     * Backward-compatible external light-shaft pass (call outside SpriteBatch.begin()/end()).
     * Automatically skips if {@link #renderForeground} already drew skylights this frame.
     */
    public void renderLightShafts(OrthographicCamera camera) {
        renderLightShafts(camera, null);
    }

    public void renderLightShafts(OrthographicCamera camera, LushCaveStage stage) {
        if (godraysRenderedThisFrame || camera == null) return;
        float camX = camera.position.x;
        float camY = camera.position.y;
        float bossBlend = (stage != null) ? MathUtils.clamp(stage.getBossAtmosphereBlend(camX, camY), 0f, 1f) : 0f;
        float plungeBlend = (stage != null) ? MathUtils.clamp(stage.getPlungeAtmosphereBlend(camX, camY), 0f, 1f) : 0f;
        float rayFade = MathUtils.clamp((1f - bossBlend) * (1f - plungeBlend), 0f, 1f);
        if (rayFade <= 0.01f) return;

        List<LushCaveStage.Skylight> skylights = (stage != null) ? stage.getSkylights() : null;
        if (skylights == null || skylights.isEmpty()) return;

        float viewW = camera.viewportWidth;
        float viewH = camera.viewportHeight;
        float left = camX - viewW * 0.7f;
        float right = camX + viewW * 0.7f;
        float bottom = camY - viewH * 0.7f;
        float top = camY + viewH * 0.7f;

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE);

        if (shapeRenderer == null) {
            shapeRenderer = new ShapeRenderer();
        }
        shapeRenderer.setProjectionMatrix(camera.combined);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        for (int i = 0; i < skylights.size(); i++) {
            LushCaveStage.Skylight ray = skylights.get(i);
            float minX = Math.min(ray.topX, ray.topX + ray.slant);
            float maxX = Math.max(ray.topX + ray.width, ray.topX + ray.slant + ray.width * 1.7f);
            if (maxX < left || minX > right || ray.topY < bottom || ray.bottomY > top) continue;

            float pulse = (0.075f + 0.03f * MathUtils.sin(time * 0.9f + i * 1.4f)) * rayFade * ray.intensity;
            tmpColor.set(1.00f, 0.88f, 0.54f, pulse * 1.35f);
            tmpColor2.set(0.96f, 0.78f, 0.42f, 0.0f);

            float x1 = ray.topX;
            float x2 = ray.topX + ray.width;
            float x3 = ray.topX + ray.slant + ray.width * 1.65f;
            float x4 = ray.topX + ray.slant;
            shapeRenderer.triangle(x1, ray.topY, x2, ray.topY, x3, ray.bottomY, tmpColor, tmpColor, tmpColor2);
            shapeRenderer.triangle(x1, ray.topY, x3, ray.bottomY, x4, ray.bottomY, tmpColor, tmpColor2, tmpColor2);
        }
        shapeRenderer.end();
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    // -------------------------------------------------------------------------
    // Internal Helpers
    // -------------------------------------------------------------------------

    private void drawParallaxLayer(
            SpriteBatch batch, Texture tex,
            float camX, float camY,
            float left, float right, float bottom, float top,
            float tileW, float tileH,
            float scrollX, float scrollY,
            float driftX, float driftY,
            boolean tileVertically
    ) {
        if (tex == null) return;
        float anchorX = camX * (1f - scrollX) + driftX;
        float anchorY = camY * (1f - scrollY) + driftY;

        int startX = (int) Math.floor((left - anchorX) / tileW) - 1;
        int endX = (int) Math.ceil((right - anchorX) / tileW) + 1;

        if (tileVertically) {
            int startY = (int) Math.floor((bottom - anchorY) / tileH) - 1;
            int endY = (int) Math.ceil((top - anchorY) / tileH) + 1;
            for (int iy = startY; iy <= endY; iy++) {
                float py = anchorY + iy * tileH;
                if (py + tileH < bottom || py > top) continue;
                for (int ix = startX; ix <= endX; ix++) {
                    float px = anchorX + ix * tileW;
                    if (px + tileW < left || px > right) continue;
                    batch.draw(tex, px, py, tileW, tileH);
                }
            }
        } else {
            // Centered vertically around mid-cave elevation with clamped scrollY so backdrop arches
            // stay at the top and mossy horizons stay at the bottom with zero mid-air tiling seams
            float maxOffset = Math.max(0.2f, (tileH - (top - bottom)) * 0.48f);
            float vertOffset = MathUtils.clamp(-(camY - 9.0f) * scrollY, -maxOffset, maxOffset);
            float py = camY - tileH * 0.5f + vertOffset;
            for (int ix = startX; ix <= endX; ix++) {
                float px = anchorX + ix * tileW;
                if (px + tileW < left || px > right) continue;
                batch.draw(tex, px, py, tileW, tileH);
            }
        }
    }

    private void renderWaterfalls(
            SpriteBatch batch, Texture whitePixel,
            List<LushCaveStage.Waterfall> waterfalls,
            float left, float right, float bottom, float top,
            boolean foregroundPass, float plungeBlend
    ) {
        if (waterfalls == null || waterfalls.isEmpty()) return;

        for (int k = 0; k < waterfalls.size(); k++) {
            LushCaveStage.Waterfall wf = waterfalls.get(k);
            if (wf.foreground != foregroundPass) continue;
            if (wf.x + wf.width < left || wf.x > right || wf.topY < bottom || wf.bottomY > top) continue;

            float h = wf.topY - wf.bottomY;
            if (h <= 0.1f) continue;

            float baseAlpha = foregroundPass ? 0.16f : 0.28f;
            float r = MathUtils.lerp(0.26f, 0.82f, plungeBlend * 0.65f);
            float g = MathUtils.lerp(0.84f, 0.54f, plungeBlend * 0.65f);
            float b = MathUtils.lerp(0.86f, 0.36f, plungeBlend * 0.65f);

            // Soft outer mist edges + main translucent cascade column
            batch.setColor(r, g, b, baseAlpha * 0.55f);
            batch.draw(whitePixel, wf.x - 0.12f, wf.bottomY, wf.width + 0.24f, h);

            batch.setColor(r, g, b, baseAlpha);
            batch.draw(whitePixel, wf.x, wf.bottomY, wf.width, h);

            // Animated falling vertical foam ribbons
            int streaks = Math.max(2, Math.min(5, (int) Math.ceil(wf.width * 1.6f)));
            batch.setColor(
                    MathUtils.lerp(0.82f, 1.0f, plungeBlend * 0.5f),
                    MathUtils.lerp(0.99f, 0.86f, plungeBlend * 0.5f),
                    MathUtils.lerp(0.98f, 0.68f, plungeBlend * 0.5f),
                    foregroundPass ? 0.24f : 0.40f
            );
            for (int s = 0; s < streaks; s++) {
                float speed = 4.6f + (s % 3) * 1.15f;
                float offset = (time * speed + k * 2.3f + s * 3.1f) % h;
                float sy = wf.topY - offset;
                float sx = wf.x + ((s + 0.35f) / streaks) * wf.width;
                float segH = Math.min(2.4f, sy - wf.bottomY);
                if (segH > 0.12f) {
                    batch.draw(whitePixel, sx, sy - segH, 0.11f, segH);
                }
            }

            // Bright foam crest at bottom splash line
            float crestPulse = 0.82f + 0.18f * MathUtils.sin(time * 6.0f + k);
            batch.setColor(0.80f, 1.0f, 0.96f, (foregroundPass ? 0.25f : 0.42f) * crestPulse);
            batch.draw(whitePixel, wf.x - 0.18f, wf.bottomY, wf.width + 0.36f, 0.22f);
        }
    }

    private void renderRoomVines(
            SpriteBatch batch, Texture whitePixel,
            List<LushCaveStage.Room> rooms,
            float left, float right, float bottom, float top,
            float bossBlend, float plungeBlend
    ) {
        if (rooms == null || rooms.isEmpty() || plungeBlend > 0.85f) return;
        float vineAlphaScale = MathUtils.clamp((1f - plungeBlend) * (1f - bossBlend * 0.35f), 0f, 1f);
        if (vineAlphaScale <= 0.05f) return;

        for (int rIdx = 0; rIdx < rooms.size(); rIdx++) {
            LushCaveStage.Room room = rooms.get(rIdx);
            if (room.maxX < left || room.minX > right || room.maxY < bottom || room.minY > top) continue;

            // Anchor vines just below the room's ceiling line (never hardcoded y = 13.6)
            float ceilY = room.maxY - 0.35f;
            if (ceilY < bottom - 4.5f || ceilY - 4.5f > top) continue;

            int startVine = (int) Math.floor(Math.max(room.minX + 1.0f, left) / 4.8f);
            int endVine = (int) Math.ceil(Math.min(room.maxX - 1.0f, right) / 4.8f);
            for (int i = startVine; i <= endVine; i++) {
                float vx = i * 4.8f + MathUtils.cos(i * 3.7f + rIdx * 1.9f) * 1.25f;
                if (vx < room.minX + 0.8f || vx > room.maxX - 0.8f) continue;

                float length = 1.6f + Math.abs(MathUtils.sin(i * 2.1f + rIdx)) * 2.9f;
                int segments = 5;
                float segH = length / segments;
                for (int s = 0; s < segments; s++) {
                    float sway = MathUtils.sin(time * 1.55f + i * 0.9f + s * 0.45f) * (0.075f * s);
                    float segY = ceilY - (s + 1) * segH;
                    Color base = (s == segments - 1) ? vineTipColor : vineColor;
                    batch.setColor(base.r, base.g, base.b, base.a * vineAlphaScale);
                    batch.draw(whitePixel, vx + sway, segY, 0.11f, segH + 0.03f);

                    // Alternating crimson cave berries & golden glow-berries hanging from vine tips
                    if (s == segments - 1 && (Math.abs(i) % 2 == 0)) {
                        boolean crimson = (Math.abs(i) % 4 == 0);
                        Color berryCol = crimson ? berryCrimson : berryGlow;
                        float glowPulse = crimson ? 0.92f : (0.72f + 0.28f * MathUtils.sin(time * 2.6f + i * 1.3f));
                        batch.setColor(berryCol.r, berryCol.g, berryCol.b, berryCol.a * vineAlphaScale * glowPulse);
                        batch.draw(whitePixel, vx + sway - 0.05f, segY - 0.08f, 0.21f, 0.21f);
                    }
                }
            }
        }
    }

    private void renderSkylightGodRaysBatch(
            SpriteBatch batch, Texture whitePixel,
            List<LushCaveStage.Skylight> skylights,
            float left, float right, float bottom, float top,
            float rayFade
    ) {
        if (skylights == null || skylights.isEmpty()) return;

        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
        for (int i = 0; i < skylights.size(); i++) {
            LushCaveStage.Skylight ray = skylights.get(i);
            float minX = Math.min(ray.topX, ray.topX + ray.slant);
            float maxX = Math.max(ray.topX + ray.width, ray.topX + ray.slant + ray.width * 1.7f);
            if (maxX < left || minX > right || ray.topY < bottom || ray.bottomY > top) continue;

            float pulse = (0.085f + 0.028f * MathUtils.sin(time * 0.95f + i * 1.4f)) * rayFade * ray.intensity;
            tmpColor.set(1.00f, 0.88f, 0.52f, MathUtils.clamp(pulse * 1.35f, 0f, 0.22f));
            tmpColor2.set(0.95f, 0.74f, 0.36f, 0.0f);

            float x1 = ray.topX;
            float x2 = ray.topX + ray.width;
            float x3 = ray.topX + ray.slant + ray.width * 1.65f;
            float x4 = ray.topX + ray.slant;

            drawSlantedGradientQuad(batch, whitePixel, x4, ray.bottomY, x3, ray.bottomY, x2, ray.topY, x1, ray.topY, tmpColor2, tmpColor);

            // Narrower brighter golden-honey inner sunbeam core for crisp cenote depth
            float coreInset = ray.width * 0.26f;
            tmpColor.set(1.00f, 0.96f, 0.78f, MathUtils.clamp(pulse * 0.90f, 0f, 0.15f));
            drawSlantedGradientQuad(
                    batch, whitePixel,
                    x4 + coreInset, ray.bottomY,
                    x3 - coreInset, ray.bottomY,
                    x2 - coreInset, ray.topY,
                    x1 + coreInset, ray.topY,
                    tmpColor2, tmpColor
            );
        }
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
    }

    private void drawVerticalGradientQuad(SpriteBatch batch, Texture whitePixel,
                                          float x0, float x1, float y0, float y1,
                                          Color bottomCol, Color topCol) {
        drawSlantedGradientQuad(batch, whitePixel, x0, y0, x1, y0, x1, y1, x0, y1, bottomCol, topCol);
    }

    private void drawSlantedGradientQuad(SpriteBatch batch, Texture whitePixel,
                                         float bx1, float by1, float bx2, float by2,
                                         float tx2, float ty2, float tx1, float ty1,
                                         Color bottomCol, Color topCol) {
        float cBot = bottomCol.toFloatBits();
        float cTop = topCol.toFloatBits();

        quadVerts[0] = bx1; quadVerts[1] = by1; quadVerts[2] = cBot; quadVerts[3] = 0f; quadVerts[4] = 1f;
        quadVerts[5] = tx1; quadVerts[6] = ty1; quadVerts[7] = cTop; quadVerts[8] = 0f; quadVerts[9] = 0f;
        quadVerts[10] = tx2; quadVerts[11] = ty2; quadVerts[12] = cTop; quadVerts[13] = 1f; quadVerts[14] = 0f;
        quadVerts[15] = bx2; quadVerts[16] = by2; quadVerts[17] = cBot; quadVerts[18] = 1f; quadVerts[19] = 1f;

        batch.draw(whitePixel, quadVerts, 0, 20);
    }

    private void computeBackdropTint(Color out, float bossBlend, float plungeBlend, float alpha) {
        // Continuous biomeBlend: sunlit Lush (0.0) -> cool twilight Crystal indigo (1.0)
        float effectiveCool = MathUtils.clamp(Math.max(bossBlend, biomeBlend * 0.85f), 0f, 1f);
        float r = MathUtils.lerp(1.00f, 0.42f, effectiveCool);
        float g = MathUtils.lerp(1.00f, 0.48f, effectiveCool);
        float b = MathUtils.lerp(1.00f, 0.76f, effectiveCool);

        r = MathUtils.lerp(r, 1.00f, plungeBlend);
        g = MathUtils.lerp(g, 0.46f, plungeBlend);
        b = MathUtils.lerp(b, 0.24f, plungeBlend);

        out.set(MathUtils.clamp(r, 0f, 1f), MathUtils.clamp(g, 0f, 1f), MathUtils.clamp(b, 0f, 1f), alpha);
    }

    private void computeMistTint(Color out, float bossBlend, float plungeBlend, float baseAlpha) {
        // Warm golden-honey sunlit dust haze -> cool sapphire-violet crystal mist -> volcanic ember heat haze
        float effectiveCool = MathUtils.clamp(Math.max(bossBlend, biomeBlend * 0.85f), 0f, 1f);
        float r = MathUtils.lerp(1.00f, 0.42f, effectiveCool);
        float g = MathUtils.lerp(0.84f, 0.58f, effectiveCool);
        float b = MathUtils.lerp(0.52f, 0.92f, effectiveCool);

        r = MathUtils.lerp(r, 1.00f, plungeBlend);
        g = MathUtils.lerp(g, 0.46f, plungeBlend);
        b = MathUtils.lerp(b, 0.20f, plungeBlend);

        out.set(r, g, b, baseAlpha);
    }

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

        if (volcanicTheme) {
            float heatPulse = 0.5f + 0.5f * MathUtils.sin(time * 3.2f);
            batch.setColor(0.95f, 0.22f, 0.06f, 0.14f + 0.06f * heatPulse);
            batch.draw(blockTexture, arenaBounds.x, botY, arenaBounds.width, 5.2f);
        }
        int startCrys = (int) Math.floor(left / 14.0f) - 1;
        int endCrys = (int) Math.ceil(right / 14.0f) + 1;
        Texture darkCrysA = (!volcanicTheme) ? ReflectionTileSheets.decalCrystalDarkA : null;
        Texture darkCrysB = (!volcanicTheme) ? ReflectionTileSheets.decalCrystalDarkB : null;
        for (int i = startCrys; i <= endCrys; i++) {
            float cx = i * 14.0f + MathUtils.sin(i * 4.3f) * 2.5f;
            if (cx < arenaBounds.x + 2.0f || cx > arenaBounds.x + arenaBounds.width - 2.0f) continue;
            float cy = botY + 1.4f + Math.abs(MathUtils.cos(i * 2.7f)) * 1.6f;
            float pulse = 0.85f + 0.15f * MathUtils.sin(time * 2.2f + i * 1.3f);

            if (volcanicTheme) {
                batch.setColor(1.0f, 0.26f, 0.06f, 0.20f * pulse);
                batch.draw(blockTexture, cx - 1.2f, cy - 0.5f, 2.8f, 3.2f);
                batch.setColor(1.0f, 0.45f, 0.12f, 0.86f * pulse);
                batch.draw(blockTexture, cx, cy, 0.34f, 1.45f);
                batch.draw(blockTexture, cx + 0.40f, cy, 0.24f, 0.95f);
                batch.draw(blockTexture, cx - 0.28f, cy, 0.22f, 0.74f);
            } else if (darkCrysA != null && darkCrysB != null) {
                batch.setColor(bossCrystalGlow.r, bossCrystalGlow.g, bossCrystalGlow.b, bossCrystalGlow.a * pulse);
                batch.draw(blockTexture, cx - 1.1f, cy - 0.4f, 2.5f, 2.6f);
                // Recessed darker crystal cluster embedded into background wall
                batch.setColor(
                        StageDecorHelper.RECESSED_BG_CRYSTAL.r,
                        StageDecorHelper.RECESSED_BG_CRYSTAL.g,
                        StageDecorHelper.RECESSED_BG_CRYSTAL.b,
                        StageDecorHelper.RECESSED_BG_CRYSTAL.a * pulse
                );
                batch.draw(darkCrysB, cx - 0.55f, cy, 1.05f, 1.55f);
                batch.setColor(
                        StageDecorHelper.OBSIDIAN_CORE.r,
                        StageDecorHelper.OBSIDIAN_CORE.g,
                        StageDecorHelper.OBSIDIAN_CORE.b,
                        0.72f * pulse
                );
                batch.draw(darkCrysA, cx - 0.10f, cy, 0.85f, 1.20f);
            } else {
                batch.setColor(bossCrystalGlow.r, bossCrystalGlow.g, bossCrystalGlow.b, bossCrystalGlow.a * pulse);
                batch.draw(blockTexture, cx - 1.2f, cy - 0.5f, 2.8f, 3.2f);
                batch.setColor(bossCrystalCore.r, bossCrystalCore.g, bossCrystalCore.b, bossCrystalCore.a * pulse);
                batch.draw(blockTexture, cx, cy, 0.34f, 1.45f);
                batch.draw(blockTexture, cx + 0.40f, cy, 0.24f, 0.95f);
                batch.draw(blockTexture, cx - 0.28f, cy, 0.22f, 0.74f);
            }
        }

        batch.setColor(Color.WHITE);
    }

    public void dispose() {
        if (shapeRenderer != null) {
            shapeRenderer.dispose();
            shapeRenderer = null;
        }
    }
}
