package com.Ruinfall.frontend.visuals;

import com.Ruinfall.frontend.systems.GameSettings;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;

/**
 * Dramatic ~2.65-second Abyssal Descent transition from Stage 1 (Lush Caves)
 * to Stage 2 (Crystal Cavern / Fake Dragon).
 *
 * <p>Phases:
 * <ul>
 *   <li>Phase 1 (0.00s - 0.55s): Dark-emerald curtain fade out over Stage 1.</li>
 *   <li>Phase 2 (0.55s - 2.05s): Abyssal descent vertical streaks, emerald-to-cyan-to-amber
 *       drifting particles, and crisp pixel-art Stage 2 title card. Fires {@code onMidpointSwap}
 *       once at {@code t >= 1.35s} (or immediately on skip).</li>
 *   <li>Phase 3 (2.05s - 2.65s): Smooth curtain lift revealing the loaded Stage 2 arena.</li>
 * </ul>
 *
 * <p>100% programmatic {@link Pixmap} pixel art with {@link Texture.TextureFilter#Nearest}
 * filtering. Fully headless-safe when {@code Gdx.graphics == null}.
 */
public class StageTransitionRenderer {

    public static final float FADE_OUT_END = 0.55f;
    public static final float MIDPOINT_SWAP_TIME = 1.35f;
    public static final float HOLD_END = 2.05f;
    public static final float TOTAL_DURATION = 2.65f;

    private static final int BACKDROP_W = 160;
    private static final int BACKDROP_H = 90;
    private static final int STREAK_COUNT = 28;
    private static final int PARTICLE_COUNT = 44;

    private static final String SUBTITLE_TEXT = "DESCENDING INTO THE ABYSS...";
    private static final String TITLE_TEXT = "STAGE 2: CRYSTAL CAVERN";
    private String cachedPauseKeyLabel = null;
    private String cachedFooterText = "[SPACE / P] SKIP";

    private static final Color CURTAIN_EMERALD = new Color(0.035f, 0.085f, 0.082f, 1f);
    private static final Color CURTAIN_ABYSS   = new Color(0.045f, 0.065f, 0.115f, 1f);
    private static final Color SUBTITLE_COLOR  = new Color(0.46f, 0.96f, 0.84f, 1f);
    private static final Color TITLE_COLOR     = new Color(0.98f, 0.94f, 0.80f, 1f);
    private static final Color FOOTER_COLOR    = new Color(0.72f, 0.86f, 0.90f, 0.88f);
    private static final Color TEXT_OUTLINE    = new Color(0.04f, 0.06f, 0.09f, 0.95f);

    private boolean active = false;
    private boolean swapped = false;
    private float elapsed = 0f;
    private Runnable onMidpointSwap;

    // Lazily created GL resources (never touched in headless mode)
    private boolean visualsLoaded = false;
    private Texture descentBackdropTex;
    private Texture whitePixel;
    private PixelArtFont font;

    private final Matrix4 screenProjection = new Matrix4();
    private final Color tempColor = new Color();
    private final Color tempOutline = new Color();

    /**
     * Starts the Stage 1 -> Stage 2 descent transition.
     *
     * @param onMidpointSwap callback invoked once behind the opaque curtain at {@code t >= 1.35s}
     *                       (or immediately if skipped) to load Stage 2.
     */
    public void start(Runnable onMidpointSwap) {
        this.onMidpointSwap = onMidpointSwap;
        this.elapsed = 0f;
        this.swapped = false;
        this.active = true;
    }

    /**
     * Advances the transition timer.
     *
     * @param dt          frame delta in seconds
     * @param skipPressed true if the player pressed SPACE / ESC / ENTER to skip
     * @return {@code true} when the transition has finished (or was skipped)
     */
    public boolean update(float dt, boolean skipPressed) {
        if (!active) {
            return true;
        }
        if (skipPressed) {
            triggerMidpointSwapIfNeeded();
            elapsed = TOTAL_DURATION;
            active = false;
            return true;
        }

        float clampedDt = Math.max(0f, Math.min(dt, 0.25f));
        elapsed += clampedDt;

        if (!swapped && elapsed >= MIDPOINT_SWAP_TIME) {
            triggerMidpointSwapIfNeeded();
        }

        if (elapsed >= TOTAL_DURATION) {
            triggerMidpointSwapIfNeeded();
            elapsed = TOTAL_DURATION;
            active = false;
            return true;
        }
        return false;
    }

    private void triggerMidpointSwapIfNeeded() {
        if (swapped) {
            return;
        }
        swapped = true;
        Runnable cb = onMidpointSwap;
        onMidpointSwap = null;
        if (cb != null) {
            cb.run();
        }
    }

    public boolean isActive() {
        return active;
    }

    public boolean hasSwapped() {
        return swapped;
    }

    /**
     * Returns how much of the underlying Stage 2 world is revealed (0 = fully hidden by curtain,
     * ramping 0 -> 1 during Phase 3 fade-in, 1 when inactive).
     */
    public float getRevealAlpha() {
        if (!active) {
            return 1.0f;
        }
        if (elapsed < HOLD_END) {
            return 0.0f;
        }
        float p = MathUtils.clamp((elapsed - HOLD_END) / (TOTAL_DURATION - HOLD_END), 0f, 1f);
        return smoothstep(p);
    }

    /**
     * Returns the current curtain opacity (0 -> 1 during Phase 1, 1 during Phase 2, 1 -> 0 during Phase 3).
     */
    private float getCurtainAlpha() {
        if (!active) {
            return 0.0f;
        }
        if (elapsed < FADE_OUT_END) {
            return smoothstep(MathUtils.clamp(elapsed / FADE_OUT_END, 0f, 1f));
        }
        if (elapsed <= HOLD_END) {
            return 1.0f;
        }
        return 1.0f - getRevealAlpha();
    }

    /**
     * Returns the opacity of the descent visuals and title card (peaks in Phase 2).
     */
    private float getCardAlpha() {
        if (!active) {
            return 0.0f;
        }
        if (elapsed < FADE_OUT_END) {
            float p = MathUtils.clamp((elapsed - 0.25f) / (FADE_OUT_END - 0.25f), 0f, 1f);
            return smoothstep(p);
        }
        if (elapsed <= HOLD_END) {
            return 1.0f;
        }
        float p = MathUtils.clamp((elapsed - HOLD_END) / (TOTAL_DURATION - HOLD_END), 0f, 1f);
        return 1.0f - smoothstep(MathUtils.clamp(p * 1.35f, 0f, 1f));
    }

    public void render(SpriteBatch batch, int screenW, int screenH) {
        if (!active || batch == null || screenW <= 0 || screenH <= 0 || Gdx.graphics == null) {
            return;
        }
        ensureVisualsLoaded();
        if (!visualsLoaded) {
            return;
        }

        float curtainAlpha = getCurtainAlpha();
        float cardAlpha = getCardAlpha();
        float descentProgress = MathUtils.clamp(elapsed / TOTAL_DURATION, 0f, 1f);

        screenProjection.setToOrtho2D(0, 0, screenW, screenH);
        batch.setProjectionMatrix(screenProjection);
        batch.begin();

        // 1. Curtain fill transitioning from deep emerald to abyssal indigo
        tempColor.set(CURTAIN_EMERALD).lerp(CURTAIN_ABYSS, descentProgress);
        tempColor.a = curtainAlpha;
        batch.setColor(tempColor);
        batch.draw(whitePixel, 0, 0, screenW, screenH);

        // 2. Programmatic pixel-art cavern descent backdrop & rushing streaks
        if (cardAlpha > 0.01f) {
            batch.setColor(1f, 1f, 1f, cardAlpha * 0.92f);
            batch.draw(descentBackdropTex, 0, 0, screenW, screenH);

            renderDescentStreaks(batch, screenW, screenH, cardAlpha, descentProgress);
            renderDriftingParticles(batch, screenW, screenH, cardAlpha, descentProgress);
            renderTitleCard(batch, screenW, screenH, cardAlpha);
        }

        batch.setColor(Color.WHITE);
        batch.end();
    }

    private void renderDescentStreaks(SpriteBatch batch, int screenW, int screenH,
                                      float alpha, float descentProgress) {
        int pxScale = Math.max(2, Math.min(screenW / 320, screenH / 180));
        for (int i = 0; i < STREAK_COUNT; i++) {
            float seed = hash01(i * 19 + 7);
            float x = Math.round(seed * screenW);
            float speed = (280f + hash01(i * 31 + 3) * 420f) * (screenH / 720f);
            float streakH = (18f + hash01(i * 13 + 11) * 44f) * pxScale;
            float streakW = (i % 4 == 0 ? 2 : 1) * pxScale;
            float y = ((hash01(i * 41 + 5) * (screenH + streakH) + elapsed * speed) % (screenH + streakH)) - streakH;

            // Blend from Lush Caves emerald mist -> Crystal Cavern cyan -> volcanic amber
            float zone = MathUtils.clamp(descentProgress * 1.15f + (1f - y / Math.max(1f, screenH)) * 0.35f, 0f, 1f);
            if (zone < 0.55f) {
                tempColor.set(0.24f, 0.88f, 0.72f, alpha * 0.28f)
                        .lerp(0.32f, 0.86f, 0.98f, alpha * 0.34f, zone / 0.55f);
            } else {
                tempColor.set(0.32f, 0.86f, 0.98f, alpha * 0.34f)
                        .lerp(0.98f, 0.56f, 0.22f, alpha * 0.36f, (zone - 0.55f) / 0.45f);
            }
            batch.setColor(tempColor);
            batch.draw(whitePixel, x, Math.round(y), streakW, Math.round(streakH));
        }
    }

    private void renderDriftingParticles(SpriteBatch batch, int screenW, int screenH,
                                         float alpha, float descentProgress) {
        int pxScale = Math.max(2, Math.min(screenW / 320, screenH / 180));
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            float baseX = hash01(i * 23 + 17) * screenW;
            float sway = MathUtils.sin(elapsed * (2.0f + (i % 5) * 0.6f) + i) * 14f * pxScale;
            float speed = (120f + hash01(i * 37 + 9) * 240f) * (screenH / 720f);
            float size = ((i % 3 == 0) ? 2 : 1) * pxScale;
            float y = ((hash01(i * 53 + 2) * screenH + elapsed * speed) % (screenH + size * 2f)) - size;
            float x = Math.round(baseX + sway);

            int kind = i % 3;
            if (kind == 0) {
                // Lush emerald mist mote (stronger early)
                tempColor.set(0.40f, 0.96f, 0.76f, alpha * (0.65f - 0.25f * descentProgress));
            } else if (kind == 1) {
                // Luminous crystal-cyan shard
                tempColor.set(0.45f, 0.94f, 1.0f, alpha * 0.78f);
            } else {
                // Volcanic amber ember (stronger deeper)
                tempColor.set(1.0f, 0.62f, 0.24f, alpha * (0.35f + 0.55f * descentProgress));
            }
            batch.setColor(tempColor);
            batch.draw(whitePixel, x, Math.round(y), size, size);
        }
    }

    private void renderTitleCard(SpriteBatch batch, int screenW, int screenH, float alpha) {
        float uiScale = Math.max(2f, Math.min(4f, (float) Math.floor(Math.min(screenW / 320f, screenH / 180f))));
        float cardW = Math.min(screenW - 48f, Math.max(460f, 220f * uiScale));
        float cardH = Math.max(156f, 72f * uiScale);
        float cardX = Math.round((screenW - cardW) * 0.5f);
        float cardY = Math.round((screenH - cardH) * 0.5f);

        // Crisp 9-patch pixel-art panel frame
        batch.setColor(1f, 1f, 1f, alpha);
        if (MenuPixelTextures.panelTex != null) {
            MenuPixelTextures.drawNinePatch(batch, MenuPixelTextures.panelTex,
                    cardX, cardY, cardW, cardH, 8, uiScale);
        } else {
            batch.setColor(0.08f, 0.13f, 0.18f, alpha * 0.95f);
            batch.draw(whitePixel, cardX, cardY, cardW, cardH);
        }

        // Stage 2 crystal/dragon crest icon centered near top of card
        float iconSize = 16f * uiScale;
        if (MenuPixelTextures.stage2Icon != null) {
            float iconX = Math.round(cardX + (cardW - iconSize) * 0.5f);
            float iconY = Math.round(cardY + cardH - iconSize - 10f * uiScale);
            batch.setColor(1f, 1f, 1f, alpha);
            batch.draw(MenuPixelTextures.stage2Icon, iconX, iconY, iconSize, iconSize);
        }

        // Subtitle: "DESCENDING INTO THE ABYSS..."
        float subScale = Math.max(1.5f, uiScale * 0.72f);
        float subW = font.measureWidth(SUBTITLE_TEXT, subScale);
        float subX = cardX + (cardW - subW) * 0.5f;
        float subY = cardY + cardH * 0.44f;
        tempColor.set(SUBTITLE_COLOR).mul(1f, 1f, 1f, alpha);
        tempOutline.set(TEXT_OUTLINE).mul(1f, 1f, 1f, alpha);
        font.drawOutlined(batch, SUBTITLE_TEXT, subX, subY, subScale, tempColor, tempOutline);

        // Main title: "STAGE 2: CRYSTAL CAVERN"
        float titleScale = Math.max(2f, uiScale * 0.95f);
        float titleW = font.measureWidth(TITLE_TEXT, titleScale);
        float titleX = cardX + (cardW - titleW) * 0.5f;
        float titleY = cardY + cardH * 0.22f;
        tempColor.set(TITLE_COLOR).mul(1f, 1f, 1f, alpha);
        font.drawOutlined(batch, TITLE_TEXT, titleX, titleY, titleScale, tempColor, tempOutline);

        // Subtle footer prompt below the card
        String pauseLabel = GameSettings.getInstance().getKeybindName(GameSettings.Action.PAUSE);
        if (!pauseLabel.equals(cachedPauseKeyLabel)) {
            cachedPauseKeyLabel = pauseLabel;
            cachedFooterText = "[SPACE / " + pauseLabel + "] SKIP";
        }
        float footerScale = Math.max(1.5f, uiScale * 0.58f);
        float footerW = font.measureWidth(cachedFooterText, footerScale);
        float footerX = (screenW - footerW) * 0.5f;
        float footerY = Math.max(20f, cardY - 14f * uiScale);
        float pulse = 0.72f + 0.28f * MathUtils.sin(elapsed * 5.0f);
        tempColor.set(FOOTER_COLOR).mul(1f, 1f, 1f, alpha * pulse);
        font.drawWithShadow(batch, cachedFooterText, footerX, footerY, footerScale, tempColor, tempOutline);
    }

    private void ensureVisualsLoaded() {
        if (visualsLoaded || Gdx.graphics == null) {
            return;
        }
        MenuPixelTextures.ensureLoaded();
        whitePixel = buildWhitePixel();
        descentBackdropTex = buildDescentBackdropTexture();
        font = new PixelArtFont();
        visualsLoaded = true;
    }

    private Texture buildWhitePixel() {
        Pixmap pm = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pm.setColor(Color.WHITE);
        pm.drawPixel(0, 0);
        Texture tex = new Texture(pm);
        tex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        pm.dispose();
        return tex;
    }

    /**
     * Generates a 160x90 pixel-art cavern shaft backdrop transitioning from
     * Lush Caves emerald-teal mist at the top -> crystal-cyan depths -> volcanic amber glow below.
     */
    private Texture buildDescentBackdropTexture() {
        Pixmap pm = new Pixmap(BACKDROP_W, BACKDROP_H, Pixmap.Format.RGBA8888);
        Color rowCol = new Color();
        Color topMist = new Color(0.06f, 0.20f, 0.18f, 1f);
        Color midCrystal = new Color(0.05f, 0.13f, 0.22f, 1f);
        Color botVolcanic = new Color(0.18f, 0.08f, 0.09f, 1f);

        for (int y = 0; y < BACKDROP_H; y++) {
            float t = y / (float) (BACKDROP_H - 1);
            if (t < 0.55f) {
                rowCol.set(topMist).lerp(midCrystal, t / 0.55f);
            } else {
                rowCol.set(midCrystal).lerp(botVolcanic, (t - 0.55f) / 0.45f);
            }
            for (int x = 0; x < BACKDROP_W; x++) {
                // Darken cavern walls on the left/right edges for a deep abyssal shaft silhouette
                float edgeDist = Math.min(x, BACKDROP_W - 1 - x) / (BACKDROP_W * 0.24f);
                float wallFactor = MathUtils.clamp(edgeDist, 0f, 1f);
                float dither = (((x + y) & 1) == 0 ? 0.02f : -0.02f);
                float r = MathUtils.clamp(rowCol.r * (0.45f + 0.55f * wallFactor) + dither, 0f, 1f);
                float g = MathUtils.clamp(rowCol.g * (0.45f + 0.55f * wallFactor) + dither, 0f, 1f);
                float b = MathUtils.clamp(rowCol.b * (0.45f + 0.55f * wallFactor) + dither, 0f, 1f);
                pm.setColor(r, g, b, 1f);
                pm.drawPixel(x, y);
            }
        }

        // Subtle pixel-art rock ribs along left and right cavern walls
        pm.setColor(0.03f, 0.05f, 0.08f, 1f);
        for (int y = 0; y < BACKDROP_H; y++) {
            int leftW = 10 + (int) (Math.sin(y * 0.22) * 4 + Math.cos(y * 0.51) * 2);
            int rightW = 10 + (int) (Math.cos(y * 0.19) * 4 + Math.sin(y * 0.47) * 2);
            pm.fillRectangle(0, y, Math.max(4, leftW), 1);
            pm.fillRectangle(BACKDROP_W - Math.max(4, rightW), y, Math.max(4, rightW), 1);
        }

        Texture tex = new Texture(pm);
        tex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        pm.dispose();
        return tex;
    }

    private static float smoothstep(float t) {
        return t * t * (3f - 2f * t);
    }

    private static float hash01(int n) {
        int x = n;
        x ^= (x << 13);
        x ^= (x >>> 17);
        x ^= (x << 5);
        return (x & 0x7fffffff) / (float) 0x7fffffff;
    }

    public void dispose() {
        if (descentBackdropTex != null) {
            descentBackdropTex.dispose();
            descentBackdropTex = null;
        }
        if (whitePixel != null) {
            whitePixel.dispose();
            whitePixel = null;
        }
        if (font != null) {
            font.dispose();
            font = null;
        }
        visualsLoaded = false;
    }
}
