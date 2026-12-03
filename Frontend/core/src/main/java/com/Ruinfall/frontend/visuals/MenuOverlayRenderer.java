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
 * - Shared Options Panel (Master/Music/SFX volume, VFX intensity, Rebindable keybinds)
 */
public class MenuOverlayRenderer {
    public enum MenuAction {
        NONE,
        OPEN_MAIN_MENU,
        START_STAGE_1,
        START_STAGE_2,
        RESUME,
        RESTART_LEVEL,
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

    private ShapeRenderer shapeRenderer;
    private BitmapFont font;
    private final GlyphLayout layout = new GlyphLayout();
    private final Matrix4 screenProjection = new Matrix4();

    private MainView mainView = MainView.ROOT;
    private PauseView pauseView = PauseView.ROOT;
    private int selectedIndex = 0;
    private float animTime = 0f;
    private float titleGraceTimer = 0f;

    private GameSettings.Action awaitingKeybind = null;
    private final Rectangle[] rowHitRects = new Rectangle[16];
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
        selectedIndex = 0;
        awaitingKeybind = null;
    }

    public void resetPauseState() {
        pauseView = PauseView.ROOT;
        selectedIndex = 0;
        awaitingKeybind = null;
    }

    public boolean isAwaitingKeybind() {
        return awaitingKeybind != null;
    }

    public boolean isInPauseSubmenu() {
        return pauseView != PauseView.ROOT;
    }

    public void backToPauseRoot() {
        pauseView = PauseView.ROOT;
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
                selectedIndex = 1;
            }
            return MenuAction.NONE;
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
            }
            return MenuAction.NONE;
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
            shapeRenderer.setColor(i == selectedIndex
                ? new Color(0.95f, 0.88f, 0.45f, 0.95f)
                : new Color(0.24f, 0.42f, 0.44f, 0.65f));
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
            font.setColor(i == selectedIndex ? Color.WHITE : new Color(0.76f, 0.88f, 0.86f, 0.94f));
            font.draw(batch, layout, r.x + (r.width - layout.width) * 0.5f, r.y + (r.height + layout.height) * 0.5f);
        }

        font.getData().setScale(1.0f);
        font.setColor(Color.WHITE);
        batch.end();

        return activated;
    }

    // ------------------------------------------------------------------ //
    //  Shared Options Panel (Volume / VFX / Rebindable Controls)
    // ------------------------------------------------------------------ //

    private MenuAction renderAndPollOptions(SpriteBatch batch, boolean dimBackdrop) {
        int screenW = Gdx.graphics.getWidth();
        int screenH = Gdx.graphics.getHeight();
        if (screenW <= 0 || screenH <= 0) return MenuAction.NONE;

        float uiScale = MathUtils.clamp(screenH / 720.0f, 0.80f, 1.60f);
        screenProjection.setToOrtho2D(0, 0, screenW, screenH);

        GameSettings settings = GameSettings.getInstance();
        GameSettings.Action[] actions = GameSettings.Action.values();
        // Rows: 0..2 volumes, 3 VFX intensity, 4..11 keybinds (8), 12 Reset Defaults, 13 Back
        int totalRows = 4 + actions.length + 2;
        int resetRow = 4 + actions.length;
        int backRow = resetRow + 1;

        float panelW = Math.min(620f * uiScale, screenW * 0.90f);
        float rowH = 30f * uiScale;
        float rowGap = 5f * uiScale;
        float headerH = 58f * uiScale;
        float padX = 24f * uiScale;
        float padBot = 18f * uiScale;
        float panelH = headerH + totalRows * rowH + (totalRows - 1) * rowGap + padBot;
        float panelX = (screenW - panelW) * 0.5f;
        float panelY = (screenH - panelH) * 0.5f;

        for (int i = 0; i < totalRows; i++) {
            float ry = panelY + panelH - headerH - (i + 1) * rowH - i * rowGap;
            rowHitRects[i].set(panelX + padX, ry, panelW - padX * 2f, rowH);
            if (i < 3) {
                float rightEdge = panelX + panelW - padX - 8f * uiScale;
                float btnW = 24f * uiScale;
                float barW = 150f * uiScale;
                plusHitRects[i].set(rightEdge - btnW, ry + 3f * uiScale, btnW, rowH - 6f * uiScale);
                sliderHitRects[i].set(rightEdge - btnW - 8f * uiScale - barW, ry + 5f * uiScale, barW, rowH - 10f * uiScale);
                minusHitRects[i].set(sliderHitRects[i].x - 8f * uiScale - btnW, ry + 3f * uiScale, btnW, rowH - 6f * uiScale);
            }
        }

        // Handle listening for a new keybind first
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
                return MenuAction.RESUME; // tells caller to exit Options subview
            }

            // Mouse click on volume steppers/bars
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

            // Left / Right adjustments for volumes & VFX
            int horiz = 0;
            if (Gdx.input.isKeyJustPressed(Input.Keys.LEFT) || Gdx.input.isKeyJustPressed(Input.Keys.A)) horiz = -1;
            if (Gdx.input.isKeyJustPressed(Input.Keys.RIGHT) || Gdx.input.isKeyJustPressed(Input.Keys.D)) horiz = 1;
            if (horiz != 0) {
                if (selectedIndex >= 0 && selectedIndex < 3) {
                    adjustVolume(settings, selectedIndex, horiz * 0.10f);
                } else if (selectedIndex == 3) {
                    settings.cycleVfxIntensity();
                }
            }

            if (activated == 3) {
                settings.cycleVfxIntensity();
            } else if (activated >= 4 && activated < 4 + actions.length) {
                awaitingKeybind = actions[activated - 4];
            } else if (activated == resetRow) {
                settings.resetToDefaults();
            } else if (activated == backRow) {
                return MenuAction.RESUME;
            }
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
            boolean listening = (i >= 4 && i < 4 + actions.length && awaitingKeybind == actions[i - 4]);
            if (listening) {
                shapeRenderer.setColor(0.38f, 0.24f, 0.12f, 0.96f);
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

        font.getData().setScale(1.45f * uiScale);
        layout.setText(font, "OPTIONS");
        font.setColor(1.0f, 0.94f, 0.62f, 1.0f);
        font.draw(batch, layout, panelX + (panelW - layout.width) * 0.5f, panelY + panelH - 16f * uiScale);

        font.getData().setScale(0.86f * uiScale);
        String[] volNames = {"Master Volume", "Music Volume", "SFX Volume"};
        for (int i = 0; i < 3; i++) {
            Rectangle r = rowHitRects[i];
            float textY = r.y + r.height * 0.68f;
            font.setColor(i == selectedIndex ? Color.WHITE : new Color(0.82f, 0.92f, 0.90f, 0.95f));
            font.draw(batch, volNames[i], r.x + 10f * uiScale, textY);

            int pct = Math.round(getVolume(settings, i) * 100f);
            String pctText = pct + "%";
            layout.setText(font, pctText);
            font.setColor(0.95f, 0.92f, 0.58f, 1f);
            font.draw(batch, layout, minusHitRects[i].x - layout.width - 10f * uiScale, textY);

            font.setColor(Color.WHITE);
            font.draw(batch, "-", minusHitRects[i].x + 8f * uiScale, textY);
            font.draw(batch, "+", plusHitRects[i].x + 7f * uiScale, textY);
        }

        // Row 3: VFX Intensity
        Rectangle vfxR = rowHitRects[3];
        font.setColor(selectedIndex == 3 ? Color.WHITE : new Color(0.82f, 0.92f, 0.90f, 0.95f));
        font.draw(batch, "VFX Intensity", vfxR.x + 10f * uiScale, vfxR.y + vfxR.height * 0.68f);
        String vfxVal = "< " + settings.getVfxIntensity().getLabel().toUpperCase() + " >";
        layout.setText(font, vfxVal);
        font.setColor(0.45f, 0.96f, 0.92f, 1f);
        font.draw(batch, layout, vfxR.x + vfxR.width - layout.width - 14f * uiScale, vfxR.y + vfxR.height * 0.68f);

        // Rows 4..11: Keyboard Controls
        for (int i = 0; i < actions.length; i++) {
            int rowIdx = 4 + i;
            GameSettings.Action action = actions[i];
            Rectangle kr = rowHitRects[rowIdx];
            boolean listening = (awaitingKeybind == action);
            float textY = kr.y + kr.height * 0.68f;
            font.setColor(selectedIndex == rowIdx ? Color.WHITE : new Color(0.78f, 0.88f, 0.88f, 0.94f));
            font.draw(batch, "Bind: " + action.getDisplayLabel(), kr.x + 10f * uiScale, textY);

            String keyText = listening ? "PRESS A KEY..." : "[" + settings.getKeybindName(action) + "]";
            layout.setText(font, keyText);
            font.setColor(listening ? new Color(1.0f, 0.82f, 0.30f, 1f) : new Color(0.95f, 0.90f, 0.56f, 1f));
            font.draw(batch, layout, kr.x + kr.width - layout.width - 14f * uiScale, textY);
        }

        // Reset Defaults & Back
        Rectangle resetR = rowHitRects[resetRow];
        layout.setText(font, "RESET DEFAULTS");
        font.setColor(selectedIndex == resetRow ? new Color(1.0f, 0.72f, 0.45f, 1f) : new Color(0.85f, 0.74f, 0.65f, 0.95f));
        font.draw(batch, layout, resetR.x + (resetR.width - layout.width) * 0.5f, resetR.y + resetR.height * 0.68f);

        Rectangle backR = rowHitRects[backRow];
        layout.setText(font, "BACK");
        font.setColor(selectedIndex == backRow ? Color.WHITE : new Color(0.78f, 0.92f, 0.86f, 0.95f));
        font.draw(batch, layout, backR.x + (backR.width - layout.width) * 0.5f, backR.y + backR.height * 0.68f);

        font.getData().setScale(1.0f);
        font.setColor(Color.WHITE);
        batch.end();

        return MenuAction.NONE;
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
