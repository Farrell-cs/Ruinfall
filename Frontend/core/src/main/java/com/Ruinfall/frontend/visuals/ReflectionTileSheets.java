package com.Ruinfall.frontend.visuals;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;

/**
 * Loads and load-time palette-remaps the Celeste Chapter 6 pixel-art PNG assets
 * from Frontend/assets/celeste_ch6/ into a cohesive Lush Caves wet mossy slate-teal
 * and jade limestone palette, with strict Nearest-neighbor filtering.
 *
 * Also procedurally generates crisp pixel-art replacements via LibGDX {@link Pixmap}
 * for ceiling-oriented stalactites, mossy cracked boulders, and carved runestone gates.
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
    public static Texture decalGrassA;
    public static Texture decalGrassB;
    public static Texture decalAlgaeA;
    public static Texture decalRubbleA;

    public static Texture stalactiteSprite;
    public static Texture boulderSprite;
    public static Texture spikeSprite;
    public static Texture gateTile;

    private ReflectionTileSheets() {}

    public static void ensureLoaded() {
        if (loaded) return;
        loaded = true;

        // Load-time palette remap of tileset_reflection & tileset_reflection_alt into
        // Lush Caves wet mossy slate-teal & jade limestone so they harmonize with tileset_grass
        reflectionTex = loadRemappedRamp(
                "celeste_ch6/tileset_reflection.png",
                new Color[]{
                        Color.valueOf("061315"), // Deepest crevice shadow
                        Color.valueOf("0c2224"), // Wet dark slate core
                        Color.valueOf("153838"), // Mid mossy slate-teal
                        Color.valueOf("235750"), // Damp jade-limestone face
                        Color.valueOf("3d826c"), // Lit moss-limestone bevel
                        Color.valueOf("79c49c")  // Crisp pale-jade rim highlight
                },
                false
        );

        reflectionAltTex = loadRemappedRamp(
                "celeste_ch6/tileset_reflection_alt.png",
                new Color[]{
                        Color.valueOf("061412"),
                        Color.valueOf("0f2922"),
                        Color.valueOf("1b4336"),
                        Color.valueOf("2e664d"),
                        Color.valueOf("4d966d"),
                        Color.valueOf("8cd49e")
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

    public static void dispose() {
        if (!loaded) return;
        loaded = false;
        // Note: bg0Sunset/bg1CrystalArch/bg2CrystalArch alias LushCaveParallaxTextures and are disposed there.
        Texture[] owned = {
                reflectionTex, reflectionAltTex, grassTex, grassTopBlades,
                decalMushroomA, decalMushroomB, decalCrystalA, decalCrystalB,
                decalGrassA, decalGrassB, decalAlgaeA, decalRubbleA,
                stalactiteSprite, boulderSprite, spikeSprite, gateTile
        };
        for (Texture t : owned) {
            if (t != null) t.dispose();
        }
        reflectionTex = reflectionAltTex = grassTex = grassTopBlades = null;
        bg0Sunset = bg1CrystalArch = bg2CrystalArch = null;
        decalMushroomA = decalMushroomB = decalCrystalA = decalCrystalB = null;
        decalGrassA = decalGrassB = decalAlgaeA = decalRubbleA = null;
        stalactiteSprite = boulderSprite = spikeSprite = gateTile = null;
    }
}
