package com.Ruinfall.frontend.objects.enemies;

import com.Ruinfall.frontend.PlayerController;
import com.Ruinfall.frontend.core.ISolid;
import com.Ruinfall.frontend.objects.Collidable;
import com.Ruinfall.frontend.objects.Interactables.RegeneratingStalactite;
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
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;

/**
 * Fake Dragon (Eocaecilia) — 3-stage elongated, legged boss inheriting from {@link Boss}.
 * Uses {@link EntityMovementPattern} strategies per stage, {@link BulletManager} pooling,
 * unified multi-segment hurtboxes with per-attack-source i-frames, and Stage 2 hyper-dash sweeps.
 */
public class FakeDragon extends Boss {
    public enum Stage {
        STAGE_1_BURROW_RUSH,
        STAGE_2_SIDE_SWEEPS,
        STAGE_3_BULLET_HELL_CORE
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
    private float orbSpawnTimer = 1.5f;
    private final float orbSpawnInterval = 4.2f;
    private final int maxActiveOrbs = 3;
    private float stage1TrailBurstTimer = 0f;
    private final float stage1TrailBurstInterval = 1.55f;
    private float tierSweepTimer = 0f;
    private final float tierSweepInterval = 2.15f;
    private int tierSweepIndex = 0;

    // Stage 3 core column, 30s survival drain & 1 HP finisher lock
    private float stage3CycleDuration = 3.0f;
    private float stage3CycleTimer = 0f;
    private int stage3PatternIndex = 0;
    private float stage3HpAtEntry = 100f;
    private float stage3DrainAccumulator = 0f;
    private boolean waitingForFinisher = false;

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

        evaluateStageTransition();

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
        slimeDropTimer += dt;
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
     * Called by {@link DragonDashSweepMovement} when launching a Stage 2 hyper-dash.
     * Triggers up to 2 intact ceiling stalactites and fires an initial fan volley.
     */
    public void onStage2DashLaunch() {
        spawnStage2FanBurst(getHeadCenterX(), getHeadCenterY(), 4, 90f, 10.5f,
            MathUtils.atan2(targetY - getHeadCenterY(), targetX - getHeadCenterX()) * MathUtils.radiansToDegrees);

        if (arenaStalactites == null || arenaStalactites.isEmpty()) {
            return;
        }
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
            if (triggered >= 2) break;
        }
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
            b.setBehavior(new LinearBullet(mapBounds, 2.5f));
        }
    }

    private void updateStage3Combat(float dt, BulletManager bulletManager) {
        float centerX = mapBounds.x + mapBounds.width * 0.5f;
        alignVerticalColumn(centerX, getHeadCenterY());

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
            hp = 1;
            waitingForFinisher = true;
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
                if (hp == 1) {
                    waitingForFinisher = true;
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
            if (Math.hypot(hx - last.x, hy - last.y) >= 0.015f) {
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
        float ratio = maxHP > 0 ? (hp / (float) maxHP) : 0f;
        Stage targetStage;
        if (ratio > 0.66f) {
            targetStage = Stage.STAGE_1_BURROW_RUSH;
        } else if (ratio > 0.33f) {
            targetStage = Stage.STAGE_2_SIDE_SWEEPS;
        } else {
            targetStage = Stage.STAGE_3_BULLET_HELL_CORE;
        }

        if (targetStage != currentStage) {
            onStageTransition(currentStage, targetStage);
            currentStage = targetStage;
        }
        return currentStage;
    }

    private void onStageTransition(Stage from, Stage to) {
        cleanupHazards(lastBulletManager, lastPlayer);
        telegraphing = false;

        if (stage1Pattern != null) stage1Pattern.reset();
        if (stage2Pattern != null) stage2Pattern.reset();
        for (IShootingPattern p : stage3Patterns) {
            p.reset();
        }

        if (to == Stage.STAGE_2_SIDE_SWEEPS) {
            stage2Movement.reset();
            setMovementPattern(stage2Movement);
            slimeDropTimer = 0f;
            orbSpawnTimer = 1.2f;
            useSegmentedHitboxes = true;
            GameEventBus.getInstance().publish(
                GameEventBus.GameEvent.BOSS_STAGE_CHANGED,
                new EffectManager.StageChangePayload(getHeadCenterX(), getHeadCenterY(), 2)
            );
        } else if (to == Stage.STAGE_3_BULLET_HELL_CORE) {
            stage3Movement.reset();
            setMovementPattern(stage3Movement);
            stage3CycleTimer = 0f;
            stage3PatternIndex = 0;
            stage3HpAtEntry = Math.max(1f, hp);
            stage3DrainAccumulator = 0f;
            waitingForFinisher = (hp <= 1);
            useSegmentedHitboxes = false;
            GameEventBus.getInstance().publish(
                GameEventBus.GameEvent.BOSS_STAGE_CHANGED,
                new EffectManager.StageChangePayload(getHeadCenterX(), getHeadCenterY(), 3)
            );
        } else {
            stage1Movement.rerollSurge();
            setMovementPattern(stage1Movement);
        }
    }

    public void cleanupHazards(BulletManager bulletManager, PlayerController player) {
        for (SlimeHazard hazard : slimeHazards) {
            hazard.destroy();
        }
        slimeHazards.clear();

        for (HomingOrb orb : homingOrbs) {
            orb.destroy();
        }
        homingOrbs.clear();

        if (bulletManager != null) {
            bulletManager.clearEnemyBullets();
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
            hp = 1;
            waitingForFinisher = true;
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
                hp = 1;
                waitingForFinisher = true;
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

    public void onSegmentCollision(DragonSegment segment, Player player) {
        if (player != null && active) {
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

        float effectiveFlash = dying ? 1.0f : hitFlashTimer;
        for (int i = segments.size() - 1; i >= 0; i--) {
            segments.get(i).render(batch, blockTexture, effectiveFlash, telegraphPulse);
        }

        // Eocaecilia head with crest & eye accents
        float headDeg = currentHeadingRad * MathUtils.radiansToDegrees;
        if (hitFlashTimer > 0f) {
            batch.setColor(Color.WHITE);
        } else if (telegraphing) {
            batch.setColor(1.0f, 0.55f + 0.35f * telegraphPulse, 0.20f, 1.0f);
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
        batch.setColor(hitFlashTimer > 0f ? Color.WHITE : (telegraphing ? Color.YELLOW : new Color(1.0f, 0.88f, 0.35f, 1f)));
        batch.draw(blockTexture, eyeX - 0.14f, eyeY - 0.14f, 0.28f, 0.28f);
        batch.setColor(prev);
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

    public float getHitFlashTimer() {
        return hitFlashTimer;
    }

    public boolean isTelegraphing() {
        return telegraphing;
    }

    public void setTelegraphing(boolean telegraphing) {
        this.telegraphing = telegraphing;
    }

    public DragonDashSweepMovement getStage2Movement() {
        return stage2Movement;
    }

    public DragonBurrowMovement getStage1Movement() {
        return stage1Movement;
    }
}
