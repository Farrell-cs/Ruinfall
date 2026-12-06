package com.Ruinfall.frontend.visuals;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.MathUtils;

/**
 * Purely programmatic crisp pixel-art textures for Stage 1 (Lush Caves),
 * generated via LibGDX {@link Pixmap} with Nearest-neighbor filtering.
 *
 * Replaces Celeste Chapter 6's fiery orange/burgundy canyon backdrops with a
 * deep subterranean mossy cenote & bioluminescent limestone cavern palette,
 * plus crisp 16x16 Dash Crystal and Tutorial Cave Frog sprites.
 */
public final class LushCaveParallaxTextures {

    private static boolean loaded = false;

    // 320x180 pixel-art parallax layers (Celeste native aspect, Nearest-filtered)
    public static Texture bg0;
    public static Texture bg1;
    public static Texture bg2;
    public static Texture fx0;

    // Soft radial vignette (Layer 12 of Ch. 6 styleground stack)
    public static Texture vignette;

    // 16x16 crisp pixel-art Dash-Refill Crystal sprites
    public static Texture dashCrystalFull;
    public static Texture dashCrystalOutline;

    // 16x16 crisp pixel-art Tutorial Cave Frog sprites (facing right by default)
    public static Texture frogIdle;
    public static Texture frogBlink;
    public static Texture frogCroak;
    public static Texture frogHop;

    // 4x4 Bayer matrix for authentic pixel-art ordered dithering (values 0..15)
    private static final int[][] BAYER4 = {
            {0,  8,  2, 10},
            {12, 4, 14,  6},
            {3, 11,  1,  9},
            {15, 7, 13,  5}
    };

    private LushCaveParallaxTextures() {}

    public static void ensureLoaded() {
        if (loaded) return;
        loaded = true;

        bg0 = buildBg0CavernAtmosphere();
        bg1 = buildBg1FarLimestoneArches();
        bg2 = buildBg2MidPillarsAndVines();
        fx0 = buildFx0BioluminescentMist();
        vignette = buildVignetteTexture();

        dashCrystalFull = buildDashCrystalFull();
        dashCrystalOutline = buildDashCrystalOutline();

        frogIdle = buildFrogIdle();
        frogBlink = buildFrogBlink();
        frogCroak = buildFrogCroak();
        frogHop = buildFrogHop();
    }

    public static boolean isLoaded() {
        return loaded;
    }

    public static Texture getBg0() { ensureLoaded(); return bg0; }
    public static Texture getBg1() { ensureLoaded(); return bg1; }
    public static Texture getBg2() { ensureLoaded(); return bg2; }
    public static Texture getFx0() { ensureLoaded(); return fx0; }
    public static Texture getVignette() { ensureLoaded(); return vignette; }
    public static Texture getDashCrystalFull() { ensureLoaded(); return dashCrystalFull; }
    public static Texture getDashCrystalOutline() { ensureLoaded(); return dashCrystalOutline; }
    public static Texture getFrogIdle() { ensureLoaded(); return frogIdle; }
    public static Texture getFrogBlink() { ensureLoaded(); return frogBlink; }
    public static Texture getFrogCroak() { ensureLoaded(); return frogCroak; }
    public static Texture getFrogHop() { ensureLoaded(); return frogHop; }

    // -------------------------------------------------------------------------
    // 1. BG0: Deep Mossy Cavern Atmosphere + Distant Sunlit Cenote Openings (320x180)
    // -------------------------------------------------------------------------
    private static Texture buildBg0CavernAtmosphere() {
        final int w = 320;
        final int h = 180;
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);

        // 6-stop Lush Cenote depth palette (top sunlit jade-teal haze -> deep slate-teal abyss)
        Color[] stops = {
                Color.valueOf("21564a"), // y = 0 (upper cenote glow)
                Color.valueOf("18423c"),
                Color.valueOf("113031"),
                Color.valueOf("0c2226"),
                Color.valueOf("08181c"),
                Color.valueOf("051013")  // y = 179 (deep wet subterranean abyss)
        };
        Color cenoteWarm = Color.valueOf("4a9478");
        Color cenoteBright = Color.valueOf("79c49c");
        Color ceilingVault = Color.valueOf("061316");

        Color tmp = new Color();
        for (int y = 0; y < h; y++) {
            float ty = y / (float) (h - 1);
            for (int x = 0; x < w; x++) {
                float tx = x / (float) w;

                // Subtle cenote skylight domes centered around x=96 and x=240
                float d1 = Math.abs(x - 96f) / 68f;
                float d2 = Math.abs(x - 242f) / 56f;
                float dome = Math.max(
                        Math.max(0f, 1f - d1 * d1) * Math.max(0f, 1f - ty * 1.45f),
                        Math.max(0f, 1f - d2 * d2) * Math.max(0f, 1f - ty * 1.65f) * 0.85f
                );

                // Quantized pixel-art ordered dither across stops
                float scaled = MathUtils.clamp(ty * (stops.length - 1), 0f, stops.length - 1.001f);
                int idx = (int) scaled;
                float frac = scaled - idx;
                float bayer = (BAYER4[y & 3][x & 3] + 0.5f) / 16f;
                int pick = (frac > bayer && idx < stops.length - 1) ? idx + 1 : idx;
                tmp.set(stops[pick]);

                // Blend soft diffuse cenote haze into upper opening domes (dithered)
                if (dome > 0.08f) {
                    float hazeAmt = MathUtils.clamp(dome * 0.72f, 0f, 0.72f);
                    if (hazeAmt > bayer * 0.65f) {
                        tmp.lerp(cenoteWarm, 0.36f * dome);
                    }
                    if (dome > 0.52f && (dome - 0.52f) * 2.1f > bayer) {
                        tmp.lerp(cenoteBright, 0.28f);
                    }
                }

                // Very distant soft cavern dome ceiling silhouette framing the cenote openings
                float ceilingEdge = 16f
                        + 11f * MathUtils.cos(tx * MathUtils.PI2 * 2f + 0.4f)
                        + 5f * MathUtils.sin(tx * MathUtils.PI2 * 5f)
                        - dome * 15f;
                if (y < ceilingEdge) {
                    float depth = (ceilingEdge - y) / 6f;
                    if (depth > 1f || depth > bayer) {
                        tmp.set(ceilingVault);
                    }
                }

                // Subtle distant horizontal mist shelf near lower third
                float mistDist = Math.abs(ty - 0.76f) * 7.5f;
                if (mistDist < 1f) {
                    float m = (1f - mistDist) * 0.22f * (0.7f + 0.3f * MathUtils.sin(tx * MathUtils.PI2 * 3f));
                    if (m > bayer * 0.45f) {
                        tmp.lerp(cenoteWarm, 0.16f);
                    }
                }

                pm.setColor(tmp);
                pm.drawPixel(x, y);
            }
        }

        Texture tex = toNearestTexture(pm, true, false);
        pm.dispose();
        return tex;
    }

    // -------------------------------------------------------------------------
    // 2. BG1: Far Mossy Limestone Cavern Arches & Stalactite Ribs (320x180, tileable X)
    // -------------------------------------------------------------------------
    private static Texture buildBg1FarLimestoneArches() {
        final int w = 320;
        final int h = 180;
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        pm.setColor(0, 0, 0, 0);
        pm.fill();

        Color rockDark = Color.valueOf("091b1f");
        Color rockMid = Color.valueOf("0f282b");
        Color rockLit = Color.valueOf("173a39");
        Color mossRim = Color.valueOf("215145");
        Color mistLow = new Color(0.14f, 0.36f, 0.34f, 0.34f);

        // Precompute periodic ceiling arch, floor karst ridge, and 3 distant pillars (seamless X)
        float[] ceilY = new float[w];
        float[] floorY = new float[w];
        for (int x = 0; x < w; x++) {
            float a = (x / (float) w) * MathUtils.PI2;
            // Vaulted ceiling with hanging stalactite ribs
            float arch = 28f
                    + 15f * MathUtils.sin(a * 2f + 0.3f)
                    + 8f * MathUtils.cos(a * 4f - 0.8f)
                    + 4f * MathUtils.sin(a * 9f + 1.1f);
            // Sharp pixel stalactite teeth on high-frequency ridges
            float tooth = Math.max(0f, MathUtils.sin(a * 17f + 0.5f) * MathUtils.cos(a * 7f)) * 12f;
            ceilY[x] = MathUtils.clamp(arch + tooth, 10f, 74f);

            // Distant terraced mossy limestone floor horizon
            float terrace = 142f
                    + 11f * MathUtils.cos(a * 2f - 0.6f)
                    + 6f * MathUtils.sin(a * 5f + 0.9f)
                    + 3f * MathUtils.cos(a * 11f);
            // Slight stepping quantization for limestone strata look
            floorY[x] = Math.round(terrace / 3f) * 3f;
        }

        // Far cave column anchors (x center, half-width)
        int[][] columns = {
                {46, 13},
                {154, 17},
                {264, 12}
        };

        for (int x = 0; x < w; x++) {
            float a = (x / (float) w) * MathUtils.PI2;
            int cEnd = (int) ceilY[x];
            int fStart = (int) floorY[x];

            // Check column membership with organic rock wobble
            boolean inCol = false;
            float colShade = 0f;
            for (int[] col : columns) {
                int dx = wrappedDelta(x, col[0], w);
                float wobble = MathUtils.sin((x * 0.12f) + col[0]) * 1.5f;
                int halfW = col[1];
                if (Math.abs(dx) <= halfW + (int) wobble) {
                    inCol = true;
                    colShade = (dx + halfW) / (float) Math.max(1, halfW * 2); // 0 left, 1 right
                    break;
                }
            }

            for (int y = 0; y < h; y++) {
                float bayer = (BAYER4[y & 3][x & 3] + 0.5f) / 16f;
                if (y <= cEnd) {
                    // Ceiling limestone mass with subtle vertical rib shading
                    boolean litEdge = (y >= cEnd - 2);
                    boolean rib = MathUtils.sin(a * 6f + y * 0.04f) > 0.35f;
                    pm.setColor(litEdge ? rockLit : (rib ? rockMid : rockDark));
                    pm.drawPixel(x, y);
                } else if (y >= fStart) {
                    // Distant mossy cavern floor
                    if (y <= fStart + 2) {
                        pm.setColor(mossRim);
                    } else if (y <= fStart + 9) {
                        pm.setColor(((y - fStart) / 9f > bayer) ? rockMid : rockLit);
                    } else {
                        pm.setColor(rockDark);
                    }
                    pm.drawPixel(x, y);
                } else if (inCol) {
                    // Distant carved/natural stone column spanning ceiling to floor
                    // Taper slightly in the middle like karst formations
                    float midT = Math.abs((y - h * 0.5f) / (h * 0.5f));
                    int extraPinch = (int) ((1f - midT) * 3f);
                    boolean carvedBand = (y % 18 == 0 || y % 18 == 1);
                    if (colShade < 0.18f + extraPinch * 0.02f) {
                        pm.setColor(carvedBand ? mossRim : rockLit);
                    } else if (colShade < 0.55f) {
                        pm.setColor(carvedBand ? rockLit : rockMid);
                    } else {
                        pm.setColor(rockDark);
                    }
                    pm.drawPixel(x, y);
                } else if (y >= fStart - 16) {
                    // Soft subterranean mist shelf hugging the distant floor
                    float m = 1f - (fStart - y) / 16f;
                    if (m * 0.65f > bayer) {
                        pm.setColor(mistLow);
                        pm.drawPixel(x, y);
                    }
                }
            }
        }

        Texture tex = toNearestTexture(pm, true, false);
        pm.dispose();
        return tex;
    }

    // -------------------------------------------------------------------------
    // 3. BG2: Midground Pillars, Draped Vines, Glowing Moss & Distant Waterfalls (320x180, tileable X)
    // -------------------------------------------------------------------------
    private static Texture buildBg2MidPillarsAndVines() {
        final int w = 320;
        final int h = 180;
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        pm.setColor(0, 0, 0, 0);
        pm.fill();

        Color rockDeep = Color.valueOf("0c2023");
        Color rockMid = Color.valueOf("132f31");
        Color rockLit = Color.valueOf("1e4642");
        Color mossDark = Color.valueOf("1f563e");
        Color mossBright = Color.valueOf("368c5b");
        Color glowMoss = Color.valueOf("66e09a");
        Color vineDark = Color.valueOf("174432");
        Color vineMid = Color.valueOf("29704c");
        Color vineGlow = Color.valueOf("5ce096");
        Color wfBody = new Color(0.26f, 0.72f, 0.72f, 0.24f);
        Color wfFoam = new Color(0.68f, 0.96f, 0.92f, 0.34f);

        // Distant faint waterfall ribbons behind the midground rock pillars
        int[] wfCenters = {104, 232};
        int[] wfWidths = {8, 6};
        for (int k = 0; k < wfCenters.length; k++) {
            int cx = wfCenters[k];
            int half = wfWidths[k] / 2;
            for (int y = 20; y < 166; y++) {
                for (int dx = -half; dx <= half; dx++) {
                    int px = (cx + dx + w) % w;
                    boolean streak = ((dx == -1 && (y + 3) % 9 < 5) || (dx == 1 && (y + 7) % 11 < 4));
                    pm.setColor(streak ? wfFoam : wfBody);
                    pm.drawPixel(px, y);
                }
            }
        }

        // Midground sculpted cavern ceiling & floor ledges + organic mossy pillars
        float[] ceilY = new float[w];
        float[] floorY = new float[w];
        for (int x = 0; x < w; x++) {
            float a = (x / (float) w) * MathUtils.PI2;
            ceilY[x] = 20f
                    + 12f * MathUtils.cos(a * 2f + 1.4f)
                    + 7f * MathUtils.sin(a * 3f - 0.4f)
                    + 4f * MathUtils.cos(a * 8f);
            floorY[x] = 152f
                    + 10f * MathUtils.sin(a * 2f + 0.5f)
                    + 5f * MathUtils.cos(a * 4f + 1.2f);
        }

        // 2 bold midground pillars with overhanging arches (leaving wide airy windows between)
        int[][] pillars = {
                {24, 19},
                {186, 22}
        };

        for (int x = 0; x < w; x++) {
            int cEnd = (int) ceilY[x];
            int fStart = (int) floorY[x];

            for (int y = 0; y < h; y++) {
                float bayer = (BAYER4[y & 3][x & 3] + 0.5f) / 16f;
                boolean solid = (y <= cEnd || y >= fStart);
                boolean isFloor = (y >= fStart);
                boolean isPillar = false;
                float pillarEdge = 0.5f;

                if (!solid) {
                    for (int[] p : pillars) {
                        int dx = wrappedDelta(x, p[0], w);
                        // Flared top and bottom like natural cavern columns
                        float yNorm = Math.abs((y - 90f) / 90f);
                        float flare = yNorm * yNorm * 14f;
                        float ridge = MathUtils.sin(y * 0.16f + p[0]) * 2.2f;
                        float halfW = p[1] + flare + ridge;
                        if (Math.abs(dx) <= halfW) {
                            solid = true;
                            isPillar = true;
                            pillarEdge = (dx + halfW) / Math.max(1f, halfW * 2f);
                            break;
                        }
                    }
                }

                if (!solid) continue;

                if (isFloor) {
                    int depth = y - fStart;
                    if (depth == 0) {
                        pm.setColor(((x * 7 + y) % 11 == 0) ? glowMoss : mossBright);
                    } else if (depth <= 3) {
                        pm.setColor(depth == 1 ? mossBright : mossDark);
                    } else if (depth <= 8) {
                        pm.setColor((depth / 8f > bayer) ? rockMid : rockLit);
                    } else {
                        pm.setColor(rockDeep);
                    }
                } else if (isPillar) {
                    // Lit left face, shaded right face, mossy strata bands
                    boolean stratum = (y % 14 == 0) || (y % 14 == 1 && pillarEdge < 0.45f);
                    if (pillarEdge < 0.14f) {
                        pm.setColor(stratum ? mossBright : rockLit);
                    } else if (pillarEdge < 0.42f) {
                        pm.setColor(stratum ? mossDark : rockMid);
                    } else {
                        pm.setColor(rockDeep);
                    }
                } else {
                    // Ceiling overhang
                    int fromEdge = cEnd - y;
                    if (fromEdge <= 1) {
                        pm.setColor(mossDark);
                    } else if (fromEdge <= 5) {
                        pm.setColor(rockLit);
                    } else if (fromEdge <= 12) {
                        pm.setColor(rockMid);
                    } else {
                        pm.setColor(rockDeep);
                    }
                }
                pm.drawPixel(x, y);
            }
        }

        // Draped vine curtains with leaf clusters and glowing spore berries hanging from ceiling
        int[] vineX = {58, 74, 86, 124, 138, 152, 224, 248, 266, 286, 302};
        int[] vineLen = {44, 28, 56, 36, 62, 30, 48, 34, 58, 40, 26};
        for (int i = 0; i < vineX.length; i++) {
            int baseX = vineX[i];
            int startY = Math.max(4, (int) ceilY[baseX] - 2);
            int len = vineLen[i];
            for (int dy = 0; dy < len; dy++) {
                int y = startY + dy;
                if (y >= h - 18) break;
                int sway = Math.round(MathUtils.sin(dy * 0.13f + i * 1.7f) * 1.6f);
                int px = (baseX + sway + w) % w;
                pm.setColor((dy % 5 == 0) ? vineMid : vineDark);
                pm.drawPixel(px, y);
                // Small alternating pixel leaves
                if (dy > 4 && dy % 6 == 0) {
                    int side = ((dy / 6 + i) % 2 == 0) ? 1 : -1;
                    int lx = (px + side + w) % w;
                    pm.setColor(vineMid);
                    pm.drawPixel(lx, y);
                    pm.drawPixel(lx, y + 1);
                }
                // Glowing cave-berry tip at bottom of longer vines
                if (dy == len - 1 || (dy == len / 2 && len >= 44)) {
                    pm.setColor(vineGlow);
                    pm.drawPixel(px, y);
                    if (dy == len - 1 && y + 1 < h) {
                        pm.drawPixel(px, y + 1);
                    }
                }
            }
        }

        // Scattered bioluminescent moss patches nestled on pillar ledges & floor crevices
        int[][] glowSpots = {
                {16, 108}, {32, 72}, {176, 94}, {198, 128}, {68, 156}, {140, 150}, {252, 158}, {296, 149}
        };
        for (int[] spot : glowSpots) {
            int gx = spot[0];
            int gy = spot[1];
            pm.setColor(mossBright);
            pm.drawPixel((gx - 1 + w) % w, gy);
            pm.drawPixel((gx + 1) % w, gy);
            pm.setColor(glowMoss);
            pm.drawPixel(gx, gy);
            pm.drawPixel(gx, Math.max(0, gy - 1));
        }

        Texture tex = toNearestTexture(pm, true, false);
        pm.dispose();
        return tex;
    }

    // -------------------------------------------------------------------------
    // 4. FX0: Additive Bioluminescent Spore-Mist & Light-Dust Band (320x180, tileable X & Y)
    // -------------------------------------------------------------------------
    private static Texture buildFx0BioluminescentMist() {
        final int w = 320;
        final int h = 180;
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        pm.setColor(0, 0, 0, 0);
        pm.fill();

        Color mistJade = new Color(0.24f, 0.88f, 0.68f, 0.16f);
        Color mistGold = new Color(0.76f, 0.98f, 0.64f, 0.18f);
        Color sporeBright = new Color(0.72f, 1.0f, 0.84f, 0.85f);
        Color sporeGold = new Color(1.0f, 0.94f, 0.66f, 0.78f);

        // Soft seamless diagonal humidity mist ribbons (ordered Bayer dither)
        for (int y = 0; y < h; y++) {
            float ay = (y / (float) h) * MathUtils.PI2;
            for (int x = 0; x < w; x++) {
                float ax = (x / (float) w) * MathUtils.PI2;
                float wave1 = MathUtils.sin(ax * 2f + ay * 1f + 0.5f);
                float wave2 = MathUtils.cos(ax * 3f - ay * 2f + 1.7f);
                float density = (wave1 * 0.55f + wave2 * 0.45f) * 0.5f + 0.5f;
                if (density > 0.64f) {
                    float band = (density - 0.64f) / 0.36f;
                    float bayer = (BAYER4[y & 3][x & 3] + 0.5f) / 16f;
                    if (band * 0.65f > bayer) {
                        pm.setColor(wave1 > 0.25f ? mistGold : mistJade);
                        pm.drawPixel(x, y);
                    }
                }
            }
        }

        // Deterministic drifting bioluminescent spore motes & tiny 3x3 cross glints
        int seed = 1337;
        for (int i = 0; i < 68; i++) {
            seed = seed * 1664525 + 1013904223;
            int sx = ((seed >>> 16) & 0x7fff) % w;
            seed = seed * 1664525 + 1013904223;
            int sy = ((seed >>> 16) & 0x7fff) % h;
            boolean warm = (i % 3 == 0);
            pm.setColor(warm ? sporeGold : sporeBright);
            pm.drawPixel(sx, sy);
            if (i % 4 == 0) {
                // Soft 3x3 cross sparkle
                Color halo = warm
                        ? new Color(1.0f, 0.92f, 0.60f, 0.32f)
                        : new Color(0.45f, 1.0f, 0.80f, 0.32f);
                pm.setColor(halo);
                pm.drawPixel((sx + 1) % w, sy);
                pm.drawPixel((sx - 1 + w) % w, sy);
                pm.drawPixel(sx, (sy + 1) % h);
                pm.drawPixel(sx, (sy - 1 + h) % h);
            }
        }

        Texture tex = toNearestTexture(pm, true, true);
        pm.dispose();
        return tex;
    }

    // -------------------------------------------------------------------------
    // 5. Soft Radial Screen Vignette (64x64, Linear filter for smooth screen-edge frame)
    // -------------------------------------------------------------------------
    private static Texture buildVignetteTexture() {
        final int size = 64;
        Pixmap pm = new Pixmap(size, size, Pixmap.Format.RGBA8888);
        for (int y = 0; y < size; y++) {
            float ny = (y / (float) (size - 1)) * 2f - 1f;
            for (int x = 0; x < size; x++) {
                float nx = (x / (float) (size - 1)) * 2f - 1f;
                float dist = (float) Math.sqrt(nx * nx * 0.85f + ny * ny * 1.05f);
                float edge = MathUtils.clamp((dist - 0.58f) / 0.72f, 0f, 1f);
                float alpha = edge * edge * 0.78f;
                pm.setColor(0.015f, 0.045f, 0.055f, alpha);
                pm.drawPixel(x, y);
            }
        }
        Texture tex = new Texture(pm);
        tex.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        pm.dispose();
        return tex;
    }

    // -------------------------------------------------------------------------
    // 6. Dash Crystal Sprites (16x16 crisp pixel-art emerald/cyan diamond)
    // -------------------------------------------------------------------------
    private static Texture buildDashCrystalFull() {
        Pixmap pm = new Pixmap(16, 16, Pixmap.Format.RGBA8888);
        pm.setColor(0, 0, 0, 0);
        pm.fill();

        // Faceted diamond sprite map (16x16):
        // O = dark teal outline, D = deep emerald, M = bright jade, L = cyan-emerald light, W = white highlight, G = outer glint
        String[] art = {
                ".......G........",
                ".......O........",
                "......OLO.......",
                ".....OWWLO......",
                "....OWWLLMO.....",
                "...OWWLLMMDO....",
                "..OWWLLMMMDD0...",
                ".GOWLLMMMMDD0G..",
                "..OLLMMMMDDDO...",
                "...OLMMMDDDO....",
                "....OMMDDDO.....",
                ".....OMDDO......",
                "......ODO.......",
                ".......O........",
                ".......G........",
                "................"
        };

        Color outline = Color.valueOf("092424");
        Color deep = Color.valueOf("157d56");
        Color mid = Color.valueOf("29cc7c");
        Color light = Color.valueOf("7cf7c0");
        Color white = Color.valueOf("f2fff9");
        Color glint = new Color(0.68f, 1.0f, 0.88f, 0.65f);

        for (int y = 0; y < 16; y++) {
            String row = art[y];
            for (int x = 0; x < 16; x++) {
                char c = row.charAt(x);
                switch (c) {
                    case 'O':
                    case '0':
                        pm.setColor(outline); pm.drawPixel(x, y); break;
                    case 'D': pm.setColor(deep);    pm.drawPixel(x, y); break;
                    case 'M': pm.setColor(mid);     pm.drawPixel(x, y); break;
                    case 'L': pm.setColor(light);   pm.drawPixel(x, y); break;
                    case 'W': pm.setColor(white);   pm.drawPixel(x, y); break;
                    case 'G': pm.setColor(glint);   pm.drawPixel(x, y); break;
                    default: break;
                }
            }
        }

        Texture tex = toNearestTexture(pm, false, false);
        pm.dispose();
        return tex;
    }

    private static Texture buildDashCrystalOutline() {
        Pixmap pm = new Pixmap(16, 16, Pixmap.Format.RGBA8888);
        pm.setColor(0, 0, 0, 0);
        pm.fill();

        // Dashed diamond outline + subtle translucent inner ghost when recharging
        String[] art = {
                "................",
                ".......#........",
                "......#.#.......",
                ".....#...#......",
                "................",
                "...#...g...#....",
                "..#...ggg...#...",
                "..#..ggggg..#...",
                ".....ggggg......",
                "...#..ggg..#....",
                "....#..g..#.....",
                "................",
                "......#.#.......",
                ".......#........",
                "................",
                "................"
        };

        Color dashRim = new Color(0.46f, 0.94f, 0.74f, 0.85f);
        Color innerGhost = new Color(0.22f, 0.65f, 0.52f, 0.24f);

        for (int y = 0; y < 16; y++) {
            String row = art[y];
            for (int x = 0; x < row.length() && x < 16; x++) {
                char c = row.charAt(x);
                if (c == '#') {
                    pm.setColor(dashRim);
                    pm.drawPixel(x, y);
                } else if (c == 'g') {
                    pm.setColor(innerGhost);
                    pm.drawPixel(x, y);
                }
            }
        }

        Texture tex = toNearestTexture(pm, false, false);
        pm.dispose();
        return tex;
    }

    // -------------------------------------------------------------------------
    // 7. Tutorial Cave Frog Sprites (16x16 crisp pixel art, facing RIGHT)
    // -------------------------------------------------------------------------
    private static Texture buildFrogIdle() {
        String[] art = {
                "................",
                "................",
                "................",
                "................",
                ".......OO.OO....",
                "......OYKOYKO...",
                "......OYWOYWO...",
                ".....OOGGGGOO...",
                "....OGLLGGGGGO..",
                "...OGLLGGGGGGGO.",
                "...OGGGGGGGCCCO.",
                "..ODGGGGGGCCCCO.",
                "..ODDDGGGGCCCO..",
                "..ODDODGGGGOO...",
                "..O..O.O..OO....",
                "................"
        };
        return buildFrogFromMap(art);
    }

    private static Texture buildFrogBlink() {
        String[] art = {
                "................",
                "................",
                "................",
                "................",
                "................",
                ".......OO.OO....",
                "......OOKOOKO...",
                ".....OOGGGGOO...",
                "....OGLLGGGGGO..",
                "...OGLLGGGGGGGO.",
                "...OGGGGGGGCCCO.",
                "..ODGGGGGGCCCCO.",
                "..ODDDGGGGCCCO..",
                "..ODDODGGGGOO...",
                "..O..O.O..OO....",
                "................"
        };
        return buildFrogFromMap(art);
    }

    private static Texture buildFrogCroak() {
        // Head tilted proudly up with inflated glowing golden-cream throat sac + tiny sound spark
        String[] art = {
                "................",
                "..............S.",
                ".............S..",
                ".......OO.OO....",
                "......OYKOOKO...",
                "......OYGOGGO...",
                ".....OOGGGGGO...",
                "....OGLLGGGGGO..",
                "...OGLLGGGGGSSO.",
                "...OGGGGGGGSSSWO",
                "..ODGGGGGGGSSSWO",
                "..ODDDGGGGGGSSSO",
                "..ODDDGGGGGGSSO.",
                "..ODDODGGGGOOO..",
                "..O..O.O..OO....",
                "................"
        };
        return buildFrogFromMap(art);
    }

    private static Texture buildFrogHop() {
        // Dynamic mid-air leaping frog stretching diagonally up-right
        String[] art = {
                "................",
                "................",
                ".........OO.OO..",
                "........OYKOYKO.",
                "........OYWOYWO.",
                ".......OGGGGGGO.",
                "......OGLLGGGGGO",
                ".....OGLLGGGGCCO",
                "....ODGGGGGGCCOO",
                "...ODDDGGGGCCO..",
                "..OD..ODDGGGO.O.",
                ".OD....O...O..O.",
                ".O..............",
                "................",
                "................",
                "................"
        };
        return buildFrogFromMap(art);
    }

    private static Texture buildFrogFromMap(String[] art) {
        Pixmap pm = new Pixmap(16, 16, Pixmap.Format.RGBA8888);
        pm.setColor(0, 0, 0, 0);
        pm.fill();

        Color outline = Color.valueOf("0a1e16"); // Deep mossy outline
        Color dark = Color.valueOf("1b6e3c");    // Shaded hind haunch
        Color body = Color.valueOf("32ab58");    // Lush emerald-jade skin
        Color light = Color.valueOf("74e87c");   // Bright lime-jade dorsal highlight
        Color belly = Color.valueOf("d6f5b0");   // Pale chartreuse belly
        Color eyeGold = Color.valueOf("ffd848"); // Golden iris
        Color pupil = Color.valueOf("101c16");   // Crisp dark pupil
        Color glint = Color.valueOf("fffef2");   // Specular glint
        Color sac = Color.valueOf("ffe570");     // Glowing croak throat sac

        for (int y = 0; y < 16; y++) {
            String row = art[y];
            for (int x = 0; x < 16; x++) {
                char c = row.charAt(x);
                switch (c) {
                    case 'O': pm.setColor(outline); pm.drawPixel(x, y); break;
                    case 'D': pm.setColor(dark);    pm.drawPixel(x, y); break;
                    case 'G': pm.setColor(body);    pm.drawPixel(x, y); break;
                    case 'L': pm.setColor(light);   pm.drawPixel(x, y); break;
                    case 'C': pm.setColor(belly);   pm.drawPixel(x, y); break;
                    case 'Y': pm.setColor(eyeGold); pm.drawPixel(x, y); break;
                    case 'K': pm.setColor(pupil);   pm.drawPixel(x, y); break;
                    case 'W': pm.setColor(glint);   pm.drawPixel(x, y); break;
                    case 'S': pm.setColor(sac);     pm.drawPixel(x, y); break;
                    default: break;
                }
            }
        }

        Texture tex = toNearestTexture(pm, false, false);
        pm.dispose();
        return tex;
    }

    private static int wrappedDelta(int x, int center, int width) {
        int d = x - center;
        if (d > width / 2) d -= width;
        if (d < -width / 2) d += width;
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

    public static void dispose() {
        if (!loaded) return;
        loaded = false;
        Texture[] all = {
                bg0, bg1, bg2, fx0, vignette,
                dashCrystalFull, dashCrystalOutline,
                frogIdle, frogBlink, frogCroak, frogHop
        };
        for (Texture t : all) {
            if (t != null) t.dispose();
        }
        bg0 = bg1 = bg2 = fx0 = vignette = null;
        dashCrystalFull = dashCrystalOutline = null;
        frogIdle = frogBlink = frogCroak = frogHop = null;
    }
}
