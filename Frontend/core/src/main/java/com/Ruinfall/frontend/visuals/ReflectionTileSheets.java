package com.Ruinfall.frontend.visuals;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

/**
 * Loads the extracted Celeste Chapter 6: Reflection pixel-art PNG assets from
 * Frontend/assets/celeste_ch6/ with strict Nearest-neighbor filtering.
 */
public final class ReflectionTileSheets {

    private static boolean loaded = false;

    private static Texture reflectionTex;
    private static Texture grassTex;
    public static TextureRegion[][] reflectionTiles = new TextureRegion[6][15];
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

        reflectionTex = loadNearest("celeste_ch6/tileset_reflection.png");
        grassTex = loadNearest("celeste_ch6/tileset_grass.png");
        for (int c = 0; c < 6; c++) {
            for (int r = 0; r < 15; r++) {
                reflectionTiles[c][r] = new TextureRegion(reflectionTex, c * 8, r * 8, 8, 8);
                grassTiles[c][r] = new TextureRegion(grassTex, c * 8, r * 8, 8, 8);
            }
        }

        bg0Sunset = loadNearest("celeste_ch6/bg0.png");
        bg1CrystalArch = loadNearest("celeste_ch6/bg1.png");
        bg2CrystalArch = loadNearest("celeste_ch6/bg2.png");

        decalMushroomA = loadNearest("celeste_ch6/decal_mushroom_a.png");
        decalMushroomB = loadNearest("celeste_ch6/decal_mushroom_b.png");
        decalCrystalA = loadNearest("celeste_ch6/decal_crystal_a.png");
        decalCrystalB = loadNearest("celeste_ch6/decal_crystal_b.png");
        decalGrassA = loadNearest("celeste_ch6/decal_grass_a.png");
        decalGrassB = loadNearest("celeste_ch6/decal_grass_b.png");
        decalAlgaeA = loadNearest("celeste_ch6/decal_algae_a.png");
        decalRubbleA = loadNearest("celeste_ch6/decal_rubble_a.png");

        gateTile = loadNearest("celeste_ch6/crushblock_face.png");
        spikeSprite = loadNearest("celeste_ch6/spike_up.png");
        stalactiteSprite = decalCrystalA;
        boulderSprite = decalRubbleA;
        grassTopBlades = buildGrassTopBlades();
    }

    private static Texture loadNearest(String internalPath) {
        Texture t = new Texture(Gdx.files.internal(internalPath));
        t.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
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
        Texture[] all = {
                reflectionTex, grassTex, grassTopBlades,
                bg0Sunset, bg1CrystalArch, bg2CrystalArch,
                decalMushroomA, decalMushroomB, decalCrystalA, decalCrystalB,
                decalGrassA, decalGrassB, decalAlgaeA, decalRubbleA,
                spikeSprite, gateTile
        };
        for (Texture t : all) {
            if (t != null) t.dispose();
        }
        reflectionTex = grassTex = grassTopBlades = null;
        bg0Sunset = bg1CrystalArch = bg2CrystalArch = null;
        decalMushroomA = decalMushroomB = decalCrystalA = decalCrystalB = null;
        decalGrassA = decalGrassB = decalAlgaeA = decalRubbleA = null;
        stalactiteSprite = boulderSprite = spikeSprite = gateTile = null;
    }
}
