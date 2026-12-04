package com.Ruinfall.frontend.objects.enemies;

import com.Ruinfall.frontend.PlayerController;
import com.Ruinfall.frontend.core.ISolid;
import com.Ruinfall.frontend.objects.Collidable;
import com.Ruinfall.frontend.objects.Interactables.RegeneratingStalactite;
import com.Ruinfall.frontend.objects.Interactables.ShieldPillar;
import com.Ruinfall.frontend.objects.Interactables.Stalactite;
import com.Ruinfall.frontend.objects.Player;
import com.Ruinfall.frontend.objects.hazards.SlimeHazard;
import com.Ruinfall.frontend.objects.patterns.entityStrategy.DragonBurrowMovement;
import com.Ruinfall.frontend.objects.patterns.entityStrategy.DragonCoreColumnMovement;
import com.Ruinfall.frontend.objects.patterns.entityStrategy.DragonDashSweepMovement;
import com.Ruinfall.frontend.objects.patterns.entityStrategy.EntityMovementPattern;
import com.Ruinfall.frontend.objects.patterns.projectile.BubbleBullet;
import com.Ruinfall.frontend.objects.patterns.projectile.IBulletBehavior;
import com.Ruinfall.frontend.objects.patterns.projectile.IShootingPattern;
import com.Ruinfall.frontend.objects.patterns.projectile.LinearBullet;
import com.Ruinfall.frontend.objects.patterns.projectile.RadialBurst;
import com.Ruinfall.frontend.objects.patterns.projectile.SingleShot;
import com.Ruinfall.frontend.objects.patterns.projectile.SpiralStream;
import com.Ruinfall.frontend.objects.patterns.projectile.SpreadShot;
import com.Ruinfall.frontend.systems.BulletManager;
import com.Ruinfall.frontend.systems.GameEventBus;
import com.Ruinfall.frontend.visuals.EffectManager;
import com.Ruinfall.frontend.world.BoxRoom;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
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

    public enum TransitionState {
        NONE,
        WALL_BREACH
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

    private static final class HistorySample {
        final float x;
        final float y;
        final float headingDeg;

        HistorySample(float x, float y, float headingDeg) {
            this.x = x;
            this.y = y;
            this.headingDeg = headingDeg;
        }
    }

    public static final int DEFAULT_SEGMENT_COUNT = 60;
    public static final float DEFAULT_SEGMENT_SPACING = 0.62f;
    public static final float STAGE_3_SURVIVAL_DURATION = 30.0f;

    // HomingOrb turrets act as occasional pressure rather than constant spam
    public static final int STAGE_2_MAX_ORBS = 1;
    public static final float STAGE_2_ORB_SPAWN_INTERVAL = 11.0f;
    public static final float STAGE_2_FIRST_ORB_DELAY = 6.0f;
    public static final int STAGE_3_MAX_ORBS = 2;
    public static final float STAGE_3_ORB_SPAWN_INTERVAL = 9.0f;
    public static final float STAGE_3_FIRST_ORB_DELAY = 4.0f;

    // Stage thresholds (fraction of max HP) shared by stage evaluation and checkpoint HP
    private static final float STAGE_2_HP_RATIO = 0.66f;
    private static final float STAGE_3_HP_RATIO = 0.33f;
    private static final float PILLAR_BREAK_ACCEL_SECONDS = 2.0f;

    private final Rectangle mapBounds;
    private final List<DragonSegment> segments = new ArrayList<>();
    private final List<HistorySample> history = new ArrayList<>();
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

    // Hit-flash & Stage 2 telegraph state
    private float hitFlashTimer = 0f;
    private boolean telegraphing = false;

    // Stage movement strategies (EntityMovementPattern)
    private final DragonBurrowMovement stage1Movement = new DragonBurrowMovement();
    private final DragonDashSweepMovement stage2Movement = new DragonDashSweepMovement();
    private final DragonCoreColumnMovement stage3Movement = new DragonCoreColumnMovement();

    // Mucus drop, HomingOrb spawner & trailing burst state (Stages 1 & 2)
    private float slimeDropInterval = 0.48f;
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

    // Dramatic scripted transition state (Stage 1 -> Stage 2 Wall Breach)
    private TransitionState transitionState = TransitionState.NONE;
    private float transitionTimer = 0f;
    private int wallBreachSide = 1;
    private float wallBreachX = 0f;
    private float wallBreachY = 12f;
    private boolean wallBreachImpacted = false;
    private boolean hasBreachedWall = false;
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
    private final List<ShieldPillar> shieldPillars = new ArrayList<>();
    private Supplier<List<ShieldPillar>> shieldPillarSupplier;
    private int lastActivePillarCount = 0;
    private float shieldDeflectCooldown = 0f;
    private float shieldFlashTimer = 0f;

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
            float cx = getHeadCenterX() - (i + 1) * segmentSpacing;
            float cy = getHeadCenterY();
            Color segColor = (i % 2 == 0)
                ? new Color(0.48f, 0.16f, 0.26f, 1.0f)
                : new Color(0.36f, 0.13f, 0.22f, 1.0f);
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
    }

    private void initHistoryBuffer() {
        history.clear();
        float totalLen = (segments.size() + 10) * segmentSpacing;
        int steps = Math.max(128, (int) Math.ceil(totalLen / 0.04f));
        float stepDist = totalLen / steps;
        float hx = getHeadCenterX();
        float hy = getHeadCenterY();
        float deg = currentHeadingRad * MathUtils.radiansToDegrees;
        for (int i = steps; i >= 0; i--) {
            float sx = hx - MathUtils.cos(currentHeadingRad) * (i * stepDist);
            float sy = hy - MathUtils.sin(currentHeadingRad) * (i * stepDist);
            history.add(new HistorySample(sx, sy, deg));
        }
        updateSegmentsFromHistory();
    }

    private void initDefaultStrategies() {
        // Stage 1: faster cadence & aggressive ~1.4x linear bullet velocity
        this.stage1Pattern = new SpreadShot(0.85f, 15.0f, 1, 3, 38f);
        this.stage1Behavior = new LinearBullet(mapBounds, 4.0f);

        // Stage 2: spaced-out 3-bubble curtains along high-speed dash trails
        this.stage2Pattern = new SpreadShot(0.85f, 6.5f, 1, 3, 44f);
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

        if (transitionState == TransitionState.WALL_BREACH) {
            updateWallBreachTransition(dt);
            updateSlimeHazards(dt, player);
            return;
        }

        // Delegates movement to the active EntityMovementPattern strategy
        super.update(dt);

        switch (currentStage) {
            case STAGE_1_BURROW_RUSH:
                updateStage1Combat(dt, bulletManager);
                break;
            case STAGE_2_SIDE_SWEEPS:
                updateStage2Combat(dt, bulletManager);
                break;
            case STAGE_3_BULLET_HELL_CORE:
                updateStage3Combat(dt, bulletManager);
                break;
        }

        updateSlimeHazards(dt, player);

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

    private void tickCooldowns(float dt) {
        if (hitFlashTimer > 0f) {
            hitFlashTimer = Math.max(0f, hitFlashTimer - dt);
        }
        if (shieldDeflectCooldown > 0f) {
            shieldDeflectCooldown = Math.max(0f, shieldDeflectCooldown - dt);
        }
        if (shieldFlashTimer > 0f) {
            shieldFlashTimer = Math.max(0f, shieldFlashTimer - dt);
        }
        for (DamageSource src : DamageSource.values()) {
            float rem = sourceCooldowns.getOrDefault(src, 0f);
            if (rem > 0f) {
                sourceCooldowns.put(src, Math.max(0f, rem - dt));
            }
        }
    }

    private void updateStage1Combat(float dt, BulletManager bulletManager) {
        recordHistoryAndSyncSegments();

        if (isInsideMapBounds() && bulletManager != null) {
            if (stage1Pattern != null) {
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
                        com.Ruinfall.frontend.objects.bullets.Bullet b = bulletManager.spawnEnemyBullet(
                            sx, sy, MathUtils.cos(a) * speed, MathUtils.sin(a) * speed, 1
                        );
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

    private void fireTierSweepVolley(BulletManager bulletManager) {
        float[] tierHeights = {2.5f, 5.8f, 13.0f};
        float sweepY = tierHeights[tierSweepIndex % tierHeights.length];
        tierSweepIndex++;

        float hx = getHeadCenterX();
        float hy = getHeadCenterY();
        float dirX = (hx < mapBounds.x + mapBounds.width * 0.5f) ? 1f : -1f;
        float aimX = hx + dirX * 14.0f;
        float baseAngle = MathUtils.atan2(sweepY - hy, aimX - hx);
        float speed = 14.8f;
        for (int i = -1; i <= 1; i++) {
            float a = baseAngle + (i * 12.0f * MathUtils.degreesToRadians);
            com.Ruinfall.frontend.objects.bullets.Bullet b = bulletManager.spawnEnemyBullet(
                hx, hy, MathUtils.cos(a) * speed, MathUtils.sin(a) * speed, 1
            );
            b.setBehavior(stage1Behavior != null ? stage1Behavior.copy() : new LinearBullet(mapBounds, 4.0f));
        }
    }

    private void updateStage2Combat(float dt, BulletManager bulletManager) {
        recordHistoryAndSyncSegments();

        // 1. Fire sweeping BubbleBullet clusters during passes
        if (stage2Pattern != null && bulletManager != null && isInsideMapBounds()) {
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
        }

        // 2. Trailing segments drop gravity-driven SlimeHazard blobs that flatten into wide puddles
        float slimeStep = (stage2Movement.getPhase() == DragonDashSweepMovement.Phase.HYPER_DASH)
            ? dt * 1.55f
            : dt;
        slimeDropTimer += slimeStep;
        if (slimeDropTimer >= slimeDropInterval && !segments.isEmpty()) {
            slimeDropTimer = 0f;
            DragonSegment seg = segments.get(nextSlimeSegmentIndex % segments.size());
            nextSlimeSegmentIndex = (nextSlimeSegmentIndex + 1) % segments.size();
            float sx = seg.getCenterX();
            float sy = seg.getCenterY();
            if (mapBounds.contains(sx, sy)) {
                float slimeLifetime = Math.max(4.5f, (mapBounds.width / 18.0f) * 1.4f);
                SlimeHazard glob = new SlimeHazard(sx - 0.45f, sy - 0.35f, 0.90f, 0.70f, 0.45f, slimeLifetime);
                glob.setSolids(arenaSolids);
                slimeHazards.add(glob);
            }
        }

        // 2b. High-speed diagonal/straight darts shed flanking burst projectiles along their trajectory
        if (stage2Movement.getPhase() == DragonDashSweepMovement.Phase.HYPER_DASH
            && bulletManager != null && isInsideMapBounds()) {
            stage2DartBurstTimer += dt;
            if (stage2DartBurstTimer >= stage2DartBurstInterval) {
                stage2DartBurstTimer = 0f;
                float hx = getHeadCenterX();
                float hy = getHeadCenterY();
                float speed = 10.5f;
                for (int side = -1; side <= 1; side += 2) {
                    float angle = currentHeadingRad + side * (110f * MathUtils.degreesToRadians);
                    com.Ruinfall.frontend.objects.bullets.Bullet b = bulletManager.spawnEnemyBullet(
                        hx, hy, MathUtils.cos(angle) * speed, MathUtils.sin(angle) * speed, 1
                    );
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
        orbSpawnTimer -= dt;
        if (orbSpawnTimer <= 0f && homingOrbs.size() < maxActiveOrbs) {
            orbSpawnTimer = orbSpawnInterval;
            float ox = MathUtils.clamp(getHeadCenterX() + MathUtils.random(-8f, 8f), mapBounds.x + 6f, mapBounds.x + mapBounds.width - 6f);
            float oy = MathUtils.clamp(getHeadCenterY() + MathUtils.random(-2f, 3f), mapBounds.y + 5f, mapBounds.y + mapBounds.height - 6f);
            homingOrbs.add(new HomingOrb(ox, oy, mapBounds));
        }
    }

    /**
     * Called by {@link DragonDashSweepMovement} when spontaneously teleporting to a peripheral
     * arena anchor in Stage 2: resets segment history behind the rift so segments coil cleanly
     * along the dart vector and emits departure/arrival rift VFX.
     */
    public void onStage2TeleportToAnchor(float anchorX, float anchorY, float riftX, float riftY, float aimAngleRad) {
        float prevX = MathUtils.clamp(getHeadCenterX(), mapBounds.x, mapBounds.x + mapBounds.width);
        float prevY = MathUtils.clamp(getHeadCenterY(), mapBounds.y, mapBounds.y + mapBounds.height);
        GameEventBus.getInstance().publish(
            GameEventBus.GameEvent.BOSS_BLINK,
            new EffectManager.BlinkPayload(prevX, prevY, false)
        );

        setHeadCenter(anchorX, anchorY);
        this.currentHeadingRad = aimAngleRad;
        this.stage2DartBurstTimer = 0f;
        initHistoryBuffer();

        GameEventBus.getInstance().publish(
            GameEventBus.GameEvent.BOSS_BLINK,
            new EffectManager.BlinkPayload(riftX, riftY, true)
        );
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
        float startDeg = centerDeg - arcDeg * 0.5f;
        float stepDeg = count > 1 ? arcDeg / (count - 1) : 0f;
        for (int i = 0; i < count; i++) {
            float rad = (startDeg + i * stepDeg) * MathUtils.degreesToRadians;
            com.Ruinfall.frontend.objects.bullets.Bullet b = lastBulletManager.spawnEnemyBullet(
                ox, oy, MathUtils.cos(rad) * speed, MathUtils.sin(rad) * speed, 1
            );
            b.setBehavior(new LinearBullet(mapBounds, 1.8f));
        }
    }

    private void updateWallBreachTransition(float dt) {
        stateTime += dt;
        transitionTimer += dt;
        float surgeX = wallBreachImpacted
            ? (wallBreachX + wallBreachSide * 5.2f)
            : wallBreachX;
        float hx = getHeadCenterX();
        float hy = getHeadCenterY();
        float dx = surgeX - hx;
        float dy = wallBreachY - hy;
        float dist = (float) Math.hypot(dx, dy);
        float surgeSpeed = Math.max(58.0f, dist / 0.35f);
        steerWithTurnRate(surgeX, wallBreachY, surgeSpeed, 14.0f, dt);
        recordHistoryAndSyncSegments();

        boolean crossedWall = (wallBreachSide < 0 && getHeadCenterX() <= wallBreachX)
            || (wallBreachSide > 0 && getHeadCenterX() >= wallBreachX)
            || transitionTimer >= 0.45f;
        if (!wallBreachImpacted && crossedWall) {
            wallBreachImpacted = true;
            hasBreachedWall = true;
            GameEventBus.getInstance().publish(
                GameEventBus.GameEvent.BOSS_WALL_BREACH,
                new EffectManager.WallBreachPayload(wallBreachX, wallBreachY, wallBreachSide)
            );
        }

        if (wallBreachImpacted && transitionTimer >= 0.72f) {
            transitionState = TransitionState.NONE;
            stage2Movement.reset();
        }
    }

    private void updateStage3Combat(float dt, BulletManager bulletManager) {
        float centerX = stage3Movement.getColumnCenterX(mapBounds.x + mapBounds.width * 0.5f);
        alignVerticalColumn(centerX, getHeadCenterY());

        // Pillar destruction accelerates the survival timer; last pillar shatters the barrier field
        pollShieldPillars();

        // Continuous volcanic fire & ember emitters along molten head, articulated limbs & spine
        volcanicParticleTimer += dt;
        if (volcanicParticleTimer >= 0.048f) {
            volcanicParticleTimer = 0f;
            EffectManager fx = EffectManager.getInstance();
            fx.onVolcanicDragonTick(getHeadCenterX(), getHeadCenterY(), true);
            for (int i = 0; i < segments.size(); i++) {
                DragonSegment seg = segments.get(i);
                if (!seg.isActive()) continue;
                if (seg.hasLimbs() || (i % 5 == 0)) {
                    fx.onVolcanicDragonTick(seg.getCenterX(), seg.getCenterY(), seg.hasLimbs());
                }
            }
        }

        // 30-second survival auto-drain clamped at 1 HP (finisher lock)
        if (hp > 1) {
            float drainPerSec = Math.max(1.0f, (stage3HpAtEntry - 1.0f) / STAGE_3_SURVIVAL_DURATION);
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
            HomingOrb orb = new HomingOrb(ox, oy, mapBounds);
            orb.setFireTimer(0.85f + i * 0.35f);
            homingOrbs.add(orb);
        }
    }

    // ------------------------------------------------------------------ //
    //  Stage 3 shield pillars & barrier field
    // ------------------------------------------------------------------ //

    /**
     * Supplies the breakable pillar set (positioned by the arena builder) spawned at the start of Stage 3.
     * When no supplier is set, evenly spaced floor pillars are generated inside the map bounds.
     */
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
            list.add(new ShieldPillar(px, baseY));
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
    public boolean isShieldActive() {
        return currentStage == Stage.STAGE_3_BULLET_HELL_CORE && !dying && getActiveShieldPillarCount() > 0;
    }

    public boolean isInvulnerable() {
        return isShieldActive();
    }

    private void deflectShieldHit(float hitX, float hitY) {
        shieldFlashTimer = 0.18f;
        if (shieldDeflectCooldown <= 0f) {
            shieldDeflectCooldown = 0.10f;
            GameEventBus.getInstance().publish(
                GameEventBus.GameEvent.BOSS_SHIELD_DEFLECT,
                new EffectManager.PointPayload(hitX, hitY)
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
        // Radial burst from the rift point + aimed 3-way volley toward the player
        int ringCount = 12;
        float ringOffset = MathUtils.random(0f, MathUtils.PI2);
        float ringSpeed = 10.5f;
        for (int i = 0; i < ringCount; i++) {
            float a = ringOffset + (i * MathUtils.PI2 / ringCount);
            com.Ruinfall.frontend.objects.bullets.Bullet b = bm.spawnEnemyBullet(
                safeX, destY, MathUtils.cos(a) * ringSpeed, MathUtils.sin(a) * ringSpeed, 1
            );
            b.setBehavior(stage3Behavior != null ? stage3Behavior.copy() : new LinearBullet(mapBounds, 4.0f));
        }
        float aim = MathUtils.atan2(targetY - destY, targetX - safeX);
        for (int i = -1; i <= 1; i++) {
            float a = aim + i * 14f * MathUtils.degreesToRadians;
            com.Ruinfall.frontend.objects.bullets.Bullet b = bm.spawnEnemyBullet(
                safeX, destY, MathUtils.cos(a) * 13.5f, MathUtils.sin(a) * 13.5f, 1
            );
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
            if (hp > 1) {
                float drainPerSec = Math.max(1.0f, (stage3HpAtEntry - 1.0f) / STAGE_3_SURVIVAL_DURATION);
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
        useSegmentedHitboxes = false;
        // Compact vertical spacing inside the cavern so even 60+ segments stay accessible above the spawn plateau
        float maxSpan = Math.max(6.0f, mapBounds.height - 5.0f);
        float effectiveSpacing = Math.min(segmentSpacing, maxSpan / Math.max(1, segments.size()));
        float clampedHeadY = MathUtils.clamp(
            headCenterY,
            mapBounds.y + 2.0f + segments.size() * effectiveSpacing,
            mapBounds.y + mapBounds.height - 1.5f
        );
        setHeadCenter(centerX, clampedHeadY);

        for (int i = 0; i < segments.size(); i++) {
            DragonSegment seg = segments.get(i);
            float sy = clampedHeadY - (i + 1) * effectiveSpacing;
            seg.setCenter(centerX, sy);
            seg.setRotationDeg(270f);
        }

        float bottomY = Math.max(mapBounds.y + 1.5f, clampedHeadY - segments.size() * effectiveSpacing - height * 0.5f);
        float topEdge = clampedHeadY + height * 0.5f;
        float colWidth = Math.max(width, 1.85f);
        coreColumnHitbox.set(centerX - colWidth * 0.5f, bottomY, colWidth, topEdge - bottomY);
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

        if (history.isEmpty()) {
            history.add(new HistorySample(hx, hy, deg));
        } else {
            HistorySample last = history.get(history.size() - 1);
            float dist = (float) Math.hypot(hx - last.x, hy - last.y);
            if (dist > 0.10f) {
                // High-frequency sub-frame interpolation so segments never tear apart at lightning speed
                int steps = Math.min(48, Math.max(2, (int) Math.ceil(dist / 0.10f)));
                float angleDelta = deg - last.headingDeg;
                while (angleDelta > 180f) angleDelta -= 360f;
                while (angleDelta < -180f) angleDelta += 360f;
                for (int i = 1; i <= steps; i++) {
                    float t = i / (float) steps;
                    history.add(new HistorySample(
                        MathUtils.lerp(last.x, hx, t),
                        MathUtils.lerp(last.y, hy, t),
                        last.headingDeg + angleDelta * t
                    ));
                }
            } else if (dist >= 0.015f) {
                history.add(new HistorySample(hx, hy, deg));
            }
        }

        updateSegmentsFromHistory();
        trimHistoryBuffer();
    }

    private void updateSegmentsFromHistory() {
        if (history.size() < 2) {
            return;
        }
        for (int s = 0; s < segments.size(); s++) {
            float targetDist = (s + 1) * segmentSpacing;
            float accumulated = 0f;
            boolean placed = false;

            for (int i = history.size() - 1; i > 0; i--) {
                HistorySample a = history.get(i);
                HistorySample b = history.get(i - 1);
                float segLen = (float) Math.hypot(b.x - a.x, b.y - a.y);
                if (segLen <= 0.00001f) {
                    continue;
                }
                if (accumulated + segLen >= targetDist) {
                    float t = (targetDist - accumulated) / segLen;
                    float ix = MathUtils.lerp(a.x, b.x, t);
                    float iy = MathUtils.lerp(a.y, b.y, t);
                    segments.get(s).setCenter(ix, iy);
                    segments.get(s).setRotationDeg(a.headingDeg);
                    placed = true;
                    break;
                }
                accumulated += segLen;
            }

            if (!placed) {
                HistorySample oldest = history.get(0);
                segments.get(s).setCenter(oldest.x, oldest.y);
                segments.get(s).setRotationDeg(oldest.headingDeg);
            }
        }
    }

    private void trimHistoryBuffer() {
        float maxDist = (segments.size() + 10) * segmentSpacing;
        float accumulated = 0f;
        int keepFrom = 0;
        for (int i = history.size() - 1; i > 0; i--) {
            HistorySample a = history.get(i);
            HistorySample b = history.get(i - 1);
            accumulated += (float) Math.hypot(b.x - a.x, b.y - a.y);
            if (accumulated >= maxDist) {
                keepFrom = i - 1;
                break;
            }
        }
        if (keepFrom > 0) {
            history.subList(0, keepFrom).clear();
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
        int candidate = Math.min(maxHP, (int) Math.floor(maxHP * ratio) + 1);
        while (candidate > 1 && stageForHp(candidate) != stage) {
            candidate--;
        }
        return Math.max(1, candidate);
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
        shieldFlashTimer = 0f;
        shieldDeflectCooldown = 0f;
        telegraphing = false;
        transitionState = TransitionState.NONE;
        transitionTimer = 0f;
        wallBreachImpacted = false;
        hasBreachedWall = false;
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

        this.hp = checkpointHpForStage(target);
        resetStagePatterns();
        currentStage = target;
        beginStage(target, false);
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
        resetStagePatterns();
        if (from == Stage.STAGE_1_BURROW_RUSH && to == Stage.STAGE_2_SIDE_SWEEPS) {
            float centerX = mapBounds.x + mapBounds.width * 0.5f;
            wallBreachSide = (getHeadCenterX() < centerX) ? -1 : 1;
            wallBreachX = wallBreachSide < 0 ? mapBounds.x : (mapBounds.x + mapBounds.width);
            wallBreachY = MathUtils.clamp(getHeadCenterY(), mapBounds.y + 6.0f, mapBounds.y + mapBounds.height - 6.0f);
            transitionState = TransitionState.WALL_BREACH;
            transitionTimer = 0f;
            wallBreachImpacted = false;
        }
        beginStage(to, true);
    }

    private void beginStage(Stage to, boolean announce) {
        if (to == Stage.STAGE_2_SIDE_SWEEPS) {
            stage2Movement.reset();
            setMovementPattern(stage2Movement);
            slimeDropTimer = 0f;
            orbSpawnTimer = STAGE_2_FIRST_ORB_DELAY - 1.0f;
            useSegmentedHitboxes = true;
            if (announce) {
                GameEventBus.getInstance().publish(
                    GameEventBus.GameEvent.BOSS_STAGE_CHANGED,
                    new EffectManager.StageChangePayload(getHeadCenterX(), getHeadCenterY(), 2)
                );
            }
        } else if (to == Stage.STAGE_3_BULLET_HELL_CORE) {
            transitionState = TransitionState.NONE;
            stage3Movement.reset();
            setMovementPattern(stage3Movement);
            stage3CycleTimer = 0f;
            stage3PatternIndex = 0;
            stage3OrbSpawnTimer = STAGE_3_FIRST_ORB_DELAY;
            stage3OrbWaveCounter = 0;
            stage3HpAtEntry = Math.max(1f, hp);
            stage3DrainAccumulator = 0f;
            waitingForFinisher = false;
            useSegmentedHitboxes = false;
            for (DragonSegment seg : segments) {
                seg.setActive(true);
            }
            float centerX = mapBounds.x + mapBounds.width * 0.5f;
            float topAirY = mapBounds.y + mapBounds.height - 2.0f;
            stage3Movement.snapAlignedAt(centerX);
            alignVerticalColumn(centerX, topAirY);
            spawnShieldPillars();
            if (hp <= 1) {
                enterStage3FinisherLock(lastBulletManager);
            }
            if (announce) {
                GameEventBus.getInstance().publish(
                    GameEventBus.GameEvent.BOSS_STAGE_CHANGED,
                    new EffectManager.StageChangePayload(getHeadCenterX(), getHeadCenterY(), 3)
                );
                GameEventBus.getInstance().publish(
                    GameEventBus.GameEvent.BOSS_VOLCANIC_AWAKENING,
                    new EffectManager.PointPayload(centerX, mapBounds.y + mapBounds.height * 0.5f)
                );
            }
        } else {
            stage1Movement.rerollSurge();
            setMovementPattern(stage1Movement);
            useSegmentedHitboxes = true;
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
        if (!active || !isAlive() || dying || damage <= 0) {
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
        return defeated;
    }

    private void beginDeathSequence() {
        dying = true;
        deathSequenceComplete = false;
        deathSequenceTimer = 0f;
        dissolvedSegmentCount = 0;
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
    }

    @Override
    public Rectangle getCoreHitbox() {
        if (!useSegmentedHitboxes) {
            return new Rectangle(coreColumnHitbox);
        }
        return super.getCoreHitbox();
    }

    /**
     * Returns all active hitboxes for collision checks:
     * - Stages 1 & 2: head hitbox + all segment hitboxes.
     * - Stage 3: single central vertical rectangle hitbox.
     */
    public List<Rectangle> getActiveHitboxes() {
        if (!active) {
            return Collections.emptyList();
        }
        if (!useSegmentedHitboxes) {
            return Collections.singletonList(new Rectangle(coreColumnHitbox));
        }
        List<Rectangle> boxes = new ArrayList<>(segments.size() + 1);
        boxes.add(super.getCoreHitbox());
        for (DragonSegment seg : segments) {
            if (seg.isActive()) {
                boxes.add(seg.getCoreHitbox());
            }
        }
        return boxes;
    }

    @Override
    public void onCollision(Collidable other) {
        if (!active || dying || !isAlive()) {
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
        if (player != null && active && !dying && isAlive()) {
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
        Color prev = batch.getColor();
        float telegraphPulse = telegraphing ? (0.5f + 0.5f * MathUtils.sin(stateTime * 28f)) : 0f;

        for (SlimeHazard hazard : slimeHazards) {
            if (hazard.isActive()) {
                batch.setColor(hazard.getColor());
                batch.draw(blockTexture, hazard.getX(), hazard.getY(), hazard.getWidth(), hazard.getHeight());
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
        for (int i = segments.size() - 1; i >= 0; i--) {
            segments.get(i).render(batch, blockTexture, effectiveFlash, telegraphPulse, volcanicForm);
        }

        // Eocaecilia head with crest & eye accents (molten crimson-red in Stage 3 Volcanic Form)
        float headDeg = currentHeadingRad * MathUtils.radiansToDegrees;
        float magmaPulse = volcanicForm ? (0.5f + 0.5f * MathUtils.sin(stateTime * 11f)) : 0f;
        if (hitFlashTimer > 0f) {
            batch.setColor(Color.WHITE);
        } else if (volcanicForm) {
            batch.setColor(1.0f, 0.22f + 0.16f * magmaPulse, 0.10f, 1.0f);
        } else if (telegraphing) {
            boolean blitz = stage2Movement.isBlitzTelegraph();
            batch.setColor(1.0f, blitz ? (0.36f + 0.45f * telegraphPulse) : (0.55f + 0.35f * telegraphPulse), blitz ? 0.12f : 0.20f, 1.0f);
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
        batch.setColor(hitFlashTimer > 0f
            ? Color.WHITE
            : (volcanicForm
                ? new Color(1.0f, 0.95f, 0.72f, 1f)
                : (telegraphing ? Color.YELLOW : new Color(1.0f, 0.88f, 0.35f, 1f))));
        batch.draw(blockTexture, eyeX - 0.14f, eyeY - 0.14f, 0.28f, 0.28f);

        if (isShieldActive()) {
            renderShieldField(batch, blockTexture);
        }
        batch.setColor(prev);
    }

    /**
     * Computes tight world-space bounds over the active head and active body segments.
     * Returns {@code null} if no visible body exists or if dimensions collapse below 0.25u.
     */
    public Rectangle computeVisibleBodyBounds() {
        if (!active || width < 0.25f || height < 0.25f) {
            return null;
        }
        float minX = x;
        float minY = y;
        float maxX = x + width;
        float maxY = y + height;
        for (DragonSegment seg : segments) {
            if (!seg.isActive()) continue;
            minX = Math.min(minX, seg.getX());
            minY = Math.min(minY, seg.getY());
            maxX = Math.max(maxX, seg.getX() + seg.getWidth());
            maxY = Math.max(maxY, seg.getY() + seg.getHeight());
        }
        float bw = maxX - minX;
        float bh = maxY - minY;
        if (bw < 0.25f || bh < 0.25f) {
            return null;
        }
        return new Rectangle(minX, minY, bw, bh);
    }

    /**
     * Translucent glowing barrier anchored strictly to FakeDragon's active visible body bounds;
     * weakens as pillars fall and flares when a hit is deflected. Skipped if body bounds are
     * missing, collapsed, or outside arena bounds so the shield can never render squished flat.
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
        float flash = shieldFlashTimer > 0f ? (shieldFlashTimer / 0.18f) : 0f;

        float pad = 0.55f + 0.12f * pulse;
        float fx = body.x - pad;
        float fy = body.y - pad;
        float fw = body.width + pad * 2f;
        float fh = body.height + pad * 2f;
        float baseAlpha = (0.12f + 0.10f * pulse) * (0.40f + 0.60f * strength) + 0.30f * flash;

        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);

        // Energy tethers (pillar -> barrier center)
        float cx = body.x + body.width * 0.5f;
        for (ShieldPillar p : shieldPillars) {
            if (!p.isActive()) continue;
            float px = p.getCenterX();
            float py = p.getY() + p.getHeight();
            float ty = MathUtils.clamp(py + 1.0f, body.y, body.y + body.height);
            batch.setColor(0.55f, 0.90f, 1.0f, 0.16f + 0.14f * pulse + 0.25f * flash);
            drawBeam(batch, tex, px, py, cx, ty, 0.07f);
        }

        // Field body + bright edge rails
        batch.setColor(0.45f, 0.82f, 1.0f, baseAlpha);
        batch.draw(tex, fx, fy, fw, fh);
        batch.setColor(0.78f, 0.95f, 1.0f, Math.min(0.9f, baseAlpha * 2.4f));
        batch.draw(tex, fx, fy, 0.10f, fh);
        batch.draw(tex, fx + fw - 0.10f, fy, 0.10f, fh);

        // Scrolling energy bands
        int bands = 7;
        float bandSpacing = fh / bands;
        float scroll = (stateTime * 3.5f) % bandSpacing;
        batch.setColor(0.70f, 0.94f, 1.0f, (0.10f + 0.14f * strength) + 0.2f * flash);
        for (int i = 0; i < bands; i++) {
            float by = fy + i * bandSpacing + scroll;
            if (by < fy + fh - 0.1f) {
                batch.draw(tex, fx, by, fw, 0.08f);
            }
        }

        // Flicker cracks when only a few pillars remain
        if (strength < 0.67f) {
            batch.setColor(1.0f, 1.0f, 1.0f, 0.25f + 0.25f * pulse);
            float crackY = fy + ((stateTime * 7.0f) % 1f) * fh;
            batch.draw(tex, fx, crackY, fw, 0.05f);
        }

        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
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
        batch.setColor(1.0f, 0.28f + 0.20f * progress, 0.16f, 0.16f + 0.26f * progress);
        drawBeam(batch, tex, rx, ry, endX, endY, outerThickness);

        float coreThickness = MathUtils.lerp(0.08f, 0.16f, progress);
        boolean blitz = stage2Movement.isBlitzTelegraph();
        batch.setColor(
            1.0f,
            blitz ? (0.45f + 0.50f * pulse) : (0.82f + 0.16f * pulse),
            blitz ? (0.16f + 0.35f * progress) : (0.36f + 0.50f * progress),
            0.48f + 0.45f * progress
        );
        drawBeam(batch, tex, rx, ry, endX, endY, coreThickness);

        // Locked target crosshair ring on the player's locked coordinates
        float retRadius = MathUtils.lerp(1.45f, 0.55f, progress);
        batch.setColor(1.0f, 0.65f, 0.25f, 0.40f + 0.45f * progress);
        drawBeam(batch, tex, tx - retRadius, ty, tx + retRadius, ty, 0.08f);
        drawBeam(batch, tex, tx, ty - retRadius, tx, ty + retRadius, 0.08f);

        // Spatial rift core & brackets at peripheral anchor edge
        float rRadius = MathUtils.lerp(1.9f, 0.85f, progress);
        batch.setColor(1.0f, 0.55f + 0.35f * pulse, 0.32f, 0.55f + 0.40f * progress);
        drawContractingRiftBrackets(batch, tex, rx, ry, rRadius, 0.45f);

        float coreSize = 0.55f + 0.45f * progress;
        batch.setColor(1.0f, 0.90f, 0.55f, 0.65f + 0.32f * pulse);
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
    }

    private static float normalizeAngleRad(float angleRad) {
        while (angleRad > MathUtils.PI) angleRad -= MathUtils.PI2;
        while (angleRad < -MathUtils.PI) angleRad += MathUtils.PI2;
        return angleRad;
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
        return new Rectangle(mapBounds);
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
        return currentStage == Stage.STAGE_3_BULLET_HELL_CORE && !dying;
    }

    public void applyStalactiteStun(float seconds) {
        if (!active || dying || !isAlive() || seconds <= 0f) {
            return;
        }
        stunTimer = Math.max(stunTimer, seconds);
    }

    public boolean isStunned() {
        return stunTimer > 0f;
    }

    public float getStunTimer() {
        return stunTimer;
    }

    public TransitionState getTransitionState() {
        return transitionState;
    }

    public boolean hasBreachedWall() {
        return hasBreachedWall;
    }

    public DragonDashSweepMovement getStage2Movement() {
        return stage2Movement;
    }

    public DragonBurrowMovement getStage1Movement() {
        return stage1Movement;
    }
}
