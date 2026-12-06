package com.Ruinfall.frontend.visuals;

import com.Ruinfall.frontend.systems.GameSettings;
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
 * <p>All 5 sunlit sepia-and-emerald pixel-art panels are generated purely programmatically via LibGDX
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
    private static final float FADE_IN_DURATION = 0.35f;
    private static final float FADE_OUT_DURATION = 0.50f;
    private static final float PAN_DURATION = 4.20f;

    // Warm sunlit sepia/amber palette lifted for luminous readability
    private static final Color PAL_BACKDROP     = new Color(0x1d1410ff);
    private static final Color PAL_UMBER        = new Color(0x281811ff);
    private static final Color PAL_BROWN        = new Color(0x5c3721ff);
    private static final Color PAL_BRONZE       = new Color(0xad6a36ff);
    private static final Color PAL_AMBER        = new Color(0xe8a84eff);
    private static final Color PAL_GOLD         = new Color(0xfff1b8ff);

    // Harmonized luminous emerald-aqua accents connecting to Stage 1 Lush Caves
    private static final Color PAL_EMERALD_DEEP = new Color(0x236b5eff);
    private static final Color PAL_EMERALD      = new Color(0x5cf2c8ff);
    private static final Color PAL_AQUA_BRIGHT  = new Color(0xa8ffeaff);

    // Frame & typography colors
    private static final Color FRAME_GOLD       = new Color(0xf0be64ff);
    private static final Color FRAME_RIVET      = new Color(0xfff1b8ff);
    private static final Color TEXT_IVORY       = new Color(0xfff8e6ff);
    private static final Color TEXT_SHADOW      = new Color(0.08f, 0.04f, 0.02f, 0.94f);
    private static final Color FOOTER_BASE      = new Color(0.84f, 0.72f, 0.54f, 0.85f);

    private static final String[] SLIDE_TEXTS = {
            "LONG AGO, AN ANCIENT RUIN SLEPT\nBENEATH THE EMERALD PEAKS.",
            "TREMORS BEGAN TO ECHO FROM\nDEEP WITHIN THE HOLLOWS.",
            "ONE MISSTEP ON THE\nCRUMBLING LEDGE...",
            "...AND THE CAVERN\nSWALLOWED THEM WHOLE.",
            "WITH THEIR PICKAXE LOST BELOW,\nONLY ONE WAY REMAINS."
    };

    private String cachedPauseKeyLabel = null;
    private String cachedFooterPrompt = "[SPACE] CONTINUE    [P] SKIP";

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
    private Texture ambientGlowTexture;
    private Texture whitePixel;
    private PixelArtFont font;

    private final Matrix4 screenProjection = new Matrix4();
    private final Color tempColor = new Color();
    private final Color tempShadow = new Color();

    public PrologueCutsceneRenderer() {
        reset();
    }

    /**
     * Resets the cutscene back to Slide 0, character 0, fading in over the warm twilight backdrop.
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
     * Renders the warm twilight-umber backdrop, ambient glow, framed pixel-art panel,
     * typewriter narration, and footer prompt.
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

        // Warm, atmospheric twilight-umber backdrop (#1d1410) instead of harsh pitch-black
        batch.setColor(PAL_BACKDROP);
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

        // Subtle warm amber-gold ambient glow behind the centered illustration frame
        if (ambientGlowTexture != null) {
            float glowPulse = 0.90f + 0.10f * MathUtils.sin(animTime * 1.8f);
            float glowAlpha = (0.35f + 0.65f * alpha) * glowPulse;
            float glowW = drawW * 1.55f;
            float glowH = drawH * 1.75f;
            float glowX = panelX + (drawW - glowW) * 0.5f;
            float glowY = panelY + (drawH - glowH) * 0.5f;
            batch.setColor(1f, 1f, 1f, glowAlpha);
            batch.draw(ambientGlowTexture, glowX, glowY, glowW, glowH);
        }

        if (alpha > 0.001f) {
            // Bright warm-gold outer frame (#f0be64) + inner umber matte border (#281811) + corner rivets (#fff1b8)
            float borderOuter = Math.max(2f, Math.min(4f, panelScale));
            float borderInner = 2f;
            float totalBorder = borderOuter + borderInner;

            float frameX = panelX - totalBorder;
            float frameY = panelY - totalBorder;
            float frameW = drawW + totalBorder * 2f;
            float frameH = drawH + totalBorder * 2f;

            batch.setColor(FRAME_GOLD.r, FRAME_GOLD.g, FRAME_GOLD.b, alpha);
            batch.draw(whitePixel, frameX, frameY, frameW, frameH);

            batch.setColor(PAL_UMBER.r, PAL_UMBER.g, PAL_UMBER.b, alpha);
            batch.draw(whitePixel,
                    panelX - borderInner,
                    panelY - borderInner,
                    drawW + borderInner * 2f,
                    drawH + borderInner * 2f);

            // Crisp cream-gold corner rivets on the four corners of the frame
            float rivetSize = Math.max(2f, borderOuter);
            batch.setColor(FRAME_RIVET.r, FRAME_RIVET.g, FRAME_RIVET.b, alpha);
            batch.draw(whitePixel, frameX, frameY, rivetSize, rivetSize);
            batch.draw(whitePixel, frameX + frameW - rivetSize, frameY, rivetSize, rivetSize);
            batch.draw(whitePixel, frameX, frameY + frameH - rivetSize, rivetSize, rivetSize);
            batch.draw(whitePixel, frameX + frameW - rivetSize, frameY + frameH - rivetSize, rivetSize, rivetSize);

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

        // Readable warm footer prompt with subtle drop shadow
        String pauseLabel = GameSettings.getInstance().getKeybindName(GameSettings.Action.PAUSE);
        if (!pauseLabel.equals(cachedPauseKeyLabel)) {
            cachedPauseKeyLabel = pauseLabel;
            cachedFooterPrompt = "[SPACE] CONTINUE    [" + pauseLabel + "] SKIP";
        }
        float footerScale = Math.max(1f, Math.min(2f, screenW / 640f));
        float footerPulse = 0.85f + 0.15f * MathUtils.sin(animTime * 2.8f);
        float footerW = font.measureWidth(cachedFooterPrompt, footerScale);
        float footerX = (screenW - footerW) * 0.5f;
        float footerY = Math.max(18f, screenH * 0.055f);
        tempColor.set(FOOTER_BASE.r, FOOTER_BASE.g, FOOTER_BASE.b, FOOTER_BASE.a * footerPulse);
        tempShadow.set(TEXT_SHADOW.r, TEXT_SHADOW.g, TEXT_SHADOW.b, TEXT_SHADOW.a * 0.75f * footerPulse);
        font.drawWithShadow(batch, cachedFooterPrompt, footerX, footerY, footerScale, tempColor, tempShadow);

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

        // Crisp bright warm-ivory narration (#fff8e6) with 1px dark drop shadow
        tempColor.set(TEXT_IVORY.r, TEXT_IVORY.g, TEXT_IVORY.b, alpha);
        tempShadow.set(TEXT_SHADOW.r, TEXT_SHADOW.g, TEXT_SHADOW.b, TEXT_SHADOW.a * alpha);

        if (!visLine1.isEmpty()) {
            font.drawWithShadow(batch, visLine1, line1X, topBaselineY, textScale, tempColor, tempShadow);
        }
        if (!visLine2.isEmpty()) {
            font.drawWithShadow(batch, visLine2, line2X, topBaselineY - lineSpacing, textScale, tempColor, tempShadow);
        }

        // Subtle blinking continue caret once the current slide text has finished typing
        if (phase == Phase.SHOWING && revealedChars >= fullText.length()) {
            float blink = 0.50f + 0.50f * MathUtils.sin(animTime * 5.0f);
            String caret = "v";
            float caretScale = Math.max(1f, textScale - 1f);
            float caretX = (screenW - font.measureWidth(caret, caretScale)) * 0.5f;
            float caretY = topBaselineY - lineSpacing * 2.0f;
            tempColor.set(PAL_GOLD.r, PAL_GOLD.g, PAL_GOLD.b, alpha * blink);
            tempShadow.set(TEXT_SHADOW.r, TEXT_SHADOW.g, TEXT_SHADOW.b, TEXT_SHADOW.a * alpha * blink);
            font.drawWithShadow(batch, caret, caretX, caretY, caretScale, tempColor, tempShadow);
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

        ambientGlowTexture = buildAmbientGlowTexture();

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
        if (ambientGlowTexture != null) {
            ambientGlowTexture.dispose();
            ambientGlowTexture = null;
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
     * Generates a soft, warm amber-gold pixel-art radial ambient glow halo rendered behind
     * the centered illustration frame so the prologue screen feels luminous and inviting.
     */
    private static Texture buildAmbientGlowTexture() {
        int w = 96;
        int h = 54;
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        pm.setColor(0f, 0f, 0f, 0f);
        pm.fill();

        float cx = (w - 1) * 0.5f;
        float cy = (h - 1) * 0.5f;
        for (int y = 0; y < h; y++) {
            float ny = (y - cy) / cy;
            for (int x = 0; x < w; x++) {
                float nx = (x - cx) / cx;
                float dist = (float) Math.sqrt(nx * nx + ny * ny);
                if (dist >= 1.0f) {
                    continue;
                }
                float falloff = 1.0f - dist;
                float intensity = falloff * falloff;
                // Quantize into clean pixel-art luminance bands
                float bandAlpha = Math.round(intensity * 6f) / 6f * 0.34f;
                if (bandAlpha > 0.01f) {
                    float r = MathUtils.lerp(PAL_BRONZE.r, PAL_AMBER.r, falloff);
                    float g = MathUtils.lerp(PAL_BRONZE.g, PAL_AMBER.g, falloff);
                    float b = MathUtils.lerp(PAL_BRONZE.b, PAL_AMBER.b, falloff);
                    pm.setColor(r, g, b, bandAlpha);
                    pm.drawPixel(x, y);
                }
            }
        }
        return finalizePixmap(pm);
    }

    /**
     * Slide 1: "LONG AGO, AN ANCIENT RUIN SLEPT BENEATH THE EMERALD PEAKS."
     * Sunlit twilight mountain ridge with starry sky, ruined arch stones, and a glowing emerald-rimmed sinkhole.
     */
    private static Texture buildSlide1EmeraldPeaks() {
        Pixmap pm = new Pixmap(PANEL_W, PANEL_H, Pixmap.Format.RGBA8888);
        pm.setColor(PAL_UMBER);
        pm.fill();

        // Warm twilight horizon dithering band lifting the sky into copper-ochre glow
        for (int y = 16; y < 56; y++) {
            for (int x = 0; x < PANEL_W; x++) {
                if (y >= 42) {
                    pm.setColor(((x + y) % 2 == 0) ? PAL_BRONZE : PAL_BROWN);
                    pm.drawPixel(x, y);
                } else if (y >= 28 && ((x + y) % 2 == 0)) {
                    pm.setColor(PAL_BROWN);
                    pm.drawPixel(x, y);
                } else if (y < 28 && (x % 4 == 0 && y % 4 == 0)) {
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
                pm.setColor(PAL_GOLD);
                pm.drawPixel(s[0], s[1]);
            }
        }

        // Far mountain range silhouette (#5c3721 with bright sunlit western ridges)
        for (int x = 0; x < PANEL_W; x++) {
            int ridgeY = 48
                    - (int) (18 * Math.exp(-Math.pow((x - 32) / 22.0, 2)))
                    - (int) (24 * Math.exp(-Math.pow((x - 82) / 26.0, 2)))
                    - (int) (19 * Math.exp(-Math.pow((x - 132) / 24.0, 2)));
            ridgeY += ((x * 7) % 3) - 1;
            pm.setColor(PAL_BROWN);
            pm.fillRectangle(x, ridgeY, 1, PANEL_H - ridgeY);
            if (x < 32 || (x > 58 && x < 82) || (x > 110 && x < 132)) {
                pm.setColor(PAL_AMBER);
                pm.drawPixel(x, ridgeY);
                pm.setColor(PAL_BRONZE);
                pm.drawPixel(x, ridgeY + 1);
                pm.drawPixel(x, ridgeY + 2);
            } else {
                pm.setColor(PAL_BRONZE);
                pm.drawPixel(x, ridgeY);
            }
        }

        // Soft glowing light column rising from the mossy sinkhole at x=80
        for (int y = 20; y < 74; y++) {
            int halfSpread = 7 + (74 - y) / 4;
            for (int x = 80 - halfSpread; x <= 80 + halfSpread; x++) {
                int dist = Math.abs(x - 80);
                if (dist < halfSpread - 2 && ((x + y) % 3 == 0)) {
                    if (y > 54 && dist < 7 && ((x + y) % 6 == 0)) {
                        pm.setColor(dist < 4 ? PAL_AQUA_BRIGHT : PAL_EMERALD);
                    } else {
                        pm.setColor(dist < 6 ? PAL_GOLD : PAL_AMBER);
                    }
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
            pm.setColor(PAL_BROWN);
            pm.fillRectangle(x, fgY + 1, 1, 4);
            pm.setColor(PAL_BRONZE);
            pm.drawPixel(x, fgY);
            if (x % 3 == 0) {
                pm.setColor(PAL_AMBER);
                pm.drawPixel(x, fgY);
            }
            // Subtle emerald moss flecks near the sinkhole basin
            if (x >= 56 && x <= 104 && x % 7 == 0) {
                pm.setColor(PAL_EMERALD);
                pm.drawPixel(x, fgY + 1);
            }
        }

        // Ancient weathered ruin monoliths flanking the sinkhole
        drawRuinPillar(pm, 52, 54, 7, 18);
        drawRuinPillar(pm, 101, 52, 7, 20);

        // Glowing mossy sinkhole mouth (center ellipse) with luminous emerald-aqua rim
        pm.setColor(PAL_UMBER);
        pm.fillCircle(80, 77, 13);
        pm.setColor(PAL_EMERALD_DEEP);
        pm.fillCircle(80, 78, 9);
        for (int x = 67; x <= 93; x++) {
            int dy = (int) Math.sqrt(Math.max(0, 169 - (x - 80) * (x - 80)));
            pm.setColor(PAL_EMERALD);
            pm.drawPixel(x, 77 - dy / 2);
            if (x % 2 == 0) {
                pm.setColor(PAL_AQUA_BRIGHT);
                pm.drawPixel(x, 76 - dy / 2);
            }
        }
        pm.setColor(PAL_GOLD);
        for (int x = 72; x <= 88; x += 2) {
            pm.drawPixel(x, 70);
        }

        // Rising luminous spores (blended gold & emerald-aqua)
        int[][] motes = {{76, 62}, {83, 56}, {79, 48}, {86, 64}, {73, 53}, {81, 39}, {77, 32}, {84, 44}};
        for (int i = 0; i < motes.length; i++) {
            pm.setColor((i % 2 == 0) ? PAL_AQUA_BRIGHT : PAL_GOLD);
            pm.drawPixel(motes[i][0], motes[i][1]);
        }

        return finalizePixmap(pm);
    }

    private static void drawRuinPillar(Pixmap pm, int x, int y, int w, int h) {
        pm.setColor(PAL_BROWN);
        pm.fillRectangle(x, y, w, h);
        pm.setColor(PAL_BRONZE);
        pm.fillRectangle(x, y, 2, h);
        pm.fillRectangle(x - 1, y, w + 2, 2);
        pm.setColor(PAL_GOLD);
        pm.drawPixel(x, y);
        pm.drawPixel(x + 1, y);
        pm.setColor(PAL_UMBER);
        pm.drawLine(x + 2, y + 6, x + w - 1, y + 8);
        pm.drawLine(x + 1, y + 12, x + w - 2, y + 12);
    }

    /**
     * Slide 2: "TREMORS BEGAN TO ECHO FROM DEEP WITHIN THE HOLLOWS."
     * Explorer standing at the mossy cliff rim holding their gleaming pickaxe, peering into the glowing sinkhole.
     */
    private static Texture buildSlide2CliffTremors() {
        Pixmap pm = new Pixmap(PANEL_W, PANEL_H, Pixmap.Format.RGBA8888);
        pm.setColor(PAL_UMBER);
        pm.fill();

        // Warm atmospheric sky dithering so the upper half is luminous and readable
        for (int y = 0; y < 56; y++) {
            for (int x = 0; x < 130; x++) {
                if (y < 28 && ((x + y) % 2 == 0)) {
                    pm.setColor(PAL_BROWN);
                    pm.drawPixel(x, y);
                } else if (y >= 28 && ((x + y) % 3 == 0)) {
                    pm.setColor(PAL_BROWN);
                    pm.drawPixel(x, y);
                }
            }
        }

        // Distant cavern wall on the far right
        for (int y = 0; y < PANEL_H; y++) {
            int wallX = 132 - (int) (8 * Math.sin(y * 0.08));
            pm.setColor(PAL_BROWN);
            pm.fillRectangle(wallX, y, PANEL_W - wallX, 1);
            pm.setColor(PAL_BRONZE);
            pm.drawPixel(wallX, y);
            pm.drawPixel(wallX + 1, y);
            if (y < 48) {
                pm.setColor(PAL_AMBER);
                pm.drawPixel(wallX, y);
            }
        }

        // Trembling cavern hollow on the right half with deep emerald-aqua cavern aura
        pm.setColor(PAL_UMBER);
        pm.fillRectangle(80, 48, 52, PANEL_H - 48);
        for (int y = 48; y < PANEL_H; y++) {
            for (int x = 82; x < 128; x++) {
                int dx = x - 104;
                int dy = y - 82;
                int distSq = dx * dx + dy * dy;
                if (distSq < 580 && ((x + y) % 2 == 0)) {
                    pm.setColor(distSq < 220 ? PAL_EMERALD : PAL_EMERALD_DEEP);
                    pm.drawPixel(x, y);
                }
            }
        }

        // Echoing tremor waves rising from the hollow (harmonized emerald-aqua & sunlit gold)
        for (int r = 14; r <= 44; r += 10) {
            pm.setColor(r == 14 ? PAL_AQUA_BRIGHT : (r == 24 ? PAL_EMERALD : (r == 34 ? PAL_GOLD : PAL_AMBER)));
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
            if (x > 60 && x % 5 == 0) {
                pm.setColor(PAL_EMERALD);
                pm.drawPixel(x, topY + 1);
            }
        }
        // Jagged cliff overhang drop-off
        for (int y = 58; y < PANEL_H; y++) {
            int edgeX = 83 - ((y - 58) / 4) + ((y * 5) % 3);
            pm.setColor(PAL_UMBER);
            pm.fillRectangle(edgeX, y, 86 - edgeX, 1);
            pm.setColor(PAL_BRONZE);
            pm.drawPixel(edgeX - 1, y);
        }

        // Hanging vines from the cliff rim & upper right wall
        drawVine(pm, 82, 58, 18);
        drawVine(pm, 77, 62, 12);
        drawVine(pm, 126, 6, 28);
        drawVine(pm, 132, 10, 20);

        // Explorer standing on the rim (x=56, feet at y=52), peering right
        drawStandingExplorerWithPickaxe(pm, 56, 52);

        // Rising tremor pebbles & luminous motes
        pm.setColor(PAL_AQUA_BRIGHT);
        pm.drawPixel(94, 46);
        pm.drawPixel(115, 52);
        pm.setColor(PAL_GOLD);
        pm.drawPixel(108, 34);
        pm.drawPixel(88, 38);
        pm.setColor(PAL_EMERALD);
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
        pm.setColor(PAL_GOLD);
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
        // Diamond pickaxe curved head gleaming in emerald-aqua & bright aqua glint
        pm.setColor(PAL_EMERALD);
        pm.drawLine(cx + 9, feetY - 23, cx + 15, feetY - 17);
        pm.drawPixel(cx + 8, feetY - 22);
        pm.drawPixel(cx + 16, feetY - 16);
        pm.setColor(PAL_AQUA_BRIGHT);
        pm.drawPixel(cx + 11, feetY - 21);
        pm.drawPixel(cx + 12, feetY - 20);
        pm.drawPixel(cx + 13, feetY - 19);
        pm.setColor(PAL_GOLD);
        pm.drawPixel(cx + 12, feetY - 22);
    }

    /**
     * Slide 3: "ONE MISSTEP ON THE CRUMBLING LEDGE..."
     * Cracked cliff edge breaking apart, tumbling rocks and the diamond pickaxe slipping into the glowing abyss.
     */
    private static Texture buildSlide3CrumblingLedge() {
        Pixmap pm = new Pixmap(PANEL_W, PANEL_H, Pixmap.Format.RGBA8888);
        pm.setColor(PAL_UMBER);
        pm.fill();

        // Warm sunlit shaft from top-left and faint emerald cavern glow rising from lower-right
        for (int y = 0; y < PANEL_H; y++) {
            for (int x = 0; x < PANEL_W; x++) {
                if (x + y < 95 && ((x + y) % 2 == 0)) {
                    pm.setColor(x + y < 52 ? PAL_BRONZE : PAL_BROWN);
                    pm.drawPixel(x, y);
                } else if (x > 90 && y > 46 && ((x + y) % 3 == 0)) {
                    pm.setColor(PAL_EMERALD_DEEP);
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
        pm.setColor(PAL_AMBER);
        pm.drawLine(104, 12, 104, 22);

        // Tumbling explorer mid-fall (x=76, y=38), arms reaching back toward the ledge
        int ex = 76;
        int ey = 38;
        // Billowing cloak upward
        pm.setColor(PAL_BRONZE);
        pm.fillRectangle(ex - 6, ey - 8, 12, 10);
        pm.setColor(PAL_AMBER);
        pm.fillRectangle(ex - 5, ey - 10, 7, 4);
        pm.setColor(PAL_GOLD);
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

        // Diamond pickaxe slipping & spinning away into the abyss on the right (x=114, y=54)
        int px = 114;
        int py = 54;
        // Spin trail arc
        pm.setColor(PAL_AMBER);
        pm.drawLine(px - 10, py - 10, px - 5, py - 6);
        pm.setColor(PAL_EMERALD);
        pm.drawLine(px + 6, py - 8, px + 10, py - 3);
        // Handle
        pm.setColor(PAL_AMBER);
        pm.drawLine(px - 6, py + 6, px + 6, py - 6);
        // Gleaming diamond pickaxe head (emerald-aqua + bright aqua-mint starburst)
        pm.setColor(PAL_EMERALD);
        pm.drawLine(px + 1, py - 9, px + 9, py - 1);
        pm.drawPixel(px, py - 8);
        pm.drawPixel(px + 10, py);
        pm.setColor(PAL_AQUA_BRIGHT);
        pm.drawLine(px + 3, py - 8, px + 8, py - 3);
        // Starburst glint on pickaxe
        pm.setColor(PAL_GOLD);
        pm.drawPixel(px + 6, py - 6);
        pm.setColor(PAL_AQUA_BRIGHT);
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
        pm.setColor(PAL_GOLD);
        pm.drawPixel(x + 1, y);
        pm.drawPixel(x + 2, y);
        pm.setColor(PAL_UMBER);
        pm.fillRectangle(x + 2, y + h - 2, w - 2, 2);
    }

    /**
     * Slide 4: "...AND THE CAVERN SWALLOWED THEM WHOLE."
     * Tall 160x180 vertical cavern-shaft illustration that slowly pans downward past glowing emerald crystals.
     */
    private static Texture buildSlide4CavernShaftPan() {
        Pixmap pm = new Pixmap(PANEL_W, PAN_PANEL_H, Pixmap.Format.RGBA8888);
        pm.setColor(PAL_UMBER);
        pm.fill();

        // Top sunlit sinkhole opening & luminous shaft light beam reaching deep down the chasm
        for (int y = 0; y < 168; y++) {
            int halfW = Math.max(6, 26 - y / 8);
            for (int x = 80 - halfW; x <= 80 + halfW; x++) {
                int d = Math.abs(x - 80);
                if (y < 26) {
                    pm.setColor(d < halfW - 6 ? PAL_GOLD : PAL_AMBER);
                    pm.drawPixel(x, y);
                } else if (y < 76 && ((x + y) % 2 == 0)) {
                    pm.setColor(d < halfW / 2 ? PAL_AMBER : PAL_BRONZE);
                    pm.drawPixel(x, y);
                } else if (y < 130 && ((x + y) % 3 == 0) && d < halfW) {
                    pm.setColor(d < halfW / 2 ? PAL_BRONZE : PAL_BROWN);
                    pm.drawPixel(x, y);
                } else if (((x + y) % 4 == 0) && d < halfW) {
                    pm.setColor(PAL_EMERALD_DEEP);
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
            pm.fillRectangle(Math.max(0, leftW - 10), y, 10, 1);
            pm.setColor(PAL_BRONZE);
            pm.drawPixel(leftW - 1, y);
            pm.drawPixel(leftW - 2, y);
            if (y < 70) {
                pm.setColor(PAL_AMBER);
                pm.drawPixel(leftW - 1, y);
            }

            // Right wall
            int rx = PANEL_W - rightW;
            pm.setColor(PAL_UMBER);
            pm.fillRectangle(rx, y, rightW, 1);
            pm.setColor(PAL_BROWN);
            pm.fillRectangle(rx, y, 10, 1);
            pm.setColor(PAL_BRONZE);
            pm.drawPixel(rx, y);
            pm.drawPixel(rx + 1, y);
            if (y < 70) {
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

        // Glowing emerald-aqua cavern crystals illuminating the shaft (y = 76..172)
        drawCrystalCluster(pm, 118, 82, false);
        drawCrystalCluster(pm, 38, 108, true);
        drawCrystalCluster(pm, 122, 124, false);
        drawCrystalCluster(pm, 26, 156, true);
        drawCrystalCluster(pm, 132, 162, false);

        // Tiny falling silhouette & luminous pebbles in the shaft
        pm.setColor(PAL_AMBER);
        pm.fillRectangle(78, 86, 4, 5);
        pm.setColor(PAL_GOLD);
        pm.drawPixel(79, 87);
        pm.drawPixel(72, 74);
        pm.drawPixel(87, 96);
        pm.setColor(PAL_AQUA_BRIGHT);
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
                    pm.setColor(i % 10 == 2 ? PAL_EMERALD : PAL_BRONZE);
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
        // Soft luminous emerald-aqua dithered aura
        for (int dy = -9; dy <= 9; dy++) {
            for (int dx = -9; dx <= 9; dx++) {
                int distSq = dx * dx + dy * dy;
                if (distSq <= 81 && ((dx + dy) & 1) == 0) {
                    int px = cx + dx;
                    int py = cy + dy;
                    if (px >= 0 && px < pm.getWidth() && py >= 0 && py < pm.getHeight()) {
                        pm.setColor(distSq <= 25 ? PAL_EMERALD : PAL_EMERALD_DEEP);
                        pm.drawPixel(px, py);
                    }
                }
            }
        }
        // Main glowing crystal shards
        pm.setColor(PAL_EMERALD);
        pm.drawLine(cx, cy, cx + dir * 7, cy - 4);
        pm.drawLine(cx, cy + 1, cx + dir * 7, cy - 3);
        pm.drawLine(cx, cy + 2, cx + dir * 6, cy + 4);
        // Bright aqua-mint & sunlit specular tips
        pm.setColor(PAL_AQUA_BRIGHT);
        pm.drawPixel(cx + dir * 7, cy - 4);
        pm.drawPixel(cx + dir * 6, cy - 3);
        pm.drawPixel(cx + dir * 6, cy + 4);
        pm.setColor(PAL_GOLD);
        pm.drawPixel(cx + dir * 4, cy - 1);
    }

    /**
     * Slide 5: "WITH THEIR PICKAXE LOST BELOW, ONLY ONE WAY REMAINS."
     * Shimmering reflective cenote lake with ripples, explorer on the rocky bank, and glowing Lush Cave tunnel ahead.
     */
    private static Texture buildSlide5CenoteLake() {
        Pixmap pm = new Pixmap(PANEL_W, PANEL_H, Pixmap.Format.RGBA8888);
        pm.setColor(PAL_UMBER);
        pm.fill();

        // Warm cavern backdrop dithering so the chamber feels airy and bright
        for (int y = 14; y < 58; y++) {
            for (int x = 0; x < PANEL_W; x++) {
                if ((x + y) % 3 == 0) {
                    pm.setColor(PAL_BROWN);
                    pm.drawPixel(x, y);
                }
            }
        }

        // Radiant overhead light shaft falling onto the cenote lake
        for (int y = 0; y < 60; y++) {
            int halfW = 12 + y / 4;
            for (int x = 80 - halfW; x <= 80 + halfW; x++) {
                int d = Math.abs(x - 80);
                if (d < halfW && ((x + y) % 2 == 0)) {
                    if (d < halfW / 3) {
                        pm.setColor(PAL_GOLD);
                    } else if (d < (halfW * 2) / 3) {
                        pm.setColor(PAL_AMBER);
                    } else {
                        pm.setColor(PAL_BRONZE);
                    }
                    pm.drawPixel(x, y);
                }
            }
        }

        // Vaulted cavern ceiling & stalactites
        for (int x = 0; x < PANEL_W; x++) {
            int ceilH = 14 + (int) (10 * Math.pow((x - 80) / 80.0, 2)) + ((x * 5) % 3);
            pm.setColor(PAL_UMBER);
            pm.fillRectangle(x, 0, 1, ceilH);
            pm.setColor(PAL_BROWN);
            pm.drawPixel(x, ceilH);
            pm.setColor(PAL_BRONZE);
            pm.drawPixel(x, ceilH + 1);
        }
        drawStalactite(pm, 24, 16, 5, 13);
        drawStalactite(pm, 52, 13, 4, 10);
        drawStalactite(pm, 110, 14, 4, 11);
        drawStalactite(pm, 136, 17, 6, 14);
        drawVine(pm, 38, 14, 18);
        drawVine(pm, 122, 15, 22);

        // Shimmering reflective cenote lake water (y = 58..89) with deep emerald-aqua reflection
        pm.setColor(PAL_UMBER);
        pm.fillRectangle(0, 58, PANEL_W, PANEL_H - 58);
        for (int y = 58; y < PANEL_H; y++) {
            for (int x = 0; x < PANEL_W; x++) {
                if ((x + y) % 2 == 0) {
                    pm.setColor(PAL_EMERALD_DEEP);
                    pm.drawPixel(x, y);
                }
            }
            int rippleSpread = 20 + (y - 58);
            for (int x = 80 - rippleSpread; x <= 80 + rippleSpread; x++) {
                if (x >= 0 && x < PANEL_W && (y % 2 == 0)) {
                    int d = Math.abs(x - 80);
                    if (d < 9 && (y % 4 == 0)) {
                        pm.setColor(PAL_AQUA_BRIGHT);
                        pm.drawPixel(x, y);
                    } else if (d < 16 && ((x + y) % 3 == 0)) {
                        pm.setColor(PAL_GOLD);
                        pm.drawPixel(x, y);
                    } else if (d < rippleSpread - 4 && ((x + y * 3) % 4 == 0)) {
                        pm.setColor(PAL_EMERALD);
                        pm.drawPixel(x, y);
                    } else if ((x + y) % 5 == 0) {
                        pm.setColor(PAL_AMBER);
                        pm.drawPixel(x, y);
                    }
                }
            }
        }

        // Concentric calm water ripples gleaming across the cenote
        for (int r = 10; r <= 30; r += 10) {
            pm.setColor(r == 10 ? PAL_AQUA_BRIGHT : (r == 20 ? PAL_GOLD : PAL_EMERALD));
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
        pm.setColor(PAL_GOLD);
        pm.drawPixel(ex - 1, ey - 16);
        pm.drawPixel(ex, ey - 16);
        pm.drawPixel(ex + 2, ey - 14);

        // Right shore & warmly lit cavern tunnel archway ahead (the only way forward into Lush Caves)
        for (int x = 114; x < PANEL_W; x++) {
            int bankY = 56 - Math.min(8, (x - 114) / 2);
            pm.setColor(PAL_BROWN);
            pm.fillRectangle(x, bankY, 1, PANEL_H - bankY);
            pm.setColor(PAL_BRONZE);
            pm.fillRectangle(x, bankY, 1, 2);
            pm.setColor(PAL_AMBER);
            pm.drawPixel(x, bankY);
        }
        // Cavern tunnel entrance archway on right with welcoming emerald-aqua beckoning glow
        pm.setColor(PAL_UMBER);
        pm.fillRectangle(132, 34, 18, 18);
        pm.fillCircle(141, 34, 9);
        pm.setColor(PAL_EMERALD_DEEP);
        pm.fillCircle(141, 39, 6);
        pm.setColor(PAL_AMBER);
        pm.drawCircle(141, 34, 9);
        pm.setColor(PAL_GOLD);
        pm.drawPixel(141, 25);
        pm.setColor(PAL_EMERALD);
        pm.drawPixel(141, 38);
        pm.drawPixel(139, 41);
        pm.drawPixel(143, 41);
        pm.setColor(PAL_AQUA_BRIGHT);
        pm.drawPixel(141, 40);
        pm.drawPixel(140, 42);
        pm.drawPixel(142, 42);

        return finalizePixmap(pm);
    }
}
