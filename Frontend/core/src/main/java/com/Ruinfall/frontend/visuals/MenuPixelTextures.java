package com.Ruinfall.frontend.visuals;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;

/**
 * 100% programmatic pixel-art UI sprite atlas generated via LibGDX {@link Pixmap}
 * with {@link Texture.TextureFilter#Nearest} filtering (zero external assets, zero vector art).
 *
 * Styled to match Stage 1's Lush Caves aesthetic: wet slate-indigo stone, carved limestone
 * bevels, emerald moss tufts, warm gold rivets, and glowing aqua-emerald crystals.
 */
public final class MenuPixelTextures {

    private static boolean loaded = false;

    // 1x1 white pixel for crisp pixel-art tints, dimmers, and drop shadows via SpriteBatch
    public static Texture whitePixel;

    // 24x24 9-patch frames (8px borders)
    public static Texture panelTex;
    public static Texture subPanelTex;
    public static Texture btnNormalTex;
    public static Texture btnHoverTex;
    public static Texture btnAccentTex;
    public static Texture btnListeningTex;
    public static Texture btnDisabledTex;
    public static Texture inputTex;
    public static Texture inputFocusedTex;

    // Slider sprites
    public static Texture sliderTrackTex; // 16x8 carved stone trough
    public static Texture sliderFillTex;  // 8x8 faceted emerald-cyan crystal bar
    public static Texture sliderKnobTex;  // 12x14 faceted diamond-cyan crystal knob

    // Decorative icons & crest
    public static Texture cursorDiamond;  // 10x10 glowing emerald/cyan pointer
    public static Texture titleCrest;     // 64x20 mossy limestone & twin-crystal crossed-pickaxe banner
    public static Texture stage1Icon;     // 16x16 lush mossy cavern + crystal icon
    public static Texture stage2Icon;     // 16x16 fiery dragon / volcanic core icon
    public static Texture dividerTex;     // 32x4 carved stone & emerald-gold ornamental divider

    // Shared Lush Caves UI palette
    private static final int COL_OUTLINE       = rgba(0x0b, 0x11, 0x18, 0xff);
    private static final int COL_SLATE_DARK    = rgba(0x11, 0x1b, 0x24, 0xff);
    private static final int COL_SLATE_BODY    = rgba(0x16, 0x22, 0x2c, 0xff);
    private static final int COL_SLATE_ALT     = rgba(0x1b, 0x29, 0x35, 0xff);
    private static final int COL_STONE_SHADOW  = rgba(0x1f, 0x33, 0x42, 0xff);
    private static final int COL_STONE_MID     = rgba(0x3a, 0x5a, 0x6e, 0xff);
    private static final int COL_STONE_LIGHT   = rgba(0x62, 0x92, 0xa8, 0xff);
    private static final int COL_STONE_SPEC    = rgba(0x8c, 0xbc, 0xcf, 0xff);

    private static final int COL_MOSS_DARK     = rgba(0x18, 0x54, 0x3a, 0xff);
    private static final int COL_MOSS_MID      = rgba(0x2b, 0x96, 0x5c, 0xff);
    private static final int COL_MOSS_BRIGHT   = rgba(0x5a, 0xdc, 0x86, 0xff);
    private static final int COL_MOSS_SPEC     = rgba(0x9e, 0xf7, 0xb6, 0xff);

    private static final int COL_GOLD_DARK     = rgba(0x9c, 0x64, 0x1e, 0xff);
    private static final int COL_GOLD_MID      = rgba(0xe8, 0xb8, 0x4b, 0xff);
    private static final int COL_GOLD_BRIGHT   = rgba(0xf5, 0xcf, 0x72, 0xff);
    private static final int COL_GOLD_SPEC     = rgba(0xff, 0xf2, 0xb2, 0xff);

    private static final int COL_JADE_DARK     = rgba(0x16, 0x66, 0x5c, 0xff);
    private static final int COL_JADE_MID      = rgba(0x28, 0xb8, 0x96, 0xff);
    private static final int COL_JADE_GLOW     = rgba(0x4e, 0xf2, 0xb2, 0xff);
    private static final int COL_CYAN_BRIGHT   = rgba(0x7c, 0xf8, 0xf2, 0xff);
    private static final int COL_CYAN_SPEC     = rgba(0xe6, 0xff, 0xff, 0xff);

    private MenuPixelTextures() {}

    public static void ensureLoaded() {
        if (loaded || Gdx.graphics == null) return;
        loaded = true;

        whitePixel      = buildWhitePixel();
        panelTex        = buildStoneMossPanel();
        subPanelTex     = buildSubPanel();
        btnNormalTex    = buildButtonNormal();
        btnHoverTex     = buildButtonHover();
        btnAccentTex    = buildButtonAccent();
        btnListeningTex = buildButtonListening();
        btnDisabledTex  = buildButtonDisabled();
        inputTex        = buildInputField(false);
        inputFocusedTex = buildInputField(true);

        sliderTrackTex  = buildSliderTrack();
        sliderFillTex   = buildSliderFill();
        sliderKnobTex   = buildSliderKnob();

        cursorDiamond   = buildCursorDiamond();
        titleCrest      = buildTitleCrest();
        stage1Icon      = buildStage1Icon();
        stage2Icon      = buildStage2Icon();
        dividerTex      = buildDivider();
    }

    public static boolean isLoaded() {
        return loaded;
    }

    /**
     * Draws a 9-patch pixel-art texture with razor-sharp unstretched corners and borders.
     * Pixmap y=0 (top of texture) maps to the top edge of the destination rectangle.
     */
    public static void drawNinePatch(SpriteBatch batch, Texture tex,
                                     float x, float y, float w, float h,
                                     int borderPx, float pixelScale) {
        if (batch == null || tex == null || w <= 0f || h <= 0f) return;

        int texW = tex.getWidth();
        int texH = tex.getHeight();
        int bSrc = Math.min(borderPx, Math.min(texW / 2, texH / 2));
        int midSrcW = Math.max(1, texW - bSrc * 2);
        int midSrcH = Math.max(1, texH - bSrc * 2);

        float bW = Math.min(bSrc * pixelScale, w * 0.5f);
        float bH = Math.min(bSrc * pixelScale, h * 0.5f);

        float x0 = x;
        float x1 = x + bW;
        float x2 = x + w - bW;
        float midW = Math.max(0f, x2 - x1);

        float y0 = y;
        float y1 = y + bH;
        float y2 = y + h - bH;
        float midH = Math.max(0f, y2 - y1);

        // Top row (srcY = 0 -> screen top y2)
        batch.draw(tex, x0, y2, bW, bH, 0, 0, bSrc, bSrc, false, false);
        if (midW > 0f) {
            batch.draw(tex, x1, y2, midW, bH, bSrc, 0, midSrcW, bSrc, false, false);
        }
        batch.draw(tex, x2, y2, bW, bH, texW - bSrc, 0, bSrc, bSrc, false, false);

        // Middle row (srcY = bSrc -> screen middle y1)
        if (midH > 0f) {
            batch.draw(tex, x0, y1, bW, midH, 0, bSrc, bSrc, midSrcH, false, false);
            if (midW > 0f) {
                batch.draw(tex, x1, y1, midW, midH, bSrc, bSrc, midSrcW, midSrcH, false, false);
            }
            batch.draw(tex, x2, y1, bW, midH, texW - bSrc, bSrc, bSrc, midSrcH, false, false);
        }

        // Bottom row (srcY = texH - bSrc -> screen bottom y0)
        batch.draw(tex, x0, y0, bW, bH, 0, texH - bSrc, bSrc, bSrc, false, false);
        if (midW > 0f) {
            batch.draw(tex, x1, y0, midW, bH, bSrc, texH - bSrc, midSrcW, bSrc, false, false);
        }
        batch.draw(tex, x2, y0, bW, bH, texW - bSrc, texH - bSrc, bSrc, bSrc, false, false);
    }

    // -------------------------------------------------------------------------
    //  1x1 White Pixel
    // -------------------------------------------------------------------------

    private static Texture buildWhitePixel() {
        Pixmap pm = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pm.drawPixel(0, 0, 0xFFFFFFFF);
        return finishTexture(pm);
    }

    // -------------------------------------------------------------------------
    //  9-Patch Stone & Moss Panel (24x24, 8px border)
    // -------------------------------------------------------------------------

    private static Texture buildStoneMossPanel() {
        final int s = 24;
        Pixmap pm = new Pixmap(s, s, Pixmap.Format.RGBA8888);
        pm.setColor(0, 0, 0, 0);
        pm.fill();

        // Fill body with deep wet slate-indigo and subtle stone grain
        for (int y = 1; y < s - 1; y++) {
            for (int x = 1; x < s - 1; x++) {
                boolean grain = ((x * 7 + y * 13) & 7) == 0;
                boolean darkGrain = ((x * 11 + y * 5) & 7) == 3;
                int col = grain ? COL_SLATE_ALT : (darkGrain ? COL_SLATE_DARK : COL_SLATE_BODY);
                pm.drawPixel(x, y, col);
            }
        }

        // Crisp 1px dark outer frame (1px notched corners for classic pixel-art silhouette)
        drawBorderFrame(pm, s, s, COL_OUTLINE, true);

        // Carved limestone bevel ring (inset 1px)
        // Top & left bright limestone bevel
        for (int x = 2; x < s - 2; x++) {
            pm.drawPixel(x, 1, COL_STONE_LIGHT);
            pm.drawPixel(x, 2, COL_STONE_MID);
            pm.drawPixel(x, 3, COL_STONE_SHADOW);
            pm.drawPixel(x, s - 2, COL_STONE_SHADOW);
            pm.drawPixel(x, s - 3, COL_STONE_MID);
            pm.drawPixel(x, s - 4, COL_SLATE_DARK);
        }
        for (int y = 2; y < s - 2; y++) {
            pm.drawPixel(1, y, COL_STONE_LIGHT);
            pm.drawPixel(2, y, COL_STONE_MID);
            pm.drawPixel(3, y, COL_STONE_SHADOW);
            pm.drawPixel(s - 2, y, COL_STONE_SHADOW);
            pm.drawPixel(s - 3, y, COL_STONE_MID);
            pm.drawPixel(s - 4, y, COL_SLATE_DARK);
        }
        // Inner hairline accent frame at inset 4
        for (int i = 4; i < s - 4; i++) {
            pm.drawPixel(i, 4, COL_SLATE_DARK);
            pm.drawPixel(i, s - 5, COL_SLATE_DARK);
            pm.drawPixel(4, i, COL_SLATE_DARK);
            pm.drawPixel(s - 5, i, COL_SLATE_DARK);
        }

        // Carved corner stone blocks & tiny gold rivets
        drawGoldRivet(pm, 3, 3);
        drawGoldRivet(pm, s - 5, 3);
        drawGoldRivet(pm, 3, s - 5);
        drawGoldRivet(pm, s - 5, s - 5);

        // Lush emerald moss tufts draping across top corners and top center edge
        // Top-left moss cluster
        px(pm, 2, 1, COL_MOSS_BRIGHT); px(pm, 3, 1, COL_MOSS_SPEC);   px(pm, 4, 1, COL_MOSS_BRIGHT);
        px(pm, 5, 1, COL_MOSS_MID);    px(pm, 6, 1, COL_MOSS_BRIGHT); px(pm, 7, 1, COL_MOSS_MID);
        px(pm, 1, 2, COL_MOSS_MID);    px(pm, 2, 2, COL_MOSS_MID);    px(pm, 5, 2, COL_MOSS_DARK);
        px(pm, 6, 2, COL_MOSS_MID);    px(pm, 7, 2, COL_MOSS_DARK);
        px(pm, 1, 3, COL_MOSS_DARK);   px(pm, 6, 3, COL_MOSS_DARK);
        px(pm, 1, 4, COL_MOSS_MID);    px(pm, 2, 4, COL_MOSS_DARK);
        px(pm, 1, 5, COL_MOSS_DARK);

        // Top-right moss cluster
        px(pm, s - 8, 1, COL_MOSS_MID);    px(pm, s - 7, 1, COL_MOSS_BRIGHT); px(pm, s - 6, 1, COL_MOSS_SPEC);
        px(pm, s - 5, 1, COL_MOSS_BRIGHT); px(pm, s - 4, 1, COL_MOSS_MID);    px(pm, s - 3, 1, COL_MOSS_BRIGHT);
        px(pm, s - 7, 2, COL_MOSS_DARK);   px(pm, s - 6, 2, COL_MOSS_MID);    px(pm, s - 3, 2, COL_MOSS_MID);
        px(pm, s - 2, 2, COL_MOSS_DARK);   px(pm, s - 6, 3, COL_MOSS_DARK);   px(pm, s - 2, 3, COL_MOSS_MID);
        px(pm, s - 2, 4, COL_MOSS_DARK);

        // Subtle center top moss accent (tiles cleanly across top edge)
        px(pm, 10, 1, COL_MOSS_MID); px(pm, 11, 1, COL_MOSS_BRIGHT); px(pm, 12, 1, COL_MOSS_MID);
        px(pm, 11, 2, COL_MOSS_DARK);

        // Tiny moss speck on bottom-left corner
        px(pm, 2, s - 2, COL_MOSS_DARK);
        px(pm, 5, s - 2, COL_MOSS_DARK);

        return finishTexture(pm);
    }

    // -------------------------------------------------------------------------
    //  Recessed Sub-Panel (24x24, 8px border) for inner tables / status strips
    // -------------------------------------------------------------------------

    private static Texture buildSubPanel() {
        final int s = 24;
        Pixmap pm = new Pixmap(s, s, Pixmap.Format.RGBA8888);
        int bg = rgba(0x0d, 0x17, 0x20, 0xff);
        int bgAlt = rgba(0x10, 0x1c, 0x26, 0xff);
        int rimDark = rgba(0x07, 0x0d, 0x13, 0xff);
        int rimLight = rgba(0x2c, 0x4b, 0x5c, 0xff);

        for (int y = 0; y < s; y++) {
            for (int x = 0; x < s; x++) {
                pm.drawPixel(x, y, ((x + y) & 3) == 0 ? bgAlt : bg);
            }
        }
        drawBorderFrame(pm, s, s, COL_OUTLINE, false);
        for (int i = 1; i < s - 1; i++) {
            pm.drawPixel(i, 1, rimDark);
            pm.drawPixel(1, i, rimDark);
            pm.drawPixel(i, s - 2, rimLight);
            pm.drawPixel(s - 2, i, rimLight);
        }
        // Subtle jade corner pins
        px(pm, 2, 2, COL_STONE_MID);
        px(pm, s - 3, 2, COL_STONE_MID);
        px(pm, 2, s - 3, COL_STONE_MID);
        px(pm, s - 3, s - 3, COL_STONE_MID);

        return finishTexture(pm);
    }

    // -------------------------------------------------------------------------
    //  9-Patch Pixel-Art Buttons (24x24, 8px border)
    // -------------------------------------------------------------------------

    private static Texture buildButtonNormal() {
        return buildButton(
                rgba(0x18, 0x2a, 0x36, 0xff), // top body
                rgba(0x14, 0x23, 0x2d, 0xff), // mid body
                rgba(0x0f, 0x1b, 0x24, 0xff), // bottom skirt
                COL_STONE_LIGHT,              // top bevel highlight
                COL_STONE_MID,                // side bevel
                COL_STONE_SHADOW,             // bottom bevel
                COL_STONE_MID,                // corner stud
                false, false
        );
    }

    private static Texture buildButtonHover() {
        return buildButton(
                rgba(0x1d, 0x4d, 0x4f, 0xff), // luminous teal-jade top
                rgba(0x17, 0x3c, 0x42, 0xff), // mid body
                rgba(0x11, 0x2c, 0x33, 0xff), // bottom skirt
                COL_JADE_GLOW,                // glowing emerald-jade top rim
                COL_JADE_MID,                 // jade side rim
                COL_JADE_DARK,                // bottom jade bevel
                COL_GOLD_BRIGHT,              // sunlit gold corner glint
                true, false
        );
    }

    private static Texture buildButtonAccent() {
        return buildButton(
                rgba(0x24, 0x6b, 0x4b, 0xff), // rich mossy emerald top
                rgba(0x1b, 0x54, 0x3d, 0xff), // mid emerald
                rgba(0x12, 0x3b, 0x2c, 0xff), // deep moss skirt
                COL_GOLD_BRIGHT,              // golden top trim
                COL_GOLD_MID,                 // golden side trim
                COL_GOLD_DARK,                // warm gold lower bevel
                COL_GOLD_SPEC,                // gleaming gold corner rivet
                true, true
        );
    }

    private static Texture buildButtonListening() {
        return buildButton(
                rgba(0x63, 0x3c, 0x18, 0xff), // warm amber top
                rgba(0x4d, 0x2c, 0x12, 0xff), // mid amber
                rgba(0x36, 0x1d, 0x0c, 0xff), // deep umber skirt
                COL_GOLD_SPEC,                // bright gold highlight
                COL_GOLD_BRIGHT,              // gold side trim
                COL_GOLD_DARK,                // dark gold bevel
                COL_GOLD_SPEC,
                true, false
        );
    }

    private static Texture buildButtonDisabled() {
        return buildButton(
                rgba(0x1a, 0x22, 0x28, 0xff),
                rgba(0x15, 0x1c, 0x21, 0xff),
                rgba(0x10, 0x15, 0x1a, 0xff),
                rgba(0x36, 0x44, 0x4e, 0xff),
                rgba(0x28, 0x33, 0x3b, 0xff),
                rgba(0x18, 0x20, 0x26, 0xff),
                rgba(0x2e, 0x3b, 0x44, 0xff),
                false, false
        );
    }

    private static Texture buildButton(int bodyTop, int bodyMid, int bodyBot,
                                       int bevelTop, int bevelSide, int bevelBot,
                                       int cornerStud, boolean goldGlint, boolean mossAccent) {
        final int s = 24;
        Pixmap pm = new Pixmap(s, s, Pixmap.Format.RGBA8888);
        pm.setColor(0, 0, 0, 0);
        pm.fill();

        // Fill body with crisp horizontal pixel bands
        for (int y = 1; y < s - 1; y++) {
            int col;
            if (y <= 5) {
                col = bodyTop;
            } else if (y >= s - 5) {
                col = bodyBot;
            } else {
                col = bodyMid;
            }
            for (int x = 1; x < s - 1; x++) {
                pm.drawPixel(x, y, col);
            }
        }

        // Crisp 1px dark outline with notched corners
        drawBorderFrame(pm, s, s, COL_OUTLINE, true);

        // Bevel rim (inset 1px)
        for (int x = 2; x < s - 2; x++) {
            pm.drawPixel(x, 1, bevelTop);
            pm.drawPixel(x, s - 2, bevelBot);
        }
        for (int y = 2; y < s - 2; y++) {
            pm.drawPixel(1, y, bevelSide);
            pm.drawPixel(s - 2, y, bevelSide);
        }

        // Subtle inner top sheen & bottom shadow skirt
        if (goldGlint) {
            for (int x = 3; x < s - 3; x++) {
                pm.drawPixel(x, 2, (x == 4 || x == s - 5) ? COL_GOLD_SPEC : COL_GOLD_BRIGHT);
            }
        } else {
            for (int x = 3; x < s - 3; x++) {
                pm.drawPixel(x, 2, bodyTop);
            }
        }
        for (int x = 2; x < s - 2; x++) {
            pm.drawPixel(x, s - 3, bodyBot);
        }

        // Corner rivets/studs
        px(pm, 2, 2, cornerStud);
        px(pm, s - 3, 2, cornerStud);
        px(pm, 2, s - 3, cornerStud);
        px(pm, s - 3, s - 3, cornerStud);

        // Optional mossy leaf tuft accents on primary accent button
        if (mossAccent) {
            px(pm, 3, 1, COL_MOSS_BRIGHT); px(pm, 4, 1, COL_MOSS_SPEC);
            px(pm, s - 5, 1, COL_MOSS_BRIGHT); px(pm, s - 4, 1, COL_MOSS_MID);
            px(pm, 3, 2, COL_MOSS_MID);
        }

        return finishTexture(pm);
    }

    // -------------------------------------------------------------------------
    //  9-Patch Pixel-Art Input Field (24x24, 8px border)
    // -------------------------------------------------------------------------

    private static Texture buildInputField(boolean focused) {
        final int s = 24;
        Pixmap pm = new Pixmap(s, s, Pixmap.Format.RGBA8888);
        int bg = focused ? rgba(0x10, 0x20, 0x2a, 0xff) : rgba(0x0b, 0x14, 0x1c, 0xff);
        int innerShadow = rgba(0x06, 0x0b, 0x10, 0xff);
        int rimTop = focused ? COL_JADE_GLOW : COL_STONE_SHADOW;
        int rimSide = focused ? COL_JADE_MID : COL_STONE_MID;
        int rimBot = focused ? COL_JADE_GLOW : COL_STONE_LIGHT;

        for (int y = 0; y < s; y++) {
            for (int x = 0; x < s; x++) {
                pm.drawPixel(x, y, bg);
            }
        }

        drawBorderFrame(pm, s, s, COL_OUTLINE, false);

        for (int x = 1; x < s - 1; x++) {
            pm.drawPixel(x, 1, rimTop);
            pm.drawPixel(x, 2, innerShadow);
            pm.drawPixel(x, s - 2, rimBot);
        }
        for (int y = 1; y < s - 1; y++) {
            pm.drawPixel(1, y, rimSide);
            pm.drawPixel(2, y, innerShadow);
            pm.drawPixel(s - 2, y, rimSide);
        }

        if (focused) {
            px(pm, 1, 1, COL_GOLD_BRIGHT);
            px(pm, s - 2, 1, COL_GOLD_BRIGHT);
            px(pm, 1, s - 2, COL_GOLD_BRIGHT);
            px(pm, s - 2, s - 2, COL_GOLD_BRIGHT);
        }

        return finishTexture(pm);
    }

    // -------------------------------------------------------------------------
    //  Pixel-Art Slider Sprites
    // -------------------------------------------------------------------------

    private static Texture buildSliderTrack() {
        final int w = 16;
        final int h = 8;
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        int trough = rgba(0x0b, 0x14, 0x1c, 0xff);
        int troughDeep = rgba(0x07, 0x0d, 0x13, 0xff);

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                pm.drawPixel(x, y, y <= 2 ? troughDeep : trough);
            }
        }
        drawBorderFrame(pm, w, h, COL_OUTLINE, false);
        for (int x = 1; x < w - 1; x++) {
            pm.drawPixel(x, 1, COL_STONE_SHADOW);
            pm.drawPixel(x, h - 2, COL_STONE_MID);
        }
        pm.drawPixel(1, 2, COL_STONE_SHADOW);
        pm.drawPixel(w - 2, 2, COL_STONE_SHADOW);
        // Subtle carved stone tick notches in the middle
        pm.drawPixel(5, 3, rgba(0x16, 0x26, 0x33, 0xff));
        pm.drawPixel(10, 3, rgba(0x16, 0x26, 0x33, 0xff));
        return finishTexture(pm);
    }

    private static Texture buildSliderFill() {
        final int w = 8;
        final int h = 8;
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        int[] rowCols = {
                COL_OUTLINE,
                COL_CYAN_SPEC,
                COL_CYAN_BRIGHT,
                COL_JADE_GLOW,
                COL_JADE_MID,
                COL_JADE_MID,
                COL_JADE_DARK,
                COL_OUTLINE
        };
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int col = rowCols[y];
                // Diagonal crystal facet glints
                if (y == 2 && (x % 4 == 1)) col = COL_CYAN_SPEC;
                if (y == 4 && (x % 4 == 3)) col = COL_JADE_GLOW;
                pm.drawPixel(x, y, col);
            }
        }
        return finishTexture(pm);
    }

    private static Texture buildSliderKnob() {
        // 12x14 faceted diamond-cyan crystal slider knob with crisp 1px dark outline
        final String[] art = {
                ".....OO.....",
                "....OSSO....",
                "...OSCCBO...",
                "..OSCCCJBO..",
                ".OSCCCCJJBO.",
                ".OSCCCJJJBO.",
                "OSCCCCJJJDBO",
                "OSCCCJJJJDBO",
                ".OCCCJJJDBO.",
                ".OCCJJJJDBO.",
                "..OCJJJDBO..",
                "...OJJDBO...",
                "....ODDO....",
                ".....OO....."
        };
        return buildFromArt(art, ch -> switch (ch) {
            case 'O' -> COL_OUTLINE;
            case 'S' -> COL_CYAN_SPEC;
            case 'C' -> COL_CYAN_BRIGHT;
            case 'J' -> COL_JADE_GLOW;
            case 'B' -> COL_JADE_MID;
            case 'D' -> COL_JADE_DARK;
            default -> 0;
        });
    }

    // -------------------------------------------------------------------------
    //  Decorative Icons & Title Crest
    // -------------------------------------------------------------------------

    private static Texture buildCursorDiamond() {
        // 10x10 glowing emerald/cyan diamond pointer
        final String[] art = {
                "....OO....",
                "...OSSO...",
                "..OSCCJO..",
                ".OSCCCJBO.",
                "OSCCCCJBDO",
                "OCCCJJJBDO",
                ".OCJJJBDO.",
                "..OJJBDO..",
                "...ODDO...",
                "....OO...."
        };
        return buildFromArt(art, ch -> switch (ch) {
            case 'O' -> COL_OUTLINE;
            case 'S' -> COL_CYAN_SPEC;
            case 'C' -> COL_CYAN_BRIGHT;
            case 'J' -> COL_JADE_GLOW;
            case 'B' -> COL_JADE_MID;
            case 'D' -> COL_JADE_DARK;
            default -> 0;
        });
    }

    private static Texture buildTitleCrest() {
        // 64x20 mossy limestone & twin-crystal banner with crossed mini-pickaxe & central gem
        final int w = 64;
        final int h = 20;
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        pm.setColor(0, 0, 0, 0);
        pm.fill();

        int woodDark = rgba(0x52, 0x31, 0x1c, 0xff);
        int woodLit  = rgba(0x8a, 0x57, 0x30, 0xff);

        // Carved tapered limestone plaque spanning center (x=6..57, y=5..16)
        for (int y = 6; y <= 15; y++) {
            int inset = (y == 6 || y == 15) ? 9 : ((y == 7 || y == 14) ? 7 : 5);
            for (int x = inset; x < w - inset; x++) {
                int col;
                if (y == 6 || y == 7) col = COL_STONE_LIGHT;
                else if (y >= 14) col = COL_STONE_SHADOW;
                else if (y == 8) col = COL_STONE_MID;
                else col = COL_SLATE_BODY;
                pm.drawPixel(x, y, col);
            }
        }

        // Twin glowing side crystals (left x=13..18, right x=45..50)
        drawMiniCrystal(pm, 15, 10, false);
        drawMiniCrystal(pm, 48, 10, true);

        // Crossed mini-pickaxes behind the central crystal (center x=32, y=10)
        for (int i = -5; i <= 5; i++) {
            int col = (i % 2 == 0) ? woodLit : woodDark;
            px(pm, 32 + i, 10 + i, col);
            px(pm, 32 - i, 10 + i, col);
        }
        // Pickaxe diamond tips (upper-left & upper-right arcs)
        px(pm, 25, 5, COL_CYAN_BRIGHT); px(pm, 26, 4, COL_CYAN_SPEC); px(pm, 27, 4, COL_CYAN_BRIGHT); px(pm, 28, 5, COL_JADE_MID);
        px(pm, 38, 5, COL_CYAN_BRIGHT); px(pm, 37, 4, COL_CYAN_SPEC); px(pm, 36, 4, COL_CYAN_BRIGHT); px(pm, 35, 5, COL_JADE_MID);

        // Radiant central diamond-emerald crystal crest (x=28..35, y=2..17)
        for (int dy = -7; dy <= 7; dy++) {
            int halfW = Math.max(0, 4 - (Math.abs(dy) * 4) / 7);
            for (int dx = -halfW; dx <= halfW; dx++) {
                int cx = 32 + dx;
                int cy = 10 + dy;
                int col;
                if (dx < 0 && dy < 0) col = COL_CYAN_SPEC;
                else if (dx <= 0 && dy <= 1) col = COL_CYAN_BRIGHT;
                else if (dy < 2) col = COL_JADE_GLOW;
                else if (dx <= 1) col = COL_JADE_MID;
                else col = COL_JADE_DARK;
                px(pm, cx, cy, col);
            }
        }

        // Lush moss draping over the limestone shoulders
        int[] mossXs = {8, 9, 10, 11, 12, 19, 20, 21, 22, 41, 42, 43, 44, 51, 52, 53, 54, 55};
        for (int mx : mossXs) {
            px(pm, mx, 6, (mx % 3 == 0) ? COL_MOSS_SPEC : COL_MOSS_BRIGHT);
            px(pm, mx, 7, COL_MOSS_MID);
            if (mx % 2 == 0) px(pm, mx, 8, COL_MOSS_DARK);
            if (mx == 10 || mx == 21 || mx == 42 || mx == 53) px(pm, mx, 9, COL_MOSS_DARK);
        }

        // Gold rivets flanking the wings
        px(pm, 8, 11, COL_GOLD_BRIGHT);  px(pm, 9, 11, COL_GOLD_MID);
        px(pm, 54, 11, COL_GOLD_BRIGHT); px(pm, 55, 11, COL_GOLD_MID);
        px(pm, 23, 11, COL_GOLD_SPEC);   px(pm, 40, 11, COL_GOLD_SPEC);

        // Crisp 1px cardinal dark outline around the entire crest silhouette
        applyCardinalOutline(pm, COL_OUTLINE);

        return finishTexture(pm);
    }

    private static void drawMiniCrystal(Pixmap pm, int cx, int cy, boolean flip) {
        int dir = flip ? -1 : 1;
        for (int dy = -4; dy <= 4; dy++) {
            int hw = Math.max(0, 2 - Math.abs(dy) / 2);
            for (int dx = -hw; dx <= hw; dx++) {
                int col = (dx * dir < 0 && dy <= 0) ? COL_CYAN_SPEC
                        : (dy <= 0 ? COL_JADE_GLOW : COL_JADE_MID);
                px(pm, cx + dx, cy + dy, col);
            }
        }
    }

    private static Texture buildStage1Icon() {
        // 16x16 lush mossy cavern arch + glowing emerald-cyan crystal + warm amber glow
        final String[] art = {
                "................",
                "..OOOOOOOOOOOO..",
                ".OMMMBBMMMBBMMO.",
                ".OMDGGGGGGGGDMO.",
                ".OMGSAAYYAASGMO.",
                ".OSGAAYYYYAAGSO.",
                ".OSGAWCCCCWAGSO.",
                ".OSGAWCEJCWAGSO.",
                ".OSGAWCJJCWAGSO.",
                ".OSGAAWJJWAAGSO.",
                ".ODGAAAWWAAAGDO.",
                ".ODDGGWWWWGGDDO.",
                ".ODSSDDDDDDSSDO.",
                ".OSSSSSSSSSSSSO.",
                "..OOOOOOOOOOOO..",
                "................"
        };
        return buildFromArt(art, ch -> switch (ch) {
            case 'O' -> COL_OUTLINE;
            case 'M' -> COL_MOSS_MID;
            case 'B' -> COL_MOSS_BRIGHT;
            case 'D' -> COL_STONE_SHADOW;
            case 'S' -> COL_STONE_MID;
            case 'G' -> COL_MOSS_DARK;
            case 'A' -> rgba(0xd6, 0x7e, 0x30, 0xff); // warm cenote amber glow
            case 'Y' -> rgba(0xf7, 0xc9, 0x54, 0xff); // sunlit golden center
            case 'W' -> rgba(0x16, 0x22, 0x2c, 0xff); // cavern shadow around crystal
            case 'E' -> COL_CYAN_SPEC;
            case 'C' -> COL_CYAN_BRIGHT;
            case 'J' -> COL_JADE_GLOW;
            default -> 0;
        });
    }

    private static Texture buildStage2Icon() {
        // 16x16 fiery dragon / volcanic core icon
        final String[] art = {
                "................",
                "..OOOOOOOOOOOO..",
                ".OBBROOOOOORBBO.",
                ".OBRRODDDDORRB0.",
                ".OBDDOFFFFODDBO.",
                ".ODDFOYYYYOFDDO.",
                ".ODFYYWYYWYYFDO.",
                ".ODFYYRRRRYYFDO.",
                ".ODFFRYYYYRFFDO.",
                ".ODDFRYYYYRFDDO.",
                ".OBDDFRRRRFDDBO.",
                ".OBBDFFFFFFDBBO.",
                ".OBBDRRRRRRDBBO.",
                ".OBBBBBBBBBBBBO.",
                "..OOOOOOOOOOOO..",
                "................"
        };
        return buildFromArt(art, ch -> switch (ch) {
            case 'O', '0' -> COL_OUTLINE;
            case 'B' -> rgba(0x3a, 0x16, 0x22, 0xff); // volcanic basalt
            case 'D' -> rgba(0x5c, 0x1e, 0x24, 0xff); // heated obsidian
            case 'R' -> rgba(0xc9, 0x2a, 0x2a, 0xff); // crimson dragon scales
            case 'F' -> rgba(0xf0, 0x62, 0x22, 0xff); // volcanic flame orange
            case 'Y' -> rgba(0xff, 0xd4, 0x47, 0xff); // molten gold core / eyes
            case 'W' -> rgba(0xff, 0xf6, 0xc4, 0xff); // white-hot eye glint
            default -> 0;
        });
    }

    private static Texture buildDivider() {
        // 32x4 carved stone & emerald-gold ornamental divider
        final int w = 32;
        final int h = 4;
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        pm.setColor(0, 0, 0, 0);
        pm.fill();

        for (int x = 1; x < w - 1; x++) {
            pm.drawPixel(x, 0, COL_OUTLINE);
            pm.drawPixel(x, 3, COL_OUTLINE);
            boolean center = (x >= 14 && x <= 17);
            boolean wing = (x == 12 || x == 13 || x == 18 || x == 19);
            pm.drawPixel(x, 1, center ? COL_CYAN_BRIGHT : (wing ? COL_GOLD_BRIGHT : COL_JADE_GLOW));
            pm.drawPixel(x, 2, center ? COL_JADE_GLOW : (wing ? COL_GOLD_MID : COL_STONE_MID));
        }
        pm.drawPixel(0, 1, COL_OUTLINE);
        pm.drawPixel(0, 2, COL_OUTLINE);
        pm.drawPixel(w - 1, 1, COL_OUTLINE);
        pm.drawPixel(w - 1, 2, COL_OUTLINE);

        return finishTexture(pm);
    }

    // -------------------------------------------------------------------------
    //  Pixmap Utility Helpers
    // -------------------------------------------------------------------------

    @FunctionalInterface
    private interface CharColorMapper {
        int map(char ch);
    }

    private static Texture buildFromArt(String[] rows, CharColorMapper mapper) {
        int h = rows.length;
        int w = rows[0].length();
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        pm.setColor(0, 0, 0, 0);
        pm.fill();
        for (int y = 0; y < h; y++) {
            String row = rows[y];
            for (int x = 0; x < w && x < row.length(); x++) {
                int col = mapper.map(row.charAt(x));
                if (col != 0) {
                    pm.drawPixel(x, y, col);
                }
            }
        }
        return finishTexture(pm);
    }

    private static void drawBorderFrame(Pixmap pm, int w, int h, int color, boolean notchedCorners) {
        for (int x = 0; x < w; x++) {
            if (notchedCorners && (x == 0 || x == w - 1)) continue;
            pm.drawPixel(x, 0, color);
            pm.drawPixel(x, h - 1, color);
        }
        for (int y = 0; y < h; y++) {
            if (notchedCorners && (y == 0 || y == h - 1)) continue;
            pm.drawPixel(0, y, color);
            pm.drawPixel(w - 1, y, color);
        }
        if (notchedCorners) {
            pm.drawPixel(1, 1, color);
            pm.drawPixel(w - 2, 1, color);
            pm.drawPixel(1, h - 2, color);
            pm.drawPixel(w - 2, h - 2, color);
        }
    }

    private static void drawGoldRivet(Pixmap pm, int x, int y) {
        px(pm, x, y, COL_GOLD_SPEC);
        px(pm, x + 1, y, COL_GOLD_MID);
        px(pm, x, y + 1, COL_GOLD_MID);
        px(pm, x + 1, y + 1, COL_GOLD_DARK);
    }

    private static void px(Pixmap pm, int x, int y, int rgba) {
        if (x >= 0 && x < pm.getWidth() && y >= 0 && y < pm.getHeight()) {
            pm.drawPixel(x, y, rgba);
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

    private static int rgba(int r, int g, int b, int a) {
        return ((r & 0xFF) << 24) | ((g & 0xFF) << 16) | ((b & 0xFF) << 8) | (a & 0xFF);
    }

    private static Texture finishTexture(Pixmap pm) {
        Texture tex = new Texture(pm);
        tex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        pm.dispose();
        return tex;
    }

    public static void dispose() {
        if (!loaded) return;
        loaded = false;
        Texture[] all = {
                whitePixel, panelTex, subPanelTex,
                btnNormalTex, btnHoverTex, btnAccentTex, btnListeningTex, btnDisabledTex,
                inputTex, inputFocusedTex,
                sliderTrackTex, sliderFillTex, sliderKnobTex,
                cursorDiamond, titleCrest, stage1Icon, stage2Icon, dividerTex
        };
        for (Texture t : all) {
            if (t != null) t.dispose();
        }
        whitePixel = panelTex = subPanelTex = null;
        btnNormalTex = btnHoverTex = btnAccentTex = btnListeningTex = btnDisabledTex = null;
        inputTex = inputFocusedTex = null;
        sliderTrackTex = sliderFillTex = sliderKnobTex = null;
        cursorDiamond = titleCrest = stage1Icon = stage2Icon = dividerTex = null;
    }
}
