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
 * Renders Celeste-style procedural keycap hint badges and full-width stage/event banners.
 * Screen-space HUD rendering is delegated cleanly to the Observer-driven {@link GameHUD}.
 * Uses only LibGDX's built-in BitmapFont and ShapeRenderer (zero external assets).
 */
public class WorldHintRenderer {
    private BitmapFont font;
    private ShapeRenderer shapeRenderer;
    private GlyphLayout layout;
    private final Matrix4 screenProjection = new Matrix4();
    private final Vector3 projected = new Vector3();

    private float animTime = 0f;

    public WorldHintRenderer() {
        ensureGraphics();
    }

    private boolean ensureGraphics() {
        if (Gdx.graphics == null) {
            return false;
        }
        if (font == null) {
            font = new BitmapFont();
            font.getData().setScale(1.1f);
        }
        if (shapeRenderer == null) {
            shapeRenderer = new ShapeRenderer();
        }
        if (layout == null) {
            layout = new GlyphLayout();
        }
        return true;
    }

    public void update(float dt) {
        animTime += dt;
    }

    public void render(SpriteBatch batch, OrthographicCamera worldCamera, List<LushCaveStage.HintZone> hints, float playerX, float playerY) {
        if (!ensureGraphics()) return;
        int screenW = Gdx.graphics.getWidth();
        int screenH = Gdx.graphics.getHeight();
        if (screenW <= 0 || screenH <= 0) return;

        float uiScale = MathUtils.clamp(screenH / 720.0f, 0.85f, 1.8f);
        float fontScale = 1.05f * uiScale;
        font.getData().setScale(fontScale);

        screenProjection.setToOrtho2D(0, 0, screenW, screenH);
        float safeMargin = 20f * uiScale;

        for (int idx = 0; idx < hints.size(); idx++) {
            LushCaveStage.HintZone hint = hints.get(idx);
            float dist = (float) Math.hypot(playerX - hint.x, playerY - hint.y);
            if (dist > hint.triggerRadius) continue;

            float raw = MathUtils.clamp(1.0f - (dist / hint.triggerRadius), 0.0f, 1.0f);
            float alpha = MathUtils.clamp(raw * 1.75f, 0.0f, 1.0f);
            alpha = alpha * alpha * (3.0f - 2.0f * alpha);
            if (alpha <= 0.02f) continue;

            float padX = 12f * uiScale;
            float padY = 8f * uiScale;
            float keyPadX = 8f * uiScale;
            float keyPadY = 5f * uiScale;
            float gapKeyLabel = 8f * uiScale;
            float gapPairs = 18f * uiScale;

            layout.setText(font, hint.key1);
            float k1W = layout.width + keyPadX * 2f;
            float textH = layout.height;

            layout.setText(font, hint.label1);
            float l1W = layout.width;

            boolean hasSecond = hint.key2 != null && hint.label2 != null;
            float k2W = 0f, l2W = 0f;
            if (hasSecond) {
                layout.setText(font, hint.key2);
                k2W = layout.width + keyPadX * 2f;
                layout.setText(font, hint.label2);
                l2W = layout.width;
            }

            float contentW = k1W + gapKeyLabel + l1W + (hasSecond ? (gapPairs + k2W + gapKeyLabel + l2W) : 0f);
            float pillW = contentW + padX * 2f;
            float keyH = textH + keyPadY * 2f;
            float pillH = keyH + padY * 2f;

            projected.set(hint.x, hint.y, 0.0f);
            worldCamera.project(projected);
            float bobY = MathUtils.sin(animTime * 2.4f + idx * 1.3f) * 3.5f * uiScale;

            float pillX = MathUtils.clamp(projected.x - pillW * 0.5f, safeMargin, screenW - pillW - safeMargin);
            float pillY = MathUtils.clamp(projected.y - pillH * 0.5f + bobY, safeMargin, screenH - pillH - safeMargin);

            float pulse = 0.5f + 0.5f * MathUtils.sin(animTime * 4.2f + idx);

            Gdx.gl.glEnable(GL20.GL_BLEND);
            Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

            shapeRenderer.setProjectionMatrix(screenProjection);
            shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

            shapeRenderer.setColor(0.01f, 0.03f, 0.04f, alpha * 0.55f);
            shapeRenderer.rect(pillX + 2f * uiScale, pillY - 3f * uiScale, pillW, pillH);

            shapeRenderer.setColor(0.04f, 0.09f, 0.11f, alpha * 0.86f);
            shapeRenderer.rect(pillX, pillY, pillW, pillH);

            shapeRenderer.setColor(0.38f, 0.84f, 0.56f, alpha * 0.70f);
            shapeRenderer.rect(pillX, pillY + pillH - 2f * uiScale, pillW, 2f * uiScale);

            float curX = pillX + padX;
            float keyY = pillY + padY;
            drawKeycapFill(curX, keyY, k1W, keyH, uiScale, alpha, pulse);

            float curX2 = curX + k1W + gapKeyLabel + l1W + gapPairs;
            if (hasSecond) {
                drawKeycapFill(curX2, keyY, k2W, keyH, uiScale, alpha, pulse);
            }

            shapeRenderer.end();

            shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
            shapeRenderer.setColor(0.88f, 0.82f, 0.45f, alpha * (0.45f + 0.45f * pulse));
            shapeRenderer.rect(curX, keyY, k1W, keyH);
            if (hasSecond) {
                shapeRenderer.rect(curX2, keyY, k2W, keyH);
            }
            shapeRenderer.end();
            Gdx.gl.glDisable(GL20.GL_BLEND);

            batch.setProjectionMatrix(screenProjection);
            batch.begin();

            float textY = keyY + keyH - keyPadY;
            font.setColor(1.0f, 0.96f, 0.76f, alpha);
            font.draw(batch, hint.key1, curX + keyPadX, textY);

            font.setColor(0.88f, 0.96f, 0.92f, alpha);
            font.draw(batch, hint.label1, curX + k1W + gapKeyLabel, textY);

            if (hasSecond) {
                font.setColor(0.45f, 0.72f, 0.62f, alpha * 0.75f);
                font.draw(batch, "•", curX2 - gapPairs * 0.65f, textY);

                font.setColor(1.0f, 0.96f, 0.76f, alpha);
                font.draw(batch, hint.key2, curX2 + keyPadX, textY);

                font.setColor(0.88f, 0.96f, 0.92f, alpha);
                font.draw(batch, hint.label2, curX2 + k2W + gapKeyLabel, textY);
            }

            font.setColor(Color.WHITE);
            batch.end();
        }
    }

    private void drawKeycapFill(float x, float y, float w, float h, float uiScale, float alpha, float pulse) {
        shapeRenderer.setColor(0.08f, 0.18f, 0.18f, alpha * 0.95f);
        shapeRenderer.rect(x, y - 2f * uiScale, w, h);
        float glow = 0.05f * pulse;
        shapeRenderer.setColor(0.14f + glow, 0.28f + glow, 0.27f + glow, alpha * 0.95f);
        shapeRenderer.rect(x, y, w, h);
    }

    public void renderBanner(SpriteBatch batch, String title, String subtitle, float alpha) {
        if (alpha <= 0.01f || !ensureGraphics()) return;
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

    public void dispose() {
        if (font != null) {
            font.dispose();
            font = null;
        }
        if (shapeRenderer != null) {
            shapeRenderer.dispose();
            shapeRenderer = null;
        }
    }
}
