package com.Ruinfall.frontend.visuals;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;

/**
 * Loads and load-time palette-remaps the Celeste Chapter 6 pixel-art PNG assets
 * from Frontend/assets/celeste_ch6/ into Celeste Ch. 6's iconic high-contrast
 * dual-material palette (vibrant emerald-lime moss grass + bright aqua-cyan rimmed
 * deep midnight-indigo crystal rock), with strict Nearest-neighbor filtering.
 *
 * Also procedurally generates crisp pixel-art sprites & decals via LibGDX {@link Pixmap}
 * for layered foliage walls, crimson berry vines, red-flower cave bushes, faceted emerald
 * and rose-magenta crystals, crystal support pillars, grass tufts, wooden bridges,
 * stalactites, mossy cracked boulders, and carved runestone gates.
 */
public final class ReflectionTileSheets {

    private static boolean loaded = false;

    private static Texture reflectionTex;
    private static Texture reflectionAltTex;
    private static Texture grassTex;
    public static TextureRegion[][] reflectionTiles = new TextureRegion[6][15];
    public static TextureRegion[][] reflectionAltTiles = new TextureRegion[6][15];
    public static TextureRegion[][] grassTiles = new TextureRegion[6][15];

    public static Texture grassTopBlades;
    public static Texture bg0Sunset;
    public static Texture bg1CrystalArch;
    public static Texture bg2CrystalArch;

    public static Texture decalMushroomA;
    public static Texture decalMushroomB;
    public static Texture decalCrystalA;
    public static Texture decalCrystalB;
    public static Texture decalCrystalDarkA;
    public static Texture decalCrystalDarkB;
    public static Texture decalGrassA;
    public static Texture decalGrassB;
    public static Texture decalAlgaeA;
    public static Texture decalRubbleA;

    public static Texture stalactiteSprite;
    public static Texture boulderSprite;
    public static Texture spikeSprite;
    public static Texture gateTile;

    // Rich multi-color botanical, crystal & structural decals (pure Pixmap pixel art)
    public static Texture bgFoliageTile;          // 24x24 tileable dark-emerald leafy background wall
    public static Texture decalBerryVine;         // 24x24 curled dark-green vine with hanging crimson berries
    public static Texture decalRedFlowerBush;     // 20x16 dark-emerald bush with red 4-petal blossoms
    public static Texture decalEmeraldCrystalBig; // 18x28 faceted glowing emerald-teal crystal shard
    public static Texture decalRoseCrystal;       // 16x26 faceted translucent rose-magenta crystal shard
    public static Texture decalCrystalPillar;     // 12x32 stacked emerald crystal support column
    public static Texture decalGrassTuft;         // 16x8 crisp lush bright-green grass blades
    public static Texture decalWoodBridge;        // 24x8 warm weathered wooden plank bridge with brackets

    private ReflectionTileSheets() {}

    public static void ensureLoaded() {
        if (loaded) return;
        if (Gdx.graphics == null || Gdx.gl == null) return;
        loaded = true;

        // Restore/enhance Celeste Ch. 6's iconic dual-contrast foreground rock:
        // crisp bright aqua-cyan / pale-ice beveled rims + deep midnight-indigo interiors
        // so it pops dramatically next to vibrant tileset_grass AND the warm amber cavern sky!
        reflectionTex = loadRemappedRamp(
                "celeste_ch6/tileset_reflection.png",
                new Color[]{
                        Color.valueOf("030824"), // Deep midnight-navy core
                        Color.valueOf("0a1a52"), // Rich twilight indigo interior
                        Color.valueOf("184294"), // Cool sapphire crystal facet
                        Color.valueOf("3ea0e6"), // Electric aqua-cyan bevel
                        Color.valueOf("8ee8ff"), // Bright ice-cyan rim highlight
                        Color.valueOf("f0fdff")  // Crisp pale-ice specular edge
                },
                false
        );

        reflectionAltTex = loadRemappedRamp(
                "celeste_ch6/tileset_reflection_alt.png",
                new Color[]{
                        Color.valueOf("051024"),
                        Color.valueOf("0c254a"),
                        Color.valueOf("1b4d7a"),
                        Color.valueOf("3d90bd"),
                        Color.valueOf("82d8ed"),
                        Color.valueOf("d8f9ff")
                },
                false
        );

        grassTex = loadNearest("celeste_ch6/tileset_grass.png");
        for (int c = 0; c < 6; c++) {
            for (int r = 0; r < 15; r++) {
                reflectionTiles[c][r] = new TextureRegion(reflectionTex, c * 8, r * 8, 8, 8);
                reflectionAltTiles[c][r] = new TextureRegion(reflectionAltTex, c * 8, r * 8, 8, 8);
                grassTiles[c][r] = new TextureRegion(grassTex, c * 8, r * 8, 8, 8);
            }
        }

        // Route legacy bg fields to the Lush Caves programmatic parallax textures
        // so any legacy caller never sees fiery orange/burgundy backdrops
        LushCaveParallaxTextures.ensureLoaded();
        bg0Sunset = LushCaveParallaxTextures.bg0;
        bg1CrystalArch = LushCaveParallaxTextures.bg1;
        bg2CrystalArch = LushCaveParallaxTextures.bg2;

        decalMushroomA = loadNearest("celeste_ch6/decal_mushroom_a.png");
        decalMushroomB = loadNearest("celeste_ch6/decal_mushroom_b.png");
        decalGrassA = loadNearest("celeste_ch6/decal_grass_a.png");
        decalGrassB = loadNearest("celeste_ch6/decal_grass_b.png");
        decalAlgaeA = loadNearest("celeste_ch6/decal_algae_a.png");

        // Remap crystal decals into luminous bioluminescent jade/emerald cave crystals
        Color[] jadeCrystalRamp = {
                Color.valueOf("0b2b24"),
                Color.valueOf("185c48"),
                Color.valueOf("2ba374"),
                Color.valueOf("54e09e"),
                Color.valueOf("a6ffd4"),
                Color.valueOf("ebfff6")
        };
        decalCrystalA = loadRemappedRamp("celeste_ch6/decal_crystal_a.png", jadeCrystalRamp, false);
        decalCrystalB = loadRemappedRamp("celeste_ch6/decal_crystal_b.png", jadeCrystalRamp, false);

        // Re-shaded darker obsidian-core / midnight-amethyst / abyssal-sapphire crystals
        // for grounded foreground clusters & recessed background wall crystal accents
        Color[] darkCrystalRamp = {
                Color.valueOf("090b18"),
                Color.valueOf("151932"),
                Color.valueOf("262952"),
                Color.valueOf("3f3478"),
                Color.valueOf("6655a8"),
                Color.valueOf("9cb8e8")
        };
        decalCrystalDarkA = loadRemappedRamp("celeste_ch6/decal_crystal_a.png", darkCrystalRamp, false);
        decalCrystalDarkB = loadRemappedRamp("celeste_ch6/decal_crystal_b.png", darkCrystalRamp, false);

        // Remap cobalt-blue rubble decal into weathered mossy limestone rubble
        decalRubbleA = loadRemappedRamp(
                "celeste_ch6/decal_rubble_a.png",
                new Color[]{
                        Color.valueOf("0c1d1e"),
                        Color.valueOf("1b3635"),
                        Color.valueOf("325951"),
                        Color.valueOf("528270"),
                        Color.valueOf("82b595")
                },
                true
        );

        // Remap neutral white spike sprite into high-contrast crimson-rose mineral thorns
        spikeSprite = loadRemappedRamp(
                "celeste_ch6/spike_up.png",
                new Color[]{
                        Color.valueOf("2e1019"),
                        Color.valueOf("7d1e32"),
                        Color.valueOf("c9364a"),
                        Color.valueOf("f26878"),
                        Color.valueOf("ffe4e8")
                },
                false
        );

        // Procedural downward-pointing mossy limestone stalactite (fixes sideways decal_crystal_a)
        stalactiteSprite = buildDownwardStalactiteSprite();

        // Procedural chunky cracked mossy boulder for breakable Rocks
        boulderSprite = buildMossyBoulderSprite();

        // Procedural carved mossy runestone / glowing jade crystal seal (fixes stretched red Kevin face)
        gateTile = buildRunestoneGateTile();

        grassTopBlades = buildGrassTopBlades();

        // Rich multi-color botanical, crystal & structural decals (pure Pixmap pixel art)
        bgFoliageTile          = buildBgFoliageTile();
        decalBerryVine         = buildDecalBerryVine();
        decalRedFlowerBush     = buildDecalRedFlowerBush();
        decalEmeraldCrystalBig = buildDecalEmeraldCrystalBig();
        decalRoseCrystal       = buildDecalRoseCrystal();
        decalCrystalPillar     = buildDecalCrystalPillar();
        decalGrassTuft         = buildDecalGrassTuft();
        decalWoodBridge        = buildDecalWoodBridge();
    }

    private static Texture loadNearest(String internalPath) {
        Texture t = new Texture(Gdx.files.internal(internalPath));
        t.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        return t;
    }

    /**
     * Loads a PNG into a CPU {@link Pixmap}, remaps every visible pixel's luminance onto
     * the target color ramp while preserving exact pixel silhouettes and alpha, then uploads
     * as a Nearest-filtered GPU {@link Texture}.
     */
    private static Texture loadRemappedRamp(String internalPath, Color[] ramp, boolean addTopMossHint) {
        Pixmap src = new Pixmap(Gdx.files.internal(internalPath));
        int w = src.getWidth();
        int h = src.getHeight();
        Pixmap dst = new Pixmap(w, h, Pixmap.Format.RGBA8888);

        Color pixel = new Color();
        Color out = new Color();
        Color mossTint = Color.valueOf("4eb868");

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int rgba = src.getPixel(x, y);
                Color.rgba8888ToColor(pixel, rgba);
                if (pixel.a <= 0.01f) {
                    dst.drawPixel(x, y, 0);
                    continue;
                }

                // Perceived luminance preserves Celeste's hand-crafted pixel shading contrast
                float lum = MathUtils.clamp(
                        0.299f * pixel.r + 0.587f * pixel.g + 0.114f * pixel.b,
                        0f, 1f
                );
                // Slight S-curve lift mirroring Celeste Ch. 6's reflection LUT
                float curved = MathUtils.clamp(
                        lum < 0.25f ? lum * 0.90f : 0.225f + (lum - 0.25f) * 1.033f,
                        0f, 1f
                );

                float pos = curved * (ramp.length - 1);
                int idx0 = Math.min(ramp.length - 1, (int) pos);
                int idx1 = Math.min(ramp.length - 1, idx0 + 1);
                float frac = pos - idx0;

                out.set(ramp[idx0]).lerp(ramp[idx1], frac);
                if (addTopMossHint && y <= h / 3 && lum > 0.35f) {
                    out.lerp(mossTint, 0.38f);
                }
                out.a = pixel.a;
                dst.setColor(out);
                dst.drawPixel(x, y);
            }
        }

        Texture tex = new Texture(dst);
        tex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        src.dispose();
        dst.dispose();
        return tex;
    }

    /**
     * Crisp 12x22 downward-pointing mossy limestone stalactite with cracked root & wet calcite tip.
     */
    private static Texture buildDownwardStalactiteSprite() {
        String[] art = {
                "OOMMMMMMMMOO",
                "OMLLMMGGMMDO",
                "OLLLLMMGGDDO",
                ".OLLMKKMDDO.",
                ".OLLLLMMDDO.",
                "..OLCCMDDO..",
                "..OLLMMDDO..",
                "..OLMMMDDO..",
                "...OLMMDO...",
                "...OLMMDO...",
                "...OLMDO....",
                "....OLMO....",
                "....OLDO....",
                "....OLDO....",
                "....OLDO....",
                ".....OCO....",
                ".....OLO....",
                ".....OCO....",
                ".....OWO....",
                "......O.....",
                "............",
                "............"
        };

        int w = 12;
        int h = art.length;
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        pm.setColor(0, 0, 0, 0);
        pm.fill();

        Color outline = Color.valueOf("091a1c");
        Color dark = Color.valueOf("153233");
        Color mid = Color.valueOf("27524f");
        Color light = Color.valueOf("488276");
        Color crack = Color.valueOf("050e10");
        Color moss = Color.valueOf("329c56");
        Color tipGlow = Color.valueOf("82e8c4");
        Color tipBright = Color.valueOf("e4fff6");

        for (int y = 0; y < h; y++) {
            String row = art[y];
            for (int x = 0; x < w; x++) {
                char c = row.charAt(x);
                switch (c) {
                    case 'O': pm.setColor(outline);   pm.drawPixel(x, y); break;
                    case 'D': pm.setColor(dark);      pm.drawPixel(x, y); break;
                    case 'M': pm.setColor(mid);       pm.drawPixel(x, y); break;
                    case 'L': pm.setColor(light);     pm.drawPixel(x, y); break;
                    case 'K': pm.setColor(crack);     pm.drawPixel(x, y); break;
                    case 'G': pm.setColor(moss);      pm.drawPixel(x, y); break;
                    case 'C': pm.setColor(tipGlow);   pm.drawPixel(x, y); break;
                    case 'W': pm.setColor(tipBright); pm.drawPixel(x, y); break;
                    default: break;
                }
            }
        }

        Texture t = new Texture(pm);
        t.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        pm.dispose();
        return t;
    }

    /**
     * Crisp 16x16 mossy cracked limestone boulder for breakable Rocks.
     */
    private static Texture buildMossyBoulderSprite() {
        String[] art = {
                "................",
                "....OOOOOOOO....",
                "...OGGTTTTGGO...",
                "..OGGGMMMMGGGO..",
                ".OLLLLMMKMMMDD0.",
                ".OLLLMMKMMMMDD0.",
                "OLLLMMKKMMMMDDDO",
                "OLLMMMMKMMMMDDDO",
                "OLMMMMMMKKMMMDDO",
                "OLMMMMMMMKMMDDDO",
                ".ODMMMMMMKDDDDO.",
                ".ODMMKMMMKDDDDO.",
                "..ODDKDDDDDDDO..",
                "...ODDDDDDDDO...",
                "....OOOOOOOO....",
                "................"
        };

        Pixmap pm = new Pixmap(16, 16, Pixmap.Format.RGBA8888);
        pm.setColor(0, 0, 0, 0);
        pm.fill();

        Color outline = Color.valueOf("09191b");
        Color dark = Color.valueOf("183436");
        Color mid = Color.valueOf("2c5452");
        Color light = Color.valueOf("4f8078");
        Color crack = Color.valueOf("061012");
        Color moss = Color.valueOf("2e944e");
        Color mossTop = Color.valueOf("6ce07a");

        for (int y = 0; y < 16; y++) {
            String row = art[y];
            for (int x = 0; x < 16; x++) {
                char c = row.charAt(x);
                switch (c) {
                    case 'O':
                    case '0':
                        pm.setColor(outline); pm.drawPixel(x, y); break;
                    case 'D': pm.setColor(dark);    pm.drawPixel(x, y); break;
                    case 'M': pm.setColor(mid);     pm.drawPixel(x, y); break;
                    case 'L': pm.setColor(light);   pm.drawPixel(x, y); break;
                    case 'K': pm.setColor(crack);   pm.drawPixel(x, y); break;
                    case 'G': pm.setColor(moss);    pm.drawPixel(x, y); break;
                    case 'T': pm.setColor(mossTop); pm.drawPixel(x, y); break;
                    default: break;
                }
            }
        }

        Texture t = new Texture(pm);
        t.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        pm.dispose();
        return t;
    }

    /**
     * Crisp 24x24 carved mossy runestone with glowing emerald crystal seal for gates & seals.
     */
    private static Texture buildRunestoneGateTile() {
        final int size = 24;
        Pixmap pm = new Pixmap(size, size, Pixmap.Format.RGBA8888);

        Color border = Color.valueOf("08191b");
        Color stoneDark = Color.valueOf("122c2d");
        Color stoneMid = Color.valueOf("1e4442");
        Color stoneLit = Color.valueOf("326960");
        Color moss = Color.valueOf("2c8f52");
        Color mossBright = Color.valueOf("5dd67c");
        Color runeDark = Color.valueOf("1a6b54");
        Color runeMid = Color.valueOf("38d694");
        Color runeCore = Color.valueOf("b8ffe0");

        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                int cx = Math.abs(x - 11) + Math.abs(y - 11);
                boolean isOuter = (x == 0 || y == 0 || x == size - 1 || y == size - 1);
                boolean isBevel = (x == 1 || y == 1 || x == size - 2 || y == size - 2);
                boolean isInnerFrame = (x == 3 || y == 3 || x == size - 4 || y == size - 4)
                        && x >= 3 && x <= size - 4 && y >= 3 && y <= size - 4;

                if (isOuter) {
                    pm.setColor(border);
                } else if (isBevel) {
                    pm.setColor((x == 1 || y == 1) ? stoneLit : stoneDark);
                } else if (isInnerFrame) {
                    pm.setColor(stoneDark);
                } else if (cx <= 2) {
                    pm.setColor(runeCore);
                } else if (cx <= 4) {
                    pm.setColor(runeMid);
                } else if (cx == 5) {
                    pm.setColor(runeDark);
                } else if ((x == 11 || x == 12 || y == 11 || y == 12) && cx <= 8) {
                    pm.setColor(runeMid);
                } else if ((x == 6 || x == size - 7) && (y == 6 || y == size - 7)) {
                    pm.setColor(runeMid);
                } else {
                    // Subtle carved block texture
                    boolean lit = ((x + y) % 5 == 0) && x < size / 2;
                    pm.setColor(lit ? stoneLit : stoneMid);
                }
                pm.drawPixel(x, y);
            }
        }

        // Lush moss creeping along top-left and bottom-right corners
        int[][] mossPixels = {
                {1, 1}, {2, 1}, {3, 1}, {4, 1}, {5, 1}, {1, 2}, {2, 2}, {3, 2}, {1, 3}, {2, 3}, {1, 4},
                {22, 22}, {21, 22}, {20, 22}, {22, 21}, {21, 21}, {22, 20},
                {22, 1}, {21, 1}, {22, 2}, {1, 22}, {2, 22}, {1, 21}
        };
        for (int i = 0; i < mossPixels.length; i++) {
            pm.setColor(i % 3 == 0 ? mossBright : moss);
            pm.drawPixel(mossPixels[i][0], mossPixels[i][1]);
        }

        Texture t = new Texture(pm);
        t.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        pm.dispose();
        return t;
    }

    private static Texture buildGrassTopBlades() {
        Pixmap pm = new Pixmap(8, 5, Pixmap.Format.RGBA8888);
        pm.setColor(0, 0, 0, 0);
        pm.fill();
        Color mid = Color.valueOf("2ea832");
        Color bright = Color.valueOf("76e846");
        Color tip = Color.valueOf("c6ff6e");
        int[] heights = {2, 4, 1, 3, 2, 4, 3, 1};
        for (int x = 0; x < 8; x++) {
            int h = heights[x];
            for (int r = 0; r < h; r++) {
                pm.setColor(r == h - 1 ? tip : (r == 0 ? mid : bright));
                pm.drawPixel(x, 4 - r);
            }
        }
        Texture t = new Texture(pm);
        t.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        pm.dispose();
        return t;
    }

    // -------------------------------------------------------------------------
    // Rich Multi-Color Botanical, Crystal & Structural Decals (Pure Pixmap)
    // -------------------------------------------------------------------------

    /**
     * 24x24 seamlessly tileable dark-emerald / olive jagged leafy background wall tile
     * for framing cavern ceilings, overhangs, and alcoves behind foreground terrain.
     */
    private static Texture buildBgFoliageTile() {
        final int size = 24;
        Pixmap pm = new Pixmap(size, size, Pixmap.Format.RGBA8888);

        Color deep   = Color.valueOf("061811");
        Color dark   = Color.valueOf("0c2b1b");
        Color mid    = Color.valueOf("154526");
        Color olive  = Color.valueOf("215e2f");
        Color bright = Color.valueOf("318039");

        // Fill base with deep shadow foliage
        pm.setColor(deep);
        pm.fill();

        // Stamp overlapping jagged 5x4 pixel-art leaf clusters with toroidal wrap for seamless tiling
        int[][] clusters = {
                {2, 2}, {10, 1}, {18, 3},
                {6, 7}, {14, 6}, {22, 8},
                {1, 13}, {9, 12}, {17, 14},
                {5, 19}, {13, 18}, {21, 20},
                {0, 6}, {12, 10}, {20, 15}, {4, 23}
        };
        int[][] leafOffsets = {
                {0, 0}, {1, 0}, {2, 0},
                {-1, 1}, {0, 1}, {1, 1}, {2, 1}, {3, 1},
                {0, 2}, {1, 2}, {2, 2}, {3, 2},
                {1, 3}, {2, 3}
        };

        for (int i = 0; i < clusters.length; i++) {
            int cx = clusters[i][0];
            int cy = clusters[i][1];
            boolean flip = (i % 2 == 1);
            for (int k = 0; k < leafOffsets.length; k++) {
                int ox = flip ? -leafOffsets[k][0] : leafOffsets[k][0];
                int oy = leafOffsets[k][1];
                int px = ((cx + ox) % size + size) % size;
                int py = ((cy + oy) % size + size) % size;
                Color c;
                if (oy == 0) {
                    c = (i % 3 == 0) ? bright : olive;
                } else if (oy == 1) {
                    c = (k % 2 == 0) ? olive : mid;
                } else if (oy == 2) {
                    c = mid;
                } else {
                    c = dark;
                }
                pm.setColor(c);
                pm.drawPixel(px, py);
            }
        }

        // Subtle pixel highlights on upper leaf tips
        int[][] tips = {{3, 2}, {11, 1}, {19, 3}, {7, 7}, {15, 6}, {2, 13}, {10, 12}, {18, 14}, {6, 19}, {14, 18}};
        pm.setColor(bright);
        for (int[] tip : tips) {
            pm.drawPixel(tip[0] % size, tip[1] % size);
        }

        Texture t = new Texture(pm);
        t.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        t.setWrap(Texture.TextureWrap.ClampToEdge, Texture.TextureWrap.ClampToEdge);
        pm.dispose();
        return t;
    }

    /**
     * 24x24 curled dark-green vine tendril arching into a spiral with 4 bright crimson-red hanging berries.
     */
    private static Texture buildDecalBerryVine() {
        String[] art = {
                "........................",
                "........................",
                "...........OOOOO........",
                ".........OOGGGLLOO......",
                "........OGGLLOOOLLO.....",
                ".......OGGLO..O.OLLO....",
                "......OGGO....OO.OGO....",
                ".....OGGO......OO.OGO...",
                "....OGGO..O.O.O...OGO...",
                "...OGGO...O.O.O..OGGO...",
                "...OGG...ORORORO.OG.....",
                "..OGG....BRBRBRB........",
                "..OGG...BHBBHBBHB.......",
                "..OGG...BRBBRBBRB.......",
                "..OGGO...B..B..B........",
                "..OGGGO.................",
                "...OGGGGO...............",
                "....OGGGGOO.............",
                ".....OOGGGGOOO.....OO...",
                ".......OOGGGGGGOO.OGGO..",
                ".........OOGGGGGGGGGGO..",
                "...........OOGGGGGGGGO..",
                "............OOOOOOOOO...",
                "........................"
        };

        int w = 24, h = 24;
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        pm.setColor(0, 0, 0, 0);
        pm.fill();

        Color outline = Color.valueOf("071a10");
        Color vine    = Color.valueOf("144724");
        Color vineLit = Color.valueOf("297a38");
        Color berryDk = Color.valueOf("8a1020");
        Color berryMd = Color.valueOf("e02434");
        Color berryHi = Color.valueOf("ff7878");

        for (int y = 0; y < h; y++) {
            String row = art[y];
            for (int x = 0; x < w && x < row.length(); x++) {
                switch (row.charAt(x)) {
                    case 'O': pm.setColor(outline); pm.drawPixel(x, y); break;
                    case 'G': pm.setColor(vine);    pm.drawPixel(x, y); break;
                    case 'L': pm.setColor(vineLit); pm.drawPixel(x, y); break;
                    case 'B': pm.setColor(berryDk); pm.drawPixel(x, y); break;
                    case 'R': pm.setColor(berryMd); pm.drawPixel(x, y); break;
                    case 'H': pm.setColor(berryHi); pm.drawPixel(x, y); break;
                    default: break;
                }
            }
        }

        Texture t = new Texture(pm);
        t.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        pm.dispose();
        return t;
    }

    /**
     * 20x16 dark-emerald leafy cave bush dotted with 3 bright crimson-red 4-petal cave blossoms.
     */
    private static Texture buildDecalRedFlowerBush() {
        String[] art = {
                "....................",
                "......OO.....OO.....",
                ".....OGGO...OGGO....",
                "...OOOGGGOOOGGGOO...",
                "..OGGLGGGRGGGLGGGO..",
                ".OGGLGGGRYRGGGLGGGO.",
                ".OGGGGGGGRGGGGGGGGO.",
                "OGGGLGGGGGGGGGLGGGGO",
                "OGGRGGGGGGGGGGGRGGGO",
                "OGRYRGGGGGGGGGRYRGGO",
                "OGGRGGDGGGGGGDGRGGGO",
                ".OGGGDDGGGGGGDDGGGO.",
                ".OGGDDDDGGGGDDDDGGO.",
                "..ODDDDDDDDDDDDDDO..",
                "...OOOOOOOOOOOOOO...",
                "...................."
        };

        int w = 20, h = 16;
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        pm.setColor(0, 0, 0, 0);
        pm.fill();

        Color outline = Color.valueOf("06170f");
        Color dark    = Color.valueOf("0d2e1b");
        Color leaf    = Color.valueOf("185229");
        Color leafLit = Color.valueOf("2d823b");
        Color petal   = Color.valueOf("f02c3c");
        Color pollen  = Color.valueOf("ffe366");

        for (int y = 0; y < h; y++) {
            String row = art[y];
            for (int x = 0; x < w && x < row.length(); x++) {
                switch (row.charAt(x)) {
                    case 'O': pm.setColor(outline); pm.drawPixel(x, y); break;
                    case 'D': pm.setColor(dark);    pm.drawPixel(x, y); break;
                    case 'G': pm.setColor(leaf);    pm.drawPixel(x, y); break;
                    case 'L': pm.setColor(leafLit); pm.drawPixel(x, y); break;
                    case 'R': pm.setColor(petal);   pm.drawPixel(x, y); break;
                    case 'Y': pm.setColor(pollen);  pm.drawPixel(x, y); break;
                    default: break;
                }
            }
        }

        Texture t = new Texture(pm);
        t.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        pm.dispose();
        return t;
    }

    /**
     * 18x28 faceted glowing emerald-teal crystal shard with crisp cyan-mint specular edge.
     */
    private static Texture buildDecalEmeraldCrystalBig() {
        String[] art = {
                ".........O........",
                "........OCO.......",
                ".......OWCCO......",
                "......OWCCMO......",
                ".....OWCCMMO......",
                "....OWCCMMDO......",
                "...OWCCMMMDO......",
                "..OWCCMMMMDDO.....",
                ".OWCCMMMMMDDO.....",
                ".OWCCMMMMMDDDO....",
                ".OWCMMMMMMDDDO....",
                ".OWCMMMCCMMDDDO...",
                ".OCCMMCCMMDDDDO...",
                ".OCCMCCMMMDDDDO...",
                "..OCMMCMMMDDDDO...",
                "..OCMMMMMMDDDDO...",
                "..OCMMMMMMDDDDO...",
                "...OCMMMMMDDDDO...",
                "...OCMMMMDDDDDO...",
                "....OMMMMDDDDDO...",
                "....OMMMMDDDDO....",
                ".....OMMMDDDDO....",
                ".....OMMMDDDO.....",
                "......OMMDDDO.....",
                "......OMMDDO......",
                ".......OMDO.......",
                "........OO........",
                ".................."
        };

        int w = 18, h = 28;
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        pm.setColor(0, 0, 0, 0);
        pm.fill();

        Color outline = Color.valueOf("051c18");
        Color dark    = Color.valueOf("0c473b");
        Color mid     = Color.valueOf("1b8568");
        Color bright  = Color.valueOf("54e0b0");
        Color spec    = Color.valueOf("d8fff2");

        for (int y = 0; y < h; y++) {
            String row = art[y];
            for (int x = 0; x < w && x < row.length(); x++) {
                switch (row.charAt(x)) {
                    case 'O': pm.setColor(outline); pm.drawPixel(x, y); break;
                    case 'D': pm.setColor(dark);    pm.drawPixel(x, y); break;
                    case 'M': pm.setColor(mid);     pm.drawPixel(x, y); break;
                    case 'C': pm.setColor(bright);  pm.drawPixel(x, y); break;
                    case 'W': pm.setColor(spec);    pm.drawPixel(x, y); break;
                    default: break;
                }
            }
        }

        Texture t = new Texture(pm);
        t.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        pm.dispose();
        return t;
    }

    /**
     * 16x26 faceted translucent rose-magenta / amethyst crystal shard matching the pink crystal accent.
     */
    private static Texture buildDecalRoseCrystal() {
        String[] art = {
                ".......g........",
                "......gOg.......",
                ".....gOWOg......",
                "....gOWPOg......",
                "...gOWPPMOg.....",
                "..gOWPPMMOg.....",
                "..gOWPPMMDOg....",
                ".gOWPPMMMDOg....",
                ".gOWPMMMMDDg....",
                ".gOWPMMMMDDOg...",
                ".gOPPMMMMDDOg...",
                ".gOPPMMPMDDOg...",
                ".gOPPMMPMDDOg...",
                ".gOPPMMPMDDOg...",
                "..gOPMMPMDDOg...",
                "..gOPMMMMDDOg...",
                "..gOPMMMMDOg....",
                "...gOMMMMDOg....",
                "...gOMMMDDOg....",
                "....gOMMDDOg....",
                "....gOMMDOg.....",
                ".....gOMDOg.....",
                ".....gODOg......",
                "......gOg.......",
                ".......g........",
                "................"
        };

        int w = 16, h = 26;
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        pm.setColor(0, 0, 0, 0);
        pm.fill();

        Color glow    = new Color(0.96f, 0.42f, 0.68f, 0.34f);
        Color outline = new Color(0.28f, 0.06f, 0.18f, 0.90f);
        Color dark    = new Color(0.55f, 0.12f, 0.34f, 0.84f);
        Color mid     = new Color(0.84f, 0.24f, 0.52f, 0.84f);
        Color bright  = new Color(0.98f, 0.54f, 0.76f, 0.88f);
        Color spec    = new Color(1.00f, 0.88f, 0.95f, 0.94f);

        for (int y = 0; y < h; y++) {
            String row = art[y];
            for (int x = 0; x < w && x < row.length(); x++) {
                switch (row.charAt(x)) {
                    case 'g': pm.setColor(glow);    pm.drawPixel(x, y); break;
                    case 'O': pm.setColor(outline); pm.drawPixel(x, y); break;
                    case 'D': pm.setColor(dark);    pm.drawPixel(x, y); break;
                    case 'M': pm.setColor(mid);     pm.drawPixel(x, y); break;
                    case 'P': pm.setColor(bright);  pm.drawPixel(x, y); break;
                    case 'W': pm.setColor(spec);    pm.drawPixel(x, y); break;
                    default: break;
                }
            }
        }

        Texture t = new Texture(pm);
        t.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        pm.dispose();
        return t;
    }

    /**
     * 12x32 stacked emerald crystal support column for framing cavern overhangs & arches.
     */
    private static Texture buildDecalCrystalPillar() {
        String[] art = {
                "..OOOOOOOO..",
                ".OWCCMMMMDO.",
                "OWCCMMMMMDDO",
                "OWCMMMMMDDDO",
                "OCCMMMMDDDDO",
                "OCMMMMMDDDDO",
                ".OCMMMDDDDO.",
                "..OCMMMDDO..",
                "...OOOOOO...",
                "..OWCCMMDO..",
                ".OWCCMMMMDO.",
                "OWCCMMMMMDDO",
                "OWCMMMMMDDDO",
                "OCCMMMMDDDDO",
                "OCCMMMMDDDDO",
                "OCMMMMMDDDDO",
                "OCMMMMDDDDDO",
                ".OCMMMDDDDO.",
                "..OCMMMDDO..",
                "...OOOOOO...",
                "..OWCCMMDO..",
                ".OWCCMMMMDO.",
                "OWCCMMMMMDDO",
                "OWCMMMMMDDDO",
                "OCCMMMMDDDDO",
                "OCMMMMMDDDDO",
                "OCMMMMDDDDDO",
                "OCMMMMDDDDDO",
                ".OCMMMDDDDO.",
                ".OOMMMMDDOO.",
                "..OOOOOOOO..",
                "............"
        };

        int w = 12, h = 32;
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        pm.setColor(0, 0, 0, 0);
        pm.fill();

        Color outline = Color.valueOf("051a16");
        Color dark    = Color.valueOf("0c4538");
        Color mid     = Color.valueOf("1b8064");
        Color bright  = Color.valueOf("50dbab");
        Color spec    = Color.valueOf("d6fff0");

        for (int y = 0; y < h; y++) {
            String row = art[y];
            for (int x = 0; x < w && x < row.length(); x++) {
                switch (row.charAt(x)) {
                    case 'O': pm.setColor(outline); pm.drawPixel(x, y); break;
                    case 'D': pm.setColor(dark);    pm.drawPixel(x, y); break;
                    case 'M': pm.setColor(mid);     pm.drawPixel(x, y); break;
                    case 'C': pm.setColor(bright);  pm.drawPixel(x, y); break;
                    case 'W': pm.setColor(spec);    pm.drawPixel(x, y); break;
                    default: break;
                }
            }
        }

        Texture t = new Texture(pm);
        t.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        pm.dispose();
        return t;
    }

    /**
     * 16x8 crisp lush bright-green grass blade tuft for capping mossy ledges.
     */
    private static Texture buildDecalGrassTuft() {
        String[] art = {
                "................",
                "....T.....T.....",
                ".T..L..T..L...T.",
                ".L..L..L..L.T.L.",
                ".G..G..L..G.L.G.",
                "TG.GG.GG.GG.G.GT",
                "GGGGGGGGGGGGGGGG",
                "DDDDDDDDDDDDDDDD"
        };

        int w = 16, h = 8;
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        pm.setColor(0, 0, 0, 0);
        pm.fill();

        Color dark   = Color.valueOf("114a1a");
        Color mid    = Color.valueOf("28942c");
        Color bright = Color.valueOf("66db40");
        Color tip    = Color.valueOf("c2ff68");

        for (int y = 0; y < h; y++) {
            String row = art[y];
            for (int x = 0; x < w && x < row.length(); x++) {
                switch (row.charAt(x)) {
                    case 'D': pm.setColor(dark);   pm.drawPixel(x, y); break;
                    case 'G': pm.setColor(mid);    pm.drawPixel(x, y); break;
                    case 'L': pm.setColor(bright); pm.drawPixel(x, y); break;
                    case 'T': pm.setColor(tip);    pm.drawPixel(x, y); break;
                    default: break;
                }
            }
        }

        Texture t = new Texture(pm);
        t.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        pm.dispose();
        return t;
    }

    /**
     * 24x8 warm weathered wooden plank bridge with iron/wood side support brackets.
     */
    private static Texture buildDecalWoodBridge() {
        String[] art = {
                "OOOOOOOOOOOOOOOOOOOOOOOO",
                "OHHHHOHHHHHOHHHHHOHHHHHO",
                "OWWWWOWWWWWOWWWWWOWWWWWO",
                "ODDDDODDDDDODDDDDODDDDDO",
                "OOOOOOOOOOOOOOOOOOOOOOOO",
                ".OOBO..............OBOO.",
                "..OO................OO..",
                "........................"
        };

        int w = 24, h = 8;
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        pm.setColor(0, 0, 0, 0);
        pm.fill();

        Color outline = Color.valueOf("2b1111");
        Color dark    = Color.valueOf("6e2b24");
        Color wood    = Color.valueOf("b04e38");
        Color lit     = Color.valueOf("e3845b");
        Color bracket = Color.valueOf("8c382c");

        for (int y = 0; y < h; y++) {
            String row = art[y];
            for (int x = 0; x < w && x < row.length(); x++) {
                switch (row.charAt(x)) {
                    case 'O': pm.setColor(outline); pm.drawPixel(x, y); break;
                    case 'D': pm.setColor(dark);    pm.drawPixel(x, y); break;
                    case 'W': pm.setColor(wood);    pm.drawPixel(x, y); break;
                    case 'H': pm.setColor(lit);     pm.drawPixel(x, y); break;
                    case 'B': pm.setColor(bracket); pm.drawPixel(x, y); break;
                    default: break;
                }
            }
        }

        Texture t = new Texture(pm);
        t.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        pm.dispose();
        return t;
    }

    public static void dispose() {
        if (!loaded) return;
        loaded = false;
        // Note: bg0Sunset/bg1CrystalArch/bg2CrystalArch alias LushCaveParallaxTextures and are disposed there.
        Texture[] owned = {
                reflectionTex, reflectionAltTex, grassTex, grassTopBlades,
                decalMushroomA, decalMushroomB, decalCrystalA, decalCrystalB,
                decalCrystalDarkA, decalCrystalDarkB,
                decalGrassA, decalGrassB, decalAlgaeA, decalRubbleA,
                stalactiteSprite, boulderSprite, spikeSprite, gateTile,
                bgFoliageTile, decalBerryVine, decalRedFlowerBush,
                decalEmeraldCrystalBig, decalRoseCrystal, decalCrystalPillar,
                decalGrassTuft, decalWoodBridge
        };
        for (Texture t : owned) {
            if (t != null) t.dispose();
        }
        reflectionTex = reflectionAltTex = grassTex = grassTopBlades = null;
        bg0Sunset = bg1CrystalArch = bg2CrystalArch = null;
        decalMushroomA = decalMushroomB = decalCrystalA = decalCrystalB = null;
        decalCrystalDarkA = decalCrystalDarkB = null;
        decalGrassA = decalGrassB = decalAlgaeA = decalRubbleA = null;
        stalactiteSprite = boulderSprite = spikeSprite = gateTile = null;
        bgFoliageTile = decalBerryVine = decalRedFlowerBush = null;
        decalEmeraldCrystalBig = decalRoseCrystal = decalCrystalPillar = null;
        decalGrassTuft = decalWoodBridge = null;
    }
}
