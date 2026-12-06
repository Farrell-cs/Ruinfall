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
    public static Texture bgCrystalWallTile;            // 24x24, Repeat-X/Y: shadow moss & muted pine studded with dark crystal shards
    public static Texture decalVioletCrystalBig;        // 18x28: heavy obsidian/amethyst faceted crystal spire
    public static Texture decalCyanCrystalCluster;      // 22x20: heavy obsidian/sapphire/dark-teal faceted crystal cluster
    public static Texture decalMossWrappedCrystal;      // 20x24: shadow moss & pine vines wrapping a dark-faceted crystal
    public static Texture decalDarkCrystalClusterWide;  // 36x28: multi-pronged obsidian/amethyst/sapphire cluster for ledges & ceilings
    public static Texture decalRuneTablet;              // 18x18: weathered carved mossy slate rune block
    public static Texture decalBrazierFrame0;           // 16x22: carved stone brazier with flickering magenta-pink flame (frame 0)
    public static Texture decalBrazierFrame1;           // 16x22: carved stone brazier with flickering magenta-pink flame (frame 1)
    public static Texture decalShrineStatue;            // 20x26: glowing cyan crystalline shrine statue
    public static Texture hangingVineCrystal;           // 12x20: hanging vine with glowing cyan crystal dew-drop tip
    public static Texture crystalAnchorChain;           // 8x16, Repeat-Y: crisp silver-cyan crystalline grapple anchor chain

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
        decalDarkCrystalClusterWide = buildDecalDarkCrystalClusterWide();
        decalRuneTablet = buildDecalRuneTablet();
        decalBrazierFrame0 = buildDecalBrazierFrame(0);
        decalBrazierFrame1 = buildDecalBrazierFrame(1);
        decalShrineStatue = buildDecalShrineStatue();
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

        // Zone A (blend -> 0): lush-dusk parallax fading out smoothly into violet-indigo dusk
        float lushAlpha = MathUtils.clamp(1f - blend * 1.45f, 0f, 1f);
        if (lushAlpha > 0.005f && LushCaveParallaxTextures.isLoaded()) {
            if (LushCaveParallaxTextures.bg0 != null) {
                batch.setColor(0.62f, 0.42f, 0.50f, lushAlpha);
                drawParallaxLayerX(batch, LushCaveParallaxTextures.bg0, left, bottom, viewW, viewH, camX * 0.05f);
            }
            if (LushCaveParallaxTextures.bg1 != null) {
                batch.setColor(0.32f, 0.48f, 0.48f, lushAlpha * 0.90f);
                drawParallaxLayerX(batch, LushCaveParallaxTextures.bg1, left, bottom, viewW, viewH, camX * 0.14f);
            }
            if (LushCaveParallaxTextures.bg2 != null) {
                batch.setColor(0.22f, 0.46f, 0.40f, lushAlpha * 0.85f);
                drawParallaxLayerX(batch, LushCaveParallaxTextures.bg2, left, bottom, viewW, viewH, camX * 0.28f);
            }
        }

        // Zone A -> B -> C: lush-dusk (0.0) -> deep violet-indigo dusk (0.5) -> starry deep void navy #080a18/#1b102e (1.0)
        float geodeFarAlpha = MathUtils.clamp(0.45f + blend * 0.55f, 0f, 1f);
        if (bgGeodeFar != null && geodeFarAlpha > 0.005f) {
            float r;
            float g;
            float b;
            if (blend < 0.5f) {
                float t = blend * 2f;
                r = MathUtils.lerp(1.00f, 0.72f, t);
                g = MathUtils.lerp(0.92f, 0.64f, t);
                b = MathUtils.lerp(0.88f, 0.96f, t);
            } else {
                float t = (blend - 0.5f) * 2f;
                r = MathUtils.lerp(0.72f, 0.36f, t);
                g = MathUtils.lerp(0.64f, 0.40f, t);
                b = MathUtils.lerp(0.96f, 0.78f, t);
            }
            batch.setColor(r, g, b, geodeFarAlpha);
            drawParallaxLayerX(batch, bgGeodeFar, left, bottom, viewW, viewH, camX * 0.10f);
        }

        float geodeMidAlpha = MathUtils.clamp(0.25f + blend * 0.85f, 0f, 1f);
        if (bgGeodeMid != null && geodeMidAlpha > 0.005f) {
            float shimmer = 0.96f + 0.04f * MathUtils.sin(time * 1.2f);
            float r = MathUtils.lerp(0.82f, 0.52f, blend) * shimmer;
            float g = MathUtils.lerp(0.72f, 0.56f, blend) * shimmer;
            float b = MathUtils.lerp(0.92f, 0.88f, blend);
            batch.setColor(r, g, b, geodeMidAlpha * 0.96f);
            drawParallaxLayerX(batch, bgGeodeMid, left, bottom, viewW, viewH, camX * 0.25f);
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
        if (tex == null || viewW <= 0f || viewH <= 0f) return;
        float frac = (scrollPx / (float) Math.max(1, tex.getWidth())) % 1f;
        if (frac < 0f) frac += 1f;
        float startX = left - frac * viewW;
        batch.draw(tex, startX, bottom, viewW, viewH);
        if (frac > 0.0001f) {
            batch.draw(tex, startX + viewW, bottom, viewW, viewH);
        }
    }

    private static void drawParallaxLayerXY(SpriteBatch batch, Texture tex,
                                            float left, float bottom, float viewW, float viewH,
                                            float scrollX, float scrollY) {
        if (tex == null || viewW <= 0f || viewH <= 0f) return;
        float fracX = (scrollX / (float) Math.max(1, tex.getWidth())) % 1f;
        float fracY = (scrollY / (float) Math.max(1, tex.getHeight())) % 1f;
        if (fracX < 0f) fracX += 1f;
        if (fracY < 0f) fracY += 1f;
        float startX = left - fracX * viewW;
        float startY = bottom + (fracY - 1f) * viewH;
        for (int iy = 0; iy < 2; iy++) {
            float py = startY + iy * viewH;
            if (py >= bottom + viewH || py + viewH <= bottom) continue;
            for (int ix = 0; ix < 2; ix++) {
                float px = startX + ix * viewW;
                if (px >= left + viewW || px + viewW <= left) continue;
                batch.draw(tex, px, py, viewW, viewH);
            }
        }
    }

    // -------------------------------------------------------------------------
    // 1. Parallax Layer Builders (320x180 Pixmap, Nearest)
    // -------------------------------------------------------------------------

    private static Texture buildBgGeodeFar() {
        final int w = 320;
        final int h = 180;
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);

        // Clean banded dusk gradient: muted sunken amber high above -> dusty dusk -> deep plum -> void navy
        Color bandAmber = Color.valueOf("b85d3b");
        Color bandRose = Color.valueOf("7d3a41");
        Color bandDusk = Color.valueOf("4a253b");
        Color bandPlum = Color.valueOf("2d1738");
        Color bandDeepPlum = Color.valueOf("1b102e");
        Color bandVoid = Color.valueOf("080a18");

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                float tx = x / (float) w;
                int wave = Math.round(3.5f * MathUtils.sin(tx * MathUtils.PI2 * 2f)
                        + 2.0f * MathUtils.cos(tx * MathUtils.PI2 * 3f + 0.6f));
                int wy = y + wave;
                Color c;
                if (wy < 22) {
                    c = bandAmber;
                } else if (wy < 46) {
                    c = bandRose;
                } else if (wy < 78) {
                    c = bandDusk;
                } else if (wy < 112) {
                    c = bandPlum;
                } else if (wy < 148) {
                    c = bandDeepPlum;
                } else {
                    c = bandVoid;
                }
                pm.setColor(c);
                pm.drawPixel(x, y);
            }
        }

        // Massive overlapping jagged diagonal dark crystal spire silhouettes (3 depth layers, seamless X)
        // Layer 1: far misty dusk-violet giant diagonal spires
        Color farBody = Color.valueOf("3b1d3d");
        Color farRim = Color.valueOf("66334d");
        int[][] farSpires = {
                // {baseX, baseY, tipX, tipY, halfWidth}
                {18, 128, 72, 10, 18},
                {84, 140, 26, 20, 16},
                {128, 136, 188, 6, 20},
                {192, 144, 140, 24, 17},
                {248, 132, 306, 12, 19},
                {308, 142, 254, 18, 16},
                // Upper hanging diagonal spires
                {52, 0, 102, 74, 15},
                {166, 0, 118, 80, 16},
                {274, 0, 224, 72, 15}
        };
        for (int[] s : farSpires) {
            drawWrappedSpire(pm, s[0], s[1], s[2], s[3], s[4], farBody, farRim);
        }

        // Layer 2: mid-far deep plum overlapping jagged spires
        Color midBody = Color.valueOf("231236");
        Color midRim = Color.valueOf("44245c");
        int[][] midSpires = {
                {8, 168, 56, 44, 16},
                {58, 162, 18, 56, 13},
                {96, 174, 146, 38, 18},
                {148, 168, 104, 62, 14},
                {186, 176, 236, 32, 19},
                {234, 166, 194, 58, 14},
                {278, 174, 328, 42, 17},
                // Hanging diagonal crystal ribs
                {14, 0, 52, 58, 12},
                {118, 0, 158, 64, 13},
                {218, 0, 182, 56, 12},
                {302, 0, 266, 60, 13}
        };
        for (int[] s : midSpires) {
            drawWrappedSpire(pm, s[0], s[1], s[2], s[3], s[4], midBody, midRim);
        }

        // Layer 3: darkest foreground-far obsidian-plum spire silhouettes
        Color nearBody = Color.valueOf("130b24");
        Color nearRim = Color.valueOf("2e1b4a");
        int[][] nearSpires = {
                {32, 180, 12, 92, 14},
                {78, 180, 110, 86, 15},
                {138, 180, 164, 96, 13},
                {204, 180, 176, 84, 16},
                {262, 180, 294, 88, 15},
                {312, 180, 290, 102, 12}
        };
        for (int[] s : nearSpires) {
            drawWrappedSpire(pm, s[0], s[1], s[2], s[3], s[4], nearBody, nearRim);
        }

        // Subtle starry crystal glints in the upper cavern vault
        Color starIce = Color.valueOf("e6f8ff");
        Color starCyan = Color.valueOf("5ce1e6");
        Color starViolet = Color.valueOf("a36bff");
        int seed = 918273;
        for (int i = 0; i < 48; i++) {
            seed = seed * 1664525 + 1013904223;
            int sx = ((seed >>> 16) & 0x7fff) % w;
            seed = seed * 1664525 + 1013904223;
            int sy = 8 + (((seed >>> 16) & 0x7fff) % (h - 48));
            Color c = (i % 5 == 0) ? starIce : ((i % 3 == 0) ? starViolet : starCyan);
            pm.setColor(c.r, c.g, c.b, (i % 4 == 0) ? 0.85f : 0.48f);
            pm.drawPixel(sx, sy);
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

        Color charcoalDeep = Color.valueOf("0b0a17");
        Color plumDark = Color.valueOf("1b102e");
        Color plumMid = Color.valueOf("2d1b45");
        Color plumRim = Color.valueOf("543875");

        // Distant shadowed cavern bridges spanning across the mid-cavern (seamless X)
        for (int x = 0; x < w; x++) {
            float tx = x / (float) w;
            // Upper-mid arched crystal bridge
            int bridgeY = 104 + Math.round(9f * MathUtils.sin(tx * MathUtils.PI2 * 2f + 0.4f));
            int thick = 8 + Math.round(3f * MathUtils.cos(tx * MathUtils.PI2 * 4f));
            for (int dy = 0; dy < thick; dy++) {
                int py = bridgeY + dy;
                if (py < 0 || py >= h) continue;
                Color c = (dy == 0) ? plumRim : (dy <= 2 ? plumMid : (dy < thick - 2 ? plumDark : charcoalDeep));
                pm.setColor(c);
                pm.drawPixel(x, py);
            }
            // Jagged stalactite teeth hanging beneath the bridge
            int tooth = (int) (Math.abs(MathUtils.sin(tx * MathUtils.PI2 * 14f)) * 7f);
            for (int dy = 0; dy < tooth; dy++) {
                int py = bridgeY + thick + dy;
                if (py < h) {
                    pm.setColor(charcoalDeep);
                    pm.drawPixel(x, py);
                }
            }
        }

        // Thick dark-purple/charcoal ceiling crystal arches & floor shelf (seamless X)
        for (int x = 0; x < w; x++) {
            float tx = x / (float) w;
            float ceilH = 22f
                    + 14f * MathUtils.cos(tx * MathUtils.PI2 * 2f)
                    + 6f * MathUtils.sin(tx * MathUtils.PI2 * 5f + 0.7f);
            int cEnd = Math.round(ceilH);
            for (int y = 0; y < cEnd && y < h; y++) {
                Color c = (y >= cEnd - 2) ? plumRim : (y > cEnd - 7 ? plumMid : (y > cEnd - 13 ? plumDark : charcoalDeep));
                pm.setColor(c);
                pm.drawPixel(x, y);
            }

            float floorH = 16f
                    + 9f * MathUtils.sin(tx * MathUtils.PI2 * 3f + 0.5f)
                    + 5f * MathUtils.cos(tx * MathUtils.PI2 * 6f);
            int fStart = h - Math.round(floorH);
            for (int y = Math.max(0, fStart); y < h; y++) {
                Color c = (y <= fStart + 1) ? plumRim : (y < fStart + 6 ? plumMid : charcoalDeep);
                pm.setColor(c);
                pm.drawPixel(x, y);
            }
        }

        // Hanging stalactite crystal clusters along the ceiling arches
        int[][] stalactites = {
                {28, 12, 22, 54, 7},
                {38, 10, 48, 42, 5},
                {116, 14, 106, 58, 8},
                {128, 12, 136, 46, 6},
                {214, 12, 204, 56, 8},
                {226, 14, 238, 44, 5},
                {296, 10, 286, 52, 7}
        };
        for (int[] st : stalactites) {
            drawWrappedSpire(pm, st[0], st[1], st[2], st[3], st[4], charcoalDeep, plumRim);
        }

        // Three thick dark-purple/charcoal cavern arch pillars
        int[] pillarX = {56, 174, 284};
        int[] pillarW = {20, 24, 18};
        for (int i = 0; i < pillarX.length; i++) {
            int cx = pillarX[i];
            int half = pillarW[i] / 2;
            for (int y = 0; y < h; y++) {
                float taper = 1f + 0.28f * MathUtils.cos((y / (float) h) * MathUtils.PI);
                int hw = Math.max(5, Math.round(half * taper));
                for (int dx = -hw; dx <= hw; dx++) {
                    int px = (cx + dx + w) % w;
                    if (dx == -hw) {
                        pm.setColor(plumRim);
                    } else if (dx < -hw + 4) {
                        pm.setColor(plumMid);
                    } else if (dx < 0) {
                        pm.setColor(plumDark);
                    } else {
                        pm.setColor(charcoalDeep);
                    }
                    pm.drawPixel(px, y);
                }
            }
        }

        // Dimmed obsidian-amethyst & abyssal-sapphire crystal clusters embedded into mid-layer pillars
        Color recObsidian = Color.valueOf("13162a");
        Color recAmethyst = Color.valueOf("291b48");
        Color recSapphire = Color.valueOf("172b4d");
        Color recRim = Color.valueOf("3f3668");
        int[][] pillarClusters = {
                {46, 86, 30, 70, 5},
                {48, 94, 34, 86, 4},
                {66, 118, 82, 102, 5},
                {162, 74, 144, 58, 6},
                {186, 128, 202, 112, 5},
                {274, 92, 258, 78, 5},
                {294, 134, 310, 118, 4}
        };
        for (int i = 0; i < pillarClusters.length; i++) {
            int[] pc = pillarClusters[i];
            Color body = (i % 3 == 0) ? recObsidian : ((i % 2 == 0) ? recAmethyst : recSapphire);
            drawWrappedSpire(pm, pc[0], pc[1], pc[2], pc[3], pc[4], body, recRim);
        }

        Texture tex = toNearestTexture(pm, true, false);
        pm.dispose();
        return tex;
    }

    private static void drawWrappedSpire(Pixmap pm, int baseX, int baseY, int tipX, int tipY,
                                         int halfWidth, Color body, Color rim) {
        int w = pm.getWidth();
        int h = pm.getHeight();
        int steps = Math.max(Math.abs(baseY - tipY), Math.abs(baseX - tipX)) * 2 + 1;
        for (int i = 0; i <= steps; i++) {
            float t = i / (float) steps;
            float cx = MathUtils.lerp(baseX, tipX, t);
            float cy = MathUtils.lerp(baseY, tipY, t);
            int curW = Math.max(0, Math.round(halfWidth * (1f - t * 0.94f)));
            int py = Math.round(cy);
            if (py < 0 || py >= h) continue;
            for (int dx = -curW; dx <= curW; dx++) {
                int px = ((Math.round(cx) + dx) % w + w) % w;
                pm.setColor(dx == -curW ? rim : body);
                pm.drawPixel(px, py);
            }
        }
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

        Color shadowMoss = Color.valueOf("0c2a24");
        Color deepMoss = Color.valueOf("071c18");
        Color mutedPine = Color.valueOf("144738");
        Color pineLeaf = Color.valueOf("1c5e4a");

        Color obsidian = Color.valueOf("0b0c1c");
        Color sapphire = Color.valueOf("11254f");
        Color darkTeal = Color.valueOf("0c3d4a");
        Color glintCyan = Color.valueOf("5ce1e6");

        // Clustered shadow moss & muted pine stone blocks (seamless 24x24, no noisy dithering)
        pm.setColor(shadowMoss);
        pm.fill();

        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                int bx = (x + (y / 12) * 12) % 12;
                int by = y % 12;
                if (bx == 0 || by == 0) {
                    pm.setColor(deepMoss);
                    pm.drawPixel(x, y);
                } else if (by <= 2 && bx >= 2 && bx <= 9) {
                    pm.setColor(by == 1 ? pineLeaf : mutedPine);
                    pm.drawPixel(x, y);
                } else if (bx <= 3 && by <= 6) {
                    pm.setColor(mutedPine);
                    pm.drawPixel(x, y);
                }
            }
        }

        // Embedded dormant dark-faceted crystal shards (2 clusters per 24x24 tile)
        drawCrystalShard(pm, 7, 10, 5, 3, 2, obsidian, sapphire, darkTeal, glintCyan);
        drawCrystalShard(pm, 19, 21, 17, 14, 2, obsidian, sapphire, darkTeal, glintCyan);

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

        Color outline = Color.valueOf("06060f");
        Color obsidian = Color.valueOf("0b0c1c");
        Color amethyst = Color.valueOf("241342");
        Color deepViolet = Color.valueOf("3a1f66");
        Color razorGlint = Color.valueOf("a36bff");

        // Heavy dark-faceted central obsidian/amethyst spire + flanking shards
        drawCrystalShard(pm, 9, 26, 9, 2, 4, obsidian, amethyst, deepViolet, razorGlint);
        drawCrystalShard(pm, 6, 26, 3, 10, 3, obsidian, amethyst, deepViolet, razorGlint);
        drawCrystalShard(pm, 12, 26, 15, 12, 2, obsidian, amethyst, deepViolet, razorGlint);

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

        Color outline = Color.valueOf("060812");
        Color obsidian = Color.valueOf("0b0c1c");
        Color sapphire = Color.valueOf("11254f");
        Color darkTeal = Color.valueOf("0c3d4a");
        Color razorGlint = Color.valueOf("5ce1e6");

        // Three splayed heavy obsidian/sapphire/dark-teal crystal shards
        drawCrystalShard(pm, 11, 18, 11, 2, 4, obsidian, sapphire, darkTeal, razorGlint);
        drawCrystalShard(pm, 8, 18, 3, 6, 3, obsidian, sapphire, darkTeal, razorGlint);
        drawCrystalShard(pm, 14, 18, 18, 7, 3, obsidian, sapphire, darkTeal, razorGlint);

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

        Color outline = Color.valueOf("061210");
        Color obsidian = Color.valueOf("0b0c1c");
        Color sapphire = Color.valueOf("11254f");
        Color darkTeal = Color.valueOf("0c3d4a");
        Color razorGlint = Color.valueOf("5ce1e6");

        Color mossDark = Color.valueOf("0c2a24");
        Color mossMid = Color.valueOf("144738");
        Color mossBright = Color.valueOf("216e54");

        // Heavy dark-faceted central crystal + flanking shard
        drawCrystalShard(pm, 10, 22, 10, 2, 4, obsidian, sapphire, darkTeal, razorGlint);
        drawCrystalShard(pm, 13, 22, 16, 10, 2, obsidian, sapphire, darkTeal, razorGlint);

        // Clustered shadow moss & muted pine base
        for (int y = 16; y <= 22; y++) {
            for (int x = 4; x <= 15; x++) {
                if ((pm.getPixel(x, y) & 0xFF) > 0 || y >= 19) {
                    Color c = (y <= 17 && x <= 11) ? mossBright : (y <= 19 ? mossMid : mossDark);
                    pm.setColor(c);
                    pm.drawPixel(x, y);
                }
            }
        }
        // Wrapping pine vine tendril climbing up the crystal shaft
        int[][] vinePts = {{6, 15}, {7, 14}, {8, 13}, {9, 13}, {10, 12}, {11, 11}, {12, 10}, {11, 9}, {10, 8}};
        for (int i = 0; i < vinePts.length; i++) {
            int vx = vinePts[i][0];
            int vy = vinePts[i][1];
            pm.setColor(i < 4 ? mossBright : mossMid);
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

    private static Texture buildDecalDarkCrystalClusterWide() {
        final int w = 36;
        final int h = 28;
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        pm.setColor(0f, 0f, 0f, 0f);
        pm.fill();

        Color outline = Color.valueOf("06060f");
        Color obsidian = Color.valueOf("0b0c1c");
        Color amethyst = Color.valueOf("241342");
        Color sapphire = Color.valueOf("11254f");
        Color darkTeal = Color.valueOf("0c3d4a");
        Color glintViolet = Color.valueOf("a36bff");
        Color glintCyan = Color.valueOf("5ce1e6");

        // Multi-pronged heavy obsidian/amethyst/sapphire crystal cluster for ledge bases, corners, and overhangs
        drawCrystalShard(pm, 18, 26, 17, 2, 5, obsidian, amethyst, sapphire, glintViolet);
        drawCrystalShard(pm, 12, 26, 4, 8, 4, obsidian, sapphire, darkTeal, glintCyan);
        drawCrystalShard(pm, 24, 26, 31, 9, 4, obsidian, amethyst, sapphire, glintViolet);
        drawCrystalShard(pm, 8, 26, 2, 17, 3, obsidian, sapphire, darkTeal, glintCyan);
        drawCrystalShard(pm, 28, 26, 33, 18, 3, obsidian, amethyst, darkTeal, glintCyan);

        applyCardinalOutline(pm, Color.rgba8888(outline));
        Texture tex = toNearestTexture(pm, false, false);
        pm.dispose();
        return tex;
    }

    private static Texture buildDecalRuneTablet() {
        final int w = 18;
        final int h = 18;
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        pm.setColor(0f, 0f, 0f, 0f);
        pm.fill();

        Color outline = Color.valueOf("071716");
        Color slateDark = Color.valueOf("0c2a24");
        Color slateBase = Color.valueOf("1a3d3c");
        Color slateHi = Color.valueOf("2a5e5a");
        Color runeCarve = Color.valueOf("0a1f21");
        Color runeEdge = Color.valueOf("37807a");

        // Weathered carved mossy slate block (y = 2..16, x = 2..15) with chipped corners
        for (int y = 2; y <= 16; y++) {
            for (int x = 2; x <= 15; x++) {
                if ((x == 2 && y == 2) || (x == 15 && y == 2) || (x == 15 && y == 16)) continue;
                Color c;
                if (y <= 3 || x == 2) {
                    c = slateHi;
                } else if (y >= 15 || x == 15) {
                    c = slateDark;
                } else {
                    c = slateBase;
                }
                pm.setColor(c);
                pm.drawPixel(x, y);
            }
        }

        // Carved geometric dark teal directional rune (matching reference image 1 tablets)
        for (int row = 0; row < 7; row++) {
            int halfSpan = Math.min(row, 6 - row);
            int y = 6 + row;
            for (int dx = 0; dx <= halfSpan; dx++) {
                pm.setColor(runeCarve);
                pm.drawPixel(6 + dx, y);
            }
            // Subtle 1px lit bevel on inner right edge of the carved rune
            pm.setColor(runeEdge);
            pm.drawPixel(6 + halfSpan + 1, y);
        }
        // Vertical bar accent beside the carved triangle
        for (int y = 6; y <= 12; y++) {
            pm.setColor(runeCarve);
            pm.drawPixel(11, y);
            pm.setColor(runeEdge);
            pm.drawPixel(12, y);
        }

        applyCardinalOutline(pm, Color.rgba8888(outline));
        Texture tex = toNearestTexture(pm, false, false);
        pm.dispose();
        return tex;
    }

    private static Texture buildDecalBrazierFrame(int frame) {
        final int w = 16;
        final int h = 22;
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        pm.setColor(0f, 0f, 0f, 0f);
        pm.fill();

        Color outline = Color.valueOf("0b0c1c");
        Color stoneDark = Color.valueOf("122429");
        Color stoneMid = Color.valueOf("21424a");
        Color stoneHi = Color.valueOf("3d707a");

        Color flameDeep = Color.valueOf("b81d78");
        Color flameMid = Color.valueOf("ff55b8");
        Color flameCore = Color.valueOf("ffa8dc");

        // Carved stone brazier bowl (y = 14..20)
        for (int x = 3; x <= 12; x++) {
            pm.setColor(x <= 8 ? stoneHi : stoneMid);
            pm.drawPixel(x, 15);
        }
        for (int x = 4; x <= 11; x++) {
            pm.setColor(x <= 7 ? stoneMid : stoneDark);
            pm.drawPixel(x, 16);
        }
        for (int x = 5; x <= 10; x++) {
            pm.setColor(stoneDark);
            pm.drawPixel(x, 17);
        }
        for (int x = 6; x <= 9; x++) {
            pm.setColor(x <= 7 ? stoneMid : stoneDark);
            pm.drawPixel(x, 18);
            pm.drawPixel(x, 19);
        }

        // Flickering curved magenta-pink flame (matching reference image 1)
        int shift = (frame == 0) ? 0 : 1;
        // Flame body (y = 5..14)
        int[][] flameRows = {
                // {y, xStart, xEnd}
                {14, 5, 10},
                {13, 4, 11},
                {12, 4, 11},
                {11, 5 + shift, 11},
                {10, 6 + shift, 12},
                {9, 7 + shift, 12},
                {8, 7, 11 + shift},
                {7, 6, 10},
                {6, 5 + shift, 8 + shift},
                {5, 6 + shift, 7 + shift}
        };
        for (int[] row : flameRows) {
            int y = row[0];
            int x0 = row[1];
            int x1 = row[2];
            for (int x = x0; x <= x1; x++) {
                if (x < 1 || x >= w - 1) continue;
                Color c;
                if (y >= 11 && y <= 14 && x >= x0 + 2 && x <= x1 - 2) {
                    c = flameCore;
                } else if (x == x0 || x == x1 || y <= 6) {
                    c = flameDeep;
                } else {
                    c = flameMid;
                }
                pm.setColor(c);
                pm.drawPixel(x, y);
            }
        }
        // Floating magenta-pink ember spark above the flame
        pm.setColor(flameMid);
        if (frame == 0) {
            pm.drawPixel(5, 3);
            pm.drawPixel(10, 4);
        } else {
            pm.drawPixel(4, 2);
            pm.drawPixel(11, 5);
        }

        applyCardinalOutline(pm, Color.rgba8888(outline));
        Texture tex = toNearestTexture(pm, false, false);
        pm.dispose();
        return tex;
    }

    private static Texture buildDecalShrineStatue() {
        final int w = 20;
        final int h = 26;
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        pm.setColor(0f, 0f, 0f, 0f);
        pm.fill();

        Color outline = Color.valueOf("0a2840");
        Color cyanDeep = Color.valueOf("1578ad");
        Color cyanMid = Color.valueOf("38d9ff");
        Color cyanBright = Color.valueOf("a8f9ff");
        Color cyanCore = Color.valueOf("ebfeff");

        // Pedestal base (y = 21..24)
        for (int y = 21; y <= 24; y++) {
            int x0 = (y >= 23) ? 4 : 5;
            int x1 = (y >= 23) ? 15 : 14;
            for (int x = x0; x <= x1; x++) {
                pm.setColor(y == 21 ? cyanBright : (x <= 9 ? cyanMid : cyanDeep));
                pm.drawPixel(x, y);
            }
        }

        // Torso & robe (y = 11..20)
        for (int y = 11; y <= 20; y++) {
            int x0 = (y >= 16) ? 6 : 7;
            int x1 = (y >= 16) ? 13 : 12;
            for (int x = x0; x <= x1; x++) {
                Color c = (x <= 8) ? cyanBright : (x <= 11 ? cyanMid : cyanDeep);
                pm.setColor(c);
                pm.drawPixel(x, y);
            }
        }

        // Glowing chest sigil
        pm.setColor(cyanCore);
        pm.drawPixel(9, 14);
        pm.drawPixel(10, 14);
        pm.drawPixel(9, 15);
        pm.drawPixel(10, 15);

        // Raised welcoming arms (matching reference image 1 shrine statue)
        int[][] leftArm = {{6, 12}, {5, 11}, {4, 10}, {3, 9}, {3, 8}, {4, 8}};
        int[][] rightArm = {{13, 12}, {14, 11}, {15, 10}, {16, 9}, {16, 8}, {15, 8}};
        for (int[] p : leftArm) {
            pm.setColor(cyanBright);
            pm.drawPixel(p[0], p[1]);
            pm.setColor(cyanMid);
            pm.drawPixel(p[0], p[1] + 1);
        }
        for (int[] p : rightArm) {
            pm.setColor(cyanMid);
            pm.drawPixel(p[0], p[1]);
            pm.setColor(cyanDeep);
            pm.drawPixel(p[0], p[1] + 1);
        }

        // Crystalline head & crown prongs (y = 4..10)
        for (int y = 6; y <= 10; y++) {
            for (int x = 8; x <= 11; x++) {
                pm.setColor(x <= 9 ? cyanBright : cyanMid);
                pm.drawPixel(x, y);
            }
        }
        // Crown / antler tips
        pm.setColor(cyanCore);
        pm.drawPixel(7, 5);
        pm.drawPixel(7, 4);
        pm.drawPixel(12, 5);
        pm.drawPixel(12, 4);
        pm.drawPixel(9, 5);
        pm.drawPixel(10, 5);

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
                                         Color deep, Color mid, Color facet, Color razorGlint) {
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
                if (dx == -curW && t > 0.25f) {
                    // Razor 1px upward/left-facing specular edge glint
                    c = razorGlint;
                } else if (dx <= -curW / 2 && t > 0.15f) {
                    c = facet;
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
        // Always use ClampToEdge for WebGL 1 (TeaVM) NPOT compatibility; repeat is handled via quad tiling
        tex.setWrap(Texture.TextureWrap.ClampToEdge, Texture.TextureWrap.ClampToEdge);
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
                decalMossWrappedCrystal, decalDarkCrystalClusterWide, decalRuneTablet,
                decalBrazierFrame0, decalBrazierFrame1, decalShrineStatue,
                hangingVineCrystal, crystalAnchorChain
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
        decalMossWrappedCrystal = decalDarkCrystalClusterWide = decalRuneTablet = null;
        decalBrazierFrame0 = decalBrazierFrame1 = decalShrineStatue = null;
        hangingVineCrystal = crystalAnchorChain = null;
    }
}
