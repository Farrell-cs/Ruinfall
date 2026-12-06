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
 * 4-phase cinematic stage-entry & Zelda-style boss-reveal sequencer.
 *
 * <p>Phases:
 * <ol>
 *   <li>{@link Phase#ROOF_DROP}: Player drops from {@code spawnY + 12f} while input is locked,
 *       ending on ground contact or after {@value #ROOF_DROP_MAX_DURATION}s (fires {@code onImpact}).</li>
 *   <li>{@link Phase#IMPACT_RECOVER}: Holds landing recovery pose for {@value #IMPACT_RECOVER_DURATION}s,
 *       then transitions to {@link Phase#BOSS_REVEAL} (if enabled) or {@link Phase#HAND_OFF}.</li>
 *   <li>{@link Phase#BOSS_REVEAL}: Slides cinematic letterbox bars in (~11% screen height each),
 *       pans camera to the boss via {@link CameraFollow#focusOnPoint(float, float, float)}, and
 *       displays a Zelda-style centered pixel-art title card with ornamental rule.</li>
 *   <li>{@link Phase#HAND_OFF}: Slides letterbox bars out over {@value #HAND_OFF_DURATION}s,
 *       clears camera focus, fires {@code onComplete}, and returns to {@link Phase#IDLE}.</li>
 * </ol>
 *
 * <p>100% programmatic pixel-art rendering via {@link SpriteBatch} and {@link PixelArtFont}.
 * Fully headless-safe when {@code Gdx.graphics == null}.
 */
public class StageIntroSequencer {

    public enum Phase {
        IDLE,
        ROOF_DROP,
        IMPACT_RECOVER,
        BOSS_REVEAL,
        HAND_OFF
    }

    public static final float ROOF_DROP_HEIGHT_OFFSET = 12.0f;
    public static final float ROOF_DROP_MAX_DURATION = 0.85f;
    public static final float IMPACT_RECOVER_DURATION = 0.55f;
    public static final float HAND_OFF_DURATION = 0.35f;

    private static final float LETTERBOX_FRACTION = 0.11f;
    private static final float LETTERBOX_SLIDE_IN_SPEED = 4.2f;
    private static final float TITLE_FADE_IN_DURATION = 0.28f;
    private static final float TITLE_FADE_OUT_DURATION = 0.30f;

    private String cachedPauseKeyLabel = null;
    private String cachedSkipFooterText = "[SPACE / P] SKIP";

    private static final Color LETTERBOX_COLOR = new Color(0.02f, 0.025f, 0.04f, 1.0f);
    private static final Color LETTERBOX_TRIM  = new Color(0.76f, 0.62f, 0.30f, 0.55f);
    private static final Color CARD_BACKDROP   = new Color(0.03f, 0.04f, 0.07f, 0.52f);
    private static final Color TITLE_GOLD      = new Color(0.98f, 0.88f, 0.56f, 1.0f);
    private static final Color SUBTITLE_IVORY  = new Color(0.90f, 0.92f, 0.88f, 1.0f);
    private static final Color RULE_GOLD       = new Color(0.92f, 0.76f, 0.36f, 0.95f);
    private static final Color RULE_SHADOW     = new Color(0.04f, 0.05f, 0.08f, 0.85f);
    private static final Color TEXT_OUTLINE    = new Color(0.04f, 0.05f, 0.08f, 0.96f);
    private static final Color FOOTER_COLOR    = new Color(0.76f, 0.82f, 0.86f, 0.80f);

    private Phase phase = Phase.IDLE;
    private float phaseTimer = 0f;
    private float letterboxProgress = 0f;

    // Stage-intro & boss-reveal configuration
    private float spawnX = 0f;
    private float spawnY = 0f;
    private boolean includeBossReveal = false;
    private float bossX = 0f;
    private float bossY = 0f;
    private float bossZoom = 1.0f;
    private float bossRevealDuration = 1.5f;
    private String title = "";
    private String subtitle = "";

    // Callbacks & one-shot guards
    private Runnable onImpact;
    private Runnable onBossRevealStart;
    private Runnable onComplete;
    private boolean impactFired = false;
    private boolean bossRevealStarted = false;
    private boolean completeFired = false;
    private boolean needsSnapToSpawn = false;

    // Lazily created GL resources (never touched in headless mode)
    private boolean visualsLoaded = false;
    private Texture whitePixel;
    private PixelArtFont font;

    private final Matrix4 screenProjection = new Matrix4();
    private final Matrix4 savedProjection = new Matrix4();
    private final Color tempColor = new Color();
    private final Color tempOutline = new Color();

    /**
     * Starts a full 4-phase stage intro (roof drop -> impact recovery -> optional boss reveal -> hand-off).
     */
    public void startStageIntro(
            float spawnX,
            float spawnY,
            boolean includeBossReveal,
            float bossX,
            float bossY,
            float bossZoom,
            float bossRevealDuration,
            String title,
            String subtitle,
            Runnable onImpact,
            Runnable onBossRevealStart,
            Runnable onComplete) {
        this.spawnX = spawnX;
        this.spawnY = spawnY;
        this.includeBossReveal = includeBossReveal;
        this.bossX = bossX;
        this.bossY = bossY;
        this.bossZoom = bossZoom;
        this.bossRevealDuration = Math.max(0.25f, bossRevealDuration);
        this.title = title != null ? title : "";
        this.subtitle = subtitle != null ? subtitle : "";

        this.onImpact = onImpact;
        this.onBossRevealStart = onBossRevealStart;
        this.onComplete = onComplete;

        this.impactFired = false;
        this.bossRevealStarted = false;
        this.completeFired = false;
        this.needsSnapToSpawn = false;
        this.letterboxProgress = 0f;
        this.phaseTimer = 0f;
        this.phase = Phase.ROOF_DROP;
    }

    /**
     * Starts a standalone boss reveal (jumps directly into {@link Phase#BOSS_REVEAL} -> {@link Phase#HAND_OFF}
     * without moving the player).
     */
    public void startBossReveal(
            float bossX,
            float bossY,
            float bossZoom,
            float bossRevealDuration,
            String title,
            String subtitle,
            Runnable onBossRevealStart,
            Runnable onComplete) {
        this.includeBossReveal = true;
        this.bossX = bossX;
        this.bossY = bossY;
        this.bossZoom = bossZoom;
        this.bossRevealDuration = Math.max(0.25f, bossRevealDuration);
        this.title = title != null ? title : "";
        this.subtitle = subtitle != null ? subtitle : "";

        this.onImpact = null;
        this.onBossRevealStart = onBossRevealStart;
        this.onComplete = onComplete;

        this.impactFired = true;
        this.bossRevealStarted = false;
        this.completeFired = false;
        this.needsSnapToSpawn = false;
        this.letterboxProgress = 0f;
        this.phaseTimer = 0f;
        this.phase = Phase.BOSS_REVEAL;

        fireBossRevealStartIfNeeded();
    }

    /**
     * Advances the sequencer state machine by {@code dt} seconds.
     */
    public void update(float dt, boolean playerGrounded, boolean skipPressed, CameraFollow cameraFollow) {
        if (phase == Phase.IDLE) {
            return;
        }

        if (skipPressed) {
            handleSkip(cameraFollow);
            return;
        }

        float clampedDt = Math.max(0f, Math.min(dt, 0.25f));
        phaseTimer += clampedDt;

        switch (phase) {
            case ROOF_DROP:
                if (playerGrounded || phaseTimer >= ROOF_DROP_MAX_DURATION) {
                    fireImpactIfNeeded();
                    phase = Phase.IMPACT_RECOVER;
                    phaseTimer = 0f;
                }
                break;

            case IMPACT_RECOVER:
                if (phaseTimer >= IMPACT_RECOVER_DURATION) {
                    if (includeBossReveal) {
                        enterBossReveal(cameraFollow);
                    } else {
                        enterHandOff(cameraFollow);
                    }
                }
                break;

            case BOSS_REVEAL:
                letterboxProgress = Math.min(1.0f, letterboxProgress + clampedDt * LETTERBOX_SLIDE_IN_SPEED);
                if (cameraFollow != null) {
                    cameraFollow.focusOnPoint(bossX, bossY, bossZoom);
                }
                if (phaseTimer >= bossRevealDuration) {
                    enterHandOff(cameraFollow);
                }
                break;

            case HAND_OFF:
                if (cameraFollow != null) {
                    cameraFollow.clearFocus();
                }
                float p = MathUtils.clamp(phaseTimer / HAND_OFF_DURATION, 0f, 1f);
                letterboxProgress = Math.min(letterboxProgress, 1.0f - p);
                if (phaseTimer >= HAND_OFF_DURATION) {
                    letterboxProgress = 0f;
                    phase = Phase.IDLE;
                    phaseTimer = 0f;
                    fireCompleteIfNeeded();
                }
                break;

            case IDLE:
            default:
                break;
        }
    }

    private void handleSkip(CameraFollow cameraFollow) {
        if (phase == Phase.ROOF_DROP) {
            needsSnapToSpawn = true;
        }
        if (includeBossReveal && !bossRevealStarted) {
            fireBossRevealStartIfNeeded();
        }
        if (cameraFollow != null) {
            cameraFollow.clearFocus();
        }
        letterboxProgress = 0f;
        phase = Phase.IDLE;
        phaseTimer = 0f;
        fireCompleteIfNeeded();
    }

    private void enterBossReveal(CameraFollow cameraFollow) {
        phase = Phase.BOSS_REVEAL;
        phaseTimer = 0f;
        fireBossRevealStartIfNeeded();
        if (cameraFollow != null) {
            cameraFollow.focusOnPoint(bossX, bossY, bossZoom);
        }
    }

    private void enterHandOff(CameraFollow cameraFollow) {
        phase = Phase.HAND_OFF;
        phaseTimer = 0f;
        if (cameraFollow != null) {
            cameraFollow.clearFocus();
        }
    }

    private void fireImpactIfNeeded() {
        if (impactFired) {
            return;
        }
        impactFired = true;
        Runnable cb = onImpact;
        onImpact = null;
        if (cb != null) {
            cb.run();
        }
    }

    private void fireBossRevealStartIfNeeded() {
        if (bossRevealStarted) {
            return;
        }
        bossRevealStarted = true;
        Runnable cb = onBossRevealStart;
        onBossRevealStart = null;
        if (cb != null) {
            cb.run();
        }
    }

    private void fireCompleteIfNeeded() {
        if (completeFired) {
            return;
        }
        completeFired = true;
        Runnable cb = onComplete;
        onComplete = null;
        if (cb != null) {
            cb.run();
        }
    }

    /**
     * Renders cinematic letterbox bars, Zelda-style boss title card, and skip prompt in screen space.
     * Safe to call in headless mode (no-ops when {@code Gdx.graphics == null}).
     */
    public void render(SpriteBatch batch, int screenW, int screenH) {
        if (Gdx.graphics == null || batch == null || phase == Phase.IDLE || screenW <= 0 || screenH <= 0) {
            return;
        }

        ensureVisualsLoaded();
        if (whitePixel == null || font == null) {
            return;
        }

        boolean wasDrawing = batch.isDrawing();
        savedProjection.set(batch.getProjectionMatrix());
        float savedColorBits = batch.getPackedColor();

        if (wasDrawing) {
            batch.end();
        }

        screenProjection.setToOrtho2D(0f, 0f, screenW, screenH);
        batch.setProjectionMatrix(screenProjection);
        batch.begin();

        // 1. Cinematic top & bottom black letterbox bars (~11% screen height each)
        float easedBar = smoothstep(MathUtils.clamp(letterboxProgress, 0f, 1f));
        float barHeight = Math.round(screenH * LETTERBOX_FRACTION * easedBar);
        if (barHeight > 0f) {
            batch.setColor(LETTERBOX_COLOR);
            batch.draw(whitePixel, 0f, 0f, screenW, barHeight);
            batch.draw(whitePixel, 0f, screenH - barHeight, screenW, barHeight);

            // Subtle 2px gold trim along inner edges of letterbox bars
            float trimH = Math.max(1f, Math.round(screenH / 540f));
            tempColor.set(LETTERBOX_TRIM);
            tempColor.a *= easedBar;
            batch.setColor(tempColor);
            batch.draw(whitePixel, 0f, barHeight, screenW, trimH);
            batch.draw(whitePixel, 0f, screenH - barHeight - trimH, screenW, trimH);
        }

        // 2. Zelda-style centered pixel-art title card during BOSS_REVEAL
        if (phase == Phase.BOSS_REVEAL && (!title.isEmpty() || !subtitle.isEmpty())) {
            float cardAlpha = computeTitleCardAlpha();
            if (cardAlpha > 0.01f) {
                renderBossTitleCard(batch, screenW, screenH, cardAlpha);
            }
        }

        // 3. Subtle [SPACE / ESC] SKIP footer
        renderSkipFooter(batch, screenW, screenH, barHeight);

        batch.end();

        batch.setProjectionMatrix(savedProjection);
        batch.setPackedColor(savedColorBits);
        if (wasDrawing) {
            batch.begin();
        }
    }

    private float computeTitleCardAlpha() {
        float fadeIn = MathUtils.clamp(phaseTimer / TITLE_FADE_IN_DURATION, 0f, 1f);
        float remaining = bossRevealDuration - phaseTimer;
        float fadeOut = MathUtils.clamp(remaining / TITLE_FADE_OUT_DURATION, 0f, 1f);
        return smoothstep(Math.min(fadeIn, fadeOut));
    }

    private void renderBossTitleCard(SpriteBatch batch, int screenW, int screenH, float alpha) {
        float baseScale = Math.max(1f, Math.round(screenH / 220f));
        float titleScale = Math.max(3f, baseScale * 1.6f);
        float subScale = Math.max(2f, baseScale * 0.9f);

        // Snap to clean integer pixel scales for crisp pixel-art typography
        titleScale = Math.round(titleScale);
        subScale = Math.round(subScale);

        float titleW = font.measureWidth(title, titleScale);
        float titleH = font.getLineHeight(titleScale);
        float subW = font.measureWidth(subtitle, subScale);
        float subH = font.getLineHeight(subScale);

        float ruleWidth = Math.max(Math.max(titleW, subW) + 48f, screenW * 0.28f);
        ruleWidth = Math.min(ruleWidth, screenW * 0.78f);
        float ruleThickness = Math.max(2f, Math.round(baseScale * 0.75f));
        float gap = Math.round(baseScale * 5.0f);

        // Position slightly below vertical center for classic Zelda boss-reveal framing
        float centerX = screenW * 0.5f;
        float ruleY = Math.round(screenH * 0.30f);
        float titleY = Math.round(ruleY + gap + ruleThickness);
        float subY = Math.round(ruleY - gap - subH);

        // Translucent dark backing band behind the title card
        float bandPadX = 36f;
        float bandPadY = 16f;
        float bandW = Math.min(screenW * 0.86f, ruleWidth + bandPadX * 2f);
        float bandBottom = subY - bandPadY;
        float bandTop = titleY + titleH + bandPadY;
        tempColor.set(CARD_BACKDROP);
        tempColor.a *= alpha;
        batch.setColor(tempColor);
        batch.draw(whitePixel, Math.round(centerX - bandW * 0.5f), Math.round(bandBottom),
                Math.round(bandW), Math.round(bandTop - bandBottom));

        // Ornamental pixel rule with center diamond accent and tapered ends
        float ruleLeft = Math.round(centerX - ruleWidth * 0.5f);
        float taperW = Math.round(ruleWidth * 0.14f);
        float innerLeft = ruleLeft + taperW;
        float innerW = Math.max(8f, ruleWidth - taperW * 2f);
        float diamondSize = ruleThickness * 3f;

        // Shadow pass for rule
        tempColor.set(RULE_SHADOW);
        tempColor.a *= alpha;
        batch.setColor(tempColor);
        batch.draw(whitePixel, innerLeft + 1f, ruleY - 1f, innerW, ruleThickness);

        // Main gold bar
        tempColor.set(RULE_GOLD);
        tempColor.a *= alpha;
        batch.setColor(tempColor);
        batch.draw(whitePixel, innerLeft, ruleY, innerW, ruleThickness);

        // Tapered end pixels
        float endH = Math.max(1f, Math.round(ruleThickness * 0.5f));
        float endY = Math.round(ruleY + (ruleThickness - endH) * 0.5f);
        tempColor.a *= 0.65f;
        batch.setColor(tempColor);
        batch.draw(whitePixel, ruleLeft, endY, taperW, endH);
        batch.draw(whitePixel, innerLeft + innerW, endY, taperW, endH);

        // Center diamond pixel motif
        tempColor.set(TITLE_GOLD);
        tempColor.a *= alpha;
        batch.setColor(tempColor);
        batch.draw(whitePixel,
                Math.round(centerX - diamondSize * 0.5f),
                Math.round(ruleY + (ruleThickness - diamondSize) * 0.5f),
                diamondSize,
                diamondSize);

        // Title text (gold/ivory with dark pixel outline)
        if (!title.isEmpty()) {
            tempColor.set(TITLE_GOLD);
            tempColor.a *= alpha;
            tempOutline.set(TEXT_OUTLINE);
            tempOutline.a *= alpha;
            font.drawOutlined(batch, title, centerX - titleW * 0.5f, titleY, titleScale, tempColor, tempOutline);
        }

        // Subtitle text below the rule
        if (!subtitle.isEmpty()) {
            tempColor.set(SUBTITLE_IVORY);
            tempColor.a *= alpha;
            tempOutline.set(TEXT_OUTLINE);
            tempOutline.a *= alpha;
            font.drawOutlined(batch, subtitle, centerX - subW * 0.5f, subY, subScale, tempColor, tempOutline);
        }
    }

    private void renderSkipFooter(SpriteBatch batch, int screenW, int screenH, float barHeight) {
        String pauseLabel = GameSettings.getInstance().getKeybindName(GameSettings.Action.PAUSE);
        if (!pauseLabel.equals(cachedPauseKeyLabel)) {
            cachedPauseKeyLabel = pauseLabel;
            cachedSkipFooterText = "[SPACE / " + pauseLabel + "] SKIP";
        }
        float footerScale = Math.max(1f, Math.round(screenH / 420f));
        float textW = font.measureWidth(cachedSkipFooterText, footerScale);
        float textH = font.getLineHeight(footerScale);

        float marginRight = Math.round(screenW * 0.025f);
        float x = screenW - textW - marginRight;
        float y = barHeight > textH + 8f
                ? Math.round((barHeight - textH) * 0.5f)
                : Math.round(screenH * 0.025f);

        float alpha = (phase == Phase.HAND_OFF)
                ? MathUtils.clamp(1.0f - (phaseTimer / HAND_OFF_DURATION), 0f, 1f)
                : 1.0f;

        tempColor.set(FOOTER_COLOR);
        tempColor.a *= alpha;
        tempOutline.set(TEXT_OUTLINE);
        tempOutline.a *= alpha;
        font.drawOutlined(batch, cachedSkipFooterText, x, y, footerScale, tempColor, tempOutline);
    }

    private void ensureVisualsLoaded() {
        if (visualsLoaded || Gdx.graphics == null) {
            return;
        }
        visualsLoaded = true;
        Pixmap pm = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pm.setColor(Color.WHITE);
        pm.fill();
        whitePixel = new Texture(pm);
        whitePixel.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        pm.dispose();

        font = new PixelArtFont();
    }

    private static float smoothstep(float t) {
        float x = MathUtils.clamp(t, 0f, 1f);
        return x * x * (3f - 2f * x);
    }

    public boolean isActive() {
        return phase != Phase.IDLE;
    }

    public Phase getPhase() {
        return phase;
    }

    public boolean isBossRevealActive() {
        return phase == Phase.BOSS_REVEAL;
    }

    public boolean consumeSnapToSpawn() {
        boolean result = needsSnapToSpawn;
        needsSnapToSpawn = false;
        return result;
    }

    public float getSpawnX() {
        return spawnX;
    }

    public float getSpawnY() {
        return spawnY;
    }

    public float getLetterboxProgress() {
        return letterboxProgress;
    }

    public void reset() {
        phase = Phase.IDLE;
        phaseTimer = 0f;
        letterboxProgress = 0f;
        includeBossReveal = false;
        onImpact = null;
        onBossRevealStart = null;
        onComplete = null;
        impactFired = false;
        bossRevealStarted = false;
        completeFired = false;
        needsSnapToSpawn = false;
    }

    public void dispose() {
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
