package com.Ruinfall.frontend.visuals;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;

/**
 * Undertale-style opening prologue cutscene explaining how the explorer fell into the Lush Cave
 * and lost their pickaxe before discovering it again in Room 6.
 *
 * <p>All 5 sepia-monochrome pixel-art panels are generated purely programmatically via LibGDX
 * {@link Pixmap} with {@link Texture.TextureFilter#Nearest} filtering. Fully headless-safe when
 * {@code Gdx.graphics == null}.
 */
public class PrologueCutsceneRenderer {

    public static final int SLIDE_COUNT = 5;

    private static final int PANEL_W = 160;
    private static final int PANEL_H = 90;
    private static final int PAN_SLIDE_INDEX = 3;
    private static final int PAN_PANEL_H = 180;

    private static final float CHARS_PER_SECOND = 28.0f;
    private static final float FADE_IN_DURATION = 0.55f;
    private static final float FADE_OUT_DURATION = 0.50f;
    private static final float PAN_DURATION = 4.20f;

    // Warm sepia/amber Undertale monochrome palette
    private static final Color PAL_BLACK  = new Color(0x000000ff);
    private static final Color PAL_UMBER  = new Color(0x120a05ff);
    private static final Color PAL_BROWN  = new Color(0x381e10ff);
    private static final Color PAL_BRONZE = new Color(0x7a4420ff);
    private static final Color PAL_AMBER  = new Color(0xc87e36ff);
    private static final Color PAL_GOLD   = new Color(0xf5cd78ff);

    private static final Color TEXT_SHADOW = new Color(0.05f, 0.02f, 0.01f, 0.92f);
    private static final Color FOOTER_BASE = new Color(0.58f, 0.42f, 0.25f, 0.72f);

    private static final String[] SLIDE_TEXTS = {
            "LONG AGO, AN ANCIENT RUIN SLEPT\nBENEATH THE EMERALD PEAKS.",
            "TREMORS BEGAN TO ECHO FROM\nDEEP WITHIN THE HOLLOWS.",
            "ONE MISSTEP ON THE\nCRUMBLING LEDGE...",
            "...AND THE CAVERN\nSWALLOWED THEM WHOLE.",
            "WITH THEIR PICKAXE LOST BELOW,\nONLY ONE WAY REMAINS."
    };

    private static final String FOOTER_PROMPT = "[SPACE] CONTINUE    [ESC] SKIP";

    private enum Phase {
        FADE_IN,
        SHOWING,
        FADE_OUT,
        FINISHED
    }

    private Phase phase = Phase.FADE_IN;
    private int currentSlide = 0;
    private float phaseTimer = 0f;
    private float fadeAlpha = 0f;
    private float charAccumulator = 0f;
    private int revealedChars = 0;
    private int nonSpaceBlips = 0;
    private float panProgress = 0f;
    private float animTime = 0f;

    // Lazily created GL resources (never touched in headless mode)
    private boolean visualsLoaded = false;
    private Texture[] slideTextures;
    private TextureRegion panRegion;
    private Texture whitePixel;
    private PixelArtFont font;

    private final Matrix4 screenProjection = new Matrix4();
    private final Color tempColor = new Color();
    private final Color tempShadow = new Color();

    public PrologueCutsceneRenderer() {
        reset();
    }

    /**
     * Resets the cutscene back to Slide 0, character 0, fading in from pure black.
     */
    public void reset() {
        phase = Phase.FADE_IN;
        currentSlide = 0;
        phaseTimer = 0f;
        fadeAlpha = 0f;
        charAccumulator = 0f;
        revealedChars = 0;
        nonSpaceBlips = 0;
        panProgress = 0f;
        animTime = 0f;
    }

    /**
     * Advances cutscene timers, typewriter text, vertical pan, and slide transitions.
     *
     * @return {@code true} once the cutscene has completed (or was skipped).
     */
    public boolean update(float dt, boolean advancePressed, boolean skipPressed, Runnable onTextBlip) {
        if (phase == Phase.FINISHED) {
            return true;
        }
        if (skipPressed) {
            phase = Phase.FINISHED;
            fadeAlpha = 0f;
            return true;
        }

        float clampedDt = Math.max(0f, Math.min(dt, 0.25f));
        animTime += clampedDt;

        String fullText = SLIDE_TEXTS[currentSlide];

        if (currentSlide == PAN_SLIDE_INDEX && phase != Phase.FADE_OUT) {
            panProgress = Math.min(1.0f, panProgress + clampedDt / PAN_DURATION);
        }

        switch (phase) {
            case FADE_IN:
                if (advancePressed) {
                    fadeAlpha = 1.0f;
                    phase = Phase.SHOWING;
                    phaseTimer = 0f;
                    revealFullSlideText(fullText, onTextBlip);
                    break;
                }
                phaseTimer += clampedDt;
                fadeAlpha = MathUtils.clamp(phaseTimer / FADE_IN_DURATION, 0f, 1f);
                if (phaseTimer >= FADE_IN_DURATION) {
                    fadeAlpha = 1.0f;
                    phase = Phase.SHOWING;
                    phaseTimer = 0f;
                }
                break;

            case SHOWING:
                fadeAlpha = 1.0f;
                phaseTimer += clampedDt;
                if (revealedChars < fullText.length()) {
                    if (advancePressed) {
                        revealFullSlideText(fullText, onTextBlip);
                    } else {
                        charAccumulator += clampedDt * CHARS_PER_SECOND;
                        int targetChars = Math.min(fullText.length(), (int) charAccumulator);
                        while (revealedChars < targetChars) {
                            char ch = fullText.charAt(revealedChars);
                            revealedChars++;
                            if (!Character.isWhitespace(ch)) {
                                nonSpaceBlips++;
                                if ((nonSpaceBlips % 2) == 1 && onTextBlip != null) {
                                    onTextBlip.run();
                                }
                            }
                        }
                    }
                } else if (advancePressed) {
                    phase = Phase.FADE_OUT;
                    phaseTimer = 0f;
                }
                break;

            case FADE_OUT:
                phaseTimer += clampedDt;
                fadeAlpha = 1.0f - MathUtils.clamp(phaseTimer / FADE_OUT_DURATION, 0f, 1f);
                if (phaseTimer >= FADE_OUT_DURATION) {
                    if (currentSlide + 1 < SLIDE_COUNT) {
                        currentSlide++;
                        phase = Phase.FADE_IN;
                        phaseTimer = 0f;
                        fadeAlpha = 0f;
                        charAccumulator = 0f;
                        revealedChars = 0;
                        nonSpaceBlips = 0;
                        panProgress = 0f;
                    } else {
                        phase = Phase.FINISHED;
                        fadeAlpha = 0f;
                        return true;
                    }
                }
                break;

            case FINISHED:
                return true;
        }

        return phase == Phase.FINISHED;
    }

    private void revealFullSlideText(String fullText, Runnable onTextBlip) {
        boolean emittedAny = false;
        while (revealedChars < fullText.length()) {
            char ch = fullText.charAt(revealedChars);
            revealedChars++;
            if (!Character.isWhitespace(ch)) {
                nonSpaceBlips++;
                if (!emittedAny && onTextBlip != null) {
                    onTextBlip.run();
                    emittedAny = true;
                }
            }
        }
        charAccumulator = fullText.length();
    }

    public int getCurrentSlide() {
        return currentSlide;
    }

    public boolean isFinished() {
        return phase == Phase.FINISHED;
    }

    /**
     * Renders the black backdrop, framed sepia pixel-art panel, typewriter narration, and footer prompt.
     */
    public void render(SpriteBatch batch, int screenW, int screenH) {
        if (batch == null || screenW <= 0 || screenH <= 0 || Gdx.graphics == null) {
            return;
        }
        ensureVisualsLoaded();
        if (!visualsLoaded) {
            return;
        }

        screenProjection.setToOrtho2D(0, 0, screenW, screenH);
        batch.setProjectionMatrix(screenProjection);
        batch.begin();

        // Pure #000000 black screen backdrop
        batch.setColor(PAL_BLACK);
        batch.draw(whitePixel, 0, 0, screenW, screenH);

        // Compute crisp integer-friendly pixel scale for the 160x90 illustration panel
        int maxScaleW = Math.max(1, (int) ((screenW * 0.62f) / PANEL_W));
        int maxScaleH = Math.max(1, (int) ((screenH * 0.54f) / PANEL_H));
        int panelScale = Math.max(1, Math.min(maxScaleW, maxScaleH));
        float drawW = PANEL_W * panelScale;
        float drawH = PANEL_H * panelScale;
        float panelX = Math.round((screenW - drawW) * 0.5f);
        float panelY = Math.round(screenH * 0.40f);

        float alpha = MathUtils.clamp(fadeAlpha, 0f, 1f);
        if (alpha > 0.001f) {
            // Crisp 2px outer #c87e36 border + inner #120a05 matte border
            float borderOuter = 2f;
            float borderInner = 2f;
            float totalBorder = borderOuter + borderInner;

            batch.setColor(PAL_AMBER.r, PAL_AMBER.g, PAL_AMBER.b, alpha);
            batch.draw(whitePixel,
                    panelX - totalBorder,
                    panelY - totalBorder,
                    drawW + totalBorder * 2f,
                    drawH + totalBorder * 2f);

            batch.setColor(PAL_UMBER.r, PAL_UMBER.g, PAL_UMBER.b, alpha);
            batch.draw(whitePixel,
                    panelX - borderInner,
                    panelY - borderInner,
                    drawW + borderInner * 2f,
                    drawH + borderInner * 2f);

            // Illustration panel
            batch.setColor(1f, 1f, 1f, alpha);
            Texture tex = slideTextures[currentSlide];
            if (currentSlide == PAN_SLIDE_INDEX) {
                // Smooth Undertale Mount-Ebott-style downward pan across 160x180 canvas
                float eased = panProgress * panProgress * (3f - 2f * panProgress);
                int srcY = Math.round(eased * (PAN_PANEL_H - PANEL_H));
                srcY = MathUtils.clamp(srcY, 0, PAN_PANEL_H - PANEL_H);
                panRegion.setRegion(0, srcY, PANEL_W, PANEL_H);
                batch.draw(panRegion, panelX, panelY, drawW, drawH);
            } else {
                batch.draw(tex, panelX, panelY, drawW, drawH);
            }

            // Typewriter narration centered below the illustration panel
            renderNarrationText(batch, screenW, panelY, alpha);
        }

        // Subtle dim footer prompt
        float footerScale = Math.max(1f, Math.min(2f, screenW / 640f));
        float footerPulse = 0.80f + 0.20f * MathUtils.sin(animTime * 2.8f);
        float footerW = font.measureWidth(FOOTER_PROMPT, footerScale);
        float footerX = (screenW - footerW) * 0.5f;
        float footerY = Math.max(18f, screenH * 0.055f);
        tempColor.set(FOOTER_BASE.r, FOOTER_BASE.g, FOOTER_BASE.b, FOOTER_BASE.a * footerPulse);
        font.draw(batch, FOOTER_PROMPT, footerX, footerY, footerScale, tempColor);

        batch.setColor(Color.WHITE);
        batch.end();
    }

    private void renderNarrationText(SpriteBatch batch, int screenW, float panelY, float alpha) {
        String fullText = SLIDE_TEXTS[currentSlide];
        int nlIdx = fullText.indexOf('\n');
        String fullLine1 = nlIdx >= 0 ? fullText.substring(0, nlIdx) : fullText;
        String fullLine2 = nlIdx >= 0 ? fullText.substring(nlIdx + 1) : "";

        String visible = fullText.substring(0, Math.min(revealedChars, fullText.length()));
        int visNl = visible.indexOf('\n');
        String visLine1 = visNl >= 0 ? visible.substring(0, visNl) : visible;
        String visLine2 = visNl >= 0 ? visible.substring(visNl + 1) : "";

        float textScale = Math.max(2f, Math.min(3f, (float) Math.floor(screenW / 420f)));
        float lineH = font.getLineHeight(textScale);
        float lineSpacing = Math.round(lineH * 1.65f);

        float topBaselineY = panelY - Math.round(lineH * 2.4f);

        // Center each line based on its full width so characters type left-to-right without jitter
        float line1X = (screenW - font.measureWidth(fullLine1, textScale)) * 0.5f;
        float line2X = (screenW - font.measureWidth(fullLine2, textScale)) * 0.5f;

        tempColor.set(PAL_GOLD.r, PAL_GOLD.g, PAL_GOLD.b, alpha);
        tempShadow.set(TEXT_SHADOW.r, TEXT_SHADOW.g, TEXT_SHADOW.b, TEXT_SHADOW.a * alpha);

        if (!visLine1.isEmpty()) {
            font.drawWithShadow(batch, visLine1, line1X, topBaselineY, textScale, tempColor, tempShadow);
        }
        if (!visLine2.isEmpty()) {
            font.drawWithShadow(batch, visLine2, line2X, topBaselineY - lineSpacing, textScale, tempColor, tempShadow);
        }

        // Subtle blinking continue caret once the current slide text has finished typing
        if (phase == Phase.SHOWING && revealedChars >= fullText.length()) {
            float blink = 0.45f + 0.55f * MathUtils.sin(animTime * 5.0f);
            String caret = "v";
            float caretScale = Math.max(1f, textScale - 1f);
            float caretX = (screenW - font.measureWidth(caret, caretScale)) * 0.5f;
            float caretY = topBaselineY - lineSpacing * 2.0f;
            tempColor.set(PAL_AMBER.r, PAL_AMBER.g, PAL_AMBER.b, alpha * blink);
            font.draw(batch, caret, caretX, caretY, caretScale, tempColor);
        }
    }

    private void ensureVisualsLoaded() {
        if (visualsLoaded || Gdx.graphics == null) {
            return;
        }
        font = new PixelArtFont();

        Pixmap wp = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        wp.setColor(Color.WHITE);
        wp.fill();
        whitePixel = new Texture(wp);
        whitePixel.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        wp.dispose();

        slideTextures = new Texture[SLIDE_COUNT];
        slideTextures[0] = buildSlide1EmeraldPeaks();
        slideTextures[1] = buildSlide2CliffTremors();
        slideTextures[2] = buildSlide3CrumblingLedge();
        slideTextures[3] = buildSlide4CavernShaftPan();
        slideTextures[4] = buildSlide5CenoteLake();

        panRegion = new TextureRegion(slideTextures[PAN_SLIDE_INDEX], 0, 0, PANEL_W, PANEL_H);
        visualsLoaded = true;
    }

    public void dispose() {
        if (slideTextures != null) {
            for (int i = 0; i < slideTextures.length; i++) {
                if (slideTextures[i] != null) {
                    slideTextures[i].dispose();
                    slideTextures[i] = null;
                }
            }
            slideTextures = null;
        }
        if (whitePixel != null) {
            whitePixel.dispose();
            whitePixel = null;
        }
        if (font != null) {
            font.dispose();
            font = null;
        }
        panRegion = null;
        visualsLoaded = false;
    }

    // ------------------------------------------------------------------ //
    //  Programmatic Sepia Pixel-Art Panel Generators (Nearest-Filtered)
    // ------------------------------------------------------------------ //

    private static Texture finalizePixmap(Pixmap pm) {
        Texture tex = new Texture(pm);
        tex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        pm.dispose();
        return tex;
    }

    /**
     * Slide 1: "LONG AGO, AN ANCIENT RUIN SLEPT BENEATH THE EMERALD PEAKS."
     * Mountain ridge silhouette with starry sky, ruined arch stones, and a glowing mossy sinkhole.
     */
    private static Texture buildSlide1EmeraldPeaks() {
        Pixmap pm = new Pixmap(PANEL_W, PANEL_H, Pixmap.Format.RGBA8888);
        pm.setColor(PAL_UMBER);
        pm.fill();

        // Subtle warm horizon dithering band
        for (int y = 26; y < 56; y++) {
            for (int x = 0; x < PANEL_W; x++) {
                if ((y > 40 && ((x + y) % 2 == 0)) || (y <= 40 && (x % 4 == 0 && y % 4 == 0))) {
                    pm.setColor(PAL_BROWN);
                    pm.drawPixel(x, y);
                }
            }
        }

        // Starry sky
        int[][] stars = {
                {14, 10, 2}, {32, 18, 1}, {48, 8, 1}, {66, 15, 2}, {92, 9, 1},
                {112, 16, 2}, {130, 11, 1}, {146, 20, 1}, {22, 26, 1}, {138, 28, 1},
                {78, 6, 1}, {104, 22, 1}, {56, 24, 1}
        };
        for (int[] s : stars) {
            if (s[2] == 2) {
                pm.setColor(PAL_AMBER);
                pm.drawPixel(s[0] - 1, s[1]);
                pm.drawPixel(s[0] + 1, s[1]);
                pm.drawPixel(s[0], s[1] - 1);
                pm.drawPixel(s[0], s[1] + 1);
                pm.setColor(PAL_GOLD);
                pm.drawPixel(s[0], s[1]);
            } else {
                pm.setColor(PAL_AMBER);
                pm.drawPixel(s[0], s[1]);
            }
        }

        // Far mountain range silhouette (#381e10 with #7a4420 sunlit western ridges)
        for (int x = 0; x < PANEL_W; x++) {
            int ridgeY = 48
                    - (int) (18 * Math.exp(-Math.pow((x - 32) / 22.0, 2)))
                    - (int) (24 * Math.exp(-Math.pow((x - 82) / 26.0, 2)))
                    - (int) (19 * Math.exp(-Math.pow((x - 132) / 24.0, 2)));
            ridgeY += ((x * 7) % 3) - 1;
            pm.setColor(PAL_BROWN);
            pm.fillRectangle(x, ridgeY, 1, PANEL_H - ridgeY);
            if (x < 32 || (x > 58 && x < 82) || (x > 110 && x < 132)) {
                pm.setColor(PAL_BRONZE);
                pm.drawPixel(x, ridgeY);
                pm.drawPixel(x, ridgeY + 1);
            }
        }

        // Soft glowing light column rising from the mossy sinkhole at x=80
        for (int y = 24; y < 74; y++) {
            int halfSpread = 6 + (74 - y) / 4;
            for (int x = 80 - halfSpread; x <= 80 + halfSpread; x++) {
                int dist = Math.abs(x - 80);
                if (dist < halfSpread - 2 && ((x + y) % 3 == 0)) {
                    pm.setColor(dist < 5 ? PAL_GOLD : PAL_AMBER);
                    pm.drawPixel(x, y);
                }
            }
        }

        // Foreground rugged ridge framing the sinkhole basin
        for (int x = 0; x < PANEL_W; x++) {
            int fgY;
            if (x < 60) {
                fgY = 58 + (x / 5) + ((x * 5) % 3);
            } else if (x > 100) {
                fgY = 58 + ((PANEL_W - x) / 5) + ((x * 3) % 3);
            } else {
                // Basin dip around the sinkhole
                int d = Math.abs(x - 80);
                fgY = 74 - (d * d) / 60;
            }
            pm.setColor(PAL_UMBER);
            pm.fillRectangle(x, fgY, 1, PANEL_H - fgY);
            pm.setColor(PAL_BRONZE);
            pm.drawPixel(x, fgY);
            if (x % 3 == 0) {
                pm.setColor(PAL_AMBER);
                pm.drawPixel(x, fgY);
            }
        }

        // Ancient weathered ruin monoliths flanking the sinkhole
        drawRuinPillar(pm, 52, 54, 7, 18);
        drawRuinPillar(pm, 101, 52, 7, 20);

        // Glowing mossy sinkhole mouth (center ellipse)
        pm.setColor(PAL_BLACK);
        pm.fillCircle(80, 77, 13);
        pm.setColor(PAL_AMBER);
        for (int x = 67; x <= 93; x++) {
            int dy = (int) Math.sqrt(Math.max(0, 169 - (x - 80) * (x - 80)));
            pm.drawPixel(x, 77 - dy / 2);
        }
        pm.setColor(PAL_GOLD);
        for (int x = 72; x <= 88; x += 2) {
            pm.drawPixel(x, 71);
        }

        // Rising luminous spores
        int[][] motes = {{76, 62}, {83, 56}, {79, 48}, {86, 64}, {73, 53}, {81, 39}};
        pm.setColor(PAL_GOLD);
        for (int[] m : motes) {
            pm.drawPixel(m[0], m[1]);
        }

        return finalizePixmap(pm);
    }

    private static void drawRuinPillar(Pixmap pm, int x, int y, int w, int h) {
        pm.setColor(PAL_BROWN);
        pm.fillRectangle(x, y, w, h);
        pm.setColor(PAL_BRONZE);
        pm.fillRectangle(x, y, 2, h);
        pm.fillRectangle(x - 1, y, w + 2, 2);
        pm.setColor(PAL_AMBER);
        pm.drawPixel(x, y);
        pm.drawPixel(x + 1, y);
        pm.setColor(PAL_UMBER);
        pm.drawLine(x + 2, y + 6, x + w - 1, y + 8);
        pm.drawLine(x + 1, y + 12, x + w - 2, y + 12);
    }

    /**
     * Slide 2: "TREMORS BEGAN TO ECHO FROM DEEP WITHIN THE HOLLOWS."
     * Explorer standing at the mossy cliff rim holding their pickaxe, peering into the sinkhole.
     */
    private static Texture buildSlide2CliffTremors() {
        Pixmap pm = new Pixmap(PANEL_W, PANEL_H, Pixmap.Format.RGBA8888);
        pm.setColor(PAL_UMBER);
        pm.fill();

        // Subtle atmospheric backdrop & distant cavern wall on the far right
        for (int y = 0; y < PANEL_H; y++) {
            int wallX = 132 - (int) (8 * Math.sin(y * 0.08));
            pm.setColor(PAL_BROWN);
            pm.fillRectangle(wallX, y, PANEL_W - wallX, 1);
            pm.setColor(PAL_BRONZE);
            pm.drawPixel(wallX, y);
        }

        // Deep dark abyss on the right half
        pm.setColor(PAL_BLACK);
        pm.fillRectangle(80, 48, 50, PANEL_H - 48);

        // Echoing tremor waves rising from the hollow
        for (int r = 14; r <= 44; r += 10) {
            pm.setColor(r <= 24 ? PAL_GOLD : PAL_AMBER);
            for (int deg = 210; deg <= 330; deg += 4) {
                float rad = deg * MathUtils.degreesToRadians;
                int rx = 104 + Math.round(MathUtils.cos(rad) * r);
                int ry = 76 + Math.round(MathUtils.sin(rad) * (r * 0.65f));
                if (rx >= 80 && rx < 130 && ry >= 14 && ry < 85) {
                    pm.drawPixel(rx, ry);
                }
            }
        }

        // Left mossy cliff ledge
        for (int x = 0; x < 84; x++) {
            int topY = 52 + (x > 66 ? (x - 66) / 3 : 0) + ((x * 3) % 2);
            pm.setColor(PAL_BROWN);
            pm.fillRectangle(x, topY, 1, PANEL_H - topY);
            // Rock strata
            if ((x / 6) % 2 == 0) {
                pm.setColor(PAL_UMBER);
                pm.fillRectangle(x, topY + 8, 1, 5);
                pm.fillRectangle(x, topY + 20, 1, 7);
            }
            // Mossy top highlight
            pm.setColor(PAL_BRONZE);
            pm.fillRectangle(x, topY, 1, 3);
            pm.setColor(PAL_AMBER);
            pm.drawPixel(x, topY);
            if (x % 4 == 0) {
                pm.setColor(PAL_GOLD);
                pm.drawPixel(x, topY);
            }
        }
        // Jagged cliff overhang drop-off
        for (int y = 58; y < PANEL_H; y++) {
            int edgeX = 83 - ((y - 58) / 4) + ((y * 5) % 3);
            pm.setColor(PAL_BLACK);
            pm.fillRectangle(edgeX, y, 86 - edgeX, 1);
            pm.setColor(PAL_BRONZE);
            pm.drawPixel(edgeX - 1, y);
        }

        // Hanging vines from the cliff rim & upper right wall
        drawVine(pm, 82, 58, 18);
        drawVine(pm, 77, 62, 12);
        drawVine(pm, 126, 6, 28);
        drawVine(pm, 132, 10, 20);

        // Explorer standing on the rim (x=54, feet at y=52), peering right
        drawStandingExplorerWithPickaxe(pm, 56, 52);

        // Rising tremor pebbles & dust motes
        pm.setColor(PAL_GOLD);
        pm.drawPixel(94, 46);
        pm.drawPixel(108, 34);
        pm.drawPixel(115, 52);
        pm.drawPixel(88, 38);
        pm.setColor(PAL_AMBER);
        pm.drawPixel(100, 26);
        pm.drawPixel(119, 41);

        return finalizePixmap(pm);
    }

    private static void drawStandingExplorerWithPickaxe(Pixmap pm, int cx, int feetY) {
        // Boots / legs
        pm.setColor(PAL_UMBER);
        pm.fillRectangle(cx - 3, feetY - 6, 2, 6);
        pm.fillRectangle(cx + 1, feetY - 6, 2, 6);
        // Cloak torso
        pm.setColor(PAL_BRONZE);
        pm.fillRectangle(cx - 5, feetY - 16, 10, 11);
        pm.setColor(PAL_AMBER);
        pm.fillRectangle(cx - 4, feetY - 15, 3, 9);
        // Scarf trailing left
        pm.setColor(PAL_AMBER);
        pm.fillRectangle(cx - 9, feetY - 14, 5, 2);
        pm.drawPixel(cx - 10, feetY - 13);
        // Hooded head leaning slightly forward
        pm.setColor(PAL_BRONZE);
        pm.fillRectangle(cx - 3, feetY - 23, 7, 7);
        pm.setColor(PAL_AMBER);
        pm.fillRectangle(cx - 2, feetY - 23, 5, 2);
        pm.setColor(PAL_UMBER);
        pm.fillRectangle(cx + 1, feetY - 21, 3, 4);
        // Eye glint
        pm.setColor(PAL_GOLD);
        pm.drawPixel(cx + 3, feetY - 20);

        // Pickaxe held diagonally in right hand
        pm.setColor(PAL_AMBER);
        pm.drawLine(cx + 3, feetY - 11, cx + 13, feetY - 21);
        // Pickaxe curved head gleaming in gold
        pm.setColor(PAL_GOLD);
        pm.drawLine(cx + 9, feetY - 23, cx + 15, feetY - 17);
        pm.drawPixel(cx + 8, feetY - 22);
        pm.drawPixel(cx + 16, feetY - 16);
        pm.setColor(PAL_AMBER);
        pm.drawPixel(cx + 12, feetY - 20);
    }

    /**
     * Slide 3: "ONE MISSTEP ON THE CRUMBLING LEDGE..."
     * Cracked cliff edge breaking apart, tumbling rocks and the pickaxe slipping into the abyss.
     */
    private static Texture buildSlide3CrumblingLedge() {
        Pixmap pm = new Pixmap(PANEL_W, PANEL_H, Pixmap.Format.RGBA8888);
        pm.setColor(PAL_BLACK);
        pm.fill();

        // Dark umber background gradient toward top-left
        for (int y = 0; y < 50; y++) {
            for (int x = 0; x < 100; x++) {
                if ((x + y) % 2 == 0) {
                    pm.setColor(PAL_UMBER);
                    pm.drawPixel(x, y);
                }
            }
        }

        // Remaining shattered left cliff edge
        for (int x = 0; x < 46; x++) {
            int topY = 34 + (x > 30 ? (x - 30) / 2 : 0);
            pm.setColor(PAL_BROWN);
            pm.fillRectangle(x, topY, 1, PANEL_H - topY);
            pm.setColor(PAL_BRONZE);
            pm.fillRectangle(x, topY, 1, 3);
            pm.setColor(PAL_AMBER);
            pm.drawPixel(x, topY);
        }
        // Bright fracture cracks along the breaking cliff
        pm.setColor(PAL_GOLD);
        pm.drawLine(36, 36, 42, 46);
        pm.drawLine(42, 46, 38, 56);
        pm.drawLine(38, 56, 44, 68);
        pm.setColor(PAL_AMBER);
        pm.drawLine(30, 42, 39, 49);

        // Detached falling rock chunks
        drawRockChunk(pm, 52, 48, 12, 9);
        drawRockChunk(pm, 62, 66, 9, 7);
        drawRockChunk(pm, 48, 72, 7, 6);
        drawRockChunk(pm, 88, 74, 6, 5);
        drawRockChunk(pm, 126, 62, 5, 4);

        // Dramatic vertical motion streaks
        pm.setColor(PAL_BROWN);
        pm.drawLine(76, 12, 76, 30);
        pm.drawLine(92, 18, 92, 40);
        pm.drawLine(116, 14, 116, 42);
        pm.drawLine(136, 22, 136, 50);
        pm.setColor(PAL_BRONZE);
        pm.drawLine(84, 10, 84, 24);
        pm.drawLine(110, 26, 110, 44);

        // Tumbling explorer mid-fall (x=76, y=38), arms reaching back toward the ledge
        int ex = 76;
        int ey = 38;
        // Billowing cloak upward
        pm.setColor(PAL_BRONZE);
        pm.fillRectangle(ex - 6, ey - 8, 12, 10);
        pm.setColor(PAL_AMBER);
        pm.fillRectangle(ex - 5, ey - 10, 7, 4);
        pm.drawLine(ex - 7, ey - 9, ex - 12, ey - 14);
        // Reaching arms
        pm.setColor(PAL_AMBER);
        pm.drawLine(ex - 5, ey - 3, ex - 12, ey - 7);
        pm.drawLine(ex + 4, ey - 2, ex + 10, ey - 6);
        // Head
        pm.setColor(PAL_BRONZE);
        pm.fillRectangle(ex - 2, ey - 2, 6, 6);
        pm.setColor(PAL_GOLD);
        pm.drawPixel(ex - 1, ey);
        // Flailing legs
        pm.setColor(PAL_UMBER);
        pm.drawLine(ex + 2, ey + 4, ex + 7, ey + 10);
        pm.drawLine(ex - 1, ey + 4, ex + 2, ey + 11);

        // Pickaxe slipping & spinning away into the abyss on the right (x=114, y=54)
        int px = 114;
        int py = 54;
        // Spin trail arc
        pm.setColor(PAL_BRONZE);
        pm.drawLine(px - 10, py - 10, px - 5, py - 6);
        pm.drawLine(px + 6, py - 8, px + 10, py - 3);
        // Handle
        pm.setColor(PAL_AMBER);
        pm.drawLine(px - 6, py + 6, px + 6, py - 6);
        // Gleaming pickaxe head
        pm.setColor(PAL_GOLD);
        pm.drawLine(px + 1, py - 9, px + 9, py - 1);
        pm.drawPixel(px, py - 8);
        pm.drawPixel(px + 10, py);
        // Starburst glint on pickaxe
        pm.drawPixel(px + 6, py - 6);
        pm.drawPixel(px + 6, py - 10);
        pm.drawPixel(px + 6, py - 2);
        pm.drawPixel(px + 2, py - 6);
        pm.drawPixel(px + 10, py - 6);

        return finalizePixmap(pm);
    }

    private static void drawRockChunk(Pixmap pm, int x, int y, int w, int h) {
        pm.setColor(PAL_BROWN);
        pm.fillRectangle(x, y, w, h);
        pm.setColor(PAL_BRONZE);
        pm.fillRectangle(x, y, w - 1, 2);
        pm.setColor(PAL_AMBER);
        pm.drawPixel(x + 1, y);
        pm.drawPixel(x + 2, y);
        pm.setColor(PAL_UMBER);
        pm.fillRectangle(x + 2, y + h - 2, w - 2, 2);
    }

    /**
     * Slide 4: "...AND THE CAVERN SWALLOWED THEM WHOLE."
     * Tall 160x180 vertical cavern-shaft illustration that slowly pans downward (classic Undertale pan).
     */
    private static Texture buildSlide4CavernShaftPan() {
        Pixmap pm = new Pixmap(PANEL_W, PAN_PANEL_H, Pixmap.Format.RGBA8888);
        pm.setColor(PAL_BLACK);
        pm.fill();

        // Top sunlit sinkhole opening & fading shaft light beam
        for (int y = 0; y < 140; y++) {
            int halfW = Math.max(4, 24 - y / 7);
            for (int x = 80 - halfW; x <= 80 + halfW; x++) {
                int d = Math.abs(x - 80);
                if (y < 22) {
                    pm.setColor(d < halfW - 6 ? PAL_GOLD : PAL_AMBER);
                    pm.drawPixel(x, y);
                } else if (y < 60 && ((x + y) % 2 == 0)) {
                    pm.setColor(d < halfW / 2 ? PAL_AMBER : PAL_BRONZE);
                    pm.drawPixel(x, y);
                } else if (((x + y) % 4 == 0) && d < halfW) {
                    pm.setColor(PAL_BROWN);
                    pm.drawPixel(x, y);
                }
            }
        }

        // Jagged vertical cavern walls on left & right across the full 180px height
        for (int y = 0; y < PAN_PANEL_H; y++) {
            int leftW = 34 + (int) (12 * Math.sin(y * 0.055)) + ((y * 7) % 5);
            int rightW = 34 + (int) (11 * Math.cos(y * 0.048)) + ((y * 5) % 5);

            // Narrow slightly in the mid-shaft, widen at the deep cavern chamber (y > 135)
            if (y > 135) {
                int widen = (y - 135) / 3;
                leftW = Math.max(16, leftW - widen);
                rightW = Math.max(16, rightW - widen);
            }

            // Left wall
            pm.setColor(PAL_UMBER);
            pm.fillRectangle(0, y, leftW, 1);
            pm.setColor(PAL_BROWN);
            pm.fillRectangle(Math.max(0, leftW - 8), y, 8, 1);
            pm.setColor(PAL_BRONZE);
            pm.drawPixel(leftW - 1, y);
            pm.drawPixel(leftW - 2, y);
            if (y < 55) {
                pm.setColor(PAL_AMBER);
                pm.drawPixel(leftW - 1, y);
            }

            // Right wall
            int rx = PANEL_W - rightW;
            pm.setColor(PAL_UMBER);
            pm.fillRectangle(rx, y, rightW, 1);
            pm.setColor(PAL_BROWN);
            pm.fillRectangle(rx, y, 8, 1);
            pm.setColor(PAL_BRONZE);
            pm.drawPixel(rx, y);
            pm.drawPixel(rx + 1, y);
            if (y < 55) {
                pm.setColor(PAL_AMBER);
                pm.drawPixel(rx, y);
            }
        }

        // Hanging vines & gnarled roots near the top opening and mid-shaft
        drawVine(pm, 54, 4, 34);
        drawVine(pm, 62, 2, 22);
        drawVine(pm, 102, 4, 38);
        drawVine(pm, 110, 6, 26);
        drawVine(pm, 48, 62, 32);
        drawVine(pm, 114, 78, 30);

        // Jagged stalactites jutting from ledges mid-to-deep shaft
        drawStalactite(pm, 44, 52, 6, 14);
        drawStalactite(pm, 110, 68, 7, 16);
        drawStalactite(pm, 36, 128, 7, 18);
        drawStalactite(pm, 118, 134, 8, 20);
        drawStalactite(pm, 66, 138, 5, 13);
        drawStalactite(pm, 92, 140, 6, 14);

        // Glowing crystal alcoves deep in the shaft (y = 100..172)
        drawCrystalCluster(pm, 38, 108, true);
        drawCrystalCluster(pm, 122, 122, false);
        drawCrystalCluster(pm, 26, 156, true);
        drawCrystalCluster(pm, 132, 162, false);

        // Tiny falling silhouette & pebbles in the shaft
        pm.setColor(PAL_AMBER);
        pm.fillRectangle(78, 86, 4, 5);
        pm.setColor(PAL_GOLD);
        pm.drawPixel(79, 87);
        pm.drawPixel(72, 74);
        pm.drawPixel(87, 96);
        pm.drawPixel(82, 148);
        pm.drawPixel(74, 162);

        return finalizePixmap(pm);
    }

    private static void drawVine(Pixmap pm, int x, int startY, int length) {
        for (int i = 0; i < length; i++) {
            int vx = x + Math.round(MathUtils.sin(i * 0.35f) * 1.5f);
            int vy = startY + i;
            if (vy >= 0 && vy < pm.getHeight() && vx >= 0 && vx < pm.getWidth()) {
                pm.setColor(i % 3 == 0 ? PAL_AMBER : PAL_BRONZE);
                pm.drawPixel(vx, vy);
                if (i % 5 == 2 && vx + 1 < pm.getWidth()) {
                    pm.setColor(PAL_BRONZE);
                    pm.drawPixel(vx + 1, vy);
                }
            }
        }
    }

    private static void drawStalactite(Pixmap pm, int cx, int topY, int halfW, int height) {
        for (int dy = 0; dy < height; dy++) {
            int w = Math.max(0, Math.round(halfW * (1f - (float) dy / height)));
            int y = topY + dy;
            if (y >= pm.getHeight()) break;
            pm.setColor(PAL_BROWN);
            pm.fillRectangle(cx - w, y, w * 2 + 1, 1);
            pm.setColor(PAL_BRONZE);
            pm.drawPixel(cx - w, y);
            if (dy == height - 1) {
                pm.setColor(PAL_AMBER);
                pm.drawPixel(cx, y);
            }
        }
    }

    private static void drawCrystalCluster(Pixmap pm, int cx, int cy, boolean pointRight) {
        int dir = pointRight ? 1 : -1;
        // Soft dithered aura
        for (int dy = -8; dy <= 8; dy++) {
            for (int dx = -8; dx <= 8; dx++) {
                if (dx * dx + dy * dy <= 64 && ((dx + dy) & 1) == 0) {
                    int px = cx + dx;
                    int py = cy + dy;
                    if (px >= 0 && px < pm.getWidth() && py >= 0 && py < pm.getHeight()) {
                        pm.setColor(PAL_BRONZE);
                        pm.drawPixel(px, py);
                    }
                }
            }
        }
        // Main crystal shard
        pm.setColor(PAL_AMBER);
        pm.drawLine(cx, cy, cx + dir * 7, cy - 4);
        pm.drawLine(cx, cy + 1, cx + dir * 7, cy - 3);
        pm.drawLine(cx, cy + 2, cx + dir * 6, cy + 4);
        // Bright gold tips
        pm.setColor(PAL_GOLD);
        pm.drawPixel(cx + dir * 7, cy - 4);
        pm.drawPixel(cx + dir * 6, cy - 3);
        pm.drawPixel(cx + dir * 6, cy + 4);
        pm.drawPixel(cx + dir * 4, cy - 1);
    }

    /**
     * Slide 5: "WITH THEIR PICKAXE LOST BELOW, ONLY ONE WAY REMAINS."
     * Quiet underground cenote lake shimmer with ripples, explorer on the rocky bank, and tunnel ahead.
     */
    private static Texture buildSlide5CenoteLake() {
        Pixmap pm = new Pixmap(PANEL_W, PANEL_H, Pixmap.Format.RGBA8888);
        pm.setColor(PAL_UMBER);
        pm.fill();

        // Subtle overhead light shaft falling onto the cenote lake
        for (int y = 0; y < 60; y++) {
            int halfW = 10 + y / 4;
            for (int x = 80 - halfW; x <= 80 + halfW; x++) {
                int d = Math.abs(x - 80);
                if (d < halfW && ((x + y) % 3 == 0)) {
                    pm.setColor(d < halfW / 2 ? PAL_AMBER : PAL_BRONZE);
                    pm.drawPixel(x, y);
                }
            }
        }

        // Vaulted cavern ceiling & stalactites
        for (int x = 0; x < PANEL_W; x++) {
            int ceilH = 14 + (int) (10 * Math.pow((x - 80) / 80.0, 2)) + ((x * 5) % 3);
            pm.setColor(PAL_BLACK);
            pm.fillRectangle(x, 0, 1, ceilH);
            pm.setColor(PAL_BROWN);
            pm.drawPixel(x, ceilH);
        }
        drawStalactite(pm, 24, 16, 5, 13);
        drawStalactite(pm, 52, 13, 4, 10);
        drawStalactite(pm, 110, 14, 4, 11);
        drawStalactite(pm, 136, 17, 6, 14);
        drawVine(pm, 38, 14, 18);
        drawVine(pm, 122, 15, 22);

        // Underground cenote lake surface (y = 58..89)
        pm.setColor(PAL_BLACK);
        pm.fillRectangle(0, 58, PANEL_W, PANEL_H - 58);
        for (int y = 58; y < PANEL_H; y++) {
            int rippleSpread = 16 + (y - 58);
            for (int x = 80 - rippleSpread; x <= 80 + rippleSpread; x++) {
                if (x >= 0 && x < PANEL_W && (y % 2 == 0)) {
                    int d = Math.abs(x - 80);
                    if (d < 8 && (y % 4 == 0)) {
                        pm.setColor(PAL_GOLD);
                        pm.drawPixel(x, y);
                    } else if (d < rippleSpread - 4 && ((x + y * 3) % 4 == 0)) {
                        pm.setColor(PAL_AMBER);
                        pm.drawPixel(x, y);
                    } else if ((x + y) % 5 == 0) {
                        pm.setColor(PAL_BRONZE);
                        pm.drawPixel(x, y);
                    }
                }
            }
        }

        // Concentric calm water ripples in the lake
        for (int r = 10; r <= 28; r += 9) {
            pm.setColor(r == 10 ? PAL_GOLD : PAL_AMBER);
            for (int x = 80 - r; x <= 80 + r; x += 2) {
                pm.drawPixel(x, 66 + (r / 5));
            }
        }

        // Left rocky shore bank where the explorer stands alone (without pickaxe)
        for (int x = 0; x < 54; x++) {
            int bankY = 52 + (x > 36 ? (x - 36) / 2 : 0);
            pm.setColor(PAL_BROWN);
            pm.fillRectangle(x, bankY, 1, PANEL_H - bankY);
            pm.setColor(PAL_BRONZE);
            pm.fillRectangle(x, bankY, 1, 2);
            pm.setColor(PAL_AMBER);
            pm.drawPixel(x, bankY);
        }

        // Lone explorer silhouette on left shore (no pickaxe), facing right toward the tunnel
        int ex = 30;
        int ey = 52;
        pm.setColor(PAL_UMBER);
        pm.fillRectangle(ex - 2, ey - 4, 2, 4);
        pm.fillRectangle(ex + 1, ey - 4, 2, 4);
        pm.setColor(PAL_BRONZE);
        pm.fillRectangle(ex - 3, ey - 11, 7, 8);
        pm.fillRectangle(ex - 2, ey - 16, 5, 5);
        pm.setColor(PAL_AMBER);
        pm.fillRectangle(ex - 3, ey - 10, 2, 6);
        pm.drawPixel(ex - 1, ey - 16);
        pm.drawPixel(ex, ey - 16);
        pm.setColor(PAL_GOLD);
        pm.drawPixel(ex + 2, ey - 14);

        // Right shore & faintly lit cavern tunnel archway ahead (the only way forward)
        for (int x = 114; x < PANEL_W; x++) {
            int bankY = 56 - Math.min(8, (x - 114) / 2);
            pm.setColor(PAL_BROWN);
            pm.fillRectangle(x, bankY, 1, PANEL_H - bankY);
            pm.setColor(PAL_BRONZE);
            pm.fillRectangle(x, bankY, 1, 2);
        }
        // Cavern tunnel entrance archway on right
        pm.setColor(PAL_BLACK);
        pm.fillRectangle(132, 34, 18, 18);
        pm.fillCircle(141, 34, 9);
        pm.setColor(PAL_AMBER);
        pm.drawCircle(141, 34, 9);
        pm.setColor(PAL_GOLD);
        pm.drawPixel(141, 40);
        pm.drawPixel(140, 42);
        pm.drawPixel(142, 42);

        return finalizePixmap(pm);
    }
}
