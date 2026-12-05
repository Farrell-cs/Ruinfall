package com.Ruinfall.frontend.prologue;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Generates and manages all 320x180 nearest-neighbor pixel-art textures for the
 * Cave Prologue: 16x3 autotiled 8x8 terrain, thorns, bridge planks, crumble lip,
 * banded parallax layers, animated waterfalls, banded radial glows, light shafts,
 * mushrooms, crystals, glow-berries, dash crystals, and collectible cave berry.
 */
public class PrologueArt {
    private final List<Texture> ownedTextures = new ArrayList<>();

    private final Texture[][] terrainTiles = new Texture[16][3];
    private final Texture[] thornTiles = new Texture[2];
    private Texture bridgeTile;
    private Texture crumbleTile;
    private Texture waterTile;

    private Texture parallaxL0;
    private Texture parallaxL1;
    private Texture parallaxL2;
    private Texture parallaxL3;
    private Texture waterfallStripe;

    private Texture radialGlow;
    private Texture lightShaftBand;

    private Texture mushroomTex;
    private Texture crystalTex;
    private Texture glowBerryTex;
    private final Texture[] berryCollectible = new Texture[2];
    private final Texture[] dashCrystalTex = new Texture[2];

    private float animTime = 0f;

    public PrologueArt() {
        if (Gdx.graphics == null) return;
        buildTerrainTiles();
        buildSpecialTiles();
        buildParallaxLayers();
        buildLighting();
        buildDecorSprites();
    }

    private Texture register(Pixmap pm, boolean wrapX) {
        Texture tex = new Texture(pm);
        tex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        if (wrapX) {
            tex.setWrap(Texture.TextureWrap.Repeat, Texture.TextureWrap.ClampToEdge);
        }
        pm.dispose();
        ownedTextures.add(tex);
        return tex;
    }

    private Texture sprite(String[] rows, Map<Character, Color> pal) {
        int h = rows.length;
        int w = rows[0].length();
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        pm.setColor(0f, 0f, 0f, 0f);
        pm.fill();
        for (int y = 0; y < h; y++) {
            String row = rows[y];
            for (int x = 0; x < w; x++) {
                char c = row.charAt(x);
                Color col = pal.get(c);
                if (col != null) {
                    pm.setColor(col);
                    pm.drawPixel(x, y);
                }
            }
        }
        return register(pm, false);
    }

    private void buildTerrainTiles() {
        for (int mask = 0; mask < 16; mask++) {
            boolean openN = (mask & 1) == 0;
            boolean openE = (mask & 2) == 0;
            boolean openS = (mask & 4) == 0;
            boolean openW = (mask & 8) == 0;

            for (int v = 0; v < 3; v++) {
                Pixmap pm = new Pixmap(8, 8, Pixmap.Format.RGBA8888);
                // Base dark wet earth with non-repeating organic dithering & roots/pebbles
                for (int y = 0; y < 8; y++) {
                    for (int x = 0; x < 8; x++) {
                        int n = (x * 37 + y * 91 + v * 53 + mask * 29) ^ ((x + 3) * (y + 5) * (v + 1));
                        int h = Math.abs(n) & 15;
                        if (h < 3) {
                            pm.setColor(ProloguePalette.EARTH_MID);
                        } else if (h == 4 && ((x + v) % 2 == 0)) {
                            pm.setColor(ProloguePalette.EARTH_ROOT);
                        } else if (h == 11) {
                            pm.setColor(ProloguePalette.LIME_DARK);
                        } else {
                            pm.setColor(ProloguePalette.EARTH_DARK);
                        }
                        pm.drawPixel(x, y);
                    }
                }

                // Limestone rim on exposed E/S/W faces
                if (openW) {
                    for (int y = 0; y < 8; y++) {
                        pm.setColor((y + v) % 3 == 0 ? ProloguePalette.LIME_DARK : ProloguePalette.LIME_MID);
                        pm.drawPixel(0, y);
                    }
                }
                if (openE) {
                    for (int y = 0; y < 8; y++) {
                        pm.setColor((y + v) % 3 == 0 ? ProloguePalette.LIME_DARK : ProloguePalette.LIME_MID);
                        pm.drawPixel(7, y);
                    }
                }
                if (openS) {
                    for (int x = 0; x < 8; x++) {
                        pm.setColor((x + v) % 2 == 0 ? ProloguePalette.LIME_DARK : ProloguePalette.LIME_MID);
                        pm.drawPixel(x, 7);
                        if ((x + v) % 4 == 1) {
                            pm.setColor(ProloguePalette.LIME_DARK);
                            pm.drawPixel(x, 6);
                        }
                    }
                }

                // Bright 2-px emerald moss top edge when top is open (y=0,1 in Pixmap top-down)
                if (openN) {
                    for (int x = 0; x < 8; x++) {
                        boolean highlight = ((x + v) % 3 != 0);
                        pm.setColor(highlight ? ProloguePalette.MOSS_LIGHT : ProloguePalette.MOSS_MID);
                        pm.drawPixel(x, 0);
                        pm.setColor((x + v) % 2 == 0 ? ProloguePalette.MOSS_MID : ProloguePalette.MOSS_DARK);
                        pm.drawPixel(x, 1);
                        if ((x * 5 + v) % 4 == 0) {
                            pm.setColor(ProloguePalette.MOSS_DARK);
                            pm.drawPixel(x, 2);
                        }
                    }
                    // Hanging moss drips over open left/right edges
                    if (openW) {
                        pm.setColor(ProloguePalette.MOSS_MID);
                        pm.drawPixel(0, 2);
                        if (v != 1) pm.drawPixel(0, 3);
                    }
                    if (openE) {
                        pm.setColor(ProloguePalette.MOSS_MID);
                        pm.drawPixel(7, 2);
                        if (v != 2) pm.drawPixel(7, 3);
                    }
                }

                terrainTiles[mask][v] = register(pm, false);
            }
        }
    }

    private void buildSpecialTiles() {
        Map<Character, Color> thornPal = new HashMap<>();
        thornPal.put('d', ProloguePalette.THORN_DARK);
        thornPal.put('m', ProloguePalette.THORN_MID);
        thornPal.put('b', ProloguePalette.THORN_BRIGHT);

        thornTiles[0] = sprite(new String[]{
            "........",
            "........",
            "........",
            "........",
            ".b....b.",
            "dmd..dmd",
            "dmmddmmd",
            "dddddddd"
        }, thornPal);

        thornTiles[1] = sprite(new String[]{
            "........",
            "........",
            "........",
            "..b.....",
            ".dmd..b.",
            "dmmddmmd",
            "ddmddmdd",
            "dddddddd"
        }, thornPal);

        Map<Character, Color> bridgePal = new HashMap<>();
        bridgePal.put('r', ProloguePalette.EARTH_ROOT);
        bridgePal.put('e', ProloguePalette.EARTH_MID);
        bridgePal.put('d', ProloguePalette.EARTH_DARK);
        bridgePal.put('m', ProloguePalette.MOSS_MID);
        bridgePal.put('l', ProloguePalette.MOSS_LIGHT);
        bridgePal.put('k', ProloguePalette.LIME_MID);

        bridgeTile = sprite(new String[]{
            "lmrrlrml",
            "rrrrrrrr",
            "eeddddee",
            "dmkddkmd",
            "dddddddd",
            "..d..d..",
            "........",
            "........"
        }, bridgePal);

        Map<Character, Color> crumblePal = new HashMap<>();
        crumblePal.put('l', ProloguePalette.MOSS_LIGHT);
        crumblePal.put('m', ProloguePalette.MOSS_MID);
        crumblePal.put('s', ProloguePalette.LIME_LIGHT);
        crumblePal.put('k', ProloguePalette.LIME_MID);
        crumblePal.put('d', ProloguePalette.LIME_DARK);
        crumblePal.put('c', ProloguePalette.EARTH_DARK);

        crumbleTile = sprite(new String[]{
            "lmllmmll",
            "skkckkcs",
            "kcckkcck",
            "kdcckdkc",
            "dkcddcdk",
            "dckddddk",
            ".dd..dd.",
            "........"
        }, crumblePal);

        Pixmap wpm = new Pixmap(8, 8, Pixmap.Format.RGBA8888);
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
                if (y == 0) {
                    wpm.setColor(ProloguePalette.WATER_TOP);
                } else if (y < 3 && (x + y) % 2 == 0) {
                    wpm.setColor(ProloguePalette.WATER_MID);
                } else {
                    wpm.setColor(ProloguePalette.WATER_DEEP);
                }
                wpm.drawPixel(x, y);
            }
        }
        waterTile = register(wpm, true);
    }

    private void buildParallaxLayers() {
        // L0: Banded static indigo cavern gradient (no smooth gradient)
        Pixmap p0 = new Pixmap(320, 180, Pixmap.Format.RGBA8888);
        Color[] bands = {
            Color.valueOf("0a0c1bff"),
            Color.valueOf("0e1022ff"),
            Color.valueOf("13172eff"),
            Color.valueOf("181d38ff"),
            Color.valueOf("1d2342ff")
        };
        int bandH = 36;
        for (int b = 0; b < bands.length; b++) {
            p0.setColor(bands[b]);
            p0.fillRectangle(0, b * bandH, 320, bandH);
        }
        parallaxL0 = register(p0, true);

        // L1: Distant cavern wall silhouettes + waterfall basins
        Pixmap p1 = new Pixmap(320, 180, Pixmap.Format.RGBA8888);
        p1.setColor(0f, 0f, 0f, 0f);
        p1.fill();
        p1.setColor(ProloguePalette.BG_MID);
        for (int x = 0; x < 320; x++) {
            int colX = x / 4;
            int topDepth = 22 + (int) (Math.abs(Math.sin(colX * 0.37f)) * 28);
            int botHeight = 18 + (int) (Math.abs(Math.cos(colX * 0.29f)) * 24);
            p1.fillRectangle(x, 0, 1, topDepth);
            p1.fillRectangle(x, 180 - botHeight, 1, botHeight);
            // Distant support pillars
            if ((colX % 22) < 3) {
                p1.fillRectangle(x, 0, 1, 180);
            }
        }
        parallaxL1 = register(p1, true);

        // Animated 2-px-tall waterfall stripe pattern (8x16 wrapping vertically & drawn in L1 slots)
        Pixmap wf = new Pixmap(8, 16, Pixmap.Format.RGBA8888);
        for (int y = 0; y < 16; y++) {
            int stripe = (y / 2) % 4;
            for (int x = 0; x < 8; x++) {
                if (x == 0 || x == 7) {
                    wf.setColor(0.08f, 0.22f, 0.34f, 0.55f);
                } else if (stripe == 0 && (x % 2 == 1)) {
                    wf.setColor(ProloguePalette.WATER_TOP.r, ProloguePalette.WATER_TOP.g, ProloguePalette.WATER_TOP.b, 0.55f);
                } else if (stripe == 2) {
                    wf.setColor(0.20f, 0.56f, 0.68f, 0.48f);
                } else {
                    wf.setColor(0.12f, 0.34f, 0.46f, 0.42f);
                }
                wf.drawPixel(x, y);
            }
        }
        waterfallStripe = new Texture(wf);
        waterfallStripe.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        waterfallStripe.setWrap(Texture.TextureWrap.Repeat, Texture.TextureWrap.Repeat);
        wf.dispose();
        ownedTextures.add(waterfallStripe);

        // L2: Hanging stalactite silhouettes
        Pixmap p2 = new Pixmap(320, 180, Pixmap.Format.RGBA8888);
        p2.setColor(0f, 0f, 0f, 0f);
        p2.fill();
        p2.setColor(ProloguePalette.BG_FAR_WALL);
        for (int i = 0; i < 20; i++) {
            int sx = i * 16 + (i % 3) * 3;
            int w = 5 + (i % 4) * 2;
            int len = 24 + ((i * 13) % 34);
            for (int row = 0; row < len; row++) {
                int half = Math.max(1, (w * (len - row)) / (2 * len));
                p2.fillRectangle(sx - half, row, half * 2, 1);
            }
        }
        parallaxL2 = register(p2, true);

        // L3: Glowing vine curtains with tiny bioluminescent dots
        Pixmap p3 = new Pixmap(320, 180, Pixmap.Format.RGBA8888);
        p3.setColor(0f, 0f, 0f, 0f);
        p3.fill();
        Color vineSil = Color.valueOf("1c2842c8");
        for (int i = 0; i < 16; i++) {
            int vx = i * 20 + ((i * 7) % 9);
            int len = 40 + ((i * 19) % 58);
            for (int y = 0; y < len; y++) {
                int sway = (int) Math.round(Math.sin(y * 0.14f + i) * 1.5);
                p3.setColor(vineSil);
                p3.drawPixel(MathUtils.clamp(vx + sway, 0, 319), y);
                p3.drawPixel(MathUtils.clamp(vx + sway + 1, 0, 319), y);
                if (y % 11 == 5) {
                    p3.setColor(i % 2 == 0 ? ProloguePalette.BIO_TEAL : ProloguePalette.BIO_VIOLET);
                    p3.drawPixel(MathUtils.clamp(vx + sway, 0, 319), y);
                }
            }
        }
        parallaxL3 = register(p3, true);
    }

    private void buildLighting() {
        // 32x32 4-band radial glow texture
        Pixmap glow = new Pixmap(32, 32, Pixmap.Format.RGBA8888);
        glow.setColor(0f, 0f, 0f, 0f);
        glow.fill();
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                float dx = x - 15.5f;
                float dy = y - 15.5f;
                float d = (float) Math.sqrt(dx * dx + dy * dy);
                float a;
                if (d < 4.5f) a = 0.55f;
                else if (d < 8.5f) a = 0.34f;
                else if (d < 12.5f) a = 0.17f;
                else if (d < 15.5f) a = 0.07f;
                else continue;
                glow.setColor(1f, 1f, 1f, a);
                glow.drawPixel(x, y);
            }
        }
        radialGlow = register(glow, false);

        // Stepped daylight shaft band
        Pixmap shaft = new Pixmap(16, 16, Pixmap.Format.RGBA8888);
        shaft.setColor(0f, 0f, 0f, 0f);
        shaft.fill();
        for (int y = 0; y < 16; y++) {
            float ay = y < 4 ? 0.18f : (y < 9 ? 0.12f : (y < 13 ? 0.06f : 0.02f));
            for (int x = 0; x < 16; x++) {
                float ax = (x >= 4 && x <= 11) ? 1.0f : ((x >= 2 && x <= 13) ? 0.5f : 0f);
                if (ax > 0f) {
                    shaft.setColor(0.88f, 0.96f, 0.86f, ay * ax);
                    shaft.drawPixel(x, y);
                }
            }
        }
        lightShaftBand = register(shaft, false);
    }

    private void buildDecorSprites() {
        Map<Character, Color> mushPal = new HashMap<>();
        mushPal.put('o', Color.valueOf("152838ff"));
        mushPal.put('t', ProloguePalette.BIO_TEAL);
        mushPal.put('w', ProloguePalette.FLASH_WHITE);
        mushPal.put('s', Color.valueOf("9ad4c4ff"));
        mushroomTex = sprite(new String[]{
            "..oooo..",
            ".otttto.",
            "otwttwto",
            "otttttto",
            ".oooooo.",
            "...ss...",
            "...ss...",
            "..ssss.."
        }, mushPal);

        Map<Character, Color> crysPal = new HashMap<>();
        crysPal.put('o', Color.valueOf("163644ff"));
        crysPal.put('t', ProloguePalette.BIO_TEAL);
        crysPal.put('c', ProloguePalette.HAIR_CYAN);
        crysPal.put('w', ProloguePalette.FLASH_WHITE);
        crystalTex = sprite(new String[]{
            "....oo....",
            "...octo...",
            "...ocwo...",
            ".ooccco...",
            "octcccooo.",
            "ocwccoctco",
            "occccocwco",
            "ottttottto",
            "oooooooooo",
            ".........."
        }, crysPal);

        Map<Character, Color> gbPal = new HashMap<>();
        gbPal.put('v', ProloguePalette.MOSS_DARK);
        gbPal.put('o', Color.valueOf("401028ff"));
        gbPal.put('p', ProloguePalette.GLOW_PINK);
        gbPal.put('w', ProloguePalette.FLASH_WHITE);
        glowBerryTex = sprite(new String[]{
            "..v...",
            "..v...",
            "..v...",
            ".ooo..",
            "oppwo.",
            "opppo.",
            "opppo.",
            ".ooo..",
            "......",
            "......"
        }, gbPal);

        Map<Character, Color> berryPal = new HashMap<>();
        berryPal.put('o', Color.valueOf("260a18ff"));
        berryPal.put('g', ProloguePalette.MOSS_LIGHT);
        berryPal.put('m', ProloguePalette.MOSS_MID);
        berryPal.put('p', ProloguePalette.GLOW_PINK);
        berryPal.put('r', Color.valueOf("c92858ff"));
        berryPal.put('w', ProloguePalette.FLASH_WHITE);

        berryCollectible[0] = sprite(new String[]{
            "...gmgg...",
            "..oooooo..",
            ".opppwppo.",
            "opppwppppo",
            "opppprpppo",
            "orppprprro",
            ".orrrrrro.",
            "..orrrro..",
            "...oooo...",
            ".........."
        }, berryPal);

        berryCollectible[1] = sprite(new String[]{
            "...mggm...",
            "..oooooo..",
            ".opwppppo.",
            "opwppppppo",
            "opppprpppo",
            "orppprprro",
            ".orrrrrro.",
            "..orrrro..",
            "...oooo...",
            ".........."
        }, berryPal);

        Map<Character, Color> dcPal = new HashMap<>();
        dcPal.put('o', Color.valueOf("122a3aff"));
        dcPal.put('t', ProloguePalette.BIO_TEAL);
        dcPal.put('c', ProloguePalette.HAIR_CYAN);
        dcPal.put('w', ProloguePalette.FLASH_WHITE);

        dashCrystalTex[0] = sprite(new String[]{
            "....oo....",
            "...occo...",
            "..ocwwco..",
            ".octwwtco.",
            "octwwwwtco",
            "octwwwwtco",
            ".octwwtco.",
            "..octtco..",
            "...occo...",
            "....oo....",
            "..........",
            ".........."
        }, dcPal);

        dashCrystalTex[1] = sprite(new String[]{
            "....oo....",
            "...owwo...",
            "..ocwwco..",
            ".octcctco.",
            "octcccccco",
            "octcccctco",
            ".octcctco.",
            "..octtco..",
            "...occo...",
            "....oo....",
            "..........",
            ".........."
        }, dcPal);
    }

    public void update(float dt) {
        animTime += dt;
    }

    public void renderParallax(SpriteBatch batch, PrologueCamera cam) {
        if (parallaxL0 == null) return;
        float camX = cam.getCamera().position.x;
        float camY = cam.getCamera().position.y;
        float left = PrologueCamera.snapToPixel(camX - PrologueCamera.VIEW_W * 0.5f);
        float bottom = PrologueCamera.snapToPixel(camY - PrologueCamera.VIEW_H * 0.5f);

        batch.setColor(Color.WHITE);
        // L0: static indigo banded backdrop
        batch.draw(parallaxL0, left, bottom, PrologueCamera.VIEW_W, PrologueCamera.VIEW_H, 0f, 0f, 1f, 1f);

        // L1 (0.15x): distant waterfalls tucked behind cavern walls
        float wfScrollV = (animTime * 2.2f) % 1.0f;
        float[] wfWorldOffsets = { 10f, 23f, 34f };
        batch.setColor(0.75f, 0.90f, 1.0f, 0.65f);
        for (float wx : wfWorldOffsets) {
            float parallaxX = left + (((wx - camX * 0.15f) % PrologueCamera.VIEW_W + PrologueCamera.VIEW_W) % PrologueCamera.VIEW_W);
            batch.draw(waterfallStripe, PrologueCamera.snapToPixel(parallaxX), bottom + 1.5f, 1.0f, 19.5f,
                0f, wfScrollV, 1f, wfScrollV + 8.0f);
        }

        batch.setColor(Color.WHITE);
        float u1 = (camX * 8f * 0.15f) / 320.0f;
        batch.draw(parallaxL1, left, bottom, PrologueCamera.VIEW_W, PrologueCamera.VIEW_H, u1, 1f, u1 + 1f, 0f);

        // L2 (0.35x): stalactite silhouettes
        float u2 = (camX * 8f * 0.35f) / 320.0f;
        batch.draw(parallaxL2, left, bottom, PrologueCamera.VIEW_W, PrologueCamera.VIEW_H, u2, 1f, u2 + 1f, 0f);

        // L3 (0.60x): glowing vine curtains
        float u3 = (camX * 8f * 0.60f) / 320.0f;
        batch.draw(parallaxL3, left, bottom, PrologueCamera.VIEW_W, PrologueCamera.VIEW_H, u3, 1f, u3 + 1f, 0f);
    }

    public void renderBackDecorAndLights(SpriteBatch batch, PrologueLevel level, PrologueCamera cam,
                                         Texture whitePixel, float berryX, float berryY, boolean berryVisible,
                                         float crystalX, float crystalY, boolean crystalVisible) {
        if (radialGlow == null) return;
        float camX = cam.getCamera().position.x;
        float minX = camX - PrologueCamera.VIEW_W * 0.6f;
        float maxX = camX + PrologueCamera.VIEW_W * 0.6f;

        // Water pools
        for (Rectangle pool : level.getWaterPools()) {
            if (pool.x + pool.width < minX || pool.x > maxX) continue;
            batch.setColor(Color.WHITE);
            float uShift = (animTime * 0.25f) % 1.0f;
            batch.draw(waterTile, pool.x, pool.y, pool.width, pool.height, uShift, 1f, uShift + pool.width, 0f);
        }

        // Non-additive decor sprites first
        batch.setColor(Color.WHITE);
        for (PrologueLevel.PointAnchor m : level.getMushrooms()) {
            if (m.x < minX || m.x > maxX) continue;
            batch.draw(mushroomTex, PrologueCamera.snapToPixel(m.x - 0.5f), PrologueCamera.snapToPixel(m.y), 1.0f, 1.0f);
        }
        for (PrologueLevel.PointAnchor c : level.getCrystals()) {
            if (c.x < minX || c.x > maxX) continue;
            batch.draw(crystalTex, PrologueCamera.snapToPixel(c.x - 0.625f), PrologueCamera.snapToPixel(c.y), 1.25f, 1.25f);
        }
        for (PrologueLevel.PointAnchor gb : level.getGlowBerries()) {
            if (gb.x < minX || gb.x > maxX) continue;
            batch.draw(glowBerryTex, PrologueCamera.snapToPixel(gb.x - 0.375f), PrologueCamera.snapToPixel(gb.y - 1.0f), 0.75f, 1.25f);
        }

        // Additive radial glows (soft banded pixel halos)
        batch.flush();
        batch.setBlendFunction(com.badlogic.gdx.graphics.GL20.GL_SRC_ALPHA, com.badlogic.gdx.graphics.GL20.GL_ONE);

        // Room 2 glowing chasm floor band
        if (maxX > 48f && minX < 112f && whitePixel != null) {
            float pulse = 0.20f + 0.06f * MathUtils.sin(animTime * 1.8f);
            batch.setColor(ProloguePalette.BIO_TEAL.r, ProloguePalette.BIO_TEAL.g, ProloguePalette.BIO_TEAL.b, pulse);
            batch.draw(whitePixel, 48f, 0f, 64f, 3.0f);
            batch.setColor(ProloguePalette.BIO_VIOLET.r, ProloguePalette.BIO_VIOLET.g, ProloguePalette.BIO_VIOLET.b, pulse * 0.6f);
            batch.draw(whitePixel, 48f, 3.0f, 64f, 2.5f);
        }

        for (int i = 0; i < level.getMushrooms().size(); i++) {
            PrologueLevel.PointAnchor m = level.getMushrooms().get(i);
            if (m.x < minX || m.x > maxX) continue;
            float pulse = 0.85f + 0.15f * MathUtils.sin(animTime * 2.4f + i);
            drawGlow(batch, m.x, m.y + 0.5f, 3.5f * pulse, ProloguePalette.BIO_TEAL, 0.55f);
        }
        for (int i = 0; i < level.getCrystals().size(); i++) {
            PrologueLevel.PointAnchor c = level.getCrystals().get(i);
            if (c.x < minX || c.x > maxX) continue;
            float pulse = 0.85f + 0.15f * MathUtils.sin(animTime * 3.0f + i * 0.7f);
            drawGlow(batch, c.x, c.y + 0.6f, 4.2f * pulse, ProloguePalette.HAIR_CYAN, 0.60f);
        }
        for (int i = 0; i < level.getGlowBerries().size(); i++) {
            PrologueLevel.PointAnchor gb = level.getGlowBerries().get(i);
            if (gb.x < minX || gb.x > maxX) continue;
            float pulse = 0.85f + 0.15f * MathUtils.sin(animTime * 2.1f + i);
            drawGlow(batch, gb.x, gb.y - 0.5f, 3.2f * pulse, ProloguePalette.GLOW_PINK, 0.55f);
        }
        if (berryVisible && berryX >= minX - 2f && berryX <= maxX + 2f) {
            drawGlow(batch, berryX, berryY, 4.0f, ProloguePalette.GLOW_PINK, 0.65f);
        }
        if (crystalVisible && crystalX >= minX - 2f && crystalX <= maxX + 2f) {
            drawGlow(batch, crystalX, crystalY, 4.0f, ProloguePalette.BIO_TEAL, 0.65f);
        }

        batch.flush();
        batch.setBlendFunction(com.badlogic.gdx.graphics.GL20.GL_SRC_ALPHA, com.badlogic.gdx.graphics.GL20.GL_ONE_MINUS_SRC_ALPHA);
        batch.setColor(Color.WHITE);
    }

    public void drawGlow(SpriteBatch batch, float cx, float cy, float diameter, Color color, float alpha) {
        if (radialGlow == null) return;
        batch.setColor(color.r, color.g, color.b, alpha);
        float half = diameter * 0.5f;
        batch.draw(radialGlow, PrologueCamera.snapToPixel(cx - half), PrologueCamera.snapToPixel(cy - half), diameter, diameter);
    }

    public void renderForegroundLightShafts(SpriteBatch batch, PrologueLevel level, PrologueCamera cam) {
        if (lightShaftBand == null) return;
        float camX = cam.getCamera().position.x;
        float minX = camX - PrologueCamera.VIEW_W * 0.65f;
        float maxX = camX + PrologueCamera.VIEW_W * 0.65f;

        batch.flush();
        batch.setBlendFunction(com.badlogic.gdx.graphics.GL20.GL_SRC_ALPHA, com.badlogic.gdx.graphics.GL20.GL_ONE);
        for (int i = 0; i < level.getLightShafts().size(); i++) {
            PrologueLevel.LightShaft s = level.getLightShafts().get(i);
            if (s.x + s.width + 4f < minX || s.x > maxX) continue;
            float pulse = 0.7f + 0.3f * MathUtils.sin(animTime * 1.1f + i);
            batch.setColor(0.85f, 0.96f, 0.85f, 0.65f * pulse);
            float h = s.topY - s.bottomY;
            // Draw angled banded steps so shafts look cleanly pixelated
            int slices = Math.max(4, (int) (h * 0.5f));
            float sliceH = h / slices;
            for (int k = 0; k < slices; k++) {
                float frac = (float) k / slices;
                float sx = PrologueCamera.snapToPixel(s.x + frac * 2.5f);
                float sy = PrologueCamera.snapToPixel(s.topY - (k + 1) * sliceH);
                batch.draw(lightShaftBand, sx, sy, s.width, sliceH + 0.125f);
            }
        }
        batch.flush();
        batch.setBlendFunction(com.badlogic.gdx.graphics.GL20.GL_SRC_ALPHA, com.badlogic.gdx.graphics.GL20.GL_ONE_MINUS_SRC_ALPHA);
        batch.setColor(Color.WHITE);
    }

    public void renderTiles(SpriteBatch batch, PrologueLevel level, PrologueCamera cam) {
        if (terrainTiles[0][0] == null) return;
        float camX = cam.getCamera().position.x;
        float camY = cam.getCamera().position.y;
        int minTx = Math.max(0, (int) Math.floor(camX - PrologueCamera.VIEW_W * 0.5f) - 1);
        int maxTx = Math.min(PrologueLevel.GRID_WIDTH - 1, (int) Math.ceil(camX + PrologueCamera.VIEW_W * 0.5f) + 1);
        int minTy = Math.max(0, (int) Math.floor(camY - PrologueCamera.VIEW_H * 0.5f) - 1);
        int maxTy = Math.min(PrologueLevel.GRID_HEIGHT - 1, (int) Math.ceil(camY + PrologueCamera.VIEW_H * 0.5f) + 1);

        batch.setColor(Color.WHITE);
        for (int tx = minTx; tx <= maxTx; tx++) {
            for (int ty = minTy; ty <= maxTy; ty++) {
                if (!level.isStaticSolidAt(tx, ty)) continue;
                int mask = level.getAutotileMask(tx, ty);
                int variant = Math.abs((tx * 31 + ty * 17) % 3);
                batch.draw(terrainTiles[mask][variant], tx, ty, 1.0f, 1.0f);
            }
        }

        // Collapsing tiles (root bridge planks & crumble lip)
        for (CollapsingTile ct : level.getCollapsingTiles()) {
            if (ct.getState() == CollapsingTile.State.GONE) continue;
            if (ct.getTileX() < minTx || ct.getTileX() > maxTx) continue;
            Texture tex = (ct.getStyle() == CollapsingTile.Style.CRUMBLE_LIP) ? crumbleTile : bridgeTile;
            float rx = PrologueCamera.snapToPixel(ct.getTileX() + ct.getJitterX());
            float ry = PrologueCamera.snapToPixel(ct.getTileY() + ct.getFallOffsetY() + ct.getJitterY());
            batch.setColor(1f, 1f, 1f, ct.getAlpha());
            batch.draw(tex, rx, ry, 1.0f, 1.0f);
        }

        // Thorns
        batch.setColor(Color.WHITE);
        for (Rectangle thorn : level.getThornHazards()) {
            int startX = (int) Math.floor(thorn.x);
            int endX = (int) Math.ceil(thorn.x + thorn.width);
            for (int tx = startX; tx < endX; tx++) {
                batch.draw(thornTiles[Math.abs(tx) % 2], tx, thorn.y, 1.0f, 1.0f);
            }
        }
    }

    public Texture getBerryFrame(int idx) {
        return berryCollectible[Math.abs(idx) % berryCollectible.length];
    }

    public Texture getDashCrystalFrame(int idx) {
        return dashCrystalTex[Math.abs(idx) % dashCrystalTex.length];
    }

    public void dispose() {
        for (Texture t : ownedTextures) {
            if (t != null) t.dispose();
        }
        ownedTextures.clear();
    }
}
