package com.Ruinfall.frontend.visuals;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;

/**
 * Purely programmatic pixel-art textures and seamless 3-zone parallax renderer
 * for Stage 2 (Crystal Overgrowth), generated via LibGDX {@link Pixmap} with
 * {@link Texture.TextureFilter#Nearest} filtering.
 *
 * Strictly cool-toned progression (emerald -> teal -> cyan -> deep navy/violet)
 * bridging Stage 1 (Lush Caves) into Stage 3 (Crystal Cavern, #0b0e1e / #1e2542).
 * 100% headless-safe when {@code Gdx.graphics == null || Gdx.gl == null}, and
 * zero per-frame allocations in {@link #renderBackground} and {@link #renderForeground}.
 */
public final class CrystalOvergrowthTextures {

    private static boolean loaded = false;

    // -------------------------------------------------------------------------
    // 320x180 Seamless Cool-Toned Parallax Layers (Nearest, Repeat-X)
    // -------------------------------------------------------------------------
    public static Texture bgGeodeFar;       // 320x180, Repeat-X: deep slate-indigo void, starry glints, crystal spires
    public static Texture bgGeodeMid;       // 320x180, Repeat-X: slate-indigo pillars, crystal arches, shimmering waterfalls
    public static Texture fxCrystalMotes;   // 320x180, Repeat-X/Y: soft drifting cyan/violet refraction dust band

    // -------------------------------------------------------------------------
    // Environmental Props & Decals (Pixmap, Nearest)
    // -------------------------------------------------------------------------
    public static Texture bgCrystalWallTile;        // 24x24, Repeat-X/Y: dark navy-indigo faceted cavern BGTile wall
    public static Texture decalVioletCrystalBig;    // 18x28: glowing faceted amethyst/violet crystal cluster
    public static Texture decalCyanCrystalCluster;  // 22x20: luminous cyan crystal cluster with ice-white specular edges
    public static Texture decalMossWrappedCrystal;  // 20x24: emerald moss & vine roots wrapping a glowing cyan crystal
    public static Texture hangingVineCrystal;       // 12x20: hanging vine with glowing cyan crystal dew-drop tip
    public static Texture crystalAnchorChain;       // 8x16, Repeat-Y: crisp silver-cyan crystalline grapple anchor chain

    // -------------------------------------------------------------------------
    // Animated Collectible Strawberries
    // -------------------------------------------------------------------------
    private static Texture[] strawberryTextures;
    private static Animation<TextureRegion> strawberryAnimation;

    // 4x4 Bayer matrix for crisp pixel-art ordered dithering (0..15)
    private static final int[][] BAYER4 = {
            {0,  8,  2, 10},
            {12, 4, 14,  6},
            {3, 11,  1,  9},
            {15, 7, 13,  5}
    };

    private CrystalOvergrowthTextures() {}

    /**
     * Lazily generates all Stage 2 textures and loads strawberry frames.
     * Safe to call in headless tests (no-ops when {@code Gdx.graphics == null || Gdx.gl == null}).
     */
    public static void ensureLoaded() {
        if (loaded) return;
        if (Gdx.graphics == null || Gdx.gl == null) return;
        loaded = true;

        LushCaveParallaxTextures.ensureLoaded();

        bgGeodeFar = buildBgGeodeFar();
        bgGeodeMid = buildBgGeodeMid();
        fxCrystalMotes = buildFxCrystalMotes();

        bgCrystalWallTile = buildBgCrystalWallTile();
        decalVioletCrystalBig = buildDecalVioletCrystalBig();
        decalCyanCrystalCluster = buildDecalCyanCrystalCluster();
        decalMossWrappedCrystal = buildDecalMossWrappedCrystal();
        hangingVineCrystal = buildHangingVineCrystal();
        crystalAnchorChain = buildCrystalAnchorChain();

        loadStrawberryAnimation();
    }

    public static boolean isLoaded() {
        return loaded;
    }

    /**
     * Returns the current animated strawberry frame for {@code time}, or {@code null} when headless.
     */
    public static TextureRegion getStrawberryFrame(float time) {
        ensureLoaded();
        if (!loaded || strawberryAnimation == null) return null;
        return strawberryAnimation.getKeyFrame(time, true);
    }

    // -------------------------------------------------------------------------
    // Zero-Allocation 3-Zone Background & Foreground Parallax Rendering
    // -------------------------------------------------------------------------

    /**
     * Renders the 3-zone seamless cool-toned parallax background with zero per-frame allocations.
     *
     * @param batch        active SpriteBatch (already begun)
     * @param camera       current world OrthographicCamera
     * @param crystalBlend 0.0 = Zone A (emerald/teal Lush Caves), 0.5 = Zone B (slate-indigo geode),
     *                     1.0 = Zone C (starry deep-indigo Crystal Cavern #0b0e1e/#1e2542)
     * @param time         elapsed stage time in seconds
     */
    public static void renderBackground(SpriteBatch batch, OrthographicCamera camera, float crystalBlend, float time) {
        if (batch == null || camera == null) return;
        ensureLoaded();
        if (!loaded) return;

        float blend = MathUtils.clamp(crystalBlend, 0f, 1f);
        float viewW = camera.viewportWidth * camera.zoom;
        float viewH = camera.viewportHeight * camera.zoom;
        float camX = camera.position.x;
        float camY = camera.position.y;
        float left = camX - viewW * 0.5f;
        float bottom = camY - viewH * 0.5f;

        // Zone A (blend -> 0): cool-tinted emerald/teal Lush Caves parallax
        float lushAlpha = MathUtils.clamp(1f - blend * 1.25f, 0f, 1f);
        if (lushAlpha > 0.005f && LushCaveParallaxTextures.isLoaded()) {
            if (LushCaveParallaxTextures.bg0 != null) {
                // Cool emerald-teal tint suppresses warm amber so Stage 2 stays strictly cool-toned
                batch.setColor(0.24f, 0.58f, 0.62f, lushAlpha);
                drawParallaxLayerX(batch, LushCaveParallaxTextures.bg0, left, bottom, viewW, viewH, camX * 0.05f);
            }
            if (LushCaveParallaxTextures.bg1 != null) {
                batch.setColor(0.36f, 0.72f, 0.76f, lushAlpha * 0.92f);
                drawParallaxLayerX(batch, LushCaveParallaxTextures.bg1, left, bottom, viewW, viewH, camX * 0.14f);
            }
            if (LushCaveParallaxTextures.bg2 != null) {
                batch.setColor(0.32f, 0.78f, 0.68f, lushAlpha * 0.88f);
                drawParallaxLayerX(batch, LushCaveParallaxTextures.bg2, left, bottom, viewW, viewH, camX * 0.28f);
            }
        }

        // Zone B & C (blend -> 0.5 .. 1.0): slate-indigo geode -> starry deep-indigo Crystal Cavern
        float geodeFarAlpha = MathUtils.clamp(0.18f + blend * 0.82f, 0f, 1f);
        if (bgGeodeFar != null && geodeFarAlpha > 0.005f) {
            // Subtle cool shift from teal-indigo in Zone B to deep starry navy-violet in Zone C
            float r = MathUtils.lerp(0.78f, 1.0f, blend);
            float g = MathUtils.lerp(0.96f, 0.96f, blend);
            float b = 1.0f;
            batch.setColor(r, g, b, geodeFarAlpha);
            drawParallaxLayerX(batch, bgGeodeFar, left, bottom, viewW, viewH, camX * 0.08f);
        }

        float geodeMidAlpha = MathUtils.clamp(blend * 1.15f, 0f, 1f);
        if (bgGeodeMid != null && geodeMidAlpha > 0.005f) {
            float shimmer = 0.94f + 0.06f * MathUtils.sin(time * 1.4f);
            float r = MathUtils.lerp(0.74f, 0.92f, blend) * shimmer;
            float g = MathUtils.lerp(0.95f, 0.94f, blend) * shimmer;
            float b = 1.0f;
            batch.setColor(r, g, b, geodeMidAlpha * 0.95f);
            drawParallaxLayerX(batch, bgGeodeMid, left, bottom, viewW, viewH, camX * 0.22f);
        }

        // Subtle distant crystal motes drifting behind foreground terrain
        if (fxCrystalMotes != null) {
            float moteAlpha = MathUtils.lerp(0.18f, 0.34f, blend);
            batch.setColor(0.75f, 0.92f, 1.0f, moteAlpha);
            drawParallaxLayerXY(batch, fxCrystalMotes, left, bottom, viewW, viewH,
                    camX * 0.32f + time * 4.5f, camY * 0.14f - time * 2.2f);
        }

        batch.setColor(1f, 1f, 1f, 1f);
    }

    /**
     * Renders the subtle foreground cyan/violet refraction haze and soft edge vignette
     * with zero per-frame allocations, keeping foreground silhouettes and hazards crisp.
     */
    public static void renderForeground(SpriteBatch batch, OrthographicCamera camera, float crystalBlend, float time) {
        if (batch == null || camera == null) return;
        ensureLoaded();
        if (!loaded) return;

        float blend = MathUtils.clamp(crystalBlend, 0f, 1f);
        float viewW = camera.viewportWidth * camera.zoom;
        float viewH = camera.viewportHeight * camera.zoom;
        float left = camera.position.x - viewW * 0.5f;
        float bottom = camera.position.y - viewH * 0.5f;

        // Drifting cyan -> violet foreground refraction haze
        if (fxCrystalMotes != null) {
            float pulse = 0.85f + 0.15f * MathUtils.sin(time * 1.7f);
            float r = MathUtils.lerp(0.48f, 0.72f, blend);
            float g = MathUtils.lerp(0.96f, 0.74f, blend);
            float b = 1.0f;
            float a = MathUtils.lerp(0.14f, 0.22f, blend) * pulse;
            batch.setColor(r, g, b, a);
            drawParallaxLayerXY(batch, fxCrystalMotes, left, bottom, viewW, viewH,
                    camera.position.x * 0.62f + time * 9.0f,
                    camera.position.y * 0.25f + time * 3.5f);
        }

        // Soft cool edge vignette so foreground terrain rims & interactive entities pop
        if (LushCaveParallaxTextures.isLoaded() && LushCaveParallaxTextures.vignette != null) {
            float vigAlpha = MathUtils.lerp(0.32f, 0.44f, blend);
            batch.setColor(0.05f, 0.07f, 0.16f, vigAlpha);
            batch.draw(LushCaveParallaxTextures.vignette, left, bottom, viewW, viewH);
        }

        batch.setColor(1f, 1f, 1f, 1f);
    }

    private static void drawParallaxLayerX(SpriteBatch batch, Texture tex,
                                           float left, float bottom, float viewW, float viewH,
                                           float scrollPx) {
        float uOff = (scrollPx / (float) tex.getWidth()) % 1f;
        if (uOff < 0f) uOff += 1f;
        batch.draw(tex, left, bottom, viewW, viewH, uOff, 1f, uOff + 1f, 0f);
    }

    private static void drawParallaxLayerXY(SpriteBatch batch, Texture tex,
                                            float left, float bottom, float viewW, float viewH,
                                            float scrollX, float scrollY) {
        float uOff = (scrollX / (float) tex.getWidth()) % 1f;
        float vOff = (scrollY / (float) tex.getHeight()) % 1f;
        if (uOff < 0f) uOff += 1f;
        if (vOff < 0f) vOff += 1f;
        batch.draw(tex, left, bottom, viewW, viewH, uOff, vOff + 1f, uOff + 1f, vOff);
    }

    // -------------------------------------------------------------------------
    // 1. Parallax Layer Builders (320x180 Pixmap, Nearest)
    // -------------------------------------------------------------------------

    private static Texture buildBgGeodeFar() {
        final int w = 320;
        final int h = 180;
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);

        // Deep slate-indigo cavern void (#0b0e1e -> #16203a -> #1e2542)
        Color[] stops = {
                Color.valueOf("0b0e1e"), // y = 0   (deep Crystal Cavern ceiling void)
                Color.valueOf("10162c"),
                Color.valueOf("16203a"), // mid slate-indigo
                Color.valueOf("1b2340"),
                Color.valueOf("1e2542"), // lower Crystal Cavern horizon
                Color.valueOf("141b33")  // y = 179 (cavern abyss base)
        };
        Color nebulaViolet = Color.valueOf("2a2959");
        Color nebulaCyan = Color.valueOf("1b3b5a");
        Color spireDark = Color.valueOf("0d1326");
        Color spireRim = Color.valueOf("2c4a75");

        Color tmp = new Color();
        for (int y = 0; y < h; y++) {
            float ty = y / (float) (h - 1);
            for (int x = 0; x < w; x++) {
                float tx = x / (float) w;
                float scaled = MathUtils.clamp(ty * (stops.length - 1), 0f, stops.length - 1.001f);
                int idx = (int) scaled;
                float frac = scaled - idx;
                float bayer = (BAYER4[y & 3][x & 3] + 0.5f) / 16f;
                int pick = (frac > bayer && idx < stops.length - 1) ? idx + 1 : idx;
                tmp.set(stops[pick]);

                // Subtle seamless cyan/violet geode refraction bands
                float wave = 0.5f + 0.5f * MathUtils.sin(tx * MathUtils.PI2 * 2f + ty * 3.4f);
                if (wave > 0.62f && (wave - 0.62f) * 2.2f > bayer) {
                    tmp.lerp((x + y) % 3 == 0 ? nebulaViolet : nebulaCyan, 0.35f);
                }

                pm.setColor(tmp);
                pm.drawPixel(x, y);
            }
        }

        // Distant silhouetted crystal spires rising from the cavern floor (seamless X)
        int[] spireCenters = {24, 68, 118, 164, 212, 266, 302};
        int[] spireHeights = {54, 72, 46, 82, 58, 68, 42};
        int[] spireHalfW = {11, 14, 9, 16, 12, 13, 9};
        for (int i = 0; i < spireCenters.length; i++) {
            int cx = spireCenters[i];
            int sh = spireHeights[i];
            int hw = spireHalfW[i];
            int topY = h - sh;
            for (int y = topY; y < h; y++) {
                float t = (y - topY) / (float) sh;
                int curW = Math.max(1, Math.round(hw * t));
                for (int dx = -curW; dx <= curW; dx++) {
                    int px = (cx + dx + w) % w;
                    if (dx == -curW || (dx == -curW + 1 && (y & 1) == 0)) {
                        pm.setColor(spireRim);
                    } else {
                        pm.setColor(spireDark);
                    }
                    pm.drawPixel(px, y);
                }
            }
        }

        // Subtle starry crystal glints in the upper cavern vault
        Color starIce = Color.valueOf("d8f7ff");
        Color starCyan = Color.valueOf("66d9ff");
        Color starViolet = Color.valueOf("b58cff");
        int seed = 918273;
        for (int i = 0; i < 64; i++) {
            seed = seed * 1664525 + 1013904223;
            int sx = ((seed >>> 16) & 0x7fff) % w;
            seed = seed * 1664525 + 1013904223;
            int sy = 6 + (((seed >>> 16) & 0x7fff) % (h - 56));
            Color c = (i % 5 == 0) ? starIce : ((i % 3 == 0) ? starViolet : starCyan);
            pm.setColor(c.r, c.g, c.b, (i % 4 == 0) ? 0.92f : 0.55f);
            pm.drawPixel(sx, sy);
            // Cross sparkle on brightest glints
            if (i % 9 == 0) {
                pm.setColor(c.r, c.g, c.b, 0.35f);
                pm.drawPixel((sx + 1) % w, sy);
                pm.drawPixel((sx - 1 + w) % w, sy);
                if (sy > 0) pm.drawPixel(sx, sy - 1);
                if (sy + 1 < h) pm.drawPixel(sx, sy + 1);
            }
        }

        Texture tex = toNearestTexture(pm, true, false);
        pm.dispose();
        return tex;
    }

    private static Texture buildBgGeodeMid() {
        final int w = 320;
        final int h = 180;
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        pm.setColor(0f, 0f, 0f, 0f);
        pm.fill();

        Color archDeep = Color.valueOf("0e1529");
        Color archMid = Color.valueOf("192442");
        Color archRim = Color.valueOf("365b8c");
        Color waterfallCore = Color.valueOf("52c9e8");
        Color waterfallMist = Color.valueOf("98eeff");

        // Faint distant shimmering waterfalls (2 seamless columns)
        int[] fallX = {92, 246};
        for (int fx : fallX) {
            for (int y = 26; y < h; y++) {
                float ty = (y - 26f) / (h - 26f);
                int half = (y > h - 18) ? 6 : 3;
                for (int dx = -half; dx <= half; dx++) {
                    int px = (fx + dx + w) % w;
                    boolean streak = ((y + dx * 3) % 7) < 3;
                    if (Math.abs(dx) <= 1) {
                        pm.setColor(waterfallMist.r, waterfallMist.g, waterfallMist.b, streak ? 0.28f : 0.16f);
                    } else {
                        pm.setColor(waterfallCore.r, waterfallCore.g, waterfallCore.b,
                                (y > h - 18) ? 0.14f * (1f - Math.abs(dx) / 7f) : 0.12f * (0.5f + 0.5f * ty));
                    }
                    pm.drawPixel(px, y);
                }
            }
        }

        // Layered slate-indigo cavern pillars & silhouetted crystalline arches (seamless X)
        for (int x = 0; x < w; x++) {
            float tx = x / (float) w;
            // Ceiling crystalline arch silhouette
            float ceilH = 20f
                    + 13f * MathUtils.cos(tx * MathUtils.PI2 * 2f)
                    + 6f * MathUtils.sin(tx * MathUtils.PI2 * 5f + 0.7f);
            int cEnd = Math.round(ceilH);
            for (int y = 0; y < cEnd && y < h; y++) {
                boolean rim = (y >= cEnd - 2);
                pm.setColor(rim ? archRim : (y > cEnd - 7 ? archMid : archDeep));
                pm.drawPixel(x, y);
            }

            // Floor crystalline shelf silhouette
            float floorH = 18f
                    + 10f * MathUtils.sin(tx * MathUtils.PI2 * 3f + 0.5f)
                    + 5f * MathUtils.cos(tx * MathUtils.PI2 * 6f);
            int fStart = h - Math.round(floorH);
            for (int y = Math.max(0, fStart); y < h; y++) {
                boolean rim = (y <= fStart + 1);
                pm.setColor(rim ? archRim : (y < fStart + 6 ? archMid : archDeep));
                pm.drawPixel(x, y);
            }
        }

        // Three tall layered slate-indigo cavern pillars with faceted left/right highlights
        int[] pillarX = {42, 162, 280};
        int[] pillarW = {18, 22, 16};
        for (int i = 0; i < pillarX.length; i++) {
            int cx = pillarX[i];
            int half = pillarW[i] / 2;
            for (int y = 0; y < h; y++) {
                float taper = 1f + 0.25f * MathUtils.cos((y / (float) h) * MathUtils.PI);
                int hw = Math.max(4, Math.round(half * taper));
                for (int dx = -hw; dx <= hw; dx++) {
                    int px = (cx + dx + w) % w;
                    if (dx == -hw) {
                        pm.setColor(archRim);
                    } else if (dx < -hw + 3) {
                        pm.setColor(archMid);
                    } else {
                        pm.setColor(archDeep);
                    }
                    pm.drawPixel(px, y);
                }
            }
        }

        Texture tex = toNearestTexture(pm, true, false);
        pm.dispose();
        return tex;
    }

    private static Texture buildFxCrystalMotes() {
        final int w = 320;
        final int h = 180;
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        pm.setColor(0f, 0f, 0f, 0f);
        pm.fill();

        Color cyanMote = Color.valueOf("6ae8ff");
        Color violetMote = Color.valueOf("b88cff");
        Color iceMote = Color.valueOf("e6fbff");

        // Soft diagonal refraction dust band (seamless X & Y)
        for (int y = 0; y < h; y++) {
            float ty = y / (float) h;
            for (int x = 0; x < w; x++) {
                float tx = x / (float) w;
                float band = 0.5f + 0.5f * MathUtils.sin(tx * MathUtils.PI2 * 2f + ty * MathUtils.PI2);
                if (band > 0.72f) {
                    float bayer = (BAYER4[y & 3][x & 3] + 0.5f) / 16f;
                    float strength = (band - 0.72f) / 0.28f;
                    if (strength * 0.45f > bayer) {
                        Color c = ((x + y) & 1) == 0 ? cyanMote : violetMote;
                        pm.setColor(c.r, c.g, c.b, 0.14f * strength);
                        pm.drawPixel(x, y);
                    }
                }
            }
        }

        // Crisp floating cyan/violet crystal dust motes
        int seed = 551199;
        for (int i = 0; i < 52; i++) {
            seed = seed * 1664525 + 1013904223;
            int mx = ((seed >>> 16) & 0x7fff) % w;
            seed = seed * 1664525 + 1013904223;
            int my = ((seed >>> 16) & 0x7fff) % h;
            Color c = (i % 5 == 0) ? iceMote : ((i % 2 == 0) ? cyanMote : violetMote);
            pm.setColor(c.r, c.g, c.b, 0.78f);
            pm.drawPixel(mx, my);
            if (i % 4 == 0) {
                pm.setColor(c.r, c.g, c.b, 0.28f);
                pm.drawPixel((mx + 1) % w, my);
                pm.drawPixel(mx, (my + 1) % h);
            }
        }

        Texture tex = toNearestTexture(pm, true, true);
        pm.dispose();
        return tex;
    }

    // -------------------------------------------------------------------------
    // 2. Environmental Props & Decals (Pixmap, Nearest)
    // -------------------------------------------------------------------------

    private static Texture buildBgCrystalWallTile() {
        final int size = 24;
        Pixmap pm = new Pixmap(size, size, Pixmap.Format.RGBA8888);

        Color base = Color.valueOf("0d1329");
        Color deep = Color.valueOf("080c1c");
        Color facetMid = Color.valueOf("172347");
        Color facetHi = Color.valueOf("294275");
        Color glint = Color.valueOf("4f89bd");

        pm.setColor(base);
        pm.fill();

        // Faceted crystalline stone blocks (seamless 24x24)
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                int bx = (x + (y / 12) * 12) % 12;
                int by = y % 12;
                if (bx == 0 || by == 0) {
                    pm.setColor(deep);
                    pm.drawPixel(x, y);
                } else if (bx == 1 && by < 6) {
                    pm.setColor(facetHi);
                    pm.drawPixel(x, y);
                } else if (bx + by < 8) {
                    pm.setColor(facetMid);
                    pm.drawPixel(x, y);
                }
            }
        }

        // Subtle diagonal crystal facet glints
        pm.setColor(glint);
        pm.drawPixel(4, 3);
        pm.drawPixel(5, 2);
        pm.drawPixel(16, 15);
        pm.drawPixel(17, 14);

        Texture tex = toNearestTexture(pm, true, true);
        pm.dispose();
        return tex;
    }

    private static Texture buildDecalVioletCrystalBig() {
        final int w = 18;
        final int h = 28;
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        pm.setColor(0f, 0f, 0f, 0f);
        pm.fill();

        Color outline = Color.valueOf("1b0e33");
        Color deep = Color.valueOf("4b2482");
        Color mid = Color.valueOf("8242cc");
        Color bright = Color.valueOf("c082ff");
        Color spec = Color.valueOf("f0dbff");

        // Main central amethyst shard
        drawCrystalShard(pm, 9, 26, 9, 2, 4, deep, mid, bright, spec);
        // Left secondary shard
        drawCrystalShard(pm, 6, 26, 3, 10, 3, deep, mid, bright, spec);
        // Right secondary shard
        drawCrystalShard(pm, 12, 26, 15, 12, 2, deep, mid, bright, spec);

        applyCardinalOutline(pm, Color.rgba8888(outline));
        Texture tex = toNearestTexture(pm, false, false);
        pm.dispose();
        return tex;
    }

    private static Texture buildDecalCyanCrystalCluster() {
        final int w = 22;
        final int h = 20;
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        pm.setColor(0f, 0f, 0f, 0f);
        pm.fill();

        Color outline = Color.valueOf("092236");
        Color deep = Color.valueOf("175b87");
        Color mid = Color.valueOf("32a8d9");
        Color bright = Color.valueOf("7deeff");
        Color spec = Color.valueOf("ebfdff");

        // Three splayed luminous cyan crystal shards
        drawCrystalShard(pm, 11, 18, 11, 2, 4, deep, mid, bright, spec);
        drawCrystalShard(pm, 8, 18, 3, 6, 3, deep, mid, bright, spec);
        drawCrystalShard(pm, 14, 18, 18, 7, 3, deep, mid, bright, spec);

        applyCardinalOutline(pm, Color.rgba8888(outline));
        Texture tex = toNearestTexture(pm, false, false);
        pm.dispose();
        return tex;
    }

    private static Texture buildDecalMossWrappedCrystal() {
        final int w = 20;
        final int h = 24;
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        pm.setColor(0f, 0f, 0f, 0f);
        pm.fill();

        Color outline = Color.valueOf("092421");
        Color crysDeep = Color.valueOf("155e82");
        Color crysMid = Color.valueOf("2eb8d9");
        Color crysBright = Color.valueOf("82f2ff");
        Color crysSpec = Color.valueOf("e8feff");

        Color mossDark = Color.valueOf("124a38");
        Color mossMid = Color.valueOf("248758");
        Color mossBright = Color.valueOf("4fd180");

        // Central glowing cyan crystal + small side shard
        drawCrystalShard(pm, 10, 22, 10, 2, 4, crysDeep, crysMid, crysBright, crysSpec);
        drawCrystalShard(pm, 13, 22, 16, 10, 2, crysDeep, crysMid, crysBright, crysSpec);

        // Emerald moss base & vine roots wrapping diagonally around the crystal
        for (int y = 16; y <= 22; y++) {
            for (int x = 4; x <= 15; x++) {
                if ((pm.getPixel(x, y) & 0xFF) > 0 || y >= 19) {
                    boolean hi = (y == 16 || (x + y) % 4 == 0);
                    pm.setColor(hi ? mossBright : ((x + y) % 2 == 0 ? mossMid : mossDark));
                    pm.drawPixel(x, y);
                }
            }
        }
        // Wrapping vine tendril climbing up the crystal shaft
        int[][] vinePts = {{6, 15}, {7, 14}, {8, 13}, {9, 13}, {10, 12}, {11, 11}, {12, 10}, {11, 9}, {10, 8}};
        for (int i = 0; i < vinePts.length; i++) {
            int vx = vinePts[i][0];
            int vy = vinePts[i][1];
            pm.setColor(i % 2 == 0 ? mossBright : mossMid);
            pm.drawPixel(vx, vy);
            if (vy + 1 < h) {
                pm.setColor(mossDark);
                pm.drawPixel(vx, vy + 1);
            }
        }

        applyCardinalOutline(pm, Color.rgba8888(outline));
        Texture tex = toNearestTexture(pm, false, false);
        pm.dispose();
        return tex;
    }

    private static Texture buildHangingVineCrystal() {
        final int w = 12;
        final int h = 20;
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        pm.setColor(0f, 0f, 0f, 0f);
        pm.fill();

        Color outline = Color.valueOf("092421");
        Color vineDark = Color.valueOf("134d3a");
        Color vineMid = Color.valueOf("268c5c");
        Color vineBright = Color.valueOf("52d484");

        Color dewMid = Color.valueOf("30bfe8");
        Color dewBright = Color.valueOf("94f4ff");
        Color dewSpec = Color.valueOf("f0feff");

        // Hanging emerald vine stem (y = 0..13) with small leaves
        for (int y = 0; y <= 13; y++) {
            int cx = 6 + ((y >= 4 && y <= 9) ? -1 : 0);
            pm.setColor((y % 3 == 0) ? vineBright : vineMid);
            pm.drawPixel(cx, y);
            pm.setColor(vineDark);
            pm.drawPixel(cx + 1, y);
            if (y == 3 || y == 8) {
                pm.setColor(vineBright);
                pm.drawPixel(cx - 1, y);
                pm.drawPixel(cx - 2, y + 1);
            }
            if (y == 6 || y == 11) {
                pm.setColor(vineMid);
                pm.drawPixel(cx + 2, y);
                pm.drawPixel(cx + 3, y + 1);
            }
        }

        // Glowing cyan crystal dew-drop tip (y = 13..18)
        pm.setColor(dewMid);
        pm.drawPixel(5, 14); pm.drawPixel(6, 14); pm.drawPixel(7, 14);
        pm.drawPixel(4, 15); pm.drawPixel(5, 15); pm.drawPixel(6, 15); pm.drawPixel(7, 15);
        pm.drawPixel(5, 16); pm.drawPixel(6, 16); pm.drawPixel(7, 16);
        pm.drawPixel(6, 17);
        pm.setColor(dewBright);
        pm.drawPixel(5, 15); pm.drawPixel(6, 15); pm.drawPixel(6, 16);
        pm.setColor(dewSpec);
        pm.drawPixel(5, 14);

        applyCardinalOutline(pm, Color.rgba8888(outline));
        Texture tex = toNearestTexture(pm, false, false);
        pm.dispose();
        return tex;
    }

    private static Texture buildCrystalAnchorChain() {
        final int w = 8;
        final int h = 16;
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        pm.setColor(0f, 0f, 0f, 0f);
        pm.fill();

        Color outline = Color.valueOf("0b1b2e");
        Color silverDark = Color.valueOf("436987");
        Color silverMid = Color.valueOf("82bfd9");
        Color silverHi = Color.valueOf("d6f8ff");

        // Link 1 (vertical oval, y = 0..7)
        for (int y = 0; y < 8; y++) {
            if (y == 0 || y == 7) {
                pm.setColor(silverMid);
                pm.drawPixel(3, y);
                pm.drawPixel(4, y);
            } else {
                pm.setColor(y < 4 ? silverHi : silverMid);
                pm.drawPixel(2, y);
                pm.setColor(silverDark);
                pm.drawPixel(5, y);
            }
        }
        // Link 2 (narrow edge-on interlocking link, y = 7..15)
        for (int y = 7; y < 16; y++) {
            pm.setColor(y < 11 ? silverHi : silverMid);
            pm.drawPixel(3, y);
            pm.setColor(silverDark);
            pm.drawPixel(4, y);
        }

        applyCardinalOutline(pm, Color.rgba8888(outline));
        Texture tex = toNearestTexture(pm, false, true);
        pm.dispose();
        return tex;
    }

    // -------------------------------------------------------------------------
    // 3. Animated Strawberries (assets/misc/strawberry/normal00..24.png + fallback)
    // -------------------------------------------------------------------------

    private static void loadStrawberryAnimation() {
        final int frameCount = 25; // normal00.png .. normal24.png
        Texture[] loadedTex = new Texture[frameCount];
        TextureRegion[] regions = new TextureRegion[frameCount];
        boolean allFound = (Gdx.files != null);

        if (allFound) {
            for (int i = 0; i < frameCount; i++) {
                String path = String.format("misc/strawberry/normal%02d.png", i);
                FileHandle fh = Gdx.files.internal(path);
                if (!fh.exists()) {
                    allFound = false;
                    break;
                }
                Texture t = new Texture(fh);
                t.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
                loadedTex[i] = t;
                regions[i] = new TextureRegion(t);
            }
        }

        if (allFound) {
            strawberryTextures = loadedTex;
            strawberryAnimation = new Animation<>(0.08f, regions);
            strawberryAnimation.setPlayMode(Animation.PlayMode.LOOP);
            return;
        }

        // Dispose any partially loaded textures before falling back
        for (Texture t : loadedTex) {
            if (t != null) t.dispose();
        }

        // 4-frame programmatic Pixmap fallback (16x16 floating crystal-berry)
        strawberryTextures = new Texture[4];
        TextureRegion[] fallbackRegions = new TextureRegion[4];
        int[] yBob = {0, -1, 0, 1};
        for (int f = 0; f < 4; f++) {
            strawberryTextures[f] = buildFallbackStrawberryFrame(yBob[f]);
            fallbackRegions[f] = new TextureRegion(strawberryTextures[f]);
        }
        strawberryAnimation = new Animation<>(0.16f, fallbackRegions);
        strawberryAnimation.setPlayMode(Animation.PlayMode.LOOP);
    }

    private static Texture buildFallbackStrawberryFrame(int yOff) {
        final int size = 16;
        Pixmap pm = new Pixmap(size, size, Pixmap.Format.RGBA8888);
        pm.setColor(0f, 0f, 0f, 0f);
        pm.fill();

        Color outline = Color.valueOf("2b0918");
        Color berryDark = Color.valueOf("b51d48");
        Color berryMid = Color.valueOf("eb3b64");
        Color berryHi = Color.valueOf("ff8aa6");
        Color seedCol = Color.valueOf("fff2b2");
        Color leafCol = Color.valueOf("38c973");

        // Berry body
        for (int y = 5; y <= 12; y++) {
            int dy = y - 5;
            int halfW = (dy <= 2) ? 3 : (dy <= 5 ? 2 : 1);
            for (int x = 8 - halfW; x <= 7 + halfW; x++) {
                int py = y + yOff;
                if (py < 0 || py >= size) continue;
                Color c = (x == 8 - halfW && dy < 4) ? berryHi : ((x >= 7 + halfW - 1) ? berryDark : berryMid);
                pm.setColor(c);
                pm.drawPixel(x, py);
            }
        }
        // Seeds
        pm.setColor(seedCol);
        int[][] seeds = {{6, 7}, {9, 7}, {7, 9}, {8, 10}};
        for (int[] s : seeds) {
            int py = s[1] + yOff;
            if (py >= 0 && py < size) pm.drawPixel(s[0], py);
        }
        // Green crown
        pm.setColor(leafCol);
        for (int x = 6; x <= 9; x++) {
            int py = 4 + yOff;
            if (py >= 0 && py < size) pm.drawPixel(x, py);
        }
        int tipY = 3 + yOff;
        if (tipY >= 0 && tipY < size) {
            pm.drawPixel(7, tipY);
            pm.drawPixel(8, tipY);
        }

        applyCardinalOutline(pm, Color.rgba8888(outline));
        Texture tex = toNearestTexture(pm, false, false);
        pm.dispose();
        return tex;
    }

    // -------------------------------------------------------------------------
    // Shared Pixmap Pixel-Art Helpers
    // -------------------------------------------------------------------------

    private static void drawCrystalShard(Pixmap pm, int baseX, int baseY, int tipX, int tipY, int halfWidth,
                                         Color deep, Color mid, Color bright, Color spec) {
        int w = pm.getWidth();
        int h = pm.getHeight();
        int steps = Math.max(Math.abs(baseY - tipY), Math.abs(baseX - tipX)) * 2 + 1;
        for (int i = 0; i <= steps; i++) {
            float t = i / (float) steps; // 0 = base, 1 = tip
            float cx = MathUtils.lerp(baseX, tipX, t);
            float cy = MathUtils.lerp(baseY, tipY, t);
            int curW = Math.max(0, Math.round(halfWidth * (1f - t * 0.92f)));
            int py = Math.round(cy);
            if (py < 0 || py >= h) continue;
            for (int dx = -curW; dx <= curW; dx++) {
                int px = Math.round(cx) + dx;
                if (px < 0 || px >= w) continue;
                Color c;
                if (t > 0.78f && dx <= 0) {
                    c = spec;
                } else if (dx == -curW) {
                    c = bright;
                } else if (dx <= 0) {
                    c = mid;
                } else {
                    c = deep;
                }
                pm.setColor(c);
                pm.drawPixel(px, py);
            }
        }
    }

    private static void applyCardinalOutline(Pixmap pm, int outlineRgba) {
        int w = pm.getWidth();
        int h = pm.getHeight();
        boolean[][] occupied = new boolean[h][w];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                occupied[y][x] = (pm.getPixel(x, y) & 0xFF) > 0;
            }
        }
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (occupied[y][x]) continue;
                boolean adj = (x > 0 && occupied[y][x - 1])
                        || (x + 1 < w && occupied[y][x + 1])
                        || (y > 0 && occupied[y - 1][x])
                        || (y + 1 < h && occupied[y + 1][x]);
                if (adj) {
                    pm.drawPixel(x, y, outlineRgba);
                }
            }
        }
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

    // -------------------------------------------------------------------------
    // Cleanup
    // -------------------------------------------------------------------------

    public static void dispose() {
        if (!loaded) return;
        loaded = false;

        Texture[] all = {
                bgGeodeFar, bgGeodeMid, fxCrystalMotes,
                bgCrystalWallTile, decalVioletCrystalBig, decalCyanCrystalCluster,
                decalMossWrappedCrystal, hangingVineCrystal, crystalAnchorChain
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

        bgGeodeFar = bgGeodeMid = fxCrystalMotes = null;
        bgCrystalWallTile = decalVioletCrystalBig = decalCyanCrystalCluster = null;
        decalMossWrappedCrystal = hangingVineCrystal = crystalAnchorChain = null;
    }
}
