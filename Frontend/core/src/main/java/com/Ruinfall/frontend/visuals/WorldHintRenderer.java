package com.Ruinfall.frontend.visuals;

import com.Ruinfall.frontend.world.LushCaveStage;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;

import java.util.List;

/**
 * Renders minimalist Celeste-style spatial keycap badges (dark-slate tactile keycap +
 * warm-ivory/jade accent border + crisp 1-word uppercase verb) plus the player HP/Dash HUD
 * and centered room/item banners.
 * Uses only LibGDX's built-in BitmapFont and ShapeRenderer (zero external assets).
 */
public class WorldHintRenderer {
    private final BitmapFont font;
    private final ShapeRenderer shapeRenderer = new ShapeRenderer();
    private final GlyphLayout layout = new GlyphLayout();
    private final Matrix4 screenProjection = new Matrix4();
    private final Vector3 projected = new Vector3();

    private float animTime = 0f;

    public WorldHintRenderer() {
        this.font = new BitmapFont();
        this.font.getData().setScale(1.1f);
    }

    public void update(float dt) {
        animTime += dt;
    }

    /**
     * Renders all active non-dismissed hints (backward-compatible default).
     */
    public void render(SpriteBatch batch, OrthographicCamera worldCamera, List<LushCaveStage.HintZone> hints, float playerX, float playerY) {
        render(batch, worldCamera, hints, playerX, playerY, false);
    }

    /**
     * Renders world hints, optionally skipping frog-owned hints when {@link TutorialFrogRenderer}
     * renders those with spring-animated frog tether badges.
     */
    public void render(SpriteBatch batch, OrthographicCamera worldCamera, List<LushCaveStage.HintZone> hints,
                       float playerX, float playerY, boolean skipFrogHints) {
        if (hints == null || hints.isEmpty()) return;

        for (int idx = 0; idx < hints.size(); idx++) {
            LushCaveStage.HintZone hint = hints.get(idx);
            if (skipFrogHints && hint.hasFrog) continue;
            if (hint.isDismissedBy(playerX, playerY)) continue;

            float dist = (float) Math.hypot(playerX - hint.promptX, playerY - hint.promptY);
            if (dist > hint.triggerRadius) continue;

            float raw = MathUtils.clamp(1.0f - (dist / hint.triggerRadius), 0.0f, 1.0f);
            float alpha = MathUtils.clamp(raw * 1.85f, 0.0f, 1.0f);
            alpha = alpha * alpha * (3.0f - 2.0f * alpha); // smoothstep
            if (alpha <= 0.02f) continue;

            float scale = 0.88f + 0.12f * alpha;
            renderKeycapBadge(
                    batch, worldCamera,
                    hint.promptX, hint.promptY,
                    hint.key1, hint.label1,
                    hint.key2, hint.label2,
                    scale, alpha, idx
            );
        }
    }

    /**
     * Renders a single crisp Celeste-style minimalist keycap + 1-word verb badge anchored
     * at a world coordinate with spring scale, smooth alpha, subtle bob, and safe-area clamping.
     * Shared by both {@link WorldHintRenderer} and {@link TutorialFrogRenderer}.
     * Call outside {@code batch.begin() ... batch.end()}.
     */
    public void renderKeycapBadge(
            SpriteBatch batch, OrthographicCamera worldCamera,
            float worldX, float worldY,
            String key1, String label1,
            String key2, String label2,
            float animScale, float alpha, int seedIdx
    ) {
        if (alpha <= 0.02f || animScale <= 0.05f || key1 == null) return;
        int screenW = Gdx.graphics.getWidth();
        int screenH = Gdx.graphics.getHeight();
        if (screenW <= 0 || screenH <= 0) return;

        float uiScale = MathUtils.clamp(screenH / 720.0f, 0.85f, 1.8f) * animScale;
        float fontScale = 1.02f * uiScale;
        font.getData().setScale(fontScale);

        String k1 = key1.toUpperCase();
        String l1 = (label1 != null) ? label1.toUpperCase() : "";
        boolean hasSecond = key2 != null && !key2.isEmpty() && label2 != null && !label2.isEmpty();
        String k2 = hasSecond ? key2.toUpperCase() : "";
        String l2 = hasSecond ? label2.toUpperCase() : "";

        float padX = 11f * uiScale;
        float padY = 7f * uiScale;
        float keyPadX = 8f * uiScale;
        float keyPadY = 5f * uiScale;
        float gapKeyLabel = 8f * uiScale;
        float gapPairs = 16f * uiScale;

        layout.setText(font, k1);
        float k1W = Math.max(layout.width + keyPadX * 2f, 24f * uiScale);
        float k1TextW = layout.width;
        float textH = layout.height;

        layout.setText(font, l1);
        float l1W = layout.width;

        float k2W = 0f, k2TextW = 0f, l2W = 0f;
        if (hasSecond) {
            layout.setText(font, k2);
            k2W = Math.max(layout.width + keyPadX * 2f, 24f * uiScale);
            k2TextW = layout.width;
            layout.setText(font, l2);
            l2W = layout.width;
        }

        float contentW = k1W + (l1W > 0f ? gapKeyLabel + l1W : 0f)
                + (hasSecond ? (gapPairs + k2W + gapKeyLabel + l2W) : 0f);
        float pillW = contentW + padX * 2f;
        float keyH = textH + keyPadY * 2f;
        float pillH = keyH + padY * 2f;

        // Project world anchor + gentle Celeste bob
        projected.set(worldX, worldY, 0.0f);
        worldCamera.project(projected);
        float bobY = MathUtils.sin(animTime * 2.6f + seedIdx * 1.4f) * 3.0f * uiScale;

        float baseScale = MathUtils.clamp(screenH / 720.0f, 0.85f, 1.8f);
        float safeMargin = 18f * baseScale;
        float topSafeMargin = 74f * baseScale; // Keeps world hint pills cleanly below top-left HP/Dash HUD
        float pillX = MathUtils.clamp(projected.x - pillW * 0.5f, safeMargin, Math.max(safeMargin, screenW - pillW - safeMargin));
        float pillY = MathUtils.clamp(projected.y - pillH * 0.5f + bobY, safeMargin, Math.max(safeMargin, screenH - pillH - topSafeMargin));

        float pulse = 0.5f + 0.5f * MathUtils.sin(animTime * 4.4f + seedIdx);

        screenProjection.setToOrtho2D(0, 0, screenW, screenH);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        shapeRenderer.setProjectionMatrix(screenProjection);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

        // Crisp drop shadow
        shapeRenderer.setColor(0.01f, 0.03f, 0.04f, alpha * 0.62f);
        shapeRenderer.rect(pillX + 2f * uiScale, pillY - 3f * uiScale, pillW, pillH);

        // Minimalist dark-slate pill backing
        shapeRenderer.setColor(0.035f, 0.075f, 0.09f, alpha * 0.90f);
        shapeRenderer.rect(pillX, pillY, pillW, pillH);

        // Thin luminous jade top trim
        shapeRenderer.setColor(0.36f, 0.86f, 0.58f, alpha * 0.82f);
        shapeRenderer.rect(pillX, pillY + pillH - 2f * uiScale, pillW, 2f * uiScale);

        // Small downward speech-pointer notch centered under pill
        float triHalf = 4.5f * uiScale;
        float triCx = MathUtils.clamp(projected.x, pillX + 12f * uiScale, pillX + pillW - 12f * uiScale);
        shapeRenderer.setColor(0.035f, 0.075f, 0.09f, alpha * 0.90f);
        shapeRenderer.triangle(
                triCx - triHalf, pillY,
                triCx + triHalf, pillY,
                triCx, pillY - 5f * uiScale
        );

        // Tactile keycap 1
        float curX = pillX + padX;
        float keyY = pillY + padY;
        drawKeycapFill(curX, keyY, k1W, keyH, uiScale, alpha, pulse);

        float curX2 = curX + k1W + (l1W > 0f ? gapKeyLabel + l1W : 0f) + gapPairs;
        if (hasSecond) {
            drawKeycapFill(curX2, keyY, k2W, keyH, uiScale, alpha, pulse);
        }

        shapeRenderer.end();

        // Subtle pill frame + warm-ivory/jade pulsing keycap border
        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        shapeRenderer.setColor(0.26f, 0.54f, 0.44f, alpha * 0.55f);
        shapeRenderer.rect(pillX, pillY, pillW, pillH);

        shapeRenderer.setColor(0.95f, 0.89f, 0.56f, alpha * (0.62f + 0.34f * pulse));
        shapeRenderer.rect(curX, keyY, k1W, keyH);
        if (hasSecond) {
            shapeRenderer.rect(curX2, keyY, k2W, keyH);
        }
        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        // Crisp keycap & 1-word uppercase verb typography
        batch.setProjectionMatrix(screenProjection);
        batch.begin();

        float textY = keyY + keyH - keyPadY;

        // Key 1 centered inside keycap (warm ivory)
        font.setColor(1.0f, 0.96f, 0.78f, alpha);
        font.draw(batch, k1, curX + (k1W - k1TextW) * 0.5f, textY);

        if (l1W > 0f) {
            font.setColor(0.90f, 0.98f, 0.94f, alpha);
            font.draw(batch, l1, curX + k1W + gapKeyLabel, textY);
        }

        if (hasSecond) {
            font.setColor(0.44f, 0.78f, 0.62f, alpha * 0.78f);
            font.draw(batch, "/", curX2 - gapPairs * 0.62f, textY);

            font.setColor(1.0f, 0.96f, 0.78f, alpha);
            font.draw(batch, k2, curX2 + (k2W - k2TextW) * 0.5f, textY);

            font.setColor(0.90f, 0.98f, 0.94f, alpha);
            font.draw(batch, l2, curX2 + k2W + gapKeyLabel, textY);
        }

        font.setColor(Color.WHITE);
        batch.end();
    }

    private void drawKeycapFill(float x, float y, float w, float h, float uiScale, float alpha, float pulse) {
        // Keycap bottom bevel (tactile 3D depth)
        shapeRenderer.setColor(0.06f, 0.14f, 0.15f, alpha * 0.98f);
        shapeRenderer.rect(x, y - 2.2f * uiScale, w, h);
        // Keycap dark-slate top face with gentle jade-warm pulse
        float glow = 0.045f * pulse;
        shapeRenderer.setColor(0.11f + glow, 0.23f + glow, 0.23f + glow, alpha * 0.98f);
        shapeRenderer.rect(x, y, w, h);
    }

    public void renderBanner(SpriteBatch batch, String title, String subtitle, float alpha) {
        if (alpha <= 0.01f) return;
        int screenW = Gdx.graphics.getWidth();
        int screenH = Gdx.graphics.getHeight();
        float uiScale = MathUtils.clamp(screenH / 720.0f, 0.85f, 1.8f);
        screenProjection.setToOrtho2D(0, 0, screenW, screenH);

        batch.setProjectionMatrix(screenProjection);
        batch.begin();

        font.getData().setScale(1.65f * uiScale);
        layout.setText(font, title);
        float tx = (screenW - layout.width) * 0.5f;
        float ty = screenH * 0.84f;
        font.setColor(0.03f, 0.06f, 0.07f, alpha * 0.92f);
        font.draw(batch, layout, tx + 2f, ty - 2f);
        font.setColor(1.0f, 0.92f, 0.55f, alpha);
        font.draw(batch, layout, tx, ty);

        if (subtitle != null && !subtitle.isEmpty()) {
            font.getData().setScale(1.05f * uiScale);
            layout.setText(font, subtitle);
            float sx = (screenW - layout.width) * 0.5f;
            float sy = ty - 30f * uiScale;
            font.setColor(0.84f, 0.96f, 0.90f, alpha * 0.92f);
            font.draw(batch, layout, sx, sy);
        }

        font.getData().setScale(1.05f * uiScale);
        font.setColor(Color.WHITE);
        batch.end();
    }

    public void renderHud(SpriteBatch batch, int hp, int maxHp, int dashes, int maxDashes,
                          boolean bossAwake, int bossHp, int bossMaxHp, String bossName) {
        int screenW = Gdx.graphics.getWidth();
        int screenH = Gdx.graphics.getHeight();
        if (screenW <= 0 || screenH <= 0 || maxHp <= 0) return;

        float uiScale = MathUtils.clamp(screenH / 720.0f, 0.85f, 1.8f);
        screenProjection.setToOrtho2D(0, 0, screenW, screenH);
        float margin = 18f * uiScale;

        // Top-left Player HP pill + Dash pips
        float pipSize = 14f * uiScale;
        float pipGap = 8f * uiScale;
        float padX = 12f * uiScale;
        float padY = 9f * uiScale;
        float labelW = 30f * uiScale;
        float pipsW = maxHp * pipSize + Math.max(0, maxHp - 1) * pipGap;
        float dashSep = 14f * uiScale;
        float dashPipW = 10f * uiScale;
        float dashBlockW = maxDashes * dashPipW + Math.max(0, maxDashes - 1) * (5f * uiScale);
        float hudW = padX * 2f + labelW + pipsW + dashSep + dashBlockW;
        float hudH = pipSize + padY * 2f;
        float hudX = margin;
        float hudY = screenH - margin - hudH;

        float lowPulse = (hp <= 1) ? (0.5f + 0.5f * MathUtils.sin(animTime * 9.0f)) : 0f;

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        shapeRenderer.setProjectionMatrix(screenProjection);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

        // Backdrop shadow + dark translucent pill
        shapeRenderer.setColor(0.01f, 0.03f, 0.04f, 0.55f);
        shapeRenderer.rect(hudX + 2f * uiScale, hudY - 2f * uiScale, hudW, hudH);
        shapeRenderer.setColor(0.04f, 0.09f, 0.11f, 0.84f);
        shapeRenderer.rect(hudX, hudY, hudW, hudH);
        shapeRenderer.setColor(0.38f, 0.84f, 0.56f, 0.65f);
        shapeRenderer.rect(hudX, hudY + hudH - 2f * uiScale, hudW, 2f * uiScale);

        // Player HP pips
        float pipStartX = hudX + padX + labelW;
        float pipY = hudY + padY;
        for (int i = 0; i < maxHp; i++) {
            float px = pipStartX + i * (pipSize + pipGap);
            if (i < hp) {
                shapeRenderer.setColor(0.95f, 0.30f + lowPulse * 0.35f, 0.36f + lowPulse * 0.25f, 0.96f);
                shapeRenderer.rect(px, pipY, pipSize, pipSize);
                shapeRenderer.setColor(1.0f, 0.78f, 0.76f, 0.75f);
                shapeRenderer.rect(px + 2f * uiScale, pipY + pipSize - 4f * uiScale, pipSize - 4f * uiScale, 2f * uiScale);
            } else {
                shapeRenderer.setColor(0.14f, 0.20f, 0.22f, 0.85f);
                shapeRenderer.rect(px, pipY, pipSize, pipSize);
            }
        }

        // Dash pips (emerald-cyan when ready, dim when spent)
        float dashStartX = pipStartX + pipsW + dashSep;
        float dashY = hudY + padY + (pipSize - dashPipW) * 0.5f;
        for (int i = 0; i < maxDashes; i++) {
            float dx = dashStartX + i * (dashPipW + 5f * uiScale);
            if (i < dashes) {
                shapeRenderer.setColor(0.28f, 0.94f, 0.82f, 0.96f);
            } else {
                shapeRenderer.setColor(0.16f, 0.24f, 0.28f, 0.75f);
            }
            shapeRenderer.rect(dx, dashY, dashPipW, dashPipW);
        }

        // Boss HP Bar at bottom-center when Boss is awake
        float bossBarW = Math.min(420f * uiScale, screenW * 0.55f);
        float bossBarH = 12f * uiScale;
        float bossBarX = (screenW - bossBarW) * 0.5f;
        float bossBarY = margin + 8f * uiScale;
        if (bossAwake && bossMaxHp > 0) {
            float ratio = MathUtils.clamp((float) bossHp / (float) bossMaxHp, 0f, 1f);
            shapeRenderer.setColor(0.03f, 0.06f, 0.08f, 0.85f);
            shapeRenderer.rect(bossBarX - 4f * uiScale, bossBarY - 4f * uiScale, bossBarW + 8f * uiScale, bossBarH + 8f * uiScale);
            shapeRenderer.setColor(0.16f, 0.12f, 0.16f, 0.9f);
            shapeRenderer.rect(bossBarX, bossBarY, bossBarW, bossBarH);
            shapeRenderer.setColor(0.95f, 0.28f, 0.36f, 0.96f);
            shapeRenderer.rect(bossBarX, bossBarY, bossBarW * ratio, bossBarH);
            shapeRenderer.setColor(1.0f, 0.72f, 0.68f, 0.55f);
            shapeRenderer.rect(bossBarX, bossBarY + bossBarH - 3f * uiScale, bossBarW * ratio, 2f * uiScale);
        }

        shapeRenderer.end();

        // Pip outlines
        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        shapeRenderer.setColor(0.75f, 0.92f, 0.84f, 0.45f);
        for (int i = 0; i < maxHp; i++) {
            shapeRenderer.rect(pipStartX + i * (pipSize + pipGap), pipY, pipSize, pipSize);
        }
        if (bossAwake && bossMaxHp > 0) {
            shapeRenderer.setColor(0.95f, 0.85f, 0.55f, 0.65f);
            shapeRenderer.rect(bossBarX - 4f * uiScale, bossBarY - 4f * uiScale, bossBarW + 8f * uiScale, bossBarH + 8f * uiScale);
        }
        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        // Text labels
        batch.setProjectionMatrix(screenProjection);
        batch.begin();
        font.getData().setScale(0.95f * uiScale);
        font.setColor(0.88f, 0.96f, 0.92f, 0.95f);
        font.draw(batch, "HP", hudX + padX, hudY + hudH - padY);

        if (bossAwake && bossName != null) {
            font.getData().setScale(0.95f * uiScale);
            layout.setText(font, bossName.toUpperCase());
            font.setColor(1.0f, 0.92f, 0.70f, 0.95f);
            font.draw(batch, layout, (screenW - layout.width) * 0.5f, bossBarY + bossBarH + 22f * uiScale);
        }
        font.setColor(Color.WHITE);
        batch.end();
    }

    public void dispose() {
        font.dispose();
        shapeRenderer.dispose();
    }
}
