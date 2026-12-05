package com.Ruinfall.frontend.visuals;

import com.Ruinfall.frontend.systems.GameSettings;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Rectangle;

/**
 * Procedural LibGDX UI renderer & input handler for:
 * - Atmospheric RUINFALL Title Screen
 * - Main Menu (Play / Level Select, Options, Quit)
 * - In-Game Pause Mini-Menu (Resume, Restart Level, Options, Quit to Main Menu)
 * - Shared Options Panel (Master/Music/SFX volume, Resolution, Fullscreen, VFX intensity)
 * - Dedicated two-column Keyboard Controls Sub-Window
 */
public class MenuOverlayRenderer {
    public enum MenuAction {
        NONE,
        OPEN_MAIN_MENU,
        START_STAGE_1,
        START_STAGE_2,
        RESUME,
        RESTART_LEVEL,
        DISPLAY_MODE_CHANGED,
        QUIT_TO_MENU,
        QUIT_APP
    }

    private enum MainView {
        ROOT,
        LEVEL_SELECT,
        OPTIONS
    }

    private enum PauseView {
        ROOT,
        OPTIONS
    }

    private static final Color COL_BTN_SEL_OUTLINE = new Color(0.95f, 0.88f, 0.45f, 0.95f);
    private static final Color COL_BTN_DIM_OUTLINE = new Color(0.24f, 0.42f, 0.44f, 0.65f);
    private static final Color COL_BTN_DIM_TEXT = new Color(0.76f, 0.88f, 0.86f, 0.94f);
    private static final Color COL_OPT_DIM_TEXT = new Color(0.82f, 0.92f, 0.90f, 0.95f);
    private static final Color COL_OPT_RES_VAL = new Color(0.95f, 0.90f, 0.52f, 1f);
    private static final Color COL_OPT_MODE_VAL = new Color(0.55f, 0.96f, 0.82f, 1f);
    private static final Color COL_OPT_VFX_VAL = new Color(0.45f, 0.96f, 0.92f, 1f);
    private static final Color COL_OPT_CTRL_VAL = new Color(0.45f, 0.98f, 0.85f, 1f);
    private static final Color COL_RESET_SEL = new Color(1.0f, 0.72f, 0.45f, 1f);
    private static final Color COL_RESET_DIM = new Color(0.85f, 0.74f, 0.65f, 0.95f);
    private static final Color COL_BACK_DIM = new Color(0.78f, 0.92f, 0.86f, 0.95f);
    private static final Color COL_CTRL_SUB_WAIT = new Color(1.0f, 0.82f, 0.32f, 1f);
    private static final Color COL_CTRL_SUB_IDLE = new Color(0.62f, 0.88f, 0.82f, 0.92f);
    private static final Color COL_CTRL_DIM_TEXT = new Color(0.80f, 0.90f, 0.90f, 0.95f);
    private static final Color COL_CTRL_KEY_WAIT = new Color(1.0f, 0.84f, 0.30f, 1f);
    private static final Color COL_CTRL_KEY_IDLE = new Color(0.95f, 0.90f, 0.54f, 1f);

    private ShapeRenderer shapeRenderer;
    private BitmapFont font;
    private final GlyphLayout layout = new GlyphLayout();
    private final Matrix4 screenProjection = new Matrix4();

    private MainView mainView = MainView.ROOT;
    private PauseView pauseView = PauseView.ROOT;
    private boolean inControlsSubwindow = false;
    private int selectedIndex = 0;
    private float animTime = 0f;
    private float titleGraceTimer = 0f;

    private GameSettings.Action awaitingKeybind = null;
    private final Rectangle[] rowHitRects = new Rectangle[20];
    private final Rectangle[] minusHitRects = new Rectangle[3];
    private final Rectangle[] plusHitRects = new Rectangle[3];
    private final Rectangle[] sliderHitRects = new Rectangle[3];

    public MenuOverlayRenderer() {
        for (int i = 0; i < rowHitRects.length; i++) {
            rowHitRects[i] = new Rectangle();
        }
        for (int i = 0; i < 3; i++) {
            minusHitRects[i] = new Rectangle();
            plusHitRects[i] = new Rectangle();
            sliderHitRects[i] = new Rectangle();
        }
    }

    private void ensureGraphics() {
        if (shapeRenderer == null) {
            shapeRenderer = new ShapeRenderer();
        }
        if (font == null) {
            font = new BitmapFont();
        }
    }

    public void resetTitleState() {
        titleGraceTimer = 0.25f;
        awaitingKeybind = null;
    }

    public void resetMainMenuState() {
        mainView = MainView.ROOT;
        inControlsSubwindow = false;
        selectedIndex = 0;
        awaitingKeybind = null;
    }

    public void resetPauseState() {
        pauseView = PauseView.ROOT;
        inControlsSubwindow = false;
        selectedIndex = 0;
        awaitingKeybind = null;
    }

    public boolean isAwaitingKeybind() {
        return awaitingKeybind != null;
    }

    public boolean isInControlsSubwindow() {
        return inControlsSubwindow;
    }

    public void closeControlsSubwindow() {
        inControlsSubwindow = false;
        awaitingKeybind = null;
        selectedIndex = 6;
    }

    public boolean isInPauseSubmenu() {
        return pauseView != PauseView.ROOT;
    }

    public void backToPauseRoot() {
        pauseView = PauseView.ROOT;
        inControlsSubwindow = false;
        selectedIndex = 2;
        awaitingKeybind = null;
    }

    public void update(float dt) {
        animTime += dt;
        if (titleGraceTimer > 0f) {
            titleGraceTimer = Math.max(0f, titleGraceTimer - dt);
        }
    }

    // ------------------------------------------------------------------ //
    //  Title Screen
    // ------------------------------------------------------------------ //

    public MenuAction pollTitleInput() {
        if (titleGraceTimer > 0f) {
            return MenuAction.NONE;
        }
        if (Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)
            || Gdx.input.isButtonJustPressed(Input.Buttons.RIGHT)
            || Gdx.input.isKeyJustPressed(Input.Keys.ANY_KEY)) {
            resetMainMenuState();
            return MenuAction.OPEN_MAIN_MENU;
        }
        return MenuAction.NONE;
    }

    public void renderTitleScreen(SpriteBatch batch, float time) {
        ensureGraphics();
        int screenW = Gdx.graphics.getWidth();
        int screenH = Gdx.graphics.getHeight();
        if (screenW <= 0 || screenH <= 0) return;

        float uiScale = MathUtils.clamp(screenH / 720.0f, 0.85f, 1.8f);
        screenProjection.setToOrtho2D(0, 0, screenW, screenH);
        float bob = MathUtils.sin(time * 2.1f) * 6f * uiScale;
        float pulse = 0.5f + 0.5f * MathUtils.sin(time * 3.8f);

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.setProjectionMatrix(screenProjection);

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        // Subtle vignette backdrop band behind title
        shapeRenderer.setColor(0.02f, 0.05f, 0.08f, 0.62f);
        shapeRenderer.rect(0f, screenH * 0.30f, screenW, screenH * 0.42f);

        // Glowing cave-crystal emblem shards above title
        float cx = screenW * 0.5f;
        float cy = screenH * 0.68f + bob;
        float shardS = 26f * uiScale;
        shapeRenderer.setColor(0.28f, 0.85f, 0.92f, 0.22f + 0.14f * pulse);
        shapeRenderer.circle(cx, cy, shardS * 2.1f, 28);
        shapeRenderer.setColor(0.36f, 0.94f, 0.78f, 0.92f);
        shapeRenderer.triangle(cx, cy + shardS * 1.4f, cx - shardS * 0.55f, cy, cx + shardS * 0.55f, cy);
        shapeRenderer.setColor(0.22f, 0.72f, 0.88f, 0.88f);
        shapeRenderer.triangle(cx, cy - shardS * 1.1f, cx - shardS * 0.55f, cy, cx + shardS * 0.55f, cy);
        shapeRenderer.setColor(0.55f, 0.96f, 0.84f, 0.80f);
        shapeRenderer.triangle(cx - shardS * 0.9f, cy + shardS * 0.6f, cx - shardS * 1.25f, cy - shardS * 0.3f, cx - shardS * 0.55f, cy - shardS * 0.3f);
        shapeRenderer.triangle(cx + shardS * 0.9f, cy + shardS * 0.6f, cx + shardS * 0.55f, cy - shardS * 0.3f, cx + shardS * 1.25f, cy - shardS * 0.3f);

        // Crisp accent rule under title
        float ruleW = Math.min(460f * uiScale, screenW * 0.68f);
        shapeRenderer.setColor(0.38f, 0.88f, 0.72f, 0.72f);
        shapeRenderer.rect(cx - ruleW * 0.5f, screenH * 0.485f, ruleW, 2.5f * uiScale);
        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        batch.setProjectionMatrix(screenProjection);
        batch.begin();

        font.getData().setScale(3.6f * uiScale);
        layout.setText(font, "RUINFALL");
        float tx = (screenW - layout.width) * 0.5f;
        float ty = screenH * 0.58f + bob * 0.45f;
        font.setColor(0.02f, 0.04f, 0.06f, 0.92f);
        font.draw(batch, layout, tx + 3f * uiScale, ty - 3f * uiScale);
        font.setColor(0.84f, 0.98f, 0.92f, 1.0f);
        font.draw(batch, layout, tx, ty);

        font.getData().setScale(1.05f * uiScale);
        String sub = "CRYSTAL CAVERN ACTION PLATFORMER";
        layout.setText(font, sub);
        font.setColor(0.45f, 0.90f, 0.82f, 0.92f);
        font.draw(batch, layout, (screenW - layout.width) * 0.5f, screenH * 0.455f);

        font.getData().setScale(1.25f * uiScale);
        String prompt = "PRESS ANY KEY OR CLICK TO START";
        layout.setText(font, prompt);
        font.setColor(1.0f, 0.92f, 0.54f, 0.50f + 0.50f * pulse);
        font.draw(batch, layout, (screenW - layout.width) * 0.5f, screenH * 0.34f);

        font.getData().setScale(1.0f);
        font.setColor(Color.WHITE);
        batch.end();
    }

    // ------------------------------------------------------------------ //
    //  Main Menu & Level Select
    // ------------------------------------------------------------------ //

    public MenuAction updateAndRenderMainMenu(SpriteBatch batch) {
        ensureGraphics();
        if (mainView == MainView.OPTIONS) {
            MenuAction optResult = renderAndPollOptions(batch, false);
            if (optResult == MenuAction.RESUME) {
                mainView = MainView.ROOT;
                inControlsSubwindow = false;
                selectedIndex = 1;
                return MenuAction.NONE;
            }
            return optResult;
        }

        if (mainView == MainView.LEVEL_SELECT) {
            String[] labels = {
                "TUTORIAL: STAGE 1 - LUSH CAVERNS",
                "BOSS FIGHT: STAGE 2 - FAKE DRAGON",
                "BACK"
            };
            int clicked = renderButtonCard(batch, "SELECT STAGE", "CHOOSE YOUR DESCENT", labels, false);
            if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
                mainView = MainView.ROOT;
                selectedIndex = 0;
                return MenuAction.NONE;
            }
            if (clicked == 0) return MenuAction.START_STAGE_1;
            if (clicked == 1) return MenuAction.START_STAGE_2;
            if (clicked == 2) {
                mainView = MainView.ROOT;
                selectedIndex = 0;
            }
            return MenuAction.NONE;
        }

        String[] rootLabels = {
            "PLAY / LEVEL SELECT",
            "OPTIONS",
            "QUIT"
        };
        int clicked = renderButtonCard(batch, "RUINFALL", "MAIN MENU", rootLabels, false);
        if (clicked == 0) {
            mainView = MainView.LEVEL_SELECT;
            selectedIndex = 0;
        } else if (clicked == 1) {
            mainView = MainView.OPTIONS;
            selectedIndex = 0;
        } else if (clicked == 2) {
            return MenuAction.QUIT_APP;
        }
        return MenuAction.NONE;
    }

    // ------------------------------------------------------------------ //
    //  Pause Mini-Menu
    // ------------------------------------------------------------------ //

    public MenuAction updateAndRenderPauseMenu(SpriteBatch batch) {
        ensureGraphics();
        if (pauseView == PauseView.OPTIONS) {
            MenuAction optResult = renderAndPollOptions(batch, true);
            if (optResult == MenuAction.RESUME) {
                backToPauseRoot();
                return MenuAction.NONE;
            }
            return optResult;
        }

        String[] pauseLabels = {
            "RESUME",
            "RESTART LEVEL",
            "OPTIONS",
            "QUIT TO MAIN MENU"
        };
        int clicked = renderButtonCard(batch, "PAUSED", "GAME FROZEN", pauseLabels, true);
        if (clicked == 0) return MenuAction.RESUME;
        if (clicked == 1) return MenuAction.RESTART_LEVEL;
        if (clicked == 2) {
            pauseView = PauseView.OPTIONS;
            selectedIndex = 0;
        } else if (clicked == 3) {
            return MenuAction.QUIT_TO_MENU;
        }
        return MenuAction.NONE;
    }

    // ------------------------------------------------------------------ //
    //  Shared Button Card Renderer
    // ------------------------------------------------------------------ //

    private int renderButtonCard(SpriteBatch batch, String title, String subtitle, String[] labels, boolean dimBackdrop) {
        int screenW = Gdx.graphics.getWidth();
        int screenH = Gdx.graphics.getHeight();
        if (screenW <= 0 || screenH <= 0) return -1;

        float uiScale = MathUtils.clamp(screenH / 720.0f, 0.85f, 1.75f);
        screenProjection.setToOrtho2D(0, 0, screenW, screenH);

        float panelW = Math.min(480f * uiScale, screenW * 0.82f);
        float btnH = 44f * uiScale;
        float btnGap = 12f * uiScale;
        float headerH = 86f * uiScale;
        float padX = 28f * uiScale;
        float padBottom = 26f * uiScale;
        float panelH = headerH + labels.length * btnH + Math.max(0, labels.length - 1) * btnGap + padBottom;
        float panelX = (screenW - panelW) * 0.5f;
        float panelY = (screenH - panelH) * 0.5f;

        for (int i = 0; i < labels.length; i++) {
            float bx = panelX + padX;
            float by = panelY + panelH - headerH - (i + 1) * btnH - i * btnGap;
            rowHitRects[i].set(bx, by, panelW - padX * 2f, btnH);
        }

        int activated = handleVerticalNavigation(labels.length);

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.setProjectionMatrix(screenProjection);

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        if (dimBackdrop) {
            shapeRenderer.setColor(0.01f, 0.03f, 0.05f, 0.68f);
            shapeRenderer.rect(0f, 0f, screenW, screenH);
        }
        // Drop shadow + dark slate card
        shapeRenderer.setColor(0.01f, 0.02f, 0.04f, 0.72f);
        shapeRenderer.rect(panelX + 5f * uiScale, panelY - 5f * uiScale, panelW, panelH);
        shapeRenderer.setColor(0.04f, 0.09f, 0.12f, 0.94f);
        shapeRenderer.rect(panelX, panelY, panelW, panelH);
        // Top jade-cyan bar
        shapeRenderer.setColor(0.36f, 0.88f, 0.72f, 0.88f);
        shapeRenderer.rect(panelX, panelY + panelH - 3f * uiScale, panelW, 3f * uiScale);

        for (int i = 0; i < labels.length; i++) {
            Rectangle r = rowHitRects[i];
            boolean sel = (i == selectedIndex);
            shapeRenderer.setColor(
                sel ? 0.14f : 0.07f,
                sel ? 0.30f : 0.14f,
                sel ? 0.34f : 0.18f,
                0.96f
            );
            shapeRenderer.rect(r.x, r.y, r.width, r.height);
            if (sel) {
                shapeRenderer.setColor(0.45f, 0.96f, 0.82f, 0.95f);
                shapeRenderer.rect(r.x, r.y, 4f * uiScale, r.height);
            }
        }
        shapeRenderer.end();

        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        shapeRenderer.setColor(0.32f, 0.72f, 0.66f, 0.60f);
        shapeRenderer.rect(panelX, panelY, panelW, panelH);
        for (int i = 0; i < labels.length; i++) {
            Rectangle r = rowHitRects[i];
            shapeRenderer.setColor(i == selectedIndex ? COL_BTN_SEL_OUTLINE : COL_BTN_DIM_OUTLINE);
            shapeRenderer.rect(r.x, r.y, r.width, r.height);
        }
        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        batch.setProjectionMatrix(screenProjection);
        batch.begin();

        font.getData().setScale(1.85f * uiScale);
        layout.setText(font, title);
        font.setColor(1.0f, 0.94f, 0.62f, 1.0f);
        font.draw(batch, layout, panelX + (panelW - layout.width) * 0.5f, panelY + panelH - 22f * uiScale);

        font.getData().setScale(0.92f * uiScale);
        layout.setText(font, subtitle);
        font.setColor(0.45f, 0.88f, 0.80f, 0.90f);
        font.draw(batch, layout, panelX + (panelW - layout.width) * 0.5f, panelY + panelH - 54f * uiScale);

        font.getData().setScale(1.06f * uiScale);
        for (int i = 0; i < labels.length; i++) {
            Rectangle r = rowHitRects[i];
            layout.setText(font, labels[i]);
            font.setColor(i == selectedIndex ? Color.WHITE : COL_BTN_DIM_TEXT);
            font.draw(batch, layout, r.x + (r.width - layout.width) * 0.5f, r.y + (r.height + layout.height) * 0.5f);
        }

        font.getData().setScale(1.0f);
        font.setColor(Color.WHITE);
        batch.end();

        return activated;
    }

    // ------------------------------------------------------------------ //
    //  Shared Options Panel (Audio, Resolution/Display Mode, VFX, Controls)
    // ------------------------------------------------------------------ //

    private MenuAction renderAndPollOptions(SpriteBatch batch, boolean dimBackdrop) {
        if (inControlsSubwindow) {
            return renderAndPollControlsSubwindow(batch, dimBackdrop);
        }

        int screenW = Gdx.graphics.getWidth();
        int screenH = Gdx.graphics.getHeight();
        if (screenW <= 0 || screenH <= 0) return MenuAction.NONE;

        float uiScale = MathUtils.clamp(screenH / 720.0f, 0.85f, 1.75f);
        screenProjection.setToOrtho2D(0, 0, screenW, screenH);

        GameSettings settings = GameSettings.getInstance();
        // Uncluttered 9-row Options panel:
        // 0..2: Volumes, 3: Resolution, 4: Display Mode, 5: VFX, 6: Keyboard Controls, 7: Reset, 8: Back
        final int totalRows = 9;
        final int resRow = 3;
        final int displayModeRow = 4;
        final int vfxRow = 5;
        final int controlsRow = 6;
        final int resetRow = 7;
        final int backRow = 8;

        float panelW = Math.min(600f * uiScale, screenW * 0.88f);
        float rowH = 38f * uiScale;
        float rowGap = 8f * uiScale;
        float headerH = 68f * uiScale;
        float padX = 28f * uiScale;
        float padBot = 22f * uiScale;
        float panelH = headerH + totalRows * rowH + (totalRows - 1) * rowGap + padBot;
        float panelX = (screenW - panelW) * 0.5f;
        float panelY = (screenH - panelH) * 0.5f;

        for (int i = 0; i < totalRows; i++) {
            float ry = panelY + panelH - headerH - (i + 1) * rowH - i * rowGap;
            rowHitRects[i].set(panelX + padX, ry, panelW - padX * 2f, rowH);
            if (i < 3) {
                float rightEdge = panelX + panelW - padX - 10f * uiScale;
                float btnW = 28f * uiScale;
                float barW = 165f * uiScale;
                plusHitRects[i].set(rightEdge - btnW, ry + 5f * uiScale, btnW, rowH - 10f * uiScale);
                sliderHitRects[i].set(rightEdge - btnW - 10f * uiScale - barW, ry + 7f * uiScale, barW, rowH - 14f * uiScale);
                minusHitRects[i].set(sliderHitRects[i].x - 10f * uiScale - btnW, ry + 5f * uiScale, btnW, rowH - 10f * uiScale);
            }
        }

        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            return MenuAction.RESUME;
        }

        MenuAction pendingAction = MenuAction.NONE;

        boolean clickedMouse = Gdx.input.isButtonJustPressed(Input.Buttons.LEFT);
        float mouseX = Gdx.input.getX();
        float mouseY = screenH - Gdx.input.getY();
        boolean handledVolClick = false;
        if (clickedMouse) {
            for (int i = 0; i < 3; i++) {
                if (minusHitRects[i].contains(mouseX, mouseY)) {
                    adjustVolume(settings, i, -0.10f);
                    selectedIndex = i;
                    handledVolClick = true;
                    break;
                }
                if (plusHitRects[i].contains(mouseX, mouseY)) {
                    adjustVolume(settings, i, 0.10f);
                    selectedIndex = i;
                    handledVolClick = true;
                    break;
                }
                if (sliderHitRects[i].contains(mouseX, mouseY)) {
                    float pct = MathUtils.clamp((mouseX - sliderHitRects[i].x) / sliderHitRects[i].width, 0f, 1f);
                    setVolume(settings, i, Math.round(pct * 10f) / 10f);
                    selectedIndex = i;
                    handledVolClick = true;
                    break;
                }
            }
        }

        int activated = handledVolClick ? -1 : handleVerticalNavigation(totalRows);

        int horiz = 0;
        if (Gdx.input.isKeyJustPressed(Input.Keys.LEFT) || Gdx.input.isKeyJustPressed(Input.Keys.A)) horiz = -1;
        if (Gdx.input.isKeyJustPressed(Input.Keys.RIGHT) || Gdx.input.isKeyJustPressed(Input.Keys.D)) horiz = 1;
        if (horiz != 0) {
            if (selectedIndex >= 0 && selectedIndex < 3) {
                adjustVolume(settings, selectedIndex, horiz * 0.10f);
            } else if (selectedIndex == resRow) {
                settings.cycleResolution(horiz);
                settings.applyDisplayMode();
                pendingAction = MenuAction.DISPLAY_MODE_CHANGED;
            } else if (selectedIndex == displayModeRow) {
                settings.toggleFullscreen();
                settings.applyDisplayMode();
                pendingAction = MenuAction.DISPLAY_MODE_CHANGED;
            } else if (selectedIndex == vfxRow) {
                settings.cycleVfxIntensity();
            }
        }

        if (activated == resRow) {
            settings.cycleResolution(1);
            settings.applyDisplayMode();
            pendingAction = MenuAction.DISPLAY_MODE_CHANGED;
        } else if (activated == displayModeRow) {
            settings.toggleFullscreen();
            settings.applyDisplayMode();
            pendingAction = MenuAction.DISPLAY_MODE_CHANGED;
        } else if (activated == vfxRow) {
            settings.cycleVfxIntensity();
        } else if (activated == controlsRow) {
            inControlsSubwindow = true;
            awaitingKeybind = null;
            selectedIndex = 0;
            return MenuAction.NONE;
        } else if (activated == resetRow) {
            settings.resetToDefaults();
            pendingAction = MenuAction.DISPLAY_MODE_CHANGED;
        } else if (activated == backRow) {
            return MenuAction.RESUME;
        }

        // Render Options Panel
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.setProjectionMatrix(screenProjection);

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        if (dimBackdrop) {
            shapeRenderer.setColor(0.01f, 0.03f, 0.05f, 0.72f);
            shapeRenderer.rect(0f, 0f, screenW, screenH);
        }
        shapeRenderer.setColor(0.01f, 0.02f, 0.04f, 0.74f);
        shapeRenderer.rect(panelX + 5f * uiScale, panelY - 5f * uiScale, panelW, panelH);
        shapeRenderer.setColor(0.04f, 0.09f, 0.12f, 0.95f);
        shapeRenderer.rect(panelX, panelY, panelW, panelH);
        shapeRenderer.setColor(0.36f, 0.88f, 0.72f, 0.88f);
        shapeRenderer.rect(panelX, panelY + panelH - 3f * uiScale, panelW, 3f * uiScale);

        for (int i = 0; i < totalRows; i++) {
            Rectangle r = rowHitRects[i];
            boolean sel = (i == selectedIndex);
            if (i == controlsRow) {
                shapeRenderer.setColor(sel ? 0.16f : 0.09f, sel ? 0.34f : 0.18f, sel ? 0.38f : 0.24f, 0.96f);
            } else if (sel) {
                shapeRenderer.setColor(0.12f, 0.27f, 0.31f, 0.95f);
            } else {
                shapeRenderer.setColor(0.06f, 0.12f, 0.16f, 0.90f);
            }
            shapeRenderer.rect(r.x, r.y, r.width, r.height);

            if (i < 3) {
                float vol = getVolume(settings, i);
                shapeRenderer.setColor(0.16f, 0.28f, 0.32f, 0.95f);
                shapeRenderer.rect(minusHitRects[i].x, minusHitRects[i].y, minusHitRects[i].width, minusHitRects[i].height);
                shapeRenderer.rect(plusHitRects[i].x, plusHitRects[i].y, plusHitRects[i].width, plusHitRects[i].height);
                shapeRenderer.setColor(0.10f, 0.16f, 0.20f, 0.95f);
                shapeRenderer.rect(sliderHitRects[i].x, sliderHitRects[i].y, sliderHitRects[i].width, sliderHitRects[i].height);
                shapeRenderer.setColor(0.34f, 0.92f, 0.78f, 0.96f);
                shapeRenderer.rect(sliderHitRects[i].x, sliderHitRects[i].y, sliderHitRects[i].width * vol, sliderHitRects[i].height);
            }
        }
        shapeRenderer.end();

        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        shapeRenderer.setColor(0.32f, 0.72f, 0.66f, 0.60f);
        shapeRenderer.rect(panelX, panelY, panelW, panelH);
        if (selectedIndex >= 0 && selectedIndex < totalRows) {
            Rectangle selR = rowHitRects[selectedIndex];
            shapeRenderer.setColor(0.95f, 0.88f, 0.45f, 0.90f);
            shapeRenderer.rect(selR.x, selR.y, selR.width, selR.height);
        }
        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        batch.setProjectionMatrix(screenProjection);
        batch.begin();

        font.getData().setScale(1.60f * uiScale);
        layout.setText(font, "OPTIONS");
        font.setColor(1.0f, 0.94f, 0.62f, 1.0f);
        font.draw(batch, layout, panelX + (panelW - layout.width) * 0.5f, panelY + panelH - 20f * uiScale);

        font.getData().setScale(0.92f * uiScale);
        String[] volNames = {"Master Volume", "Music Volume", "SFX Volume"};
        for (int i = 0; i < 3; i++) {
            Rectangle r = rowHitRects[i];
            float textY = r.y + r.height * 0.66f;
            font.setColor(i == selectedIndex ? Color.WHITE : COL_OPT_DIM_TEXT);
            font.draw(batch, volNames[i], r.x + 12f * uiScale, textY);

            int pct = Math.round(getVolume(settings, i) * 100f);
            String pctText = pct + "%";
            layout.setText(font, pctText);
            font.setColor(0.95f, 0.92f, 0.58f, 1f);
            font.draw(batch, layout, minusHitRects[i].x - layout.width - 10f * uiScale, textY);

            font.setColor(Color.WHITE);
            font.draw(batch, "-", minusHitRects[i].x + 10f * uiScale, textY);
            font.draw(batch, "+", plusHitRects[i].x + 8f * uiScale, textY);
        }

        // Row 3: Resolution
        drawSelectorRow(batch, rowHitRects[resRow], selectedIndex == resRow, uiScale,
            "Resolution", "< " + settings.getResolution().getLabel() + " >",
            COL_OPT_RES_VAL);

        // Row 4: Display Mode
        drawSelectorRow(batch, rowHitRects[displayModeRow], selectedIndex == displayModeRow, uiScale,
            "Display Mode", settings.isFullscreen() ? "< FULLSCREEN >" : "< WINDOWED >",
            COL_OPT_MODE_VAL);

        // Row 5: VFX Intensity
        drawSelectorRow(batch, rowHitRects[vfxRow], selectedIndex == vfxRow, uiScale,
            "VFX Intensity", "< " + settings.getVfxIntensity().getLabel().toUpperCase() + " >",
            COL_OPT_VFX_VAL);

        // Row 6: Keyboard Controls Sub-Window button
        Rectangle ctrlR = rowHitRects[controlsRow];
        drawSelectorRow(batch, ctrlR, selectedIndex == controlsRow, uiScale,
            "Keyboard Controls", "CONFIGURE >",
            COL_OPT_CTRL_VAL);

        // Row 7 & 8: Reset Defaults & Back
        Rectangle resetR = rowHitRects[resetRow];
        layout.setText(font, "RESET DEFAULTS");
        font.setColor(selectedIndex == resetRow ? COL_RESET_SEL : COL_RESET_DIM);
        font.draw(batch, layout, resetR.x + (resetR.width - layout.width) * 0.5f, resetR.y + resetR.height * 0.66f);

        Rectangle backR = rowHitRects[backRow];
        layout.setText(font, "BACK");
        font.setColor(selectedIndex == backRow ? Color.WHITE : COL_BACK_DIM);
        font.draw(batch, layout, backR.x + (backR.width - layout.width) * 0.5f, backR.y + backR.height * 0.66f);

        font.getData().setScale(1.0f);
        font.setColor(Color.WHITE);
        batch.end();

        return pendingAction;
    }

    private void drawSelectorRow(SpriteBatch batch, Rectangle r, boolean selected, float uiScale,
                                 String label, String value, Color valueColor) {
        float textY = r.y + r.height * 0.66f;
        font.setColor(selected ? Color.WHITE : COL_OPT_DIM_TEXT);
        font.draw(batch, label, r.x + 12f * uiScale, textY);
        layout.setText(font, value);
        font.setColor(valueColor);
        font.draw(batch, layout, r.x + r.width - layout.width - 14f * uiScale, textY);
    }

    // ------------------------------------------------------------------ //
    //  Dedicated Modal Two-Column Keyboard Controls Sub-Window
    // ------------------------------------------------------------------ //

    private MenuAction renderAndPollControlsSubwindow(SpriteBatch batch, boolean dimBackdrop) {
        int screenW = Gdx.graphics.getWidth();
        int screenH = Gdx.graphics.getHeight();
        if (screenW <= 0 || screenH <= 0) return MenuAction.NONE;

        float uiScale = MathUtils.clamp(screenH / 720.0f, 0.85f, 1.75f);
        screenProjection.setToOrtho2D(0, 0, screenW, screenH);

        GameSettings settings = GameSettings.getInstance();
        GameSettings.Action[] actions = GameSettings.Action.values();
        int leftRows = (actions.length + 1) / 2;
        int resetIdx = actions.length;
        int backIdx = actions.length + 1;
        int totalItems = actions.length + 2;

        float panelW = Math.min(780f * uiScale, screenW * 0.92f);
        float cellH = 44f * uiScale;
        float rowGap = 10f * uiScale;
        float colGap = 18f * uiScale;
        float headerH = 82f * uiScale;
        float padX = 28f * uiScale;
        float padBot = 24f * uiScale;
        float footerBtnH = 44f * uiScale;
        float gridH = leftRows * cellH + Math.max(0, leftRows - 1) * rowGap;
        float panelH = headerH + gridH + 18f * uiScale + footerBtnH + padBot;
        float panelX = (screenW - panelW) * 0.5f;
        float panelY = (screenH - panelH) * 0.5f;

        float innerW = panelW - padX * 2f;
        float colW = (innerW - colGap) * 0.5f;
        for (int i = 0; i < actions.length; i++) {
            int col = i / leftRows;
            int row = i % leftRows;
            float cx = panelX + padX + col * (colW + colGap);
            float cy = panelY + panelH - headerH - (row + 1) * cellH - row * rowGap;
            rowHitRects[i].set(cx, cy, colW, cellH);
        }

        float footerY = panelY + padBot;
        rowHitRects[resetIdx].set(panelX + padX, footerY, colW, footerBtnH);
        rowHitRects[backIdx].set(panelX + padX + colW + colGap, footerY, colW, footerBtnH);

        if (awaitingKeybind != null) {
            if (Gdx.input.isButtonJustPressed(Input.Buttons.RIGHT)) {
                awaitingKeybind = null;
            } else {
                int pressedKey = findNewlyPressedKey();
                if (pressedKey > 0) {
                    if (pressedKey == Input.Keys.ESCAPE && awaitingKeybind != GameSettings.Action.PAUSE) {
                        awaitingKeybind = null;
                    } else {
                        settings.setKeybind(awaitingKeybind, pressedKey);
                        awaitingKeybind = null;
                    }
                }
            }
        } else {
            if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
                closeControlsSubwindow();
                return MenuAction.NONE;
            }

            int activated = handleControlsNavigation(actions.length, leftRows, resetIdx, backIdx, totalItems);
            if (activated >= 0 && activated < actions.length) {
                awaitingKeybind = actions[activated];
            } else if (activated == resetIdx) {
                settings.resetKeybindsToDefaults();
            } else if (activated == backIdx) {
                closeControlsSubwindow();
                return MenuAction.NONE;
            }
        }

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.setProjectionMatrix(screenProjection);

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        if (dimBackdrop) {
            shapeRenderer.setColor(0.01f, 0.03f, 0.05f, 0.78f);
        } else {
            shapeRenderer.setColor(0.01f, 0.02f, 0.04f, 0.56f);
        }
        shapeRenderer.rect(0f, 0f, screenW, screenH);

        shapeRenderer.setColor(0.01f, 0.02f, 0.04f, 0.80f);
        shapeRenderer.rect(panelX + 6f * uiScale, panelY - 6f * uiScale, panelW, panelH);
        shapeRenderer.setColor(0.04f, 0.09f, 0.13f, 0.97f);
        shapeRenderer.rect(panelX, panelY, panelW, panelH);
        shapeRenderer.setColor(0.38f, 0.90f, 0.78f, 0.92f);
        shapeRenderer.rect(panelX, panelY + panelH - 3f * uiScale, panelW, 3f * uiScale);

        for (int i = 0; i < totalItems; i++) {
            Rectangle r = rowHitRects[i];
            boolean sel = (i == selectedIndex);
            boolean listening = (i < actions.length && awaitingKeybind == actions[i]);
            if (listening) {
                shapeRenderer.setColor(0.42f, 0.25f, 0.12f, 0.98f);
            } else if (sel) {
                shapeRenderer.setColor(0.14f, 0.30f, 0.35f, 0.96f);
            } else {
                shapeRenderer.setColor(0.06f, 0.12f, 0.16f, 0.92f);
            }
            shapeRenderer.rect(r.x, r.y, r.width, r.height);
        }
        shapeRenderer.end();

        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        shapeRenderer.setColor(0.36f, 0.78f, 0.72f, 0.70f);
        shapeRenderer.rect(panelX, panelY, panelW, panelH);
        for (int i = 0; i < totalItems; i++) {
            Rectangle r = rowHitRects[i];
            boolean listening = (i < actions.length && awaitingKeybind == actions[i]);
            if (listening) {
                shapeRenderer.setColor(1.0f, 0.82f, 0.25f, 0.98f);
            } else if (i == selectedIndex) {
                shapeRenderer.setColor(0.95f, 0.88f, 0.45f, 0.95f);
            } else {
                shapeRenderer.setColor(0.22f, 0.40f, 0.44f, 0.60f);
            }
            shapeRenderer.rect(r.x, r.y, r.width, r.height);
        }
        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        batch.setProjectionMatrix(screenProjection);
        batch.begin();

        font.getData().setScale(1.55f * uiScale);
        layout.setText(font, "KEYBOARD CONTROLS");
        font.setColor(1.0f, 0.94f, 0.62f, 1.0f);
        font.draw(batch, layout, panelX + (panelW - layout.width) * 0.5f, panelY + panelH - 18f * uiScale);

        font.getData().setScale(0.84f * uiScale);
        String sub = awaitingKeybind != null
            ? "PRESS ANY KEY FOR [" + awaitingKeybind.getDisplayLabel().toUpperCase() + "]  (ESC / RIGHT-CLICK TO CANCEL)"
            : "CLICK OR PRESS ENTER TO REBIND AN ACTION";
        layout.setText(font, sub);
        font.setColor(awaitingKeybind != null ? COL_CTRL_SUB_WAIT : COL_CTRL_SUB_IDLE);
        font.draw(batch, layout, panelX + (panelW - layout.width) * 0.5f, panelY + panelH - 46f * uiScale);

        font.getData().setScale(0.90f * uiScale);
        for (int i = 0; i < actions.length; i++) {
            GameSettings.Action action = actions[i];
            Rectangle r = rowHitRects[i];
            boolean listening = (awaitingKeybind == action);
            float textY = r.y + r.height * 0.65f;
            font.setColor(i == selectedIndex ? Color.WHITE : COL_CTRL_DIM_TEXT);
            font.draw(batch, action.getDisplayLabel(), r.x + 12f * uiScale, textY);

            String keyText = listening ? "PRESS KEY..." : "[" + settings.getKeybindName(action) + "]";
            layout.setText(font, keyText);
            font.setColor(listening ? COL_CTRL_KEY_WAIT : COL_CTRL_KEY_IDLE);
            font.draw(batch, layout, r.x + r.width - layout.width - 12f * uiScale, textY);
        }

        Rectangle resetR = rowHitRects[resetIdx];
        layout.setText(font, "RESET TO DEFAULTS");
        font.setColor(selectedIndex == resetIdx ? COL_RESET_SEL : COL_RESET_DIM);
        font.draw(batch, layout, resetR.x + (resetR.width - layout.width) * 0.5f, resetR.y + resetR.height * 0.65f);

        Rectangle backR = rowHitRects[backIdx];
        layout.setText(font, "BACK");
        font.setColor(selectedIndex == backIdx ? Color.WHITE : COL_BACK_DIM);
        font.draw(batch, layout, backR.x + (backR.width - layout.width) * 0.5f, backR.y + backR.height * 0.65f);

        font.getData().setScale(1.0f);
        font.setColor(Color.WHITE);
        batch.end();

        return MenuAction.NONE;
    }

    private int handleControlsNavigation(int actionCount, int leftRows, int resetIdx, int backIdx, int totalItems) {
        selectedIndex = MathUtils.clamp(selectedIndex, 0, totalItems - 1);

        int screenH = Gdx.graphics.getHeight();
        float mouseX = Gdx.input.getX();
        float mouseY = screenH - Gdx.input.getY();
        for (int i = 0; i < totalItems; i++) {
            if (rowHitRects[i].contains(mouseX, mouseY)) {
                selectedIndex = i;
                if (Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
                    return i;
                }
            }
        }

        if (Gdx.input.isKeyJustPressed(Input.Keys.UP) || Gdx.input.isKeyJustPressed(Input.Keys.W)) {
            if (selectedIndex == resetIdx) {
                selectedIndex = leftRows - 1;
            } else if (selectedIndex == backIdx) {
                selectedIndex = Math.max(leftRows, actionCount - 1);
            } else if (selectedIndex == 0) {
                selectedIndex = resetIdx;
            } else if (selectedIndex == leftRows) {
                selectedIndex = backIdx;
            } else {
                selectedIndex--;
            }
        } else if (Gdx.input.isKeyJustPressed(Input.Keys.DOWN) || Gdx.input.isKeyJustPressed(Input.Keys.S)) {
            if (selectedIndex == leftRows - 1) {
                selectedIndex = resetIdx;
            } else if (selectedIndex == actionCount - 1) {
                selectedIndex = backIdx;
            } else if (selectedIndex == resetIdx) {
                selectedIndex = 0;
            } else if (selectedIndex == backIdx) {
                selectedIndex = Math.min(leftRows, actionCount - 1);
            } else {
                selectedIndex++;
            }
        } else if (Gdx.input.isKeyJustPressed(Input.Keys.LEFT) || Gdx.input.isKeyJustPressed(Input.Keys.A)
                || Gdx.input.isKeyJustPressed(Input.Keys.RIGHT) || Gdx.input.isKeyJustPressed(Input.Keys.D)) {
            if (selectedIndex == resetIdx) {
                selectedIndex = backIdx;
            } else if (selectedIndex == backIdx) {
                selectedIndex = resetIdx;
            } else if (selectedIndex < leftRows) {
                int target = selectedIndex + leftRows;
                if (target < actionCount) {
                    selectedIndex = target;
                } else {
                    selectedIndex = backIdx;
                }
            } else {
                selectedIndex -= leftRows;
            }
        }

        if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER) || Gdx.input.isKeyJustPressed(Input.Keys.SPACE)) {
            return selectedIndex;
        }
        return -1;
    }

    private int handleVerticalNavigation(int itemCount) {
        if (itemCount <= 0) return -1;
        selectedIndex = MathUtils.clamp(selectedIndex, 0, itemCount - 1);

        int screenH = Gdx.graphics.getHeight();
        float mouseX = Gdx.input.getX();
        float mouseY = screenH - Gdx.input.getY();
        for (int i = 0; i < itemCount; i++) {
            if (rowHitRects[i].contains(mouseX, mouseY)) {
                selectedIndex = i;
                if (Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
                    return i;
                }
            }
        }

        if (Gdx.input.isKeyJustPressed(Input.Keys.UP) || Gdx.input.isKeyJustPressed(Input.Keys.W)) {
            selectedIndex = (selectedIndex - 1 + itemCount) % itemCount;
        } else if (Gdx.input.isKeyJustPressed(Input.Keys.DOWN) || Gdx.input.isKeyJustPressed(Input.Keys.S)) {
            selectedIndex = (selectedIndex + 1) % itemCount;
        }

        if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER) || Gdx.input.isKeyJustPressed(Input.Keys.SPACE)) {
            return selectedIndex;
        }
        return -1;
    }

    private static int findNewlyPressedKey() {
        for (int k = 1; k <= 255; k++) {
            if (Gdx.input.isKeyJustPressed(k)) {
                return k;
            }
        }
        return -1;
    }

    private static float getVolume(GameSettings s, int index) {
        return switch (index) {
            case 0 -> s.getMasterVolume();
            case 1 -> s.getMusicVolume();
            default -> s.getSfxVolume();
        };
    }

    private static void setVolume(GameSettings s, int index, float value) {
        switch (index) {
            case 0 -> s.setMasterVolume(value);
            case 1 -> s.setMusicVolume(value);
            default -> s.setSfxVolume(value);
        }
    }

    private static void adjustVolume(GameSettings s, int index, float delta) {
        setVolume(s, index, getVolume(s, index) + delta);
    }

    public void dispose() {
        if (shapeRenderer != null) {
            shapeRenderer.dispose();
            shapeRenderer = null;
        }
        if (font != null) {
            font.dispose();
            font = null;
        }
    }
}
