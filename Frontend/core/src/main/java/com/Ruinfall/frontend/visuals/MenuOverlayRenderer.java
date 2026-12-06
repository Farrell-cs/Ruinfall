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
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Rectangle;

import java.util.ArrayList;
import java.util.List;

/**
 * Pixel-art LibGDX UI renderer & input handler styled after Stage 1's Lush Caves:
 * - Atmospheric RUINFALL Title Screen with live Lush Caves parallax backdrop & mossy crest
 * - Main Menu (Play / Level Select with stage icons, Account Login/Register, Options, Quit)
 * - In-Game Pause Mini-Menu (Resume, Restart Level, Options, Quit to Main Menu)
 * - Level Complete Overlay (Speedrun time, Personal Best, Top 10 Leaderboard)
 * - Shared Options Panel (crystal volume sliders) & Two-Column Keyboard Controls Sub-Window
 */
public class MenuOverlayRenderer {
    public enum MenuAction {
        NONE,
        OPEN_MAIN_MENU,
        START_STAGE_1,
        START_STAGE_2,
        START_STAGE_3,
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
    private static final Color COL_TITLE_MAIN = new Color(0.90f, 0.99f, 0.93f, 1.0f);
    private static final Color COL_TITLE_SUB = new Color(0.54f, 0.94f, 0.84f, 0.96f);
    private static final Color COL_HEADER_GOLD = new Color(1.0f, 0.94f, 0.62f, 1.0f);
    private static final Color COL_SUBHEADER_TEAL = new Color(0.48f, 0.92f, 0.82f, 0.94f);
    private static final Color COL_PCT_GOLD = new Color(0.95f, 0.92f, 0.58f, 1f);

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
    private boolean suppressBackKeyThisFrame = false;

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
        MenuPixelTextures.ensureLoaded();
        LushCaveParallaxTextures.ensureLoaded();
        if (font == null) {
            font = new PixelArtFont();
        }
        return true;
    }

    // ------------------------------------------------------------------ //
    //  Pixel-Art Rendering Primitives (Zero ShapeRenderer)
    // ------------------------------------------------------------------ //

    private static float pixelScaleFor(float uiScale) {
        return MathUtils.clamp(Math.round(uiScale * 2f), 2f, 4f);
    }

    private void drawPixelRect(SpriteBatch batch, float x, float y, float w, float h,
                               float r, float g, float b, float a) {
        if (MenuPixelTextures.whitePixel == null || w <= 0f || h <= 0f) return;
        batch.setColor(r, g, b, a);
        batch.draw(MenuPixelTextures.whitePixel, x, y, w, h);
        batch.setColor(Color.WHITE);
    }

    private void drawDimOverlay(SpriteBatch batch, int screenW, int screenH, float alpha) {
        drawPixelRect(batch, 0f, 0f, screenW, screenH, 0.02f, 0.06f, 0.09f, alpha);
    }

    private static void drawScrollingBackdropLayer(SpriteBatch batch, Texture tex,
                                                   int screenW, int screenH,
                                                   float tileW, float scrollFrac) {
        if (tex == null || screenW <= 0 || screenH <= 0 || tileW <= 0f) return;
        float frac = scrollFrac % 1f;
        if (frac < 0f) frac += 1f;
        float startX = -frac * tileW;
        for (float x = startX; x < screenW; x += tileW) {
            batch.draw(tex, x, 0f, tileW, screenH);
        }
    }

    private void drawLushCavesBackdrop(SpriteBatch batch, int screenW, int screenH, float time, float tintAlpha) {
        float aspectRatio = (screenW / (float) Math.max(1, screenH)) / (320f / 180f);
        float uSpan = Math.max(1f, aspectRatio);
        float tileW = screenW / uSpan;

        // Layer 0: Warm golden-amber sunlit cenote haze
        batch.setColor(Color.WHITE);
        drawScrollingBackdropLayer(batch, LushCaveParallaxTextures.bg0, screenW, screenH, tileW, time * 0.008f);

        // Layer 1: Burgundy/plum crystal cavern arches
        drawScrollingBackdropLayer(batch, LushCaveParallaxTextures.bg1, screenW, screenH, tileW, time * 0.017f);

        // Layer 2: Emerald leafy canopy & hanging vines
        drawScrollingBackdropLayer(batch, LushCaveParallaxTextures.bg2, screenW, screenH, tileW, time * 0.030f);

        // Layer 3: Drifting golden-jade bioluminescent spores
        Texture fx0 = LushCaveParallaxTextures.fx0;
        if (fx0 != null) {
            float sporeAlpha = 0.65f + 0.25f * MathUtils.sin(time * 1.5f);
            batch.setColor(1f, 1f, 1f, sporeAlpha);
            drawScrollingBackdropLayer(batch, fx0, screenW, screenH, tileW, time * 0.046f);
            batch.setColor(Color.WHITE);
        }

        // Subtle dark-emerald vignette tint so UI panels & pixel text pop cleanly
        if (tintAlpha > 0f) {
            drawPixelRect(batch, 0f, 0f, screenW, screenH, 0.03f, 0.09f, 0.11f, tintAlpha);
        }
        Texture vig = LushCaveParallaxTextures.vignette;
        if (vig != null) {
            batch.setColor(0.08f, 0.16f, 0.18f, 0.62f);
            batch.draw(vig, 0f, 0f, screenW, screenH);
            batch.setColor(Color.WHITE);
        }
    }

    private void drawPanelFrame(SpriteBatch batch, float x, float y, float w, float h, float uiScale) {
        float pxScale = pixelScaleFor(uiScale);
        // Crisp pixel drop shadow
        drawPixelRect(batch, x + 3f * pxScale, y - 3f * pxScale, w, h, 0.02f, 0.04f, 0.06f, 0.68f);
        batch.setColor(Color.WHITE);
        MenuPixelTextures.drawNinePatch(batch, MenuPixelTextures.panelTex, x, y, w, h, 8, pxScale);
    }

    private void drawSubPanel(SpriteBatch batch, float x, float y, float w, float h, float uiScale) {
        float pxScale = pixelScaleFor(uiScale);
        batch.setColor(Color.WHITE);
        MenuPixelTextures.drawNinePatch(batch, MenuPixelTextures.subPanelTex, x, y, w, h, 8, pxScale);
    }

    private void drawButtonSprite(SpriteBatch batch, Rectangle r, Texture tex, float uiScale) {
        float pxScale = pixelScaleFor(uiScale);
        batch.setColor(Color.WHITE);
        MenuPixelTextures.drawNinePatch(batch, tex, r.x, r.y, r.width, r.height, 8, pxScale);
    }

    private void drawSmallButtonSprite(SpriteBatch batch, Rectangle r, Texture tex, float uiScale) {
        float pxScale = Math.max(1f, Math.round(uiScale * 1.5f));
        batch.setColor(Color.WHITE);
        MenuPixelTextures.drawNinePatch(batch, tex, r.x, r.y, r.width, r.height, 6, pxScale);
    }

    private void drawCursorPointers(SpriteBatch batch, Rectangle r, float uiScale, float time) {
        Texture cursor = MenuPixelTextures.cursorDiamond;
        if (cursor == null) return;
        float pxScale = pixelScaleFor(uiScale);
        float cw = cursor.getWidth() * pxScale;
        float ch = cursor.getHeight() * pxScale;
        float nudge = MathUtils.sin(time * 7.0f) * 2.5f * uiScale;
        float cy = r.y + (r.height - ch) * 0.5f;
        batch.setColor(Color.WHITE);
        batch.draw(cursor, r.x + 10f * uiScale + nudge, cy, cw, ch);
        batch.draw(cursor, r.x + r.width - 10f * uiScale - cw - nudge, cy, cw, ch);
    }

    private void drawSingleCursorPointer(SpriteBatch batch, Rectangle r, float uiScale, float time) {
        Texture cursor = MenuPixelTextures.cursorDiamond;
        if (cursor == null) return;
        float pxScale = Math.max(1.5f, pixelScaleFor(uiScale) * 0.85f);
        float cw = cursor.getWidth() * pxScale;
        float ch = cursor.getHeight() * pxScale;
        float nudge = MathUtils.sin(time * 7.0f) * 2.0f * uiScale;
        float cy = r.y + (r.height - ch) * 0.5f;
        batch.setColor(Color.WHITE);
        batch.draw(cursor, r.x - cw * 0.75f + nudge, cy, cw, ch);
    }

    private void drawOrnamentalDivider(SpriteBatch batch, float centerX, float y, float width, float uiScale) {
        Texture div = MenuPixelTextures.dividerTex;
        if (div == null) return;
        float pxScale = pixelScaleFor(uiScale);
        float h = div.getHeight() * pxScale;
        batch.setColor(Color.WHITE);
        MenuPixelTextures.drawNinePatch(batch, div, centerX - width * 0.5f, y, width, h, 8, pxScale);
    }

    private void drawPerchedFrogAndRelics(SpriteBatch batch, float panelX, float panelY, float panelW, float panelH,
                                          float uiScale, float time) {
        float pxScale = pixelScaleFor(uiScale);
        // Perched animated Tutorial Frog on top-left mossy corner of the panel
        boolean blinking = (time % 3.4f) > 3.22f;
        Texture frogTex = blinking ? LushCaveParallaxTextures.frogBlink : LushCaveParallaxTextures.frogIdle;
        if (frogTex != null) {
            float fw = frogTex.getWidth() * pxScale;
            float fh = frogTex.getHeight() * pxScale;
            float fx = panelX + 20f * uiScale;
            float fy = panelY + panelH - 2f * pxScale;
            batch.setColor(Color.WHITE);
            batch.draw(frogTex, fx, fy, fw, fh);
        }

        // Gleaming Diamond Pickaxe & bobbing Dash Crystal on top-right mossy corner
        Texture pickaxe = LushCaveParallaxTextures.pickaxeItem;
        if (pickaxe != null) {
            float pw = pickaxe.getWidth() * pxScale;
            float ph = pickaxe.getHeight() * pxScale;
            float bob = MathUtils.sin(time * 2.6f) * 2.5f * uiScale;
            float px = panelX + panelW - 20f * uiScale - pw;
            float py = panelY + panelH - 1f * pxScale + bob;
            batch.setColor(Color.WHITE);
            batch.draw(pickaxe, px, py, pw, ph);
        }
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
        suppressBackKeyThisFrame = false;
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
        suppressBackKeyThisFrame = false;
    }

    public void suppressBackKeyThisFrame() {
        suppressBackKeyThisFrame = true;
    }

    private boolean isBackKeyJustPressed() {
        if (suppressBackKeyThisFrame) {
            return false;
        }
        int pauseKey = GameSettings.getInstance().getKeybind(GameSettings.Action.PAUSE);
        return Gdx.input.isKeyJustPressed(pauseKey);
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
        float pxScale = pixelScaleFor(uiScale);
        screenProjection.setToOrtho2D(0, 0, screenW, screenH);
        float bob = MathUtils.sin(time * 2.1f) * 5f * uiScale;
        float pulse = 0.5f + 0.5f * MathUtils.sin(time * 3.8f);
        float cx = screenW * 0.5f;

        batch.setProjectionMatrix(screenProjection);
        batch.begin();

        // Lush Caves pixel-art parallax backdrop
        drawLushCavesBackdrop(batch, screenW, screenH, time, 0.34f);

        // Framed mossy-stone centerpiece plaque behind title
        float plaqueW = Math.min(640f * uiScale, screenW * 0.86f);
        float plaqueH = 290f * uiScale;
        float plaqueX = cx - plaqueW * 0.5f;
        float plaqueY = screenH * 0.50f - plaqueH * 0.5f;
        drawPanelFrame(batch, plaqueX, plaqueY, plaqueW, plaqueH, uiScale);

        // Perched animated Tutorial Frog & gleaming Pickaxe on top ledges of the title frame
        drawPerchedFrogAndRelics(batch, plaqueX, plaqueY, plaqueW, plaqueH, uiScale, time);

        // Mossy limestone & twin-crystal crossed-pickaxe Title Crest above RUINFALL
        Texture crest = MenuPixelTextures.titleCrest;
        if (crest != null) {
            float crestScale = Math.max(2f, Math.round(uiScale * 3.0f));
            float cw = crest.getWidth() * crestScale;
            float ch = crest.getHeight() * crestScale;
            batch.setColor(Color.WHITE);
            batch.draw(crest, cx - cw * 0.5f, plaqueY + plaqueH - ch * 0.55f + bob * 0.5f, cw, ch);
        }

        // Flanking glowing dash crystals inside the title frame
        Texture crystal = LushCaveParallaxTextures.dashCrystalFull;
        if (crystal != null) {
            float crScale = pxScale;
            float crW = crystal.getWidth() * crScale;
            float crH = crystal.getHeight() * crScale;
            float crBob = MathUtils.sin(time * 3.0f + 1.1f) * 3f * uiScale;
            float crY = plaqueY + plaqueH * 0.57f - crH * 0.5f + crBob;
            batch.setColor(Color.WHITE);
            batch.draw(crystal, plaqueX + 34f * uiScale, crY, crW, crH);
            batch.draw(crystal, plaqueX + plaqueW - 34f * uiScale - crW, crY, crW, crH);
        }

        // RUINFALL main pixel title
        float titleScale = 6.0f * uiScale;
        float ty = plaqueY + plaqueH * 0.62f + bob * 0.35f - font.getLineHeight(titleScale) * 0.5f;
        drawTitleOutlined(batch, "RUINFALL", cx, ty, titleScale, COL_TITLE_MAIN);

        // Ornamental pixel-art divider beneath title
        float ruleW = Math.min(440f * uiScale, plaqueW - 64f * uiScale);
        drawOrnamentalDivider(batch, cx, plaqueY + plaqueH * 0.42f, ruleW, uiScale);

        // Subtitle
        float subScale = 1.65f * uiScale;
        drawTextCentered(batch, "CRYSTAL CAVERN ACTION PLATFORMER", cx,
                plaqueY + plaqueH * 0.31f - font.getLineHeight(subScale) * 0.5f, subScale, COL_TITLE_SUB);

        // Recessed prompt pill at bottom of plaque
        float promptW = Math.min(470f * uiScale, plaqueW - 56f * uiScale);
        float promptH = 38f * uiScale;
        float promptX = cx - promptW * 0.5f;
        float promptY = plaqueY + 24f * uiScale;
        drawSubPanel(batch, promptX, promptY, promptW, promptH, uiScale);

        float promptScale = 1.75f * uiScale;
        tempTextColor.set(1.0f, 0.92f, 0.54f, 0.55f + 0.45f * pulse);
        drawTextCentered(batch, "PRESS ANY KEY OR CLICK TO START", cx,
                promptY + (promptH - font.getLineHeight(promptScale)) * 0.5f, promptScale, tempTextColor);

        batch.end();
    }

    // ------------------------------------------------------------------ //
    //  Main Menu & Level Select
    // ------------------------------------------------------------------ //

    public MenuAction updateAndRenderMainMenu(SpriteBatch batch) {
        if (batch == null || !ensureGraphics()) {
            suppressBackKeyThisFrame = false;
            return MenuAction.NONE;
        }
        try {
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
                    "STAGE 1: LUSH CAVERNS",
                    "STAGE 2: CRYSTAL OVERGROWTH",
                    "STAGE 3: CRYSTAL CAVE (EOCAECILIA)",
                    "BACK"
                };
                Texture[] icons = {
                    MenuPixelTextures.stage1Icon,
                    MenuPixelTextures.stage2Icon,
                    MenuPixelTextures.stage2Icon,
                    null
                };
                int clicked = renderButtonCard(batch, "SELECT STAGE", "CHOOSE YOUR DESCENT", labels, icons, 0, false);
                if (isBackKeyJustPressed()) {
                    mainView = MainView.ROOT;
                    selectedIndex = 0;
                    return MenuAction.NONE;
                }
                if (clicked == 0) return MenuAction.START_STAGE_1;
                if (clicked == 1) return MenuAction.START_STAGE_2;
                if (clicked == 2) return MenuAction.START_STAGE_3;
                if (clicked == 3) {
                    mainView = MainView.ROOT;
                    selectedIndex = 0;
                }
                return MenuAction.NONE;
            }

            return renderMainRootWithAccountBar(batch);
        } finally {
            suppressBackKeyThisFrame = false;
        }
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

        float panelW = Math.min(540f * uiScale, screenW * 0.88f);
        float btnH = 46f * uiScale;
        float btnGap = 12f * uiScale;
        float headerH = 136f * uiScale;
        float padX = 32f * uiScale;
        float padBottom = 28f * uiScale;
        float panelH = headerH + rootLabels.length * btnH + Math.max(0, rootLabels.length - 1) * btnGap + padBottom;
        float panelX = (screenW - panelW) * 0.5f;
        float panelY = (screenH - panelH) * 0.5f;

        float statusBarX = panelX + padX;
        float statusBarW = panelW - padX * 2f;
        float statusBarH = 36f * uiScale;
        float statusBarY = panelY + panelH - 122f * uiScale;
        float pillW = (loggedIn ? 94f : 154f) * uiScale;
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

        batch.setProjectionMatrix(screenProjection);
        batch.begin();

        // Lush Caves atmospheric pixel-art parallax backdrop
        drawLushCavesBackdrop(batch, screenW, screenH, animTime, 0.42f);

        // Main mossy-stone 9-patch card
        drawPanelFrame(batch, panelX, panelY, panelW, panelH, uiScale);

        // Perched frog & gleaming pickaxe on the top mossy ledge
        drawPerchedFrogAndRelics(batch, panelX, panelY, panelW, panelH, uiScale, animTime);

        // Small decorative crest centered at top rim
        Texture crest = MenuPixelTextures.titleCrest;
        if (crest != null) {
            float crestScale = Math.max(2f, Math.round(uiScale * 2.0f));
            float cw = crest.getWidth() * crestScale;
            float ch = crest.getHeight() * crestScale;
            batch.setColor(Color.WHITE);
            batch.draw(crest, panelX + (panelW - cw) * 0.5f, panelY + panelH - ch * 0.42f, cw, ch);
        }

        float titleScale = 3.0f * uiScale;
        drawTitleOutlined(batch, "RUINFALL", panelX + panelW * 0.5f,
                panelY + panelH - 28f * uiScale - font.getLineHeight(titleScale), titleScale, COL_HEADER_GOLD);

        float subScale = 1.4f * uiScale;
        drawTextCentered(batch, "MAIN MENU", panelX + panelW * 0.5f,
                panelY + panelH - 58f * uiScale - font.getLineHeight(subScale), subScale, COL_SUBHEADER_TEAL);

        drawOrnamentalDivider(batch, panelX + panelW * 0.5f, panelY + panelH - 78f * uiScale,
                Math.min(340f * uiScale, statusBarW), uiScale);

        // Recessed stone Account Status strip
        drawSubPanel(batch, statusBarX, statusBarY, statusBarW, statusBarH, uiScale);
        drawSmallButtonSprite(batch, accountBarBtnRect,
                loggedIn ? MenuPixelTextures.btnNormalTex : MenuPixelTextures.btnAccentTex, uiScale);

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
        float statusScale = 1.2f * uiScale;
        drawTextLeft(batch, statusTxt, statusBarX + 10f * uiScale,
                statusBarY + (statusBarH - font.getLineHeight(statusScale)) * 0.5f, statusScale, statusCol);

        String pillText = loggedIn ? "LOGOUT" : "LOGIN / REGISTER";
        float pillScale = 1.15f * uiScale;
        drawTextCenteredInRect(batch, pillText, accountBarBtnRect, pillScale, Color.WHITE);

        // Pixel-art 9-patch menu buttons
        float btnScale = 1.75f * uiScale;
        for (int i = 0; i < rootLabels.length; i++) {
            Rectangle r = rowHitRects[i];
            boolean sel = (i == selectedIndex);
            Texture btnTex = sel
                    ? MenuPixelTextures.btnHoverTex
                    : (i == 0 ? MenuPixelTextures.btnAccentTex : MenuPixelTextures.btnNormalTex);
            drawButtonSprite(batch, r, btnTex, uiScale);
            if (sel) {
                drawCursorPointers(batch, r, uiScale, animTime);
            }
            drawTextCenteredInRect(batch, rootLabels[i], r, btnScale,
                    sel ? Color.WHITE : (i == 0 ? COL_HEADER_GOLD : COL_BTN_DIM_TEXT));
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
        float panelH = 446f * uiScale;
        float panelX = (screenW - panelW) * 0.5f;
        float panelY = (screenH - panelH) * 0.5f;

        float tabW = (innerW - 12f * uiScale) * 0.5f;
        float tabH = 38f * uiScale;
        float tabY = panelY + panelH - 126f * uiScale;
        tabLoginRect.set(panelX + padX, tabY, tabW, tabH);
        tabRegisterRect.set(panelX + padX + tabW + 12f * uiScale, tabY, tabW, tabH);

        float fieldH = 42f * uiScale;
        float userY = tabY - 64f * uiScale;
        float passY = userY - 68f * uiScale;
        usernameFieldRect.set(panelX + padX, userY, innerW, fieldH);
        passwordFieldRect.set(panelX + padX, passY, innerW, fieldH);

        float btnH = 42f * uiScale;
        float submitY = panelY + 76f * uiScale;
        float guestY = panelY + 24f * uiScale;
        submitBtnRect.set(panelX + padX, submitY, innerW, btnH);
        guestBtnRect.set(panelX + padX, guestY, innerW, btnH);

        boolean triggerSubmit = false;
        boolean triggerGuest = false;

        if (!authBusy && !accountModalGraceFrame) {
            boolean typingText = (accountFocus == AccountFocus.USERNAME || accountFocus == AccountFocus.PASSWORD);
            if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE) || (!typingText && isBackKeyJustPressed())) {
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

        boolean caretOn = ((int) (animTime * 2.2f) % 2) == 0;
        maskedPasswordBuf.setLength(0);
        for (int i = 0; i < passwordInput.length(); i++) {
            maskedPasswordBuf.append('*');
        }

        batch.setProjectionMatrix(screenProjection);
        batch.begin();

        // Lush Caves backdrop + darker dimmer for modal focus
        drawLushCavesBackdrop(batch, screenW, screenH, animTime, 0.58f);

        // Main stone & moss panel
        drawPanelFrame(batch, panelX, panelY, panelW, panelH, uiScale);

        float titleScale = 2.6f * uiScale;
        drawTitleOutlined(batch, "PLAYER ACCOUNT", panelX + panelW * 0.5f,
                panelY + panelH - 22f * uiScale - font.getLineHeight(titleScale), titleScale, COL_HEADER_GOLD);

        float hintScale = 1.2f * uiScale;
        drawTextCentered(batch, "TAB: NEXT FIELD  |  ENTER: SUBMIT  |  ESC: CANCEL", panelX + panelW * 0.5f,
                panelY + panelH - 54f * uiScale - font.getLineHeight(hintScale), hintScale, COL_CTRL_SUB_IDLE);

        drawOrnamentalDivider(batch, panelX + panelW * 0.5f, panelY + panelH - 76f * uiScale,
                Math.min(380f * uiScale, innerW), uiScale);

        // Login / Register pixel-art tabs
        drawButtonSprite(batch, tabLoginRect,
                !registerTab ? MenuPixelTextures.btnHoverTex : MenuPixelTextures.btnNormalTex, uiScale);
        drawButtonSprite(batch, tabRegisterRect,
                registerTab ? MenuPixelTextures.btnHoverTex : MenuPixelTextures.btnNormalTex, uiScale);

        float tabScale = 1.6f * uiScale;
        drawTextCenteredInRect(batch, "LOGIN", tabLoginRect, tabScale, !registerTab ? Color.WHITE : COL_BTN_DIM_TEXT);
        drawTextCenteredInRect(batch, "REGISTER", tabRegisterRect, tabScale, registerTab ? Color.WHITE : COL_BTN_DIM_TEXT);

        // Recessed stone input slots
        drawButtonSprite(batch, usernameFieldRect,
                accountFocus == AccountFocus.USERNAME ? MenuPixelTextures.inputFocusedTex : MenuPixelTextures.inputTex, uiScale);
        drawButtonSprite(batch, passwordFieldRect,
                accountFocus == AccountFocus.PASSWORD ? MenuPixelTextures.inputFocusedTex : MenuPixelTextures.inputTex, uiScale);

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

        // Submit & Guest pixel-art buttons
        boolean subSel = (accountFocus == AccountFocus.SUBMIT);
        Texture submitTex = authBusy
                ? MenuPixelTextures.btnDisabledTex
                : (subSel ? MenuPixelTextures.btnHoverTex : MenuPixelTextures.btnAccentTex);
        drawButtonSprite(batch, submitBtnRect, submitTex, uiScale);
        if (subSel && !authBusy) {
            drawCursorPointers(batch, submitBtnRect, uiScale, animTime);
        }

        boolean guestSel = (accountFocus == AccountFocus.GUEST);
        drawButtonSprite(batch, guestBtnRect,
                guestSel ? MenuPixelTextures.btnHoverTex : MenuPixelTextures.btnNormalTex, uiScale);
        if (guestSel) {
            drawCursorPointers(batch, guestBtnRect, uiScale, animTime);
        }

        String submitText = authBusy ? "PLEASE WAIT..." : (registerTab ? "CREATE ACCOUNT" : "LOGIN");
        float btnScale = 1.65f * uiScale;
        drawTextCenteredInRect(batch, submitText, submitBtnRect, btnScale, authBusy ? COL_BTN_DIM_TEXT : Color.WHITE);
        drawTextCenteredInRect(batch, "CONTINUE AS GUEST", guestBtnRect, btnScale,
                guestSel ? Color.WHITE : COL_BTN_DIM_TEXT);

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
        float panelH = 78f * uiScale + summaryH + 12f * uiScale + tableH + footerExtraH + 18f * uiScale + btnH + 24f * uiScale;
        float panelX = (screenW - panelW) * 0.5f;
        float panelY = (screenH - panelH) * 0.5f;

        float summaryY = panelY + panelH - 78f * uiScale - summaryH;
        float tableTopY = summaryY - 12f * uiScale;
        float tableY = tableTopY - tableH;
        float btnY = panelY + 24f * uiScale;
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

        batch.setProjectionMatrix(screenProjection);
        batch.begin();

        // Dimmer over gameplay + mossy stone 9-patch card
        drawDimOverlay(batch, screenW, screenH, 0.74f);
        drawPanelFrame(batch, panelX, panelY, panelW, panelH, uiScale);

        float titleScale = 2.8f * uiScale;
        drawTitleOutlined(batch, "LEVEL COMPLETE", panelX + panelW * 0.5f,
                panelY + panelH - 20f * uiScale - font.getLineHeight(titleScale), titleScale, COL_GOLD_TEXT);

        float subTitleScale = 1.5f * uiScale;
        drawTextCentered(batch, lcLevelTitle, panelX + panelW * 0.5f,
                panelY + panelH - 50f * uiScale - font.getLineHeight(subTitleScale), subTitleScale, COL_JADE_TEXT);

        drawOrnamentalDivider(batch, panelX + panelW * 0.5f, summaryY + summaryH + 4f * uiScale,
                Math.min(420f * uiScale, innerW), uiScale);

        // Summary banner box (recessed stone sub-panel)
        drawSubPanel(batch, panelX + padX, summaryY, innerW, summaryH, uiScale);

        // Leaderboard container (recessed stone sub-panel)
        drawSubPanel(batch, panelX + padX, tableY, innerW, tableH, uiScale);

        // Header strip inside leaderboard
        float headerStripH = 26f * uiScale;
        float insetPad = 4f * uiScale;
        drawPixelRect(batch, panelX + padX + insetPad, tableTopY - headerStripH - 2f * uiScale,
                innerW - insetPad * 2f, headerStripH, 0.10f, 0.24f, 0.29f, 0.92f);

        float rowH = 24f * uiScale;
        float rowGap = 2f * uiScale;
        float rowsTop = tableTopY - headerStripH - 6f * uiScale;
        if (!lcLoading && !lcOffline && !lcEntries.isEmpty()) {
            for (int i = 0; i < lcEntries.size() && i < 10; i++) {
                LeaderboardEntry entry = lcEntries.get(i);
                float ry = rowsTop - (i + 1) * rowH - i * rowGap;
                boolean isMe = activePlayerId != null && activePlayerId.equals(entry.playerId);
                if (isMe) {
                    drawPixelRect(batch, panelX + padX + 6f * uiScale, ry, innerW - 12f * uiScale, rowH,
                            0.14f, 0.36f, 0.30f, 0.92f);
                } else if (i % 2 == 0) {
                    drawPixelRect(batch, panelX + padX + 6f * uiScale, ry, innerW - 12f * uiScale, rowH,
                            0.07f, 0.14f, 0.18f, 0.80f);
                } else {
                    drawPixelRect(batch, panelX + padX + 6f * uiScale, ry, innerW - 12f * uiScale, rowH,
                            0.05f, 0.10f, 0.14f, 0.80f);
                }
            }
        }

        // Time summary text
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
        float headerTextY = tableTopY - headerStripH - 2f * uiScale + (headerStripH - font.getLineHeight(headerScale)) * 0.5f;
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
            Rectangle r = lcBtnRects[i];
            boolean sel = (i == lcSelectedBtn);
            Texture btnTex = sel
                    ? MenuPixelTextures.btnHoverTex
                    : (i == 0 ? MenuPixelTextures.btnAccentTex : MenuPixelTextures.btnNormalTex);
            drawButtonSprite(batch, r, btnTex, uiScale);
            if (sel) {
                drawCursorPointers(batch, r, uiScale, animTime);
            }
            drawTextCenteredInRect(batch, btnLabels[i], r, btnScale,
                    sel ? Color.WHITE : (i == 0 ? COL_HEADER_GOLD : COL_BTN_DIM_TEXT));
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
        if (batch == null || !ensureGraphics()) {
            suppressBackKeyThisFrame = false;
            return MenuAction.NONE;
        }
        try {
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
            int clicked = renderButtonCard(batch, "PAUSED", "GAME FROZEN", pauseLabels, null, 0, true);
            if (clicked == 0) return MenuAction.RESUME;
            if (clicked == 1) return MenuAction.RESTART_LEVEL;
            if (clicked == 2) {
                pauseView = PauseView.OPTIONS;
                selectedIndex = 0;
            } else if (clicked == 3) {
                return MenuAction.QUIT_TO_MENU;
            }
            return MenuAction.NONE;
        } finally {
            suppressBackKeyThisFrame = false;
        }
    }

    // ------------------------------------------------------------------ //
    //  Shared Button Card Renderer (Level Select & Pause)
    // ------------------------------------------------------------------ //

    private int renderButtonCard(SpriteBatch batch, String title, String subtitle,
                                 String[] labels, Texture[] rowIcons, int accentIndex, boolean dimBackdrop) {
        int screenW = Gdx.graphics.getWidth();
        int screenH = Gdx.graphics.getHeight();
        if (screenW <= 0 || screenH <= 0) return -1;

        float uiScale = MathUtils.clamp(screenH / 720.0f, 0.85f, 1.75f);
        float pxScale = pixelScaleFor(uiScale);
        screenProjection.setToOrtho2D(0, 0, screenW, screenH);

        float panelW = Math.min(rowIcons != null ? 580f * uiScale : 500f * uiScale, screenW * 0.88f);
        float btnH = (rowIcons != null ? 52f : 46f) * uiScale;
        float btnGap = 12f * uiScale;
        float headerH = 98f * uiScale;
        float padX = 32f * uiScale;
        float padBottom = 28f * uiScale;
        float panelH = headerH + labels.length * btnH + Math.max(0, labels.length - 1) * btnGap + padBottom;
        float panelX = (screenW - panelW) * 0.5f;
        float panelY = (screenH - panelH) * 0.5f;

        for (int i = 0; i < labels.length; i++) {
            float bx = panelX + padX;
            float by = panelY + panelH - headerH - (i + 1) * btnH - i * btnGap;
            rowHitRects[i].set(bx, by, panelW - padX * 2f, btnH);
        }

        int activated = handleVerticalNavigation(labels.length);

        batch.setProjectionMatrix(screenProjection);
        batch.begin();

        if (dimBackdrop) {
            drawDimOverlay(batch, screenW, screenH, 0.68f);
        } else {
            drawLushCavesBackdrop(batch, screenW, screenH, animTime, 0.42f);
        }

        // Mossy-stone 9-patch card
        drawPanelFrame(batch, panelX, panelY, panelW, panelH, uiScale);
        drawPerchedFrogAndRelics(batch, panelX, panelY, panelW, panelH, uiScale, animTime);

        float titleScale = 3.0f * uiScale;
        drawTitleOutlined(batch, title, panelX + panelW * 0.5f,
                panelY + panelH - 22f * uiScale - font.getLineHeight(titleScale), titleScale, COL_HEADER_GOLD);

        float subScale = 1.45f * uiScale;
        drawTextCentered(batch, subtitle, panelX + panelW * 0.5f,
                panelY + panelH - 54f * uiScale - font.getLineHeight(subScale), subScale, COL_SUBHEADER_TEAL);

        drawOrnamentalDivider(batch, panelX + panelW * 0.5f, panelY + panelH - 78f * uiScale,
                Math.min(340f * uiScale, panelW - padX * 2f), uiScale);

        float btnScale = 1.7f * uiScale;
        for (int i = 0; i < labels.length; i++) {
            Rectangle r = rowHitRects[i];
            boolean sel = (i == selectedIndex);
            Texture btnTex = sel
                    ? MenuPixelTextures.btnHoverTex
                    : (i == accentIndex ? MenuPixelTextures.btnAccentTex : MenuPixelTextures.btnNormalTex);
            drawButtonSprite(batch, r, btnTex, uiScale);

            Texture icon = (rowIcons != null && i < rowIcons.length) ? rowIcons[i] : null;
            if (icon != null) {
                float iconSize = icon.getWidth() * pxScale;
                float iconX = r.x + (sel ? 34f * uiScale : 16f * uiScale);
                float iconY = r.y + (r.height - iconSize) * 0.5f;
                batch.setColor(Color.WHITE);
                batch.draw(icon, iconX, iconY, iconSize, iconSize);
                if (sel) {
                    drawSingleCursorPointer(batch, r, uiScale, animTime);
                }
                float textY = r.y + (r.height - font.getLineHeight(btnScale)) * 0.5f;
                drawTextLeft(batch, labels[i], iconX + iconSize + 12f * uiScale, textY, btnScale,
                        sel ? Color.WHITE : (i == accentIndex ? COL_HEADER_GOLD : COL_BTN_DIM_TEXT));
            } else {
                if (sel) {
                    drawCursorPointers(batch, r, uiScale, animTime);
                }
                drawTextCenteredInRect(batch, labels[i], r, btnScale,
                        sel ? Color.WHITE : (i == accentIndex ? COL_HEADER_GOLD : COL_BTN_DIM_TEXT));
            }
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
        float pxScale = pixelScaleFor(uiScale);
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

        float panelW = Math.min(620f * uiScale, screenW * 0.90f);
        float rowH = 38f * uiScale;
        float rowGap = 8f * uiScale;
        float headerH = 74f * uiScale;
        float padX = 32f * uiScale;
        float padBot = 24f * uiScale;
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
                sliderHitRects[i].set(rightEdge - btnW - 10f * uiScale - barW, ry + 11f * uiScale, barW, 16f * uiScale);
                minusHitRects[i].set(sliderHitRects[i].x - 10f * uiScale - btnW, ry + 5f * uiScale, btnW, rowH - 10f * uiScale);
            }
        }

        if (isBackKeyJustPressed()) {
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

        // Render Options Panel (100% Pixel-Art Sprites)
        batch.setProjectionMatrix(screenProjection);
        batch.begin();

        if (dimBackdrop) {
            drawDimOverlay(batch, screenW, screenH, 0.72f);
        } else {
            drawLushCavesBackdrop(batch, screenW, screenH, animTime, 0.44f);
        }

        drawPanelFrame(batch, panelX, panelY, panelW, panelH, uiScale);

        float titleScale = 2.6f * uiScale;
        drawTitleOutlined(batch, "OPTIONS", panelX + panelW * 0.5f,
                panelY + panelH - 18f * uiScale - font.getLineHeight(titleScale), titleScale, COL_HEADER_GOLD);

        drawOrnamentalDivider(batch, panelX + panelW * 0.5f, panelY + panelH - 58f * uiScale,
                Math.min(360f * uiScale, panelW - padX * 2f), uiScale);

        for (int i = 0; i < totalRows; i++) {
            Rectangle r = rowHitRects[i];
            boolean sel = (i == selectedIndex);
            Texture rowTex;
            if (sel) {
                rowTex = MenuPixelTextures.btnHoverTex;
            } else if (i == controlsRow) {
                rowTex = MenuPixelTextures.btnAccentTex;
            } else {
                rowTex = MenuPixelTextures.btnNormalTex;
            }
            drawButtonSprite(batch, r, rowTex, uiScale);
            if (sel) {
                drawSingleCursorPointer(batch, r, uiScale, animTime);
            }

            if (i < 3) {
                float vol = MathUtils.clamp(getVolume(settings, i), 0f, 1f);
                drawSmallButtonSprite(batch, minusHitRects[i], MenuPixelTextures.btnNormalTex, uiScale);
                drawSmallButtonSprite(batch, plusHitRects[i], MenuPixelTextures.btnNormalTex, uiScale);

                // Pixel-art carved stone slider trough
                Rectangle sRect = sliderHitRects[i];
                MenuPixelTextures.drawNinePatch(batch, MenuPixelTextures.sliderTrackTex,
                        sRect.x, sRect.y, sRect.width, sRect.height, 3, pxScale);

                // Faceted emerald-cyan crystal slider fill
                float fillPad = 2f * uiScale;
                float fillMaxW = Math.max(0f, sRect.width - fillPad * 2f);
                float fillW = fillMaxW * vol;
                if (fillW > 1f && MenuPixelTextures.sliderFillTex != null) {
                    batch.setColor(Color.WHITE);
                    batch.draw(MenuPixelTextures.sliderFillTex,
                            sRect.x + fillPad, sRect.y + fillPad * 0.5f,
                            fillW, Math.max(2f, sRect.height - fillPad));
                }

                // Faceted diamond-cyan crystal slider knob
                Texture knob = MenuPixelTextures.sliderKnobTex;
                if (knob != null) {
                    float kw = knob.getWidth() * pxScale * 0.85f;
                    float kh = knob.getHeight() * pxScale * 0.85f;
                    float kx = sRect.x + fillPad + fillW - kw * 0.5f;
                    float ky = sRect.y + (sRect.height - kh) * 0.5f;
                    batch.setColor(Color.WHITE);
                    batch.draw(knob, kx, ky, kw, kh);
                }
            }
        }

        float rowScale = 1.5f * uiScale;
        String[] volNames = {"Master Volume", "Music Volume", "SFX Volume"};
        for (int i = 0; i < 3; i++) {
            Rectangle r = rowHitRects[i];
            float textY = r.y + (r.height - font.getLineHeight(rowScale)) * 0.5f;
            drawTextLeft(batch, volNames[i], r.x + 14f * uiScale, textY, rowScale,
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
        drawTextLeft(batch, label, r.x + 14f * uiScale, textY, rowScale, selected ? Color.WHITE : COL_OPT_DIM_TEXT);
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
        float colGap = 26f * uiScale;
        float headerH = 86f * uiScale;
        float padX = 32f * uiScale;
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
            if (isBackKeyJustPressed()) {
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

        batch.setProjectionMatrix(screenProjection);
        batch.begin();

        if (dimBackdrop) {
            drawDimOverlay(batch, screenW, screenH, 0.78f);
        } else {
            drawLushCavesBackdrop(batch, screenW, screenH, animTime, 0.56f);
        }

        drawPanelFrame(batch, panelX, panelY, panelW, panelH, uiScale);

        float titleScale = 2.5f * uiScale;
        drawTitleOutlined(batch, "KEYBOARD CONTROLS", panelX + panelW * 0.5f,
                panelY + panelH - 18f * uiScale - font.getLineHeight(titleScale), titleScale, COL_HEADER_GOLD);

        float subScale = 1.3f * uiScale;
        String sub = awaitingKeybind != null
            ? "PRESS ANY KEY FOR [" + awaitingKeybind.getDisplayLabel().toUpperCase() + "]  ("
                + (awaitingKeybind == GameSettings.Action.PAUSE ? "RIGHT-CLICK TO CANCEL)" : "ESC / RIGHT-CLICK TO CANCEL)")
            : "CLICK OR PRESS ENTER TO REBIND AN ACTION";
        drawTextCentered(batch, sub, panelX + panelW * 0.5f,
                panelY + panelH - 46f * uiScale - font.getLineHeight(subScale), subScale,
                awaitingKeybind != null ? COL_CTRL_SUB_WAIT : COL_CTRL_SUB_IDLE);

        drawOrnamentalDivider(batch, panelX + panelW * 0.5f, panelY + panelH - 72f * uiScale,
                Math.min(480f * uiScale, innerW), uiScale);

        for (int i = 0; i < totalItems; i++) {
            Rectangle r = rowHitRects[i];
            boolean sel = (i == selectedIndex);
            boolean listening = (i < actions.length && awaitingKeybind == actions[i]);
            Texture cellTex = listening
                    ? MenuPixelTextures.btnListeningTex
                    : (sel ? MenuPixelTextures.btnHoverTex : MenuPixelTextures.btnNormalTex);
            drawButtonSprite(batch, r, cellTex, uiScale);
            if (sel && !listening) {
                drawSingleCursorPointer(batch, r, uiScale, animTime);
            }
        }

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
        if (font != null) {
            font.dispose();
            font = null;
        }
        MenuPixelTextures.dispose();
    }
}
