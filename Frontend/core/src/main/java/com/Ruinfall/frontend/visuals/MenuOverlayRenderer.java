package com.Ruinfall.frontend.visuals;

import com.Ruinfall.frontend.network.AuthResult;
import com.Ruinfall.frontend.network.BackendApiClient;
import com.Ruinfall.frontend.network.LeaderboardEntry;
import com.Ruinfall.frontend.network.LeaderboardResult;
import com.Ruinfall.frontend.network.PersonalBest;
import com.Ruinfall.frontend.network.PlayerSession;
import com.Ruinfall.frontend.network.SubmitTimeResult;
import com.Ruinfall.frontend.systems.AssetManager;
import com.Ruinfall.frontend.systems.GameSettings;
import com.Ruinfall.frontend.systems.LevelTimer;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Rectangle;

import java.util.ArrayList;
import java.util.List;

/**
 * Procedural LibGDX UI renderer & input handler for:
 * - Atmospheric RUINFALL Title Screen
 * - Main Menu (Play / Level Select, Account Login/Register, Options, Quit)
 * - In-Game Pause Mini-Menu (Resume, Restart Level, Options, Quit to Main Menu)
 * - Level Complete Overlay (Speedrun time, Personal Best, Top 10 Leaderboard)
 * - Shared Options Panel & Two-Column Keyboard Controls Sub-Window
 */
public class MenuOverlayRenderer {
    public enum MenuAction {
        NONE,
        OPEN_MAIN_MENU,
        START_STAGE_1,
        START_STAGE_2,
        NEXT_LEVEL,
        PLAY_AGAIN,
        RESUME,
        RESTART_LEVEL,
        DISPLAY_MODE_CHANGED,
        QUIT_TO_MENU,
        QUIT_APP
    }

    private enum MainView {
        ROOT,
        LEVEL_SELECT,
        OPTIONS,
        ACCOUNT
    }

    private enum PauseView {
        ROOT,
        OPTIONS
    }

    private enum AccountFocus {
        USERNAME,
        PASSWORD,
        SUBMIT,
        GUEST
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
    private static final Color COL_ERR_TEXT = new Color(1.0f, 0.48f, 0.48f, 1f);
    private static final Color COL_AMBER_TEXT = new Color(1.0f, 0.82f, 0.38f, 1f);
    private static final Color COL_JADE_TEXT = new Color(0.48f, 0.96f, 0.82f, 1f);
    private static final Color COL_GOLD_TEXT = new Color(1.0f, 0.90f, 0.42f, 1f);
    private static final Color COL_SILVER_TEXT = new Color(0.84f, 0.90f, 0.95f, 1f);
    private static final Color COL_BRONZE_TEXT = new Color(0.92f, 0.66f, 0.42f, 1f);
    private static final Color COL_TEXT_SHADOW = new Color(0.02f, 0.04f, 0.06f, 0.88f);
    private static final Color COL_TEXT_OUTLINE = new Color(0.02f, 0.04f, 0.06f, 0.94f);
    private static final Color COL_TITLE_MAIN = new Color(0.84f, 0.98f, 0.92f, 1.0f);
    private static final Color COL_TITLE_SUB = new Color(0.45f, 0.90f, 0.82f, 0.92f);
    private static final Color COL_HEADER_GOLD = new Color(1.0f, 0.94f, 0.62f, 1.0f);
    private static final Color COL_SUBHEADER_TEAL = new Color(0.45f, 0.88f, 0.80f, 0.90f);
    private static final Color COL_PCT_GOLD = new Color(0.95f, 0.92f, 0.58f, 1f);

    private ShapeRenderer shapeRenderer;
    private PixelArtFont font;
    private final Color tempTextColor = new Color();
    private final Matrix4 screenProjection = new Matrix4();

    private BackendApiClient apiClient;
    private PlayerSession playerSession;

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

    // Account bar & modal state
    private final Rectangle accountBarBtnRect = new Rectangle();
    private final Rectangle tabLoginRect = new Rectangle();
    private final Rectangle tabRegisterRect = new Rectangle();
    private final Rectangle usernameFieldRect = new Rectangle();
    private final Rectangle passwordFieldRect = new Rectangle();
    private final Rectangle submitBtnRect = new Rectangle();
    private final Rectangle guestBtnRect = new Rectangle();
    private boolean registerTab = false;
    private AccountFocus accountFocus = AccountFocus.USERNAME;
    private final StringBuilder usernameInput = new StringBuilder();
    private final StringBuilder passwordInput = new StringBuilder();
    private final StringBuilder maskedPasswordBuf = new StringBuilder();
    private String authFeedbackMessage = "";
    private boolean authFeedbackIsError = false;
    private boolean authBusy = false;
    private boolean accountModalGraceFrame = false;

    // Level complete & leaderboard overlay state
    private String lcLevelId = "";
    private String lcLevelTitle = "";
    private long lcCompletionTimeMs = 0L;
    private boolean lcHasNextLevel = false;
    private boolean lcLoading = false;
    private boolean lcOffline = false;
    private String lcStatusMessage = "";
    private boolean lcIsNewPersonalBest = false;
    private long lcPersonalBestMs = 0L;
    private int lcPlayerRank = 0;
    private final List<LeaderboardEntry> lcEntries = new ArrayList<>();
    private PersonalBest lcPlayerBest = null;
    private int lcSelectedBtn = 0;
    private final Rectangle[] lcBtnRects = { new Rectangle(), new Rectangle(), new Rectangle() };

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

    private boolean ensureGraphics() {
        if (Gdx.graphics == null) {
            return false;
        }
        if (shapeRenderer == null) {
            shapeRenderer = new ShapeRenderer();
        }
        if (font == null) {
            font = new PixelArtFont();
        }
        return true;
    }

    private void drawTextLeft(SpriteBatch batch, String text, float x, float bottomY, float scale, Color color) {
        font.drawWithShadow(batch, text, x, bottomY, scale, color, COL_TEXT_SHADOW);
    }

    private void drawTextCentered(SpriteBatch batch, String text, float centerX, float bottomY, float scale, Color color) {
        float w = font.measureWidth(text, scale);
        font.drawWithShadow(batch, text, centerX - w * 0.5f, bottomY, scale, color, COL_TEXT_SHADOW);
    }

    private void drawTextRight(SpriteBatch batch, String text, float rightX, float bottomY, float scale, Color color) {
        float w = font.measureWidth(text, scale);
        font.drawWithShadow(batch, text, rightX - w, bottomY, scale, color, COL_TEXT_SHADOW);
    }

    private void drawTextCenteredInRect(SpriteBatch batch, String text, Rectangle r, float scale, Color color) {
        float w = font.measureWidth(text, scale);
        float h = font.getLineHeight(scale);
        font.drawWithShadow(batch, text, r.x + (r.width - w) * 0.5f, r.y + (r.height - h) * 0.5f, scale, color, COL_TEXT_SHADOW);
    }

    private void drawTitleOutlined(SpriteBatch batch, String text, float centerX, float bottomY, float scale, Color color) {
        float w = font.measureWidth(text, scale);
        font.drawOutlined(batch, text, centerX - w * 0.5f, bottomY, scale, color, COL_TEXT_OUTLINE);
    }

    public void configureOnlineServices(BackendApiClient apiClient, PlayerSession playerSession) {
        this.apiClient = apiClient;
        this.playerSession = playerSession;
    }

    public boolean isAccountModalOpen() {
        return mainView == MainView.ACCOUNT;
    }

    public void openLevelComplete(String levelId, String levelTitle, long completionTimeMs, boolean hasNextLevel) {
        this.lcLevelId = levelId != null ? levelId : "";
        this.lcLevelTitle = levelTitle != null ? levelTitle : "";
        this.lcCompletionTimeMs = Math.max(0L, completionTimeMs);
        this.lcHasNextLevel = hasNextLevel;
        this.lcLoading = true;
        this.lcOffline = playerSession != null && playerSession.isOfflineMode();
        this.lcStatusMessage = "";
        this.lcIsNewPersonalBest = false;
        this.lcPersonalBestMs = 0L;
        this.lcPlayerRank = 0;
        this.lcEntries.clear();
        this.lcPlayerBest = null;
        this.lcSelectedBtn = 0;
    }

    public void applySubmitTimeResult(SubmitTimeResult result) {
        if (result == null) return;
        this.lcIsNewPersonalBest = result.isNewPersonalBest;
        this.lcPersonalBestMs = result.personalBestMs;
        this.lcPlayerRank = result.rank;
    }

    public void applyLeaderboardLoaded(LeaderboardResult result) {
        this.lcLoading = false;
        this.lcOffline = false;
        this.lcStatusMessage = "";
        this.lcEntries.clear();
        if (result != null) {
            int max = Math.min(10, result.entries.size());
            for (int i = 0; i < max; i++) {
                this.lcEntries.add(result.entries.get(i));
            }
            this.lcPlayerBest = result.playerBest;
            if (this.lcPlayerBest != null && this.lcPersonalBestMs <= 0L) {
                this.lcPersonalBestMs = this.lcPlayerBest.completionTimeMs;
                this.lcPlayerRank = this.lcPlayerBest.rank;
            }
        }
    }

    public void applyLeaderboardError(String message, boolean offline) {
        this.lcLoading = false;
        this.lcOffline = offline;
        this.lcStatusMessage = (message != null && !message.isBlank())
                ? message
                : "Backend Offline";
    }

    public boolean onKeyTyped(char character) {
        if (mainView != MainView.ACCOUNT) {
            return false;
        }
        if (authBusy) {
            return true;
        }
        if (accountModalGraceFrame && (character == ' ' || character == '\r' || character == '\n')) {
            return true;
        }
        StringBuilder target = switch (accountFocus) {
            case USERNAME -> usernameInput;
            case PASSWORD -> passwordInput;
            default -> null;
        };
        if (target == null) {
            return false;
        }
        if (character == '\b') {
            if (target.length() > 0) {
                target.deleteCharAt(target.length() - 1);
                if (authFeedbackIsError) {
                    authFeedbackMessage = "";
                }
            }
            return true;
        }
        if (character >= 32 && character <= 126) {
            if (accountFocus == AccountFocus.USERNAME) {
                if (character != ' ' && target.length() < 24) {
                    target.append(character);
                    if (authFeedbackIsError) authFeedbackMessage = "";
                }
            } else if (target.length() < 48) {
                target.append(character);
                if (authFeedbackIsError) authFeedbackMessage = "";
            }
            return true;
        }
        return false;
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
        authBusy = false;
        authFeedbackMessage = "";
        authFeedbackIsError = false;
        passwordInput.setLength(0);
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
        if (batch == null || !ensureGraphics()) return;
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

        float titleScale = 6.0f * uiScale;
        float ty = screenH * 0.58f + bob * 0.45f - font.getLineHeight(titleScale);
        drawTitleOutlined(batch, "RUINFALL", screenW * 0.5f, ty, titleScale, COL_TITLE_MAIN);

        float subScale = 1.75f * uiScale;
        drawTextCentered(batch, "CRYSTAL CAVERN ACTION PLATFORMER", screenW * 0.5f,
                screenH * 0.455f - font.getLineHeight(subScale), subScale, COL_TITLE_SUB);

        float promptScale = 2.0f * uiScale;
        tempTextColor.set(1.0f, 0.92f, 0.54f, 0.50f + 0.50f * pulse);
        drawTextCentered(batch, "PRESS ANY KEY OR CLICK TO START", screenW * 0.5f,
                screenH * 0.34f - font.getLineHeight(promptScale), promptScale, tempTextColor);

        batch.end();
    }

    // ------------------------------------------------------------------ //
    //  Main Menu & Level Select
    // ------------------------------------------------------------------ //

    public MenuAction updateAndRenderMainMenu(SpriteBatch batch) {
        if (batch == null || !ensureGraphics()) return MenuAction.NONE;
        if (mainView == MainView.ACCOUNT) {
            return renderAndPollAccountModal(batch);
        }

        if (mainView == MainView.OPTIONS) {
            MenuAction optResult = renderAndPollOptions(batch, false);
            if (optResult == MenuAction.RESUME) {
                mainView = MainView.ROOT;
                inControlsSubwindow = false;
                selectedIndex = 2;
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

        return renderMainRootWithAccountBar(batch);
    }

    private void openAccountModal(boolean registerMode) {
        mainView = MainView.ACCOUNT;
        registerTab = registerMode;
        accountFocus = AccountFocus.USERNAME;
        passwordInput.setLength(0);
        authFeedbackMessage = "";
        authFeedbackIsError = false;
        authBusy = false;
        accountModalGraceFrame = true;
    }

    private MenuAction renderMainRootWithAccountBar(SpriteBatch batch) {
        boolean loggedIn = playerSession != null && playerSession.isLoggedIn();
        String accountBtnLabel = loggedIn
                ? ("LOGOUT (" + playerSession.getUsername() + ")")
                : "ACCOUNT (LOGIN / REGISTER)";
        String[] rootLabels = {
            "PLAY / LEVEL SELECT",
            accountBtnLabel,
            "OPTIONS",
            "QUIT"
        };

        int screenW = Gdx.graphics.getWidth();
        int screenH = Gdx.graphics.getHeight();
        if (screenW <= 0 || screenH <= 0) return MenuAction.NONE;

        float uiScale = MathUtils.clamp(screenH / 720.0f, 0.85f, 1.75f);
        screenProjection.setToOrtho2D(0, 0, screenW, screenH);

        float panelW = Math.min(510f * uiScale, screenW * 0.86f);
        float btnH = 44f * uiScale;
        float btnGap = 12f * uiScale;
        float headerH = 126f * uiScale;
        float padX = 28f * uiScale;
        float padBottom = 26f * uiScale;
        float panelH = headerH + rootLabels.length * btnH + Math.max(0, rootLabels.length - 1) * btnGap + padBottom;
        float panelX = (screenW - panelW) * 0.5f;
        float panelY = (screenH - panelH) * 0.5f;

        float statusBarX = panelX + padX;
        float statusBarW = panelW - padX * 2f;
        float statusBarH = 34f * uiScale;
        float statusBarY = panelY + panelH - 114f * uiScale;
        float pillW = (loggedIn ? 92f : 148f) * uiScale;
        accountBarBtnRect.set(statusBarX + statusBarW - pillW - 6f * uiScale, statusBarY + 4f * uiScale,
                pillW, statusBarH - 8f * uiScale);

        for (int i = 0; i < rootLabels.length; i++) {
            float bx = panelX + padX;
            float by = panelY + panelH - headerH - (i + 1) * btnH - i * btnGap;
            rowHitRects[i].set(bx, by, statusBarW, btnH);
        }

        boolean statusBarClicked = false;
        if (Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
            float mx = Gdx.input.getX();
            float my = screenH - Gdx.input.getY();
            if (accountBarBtnRect.contains(mx, my)) {
                statusBarClicked = true;
            }
        }

        int activated = statusBarClicked ? -1 : handleVerticalNavigation(rootLabels.length);

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.setProjectionMatrix(screenProjection);

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(0.01f, 0.02f, 0.04f, 0.72f);
        shapeRenderer.rect(panelX + 5f * uiScale, panelY - 5f * uiScale, panelW, panelH);
        shapeRenderer.setColor(0.04f, 0.09f, 0.12f, 0.94f);
        shapeRenderer.rect(panelX, panelY, panelW, panelH);
        shapeRenderer.setColor(0.36f, 0.88f, 0.72f, 0.88f);
        shapeRenderer.rect(panelX, panelY + panelH - 3f * uiScale, panelW, 3f * uiScale);

        // Account status strip
        shapeRenderer.setColor(0.06f, 0.13f, 0.17f, 0.96f);
        shapeRenderer.rect(statusBarX, statusBarY, statusBarW, statusBarH);
        shapeRenderer.setColor(loggedIn ? 0.22f : 0.14f, loggedIn ? 0.20f : 0.30f, loggedIn ? 0.22f : 0.34f, 0.96f);
        shapeRenderer.rect(accountBarBtnRect.x, accountBarBtnRect.y, accountBarBtnRect.width, accountBarBtnRect.height);

        for (int i = 0; i < rootLabels.length; i++) {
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
        shapeRenderer.setColor(0.24f, 0.48f, 0.50f, 0.75f);
        shapeRenderer.rect(statusBarX, statusBarY, statusBarW, statusBarH);
        shapeRenderer.setColor(loggedIn ? 0.88f : 0.45f, loggedIn ? 0.48f : 0.92f, loggedIn ? 0.48f : 0.80f, 0.85f);
        shapeRenderer.rect(accountBarBtnRect.x, accountBarBtnRect.y, accountBarBtnRect.width, accountBarBtnRect.height);
        for (int i = 0; i < rootLabels.length; i++) {
            Rectangle r = rowHitRects[i];
            shapeRenderer.setColor(i == selectedIndex ? COL_BTN_SEL_OUTLINE : COL_BTN_DIM_OUTLINE);
            shapeRenderer.rect(r.x, r.y, r.width, r.height);
        }
        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        batch.setProjectionMatrix(screenProjection);
        batch.begin();

        float titleScale = 3.0f * uiScale;
        drawTitleOutlined(batch, "RUINFALL", panelX + panelW * 0.5f,
                panelY + panelH - 20f * uiScale - font.getLineHeight(titleScale), titleScale, COL_HEADER_GOLD);

        float subScale = 1.45f * uiScale;
        drawTextCentered(batch, "MAIN MENU", panelX + panelW * 0.5f,
                panelY + panelH - 50f * uiScale - font.getLineHeight(subScale), subScale, COL_SUBHEADER_TEAL);

        String statusTxt;
        Color statusCol;
        if (loggedIn) {
            statusTxt = "Logged in as: " + playerSession.getUsername();
            statusCol = COL_JADE_TEXT;
        } else if (playerSession != null && playerSession.isOfflineMode()) {
            statusTxt = "Offline mode - scores won't be saved";
            statusCol = COL_AMBER_TEXT;
        } else {
            statusTxt = "Guest Mode (Log in to save times)";
            statusCol = COL_OPT_DIM_TEXT;
        }
        float statusScale = 1.25f * uiScale;
        drawTextLeft(batch, statusTxt, statusBarX + 10f * uiScale,
                statusBarY + (statusBarH - font.getLineHeight(statusScale)) * 0.5f, statusScale, statusCol);

        String pillText = loggedIn ? "LOGOUT" : "LOGIN / REGISTER";
        float pillScale = 1.2f * uiScale;
        drawTextCenteredInRect(batch, pillText, accountBarBtnRect, pillScale, Color.WHITE);

        float btnScale = 1.75f * uiScale;
        for (int i = 0; i < rootLabels.length; i++) {
            drawTextCenteredInRect(batch, rootLabels[i], rowHitRects[i], btnScale,
                    i == selectedIndex ? Color.WHITE : COL_BTN_DIM_TEXT);
        }

        batch.end();

        if (statusBarClicked) {
            if (loggedIn) {
                playerSession.logout();
            } else {
                openAccountModal(false);
            }
            return MenuAction.NONE;
        }

        if (activated == 0) {
            mainView = MainView.LEVEL_SELECT;
            selectedIndex = 0;
        } else if (activated == 1) {
            if (loggedIn && playerSession != null) {
                playerSession.logout();
            } else {
                openAccountModal(false);
            }
        } else if (activated == 2) {
            mainView = MainView.OPTIONS;
            selectedIndex = 0;
        } else if (activated == 3) {
            return MenuAction.QUIT_APP;
        }
        return MenuAction.NONE;
    }

    private MenuAction renderAndPollAccountModal(SpriteBatch batch) {
        int screenW = Gdx.graphics.getWidth();
        int screenH = Gdx.graphics.getHeight();
        if (screenW <= 0 || screenH <= 0) return MenuAction.NONE;

        float uiScale = MathUtils.clamp(screenH / 720.0f, 0.85f, 1.75f);
        screenProjection.setToOrtho2D(0, 0, screenW, screenH);

        float panelW = Math.min(540f * uiScale, screenW * 0.88f);
        float padX = 30f * uiScale;
        float innerW = panelW - padX * 2f;
        float panelH = 440f * uiScale;
        float panelX = (screenW - panelW) * 0.5f;
        float panelY = (screenH - panelH) * 0.5f;

        float tabW = (innerW - 12f * uiScale) * 0.5f;
        float tabH = 38f * uiScale;
        float tabY = panelY + panelH - 124f * uiScale;
        tabLoginRect.set(panelX + padX, tabY, tabW, tabH);
        tabRegisterRect.set(panelX + padX + tabW + 12f * uiScale, tabY, tabW, tabH);

        float fieldH = 42f * uiScale;
        float userY = tabY - 64f * uiScale;
        float passY = userY - 68f * uiScale;
        usernameFieldRect.set(panelX + padX, userY, innerW, fieldH);
        passwordFieldRect.set(panelX + padX, passY, innerW, fieldH);

        float btnH = 42f * uiScale;
        float submitY = panelY + 74f * uiScale;
        float guestY = panelY + 24f * uiScale;
        submitBtnRect.set(panelX + padX, submitY, innerW, btnH);
        guestBtnRect.set(panelX + padX, guestY, innerW, btnH);

        boolean triggerSubmit = false;
        boolean triggerGuest = false;

        if (!authBusy && !accountModalGraceFrame) {
            if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
                passwordInput.setLength(0);
                mainView = MainView.ROOT;
                selectedIndex = 1;
                return MenuAction.NONE;
            }
            if (Gdx.input.isKeyJustPressed(Input.Keys.TAB)) {
                boolean shift = Gdx.input.isKeyPressed(Input.Keys.SHIFT_LEFT)
                        || Gdx.input.isKeyPressed(Input.Keys.SHIFT_RIGHT);
                AccountFocus[] order = AccountFocus.values();
                int idx = accountFocus.ordinal();
                accountFocus = order[(idx + (shift ? order.length - 1 : 1)) % order.length];
            } else if (Gdx.input.isKeyJustPressed(Input.Keys.DOWN)) {
                AccountFocus[] order = AccountFocus.values();
                accountFocus = order[(accountFocus.ordinal() + 1) % order.length];
            } else if (Gdx.input.isKeyJustPressed(Input.Keys.UP)) {
                AccountFocus[] order = AccountFocus.values();
                accountFocus = order[(accountFocus.ordinal() + order.length - 1) % order.length];
            }

            if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER)) {
                if (accountFocus == AccountFocus.USERNAME && passwordInput.length() == 0) {
                    accountFocus = AccountFocus.PASSWORD;
                } else if (accountFocus == AccountFocus.GUEST) {
                    triggerGuest = true;
                } else {
                    triggerSubmit = true;
                }
            }

            if (Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
                float mx = Gdx.input.getX();
                float my = screenH - Gdx.input.getY();
                if (tabLoginRect.contains(mx, my)) {
                    registerTab = false;
                    authFeedbackMessage = "";
                    authFeedbackIsError = false;
                } else if (tabRegisterRect.contains(mx, my)) {
                    registerTab = true;
                    authFeedbackMessage = "";
                    authFeedbackIsError = false;
                } else if (usernameFieldRect.contains(mx, my)) {
                    accountFocus = AccountFocus.USERNAME;
                } else if (passwordFieldRect.contains(mx, my)) {
                    accountFocus = AccountFocus.PASSWORD;
                } else if (submitBtnRect.contains(mx, my)) {
                    accountFocus = AccountFocus.SUBMIT;
                    triggerSubmit = true;
                } else if (guestBtnRect.contains(mx, my)) {
                    accountFocus = AccountFocus.GUEST;
                    triggerGuest = true;
                }
            }
        }
        accountModalGraceFrame = false;

        if (triggerGuest) {
            if (playerSession != null) {
                playerSession.continueAsGuest();
            }
            passwordInput.setLength(0);
            authFeedbackMessage = "";
            mainView = MainView.ROOT;
            selectedIndex = 0;
            return MenuAction.NONE;
        }

        if (triggerSubmit) {
            submitAccountForm();
        }

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.setProjectionMatrix(screenProjection);

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(0.01f, 0.02f, 0.04f, 0.68f);
        shapeRenderer.rect(0f, 0f, screenW, screenH);

        shapeRenderer.setColor(0.01f, 0.02f, 0.04f, 0.78f);
        shapeRenderer.rect(panelX + 5f * uiScale, panelY - 5f * uiScale, panelW, panelH);
        shapeRenderer.setColor(0.04f, 0.09f, 0.13f, 0.96f);
        shapeRenderer.rect(panelX, panelY, panelW, panelH);
        shapeRenderer.setColor(0.36f, 0.88f, 0.72f, 0.92f);
        shapeRenderer.rect(panelX, panelY + panelH - 3f * uiScale, panelW, 3f * uiScale);

        // Login / Register tabs
        shapeRenderer.setColor(!registerTab ? 0.14f : 0.07f, !registerTab ? 0.32f : 0.13f, !registerTab ? 0.36f : 0.17f, 0.96f);
        shapeRenderer.rect(tabLoginRect.x, tabLoginRect.y, tabLoginRect.width, tabLoginRect.height);
        shapeRenderer.setColor(registerTab ? 0.14f : 0.07f, registerTab ? 0.32f : 0.13f, registerTab ? 0.36f : 0.17f, 0.96f);
        shapeRenderer.rect(tabRegisterRect.x, tabRegisterRect.y, tabRegisterRect.width, tabRegisterRect.height);

        // Text input boxes
        shapeRenderer.setColor(accountFocus == AccountFocus.USERNAME ? 0.09f : 0.06f,
                accountFocus == AccountFocus.USERNAME ? 0.18f : 0.12f,
                accountFocus == AccountFocus.USERNAME ? 0.22f : 0.16f, 0.98f);
        shapeRenderer.rect(usernameFieldRect.x, usernameFieldRect.y, usernameFieldRect.width, usernameFieldRect.height);

        shapeRenderer.setColor(accountFocus == AccountFocus.PASSWORD ? 0.09f : 0.06f,
                accountFocus == AccountFocus.PASSWORD ? 0.18f : 0.12f,
                accountFocus == AccountFocus.PASSWORD ? 0.22f : 0.16f, 0.98f);
        shapeRenderer.rect(passwordFieldRect.x, passwordFieldRect.y, passwordFieldRect.width, passwordFieldRect.height);

        // Submit & Guest buttons
        boolean subSel = (accountFocus == AccountFocus.SUBMIT);
        shapeRenderer.setColor(subSel ? 0.16f : 0.10f, subSel ? 0.38f : 0.24f, subSel ? 0.40f : 0.28f, 0.96f);
        shapeRenderer.rect(submitBtnRect.x, submitBtnRect.y, submitBtnRect.width, submitBtnRect.height);

        boolean guestSel = (accountFocus == AccountFocus.GUEST);
        shapeRenderer.setColor(guestSel ? 0.13f : 0.07f, guestSel ? 0.26f : 0.13f, guestSel ? 0.30f : 0.16f, 0.96f);
        shapeRenderer.rect(guestBtnRect.x, guestBtnRect.y, guestBtnRect.width, guestBtnRect.height);
        shapeRenderer.end();

        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        shapeRenderer.setColor(0.36f, 0.78f, 0.72f, 0.70f);
        shapeRenderer.rect(panelX, panelY, panelW, panelH);
        shapeRenderer.setColor(!registerTab ? COL_BTN_SEL_OUTLINE : COL_BTN_DIM_OUTLINE);
        shapeRenderer.rect(tabLoginRect.x, tabLoginRect.y, tabLoginRect.width, tabLoginRect.height);
        shapeRenderer.setColor(registerTab ? COL_BTN_SEL_OUTLINE : COL_BTN_DIM_OUTLINE);
        shapeRenderer.rect(tabRegisterRect.x, tabRegisterRect.y, tabRegisterRect.width, tabRegisterRect.height);
        shapeRenderer.setColor(accountFocus == AccountFocus.USERNAME ? COL_BTN_SEL_OUTLINE : COL_BTN_DIM_OUTLINE);
        shapeRenderer.rect(usernameFieldRect.x, usernameFieldRect.y, usernameFieldRect.width, usernameFieldRect.height);
        shapeRenderer.setColor(accountFocus == AccountFocus.PASSWORD ? COL_BTN_SEL_OUTLINE : COL_BTN_DIM_OUTLINE);
        shapeRenderer.rect(passwordFieldRect.x, passwordFieldRect.y, passwordFieldRect.width, passwordFieldRect.height);
        shapeRenderer.setColor(accountFocus == AccountFocus.SUBMIT ? COL_BTN_SEL_OUTLINE : COL_BTN_DIM_OUTLINE);
        shapeRenderer.rect(submitBtnRect.x, submitBtnRect.y, submitBtnRect.width, submitBtnRect.height);
        shapeRenderer.setColor(accountFocus == AccountFocus.GUEST ? COL_BTN_SEL_OUTLINE : COL_BTN_DIM_OUTLINE);
        shapeRenderer.rect(guestBtnRect.x, guestBtnRect.y, guestBtnRect.width, guestBtnRect.height);
        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        boolean caretOn = ((int) (animTime * 2.2f) % 2) == 0;
        maskedPasswordBuf.setLength(0);
        for (int i = 0; i < passwordInput.length(); i++) {
            maskedPasswordBuf.append('*');
        }

        batch.setProjectionMatrix(screenProjection);
        batch.begin();

        float titleScale = 2.6f * uiScale;
        drawTitleOutlined(batch, "PLAYER ACCOUNT", panelX + panelW * 0.5f,
                panelY + panelH - 20f * uiScale - font.getLineHeight(titleScale), titleScale, COL_HEADER_GOLD);

        float hintScale = 1.25f * uiScale;
        drawTextCentered(batch, "TAB: NEXT FIELD  |  ENTER: SUBMIT  |  ESC: CANCEL", panelX + panelW * 0.5f,
                panelY + panelH - 52f * uiScale - font.getLineHeight(hintScale), hintScale, COL_CTRL_SUB_IDLE);

        float tabScale = 1.6f * uiScale;
        drawTextCenteredInRect(batch, "LOGIN", tabLoginRect, tabScale, !registerTab ? Color.WHITE : COL_BTN_DIM_TEXT);
        drawTextCenteredInRect(batch, "REGISTER", tabRegisterRect, tabScale, registerTab ? Color.WHITE : COL_BTN_DIM_TEXT);

        // Labels & field text
        float lblScale = 1.35f * uiScale;
        drawTextLeft(batch, "USERNAME", usernameFieldRect.x,
                usernameFieldRect.y + usernameFieldRect.height + 6f * uiScale, lblScale, COL_OPT_DIM_TEXT);
        drawTextLeft(batch, "PASSWORD", passwordFieldRect.x,
                passwordFieldRect.y + passwordFieldRect.height + 6f * uiScale, lblScale, COL_OPT_DIM_TEXT);

        float fieldScale = 1.6f * uiScale;
        String userDisplay = usernameInput.toString()
                + (accountFocus == AccountFocus.USERNAME && caretOn ? "|" : "");
        drawTextLeft(batch, userDisplay.isEmpty() ? "Enter username..." : userDisplay,
                usernameFieldRect.x + 12f * uiScale,
                usernameFieldRect.y + (usernameFieldRect.height - font.getLineHeight(fieldScale)) * 0.5f,
                fieldScale, usernameInput.length() == 0 && accountFocus != AccountFocus.USERNAME ? COL_BTN_DIM_TEXT : Color.WHITE);

        String passDisplay = maskedPasswordBuf.toString()
                + (accountFocus == AccountFocus.PASSWORD && caretOn ? "|" : "");
        drawTextLeft(batch, passDisplay.isEmpty() ? "Enter password..." : passDisplay,
                passwordFieldRect.x + 12f * uiScale,
                passwordFieldRect.y + (passwordFieldRect.height - font.getLineHeight(fieldScale)) * 0.5f,
                fieldScale, passwordInput.length() == 0 && accountFocus != AccountFocus.PASSWORD ? COL_BTN_DIM_TEXT : Color.WHITE);

        if (!authFeedbackMessage.isEmpty()) {
            float fbScale = 1.3f * uiScale;
            drawTextCentered(batch, authFeedbackMessage, panelX + panelW * 0.5f,
                    submitBtnRect.y + submitBtnRect.height + 8f * uiScale,
                    fbScale, authFeedbackIsError ? COL_ERR_TEXT : COL_JADE_TEXT);
        }

        String submitText = authBusy ? "PLEASE WAIT..." : (registerTab ? "CREATE ACCOUNT" : "LOGIN");
        float btnScale = 1.65f * uiScale;
        drawTextCenteredInRect(batch, submitText, submitBtnRect, btnScale, Color.WHITE);
        drawTextCenteredInRect(batch, "CONTINUE AS GUEST", guestBtnRect, btnScale,
                accountFocus == AccountFocus.GUEST ? Color.WHITE : COL_BTN_DIM_TEXT);

        batch.end();
        return MenuAction.NONE;
    }

    private void submitAccountForm() {
        String user = usernameInput.toString().trim();
        String pass = passwordInput.toString();
        if (user.isEmpty()) {
            authFeedbackIsError = true;
            authFeedbackMessage = "Username cannot be empty";
            accountFocus = AccountFocus.USERNAME;
            return;
        }
        if (user.length() > 24 || user.contains(" ")) {
            authFeedbackIsError = true;
            authFeedbackMessage = "Username must be 1-24 chars with no spaces";
            accountFocus = AccountFocus.USERNAME;
            return;
        }
        if (pass.length() < 4) {
            authFeedbackIsError = true;
            authFeedbackMessage = "Password must be at least 4 characters";
            accountFocus = AccountFocus.PASSWORD;
            return;
        }
        if (apiClient == null) {
            authFeedbackIsError = true;
            authFeedbackMessage = "Offline mode - scores won't be saved";
            return;
        }

        authBusy = true;
        authFeedbackIsError = false;
        authFeedbackMessage = registerTab ? "Creating account..." : "Logging in...";
        if (registerTab) {
            apiClient.register(user, pass, this::onAuthSuccess, this::onAuthError);
        } else {
            apiClient.login(user, pass, this::onAuthSuccess, this::onAuthError);
        }
    }

    private void onAuthSuccess(AuthResult result) {
        authBusy = false;
        if (playerSession != null && result != null) {
            playerSession.login(result.playerId, result.username);
            playerSession.markOnline();
        }
        passwordInput.setLength(0);
        authFeedbackMessage = "";
        authFeedbackIsError = false;
        mainView = MainView.ROOT;
        selectedIndex = 0;
    }

    private void onAuthError(String message, boolean offline) {
        authBusy = false;
        if (offline && playerSession != null) {
            playerSession.markOffline(message);
        }
        authFeedbackIsError = true;
        authFeedbackMessage = (message != null && !message.isBlank()) ? message : "Authentication failed";
    }

    // ------------------------------------------------------------------ //
    //  Level Complete & Best Times Leaderboard Overlay
    // ------------------------------------------------------------------ //

    public MenuAction updateAndRenderLevelComplete(SpriteBatch batch) {
        if (batch == null || !ensureGraphics()) return MenuAction.NONE;
        int screenW = Gdx.graphics.getWidth();
        int screenH = Gdx.graphics.getHeight();
        if (screenW <= 0 || screenH <= 0) return MenuAction.NONE;

        float uiScale = MathUtils.clamp(screenH / 720.0f, 0.85f, 1.75f);
        screenProjection.setToOrtho2D(0, 0, screenW, screenH);

        int btnCount = lcHasNextLevel ? 3 : 2;
        lcSelectedBtn = MathUtils.clamp(lcSelectedBtn, 0, btnCount - 1);

        float panelW = Math.min(720f * uiScale, screenW * 0.90f);
        float padX = 28f * uiScale;
        float innerW = panelW - padX * 2f;
        float tableH = 290f * uiScale;
        float summaryH = 62f * uiScale;
        float footerExtraH = (lcPlayerBest != null && lcPlayerBest.rank > 10) ? 28f * uiScale : 0f;
        float btnH = 42f * uiScale;
        float panelH = 74f * uiScale + summaryH + 12f * uiScale + tableH + footerExtraH + 18f * uiScale + btnH + 22f * uiScale;
        float panelX = (screenW - panelW) * 0.5f;
        float panelY = (screenH - panelH) * 0.5f;

        float summaryY = panelY + panelH - 74f * uiScale - summaryH;
        float tableTopY = summaryY - 12f * uiScale;
        float tableY = tableTopY - tableH;
        float btnY = panelY + 22f * uiScale;
        float btnGap = 14f * uiScale;
        float btnW = (innerW - (btnCount - 1) * btnGap) / btnCount;
        for (int i = 0; i < btnCount; i++) {
            lcBtnRects[i].set(panelX + padX + i * (btnW + btnGap), btnY, btnW, btnH);
        }

        int activatedBtn = -1;
        if (Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
            float mx = Gdx.input.getX();
            float my = screenH - Gdx.input.getY();
            for (int i = 0; i < btnCount; i++) {
                if (lcBtnRects[i].contains(mx, my)) {
                    lcSelectedBtn = i;
                    activatedBtn = i;
                    break;
                }
            }
        } else {
            float mx = Gdx.input.getX();
            float my = screenH - Gdx.input.getY();
            for (int i = 0; i < btnCount; i++) {
                if (lcBtnRects[i].contains(mx, my)) {
                    lcSelectedBtn = i;
                }
            }
        }

        if (Gdx.input.isKeyJustPressed(Input.Keys.LEFT) || Gdx.input.isKeyJustPressed(Input.Keys.A)
                || Gdx.input.isKeyJustPressed(Input.Keys.UP) || Gdx.input.isKeyJustPressed(Input.Keys.W)) {
            lcSelectedBtn = (lcSelectedBtn - 1 + btnCount) % btnCount;
        } else if (Gdx.input.isKeyJustPressed(Input.Keys.RIGHT) || Gdx.input.isKeyJustPressed(Input.Keys.D)
                || Gdx.input.isKeyJustPressed(Input.Keys.DOWN) || Gdx.input.isKeyJustPressed(Input.Keys.S)) {
            lcSelectedBtn = (lcSelectedBtn + 1) % btnCount;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER) || Gdx.input.isKeyJustPressed(Input.Keys.SPACE)) {
            activatedBtn = lcSelectedBtn;
        }

        boolean loggedIn = playerSession != null && playerSession.isLoggedIn();
        String activePlayerId = loggedIn ? playerSession.getPlayerId() : null;
        float pulse = 0.5f + 0.5f * MathUtils.sin(animTime * 5.0f);

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.setProjectionMatrix(screenProjection);

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(0.01f, 0.03f, 0.05f, 0.74f);
        shapeRenderer.rect(0f, 0f, screenW, screenH);

        shapeRenderer.setColor(0.01f, 0.02f, 0.04f, 0.80f);
        shapeRenderer.rect(panelX + 6f * uiScale, panelY - 6f * uiScale, panelW, panelH);
        shapeRenderer.setColor(0.04f, 0.09f, 0.12f, 0.96f);
        shapeRenderer.rect(panelX, panelY, panelW, panelH);
        shapeRenderer.setColor(1.0f, 0.88f, 0.36f, 0.94f);
        shapeRenderer.rect(panelX, panelY + panelH - 3f * uiScale, panelW, 3f * uiScale);

        // Summary banner box
        shapeRenderer.setColor(0.06f, 0.14f, 0.18f, 0.96f);
        shapeRenderer.rect(panelX + padX, summaryY, innerW, summaryH);

        // Leaderboard container
        shapeRenderer.setColor(0.03f, 0.07f, 0.10f, 0.96f);
        shapeRenderer.rect(panelX + padX, tableY, innerW, tableH);
        // Header strip
        float headerStripH = 26f * uiScale;
        shapeRenderer.setColor(0.08f, 0.19f, 0.23f, 0.96f);
        shapeRenderer.rect(panelX + padX, tableTopY - headerStripH, innerW, headerStripH);

        float rowH = 24f * uiScale;
        float rowGap = 2f * uiScale;
        float rowsTop = tableTopY - headerStripH - 4f * uiScale;
        if (!lcLoading && !lcOffline && !lcEntries.isEmpty()) {
            for (int i = 0; i < lcEntries.size() && i < 10; i++) {
                LeaderboardEntry entry = lcEntries.get(i);
                float ry = rowsTop - (i + 1) * rowH - i * rowGap;
                boolean isMe = activePlayerId != null && activePlayerId.equals(entry.playerId);
                if (isMe) {
                    shapeRenderer.setColor(0.16f, 0.34f, 0.28f, 0.95f);
                } else if (i % 2 == 0) {
                    shapeRenderer.setColor(0.05f, 0.11f, 0.14f, 0.85f);
                } else {
                    shapeRenderer.setColor(0.04f, 0.09f, 0.12f, 0.85f);
                }
                shapeRenderer.rect(panelX + padX + 4f * uiScale, ry, innerW - 8f * uiScale, rowH);
            }
        }

        // Action buttons
        for (int i = 0; i < btnCount; i++) {
            Rectangle r = lcBtnRects[i];
            boolean sel = (i == lcSelectedBtn);
            shapeRenderer.setColor(sel ? 0.15f : 0.07f, sel ? 0.33f : 0.14f, sel ? 0.36f : 0.18f, 0.96f);
            shapeRenderer.rect(r.x, r.y, r.width, r.height);
        }
        shapeRenderer.end();

        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        shapeRenderer.setColor(0.92f, 0.84f, 0.45f, 0.72f);
        shapeRenderer.rect(panelX, panelY, panelW, panelH);
        shapeRenderer.setColor(0.28f, 0.62f, 0.62f, 0.60f);
        shapeRenderer.rect(panelX + padX, summaryY, innerW, summaryH);
        shapeRenderer.rect(panelX + padX, tableY, innerW, tableH);
        for (int i = 0; i < btnCount; i++) {
            Rectangle r = lcBtnRects[i];
            shapeRenderer.setColor(i == lcSelectedBtn ? COL_BTN_SEL_OUTLINE : COL_BTN_DIM_OUTLINE);
            shapeRenderer.rect(r.x, r.y, r.width, r.height);
        }
        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        batch.setProjectionMatrix(screenProjection);
        batch.begin();

        float titleScale = 2.8f * uiScale;
        drawTitleOutlined(batch, "LEVEL COMPLETE", panelX + panelW * 0.5f,
                panelY + panelH - 18f * uiScale - font.getLineHeight(titleScale), titleScale, COL_GOLD_TEXT);

        float subTitleScale = 1.5f * uiScale;
        drawTextCentered(batch, lcLevelTitle, panelX + panelW * 0.5f,
                panelY + panelH - 48f * uiScale - font.getLineHeight(subTitleScale), subTitleScale, COL_JADE_TEXT);

        // Time summary
        float timeScale = 1.95f * uiScale;
        String timeLine = "YOUR TIME: " + LevelTimer.formatTimeMs(lcCompletionTimeMs);
        drawTextLeft(batch, timeLine, panelX + padX + 14f * uiScale,
                summaryY + summaryH - 12f * uiScale - font.getLineHeight(timeScale), timeScale, Color.WHITE);

        if (loggedIn && lcIsNewPersonalBest) {
            float badgeScale = 1.6f * uiScale;
            String badge = "NEW PERSONAL BEST!" + (lcPlayerRank > 0 ? ("  (RANK #" + lcPlayerRank + ")") : "");
            tempTextColor.set(1.0f, 0.85f + 0.15f * pulse, 0.35f + 0.25f * pulse, 1f);
            drawTextRight(batch, badge, panelX + panelW - padX - 14f * uiScale,
                    summaryY + summaryH - 14f * uiScale - font.getLineHeight(badgeScale), badgeScale, tempTextColor);
        }

        float subSumScale = 1.25f * uiScale;
        String subSummary;
        Color subSummaryCol;
        if (!loggedIn) {
            subSummary = "Guest Mode - Log in from Main Menu to save times & compete!";
            subSummaryCol = COL_AMBER_TEXT;
        } else if (lcOffline) {
            subSummary = lcStatusMessage.isEmpty() ? "Offline mode - scores won't be saved" : lcStatusMessage;
            subSummaryCol = COL_AMBER_TEXT;
        } else if (lcLoading) {
            subSummary = "Submitting time & fetching leaderboard...";
            subSummaryCol = COL_CTRL_SUB_IDLE;
        } else if (lcPersonalBestMs > 0L) {
            subSummary = "PERSONAL BEST: " + LevelTimer.formatTimeMs(lcPersonalBestMs)
                    + (lcPlayerRank > 0 ? ("   |   GLOBAL RANK: #" + lcPlayerRank) : "");
            subSummaryCol = COL_JADE_TEXT;
        } else if (!lcStatusMessage.isEmpty()) {
            subSummary = lcStatusMessage;
            subSummaryCol = COL_ERR_TEXT;
        } else {
            subSummary = "Signed in as: " + playerSession.getUsername();
            subSummaryCol = COL_JADE_TEXT;
        }
        drawTextLeft(batch, subSummary, panelX + padX + 14f * uiScale, summaryY + 10f * uiScale, subSumScale, subSummaryCol);

        // Table headers
        float colRankX = panelX + padX + 16f * uiScale;
        float colPlayerX = panelX + padX + 95f * uiScale;
        float colTimeRightX = panelX + panelW - padX - 18f * uiScale;
        float headerScale = 1.35f * uiScale;
        float headerTextY = tableTopY - headerStripH + (headerStripH - font.getLineHeight(headerScale)) * 0.5f;
        drawTextLeft(batch, "RANK", colRankX, headerTextY, headerScale, COL_GOLD_TEXT);
        drawTextLeft(batch, "PLAYER", colPlayerX, headerTextY, headerScale, COL_GOLD_TEXT);
        drawTextRight(batch, "TIME", colTimeRightX, headerTextY, headerScale, COL_GOLD_TEXT);

        if (lcLoading) {
            float msgScale = 1.7f * uiScale;
            drawTextCentered(batch, "Loading...", panelX + panelW * 0.5f,
                    tableY + (tableH - font.getLineHeight(msgScale)) * 0.5f, msgScale, COL_CTRL_SUB_IDLE);
        } else if (lcOffline) {
            float msgScale = 1.7f * uiScale;
            drawTextCentered(batch, "Backend Offline", panelX + panelW * 0.5f,
                    tableY + tableH * 0.54f - font.getLineHeight(msgScale), msgScale, COL_AMBER_TEXT);
            float hintScale = 1.3f * uiScale;
            drawTextCentered(batch, "Start Backend server to view & submit leaderboard times", panelX + panelW * 0.5f,
                    tableY + tableH * 0.40f - font.getLineHeight(hintScale), hintScale, COL_OPT_DIM_TEXT);
        } else if (lcEntries.isEmpty()) {
            float msgScale = 1.55f * uiScale;
            drawTextCentered(batch, "No times recorded yet for this stage.", panelX + panelW * 0.5f,
                    tableY + (tableH - font.getLineHeight(msgScale)) * 0.5f, msgScale, COL_OPT_DIM_TEXT);
        } else {
            float rowScale = 1.45f * uiScale;
            float rowTextOff = (rowH - font.getLineHeight(rowScale)) * 0.5f;
            for (int i = 0; i < lcEntries.size() && i < 10; i++) {
                LeaderboardEntry entry = lcEntries.get(i);
                float ry = rowsTop - (i + 1) * rowH - i * rowGap;
                float textY = ry + rowTextOff;
                boolean isMe = activePlayerId != null && activePlayerId.equals(entry.playerId);

                Color rowCol;
                if (isMe) {
                    rowCol = COL_GOLD_TEXT;
                } else if (entry.rank == 1) {
                    rowCol = COL_GOLD_TEXT;
                } else if (entry.rank == 2) {
                    rowCol = COL_SILVER_TEXT;
                } else if (entry.rank == 3) {
                    rowCol = COL_BRONZE_TEXT;
                } else {
                    rowCol = COL_OPT_DIM_TEXT;
                }

                drawTextLeft(batch, "#" + entry.rank, colRankX, textY, rowScale, rowCol);
                String nameDisplay = isMe ? (entry.username + " (YOU)") : entry.username;
                drawTextLeft(batch, nameDisplay, colPlayerX, textY, rowScale, rowCol);

                String formatted = LevelTimer.formatTimeMs(entry.completionTimeMs);
                drawTextRight(batch, formatted, colTimeRightX, textY, rowScale, rowCol);
            }
        }

        if (lcPlayerBest != null && lcPlayerBest.rank > 10) {
            float footScale = 1.35f * uiScale;
            String outTop = "YOUR RANK: #" + lcPlayerBest.rank + "  -  " + lcPlayerBest.username
                    + "  (" + LevelTimer.formatTimeMs(lcPlayerBest.completionTimeMs) + ")";
            drawTextCentered(batch, outTop, panelX + panelW * 0.5f,
                    tableY - 8f * uiScale - font.getLineHeight(footScale), footScale, COL_JADE_TEXT);
        }

        String[] btnLabels = lcHasNextLevel
                ? new String[] { "NEXT LEVEL", "PLAY AGAIN", "MAIN MENU" }
                : new String[] { "PLAY AGAIN", "MAIN MENU" };
        float btnScale = 1.6f * uiScale;
        for (int i = 0; i < btnCount; i++) {
            drawTextCenteredInRect(batch, btnLabels[i], lcBtnRects[i], btnScale,
                    i == lcSelectedBtn ? Color.WHITE : COL_BTN_DIM_TEXT);
        }

        batch.end();

        if (activatedBtn < 0) {
            return MenuAction.NONE;
        }
        if (lcHasNextLevel) {
            return switch (activatedBtn) {
                case 0 -> MenuAction.NEXT_LEVEL;
                case 1 -> MenuAction.PLAY_AGAIN;
                default -> MenuAction.QUIT_TO_MENU;
            };
        }
        return activatedBtn == 0 ? MenuAction.PLAY_AGAIN : MenuAction.QUIT_TO_MENU;
    }

    // ------------------------------------------------------------------ //
    //  Pause Mini-Menu
    // ------------------------------------------------------------------ //

    public MenuAction updateAndRenderPauseMenu(SpriteBatch batch) {
        if (batch == null || !ensureGraphics()) return MenuAction.NONE;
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

        float titleScale = 3.0f * uiScale;
        drawTitleOutlined(batch, title, panelX + panelW * 0.5f,
                panelY + panelH - 22f * uiScale - font.getLineHeight(titleScale), titleScale, COL_HEADER_GOLD);

        float subScale = 1.5f * uiScale;
        drawTextCentered(batch, subtitle, panelX + panelW * 0.5f,
                panelY + panelH - 54f * uiScale - font.getLineHeight(subScale), subScale, COL_SUBHEADER_TEAL);

        float btnScale = 1.75f * uiScale;
        for (int i = 0; i < labels.length; i++) {
            drawTextCenteredInRect(batch, labels[i], rowHitRects[i], btnScale,
                    i == selectedIndex ? Color.WHITE : COL_BTN_DIM_TEXT);
        }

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

        float titleScale = 2.6f * uiScale;
        drawTitleOutlined(batch, "OPTIONS", panelX + panelW * 0.5f,
                panelY + panelH - 20f * uiScale - font.getLineHeight(titleScale), titleScale, COL_HEADER_GOLD);

        float rowScale = 1.5f * uiScale;
        String[] volNames = {"Master Volume", "Music Volume", "SFX Volume"};
        for (int i = 0; i < 3; i++) {
            Rectangle r = rowHitRects[i];
            float textY = r.y + (r.height - font.getLineHeight(rowScale)) * 0.5f;
            drawTextLeft(batch, volNames[i], r.x + 12f * uiScale, textY, rowScale,
                    i == selectedIndex ? Color.WHITE : COL_OPT_DIM_TEXT);

            int pct = Math.round(getVolume(settings, i) * 100f);
            String pctText = pct + "%";
            drawTextRight(batch, pctText, minusHitRects[i].x - 10f * uiScale, textY, rowScale, COL_PCT_GOLD);

            drawTextCenteredInRect(batch, "-", minusHitRects[i], rowScale, Color.WHITE);
            drawTextCenteredInRect(batch, "+", plusHitRects[i], rowScale, Color.WHITE);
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
        drawTextCenteredInRect(batch, "RESET DEFAULTS", rowHitRects[resetRow], rowScale,
                selectedIndex == resetRow ? COL_RESET_SEL : COL_RESET_DIM);
        drawTextCenteredInRect(batch, "BACK", rowHitRects[backRow], rowScale,
                selectedIndex == backRow ? Color.WHITE : COL_BACK_DIM);

        batch.end();

        return pendingAction;
    }

    private void drawSelectorRow(SpriteBatch batch, Rectangle r, boolean selected, float uiScale,
                                 String label, String value, Color valueColor) {
        float rowScale = 1.5f * uiScale;
        float textY = r.y + (r.height - font.getLineHeight(rowScale)) * 0.5f;
        drawTextLeft(batch, label, r.x + 12f * uiScale, textY, rowScale, selected ? Color.WHITE : COL_OPT_DIM_TEXT);
        drawTextRight(batch, value, r.x + r.width - 14f * uiScale, textY, rowScale, valueColor);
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

        float titleScale = 2.5f * uiScale;
        drawTitleOutlined(batch, "KEYBOARD CONTROLS", panelX + panelW * 0.5f,
                panelY + panelH - 18f * uiScale - font.getLineHeight(titleScale), titleScale, COL_HEADER_GOLD);

        float subScale = 1.3f * uiScale;
        String sub = awaitingKeybind != null
            ? "PRESS ANY KEY FOR [" + awaitingKeybind.getDisplayLabel().toUpperCase() + "]  (ESC / RIGHT-CLICK TO CANCEL)"
            : "CLICK OR PRESS ENTER TO REBIND AN ACTION";
        drawTextCentered(batch, sub, panelX + panelW * 0.5f,
                panelY + panelH - 46f * uiScale - font.getLineHeight(subScale), subScale,
                awaitingKeybind != null ? COL_CTRL_SUB_WAIT : COL_CTRL_SUB_IDLE);

        float rowScale = 1.45f * uiScale;
        for (int i = 0; i < actions.length; i++) {
            GameSettings.Action action = actions[i];
            Rectangle r = rowHitRects[i];
            boolean listening = (awaitingKeybind == action);
            float textY = r.y + (r.height - font.getLineHeight(rowScale)) * 0.5f;
            drawTextLeft(batch, action.getDisplayLabel(), r.x + 12f * uiScale, textY, rowScale,
                    i == selectedIndex ? Color.WHITE : COL_CTRL_DIM_TEXT);

            String keyText = listening ? "PRESS KEY..." : "[" + settings.getKeybindName(action) + "]";
            drawTextRight(batch, keyText, r.x + r.width - 12f * uiScale, textY, rowScale,
                    listening ? COL_CTRL_KEY_WAIT : COL_CTRL_KEY_IDLE);
        }

        drawTextCenteredInRect(batch, "RESET TO DEFAULTS", rowHitRects[resetIdx], rowScale,
                selectedIndex == resetIdx ? COL_RESET_SEL : COL_RESET_DIM);
        drawTextCenteredInRect(batch, "BACK", rowHitRects[backIdx], rowScale,
                selectedIndex == backIdx ? Color.WHITE : COL_BACK_DIM);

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
        AssetManager.getInstance().updateMusicVolume();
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
