package com.Ruinfall.frontend.visuals;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

/**
 * Procedural Nearest-filtered 48x120 (6x15 of 8x8) pixel-art tilesets,
 * parallax layers, and decals modeled directly after Celeste Chapter 6: Reflection
 * (tilesets/reflection, tilesets/grass, bgs/06/bg0..2, decals/6-reflection).
 */
public final class ReflectionTileSheets {

    private static boolean loaded = false;

    private static Texture reflectionTex;
    private static Texture grassTex;
    public static TextureRegion[][] reflectionTiles = new TextureRegion[6][15];
    public static TextureRegion[][] grassTiles = new TextureRegion[6][15];

    public static Texture grassTopBlades;   // overlaid above top-exposed grass tiles (grass_top_a)
    public static Texture bg0Sunset;        // 320x180 warm orange-amber cloud sky + stars
    public static Texture bg1CrystalArch;   // 320x136 far dark-burgundy crystal arch silhouette
    public static Texture bg2CrystalArch;   // 320x164 mid dark-burgundy crystal arch silhouette
    public static Texture decalMushroom;    // 12x12 glowing cave mushroom
    public static Texture decalCrystal;     // 12x16 emerald/cyan crystal shard
    public static Texture stalactiteSprite; // 16x24 tapered pixel stalactite
    public static Texture boulderSprite;    // 16x16 mossy pixel boulder
    public static Texture spikeSprite;      // 16x16 crimson-magenta crystal spikes
    public static Texture gateTile;         // 16x16 carved stone seal with cyan nodes

    // Exact Chapter 6: Reflection palette extracted from unpacked references
    private static final Color R_CENTER = Color.valueOf("0b0d38");
    private static final Color R_DEEP   = Color.valueOf("15245c");
    private static final Color R_MID    = Color.valueOf("2a7ab0");
    private static final Color R_LIGHT  = Color.valueOf("6cd6eb");
    private static final Color R_GLINT  = Color.valueOf("e4fdff");

    private static final Color G_SHADOW = Color.valueOf("092c14");
    private static final Color G_DARK   = Color.valueOf("145e22");
    private static final Color G_MID    = Color.valueOf("2ea832");
    private static final Color G_BRIGHT = Color.valueOf("76e846");
    private static final Color G_TIP    = Color.valueOf("c6ff6e");

    private ReflectionTileSheets() {}

    public static void ensureLoaded() {
        if (loaded) return;
        loaded = true;

        reflectionTex = buildReflectionSheet();
        grassTex = buildGrassSheet();
        for (int c = 0; c < 6; c++) {
            for (int r = 0; r < 15; r++) {
                reflectionTiles[c][r] = new TextureRegion(reflectionTex, c * 8, r * 8, 8, 8);
                grassTiles[c][r] = new TextureRegion(grassTex, c * 8, r * 8, 8, 8);
            }
        }

        grassTopBlades = buildGrassTopBlades();
        bg0Sunset = buildBg0Sunset();
        bg1CrystalArch = buildCrystalArchBg(320, 136, 17);
        bg2CrystalArch = buildCrystalArchBg(320, 164, 37);
        decalMushroom = buildMushroom();
        decalCrystal = buildCrystalShard();
        stalactiteSprite = buildStalactite();
        boulderSprite = buildBoulder();
        spikeSprite = buildSpikes();
        gateTile = buildGateTile();
    }

    private static Texture toNearest(Pixmap pm) {
        Texture t = new Texture(pm);
        t.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        pm.dispose();
        return t;
    }

    /**
     * Builds the 48x120 (6x15 of 8x8) Reflection crystal-crust tileset:
     * - cols 0..4: 45-degree diagonal cyan-blue crystal facets with white-cyan glints
     * - col 5, rows 0..11 (padding): deep midnight-indigo with diagonal cyan flecks
     * - col 5, rows 12..14 (center): calm deep midnight-indigo (#0b0d38)
     */
    private static Texture buildReflectionSheet() {
        Pixmap pm = new Pixmap(48, 120, Pixmap.Format.RGBA8888);
        pm.setColor(0, 0, 0, 0);
        pm.fill();

        for (int row = 0; row < 15; row++) {
            for (int col = 0; col < 6; col++) {
                int ox = col * 8;
                int oy = row * 8;

                if (col == 5) {
                    // Column 5: padding (rows 0..11) and center (rows 12..14)
                    pm.setColor(R_CENTER);
                    pm.fillRectangle(ox, oy, 8, 8);
                    if (row < 12) {
                        // Diagonal crystal flecks transitioning into calm center
                        for (int py = 0; py < 8; py++) {
                            for (int px = 0; px < 8; px++) {
                                int diag = (px + py + row * 3) % 7;
                                if (diag == 0 && ((px ^ row) & 1) == 0) {
                                    pm.setColor(R_DEEP);
                                    pm.drawPixel(ox + px, oy + py);
                                } else if (diag == 1 && (row < 6) && ((px + row) % 4 == 0)) {
                                    pm.setColor(R_MID);
                                    pm.drawPixel(ox + px, oy + py);
                                }
                            }
                        }
                    } else {
                        // Subtle deep-indigo diagonal grain in center tiles
                        pm.setColor(R_DEEP);
                        if (row == 13) pm.drawPixel(ox + 2, oy + 5);
                        if (row == 14) pm.drawPixel(ox + 5, oy + 2);
                    }
                    continue;
                }

                // Columns 0..4: 45-degree faceted cyan-blue crystal crust
                for (int py = 0; py < 8; py++) {
                    for (int px = 0; px < 8; px++) {
                        int d = (px + py + col * 2 + row) % 6;
                        Color c;
                        if (d == 0) c = R_DEEP;
                        else if (d == 1) c = R_MID;
                        else if (d <= 4) c = R_LIGHT;
                        else c = R_GLINT;
                        pm.setColor(c);
                        pm.drawPixel(ox + px, oy + py);
                    }
                }

                // Carve rounded transparent outer corners on corner/tip tiles
                boolean roundTL = (row == 6 || row == 8 || row == 10 || row == 11);
                boolean roundTR = (row == 6 || row == 9 || row == 10 || row == 12);
                boolean roundBL = (row == 7 || row == 8 || row == 10 || row == 13);
                boolean roundBR = (row == 7 || row == 9 || row == 10 || row == 14);
                pm.setColor(0, 0, 0, 0);
                if (roundTL) { pm.drawPixel(ox, oy); pm.drawPixel(ox + 1, oy); pm.drawPixel(ox, oy + 1); }
                if (roundTR) { pm.drawPixel(ox + 7, oy); pm.drawPixel(ox + 6, oy); pm.drawPixel(ox + 7, oy + 1); }
                if (roundBL) { pm.drawPixel(ox, oy + 7); pm.drawPixel(ox + 1, oy + 7); pm.drawPixel(ox, oy + 6); }
                if (roundBR) { pm.drawPixel(ox + 7, oy + 7); pm.drawPixel(ox + 6, oy + 7); pm.drawPixel(ox + 7, oy + 6); }

                // Bright white-cyan rim on top-exposed edges
                if (row == 0 || row == 4 || row == 6 || row == 8 || row == 9 || row == 10 || row == 11 || row == 12) {
                    pm.setColor(R_GLINT);
                    for (int px = 1; px < 7; px++) {
                        if (((px + col) & 1) == 0) pm.drawPixel(ox + px, oy);
                    }
                }
                // Dark indigo anchor on bottom-facing underside
                if (row == 1 || row == 4 || row == 7 || row == 13 || row == 14) {
                    pm.setColor(R_CENTER);
                    pm.drawLine(ox + 1, oy + 7, ox + 6, oy + 7);
                }
            }
        }
        return toNearest(pm);
    }

    /**
     * Builds the 48x120 (6x15 of 8x8) lush 4-green leafy grass tileset (id="h").
     */
    private static Texture buildGrassSheet() {
        Pixmap pm = new Pixmap(48, 120, Pixmap.Format.RGBA8888);
        pm.setColor(0, 0, 0, 0);
        pm.fill();

        for (int row = 0; row < 15; row++) {
            for (int col = 0; col < 6; col++) {
                int ox = col * 8;
                int oy = row * 8;

                for (int py = 0; py < 8; py++) {
                    for (int px = 0; px < 8; px++) {
                        int d = (px - py + 16 + col * 2 + row) % 5;
                        Color c;
                        if (col == 5 && row >= 12) {
                            c = (d == 0) ? G_SHADOW : G_DARK;
                        } else if (col == 5) {
                            c = (d == 0) ? G_SHADOW : (d <= 2 ? G_DARK : G_MID);
                        } else {
                            c = (d == 0) ? G_SHADOW : (d == 1 ? G_DARK : (d <= 3 ? G_MID : G_BRIGHT));
                        }
                        pm.setColor(c);
                        pm.drawPixel(ox + px, oy + py);
                    }
                }

                if (col < 5) {
                    boolean roundTL = (row == 6 || row == 8 || row == 10 || row == 11);
                    boolean roundTR = (row == 6 || row == 9 || row == 10 || row == 12);
                    boolean roundBL = (row == 7 || row == 8 || row == 10 || row == 13);
                    boolean roundBR = (row == 7 || row == 9 || row == 10 || row == 14);
                    pm.setColor(0, 0, 0, 0);
                    if (roundTL) { pm.drawPixel(ox, oy); pm.drawPixel(ox + 1, oy); pm.drawPixel(ox, oy + 1); }
                    if (roundTR) { pm.drawPixel(ox + 7, oy); pm.drawPixel(ox + 6, oy); pm.drawPixel(ox + 7, oy + 1); }
                    if (roundBL) { pm.drawPixel(ox, oy + 7); pm.drawPixel(ox + 1, oy + 7); pm.drawPixel(ox, oy + 6); }
                    if (roundBR) { pm.drawPixel(ox + 7, oy + 7); pm.drawPixel(ox + 6, oy + 7); pm.drawPixel(ox + 7, oy + 6); }

                    if (row == 0 || row == 4 || row == 6 || row == 8 || row == 9 || row == 10 || row == 11 || row == 12) {
                        pm.setColor(G_TIP);
                        pm.drawLine(ox + 1, oy, ox + 6, oy);
                    }
                }
            }
        }
        return toNearest(pm);
    }

    private static Texture buildGrassTopBlades() {
        Pixmap pm = new Pixmap(8, 5, Pixmap.Format.RGBA8888);
        pm.setColor(0, 0, 0, 0);
        pm.fill();
        int[] heights = {2, 4, 1, 3, 2, 4, 3, 1};
        for (int x = 0; x < 8; x++) {
            int h = heights[x];
            for (int r = 0; r < h; r++) {
                pm.setColor(r == h - 1 ? G_TIP : (r == 0 ? G_MID : G_BRIGHT));
                pm.drawPixel(x, 4 - r);
            }
        }
        return toNearest(pm);
    }

    private static Texture buildBg0Sunset() {
        // Warm fiery orange-amber sunset sky with wispy layered clouds & twinkling stars (bgs/06/bg0)
        Pixmap pm = new Pixmap(320, 180, Pixmap.Format.RGBA8888);
        Color skyBase = Color.valueOf("e85d22");
        Color cloudWarm = Color.valueOf("f47c2c");
        Color cloudGold = Color.valueOf("ffa838");
        pm.setColor(skyBase);
        pm.fill();

        // Central warm golden horizon glow band
        for (int y = 42; y < 138; y++) {
            float waveTop = 48 + (float) Math.sin(y * 0.12) * 4;
            pm.setColor(y > 60 && y < 120 ? cloudGold : cloudWarm);
            pm.drawLine(0, y, 319, y);
        }
        // Wispy cloud crests
        pm.setColor(skyBase);
        for (int x = 0; x < 320; x++) {
            int crest = (int) (Math.sin(x * 0.05) * 8 + Math.cos(x * 0.13) * 5);
            pm.fillRectangle(x, 0, 1, Math.max(0, 44 + crest));
            pm.fillRectangle(x, Math.min(179, 136 - crest), 1, 50);
        }
        // Twinkling yellow/white star specks
        for (int i = 0; i < 24; i++) {
            int sx = (i * 53 + 17) % 316;
            int sy = (i < 12) ? (6 + (i * 19) % 34) : (144 + (i * 17) % 30);
            pm.setColor(i % 2 == 0 ? Color.valueOf("fff8c4") : Color.valueOf("ffd44c"));
            pm.drawPixel(sx, sy);
        }
        return toNearest(pm);
    }

    private static Texture buildCrystalArchBg(int w, int h, int seed) {
        // Dark burgundy-maroon jagged crystal-spike arch silhouette (bgs/06/bg1 & bg2)
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        pm.setColor(0, 0, 0, 0);
        pm.fill();

        Color dark = Color.valueOf("260a0e");
        Color facet = Color.valueOf("46141e");

        // Undulating organic rock arch band
        for (int x = 0; x < w; x++) {
            double ang = (x + seed * 7) * (Math.PI * 2.0 / w);
            int cy = (int) (h * 0.56 + Math.sin(ang * 2.0) * 16 + Math.cos(ang * 3.0) * 8);
            int thick = 14 + (int) (Math.abs(Math.sin(ang * 5.0)) * 10);
            pm.setColor(dark);
            pm.fillRectangle(x, Math.max(0, cy - thick / 2), 1, thick);
            pm.setColor(facet);
            pm.fillRectangle(x, Math.max(0, cy - thick / 2), 1, 3);
        }

        // Protruding angled burgundy crystal spikes along top & bottom of the arch
        for (int i = 0; i < 16; i++) {
            int bx = (i * 21 + seed * 5) % w;
            double ang = (bx + seed * 7) * (Math.PI * 2.0 / w);
            int cy = (int) (h * 0.56 + Math.sin(ang * 2.0) * 16 + Math.cos(ang * 3.0) * 8);
            int dir = (i % 3 == 0) ? 1 : -1;
            int tilt = ((i % 2 == 0) ? 1 : -1) * (6 + (i % 4) * 3);
            int len = 18 + (i * 7) % 24;
            int tx = bx + tilt;
            int ty = cy + dir * len;
            pm.setColor(dark);
            pm.fillTriangle(bx - 5, cy, bx + 5, cy, tx, ty);
            pm.setColor(facet);
            pm.fillTriangle(bx - 2, cy, bx + 2, cy, tx, ty);
        }
        return toNearest(pm);
    }

    private static Texture buildMushroom() {
        Pixmap pm = new Pixmap(12, 12, Pixmap.Format.RGBA8888);
        pm.setColor(0, 0, 0, 0);
        pm.fill();
        pm.setColor(Color.valueOf("d8e8c8"));
        pm.fillRectangle(5, 6, 2, 6);
        pm.setColor(Color.valueOf("c83228"));
        pm.fillRectangle(2, 3, 8, 4);
        pm.fillRectangle(3, 2, 6, 1);
        pm.setColor(Color.valueOf("ff9c6c"));
        pm.drawPixel(4, 4);
        pm.drawPixel(7, 3);
        return toNearest(pm);
    }

    private static Texture buildCrystalShard() {
        Pixmap pm = new Pixmap(12, 16, Pixmap.Format.RGBA8888);
        pm.setColor(0, 0, 0, 0);
        pm.fill();
        pm.setColor(Color.valueOf("124e3e"));
        pm.fillTriangle(2, 15, 10, 15, 6, 1);
        pm.setColor(Color.valueOf("26a882"));
        pm.fillTriangle(4, 15, 9, 15, 6, 2);
        pm.setColor(Color.valueOf("8cf8d6"));
        pm.drawLine(6, 2, 6, 13);
        return toNearest(pm);
    }

    private static Texture buildStalactite() {
        Pixmap pm = new Pixmap(16, 24, Pixmap.Format.RGBA8888);
        pm.setColor(0, 0, 0, 0);
        pm.fill();
        for (int y = 0; y < 23; y++) {
            int hw = Math.max(1, (int) ((1f - y / 23f) * 7f));
            pm.setColor(R_DEEP);
            pm.fillRectangle(8 - hw, y, hw, 1);
            pm.setColor(R_LIGHT);
            pm.fillRectangle(8, y, hw, 1);
            if (y < 14) {
                pm.setColor(R_GLINT);
                pm.drawPixel(8 + hw - 1, y);
            }
        }
        return toNearest(pm);
    }

    private static Texture buildBoulder() {
        Pixmap pm = new Pixmap(16, 16, Pixmap.Format.RGBA8888);
        pm.setColor(0, 0, 0, 0);
        pm.fill();
        pm.setColor(R_CENTER);
        pm.fillCircle(8, 8, 7);
        pm.setColor(R_DEEP);
        pm.fillCircle(8, 8, 6);
        pm.setColor(G_MID);
        pm.fillRectangle(4, 2, 8, 3);
        pm.setColor(G_BRIGHT);
        pm.fillRectangle(5, 2, 6, 1);
        return toNearest(pm);
    }

    private static Texture buildSpikes() {
        Pixmap pm = new Pixmap(16, 16, Pixmap.Format.RGBA8888);
        pm.setColor(0, 0, 0, 0);
        pm.fill();
        int[] xs = {2, 8, 13};
        int[] hs = {11, 14, 10};
        for (int i = 0; i < 3; i++) {
            pm.setColor(Color.valueOf("701438"));
            pm.fillTriangle(xs[i] - 2, 15, xs[i] + 2, 15, xs[i], 15 - hs[i]);
            pm.setColor(Color.valueOf("e83868"));
            pm.fillTriangle(xs[i], 15, xs[i] + 2, 15, xs[i], 15 - hs[i]);
            pm.setColor(Color.valueOf("ffd4e8"));
            pm.drawPixel(xs[i], 15 - hs[i]);
        }
        return toNearest(pm);
    }

    private static Texture buildGateTile() {
        Pixmap pm = new Pixmap(16, 16, Pixmap.Format.RGBA8888);
        pm.setColor(R_CENTER);
        pm.fill();
        pm.setColor(R_MID);
        pm.drawRectangle(1, 1, 14, 14);
        pm.setColor(R_GLINT);
        pm.fillRectangle(2, 2, 2, 2);
        pm.fillRectangle(12, 2, 2, 2);
        pm.fillRectangle(2, 12, 2, 2);
        pm.fillRectangle(12, 12, 2, 2);
        return toNearest(pm);
    }

    public static void dispose() {
        if (!loaded) return;
        loaded = false;
        if (reflectionTex != null) { reflectionTex.dispose(); reflectionTex = null; }
        if (grassTex != null) { grassTex.dispose(); grassTex = null; }
        if (grassTopBlades != null) { grassTopBlades.dispose(); grassTopBlades = null; }
        if (bg0Sunset != null) { bg0Sunset.dispose(); bg0Sunset = null; }
        if (bg1CrystalArch != null) { bg1CrystalArch.dispose(); bg1CrystalArch = null; }
        if (bg2CrystalArch != null) { bg2CrystalArch.dispose(); bg2CrystalArch = null; }
        if (decalMushroom != null) { decalMushroom.dispose(); decalMushroom = null; }
        if (decalCrystal != null) { decalCrystal.dispose(); decalCrystal = null; }
        if (stalactiteSprite != null) { stalactiteSprite.dispose(); stalactiteSprite = null; }
        if (boulderSprite != null) { boulderSprite.dispose(); boulderSprite = null; }
        if (spikeSprite != null) { spikeSprite.dispose(); spikeSprite = null; }
        if (gateTile != null) { gateTile.dispose(); gateTile = null; }
    }
}
