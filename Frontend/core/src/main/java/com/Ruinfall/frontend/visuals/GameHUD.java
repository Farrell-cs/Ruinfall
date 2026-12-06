package com.Ruinfall.frontend.visuals;

import com.Ruinfall.frontend.objects.enemies.FakeDragon;
import com.Ruinfall.frontend.systems.GameEventBus;
import com.Ruinfall.frontend.systems.LevelTimer;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;

/**
 * Observer-driven Screen-Space HUD (Observer pattern).
 * Subscribes to {@link GameEventBus.GameEvent#HUD_PLAYER_UPDATED} and
 * {@link GameEventBus.GameEvent#HUD_BOSS_UPDATED} events rather than polling
 * PlayerController/Boss state directly each frame, renders with zero per-frame
 * allocations or string concatenations, and is 100% headless-safe.
 */
public class GameHUD implements GameEventBus.GameEventListener {

    /**
     * Reusable mutable player HUD snapshot published via {@link GameEventBus}.
     */
    public static final class PlayerHudState {
        public int hp = 5;
        public int maxHp = 5;
        public int dashes = 1;
        public int maxDashes = 1;
        public float dashCooldownProgress = 1.0f;
        public boolean showAirJump = true;
        public boolean airJumpReady = true;
        public boolean showBombs = false;
        public int bombAmmo = 0;
        public int maxBombs = 5;
        public float bombCooldownProgress = 0.0f;
        public boolean shieldActive = false;
        public boolean showUltimate = false;
        public float ultimateCooldownProgress = 1.0f;
        public float ultimateCooldownRemaining = 0.0f;
        public String ultimateKeyLabel = "R";

        public void copyFrom(PlayerHudState other) {
            if (other == null) return;
            this.hp = other.hp;
            this.maxHp = other.maxHp;
            this.dashes = other.dashes;
            this.maxDashes = other.maxDashes;
            this.dashCooldownProgress = other.dashCooldownProgress;
            this.showAirJump = other.showAirJump;
            this.airJumpReady = other.airJumpReady;
            this.showBombs = other.showBombs;
            this.bombAmmo = other.bombAmmo;
            this.maxBombs = other.maxBombs;
            this.bombCooldownProgress = other.bombCooldownProgress;
            this.shieldActive = other.shieldActive;
            this.showUltimate = other.showUltimate;
            this.ultimateCooldownProgress = other.ultimateCooldownProgress;
            this.ultimateCooldownRemaining = other.ultimateCooldownRemaining;
            this.ultimateKeyLabel = other.ultimateKeyLabel != null ? other.ultimateKeyLabel : "R";
        }
    }

    /**
     * Reusable mutable boss HUD snapshot published via {@link GameEventBus}.
     */
    public static final class BossHudState {
        public boolean bossAwake = false;
        public int bossHp = 0;
        public int bossMaxHp = 1;
        public String bossName = "Eocaecilia";
        public final Color bossBarColor = new Color(0.95f, 0.28f, 0.36f, 0.96f);
        public boolean bossFinisherLocked = false;
        public boolean bossShielded = false;
        public int remainingPillars = 0;
        public boolean showStageDividers = false;

        public void copyFrom(BossHudState other) {
            if (other == null) return;
            this.bossAwake = other.bossAwake;
            this.bossHp = other.bossHp;
            this.bossMaxHp = other.bossMaxHp;
            this.bossName = other.bossName != null ? other.bossName : "Eocaecilia";
            this.bossBarColor.set(other.bossBarColor);
            this.bossFinisherLocked = other.bossFinisherLocked;
            this.bossShielded = other.bossShielded;
            this.remainingPillars = other.remainingPillars;
            this.showStageDividers = other.showStageDividers;
        }
    }

    /**
     * Reusable mutable speedrun timer HUD snapshot published via {@link GameEventBus}.
     */
    public static final class TimerHudState {
        public boolean visible = false;
        public long elapsedMs = 0L;
        public boolean running = false;
        public boolean completed = false;
        public String levelLabel = "";

        public void copyFrom(TimerHudState other) {
            if (other == null) return;
            this.visible = other.visible;
            this.elapsedMs = Math.max(0L, other.elapsedMs);
            this.running = other.running;
            this.completed = other.completed;
            this.levelLabel = other.levelLabel != null ? other.levelLabel : "";
        }
    }

    private static final Color AIR_JUMP_READY_COLOR = new Color(0.88f, 0.98f, 1.0f, 0.96f);
    private static final Color AIR_JUMP_USED_COLOR = new Color(0.16f, 0.22f, 0.26f, 0.75f);
    private static final Color BOMB_READY_COLOR = new Color(1.0f, 0.82f, 0.22f, 0.96f);
    private static final Color BOMB_CHARGING_COLOR = new Color(0.78f, 0.38f, 0.12f, 0.92f);
    private static final Color ULT_OUTLINE_CHARGING = new Color(0.38f, 0.76f, 0.88f, 0.55f);
    private static final Color ULT_TEXT_READY = new Color(0.55f, 0.98f, 1.0f, 1.0f);
    private static final Color ULT_TEXT_CHARGING = new Color(0.72f, 0.86f, 0.92f, 0.92f);
    private static final Color ULT_STATUS_READY = new Color(1.0f, 0.92f, 0.45f, 0.95f);
    private static final Color ULT_STATUS_CHARGING = new Color(0.75f, 0.88f, 0.94f, 0.90f);
    private static final Color BOSS_OUTLINE_COLOR = new Color(0.95f, 0.85f, 0.55f, 0.65f);
    private static final Color BOSS_LABEL_COLOR = new Color(1.0f, 0.92f, 0.70f, 0.95f);
    private static final Color HUD_TEXT_SHADOW = new Color(0.02f, 0.04f, 0.06f, 0.88f);
    private static final Color HUD_HP_LABEL_COLOR = new Color(0.88f, 0.96f, 0.92f, 0.95f);
    private static final Color HUD_SHIELD_LABEL_COLOR = new Color(0.90f, 0.99f, 1.0f, 0.98f);
    private static final Color HUD_BOMB_LABEL_COLOR = new Color(1.0f, 0.88f, 0.48f, 0.95f);
    private static final Color HUD_TIMER_COMPLETE_COLOR = new Color(1.0f, 0.92f, 0.45f, 1.0f);
    private static final Color HUD_TIMER_PAUSED_COLOR = new Color(0.72f, 0.80f, 0.82f, 0.92f);

    private PixelArtFont font;
    private ShapeRenderer shapeRenderer;
    private final Matrix4 screenProjection = new Matrix4();

    private final PlayerHudState playerState = new PlayerHudState();
    private final BossHudState bossState = new BossHudState();
    private final TimerHudState timerState = new TimerHudState();

    // Cached string buffers to avoid per-frame concatenations
    private String cachedUltKey = null;
    private String cachedUltLabel = "ULT [R]";
    private int cachedUltCountdownSec = -1;
    private String cachedUltCountdownStr = "0s";
    private String cachedBossName = null;
    private boolean cachedBossShielded = false;
    private int cachedBossPillars = -1;
    private boolean cachedBossFinisher = false;
    private String cachedBossHeader = "";
    private long cachedTimerMs = -1L;
    private final StringBuilder cachedTimerBuilder = new StringBuilder(12);
    private String cachedTimerText = "00:00.000";

    private float animTime = 0f;
    private int notificationCount = 0;

    public GameHUD() {
        subscribe();
    }

    public final void subscribe() {
        GameEventBus bus = GameEventBus.getInstance();
        bus.subscribe(GameEventBus.GameEvent.HUD_PLAYER_UPDATED, this);
        bus.subscribe(GameEventBus.GameEvent.HUD_BOSS_UPDATED, this);
        bus.subscribe(GameEventBus.GameEvent.HUD_TIMER_UPDATED, this);
    }

    public void unsubscribe() {
        GameEventBus bus = GameEventBus.getInstance();
        bus.unsubscribe(GameEventBus.GameEvent.HUD_PLAYER_UPDATED, this);
        bus.unsubscribe(GameEventBus.GameEvent.HUD_BOSS_UPDATED, this);
        bus.unsubscribe(GameEventBus.GameEvent.HUD_TIMER_UPDATED, this);
    }

    @Override
    public void onEvent(GameEventBus.GameEvent event, Object payload) {
        if (event == GameEventBus.GameEvent.HUD_PLAYER_UPDATED && payload instanceof PlayerHudState state) {
            playerState.copyFrom(state);
            notificationCount++;
        } else if (event == GameEventBus.GameEvent.HUD_BOSS_UPDATED && payload instanceof BossHudState state) {
            bossState.copyFrom(state);
            notificationCount++;
        } else if (event == GameEventBus.GameEvent.HUD_TIMER_UPDATED && payload instanceof TimerHudState state) {
            timerState.copyFrom(state);
            notificationCount++;
        }
    }

    public void update(float dt) {
        animTime += dt;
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

    public void render(SpriteBatch batch) {
        if (batch == null || !ensureGraphics()) {
            return;
        }
        int screenW = Gdx.graphics.getWidth();
        int screenH = Gdx.graphics.getHeight();
        int maxHp = playerState.maxHp;
        if (screenW <= 0 || screenH <= 0 || maxHp <= 0) {
            return;
        }

        int hp = playerState.hp;
        int dashes = playerState.dashes;
        int maxDashes = playerState.maxDashes;
        float dashCooldownProgress = playerState.dashCooldownProgress;
        boolean showAirJump = playerState.showAirJump;
        boolean airJumpReady = playerState.airJumpReady;
        boolean showBombs = playerState.showBombs;
        int bombAmmo = playerState.bombAmmo;
        int maxBombs = playerState.maxBombs;
        float bombCooldownProgress = playerState.bombCooldownProgress;
        boolean shieldActive = playerState.shieldActive;
        boolean showUltimate = playerState.showUltimate;
        float ultimateCooldownProgress = playerState.ultimateCooldownProgress;
        float ultimateCooldownRemaining = playerState.ultimateCooldownRemaining;
        String ultKey = playerState.ultimateKeyLabel;

        boolean bossAwake = bossState.bossAwake;
        int bossHp = bossState.bossHp;
        int bossMaxHp = bossState.bossMaxHp;
        boolean bossFinisherLocked = bossState.bossFinisherLocked && !bossState.bossShielded;

        // Rebuild cached formatted strings only when values actually change
        if (!ultKey.equals(cachedUltKey)) {
            cachedUltKey = ultKey;
            cachedUltLabel = "ULT [" + ultKey + "]";
        }
        int sec = MathUtils.ceil(Math.max(0f, ultimateCooldownRemaining));
        if (sec != cachedUltCountdownSec) {
            cachedUltCountdownSec = sec;
            cachedUltCountdownStr = sec + "s";
        }
        if (!bossState.bossName.equals(cachedBossName)
                || bossState.bossShielded != cachedBossShielded
                || bossState.remainingPillars != cachedBossPillars
                || bossFinisherLocked != cachedBossFinisher) {
            cachedBossName = bossState.bossName;
            cachedBossShielded = bossState.bossShielded;
            cachedBossPillars = bossState.remainingPillars;
            cachedBossFinisher = bossFinisherLocked;
            if (cachedBossShielded) {
                cachedBossHeader = cachedBossName.toUpperCase() + " - SHIELDED (" + cachedBossPillars
                        + (cachedBossPillars == 1 ? " PILLAR)" : " PILLARS)");
            } else if (cachedBossFinisher) {
                cachedBossHeader = cachedBossName.toUpperCase() + " — FINISH WITH MELEE!";
            } else {
                cachedBossHeader = cachedBossName.toUpperCase();
            }
        }

        float uiScale = MathUtils.clamp(screenH / 720.0f, 0.85f, 1.8f);
        screenProjection.setToOrtho2D(0, 0, screenW, screenH);
        float margin = 18f * uiScale;

        float pipSize = 14f * uiScale;
        float pipGap = 8f * uiScale;
        float padX = 12f * uiScale;
        float padY = 9f * uiScale;
        float labelW = 30f * uiScale;
        float pipsW = maxHp * pipSize + Math.max(0, maxHp - 1) * pipGap;
        float dashSep = 14f * uiScale;
        float dashPipW = 12f * uiScale;
        float dashBlockW = maxDashes * dashPipW + Math.max(0, maxDashes - 1) * (5f * uiScale);
        float airJumpBlockW = showAirJump ? (10f * uiScale + dashPipW) : 0f;
        float shieldGap = 10f * uiScale;
        float shieldBadgeW = 40f * uiScale;
        float shieldBlockW = shieldActive ? (shieldGap + shieldBadgeW) : 0f;

        float row1W = labelW + pipsW + dashSep + dashBlockW + airJumpBlockW + shieldBlockW;

        float bombLabelW = 48f * uiScale;
        float bombPipSize = 11f * uiScale;
        float bombPipGap = 5f * uiScale;
        float bombBarW = 54f * uiScale;
        float row2W = showBombs
                ? (bombLabelW + maxBombs * bombPipSize + Math.max(0, maxBombs - 1) * bombPipGap + 10f * uiScale + bombBarW)
                : 0f;

        float ultScale = 1.4f * uiScale;
        float ultLabelW = 0f;
        float ultBarW = 78f * uiScale;
        float ultStatusW = 44f * uiScale;
        float ultRowH = 12f * uiScale;
        float row3W = 0f;
        if (showUltimate) {
            ultLabelW = Math.max(54f * uiScale, font.measureWidth(cachedUltLabel, ultScale) + 8f * uiScale);
            row3W = ultLabelW + ultBarW + 8f * uiScale + ultStatusW;
        }

        float hudW = padX * 2f + Math.max(row1W, Math.max(row2W, row3W));
        float rowGap = 8f * uiScale;
        float extraH = 0f;
        if (showBombs) {
            extraH += rowGap + (bombPipSize + 2f * uiScale);
        }
        if (showUltimate) {
            extraH += rowGap + ultRowH;
        }
        float hudH = padY * 2f + pipSize + extraH;
        float hudX = margin;
        float hudY = screenH - margin - hudH;

        float lowPulse = (hp <= 1) ? (0.5f + 0.5f * MathUtils.sin(animTime * 9.0f)) : 0f;
        float finisherPulse = bossFinisherLocked ? (0.5f + 0.5f * MathUtils.sin(animTime * 14.0f)) : 0f;
        boolean ultReady = showUltimate && ultimateCooldownProgress >= 0.999f;
        float ultReadyPulse = ultReady ? (0.5f + 0.5f * MathUtils.sin(animTime * 6.5f)) : 0f;

        boolean showTimer = timerState.visible;
        if (showTimer && timerState.elapsedMs != cachedTimerMs) {
            cachedTimerMs = timerState.elapsedMs;
            LevelTimer.formatTimeMs(cachedTimerMs, cachedTimerBuilder);
            cachedTimerText = cachedTimerBuilder.toString();
        }
        float timerPadX = 12f * uiScale;
        float timerPadY = 8f * uiScale;
        float timerValScale = 2.0f * uiScale;
        float timerStageScale = 1.25f * uiScale;
        float timerW = 148f * uiScale;
        float timerH = 44f * uiScale;
        if (showTimer) {
            timerW = Math.max(timerW, font.measureWidth(cachedTimerText, timerValScale) + timerPadX * 2f);
        }
        float timerX = screenW - margin - timerW;
        float timerY = screenH - margin - timerH;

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

        // Row 1: Player HP pips
        float row1Y = hudY + hudH - padY - pipSize;
        float pipStartX = hudX + padX + labelW;
        for (int i = 0; i < maxHp; i++) {
            float px = pipStartX + i * (pipSize + pipGap);
            if (i < hp) {
                shapeRenderer.setColor(0.95f, 0.30f + lowPulse * 0.35f, 0.36f + lowPulse * 0.25f, 0.96f);
                shapeRenderer.rect(px, row1Y, pipSize, pipSize);
                shapeRenderer.setColor(1.0f, 0.78f, 0.76f, 0.75f);
                shapeRenderer.rect(px + 2f * uiScale, row1Y + pipSize - 4f * uiScale, pipSize - 4f * uiScale, 2f * uiScale);
            } else {
                shapeRenderer.setColor(0.14f, 0.20f, 0.22f, 0.85f);
                shapeRenderer.rect(px, row1Y, pipSize, pipSize);
            }
        }

        // Row 1: Dash pips
        float dashStartX = pipStartX + pipsW + dashSep;
        float dashY = row1Y + (pipSize - dashPipW) * 0.5f;
        for (int i = 0; i < maxDashes; i++) {
            float dx = dashStartX + i * (dashPipW + 5f * uiScale);
            shapeRenderer.setColor(0.16f, 0.24f, 0.28f, 0.75f);
            shapeRenderer.rect(dx, dashY, dashPipW, dashPipW);
            if (i < dashes) {
                shapeRenderer.setColor(0.28f, 0.92f, 1.0f, 0.95f);
                shapeRenderer.rect(dx, dashY, dashPipW, dashPipW);
            } else if (i == dashes && dashCooldownProgress > 0.01f) {
                shapeRenderer.setColor(0.18f, 0.58f, 0.78f, 0.90f);
                shapeRenderer.rect(dx, dashY, dashPipW * MathUtils.clamp(dashCooldownProgress, 0f, 1f), dashPipW);
            }
        }

        // Row 1: Air Double-Jump pip
        if (showAirJump) {
            float ajX = dashStartX + dashBlockW + 10f * uiScale;
            shapeRenderer.setColor(airJumpReady ? AIR_JUMP_READY_COLOR : AIR_JUMP_USED_COLOR);
            shapeRenderer.rect(ajX, dashY, dashPipW, dashPipW);
        }

        // Row 1: Active Shield badge
        float shieldX = dashStartX + dashBlockW + airJumpBlockW + shieldGap;
        float shieldPulse = shieldActive ? (0.5f + 0.5f * MathUtils.sin(animTime * 6.0f)) : 0f;
        if (shieldActive) {
            shapeRenderer.setColor(0.16f, 0.52f + 0.14f * shieldPulse, 0.72f + 0.14f * shieldPulse, 0.92f);
            shapeRenderer.rect(shieldX, row1Y, shieldBadgeW, pipSize);
        }

        // Row 2: Optional Bomb row
        float bombRowY = showUltimate ? (hudY + padY + ultRowH + rowGap) : (hudY + padY);
        if (showBombs) {
            float bombStartX = hudX + padX + bombLabelW;
            for (int i = 0; i < maxBombs; i++) {
                float bx = bombStartX + i * (bombPipSize + bombPipGap);
                if (i < bombAmmo) {
                    shapeRenderer.setColor(1.0f, 0.78f, 0.18f, 0.96f);
                } else {
                    shapeRenderer.setColor(0.18f, 0.20f, 0.24f, 0.80f);
                }
                shapeRenderer.rect(bx, bombRowY, bombPipSize, bombPipSize);
            }
            float barX = bombStartX + maxBombs * bombPipSize + Math.max(0, maxBombs - 1) * bombPipGap + 10f * uiScale;
            float barH = 7f * uiScale;
            float barY = bombRowY + (bombPipSize - barH) * 0.5f;
            shapeRenderer.setColor(0.14f, 0.16f, 0.20f, 0.85f);
            shapeRenderer.rect(barX, barY, bombBarW, barH);
            float fillRatio = MathUtils.clamp(bombCooldownProgress, 0f, 1f);
            shapeRenderer.setColor(fillRatio >= 0.99f ? BOMB_READY_COLOR : BOMB_CHARGING_COLOR);
            shapeRenderer.rect(barX, barY, bombBarW * fillRatio, barH);
        }

        // Row 3: Optional Shockwave Ultimate cooldown row
        float ultRowY = hudY + padY;
        float ultBarX = hudX + padX + ultLabelW;
        float ultBarH = 8f * uiScale;
        float ultBarY = ultRowY + (ultRowH - ultBarH) * 0.5f;
        if (showUltimate) {
            shapeRenderer.setColor(0.10f, 0.18f, 0.24f, 0.88f);
            shapeRenderer.rect(ultBarX, ultBarY, ultBarW, ultBarH);
            float fill = MathUtils.clamp(ultimateCooldownProgress, 0f, 1f);
            if (ultReady) {
                shapeRenderer.setColor(0.28f + 0.35f * ultReadyPulse, 0.95f, 0.98f, 0.98f);
            } else {
                shapeRenderer.setColor(0.22f, 0.62f, 0.84f, 0.90f);
            }
            shapeRenderer.rect(ultBarX, ultBarY, ultBarW * fill, ultBarH);
        }

        // Boss HP Bar at bottom-center when active boss is awake
        float bossBarW = Math.min(440f * uiScale, screenW * 0.56f);
        float bossBarH = 12f * uiScale;
        float bossBarX = (screenW - bossBarW) * 0.5f;
        float bossBarY = margin + 8f * uiScale;
        if (bossAwake && bossMaxHp > 0) {
            float ratio = MathUtils.clamp((float) bossHp / (float) bossMaxHp, 0f, 1f);
            float fillW = bossFinisherLocked ? Math.max(14f * uiScale, bossBarW * ratio) : (bossBarW * ratio);
            shapeRenderer.setColor(0.03f, 0.06f, 0.08f, 0.85f);
            shapeRenderer.rect(bossBarX - 4f * uiScale, bossBarY - 4f * uiScale, bossBarW + 8f * uiScale, bossBarH + 8f * uiScale);
            shapeRenderer.setColor(0.16f, 0.12f, 0.16f, 0.9f);
            shapeRenderer.rect(bossBarX, bossBarY, bossBarW, bossBarH);
            if (bossFinisherLocked) {
                shapeRenderer.setColor(1.0f, 0.85f + 0.15f * finisherPulse, 0.55f + 0.45f * finisherPulse, 1.0f);
            } else {
                shapeRenderer.setColor(bossState.bossBarColor.r, bossState.bossBarColor.g, bossState.bossBarColor.b, 0.96f);
            }
            shapeRenderer.rect(bossBarX, bossBarY, fillW, bossBarH);
            shapeRenderer.setColor(1.0f, 0.88f, 0.80f, 0.48f);
            shapeRenderer.rect(bossBarX, bossBarY + bossBarH - 3f * uiScale, fillW, 2f * uiScale);

            if (bossState.showStageDividers) {
                float notchW = Math.max(2f, 2.2f * uiScale);
                float notchX2 = bossBarX + bossBarW * FakeDragon.STAGE_2_HP_RATIO - notchW * 0.5f;
                float notchX3 = bossBarX + bossBarW * FakeDragon.STAGE_3_HP_RATIO - notchW * 0.5f;
                shapeRenderer.setColor(0.03f, 0.06f, 0.08f, 0.92f);
                shapeRenderer.rect(notchX2, bossBarY - 1f * uiScale, notchW, bossBarH + 2f * uiScale);
                shapeRenderer.rect(notchX3, bossBarY - 1f * uiScale, notchW, bossBarH + 2f * uiScale);
                shapeRenderer.setColor(0.95f, 0.92f, 0.82f, 0.80f);
                shapeRenderer.rect(notchX2 + notchW * 0.2f, bossBarY, notchW * 0.6f, bossBarH);
                shapeRenderer.rect(notchX3 + notchW * 0.2f, bossBarY, notchW * 0.6f, bossBarH);
            }
        }

        // Top-right speedrun stopwatch pill
        if (showTimer) {
            shapeRenderer.setColor(0.01f, 0.03f, 0.04f, 0.55f);
            shapeRenderer.rect(timerX + 2f * uiScale, timerY - 2f * uiScale, timerW, timerH);
            shapeRenderer.setColor(0.04f, 0.09f, 0.11f, 0.84f);
            shapeRenderer.rect(timerX, timerY, timerW, timerH);
            if (timerState.completed) {
                shapeRenderer.setColor(1.0f, 0.88f, 0.35f, 0.96f);
            } else if (timerState.running) {
                shapeRenderer.setColor(0.38f, 0.84f, 0.56f, 0.80f);
            } else {
                shapeRenderer.setColor(0.45f, 0.58f, 0.62f, 0.72f);
            }
            shapeRenderer.rect(timerX, timerY + timerH - 2f * uiScale, timerW, 2f * uiScale);
        }

        shapeRenderer.end();

        // Pip & Bar Outlines
        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        shapeRenderer.setColor(0.75f, 0.92f, 0.84f, 0.45f);
        for (int i = 0; i < maxHp; i++) {
            shapeRenderer.rect(pipStartX + i * (pipSize + pipGap), row1Y, pipSize, pipSize);
        }
        if (shieldActive) {
            shapeRenderer.setColor(0.55f, 0.95f, 1.0f, 0.75f + 0.25f * shieldPulse);
            shapeRenderer.rect(shieldX, row1Y, shieldBadgeW, pipSize);
        }
        if (showUltimate) {
            if (ultReady) {
                shapeRenderer.setColor(1.0f, 0.92f, 0.42f, 0.72f + 0.28f * ultReadyPulse);
            } else {
                shapeRenderer.setColor(ULT_OUTLINE_CHARGING);
            }
            shapeRenderer.rect(ultBarX, ultBarY, ultBarW, ultBarH);
        }
        if (bossAwake && bossMaxHp > 0) {
            shapeRenderer.setColor(bossFinisherLocked ? Color.WHITE : BOSS_OUTLINE_COLOR);
            shapeRenderer.rect(bossBarX - 4f * uiScale, bossBarY - 4f * uiScale, bossBarW + 8f * uiScale, bossBarH + 8f * uiScale);
        }
        if (showTimer) {
            shapeRenderer.setColor(timerState.completed ? BOSS_LABEL_COLOR : BOSS_OUTLINE_COLOR);
            shapeRenderer.rect(timerX, timerY, timerW, timerH);
        }
        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        // Text labels (crisp Nearest-filtered PixelArtFont)
        batch.setProjectionMatrix(screenProjection);
        batch.begin();
        float hpScale = 1.6f * uiScale;
        font.drawWithShadow(batch, "HP", hudX + padX,
                row1Y + (pipSize - font.getLineHeight(hpScale)) * 0.5f,
                hpScale, HUD_HP_LABEL_COLOR, HUD_TEXT_SHADOW);

        if (shieldActive) {
            float shdScale = 1.3f * uiScale;
            float shdW = font.measureWidth("SHD", shdScale);
            font.drawWithShadow(batch, "SHD",
                    shieldX + (shieldBadgeW - shdW) * 0.5f,
                    row1Y + (pipSize - font.getLineHeight(shdScale)) * 0.5f,
                    shdScale, HUD_SHIELD_LABEL_COLOR, HUD_TEXT_SHADOW);
        }

        if (showBombs) {
            float bombScale = 1.4f * uiScale;
            font.drawWithShadow(batch, "BOMB", hudX + padX,
                    bombRowY + (bombPipSize - font.getLineHeight(bombScale)) * 0.5f,
                    bombScale, HUD_BOMB_LABEL_COLOR, HUD_TEXT_SHADOW);
        }

        if (showUltimate) {
            float ultTextY = ultRowY + (ultRowH - font.getLineHeight(ultScale)) * 0.5f;
            font.drawWithShadow(batch, cachedUltLabel, hudX + padX, ultTextY,
                    ultScale, ultReady ? ULT_TEXT_READY : ULT_TEXT_CHARGING, HUD_TEXT_SHADOW);

            font.drawWithShadow(batch, ultReady ? "READY" : cachedUltCountdownStr,
                    ultBarX + ultBarW + 8f * uiScale, ultTextY,
                    ultScale, ultReady ? ULT_STATUS_READY : ULT_STATUS_CHARGING, HUD_TEXT_SHADOW);
        }

        if (bossAwake && cachedBossHeader != null && !cachedBossHeader.isEmpty()) {
            float bossScale = 1.7f * uiScale;
            float bossTextW = font.measureWidth(cachedBossHeader, bossScale);
            font.drawOutlined(batch, cachedBossHeader,
                    (screenW - bossTextW) * 0.5f,
                    bossBarY + bossBarH + 8f * uiScale,
                    bossScale, bossFinisherLocked ? Color.WHITE : BOSS_LABEL_COLOR, HUD_TEXT_SHADOW);
        }

        if (showTimer) {
            String stageTxt = (timerState.levelLabel != null && !timerState.levelLabel.isEmpty())
                    ? timerState.levelLabel
                    : "TIME";
            float stageW = font.measureWidth(stageTxt, timerStageScale);
            font.drawWithShadow(batch, stageTxt,
                    timerX + timerW - stageW - timerPadX,
                    timerY + timerH - timerPadY - font.getLineHeight(timerStageScale),
                    timerStageScale, timerState.completed ? ULT_STATUS_READY : ULT_TEXT_READY, HUD_TEXT_SHADOW);

            Color timerColor;
            if (timerState.completed) {
                timerColor = HUD_TIMER_COMPLETE_COLOR;
            } else if (!timerState.running) {
                timerColor = HUD_TIMER_PAUSED_COLOR;
            } else {
                timerColor = Color.WHITE;
            }
            float valW = font.measureWidth(cachedTimerText, timerValScale);
            font.drawWithShadow(batch, cachedTimerText,
                    timerX + timerW - valW - timerPadX,
                    timerY + timerPadY,
                    timerValScale, timerColor, HUD_TEXT_SHADOW);
        }

        batch.end();
    }

    public void dispose() {
        unsubscribe();
        if (font != null) {
            font.dispose();
            font = null;
        }
        if (shapeRenderer != null) {
            shapeRenderer.dispose();
            shapeRenderer = null;
        }
    }

    // Read-only Observer inspection getters for verification & debugging
    public int getObservedPlayerHp() { return playerState.hp; }
    public int getObservedPlayerMaxHp() { return playerState.maxHp; }
    public int getObservedPlayerDashes() { return playerState.dashes; }
    public boolean isObservedShieldActive() { return playerState.shieldActive; }
    public int getObservedBombAmmo() { return playerState.bombAmmo; }
    public boolean isObservedBossAwake() { return bossState.bossAwake; }
    public int getObservedBossHp() { return bossState.bossHp; }
    public int getObservedBossMaxHp() { return bossState.bossMaxHp; }
    public String getObservedBossName() { return bossState.bossName; }
    public boolean isObservedBossShielded() { return bossState.bossShielded; }
    public boolean isObservedBossFinisherLocked() { return bossState.bossFinisherLocked; }
    public boolean isObservedBossStageDividersVisible() { return bossState.showStageDividers; }
    public long getObservedTimerMs() { return timerState.elapsedMs; }
    public boolean isObservedTimerRunning() { return timerState.running; }
    public boolean isObservedTimerCompleted() { return timerState.completed; }
    public boolean isObservedTimerVisible() { return timerState.visible; }
    public int getNotificationCount() { return notificationCount; }
}
