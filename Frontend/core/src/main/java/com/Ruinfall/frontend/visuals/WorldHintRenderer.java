package com.Ruinfall.frontend.visuals;

import com.Ruinfall.frontend.world.LushCaveStage;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;

import java.util.List;

/**
 * Renders authentic Celeste {@code BirdTutorialGui}-inspired pixel-art tutorial speech bubbles
 * (cream/off-white pixel-rounded speech card, crisp 1px dark border, inner parchment bevel,
 * downward pixel pointer tail, 3D beveled pixel-art keyboard keycaps, and crisp programmatic
 * 5x7 {@link PixelArtFont} typography) plus the player HP/Dash HUD and centered room/item banners.
 *
 * 100% programmatic LibGDX Pixmap + Nearest-filtered textures — zero anti-aliased BitmapFont,
 * zero external image assets.
 */
public class WorldHintRenderer {

    // Authentic Celeste BirdTutorialGui speech card & keycap palette
    private static final Color COL_INK = Color.valueOf("181A24");          // Crisp 1px pixel border & key label
    private static final Color COL_CARD_FILL = Color.valueOf("F4F2E8");    // Cream / off-white speech card fill
    private static final Color COL_CARD_BEVEL = Color.valueOf("D4D0C2");   // Soft inner bottom bevel
    private static final Color COL_CARD_HILITE = Color.valueOf("FFFFFF");  // Top interior crisp edge
    private static final Color COL_KEY_SKIRT = Color.valueOf("2A3042");    // 3D dark slate keycap skirt
    private static final Color COL_KEY_FACE = Color.valueOf("FFFFFF");     // Crisp white keycap face
    private static final Color COL_KEY_BEVEL = Color.valueOf("CBD3E0");    // Subtle lower keycap face bevel
    private static final Color COL_VERB_INK = Color.valueOf("222738");     // Action verb uppercase ink
    private static final Color COL_CONNECTOR = Color.valueOf("666E82");    // Crisp pixel '/' or '+' connector
    private static final Color COL_SHADOW = new Color(0.05f, 0.07f, 0.11f, 0.48f);

    private final PixelArtFont pixelFont;
    private final Texture whitePixel;
    private final ShapeRenderer shapeRenderer = new ShapeRenderer();
    private final Matrix4 screenProjection = new Matrix4();
    private final Vector3 projected = new Vector3();
    private final Vector3 pointerProjected = new Vector3();
    private final Color tmpColor = new Color();
    private final Color tmpShadow = new Color();

    private float animTime = 0f;

    public WorldHintRenderer() {
        this.pixelFont = new PixelArtFont();
        Pixmap pm = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pm.setColor(Color.WHITE);
        pm.fill();
        this.whitePixel = new Texture(pm);
        this.whitePixel.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        pm.dispose();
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
     * renders those with spring-animated frog tether speech bubbles.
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
     * Renders a single authentic Celeste {@code BirdTutorialGui} pixel-art speech bubble with
     * 3D beveled pixel-art keyboard keycaps and crisp 5x7 uppercase action verbs.
     * Shared by both {@link WorldHintRenderer} and {@link TutorialFrogRenderer}.
     * Call OUTSIDE {@code batch.begin() ... batch.end()}.
     */
    public void renderKeycapBadge(
            SpriteBatch batch, OrthographicCamera worldCamera,
            float worldX, float worldY,
            String key1, String label1,
            String key2, String label2,
            float animScale, float alpha, int seedIdx
    ) {
        renderKeycapBadge(batch, worldCamera, worldX, worldY, worldX, key1, label1, key2, label2, animScale, alpha, seedIdx);
    }

    /**
     * Renders a pixel-art tutorial speech bubble anchored at {@code (worldX, worldY)} with its
     * downward pixel pointer tail aimed cleanly at {@code pointerWorldX} (e.g., the perched Tutorial Frog).
     */
    public void renderKeycapBadge(
            SpriteBatch batch, OrthographicCamera worldCamera,
            float worldX, float worldY,
            float pointerWorldX,
            String key1, String label1,
            String key2, String label2,
            float animScale, float alpha, int seedIdx
    ) {
        if (alpha <= 0.02f || animScale <= 0.05f || key1 == null) return;
        int screenW = Gdx.graphics.getWidth();
        int screenH = Gdx.graphics.getHeight();
        if (screenW <= 0 || screenH <= 0) return;

        // Clean integer virtual pixel unit (2px @ 720p, 3px @ 1080p)
        float baseScale = MathUtils.clamp(screenH / 720.0f, 0.85f, 1.8f);
        float baseP = Math.max(1f, Math.round(2.0f * baseScale));
        // Snap to exact integer pixel size once pop-in settles for razor-sharp pixel art
        float p = (Math.abs(animScale - 1.0f) < 0.03f) ? baseP : Math.max(1f, baseP * animScale);

        String k1Raw = key1.trim().toUpperCase();
        String l1 = (label1 != null) ? label1.trim().toUpperCase() : "";
        boolean hasSecond = key2 != null && !key2.trim().isEmpty() && label2 != null && !label2.trim().isEmpty();
        String k2Raw = hasSecond ? key2.trim().toUpperCase() : "";
        String l2 = hasSecond ? label2.trim().toUpperCase() : "";

        // Split compound keycaps like "A/D" into crisp individual keycaps [A] / [D]
        String[] k1Parts = splitKeys(k1Raw);
        String[] k2Parts = hasSecond ? splitKeys(k2Raw) : null;

        // Measure in virtual pixel units (1 unit = p screen pixels)
        int padX = 6;
        int padY = 5;
        int keyPadX = 3;
        int keyTopPad = 2;
        int keyBotPad = 2; // space below glyph on key face
        int keyBevelH = 1; // #CBD3E0 lower face bevel
        int keySkirtH = 2; // #2A3042 dark 3D keycap skirt
        int keyBorder = 1; // #181A24 outline
        // Total keycap height = topBorder(1) + topPad(2) + glyph(7) + botPad(2) + bevel(1) + skirt(2) + botBorder(1) = 16
        int keyTotalH = keyBorder + keyTopPad + PixelArtFont.GLYPH_H + keyBotPad + keyBevelH + keySkirtH + keyBorder;
        int gapKeyConnector = 2;
        int gapKeyToVerb = 5;
        int gapPairs = 7;

        int pair1W = measureKeyGroupWidth(k1Parts, keyPadX, keyBorder, gapKeyConnector);
        int verb1W = l1.isEmpty() ? 0 : measureVirtualTextWidth(l1);
        int group1W = pair1W + (verb1W > 0 ? gapKeyToVerb + verb1W : 0);

        int pair2W = 0;
        int verb2W = 0;
        int group2W = 0;
        if (hasSecond) {
            pair2W = measureKeyGroupWidth(k2Parts, keyPadX, keyBorder, gapKeyConnector);
            verb2W = measureVirtualTextWidth(l2);
            group2W = pair2W + (verb2W > 0 ? gapKeyToVerb + verb2W : 0);
        }

        int contentW = group1W + (hasSecond ? (gapPairs + PixelArtFont.GLYPH_W + gapPairs + group2W) : 0);
        int cardWUnits = contentW + padX * 2;
        int cardHUnits = keyTotalH + padY * 2;

        float cardW = cardWUnits * p;
        float cardH = cardHUnits * p;

        // Project world anchor & pointer target to screen pixels
        projected.set(worldX, worldY, 0f);
        worldCamera.project(projected);
        pointerProjected.set(pointerWorldX, worldY, 0f);
        worldCamera.project(pointerProjected);

        // Gentle Celeste pixel-snapped vertical bob
        float bobUnits = MathUtils.sin(animTime * 2.8f + seedIdx * 1.4f) * 1.5f;
        float bobY = Math.round(bobUnits) * p;

        float safeMargin = 18f * baseScale;
        float topSafeMargin = 74f * baseScale; // Keeps tutorial bubbles cleanly below top-left HP/Dash HUD

        float rawCardX = projected.x - cardW * 0.5f;
        float rawCardY = projected.y - cardH * 0.5f + bobY;
        float cardX = Math.round(MathUtils.clamp(rawCardX, safeMargin, Math.max(safeMargin, screenW - cardW - safeMargin)));
        float cardY = Math.round(MathUtils.clamp(rawCardY, safeMargin + 6f * p, Math.max(safeMargin + 6f * p, screenH - cardH - topSafeMargin)));

        // Pointer notch X in virtual pixel units relative to cardX, aimed directly at the frog
        float minPtrX = cardX + 7f * p;
        float maxPtrX = cardX + cardW - 7f * p;
        float ptrScreenX = MathUtils.clamp(pointerProjected.x, minPtrX, maxPtrX);
        int ptrUnitX = Math.round((ptrScreenX - cardX) / p);
        ptrUnitX = MathUtils.clamp(ptrUnitX, 6, Math.max(6, cardWUnits - 7));

        // Subtle keycap press-bounce pulse on the primary key
        boolean keyPressed = MathUtils.sin(animTime * 4.2f + seedIdx * 1.3f) > 0.72f;

        screenProjection.setToOrtho2D(0, 0, screenW, screenH);
        batch.setProjectionMatrix(screenProjection);
        batch.begin();

        // 1. Crisp pixel-art cream/off-white speech bubble card + downward pointer tail
        drawSpeechCard(batch, cardX, cardY, cardWUnits, cardHUnits, ptrUnitX, p, alpha);

        // 2. Content inside the bubble (3D beveled pixel keycaps + uppercase action verbs)
        int curUnitX = padX;
        int keyUnitY = padY;
        // Vertically center 7px verb against the 16px keycap (aligned with keycap face center)
        int verbUnitY = padY + 5;

        curUnitX = drawKeyGroup(batch, cardX, cardY, curUnitX, keyUnitY, k1Parts, keyPadX, keyBorder,
                keyTopPad, keyBotPad, keyBevelH, keySkirtH, gapKeyConnector, p, alpha, keyPressed);

        if (verb1W > 0) {
            curUnitX += gapKeyToVerb;
            drawVerb(batch, l1, cardX + curUnitX * p, cardY + verbUnitY * p, p, alpha);
            curUnitX += verb1W;
        }

        if (hasSecond) {
            curUnitX += gapPairs;
            // Crisp pixel '+' connector between dual-action pairs (e.g., [A]/[D] MOVE + [SPACE] JUMP)
            tmpColor.set(COL_CONNECTOR.r, COL_CONNECTOR.g, COL_CONNECTOR.b, alpha);
            pixelFont.draw(batch, "+", cardX + curUnitX * p, cardY + verbUnitY * p, p, tmpColor);
            curUnitX += PixelArtFont.GLYPH_W + gapPairs;

            curUnitX = drawKeyGroup(batch, cardX, cardY, curUnitX, keyUnitY, k2Parts, keyPadX, keyBorder,
                    keyTopPad, keyBotPad, keyBevelH, keySkirtH, gapKeyConnector, p, alpha, false);

            if (verb2W > 0) {
                curUnitX += gapKeyToVerb;
                drawVerb(batch, l2, cardX + curUnitX * p, cardY + verbUnitY * p, p, alpha);
            }
        }

        batch.setColor(Color.WHITE);
        batch.end();
    }

    private String[] splitKeys(String keyText) {
        if (keyText.contains("/") && keyText.length() > 1) {
            String[] raw = keyText.split("/");
            int nonEmpty = 0;
            for (String s : raw) {
                if (!s.trim().isEmpty()) nonEmpty++;
            }
            if (nonEmpty > 1) {
                String[] out = new String[nonEmpty];
                int idx = 0;
                for (String s : raw) {
                    String t = s.trim();
                    if (!t.isEmpty()) out[idx++] = t;
                }
                return out;
            }
        }
        return new String[]{keyText};
    }

    private int measureVirtualTextWidth(String text) {
        if (text == null || text.isEmpty()) return 0;
        return text.length() * PixelArtFont.ADVANCE_X - 1;
    }

    private int measureSingleKeyWidth(String keyLabel, int keyPadX, int keyBorder) {
        int textW = measureVirtualTextWidth(keyLabel);
        int innerW = Math.max(textW + keyPadX * 2, 11); // minimum crisp square keycap for single chars like A, D, X, E, F
        return innerW + keyBorder * 2;
    }

    private int measureKeyGroupWidth(String[] parts, int keyPadX, int keyBorder, int gapConnector) {
        int total = 0;
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) {
                total += gapConnector + PixelArtFont.GLYPH_W + gapConnector;
            }
            total += measureSingleKeyWidth(parts[i], keyPadX, keyBorder);
        }
        return total;
    }

    private int drawKeyGroup(SpriteBatch batch, float cardX, float cardY, int startUnitX, int keyUnitY,
                             String[] parts, int keyPadX, int keyBorder, int keyTopPad, int keyBotPad,
                             int keyBevelH, int keySkirtH, int gapConnector,
                             float p, float alpha, boolean pressed) {
        int curX = startUnitX;
        int connectorUnitY = keyUnitY + 5;
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) {
                curX += gapConnector;
                tmpColor.set(COL_CONNECTOR.r, COL_CONNECTOR.g, COL_CONNECTOR.b, alpha);
                pixelFont.draw(batch, "/", cardX + curX * p, cardY + connectorUnitY * p, p, tmpColor);
                curX += PixelArtFont.GLYPH_W + gapConnector;
            }
            int kw = measureSingleKeyWidth(parts[i], keyPadX, keyBorder);
            drawPixelKeycap(batch, cardX + curX * p, cardY + keyUnitY * p, kw,
                    keyBorder, keyTopPad, keyBotPad, keyBevelH, keySkirtH,
                    parts[i], p, alpha, pressed && i == 0);
            curX += kw;
        }
        return curX;
    }

    /**
     * Draws a crisp pixel-art Celeste {@code BirdTutorialGui} cream speech bubble with
     * 1px notched rounded corners, `#181A24` outline, `#D4D0C2` soft bottom inner bevel,
     * and a crisp pixel-art downward pointer notch right above the Tutorial Frog.
     */
    private void drawSpeechCard(SpriteBatch batch, float x, float y, int w, int h, int ptrX, float p, float alpha) {
        // Soft pixel-stepped drop shadow (offset +1 right, -1 down)
        setColorAlpha(batch, COL_SHADOW, alpha * COL_SHADOW.a);
        fillPix(batch, x, y, 2, -1, w - 3, h - 1, p);
        fillPix(batch, x, y, 1, 0, w - 1, h - 3, p);
        // Shadow under pointer tip
        fillPix(batch, x, y, ptrX - 2, -2, 5, 1, p);
        fillPix(batch, x, y, ptrX - 1, -3, 3, 1, p);
        fillPix(batch, x, y, ptrX, -4, 1, 1, p);

        // Main cream fill (#F4F2E8) with notched pixel corners (cut 1x1 from each corner)
        setColorAlpha(batch, COL_CARD_FILL, alpha);
        fillPix(batch, x, y, 1, 1, w - 2, h - 2, p);

        // Subtle crisp white interior top highlight (#FFFFFF)
        setColorAlpha(batch, COL_CARD_HILITE, alpha * 0.85f);
        fillPix(batch, x, y, 2, h - 2, w - 4, 1, p);

        // Soft inner bottom bevel (#D4D0C2) along bottom & right interior edge
        setColorAlpha(batch, COL_CARD_BEVEL, alpha);
        fillPix(batch, x, y, 2, 1, w - 4, 2, p);
        fillPix(batch, x, y, w - 2, 2, 1, h - 4, p);

        // Crisp 1px dark border (#181A24) with notched pixel-art corners
        setColorAlpha(batch, COL_INK, alpha);
        // Top & bottom edges (inset by 2px at corners for rounded pixel look)
        fillPix(batch, x, y, 2, h - 1, w - 4, 1, p);
        fillPix(batch, x, y, 2, 0, w - 4, 1, p);
        // Left & right edges
        fillPix(batch, x, y, 0, 2, 1, h - 4, p);
        fillPix(batch, x, y, w - 1, 2, 1, h - 4, p);
        // 4 diagonal corner pixels
        fillPix(batch, x, y, 1, h - 2, 1, 1, p);
        fillPix(batch, x, y, w - 2, h - 2, 1, 1, p);
        fillPix(batch, x, y, 1, 1, 1, 1, p);
        fillPix(batch, x, y, w - 2, 1, 1, 1, p);

        // Crisp pixel-art downward pointer notch centered at ptrX
        // Open the bottom border under the pointer
        setColorAlpha(batch, COL_CARD_FILL, alpha);
        fillPix(batch, x, y, ptrX - 2, 0, 5, 2, p);
        fillPix(batch, x, y, ptrX - 2, -1, 5, 1, p);
        fillPix(batch, x, y, ptrX - 1, -2, 3, 1, p);
        fillPix(batch, x, y, ptrX, -3, 1, 1, p);

        // Inner bevel tint inside pointer
        setColorAlpha(batch, COL_CARD_BEVEL, alpha);
        fillPix(batch, x, y, ptrX + 1, -1, 1, 1, p);
        fillPix(batch, x, y, ptrX, -2, 1, 1, p);

        // Crisp 1px dark pixel outline framing the downward pointer notch
        setColorAlpha(batch, COL_INK, alpha);
        fillPix(batch, x, y, ptrX - 3, 0, 1, 1, p);
        fillPix(batch, x, y, ptrX + 3, 0, 1, 1, p);
        fillPix(batch, x, y, ptrX - 3, -1, 1, 1, p);
        fillPix(batch, x, y, ptrX + 3, -1, 1, 1, p);
        fillPix(batch, x, y, ptrX - 2, -2, 1, 1, p);
        fillPix(batch, x, y, ptrX + 2, -2, 1, 1, p);
        fillPix(batch, x, y, ptrX - 1, -3, 1, 1, p);
        fillPix(batch, x, y, ptrX + 1, -3, 1, 1, p);
        fillPix(batch, x, y, ptrX, -4, 1, 1, p);
    }

    /**
     * Draws a crisp 3D beveled pixel-art keyboard keycap sprite:
     * `#181A24` 1px outline, `#2A3042` dark slate 3D skirt, `#FFFFFF` key face,
     * `#CBD3E0` lower face bevel, and crisp centered {@link PixelArtFont} key label.
     */
    private void drawPixelKeycap(SpriteBatch batch, float x, float y, int w,
                                 int border, int topPad, int botPad, int bevelH, int skirtH,
                                 String label, float p, float alpha, boolean pressed) {
        int h = border + topPad + PixelArtFont.GLYPH_H + botPad + bevelH + skirtH + border;
        int pressShift = pressed ? 1 : 0; // depresses top face 1 virtual pixel on pulse!
        int curSkirt = Math.max(1, skirtH - pressShift);
        int topY = h - pressShift;

        // 1px dark outline (#181A24) with subtle notched corners
        setColorAlpha(batch, COL_INK, alpha);
        fillPix(batch, x, y, 1, 0, w - 2, topY, p);
        fillPix(batch, x, y, 0, 1, w, topY - 2, p);

        // Dark slate 3D keycap skirt (#2A3042)
        setColorAlpha(batch, COL_KEY_SKIRT, alpha);
        fillPix(batch, x, y, 1, 1, w - 2, curSkirt, p);

        // Lower keycap face bevel (#CBD3E0)
        int faceBottom = 1 + curSkirt;
        setColorAlpha(batch, COL_KEY_BEVEL, alpha);
        fillPix(batch, x, y, 1, faceBottom, w - 2, bevelH, p);

        // Crisp white/cream keycap top face (#FFFFFF)
        int faceTopH = topY - 1 - (faceBottom + bevelH);
        setColorAlpha(batch, COL_KEY_FACE, alpha);
        fillPix(batch, x, y, 1, faceBottom + bevelH, w - 2, faceTopH, p);

        // Centered pixel-art key label in crisp dark ink (#181A24)
        int textW = measureVirtualTextWidth(label);
        float textX = x + ((w - textW) * 0.5f) * p;
        float textY = y + (faceBottom + bevelH + botPad) * p;
        tmpColor.set(COL_INK.r, COL_INK.g, COL_INK.b, alpha);
        pixelFont.draw(batch, label, textX, textY, p, tmpColor);
    }

    private void drawVerb(SpriteBatch batch, String verb, float x, float y, float p, float alpha) {
        tmpColor.set(COL_VERB_INK.r, COL_VERB_INK.g, COL_VERB_INK.b, alpha);
        tmpShadow.set(COL_CARD_BEVEL.r, COL_CARD_BEVEL.g, COL_CARD_BEVEL.b, alpha * 0.85f);
        pixelFont.drawWithShadow(batch, verb, x, y, p, tmpColor, tmpShadow);
    }

    private void fillPix(SpriteBatch batch, float ox, float oy, int ux, int uy, int uw, int uh, float p) {
        if (uw <= 0 || uh <= 0) return;
        batch.draw(whitePixel, ox + ux * p, oy + uy * p, uw * p, uh * p);
    }

    private void setColorAlpha(SpriteBatch batch, Color c, float alpha) {
        batch.setColor(c.r, c.g, c.b, alpha);
    }

    public void renderBanner(SpriteBatch batch, String title, String subtitle, float alpha) {
        if (alpha <= 0.01f || title == null) return;
        int screenW = Gdx.graphics.getWidth();
        int screenH = Gdx.graphics.getHeight();
        float baseScale = MathUtils.clamp(screenH / 720.0f, 0.85f, 1.8f);
        float titleP = Math.max(2f, Math.round(3.0f * baseScale));
        float subP = Math.max(1f, Math.round(2.0f * baseScale));

        screenProjection.setToOrtho2D(0, 0, screenW, screenH);
        batch.setProjectionMatrix(screenProjection);
        batch.begin();

        String upperTitle = title.toUpperCase();
        float tw = pixelFont.measureWidth(upperTitle, titleP);
        float tx = (screenW - tw) * 0.5f;
        float ty = screenH * 0.82f;

        tmpColor.set(1.0f, 0.93f, 0.58f, alpha);
        tmpShadow.set(0.06f, 0.08f, 0.12f, alpha * 0.92f);
        pixelFont.drawOutlined(batch, upperTitle, tx, ty, titleP, tmpColor, tmpShadow);

        if (subtitle != null && !subtitle.isEmpty()) {
            String upperSub = subtitle.toUpperCase();
            float sw = pixelFont.measureWidth(upperSub, subP);
            float sx = (screenW - sw) * 0.5f;
            float sy = ty - (pixelFont.getLineHeight(subP) + 12f * baseScale);
            tmpColor.set(0.88f, 0.97f, 0.92f, alpha * 0.94f);
            tmpShadow.set(0.05f, 0.07f, 0.11f, alpha * 0.88f);
            pixelFont.drawOutlined(batch, upperSub, sx, sy, subP, tmpColor, tmpShadow);
        }

        batch.setColor(Color.WHITE);
        batch.end();
    }

    public void renderHud(SpriteBatch batch, int hp, int maxHp, int dashes, int maxDashes,
                          boolean bossAwake, int bossHp, int bossMaxHp, String bossName) {
        int screenW = Gdx.graphics.getWidth();
        int screenH = Gdx.graphics.getHeight();
        if (screenW <= 0 || screenH <= 0 || maxHp <= 0) return;

        float uiScale = MathUtils.clamp(screenH / 720.0f, 0.85f, 1.8f);
        float hudFontP = Math.max(1f, Math.round(2.0f * uiScale));
        screenProjection.setToOrtho2D(0, 0, screenW, screenH);
        float margin = 18f * uiScale;

        // Top-left Player HP pill + Dash pips
        float pipSize = 14f * uiScale;
        float pipGap = 8f * uiScale;
        float padX = 12f * uiScale;
        float padY = 9f * uiScale;
        float labelW = pixelFont.measureWidth("HP", hudFontP) + 10f * uiScale;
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

        // Crisp pixel-art text labels
        batch.setProjectionMatrix(screenProjection);
        batch.begin();
        float hpTextY = hudY + (hudH - pixelFont.getLineHeight(hudFontP)) * 0.5f;
        tmpColor.set(0.90f, 0.98f, 0.94f, 0.96f);
        tmpShadow.set(0.03f, 0.06f, 0.08f, 0.90f);
        pixelFont.drawWithShadow(batch, "HP", hudX + padX, hpTextY, hudFontP, tmpColor, tmpShadow);

        if (bossAwake && bossName != null) {
            String upperBoss = bossName.toUpperCase();
            float bw = pixelFont.measureWidth(upperBoss, hudFontP);
            tmpColor.set(1.0f, 0.93f, 0.70f, 0.96f);
            pixelFont.drawOutlined(batch, upperBoss, (screenW - bw) * 0.5f, bossBarY + bossBarH + 10f * uiScale, hudFontP, tmpColor, tmpShadow);
        }
        batch.setColor(Color.WHITE);
        batch.end();
    }

    public void dispose() {
        pixelFont.dispose();
        whitePixel.dispose();
        shapeRenderer.dispose();
    }
}
