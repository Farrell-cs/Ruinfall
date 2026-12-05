package com.Ruinfall.frontend.visuals;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;

import java.util.HashMap;
import java.util.Map;

/**
 * Generates and caches crisp nearest-neighbor pixel-art textures (16x16 / 8x16)
 * so every terrain tile, moss cap, spike, water surface, crystal, vine, and boss boulder
 * has a cohesive Celeste-inspired pixel-art aesthetic instead of flat vector rectangles.
 * Headless-safe (returns null when Gdx.graphics is null).
 */
public final class PixelArtTextures {

    private static final Map<String, Texture> CACHE = new HashMap<>();

    private PixelArtTextures() {}

    public static Texture getStoneTile() {
        return getOrCreate("stone", PixelArtTextures::buildStoneTile);
    }

    public static Texture getMossCapTile() {
        return getOrCreate("moss_cap", PixelArtTextures::buildMossCapTile);
    }

    public static Texture getSpikeTile() {
        return getOrCreate("spike", PixelArtTextures::buildSpikeTile);
    }

    public static Texture getWaterTile() {
        return getOrCreate("water", PixelArtTextures::buildWaterTile);
    }

    public static Texture getCrystalTile() {
        return getOrCreate("crystal", PixelArtTextures::buildCrystalTile);
    }

    public static Texture getBoulderTile() {
        return getOrCreate("boulder", PixelArtTextures::buildBoulderTile);
    }

    public static Texture getShockwaveTile() {
        return getOrCreate("shockwave", PixelArtTextures::buildShockwaveTile);
    }

    public static Texture getPillarTile() {
        return getOrCreate("pillar", PixelArtTextures::buildPillarTile);
    }

    public static Texture getVineTile() {
        return getOrCreate("vine", PixelArtTextures::buildVineTile);
    }

    public static Texture getGateTile() {
        return getOrCreate("gate", PixelArtTextures::buildGateTile);
    }

    public static void dispose() {
        for (Texture tex : CACHE.values()) {
            if (tex != null) tex.dispose();
        }
        CACHE.clear();
    }

    private interface Builder {
        Pixmap build();
    }

    private static Texture getOrCreate(String key, Builder builder) {
        Texture existing = CACHE.get(key);
        if (existing != null) return existing;
        if (Gdx.graphics == null) return null;

        Pixmap pm = builder.build();
        Texture tex = new Texture(pm);
        tex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        tex.setWrap(Texture.TextureWrap.Repeat, Texture.TextureWrap.Repeat);
        pm.dispose();
        CACHE.put(key, tex);
        return tex;
    }

    /** 16x16 chiseled cavern stone bricks with pixel mortar, dithering, and highlights. */
    private static Pixmap buildStoneTile() {
        Pixmap pm = new Pixmap(16, 16, Pixmap.Format.RGBA8888);
        Color base = new Color(0.76f, 0.80f, 0.82f, 1f);
        Color dark = new Color(0.46f, 0.52f, 0.55f, 1f);
        Color mortar = new Color(0.28f, 0.34f, 0.38f, 1f);
        Color hi = new Color(0.95f, 0.98f, 1.0f, 1f);

        pm.setColor(base);
        pm.fill();

        // Horizontal mortar seams
        pm.setColor(mortar);
        pm.drawLine(0, 0, 15, 0);
        pm.drawLine(0, 8, 15, 8);
        // Staggered vertical brick joints
        pm.drawLine(7, 0, 7, 8);
        pm.drawLine(15, 0, 15, 8);
        pm.drawLine(3, 8, 3, 15);
        pm.drawLine(11, 8, 11, 15);

        // Top-left bevel highlights on each brick
        pm.setColor(hi);
        pm.drawLine(1, 1, 5, 1);
        pm.drawLine(9, 1, 13, 1);
        pm.drawLine(5, 9, 9, 9);
        pm.drawLine(13, 9, 14, 9);

        // Pixel dither & micro-cracks
        pm.setColor(dark);
        int[][] speckles = {
            {2, 4}, {5, 6}, {10, 3}, {13, 6},
            {1, 12}, {6, 13}, {9, 11}, {14, 14},
            {4, 5}, {12, 4}, {7, 13}, {2, 14}
        };
        for (int[] p : speckles) {
            pm.drawPixel(p[0], p[1]);
        }
        return pm;
    }

    /** 16x16 lush jade moss cap with uneven hanging pixel tufts and bright top pixels. */
    private static Pixmap buildMossCapTile() {
        Pixmap pm = new Pixmap(16, 16, Pixmap.Format.RGBA8888);
        pm.setColor(0f, 0f, 0f, 0f);
        pm.fill();

        Color mossDark = new Color(0.14f, 0.44f, 0.28f, 1f);
        Color mossMid = new Color(0.22f, 0.68f, 0.42f, 1f);
        Color mossHi = new Color(0.45f, 0.90f, 0.56f, 1f);

        int[] tuftDepth = {7, 9, 11, 8, 6, 10, 13, 9, 7, 8, 12, 10, 6, 9, 11, 7};
        for (int x = 0; x < 16; x++) {
            int depth = tuftDepth[x];
            for (int y = 0; y < depth; y++) {
                if (y <= 1) {
                    pm.setColor(mossHi);
                } else if (y < depth - 2) {
                    pm.setColor((x + y) % 3 == 0 ? mossDark : mossMid);
                } else {
                    pm.setColor(mossDark);
                }
                pm.drawPixel(x, y);
            }
        }
        return pm;
    }

    /** 16x16 jagged pixel-art crimson spikes with dark 1px outline & specular highlight. */
    private static Pixmap buildSpikeTile() {
        Pixmap pm = new Pixmap(16, 16, Pixmap.Format.RGBA8888);
        pm.setColor(0f, 0f, 0f, 0f);
        pm.fill();

        Color outline = new Color(0.32f, 0.08f, 0.12f, 1f);
        Color body = new Color(0.86f, 0.24f, 0.28f, 1f);
        Color glint = new Color(1.0f, 0.72f, 0.68f, 1f);

        // Two sharp pixel teeth across 16px width
        for (int tooth = 0; tooth < 2; tooth++) {
            int cx = tooth * 8 + 4;
            for (int y = 2; y < 16; y++) {
                int half = (y - 2) / 3;
                int left = Math.max(tooth * 8, cx - half);
                int right = Math.min(tooth * 8 + 7, cx + half);
                for (int x = left; x <= right; x++) {
                    if (x == left || x == right || y == 2 || y == 15) {
                        pm.setColor(outline);
                    } else if (x == cx - Math.max(0, half - 1) && y < 11) {
                        pm.setColor(glint);
                    } else {
                        pm.setColor(body);
                    }
                    pm.drawPixel(x, y);
                }
            }
        }
        return pm;
    }

    /** 16x16 pixel-art cave water with surface highlight and dithered depth. */
    private static Pixmap buildWaterTile() {
        Pixmap pm = new Pixmap(16, 16, Pixmap.Format.RGBA8888);
        Color deep = new Color(0.06f, 0.22f, 0.28f, 0.84f);
        Color mid = new Color(0.10f, 0.34f, 0.40f, 0.86f);
        Color surf = new Color(0.45f, 0.92f, 0.84f, 0.92f);

        pm.setColor(deep);
        pm.fill();
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                if (y <= 1) {
                    pm.setColor(surf);
                    pm.drawPixel(x, y);
                } else if (y < 6 && (x + y) % 2 == 0) {
                    pm.setColor(mid);
                    pm.drawPixel(x, y);
                } else if ((y == 7 || y == 12) && (x % 6 < 3)) {
                    pm.setColor(mid);
                    pm.drawPixel(x, y);
                }
            }
        }
        return pm;
    }

    /** 16x16 glowing cavern crystal cluster in pixel art. */
    private static Pixmap buildCrystalTile() {
        Pixmap pm = new Pixmap(16, 16, Pixmap.Format.RGBA8888);
        pm.setColor(0f, 0f, 0f, 0f);
        pm.fill();

        Color edge = new Color(0.16f, 0.56f, 0.48f, 1f);
        Color core = new Color(0.42f, 0.96f, 0.76f, 1f);
        Color shine = new Color(0.92f, 1.0f, 0.88f, 1f);

        // Tall center shard
        drawPixelShard(pm, 7, 1, 3, 14, edge, core, shine);
        // Left angled shard
        drawPixelShard(pm, 3, 6, 3, 9, edge, core, shine);
        // Right shorter shard
        drawPixelShard(pm, 11, 8, 3, 7, edge, core, shine);
        return pm;
    }

    private static void drawPixelShard(Pixmap pm, int cx, int topY, int w, int h, Color edge, Color core, Color shine) {
        for (int dy = 0; dy < h; dy++) {
            int y = topY + dy;
            if (y < 0 || y >= 16) continue;
            int half = dy < 2 ? 0 : (w / 2);
            for (int x = cx - half; x <= cx + half; x++) {
                if (x < 0 || x >= 16) continue;
                if (x == cx - half || x == cx + half || dy == 0) {
                    pm.setColor(edge);
                } else if (x == cx && dy < h / 2) {
                    pm.setColor(shine);
                } else {
                    pm.setColor(core);
                }
                pm.drawPixel(x, y);
            }
        }
    }

    /** 16x16 cracked cavern boulder for boss grab-and-throw environmental attack. */
    private static Pixmap buildBoulderTile() {
        Pixmap pm = new Pixmap(16, 16, Pixmap.Format.RGBA8888);
        pm.setColor(0f, 0f, 0f, 0f);
        pm.fill();

        Color outline = new Color(0.14f, 0.20f, 0.22f, 1f);
        Color rockDark = new Color(0.28f, 0.36f, 0.38f, 1f);
        Color rockMid = new Color(0.46f, 0.54f, 0.55f, 1f);
        Color rockHi = new Color(0.72f, 0.82f, 0.78f, 1f);
        Color moss = new Color(0.28f, 0.76f, 0.46f, 1f);

        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                float dx = x - 7.5f;
                float dy = y - 7.5f;
                float dist = (float) Math.sqrt(dx * dx + dy * dy);
                if (dist > 7.2f) continue;
                if (dist > 6.1f) {
                    pm.setColor(outline);
                } else if (y < 5 && x > 3 && x < 12 && (x + y) % 2 == 0) {
                    pm.setColor(moss);
                } else if (dx + dy < -2.5f) {
                    pm.setColor(rockHi);
                } else if (dx + dy > 3.0f) {
                    pm.setColor(rockDark);
                } else {
                    pm.setColor(rockMid);
                }
                pm.drawPixel(x, y);
            }
        }
        // Cracks across the boulder
        pm.setColor(outline);
        pm.drawLine(5, 6, 8, 9);
        pm.drawLine(8, 9, 11, 8);
        pm.drawLine(8, 9, 7, 12);
        return pm;
    }

    /** 16x16 serrated pixel-art energy shockwave crest. */
    private static Pixmap buildShockwaveTile() {
        Pixmap pm = new Pixmap(16, 16, Pixmap.Format.RGBA8888);
        pm.setColor(0f, 0f, 0f, 0f);
        pm.fill();

        Color outer = new Color(0.22f, 0.86f, 0.82f, 0.95f);
        Color inner = new Color(0.88f, 1.0f, 0.98f, 1.0f);
        for (int y = 2; y < 16; y++) {
            int indent = (16 - y) / 3;
            for (int x = indent; x < 16 - indent; x++) {
                if (x == indent || x == 15 - indent || y == 2) {
                    pm.setColor(outer);
                } else if (y > 6 && x > indent + 2 && x < 13 - indent) {
                    pm.setColor(inner);
                } else {
                    pm.setColor(outer);
                }
                pm.drawPixel(x, y);
            }
        }
        return pm;
    }

    /** 16x16 background stone pillar with vertical pixel fluting. */
    private static Pixmap buildPillarTile() {
        Pixmap pm = new Pixmap(16, 16, Pixmap.Format.RGBA8888);
        Color base = new Color(0.75f, 0.80f, 0.82f, 1f);
        Color shade = new Color(0.55f, 0.62f, 0.65f, 1f);
        Color hi = new Color(0.90f, 0.95f, 0.96f, 1f);

        pm.setColor(base);
        pm.fill();
        pm.setColor(shade);
        pm.drawLine(0, 0, 0, 15);
        pm.drawLine(1, 0, 1, 15);
        pm.drawLine(14, 0, 14, 15);
        pm.drawLine(15, 0, 15, 15);
        pm.drawLine(6, 0, 6, 15);
        pm.drawLine(10, 0, 10, 15);
        pm.setColor(hi);
        pm.drawLine(3, 0, 3, 15);
        pm.drawLine(8, 0, 8, 15);
        // Horizontal stone band
        pm.setColor(shade);
        pm.drawLine(0, 7, 15, 7);
        return pm;
    }

    /** 8x16 hanging pixel-art mossy vine with leaf pixels. */
    private static Pixmap buildVineTile() {
        Pixmap pm = new Pixmap(8, 16, Pixmap.Format.RGBA8888);
        pm.setColor(0f, 0f, 0f, 0f);
        pm.fill();

        Color stem = new Color(0.18f, 0.52f, 0.30f, 1f);
        Color leaf = new Color(0.38f, 0.84f, 0.50f, 1f);
        for (int y = 0; y < 16; y++) {
            int cx = 3 + ((y / 4) % 2);
            pm.setColor(stem);
            pm.drawPixel(cx, y);
            pm.drawPixel(cx + 1, y);
            if (y % 4 == 1) {
                pm.setColor(leaf);
                pm.drawPixel(cx - 1, y);
                pm.drawPixel(cx - 2, y + 1);
            } else if (y % 4 == 3) {
                pm.setColor(leaf);
                pm.drawPixel(cx + 2, y);
                pm.drawPixel(cx + 3, Math.min(15, y + 1));
            }
        }
        return pm;
    }

    /** 16x16 sealed ancient gate stone with glowing jade rune pixels. */
    private static Pixmap buildGateTile() {
        Pixmap pm = buildStoneTile();
        Color rune = new Color(0.42f, 0.96f, 0.78f, 1f);
        pm.setColor(rune);
        pm.drawLine(7, 3, 7, 12);
        pm.drawLine(8, 3, 8, 12);
        pm.drawPixel(6, 5);
        pm.drawPixel(9, 5);
        pm.drawPixel(6, 10);
        pm.drawPixel(9, 10);
        return pm;
    }
}
