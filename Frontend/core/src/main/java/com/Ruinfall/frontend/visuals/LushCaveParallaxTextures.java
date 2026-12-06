package com.Ruinfall.frontend.visuals;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.MathUtils;

/**
 * Purely programmatic crisp pixel-art textures for Stage 1 (Lush Caves),
 * generated via LibGDX {@link Pixmap} with Nearest-neighbor filtering.
 *
 * Delivers Celeste Chapter 6's iconic high-contrast warm-vs-cool cavern aesthetic:
 * warm golden-amber / honey-ochre sunlit cenote haze (bg0), layered cavern arches with
 * giant diagonal burgundy/plum crystal clusters (bg1), deep forest-emerald leafy canopy
 * silhouettes & hanging vines (bg2), sunlit dust & spore mist (fx0), plus crisp 16x16
 * Dash Crystal and Tutorial Cave Frog sprites.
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

    // 16x16 Ancient Pickaxe item sprite & 4-frame 28x28 sweeping pickaxe swing arc
    public static Texture pickaxeItem;
    public static Texture[] pickaxeSwingFrames;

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
        if (Gdx.graphics == null || Gdx.gl == null) return;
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

        pickaxeItem = buildPickaxeItem();
        pickaxeSwingFrames = buildPickaxeSwingFrames();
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
    public static Texture getPickaxeItem() { ensureLoaded(); return pickaxeItem; }
    public static Texture[] getPickaxeSwingFrames() { ensureLoaded(); return pickaxeSwingFrames; }

    // -------------------------------------------------------------------------
    // 1. BG0: Warm Golden-Amber / Honey-Ochre Sunlit Cenote Cavern Glow (320x180)
    // -------------------------------------------------------------------------
    private static Texture buildBg0CavernAtmosphere() {
        final int w = 320;
        final int h = 180;
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);

        // Rich warm golden-amber / honey-ochre cavern sky transitioning from burnt-sienna
        // upper vault -> luminous honey-gold sunlit opening -> warm olive-teal subterranean depths
        Color[] stops = {
                Color.valueOf("542024"), // y = 0   (warm deep sienna-plum ceiling haze)
                Color.valueOf("9c3c28"), // upper terracotta glow
                Color.valueOf("d66e2c"), // warm amber sunset canyon
                Color.valueOf("f0a338"), // rich honey-ochre sunlit heart
                Color.valueOf("f7c954"), // luminous golden sunlit cavern center
                Color.valueOf("d4983f"), // lower golden-ochre transition
                Color.valueOf("736339"), // warm mossy-olive lower haze
                Color.valueOf("2d423c")  // y = 179 (deep warm olive-teal cavern floor depth)
        };
        Color sunGold = Color.valueOf("fde276");
        Color sunCream = Color.valueOf("fff3b0");
        Color ceilingVault = Color.valueOf("36121b");
        Color warmCloud = Color.valueOf("f5b247");

        Color tmp = new Color();
        for (int y = 0; y < h; y++) {
            float ty = y / (float) (h - 1);
            for (int x = 0; x < w; x++) {
                float tx = x / (float) w;

                // Two luminous golden sunlit cenote openings (seamless X via wrappedDelta)
                float dx1 = wrappedDelta(x, 102, w) / 82f;
                float dy1 = (y - 98f) / 64f;
                float dome1 = Math.max(0f, 1f - (dx1 * dx1 + dy1 * dy1));

                float dx2 = wrappedDelta(x, 252, w) / 72f;
                float dy2 = (y - 84f) / 58f;
                float dome2 = Math.max(0f, 1f - (dx2 * dx2 + dy2 * dy2)) * 0.92f;

                float dome = Math.max(dome1, dome2);

                // Subtle diagonal warm sunlight shafts cutting across the cavern
                float shaftCoord = tx * MathUtils.PI2 * 2f + ty * 2.1f;
                float shaft = Math.max(0f, MathUtils.sin(shaftCoord)) * Math.max(0f, 1f - Math.abs(ty - 0.48f) * 1.9f);

                // Quantized pixel-art ordered Bayer dithering across stops
                float scaled = MathUtils.clamp(ty * (stops.length - 1), 0f, stops.length - 1.001f);
                int idx = (int) scaled;
                float frac = scaled - idx;
                float bayer = (BAYER4[y & 3][x & 3] + 0.5f) / 16f;
                int pick = (frac > bayer && idx < stops.length - 1) ? idx + 1 : idx;
                tmp.set(stops[pick]);

                // Warm sunlit cenote bloom (dithered pixel-art transition)
                if (dome > 0.06f) {
                    if (dome * 0.85f > bayer * 0.65f) {
                        tmp.lerp(sunGold, MathUtils.clamp(0.55f * dome, 0f, 0.68f));
                    }
                    if (dome > 0.54f && (dome - 0.54f) * 2.1f > bayer) {
                        tmp.lerp(sunCream, 0.42f);
                    }
                }

                // Soft warm cloud/haze bands drifting through the honey-gold sky
                float bandWave = MathUtils.sin(tx * MathUtils.PI2 * 3f + ty * 5.2f)
                        + 0.5f * MathUtils.cos(tx * MathUtils.PI2 * 5f - ty * 3.1f);
                if (ty > 0.25f && ty < 0.78f && bandWave > 0.75f) {
                    if ((bandWave - 0.75f) * 0.65f > bayer * 0.75f) {
                        tmp.lerp(warmCloud, 0.24f);
                    }
                }

                // Diagonal sunbeam lift
                if (shaft > 0.35f && (shaft - 0.35f) * 0.9f > bayer) {
                    tmp.lerp(sunGold, 0.22f);
                }

                // Very distant warm-plum cavern ceiling arch framing top edge
                float ceilingEdge = 15f
                        + 9f * MathUtils.cos(tx * MathUtils.PI2 * 2f + 0.4f)
                        + 4f * MathUtils.sin(tx * MathUtils.PI2 * 5f)
                        - dome * 12f;
                if (y < ceilingEdge) {
                    float depth = (ceilingEdge - y) / 5f;
                    if (depth > 1f || depth > bayer) {
                        tmp.set(ceilingVault);
                    }
                }

                pm.setColor(tmp);
                pm.drawPixel(x, y);
            }
        }

        // Tiny warm sunlit dust specks suspended in the amber glow (like Celeste Ch. 6)
        int seed = 4242;
        Color speckBright = Color.valueOf("fff4c2");
        Color speckRose = Color.valueOf("ff9cb8");
        for (int i = 0; i < 28; i++) {
            seed = seed * 1664525 + 1013904223;
            int sx = ((seed >>> 16) & 0x7fff) % w;
            seed = seed * 1664525 + 1013904223;
            int sy = 26 + (((seed >>> 16) & 0x7fff) % (h - 56));
            pm.setColor((i % 4 == 0) ? speckRose : speckBright);
            pm.drawPixel(sx, sy);
        }

        // Subtle dimmed dark-teal/obsidian crystal shards embedded in the leafy canopy pillars
        Color bgCrysOut = Color.valueOf("070c16");
        Color bgCrysDk  = Color.valueOf("111b2e");
        Color bgCrysMd  = Color.valueOf("182d44");
        Color bgCrysLit = Color.valueOf("224456");
        Color bgCrysRim = Color.valueOf("336370");
        drawBurgundyCrystalShard(pm, w, h, 36, 98, 52, 82, 4.2f, bgCrysOut, bgCrysDk, bgCrysMd, bgCrysLit, bgCrysRim);
        drawBurgundyCrystalShard(pm, w, h, 38, 106, 50, 96, 3.2f, bgCrysOut, bgCrysDk, bgCrysMd, bgCrysLit, bgCrysRim);
        drawBurgundyCrystalShard(pm, w, h, 166, 112, 150, 96, 4.2f, bgCrysOut, bgCrysDk, bgCrysMd, bgCrysLit, bgCrysRim);
        drawBurgundyCrystalShard(pm, w, h, 168, 120, 156, 110, 3.0f, bgCrysOut, bgCrysDk, bgCrysMd, bgCrysLit, bgCrysRim);

        Texture tex = toNearestTexture(pm, true, false);
        pm.dispose();
        return tex;
    }

    // -------------------------------------------------------------------------
    // 2. BG1: Layered Cavern Silhouettes + Giant Diagonal Burgundy/Plum Crystals (320x180, tileable X)
    // -------------------------------------------------------------------------
    private static Texture buildBg1FarLimestoneArches() {
        final int w = 320;
        final int h = 180;
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        pm.setColor(0, 0, 0, 0);
        pm.fill();

        // Warm deep-plum / umber cavern silhouettes so they sit harmoniously in the amber light
        Color rockDark = Color.valueOf("3a1221");
        Color rockMid = Color.valueOf("571c2b");
        Color rockLit = Color.valueOf("7c2d35");
        Color rimWarm = Color.valueOf("b5523b");
        Color mistLow = new Color(0.95f, 0.72f, 0.36f, 0.24f);

        // Precompute periodic jagged cavern ceiling arches & far terraced canyon floor (seamless X)
        float[] ceilY = new float[w];
        float[] floorY = new float[w];
        for (int x = 0; x < w; x++) {
            float a = (x / (float) w) * MathUtils.PI2;
            float arch = 24f
                    + 16f * MathUtils.sin(a * 2f + 0.35f)
                    + 9f * MathUtils.cos(a * 4f - 0.7f)
                    + 4f * MathUtils.sin(a * 9f + 1.1f);
            float tooth = Math.max(0f, MathUtils.sin(a * 15f + 0.4f) * MathUtils.cos(a * 6f)) * 14f;
            ceilY[x] = MathUtils.clamp(arch + tooth, 8f, 68f);

            float terrace = 148f
                    + 11f * MathUtils.cos(a * 2f - 0.5f)
                    + 6f * MathUtils.sin(a * 5f + 0.8f);
            floorY[x] = Math.round(terrace / 3f) * 3f;
        }

        // Distant sculpted canyon ribs / stalactite buttresses
        int[][] columns = {
                {42, 11},
                {206, 14}
        };

        for (int x = 0; x < w; x++) {
            float a = (x / (float) w) * MathUtils.PI2;
            int cEnd = (int) ceilY[x];
            int fStart = (int) floorY[x];

            boolean inCol = false;
            float colShade = 0f;
            for (int[] col : columns) {
                int dx = wrappedDelta(x, col[0], w);
                float wobble = MathUtils.sin((x * 0.14f) + col[0]) * 1.6f;
                int halfW = col[1];
                if (Math.abs(dx) <= halfW + (int) wobble) {
                    inCol = true;
                    colShade = (dx + halfW) / (float) Math.max(1, halfW * 2);
                    break;
                }
            }

            for (int y = 0; y < h; y++) {
                float bayer = (BAYER4[y & 3][x & 3] + 0.5f) / 16f;
                if (y <= cEnd) {
                    boolean rim = (y >= cEnd - 2);
                    boolean rib = MathUtils.sin(a * 6f + y * 0.05f) > 0.30f;
                    pm.setColor(rim ? rimWarm : (rib ? rockLit : (y < cEnd - 12 ? rockDark : rockMid)));
                    pm.drawPixel(x, y);
                } else if (y >= fStart) {
                    if (y <= fStart + 2) {
                        pm.setColor(rimWarm);
                    } else if (y <= fStart + 9) {
                        pm.setColor(((y - fStart) / 9f > bayer) ? rockMid : rockLit);
                    } else {
                        pm.setColor(rockDark);
                    }
                    pm.drawPixel(x, y);
                } else if (inCol) {
                    if (colShade < 0.18f) {
                        pm.setColor(rimWarm);
                    } else if (colShade < 0.45f) {
                        pm.setColor(rockLit);
                    } else if (colShade < 0.72f) {
                        pm.setColor(rockMid);
                    } else {
                        pm.setColor(rockDark);
                    }
                    pm.drawPixel(x, y);
                } else if (y >= fStart - 14) {
                    float m = 1f - (fStart - y) / 14f;
                    if (m * 0.58f > bayer) {
                        pm.setColor(mistLow);
                        pm.drawPixel(x, y);
                    }
                }
            }
        }

        // Iconic Giant Diagonal Burgundy / Deep Plum Crystal Formations jutting out of the
        // midground cave walls and catching warm amber-rose rim light (matching reference!)
        Color crysOutline = Color.valueOf("210514");
        Color crysDark    = Color.valueOf("4a0d2b");
        Color crysMid     = Color.valueOf("731642");
        Color crysLit     = Color.valueOf("a3265b");
        Color crysRim     = Color.valueOf("e36b7c");

        // Primary Hero Burgundy Crystal Cluster (center-left, jutting diagonally down-left & down-right)
        // Curved mineral root base
        drawBurgundyCrystalShard(pm, w, h, 114, 52, 86, 106, 10.5f, crysOutline, crysDark, crysMid, crysLit, crysRim);
        drawBurgundyCrystalShard(pm, w, h, 126, 56, 112, 118, 12.0f, crysOutline, crysDark, crysMid, crysLit, crysRim);
        drawBurgundyCrystalShard(pm, w, h, 138, 60, 148, 108, 9.0f,  crysOutline, crysDark, crysMid, crysLit, crysRim);
        drawBurgundyCrystalShard(pm, w, h, 112, 46, 104, 18, 5.5f,   crysOutline, crysDark, crysMid, crysLit, crysRim);
        drawBurgundyCrystalShard(pm, w, h, 122, 44, 134, 20, 4.5f,   crysOutline, crysDark, crysMid, crysLit, crysRim);

        // Secondary Burgundy Crystal Cluster (right cavern wall, jutting diagonally down-left)
        drawBurgundyCrystalShard(pm, w, h, 272, 42, 246, 94, 10.0f,  crysOutline, crysDark, crysMid, crysLit, crysRim);
        drawBurgundyCrystalShard(pm, w, h, 286, 48, 274, 104, 11.5f, crysOutline, crysDark, crysMid, crysLit, crysRim);
        drawBurgundyCrystalShard(pm, w, h, 298, 54, 306, 92, 8.0f,   crysOutline, crysDark, crysMid, crysLit, crysRim);

        // Lower-left smaller jutting crystal accents peeking out of the cavern wall
        drawBurgundyCrystalShard(pm, w, h, 14, 138, 34, 108, 6.5f,   crysOutline, crysDark, crysMid, crysLit, crysRim);
        drawBurgundyCrystalShard(pm, w, h, 24, 144, 48, 122, 5.5f,   crysOutline, crysDark, crysMid, crysLit, crysRim);

        // Recessed darker obsidian-amethyst crystal clusters embedded into lower cavern walls
        Color darkCrysOut = Color.valueOf("0b0c18");
        Color darkCrysDk  = Color.valueOf("181930");
        Color darkCrysMd  = Color.valueOf("262148");
        Color darkCrysLit = Color.valueOf("3a2b63");
        Color darkCrysRim = Color.valueOf("524482");
        drawBurgundyCrystalShard(pm, w, h, 178, 152, 166, 124, 5.5f, darkCrysOut, darkCrysDk, darkCrysMd, darkCrysLit, darkCrysRim);
        drawBurgundyCrystalShard(pm, w, h, 186, 154, 196, 130, 4.5f, darkCrysOut, darkCrysDk, darkCrysMd, darkCrysLit, darkCrysRim);
        drawBurgundyCrystalShard(pm, w, h, 226, 150, 214, 128, 5.0f, darkCrysOut, darkCrysDk, darkCrysMd, darkCrysLit, darkCrysRim);

        // Subtle dimmed dark-teal/obsidian crystal shards embedded in the leafy canopy pillars
        Color bgCrysOut = Color.valueOf("070c16");
        Color bgCrysDk  = Color.valueOf("111b2e");
        Color bgCrysMd  = Color.valueOf("182d44");
        Color bgCrysLit = Color.valueOf("224456");
        Color bgCrysRim = Color.valueOf("336370");
        drawBurgundyCrystalShard(pm, w, h, 36, 98, 52, 82, 4.2f, bgCrysOut, bgCrysDk, bgCrysMd, bgCrysLit, bgCrysRim);
        drawBurgundyCrystalShard(pm, w, h, 38, 106, 50, 96, 3.2f, bgCrysOut, bgCrysDk, bgCrysMd, bgCrysLit, bgCrysRim);
        drawBurgundyCrystalShard(pm, w, h, 166, 112, 150, 96, 4.2f, bgCrysOut, bgCrysDk, bgCrysMd, bgCrysLit, bgCrysRim);
        drawBurgundyCrystalShard(pm, w, h, 168, 120, 156, 110, 3.0f, bgCrysOut, bgCrysDk, bgCrysMd, bgCrysLit, bgCrysRim);

        Texture tex = toNearestTexture(pm, true, false);
        pm.dispose();
        return tex;
    }

    /**
     * Draws a crisp faceted pixel-art diagonal crystal prism (wrapping seamlessly along X).
     */
    private static void drawBurgundyCrystalShard(
            Pixmap pm, int w, int h,
            float bx, float by, float tipX, float tipY, float halfWidth,
            Color outline, Color dark, Color mid, Color lit, Color rim
    ) {
        float dx = tipX - bx;
        float dy = tipY - by;
        float len = (float) Math.sqrt(dx * dx + dy * dy);
        if (len < 2f) return;
        float ux = dx / len;
        float uy = dy / len;
        // Perpendicular unit vector
        float px = -uy;
        float py = ux;

        int minX = (int) Math.floor(Math.min(bx, tipX) - halfWidth - 3);
        int maxX = (int) Math.ceil(Math.max(bx, tipX) + halfWidth + 3);
        int minY = Math.max(0, (int) Math.floor(Math.min(by, tipY) - halfWidth - 3));
        int maxY = Math.min(h - 1, (int) Math.ceil(Math.max(by, tipY) + halfWidth + 3));

        for (int y = minY; y <= maxY; y++) {
            for (int x = minX; x <= maxX; x++) {
                float rx = x - bx;
                float ry = y - by;
                float along = rx * ux + ry * uy;     // 0 at base, len at tip
                float across = rx * px + ry * py;    // signed perpendicular distance

                if (along < -2f || along > len + 1.5f) continue;

                // Hexagonal-style crystal taper: full width up to 72% length, then sharp beveled tip
                float t = along / len;
                float widthAtT;
                if (t < 0f) {
                    widthAtT = halfWidth * (1f + t * 2.5f);
                } else if (t < 0.72f) {
                    widthAtT = halfWidth * (0.92f + 0.14f * (t / 0.72f));
                } else {
                    widthAtT = halfWidth * 1.06f * Math.max(0f, 1f - (t - 0.72f) / 0.28f);
                }
                if (widthAtT <= 0.2f) continue;

                float absA = Math.abs(across);
                if (absA > widthAtT + 1.2f) continue;

                int wx = ((x % w) + w) % w;
                if (absA > widthAtT - 0.2f || along > len - 1.1f) {
                    pm.setColor(outline);
                    pm.drawPixel(wx, y);
                } else {
                    // Faceted 3-plane crystal shading + warm amber-rose rim highlight on lit edge
                    float normA = across / Math.max(1f, widthAtT); // -1..+1
                    boolean ridgeLine = Math.abs(normA + 0.18f) < 0.10f || Math.abs(t - 0.72f) < 0.045f;
                    if (normA < -0.68f) {
                        pm.setColor(rim);
                    } else if (normA < -0.18f) {
                        pm.setColor(ridgeLine ? rim : lit);
                    } else if (normA < 0.36f) {
                        pm.setColor(ridgeLine ? lit : mid);
                    } else {
                        pm.setColor(dark);
                    }
                    pm.drawPixel(wx, y);
                }
            }
        }
    }

    // -------------------------------------------------------------------------
    // 3. BG2: Deep Forest-Emerald Leafy Canopy Arches, Gnarled Vines & Aqua Waterfalls (320x180, tileable X)
    // -------------------------------------------------------------------------
    private static Texture buildBg2MidPillarsAndVines() {
        final int w = 320;
        final int h = 180;
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        pm.setColor(0, 0, 0, 0);
        pm.fill();

        // Deep forest-emerald foliage silhouette palette (framing the warm amber cavern glow!)
        Color leafVoid   = Color.valueOf("061a12");
        Color leafDark   = Color.valueOf("0c2e1d");
        Color leafMid    = Color.valueOf("154a28");
        Color leafBright = Color.valueOf("236e34");
        Color leafRim    = Color.valueOf("3c9942");
        Color vineDark   = Color.valueOf("0a2617");
        Color vineMid    = Color.valueOf("1a572f");
        Color berryRed   = Color.valueOf("d92b3a");
        Color berryGlow  = Color.valueOf("ff786e");
        Color wfBody     = new Color(0.24f, 0.78f, 0.86f, 0.28f);
        Color wfFoam     = new Color(0.76f, 0.98f, 1.00f, 0.42f);

        // Distant shimmering aqua waterfall ribbons peeking behind the leafy canopy arches
        int[] wfCenters = {104, 232};
        int[] wfWidths = {7, 5};
        for (int k = 0; k < wfCenters.length; k++) {
            int cx = wfCenters[k];
            int half = wfWidths[k] / 2;
            for (int y = 18; y < 168; y++) {
                for (int dx = -half; dx <= half; dx++) {
                    int px = (cx + dx + w) % w;
                    boolean streak = ((dx == -1 && (y + 3) % 8 < 4) || (dx == 1 && (y + 6) % 10 < 4));
                    pm.setColor(streak ? wfFoam : wfBody);
                    pm.drawPixel(px, y);
                }
            }
        }

        // Jagged pixel-art leafy canopy ceiling & lower mossy ledges (stepped organic foliage)
        float[] ceilY = new float[w];
        float[] floorY = new float[w];
        for (int x = 0; x < w; x++) {
            float a = (x / (float) w) * MathUtils.PI2;
            float jaggedCeil = ((x / 4) % 3 == 0 ? 5f : ((x / 4) % 3 == 1 ? -3f : 2f));
            ceilY[x] = 22f
                    + 13f * MathUtils.cos(a * 2f + 1.3f)
                    + 8f * MathUtils.sin(a * 3f - 0.4f)
                    + jaggedCeil;

            float jaggedFloor = ((x / 5) % 2 == 0 ? 3f : -3f);
            floorY[x] = 150f
                    + 11f * MathUtils.sin(a * 2f + 0.5f)
                    + 6f * MathUtils.cos(a * 4f + 1.1f)
                    + jaggedFloor;
        }

        // Two bold leafy cavern arch columns (leaving wide open sunlit amber windows between!)
        int[][] pillars = {
                {22, 18},
                {184, 21}
        };

        for (int x = 0; x < w; x++) {
            int cEnd = (int) ceilY[x];
            int fStart = (int) floorY[x];

            for (int y = 0; y < h; y++) {
                boolean solid = (y <= cEnd || y >= fStart);
                boolean isFloor = (y >= fStart);
                boolean isPillar = false;
                float pillarEdge = 0.5f;

                if (!solid) {
                    for (int[] p : pillars) {
                        int dx = wrappedDelta(x, p[0], w);
                        float yNorm = Math.abs((y - 90f) / 90f);
                        float flare = yNorm * yNorm * 16f;
                        // Clustered leaf-bunch silhouette bumpiness
                        float leafBunch = (((y / 6) + (p[0] % 5)) % 3 == 0 ? 3.5f : -1.5f)
                                + MathUtils.sin(y * 0.22f + p[0]) * 2.5f;
                        float halfW = p[1] + flare + leafBunch;
                        if (Math.abs(dx) <= halfW) {
                            solid = true;
                            isPillar = true;
                            pillarEdge = (dx + halfW) / Math.max(1f, halfW * 2f);
                            break;
                        }
                    }
                }

                if (!solid) continue;

                // Leaf-cluster texture hash so solid canopy reads as lush overlapping foliage, not flat rock
                int leafHash = ((x / 3) * 17 + (y / 3) * 31 + (x + y)) & 7;

                if (isFloor) {
                    int depth = y - fStart;
                    if (depth <= 1) {
                        pm.setColor(leafHash < 3 ? leafRim : leafBright);
                    } else if (depth <= 5) {
                        pm.setColor(leafHash < 2 ? leafBright : leafMid);
                    } else if (depth <= 12) {
                        pm.setColor(leafHash < 3 ? leafMid : leafDark);
                    } else {
                        pm.setColor(leafVoid);
                    }
                } else if (isPillar) {
                    if (pillarEdge < 0.14f || pillarEdge > 0.88f) {
                        pm.setColor(leafHash < 4 ? leafBright : leafRim);
                    } else if (pillarEdge < 0.34f || pillarEdge > 0.72f) {
                        pm.setColor(leafHash < 3 ? leafMid : leafDark);
                    } else {
                        pm.setColor(leafHash < 2 ? leafDark : leafVoid);
                    }
                } else {
                    int fromEdge = cEnd - y;
                    if (fromEdge <= 2) {
                        pm.setColor(leafHash < 4 ? leafRim : leafBright);
                    } else if (fromEdge <= 6) {
                        pm.setColor(leafHash < 3 ? leafBright : leafMid);
                    } else if (fromEdge <= 13) {
                        pm.setColor(leafHash < 3 ? leafMid : leafDark);
                    } else {
                        pm.setColor(leafVoid);
                    }
                }
                pm.drawPixel(x, y);
            }
        }

        // Gnarled hanging vine curtains with crisp dark-green leaves & occasional crimson cave berries
        int[] vineX = {56, 72, 86, 126, 140, 154, 224, 246, 264, 286, 304};
        int[] vineLen = {46, 28, 54, 34, 58, 28, 46, 32, 54, 38, 26};
        for (int i = 0; i < vineX.length; i++) {
            int baseX = vineX[i];
            int startY = Math.max(4, (int) ceilY[baseX] - 2);
            int len = vineLen[i];
            for (int dy = 0; dy < len; dy++) {
                int y = startY + dy;
                if (y >= h - 18) break;
                int sway = Math.round(MathUtils.sin(dy * 0.14f + i * 1.7f) * 1.8f);
                int px = (baseX + sway + w) % w;
                pm.setColor((dy % 4 == 0) ? vineMid : vineDark);
                pm.drawPixel(px, y);
                if (dy > 4 && dy % 5 == 0) {
                    int side = ((dy / 5 + i) % 2 == 0) ? 1 : -1;
                    int lx = (px + side + w) % w;
                    pm.setColor(leafBright);
                    pm.drawPixel(lx, y);
                    pm.setColor(vineMid);
                    pm.drawPixel(lx, y + 1);
                }
                // Tiny crimson-red cave berries on select vines
                if ((i % 2 == 0) && (dy == len - 1 || (dy == len / 2 && len >= 42))) {
                    pm.setColor(berryRed);
                    pm.drawPixel(px, y);
                    if (y + 1 < h) pm.drawPixel(px, y + 1);
                    pm.setColor(berryGlow);
                    pm.drawPixel((px - 1 + w) % w, y);
                }
            }
        }

        // Subtle dimmed dark-teal/obsidian crystal shards embedded in the leafy canopy pillars
        Color bgCrysOut = Color.valueOf("070c16");
        Color bgCrysDk  = Color.valueOf("111b2e");
        Color bgCrysMd  = Color.valueOf("182d44");
        Color bgCrysLit = Color.valueOf("224456");
        Color bgCrysRim = Color.valueOf("336370");
        drawBurgundyCrystalShard(pm, w, h, 36, 98, 52, 82, 4.2f, bgCrysOut, bgCrysDk, bgCrysMd, bgCrysLit, bgCrysRim);
        drawBurgundyCrystalShard(pm, w, h, 38, 106, 50, 96, 3.2f, bgCrysOut, bgCrysDk, bgCrysMd, bgCrysLit, bgCrysRim);
        drawBurgundyCrystalShard(pm, w, h, 166, 112, 150, 96, 4.2f, bgCrysOut, bgCrysDk, bgCrysMd, bgCrysLit, bgCrysRim);
        drawBurgundyCrystalShard(pm, w, h, 168, 120, 156, 110, 3.0f, bgCrysOut, bgCrysDk, bgCrysMd, bgCrysLit, bgCrysRim);

        Texture tex = toNearestTexture(pm, true, false);
        pm.dispose();
        return tex;
    }

    // -------------------------------------------------------------------------
    // 4. FX0: Additive Warm Sunlit Dust-Haze & Multi-Tone Cavern Motes (320x180, tileable X & Y)
    // -------------------------------------------------------------------------
    private static Texture buildFx0BioluminescentMist() {
        final int w = 320;
        final int h = 180;
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        pm.setColor(0, 0, 0, 0);
        pm.fill();

        Color mistAmber = new Color(1.00f, 0.78f, 0.36f, 0.16f);
        Color mistPeach = new Color(1.00f, 0.62f, 0.44f, 0.14f);
        Color moteGold  = new Color(1.00f, 0.92f, 0.58f, 0.84f);
        Color moteRose  = new Color(1.00f, 0.64f, 0.80f, 0.74f);
        Color moteAqua  = new Color(0.56f, 0.96f, 0.92f, 0.72f);

        // Soft seamless diagonal sunlit humidity haze ribbons (ordered Bayer dither)
        for (int y = 0; y < h; y++) {
            float ay = (y / (float) h) * MathUtils.PI2;
            for (int x = 0; x < w; x++) {
                float ax = (x / (float) w) * MathUtils.PI2;
                float wave1 = MathUtils.sin(ax * 2f + ay * 1f + 0.5f);
                float wave2 = MathUtils.cos(ax * 3f - ay * 2f + 1.7f);
                float density = (wave1 * 0.55f + wave2 * 0.45f) * 0.5f + 0.5f;
                if (density > 0.66f) {
                    float band = (density - 0.66f) / 0.34f;
                    float bayer = (BAYER4[y & 3][x & 3] + 0.5f) / 16f;
                    if (band * 0.60f > bayer) {
                        pm.setColor(wave1 > 0.20f ? mistAmber : mistPeach);
                        pm.drawPixel(x, y);
                    }
                }
            }
        }

        // Deterministic drifting sunlit dust, rose crystal motes & aqua sparkles
        int seed = 1337;
        for (int i = 0; i < 64; i++) {
            seed = seed * 1664525 + 1013904223;
            int sx = ((seed >>> 16) & 0x7fff) % w;
            seed = seed * 1664525 + 1013904223;
            int sy = ((seed >>> 16) & 0x7fff) % h;
            Color c = (i % 5 == 0) ? moteRose : ((i % 4 == 0) ? moteAqua : moteGold);
            pm.setColor(c);
            pm.drawPixel(sx, sy);
            if (i % 4 == 0) {
                Color halo = new Color(c.r, c.g, c.b, 0.30f);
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
                float edge = MathUtils.clamp((dist - 0.62f) / 0.70f, 0f, 1f);
                float alpha = edge * edge * 0.72f;
                pm.setColor(0.030f, 0.018f, 0.042f, alpha);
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

    // -------------------------------------------------------------------------
    // 8. Slimmer Diamond Pickaxe Item (16x16) & 4-Frame Sweeping Arc (28x28)
    // -------------------------------------------------------------------------
    private static Texture buildPickaxeItem() {
        Pixmap pm = new Pixmap(16, 16, Pixmap.Format.RGBA8888);
        pm.setBlending(Pixmap.Blending.None);
        pm.setColor(0, 0, 0, 0);
        pm.fill();

        int outline = Color.rgba8888(Color.valueOf("141926"));
        int woodDark = Color.rgba8888(Color.valueOf("573318"));
        int woodMid = Color.rgba8888(Color.valueOf("8c5628"));
        int woodLight = Color.rgba8888(Color.valueOf("b87a40"));
        int goldCollar = Color.rgba8888(Color.valueOf("f2c94c"));
        int steelSocket = Color.rgba8888(Color.valueOf("7f9bb3"));
        int diamondDeep = Color.rgba8888(Color.valueOf("137a96"));
        int diamondBody = Color.rgba8888(Color.valueOf("32e8f5"));
        int diamondBright = Color.rgba8888(Color.valueOf("7df9ff"));
        int diamondGleam = Color.rgba8888(Color.valueOf("e8ffff"));

        // Slim, crisp 16x16 Diamond Pickaxe core pixels (cardinal 1px outline applied afterward):
        //   w/W/h = dark/mid/light walnut handle (1px diagonal shaft)
        //   G/S   = compact gold collar & steel socket
        //   E/B/D/F = gleaming/bright/body/deep-facet cyan-diamond head with sharp tapered tips
        String[] core = {
                "................",
                "................",
                "....EEBB........",
                "........DB......",
                "........FFBE....",
                ".........GSB....",
                "........h..FB...",
                ".......W...FD...",
                "......h......B..",
                ".....W.......B..",
                "....h........E..",
                "...W.........E..",
                "..w.............",
                "................",
                "................",
                "................"
        };

        // Pass 1: draw core pixels
        for (int y = 0; y < 16; y++) {
            String row = core[y];
            for (int x = 0; x < 16; x++) {
                int col = switch (row.charAt(x)) {
                    case 'w' -> woodDark;
                    case 'W' -> woodMid;
                    case 'h' -> woodLight;
                    case 'G' -> goldCollar;
                    case 'S' -> steelSocket;
                    case 'F' -> diamondDeep;
                    case 'D' -> diamondBody;
                    case 'B' -> diamondBright;
                    case 'E' -> diamondGleam;
                    default -> 0;
                };
                if (col != 0) {
                    pm.drawPixel(x, y, col);
                }
            }
        }

        // Pass 2: crisp 4-connected cardinal 1px outline (keeps shaft & tips razor-slim)
        applyCardinalOutline(pm, outline);

        Texture tex = toNearestTexture(pm, false, false);
        pm.dispose();
        return tex;
    }

    private static Texture[] buildPickaxeSwingFrames() {
        Texture[] frames = new Texture[4];
        final int size = 28;
        final float cx = 9.0f;
        final float cy = 14.0f;

        Color arcOuter = Color.valueOf("32e8f5");
        Color arcMid = Color.valueOf("7df9ff");
        Color arcCore = Color.valueOf("e8ffff");
        Color diamondDeep = Color.valueOf("137a96");
        Color diamondBody = Color.valueOf("32e8f5");
        Color diamondBright = Color.valueOf("7df9ff");
        Color diamondGleam = Color.valueOf("e8ffff");
        Color goldCollar = Color.valueOf("f2c94c");
        Color woodDark = Color.valueOf("663b1c");
        Color woodMid = Color.valueOf("9c612e");
        int outlineRgba = Color.rgba8888(Color.valueOf("141926"));

        // 4 sweep angles from top-front (+62 deg) down through front to low-front (-64 deg)
        float[] headAnglesDeg = {62f, 16f, -26f, -64f};
        float[] trailStartDeg = {86f, 78f, 46f, -2f};
        float[] trailAlpha = {0.58f, 0.94f, 0.86f, 0.44f};

        for (int f = 0; f < 4; f++) {
            Pixmap pm = new Pixmap(size, size, Pixmap.Format.RGBA8888);
            pm.setBlending(Pixmap.Blending.SourceOver);
            pm.setColor(0, 0, 0, 0);
            pm.fill();

            float headDeg = headAnglesDeg[f];
            float startDeg = trailStartDeg[f];

            // 1. Luminous cyan-diamond & ice-white crescent slash trail behind the pickaxe head
            for (int y = 0; y < size; y++) {
                for (int x = 0; x < size; x++) {
                    float dx = x - cx;
                    float dy = cy - y; // +Y up
                    float dist = (float) Math.sqrt(dx * dx + dy * dy);
                    if (dist < 8.5f || dist > 16.5f) continue;

                    float angDeg = MathUtils.atan2(dy, dx) * MathUtils.radiansToDegrees;
                    if (angDeg >= headDeg && angDeg <= startDeg) {
                        float t = (startDeg > headDeg)
                                ? 1f - (angDeg - headDeg) / (startDeg - headDeg)
                                : 1f;
                        float bandDist = Math.abs(dist - 12.6f);
                        float maxBand = 0.85f + 2.15f * t;
                        if (bandDist <= maxBand) {
                            float a = trailAlpha[f] * (0.26f + 0.74f * t);
                            Color c = (bandDist < maxBand * 0.38f && t > 0.35f)
                                    ? arcCore
                                    : (bandDist < maxBand * 0.72f ? arcMid : arcOuter);
                            pm.setColor(c.r, c.g, c.b, MathUtils.clamp(a, 0f, 1f));
                            pm.drawPixel(x, y);
                        }
                    }
                }
            }

            // Tiny diamond glint pixels sparkling along the crescent wake
            float[] glintFracs = {0.22f, 0.52f, 0.78f};
            float[] glintRadii = {14.6f, 11.2f, 13.8f};
            for (int g = 0; g < glintFracs.length; g++) {
                float gDeg = MathUtils.lerp(startDeg, headDeg, glintFracs[g]);
                float gRad = gDeg * MathUtils.degreesToRadians;
                int gx = Math.round(cx + MathUtils.cos(gRad) * glintRadii[g]);
                int gy = Math.round(cy - MathUtils.sin(gRad) * glintRadii[g]);
                if (gx >= 0 && gx < size && gy >= 0 && gy < size) {
                    pm.setColor(arcCore.r, arcCore.g, arcCore.b, MathUtils.clamp(trailAlpha[f] + 0.15f, 0f, 1f));
                    pm.drawPixel(gx, gy);
                }
            }

            // 2. Slimmer pixel-art Diamond Pickaxe drawn on a separate layer with crisp cardinal outline
            if (f < 3) {
                Pixmap toolPm = new Pixmap(size, size, Pixmap.Format.RGBA8888);
                toolPm.setBlending(Pixmap.Blending.None);
                toolPm.setColor(0, 0, 0, 0);
                toolPm.fill();

                float rad = headDeg * MathUtils.degreesToRadians;
                float cos = MathUtils.cos(rad);
                float sin = MathUtils.sin(rad);
                float perpX = -sin;
                float perpY = cos;

                // Slim 1px wooden handle + compact gold collar
                for (int r = 2; r <= 11; r++) {
                    int px = Math.round(cx + cos * r);
                    int py = Math.round(cy - sin * r);
                    if (px >= 0 && px < size && py >= 0 && py < size) {
                        Color handleCol = (r == 11) ? goldCollar : ((r % 2 == 0) ? woodDark : woodMid);
                        toolPm.setColor(handleCol);
                        toolPm.drawPixel(px, py);
                    }
                }

                // Sleek tapered curved Diamond Pickaxe head perpendicular to handle at r = 12.2
                for (int s = -5; s <= 5; s++) {
                    float curveBack = (s * s) * 0.095f;
                    float r = 12.2f - curveBack;
                    int px = Math.round(cx + cos * r + perpX * s);
                    int py = Math.round(cy - sin * r - perpY * s);
                    if (px >= 0 && px < size && py >= 0 && py < size) {
                        int absS = Math.abs(s);
                        Color headCol = (absS >= 4) ? diamondGleam
                                : (absS >= 2 ? diamondBright
                                : (absS == 1 ? diamondBody : diamondDeep));
                        toolPm.setColor(headCol);
                        toolPm.drawPixel(px, py);
                    }
                }

                applyCardinalOutline(toolPm, outlineRgba);
                pm.drawPixmap(toolPm, 0, 0);
                toolPm.dispose();
            }

            frames[f] = toNearestTexture(pm, false, false);
            pm.dispose();
        }
        return frames;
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

    public static void dispose() {
        if (!loaded) return;
        loaded = false;
        Texture[] all = {
                bg0, bg1, bg2, fx0, vignette,
                dashCrystalFull, dashCrystalOutline,
                frogIdle, frogBlink, frogCroak, frogHop,
                pickaxeItem
        };
        for (Texture t : all) {
            if (t != null) t.dispose();
        }
        if (pickaxeSwingFrames != null) {
            for (Texture t : pickaxeSwingFrames) {
                if (t != null) t.dispose();
            }
            pickaxeSwingFrames = null;
        }
        bg0 = bg1 = bg2 = fx0 = vignette = null;
        dashCrystalFull = dashCrystalOutline = null;
        frogIdle = frogBlink = frogCroak = frogHop = null;
        pickaxeItem = null;
    }
}
