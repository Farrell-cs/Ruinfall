package com.Ruinfall.frontend.visuals;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Array;

/**
 * Purely programmatic pixel-art textures and real animated Strawberry sprites for
 * Stage 2 (Obsidian Descent), generated via LibGDX {@link Pixmap} with Nearest filtering.
 *
 * <p>Delivers a 3-zone seamless visual progression:
 * <ul>
 *   <li>{@code volcanicBlend = 0.0} (R1-R2): Lush Caves emerald-slate continuation</li>
 *   <li>{@code volcanicBlend = 0.5} (R3-R4): Deep twilight purple-slate fractured basalt</li>
 *   <li>{@code volcanicBlend = 1.0} (R5-R6): Dusty-purple &amp; glowing volcanic lavafall cavern</li>
 * </ul>
 *
 * <p>100% headless-safe when {@code Gdx.graphics == null} or {@code Gdx.files == null},
 * and allocates zero per-frame objects inside {@link #renderBackground} and {@link #renderForeground}.
 */
public final class ObsidianDescentTextures {

    private static boolean loaded = false;

    // 320x180 pixel-art parallax layers (Nearest-filtered, Repeat-X)
    public static Texture bgObsidianFar;
    public static Texture bgObsidianMid;
    public static Texture fxVolcanicHaze;

    // Biome-transition props & structural decals (Pixmap, Nearest-filtered)
    public static Texture hangingMossStrip;       // 16x16 lush emerald moss strips & vines
    public static Texture obsidianCracksOverlay;  // 24x24 glowing amber-orange magma fissures
    public static Texture ironChainLink;          // 8x16 Repeat-Y dark-steel hanging chain
    public static Texture ruinedArchBg;           // 48x40 silhouetted ruined stone archway
    public static Texture lavaVent;               // 20x14 bubbling mini volcanic vent cone
    public static Texture basaltStalactiteCeiling;// 24x14 Repeat-X jagged dark basalt teeth

    // Internal helper textures (self-contained, no external dependency required)
    private static Texture whitePixel;
    private static Texture vignetteTex;

    // Animated Strawberry sprite frames (loaded from misc/strawberry/normal*.png or Pixmap fallback)
    private static Texture[] strawberryTextures;
    private static Animation<TextureRegion> strawberryAnimation;

    // Pre-allocated scratch colors for zero-GC render passes
    private static final Color tmpColor = new Color();
    private static final Color tmpColor2 = new Color();
    private static final Color prevBatchColor = new Color();

    // 4x4 Bayer matrix for crisp pixel-art ordered dithering (0..15)
    private static final int[][] BAYER4 = {
            {0,  8,  2, 10},
            {12, 4, 14,  6},
            {3, 11,  1,  9},
            {15, 7, 13,  5}
    };

    private ObsidianDescentTextures() {}

    public static boolean isLoaded() {
        return loaded;
    }

    public static void ensureLoaded() {
        if (loaded) return;
        if (Gdx.graphics == null || Gdx.gl == null) {
            return;
        }
        loaded = true;

        whitePixel = buildWhitePixel();
        vignetteTex = buildVignetteTexture();

        bgObsidianFar = buildBgObsidianFar();
        bgObsidianMid = buildBgObsidianMid();
        fxVolcanicHaze = buildFxVolcanicHaze();

        hangingMossStrip = buildHangingMossStrip();
        obsidianCracksOverlay = buildObsidianCracksOverlay();
        ironChainLink = buildIronChainLink();
        ruinedArchBg = buildRuinedArchBg();
        lavaVent = buildLavaVent();
        basaltStalactiteCeiling = buildBasaltStalactiteCeiling();

        loadStrawberryAnimation();
    }

    /**
     * Returns the animated Strawberry {@link TextureRegion} for the given world time,
     * or {@code null} when running headlessly ({@code Gdx.graphics == null}).
     */
    public static TextureRegion getStrawberryFrame(float time) {
        ensureLoaded();
        if (strawberryAnimation == null) {
            return null;
        }
        return strawberryAnimation.getKeyFrame(Math.max(0f, time), true);
    }

    /**
     * Renders the 3-zone seamless biome parallax backdrop:
     * Lush Caves ({@code volcanicBlend = 0.0}) -> Twilight Basalt ({@code 0.5}) -> Volcanic Cavern ({@code 1.0}).
     * Zero per-frame allocations.
     */
    public static void renderBackground(SpriteBatch batch, OrthographicCamera camera, float volcanicBlend, float time) {
        if (batch == null || camera == null) return;
        ensureLoaded();
        if (!loaded) return;

        float blend = MathUtils.clamp(volcanicBlend, 0f, 1f);
        float camX = camera.position.x;
        float camY = camera.position.y;
        float viewW = camera.viewportWidth;
        float viewH = camera.viewportHeight;
        float left = camX - viewW * 0.56f;
        float right = camX + viewW * 0.56f;
        float bottom = camY - viewH * 0.56f;
        float top = camY + viewH * 0.56f;

        prevBatchColor.set(batch.getColor());

        // Zone 1: Lush Caves continuation (R1-R2, fades out smoothly through R3)
        float lushWeight = MathUtils.clamp(1f - blend * 1.45f, 0f, 1f);
        if (lushWeight > 0.01f) {
            LushCaveParallaxTextures.ensureLoaded();
            // Cool slate shift as we descend out of the sunlit cenote
            float coolShift = MathUtils.clamp(blend * 1.5f, 0f, 1f);
            float rTint = MathUtils.lerp(0.76f, 0.42f, coolShift);
            float gTint = MathUtils.lerp(0.84f, 0.48f, coolShift);
            float bTint = MathUtils.lerp(0.90f, 0.64f, coolShift);

            if (LushCaveParallaxTextures.bg0 != null) {
                batch.setColor(rTint, gTint, bTint, lushWeight);
                drawParallaxLayer(batch, LushCaveParallaxTextures.bg0, camX, camY, left, right, bottom, top,
                        viewW * 1.25f, viewH * 1.45f, 0.02f, 0.02f, 0f, 0f, false);
            }
            if (LushCaveParallaxTextures.bg1 != null) {
                batch.setColor(rTint * 0.94f, gTint * 0.94f, bTint * 0.96f, lushWeight);
                drawParallaxLayer(batch, LushCaveParallaxTextures.bg1, camX, camY, left, right, bottom, top,
                        viewW * 1.18f, viewH * 1.38f, 0.10f, 0.10f, 0f, 0f, false);
            }
            if (LushCaveParallaxTextures.bg2 != null) {
                batch.setColor(rTint * 0.98f, gTint * 0.98f, bTint, lushWeight);
                drawParallaxLayer(batch, LushCaveParallaxTextures.bg2, camX, camY, left, right, bottom, top,
                        viewW * 1.18f, viewH * 1.38f, 0.20f, 0.20f, 0f, 0f, false);
            }
        }

        // Zone 2 & 3: Obsidian Descent cavern vaults, ruined arches & distant lavafalls
        float obsidianWeight = MathUtils.clamp(blend * 1.35f, 0f, 1f);
        if (obsidianWeight > 0.01f) {
            // Smoothly transition tint from cool twilight purple-slate (blend ~0.5) to warm dusty-purple/volcanic (1.0)
            float volcWarmth = MathUtils.clamp((blend - 0.35f) / 0.65f, 0f, 1f);
            float farR = MathUtils.lerp(0.68f, 1.00f, volcWarmth);
            float farG = MathUtils.lerp(0.74f, 0.94f, volcWarmth);
            float farB = MathUtils.lerp(1.00f, 0.96f, volcWarmth);

            batch.setColor(farR, farG, farB, obsidianWeight);
            drawParallaxLayer(batch, bgObsidianFar, camX, camY, left, right, bottom, top,
                    viewW * 1.24f, viewH * 1.42f, 0.04f, 0.03f, 0f, 0f, false);

            // Drifting smoky volcanic haze between far vault and mid arches
            if (volcWarmth > 0.05f) {
                batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
                batch.setColor(0.92f, 0.42f, 0.20f, 0.14f * obsidianWeight * volcWarmth);
                drawParallaxLayer(batch, fxVolcanicHaze, camX, camY, left, right, bottom, top,
                        viewW * 1.15f, viewH * 1.15f, 0.22f, 0.20f, time * 0.38f, -time * 0.14f, true);
                batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
            }

            float midR = MathUtils.lerp(0.76f, 1.00f, volcWarmth);
            float midG = MathUtils.lerp(0.80f, 0.95f, volcWarmth);
            float midB = MathUtils.lerp(1.00f, 0.96f, volcWarmth);
            batch.setColor(midR, midG, midB, obsidianWeight);
            drawParallaxLayer(batch, bgObsidianMid, camX, camY, left, right, bottom, top,
                    viewW * 1.18f, viewH * 1.38f, 0.14f, 0.12f, 0f, 0f, false);
        }

        // Subtle lower caldera warmth in deep volcanic rooms (R4-R6) kept well below foreground contrast
        float calderaGlow = MathUtils.clamp((blend - 0.45f) / 0.55f, 0f, 1f);
        if (calderaGlow > 0.02f && whitePixel != null) {
            float pulse = 0.88f + 0.12f * MathUtils.sin(time * 2.4f);
            batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
            tmpColor.set(0.95f, 0.32f, 0.08f, 0.18f * calderaGlow * pulse);
            tmpColor2.set(0.55f, 0.14f, 0.24f, 0.0f);
            drawVerticalGradientQuad(batch, whitePixel, left, right, bottom, bottom + viewH * 0.45f, tmpColor, tmpColor2);
            batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        }

        batch.setColor(prevBatchColor);
    }

    /**
     * Renders foreground atmospheric polish: subtle drifting volcanic haze, warm lower caldera glow,
     * and soft screen-edge vignette so foreground obsidian, gold grapple rings, cyan crystals, and
     * player trail pop crisply. Zero per-frame allocations.
     */
    public static void renderForeground(SpriteBatch batch, OrthographicCamera camera, float volcanicBlend, float time) {
        if (batch == null || camera == null) return;
        ensureLoaded();
        if (!loaded) return;

        float blend = MathUtils.clamp(volcanicBlend, 0f, 1f);
        float camX = camera.position.x;
        float camY = camera.position.y;
        float viewW = camera.viewportWidth;
        float viewH = camera.viewportHeight;
        float left = camX - viewW * 0.56f;
        float right = camX + viewW * 0.56f;
        float bottom = camY - viewH * 0.56f;
        float top = camY + viewH * 0.56f;

        prevBatchColor.set(batch.getColor());

        // 1. Subtle drifting mist/volcanic haze (0.45 parallax, kept low-alpha for crisp figure-ground)
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
        float hazeR = MathUtils.lerp(0.32f, 0.96f, blend);
        float hazeG = MathUtils.lerp(0.86f, 0.42f, blend);
        float hazeB = MathUtils.lerp(0.76f, 0.16f, blend);
        batch.setColor(hazeR, hazeG, hazeB, 0.08f + 0.08f * blend);
        drawParallaxLayer(batch, fxVolcanicHaze, camX, camY, left, right, bottom, top,
                viewW * 1.15f, viewH * 1.15f, 0.45f, 0.42f, time * 0.95f, -time * 0.30f, true);

        // 2. Warm lower caldera glow in R4-R6
        float calderaGlow = MathUtils.clamp((blend - 0.40f) / 0.60f, 0f, 1f);
        if (calderaGlow > 0.02f && whitePixel != null) {
            float pulse = 0.86f + 0.14f * MathUtils.sin(time * 3.0f);
            tmpColor.set(1.0f, 0.36f, 0.08f, 0.20f * calderaGlow * pulse);
            tmpColor2.set(1.0f, 0.18f, 0.04f, 0.0f);
            drawVerticalGradientQuad(batch, whitePixel, left, right, bottom, bottom + viewH * 0.38f, tmpColor, tmpColor2);
        }
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        // 3. Soft edge vignette
        if (vignetteTex != null) {
            float vigAlpha = MathUtils.clamp(0.42f + 0.18f * blend, 0f, 0.72f);
            batch.setColor(
                    1.0f,
                    MathUtils.lerp(1.0f, 0.84f, blend),
                    MathUtils.lerp(1.0f, 0.80f, blend),
                    vigAlpha
            );
            batch.draw(vignetteTex, camX - viewW * 0.52f, camY - viewH * 0.52f, viewW * 1.04f, viewH * 1.04f);
        }

        batch.setColor(prevBatchColor);
    }

    public static void dispose() {
        if (!loaded) return;
        loaded = false;

        Texture[] all = {
                bgObsidianFar, bgObsidianMid, fxVolcanicHaze,
                hangingMossStrip, obsidianCracksOverlay, ironChainLink,
                ruinedArchBg, lavaVent, basaltStalactiteCeiling,
                whitePixel, vignetteTex
        };
        for (Texture t : all) {
            if (t != null) t.dispose();
        }
        if (strawberryTextures != null) {
            for (Texture t : strawberryTextures) {
                if (t != null) t.dispose();
            }
            strawberryTextures = null;
        }
        strawberryAnimation = null;

        bgObsidianFar = bgObsidianMid = fxVolcanicHaze = null;
        hangingMossStrip = obsidianCracksOverlay = ironChainLink = null;
        ruinedArchBg = lavaVent = basaltStalactiteCeiling = null;
        whitePixel = vignetteTex = null;
    }

    // -------------------------------------------------------------------------
    // Parallax & Quad Helpers (zero-allocation)
    // -------------------------------------------------------------------------

    private static void drawParallaxLayer(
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
            float maxOffset = Math.max(0.2f, (tileH - (top - bottom)) * 0.48f);
            float vertOffset = MathUtils.clamp(-(camY - 4.0f) * scrollY, -maxOffset, maxOffset);
            float py = camY - tileH * 0.5f + vertOffset;
            for (int ix = startX; ix <= endX; ix++) {
                float px = anchorX + ix * tileW;
                if (px + tileW < left || px > right) continue;
                batch.draw(tex, px, py, tileW, tileH);
            }
        }
    }

    private static void drawVerticalGradientQuad(
            SpriteBatch batch, Texture whiteTex,
            float x0, float x1, float y0, float y1,
            Color bottomCol, Color topCol
    ) {
        // Slice into 8 horizontal strips using SpriteBatch.draw to avoid raw vertex array allocations
        final int slices = 8;
        float stepY = (y1 - y0) / slices;
        float w = x1 - x0;
        for (int i = 0; i < slices; i++) {
            float t = (i + 0.5f) / slices;
            tmpColor2.set(bottomCol).lerp(topCol, t);
            batch.setColor(tmpColor2);
            batch.draw(whiteTex, x0, y0 + i * stepY, w, stepY + 0.02f);
        }
    }

    // -------------------------------------------------------------------------
    // 1. BG_OBSIDIAN_FAR: Dark Dusty-Purple Cavern Vaults + Distant Lavafalls (320x180)
    // -------------------------------------------------------------------------
    private static Texture buildBgObsidianFar() {
        final int w = 320;
        final int h = 180;
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);

        Color[] stops = {
                Color.valueOf("120d1b"), // y = 0   deep twilight ceiling
                Color.valueOf("1c1428"), // dark dusty-purple upper vault
                Color.valueOf("291b34"), // muted plum-slate cavern air
                Color.valueOf("3b202d"), // warm smoky plum-amber transition
                Color.valueOf("502221"), // smoky crimson-umber lower haze
                Color.valueOf("662719")  // y = 179 distant caldera amber-crimson glow
        };
        Color ceilingVault = Color.valueOf("0c0813");
        Color lavaGlowAura = Color.valueOf("7c2d16");
        Color lavaStream = Color.valueOf("cc5218");
        Color lavaCore = Color.valueOf("f28a2e");
        Color tmp = new Color();

        // Two distant vertical lavafalls at x=188 and x=276
        final int fall1X = 188;
        final int fall2X = 276;

        for (int y = 0; y < h; y++) {
            float ty = y / (float) (h - 1);
            for (int x = 0; x < w; x++) {
                float tx = x / (float) w;
                float bayer = (BAYER4[y & 3][x & 3] + 0.5f) / 16f;

                float scaled = MathUtils.clamp(ty * (stops.length - 1), 0f, stops.length - 1.001f);
                int idx = (int) scaled;
                float frac = scaled - idx;
                int pick = (frac > bayer && idx < stops.length - 1) ? idx + 1 : idx;
                tmp.set(stops[pick]);

                // Subtle smoky cloud bands
                float wave = MathUtils.sin(tx * MathUtils.PI2 * 2f + ty * 4.2f)
                        + 0.5f * MathUtils.cos(tx * MathUtils.PI2 * 4f - ty * 2.8f);
                if (ty > 0.30f && wave > 0.85f && (wave - 0.85f) * 0.7f > bayer) {
                    tmp.lerp(lavaGlowAura, 0.22f);
                }

                // Distant glowing lavafalls (kept muted in value so foreground pops)
                float d1 = Math.abs(wrappedDelta(x, fall1X, w));
                float d2 = Math.abs(wrappedDelta(x, fall2X, w));
                float wobble1 = 1.6f * MathUtils.sin(y * 0.14f);
                float wobble2 = 1.2f * MathUtils.cos(y * 0.18f + 1.1f);
                float distFall1 = Math.abs(wrappedDelta(x, fall1X + wobble1, w));
                float distFall2 = Math.abs(wrappedDelta(x, fall2X + wobble2, w));

                if (y > 46 && d1 < 18f) {
                    float aura = Math.max(0f, 1f - d1 / 18f);
                    if (aura * 0.8f > bayer * 0.7f) tmp.lerp(lavaGlowAura, 0.45f * aura);
                    if (distFall1 < 2.6f) {
                        tmp.set(distFall1 < 1.1f ? lavaCore : lavaStream);
                    }
                }
                if (y > 68 && d2 < 14f) {
                    float aura = Math.max(0f, 1f - d2 / 14f);
                    if (aura * 0.8f > bayer * 0.7f) tmp.lerp(lavaGlowAura, 0.42f * aura);
                    if (distFall2 < 1.9f) {
                        tmp.set(distFall2 < 0.8f ? lavaCore : lavaStream);
                    }
                }

                // Distant jagged cavern ceiling arch
                float ceilingEdge = 16f
                        + 10f * MathUtils.cos(tx * MathUtils.PI2 * 2f + 0.3f)
                        + 5f * MathUtils.sin(tx * MathUtils.PI2 * 5f);
                if (y < ceilingEdge) {
                    float depth = (ceilingEdge - y) / 4f;
                    if (depth > 1f || depth > bayer) {
                        tmp.set(ceilingVault);
                    }
                }

                pm.setColor(tmp);
                pm.drawPixel(x, y);
            }
        }

        // Subtle distant rising ember specks
        int seed = 7919;
        Color emberWarm = Color.valueOf("e87830");
        Color emberPlum = Color.valueOf("8a4868");
        for (int i = 0; i < 34; i++) {
            seed = seed * 1664525 + 1013904223;
            int sx = ((seed >>> 16) & 0x7fff) % w;
            seed = seed * 1664525 + 1013904223;
            int sy = 34 + (((seed >>> 16) & 0x7fff) % (h - 52));
            pm.setColor((i % 3 == 0) ? emberPlum : emberWarm);
            pm.drawPixel(sx, sy);
        }

        Texture tex = toNearestTexture(pm, true, false);
        pm.dispose();
        return tex;
    }

    // -------------------------------------------------------------------------
    // 2. BG_OBSIDIAN_MID: Vaulted Cavern Ribs + Silhouetted Ruined Arches (320x180)
    // -------------------------------------------------------------------------
    private static Texture buildBgObsidianMid() {
        final int w = 320;
        final int h = 180;
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        pm.setColor(0, 0, 0, 0);
        pm.fill();

        Color silDark = Color.valueOf("150f20");
        Color silMid = Color.valueOf("211730");
        Color silRim = Color.valueOf("322244");
        Color warmBounce = Color.valueOf("4a282c");

        // Vaulted cavern ribs & hanging background stalactites (seamless X)
        for (int x = 0; x < w; x++) {
            float a = (x / (float) w) * MathUtils.PI2;
            float ceil = 22f
                    + 14f * MathUtils.sin(a * 2f + 0.5f)
                    + 8f * MathUtils.cos(a * 5f - 0.8f)
                    + Math.max(0f, MathUtils.sin(a * 14f) * MathUtils.cos(a * 7f)) * 16f;
            int ceilInt = MathUtils.clamp(Math.round(ceil), 8, 72);
            for (int y = 0; y < ceilInt; y++) {
                boolean rim = (y >= ceilInt - 2);
                pm.setColor(rim ? silMid : silDark);
                pm.drawPixel(x, y);
            }

            // Distant silhouetted volcanic ridge along bottom
            float ridge = 152f
                    + 10f * MathUtils.cos(a * 3f + 0.4f)
                    + 5f * MathUtils.sin(a * 7f - 0.3f);
            int ridgeInt = MathUtils.clamp(Math.round(ridge), 132, h - 1);
            for (int y = ridgeInt; y < h; y++) {
                boolean rim = (y <= ridgeInt + 1);
                pm.setColor(rim ? warmBounce : silDark);
                pm.drawPixel(x, y);
            }
        }

        // Two tall cavern vault pillars framing the background
        drawSilhouettePillar(pm, 96, 14, silDark, silMid, silRim);
        drawSilhouettePillar(pm, 248, 12, silDark, silMid, silRim);

        // Silhouetted ruined stone arches sitting on the mid-lower ridge
        drawSilhouetteArch(pm, 204, 114, 34, 42, silDark, silMid, warmBounce);
        drawSilhouetteArch(pm, 242, 122, 26, 34, silDark, silMid, warmBounce);

        // Dimmed recessed obsidian/amethyst crystal clusters embedded into cavern vault pillars
        Color recBody = Color.valueOf("19162c");
        Color recRim = Color.valueOf("322652");
        drawRecessedCrystalSpire(pm, 84, 78, 68, 62, 5, recBody, recRim);
        drawRecessedCrystalSpire(pm, 108, 104, 124, 88, 5, recBody, recRim);
        drawRecessedCrystalSpire(pm, 238, 86, 224, 72, 4, recBody, recRim);
        drawRecessedCrystalSpire(pm, 258, 112, 272, 98, 4, recBody, recRim);

        Texture tex = toNearestTexture(pm, true, false);
        pm.dispose();
        return tex;
    }

    private static void drawRecessedCrystalSpire(Pixmap pm, int bx, int by, int tx, int ty,
                                                 int halfW, Color body, Color rim) {
        int w = pm.getWidth();
        int h = pm.getHeight();
        int steps = Math.max(Math.abs(by - ty), Math.abs(bx - tx)) * 2 + 1;
        for (int i = 0; i <= steps; i++) {
            float t = i / (float) steps;
            float cx = MathUtils.lerp(bx, tx, t);
            float cy = MathUtils.lerp(by, ty, t);
            int curW = Math.max(0, Math.round(halfW * (1f - t * 0.92f)));
            int py = Math.round(cy);
            if (py < 0 || py >= h) continue;
            for (int dx = -curW; dx <= curW; dx++) {
                int px = ((Math.round(cx) + dx) % w + w) % w;
                pm.setColor(dx == -curW ? rim : body);
                pm.drawPixel(px, py);
            }
        }
    }

    private static void drawSilhouettePillar(Pixmap pm, int cx, int halfW, Color dark, Color mid, Color rim) {
        int w = pm.getWidth();
        int h = pm.getHeight();
        for (int y = 0; y < h; y++) {
            float pinch = 1f - 0.25f * MathUtils.sin((y / (float) h) * MathUtils.PI);
            int curHalf = Math.max(4, Math.round(halfW * pinch));
            for (int dx = -curHalf; dx <= curHalf; dx++) {
                int px = ((cx + dx) % w + w) % w;
                Color c = (dx == -curHalf || dx == curHalf) ? rim : ((Math.abs(dx) > curHalf - 3) ? mid : dark);
                pm.setColor(c);
                pm.drawPixel(px, y);
            }
        }
    }

    private static void drawSilhouetteArch(Pixmap pm, int x0, int y0, int archW, int archH,
                                           Color dark, Color mid, Color warmRim) {
        int w = pm.getWidth();
        int h = pm.getHeight();
        int pillarW = Math.max(4, archW / 5);
        int lintelH = Math.max(5, archH / 5);
        for (int dy = 0; dy < archH; dy++) {
            int py = y0 + dy;
            if (py < 0 || py >= h) continue;
            for (int dx = 0; dx < archW; dx++) {
                int px = ((x0 + dx) % w + w) % w;
                boolean inLeftPillar = dx < pillarW;
                boolean inRightPillar = dx >= archW - pillarW;
                boolean inLintel = dy < lintelH && (dx > 1 && dx < archW - 2);
                // Broken stone notch on top
                if (dy == 0 && ((dx / 3) % 2 == 1)) continue;
                if (!inLeftPillar && !inRightPillar && !inLintel) continue;

                boolean isEdge = dx == 0 || dx == archW - 1 || dy == 0
                        || (inLeftPillar && dx == pillarW - 1)
                        || (inRightPillar && dx == archW - pillarW);
                pm.setColor(isEdge ? (dy > archH / 2 ? warmRim : mid) : dark);
                pm.drawPixel(px, py);
            }
        }
    }

    // -------------------------------------------------------------------------
    // 3. FX_VOLCANIC_HAZE: Soft Smoky Mist & Ember Wisps (320x180, Repeat-X/Y)
    // -------------------------------------------------------------------------
    private static Texture buildFxVolcanicHaze() {
        final int w = 320;
        final int h = 180;
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        Color tmp = new Color(1f, 1f, 1f, 0f);

        for (int y = 0; y < h; y++) {
            float ty = y / (float) h;
            for (int x = 0; x < w; x++) {
                float tx = x / (float) w;
                float n = MathUtils.sin(tx * MathUtils.PI2 * 2f + ty * MathUtils.PI2 * 1f)
                        + 0.6f * MathUtils.cos(tx * MathUtils.PI2 * 3f - ty * MathUtils.PI2 * 2f)
                        + 0.4f * MathUtils.sin(tx * MathUtils.PI2 * 5f + ty * MathUtils.PI2 * 3f);
                float norm = MathUtils.clamp((n + 0.4f) / 2.4f, 0f, 1f);
                float alpha = norm * norm * 0.34f;
                tmp.set(1f, 1f, 1f, alpha);
                pm.setColor(tmp);
                pm.drawPixel(x, y);
            }
        }

        Texture tex = toNearestTexture(pm, true, true);
        pm.dispose();
        return tex;
    }

    // -------------------------------------------------------------------------
    // 4. Biome-Transition Props & Structural Decals (Pixmap, Nearest)
    // -------------------------------------------------------------------------

    private static Texture buildHangingMossStrip() {
        final int w = 16;
        final int h = 16;
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        pm.setColor(0, 0, 0, 0);
        pm.fill();

        Color dark = Color.valueOf("123822");
        Color mid = Color.valueOf("24783c");
        Color bright = Color.valueOf("4ec458");
        Color tip = Color.valueOf("92f07a");

        int[] lengths = {6, 11, 8, 4, 13, 9, 5, 10, 14, 7, 4, 11, 8, 12, 6, 5};
        for (int x = 0; x < w; x++) {
            int len = lengths[x];
            for (int y = 0; y < len; y++) {
                Color c;
                if (y == len - 1 && len >= 9) c = tip;
                else if (y >= len - 3) c = bright;
                else if (y >= 2) c = mid;
                else c = dark;
                pm.setColor(c);
                pm.drawPixel(x, y);
            }
        }

        Texture tex = toNearestTexture(pm, false, false);
        pm.dispose();
        return tex;
    }

    private static Texture buildObsidianCracksOverlay() {
        final int w = 24;
        final int h = 24;
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        pm.setColor(0, 0, 0, 0);
        pm.fill();

        Color crust = Color.valueOf("6e1608");
        Color magma = Color.valueOf("d8420c");
        Color bright = Color.valueOf("ff881a");
        Color core = Color.valueOf("ffd458");

        // Seamless organic magma crack veins across 24x24 tile
        int[][] crackPts = {
                {2, 0}, {3, 2}, {5, 4}, {7, 6}, {10, 7}, {12, 9}, {13, 12}, {16, 14}, {19, 15}, {21, 18}, {22, 21}, {23, 23},
                {12, 9}, {14, 7}, {17, 5}, {19, 3}, {21, 1},
                {7, 6}, {5, 9}, {4, 12}, {2, 15}, {1, 18},
                {13, 12}, {11, 15}, {9, 18}, {8, 21}, {6, 23}
        };

        // First pass: warm crust glow around crack
        for (int[] p : crackPts) {
            drawWrappedPixel(pm, p[0] - 1, p[1], crust);
            drawWrappedPixel(pm, p[0] + 1, p[1], crust);
            drawWrappedPixel(pm, p[0], p[1] - 1, crust);
            drawWrappedPixel(pm, p[0], p[1] + 1, crust);
        }
        // Second pass: magma + bright amber core
        for (int i = 0; i < crackPts.length; i++) {
            int[] p = crackPts[i];
            drawWrappedPixel(pm, p[0], p[1], (i % 3 == 0) ? core : ((i % 2 == 0) ? bright : magma));
        }

        Texture tex = toNearestTexture(pm, true, true);
        pm.dispose();
        return tex;
    }

    private static Texture buildIronChainLink() {
        final int w = 8;
        final int h = 16;
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        pm.setColor(0, 0, 0, 0);
        pm.fill();

        Color outline = Color.valueOf("121620");
        Color steelDark = Color.valueOf("2c3446");
        Color steelMid = Color.valueOf("4e5a74");
        Color steelHi = Color.valueOf("8292b0");

        // Alternating vertical chain links (repeating cleanly every 16px)
        // Outer link (y = 0..9)
        for (int y = 0; y <= 9; y++) {
            boolean cap = (y == 0 || y == 9);
            for (int x = 1; x <= 6; x++) {
                if (cap && (x == 1 || x == 6)) continue;
                if (!cap && x > 2 && x < 5) continue;
                boolean isEdge = (x == 1 || x == 6 || cap);
                Color c = isEdge ? outline : (x == 2 ? steelHi : steelMid);
                pm.setColor(c);
                pm.drawPixel(x, y);
            }
        }
        // Inner vertical link connecting top & bottom (y = 6..15)
        for (int y = 6; y <= 15; y++) {
            pm.setColor(outline);
            pm.drawPixel(3, y);
            pm.drawPixel(4, y);
            if (y > 6 && y < 15) {
                pm.setColor(y % 2 == 0 ? steelHi : steelDark);
                pm.drawPixel(3, y);
                pm.setColor(steelMid);
                pm.drawPixel(4, y);
            }
        }

        Texture tex = toNearestTexture(pm, false, true);
        pm.dispose();
        return tex;
    }

    private static Texture buildRuinedArchBg() {
        final int w = 48;
        final int h = 40;
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        pm.setColor(0, 0, 0, 0);
        pm.fill();

        Color dark = Color.valueOf("161022");
        Color mid = Color.valueOf("261c38");
        Color rim = Color.valueOf("3c2b4e");
        Color warmRim = Color.valueOf("5a2e30");

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                boolean leftPillar = (x >= 4 && x <= 12 && y >= 6);
                boolean rightPillar = (x >= 35 && x <= 43 && y >= 8);
                boolean lintel = (x >= 3 && x <= 44 && y >= 3 && y <= 11);
                // Broken stone gaps at top
                if (y <= 5 && ((x >= 18 && x <= 23) || (x >= 32 && x <= 34))) continue;
                // Arch curve cutout under lintel
                if (y >= 9 && y <= 14 && x > 12 && x < 35) {
                    int distCenter = Math.abs(x - 23);
                    if (y - 9 > (11 - distCenter) / 3) continue;
                }
                if (!leftPillar && !rightPillar && !lintel) continue;

                boolean edge = (x == 4 || x == 12 || x == 35 || x == 43 || y == 3 || y == 11 || y == h - 1);
                boolean stoneLine = (y % 6 == 0) || ((x + (y / 6) * 4) % 9 == 0);
                Color c = edge ? (y > 22 ? warmRim : rim) : (stoneLine ? dark : mid);
                pm.setColor(c);
                pm.drawPixel(x, y);
            }
        }

        Texture tex = toNearestTexture(pm, false, false);
        pm.dispose();
        return tex;
    }

    private static Texture buildLavaVent() {
        final int w = 20;
        final int h = 14;
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        pm.setColor(0, 0, 0, 0);
        pm.fill();

        Color crustDark = Color.valueOf("140e18");
        Color crustMid = Color.valueOf("2a1820");
        Color heatedRim = Color.valueOf("782210");
        Color magma = Color.valueOf("e84a10");
        Color lavaBright = Color.valueOf("ffa224");
        Color lavaCore = Color.valueOf("fff078");

        // Volcano cone body (y = 5..13)
        for (int y = 5; y < h; y++) {
            float t = (y - 5) / 8f;
            int half = Math.round(4f + t * 5.5f);
            int cx = 10;
            for (int x = cx - half; x <= cx + half; x++) {
                if (x < 0 || x >= w) continue;
                if (y == 5 && Math.abs(x - cx) <= 2) {
                    pm.setColor(Math.abs(x - cx) <= 1 ? lavaCore : lavaBright);
                } else if (y == 6 && Math.abs(x - cx) <= 3) {
                    pm.setColor(magma);
                } else if (Math.abs(x - cx) == half || y == 6) {
                    pm.setColor(y <= 8 ? heatedRim : crustMid);
                } else {
                    pm.setColor(((x + y) % 5 == 0) ? heatedRim : crustDark);
                }
                pm.drawPixel(x, y);
            }
        }

        // Bubbling lava spatters above crater (y = 0..4)
        pm.setColor(lavaBright);
        pm.drawPixel(8, 3);
        pm.drawPixel(12, 2);
        pm.setColor(lavaCore);
        pm.drawPixel(10, 1);
        pm.drawPixel(10, 4);
        pm.setColor(magma);
        pm.drawPixel(7, 4);
        pm.drawPixel(13, 4);

        Texture tex = toNearestTexture(pm, false, false);
        pm.dispose();
        return tex;
    }

    private static Texture buildBasaltStalactiteCeiling() {
        final int w = 24;
        final int h = 14;
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        pm.setColor(0, 0, 0, 0);
        pm.fill();

        Color dark = Color.valueOf("0c0f18");
        Color mid = Color.valueOf("181e2e");
        Color rim = Color.valueOf("2c3650");

        int[] toothH = {6, 10, 13, 9, 5, 4, 8, 12, 7, 4, 9, 14, 10, 6, 4, 7, 11, 8, 5, 3, 7, 11, 9, 5};
        for (int x = 0; x < w; x++) {
            int len = toothH[x];
            for (int y = 0; y < len; y++) {
                boolean isTip = (y == len - 1);
                boolean isEdge = isTip || (x > 0 && toothH[x - 1] < y) || (x + 1 < w && toothH[x + 1] < y);
                pm.setColor(isTip ? rim : (isEdge ? mid : dark));
                pm.drawPixel(x, y);
            }
        }

        Texture tex = toNearestTexture(pm, true, false);
        pm.dispose();
        return tex;
    }

    // -------------------------------------------------------------------------
    // 5. Real Animated Strawberry Sprites (assets/misc/strawberry/normal*.png)
    // -------------------------------------------------------------------------

    private static void loadStrawberryAnimation() {
        Array<TextureRegion> frames = new Array<>(25);
        Array<Texture> loadedTex = new Array<>(25);

        if (Gdx.files != null) {
            for (int i = 0; i <= 24; i++) {
                String suffix = (i < 10 ? "0" : "") + i;
                FileHandle fh = Gdx.files.internal("misc/strawberry/normal" + suffix + ".png");
                if (!fh.exists()) {
                    fh = Gdx.files.internal("assets/misc/strawberry/normal" + suffix + ".png");
                }
                if (fh.exists()) {
                    Texture tex = new Texture(fh);
                    tex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
                    loadedTex.add(tex);
                    frames.add(new TextureRegion(tex));
                }
            }
        }

        if (frames.size == 0) {
            // Programmatic Pixmap fallback (4-frame 16x16 pixel-art strawberry)
            for (int f = 0; f < 4; f++) {
                Texture fb = buildStrawberryFallbackFrame(f);
                loadedTex.add(fb);
                frames.add(new TextureRegion(fb));
            }
        }

        strawberryTextures = loadedTex.toArray(Texture.class);
        strawberryAnimation = new Animation<>(0.075f, frames, Animation.PlayMode.LOOP);
    }

    private static Texture buildStrawberryFallbackFrame(int frame) {
        final int size = 16;
        Pixmap pm = new Pixmap(size, size, Pixmap.Format.RGBA8888);
        pm.setColor(0, 0, 0, 0);
        pm.fill();

        Color outline = Color.valueOf("2a0812");
        Color redDark = Color.valueOf("b81428");
        Color redBright = Color.valueOf("f02c3c");
        Color seedCol = Color.valueOf("ffd4d8");
        Color leafDark = Color.valueOf("18642c");
        Color leafBright = Color.valueOf("46c858");

        int yOff = (frame == 1) ? -1 : (frame == 3 ? 1 : 0);

        // Berry silhouette
        for (int y = 5; y <= 13; y++) {
            int half = (y <= 7) ? 4 : (y <= 10 ? 3 : (y <= 12 ? 2 : 1));
            for (int x = 8 - half; x <= 8 + half; x++) {
                boolean edge = (x == 8 - half || x == 8 + half || y == 13);
                Color c = edge ? outline : (x < 8 ? redBright : redDark);
                int py = MathUtils.clamp(y + yOff, 0, size - 1);
                pm.setColor(c);
                pm.drawPixel(x, py);
            }
        }
        // Seeds
        pm.setColor(seedCol);
        pm.drawPixel(6, MathUtils.clamp(7 + yOff, 0, size - 1));
        pm.drawPixel(9, MathUtils.clamp(8 + yOff, 0, size - 1));
        pm.drawPixel(7, MathUtils.clamp(10 + yOff, 0, size - 1));

        // Leaf crown
        for (int x = 5; x <= 11; x++) {
            int py = MathUtils.clamp(4 + yOff, 0, size - 1);
            pm.setColor((x == 5 || x == 11) ? leafDark : leafBright);
            pm.drawPixel(x, py);
        }
        pm.setColor(leafBright);
        pm.drawPixel(8, MathUtils.clamp(3 + yOff, 0, size - 1));

        Texture tex = toNearestTexture(pm, false, false);
        pm.dispose();
        return tex;
    }

    // -------------------------------------------------------------------------
    // Utility Helpers
    // -------------------------------------------------------------------------

    private static Texture buildWhitePixel() {
        Pixmap pm = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pm.setColor(Color.WHITE);
        pm.fill();
        Texture tex = toNearestTexture(pm, false, false);
        pm.dispose();
        return tex;
    }

    private static Texture buildVignetteTexture() {
        final int size = 64;
        Pixmap pm = new Pixmap(size, size, Pixmap.Format.RGBA8888);
        Color tmp = new Color(0f, 0f, 0f, 0f);
        float half = (size - 1) * 0.5f;
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                float dx = (x - half) / half;
                float dy = (y - half) / half;
                float dist = (float) Math.sqrt(dx * dx + dy * dy);
                float alpha = MathUtils.clamp((dist - 0.55f) / 0.72f, 0f, 1f);
                alpha = alpha * alpha * 0.65f;
                tmp.set(0.03f, 0.02f, 0.05f, alpha);
                pm.setColor(tmp);
                pm.drawPixel(x, y);
            }
        }
        Texture tex = new Texture(pm);
        tex.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        tex.setWrap(Texture.TextureWrap.ClampToEdge, Texture.TextureWrap.ClampToEdge);
        pm.dispose();
        return tex;
    }

    private static void drawWrappedPixel(Pixmap pm, int x, int y, Color col) {
        int w = pm.getWidth();
        int h = pm.getHeight();
        int wx = ((x % w) + w) % w;
        int wy = ((y % h) + h) % h;
        pm.setColor(col);
        pm.drawPixel(wx, wy);
    }

    private static float wrappedDelta(float x, float center, int width) {
        float d = x - center;
        float half = width * 0.5f;
        while (d > half) d -= width;
        while (d < -half) d += width;
        return d;
    }

    private static Texture toNearestTexture(Pixmap pm, boolean repeatX, boolean repeatY) {
        Texture tex = new Texture(pm);
        tex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        tex.setWrap(
                repeatX ? Texture.TextureWrap.Repeat : Texture.TextureWrap.ClampToEdge,
                repeatY ? Texture.TextureWrap.Repeat : Texture.TextureWrap.ClampToEdge
        );
        return tex;
    }
}
