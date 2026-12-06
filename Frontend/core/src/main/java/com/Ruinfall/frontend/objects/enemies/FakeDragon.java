package com.Ruinfall.frontend.objects.enemies;

import com.Ruinfall.frontend.PlayerController;
import com.Ruinfall.frontend.core.ISolid;
import com.Ruinfall.frontend.objects.Collidable;
import com.Ruinfall.frontend.objects.Interactables.RegeneratingStalactite;
import com.Ruinfall.frontend.objects.Interactables.ShieldPillar;
import com.Ruinfall.frontend.objects.Interactables.Stalactite;
import com.Ruinfall.frontend.objects.Player;
import com.Ruinfall.frontend.objects.hazards.LavaHazard;
import com.Ruinfall.frontend.objects.hazards.SlimeHazard;
import com.Ruinfall.frontend.objects.hazards.SpikeHazard;
import com.Ruinfall.frontend.objects.patterns.entityStrategy.BossStageStrategy;
import com.Ruinfall.frontend.objects.patterns.entityStrategy.DragonBurrowMovement;
import com.Ruinfall.frontend.objects.patterns.entityStrategy.DragonCoreColumnMovement;
import com.Ruinfall.frontend.objects.patterns.entityStrategy.DragonDashSweepMovement;
import com.Ruinfall.frontend.objects.patterns.entityStrategy.Stage1BurrowStrategy;
import com.Ruinfall.frontend.objects.patterns.entityStrategy.Stage2CrystalBlitzStrategy;
import com.Ruinfall.frontend.objects.patterns.entityStrategy.Stage3BulletHellStrategy;
import com.Ruinfall.frontend.objects.patterns.projectile.BubbleBullet;
import com.Ruinfall.frontend.objects.bullets.Bullet;
import com.Ruinfall.frontend.objects.patterns.projectile.IBulletBehavior;
import com.Ruinfall.frontend.objects.patterns.projectile.IShootingPattern;
import com.Ruinfall.frontend.objects.patterns.projectile.LinearBullet;
import com.Ruinfall.frontend.objects.patterns.projectile.RadialBurst;
import com.Ruinfall.frontend.objects.patterns.projectile.SingleShot;
import com.Ruinfall.frontend.objects.patterns.projectile.SpiralStream;
import com.Ruinfall.frontend.objects.patterns.projectile.SpreadShot;
import com.Ruinfall.frontend.systems.AssetManager;
import com.Ruinfall.frontend.systems.BulletManager;
import com.Ruinfall.frontend.systems.EntityFactory;
import com.Ruinfall.frontend.systems.GameEventBus;
import com.Ruinfall.frontend.visuals.EffectManager;
import com.Ruinfall.frontend.visuals.GameHUD;
import com.Ruinfall.frontend.world.BoxRoom;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.function.Supplier;

/**
 * Fake Dragon (Eocaecilia) — 3-stage elongated, legged boss inheriting from {@link Boss}.
 * Uses {@link EntityMovementPattern} strategies per stage, {@link BulletManager} pooling,
 * unified multi-segment hurtboxes with per-attack-source i-frames, and Stage 2 hyper-dash sweeps.
 */
public class FakeDragon extends Boss {
    public enum Stage {
        STAGE_1_BURROW_RUSH,
        STAGE_2_SIDE_SWEEPS,
        STAGE_3_BULLET_HELL_CORE;

        /** 1-based stage number (1, 2 or 3). */
        public int number() {
            return ordinal() + 1;
        }

        public static Stage fromNumber(int stageNumber) {
            Stage[] all = values();
            int idx = Math.max(1, Math.min(all.length, stageNumber)) - 1;
            return all[idx];
        }
    }

    public enum BossTransitionState {
        NONE,
        GRAB_LATCH,
        TRAVERSE_AND_SMASH,
        RELEASE_AND_SEAL
    }

    public enum HeadAnimState {
        IDLE_CLOSED,
        FIRE_OPENING,
        FIRE_SUSTAIN,
        FIRE_CLOSING_REV
    }

    public enum DamageSource {
        MELEE_SWING(0.08f),
        STALACTITE(0.12f),
        EXPLOSION(0.10f),
        PROJECTILE(0.02f),
        SPIKE(0.15f),
        GENERIC(0.04f);

        final float cooldownSeconds;

        DamageSource(float cooldownSeconds) {
            this.cooldownSeconds = cooldownSeconds;
        }
    }

    public static final int DEFAULT_MAX_HP = 2500;
    public static final int DEFAULT_SEGMENT_COUNT = 60;
    public static final float DEFAULT_SEGMENT_SPACING = 0.62f;
    public static final float HEAD_NECK_SPACING = 1.65f;
    public static final float HEAD_PIVOT_ORIGIN_X_RATIO = 0.72f;
    public static final float HEAD_PIVOT_ORIGIN_Y_RATIO = 0.50f;
    public static final float STAGE_2_SLIME_DROP_INTERVAL = 0.26f;
    public static final int STAGE_2_MAX_ACTIVE_SLIMES = 28;
    public static final float STAGE_3_SURVIVAL_DURATION = 40.0f;
    public static final float STAGE_3_SURVIVAL_SECONDS = STAGE_3_SURVIVAL_DURATION;
    private static final int HISTORY_CAPACITY = 2048;

    private static final Color VOLCANIC_EYE_COLOR = new Color(1.0f, 0.95f, 0.72f, 1f);
    private static final Color NORMAL_EYE_COLOR = new Color(1.0f, 0.88f, 0.35f, 1f);
    private static final Color EVEN_SEG_COLOR = new Color(0.48f, 0.16f, 0.26f, 1.0f);
    private static final Color ODD_SEG_COLOR = new Color(0.36f, 0.13f, 0.22f, 1.0f);
    private static final Color HUD_BAR_STAGE1 = new Color(0.95f, 0.28f, 0.36f, 0.96f);
    private static final Color HUD_BAR_STAGE2 = new Color(0.42f, 0.78f, 1.0f, 0.98f);
    private static final Color HUD_BAR_STAGE3 = new Color(1.0f, 0.28f, 0.16f, 0.98f);
    private static final Color HUD_BAR_SHIELDED = new Color(0.45f, 0.86f, 1.0f, 1.0f);

    // HomingOrb turrets act as rare pressure in Stage 2 and moderate pressure in Stage 3
    public static final int STAGE_2_MAX_ORBS = 1;
    public static final float STAGE_2_ORB_SPAWN_INTERVAL = 22.0f;
    public static final float STAGE_2_FIRST_ORB_DELAY = 12.0f;
    public static final float STAGE_2_ORB_FIRST_SHOT_DELAY = 1.6f;
    public static final float STAGE_2_ORB_FIRE_INTERVAL = 3.4f;
    public static final int STAGE_3_MAX_ORBS = 2;
    public static final float STAGE_3_ORB_SPAWN_INTERVAL = 9.0f;
    public static final float STAGE_3_FIRST_ORB_DELAY = 4.0f;

    // Exact 40% / 40% / 20% stage split (100->60%, 60->20%, 20->0%)
    public static final float STAGE_2_HP_RATIO = 0.60f;
    public static final float STAGE_3_HP_RATIO = 0.20f;
    private static final float PILLAR_BREAK_ACCEL_SECONDS = 2.0f;
    private static final float[] RUNE_FRACS = {0.22f, 0.50f, 0.78f};

    private final Rectangle mapBounds;
    private final Rectangle scratchReturnMapBounds = new Rectangle();
    public static final float DEFAULT_PLAYER_VIEW_W = 30.0f;
    public static final float DEFAULT_PLAYER_VIEW_H = 17.5f;
    private final Rectangle playerViewBounds = new Rectangle();
    private final Rectangle scratchEffectiveViewBounds = new Rectangle();
    private final Rectangle scratchPaddedViewBounds = new Rectangle();
    private boolean hasExplicitPlayerViewBounds = false;
    private int stage2TeleportCount = 0;
    private boolean lastTeleportDepartedOutOfView = true;
    private boolean lastTeleportArrivedOutOfView = true;
    private int stage3VerticalAlignCount = 0;
    private boolean lastVerticalAlignWasOutOfView = true;
    private final List<DragonSegment> segments = new ArrayList<>();
    private final float[] historyX = new float[HISTORY_CAPACITY];
    private final float[] historyY = new float[HISTORY_CAPACITY];
    private final float[] historyDeg = new float[HISTORY_CAPACITY];
    private int historyStart = 0;
    private int historyCount = 0;

    private final List<SlimeHazard> slimeHazards = new ArrayList<>();
    private final List<HomingOrb> homingOrbs = new ArrayList<>();
    private final EnumMap<DamageSource, Float> sourceCooldowns = new EnumMap<>(DamageSource.class);

    private final float segmentSpacing;
    private float currentHeadingRad;
    private float insideTurnRateRad = 0.85f;
    private float outsideTurnRateRad = 7.5f;

    private float targetX;
    private float targetY;

    private Stage currentStage = Stage.STAGE_1_BURROW_RUSH;
    private boolean useSegmentedHitboxes = true;
    private boolean wasInsideBounds;
    private final Rectangle coreColumnHitbox = new Rectangle();
    private final Rectangle broadPhaseBounds = new Rectangle();
    private final Rectangle cachedVisibleBounds = new Rectangle();
    private final List<Rectangle> cachedHitboxes = new ArrayList<>(DEFAULT_SEGMENT_COUNT + 1);
    private final List<Rectangle> cachedHitboxesView = Collections.unmodifiableList(cachedHitboxes);
    private final List<Rectangle> singleColumnHitboxView = Collections.singletonList(coreColumnHitbox);
    private boolean hitboxCacheDirty = true;
    private final Color prevBatchColor = new Color();

    // Hit-flash & Stage 2 telegraph state
    private float hitFlashTimer = 0f;
    private float headFireAnimTimer = 0f;
    private HeadAnimState headAnimState = HeadAnimState.IDLE_CLOSED;
    private float headAnimTimer = 0f;
    private boolean telegraphing = false;

    // Swappable BossStageStrategy & EntityMovementPattern strategies
    private final Stage1BurrowStrategy stage1Strategy = new Stage1BurrowStrategy();
    private final Stage2CrystalBlitzStrategy stage2Strategy = new Stage2CrystalBlitzStrategy();
    private final Stage3BulletHellStrategy stage3Strategy = new Stage3BulletHellStrategy();
    private BossStageStrategy activeStageStrategy = stage1Strategy;

    private final DragonBurrowMovement stage1Movement = new DragonBurrowMovement();
    private final DragonDashSweepMovement stage2Movement = new DragonDashSweepMovement();
    private final DragonCoreColumnMovement stage3Movement = new DragonCoreColumnMovement();

    // Observer HUD telemetry payload (zero allocation)
    private final GameHUD.BossHudState bossHudPayload = new GameHUD.BossHudState();

    // Mucus drop, HomingOrb spawner & trailing burst state (Stages 1 & 2)
    private float slimeDropInterval = STAGE_2_SLIME_DROP_INTERVAL;
    private float slimeDropTimer = 0f;
    private int nextSlimeSegmentIndex = 0;
    private float orbSpawnTimer = STAGE_2_FIRST_ORB_DELAY;
    private final float orbSpawnInterval = STAGE_2_ORB_SPAWN_INTERVAL;
    private final int maxActiveOrbs = STAGE_2_MAX_ORBS;
    private float stage1TrailBurstTimer = 0f;
    private final float stage1TrailBurstInterval = 1.55f;
    private float stage2DartBurstTimer = 0f;
    private final float stage2DartBurstInterval = 0.36f;
    private float stage2BlitzAfterimageTimer = 0f;
    private float tierSweepTimer = 0f;
    private float volcanicParticleTimer = 0f;
    private float stunTimer = 0f;

    // Physical Boss-Carry stage transition state (Stage 1 -> 2 Crystal Chamber, Stage 2 -> 3 Volcanic Core)
    private BossTransitionState transitionState = BossTransitionState.NONE;
    private BoxRoom.ArenaLayout transitionTargetLayout = BoxRoom.ArenaLayout.STAGE_2_CRYSTAL_CHAMBER;
    private float transitionPhaseTimer = 0f;
    private float transitionTraverseDuration = 1.25f;
    private boolean mouthGrabLatched = false;
    private boolean barrierBreachPublished = false;
    private boolean hasBreachedWall = false;
    private boolean hasBreachedFloor = false;
    private boolean volcanicAwakened = false;
    private boolean externalChamberTransitionBound = false;
    private final Rectangle transitionDestBounds = new Rectangle();
    private float dragStartX = 0f;
    private float dragStartY = 12f;
    private float transitionBreachX = 48.0f;
    private float transitionBreachY = 12.0f;
    private float transitionReleaseX = 0f;
    private float transitionReleaseY = 8.5f;
    private float carryRumbleTimer = 0f;
    private final float tierSweepInterval = 2.15f;
    private int tierSweepIndex = 0;

    // Stage 3 core column, 30s survival drain, sparse orb pressure & 1 HP finisher lock
    private float stage3CycleDuration = 3.0f;
    private float stage3CycleTimer = 0f;
    private int stage3PatternIndex = 0;
    private float stage3HpAtEntry = 100f;
    private float stage3DrainAccumulator = 0f;
    private float stage3OrbSpawnTimer = STAGE_3_FIRST_ORB_DELAY;
    private final float stage3OrbSpawnInterval = STAGE_3_ORB_SPAWN_INTERVAL;
    private final int stage3MaxActiveOrbs = STAGE_3_MAX_ORBS;
    private int stage3OrbWaveCounter = 0;
    private boolean waitingForFinisher = false;

    // Stage 3 destructible shield pillars & barrier field
    public static final float SHIELD_DEFLECT_RIPPLE_DURATION = 0.28f;
    private final List<ShieldPillar> shieldPillars = new ArrayList<>();
    private Supplier<List<ShieldPillar>> shieldPillarSupplier;
    private int lastActivePillarCount = 0;
    private float shieldDeflectCooldown = 0f;
    private float shieldFlashTimer = 0f;
    private float shieldDeflectRippleTimer = 0f;
    private float shieldDeflectX = 0f;
    private float shieldDeflectY = 0f;

    // Boss death dissolve sequence state
    private boolean dying = false;
    private boolean deathSequenceComplete = false;
    private float deathSequenceTimer = 0f;
    private float deathDissolveDuration = 2.4f;
    private int dissolvedSegmentCount = 0;

    // Injected Strategy-pattern shooting & bullet behaviors per stage
    private IShootingPattern stage1Pattern;
    private IBulletBehavior stage1Behavior;

    private IShootingPattern stage2Pattern;
    private IBulletBehavior stage2Behavior;

    private final List<IShootingPattern> stage3Patterns = new ArrayList<>();
    private IBulletBehavior stage3Behavior;

    // Cached references for hazard cleanup, gravity slime landing & Stage 2 stalactite triggers
    private BulletManager lastBulletManager;
    private PlayerController lastPlayer;
    private List<Stalactite> arenaStalactites;
    private List<? extends ISolid> arenaSolids;
    private List<SpikeHazard> arenaSpikes;
    private List<LavaHazard> arenaLavas;

    public FakeDragon(String name, int hp) {
        this(BoxRoom.ARENA_MIN_X + 4.0f, BoxRoom.ARENA_MIN_Y + BoxRoom.ARENA_HEIGHT * 0.5f, name, hp);
    }

    public FakeDragon(float x, float y, String name, int hp) {
        this(
            x, y, name, hp,
            new Rectangle(BoxRoom.ARENA_MIN_X, BoxRoom.ARENA_MIN_Y, BoxRoom.ARENA_WIDTH, BoxRoom.ARENA_HEIGHT),
            DEFAULT_SEGMENT_COUNT, DEFAULT_SEGMENT_SPACING
        );
    }

    public FakeDragon(
        float x,
        float y,
        String name,
        int hp,
        Rectangle mapBounds,
        int segmentCount,
        float segmentSpacing
    ) {
        super(x, y, name, hp);
        this.mapBounds = mapBounds != null
            ? new Rectangle(mapBounds)
            : new Rectangle(BoxRoom.ARENA_MIN_X, BoxRoom.ARENA_MIN_Y, BoxRoom.ARENA_WIDTH, BoxRoom.ARENA_HEIGHT);
        this.segmentSpacing = Math.max(0.25f, segmentSpacing);
        this.width = 1.95f;
        this.height = 1.95f;
        this.color = new Color(0.68f, 0.20f, 0.30f, 1.0f);
        this.currentHeadingRad = 0f;
        this.targetX = this.mapBounds.x + this.mapBounds.width * 0.5f;
        this.targetY = this.mapBounds.y + this.mapBounds.height * 0.5f;

        for (DamageSource src : DamageSource.values()) {
            sourceCooldowns.put(src, 0f);
        }

        initSegments(Math.max(1, segmentCount));
        initHistoryBuffer();
        initDefaultStrategies();
        setMovementPattern(stage1Movement);
        this.wasInsideBounds = isInsideMapBounds();
    }

    private void initSegments(int count) {
        segments.clear();
        int frontStart = Math.max(1, Math.round(count * 0.06f));
        int frontEnd = Math.min(count - 1, frontStart + 3);
        int hindEnd = Math.max(frontEnd + 1, count - Math.max(4, Math.round(count * 0.14f)));
        int hindStart = Math.max(frontEnd + 1, hindEnd - 3);

        for (int i = 0; i < count; i++) {
            float t = i / (float) Math.max(1, count - 1);
            // Imposing Eocaecilia torso tapering smoothly toward the tail tip
            float segSize = MathUtils.lerp(1.70f, 0.80f, t);
            float cx = getHeadCenterX() - (getHeadNeckSpacing() + i * segmentSpacing);
            float cy = getHeadCenterY();
            Color segColor = (i % 2 == 0) ? EVEN_SEG_COLOR : ODD_SEG_COLOR;
            boolean hasLimbs = (count >= 8)
                && ((i >= frontStart && i <= frontEnd) || (i >= hindStart && i <= hindEnd));

            DragonSegment seg = new DragonSegment(
                this,
                i,
                cx - segSize * 0.5f,
                cy - segSize * 0.5f,
                segSize,
                segSize,
                segColor,
                hasLimbs
            );
            segments.add(seg);
        }
        hitboxCacheDirty = true;
    }

    private void pushHistorySample(float x, float y, float headingDeg) {
        if (historyCount == HISTORY_CAPACITY) {
            historyStart = (historyStart + 1) % HISTORY_CAPACITY;
            historyCount--;
        }
        int writeIdx = (historyStart + historyCount) % HISTORY_CAPACITY;
        historyX[writeIdx] = x;
        historyY[writeIdx] = y;
        historyDeg[writeIdx] = headingDeg;
        historyCount++;
    }

    private int historyPhysicalIndex(int logicalIndex) {
        return (historyStart + logicalIndex) % HISTORY_CAPACITY;
    }

    private void initHistoryBuffer() {
        historyStart = 0;
        historyCount = 0;
        float totalLen = getHeadNeckSpacing() + (segments.size() + 10) * segmentSpacing;
        int steps = Math.min(HISTORY_CAPACITY - 1, Math.max(128, (int) Math.ceil(totalLen / 0.04f)));
        float stepDist = totalLen / steps;
        float hx = getHeadCenterX();
        float hy = getHeadCenterY();
        float deg = currentHeadingRad * MathUtils.radiansToDegrees;
        for (int i = steps; i >= 0; i--) {
            float sx = hx - MathUtils.cos(currentHeadingRad) * (i * stepDist);
            float sy = hy - MathUtils.sin(currentHeadingRad) * (i * stepDist);
            pushHistorySample(sx, sy, deg);
        }
        updateSegmentsFromHistory();
    }

    public void setMapBounds(Rectangle newBounds) {
        if (newBounds == null) {
            return;
        }
        this.mapBounds.set(newBounds);
        this.stage1Behavior = new LinearBullet(this.mapBounds, 4.0f);
        this.stage2Behavior = new BubbleBullet(1.1f, 2.3f, 8.5f, false, this.mapBounds);
        this.stage3Behavior = new LinearBullet(this.mapBounds, 4.0f);
    }

    public BossStageStrategy getActiveStageStrategy() {
        return activeStageStrategy;
    }

    private void initDefaultStrategies() {
        // Stage 1: faster cadence & aggressive ~1.4x linear bullet velocity
        this.stage1Pattern = new SpreadShot(0.85f, 15.0f, 1, 3, 38f);
        this.stage1Behavior = new LinearBullet(mapBounds, 4.0f);

        // Stage 2: spaced-out 3-bubble curtains along high-speed dash trails
        this.stage2Pattern = new SpreadShot(1.35f, 6.5f, 1, 3, 44f);
        this.stage2Behavior = new BubbleBullet(1.1f, 2.3f, 8.5f, false, mapBounds);

        // Stage 3: faster firing cadence & ~1.45x projectile velocity for intense 30s survival
        this.stage3Patterns.clear();
        this.stage3Patterns.add(new SpiralStream(0.15f, 12.2f, 1, 3, 22f));
        this.stage3Patterns.add(new RadialBurst(0.62f, 11.0f, 1, 8, 0f, 15f, 0.42f));
        this.stage3Patterns.add(new SpreadShot(0.38f, 13.5f, 1, 4, 74f, 14f, 0.42f));
        this.stage3Behavior = new LinearBullet(mapBounds, 4.0f);
    }

    public void setArenaStalactites(List<Stalactite> stalactites) {
        this.arenaStalactites = stalactites;
    }

    public void setArenaSolids(List<? extends ISolid> solids) {
        this.arenaSolids = solids;
        for (int i = 0; i < slimeHazards.size(); i++) {
            slimeHazards.get(i).setSolids(solids);
        }
    }

    public void setArenaHazards(List<SpikeHazard> spikes, List<LavaHazard> lavas) {
        this.arenaSpikes = spikes;
        this.arenaLavas = lavas;
        for (int i = 0; i < slimeHazards.size(); i++) {
            slimeHazards.get(i).setHazardLists(spikes, lavas);
        }
    }

    public void setStage1Strategy(IShootingPattern pattern, IBulletBehavior behavior) {
        if (pattern != null) this.stage1Pattern = pattern;
        if (behavior != null) this.stage1Behavior = behavior;
    }

    public void setStage2Strategy(IShootingPattern pattern, IBulletBehavior behavior) {
        if (pattern != null) this.stage2Pattern = pattern;
        if (behavior != null) this.stage2Behavior = behavior;
    }

    public void setStage3Strategies(List<IShootingPattern> patterns, IBulletBehavior behavior) {
        if (patterns != null && !patterns.isEmpty()) {
            this.stage3Patterns.clear();
            this.stage3Patterns.addAll(patterns);
            this.stage3PatternIndex = 0;
        }
        if (behavior != null) this.stage3Behavior = behavior;
    }

    /**
     * Main per-frame boss update with player target and BulletManager injection.
     */
    public void updateBoss(float dt, PlayerController player, BulletManager bulletManager) {
        if (!active) {
            return;
        }
        this.lastBulletManager = bulletManager;
        this.lastPlayer = player;

        if (dying) {
            updateDeathSequence(dt);
            return;
        }
        if (!isAlive()) {
            return;
        }
        tickCooldowns(dt);

        this.targetX = player != null ? player.getPosition().x : (mapBounds.x + mapBounds.width * 0.5f);
        this.targetY = player != null ? (player.getPosition().y + 0.7f) : (mapBounds.y + mapBounds.height * 0.5f);

        if (stunTimer > 0f) {
            stunTimer = Math.max(0f, stunTimer - dt);
            this.stateTime += dt;
            recordHistoryAndSyncSegments();
            updateSlimeHazards(dt, player);
            return;
        }

        evaluateStageTransition();

        if (transitionState != BossTransitionState.NONE) {
            updatePhysicalCarryTransition(dt, player);
            updateSlimeHazards(dt, player);
            publishBossHudState();
            return;
        }

        // Delegates movement to the active EntityMovementPattern strategy
        super.update(dt);

        // Delegates combat update to the swappable BossStageStrategy
        activeStageStrategy.updateCombat(this, dt, bulletManager);

        updateSlimeHazards(dt, player);
        publishBossHudState();

        boolean insideNow = isInsideMapBounds();
        if (insideNow != wasInsideBounds) {
            wasInsideBounds = insideNow;
            GameEventBus.getInstance().publish(
                GameEventBus.GameEvent.BOSS_TUNNEL_BREACH,
                new EffectManager.TunnelBreachPayload(
                    getHeadCenterX(),
                    getHeadCenterY(),
                    MathUtils.cos(currentHeadingRad),
                    MathUtils.sin(currentHeadingRad)
                )
            );
        }
    }

    /**
     * Triggers the forward fire-breathing mouth sequence on attack bursts/telegraphs,
     * smoothly reversing back toward open if re-triggered mid-close.
     */
    public void triggerHeadFireBreath(float sustainSeconds) {
        headFireAnimTimer = Math.max(headFireAnimTimer, Math.max(0.05f, sustainSeconds));
        if (headAnimState == HeadAnimState.IDLE_CLOSED) {
            headAnimState = HeadAnimState.FIRE_OPENING;
            headAnimTimer = 0f;
        } else if (headAnimState == HeadAnimState.FIRE_CLOSING_REV) {
            float closeFrac = MathUtils.clamp(headAnimTimer / AssetManager.BOSS_FIRE_CLOSE_DURATION, 0f, 1f);
            headAnimState = HeadAnimState.FIRE_OPENING;
            headAnimTimer = (1f - closeFrac) * AssetManager.BOSS_FIRE_OPEN_DURATION;
        }
    }

    public HeadAnimState getHeadAnimState() {
        return headAnimState;
    }

    public boolean isHeadFireReversing() {
        return headAnimState == HeadAnimState.FIRE_CLOSING_REV;
    }

    public float getHeadAnimTimer() {
        return headAnimTimer;
    }

    /**
     * Advances intro roar visuals (stateTime & head fire-breath jaw state machine)
     * without running movement, shooting, or hazard logic.
     */
    public void updateIntroVisuals(float dt) {
        if (dt <= 0f) return;
        this.stateTime += dt;
        tickCooldowns(dt);
    }

    /**
     * Cleanly resets the intro roar jaw animation state and sustain timers
     * so skipping the intro never leaves Eocaecilia's jaw stuck open.
     */
    public void resetIntroRoar() {
        headFireAnimTimer = 0f;
        headAnimState = HeadAnimState.IDLE_CLOSED;
        headAnimTimer = 0f;
    }

    private void tickCooldowns(float dt) {
        if (hitFlashTimer > 0f) {
            hitFlashTimer = Math.max(0f, hitFlashTimer - dt);
        }
        if (headFireAnimTimer > 0f) {
            headFireAnimTimer = Math.max(0f, headFireAnimTimer - dt);
        }
        if (telegraphing) {
            triggerHeadFireBreath(0.10f);
        }
        switch (headAnimState) {
            case IDLE_CLOSED:
                headAnimTimer = 0f;
                break;
            case FIRE_OPENING:
                headAnimTimer += dt;
                if (headAnimTimer >= AssetManager.BOSS_FIRE_OPEN_DURATION) {
                    headAnimState = (headFireAnimTimer > 0f) ? HeadAnimState.FIRE_SUSTAIN : HeadAnimState.FIRE_CLOSING_REV;
                    headAnimTimer = 0f;
                }
                break;
            case FIRE_SUSTAIN:
                headAnimTimer += dt;
                if (headFireAnimTimer <= 0f) {
                    headAnimState = HeadAnimState.FIRE_CLOSING_REV;
                    headAnimTimer = 0f;
                }
                break;
            case FIRE_CLOSING_REV:
                headAnimTimer += dt;
                if (headAnimTimer >= AssetManager.BOSS_FIRE_CLOSE_DURATION) {
                    headAnimState = HeadAnimState.IDLE_CLOSED;
                    headAnimTimer = 0f;
                }
                break;
        }
        if (shieldDeflectCooldown > 0f) {
            shieldDeflectCooldown = Math.max(0f, shieldDeflectCooldown - dt);
        }
        if (shieldFlashTimer > 0f) {
            shieldFlashTimer = Math.max(0f, shieldFlashTimer - dt);
        }
        if (shieldDeflectRippleTimer > 0f) {
            shieldDeflectRippleTimer = Math.max(0f, shieldDeflectRippleTimer - dt);
        }
        for (DamageSource src : DamageSource.values()) {
            float rem = sourceCooldowns.getOrDefault(src, 0f);
            if (rem > 0f) {
                sourceCooldowns.put(src, Math.max(0f, rem - dt));
            }
        }
    }

    public void stepStage1Combat(float dt, BulletManager bulletManager) {
        updateStage1Combat(dt, bulletManager);
    }

    public void stepStage2Combat(float dt, BulletManager bulletManager) {
        updateStage2Combat(dt, bulletManager);
    }

    public void stepStage3Combat(float dt, BulletManager bulletManager) {
        updateStage3Combat(dt, bulletManager);
    }

    private void updateStage1Combat(float dt, BulletManager bulletManager) {
        recordHistoryAndSyncSegments();

        if (isInsideMapBounds() && bulletManager != null) {
            if (stage1Pattern != null) {
                int bulletsBefore = bulletManager.getActiveBullets().size();
                stage1Pattern.update(
                    dt,
                    getHeadCenterX(),
                    getHeadCenterY(),
                    targetX,
                    targetY,
                    bulletManager,
                    stage1Behavior,
                    false
                );
                if (bulletManager.getActiveBullets().size() > bulletsBefore) {
                    tagNewlySpawnedBullets(bulletManager, bulletsBefore, Bullet.VisualStyle.PURPLE_SHOT);
                    triggerHeadFireBreath(0.32f);
                }
            }

            // Trailing 2-way burst volley along the body's arc
            stage1TrailBurstTimer += dt;
            if (stage1TrailBurstTimer >= stage1TrailBurstInterval && !segments.isEmpty()) {
                stage1TrailBurstTimer = 0f;
                DragonSegment midSeg = segments.get(segments.size() / 2);
                float sx = midSeg.getCenterX();
                float sy = midSeg.getCenterY();
                if (mapBounds.contains(sx, sy)) {
                    float baseAngle = MathUtils.atan2(targetY - sy, targetX - sx);
                    float spreadRad = 22f * MathUtils.degreesToRadians;
                    float speed = 13.5f;
                    for (int i = -1; i <= 1; i += 2) {
                        float a = baseAngle + i * spreadRad;
                        Bullet b = bulletManager.spawnEnemyBullet(
                            sx, sy, MathUtils.cos(a) * speed, MathUtils.sin(a) * speed, 1
                        );
                        b.setVisualStyle(Bullet.VisualStyle.PURPLE_SHOT);
                        b.setBehavior(stage1Behavior != null ? stage1Behavior.copy() : new LinearBullet(mapBounds, 4.0f));
                    }
                }
            }

            // Platform-pressuring elevation sweep across lower/mid/upper tiers (3 well-spaced bullets)
            tierSweepTimer += dt;
            if (tierSweepTimer >= tierSweepInterval) {
                tierSweepTimer = 0f;
                fireTierSweepVolley(bulletManager);
            }
        }
    }

    private static void tagNewlySpawnedBullets(BulletManager bm, int startIndex, Bullet.VisualStyle style) {
        if (bm == null || style == null) return;
        List<Bullet> list = bm.getActiveBullets();
        for (int i = Math.max(0, startIndex); i < list.size(); i++) {
            list.get(i).setVisualStyle(style);
        }
    }

    private void fireTierSweepVolley(BulletManager bulletManager) {
        triggerHeadFireBreath(0.35f);
        float[] tierOffsets = {2.5f, 5.8f, 13.0f};
        float sweepY = mapBounds.y + tierOffsets[tierSweepIndex % tierOffsets.length];
        tierSweepIndex++;

        float hx = getHeadCenterX();
        float hy = getHeadCenterY();
        float dirX = (hx < mapBounds.x + mapBounds.width * 0.5f) ? 1f : -1f;
        float aimX = hx + dirX * 14.0f;
        float baseAngle = MathUtils.atan2(sweepY - hy, aimX - hx);
        float speed = 14.8f;
        for (int i = -1; i <= 1; i++) {
            float a = baseAngle + (i * 12.0f * MathUtils.degreesToRadians);
            Bullet b = bulletManager.spawnEnemyBullet(
                hx, hy, MathUtils.cos(a) * speed, MathUtils.sin(a) * speed, 1
            );
            b.setVisualStyle(Bullet.VisualStyle.PURPLE_SHOT);
            b.setBehavior(stage1Behavior != null ? stage1Behavior.copy() : new LinearBullet(mapBounds, 4.0f));
        }
    }

    private void updateStage2Combat(float dt, BulletManager bulletManager) {
        recordHistoryAndSyncSegments();

        // 1. Fire sweeping BubbleBullet clusters during passes (Crystal Cave palette & zero fire embers)
        if (stage2Pattern != null && bulletManager != null && isInsideMapBounds()) {
            int bulletsBefore = bulletManager.getActiveBullets().size();
            stage2Pattern.update(
                dt,
                getHeadCenterX(),
                getHeadCenterY(),
                targetX,
                targetY,
                bulletManager,
                stage2Behavior,
                false
            );
            if (bulletManager.getActiveBullets().size() > bulletsBefore) {
                tagNewlySpawnedBullets(bulletManager, bulletsBefore, Bullet.VisualStyle.WATER_BUBBLE);
                triggerHeadFireBreath(0.32f);
            }
        }

        // 2. Trailing segments drop gravity-driven SlimeHazard blobs that flatten into wide puddles
        float slimeStep = (stage2Movement.getPhase() == DragonDashSweepMovement.Phase.HYPER_DASH)
            ? dt * 1.65f
            : dt;
        slimeDropTimer += slimeStep;
        if (slimeDropTimer >= slimeDropInterval
                && !segments.isEmpty()
                && slimeHazards.size() < STAGE_2_MAX_ACTIVE_SLIMES) {
            int segCount = segments.size();
            boolean dropped = false;
            for (int attempt = 0; attempt < segCount; attempt++) {
                int idx = (nextSlimeSegmentIndex + attempt) % segCount;
                DragonSegment seg = segments.get(idx);
                float sx = seg.getCenterX();
                float sy = seg.getCenterY();
                if (seg.isActive() && mapBounds.contains(sx, sy)) {
                    float slimeLifetime = Math.max(4.5f, (mapBounds.width / 18.0f) * 1.4f);
                    SlimeHazard glob = EntityFactory.createSlimeHazard(sx - 0.45f, sy - 0.35f, 0.90f, 0.70f, 0.45f, slimeLifetime);
                    glob.setSolids(arenaSolids);
                    glob.setHazardLists(arenaSpikes, arenaLavas);
                    slimeHazards.add(glob);
                    nextSlimeSegmentIndex = (idx + 3) % segCount;
                    slimeDropTimer = 0f;
                    dropped = true;
                    break;
                }
            }
            if (!dropped) {
                slimeDropTimer = slimeDropInterval;
            }
        } else if (slimeHazards.size() >= STAGE_2_MAX_ACTIVE_SLIMES) {
            slimeDropTimer = Math.min(slimeDropTimer, slimeDropInterval);
        }

        // 2b. High-speed diagonal/straight darts shed flanking burst projectiles along their trajectory
        if (stage2Movement.getPhase() == DragonDashSweepMovement.Phase.HYPER_DASH
            && bulletManager != null && isInsideMapBounds()) {
            stage2DartBurstTimer += dt;
            if (stage2DartBurstTimer >= stage2DartBurstInterval) {
                stage2DartBurstTimer = 0f;
                triggerHeadFireBreath(0.28f);
                float hx = getHeadCenterX();
                float hy = getHeadCenterY();
                float speed = 10.5f;
                for (int side = -1; side <= 1; side += 2) {
                    float angle = currentHeadingRad + side * (110f * MathUtils.degreesToRadians);
                    Bullet b = bulletManager.spawnEnemyBullet(
                        hx, hy, MathUtils.cos(angle) * speed, MathUtils.sin(angle) * speed, 1
                    );
                    b.setVisualStyle(Bullet.VisualStyle.PURPLE_SHOT);
                    b.setBehavior(new LinearBullet(mapBounds, 2.2f));
                }
            }
        } else {
            stage2DartBurstTimer = 0f;
        }

        // 3. Periodically spawn & update destructible Stage 2 HomingOrb spheres
        for (int i = homingOrbs.size() - 1; i >= 0; i--) {
            HomingOrb orb = homingOrbs.get(i);
            orb.updateOrb(dt, lastPlayer, bulletManager);
            if (!orb.isActive()) {
                homingOrbs.remove(i);
            }
        }
        if (homingOrbs.size() < maxActiveOrbs) {
            orbSpawnTimer -= dt;
            if (orbSpawnTimer <= 0f) {
                orbSpawnTimer = orbSpawnInterval;
                float ox = MathUtils.clamp(getHeadCenterX() + MathUtils.random(-8f, 8f), mapBounds.x + 6f, mapBounds.x + mapBounds.width - 6f);
                float oy = MathUtils.clamp(getHeadCenterY() + MathUtils.random(-2f, 3f), mapBounds.y + 5f, mapBounds.y + mapBounds.height - 6f);
                HomingOrb orb = EntityFactory.createHomingOrb(ox, oy, mapBounds);
                orb.setFireTimer(STAGE_2_ORB_FIRST_SHOT_DELAY);
                orb.setFireInterval(STAGE_2_ORB_FIRE_INTERVAL);
                homingOrbs.add(orb);
            }
        }
    }

    /**
     * Called by {@link DragonDashSweepMovement} when spontaneously teleporting to a peripheral
     * arena anchor in Stage 2: resets segment history behind the rift so segments coil cleanly
     * along the dart vector once completely outside the player's camera view.
     */
    public void onStage2TeleportToAnchor(float anchorX, float anchorY, float riftX, float riftY, float aimAngleRad) {
        lastTeleportDepartedOutOfView = isCompletelyOutOfPlayerView(0.25f);
        setHeadCenter(anchorX, anchorY);
        this.currentHeadingRad = aimAngleRad;
        this.stage2DartBurstTimer = 0f;
        initHistoryBuffer();
        lastTeleportArrivedOutOfView = isCompletelyOutOfPlayerView(0.25f);
        stage2TeleportCount++;
    }

    /**
     * Called every fixed step while Stage 2 Blitz mode is mid-dash to spawn fiery afterimages.
     */
    public void onStage2BlitzDashTick(float dt) {
        stage2BlitzAfterimageTimer += dt;
        if (stage2BlitzAfterimageTimer < 0.032f) {
            return;
        }
        stage2BlitzAfterimageTimer = 0f;
        EffectManager fx = EffectManager.getInstance();
        fx.onBossBlitzAfterimage(getHeadCenterX(), getHeadCenterY(), currentHeadingRad);
        for (int i = 4; i < Math.min(segments.size(), 28); i += 8) {
            DragonSegment seg = segments.get(i);
            if (seg.isActive()) {
                fx.onBossBlitzAfterimage(seg.getCenterX(), seg.getCenterY(), currentHeadingRad);
            }
        }
    }

    /**
     * Called by {@link DragonDashSweepMovement} when launching a Stage 2 hyper-dash.
     * Triggers ceiling stalactites and fires a fast readable fan volley.
     */
    public void onStage2DashLaunch() {
        stage2DartBurstTimer = 0f;
        stage2BlitzAfterimageTimer = 0f;
        int burstCount = stage2Movement.isBlitzActive() ? 2 : 4;
        float arc = stage2Movement.isBlitzActive() ? 48f : 86f;
        float speed = stage2Movement.isBlitzActive() ? 13.0f : 11.0f;
        spawnStage2FanBurst(stage2Movement.getRiftX(), stage2Movement.getRiftY(), burstCount, arc, speed,
            MathUtils.atan2(stage2Movement.getDartDirY(), stage2Movement.getDartDirX()) * MathUtils.radiansToDegrees);

        if (arenaStalactites == null || arenaStalactites.isEmpty()) {
            return;
        }
        int limit = stage2Movement.isBlitzActive() ? 1 : 2;
        int triggered = 0;
        for (Stalactite s : arenaStalactites) {
            if (!s.isActive()) continue;
            if (s instanceof RegeneratingStalactite rs) {
                if (rs.getState() == RegeneratingStalactite.State.INTACT && MathUtils.randomBoolean(0.45f)) {
                    rs.trigger();
                    triggered++;
                }
            } else if (!s.isTriggered() && MathUtils.randomBoolean(0.45f)) {
                s.trigger();
                triggered++;
            }
            if (triggered >= limit) break;
        }
    }

    /**
     * Called by {@link DragonDashSweepMovement} at the end of each Blitz strike:
     * fires a crisp 3-way burst back into the arena on each turn.
     */
    public void onStage2BlitzTurn(int previousDashDir) {
        float aimDeg = (previousDashDir > 0) ? 180f : 0f;
        float originX = MathUtils.clamp(getHeadCenterX(), mapBounds.x + 0.5f, mapBounds.x + mapBounds.width - 0.5f);
        float originY = MathUtils.clamp(getHeadCenterY(), mapBounds.y + 1.0f, mapBounds.y + mapBounds.height - 1.0f);
        spawnStage2FanBurst(originX, originY, 3, 72f, 13.0f, aimDeg);
    }

    /**
     * Called by {@link DragonDashSweepMovement} at each wall turnaround:
     * fires a clean, dodgeable 5-way fan burst aimed back into the arena.
     */
    public void onStage2WallTurnaround(int previousDashDir) {
        float aimDeg = (previousDashDir > 0) ? 180f : 0f;
        float originX = MathUtils.clamp(getHeadCenterX(), mapBounds.x + 0.5f, mapBounds.x + mapBounds.width - 0.5f);
        float originY = MathUtils.clamp(getHeadCenterY(), mapBounds.y + 1.0f, mapBounds.y + mapBounds.height - 1.0f);
        spawnStage2FanBurst(originX, originY, 5, 110f, 11.0f, aimDeg);
    }

    private void spawnStage2FanBurst(float ox, float oy, int count, float arcDeg, float speed, float centerDeg) {
        if (lastBulletManager == null || count <= 0) {
            return;
        }
        triggerHeadFireBreath(0.35f);
        float startDeg = centerDeg - arcDeg * 0.5f;
        float stepDeg = count > 1 ? arcDeg / (count - 1) : 0f;
        for (int i = 0; i < count; i++) {
            float rad = (startDeg + i * stepDeg) * MathUtils.degreesToRadians;
            Bullet b = lastBulletManager.spawnEnemyBullet(
                ox, oy, MathUtils.cos(rad) * speed, MathUtils.sin(rad) * speed, 1
            );
            b.setVisualStyle(Bullet.VisualStyle.PURPLE_SHOT);
            b.setBehavior(new LinearBullet(mapBounds, 1.8f));
        }
    }

    /**
     * Binds multi-chamber destination waypoints for the physical Boss-Carry transition.
     * Called by Main (or multi-chamber tests) on {@link GameEventBus.GameEvent#BOSS_TRANSITION_BEGIN}.
     */
    public void configureChamberTransition(
        Rectangle destBounds,
        float breachX,
        float breachY,
        float releaseX,
        float releaseY
    ) {
        if (destBounds != null) {
            this.transitionDestBounds.set(destBounds);
        } else {
            this.transitionDestBounds.set(mapBounds);
        }
        this.transitionBreachX = breachX;
        this.transitionBreachY = breachY;
        this.transitionReleaseX = releaseX;
        this.transitionReleaseY = releaseY;
        this.externalChamberTransitionBound = true;
    }

    /**
     * Unified Physical Boss-Carry / Breach Transition (Stage 1 -> Stage 2 wall smash, Stage 2 -> Stage 3 floor smash):
     * 1) GRAB_LATCH: lunge & clamp jaws onto PlayerController (inputs locked, mutual invulnerability).
     * 2) TRAVERSE_AND_SMASH: continuous camera-tracked carry across the divider barrier (~1.2s-1.3s),
     *    smashing wall/floor blocks and igniting Stage 3 volcanic form on floor breach.
     * 3) RELEASE_AND_SEAL: fling player safely inside the destination arena, seal entry behind them,
     *    and start the new stage's patterns cleanly.
     */
    private void updatePhysicalCarryTransition(float dt, PlayerController player) {
        stateTime += dt;
        transitionPhaseTimer += dt;
        boolean stage3Carry = (transitionTargetLayout == BoxRoom.ArenaLayout.STAGE_3_VOLCANIC_SANCTUM);

        switch (transitionState) {
            case GRAB_LATCH: {
                float destX = player != null ? player.getPosition().x : (mapBounds.x + mapBounds.width * 0.5f);
                float destY = player != null ? (player.getPosition().y + 0.7f) : (mapBounds.y + mapBounds.height * 0.5f);
                float dx = destX - getHeadCenterX();
                float dy = destY - getHeadCenterY();
                float dist = (float) Math.hypot(dx, dy);
                steerWithTurnRate(destX, destY, Math.max(70.0f, dist / 0.14f), 22.0f, dt);
                recordHistoryAndSyncSegments();

                float newDist = (float) Math.hypot(destX - getHeadCenterX(), destY - getHeadCenterY());
                if (newDist <= 2.4f || transitionPhaseTimer >= 0.22f) {
                    mouthGrabLatched = true;
                    if (player != null) {
                        player.setGrabbedByBoss(true);
                        player.snapToBossMouth(getMouthX(), getMouthY());
                        player.triggerInvulnerability(2.2f);
                    }
                    GameEventBus.getInstance().publish(
                        GameEventBus.GameEvent.BOSS_MOUTH_GRAB,
                        new EffectManager.PointPayload(getMouthX(), getMouthY())
                    );
                    dragStartX = getHeadCenterX();
                    dragStartY = getHeadCenterY();
                    carryRumbleTimer = 0f;
                    transitionPhaseTimer = 0f;
                    transitionState = BossTransitionState.TRAVERSE_AND_SMASH;
                }
                break;
            }

            case TRAVERSE_AND_SMASH: {
                float t = MathUtils.clamp(transitionPhaseTimer / transitionTraverseDuration, 0f, 1f);
                float u = t * t * (3f - 2f * t);
                float nextX;
                float nextY;
                float breachRatio = stage3Carry ? 0.44f : 0.45f;

                if (!stage3Carry) {
                    float dirSign = (transitionBreachX >= dragStartX) ? 1f : -1f;
                    float breachOvershootX = transitionBreachX + dirSign * 1.6f;
                    if (u < breachRatio) {
                        float s = u / breachRatio;
                        nextX = MathUtils.lerp(dragStartX, breachOvershootX, s);
                        nextY = MathUtils.lerp(dragStartY, transitionBreachY, s) + MathUtils.sin(s * MathUtils.PI) * 1.2f;
                    } else {
                        float s = (u - breachRatio) / (1.0f - breachRatio);
                        nextX = MathUtils.lerp(breachOvershootX, transitionReleaseX, s);
                        nextY = MathUtils.lerp(transitionBreachY, transitionReleaseY, s) + MathUtils.sin(s * MathUtils.PI) * 1.6f;
                    }
                } else {
                    float breachDiveY = transitionBreachY - 1.6f;
                    if (u < breachRatio) {
                        float s = u / breachRatio;
                        nextX = MathUtils.lerp(dragStartX, transitionBreachX, s);
                        nextY = MathUtils.lerp(dragStartY, breachDiveY, s * s) + MathUtils.sin(s * MathUtils.PI) * 3.6f;
                    } else {
                        float s = (u - breachRatio) / (1.0f - breachRatio);
                        float sweepFrac = MathUtils.clamp((s - 0.12f) / 0.88f, 0f, 1f);
                        float sweepEased = sweepFrac * sweepFrac * (3f - 2f * sweepFrac);
                        nextX = MathUtils.lerp(transitionBreachX, transitionReleaseX, sweepEased);
                        nextY = MathUtils.lerp(breachDiveY, transitionReleaseY, s) - MathUtils.sin(s * MathUtils.PI) * 4.5f;
                    }
                }

                float dx = nextX - getHeadCenterX();
                float dy = nextY - getHeadCenterY();
                if (dx * dx + dy * dy > 0.0001f) {
                    currentHeadingRad = normalizeAngleRad(MathUtils.atan2(dy, dx));
                }
                setHeadCenter(nextX, nextY);
                recordHistoryAndSyncSegments();

                if (player != null) {
                    player.snapToBossMouth(getMouthX(), getMouthY());
                }

                carryRumbleTimer += dt;
                if (carryRumbleTimer >= 0.055f) {
                    carryRumbleTimer = 0f;
                    EffectManager.getInstance().onBossCarryRumbleTick(getHeadCenterX(), getHeadCenterY(), volcanicAwakened);
                    if (volcanicAwakened) {
                        emitVolcanicDragonSparks(6);
                    }
                }

                if (!barrierBreachPublished) {
                    if (!stage3Carry) {
                        float dirSign = (transitionBreachX >= mapBounds.x + mapBounds.width * 0.5f) ? 1f : -1f;
                        boolean crossedWall = (dirSign > 0 && getHeadCenterX() >= transitionBreachX)
                            || (dirSign < 0 && getHeadCenterX() <= transitionBreachX)
                            || u >= breachRatio;
                        if (crossedWall) {
                            barrierBreachPublished = true;
                            hasBreachedWall = true;
                            GameEventBus.getInstance().publish(
                                GameEventBus.GameEvent.BOSS_WALL_BREACH,
                                new EffectManager.WallBreachPayload(transitionBreachX, transitionBreachY, (int) dirSign)
                            );
                        }
                    } else {
                        boolean crossedFloor = getHeadCenterY() <= transitionBreachY + 1.2f || u >= breachRatio;
                        if (crossedFloor) {
                            barrierBreachPublished = true;
                            hasBreachedFloor = true;
                            volcanicAwakened = true;
                            GameEventBus.getInstance().publish(
                                GameEventBus.GameEvent.BOSS_FLOOR_BREACH,
                                new EffectManager.PointPayload(transitionBreachX, transitionBreachY)
                            );
                            GameEventBus.getInstance().publish(
                                GameEventBus.GameEvent.BOSS_VOLCANIC_AWAKENING,
                                new EffectManager.PointPayload(transitionBreachX, transitionBreachY)
                            );
                        }
                    }
                }

                if (transitionPhaseTimer >= transitionTraverseDuration) {
                    mouthGrabLatched = false;
                    if (player != null) {
                        player.setGrabbedByBoss(false);
                        float flingVx = stage3Carry ? -2.2f : 2.5f;
                        player.setVelocity(flingVx, 5.2f);
                        player.triggerInvulnerability(1.25f);
                    }
                    if (externalChamberTransitionBound
                        && transitionDestBounds.width > 0f
                        && transitionDestBounds.height > 0f) {
                        setMapBounds(transitionDestBounds);
                    }
                    GameEventBus.getInstance().publish(
                        GameEventBus.GameEvent.BOSS_TRANSITION_COMPLETE,
                        transitionTargetLayout
                    );
                    GameEventBus.getInstance().publish(
                        GameEventBus.GameEvent.BOSS_LAYOUT_SWAP,
                        transitionTargetLayout
                    );
                    if (stage3Carry) {
                        useSegmentedHitboxes = true;
                        hitboxCacheDirty = true;
                        stage3Movement.beginExitBeforeVertical(this);
                    }
                    transitionPhaseTimer = 0f;
                    transitionState = BossTransitionState.RELEASE_AND_SEAL;
                }
                break;
            }

            case RELEASE_AND_SEAL: {
                if (stage3Carry) {
                    stage3Movement.stepSerpentineExit(this, dt);
                    recordHistoryAndSyncSegments();
                    tickVolcanicParticles(dt, 6);
                } else {
                    recordHistoryAndSyncSegments();
                }

                if (transitionPhaseTimer >= 0.12f) {
                    transitionState = BossTransitionState.NONE;
                    transitionPhaseTimer = 0f;
                    if (currentStage == Stage.STAGE_2_SIDE_SWEEPS) {
                        stage2Movement.reset();
                    }
                }
                break;
            }

            default:
                break;
        }
    }

    private void emitVolcanicDragonSparks(int segmentStride) {
        EffectManager fx = EffectManager.getInstance();
        fx.onVolcanicDragonTick(getHeadCenterX(), getHeadCenterY(), true);
        int stride = Math.max(1, segmentStride);
        for (int i = 0; i < segments.size(); i += stride) {
            DragonSegment seg = segments.get(i);
            if (seg.isActive()) {
                fx.onVolcanicDragonTick(seg.getCenterX(), seg.getCenterY(), seg.hasLimbs());
            }
        }
    }

    private void tickVolcanicParticles(float dt, int segmentStride) {
        volcanicParticleTimer += dt;
        if (volcanicParticleTimer >= 0.048f) {
            volcanicParticleTimer = 0f;
            emitVolcanicDragonSparks(segmentStride);
        }
    }

    public float getMouthX() {
        return getHeadCenterX() + MathUtils.cos(currentHeadingRad) * 1.15f;
    }

    public float getMouthY() {
        return getHeadCenterY() + MathUtils.sin(currentHeadingRad) * 1.15f - 0.55f;
    }

    public boolean isMouthGrabLatched() {
        return mouthGrabLatched;
    }

    /**
     * Called by {@link DragonCoreColumnMovement} once the serpentine body has exited the player's
     * camera view: snaps cleanly to the vertical Sanctum column X and rises smoothly from the floor.
     */
    public void onStage3OffscreenVerticalAlign(float columnX, float topAirY) {
        lastVerticalAlignWasOutOfView = isCompletelyOutOfPlayerView(DragonCoreColumnMovement.OUT_OF_VIEW_PAD);
        volcanicAwakened = true;
        for (int i = 0; i < segments.size(); i++) {
            segments.get(i).setActive(true);
        }
        currentHeadingRad = MathUtils.PI * 0.5f;
        alignVerticalColumn(columnX, mapBounds.y + 2.5f, true);
        spawnShieldPillars();
        publishBossHudState();
    }

    private void updateStage3Combat(float dt, BulletManager bulletManager) {
        if (stage3Movement.isExitingViewBeforeVertical()) {
            recordHistoryAndSyncSegments();
            tickVolcanicParticles(dt, 5);
            return;
        }

        if (!stage3Movement.isEmergingVertical()) {
            float centerX = stage3Movement.getColumnCenterX(mapBounds.x + mapBounds.width * 0.5f);
            alignVerticalColumn(centerX, getHeadCenterY(), false);
        }

        // Pillar destruction accelerates the survival timer; last pillar shatters the barrier field
        pollShieldPillars();

        // Continuous volcanic fire & ember emitters along molten head & spine
        tickVolcanicParticles(dt, 5);

        // 40s survival auto-drain across the Stage 3 20% HP segment, clamped at 1 HP finisher lock
        if (hp > 1) {
            float stage3Pool = Math.max(1.0f, maxHP * STAGE_3_HP_RATIO);
            float drainPerSec = Math.max(1.0f, (stage3Pool - 1.0f) / STAGE_3_SURVIVAL_DURATION);
            stage3DrainAccumulator += drainPerSec * dt;
            if (stage3DrainAccumulator >= 1.0f) {
                int drainPts = (int) stage3DrainAccumulator;
                stage3DrainAccumulator -= drainPts;
                hp = Math.max(1, hp - drainPts);
            }
        }
        if (hp <= 1) {
            enterStage3FinisherLock(bulletManager);
        }

        // Stage 3 Orb Escalation: periodically spawn flanking pairs/clusters while above 1 HP
        if (!waitingForFinisher) {
            for (int i = homingOrbs.size() - 1; i >= 0; i--) {
                HomingOrb orb = homingOrbs.get(i);
                orb.updateOrb(dt, lastPlayer, bulletManager);
                if (!orb.isActive()) {
                    homingOrbs.remove(i);
                }
            }

            stage3OrbSpawnTimer -= dt;
            if (stage3OrbSpawnTimer <= 0f) {
                stage3OrbSpawnTimer = stage3OrbSpawnInterval;
                spawnStage3OrbCluster();
            }
        }

        if (!stage3Patterns.isEmpty() && bulletManager != null) {
            stage3CycleTimer += dt;
            if (stage3CycleTimer >= stage3CycleDuration) {
                stage3CycleTimer = 0f;
                stage3PatternIndex = (stage3PatternIndex + 1) % stage3Patterns.size();
                stage3Patterns.get(stage3PatternIndex).reset();
            }

            IShootingPattern activePattern = stage3Patterns.get(stage3PatternIndex);
            float coreOriginX = coreColumnHitbox.x + coreColumnHitbox.width * 0.5f;
            float coreOriginY = coreColumnHitbox.y + coreColumnHitbox.height * 0.5f;
            int bulletsBefore = bulletManager.getActiveBullets().size();
            activePattern.update(
                dt,
                coreOriginX,
                coreOriginY,
                targetX,
                targetY,
                bulletManager,
                stage3Behavior,
                false
            );
            if (bulletManager.getActiveBullets().size() > bulletsBefore) {
                Bullet.VisualStyle fireStyle = switch (stage3PatternIndex % 3) {
                    case 0 -> Bullet.VisualStyle.FIRE_STREAK;
                    case 1 -> (((int) (stage3CycleTimer * 3f)) % 2 == 0)
                        ? Bullet.VisualStyle.FIRE_RING
                        : Bullet.VisualStyle.FIRE_STAR;
                    default -> Bullet.VisualStyle.FIRE_ORB;
                };
                tagNewlySpawnedBullets(bulletManager, bulletsBefore, fireStyle);
                triggerHeadFireBreath(0.35f);
            }
        }
    }

    private void spawnStage3OrbCluster() {
        int availableSlots = stage3MaxActiveOrbs - homingOrbs.size();
        if (availableSlots <= 0) {
            return;
        }
        // Occasional pressure: alternate between a single orb and a flanking pair (never above the cap)
        int clusterSize = Math.min(availableSlots, (stage3OrbWaveCounter % 2 == 0) ? 1 : 2);
        stage3OrbWaveCounter++;

        float centerX = mapBounds.x + mapBounds.width * 0.5f;
        float halfW = mapBounds.width * 0.5f;
        float edgePadX = Math.min(5.0f, halfW * 0.22f);
        float minOffset = Math.min(6.5f, halfW * 0.30f);
        float maxOffset = Math.max(minOffset + 0.5f, Math.min(20.0f, halfW - edgePadX));

        float minOrbY = mapBounds.y + Math.min(4.5f, mapBounds.height * 0.25f);
        float maxOrbY = Math.max(minOrbY + 1.0f, mapBounds.y + Math.min(16.5f, mapBounds.height - 2.5f));
        float baseClusterY = MathUtils.clamp(
            targetY + MathUtils.random(-1.5f, 3.0f),
            minOrbY,
            maxOrbY
        );

        for (int i = 0; i < clusterSize; i++) {
            float side = (clusterSize == 1)
                ? (MathUtils.randomBoolean() ? 1f : -1f)
                : (i == 0 ? -1f : 1f);
            float offset = MathUtils.random(minOffset, maxOffset);
            float oy = MathUtils.clamp(baseClusterY + MathUtils.random(-1.2f, 1.2f), minOrbY, maxOrbY);
            float ox = MathUtils.clamp(
                centerX + side * offset,
                mapBounds.x + edgePadX,
                mapBounds.x + mapBounds.width - edgePadX
            );
            HomingOrb orb = EntityFactory.createHomingOrb(ox, oy, mapBounds);
            orb.setVolcanic(true);
            orb.setFireTimer(0.85f + i * 0.35f);
            homingOrbs.add(orb);
        }
    }

    // ------------------------------------------------------------------ //
    //  Stage 3 shield pillars & barrier field
    // ------------------------------------------------------------------ //

    public void setShieldPillarSupplier(Supplier<List<ShieldPillar>> supplier) {
        this.shieldPillarSupplier = supplier;
    }

    private void spawnShieldPillars() {
        shieldPillars.clear();
        List<ShieldPillar> created = shieldPillarSupplier != null ? shieldPillarSupplier.get() : null;
        if (created == null || created.isEmpty()) {
            created = buildDefaultShieldPillars();
        }
        shieldPillars.addAll(created);
        lastActivePillarCount = getActiveShieldPillarCount();
    }

    private List<ShieldPillar> buildDefaultShieldPillars() {
        List<ShieldPillar> list = new ArrayList<>();
        float[] fractions = {0.12f, 0.34f, 0.66f, 0.88f};
        float baseY = mapBounds.y + 1.6f;
        for (float f : fractions) {
            float px = mapBounds.x + mapBounds.width * f - ShieldPillar.DEFAULT_WIDTH * 0.5f;
            list.add(EntityFactory.createShieldPillar(px, baseY));
        }
        return list;
    }

    /**
     * Re-places the surviving pillars after the arena layout changes (keeps remaining pillar count).
     */
    public void rebuildShieldPillars() {
        int keep = getActiveShieldPillarCount();
        if (shieldPillars.isEmpty() || keep <= 0) {
            return;
        }
        List<ShieldPillar> created = shieldPillarSupplier != null ? shieldPillarSupplier.get() : null;
        if (created == null || created.isEmpty()) {
            created = buildDefaultShieldPillars();
        }
        for (ShieldPillar old : shieldPillars) {
            old.destroy();
        }
        shieldPillars.clear();
        for (int i = 0; i < Math.min(keep, created.size()); i++) {
            shieldPillars.add(created.get(i));
        }
        lastActivePillarCount = shieldPillars.size();
    }

    private void pollShieldPillars() {
        int active = getActiveShieldPillarCount();
        if (active < lastActivePillarCount) {
            int broken = lastActivePillarCount - active;
            lastActivePillarCount = active;
            boolean barrierShattered = active == 0 && !shieldPillars.isEmpty();
            if (barrierShattered) {
                GameEventBus.getInstance().publish(
                    GameEventBus.GameEvent.BOSS_SHIELD_SHATTERED,
                    new EffectManager.PointPayload(
                        coreColumnHitbox.x + coreColumnHitbox.width * 0.5f,
                        coreColumnHitbox.y + coreColumnHitbox.height * 0.5f
                    )
                );
            }
            accelerateStage3Phase(PILLAR_BREAK_ACCEL_SECONDS * broken);
        } else {
            lastActivePillarCount = active;
        }
    }

    public int getActiveShieldPillarCount() {
        int count = 0;
        for (ShieldPillar p : shieldPillars) {
            if (p.isActive()) {
                count++;
            }
        }
        return count;
    }

    public List<ShieldPillar> getShieldPillars() {
        return Collections.unmodifiableList(shieldPillars);
    }

    /**
     * True while Stage 3 is running and at least one support pillar remains intact.
     * The barrier field blocks all incoming player damage and the 1 HP melee finisher.
     */
    public boolean isTransitionInvulnerable() {
        return transitionState != BossTransitionState.NONE;
    }

    public boolean isStage3ExitingView() {
        return currentStage == Stage.STAGE_3_BULLET_HELL_CORE
            && transitionState == BossTransitionState.NONE
            && stage3Movement.isExitingViewBeforeVertical();
    }

    public boolean isShieldActive() {
        return currentStage == Stage.STAGE_3_BULLET_HELL_CORE && !dying && getActiveShieldPillarCount() > 0;
    }

    public boolean isInvulnerable() {
        return isShieldActive() || isTransitionInvulnerable() || isStage3ExitingView();
    }

    public float getShieldFlashTimer() {
        return shieldFlashTimer;
    }

    public float getShieldDeflectRippleTimer() {
        return shieldDeflectRippleTimer;
    }

    public float getShieldDeflectX() {
        return shieldDeflectX;
    }

    public float getShieldDeflectY() {
        return shieldDeflectY;
    }

    public float getShieldIntegrityRatio() {
        if (!isShieldActive()) {
            return 0f;
        }
        return getActiveShieldPillarCount() / (float) Math.max(1, shieldPillars.size());
    }

    private void deflectShieldHit(float hitX, float hitY) {
        shieldFlashTimer = 0.22f;
        shieldDeflectRippleTimer = SHIELD_DEFLECT_RIPPLE_DURATION;
        Rectangle body = computeVisibleBodyBounds();
        if (body != null && body.width >= 0.25f && body.height >= 0.25f) {
            float pad = 0.62f;
            float fx = body.x - pad;
            float fy = Math.max(mapBounds.y, body.y - pad);
            float fTop = Math.min(mapBounds.y + mapBounds.height, body.y + body.height + pad);
            float fw = body.width + pad * 2f;
            float cx = fx + fw * 0.5f;
            shieldDeflectX = (hitX <= cx) ? fx : (fx + fw);
            shieldDeflectY = MathUtils.clamp(hitY, fy + 0.2f, Math.max(fy + 0.2f, fTop - 0.2f));
        } else {
            shieldDeflectX = hitX;
            shieldDeflectY = hitY;
        }
        if (shieldDeflectCooldown <= 0f) {
            shieldDeflectCooldown = 0.10f;
            GameEventBus.getInstance().publish(
                GameEventBus.GameEvent.BOSS_SHIELD_DEFLECT,
                new EffectManager.PointPayload(shieldDeflectX, shieldDeflectY)
            );
        }
    }

    // ------------------------------------------------------------------ //
    //  Stage 3 blink rush callbacks (driven by DragonCoreColumnMovement)
    // ------------------------------------------------------------------ //

    public void onStage3BlinkTelegraph(float destX, float destY) {
        GameEventBus.getInstance().publish(
            GameEventBus.GameEvent.BOSS_BLINK_TELEGRAPH,
            new EffectManager.PointPayload(destX, destY)
        );
    }

    public void onStage3BlinkArrive(float fromX, float toX, float destY) {
        float minX = mapBounds.x + 2.5f;
        float maxX = Math.max(minX, mapBounds.x + mapBounds.width - 2.5f);
        float safeX = MathUtils.clamp(toX, minX, maxX);
        stage3Movement.setColumnCenterX(safeX);
        alignVerticalColumn(safeX, mapBounds.y + mapBounds.height - 2.0f);

        float fromY = coreColumnHitbox.y + coreColumnHitbox.height * 0.5f;
        GameEventBus.getInstance().publish(
            GameEventBus.GameEvent.BOSS_BLINK,
            new EffectManager.BlinkPayload(fromX, fromY, false)
        );
        GameEventBus.getInstance().publish(
            GameEventBus.GameEvent.BOSS_BLINK,
            new EffectManager.BlinkPayload(safeX, destY, true)
        );

        BulletManager bm = lastBulletManager;
        if (bm == null) {
            return;
        }
        triggerHeadFireBreath(0.40f);
        // Radial burst from the rift point + aimed 3-way volley toward the player
        int ringCount = 12;
        float ringOffset = MathUtils.random(0f, MathUtils.PI2);
        float ringSpeed = 10.5f;
        for (int i = 0; i < ringCount; i++) {
            float a = ringOffset + (i * MathUtils.PI2 / ringCount);
            Bullet b = bm.spawnEnemyBullet(
                safeX, destY, MathUtils.cos(a) * ringSpeed, MathUtils.sin(a) * ringSpeed, 1
            );
            b.setVisualStyle(Bullet.VisualStyle.FIRE_RING);
            b.setBehavior(stage3Behavior != null ? stage3Behavior.copy() : new LinearBullet(mapBounds, 4.0f));
        }
        float aim = MathUtils.atan2(targetY - destY, targetX - safeX);
        for (int i = -1; i <= 1; i++) {
            float a = aim + i * 14f * MathUtils.degreesToRadians;
            Bullet b = bm.spawnEnemyBullet(
                safeX, destY, MathUtils.cos(a) * 13.5f, MathUtils.sin(a) * 13.5f, 1
            );
            b.setVisualStyle(Bullet.VisualStyle.FIRE_STREAK);
            b.setBehavior(stage3Behavior != null ? stage3Behavior.copy() : new LinearBullet(mapBounds, 4.0f));
        }
    }

    public DragonCoreColumnMovement getStage3Movement() {
        return stage3Movement;
    }

    private void enterStage3FinisherLock(BulletManager bulletManager) {
        hp = 1;
        waitingForFinisher = true;
        cleanupOrbsAndTrackingBullets(bulletManager);
    }

    /**
     * Breaking support rocks/barrels during Stage 3 accelerates both the pattern timer
     * and the 30-second survival drain (never dropping below 1 HP finisher lock).
     */
    public void accelerateStage3Phase(float bonusSeconds) {
        if (currentStage == Stage.STAGE_3_BULLET_HELL_CORE && bonusSeconds > 0f) {
            stage3CycleTimer += bonusSeconds;
            if (!stage3Patterns.isEmpty()) {
                while (stage3CycleTimer >= stage3CycleDuration) {
                    stage3CycleTimer -= stage3CycleDuration;
                    stage3PatternIndex = (stage3PatternIndex + 1) % stage3Patterns.size();
                }
            }
            if (hp > 1) {
                float stage3Pool = Math.max(1.0f, maxHP * STAGE_3_HP_RATIO);
                float drainPerSec = Math.max(1.0f, (stage3Pool - 1.0f) / STAGE_3_SURVIVAL_DURATION);
                int bonusDrain = Math.max(1, Math.round(bonusSeconds * drainPerSec));
                hp = Math.max(1, hp - bonusDrain);
                if (hp <= 1) {
                    enterStage3FinisherLock(lastBulletManager);
                }
            }
        }
    }

    private void updateDeathSequence(float dt) {
        deathSequenceTimer += dt;
        stateTime += dt;
        hitFlashTimer = Math.max(0.1f, deathDissolveDuration - deathSequenceTimer);

        float progress = MathUtils.clamp(deathSequenceTimer / deathDissolveDuration, 0f, 1f);
        int targetDissolved = Math.min(segments.size(), (int) (progress * segments.size()));

        // Sequentially dissolve trailing segments from tail to head into glowing white/crystal bursts
        while (dissolvedSegmentCount < targetDissolved) {
            int segIdx = segments.size() - 1 - dissolvedSegmentCount;
            DragonSegment seg = segments.get(segIdx);
            if (seg.isActive()) {
                seg.setActive(false);
                EffectManager.getInstance().onBossSegmentDissolve(seg.getCenterX(), seg.getCenterY());
            }
            dissolvedSegmentCount++;
        }

        if (deathSequenceTimer >= deathDissolveDuration) {
            dying = false;
            deathSequenceComplete = true;
            GameEventBus.getInstance().publish(
                GameEventBus.GameEvent.BOSS_DEFEATED,
                new EffectManager.PointPayload(getHeadCenterX(), getHeadCenterY())
            );
            super.destroy();
        }
    }

    private void alignVerticalColumn(float centerX, float headCenterY) {
        alignVerticalColumn(centerX, headCenterY, false);
    }

    public void alignVerticalColumn(float centerX, float headCenterY, boolean emerging) {
        if (useSegmentedHitboxes) {
            stage3VerticalAlignCount++;
        }
        useSegmentedHitboxes = false;
        // Compact vertical spacing inside the cavern with a clear neck offset below the front head
        float maxSpan = Math.max(6.0f, mapBounds.height - 5.0f);
        int tailLinks = Math.max(0, segments.size() - 1);
        float verticalNeckGap = Math.min(Math.max(segmentSpacing, 1.15f), maxSpan * 0.35f);
        float effectiveSpacing = (tailLinks > 0)
            ? Math.min(segmentSpacing, Math.max(0.15f, maxSpan - verticalNeckGap) / tailLinks)
            : segmentSpacing;
        float totalTailDrop = segments.isEmpty() ? 0f : (verticalNeckGap + tailLinks * effectiveSpacing);
        float maxHeadY = mapBounds.y + mapBounds.height - 1.5f;
        float fullMinHeadY = Math.min(maxHeadY, mapBounds.y + 2.0f + totalTailDrop);
        float minHeadY = emerging ? Math.min(maxHeadY, mapBounds.y + 2.5f) : fullMinHeadY;
        float clampedHeadY = MathUtils.clamp(headCenterY, minHeadY, maxHeadY);
        setHeadCenter(centerX, clampedHeadY);

        for (int i = 0; i < segments.size(); i++) {
            DragonSegment seg = segments.get(i);
            float sy = clampedHeadY - verticalNeckGap - i * effectiveSpacing;
            seg.setCenter(centerX, sy);
            seg.setRotationDeg(270f);
        }

        float bottomY = Math.max(mapBounds.y + 1.5f, clampedHeadY - totalTailDrop - height * 0.5f);
        float topEdge = clampedHeadY + height * 0.5f;
        float colWidth = Math.max(width, 1.85f);
        coreColumnHitbox.set(centerX - colWidth * 0.5f, bottomY, colWidth, Math.max(height, topEdge - bottomY));
        broadPhaseBounds.set(coreColumnHitbox);
        hitboxCacheDirty = false;
    }

    /**
     * Terrain-dependent steering:
     * - Inside map bounds: low angular velocity (high turn-radius restriction), maintaining momentum toward boundary.
     * - Outside map bounds: high angular velocity, allowing sharp U-turns toward the player.
     */
    public void steerTerrainDependent(float targetX, float targetY, float speed, float dt) {
        float turnRate = isInsideMapBounds() ? insideTurnRateRad : outsideTurnRateRad;
        steerWithTurnRate(targetX, targetY, speed, turnRate, dt);
    }

    public void steerWithTurnRate(float targetX, float targetY, float speed, float maxTurnRateRad, float dt) {
        float hx = getHeadCenterX();
        float hy = getHeadCenterY();
        float desiredAngleRad = MathUtils.atan2(targetY - hy, targetX - hx);
        float diff = normalizeAngleRad(desiredAngleRad - currentHeadingRad);
        float maxStep = maxTurnRateRad * dt;
        float deltaAngle = MathUtils.clamp(diff, -maxStep, maxStep);
        currentHeadingRad = normalizeAngleRad(currentHeadingRad + deltaAngle);

        float nextX = hx + MathUtils.cos(currentHeadingRad) * speed * dt;
        float nextY = hy + MathUtils.sin(currentHeadingRad) * speed * dt;
        setHeadCenter(nextX, nextY);
    }

    private void recordHistoryAndSyncSegments() {
        float hx = getHeadCenterX();
        float hy = getHeadCenterY();
        float deg = currentHeadingRad * MathUtils.radiansToDegrees;

        if (historyCount == 0) {
            pushHistorySample(hx, hy, deg);
        } else {
            int lastIdx = historyPhysicalIndex(historyCount - 1);
            float lastX = historyX[lastIdx];
            float lastY = historyY[lastIdx];
            float lastDeg = historyDeg[lastIdx];
            float dist = (float) Math.hypot(hx - lastX, hy - lastY);
            if (dist > 0.10f) {
                int steps = Math.min(48, Math.max(2, (int) Math.ceil(dist / 0.10f)));
                float angleDelta = deg - lastDeg;
                while (angleDelta > 180f) angleDelta -= 360f;
                while (angleDelta < -180f) angleDelta += 360f;
                for (int i = 1; i <= steps; i++) {
                    float t = i / (float) steps;
                    pushHistorySample(
                        MathUtils.lerp(lastX, hx, t),
                        MathUtils.lerp(lastY, hy, t),
                        lastDeg + angleDelta * t
                    );
                }
            } else if (dist >= 0.015f) {
                pushHistorySample(hx, hy, deg);
            }
        }

        updateSegmentsFromHistory();
        trimHistoryBuffer();
    }

    private void updateSegmentsFromHistory() {
        if (historyCount < 2) {
            return;
        }
        float headNeckSpacing = getHeadNeckSpacing();
        for (int s = 0; s < segments.size(); s++) {
            float targetDist = headNeckSpacing + s * segmentSpacing;
            float accumulated = 0f;
            boolean placed = false;

            for (int i = historyCount - 1; i > 0; i--) {
                int idxA = historyPhysicalIndex(i);
                int idxB = historyPhysicalIndex(i - 1);
                float ax = historyX[idxA];
                float ay = historyY[idxA];
                float bx = historyX[idxB];
                float by = historyY[idxB];
                float segLen = (float) Math.hypot(bx - ax, by - ay);
                if (segLen <= 0.00001f) {
                    continue;
                }
                if (accumulated + segLen >= targetDist) {
                    float t = (targetDist - accumulated) / segLen;
                    float ix = MathUtils.lerp(ax, bx, t);
                    float iy = MathUtils.lerp(ay, by, t);
                    DragonSegment seg = segments.get(s);
                    seg.setCenter(ix, iy);
                    seg.setRotationDeg(historyDeg[idxA]);
                    placed = true;
                    break;
                }
                accumulated += segLen;
            }

            if (!placed) {
                int oldestIdx = historyPhysicalIndex(0);
                DragonSegment seg = segments.get(s);
                seg.setCenter(historyX[oldestIdx], historyY[oldestIdx]);
                seg.setRotationDeg(historyDeg[oldestIdx]);
            }
        }
        hitboxCacheDirty = true;
    }

    private void trimHistoryBuffer() {
        float maxDist = getHeadNeckSpacing() + (segments.size() + 10) * segmentSpacing;
        float accumulated = 0f;
        int keepFrom = 0;
        for (int i = historyCount - 1; i > 0; i--) {
            int idxA = historyPhysicalIndex(i);
            int idxB = historyPhysicalIndex(i - 1);
            accumulated += (float) Math.hypot(historyX[idxB] - historyX[idxA], historyY[idxB] - historyY[idxA]);
            if (accumulated >= maxDist) {
                keepFrom = i - 1;
                break;
            }
        }
        if (keepFrom > 0) {
            historyStart = (historyStart + keepFrom) % HISTORY_CAPACITY;
            historyCount -= keepFrom;
        }
    }

    private void updateSlimeHazards(float dt, PlayerController player) {
        boolean playerOverlappingAny = false;
        for (int i = slimeHazards.size() - 1; i >= 0; i--) {
            SlimeHazard hazard = slimeHazards.get(i);
            hazard.update(dt);
            if (!hazard.isActive()) {
                slimeHazards.remove(i);
                continue;
            }
            if (player != null && hazard.overlaps(player)) {
                hazard.applyTo(player);
                playerOverlappingAny = true;
            }
        }
        if (player != null && !playerOverlappingAny) {
            SlimeHazard.clearFrom(player);
        }
    }

    public Stage evaluateStageTransition() {
        Stage targetStage = stageForHp(hp);

        if (targetStage != currentStage) {
            onStageTransition(currentStage, targetStage);
            currentStage = targetStage;
        }
        return currentStage;
    }

    private Stage stageForHp(int hpValue) {
        float ratio = maxHP > 0 ? (hpValue / (float) maxHP) : 0f;
        if (ratio > STAGE_2_HP_RATIO) {
            return Stage.STAGE_1_BURROW_RUSH;
        } else if (ratio > STAGE_3_HP_RATIO) {
            return Stage.STAGE_2_SIDE_SWEEPS;
        }
        return Stage.STAGE_3_BULLET_HELL_CORE;
    }

    /**
     * Highest HP value that still maps to the given stage, i.e. the HP at the start of that stage.
     */
    public int checkpointHpForStage(Stage stage) {
        if (stage == null || stage == Stage.STAGE_1_BURROW_RUSH) {
            return maxHP;
        }
        float ratio = stage == Stage.STAGE_2_SIDE_SWEEPS ? STAGE_2_HP_RATIO : STAGE_3_HP_RATIO;
        int candidate = Math.min(maxHP, Math.max(1, Math.round(maxHP * ratio)));
        while (candidate > 1 && stageForHp(candidate) != stage) {
            candidate--;
        }
        return Math.max(1, candidate);
    }

    public int checkpointHpForStage(int stageNumber) {
        return checkpointHpForStage(Stage.fromNumber(stageNumber));
    }

    /**
     * Restarts the fight directly at the start of the given stage (1, 2 or 3) with that stage's starting
     * HP threshold, movement pattern, fresh hazards and (Stage 3) fresh shield pillars.
     * Used by the boss-arena checkpoint system so a retry never regresses to Stage 1.
     */
    public void startAtStage(int stageNumber) {
        Stage target = Stage.fromNumber(stageNumber);

        cleanupHazards(lastBulletManager, lastPlayer);
        for (ShieldPillar pillar : shieldPillars) {
            pillar.destroy();
        }
        shieldPillars.clear();
        lastActivePillarCount = 0;

        dying = false;
        deathSequenceComplete = false;
        deathSequenceTimer = 0f;
        dissolvedSegmentCount = 0;
        waitingForFinisher = false;
        hitFlashTimer = 0f;
        headFireAnimTimer = 0f;
        headAnimState = HeadAnimState.IDLE_CLOSED;
        headAnimTimer = 0f;
        shieldFlashTimer = 0f;
        shieldDeflectRippleTimer = 0f;
        shieldDeflectCooldown = 0f;
        telegraphing = false;
        transitionState = BossTransitionState.NONE;
        transitionPhaseTimer = 0f;
        mouthGrabLatched = false;
        barrierBreachPublished = false;
        hasBreachedWall = false;
        hasBreachedFloor = false;
        externalChamberTransitionBound = false;
        volcanicAwakened = (target == Stage.STAGE_3_BULLET_HELL_CORE);
        stage2TeleportCount = 0;
        lastTeleportDepartedOutOfView = true;
        lastTeleportArrivedOutOfView = true;
        stage3VerticalAlignCount = 0;
        lastVerticalAlignWasOutOfView = true;
        if (lastPlayer != null) {
            lastPlayer.setGrabbedByBoss(false);
        }
        stunTimer = 0f;
        volcanicParticleTimer = 0f;
        slimeDropTimer = 0f;
        stage1TrailBurstTimer = 0f;
        tierSweepTimer = 0f;
        for (DamageSource src : DamageSource.values()) {
            sourceCooldowns.put(src, 0f);
        }
        for (DragonSegment seg : segments) {
            seg.setActive(true);
        }
        this.active = true;
        hitboxCacheDirty = true;

        this.hp = checkpointHpForStage(target);
        resetStagePatterns();
        currentStage = target;
        beginStage(target, false);
        publishBossHudState();
    }

    private void resetStagePatterns() {
        if (stage1Pattern != null) stage1Pattern.reset();
        if (stage2Pattern != null) stage2Pattern.reset();
        for (IShootingPattern p : stage3Patterns) {
            p.reset();
        }
    }

    private void onStageTransition(Stage from, Stage to) {
        cleanupHazards(lastBulletManager, lastPlayer);
        telegraphing = false;
        headFireAnimTimer = 0f;
        headAnimState = HeadAnimState.IDLE_CLOSED;
        headAnimTimer = 0f;
        shieldFlashTimer = 0f;
        shieldDeflectRippleTimer = 0f;
        resetStagePatterns();
        if (from == Stage.STAGE_1_BURROW_RUSH && to == Stage.STAGE_2_SIDE_SWEEPS) {
            float centerX = mapBounds.x + mapBounds.width * 0.5f;
            int wallSide = (getHeadCenterX() < centerX) ? -1 : 1;
            transitionTargetLayout = BoxRoom.ArenaLayout.STAGE_2_CRYSTAL_CHAMBER;
            transitionTraverseDuration = 1.20f;
            transitionBreachX = wallSide < 0 ? mapBounds.x : (mapBounds.x + mapBounds.width);
            transitionBreachY = MathUtils.clamp(getHeadCenterY(), mapBounds.y + 6.0f, mapBounds.y + mapBounds.height - 6.0f);
            transitionReleaseX = centerX;
            transitionReleaseY = mapBounds.y + 8.5f;
            transitionDestBounds.set(mapBounds);
            externalChamberTransitionBound = false;
            transitionState = BossTransitionState.GRAB_LATCH;
            transitionPhaseTimer = 0f;
            mouthGrabLatched = false;
            barrierBreachPublished = false;
            hasBreachedWall = false;
            volcanicAwakened = false;
            useSegmentedHitboxes = true;
            if (lastPlayer != null) {
                lastPlayer.triggerInvulnerability(2.20f);
            }
        } else if (to == Stage.STAGE_3_BULLET_HELL_CORE) {
            float centerX = mapBounds.x + mapBounds.width * 0.5f;
            transitionTargetLayout = BoxRoom.ArenaLayout.STAGE_3_VOLCANIC_SANCTUM;
            transitionTraverseDuration = 1.30f;
            transitionBreachX = centerX;
            transitionBreachY = mapBounds.y;
            transitionReleaseX = mapBounds.x + mapBounds.width * 0.25f;
            transitionReleaseY = mapBounds.y + 7.5f;
            transitionDestBounds.set(mapBounds);
            externalChamberTransitionBound = false;
            transitionState = BossTransitionState.GRAB_LATCH;
            transitionPhaseTimer = 0f;
            mouthGrabLatched = false;
            barrierBreachPublished = false;
            hasBreachedFloor = false;
            volcanicAwakened = false;
            useSegmentedHitboxes = true;
            if (lastPlayer != null) {
                lastPlayer.setGrabbedByBoss(false);
                lastPlayer.triggerInvulnerability(2.35f);
            }
        }
        beginStage(to, true);
        if (transitionState != BossTransitionState.NONE) {
            GameEventBus.getInstance().publish(
                GameEventBus.GameEvent.BOSS_TRANSITION_BEGIN,
                transitionTargetLayout
            );
        }
    }

    private void beginStage(Stage to, boolean announce) {
        if (to == Stage.STAGE_2_SIDE_SWEEPS) {
            activeStageStrategy = stage2Strategy;
        } else if (to == Stage.STAGE_3_BULLET_HELL_CORE) {
            activeStageStrategy = stage3Strategy;
        } else {
            activeStageStrategy = stage1Strategy;
        }
        activeStageStrategy.reset();
        activeStageStrategy.onEnter(this, announce);
        publishBossHudState();
    }

    public void prepareStage1Entry() {
        stage1Movement.rerollSurge();
        setMovementPattern(stage1Movement);
        useSegmentedHitboxes = true;
        hitboxCacheDirty = true;
    }

    public void prepareStage2Entry(boolean announce) {
        stage2Movement.reset();
        setMovementPattern(stage2Movement);
        slimeDropTimer = 0f;
        orbSpawnTimer = STAGE_2_FIRST_ORB_DELAY;
        useSegmentedHitboxes = true;
        hitboxCacheDirty = true;
        if (announce) {
            GameEventBus.getInstance().publish(
                GameEventBus.GameEvent.BOSS_STAGE_CHANGED,
                new EffectManager.StageChangePayload(getHeadCenterX(), getHeadCenterY(), 2)
            );
        }
    }

    public void prepareStage3Entry(boolean announce) {
        stage3Movement.reset();
        setMovementPattern(stage3Movement);
        stage3CycleTimer = 0f;
        stage3PatternIndex = 0;
        stage3OrbSpawnTimer = STAGE_3_FIRST_ORB_DELAY;
        stage3OrbWaveCounter = 0;
        stage3HpAtEntry = Math.max(1f, hp);
        stage3DrainAccumulator = 0f;
        stage3VerticalAlignCount = 0;
        lastVerticalAlignWasOutOfView = true;
        waitingForFinisher = false;

        if (isInBossTransition()) {
            useSegmentedHitboxes = true;
            hitboxCacheDirty = true;
        } else {
            volcanicAwakened = true;
            lastVerticalAlignWasOutOfView = true;
            for (DragonSegment seg : segments) {
                seg.setActive(true);
            }
            float centerX = mapBounds.x + mapBounds.width * 0.5f;
            float topAirY = mapBounds.y + mapBounds.height - 2.0f;
            stage3Movement.snapAlignedAt(centerX);
            useSegmentedHitboxes = true;
            alignVerticalColumn(centerX, topAirY, false);
            spawnShieldPillars();
        }
        if (hp <= 1) {
            enterStage3FinisherLock(lastBulletManager);
        }
        if (announce) {
            GameEventBus.getInstance().publish(
                GameEventBus.GameEvent.BOSS_STAGE_CHANGED,
                new EffectManager.StageChangePayload(getHeadCenterX(), getHeadCenterY(), 3)
            );
            if (!isInBossTransition()) {
                GameEventBus.getInstance().publish(
                    GameEventBus.GameEvent.BOSS_VOLCANIC_AWAKENING,
                    new EffectManager.PointPayload(mapBounds.x + mapBounds.width * 0.5f, mapBounds.y + mapBounds.height * 0.5f)
                );
            }
        }
    }

    public void cleanupOrbsAndTrackingBullets(BulletManager bulletManager) {
        for (HomingOrb orb : homingOrbs) {
            if (orb.isActive()) {
                orb.despawnWithPop(false);
            } else {
                orb.destroy();
            }
        }
        homingOrbs.clear();

        BulletManager bm = bulletManager != null ? bulletManager : lastBulletManager;
        if (bm != null) {
            bm.clearTrackingBullets();
        }
    }

    public void cleanupHazards(BulletManager bulletManager, PlayerController player) {
        for (SlimeHazard hazard : slimeHazards) {
            hazard.destroy();
        }
        slimeHazards.clear();

        cleanupOrbsAndTrackingBullets(bulletManager);

        BulletManager bm = bulletManager != null ? bulletManager : lastBulletManager;
        if (bm != null) {
            bm.clearEnemyBullets();
        }
        if (player != null) {
            SlimeHazard.clearFrom(player);
        }
    }

    /**
     * Unified damage handler with short per-attack-source i-frames, full-body white hit-flash,
     * Stage 3 1 HP finisher lock (requires MELEE_SWING for the final blow), and death dissolve trigger.
     */
    public boolean takeDamage(
        int damage,
        DamageSource source,
        float hitX,
        float hitY,
        float dirX,
        float dirY
    ) {
        if (!active || !isAlive() || dying || damage <= 0 || isTransitionInvulnerable() || isStage3ExitingView()) {
            return false;
        }
        // Stage 3 barrier field: every incoming hit (swing, bomb, stalactite, bullet) is deflected
        // and the 1 HP melee finisher is blocked until all support pillars are destroyed.
        if (isShieldActive()) {
            deflectShieldHit(hitX, hitY);
            return false;
        }
        DamageSource effectiveSource = source != null ? source : DamageSource.GENERIC;
        if (sourceCooldowns.getOrDefault(effectiveSource, 0f) > 0f) {
            return false;
        }
        sourceCooldowns.put(effectiveSource, effectiveSource.cooldownSeconds);
        hitFlashTimer = 0.11f;

        GameEventBus.getInstance().publish(
            GameEventBus.GameEvent.BOSS_HIT,
            new EffectManager.BossHitPayload(hitX, hitY, dirX, dirY, damage, effectiveSource == DamageSource.MELEE_SWING)
        );

        return applyDamageInternal(damage, effectiveSource);
    }

    @Override
    public boolean takeDamage(int damage) {
        return takeDamage(damage, DamageSource.GENERIC, getHeadCenterX(), getHeadCenterY(), 0f, 1f);
    }

    private boolean applyDamageInternal(int damage, DamageSource source) {
        // Stage 3 1 HP Finisher Lock: only a melee swing can land the lethal blow
        if (currentStage == Stage.STAGE_3_BULLET_HELL_CORE
            && source != DamageSource.MELEE_SWING
            && hp - damage < 1) {
            int clampedDamage = Math.max(0, hp - 1);
            if (clampedDamage > 0) {
                super.takeDamage(clampedDamage);
            }
            enterStage3FinisherLock(lastBulletManager);
            return false;
        }

        // Lethal blow -> start dramatic white-particle death dissolve sequence
        if (hp - damage <= 0) {
            hp = 0;
            waitingForFinisher = false;
            beginDeathSequence();
            return true;
        }

        boolean defeated = super.takeDamage(damage);
        if (!defeated && isAlive()) {
            evaluateStageTransition();
            if (currentStage == Stage.STAGE_3_BULLET_HELL_CORE && hp <= 1) {
                enterStage3FinisherLock(lastBulletManager);
            }
        }
        publishBossHudState();
        return defeated;
    }

    private void beginDeathSequence() {
        dying = true;
        deathSequenceComplete = false;
        deathSequenceTimer = 0f;
        dissolvedSegmentCount = 0;
        headFireAnimTimer = 0f;
        headAnimState = HeadAnimState.IDLE_CLOSED;
        headAnimTimer = 0f;
        hitFlashTimer = deathDissolveDuration;
        active = true; // remain active while segments dissolve visually

        cleanupHazards(lastBulletManager, lastPlayer);
        if (lastPlayer != null) {
            lastPlayer.triggerInvulnerability(deathDissolveDuration + 1.0f);
        }
        GameEventBus.getInstance().publish(
            GameEventBus.GameEvent.BOSS_DEATH_STARTED,
            new EffectManager.PointPayload(getHeadCenterX(), getHeadCenterY())
        );
        publishBossHudState();
    }

    @Override
    public void destroy() {
        super.destroy();
        cleanupHazards(lastBulletManager, lastPlayer);
        for (ShieldPillar pillar : shieldPillars) {
            pillar.destroy();
        }
        for (DragonSegment seg : segments) {
            seg.destroy();
        }
        hitboxCacheDirty = true;
        publishBossHudState();
    }

    private void refreshHitboxCache() {
        if (!useSegmentedHitboxes) {
            broadPhaseBounds.set(coreColumnHitbox);
            hitboxCacheDirty = false;
            return;
        }
        cachedHitboxes.clear();
        Rectangle head = super.getCoreHitbox();
        cachedHitboxes.add(head);
        float minX = head.x;
        float minY = head.y;
        float maxX = head.x + head.width;
        float maxY = head.y + head.height;

        for (int i = 0; i < segments.size(); i++) {
            DragonSegment seg = segments.get(i);
            if (!seg.isActive()) continue;
            Rectangle sb = seg.getCoreHitbox();
            cachedHitboxes.add(sb);
            if (sb.x < minX) minX = sb.x;
            if (sb.y < minY) minY = sb.y;
            if (sb.x + sb.width > maxX) maxX = sb.x + sb.width;
            if (sb.y + sb.height > maxY) maxY = sb.y + sb.height;
        }
        broadPhaseBounds.set(minX, minY, maxX - minX, maxY - minY);
        hitboxCacheDirty = false;
    }

    /**
     * Returns the broad-phase enclosing AABB over FakeDragon's active head & all active segments
     * without allocating memory.
     */
    public Rectangle getBroadPhaseBounds() {
        if (hitboxCacheDirty) {
            refreshHitboxCache();
        }
        return broadPhaseBounds;
    }

    /**
     * Fast O(1) broad-phase AABB overlap pre-check to cull narrow 60-segment checks.
     */
    public boolean overlapsBroadPhase(Rectangle other) {
        if (!active || other == null) {
            return false;
        }
        if (hitboxCacheDirty) {
            refreshHitboxCache();
        }
        return broadPhaseBounds.overlaps(other);
    }

    @Override
    public Rectangle getCoreHitbox() {
        if (!useSegmentedHitboxes) {
            cachedCoreHitbox.set(coreColumnHitbox);
            return cachedCoreHitbox;
        }
        return super.getCoreHitbox();
    }

    /**
     * Returns a zero-allocation cached list of all active hitboxes for collision checks:
     * - Stages 1 & 2: head hitbox + all active segment hitboxes.
     * - Stage 3: single central vertical rectangle hitbox.
     */
    public List<Rectangle> getActiveHitboxes() {
        if (!active) {
            return Collections.emptyList();
        }
        if (!useSegmentedHitboxes) {
            return singleColumnHitboxView;
        }
        if (hitboxCacheDirty) {
            refreshHitboxCache();
        }
        return cachedHitboxesView;
    }

    @Override
    public void onCollision(Collidable other) {
        if (!active || dying || !isAlive() || isTransitionInvulnerable() || isStage3ExitingView()) {
            return;
        }
        if (other instanceof Player player) {
            if (player instanceof PlayerController pc && pc.isInvulnerable()) {
                return;
            }
            player.takeDamage(1);
        }
    }

    public void onSegmentCollision(DragonSegment segment, Player player) {
        if (player != null && active && !dying && isAlive() && !isTransitionInvulnerable() && !isStage3ExitingView()) {
            if (player instanceof PlayerController pc && pc.isInvulnerable()) {
                return;
            }
            player.takeDamage(1);
        }
    }

    public void render(SpriteBatch batch, Texture blockTexture) {
        if (!active || batch == null || blockTexture == null) {
            return;
        }
        prevBatchColor.set(batch.getColor());
        float telegraphPulse = telegraphing ? (0.5f + 0.5f * MathUtils.sin(stateTime * 28f)) : 0f;

        for (int i = 0, n = slimeHazards.size(); i < n; i++) {
            SlimeHazard hazard = slimeHazards.get(i);
            if (hazard.isActive()) {
                hazard.render(batch, blockTexture);
            }
        }

        for (HomingOrb orb : homingOrbs) {
            orb.render(batch, blockTexture);
        }

        if (currentStage == Stage.STAGE_2_SIDE_SWEEPS && stage2Movement.isAimTelegraphActive()) {
            renderStage2DartTelegraph(batch, blockTexture);
        } else if (currentStage == Stage.STAGE_3_BULLET_HELL_CORE && stage3Movement.isTelegraphing()) {
            renderBlinkRift(batch, blockTexture);
        }

        boolean volcanicForm = isVolcanicForm();
        float effectiveFlash = dying ? 1.0f : hitFlashTimer;
        AssetManager assets = AssetManager.getInstance();
        boolean hasBossSprites = assets.hasBossSprites();
        boolean isVerticalColumn = (currentStage == Stage.STAGE_3_BULLET_HELL_CORE && !useSegmentedHitboxes);

        Animation<TextureRegion> bodyAnim = null;
        Animation<TextureRegion> whiteBodyAnim = null;
        if (hasBossSprites) {
            String bodyKey = isVerticalColumn ? "boss_body_front" : "boss_body_side";
            bodyAnim = assets.getBossAnimation(bodyKey);
            whiteBodyAnim = assets.getBossAnimation(bodyKey + "_white");
        }

        int segCount = segments.size();
        float neckPivotX = isVerticalColumn ? getHeadCenterX() : getHeadNeckPivotX();
        float neckPivotY = isVerticalColumn ? getHeadCenterY() : getHeadNeckPivotY();
        for (int i = segCount - 1; i >= 0; i--) {
            DragonSegment seg = segments.get(i);
            if (bodyAnim != null) {
                float prevX = (i == 0) ? neckPivotX : segments.get(i - 1).getCenterX();
                float prevY = (i == 0) ? neckPivotY : segments.get(i - 1).getCenterY();
                float dx = prevX - seg.getCenterX();
                float dy = prevY - seg.getCenterY();
                float tangentDeg = (dx * dx + dy * dy > 0.0001f)
                    ? (MathUtils.atan2(dy, dx) * MathUtils.radiansToDegrees)
                    : seg.getRotationDeg();
                float segFrac = i / (float) Math.max(1, segCount - 1);
                float tailTaper = (segFrac > 0.72f)
                    ? MathUtils.lerp(1.0f, 0.55f, (segFrac - 0.72f) / 0.28f)
                    : 1.0f;
                float sampleTime = stateTime + i * 0.045f;
                TextureRegion bodyFrame = bodyAnim.getKeyFrame(sampleTime);
                TextureRegion whiteBodyFrame = (whiteBodyAnim != null) ? whiteBodyAnim.getKeyFrame(sampleTime) : null;
                seg.render(
                    batch,
                    blockTexture,
                    bodyFrame,
                    whiteBodyFrame,
                    tangentDeg,
                    isVerticalColumn,
                    effectiveFlash,
                    telegraphPulse,
                    volcanicForm,
                    tailTaper
                );
            } else {
                seg.render(batch, blockTexture, effectiveFlash, telegraphPulse, volcanicForm);
            }
        }

        // Eocaecilia head sprite (closed-mouth idle + triggerable/reversible fire-breathing)
        float headDeg = currentHeadingRad * MathUtils.radiansToDegrees;
        float magmaPulse = volcanicForm ? (0.5f + 0.5f * MathUtils.sin(stateTime * 11f)) : 0f;
        Animation<TextureRegion> headAnim = null;
        Animation<TextureRegion> whiteHeadAnim = null;
        float headSampleTime = 0f;
        if (hasBossSprites) {
            String headKey;
            if (isVerticalColumn) {
                switch (headAnimState) {
                    case FIRE_OPENING -> {
                        headKey = "boss_head_front_open";
                        headSampleTime = headAnimTimer;
                    }
                    case FIRE_SUSTAIN -> {
                        headKey = "boss_head_front_sustain";
                        headSampleTime = headAnimTimer;
                    }
                    case FIRE_CLOSING_REV -> {
                        headKey = "boss_head_front_reverse";
                        headSampleTime = headAnimTimer;
                    }
                    case IDLE_CLOSED -> {
                        headKey = "boss_head_front_idle";
                        headSampleTime = stateTime;
                    }
                    default -> {
                        headKey = "boss_head_front_idle";
                        headSampleTime = stateTime;
                    }
                }
            } else if (mouthGrabLatched) {
                headKey = "boss_head_open";
                headSampleTime = transitionPhaseTimer;
            } else {
                switch (headAnimState) {
                    case FIRE_OPENING -> {
                        headKey = "boss_head_fire";
                        headSampleTime = headAnimTimer;
                    }
                    case FIRE_SUSTAIN -> {
                        headKey = "boss_head_fire_sustain";
                        headSampleTime = headAnimTimer;
                    }
                    case FIRE_CLOSING_REV -> {
                        headKey = "boss_head_fire_reverse";
                        headSampleTime = headAnimTimer;
                    }
                    case IDLE_CLOSED -> {
                        headKey = "boss_head_idle";
                        headSampleTime = 0f;
                    }
                    default -> {
                        headKey = "boss_head_idle";
                        headSampleTime = 0f;
                    }
                }
            }
            headAnim = assets.getBossAnimation(headKey);
            whiteHeadAnim = assets.getBossAnimation(headKey + "_white");
        }

        if (headAnim != null) {
            TextureRegion headFrame = headAnim.getKeyFrame(headSampleTime);
            TextureRegion whiteHeadFrame = (whiteHeadAnim != null) ? whiteHeadAnim.getKeyFrame(headSampleTime) : null;
            float aspect = headFrame.getRegionWidth() / (float) Math.max(1, headFrame.getRegionHeight());
            float headDrawH = height * 1.62f;
            float headDrawW = headDrawH * aspect;
            float drawRot = isVerticalColumn ? 0f : computeLeftFacingSpriteRotationDeg(headDeg);
            float scaleY = isVerticalColumn ? 1f : (shouldFlipLeftFacingSpriteY(headDeg) ? -1f : 1f);
            float originXRatio = isVerticalColumn ? 0.5f : HEAD_PIVOT_ORIGIN_X_RATIO;
            float originYRatio = isVerticalColumn ? 0.5f : HEAD_PIVOT_ORIGIN_Y_RATIO;
            float pivotX = isVerticalColumn ? getHeadCenterX() : getHeadNeckPivotX();
            float pivotY = isVerticalColumn ? getHeadCenterY() : getHeadNeckPivotY();
            DragonSegment.drawTintedBossSprite(
                batch,
                headFrame,
                whiteHeadFrame,
                pivotX,
                pivotY,
                headDrawW,
                headDrawH,
                originXRatio,
                originYRatio,
                drawRot,
                scaleY,
                effectiveFlash,
                telegraphPulse,
                volcanicForm,
                magmaPulse
            );
        } else {
            if (effectiveFlash > 0f) {
                batch.setColor(Color.WHITE);
            } else if (volcanicForm) {
                batch.setColor(1.0f, 0.22f + 0.16f * magmaPulse, 0.10f, 1.0f);
            } else if (telegraphing) {
                batch.setColor(0.55f + 0.40f * telegraphPulse, 0.88f + 0.12f * telegraphPulse, 1.0f, 1.0f);
            } else {
                batch.setColor(color);
            }
            batch.draw(
                blockTexture,
                x, y,
                width * 0.5f, height * 0.5f,
                width, height,
                1.08f, 0.92f,
                headDeg,
                0, 0,
                blockTexture.getWidth(),
                blockTexture.getHeight(),
                false, false
            );

            // Glowing eye accent
            float cos = MathUtils.cos(currentHeadingRad);
            float sin = MathUtils.sin(currentHeadingRad);
            float eyeX = getHeadCenterX() + cos * (width * 0.24f);
            float eyeY = getHeadCenterY() + sin * (height * 0.24f);
            batch.setColor(effectiveFlash > 0f
                ? Color.WHITE
                : (volcanicForm
                    ? VOLCANIC_EYE_COLOR
                    : (telegraphing ? Color.YELLOW : NORMAL_EYE_COLOR)));
            batch.draw(blockTexture, eyeX - 0.14f, eyeY - 0.14f, 0.28f, 0.28f);
        }

        if (isShieldActive()) {
            renderShieldField(batch, blockTexture);
        }
        batch.setColor(prevBatchColor);
    }

    /**
     * Computes tight world-space bounds over the active head and active body segments
     * without heap allocations. Returns {@code null} if dimensions collapse below 0.25u.
     */
    public Rectangle computeVisibleBodyBounds() {
        if (!active || width < 0.25f || height < 0.25f) {
            return null;
        }
        float minX = x;
        float minY = y;
        float maxX = x + width;
        float maxY = y + height;
        for (int i = 0; i < segments.size(); i++) {
            DragonSegment seg = segments.get(i);
            if (!seg.isActive()) continue;
            float sx = seg.getX();
            float sy = seg.getY();
            if (sx < minX) minX = sx;
            if (sy < minY) minY = sy;
            if (sx + seg.getWidth() > maxX) maxX = sx + seg.getWidth();
            if (sy + seg.getHeight() > maxY) maxY = sy + seg.getHeight();
        }
        float bw = maxX - minX;
        float bh = maxY - minY;
        if (bw < 0.25f || bh < 0.25f) {
            return null;
        }
        return cachedVisibleBounds.set(minX, minY, bw, bh);
    }

    /**
     * Multi-layered arcane Stage 3 barrier anchored strictly to FakeDragon's active visible body bounds;
     * includes soft outer halo, Fresnel double-rim, diagonal energy lattice, rotating rune rings,
     * animated plasma conduits linked from each ShieldPillar's purple gem, progressive damage fractures,
     * and crisp impact deflect ripples (zero per-frame allocations).
     */
    private void renderShieldField(SpriteBatch batch, Texture tex) {
        Rectangle body = computeVisibleBodyBounds();
        if (body == null || body.width < 0.25f || body.height < 0.25f || !body.overlaps(mapBounds)) {
            return;
        }

        int total = Math.max(1, shieldPillars.size());
        int activePillars = getActiveShieldPillarCount();
        float strength = activePillars / (float) total;
        float pulse = 0.5f + 0.5f * MathUtils.sin(stateTime * 5.0f);
        float slowPulse = 0.5f + 0.5f * MathUtils.sin(stateTime * 2.1f);
        float flash = shieldFlashTimer > 0f ? MathUtils.clamp(shieldFlashTimer / 0.22f, 0f, 1f) : 0f;
        float rippleFrac = shieldDeflectRippleTimer > 0f
            ? (1.0f - MathUtils.clamp(shieldDeflectRippleTimer / SHIELD_DEFLECT_RIPPLE_DURATION, 0f, 1f))
            : -1f;

        float flick = MathUtils.sin(stateTime * 27.0f) * MathUtils.sin(stateTime * 43.0f + 1.1f);
        float stabilityMod = 1.0f;
        if (activePillars <= 2) {
            if (activePillars == 1 && flick > 0.45f) {
                stabilityMod = 0.42f;
            } else if (flick > 0.62f) {
                stabilityMod = 0.68f;
            }
        }
        float opacityScale = (0.48f + 0.52f * strength) * stabilityMod;

        float pad = 0.62f + 0.10f * pulse + 0.14f * flash;
        float fx = body.x - pad;
        float fy = Math.max(mapBounds.y, body.y - pad);
        float fTop = Math.min(mapBounds.y + mapBounds.height, body.y + body.height + pad);
        float fw = body.width + pad * 2f;
        float fh = fTop - fy;
        if (fh < 0.5f) {
            return;
        }
        float bCx = fx + fw * 0.5f;

        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);

        // 1. Soft additive outer glow halo (two expanded arcane shells)
        float outerHaloPad = 0.58f + 0.10f * slowPulse;
        float outerHy = Math.max(mapBounds.y, fy - outerHaloPad);
        float outerHTop = Math.min(mapBounds.y + mapBounds.height, fTop + outerHaloPad);
        batch.setColor(0.54f, 0.34f, 1.0f, (0.055f + 0.030f * slowPulse) * opacityScale + 0.09f * flash);
        batch.draw(tex, fx - outerHaloPad, outerHy, fw + outerHaloPad * 2f, Math.max(0.2f, outerHTop - outerHy));

        float innerHaloPad = 0.28f + 0.06f * pulse;
        float innerHy = Math.max(mapBounds.y, fy - innerHaloPad);
        float innerHTop = Math.min(mapBounds.y + mapBounds.height, fTop + innerHaloPad);
        batch.setColor(0.42f, 0.78f, 1.0f, (0.085f + 0.045f * pulse) * opacityScale + 0.14f * flash);
        batch.draw(tex, fx - innerHaloPad, innerHy, fw + innerHaloPad * 2f, Math.max(0.2f, innerHTop - innerHy));

        // 2. Translucent energy core fill + nested Fresnel inner edge sheen
        float coreAlpha = (0.09f + 0.05f * pulse) * opacityScale + 0.24f * flash;
        batch.setColor(0.26f, 0.72f, 1.0f, coreAlpha);
        batch.draw(tex, fx, fy, fw, fh);

        float fresnelSoftAlpha = (0.11f + 0.06f * pulse) * opacityScale + 0.18f * flash;
        float fresnelSoftW = Math.min(0.42f, fw * 0.24f);
        batch.setColor(0.56f, 0.88f, 1.0f, fresnelSoftAlpha);
        batch.draw(tex, fx, fy, fresnelSoftW, fh);
        batch.draw(tex, fx + fw - fresnelSoftW, fy, fresnelSoftW, fh);

        float fresnelBrightW = Math.min(0.16f, fw * 0.10f);
        batch.setColor(0.66f, 0.94f, 1.0f, (0.14f + 0.08f * pulse) * opacityScale + 0.24f * flash);
        batch.draw(tex, fx, fy, fresnelBrightW, fh);
        batch.draw(tex, fx + fw - fresnelBrightW, fy, fresnelBrightW, fh);
        batch.draw(tex, fx, fy, fw, fresnelBrightW);
        batch.draw(tex, fx, fy + fh - fresnelBrightW, fw, fresnelBrightW);

        // 3. Scrolling diagonal energy lattice scanlines & pulsing hexagonal rune rings
        float diagSpacing = 2.6f;
        float diagScroll = (stateTime * 2.8f) % diagSpacing;
        batch.setColor(0.68f, 0.92f, 1.0f, (0.085f + 0.055f * strength) * opacityScale + 0.16f * flash);
        for (float baseY = fy - fw - diagSpacing + diagScroll; baseY < fTop + diagSpacing; baseY += diagSpacing) {
            drawClippedBarrierLine(batch, tex, fx, fy, fx + fw, fTop, fx, baseY, fx + fw, baseY + fw, 0.045f);
        }
        batch.setColor(0.74f, 0.48f, 1.0f, (0.065f + 0.045f * strength) * opacityScale + 0.12f * flash);
        for (float baseY = fy - diagSpacing + diagScroll; baseY < fTop + fw + diagSpacing; baseY += diagSpacing) {
            drawClippedBarrierLine(batch, tex, fx, fy, fx + fw, fTop, fx, baseY, fx + fw, baseY - fw, 0.040f);
        }

        float runeRadius = Math.min(fw * 0.36f, 1.35f) * (0.94f + 0.08f * pulse);
        if (runeRadius >= 0.30f) {
            for (int r = 0; r < RUNE_FRACS.length; r++) {
                float ry = fy + fh * RUNE_FRACS[r];
                float rotDeg = stateTime * (r % 2 == 0 ? 28f : -22f) + r * 20f;
                if (r % 2 == 0) {
                    batch.setColor(0.64f, 0.94f, 1.0f, (0.16f + 0.10f * pulse) * opacityScale + 0.18f * flash);
                } else {
                    batch.setColor(0.78f, 0.48f, 1.0f, (0.14f + 0.10f * pulse) * opacityScale + 0.16f * flash);
                }
                drawPolygonRing(batch, tex, bCx, ry, runeRadius, 6, rotDeg, 0.048f);
            }
        }

        // 4. Crisp Fresnel double-rim outline + corner brackets
        float outerRimA = Math.min(0.95f, (0.58f + 0.20f * pulse) * opacityScale + 0.32f * flash);
        float outerThick = 0.09f;
        batch.setColor(0.76f, 0.96f, 1.0f, outerRimA);
        batch.draw(tex, fx, fy, outerThick, fh);
        batch.draw(tex, fx + fw - outerThick, fy, outerThick, fh);
        batch.draw(tex, fx, fy, fw, outerThick);
        batch.draw(tex, fx, fTop - outerThick, fw, outerThick);

        float bracketLen = Math.min(0.42f, Math.min(fw, fh) * 0.22f);
        float bracketThick = 0.12f;
        batch.setColor(0.94f, 0.99f, 1.0f, Math.min(1.0f, outerRimA + 0.14f));
        batch.draw(tex, fx, fTop - bracketThick, bracketLen, bracketThick);
        batch.draw(tex, fx, fTop - bracketLen, bracketThick, bracketLen);
        batch.draw(tex, fx + fw - bracketLen, fTop - bracketThick, bracketLen, bracketThick);
        batch.draw(tex, fx + fw - bracketThick, fTop - bracketLen, bracketThick, bracketLen);
        batch.draw(tex, fx, fy, bracketLen, bracketThick);
        batch.draw(tex, fx, fy, bracketThick, bracketLen);
        batch.draw(tex, fx + fw - bracketLen, fy, bracketLen, bracketThick);
        batch.draw(tex, fx + fw - bracketThick, fy, bracketThick, bracketLen);

        if (fw > 0.5f && fh > 0.5f) {
            float inset = 0.16f;
            float inThick = 0.045f;
            float inA = Math.min(0.85f, (0.34f + 0.16f * slowPulse) * opacityScale + 0.24f * flash);
            batch.setColor(0.78f, 0.56f, 1.0f, inA);
            batch.draw(tex, fx + inset, fy + inset, inThick, fh - inset * 2f);
            batch.draw(tex, fx + fw - inset - inThick, fy + inset, inThick, fh - inset * 2f);
            batch.draw(tex, fx + inset, fy + inset, fw - inset * 2f, inThick);
            batch.draw(tex, fx + inset, fTop - inset - inThick, fw - inset * 2f, inThick);
        }

        // 5. Animated Pillar Energy Conduits (hovering purple gem -> barrier rim)
        for (int i = 0, n = shieldPillars.size(); i < n; i++) {
            ShieldPillar p = shieldPillars.get(i);
            if (!p.isActive()) continue;
            float px = p.getGemCenterX();
            float py = p.getGemCenterY();
            float tx = (px < bCx) ? fx : (fx + fw);
            float ty = MathUtils.clamp(py + 0.6f, fy + 0.7f, Math.max(fy + 0.7f, fTop - 0.7f));
            float dx = tx - px;
            float dy = ty - py;
            float len = (float) Math.sqrt(dx * dx + dy * dy);
            if (len < 0.05f) continue;
            float perpX = -dy / len;
            float perpY = dx / len;

            // Outer soft violet aura beam
            batch.setColor(0.62f, 0.40f, 1.0f, (0.20f + 0.12f * pulse) * stabilityMod + 0.22f * flash);
            drawBeam(batch, tex, px, py, tx, ty, 0.24f);

            // 6-segment oscillating inner cyan-white plasma bolt
            int segs = 6;
            float prevPx = px;
            float prevPy = py;
            float wavePhase = -stateTime * 11.0f + px * 0.35f;
            batch.setColor(0.80f, 0.98f, 1.0f, (0.64f + 0.26f * pulse) * stabilityMod + 0.24f * flash);
            for (int s = 1; s <= segs; s++) {
                float t = s / (float) segs;
                float amp = (s < segs)
                    ? (0.16f * MathUtils.sin(t * MathUtils.PI) * MathUtils.sin(t * MathUtils.PI * 3.0f + wavePhase))
                    : 0f;
                float nx = px + dx * t + perpX * amp;
                float ny = py + dy * t + perpY * amp;
                drawBeam(batch, tex, prevPx, prevPy, nx, ny, 0.075f);
                prevPx = nx;
                prevPy = ny;
            }

            // 3 travelling pulse beads + rim junction flare node
            batch.setColor(0.96f, 0.90f, 1.0f, (0.78f + 0.20f * pulse) * stabilityMod + 0.18f * flash);
            for (int k = 0; k < 3; k++) {
                float bt = ((stateTime * 0.85f + k / 3.0f + Math.abs(px) * 0.07f) % 1.0f);
                float amp = 0.16f * MathUtils.sin(bt * MathUtils.PI) * MathUtils.sin(bt * MathUtils.PI * 3.0f + wavePhase);
                float bx = px + dx * bt + perpX * amp;
                float by = py + dy * bt + perpY * amp;
                drawDiamondNode(batch, tex, bx, by, 0.20f + 0.04f * pulse, 45f);
            }
            batch.setColor(0.86f, 0.96f, 1.0f, Math.min(1.0f, 0.72f * stabilityMod + 0.28f * flash));
            drawDiamondNode(batch, tex, tx, ty, 0.34f + 0.08f * pulse + 0.12f * flash, 45f + stateTime * 90f);
        }

        // 6. Progressive damage fracture / crack arcs & static pulses when <= 2 pillars left
        if (activePillars <= 2) {
            int arcCount = (activePillars == 1) ? 4 : 2;
            for (int a = 0; a < arcCount; a++) {
                float fracY = (a + 0.5f) / arcCount;
                float jitterY = 0.22f * MathUtils.sin(stateTime * (9.0f + a * 3.1f) + a * 1.9f);
                float ay0 = MathUtils.clamp(fy + fh * fracY + jitterY, fy + 0.2f, fTop - 0.2f);
                boolean fromLeft = (a % 2 == 0);
                float sx0 = fromLeft ? fx : (fx + fw);
                float dir = fromLeft ? 1f : -1f;
                float mx1 = fx + fw * (fromLeft ? 0.38f : 0.62f) + dir * 0.18f * MathUtils.sin(stateTime * 14f + a);
                float my1 = MathUtils.clamp(ay0 + 0.42f * MathUtils.cos(stateTime * 11f + a * 2.3f), fy + 0.2f, fTop - 0.2f);
                float mx2 = fx + fw * (fromLeft ? 0.74f : 0.26f);
                float my2 = MathUtils.clamp(my1 - 0.46f * MathUtils.sin(stateTime * 13f + a * 1.7f), fy + 0.2f, fTop - 0.2f);
                float arcAlpha = (activePillars == 1) ? (0.48f + 0.32f * pulse) : (0.30f + 0.24f * pulse);

                batch.setColor(0.72f, 0.44f, 1.0f, arcAlpha * 0.72f);
                drawBeam(batch, tex, sx0, ay0, mx1, my1, 0.11f);
                drawBeam(batch, tex, mx1, my1, mx2, my2, 0.10f);

                batch.setColor(0.96f, 0.99f, 1.0f, Math.min(1.0f, arcAlpha + 0.22f));
                drawBeam(batch, tex, sx0, ay0, mx1, my1, 0.042f);
                drawBeam(batch, tex, mx1, my1, mx2, my2, 0.038f);
            }
            if (activePillars == 1 && flick > 0.50f) {
                batch.setColor(0.92f, 0.98f, 1.0f, 0.42f);
                float staticY = fy + ((stateTime * 6.3f) % 1.0f) * fh;
                batch.draw(tex, fx, staticY, fw, 0.06f);
            }
        }

        // 7. Crisp expanding deflect ripple & rim impact flash
        if (rippleFrac >= 0f) {
            float fade = 1.0f - rippleFrac;
            float ix = (shieldDeflectX <= bCx) ? fx : (fx + fw);
            float iy = MathUtils.clamp(shieldDeflectY, fy + 0.15f, Math.max(fy + 0.15f, fTop - 0.15f));

            float innerR = 0.28f + rippleFrac * 1.45f;
            float outerR = 0.18f + rippleFrac * 2.05f;
            batch.setColor(0.95f, 0.99f, 1.0f, 0.88f * fade);
            drawPolygonRing(batch, tex, ix, iy, innerR, 6, rippleFrac * 35f, 0.09f * (1f - 0.45f * rippleFrac));
            batch.setColor(0.72f, 0.48f, 1.0f, 0.70f * fade);
            drawPolygonRing(batch, tex, ix, iy, outerR, 6, -rippleFrac * 25f, 0.055f * (1f - 0.35f * rippleFrac));

            float flareH = Math.min(fh, 1.2f + 1.0f * rippleFrac);
            float flareY = MathUtils.clamp(iy - flareH * 0.5f, fy, Math.max(fy, fTop - flareH));
            batch.setColor(1.0f, 1.0f, 1.0f, 0.85f * fade);
            batch.draw(tex, ix - 0.08f, flareY, 0.16f, flareH);
            drawDiamondNode(batch, tex, ix, iy, 0.42f * fade, 45f);
        }

        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
    }

    private static void drawClippedBarrierLine(
        SpriteBatch batch,
        Texture tex,
        float xMin,
        float yMin,
        float xMax,
        float yMax,
        float x1,
        float y1,
        float x2,
        float y2,
        float thickness
    ) {
        float dx = x2 - x1;
        float dy = y2 - y1;
        float t0 = 0f;
        float t1 = 1f;

        for (int edge = 0; edge < 4; edge++) {
            float p;
            float q;
            switch (edge) {
                case 0 -> { p = -dx; q = x1 - xMin; }
                case 1 -> { p = dx;  q = xMax - x1; }
                case 2 -> { p = -dy; q = y1 - yMin; }
                default -> { p = dy; q = yMax - y1; }
            }
            if (Math.abs(p) < 1e-6f) {
                if (q < 0f) return;
            } else {
                float r = q / p;
                if (p < 0f) {
                    if (r > t1) return;
                    if (r > t0) t0 = r;
                } else {
                    if (r < t0) return;
                    if (r < t1) t1 = r;
                }
            }
        }
        if (t0 < t1) {
            drawBeam(batch, tex, x1 + t0 * dx, y1 + t0 * dy, x1 + t1 * dx, y1 + t1 * dy, thickness);
        }
    }

    private static void drawPolygonRing(
        SpriteBatch batch,
        Texture tex,
        float cx,
        float cy,
        float radius,
        int sides,
        float rotDeg,
        float thickness
    ) {
        if (sides < 3 || radius <= 0.02f) return;
        float stepRad = MathUtils.PI2 / sides;
        float rotRad = rotDeg * MathUtils.degreesToRadians;
        float prevX = cx + MathUtils.cos(rotRad) * radius;
        float prevY = cy + MathUtils.sin(rotRad) * radius;
        for (int i = 1; i <= sides; i++) {
            float a = rotRad + i * stepRad;
            float nx = cx + MathUtils.cos(a) * radius;
            float ny = cy + MathUtils.sin(a) * radius;
            drawBeam(batch, tex, prevX, prevY, nx, ny, thickness);
            prevX = nx;
            prevY = ny;
        }
    }

    private static void drawDiamondNode(
        SpriteBatch batch,
        Texture tex,
        float cx,
        float cy,
        float size,
        float rotDeg
    ) {
        if (size <= 0.01f) return;
        batch.draw(
            tex,
            cx - size * 0.5f, cy - size * 0.5f,
            size * 0.5f, size * 0.5f,
            size, size,
            1f, 1f,
            rotDeg,
            0, 0,
            tex.getWidth(), tex.getHeight(),
            false, false
        );
    }

    /**
     * Spatial-rift telegraph: vertical rift beam where the column will land plus contracting
     * brackets and a pulsing core near the player's coordinates.
     */
    private void renderBlinkRift(SpriteBatch batch, Texture tex) {
        float progress = stage3Movement.getTelegraphProgress();
        float rx = stage3Movement.getDestX();
        float ry = stage3Movement.getDestY();
        float pulse = 0.5f + 0.5f * MathUtils.sin(stateTime * 30f);

        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);

        // Landing beam across the arena height
        float beamW = coreColumnHitbox.width * (0.55f + 0.45f * progress);
        batch.setColor(0.90f, 0.35f, 1.0f, 0.08f + 0.20f * progress);
        batch.draw(tex, rx - beamW * 0.5f, mapBounds.y, beamW, mapBounds.height);

        // Contracting corner brackets
        float radius = MathUtils.lerp(2.4f, 0.95f, progress);
        batch.setColor(1.0f, 0.62f + 0.3f * pulse, 1.0f, 0.55f + 0.4f * progress);
        drawContractingRiftBrackets(batch, tex, rx, ry, radius, 0.55f);

        // Rift core (rotated diamond)
        float core = 0.45f + 0.45f * progress;
        batch.setColor(1.0f, 0.88f, 1.0f, 0.65f + 0.30f * pulse);
        batch.draw(
            tex,
            rx - core * 0.5f, ry - core * 0.5f,
            core * 0.5f, core * 0.5f,
            core, core,
            1f, 1f,
            45f + stateTime * 240f,
            0, 0,
            tex.getWidth(), tex.getHeight(),
            false, false
        );

        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
    }

    /**
     * Stage 2 spatial-rift + aim-line telegraph: renders a fiery spatial rift at the peripheral
     * entry point alongside a sharp aiming beam slicing straight through the targeted coordinates.
     */
    private void renderStage2DartTelegraph(SpriteBatch batch, Texture tex) {
        float progress = stage2Movement.getTelegraphProgress();
        float rx = stage2Movement.getRiftX();
        float ry = stage2Movement.getRiftY();
        float dx = stage2Movement.getDartDirX();
        float dy = stage2Movement.getDartDirY();
        float tx = stage2Movement.getAimTargetX();
        float ty = stage2Movement.getAimTargetY();
        float pulse = 0.5f + 0.5f * MathUtils.sin(stateTime * 34f);

        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);

        // Full-span aim line across arena trajectory
        float lineLen = (float) Math.hypot(mapBounds.width, mapBounds.height) + 10f;
        float endX = rx + dx * lineLen;
        float endY = ry + dy * lineLen;
        float outerThickness = MathUtils.lerp(0.50f, 0.22f, progress);
        batch.setColor(0.38f, 0.72f + 0.20f * progress, 1.0f, 0.16f + 0.26f * progress);
        drawBeam(batch, tex, rx, ry, endX, endY, outerThickness);

        float coreThickness = MathUtils.lerp(0.08f, 0.16f, progress);
        boolean blitz = stage2Movement.isBlitzTelegraph();
        batch.setColor(
            blitz ? (0.72f + 0.25f * pulse) : 0.65f,
            0.88f + 0.12f * pulse,
            1.0f,
            0.48f + 0.45f * progress
        );
        drawBeam(batch, tex, rx, ry, endX, endY, coreThickness);

        // Locked target crosshair ring on the player's locked coordinates
        float retRadius = MathUtils.lerp(1.45f, 0.55f, progress);
        batch.setColor(0.65f, 0.92f, 1.0f, 0.40f + 0.45f * progress);
        drawBeam(batch, tex, tx - retRadius, ty, tx + retRadius, ty, 0.08f);
        drawBeam(batch, tex, tx, ty - retRadius, tx, ty + retRadius, 0.08f);

        // Spatial rift core & brackets at peripheral anchor edge
        float rRadius = MathUtils.lerp(1.9f, 0.85f, progress);
        batch.setColor(0.62f, 0.88f + 0.12f * pulse, 1.0f, 0.55f + 0.40f * progress);
        drawContractingRiftBrackets(batch, tex, rx, ry, rRadius, 0.45f);

        float coreSize = 0.55f + 0.45f * progress;
        batch.setColor(0.85f, 0.96f, 1.0f, 0.65f + 0.32f * pulse);
        batch.draw(
            tex,
            rx - coreSize * 0.5f, ry - coreSize * 0.5f,
            coreSize * 0.5f, coreSize * 0.5f,
            coreSize, coreSize,
            1f, 1f,
            45f - stateTime * 260f,
            0, 0,
            tex.getWidth(), tex.getHeight(),
            false, false
        );

        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
    }

    private static void drawContractingRiftBrackets(SpriteBatch batch, Texture tex, float cx, float cy, float radius, float bracket) {
        batch.draw(tex, cx - radius, cy + radius - 0.10f, bracket, 0.10f);
        batch.draw(tex, cx - radius, cy + radius - bracket, 0.10f, bracket);
        batch.draw(tex, cx + radius - bracket, cy + radius - 0.10f, bracket, 0.10f);
        batch.draw(tex, cx + radius - 0.10f, cy + radius - bracket, 0.10f, bracket);
        batch.draw(tex, cx - radius, cy - radius, bracket, 0.10f);
        batch.draw(tex, cx - radius, cy - radius, 0.10f, bracket);
        batch.draw(tex, cx + radius - bracket, cy - radius, bracket, 0.10f);
        batch.draw(tex, cx + radius - 0.10f, cy - radius, 0.10f, bracket);
    }

    private static void drawBeam(SpriteBatch batch, Texture tex, float x1, float y1, float x2, float y2, float thickness) {
        float dx = x2 - x1;
        float dy = y2 - y1;
        float len = (float) Math.sqrt(dx * dx + dy * dy);
        if (len < 0.01f) return;
        float angle = MathUtils.atan2(dy, dx) * MathUtils.radiansToDegrees;
        batch.draw(
            tex,
            x1, y1 - thickness * 0.5f,
            0f, thickness * 0.5f,
            len, thickness,
            1f, 1f,
            angle,
            0, 0,
            tex.getWidth(), tex.getHeight(),
            false, false
        );
    }

    @Override
    public void render(ShapeRenderer shapeRenderer) {
        if (!active || shapeRenderer == null) {
            return;
        }
        for (SlimeHazard hazard : slimeHazards) {
            hazard.render(shapeRenderer);
        }
        for (int i = segments.size() - 1; i >= 0; i--) {
            segments.get(i).render(shapeRenderer);
        }
        super.render(shapeRenderer);
    }

    @Override
    public void render(SpriteBatch batch) {
        if (!active || batch == null) {
            return;
        }
        for (SlimeHazard hazard : slimeHazards) {
            hazard.render(batch);
        }
        for (int i = segments.size() - 1; i >= 0; i--) {
            segments.get(i).render(batch);
        }
        super.render(batch);
    }

    public boolean isInsideMapBounds() {
        return mapBounds.contains(getHeadCenterX(), getHeadCenterY());
    }

    public float getHeadCenterX() {
        return x + width * 0.5f;
    }

    public float getHeadCenterY() {
        return y + height * 0.5f;
    }

    public void setHeadCenter(float cx, float cy) {
        this.x = cx - width * 0.5f;
        this.y = cy - height * 0.5f;
        hitboxCacheDirty = true;
    }

    private static float normalizeAngleRad(float angleRad) {
        while (angleRad > MathUtils.PI) angleRad -= MathUtils.PI2;
        while (angleRad < -MathUtils.PI) angleRad += MathUtils.PI2;
        return angleRad;
    }

    /**
     * Left-facing boss art sheets point their snout toward -X (180 deg) with the dorsal crest at +Y;
     * rotating by {@code travelAngleDeg - 180f} aligns the snout along any heading angle.
     */
    public static float computeLeftFacingSpriteRotationDeg(float travelAngleDeg) {
        return travelAngleDeg - 180.0f;
    }

    /**
     * Flips left-facing boss sprites vertically when heading rightward ({@code cosDeg > 0}) so the
     * head, jaws, and dorsal crest remain upright rather than inverted upside-down.
     */
    public static boolean shouldFlipLeftFacingSpriteY(float travelAngleDeg) {
        return MathUtils.cosDeg(travelAngleDeg) > 0.001f;
    }

    public Stage getCurrentStage() {
        return currentStage;
    }

    public List<DragonSegment> getSegments() {
        return Collections.unmodifiableList(segments);
    }

    public float getSegmentSpacing() {
        return segmentSpacing;
    }

    public float getHeadNeckSpacing() {
        return Math.max(segmentSpacing, HEAD_NECK_SPACING);
    }

    public float getHeadNeckPivotX() {
        float headDrawW = height * 1.62f;
        float neckShift = headDrawW * (HEAD_PIVOT_ORIGIN_X_RATIO - 0.5f);
        return getHeadCenterX() - MathUtils.cos(currentHeadingRad) * neckShift;
    }

    public float getHeadNeckPivotY() {
        float headDrawW = height * 1.62f;
        float neckShift = headDrawW * (HEAD_PIVOT_ORIGIN_X_RATIO - 0.5f);
        return getHeadCenterY() - MathUtils.sin(currentHeadingRad) * neckShift;
    }

    public float getSlimeDropInterval() {
        return slimeDropInterval;
    }

    public int getMaxActiveSlimes() {
        return STAGE_2_MAX_ACTIVE_SLIMES;
    }

    public List<SlimeHazard> getSlimeHazards() {
        return Collections.unmodifiableList(slimeHazards);
    }

    public List<HomingOrb> getHomingOrbs() {
        return Collections.unmodifiableList(homingOrbs);
    }

    public boolean isWaitingForFinisher() {
        return waitingForFinisher;
    }

    public boolean isDying() {
        return dying;
    }

    public boolean isDeathSequenceComplete() {
        return deathSequenceComplete;
    }

    public int getDissolvedSegmentCount() {
        return dissolvedSegmentCount;
    }

    public boolean isUsingSegmentedHitboxes() {
        return useSegmentedHitboxes;
    }

    public float getCurrentHeadingRad() {
        return currentHeadingRad;
    }

    public void setCurrentHeadingRad(float headingRad) {
        this.currentHeadingRad = normalizeAngleRad(headingRad);
    }

    public Rectangle getMapBounds() {
        return scratchReturnMapBounds.set(mapBounds);
    }

    public void setPlayerViewBounds(float x, float y, float width, float height) {
        this.playerViewBounds.set(x, y, Math.max(1f, width), Math.max(1f, height));
        this.hasExplicitPlayerViewBounds = true;
    }

    public void clearPlayerViewBounds() {
        this.hasExplicitPlayerViewBounds = false;
    }

    public Rectangle getEffectivePlayerViewBounds() {
        if (hasExplicitPlayerViewBounds) {
            return playerViewBounds;
        }
        return scratchEffectiveViewBounds.set(
            targetX - DEFAULT_PLAYER_VIEW_W * 0.5f,
            targetY - DEFAULT_PLAYER_VIEW_H * 0.5f + 1.5f,
            DEFAULT_PLAYER_VIEW_W,
            DEFAULT_PLAYER_VIEW_H
        );
    }

    public boolean isCompletelyOutOfPlayerView(float pad) {
        Rectangle body = computeVisibleBodyBounds();
        if (body == null) {
            return true;
        }
        Rectangle view = getEffectivePlayerViewBounds();
        scratchPaddedViewBounds.set(
            view.x - pad,
            view.y - pad,
            view.width + pad * 2.0f,
            view.height + pad * 2.0f
        );
        return !scratchPaddedViewBounds.overlaps(body);
    }

    public int getStage2TeleportCount() {
        return stage2TeleportCount;
    }

    public boolean wasLastTeleportDepartedOutOfView() {
        return lastTeleportDepartedOutOfView;
    }

    public boolean wasLastTeleportArrivedOutOfView() {
        return lastTeleportArrivedOutOfView;
    }

    public int getStage3VerticalAlignCount() {
        return stage3VerticalAlignCount;
    }

    public boolean wasLastVerticalAlignOutOfView() {
        return lastVerticalAlignWasOutOfView;
    }

    public int getStage3PatternIndex() {
        return stage3PatternIndex;
    }

    public void setStage3CycleDuration(float stage3CycleDuration) {
        this.stage3CycleDuration = Math.max(0.2f, stage3CycleDuration);
    }

    public float getTargetX() {
        return targetX;
    }

    public float getTargetY() {
        return targetY;
    }

    public float getOutsideTurnRateRad() {
        return outsideTurnRateRad;
    }

    public float getInsideTurnRateRad() {
        return insideTurnRateRad;
    }

    public float getHitFlashTimer() {
        return hitFlashTimer;
    }

    public boolean isTelegraphing() {
        return telegraphing;
    }

    public void setTelegraphing(boolean telegraphing) {
        this.telegraphing = telegraphing;
    }

    public boolean isVolcanicForm() {
        return currentStage == Stage.STAGE_3_BULLET_HELL_CORE
            && !dying
            && (transitionState == BossTransitionState.NONE || volcanicAwakened);
    }

    /**
     * Publishes updated boss telemetry to Observer HUD listeners via {@link GameEventBus.GameEvent#HUD_BOSS_UPDATED}
     * without heap allocations.
     */
    public void publishBossHudState() {
        boolean awake = active && isAlive();
        boolean shielded = awake && isShieldActive();
        bossHudPayload.bossAwake = awake;
        bossHudPayload.bossHp = awake ? hp : 0;
        bossHudPayload.bossMaxHp = awake ? maxHP : 1;
        bossHudPayload.bossName = name != null ? name : "Eocaecilia";
        bossHudPayload.bossShielded = shielded;
        bossHudPayload.remainingPillars = shielded ? getActiveShieldPillarCount() : 0;
        bossHudPayload.bossFinisherLocked = awake && waitingForFinisher && !shielded;
        bossHudPayload.showStageDividers = true;
        if (!awake) {
            bossHudPayload.bossBarColor.set(HUD_BAR_STAGE1);
        } else if (shielded) {
            bossHudPayload.bossBarColor.set(HUD_BAR_SHIELDED);
        } else if (currentStage == Stage.STAGE_2_SIDE_SWEEPS) {
            bossHudPayload.bossBarColor.set(HUD_BAR_STAGE2);
        } else if (currentStage == Stage.STAGE_3_BULLET_HELL_CORE) {
            bossHudPayload.bossBarColor.set(HUD_BAR_STAGE3);
        } else {
            bossHudPayload.bossBarColor.set(HUD_BAR_STAGE1);
        }
        GameEventBus.getInstance().publish(GameEventBus.GameEvent.HUD_BOSS_UPDATED, bossHudPayload);
    }

    public void applyStalactiteStun(float seconds) {
        stunTimer = 0f;
    }

    public boolean isStunned() {
        return stunTimer > 0f;
    }

    public float getStunTimer() {
        return stunTimer;
    }

    public BossTransitionState getTransitionState() {
        return transitionState;
    }

    public boolean isInBossTransition() {
        return transitionState != BossTransitionState.NONE;
    }

    public boolean hasBreachedWall() {
        return hasBreachedWall;
    }

    public boolean hasBreachedFloor() {
        return hasBreachedFloor;
    }

    public BoxRoom.ArenaLayout getTransitionTargetLayout() {
        return transitionTargetLayout;
    }

    public DragonDashSweepMovement getStage2Movement() {
        return stage2Movement;
    }

    public DragonBurrowMovement getStage1Movement() {
        return stage1Movement;
    }
}
