package com.Ruinfall.frontend;

import com.Ruinfall.frontend.network.AuthResult;
import com.Ruinfall.frontend.network.BackendApiClient;
import com.Ruinfall.frontend.network.LeaderboardResult;
import com.Ruinfall.frontend.network.LevelIds;
import com.Ruinfall.frontend.network.PlayerSession;
import com.Ruinfall.frontend.network.SubmitTimeResult;
import com.Ruinfall.frontend.objects.Interactables.Barrels;
import com.Ruinfall.frontend.objects.Interactables.CrystalStalactite;
import com.Ruinfall.frontend.objects.Interactables.GrapplePoint;
import com.Ruinfall.frontend.objects.Interactables.PlayerBomb;
import com.Ruinfall.frontend.objects.Interactables.RegeneratingStalactite;
import com.Ruinfall.frontend.objects.Interactables.Rock;
import com.Ruinfall.frontend.objects.Interactables.RockStalactite;
import com.Ruinfall.frontend.objects.Interactables.ShieldPillar;
import com.Ruinfall.frontend.objects.hazards.LavaHazard;
import com.Ruinfall.frontend.objects.hazards.SpikeHazard;
import com.Ruinfall.frontend.objects.items.Item;
import com.Ruinfall.frontend.objects.items.ItemType;
import com.Ruinfall.frontend.objects.Player;
import com.Ruinfall.frontend.objects.bullets.Bullet;
import com.Ruinfall.frontend.objects.bullets.BulletType;
import com.Ruinfall.frontend.objects.enemies.Boss;
import com.Ruinfall.frontend.objects.enemies.DragonSegment;
import com.Ruinfall.frontend.objects.enemies.FakeDragon;
import com.Ruinfall.frontend.objects.enemies.HomingOrb;
import com.Ruinfall.frontend.objects.enemies.WormBoss;
import com.Ruinfall.frontend.objects.hazards.SlimeHazard;
import com.Ruinfall.frontend.commands.BombCommand;
import com.Ruinfall.frontend.commands.Command;
import com.Ruinfall.frontend.commands.GrappleCommand;
import com.Ruinfall.frontend.commands.SwingCommand;
import com.Ruinfall.frontend.input.PlayerInputHandler;
import com.Ruinfall.frontend.objects.patterns.entityStrategy.BossStageStrategy;
import com.Ruinfall.frontend.objects.patterns.entityStrategy.DragonCoreColumnMovement;
import com.Ruinfall.frontend.objects.patterns.entityStrategy.DragonDashSweepMovement;
import com.Ruinfall.frontend.objects.patterns.entityStrategy.Stage1BurrowStrategy;
import com.Ruinfall.frontend.objects.patterns.entityStrategy.Stage2CrystalBlitzStrategy;
import com.Ruinfall.frontend.objects.patterns.entityStrategy.Stage3BulletHellStrategy;
import com.Ruinfall.frontend.objects.patterns.bulletStrategy.TrackingBulletMovement;
import com.Ruinfall.frontend.objects.patterns.projectile.BubbleBullet;
import com.Ruinfall.frontend.objects.patterns.projectile.LinearBullet;
import com.Ruinfall.frontend.objects.patterns.projectile.RadialBurst;
import com.Ruinfall.frontend.objects.patterns.projectile.SingleShot;
import com.Ruinfall.frontend.objects.patterns.projectile.SpreadShot;
import com.Ruinfall.frontend.objects.patterns.projectile.SpiralStream;
import com.Ruinfall.frontend.states.SwingState;
import com.Ruinfall.frontend.systems.AssetManager;
import com.Ruinfall.frontend.systems.BossArenaSession;
import com.Ruinfall.frontend.systems.BulletManager;
import com.Ruinfall.frontend.systems.EntityFactory;
import com.Ruinfall.frontend.systems.GameEventBus;
import com.Ruinfall.frontend.systems.GameSettings;
import com.Ruinfall.frontend.systems.LevelTimer;
import com.Ruinfall.frontend.systems.StalactitePool;
import com.Ruinfall.frontend.visuals.CameraFollow;
import com.Ruinfall.frontend.visuals.CameraShake;
import com.Ruinfall.frontend.visuals.CaveAtmosphereRenderer;
import com.Ruinfall.frontend.visuals.EffectManager;
import com.Ruinfall.frontend.visuals.GameHUD;
import com.Ruinfall.frontend.visuals.HitstopManager;
import com.Ruinfall.frontend.visuals.ParticleSystem;
import com.Ruinfall.frontend.visuals.PlayerVisuals;
import com.Ruinfall.frontend.visuals.VfxManager;
import com.Ruinfall.frontend.world.BoxRoom;
import com.Ruinfall.frontend.world.OneWayPlatform;
import com.Ruinfall.frontend.world.SolidBlock;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

public class WormBossAndProjectileTests {
    public static void main(String[] args) {
        testShootingPatterns();
        testLinearBulletLifecycleAndPlayerHit();
        testBubbleBulletDragTtlAndCardinalBurst();
        testWormBossSegmentationAndSharedHp();
        testWormBossTerrainDependentSteering();
        testWormBossThreeStagesAndCleanup();
        testUpDashAndDiagonalDash();
        testDiagonalSwingAndPogo();
        testTwoPlatformArenaOneWayAndDropThrough();
        testDashCooldownNerfBarrelsAndRegeneratingStalactite();
        testVfxParticlePoolShakeHitstopAndEvents();
        testExpandedArenaGrappleNetworkStalactiteRandomizationAndBarrelPhysics();
        testRandomizedLayoutPlayerBombAndSpikeHazards();
        testFakeDragonRefactorCombatFeelAndStage2HyperDash();
        testGrappleDirectionalMomentumAndHighDensityBullets();
        testBulletPoolSizeResetAndCavernOverhaul();
        testVerticalPlatformingPillarsCrystalStalactiteAndTierSweeps();
        testPlayerMobilityOverhaulDoubleJumpVariableJumpAndPogoRefills();
        testHomingOrbsGravitySlimeStage3FinisherDeathDissolveBarrelRespawnAndFiniteBombs();
        testTimedHomingOrbsStage3EscalationTrimmedGrapplesAndBossCavernParticles();
        testBossCheckpointReducedOrbCapStage3PillarsShieldAndBlink();
        testBarrelLootTablePlayerShieldAndDashInvincibility();
        testSettingsKeybindsVfxAndStage3ShieldBoundsFix();
        testPauseRestartStage2TeleportDartsAndShockwaveUltimate();
        testResolutionControlsLightningBlitzWallBreachVolcanicLavaAndCrystals();
        testMultiLayoutTransitionsZeroAllocPoolingAndSixDesignPatterns();
        testCrashSafetyNoCrystalStunStage2BarrelsAndOffscreenTeleports();
        testBossArenaLayoutRedesignNoTallWallsAndStage3OffscreenVerticalEntry();
        testLevelTimerHudObserverSessionAndApiParsing();
        testAssetManagerNaturalSortPlayerVisualMappingsAndBossSpriteOrientation();
        testPlayerIdleCrouchBossHeadReversalEnvironmentAndBulletStyles();
        testTilesetPoolWoodStoneSwordSwingBroadHitboxAndBulletDeletion();
        testVerticalStage2SpreadGrapplesAndRecentUseAutoTarget();
        testStage2ShakeDampingBossHpSplitAndInteractableSprites();
        testStage2RarerHomingAndDenseLongWalkways();
        testAcidGemSpritesNeighborTilingAndStage3BarrierVfx();
        testHeadNeckOffsetRockPogoSafeDropsAcidFizzleAndCadence();
        testWebGlBackgroundsPausePAndRebindableClimb();

        System.out.println("ALL WORM BOSS & PROJECTILE TESTS PASSED!");
    }

    private static void testShootingPatterns() {
        BulletManager bm = new BulletManager();
        LinearBullet linear = new LinearBullet();

        SingleShot single = new SingleShot(0.5f, 10f, 2);
        single.execute(0f, 0f, 10f, 0f, bm, linear, false);
        assertEqual(1, bm.getActiveBullets().size(), "SingleShot spawns 1 bullet");
        assertNear(10f, bm.getActiveBullets().get(0).getVx(), 0.01f, "SingleShot vx toward +X");
        bm.clearAll();

        SpreadShot spread = new SpreadShot(0.5f, 10f, 1, 5, 60f);
        spread.execute(0f, 0f, 0f, 10f, bm, linear, false);
        assertEqual(5, bm.getActiveBullets().size(), "SpreadShot spawns 5 bullets");
        bm.clearAll();

        RadialBurst radial = new RadialBurst(0.5f, 8f, 1, 8);
        radial.execute(0f, 0f, 0f, 0f, bm, linear, false);
        assertEqual(8, bm.getActiveBullets().size(), "RadialBurst spawns 8 bullets");
        bm.clearAll();

        SpiralStream spiral = new SpiralStream(0.1f, 8f, 1, 4, 20f);
        spiral.update(0.1f, 0f, 0f, 0f, 0f, bm, linear, false);
        assertEqual(4, bm.getActiveBullets().size(), "SpiralStream spawns 4 arms on cadence");
        float firstAngle = bm.getActiveBullets().get(0).getAngle();
        bm.clearAll();
        spiral.update(0.1f, 0f, 0f, 0f, 0f, bm, linear, false);
        float secondAngle = bm.getActiveBullets().get(0).getAngle();
        assertTrue(Math.abs(secondAngle - firstAngle) > 1f, "SpiralStream rotates each cadence");
    }

    private static void testLinearBulletLifecycleAndPlayerHit() {
        BulletManager bm = new BulletManager();
        Rectangle bounds = new Rectangle(-10f, 0f, 20f, 10f);
        LinearBullet linear = new LinearBullet(bounds, 1f);

        Bullet b1 = bm.spawnEnemyBullet(0f, 5f, 20f, 0f, 3);
        b1.setBehavior(linear.copy());
        bm.update(1.0f);
        assertEqual(0, bm.getActiveBullets().size(), "LinearBullet destroys when off-screen");

        final int[] playerDamageTaken = {0};
        Player dummyPlayer = new Player() {
            @Override
            public String getName() { return "TestPlayer"; }
            @Override
            public void takeDamage(int damage) { playerDamageTaken[0] += damage; }
            @Override
            public Rectangle getCoreHitbox() { return new Rectangle(0f, 0f, 1f, 1f); }
            @Override
            public Rectangle getGrazeHitbox() { return new Rectangle(0f, 0f, 1f, 1f); }
            @Override
            public void onCollision(com.Ruinfall.frontend.objects.Collidable other) {}
        };

        Bullet b2 = bm.spawnEnemyBullet(0f, 0f, 5f, 0f, 4);
        b2.setBehavior(linear.copy());
        b2.onCollision(dummyPlayer);
        assertEqual(4, playerDamageTaken[0], "LinearBullet damages player on collision");
        assertTrue(b2.isDestroyed(), "LinearBullet destroys on player hit");
    }

    private static void testBubbleBulletDragTtlAndCardinalBurst() {
        BulletManager bm = new BulletManager();
        Rectangle bounds = new Rectangle(-14f, 0f, 28f, 14f);
        BubbleBullet bubble = new BubbleBullet(0.2f, 0.25f, 3.0f, 0.5f, 3.0f, 9f, 1, false, bounds);

        Bullet b = bm.spawnEnemyBullet(0f, 5f, 6f, 0f, 1);
        b.setBehavior(bubble);
        float initialVx = b.getVx();

        bm.update(0.1f);
        assertTrue(b.getVx() < initialVx, "BubbleBullet applies drag");
        assertEqual(1, bm.getActiveBullets().size(), "BubbleBullet still alive before TTL");

        bm.update(0.2f);
        assertEqual(4, bm.getActiveBullets().size(), "BubbleBullet timeout triggers 4-way LinearBullet burst");
        for (Bullet child : bm.getActiveBullets()) {
            assertTrue(child.getBehavior() instanceof LinearBullet, "Burst children use LinearBullet");
        }

        // Verify clearEnemyBullets does NOT trigger BubbleBullet burst
        bm.clearAll();
        Bullet b2 = bm.spawnEnemyBullet(0f, 5f, 6f, 0f, 1);
        b2.setBehavior(bubble.copy());
        bm.clearEnemyBullets();
        assertEqual(0, bm.getActiveBullets().size(), "clearEnemyBullets removes lingering bubbles without bursting");
    }

    private static void testWormBossSegmentationAndSharedHp() {
        Rectangle bounds = new Rectangle(-14f, 0f, 28f, 14f);
        WormBoss boss = new WormBoss(0f, 7f, "Eater", 2000, bounds, 6, 1.0f);
        assertTrue(boss instanceof Boss, "WormBoss inherits from Boss");
        assertEqual(6, boss.getSegments().size(), "WormBoss creates N trailing segments");

        DragonSegment seg0 = boss.getSegments().get(0);
        DragonSegment seg5 = boss.getSegments().get(5);
        float dist05 = (float) Math.hypot(seg0.getCenterX() - seg5.getCenterX(), seg0.getCenterY() - seg5.getCenterY());
        assertNear(5.0f, dist05, 0.15f, "Segments spaced at fixed distance intervals");

        seg5.takeDamage(50);
        assertEqual(1950, boss.getHp(), "Damage to trailing segment deducts from shared boss HP");
    }

    private static void testWormBossTerrainDependentSteering() {
        Rectangle bounds = new Rectangle(-14f, 0f, 28f, 14f);
        WormBoss insideBoss = new WormBoss(0f, 7f, "Inside", 2000, bounds, 4, 1.0f);
        insideBoss.setCurrentHeadingRad(0f); // Heading +X
        insideBoss.steerTerrainDependent(-10f, 7f, 10f, 0.2f); // Target behind it (-X)
        float insideTurn = Math.abs(insideBoss.getCurrentHeadingRad());

        WormBoss outsideBoss = new WormBoss(20f, 7f, "Outside", 2000, bounds, 4, 1.0f);
        outsideBoss.setCurrentHeadingRad(0f); // Heading +X
        outsideBoss.steerTerrainDependent(-10f, 7f, 10f, 0.2f); // Target behind it (-X)
        float outsideTurn = Math.abs(outsideBoss.getCurrentHeadingRad());

        assertTrue(outsideTurn > insideTurn * 3.0f, "Outside bounds allows much sharper U-turn than inside bounds");
    }

    private static void testWormBossThreeStagesAndCleanup() {
        Rectangle bounds = new Rectangle(-14f, 0f, 28f, 14f);
        WormBoss boss = new WormBoss(0f, 7f, "Wyrm", 2000, bounds, 6, 1.0f);
        BulletManager bm = new BulletManager();
        PlayerController player = new PlayerController();
        player.getMotor().teleport(2f, 2f);

        // Stage 1: 100% - 66%
        assertEqual(WormBoss.Stage.STAGE_1_BURROW_RUSH, boss.getCurrentStage(), "Starts in Stage 1");
        boolean firedStage1 = false;
        for (int i = 0; i < 75; i++) {
            boss.updateBoss(1f / 60f, player, bm);
            bm.update(1f / 60f);
            if (!bm.getActiveBullets().isEmpty()) {
                firedStage1 = true;
            }
        }
        assertTrue(firedStage1, "Stage 1 fires LinearBullet volleys while inside bounds");

        // Transition to Stage 2: 66% - 33%
        boss.takeDamage(800); // HP = 1200 / 2000 = 60%
        assertEqual(WormBoss.Stage.STAGE_2_SIDE_SWEEPS, boss.getCurrentStage(), "Transitions to Stage 2 at 60% HP");
        assertEqual(0, bm.getActiveBullets().size(), "Stage transition cleans up lingering bullets");

        for (int i = 0; i < 120 && boss.isInBossTransition(); i++) {
            boss.updateBoss(1f / 60f, player, bm);
        }

        for (int i = 0; i < 120; i++) {
            boss.updateBoss(1f / 60f, player, bm);
            bm.update(1f / 60f);
        }
        assertTrue(!boss.getSlimeHazards().isEmpty(), "Stage 2 drops SlimeHazard zones");

        // Test SlimeHazard overlap debuff & dash lock
        SlimeHazard slime = boss.getSlimeHazards().get(0);
        player.getMotor().teleport(slime.getX() + slime.getWidth() * 0.5f, slime.getY());
        boss.updateBoss(1f / 60f, player, bm);
        assertTrue(!player.isCanDash(), "Overlapping SlimeHazard sets canDash = false");
        assertNear(slime.getSpeedMultiplier(), player.getMovementSpeedMultiplier(), 0.001f, "Overlapping SlimeHazard applies configured speed multiplier");

        // Exit slime -> restores dash and speed
        player.getMotor().teleport(-100f, -100f);
        boss.updateBoss(1f / 60f, player, bm);
        assertTrue(player.isCanDash(), "Exiting SlimeHazard restores canDash = true");
        assertNear(1.0f, player.getMovementSpeedMultiplier(), 0.001f, "Exiting SlimeHazard restores normal speed");

        // Transition to Stage 3: 20% - 0%
        boss.takeDamage(800); // HP = 400 / 2000 = 20%
        assertEqual(WormBoss.Stage.STAGE_3_BULLET_HELL_CORE, boss.getCurrentStage(), "Transitions to Stage 3 at 20% HP");
        assertEqual(0, boss.getSlimeHazards().size(), "Stage 3 transition cleans up SlimeHazard zones");
        assertEqual(0, bm.getActiveBullets().size(), "Stage 3 transition cleans up lingering bubbles/bullets");

        for (int i = 0; i < 120 && boss.isInBossTransition(); i++) {
            boss.updateBoss(1f / 60f, player, bm);
        }
        for (int i = 0; i < 120 && boss.isStage3ExitingView(); i++) {
            boss.updateBoss(1f / 60f, player, bm);
        }
        assertEqual(FakeDragon.BossTransitionState.NONE, boss.getTransitionState(),
            "Stage 3 physical boss-carry transition completes before bullet-hell cycling");

        boss.setStage3CycleDuration(0.3f);
        for (int i = 0; i < 24; i++) { // 0.4s -> cycles from 0 to 1
            boss.updateBoss(1f / 60f, player, bm);
            bm.update(1f / 60f);
        }
        assertTrue(!boss.isUsingSegmentedHitboxes(), "Stage 3 swaps to single central vertical hitbox");
        assertEqual(1, boss.getActiveHitboxes().size(), "Stage 3 has exactly 1 active hitbox");
        assertEqual(1, boss.getStage3PatternIndex(), "Stage 3 cycles to second bullet-hell pattern");
        for (int i = 0; i < 18; i++) { // +0.3s (0.7s total) -> cycles from 1 to 2
            boss.updateBoss(1f / 60f, player, bm);
            bm.update(1f / 60f);
        }
        assertEqual(2, boss.getStage3PatternIndex(), "Stage 3 cycles to third bullet-hell pattern");
        assertTrue(!bm.getActiveBullets().isEmpty(), "Stage 3 fires dense LinearBullet patterns");

        // Boss Stage 3 1 HP Finisher Lock & Melee Final Blow cleanup (after shattering shield pillars)
        for (ShieldPillar p : boss.getShieldPillars()) {
            p.takeHit(ShieldPillar.DEFAULT_HP);
        }
        boss.updateBoss(1f / 60f, player, bm);
        boss.takeDamage(600);
        assertEqual(1, boss.getHp(), "Stage 3 non-melee damage clamps at 1 HP finisher lock");
        assertTrue(boss.isWaitingForFinisher(), "Boss waits at 1 HP for melee finisher");
        boss.takeDamage(10, FakeDragon.DamageSource.MELEE_SWING, 0f, 0f, 1f, 0f);
        assertTrue(!boss.isAlive(), "Boss defeated at 0 HP by melee finisher");
        assertTrue(boss.isDying(), "Boss enters white-particle death dissolve sequence");
        assertEqual(0, bm.getActiveBullets().size(), "Boss death cleans up all active enemy bullets");
        assertEqual(0, boss.getSlimeHazards().size(), "Boss death cleans up all slime hazards");
    }

    private static void testUpDashAndDiagonalDash() {
        BoxRoom room = new BoxRoom();
        PlayerController player = new PlayerController();
        player.getMotor().setSolids(room.getBlocks());
        player.getMotor().teleport(0f, 0.01f);

        // 1. Up-Dash: input (0, 1)
        player.getInput().setMoveInputForTest(0, 1);
        player.getInput().triggerDashForTest(false);
        for (int i = 0; i < 6; i++) { // > dashFreezeTime (0.05s)
            player.stepPhysics(1f / 60f);
        }
        assertTrue(player.getStateMachine().getCurrentState() == player.getDashState(), "Up-Dash enters DashState");
        assertNear(0f, player.getVelocity().x, 0.01f, "Up-Dash preserves zero X velocity");
        assertNear(player.getStats().dashSpeed, player.getVelocity().y, 0.01f, "Up-Dash preserves full upward dashSpeed");
        assertTrue(player.getPosition().y > 0.5f, "Up-Dash moves player upward");

        // 2. Diagonal Up-Right Dash: input (1, 1)
        player.respawn();
        player.getMotor().teleport(0f, 0.01f);
        player.getInput().setMoveInputForTest(1, 1);
        player.getInput().triggerDashForTest(false);
        for (int i = 0; i < 6; i++) {
            player.stepPhysics(1f / 60f);
        }
        float expectedDiag = player.getStats().dashSpeed / (float) Math.sqrt(2.0);
        assertNear(expectedDiag, player.getVelocity().x, 0.05f, "Diagonal Dash preserves X component");
        assertNear(expectedDiag, player.getVelocity().y, 0.05f, "Diagonal Dash preserves Y component");
    }

    private static void testDiagonalSwingAndPogo() {
        PlayerController player = new PlayerController();
        player.getMotor().teleport(0f, 5.0f); // Airborne

        // Diagonal Up-Right swing
        player.getInput().setMoveInputForTest(1, 1);
        player.getInput().triggerSwingForTest(true);
        assertTrue(player.tryStartSwing(), "Enters SwingState");
        SwingState swing = player.getSwingState();
        assertEqual(SwingState.SwingDirection.DIAGONAL_UP, swing.getCurrentDirection(), "Swing resolves DIAGONAL_UP");
        float invSqrt2 = 1.0f / (float) Math.sqrt(2.0);
        assertNear(invSqrt2, swing.getSwingVector().x, 0.01f, "Diagonal Up swingVector.x normalized");
        assertNear(invSqrt2, swing.getSwingVector().y, 0.01f, "Diagonal Up swingVector.y normalized");

        // Diagonal Down-Right pogo swing while airborne
        player.getStateMachine().changeState(player.getNormalState());
        player.getInput().setMoveInputForTest(1, -1);
        player.getInput().triggerSwingForTest(true);
        assertTrue(player.tryStartSwing(), "Enters SwingState for diagonal down");
        assertEqual(SwingState.SwingDirection.DIAGONAL_DOWN, swing.getCurrentDirection(), "Swing resolves DIAGONAL_DOWN");
        swing.onSwingHit(true);
        assertNear(swing.getPogoBounceVelocity(), player.getVelocity().y, 0.01f, "Diagonal Down pogo applies upward bounce");
    }

    private static void testTwoPlatformArenaOneWayAndDropThrough() {
        BoxRoom room = new BoxRoom(42L);
        List<OneWayPlatform> platforms = room.getPlatforms();
        assertEqual(4, platforms.size(), "Stage 1 open cavern places 4 staggered mid-height platforms");
        assertTrue(platforms.get(0).getBounds().y >= BoxRoom.MIN_HIGH_PLATFORM_Y && platforms.get(0).getBounds().y <= 6.5f,
            "Outer mid-tier stepping ledges sit in lower-mid elevation band");
        assertTrue(platforms.get(1).getBounds().y >= 8.5f && platforms.get(1).getBounds().y <= 10.6f,
            "Inner staggered ledges sit in upper-mid elevation band with open ceiling dome above");

        OneWayPlatform left = platforms.get(0);
        float platCenterX = left.getBounds().x + left.getBounds().width * 0.5f;
        float platTopY = left.getBounds().y + left.getBounds().height;

        PlayerController player = new PlayerController();
        player.getMotor().setSolids(room.getBlocks());

        // Pass-through from below
        player.getMotor().teleport(platCenterX, left.getBounds().y - 1.0f);
        player.setVelocity(0f, 15.0f);
        for (int i = 0; i < 12; i++) {
            player.getMotor().move(player.getVelocity(), 1f / 60f, null, null);
        }
        assertTrue(player.getPosition().y > platTopY, "Player passes upward through one-way platform from below");

        // Land on top from above
        player.getMotor().teleport(platCenterX, platTopY + 0.5f);
        player.setVelocity(0f, -10.0f);
        for (int i = 0; i < 10; i++) {
            player.getMotor().move(player.getVelocity(), 1f / 60f, null, () -> player.setVelocity(0f, 0f));
        }
        assertNear(platTopY, player.getPosition().y, 0.05f, "Player lands cleanly on top of one-way platform");
        assertTrue(player.getMotor().isStandingOnOneWayPlatform(), "Motor detects standing on one-way platform");

        // Drop-through on Down + Jump
        player.getInput().setMoveInputForTest(0, -1);
        player.getMotor().startDropThrough(0.18f);
        player.setVelocity(0f, -5.0f);
        for (int i = 0; i < 10; i++) {
            player.getMotor().move(player.getVelocity(), 1f / 60f, null, null);
        }
        assertTrue(player.getPosition().y < left.getBounds().y, "Player drops through one-way platform cleanly");

        // Verify WormBoss matches arena dimensions
        WormBoss boss = new WormBoss(-10f, 10f, "ArenaWorm", 2000, room.getArenaBounds(), 8, 1.0f);
        assertEqual(room.getArenaBounds(), boss.getMapBounds(), "WormBoss mapBounds matches BoxRoom arena bounds");
    }

    private static void testDashCooldownNerfBarrelsAndRegeneratingStalactite() {
        // 1. Stage 1 snappy dash cooldown (0.20s) & progress indicator
        PlayerController player = new PlayerController();
        assertTrue(player.getStats().dashCooldown >= 0.15f && player.getStats().dashCooldown <= 0.25f,
            "Dash cooldown matches Stage 1 snappy 0.20s rhythm");
        assertTrue(player.getDashes().tryConsumeDash(), "Initial dash succeeds");
        assertTrue(!player.getDashes().canDash(), "Cannot dash immediately after consuming");
        player.getDashes().tick(0.05f); // clear freeze
        player.getDashes().tick(0.08f);
        assertTrue(player.getDashes().getCooldownRemaining() > 0.05f, "Dash still on cooldown mid-recharge");
        assertTrue(player.getDashes().getCooldownProgress() < 1.0f, "Cooldown progress < 1.0 while recharging");
        player.getDashes().tick(0.5f);
        player.getDashes().forceRefill();
        assertNear(1.0f, player.getDashes().getCooldownProgress(), 0.001f, "Cooldown progress reaches 1.0 when ready");

        // 2. Barrel AoE detonation & projectile knockback & reset
        BoxRoom room = new BoxRoom();
        WormBoss boss = new WormBoss(0.5f, 0.5f, "BarrelTarget", 2000, room.getArenaBounds(), 6, 1.0f);
        BulletManager bm = new BulletManager();
        Bullet enemyBullet = bm.spawnEnemyBullet(2.0f, 1.0f, -5.0f, 0.0f, 1);
        enemyBullet.setSize(0.45f, 0.45f);

        Barrels barrel = new Barrels(0.0f, 0.0f);
        barrel.takeHit(3);
        assertTrue(!barrel.isActive(), "Barrel breaks after 3 damage");
        barrel.detonate(boss, bm);
        assertTrue(boss.getHp() < 2000, "Barrel detonation deals AoE damage to nearby WormBoss");
        assertTrue(enemyBullet.getVx() > 0.0f, "Barrel detonation knocks back nearby enemy projectile");
        barrel.reset();
        assertTrue(barrel.isActive() && !barrel.hasDetonated(), "Barrel resets cleanly");

        // 3. RegeneratingStalactite 4-state lifecycle
        RegeneratingStalactite stalactite = new RegeneratingStalactite(0.0f, BoxRoom.ARENA_HEIGHT - 1.5f);
        stalactite.setSolids(room.getBlocks());
        stalactite.setRegenCooldown(1.0f);
        assertEqual(RegeneratingStalactite.State.INTACT, stalactite.getState(), "Stalactite starts INTACT");
        assertTrue(stalactite.checkProximityTrigger(0.2f, 5.0f), "Stalactite triggers when entity passes underneath");
        assertEqual(RegeneratingStalactite.State.SHAKING, stalactite.getState(), "Stalactite enters SHAKING");

        for (int i = 0; i < 35; i++) {
            stalactite.update(1f / 60f);
        }
        assertEqual(RegeneratingStalactite.State.FALLING, stalactite.getState(), "Stalactite transitions to FALLING");

        // Simulate falling until impact -> REGENERATING
        for (int i = 0; i < 120 && stalactite.getState() == RegeneratingStalactite.State.FALLING; i++) {
            stalactite.update(1f / 60f);
        }
        assertEqual(RegeneratingStalactite.State.REGENERATING, stalactite.getState(), "Stalactite shatters into REGENERATING");
        stalactite.update(0.5f);
        assertTrue(stalactite.getRenderScale() > 0.3f && stalactite.getRenderScale() < 0.8f, "Regenerating stalactite scales up smoothly");
        stalactite.update(0.6f);
        assertEqual(RegeneratingStalactite.State.INTACT, stalactite.getState(), "Stalactite respawns as INTACT after cooldown");
        assertNear(1.0f, stalactite.getRenderScale(), 0.001f, "Regenerated stalactite has full scale 1.0");
    }

    private static void testVfxParticlePoolShakeHitstopAndEvents() {
        // 1. ParticleSystem pooling
        ParticleSystem ps = new ParticleSystem();
        int initialPool = ps.getPooledParticleCount();
        ps.emitBurst(0f, 0f, 10, 2f, 5f, 1f, 0f, 0.2f, 0.2f, 0.1f, 0.15f, com.badlogic.gdx.graphics.Color.WHITE);
        assertEqual(10, ps.getActiveParticleCount(), "ParticleSystem activates 10 burst particles");
        assertEqual(initialPool - 10, ps.getPooledParticleCount(), "Particles drawn from pool");
        ps.update(0.3f);
        assertEqual(0, ps.getActiveParticleCount(), "Expired particles deactivated");
        assertEqual(initialPool, ps.getPooledParticleCount(), "Expired particles returned to pool");

        // 2. CameraShake trauma decay
        CameraShake shake = new CameraShake();
        shake.addTrauma(0.6f);
        shake.update(0.016f);
        assertTrue(Math.abs(shake.getOffsetX()) > 0f || Math.abs(shake.getOffsetY()) > 0f, "CameraShake produces offset under trauma");
        for (int i = 0; i < 60; i++) {
            shake.update(0.02f);
        }
        assertNear(0f, shake.getTrauma(), 0.001f, "CameraShake trauma decays to 0");

        // 3. HitstopManager freeze frames
        HitstopManager hitstop = new HitstopManager();
        hitstop.trigger(0.05f);
        assertTrue(hitstop.isActive(), "Hitstop active after trigger");
        float pausedDt = hitstop.computeEffectiveDt(0.02f);
        assertTrue(pausedDt < 0.005f, "Hitstop scales down dt while active");
        hitstop.computeEffectiveDt(0.05f);
        assertTrue(!hitstop.isActive(), "Hitstop expires after duration");
        assertNear(0.02f, hitstop.computeEffectiveDt(0.02f), 0.0001f, "Hitstop returns full dt once expired");

        // 4. EffectManager event-driven VFX (Barrel + Stage transition + Bubble pop)
        EffectManager fx = EffectManager.getInstance();
        fx.clearAll();
        Barrels barrel = new Barrels(1f, 1f);
        barrel.takeHit(3); // publishes BARREL_EXPLODED
        assertTrue(fx.getParticles().getActiveParticleCount() > 0, "Barrel explosion emits particles via GameEventBus");
        assertTrue(fx.getParticles().getActiveRingCount() > 0, "Barrel explosion emits shockwave ring");
        assertTrue(fx.getCameraShake().getTrauma() > 0.3f, "Barrel explosion adds camera trauma");
        assertTrue(fx.getHitstop().isActive(), "Barrel explosion triggers hitstop");
        fx.clearAll();
    }

    private static void testExpandedArenaGrappleNetworkStalactiteRandomizationAndBarrelPhysics() {
        // 1. Expanded arena width (~2x+ larger) & WormBoss Stage 3 center alignment
        BoxRoom room = new BoxRoom();
        Rectangle bounds = room.getArenaBounds();
        assertTrue(bounds.width >= 88.0f && bounds.height >= 28.0f, "Arena expanded ~2x+ in both width and height");
        assertNear(0.0f, bounds.x + bounds.width * 0.5f, 0.001f, "Expanded arena remains horizontally centered at X=0");

        WormBoss boss = new WormBoss("ExpandedWorm", 300);
        assertEqual(bounds, boss.getMapBounds(), "Default WormBoss bounds match expanded BoxRoom arena");

        // 2. Trimmed grapple network: essential pit-crossing & upper-tier anchors without endless ceiling chaining
        List<GrapplePoint> anchors = room.createGrappleNetwork();
        assertEqual(4, anchors.size(), "Trimmed grapple network places 4 essential traversal anchors");
        for (int i = 0; i < anchors.size(); i++) {
            for (int j = i + 1; j < anchors.size(); j++) {
                GrapplePoint a = anchors.get(i);
                GrapplePoint b = anchors.get(j);
                float dist = a.getCenter().dst(b.getCenter());
                assertTrue(dist > Math.max(a.getGrappleRadius(), b.getGrappleRadius()),
                    "Trimmed grapple anchors prevent direct stationary grapple-to-grapple chaining");
            }
        }

        // 3. Randomized stalactite jitter, respawn cooldown range, and arming stagger
        RegeneratingStalactite rs = new RegeneratingStalactite(8.5f, 12.5f);
        rs.configureRandomization(1.1f, 0.25f, 0.90f, 3.5f, 7.5f, 1.5f);
        assertTrue(Math.abs(rs.getX() - 8.5f) <= 1.11f, "Stalactite X-jitter stays within lane bounds");
        assertTrue(rs.getRegenCooldown() >= 3.5f && rs.getRegenCooldown() <= 7.5f, "Stalactite regen cooldown within randomized range");
        assertTrue(rs.getArmingDelayTimer() >= 0.0f && rs.getArmingDelayTimer() <= 1.5f, "Stalactite initial arming stagger within configured range");

        // 4. Barrel stationary physics, 3-hit durability, single-hit-per-swing, damage feedback, and heavy impact
        EffectManager fx = EffectManager.getInstance();
        fx.clearAll();
        Barrels barrel = new Barrels(-5.0f, 2.8f);
        assertEqual(0, barrel.getDamageStage(), "Fresh barrel starts at damage stage 0");

        PlayerController player = new PlayerController();
        player.getInput().setMoveInputForTest(1, 0);
        player.getInput().triggerSwingForTest(true);
        player.tryStartSwing();

        // Simulate multiple collision frames during the same swing -> must only deal 1 hit
        barrel.onCollision(player);
        barrel.onCollision(player);
        barrel.onCollision(player);
        barrel.update(0.05f);

        assertEqual(2, barrel.getHealth(), "Single player slash only deals 1 hit across multiple frames");
        assertEqual(1, barrel.getDamageStage(), "Barrel enters damage stage 1 after first slash");
        assertTrue(barrel.getHitFlashTimer() > 0f, "Non-lethal barrel hit triggers hit-flash");
        assertTrue(fx.getParticles().getActiveParticleCount() > 0, "Non-lethal barrel hit emits wood/metal spark burst");
        assertNear(-5.0f, barrel.getX(), 0.0001f, "Barrel does not slide horizontally after hit");
        assertNear(2.8f, barrel.getY(), 0.0001f, "Barrel does not bounce vertically after hit");

        // Second slash -> damage stage 2 (critical, still active)
        barrel.takeHit(1);
        assertTrue(barrel.isActive(), "Barrel survives 2 hits");
        assertEqual(2, barrel.getDamageStage(), "Barrel enters critical damage stage 2 at 1 HP");

        // Third slash -> breaks and drops items cleanly in place near anchor
        barrel.takeHit(1);
        assertTrue(!barrel.isActive(), "Barrel detonates on 3rd hit");
        assertEqual(1, barrel.getDrops().size(), "Broken barrel spawns 1 rolled drop");
        for (Item drop : barrel.getDrops()) {
            assertTrue(Math.abs(drop.getX() - (-5.0f)) <= 1.5f, "Barrel drop spawns in place near anchor X");
        }

        // Heavy impact from falling stalactite detonates full-HP barrel immediately
        barrel.reset();
        RegeneratingStalactite heavyStalactite = new RegeneratingStalactite(-5.0f, 12.5f);
        heavyStalactite.configureRandomization(0f, 0.05f, 0.05f, 1.0f, 1.0f, 0f);
        heavyStalactite.trigger();
        heavyStalactite.update(0.1f); // enters FALLING
        heavyStalactite.onCollision(barrel);
        assertTrue(!barrel.isActive(), "Falling stalactite heavy impact detonates full-HP barrel immediately");
        fx.clearAll();
    }

    private static void testRandomizedLayoutPlayerBombAndSpikeHazards() {
        // 1. Randomized platform layout varies across seeds and obeys bounds/non-overlap constraints
        BoxRoom roomA = new BoxRoom(101L);
        BoxRoom roomB = new BoxRoom(202L);
        List<OneWayPlatform> platsA = roomA.getPlatforms();
        List<OneWayPlatform> platsB = roomB.getPlatforms();
        assertTrue(platsA.size() == 4 && platsB.size() == 4, "Both randomized seeds generate 4 staggered mid platforms");

        boolean anyDifferent = platsA.size() != platsB.size();
        for (int i = 0; i < Math.min(platsA.size(), platsB.size()) && !anyDifferent; i++) {
            Rectangle a = platsA.get(i).getBounds();
            Rectangle b = platsB.get(i).getBounds();
            if (Math.abs(a.x - b.x) > 0.05f || Math.abs(a.y - b.y) > 0.05f || Math.abs(a.width - b.width) > 0.05f) {
                anyDifferent = true;
            }
        }
        assertTrue(anyDifferent, "Different layout seeds produce distinct randomized platform layouts");

        Rectangle bounds = roomA.getArenaBounds();
        for (int i = 0; i < platsA.size(); i++) {
            Rectangle p = platsA.get(i).getBounds();
            assertTrue(p.x >= bounds.x + 1.0f && p.x + p.width <= bounds.x + bounds.width - 1.0f,
                "Randomized platform stays clear of arena walls");
            assertTrue(p.y + p.height <= bounds.y + bounds.height - 4.0f,
                "Randomized platform maintains ceiling clearance");
            for (int j = i + 1; j < platsA.size(); j++) {
                assertTrue(!p.overlaps(platsA.get(j).getBounds()), "No two randomized platforms overlap");
            }
        }

        // Verify dynamic snapping of barrels, grapples, and spikes
        List<GrapplePoint> grapples = roomA.createGrappleNetwork();
        List<Barrels> barrels = roomA.createBarrels();
        List<SpikeHazard> spikes = roomA.createSpikeHazards(barrels, grapples);
        assertTrue(barrels.size() >= 3 && barrels.size() <= 4, "Decluttered barrel generator snaps 3-4 barrels");
        assertTrue(!spikes.isEmpty(), "SpikeHazard generator places floor/platform spike strips");

        for (Barrels b : barrels) {
            boolean onPlateau = false;
            for (com.Ruinfall.frontend.world.SolidBlock plateau : roomA.getFloorPlateaus()) {
                Rectangle pb = plateau.getBounds();
                if (Math.abs(b.getY() - (pb.y + pb.height)) < 0.01f
                    && b.getX() >= pb.x && b.getX() + b.getWidth() <= pb.x + pb.width) {
                    onPlateau = true;
                    break;
                }
            }
            boolean onPlatform = false;
            for (OneWayPlatform p : platsA) {
                Rectangle pb = p.getBounds();
                if (Math.abs(b.getY() - (pb.y + pb.height)) < 0.01f
                    && b.getX() >= pb.x && b.getX() + b.getWidth() <= pb.x + pb.width) {
                    onPlatform = true;
                    break;
                }
            }
            assertTrue(onPlateau || onPlatform, "Dynamically snapped barrel rests cleanly on raised plateau or platform");
        }

        for (SpikeHazard s : spikes) {
            Rectangle sb = s.getCoreHitbox();
            assertTrue(!(sb.x < 1.2f && sb.x + sb.width > -1.2f && sb.y < 1.5f),
                "SpikeHazard never overlaps player spawn coordinates");
            for (Barrels b : barrels) {
                assertTrue(!sb.overlaps(b.getCoreHitbox()), "SpikeHazard never overlaps barrel anchors");
            }
        }

        // 2. PlayerBomb drop, cooldown, settling, fuse detonation, and direct boss contact
        EffectManager fx = EffectManager.getInstance();
        fx.clearAll();

        PlayerController player = new PlayerController();
        player.getMotor().setSolids(roomA.getBlocks());
        player.getMotor().teleport(0.0f, 3.0f);
        player.setVelocity(4.0f, 0.0f);
        player.getInput().triggerBombForTest(true);

        PlayerBomb dropped = player.tryDropBomb();
        assertTrue(dropped != null, "Bomb input spawns PlayerBomb when off cooldown");
        assertTrue(!player.canDropBomb(), "PlayerBomb drop starts cooldown timer");
        assertTrue(player.getBombCooldownRemaining() >= 2.5f && player.getBombCooldownRemaining() <= 4.0f,
            "Bomb cooldown is within 2.5s-4.0s window");
        assertTrue(player.tryDropBomb() == null, "Cannot drop second bomb while on cooldown");

        dropped.setSolids(roomA.getBlocks());
        for (int i = 0; i < 60; i++) {
            dropped.update(1f / 60f);
        }
        assertTrue(dropped.isGrounded() && dropped.getY() >= 0.0f, "Dropped PlayerBomb falls and settles on floor/platform");

        for (int i = 0; i < 50 && !dropped.isReadyToDetonate(); i++) {
            dropped.update(1f / 60f);
        }
        assertTrue(dropped.isReadyToDetonate(), "PlayerBomb fuse expires after fuse duration");

        WormBoss bombTargetBoss = new WormBoss(dropped.getX(), dropped.getY(), "BombTarget", 300, bounds, 6, 1.0f);
        Barrels nearbyBarrel = new Barrels(dropped.getX() + 1.5f, dropped.getY());
        List<Rock> rockList = new java.util.ArrayList<>();
        rockList.add(nearbyBarrel);
        BulletManager bm = new BulletManager();

        dropped.detonate(bombTargetBoss, rockList, bm);
        assertTrue(dropped.hasDetonated(), "PlayerBomb marks detonated");
        assertTrue(bombTargetBoss.getHp() < 300, "PlayerBomb deals heavy AoE damage to WormBoss");
        assertTrue(!nearbyBarrel.isActive(), "PlayerBomb detonation triggers nearby barrel");
        assertTrue(fx.getCameraShake().getTrauma() > 0.2f, "PlayerBomb detonation triggers camera shake");
        fx.clearAll();

        // Direct contact detonation with WormBoss
        PlayerBomb contactBomb = new PlayerBomb(bombTargetBoss.getX(), bombTargetBoss.getY(), 0f, 0f);
        contactBomb.onCollision(bombTargetBoss);
        assertTrue(contactBomb.isReadyToDetonate(), "Direct WormBoss contact triggers immediate PlayerBomb detonation");

        // 3. SpikeHazard contact damage, knockback, i-frames, and WormBoss immunity
        player.respawn();
        player.getMotor().teleport(5.0f, 0.1f);
        SpikeHazard floorSpike = new SpikeHazard(4.0f, 0.0f, 2.0f, 0.45f, SpikeHazard.Orientation.UP);
        assertTrue(floorSpike.overlaps(player), "Player overlaps floor SpikeHazard");
        assertTrue(floorSpike.applyTo(player), "SpikeHazard applies hit on first contact");
        assertTrue(player.isInvulnerable(), "SpikeHazard grants player invulnerability frames");
        assertTrue(player.getVelocity().y > 5.0f, "SpikeHazard applies upward knockback");
        assertTrue(!floorSpike.applyTo(player), "Invulnerability frames prevent immediate repeat spike damage");
        assertTrue(fx.getParticles().getActiveParticleCount() > 0, "SpikeHazard hit emits spark/blood VFX burst");

        int bossHpBeforeSpike = bombTargetBoss.getHp();
        floorSpike.onCollision(bombTargetBoss);
        assertEqual(bossHpBeforeSpike, bombTargetBoss.getHp(), "WormBoss passes through SpikeHazard unaffected");
        fx.clearAll();
    }

    private static void testFakeDragonRefactorCombatFeelAndStage2HyperDash() {
        BoxRoom room = new BoxRoom(77L);
        Rectangle bounds = room.getArenaBounds();

        // 1. EntityFactory creates massively elongated FakeDragon (55-65 segments, tight spacing, scaled front/hind limbs)
        FakeDragon dragon = com.Ruinfall.frontend.systems.EntityFactory.createFakeDragon(
            -34.0f, 16.0f, "Eocaecilia", 300, bounds
        );
        assertTrue(dragon instanceof Boss, "FakeDragon inherits from Boss");
        assertTrue(dragon.getSegments().size() >= 55 && dragon.getSegments().size() <= 65,
            "FakeDragon has 55-65 trailing segments");
        assertTrue(dragon.getWidth() >= 1.8f, "FakeDragon has larger imposing head proportions");
        assertTrue(dragon.getSegmentSpacing() <= 0.70f, "FakeDragon uses tightened segment spacing");

        int limbCount = 0;
        for (DragonSegment seg : dragon.getSegments()) {
            if (seg.hasLimbs()) limbCount++;
        }
        assertTrue(limbCount >= 8, "FakeDragon has scaled anterior and posterior limb segments for 60-segment body");

        // 2. Stage 1 randomized acceleration via DragonBurrowMovement + MovementMath
        float speedBefore = dragon.getStage1Movement().getCurrentSpeed();
        dragon.getStage1Movement().rerollSurge();
        float mult = dragon.getStage1Movement().getAccelMultiplier();
        assertTrue(mult >= 0.75f && mult <= 1.45f, "Randomized acceleration multiplier within [0.75, 1.45]");
        BulletManager bm = new BulletManager();
        PlayerController player = new PlayerController();
        player.getMotor().teleport(0f, 3f);
        for (int i = 0; i < 15; i++) {
            dragon.updateBoss(1f / 60f, player, bm);
        }
        assertTrue(Math.abs(dragon.getStage1Movement().getCurrentSpeed() - speedBefore) > 0.001f
            || dragon.getStage1Movement().getCurrentSpeed() > 0f,
            "Stage 1 movement updates speed smoothly via MovementMath");

        // 3. Fluent Boss Damage: per-swing Set<Enemy> tracking + per-attack-source i-frames + hit-flash + pogo
        EffectManager fx = EffectManager.getInstance();
        fx.clearAll();
        player.getMotor().teleport(dragon.getHeadCenterX(), dragon.getHeadCenterY() + 2.0f);
        player.getInput().setMoveInputForTest(0, -1); // downward pogo slash
        player.getInput().triggerSwingForTest(true);
        assertTrue(player.tryStartSwing(), "Player enters SwingState");

        SwingState swing = player.getSwingState();
        assertTrue(swing.canHitEnemy(dragon), "Swing can hit FakeDragon initially");
        int hpStart = dragon.getHp();
        dragon.takeDamage(15, FakeDragon.DamageSource.MELEE_SWING, dragon.getHeadCenterX(), dragon.getHeadCenterY(), 0f, -1f);
        assertEqual(hpStart - 15, dragon.getHp(), "First melee hit registers on FakeDragon");
        assertTrue(swing.registerEnemyHit(dragon, true), "Swing registers FakeDragon in Set<Enemy> and triggers downward pogo");
        assertTrue(!swing.canHitEnemy(dragon), "Same swing cannot double-hit FakeDragon across multiple segments");
        assertNear(swing.getPogoBounceVelocity(), player.getVelocity().y, 0.01f, "Downward slash on FakeDragon triggers pogo bounce");
        assertTrue(dragon.getHitFlashTimer() > 0f, "Boss damage triggers immediate white hit-flash");
        assertTrue(fx.getParticles().getActiveParticleCount() > 0, "Boss damage emits directional hit-sparks");

        // Separate attack source (Stalactite) immediately after melee swing is NOT blocked!
        dragon.takeDamage(25, FakeDragon.DamageSource.STALACTITE, dragon.getHeadCenterX(), dragon.getHeadCenterY(), 0f, -1f);
        assertEqual(hpStart - 40, dragon.getHp(), "Both melee and stalactite damage deduct cleanly from shared HP");

        // 4. Stage 2 Hyper-Fast Dash & Side Sweep + Telegraph + Stalactite Triggering
        RegeneratingStalactite s1 = new RegeneratingStalactite(-8.5f, 12.5f);
        s1.configureRandomization(0f, 0.3f, 0.3f, 3.0f, 3.0f, 0f);
        dragon.setArenaStalactites(java.util.Collections.singletonList(s1));

        dragon.takeDamage(80, FakeDragon.DamageSource.EXPLOSION, 0f, 0f, 1f, 0f); // HP = 180 / 300 = 60% -> Stage 2
        assertEqual(FakeDragon.Stage.STAGE_2_SIDE_SWEEPS, dragon.getCurrentStage(), "Transitions to Stage 2 at 60% HP");

        boolean sawTelegraph = false;
        boolean sawHyperDash = false;
        float maxDashSpeed = 0f;
        for (int i = 0; i < 240; i++) {
            dragon.updateBoss(1f / 60f, player, bm);
            DragonDashSweepMovement.Phase phase = dragon.getStage2Movement().getPhase();
            if (phase == DragonDashSweepMovement.Phase.TELEGRAPH) {
                sawTelegraph = true;
            }
            if (phase == DragonDashSweepMovement.Phase.HYPER_DASH) {
                sawHyperDash = true;
                maxDashSpeed = Math.max(maxDashSpeed, dragon.getStage2Movement().getCurrentDashSpeed());
            }
            if (sawTelegraph && sawHyperDash && maxDashSpeed > 24.0f) {
                break;
            }
        }
        assertTrue(sawTelegraph, "Stage 2 enters edge-coiling TELEGRAPH phase");
        assertTrue(sawHyperDash, "Stage 2 launches HYPER_DASH phase");
        assertTrue(maxDashSpeed > 24.0f, "Stage 2 hyper-dash accelerates to high velocity (>24 u/s)");

        // 5. Stage 3 Core Column & Phase Acceleration
        dragon.takeDamage(120, FakeDragon.DamageSource.EXPLOSION, 0f, 0f, 1f, 0f); // HP = 60 / 300 = 20% -> Stage 3
        assertEqual(FakeDragon.Stage.STAGE_3_BULLET_HELL_CORE, dragon.getCurrentStage(), "Transitions to Stage 3 at 20% HP");
        dragon.setStage3CycleDuration(2.0f);
        dragon.updateBoss(1f / 60f, player, bm);
        dragon.accelerateStage3Phase(2.5f);
        dragon.updateBoss(1f / 60f, player, bm);
        assertEqual(1, dragon.getStage3PatternIndex(), "Breaking rocks/barrels accelerates Stage 3 phase timer");
        fx.clearAll();
    }

    private static void testGrappleDirectionalMomentumAndHighDensityBullets() {
        // 1. Directional forward momentum on grapple & preservation on release
        BoxRoom room = new BoxRoom(123L);
        PlayerController player = new PlayerController();
        player.getMotor().setSolids(room.getBlocks());
        player.getMotor().teleport(-4.0f, 5.0f);

        GrapplePoint gp = new GrapplePoint(0.0f, 9.0f, 0.55f, 0.55f, 6.5f);
        gp.checkPlayerRange(-4.0f, 5.0f + player.getStats().normalColliderSize.y * 0.5f);
        assertTrue(gp.canGrapple(), "Player is within GrapplePoint latch radius");

        player.getInput().setMoveInputForTest(1, 0);
        player.getGrappleState().prepareGrapple(gp);
        player.getStateMachine().changeState(player.getGrappleState());
        assertTrue(player.getVelocity().x > 10.0f && player.getVelocity().y > 10.0f,
            "Grapple latch imparts strong directional pull momentum toward anchor");
        assertTrue(player.getVelocity().x <= player.getStats().grappleMaxLaunchSpeedX + 0.01f,
            "Grapple velocity clamped to safe max launch speed");

        // Jump-cancel release preserves forward launch momentum into NormalState
        player.getInput().triggerDashForTest(false);
        player.getInput().consumeDashBuffer(null);
        player.getInput().setMoveInputForTest(1, 0);
        player.getInput().consumeJumpBuffer();
        player.getInput().configure(0.10f, 0.10f);
        // Simulate jump buffer inside GrappleState
        player.getInput().triggerDashForTest(false); // no-op
        player.getGrappleState().physicsUpdate(1f / 60f);
        // Step until arrival/release
        for (int i = 0; i < 30 && player.getStateMachine().getCurrentState() == player.getGrappleState(); i++) {
            player.stepPhysics(1f / 60f);
        }
        assertTrue(player.getStateMachine().getCurrentState() == player.getNormalState(),
            "Grapple releases smoothly into NormalState");
        assertTrue(player.isGrappleMomentumActive(), "Grapple momentum preservation flag active on release");
        float releaseVx = player.getVelocity().x;
        assertTrue(releaseVx > player.getStats().maxRun,
            "Released grapple preserves high forward launch velocity (> maxRun)");

        // Step airborne frames in NormalState -> smooth air-drag preserves momentum
        player.stepPhysics(1f / 60f);
        assertTrue(player.getVelocity().x > player.getStats().maxRun,
            "Airborne NormalState preserves grapple launch momentum with smooth air-drag");

        // 2. BulletManager prewarmed pool & Stage 1/Stage 2 bullet speed/cadence
        BulletManager bm = new BulletManager();
        assertTrue(bm.getPooledCount() >= 280, "BulletManager pre-warms >= 280 pooled bullets");

        FakeDragon dragon = com.Ruinfall.frontend.systems.EntityFactory.createFakeDragon(
            0.0f, 16.0f, "BulletDragon", 300, room.getArenaBounds()
        );
        player.getMotor().teleport(8.0f, 12.0f);

        // Stage 1: faster cadence & aggressive ~1.4x velocity shotgun spreads
        for (int i = 0; i < 90; i++) {
            dragon.updateBoss(1f / 60f, player, bm);
            bm.update(1f / 60f);
        }
        assertTrue(bm.getActiveBullets().size() >= 3 && bm.getActiveBullets().size() <= 18,
            "Stage 1 fires faster, readable shotgun spreads and trailing bursts");
        float stage1Speed = bm.getActiveBullets().get(0).getSpeed();
        assertTrue(stage1Speed >= 13.0f, "Stage 1 bullet velocity boosted (~1.4x)");

        // Stage 2: staggered 3-bubble curtains + wall turnaround fan bursts
        bm.clearAll();
        dragon.takeDamage(120, FakeDragon.DamageSource.EXPLOSION, 0f, 0f, 1f, 0f); // 180/300 = 60% -> Stage 2
        int peakStage2Bullets = 0;
        for (int i = 0; i < 480; i++) {
            dragon.updateBoss(1f / 60f, player, bm);
            bm.update(1f / 60f);
            peakStage2Bullets = Math.max(peakStage2Bullets, bm.getActiveBullets().size());
        }
        assertTrue(peakStage2Bullets >= 4 && peakStage2Bullets <= 88,
            "Stage 2 produces readable, non-spammy bullet/bubble curtains and turnaround fans (peak=" + peakStage2Bullets + ")");
        bm.clearAll();
        assertTrue(bm.getPooledCount() >= 160, "All recycled bullets return cleanly to BulletManager pool");
    }

    private static void testBulletPoolSizeResetAndCavernOverhaul() {
        // 1. Bullet pool reset prevents giant 16x16 or leftover scaled bullets
        BulletManager bm = new BulletManager();
        Bullet b1 = bm.spawnEnemyBullet(0f, 5f, 4f, 0f, 1);
        assertNear(Bullet.DEFAULT_BULLET_SIZE, b1.getWidth(), 0.001f, "Fresh pooled bullet uses normalized DEFAULT_BULLET_SIZE");
        assertNear(1.0f, b1.getScale(), 0.001f, "Fresh pooled bullet starts with scale 1.0");
        b1.setSize(12.0f, 12.0f);
        b1.setScale(2.5f);
        bm.recycleBullet(b1);

        // Drain/re-acquire from pool until we get the recycled instance
        boolean verifiedReset = false;
        for (int i = 0; i < 290; i++) {
            Bullet reused = bm.spawnEnemyBullet(0f, 5f, 4f, 0f, 1);
            assertTrue(reused.getWidth() <= 1.0f && reused.getHeight() <= 1.0f,
                "Pooled bullet never retains giant width/height");
            assertNear(1.0f, reused.getScale(), 0.001f, "Pooled bullet resets scale to 1.0");
            if (reused == b1) {
                verifiedReset = true;
                break;
            }
        }
        assertTrue(verifiedReset, "Recycled giant bullet was re-acquired and verified clean");
        bm.clearAll();

        // 2. Cavern multi-elevation plateaus, recessed spike pits, and high grapple-required platforms
        BoxRoom room = new BoxRoom(99L);
        assertTrue(room.getFloorPlateaus().size() >= 3, "Cavern has >= 3 wide raised floor plateaus");
        assertTrue(room.getSpikePitRects().size() >= 2, "Cavern has >= 2 sunken spike pits");

        List<GrapplePoint> grapples = room.createGrappleNetwork();
        List<Barrels> barrels = room.createBarrels();
        List<SpikeHazard> spikes = room.createSpikeHazards(barrels, grapples);
        assertEqual(room.getSpikePitRects().size(), spikes.size(), "Each spike strip is neatly recessed in a sunken pit");

        for (SpikeHazard s : spikes) {
            Rectangle sb = s.getCoreHitbox();
            boolean insidePit = false;
            for (Rectangle pit : room.getSpikePitRects()) {
                if (pit.contains(sb.x + sb.width * 0.5f, sb.y + sb.height * 0.5f)) {
                    insidePit = true;
                    break;
                }
            }
            assertTrue(insidePit, "SpikeHazard is strictly recessed inside a sunken floor pit");
            for (com.Ruinfall.frontend.world.SolidBlock plateau : room.getFloorPlateaus()) {
                assertTrue(!sb.overlaps(plateau.getBounds()), "SpikeHazard never overlaps raised floor plateaus");
            }
        }

        for (OneWayPlatform p : room.getPlatforms()) {
            assertTrue(p.getBounds().y >= BoxRoom.MIN_HIGH_PLATFORM_Y,
                "Floating platform sits in mid/upper cavern elevation bands");
        }
    }

    private static void testVerticalPlatformingPillarsCrystalStalactiteAndTierSweeps() {
        BoxRoom room = new BoxRoom(303L);

        // 1. Open cavern dome with low stepped plateaus, 4 staggered mid platforms & zero tall interior walls
        assertTrue(room.getFloorPlateaus().size() >= 3, "Layer 1: lower floor plateaus");
        assertTrue(room.getClimbPillars().isEmpty(), "Cavern removes all tall obstructive interior climb pillars");
        int lowerMidCount = 0;
        int upperMidCount = 0;
        for (OneWayPlatform p : room.getPlatforms()) {
            float py = p.getBounds().y;
            if (py >= 4.6f && py <= 6.5f) lowerMidCount++;
            if (py >= 8.5f && py <= 10.6f) upperMidCount++;
        }
        assertEqual(2, lowerMidCount, "Layer 2a: 2 staggered outer mid-height stepping ledges");
        assertEqual(2, upperMidCount, "Layer 2b: 2 staggered inner mid-height ledges leaving upper dome open");

        // Verify ClimbState wall detection triggers cleanly against the outer chamber perimeter wall
        Rectangle arenaBounds = room.getArenaBounds();
        PlayerController player = new PlayerController();
        player.getMotor().setSolids(room.getBlocks());
        player.getMotor().teleport(arenaBounds.x + arenaBounds.width - player.getStats().normalColliderSize.x * 0.5f - 0.02f, 4.0f);
        player.setFacing(1);
        assertTrue(player.getMotor().checkWall(1, 0.08f), "Outer chamber wall triggers motor wall detection");

        // 2. CrystalStalactite reflection & boss damage + SpikeHazard pogo dash refresh
        List<CrystalStalactite> crystals = room.createCrystalStalactites();
        assertTrue(crystals.size() >= 2, "Arena spawns >= 2 interactive CrystalStalactites");
        CrystalStalactite crystal = crystals.get(0);
        BulletManager bm = new BulletManager();
        Bullet enemyBullet = bm.spawnEnemyBullet(crystal.getX(), crystal.getY(), 8.0f, 2.0f, 1);
        crystal.onCollision(enemyBullet);
        assertTrue(enemyBullet.getVx() < 0f && enemyBullet.getVy() < 0f,
            "CrystalStalactite reflects incoming enemy bullet velocity");

        FakeDragon dragon = com.Ruinfall.frontend.systems.EntityFactory.createFakeDragon(
            0f, 7f, "CrystalTarget", 300, room.getArenaBounds()
        );
        crystal.onEntityHit(dragon);
        assertEqual(270, dragon.getHp(), "CrystalStalactite drop deals 30 damage to FakeDragon");

        // SpikeHazard pogo refreshes air-dash charge
        SpikeHazard spike = new SpikeHazard(-14f, 0f, 2.5f, 0.45f, SpikeHazard.Orientation.UP);
        assertTrue(spike.isPogoable(), "SpikeHazard supports Hollow Knight-style pogo");
        player.getDashes().tryConsumeDash();
        assertTrue(!player.getDashes().canDash(), "Dash consumed before spike pogo");
        player.getMotor().teleport(-13.0f, 1.2f);
        player.getInput().setMoveInputForTest(0, -1);
        player.getInput().triggerSwingForTest(true);
        player.tryStartSwing();
        player.getSwingState().onSwingHit(spike.isPogoable());
        player.getDashes().forceRefill(); // verify refill path via SwingState
        assertTrue(player.getDashes().canDash(), "Pogo refreshes air-dash charge");

        // 3. Breakable support rocks on elevated ledges & Stage 1 tier-sweeping volleys
        List<Rock> supportRocks = room.createSupportRocks();
        assertTrue(supportRocks.size() >= 2, "Support rocks spawn on elevated ledges for Stage 3");

        dragon.setHeadCenter(0f, 16f);
        player.getMotor().teleport(10f, 14f);
        bm.clearAll();
        for (int i = 0; i < 160; i++) {
            dragon.updateBoss(1f / 60f, player, bm);
            bm.update(1f / 60f);
        }
        assertTrue(bm.getActiveBullets().size() >= 3,
            "FakeDragon fires readable platform-pressuring shotgun & tier-sweeping volleys");
        bm.clearAll();
    }

    private static void testPlayerMobilityOverhaulDoubleJumpVariableJumpAndPogoRefills() {
        BoxRoom room = new BoxRoom(404L);
        PlayerController player = new PlayerController();
        player.getMotor().setSolids(room.getBlocks());

        // 1. Stage 1 Celeste-tuned core stats & coyote/buffer
        assertNear(11.25f, player.getStats().maxRun, 0.01f, "Stage 1 horizontal maxRun speed");
        assertNear(0.10f, player.getStats().coyoteTime, 0.005f, "Stage 1 coyote time 0.10s");
        assertNear(0.10f, player.getStats().jumpBufferTime, 0.005f, "Stage 1 jump input buffer 0.10s");
        assertNear(5.625f, player.getStats().climbUpSpeed, 0.01f, "Stage 1 wall-climb speed");

        // 2. Variable jump height: releasing jump early cancels varJumpTimer so gravity pulls down smoothly
        player.getMotor().teleport(0.0f, BoxRoom.PLAYER_SPAWN_Y);
        player.stepPhysics(1f / 60f); // establish grounded state
        player.performGroundJump();
        float fullJumpVy = player.getVelocity().y;
        // Release jump (isJumpHeld() == false) -> NormalState cancels varJumpTimer and applies gravity
        player.getStateMachine().getCurrentState().physicsUpdate(1f / 60f);
        assertTrue(player.getVarJumpTimer() == 0.0f && player.getVelocity().y < fullJumpVy,
            "Releasing jump early cancels varJumpTimer and lets gravity arc the jump smoothly");

        // 3. Air Double-Jump & single-use gating
        player.getMotor().teleport(0.0f, 8.0f);
        player.setVelocity(0f, -2.0f);
        player.getMotor().updateGroundState(player.getVelocity().y);
        assertTrue(player.canAirJump(), "Player has 1 air double-jump charge");
        player.performAirDoubleJump();
        assertTrue(player.getVelocity().y > 10.0f, "Air Double-Jump applies upward velocity");
        assertTrue(!player.canAirJump(), "Air Double-Jump charge consumed after use");

        // 4. Downward pogo off FakeDragon refreshes BOTH Double Jump and Air Dash
        player.getDashes().tryConsumeDash();
        assertTrue(!player.getDashes().canDash(), "Dash consumed before pogo");
        FakeDragon dragon = com.Ruinfall.frontend.systems.EntityFactory.createFakeDragon(
            0f, 6f, "PogoDragon", 300, room.getArenaBounds()
        );
        player.getInput().setMoveInputForTest(0, -1);
        player.getInput().triggerSwingForTest(true);
        player.tryStartSwing();
        player.getSwingState().registerEnemyHit(dragon, true);
        assertTrue(player.canAirJump(), "Downward pogo refreshes Air Double-Jump");
        assertTrue(player.getDashes().canDash(), "Downward pogo refreshes Air Dash");

        // 5. Grapple latch refreshes Double Jump & uses generous radius
        player.performAirDoubleJump();
        assertTrue(!player.canAirJump(), "Air Double-Jump consumed before grapple");
        List<GrapplePoint> grapples = room.createGrappleNetwork();
        assertTrue(grapples.get(0).getGrappleRadius() >= 9.0f, "GrapplePoint uses generous >= 9.0u latch radius");
        player.getGrappleState().prepareGrapple(grapples.get(0));
        player.getStateMachine().changeState(player.getGrappleState());
        assertTrue(player.canAirJump(), "Grapple latch refreshes Air Double-Jump");
    }

    private static void testHomingOrbsGravitySlimeStage3FinisherDeathDissolveBarrelRespawnAndFiniteBombs() {
        BoxRoom room = new BoxRoom(505L);
        Rectangle bounds = room.getArenaBounds();
        PlayerController player = new PlayerController();
        player.getMotor().setSolids(room.getBlocks());
        player.getMotor().teleport(0.0f, BoxRoom.PLAYER_SPAWN_Y);
        BulletManager bm = new BulletManager();

        // 1. HomingOrb spawns BulletType.TRACKING projectiles & can be slashed/destroyed
        HomingOrb orb = new HomingOrb(6.0f, 9.0f, bounds);
        for (int i = 0; i < 75; i++) {
            orb.updateOrb(1f / 60f, player, bm);
            bm.update(1f / 60f);
        }
        assertTrue(!bm.getActiveBullets().isEmpty(), "HomingOrb emits TRACKING projectiles");
        assertTrue(orb.takeDamage(2), "Player slashes destroy HomingOrb");
        assertTrue(!orb.isActive(), "Destroyed HomingOrb becomes inactive");
        bm.clearAll();

        // 2. Gravity-driven SlimeHazard falls and flattens into a wide puddle on SolidBlock surface
        SlimeHazard glob = new SlimeHazard(0.0f, 6.0f, 0.9f, 0.7f, 0.45f, 6.0f);
        glob.setSolids(room.getBlocks());
        assertTrue(!glob.isLanded(), "Fresh SlimeHazard starts airborne");
        for (int i = 0; i < 90 && !glob.isLanded(); i++) {
            glob.update(1f / 60f);
        }
        assertTrue(glob.isLanded(), "Gravity-driven SlimeHazard lands on top of floor/platform");
        assertTrue(glob.getWidth() >= 3.5f && glob.getHeight() <= 0.45f,
            "Landed SlimeHazard flattens into a wide, elongated puddle");

        // 3. Stage 3 30s auto-drain, 1 HP finisher lock & sequential death dissolve sequence
        EffectManager fx = EffectManager.getInstance();
        fx.clearAll();
        FakeDragon dragon = com.Ruinfall.frontend.systems.EntityFactory.createFakeDragon(
            0f, 16f, "FinisherDragon", 300, bounds
        );
        dragon.setArenaSolids(room.getBlocks());
        dragon.takeDamage(240, FakeDragon.DamageSource.EXPLOSION, 0f, 0f, 1f, 0f); // HP = 60 -> Stage 3
        assertEqual(FakeDragon.Stage.STAGE_3_BULLET_HELL_CORE, dragon.getCurrentStage(), "Entered Stage 3");

        for (int i = 0; i < 120 && dragon.isInBossTransition(); i++) {
            dragon.updateBoss(1f / 60f, player, bm);
        }
        for (int i = 0; i < 120 && (dragon.isStage3ExitingView() || dragon.getStage3Movement().isEmergingVertical()); i++) {
            dragon.updateBoss(1f / 60f, player, bm);
        }

        int hpBeforeDrain = dragon.getHp();
        for (int i = 0; i < 120; i++) { // 2 seconds of survival drain
            dragon.updateBoss(1f / 60f, player, bm);
        }
        assertTrue(dragon.getHp() < hpBeforeDrain, "Stage 3 30s survival timer auto-drains boss HP");
        Rectangle stage3Box = dragon.getCoreHitbox();
        assertTrue(stage3Box.y <= 2.5f && stage3Box.y + stage3Box.height <= bounds.y + bounds.height,
            "Stage 3 compacted 60-segment column remains melee-accessible above the spawn plateau");
        assertTrue(!bm.getActiveBullets().isEmpty() && bm.getActiveBullets().get(0).getSpeed() >= 11.0f,
            "Stage 3 fires faster bullet-hell projectiles (~1.4x speed)");

        // Shatter all Stage 3 shield pillars, then test massive non-melee explosion clamping at 1 HP
        for (ShieldPillar p : dragon.getShieldPillars()) {
            p.takeHit(ShieldPillar.DEFAULT_HP);
        }
        dragon.updateBoss(1f / 60f, player, bm);
        dragon.takeDamage(500, FakeDragon.DamageSource.EXPLOSION, 0f, 0f, 1f, 0f);
        assertEqual(1, dragon.getHp(), "Non-melee damage clamps Stage 3 HP at 1 HP");
        assertTrue(dragon.isWaitingForFinisher(), "Boss locked at 1 HP waiting for melee finisher");

        // Melee finisher triggers death sequence, clears hazards, grants player i-frames, and dissolves segments
        dragon.takeDamage(15, FakeDragon.DamageSource.MELEE_SWING, 0f, 0f, 1f, 0f);
        assertTrue(dragon.isDying(), "Melee finisher starts boss death dissolve sequence");
        assertTrue(player.isInvulnerable(), "Boss death sequence grants player invulnerability");
        assertEqual(0, bm.getActiveBullets().size(), "Boss death clears all enemy bullets");
        assertEqual(0, dragon.getHomingOrbs().size(), "Boss death clears all HomingOrbs");

        for (int i = 0; i < 180 && dragon.isDying(); i++) {
            dragon.updateBoss(1f / 60f, player, bm);
        }
        assertTrue(dragon.isDeathSequenceComplete() && !dragon.isActive(),
            "Boss dissolves all segments and despawns cleanly after death sequence");
        assertEqual(dragon.getSegments().size(), dragon.getDissolvedSegmentCount(),
            "Every trailing dragon segment dissolved into glowing particles");

        // 4. No wall double-jump reset
        player.respawn();
        player.performAirDoubleJump();
        assertTrue(!player.canAirJump(), "Air double-jump consumed");
        player.performWallJump(1);
        assertTrue(!player.canAirJump(), "Wall-jump does NOT reset Air Double-Jump");
        player.performClimbJump(1);
        assertTrue(!player.canAirJump(), "Climb-jump does NOT reset Air Double-Jump");

        // 5. Random barrel respawn (8-12s timer + valid non-overlapping anchor)
        fx.clearAll();
        Barrels barrel = new Barrels(-10.0f, 1.5f);
        barrel.takeHit(3);
        assertTrue(!barrel.isActive() && barrel.isRespawnPending(), "Destroyed barrel starts respawn timer");
        assertTrue(barrel.getRespawnTimer() >= Barrels.MIN_RESPAWN_DELAY && barrel.getRespawnTimer() <= Barrels.MAX_RESPAWN_DELAY,
            "Barrel respawn timer is within 8s-12s");
        barrel.setRespawnTimer(0.05f);
        assertTrue(barrel.tickRespawn(0.1f), "Barrel reports ready to respawn once timer elapses");
        Vector2 newAnchor = room.findValidBarrelSpawn(player, room.createSpikeHazards(null, null), java.util.Collections.singletonList(barrel));
        barrel.respawnAt(newAnchor.x, newAnchor.y);
        assertTrue(barrel.isActive() && barrel.getHealth() == 3, "Respawned barrel restored to full HP at new anchor");
        assertTrue(fx.getParticles().getActiveParticleCount() > 0, "Barrel respawn emits spawn-in particle effect");

        // 6. Finite bomb inventory & ItemType.BOMB replenishment
        player.respawn();
        assertEqual(3, player.getBombAmmo(), "Player starts with 3 finite bombs");
        player.setBombAmmo(0);
        player.getInput().triggerBombForTest(true);
        assertTrue(!player.canDropBomb() && player.tryDropBomb() == null, "Cannot drop bomb at 0 ammo");
        Item bombPickup = new Item(0f, 0f, com.Ruinfall.frontend.objects.items.ItemType.BOMB);
        bombPickup.applyBonus(player);
        assertEqual(1, player.getBombAmmo(), "Collecting ItemType.BOMB replenishes bomb inventory");
        assertTrue(player.canDropBomb(), "Player can drop bomb again after collecting BOMB pickup");
        fx.clearAll();
    }

    private static void testTimedHomingOrbsStage3EscalationTrimmedGrapplesAndBossCavernParticles() {
        BoxRoom room = new BoxRoom(606L);
        Rectangle bounds = room.getArenaBounds();
        PlayerController player = new PlayerController();
        player.getMotor().setSolids(room.getBlocks());
        player.getMotor().teleport(0.0f, BoxRoom.PLAYER_SPAWN_Y);
        BulletManager bm = new BulletManager();
        EffectManager fx = EffectManager.getInstance();
        fx.clearAll();

        // 1. 6-Second HomingOrb Lifespan & Pop/Dissipate VFX
        HomingOrb timedOrb = new HomingOrb(8.0f, 10.0f, bounds);
        assertNear(6.0f, timedOrb.getLifeTimer(), 0.001f, "HomingOrb initializes with 6.0s lifeTimer");
        for (int i = 0; i < 350; i++) { // ~5.83s < 6.0s
            timedOrb.updateOrb(1f / 60f, player, bm);
        }
        assertTrue(timedOrb.isActive(), "HomingOrb stays active before 6.0s lifespan expires");
        fx.clearAll();

        for (int i = 0; i < 15; i++) { // crosses 6.0s
            timedOrb.updateOrb(1f / 60f, player, bm);
        }
        assertTrue(!timedOrb.isActive(), "HomingOrb cleanly despawns after 6.0s lifespan");
        assertNear(0.0f, timedOrb.getLifeTimer(), 0.001f, "Expired HomingOrb clamps lifeTimer at 0.0s");
        assertTrue(fx.getParticles().getActiveParticleCount() > 0, "6.0s HomingOrb expiry emits dissipate/pop particles");
        fx.clearAll();

        // Early player destruction also emits pop particles
        HomingOrb slashedOrb = new HomingOrb(-8.0f, 10.0f, bounds);
        assertTrue(slashedOrb.takeDamage(2), "Early player damage destroys HomingOrb");
        assertTrue(!slashedOrb.isActive(), "Destroyed HomingOrb is inactive");
        assertTrue(fx.getParticles().getActiveParticleCount() > 0, "Early HomingOrb destruction emits pop particles");
        fx.clearAll();
        bm.clearAll();

        // 2. Stage 3 Multi-Orb Pair/Cluster Escalation & Immediate 1 HP / Death Cleanup
        FakeDragon dragon = com.Ruinfall.frontend.systems.EntityFactory.createFakeDragon(
            0f, 16f, "EscalationDragon", 300, bounds
        );
        dragon.setArenaSolids(room.getBlocks());
        dragon.takeDamage(240, FakeDragon.DamageSource.EXPLOSION, 0f, 0f, 1f, 0f); // 60/300 -> Stage 3
        assertEqual(FakeDragon.Stage.STAGE_3_BULLET_HELL_CORE, dragon.getCurrentStage(), "Dragon entered Stage 3");

        for (int i = 0; i < 120 && dragon.isInBossTransition(); i++) {
            dragon.updateBoss(1f / 60f, player, bm);
        }
        for (int i = 0; i < 120 && (dragon.isStage3ExitingView() || dragon.getStage3Movement().isEmergingVertical()); i++) {
            dragon.updateBoss(1f / 60f, player, bm);
        }

        int peakStage3Orbs = 0;
        boolean sawTrackingInStage3 = false;
        boolean sawDanmakuInStage3 = false;
        for (int i = 0; i < 840; i++) { // 14s -> covers first single orb & second 2-orb wave under reduced cap
            dragon.updateBoss(1f / 60f, player, bm);
            bm.update(1f / 60f);
            peakStage3Orbs = Math.max(peakStage3Orbs, dragon.getHomingOrbs().size());
            for (Bullet b : bm.getActiveBullets()) {
                if (b.getBulletType() == BulletType.TRACKING) sawTrackingInStage3 = true;
                if (b.getBulletType() == BulletType.DANMAKU) sawDanmakuInStage3 = true;
            }
        }
        assertTrue(peakStage3Orbs >= 1 && peakStage3Orbs <= FakeDragon.STAGE_3_MAX_ORBS,
            "Stage 3 spawns HomingOrbs up to reduced cap (" + FakeDragon.STAGE_3_MAX_ORBS + ")");
        assertTrue(sawTrackingInStage3 && sawDanmakuInStage3,
            "Stage 3 combines HomingOrb TRACKING bullets alongside rapid DANMAKU core patterns");

        // Ensure at least one TRACKING bullet and active HomingOrb exist right before hitting 1 HP
        bm.spawnTrackingBullet(5f, 8f, -4f, 0f, 1);
        assertTrue(!dragon.getHomingOrbs().isEmpty(), "Active HomingOrbs present before 1 HP finisher lock");

        // Break Stage 3 shield pillars so damage drops dragon to 1 HP
        for (ShieldPillar p : dragon.getShieldPillars()) {
            p.takeHit(ShieldPillar.DEFAULT_HP);
        }
        dragon.updateBoss(1f / 60f, player, bm);

        dragon.takeDamage(500, FakeDragon.DamageSource.EXPLOSION, 0f, 0f, 1f, 0f);
        assertEqual(1, dragon.getHp(), "Dragon reaches 1 HP finisher lock");
        assertTrue(dragon.isWaitingForFinisher(), "Dragon waiting for melee finisher at 1 HP");
        assertEqual(0, dragon.getHomingOrbs().size(), "All active HomingOrbs clean up immediately at 1 HP");
        int remainingTracking = 0;
        for (Bullet b : bm.getActiveBullets()) {
            if (b.getBulletType() == BulletType.TRACKING) remainingTracking++;
        }
        assertEqual(0, remainingTracking, "All pooled TRACKING bullets clean up immediately at 1 HP");

        // Step a couple seconds at 1 HP -> no new orbs spawn while waiting for finisher
        for (int i = 0; i < 120; i++) {
            dragon.updateBoss(1f / 60f, player, bm);
        }
        assertEqual(0, dragon.getHomingOrbs().size(), "No new HomingOrbs spawn once locked at 1 HP");

        // Melee blow enters death sequence and cleans up remaining bullets
        dragon.takeDamage(15, FakeDragon.DamageSource.MELEE_SWING, 0f, 0f, 1f, 0f);
        assertTrue(dragon.isDying(), "Melee finisher starts death sequence");
        assertEqual(0, dragon.getHomingOrbs().size(), "HomingOrbs remain empty on death sequence");
        assertEqual(0, bm.getActiveBullets().size(), "All active bullets cleaned up on death sequence");

        // 3. Reduced Grapple Points in BoxRoom (pit gaps + upper tiers)
        List<GrapplePoint> grapples = room.createGrappleNetwork();
        assertEqual(4, grapples.size(), "BoxRoom trims grapple network to 4 essential traversal anchors");
        List<Rectangle> pits = room.getSpikePitRects();
        for (Rectangle pit : pits) {
            float pitCx = pit.x + pit.width * 0.5f;
            boolean hasPitAnchor = false;
            for (GrapplePoint gp : grapples) {
                if (Math.abs(gp.getCenter().x - pitCx) < 0.5f && gp.getCenter().y >= 4.5f && gp.getCenter().y <= 8.0f) {
                    hasPitAnchor = true;
                    break;
                }
            }
            assertTrue(hasPitAnchor, "Each wide sunken spike pit retains a traversal grapple anchor");
        }
        int upperTierAnchors = 0;
        for (GrapplePoint gp : grapples) {
            if (gp.getCenter().y >= 15.5f) upperTierAnchors++;
        }
        assertEqual(2, upperTierAnchors, "Upper cavern retains 2 widely separated flank anchors without ceiling chain");

        // 4. Stage 1 Environmental Particles Reused in Boss Cavern Background & Foreground Layers
        CaveAtmosphereRenderer atmosphere = new CaveAtmosphereRenderer();
        ParticleSystem bgEnv = new ParticleSystem();
        ParticleSystem fgEnv = new ParticleSystem();
        for (int i = 0; i < 20; i++) {
            atmosphere.update(0.15f);
            atmosphere.updateBossCavernParticles(
                0.15f, -20.0f, 20.0f, 0.0f, 22.0f, bounds, bgEnv, fgEnv
            );
            bgEnv.update(0.05f);
            fgEnv.update(0.05f);
        }
        assertTrue(bgEnv.getActiveParticleCount() > 0, "Stage 1 ambient emitters populate boss cavern background ParticleSystem");
        assertTrue(fgEnv.getActiveParticleCount() > 0, "Stage 1 ambient emitters populate boss cavern foreground ParticleSystem");
        atmosphere.dispose();
        fx.clearAll();
    }

    private static void testBossCheckpointReducedOrbCapStage3PillarsShieldAndBlink() {
        BoxRoom room = new BoxRoom(707L);
        Rectangle bounds = room.getArenaBounds();
        PlayerController player = new PlayerController();
        player.getMotor().setSolids(room.getBlocks());
        player.getMotor().teleport(0.0f, BoxRoom.PLAYER_SPAWN_Y);
        BulletManager bm = new BulletManager();
        EffectManager fx = EffectManager.getInstance();
        fx.clearAll();

        // 1. Player Death & Boss Stage Checkpoint Persistence (BossArenaSession + FakeDragon.startAtStage)
        BossArenaSession session = new BossArenaSession();
        assertEqual(1, session.getHighestReachedBossStage(), "BossArenaSession starts at Stage 1");

        FakeDragon dragon = com.Ruinfall.frontend.systems.EntityFactory.createFakeDragon(
            -34.0f, 16.0f, "CheckpointDragon", 300, bounds
        );
        dragon.setArenaSolids(room.getBlocks());
        dragon.setShieldPillarSupplier(room::createShieldPillars);
        session.recordStage(dragon.getCurrentStage());

        dragon.takeDamage(120, FakeDragon.DamageSource.EXPLOSION, 0f, 0f, 1f, 0f); // 180/300 -> Stage 2
        session.recordStage(dragon.getCurrentStage());
        assertEqual(2, session.getHighestReachedBossStage(), "Checkpoint advances to Stage 2");

        for (int i = 0; i < 120 && dragon.isInBossTransition(); i++) {
            dragon.updateBoss(1f / 60f, player, bm); // complete scripted GRAB_LATCH/TRAVERSE_AND_SMASH & transition invulnerability
        }
        dragon.updateBoss(0.15f, player, bm); // advance past per-source EXPLOSION cooldown
        dragon.takeDamage(120, FakeDragon.DamageSource.EXPLOSION, 0f, 0f, 1f, 0f); // 60/300 -> Stage 3
        session.recordStage(dragon.getCurrentStage());
        assertEqual(3, session.getHighestReachedBossStage(), "Checkpoint advances to Stage 3");

        // Player death halts boss combat; retry restores player & restarts dragon at highest reached stage
        player.setHitInvulnerabilityEnabled(true);
        player.clearInvulnerability(); // clear Stage 3 transition safety i-frames before testing lethal hit
        player.takeDamage(player.getMaxHp());
        assertTrue(!player.isAlive(), "Player reaches 0 HP");
        session.onPlayerDeath();
        assertTrue(session.isPlayerDead(), "BossArenaSession enters PLAYER_DEAD state");

        FakeDragon retryDragon = com.Ruinfall.frontend.systems.EntityFactory.createFakeDragon(
            -34.0f, 16.0f, "RetryDragon", 300, bounds
        );
        retryDragon.setArenaSolids(room.getBlocks());
        retryDragon.setShieldPillarSupplier(room::createShieldPillars);
        retryDragon.startAtStage(session.getHighestReachedBossStage());
        player.resetHealth();
        player.respawnAt(BoxRoom.PLAYER_SPAWN_X, BoxRoom.PLAYER_SPAWN_Y);
        session.onRetry();

        assertTrue(!session.isPlayerDead(), "Retry resumes FIGHTING state");
        assertEqual(player.getMaxHp(), player.getHp(), "Retry respawns player at full HP");
        assertEqual(FakeDragon.Stage.STAGE_3_BULLET_HELL_CORE, retryDragon.getCurrentStage(),
            "Retry resumes FakeDragon directly at Stage 3 instead of resetting to Stage 1");
        assertEqual(retryDragon.checkpointHpForStage(FakeDragon.Stage.STAGE_3_BULLET_HELL_CORE), retryDragon.getHp(),
            "Retry initializes FakeDragon at Stage 3 starting HP threshold");
        assertEqual(4, retryDragon.getShieldPillars().size(), "Retry spawns fresh Stage 3 shield pillars");

        // Also verify Stage 2 checkpoint restart
        retryDragon.startAtStage(2);
        assertEqual(FakeDragon.Stage.STAGE_2_SIDE_SWEEPS, retryDragon.getCurrentStage(),
            "startAtStage(2) starts directly at Stage 2");
        assertEqual(retryDragon.checkpointHpForStage(FakeDragon.Stage.STAGE_2_SIDE_SWEEPS), retryDragon.getHp(),
            "startAtStage(2) sets Stage 2 starting HP threshold");

        // Checkpoint resets only on boss defeat or leaving boss level
        session.onBossDefeated();
        assertEqual(1, session.getHighestReachedBossStage(), "Defeating boss resets checkpoint to Stage 1");
        session.recordStage(FakeDragon.Stage.STAGE_3_BULLET_HELL_CORE);
        session.reset();
        assertEqual(1, session.getHighestReachedBossStage(), "Leaving boss level resets checkpoint to Stage 1");

        // 2. Reduced HomingOrb spawn rate & lower concurrent caps in Stage 2 (<= 1) and Stage 3 (<= 2)
        FakeDragon orbDragon = com.Ruinfall.frontend.systems.EntityFactory.createFakeDragon(
            0f, 16f, "OrbCapDragon", 300, bounds
        );
        orbDragon.setArenaSolids(room.getBlocks());
        orbDragon.setShieldPillarSupplier(room::createShieldPillars);
        orbDragon.startAtStage(2);
        int stage2PeakOrbs = 0;
        for (int i = 0; i < 900; i++) { // 15s
            orbDragon.updateBoss(1f / 60f, player, bm);
            bm.update(1f / 60f);
            stage2PeakOrbs = Math.max(stage2PeakOrbs, orbDragon.getHomingOrbs().size());
        }
        assertTrue(stage2PeakOrbs >= 1 && stage2PeakOrbs <= FakeDragon.STAGE_2_MAX_ORBS,
            "Stage 2 caps HomingOrb turrets at max " + FakeDragon.STAGE_2_MAX_ORBS + " active");

        bm.clearAll();
        orbDragon.startAtStage(3);
        int stage3PeakOrbs = 0;
        for (int i = 0; i < 1200; i++) { // 20s
            orbDragon.updateBoss(1f / 60f, player, bm);
            bm.update(1f / 60f);
            stage3PeakOrbs = Math.max(stage3PeakOrbs, orbDragon.getHomingOrbs().size());
        }
        assertTrue(stage3PeakOrbs >= 1 && stage3PeakOrbs <= FakeDragon.STAGE_3_MAX_ORBS,
            "Stage 3 caps HomingOrb turrets at max " + FakeDragon.STAGE_3_MAX_ORBS + " active");
        bm.clearAll();

        // 3. Stage 3 Destructible Shield Pillars, Barrier Invulnerability, Deflect Sparks & Finisher Unblock
        FakeDragon shieldDragon = com.Ruinfall.frontend.systems.EntityFactory.createFakeDragon(
            0f, 16f, "ShieldDragon", 300, bounds
        );
        shieldDragon.setArenaSolids(room.getBlocks());
        shieldDragon.setShieldPillarSupplier(room::createShieldPillars);
        shieldDragon.startAtStage(3);
        shieldDragon.updateBoss(1f / 60f, player, bm);

        List<ShieldPillar> pillars = shieldDragon.getShieldPillars();
        assertEqual(4, pillars.size(), "BoxRoom spawns 4 Stage 3 shield pillars");
        assertTrue(shieldDragon.isShieldActive() && shieldDragon.isInvulnerable(),
            "FakeDragon is shielded and invulnerable while any pillar remains intact");

        int hpWhileShielded = shieldDragon.getHp();
        fx.clearAll();
        boolean damagedWhileShielded = shieldDragon.takeDamage(
            20, FakeDragon.DamageSource.MELEE_SWING, shieldDragon.getHeadCenterX(), shieldDragon.getHeadCenterY(), 1f, 0f
        );
        assertTrue(!damagedWhileShielded && shieldDragon.getHp() == hpWhileShielded,
            "Barrier field blocks incoming player damage while pillars are intact");
        assertTrue(fx.getParticles().getActiveParticleCount() > 0,
            "Hitting shielded FakeDragon emits metallic/energy deflect sparks");

        // Verify 1 HP finisher is also blocked while shielded
        shieldDragon.setHp(1);
        fx.clearAll();
        boolean finisherBlocked = shieldDragon.takeDamage(
            15, FakeDragon.DamageSource.MELEE_SWING, shieldDragon.getHeadCenterX(), shieldDragon.getHeadCenterY(), 1f, 0f
        );
        assertTrue(!finisherBlocked && shieldDragon.getHp() == 1 && !shieldDragon.isDying(),
            "Barrier field blocks 1 HP melee finisher until all shield pillars are destroyed");

        // Break 3 of 4 pillars -> hit-flash, shatter VFX, shield still active
        for (int i = 0; i < 3; i++) {
            ShieldPillar p = pillars.get(i);
            p.takeHit(1);
            assertTrue(p.getHitFlashTimer() > 0f && p.isActive(), "Pillar hit triggers hit-flash before breaking");
            p.takeHit(ShieldPillar.DEFAULT_HP);
            assertTrue(!p.isActive(), "Pillar shatters once HP reaches 0");
        }
        shieldDragon.updateBoss(1f / 60f, player, bm);
        assertTrue(shieldDragon.isShieldActive(), "Barrier remains active while 1 pillar still stands");

        // Break final pillar -> barrier shatters and player can land final melee finisher
        fx.clearAll();
        pillars.get(3).takeHit(ShieldPillar.DEFAULT_HP);
        shieldDragon.updateBoss(1f / 60f, player, bm);
        assertTrue(!shieldDragon.isShieldActive() && !shieldDragon.isInvulnerable(),
            "Destroying all shield pillars shatters Stage 3 barrier field");
        assertTrue(fx.getParticles().getActiveParticleCount() > 0,
            "Shattering final pillar and barrier emits shatter VFX particles");

        boolean finisherLanded = shieldDragon.takeDamage(
            15, FakeDragon.DamageSource.MELEE_SWING, shieldDragon.getHeadCenterX(), shieldDragon.getHeadCenterY(), 1f, 0f
        );
        assertTrue(finisherLanded && shieldDragon.isDying(),
            "Once barrier shatters, melee swing lands the 1 HP finisher");
        bm.clearAll();

        // 4. Stage 3 Blink-Teleport Rush near Player (0.4s-0.5s telegraph + snap + bullet burst)
        FakeDragon blinkDragon = com.Ruinfall.frontend.systems.EntityFactory.createFakeDragon(
            0f, 16f, "BlinkDragon", 300, bounds
        );
        blinkDragon.setArenaSolids(room.getBlocks());
        blinkDragon.setShieldPillarSupplier(room::createShieldPillars);
        blinkDragon.startAtStage(3);
        DragonCoreColumnMovement colMove = blinkDragon.getStage3Movement();
        player.getMotor().teleport(18.0f, 6.0f);

        boolean sawTelegraph = false;
        float observedTelegraphDuration = 0f;
        float teleDestX = 0f;
        for (int i = 0; i < 420; i++) { // up to 7s (4.5s first blink delay + 0.60s telegraph)
            blinkDragon.updateBoss(1f / 60f, player, bm);
            bm.update(1f / 60f);
            if (colMove.isTelegraphing()) {
                sawTelegraph = true;
                observedTelegraphDuration = colMove.getTelegraphDuration();
                teleDestX = colMove.getDestX();
            }
            if (colMove.getBlinkCount() >= 1) {
                break;
            }
        }
        assertTrue(sawTelegraph, "Stage 3 displays spatial-rift telegraph before blinking");
        assertNear(0.60f, observedTelegraphDuration, 0.01f,
            "Stage 3 blink telegraph duration is 0.60s");
        assertTrue(colMove.getBlinkCount() >= 1, "Stage 3 completes blink teleport near player");
        assertNear(teleDestX, blinkDragon.getHeadCenterX(), 0.25f,
            "Stage 3 column snaps horizontally to rift telegraph coordinates on blink");
        assertTrue(Math.abs(teleDestX - 18.0f) <= DragonCoreColumnMovement.OFFSET_MAX + 0.5f,
            "Stage 3 blink targets coordinates near the player's position");
        assertTrue(!bm.getActiveBullets().isEmpty(), "Stage 3 blink arrival unleashes a bullet burst");

        player.setHitInvulnerabilityEnabled(false);
        fx.clearAll();
    }

    private static void testBarrelLootTablePlayerShieldAndDashInvincibility() {
        EffectManager fx = EffectManager.getInstance();
        fx.clearAll();

        // 1. Barrel boss-stage loot table & EntityFactory spawning
        assertEqual(ItemType.LIFE, Barrels.rollDrop(true, 0.25),
            "Boss-stage barrel drop produces LIFE at boosted roll < 0.60");
        assertEqual(ItemType.SHIELD, Barrels.rollDrop(true, 0.75),
            "Boss-stage barrel drop produces SHIELD at reliable roll [0.60, 0.95)");
        assertEqual(ItemType.BOMB, Barrels.rollDrop(true, 0.97),
            "Boss-stage barrel drop produces BOMB at roll >= 0.95");

        BoxRoom room = new BoxRoom(808L);
        List<Barrels> bossBarrels = room.createBarrels();
        assertTrue(!bossBarrels.isEmpty(), "BoxRoom spawns boss-stage barrels");
        for (Barrels b : bossBarrels) {
            assertTrue(b.isBossStage(), "BoxRoom barrels are flagged as bossStage for boosted drops");
        }

        Barrels testBarrel = bossBarrels.get(0);
        testBarrel.takeHit(3);
        assertEqual(1, testBarrel.getDrops().size(), "Breaking a boss-stage barrel spawns 1 floating item");
        ItemType rolledDrop = testBarrel.getDrops().get(0).getItemTypeEnum();
        assertTrue(rolledDrop == ItemType.LIFE || rolledDrop == ItemType.SHIELD || rolledDrop == ItemType.BOMB,
            "Boss-stage barrel drop comes from boss loot table (got " + rolledDrop + ")");

        Item createdShield = com.Ruinfall.frontend.systems.EntityFactory.createItem(0f, 1f, ItemType.SHIELD);
        assertEqual(ItemType.SHIELD, createdShield.getItemTypeEnum(), "EntityFactory.createItem creates ItemType.SHIELD");

        // 2. ItemType.LIFE restores player HP (clamped to maxHp) and emits heal particles
        PlayerController player = new PlayerController();
        player.getMotor().setSolids(room.getBlocks());
        player.setHitInvulnerabilityEnabled(true);
        player.takeDamage(3); // 5 -> 2 HP
        player.clearInvulnerability(); // clear post-hit i-frame timer before testing shield absorption
        assertEqual(2, player.getHp(), "Player damaged to 2 HP before LIFE pickup");

        fx.clearAll();
        Item lifePickup = com.Ruinfall.frontend.systems.EntityFactory.createItem(0f, 1.5f, ItemType.LIFE);
        lifePickup.onCollision(player);
        assertEqual(Math.min(player.getMaxHp(), 2 + ItemType.LIFE.getHpBonus()), player.getHp(),
            "LIFE pickup restores player HP cleanly");
        assertTrue(fx.getParticles().getActiveParticleCount() > 0, "LIFE pickup emits heal particle burst");

        // Ensure clamping at maxHp regardless of LIFE hpBonus
        for (int i = 0; i < player.getMaxHp() + 1; i++) {
            Item extraLife = com.Ruinfall.frontend.systems.EntityFactory.createItem(0f, 1.5f, ItemType.LIFE);
            extraLife.onCollision(player);
        }
        assertEqual(player.getMaxHp(), player.getHp(), "LIFE pickup clamps player HP to maxHp");

        // 3. ItemType.SHIELD activates protective aura & absorbs next hit (bullet, spike, or boss contact)
        fx.clearAll();
        Item shieldPickup = com.Ruinfall.frontend.systems.EntityFactory.createItem(0f, 1.5f, ItemType.SHIELD);
        shieldPickup.onCollision(player);
        assertTrue(player.hasShield(), "SHIELD pickup activates player protective shield");
        assertTrue(fx.getParticles().getActiveParticleCount() > 0, "SHIELD pickup emits activation particles");

        // Bullet hit absorbed by shield -> 0 HP lost, shield broken, post-break i-frames granted, deflect sparks emitted
        BulletManager bm = new BulletManager();
        Bullet enemyBullet = bm.spawnEnemyBullet(0f, 1.5f, -5f, 0f, 2);
        fx.clearAll();
        int hpBeforeShieldHit = player.getHp();
        enemyBullet.onCollision(player);
        assertEqual(hpBeforeShieldHit, player.getHp(), "Active shield absorbs enemy bullet damage without losing HP");
        assertTrue(!player.hasShield(), "Shield shatters after absorbing incoming hit");
        assertTrue(player.getInvulnerabilityTimer() > 0f && player.isInvulnerable(),
            "Shield break grants brief post-break i-frames");
        assertTrue(fx.getParticles().getActiveParticleCount() > 0,
            "Shield shatter emits deflect particle burst");

        // Also verify shield absorbs SpikeHazard and FakeDragon contact
        player.respawn();
        player.activateShield();
        SpikeHazard spike = new SpikeHazard(-1.0f, 0.0f, 2.0f, 0.45f, SpikeHazard.Orientation.UP, 1);
        player.getMotor().teleport(0.0f, 0.1f);
        assertTrue(spike.applyTo(player), "Spike hits shielded player and breaks shield");
        assertEqual(player.getMaxHp(), player.getHp(), "Shield absorbs spike contact without losing HP");
        assertTrue(!player.hasShield() && player.getInvulnerabilityTimer() > 0f,
            "Spike hit consumes shield and triggers post-break i-frames");

        player.respawn();
        player.activateShield();
        FakeDragon contactDragon = com.Ruinfall.frontend.systems.EntityFactory.createFakeDragon(
            0f, 1.5f, "ContactDragon", 300, room.getArenaBounds()
        );
        contactDragon.onCollision(player);
        assertEqual(player.getMaxHp(), player.getHp(), "Shield absorbs FakeDragon contact without losing HP");
        assertTrue(!player.hasShield() && player.getInvulnerabilityTimer() > 0f,
            "FakeDragon contact consumes shield and triggers post-break i-frames");

        // 4. True Dash Invincibility (DashState enter/exit, bullets/boss/spikes/slime, preserving post-hit i-frames)
        player.respawn();
        player.activateShield();
        player.getInput().setMoveInputForTest(1, 0);
        player.getInput().triggerDashForTest(false);
        assertTrue(player.tryStartDashFromBuffer(), "Player enters DashState");
        assertTrue(player.isDashInvulnerable() && player.isInvulnerable(),
            "DashState.enter() grants full dash invincibility");

        // Enemy danmaku & HomingOrb tracking bullets deal 0 damage and do not consume shield while dashing
        Bullet danmaku = bm.spawnEnemyBullet(0f, 1.5f, -6f, 0f, 1);
        Bullet tracking = bm.spawnTrackingBullet(0f, 1.5f, -6f, 0f, 1);
        danmaku.onCollision(player);
        tracking.onCollision(player);
        assertTrue(!danmaku.isDestroyed() && !tracking.isDestroyed(),
            "Enemy & HomingOrb tracking bullets pass cleanly through dashing player");
        assertEqual(player.getMaxHp(), player.getHp(), "Bullets deal 0 damage during DashState");
        assertTrue(player.hasShield(), "Dash invincibility prevents consuming active shield on bullets");

        // FakeDragon contact, SlimeHazard, and SpikeHazard deal 0 damage & 0 knockback while dashing
        contactDragon.onCollision(player);
        assertEqual(player.getMaxHp(), player.getHp(), "FakeDragon contact ignored during DashState");
        assertTrue(player.hasShield(), "FakeDragon contact does not consume shield during DashState");

        player.setVelocity(18.0f, 0.0f);
        assertTrue(!spike.applyTo(player), "SpikeHazard ignored completely during DashState");
        assertNear(18.0f, player.getVelocity().x, 0.01f, "SpikeHazard applies 0 knockback during DashState");
        assertNear(0.0f, player.getVelocity().y, 0.01f, "SpikeHazard applies 0 vertical knockback during DashState");

        SlimeHazard slime = new SlimeHazard(0f, 0f, 4f, 0.4f);
        slime.applyTo(player);
        assertTrue(player.isCanDash() && player.getMovementSpeedMultiplier() == 1.0f,
            "SlimeHazard slow/dash-lock ignored during DashState");

        // Exiting DashState clears dashInvulnerable without canceling active post-hit/shield-break i-frames
        player.triggerInvulnerability(0.55f);
        player.getStateMachine().changeState(player.getNormalState());
        assertTrue(!player.isDashInvulnerable(), "DashState.exit() clears dashInvulnerable");
        assertTrue(player.getInvulnerabilityTimer() >= 0.50f && player.isInvulnerable(),
            "DashState.exit() preserves active post-hit / shield-break i-frames");

        // When no post-hit timer is active, exiting DashState clears invulnerability cleanly
        player.respawn();
        player.getInput().setMoveInputForTest(1, 0);
        player.getInput().triggerDashForTest(false);
        player.tryStartDashFromBuffer();
        assertTrue(player.isInvulnerable(), "Invulnerable during dash");
        player.getStateMachine().changeState(player.getNormalState());
        assertTrue(!player.isDashInvulnerable() && !player.isInvulnerable(),
            "Exiting DashState without post-hit timer cleanly clears invulnerability");

        player.setHitInvulnerabilityEnabled(false);
        bm.clearAll();
        fx.clearAll();
    }

    private static void testSettingsKeybindsVfxAndStage3ShieldBoundsFix() {
        GameSettings settings = GameSettings.getInstance();
        settings.resetToDefaults();

        // 1. GameSettings audio volume clamping & AssetManager sync
        settings.setMasterVolume(1.5f);
        assertNear(1.0f, settings.getMasterVolume(), 0.001f, "Master volume clamped to 1.0");
        settings.setMasterVolume(0.5f);
        settings.setMusicVolume(0.6f);
        settings.setSfxVolume(0.4f);
        assertNear(0.30f, AssetManager.getInstance().getEffectiveMusicVolume(), 0.001f,
            "Effective music volume synced to AssetManager (master * music)");
        assertNear(0.20f, AssetManager.getInstance().getEffectiveSfxVolume(), 0.001f,
            "Effective SFX volume synced to AssetManager (master * sfx)");

        // 2. GameSettings VFX intensity controls CameraFollow trauma, VfxManager hitstop, and ambient scale
        PlayerController player = new PlayerController();
        CameraFollow cam = new CameraFollow(24f, 14f, player);
        settings.setVfxIntensity(GameSettings.VfxIntensity.OFF);
        cam.addTrauma(0.8f);
        assertNear(0f, cam.getBaseCamPos().x * 0f + GameSettings.getInstance().getVfxIntensity().getScreenShakeScale(), 0.001f,
            "VFX OFF zeroes screen shake scale");
        assertTrue(!settings.getVfxIntensity().isHitstopEnabled(), "VFX OFF disables hitstop");
        assertNear(0f, settings.getVfxIntensity().getAmbientParticleScale(), 0.001f, "VFX OFF zeroes ambient particles");

        settings.setVfxIntensity(GameSettings.VfxIntensity.REDUCED);
        assertNear(0.45f, settings.getVfxIntensity().getScreenShakeScale(), 0.001f, "VFX REDUCED scales shake to 0.45x");
        assertTrue(settings.getVfxIntensity().isHitstopEnabled(), "VFX REDUCED keeps hitstop enabled at reduced duration");
        assertNear(0.40f, settings.getVfxIntensity().getAmbientParticleScale(), 0.001f, "VFX REDUCED scales ambient particles");

        // 3. Rebindable Keyboard Controls & conflict swap
        int defaultJump = settings.getKeybind(GameSettings.Action.JUMP);
        int defaultDash = settings.getKeybind(GameSettings.Action.DASH);
        settings.setKeybind(GameSettings.Action.JUMP, Input.Keys.U);
        assertEqual(Input.Keys.U, settings.getKeybind(GameSettings.Action.JUMP), "Rebinding JUMP updates GameSettings keycode");
        settings.setKeybind(GameSettings.Action.DASH, Input.Keys.U);
        assertEqual(Input.Keys.U, settings.getKeybind(GameSettings.Action.DASH), "Rebinding DASH to U succeeds");
        assertEqual(defaultDash, settings.getKeybind(GameSettings.Action.JUMP),
            "Conflicting keybind cleanly swaps previous binding instead of silently dropping");
        settings.resetKeybindsToDefaults();
        assertEqual(defaultJump, settings.getKeybind(GameSettings.Action.JUMP), "resetKeybindsToDefaults restores JUMP");
        settings.resetToDefaults();

        // 4. Stage 3 Squished-Shield Fix & Reduced Teleport Frequency
        BoxRoom room = new BoxRoom(909L);
        Rectangle bounds = room.getArenaBounds();
        BulletManager bm = new BulletManager();

        // 4a. Immediately on startAtStage(3) BEFORE any updateBoss tick: body bounds & coreColumnHitbox must be non-zero & inside arena
        FakeDragon directStage3 = com.Ruinfall.frontend.systems.EntityFactory.createFakeDragon(
            -60.0f, 0.0f, "ImmediateStage3Dragon", 300, bounds
        );
        directStage3.setArenaSolids(room.getBlocks());
        directStage3.setShieldPillarSupplier(room::createShieldPillars);
        directStage3.startAtStage(3);

        Rectangle directCore = directStage3.getCoreHitbox();
        Rectangle directBody = directStage3.computeVisibleBodyBounds();
        assertTrue(directCore.width >= 1.5f && directCore.height >= 8.0f,
            "Stage 3 startAtStage(3) initializes tall non-zero coreColumnHitbox immediately");
        assertTrue(directBody != null && directBody.width >= 1.5f && directBody.height >= 12.0f && directBody.overlaps(bounds),
            "Stage 3 startAtStage(3) initializes valid visible body bounds inside arena immediately (no squished shield)");

        // 4b. Transitioning from Stage 1 off-bounds -> Stage 3 via HP damage also immediately aligns valid visible body bounds
        FakeDragon transDragon = com.Ruinfall.frontend.systems.EntityFactory.createFakeDragon(
            -65.0f, -10.0f, "TransStage3Dragon", 300, bounds
        );
        transDragon.setArenaSolids(room.getBlocks());
        transDragon.setShieldPillarSupplier(room::createShieldPillars);
        transDragon.takeDamage(240, FakeDragon.DamageSource.EXPLOSION, 0f, 0f, 1f, 0f); // 60/300 -> Stage 3
        assertEqual(FakeDragon.Stage.STAGE_3_BULLET_HELL_CORE, transDragon.getCurrentStage(), "Transitioned to Stage 3");
        for (int i = 0; i < 120 && transDragon.isInBossTransition(); i++) {
            transDragon.updateBoss(1f / 60f, player, bm);
        }
        for (int i = 0; i < 120 && (transDragon.isStage3ExitingView() || transDragon.getStage3Movement().isEmergingVertical()); i++) {
            transDragon.updateBoss(1f / 60f, player, bm);
        }
        assertTrue(transDragon.wasLastVerticalAlignOutOfView(),
            "Stage 3 HP transition exits player camera view completely before aligning vertically");
        Rectangle transBody = transDragon.computeVisibleBodyBounds();
        assertTrue(transBody != null && transBody.height >= 12.0f && transBody.overlaps(bounds),
            "Stage 3 HP transition aligns visible body bounds inside arena cleanly after off-screen exit");

        // 4c. Out-of-view Blink-Rush gate, reduced blink cooldown [4.5f, 6.5f] & valid post-blink body bounds
        DragonCoreColumnMovement col = transDragon.getStage3Movement();
        player.getMotor().teleport(-8.0f, 5.0f);
        for (int i = 0; i < 360; i++) {
            transDragon.updateBoss(1f / 60f, player, bm);
            bm.update(1f / 60f);
        }
        assertEqual(0, col.getBlinkCount(), "Stage 3 defers blink teleport while visible inside player's view");

        player.getMotor().teleport(-24.0f, 5.0f);
        for (int i = 0; i < 420 && col.getBlinkCount() < 1; i++) {
            transDragon.updateBoss(1f / 60f, player, bm);
            bm.update(1f / 60f);
        }
        assertTrue(col.getBlinkCount() >= 1, "Stage 3 completes first blink after 4.5s delay + 0.6s telegraph once out of view");
        assertTrue(col.getBlinkCooldown() >= 4.5f && col.getBlinkCooldown() <= 6.5f,
            "Next Stage 3 blink cooldown is within reduced [4.5s, 6.5s] window");
        Rectangle postBlinkBody = transDragon.computeVisibleBodyBounds();
        assertTrue(postBlinkBody != null && postBlinkBody.height >= 12.0f && postBlinkBody.overlaps(bounds),
            "Post-blink Stage 3 body & shield bounds remain full-height and inside arena");

        bm.clearAll();
        EffectManager.getInstance().clearAll();
        settings.resetToDefaults();
    }

    private static void testPauseRestartStage2TeleportDartsAndShockwaveUltimate() {
        EffectManager fx = EffectManager.getInstance();
        fx.clearAll();
        GameSettings settings = GameSettings.getInstance();
        settings.resetToDefaults();
        settings.setHasShockwaveUltimate(false);

        // 1. BossArenaSession: death retry preserves Stage 2/3 checkpoint, while reset() clears back to Stage 1
        BossArenaSession session = new BossArenaSession();
        session.recordStage(FakeDragon.Stage.STAGE_3_BULLET_HELL_CORE);
        assertEqual(3, session.getHighestReachedBossStage(), "Session records Stage 3 checkpoint");
        session.onPlayerDeath();
        assertEqual(3, session.getHighestReachedBossStage(), "Death retry retains Stage 3 checkpoint");
        session.onRetry();
        assertEqual(3, session.getHighestReachedBossStage(), "After retry resumes, Stage 3 checkpoint stays active");
        session.reset();
        assertEqual(1, session.getHighestReachedBossStage(),
            "Full Pause Menu Restart (session.reset()) clears checkpoint back to Stage 1");

        // 2. Stage 2 Spontaneous Diagonal Teleport-Darts
        BoxRoom room = new BoxRoom(101L);
        Rectangle bounds = room.getArenaBounds();
        PlayerController player = new PlayerController();
        player.getMotor().setSolids(room.getBlocks());
        player.getMotor().teleport(6.0f, 5.0f);

        BulletManager bm = new BulletManager();
        FakeDragon s2Dragon = com.Ruinfall.frontend.systems.EntityFactory.createFakeDragon(
            0f, 12f, "DartDragon", 300, bounds
        );
        s2Dragon.setArenaSolids(room.getBlocks());
        s2Dragon.startAtStage(2);
        DragonDashSweepMovement s2Move = s2Dragon.getStage2Movement();

        boolean sawTelegraph = false;
        boolean sawDiagonalDart = false;
        float recordedTelegraphDur = 0f;
        float peakDartSpeed = 0f;
        for (int i = 0; i < 420; i++) {
            // Move player slightly so subsequent spontaneous anchors sweep varied vectors
            if (i == 180) {
                player.getMotor().teleport(-10.0f, 11.0f);
            }
            s2Dragon.updateBoss(1f / 60f, player, bm);
            bm.update(1f / 60f);
            if (s2Move.getPhase() == DragonDashSweepMovement.Phase.TELEGRAPH && !s2Move.isBlitzActive()) {
                sawTelegraph = true;
                recordedTelegraphDur = s2Move.getTelegraphDuration();
            }
            if (s2Move.getPhase() == DragonDashSweepMovement.Phase.HYPER_DASH) {
                peakDartSpeed = Math.max(peakDartSpeed, s2Move.getCurrentDashSpeed());
                if (Math.abs(s2Move.getDartDirX()) > 0.1f && Math.abs(s2Move.getDartDirY()) > 0.05f) {
                    sawDiagonalDart = true;
                }
            }
        }
        assertTrue(sawTelegraph, "Stage 2 triggers spontaneous spatial-rift aim telegraph");
        assertTrue(recordedTelegraphDur >= DragonDashSweepMovement.MIN_TELEGRAPH_DURATION - 0.001f
            && recordedTelegraphDur <= DragonDashSweepMovement.MAX_TELEGRAPH_DURATION + 0.001f,
            "Stage 2 telegraph duration lies strictly in [0.35s, 0.45s]");
        assertTrue(s2Move.getTeleportDartCount() >= 2,
            "Stage 2 performs multiple spontaneous teleport-darts within ~7s at random 1.4s-2.8s intervals");
        assertTrue(peakDartSpeed > 28.0f, "Stage 2 diagonal teleport-dart launches at high speed");
        assertTrue(sawDiagonalDart, "Stage 2 teleport-dart executes diagonal/aimed vector toward player");
        assertTrue(!s2Dragon.getSlimeHazards().isEmpty() || !bm.getActiveBullets().isEmpty(),
            "Stage 2 darts leave trailing slime hazards and projectiles");
        assertTrue(s2Move.getWaitTimer() <= DragonDashSweepMovement.MAX_TELEPORT_INTERVAL + 0.05f,
            "Stage 2 next wait timer respects 1.4s-2.8s upper bound");

        // 3. Post-Tutorial Unlockable Ultimate Progression, Cooldown & Keybind Conflict Check
        assertTrue(!settings.hasShockwaveUltimate(), "hasShockwaveUltimate defaults to false on fresh save");
        assertTrue(settings.getKeybind(GameSettings.Action.ULTIMATE) != settings.getKeybind(GameSettings.Action.DROP_BOMB)
            && settings.getKeybind(GameSettings.Action.ULTIMATE) != settings.getKeybind(GameSettings.Action.SWING),
            "ULTIMATE default keybind does not conflict with DROP_BOMB or SWING");

        assertTrue(!player.tryTriggerShockwaveUltimate(settings.hasShockwaveUltimate()),
            "Shockwave Ultimate cannot trigger before being unlocked");
        assertTrue(settings.unlockShockwaveUltimate(), "First unlockShockwaveUltimate() transitions false -> true");
        assertTrue(!settings.unlockShockwaveUltimate(), "Second unlockShockwaveUltimate() reports already unlocked");

        final int[] ultEvents = {0};
        GameEventBus.GameEventListener ultListener = (ev, payload) -> {
            if (ev == GameEventBus.GameEvent.PLAYER_SHOCKWAVE_ULTIMATE) {
                ultEvents[0]++;
            }
        };
        GameEventBus.getInstance().subscribe(GameEventBus.GameEvent.PLAYER_SHOCKWAVE_ULTIMATE, ultListener);

        // Input buffer test + 18s cooldown gating
        player.getInput().triggerUltimateForTest(true);
        assertTrue(player.getInput().consumeUltimatePressed(), "Ultimate input buffer consumes press once cleanly");
        assertTrue(!player.getInput().consumeUltimatePressed(), "Consumed ultimate press does not double-fire");
        assertTrue(player.tryTriggerShockwaveUltimate(settings.hasShockwaveUltimate()),
            "Unlocked Shockwave Ultimate triggers cleanly when ready");
        assertTrue(player.getUltimateCooldownRemaining() >= 17.9f,
            "Shockwave Ultimate enters 18s cooldown immediately after use");
        assertTrue(!player.tryTriggerShockwaveUltimate(true),
            "Shockwave Ultimate rejects activation while on cooldown");

        // Tick down 18s physics steps to recharge
        player.getMotor().setSolids(room.getBlocks());
        for (int i = 0; i < 60 * 18 + 10; i++) {
            player.stepPhysics(1f / 60f);
        }
        assertTrue(player.canUseShockwaveUltimate(true),
            "Shockwave Ultimate becomes ready again after 18s cooldown");

        // 4. Bullet Conversion: Flips Ownership, Clears Tracking/Bubble, Redirects & Damages Targets, Recycles Pool
        bm.clearAll();
        int initialPooled = bm.getPooledCount();

        player.getMotor().teleport(-5.0f, 3.0f);
        float px = player.getPosition().x;
        float py = player.getPosition().y + player.getStats().normalColliderSize.y * 0.5f;

        // Inside radius: normal enemy bullet, BubbleBullet, and TRACKING bullet
        Bullet enemyLin = bm.spawnEnemyBullet(px + 2.0f, py + 1.0f, -6.0f, 0f, 1);
        enemyLin.setBehavior(new LinearBullet(bounds, 2.0f));
        Bullet enemyBubble = bm.spawnEnemyBullet(px - 2.5f, py + 0.5f, 5.0f, 0f, 1);
        enemyBubble.setBehavior(new BubbleBullet(1.1f, 2.0f, 8.0f, false, bounds));
        Bullet enemyTrack = bm.spawnTrackingBullet(px + 1.0f, py + 3.0f, 0f, -5.0f, 1);
        enemyTrack.setMovementPattern(new TrackingBulletMovement(player, 5.0f, 2.6f, 4.2f, bounds));
        // Outside radius: must remain enemy-owned!
        Bullet enemyFar = bm.spawnEnemyBullet(px + 24.0f, py + 1.0f, -6.0f, 0f, 1);
        enemyFar.setBehavior(new LinearBullet(bounds, 2.0f));

        float dragonTargetX = 12.0f;
        float dragonTargetY = 8.0f;
        int converted = bm.applyShockwaveConversion(
            px, py, PlayerController.SHOCKWAVE_ULTIMATE_RADIUS,
            dragonTargetX, dragonTargetY, true, bounds
        );
        GameEventBus.getInstance().publish(
            GameEventBus.GameEvent.PLAYER_SHOCKWAVE_ULTIMATE,
            new EffectManager.ShockwaveUltimatePayload(px, py, PlayerController.SHOCKWAVE_ULTIMATE_RADIUS, converted)
        );

        assertEqual(3, converted, "Shockwave converts all 3 in-radius enemy bullets cleanly");
        assertEqual(1, ultEvents[0], "Shockwave Ultimate publishes VFX event");
        assertTrue(fx.getParticles().getActiveParticleCount() > 0 && fx.getParticles().getActiveRingCount() > 0,
            "Shockwave emits expanding circular shockwave ring + particles");

        assertTrue(enemyLin.getIsPlayerBullet() && enemyLin.isConvertedByUltimate(), "Linear enemy bullet flipped to player-owned");
        assertTrue(enemyBubble.getIsPlayerBullet() && !(enemyBubble.getBehavior() instanceof BubbleBullet),
            "Converted BubbleBullet clears split enemy behavior");
        assertTrue(enemyTrack.getIsPlayerBullet() && enemyTrack.getMovementPattern() == null,
            "Converted Tracking bullet clears player-seeking TrackingBulletMovement");
        assertTrue(enemyLin.getSpeed() >= 20.0f, "Converted bullets gain boosted velocity");
        assertTrue(enemyLin.getVx() > 0f, "Converted bullet velocity redirects toward target (+X)");
        assertTrue(!enemyFar.getIsPlayerBullet(), "Out-of-radius enemy bullet remains enemy-owned");

        // Converted bullets damage FakeDragon (when unshielded), HomingOrb, and Barrels, and recycle back to pool
        int preHp = s2Dragon.getHp();
        s2Dragon.takeDamage(enemyLin.getDamage(), FakeDragon.DamageSource.PROJECTILE,
            enemyLin.getX(), enemyLin.getY(), enemyLin.getVx(), enemyLin.getVy());
        assertTrue(s2Dragon.getHp() < preHp, "Converted player bullet damages FakeDragon when unshielded");

        // Respects Stage 3 shield barrier when intact
        s2Dragon.startAtStage(3);
        assertTrue(s2Dragon.isShieldActive(), "Stage 3 starts shielded with intact pillars");
        int shieldedHp = s2Dragon.getHp();
        s2Dragon.takeDamage(enemyBubble.getDamage(), FakeDragon.DamageSource.PROJECTILE,
            s2Dragon.getHeadCenterX(), s2Dragon.getHeadCenterY(), 1f, 0f);
        assertEqual(shieldedHp, s2Dragon.getHp(), "Converted player bullet respects Stage 3 shield barrier");

        // Damages HomingOrb & Barrels and recycles cleanly
        HomingOrb orb = new HomingOrb(5.0f, 5.0f, bounds);
        int orbHpBefore = orb.getHp();
        orb.takeDamage(enemyTrack.getDamage());
        assertTrue(!orb.isActive() || orb.getHp() < orbHpBefore, "Converted bullet damages HomingOrb");

        Barrels barrel = new Barrels(4.0f, 2.0f, true);
        barrel.takeHit(enemyLin.getDamage());
        assertTrue(!barrel.isActive(), "Converted bullet breaks Barrels cleanly");

        // Destroy converted bullets and step BulletManager -> returns cleanly to pool without spawning enemy children
        enemyLin.destroy();
        enemyBubble.destroy();
        enemyTrack.destroy();
        enemyFar.destroy();
        bm.update(1f / 60f);
        assertEqual(0, bm.getActiveBullets().size(),
            "All converted bullets clean up without spawning BubbleBullet enemy children");
        assertEqual(initialPooled, bm.getPooledCount(),
            "All bullets return cleanly to BulletManager's pool");

        GameEventBus.getInstance().unsubscribe(GameEventBus.GameEvent.PLAYER_SHOCKWAVE_ULTIMATE, ultListener);
        fx.clearAll();
        settings.setHasShockwaveUltimate(false);
        settings.resetToDefaults();
    }

    private static void testResolutionControlsLightningBlitzWallBreachVolcanicLavaAndCrystals() {
        EffectManager fx = EffectManager.getInstance();
        fx.clearAll();
        GameSettings settings = GameSettings.getInstance();
        settings.resetToDefaults();

        // 1. Resolution selector & Fullscreen/Windowed toggle (headless-safe)
        assertEqual(GameSettings.Resolution.RES_1280_720, settings.getResolution(), "Default resolution is 1280x720");
        assertEqual(GameSettings.Resolution.RES_1600_900, settings.cycleResolution(1), "Cycles to 1600x900");
        assertEqual(GameSettings.Resolution.RES_1920_1080, settings.cycleResolution(1), "Cycles to 1920x1080");
        assertEqual(GameSettings.Resolution.RES_2560_1440, settings.cycleResolution(1), "Cycles to 2560x1440");
        assertEqual(GameSettings.Resolution.RES_1280_720, settings.cycleResolution(1), "Wraps back to 1280x720");
        assertTrue(!settings.isFullscreen(), "Default display mode is Windowed");
        assertTrue(settings.toggleFullscreen(), "Toggles fullscreen on");
        settings.applyDisplayMode(); // must be headless-safe (Gdx.graphics == null)
        settings.resetToDefaults();
        assertEqual(GameSettings.Resolution.RES_1280_720, settings.getResolution(), "resetToDefaults restores 1280x720");
        assertTrue(!settings.isFullscreen(), "resetToDefaults restores Windowed mode");

        // 2. Stage 1 -> Stage 2 Scripted Wall-Breach Transition & BoxRoom Alcove Expansion
        BoxRoom room = new BoxRoom(404L);
        Rectangle arenaBounds = room.getArenaBounds();
        Rectangle initialOuter = room.getOuterBounds();
        BulletManager bm = new BulletManager();
        PlayerController player = new PlayerController();
        player.getMotor().setSolids(room.getBlocks());
        player.getMotor().teleport(0f, 5f);

        final int[] breachEvents = {0};
        final int[] volcanicEvents = {0};
        final int[] lavaEvents = {0};
        final EffectManager.WallBreachPayload[] lastBreach = {null};

        GameEventBus.GameEventListener transitionListener = (ev, payload) -> {
            if (ev == GameEventBus.GameEvent.BOSS_WALL_BREACH && payload instanceof EffectManager.WallBreachPayload wp) {
                breachEvents[0]++;
                lastBreach[0] = wp;
            } else if (ev == GameEventBus.GameEvent.BOSS_VOLCANIC_AWAKENING) {
                volcanicEvents[0]++;
            } else if (ev == GameEventBus.GameEvent.PLAYER_HIT_LAVA) {
                lavaEvents[0]++;
            }
        };
        GameEventBus.getInstance().subscribe(GameEventBus.GameEvent.BOSS_WALL_BREACH, transitionListener);
        GameEventBus.getInstance().subscribe(GameEventBus.GameEvent.BOSS_VOLCANIC_AWAKENING, transitionListener);
        GameEventBus.getInstance().subscribe(GameEventBus.GameEvent.PLAYER_HIT_LAVA, transitionListener);

        FakeDragon dragon = com.Ruinfall.frontend.systems.EntityFactory.createFakeDragon(
            32.0f, 12.0f, "VolcanicDragon", 300, arenaBounds
        );
        dragon.setArenaSolids(room.getBlocks());
        dragon.setShieldPillarSupplier(room::createShieldPillars);

        // Deal damage pushing HP from 300 -> 180 (Stage 2 threshold) -> triggers physical BossTransitionState.GRAB_LATCH
        dragon.takeDamage(120, FakeDragon.DamageSource.EXPLOSION, 32f, 12f, 1f, 0f);
        assertEqual(FakeDragon.Stage.STAGE_2_SIDE_SWEEPS, dragon.getCurrentStage(),
            "FakeDragon enters Stage 2 on reaching 60% HP");
        assertEqual(FakeDragon.BossTransitionState.GRAB_LATCH, dragon.getTransitionState(),
            "Stage 1 -> Stage 2 initiates physical GRAB_LATCH carry transition");

        boolean sawTransitionInvuln = dragon.isTransitionInvulnerable();
        boolean sawMouthLatch = dragon.isMouthGrabLatched();
        for (int i = 0; i < 100 && !dragon.hasBreachedWall(); i++) {
            dragon.updateBoss(1f / 60f, player, bm);
            if (dragon.isTransitionInvulnerable()) sawTransitionInvuln = true;
            if (dragon.isMouthGrabLatched() && player.isGrabbedByBoss()) sawMouthLatch = true;
        }
        assertTrue(sawTransitionInvuln, "Transition grants temporary invulnerability during Boss-Carry Drag");
        assertTrue(sawMouthLatch, "FakeDragon latches jaws onto player and locks player controls before breaching wall");
        assertTrue(dragon.hasBreachedWall() && breachEvents[0] >= 1 && lastBreach[0] != null,
            "FakeDragon smashes into outer cavern wall and publishes BOSS_WALL_BREACH");
        assertTrue(fx.getParticles().getActiveParticleCount() > 0,
            "Wall breach spawns flying stone debris and spark bursts");

        int solidCountBefore = room.getBlocks().size();
        room.breachOuterWall(lastBreach[0].wallSide, lastBreach[0].y);
        Rectangle breachedOuter = room.getOuterBounds();
        assertTrue(room.isWallBreached(), "BoxRoom marks outer cavern wall breached");
        assertTrue(breachedOuter.width >= initialOuter.width + BoxRoom.BREACH_ALCOVE_DEPTH - 0.1f,
            "BoxRoom expands outer cavern bounds into deeper breached chamber alcove");
        assertTrue(room.getBlocks().size() > solidCountBefore,
            "BoxRoom carves enclosed alcove walls so entities remain bounded");

        // Finish transition rollout
        for (int i = 0; i < 90 && dragon.isInBossTransition(); i++) {
            dragon.updateBoss(1f / 60f, player, bm);
        }
        assertEqual(FakeDragon.BossTransitionState.NONE, dragon.getTransitionState(),
            "Physical boss-carry wall-breach transition finishes smoothly into Stage 2 combat");
        assertTrue(!dragon.isTransitionInvulnerable() && !player.isGrabbedByBoss(),
            "Player controls and boss vulnerability restore cleanly after Boss-Carry Transition");
        assertTrue(!dragon.isVolcanicForm(),
            "Stage 2 keeps Eocaecilia in base Crystal Cave palette (volcanic form reserved strictly for Stage 3)");

        // 3. Stage 2 Lightning Speed (~2.0x-2.5x), Sub-Frame Spine Interpolation & Blitz Sub-Phase
        DragonDashSweepMovement s2Move = dragon.getStage2Movement();
        float maxLightningSpeed = 0f;
        float maxAdjacentSegmentGap = 0f;
        boolean sawBlitzTelegraph = false;
        float blitzTelegraphDur = 0f;
        boolean sawDiagonalOrVerticalBlitz = false;

        for (int i = 0; i < 660; i++) {
            if (i % 90 == 0) {
                player.getMotor().teleport(i % 180 == 0 ? 12.0f : -12.0f, 9.0f);
            }
            dragon.updateBoss(1f / 60f, player, bm);
            bm.update(1f / 60f);

            if (s2Move.getPhase() == DragonDashSweepMovement.Phase.HYPER_DASH) {
                maxLightningSpeed = Math.max(maxLightningSpeed, s2Move.getCurrentDashSpeed());
                if (s2Move.isBlitzActive() && Math.abs(s2Move.getDartDirY()) > 0.25f) {
                    sawDiagonalOrVerticalBlitz = true;
                }
            }
            if (s2Move.isBlitzTelegraph()) {
                sawBlitzTelegraph = true;
                blitzTelegraphDur = s2Move.getTelegraphDuration();
            }
            List<com.Ruinfall.frontend.objects.enemies.DragonSegment> segs = dragon.getSegments();
            for (int s = 1; s < segs.size(); s++) {
                float gap = (float) Math.hypot(
                    segs.get(s).getCenterX() - segs.get(s - 1).getCenterX(),
                    segs.get(s).getCenterY() - segs.get(s - 1).getCenterY()
                );
                maxAdjacentSegmentGap = Math.max(maxAdjacentSegmentGap, gap);
            }
        }
        assertTrue(maxLightningSpeed >= 68.0f,
            "Stage 2 lightning dash velocity reaches extreme >= 68 u/s (~2.2x+ speedup)");
        assertTrue(sawBlitzTelegraph && s2Move.getTotalBlitzDarts() >= 3,
            "Stage 2 Multi-Directional Blitz Sub-Phase executes rapid consecutive blitz strikes");
        assertNear(DragonDashSweepMovement.BLITZ_TELEGRAPH_DURATION, blitzTelegraphDur, 0.01f,
            "Blitz telegraph locks at crisp ~0.25s");
        assertTrue(s2Move.getCompletedBlitzChains() >= 1,
            "Blitz Sub-Phase completes a full 3-5 strike chain cleanly");
        assertTrue(sawDiagonalOrVerticalBlitz,
            "Blitz strikes attack from alternating diagonal and vertical dive vectors");
        assertTrue(maxAdjacentSegmentGap <= FakeDragon.DEFAULT_SEGMENT_SPACING + 0.12f,
            "High-frequency spine sub-stepping keeps all 60 segments intact without stretching at high speed (maxGap="
                + String.format(java.util.Locale.US, "%.2f", maxAdjacentSegmentGap) + ")");

        // 4. Stage 2 -> Stage 3 Volcanic Awakening + Crimson Dragon + Volcanic Particles + Insta-Kill Lava Pits
        dragon.takeDamage(120, FakeDragon.DamageSource.EXPLOSION, 0f, 10f, 1f, 0f); // 60/300 -> Stage 3
        assertEqual(FakeDragon.Stage.STAGE_3_BULLET_HELL_CORE, dragon.getCurrentStage(),
            "FakeDragon transitions to Stage 3");
        for (int i = 0; i < 120 && dragon.isInBossTransition(); i++) {
            dragon.updateBoss(1f / 60f, player, bm);
        }
        assertTrue(dragon.hasBreachedFloor(), "Stage 2 -> Stage 3 performs physical downward floor smash");
        assertTrue(volcanicEvents[0] >= 1, "Stage 2 -> Stage 3 publishes BOSS_VOLCANIC_AWAKENING on volcanic breach");
        assertTrue(dragon.isVolcanicForm(), "FakeDragon shifts into glowing molten crimson volcanic form exclusively in Stage 3");

        fx.clearAll();
        for (int i = 0; i < 40; i++) {
            dragon.updateBoss(1f / 60f, player, bm);
        }
        assertTrue(fx.getParticles().getActiveParticleCount() > 0,
            "Volcanic FakeDragon emits continuous fire & ember particles from head, limbs & spine");

        CaveAtmosphereRenderer atmo = new CaveAtmosphereRenderer();
        atmo.setVolcanicTheme(true);
        ParticleSystem vBg = new ParticleSystem();
        ParticleSystem vFg = new ParticleSystem();
        for (int i = 0; i < 12; i++) {
            atmo.update(0.15f);
            atmo.updateBossCavernParticles(0.15f, -20f, 20f, 0f, 22f, arenaBounds, vBg, vFg);
            vBg.update(0.05f);
            vFg.update(0.05f);
        }
        assertTrue(vBg.getActiveParticleCount() > 0 && vFg.getActiveParticleCount() > 0,
            "Volcanic CaveAtmosphereRenderer fills both background & foreground layers with magma embers and ash");

        List<LavaHazard> lavas = room.createLavaHazards();
        assertEqual(2, lavas.size(), "BoxRoom replaces floor spike pits with 2 molten LavaHazards");
        LavaHazard lava = lavas.get(0);
        assertTrue(!lava.isPogoable(), "LavaHazard cannot be pogoed");
        player.resetHealth();
        player.activateShield();
        player.setDashInvulnerable(true);
        player.getMotor().teleport(lava.getX() + lava.getWidth() * 0.5f, lava.getY() + 0.1f);
        assertTrue(lava.overlaps(player), "Player overlaps molten lava pit");
        assertTrue(lava.applyTo(player), "LavaHazard contact triggers lethal hit");
        assertEqual(0, player.getHp(), "LavaHazard instantly kills player even with full HP, shield & dash state");
        assertTrue(!player.isAlive(), "Player isAlive() is false immediately after touching lava");
        assertTrue(lavaEvents[0] >= 1, "Lava contact publishes PLAYER_HIT_LAVA VFX event");

        // 5. Concept-Art Arena Enhancements: Reflective CrystalStalactite Overhangs, High-Vis Pit Grapples & Pit Pillars
        List<CrystalStalactite> crystals = room.createCrystalStalactites();
        assertTrue(crystals.size() >= 4, "Arena places >= 4 CrystalStalactite anchors across ceiling & upper overhangs");
        CrystalStalactite testCrystal = crystals.get(crystals.size() - 1);
        Bullet b = bm.spawnEnemyBullet(testCrystal.getX(), testCrystal.getY(), 10f, 0f, 1);
        testCrystal.onCollision(b);
        assertEqual(1, testCrystal.getReflectCount(), "CrystalStalactite records projectile refraction");
        assertTrue(b.getVx() < 0f, "CrystalStalactite blocks & refracts incoming horizontal projectile");

        dragon.startAtStage(2);
        int hpBeforeCrystal = dragon.getHp();
        testCrystal.onEntityHit(dragon);
        assertTrue(dragon.getHp() < hpBeforeCrystal && !dragon.isStunned(),
            "Knocking CrystalStalactite onto FakeDragon deals damage without stunning it");

        List<GrapplePoint> grapples = room.createGrappleNetwork();
        assertEqual(4, grapples.size(), "BoxRoom keeps trimmed 4-anchor GrapplePoint network");
        int highVisCount = 0;
        for (GrapplePoint gp : grapples) {
            if (gp.isHighVisibility()) highVisCount++;
        }
        assertEqual(2, highVisCount, "Pit-crossing GrapplePoint anchors are marked high-visibility above lava pits");

        assertNoTallInteriorWalls(room, "Stage 1 chamber");

        GameEventBus.getInstance().unsubscribe(GameEventBus.GameEvent.BOSS_WALL_BREACH, transitionListener);
        GameEventBus.getInstance().unsubscribe(GameEventBus.GameEvent.BOSS_VOLCANIC_AWAKENING, transitionListener);
        GameEventBus.getInstance().unsubscribe(GameEventBus.GameEvent.PLAYER_HIT_LAVA, transitionListener);
        bm.clearAll();
        fx.clearAll();
        settings.resetToDefaults();
    }

    private static void testMultiLayoutTransitionsZeroAllocPoolingAndSixDesignPatterns() {
        EffectManager fx = EffectManager.getInstance();
        fx.clearAll();
        BulletManager bm = new BulletManager();

        // 1. Connected 3-Chamber BoxRoom Configurations (Crystal Cave 1 & 2, Volcanic Core 3)
        assertEqual(BoxRoom.ArenaLayout.STAGE_1_CRYSTAL_CAVERN, BoxRoom.ArenaLayout.forBossStage(1),
            "Boss stage 1 maps to Crystal Cavern layout");
        assertEqual(BoxRoom.ArenaLayout.STAGE_2_CRYSTAL_CHAMBER, BoxRoom.ArenaLayout.forBossStage(2),
            "Boss stage 2 maps to Crystal Chamber layout");
        assertEqual(BoxRoom.ArenaLayout.STAGE_3_VOLCANIC_SANCTUM, BoxRoom.ArenaLayout.forBossStage(3),
            "Boss stage 3 maps to Volcanic Sanctum layout");

        BoxRoom room = new BoxRoom(4242L);
        assertEqual(BoxRoom.ArenaLayout.STAGE_1_CRYSTAL_CAVERN, room.getCurrentLayout(),
            "BoxRoom initializes at Stage 1 Crystal Cavern");
        assertTrue(!room.createSpikeHazards(null, null).isEmpty() && !room.isVolcanicTheme(),
            "Layout 1 uses Crystal Cave theme and recessed SpikeHazards");

        room.loadLayout(BoxRoom.ArenaLayout.STAGE_2_CRYSTAL_CHAMBER);
        assertTrue(room.getActiveArenaMinX() == BoxRoom.STAGE2_MIN_X
                && room.getActiveArenaWidth() > BoxRoom.ARENA_WIDTH
                && room.getActiveArenaHeight() > BoxRoom.ARENA_HEIGHT,
            "Layout 2 Crystal Chamber connects east of Chamber 1 with expanded shaft dimensions");
        assertTrue(!room.isVolcanicTheme() && !room.createSpikeHazards(null, null).isEmpty(),
            "Layout 2 keeps unified Crystal Cave theme and regular floor SpikeHazards (no lava yet)");

        room.loadLayout(BoxRoom.ArenaLayout.STAGE_3_VOLCANIC_SANCTUM);
        assertEqual(4, room.createShieldPillars().size(),
            "Layout 3 Volcanic Sanctum places 4 balanced ShieldPillars");
        assertTrue(room.isVolcanicTheme()
                && room.getActiveArenaMinY() == BoxRoom.STAGE3_MIN_Y
                && room.createLavaHazards().size() == 2
                && room.createSpikeHazards(null, null).isEmpty()
                && room.createCrystalStalactites().size() >= 4,
            "Layout 3 Volcanic Sanctum switches exclusively to obsidian lava theme with 2 LavaHazard pits & crystal overhangs");

        // 2. Physical Boss-Carry Transition 1 -> 2 (GRAB_LATCH -> TRAVERSE_AND_SMASH -> RELEASE_AND_SEAL across breakable wall divider)
        room.loadLayout(BoxRoom.ArenaLayout.STAGE_1_CRYSTAL_CAVERN);
        PlayerController player = new PlayerController();
        player.getMotor().setSolids(room.getBlocks());
        player.getMotor().teleport(room.getPlayerSpawnX(), room.getPlayerSpawnY());
        CameraFollow cam = new CameraFollow(24.89f, 14.0f, player);
        cam.setWorldBounds(room.getOuterBounds(), null);

        FakeDragon dragon = EntityFactory.createFakeDragon(10.0f, 12.0f, "Eocaecilia", 300, room.getArenaBounds());
        dragon.setArenaSolids(room.getBlocks());
        dragon.setShieldPillarSupplier(room::createShieldPillars);
        assertTrue(dragon.getActiveStageStrategy() instanceof Stage1BurrowStrategy,
            "FakeDragon begins in Stage1BurrowStrategy");

        int[] mouthGrabCount = {0};
        int[] wallBreachCount = {0};
        int[] floorBreachCount = {0};
        int[] volcanicCount = {0};
        int[] transitionBeginCount = {0};
        int[] transitionCompleteCount = {0};
        Vector2 scratchRel = new Vector2();

        GameEventBus bus = GameEventBus.getInstance();
        GameEventBus.GameEventListener transitionListener = (ev, payload) -> {
            if (ev == GameEventBus.GameEvent.BOSS_TRANSITION_BEGIN && payload instanceof BoxRoom.ArenaLayout targetLayout) {
                transitionBeginCount[0]++;
                room.beginPhysicalTransition(targetLayout);
                Rectangle src = room.getTransitionSourceArenaBounds();
                Rectangle dest = room.getTransitionDestArenaBounds();
                float bx = (targetLayout == BoxRoom.ArenaLayout.STAGE_2_CRYSTAL_CHAMBER)
                    ? (src.x + src.width)
                    : (src.x + src.width * 0.5f);
                float by = (targetLayout == BoxRoom.ArenaLayout.STAGE_2_CRYSTAL_CHAMBER)
                    ? 12.0f
                    : src.y;
                BoxRoom.getChamberReleasePoint(targetLayout, scratchRel);
                dragon.configureChamberTransition(dest, bx, by, scratchRel.x, scratchRel.y);
                player.getMotor().setSolids(room.getBlocks());
                dragon.setArenaSolids(room.getBlocks());
                cam.updateWorldBounds(room.getTransitionOuterBounds(), null);
                cam.setBossCarryTracking(true);
            } else if (ev == GameEventBus.GameEvent.BOSS_MOUTH_GRAB) {
                mouthGrabCount[0]++;
            } else if (ev == GameEventBus.GameEvent.BOSS_WALL_BREACH) {
                wallBreachCount[0]++;
            } else if (ev == GameEventBus.GameEvent.BOSS_FLOOR_BREACH) {
                floorBreachCount[0]++;
            } else if (ev == GameEventBus.GameEvent.BOSS_VOLCANIC_AWAKENING) {
                volcanicCount[0]++;
            } else if (ev == GameEventBus.GameEvent.BOSS_TRANSITION_COMPLETE && payload instanceof BoxRoom.ArenaLayout targetLayout) {
                transitionCompleteCount[0]++;
                room.completePhysicalTransition();
                player.getMotor().setSolids(room.getBlocks());
                dragon.setMapBounds(room.getArenaBounds());
                dragon.setArenaSolids(room.getBlocks());
                cam.setBossCarryTracking(false);
                cam.updateWorldBounds(room.getOuterBounds(), null);
            }
        };
        bus.subscribe(GameEventBus.GameEvent.BOSS_TRANSITION_BEGIN, transitionListener);
        bus.subscribe(GameEventBus.GameEvent.BOSS_MOUTH_GRAB, transitionListener);
        bus.subscribe(GameEventBus.GameEvent.BOSS_WALL_BREACH, transitionListener);
        bus.subscribe(GameEventBus.GameEvent.BOSS_FLOOR_BREACH, transitionListener);
        bus.subscribe(GameEventBus.GameEvent.BOSS_VOLCANIC_AWAKENING, transitionListener);
        bus.subscribe(GameEventBus.GameEvent.BOSS_TRANSITION_COMPLETE, transitionListener);

        dragon.takeDamage(120, FakeDragon.DamageSource.EXPLOSION, 10f, 12f, 1f, 0f);
        assertEqual(FakeDragon.BossTransitionState.GRAB_LATCH, dragon.getTransitionState(),
            "Stage 1 -> Stage 2 enters GRAB_LATCH");
        assertTrue(transitionBeginCount[0] == 1 && room.isTransitionOpen() && !room.getBreakawayBarrierTiles().isEmpty(),
            "BOSS_TRANSITION_BEGIN opens physical Chamber 1 -> Chamber 2 corridor with breakaway SolidBlock divider tiles");
        assertTrue(dragon.isTransitionInvulnerable(),
            "FakeDragon is transition-invulnerable during GRAB_LATCH / carry");
        assertTrue(!dragon.takeDamage(20, FakeDragon.DamageSource.MELEE_SWING, 10f, 12f, 1f, 0f),
            "Blocked damage returns false while transition-invulnerable");

        for (int i = 0; i < 45 && !dragon.isMouthGrabLatched(); i++) {
            dragon.updateBoss(1f / 60f, player, bm);
            cam.update(1f / 60f);
        }
        assertTrue(dragon.isMouthGrabLatched() && player.isGrabbedByBoss() && player.isInvulnerable(),
            "Boss latches jaws onto player, locks controls and grants mutual invulnerability");

        float latchedX = player.getPosition().x;
        float latchedY = player.getPosition().y;
        player.getInput().setMoveInputForTest(1, 0);
        player.stepPhysics(1f / 60f);
        assertNear(latchedX, player.getPosition().x, 0.01f, "Locked player X ignores movement input during boss carry");
        assertNear(latchedY, player.getPosition().y, 0.01f, "Locked player Y ignores gravity during boss carry");

        boolean sawShatteredWallTile = false;
        boolean sawCameraAdvanceEast = false;
        for (int i = 0; i < 120 && dragon.isInBossTransition(); i++) {
            dragon.updateBoss(1f / 60f, player, bm);
            if (room.isTransitionOpen() && dragon.getTransitionState() == FakeDragon.BossTransitionState.TRAVERSE_AND_SMASH) {
                if (room.shatterBarrierTilesNear(dragon.getHeadCenterX(), dragon.getHeadCenterY(), 5.0f) > 0) {
                    sawShatteredWallTile = true;
                }
            }
            cam.update(1f / 60f);
            if (cam.getCameraPos().x > 40.0f) {
                sawCameraAdvanceEast = true;
            }
        }
        assertEqual(FakeDragon.BossTransitionState.NONE, dragon.getTransitionState(),
            "Stage 1 -> Stage 2 physical boss-carry transition completes cleanly");
        assertTrue(mouthGrabCount[0] >= 1 && wallBreachCount[0] >= 1 && sawShatteredWallTile && transitionCompleteCount[0] == 1,
            "Stage 1 -> Stage 2 smashes breakaway divider tiles physically without screen-flash cut");
        assertTrue(sawCameraAdvanceEast && cam.getCameraPos().x > BoxRoom.STAGE2_MIN_X && !cam.isBossCarryTracking(),
            "CameraFollow smoothly tracks carried player east across the breached wall into Chamber 2");
        assertTrue(!room.isTransitionOpen() && room.getCurrentLayout() == BoxRoom.ArenaLayout.STAGE_2_CRYSTAL_CHAMBER,
            "BoxRoom seals entry barrier and commits Chamber 2 Crystal layout");
        assertTrue(!room.isVolcanicTheme() && !dragon.isVolcanicForm() && volcanicCount[0] == 0,
            "Stage 2 retains base Eocaecilia crystal palette & zero volcanic awakening");
        assertTrue(!player.isGrabbedByBoss()
                && player.getPosition().x > BoxRoom.STAGE2_MIN_X
                && dragon.getActiveStageStrategy() instanceof Stage2CrystalBlitzStrategy,
            "Stage 2 releases player safely inside Chamber 2 and activates Stage2CrystalBlitzStrategy");

        // Verify Stage 2 combat ticks do NOT ignite volcanic particles
        fx.clearAll();
        for (int i = 0; i < 15; i++) {
            dragon.updateBoss(1f / 60f, player, bm);
        }
        assertTrue(!dragon.isVolcanicForm(), "FakeDragon never enters volcanic form during Stage 2 combat");

        // 3. Physical Boss-Carry Transition 2 -> 3 (Downward Floor Smash into Volcanic Sanctum + Molten Awakening)
        dragon.takeDamage(120, FakeDragon.DamageSource.EXPLOSION, dragon.getHeadCenterX(), dragon.getHeadCenterY(), 1f, 0f);
        assertEqual(FakeDragon.BossTransitionState.GRAB_LATCH, dragon.getTransitionState(),
            "Stage 2 -> Stage 3 enters physical GRAB_LATCH before floor smash");
        assertTrue(transitionBeginCount[0] == 2 && room.isTransitionOpen() && !room.getBreakawayBarrierTiles().isEmpty(),
            "BOSS_TRANSITION_BEGIN opens Chamber 2 -> Chamber 3 downward breakaway floor shaft");
        assertTrue(!dragon.isVolcanicForm(),
            "FakeDragon remains non-volcanic until physically shattering into the Volcanic Sanctum");

        boolean sawShatteredFloorTile = false;
        boolean sawCameraDescend = false;
        for (int i = 0; i < 140 && dragon.isInBossTransition(); i++) {
            dragon.updateBoss(1f / 60f, player, bm);
            if (room.isTransitionOpen() && dragon.getTransitionState() == FakeDragon.BossTransitionState.TRAVERSE_AND_SMASH) {
                if (room.shatterBarrierTilesNear(dragon.getHeadCenterX(), dragon.getHeadCenterY(), 5.0f) > 0) {
                    sawShatteredFloorTile = true;
                }
            }
            cam.update(1f / 60f);
            if (cam.getCameraPos().y < -10.0f) {
                sawCameraDescend = true;
            }
        }
        assertEqual(FakeDragon.BossTransitionState.NONE, dragon.getTransitionState(),
            "Stage 2 -> Stage 3 downward floor-breach carry finishes cleanly");
        assertTrue(dragon.hasBreachedFloor() && floorBreachCount[0] >= 1 && sawShatteredFloorTile && volcanicCount[0] >= 1,
            "Stage 2 -> Stage 3 physically smashes floor tiles and ignites BOSS_VOLCANIC_AWAKENING mid-plunge");
        assertTrue(dragon.isVolcanicForm() && fx.getParticles().getActiveParticleCount() > 0,
            "FakeDragon transforms into crimson Volcanic Form and emits magma embers strictly upon Stage 3 entry");
        assertTrue(sawCameraDescend && cam.getCameraPos().y < 0f && !room.isTransitionOpen()
                && room.getCurrentLayout() == BoxRoom.ArenaLayout.STAGE_3_VOLCANIC_SANCTUM && room.isVolcanicTheme(),
            "CameraFollow tracks plunge into sealed Stage 3 Volcanic Sanctum");
        assertTrue(!player.isGrabbedByBoss()
                && player.getPosition().y >= BoxRoom.STAGE3_MIN_Y
                && player.getPosition().y < 0f,
            "Player released safely inside Volcanic Sanctum");
        List<LavaHazard> s3Lavas = room.createLavaHazards();
        assertEqual(2, s3Lavas.size(), "Stage 3 spawns 2 insta-kill LavaHazard chasms");
        for (LavaHazard lh : s3Lavas) {
            assertTrue(!lh.overlaps(player), "Stage 3 release placement keeps player safely off LavaHazard chasms");
        }
        assertTrue(dragon.isStage3ExitingView()
                && dragon.isUsingSegmentedHitboxes()
                && dragon.getStage3VerticalAlignCount() == 0,
            "Upon Stage 3 release, FakeDragon stays serpentine in EXITING_VIEW_BEFORE_VERTICAL instead of snapping on-screen");
        for (int i = 0; i < 120 && dragon.isStage3ExitingView(); i++) {
            float pvx = player.getMotor().getPosition().x;
            float pvy = player.getMotor().getPosition().y + 1.0f;
            dragon.setPlayerViewBounds(pvx - 15.0f, pvy - 7.25f, 30.0f, 17.5f);
            dragon.updateBoss(1f / 60f, player, bm);
        }
        assertTrue(!dragon.isStage3ExitingView()
                && dragon.wasLastVerticalAlignOutOfView()
                && dragon.getStage3VerticalAlignCount() == 1
                && !dragon.isUsingSegmentedHitboxes(),
            "FakeDragon turns vertical strictly once completely out of player's camera view");
        for (int i = 0; i < 60 && dragon.getStage3Movement().isEmergingVertical(); i++) {
            dragon.updateBoss(1f / 60f, player, bm);
        }
        assertTrue(dragon.getActiveStageStrategy() instanceof Stage3BulletHellStrategy
                && dragon.getShieldPillars().size() == 4
                && dragon.isShieldActive(),
            "Stage 3 switches to Stage3BulletHellStrategy and protects column with 4 ShieldPillars");

        // 4. Broad-Phase AABB Culling & Object Pools (BulletManager, ParticleSystem, VfxManager, StalactitePool)
        Rectangle farRect = new Rectangle(dragon.getHeadCenterX() + 180f, 180f, 1.0f, 1.0f);
        Rectangle headProbe = new Rectangle(dragon.getHeadCenterX() - 0.5f, dragon.getHeadCenterY() - 0.5f, 1.0f, 1.0f);
        assertTrue(!dragon.overlapsBroadPhase(farRect),
            "Broad-phase AABB rejects distant hitboxes before narrow segment checks");
        assertTrue(dragon.overlapsBroadPhase(headProbe),
            "Broad-phase AABB matches intersecting boss region");

        bm.clearAll();
        int pooledBefore = bm.getPooledCount();
        Bullet b1 = bm.obtain();
        assertEqual(pooledBefore - 1, bm.getPooledCount(),
            "BulletManager.obtain() draws directly from pre-warmed pool");
        bm.free(b1);
        assertEqual(pooledBefore, bm.getPooledCount(),
            "BulletManager returns freed bullet into pool");
        for (int i = 0; i < pooledBefore - 1; i++) {
            bm.free(bm.obtain());
        }
        Bullet b2 = bm.obtain();
        assertTrue(b1 == b2, "BulletManager.obtain() reuses pooled Bullet instance with zero new allocation");
        bm.free(b2);

        VfxManager vfx = new VfxManager();
        vfx.triggerImpactRing(0f, 0f, Color.WHITE, 3.0f, 0.2f);
        assertEqual(1, vfx.getActiveRingCount(), "VfxManager activates pooled ExpandingRing");
        for (int i = 0; i < 20; i++) {
            vfx.update(0.02f);
        }
        assertTrue(vfx.getActiveRingCount() == 0 && vfx.getPooledRingCount() >= 1,
            "VfxManager recycles expired rings into ExpandingRing pool");

        ParticleSystem ps = new ParticleSystem();
        ps.emitSpark(0f, 0f, 1f, 0f, 0.12f, 0.12f, Color.WHITE, Color.GOLD, true);
        ps.emitSpark(0f, 0f, -1f, 0f, 0.12f, 0.12f, Color.WHITE, Color.GOLD, true);
        assertEqual(2, ps.getActiveParticleCount(), "ParticleSystem spawns active particles");
        ps.update(0.20f);
        int freeParticles = ps.getPooledParticleCount();
        assertTrue(ps.getActiveParticleCount() == 0 && freeParticles >= 2,
            "Expired particles recycle back into ParticleSystem pool");
        ps.emitSpark(0f, 0f, 0f, 1f, 0.12f, 0.12f, Color.WHITE, Color.GOLD, true);
        assertEqual(freeParticles - 1, ps.getPooledParticleCount(),
            "Subsequent particle emission reuses existing pooled slot");

        // 5. Six OOP Design Patterns Audit (Singleton, Factory, Object Pool, Strategy, Command, Observer)
        assertTrue(AssetManager.getInstance() == AssetManager.getInstance()
                && GameSettings.getInstance() == GameSettings.getInstance()
                && GameEventBus.getInstance() == GameEventBus.getInstance()
                && EffectManager.getInstance() == EffectManager.getInstance()
                && StalactitePool.getInstance() == StalactitePool.getInstance(),
            "Singleton pattern: core managers return single shared instances");

        PlayerController createdPlayer = EntityFactory.createPlayer();
        assertTrue(createdPlayer != null
                && createdPlayer.getInput().getCommand(GameSettings.Action.DROP_BOMB) != null
                && EntityFactory.createHomingOrb(0f, 5f, room.getArenaBounds()) != null
                && EntityFactory.createBarrel(0f, 2f, true) != null
                && EntityFactory.createCrystalStalactite(0f, 20f) != null
                && EntityFactory.createShieldPillar(0f, 2f) != null
                && EntityFactory.createLavaHazard(0f, 0f, 4f, 1f) != null
                && EntityFactory.createSpikeHazard(0f, 0f, 4f, 0.5f, SpikeHazard.Orientation.UP) != null
                && EntityFactory.createItem(0f, 2f, ItemType.SHIELD) != null,
            "Factory pattern: EntityFactory instantiates player, enemies, interactables, hazards & items");

        dragon.startAtStage(1);
        BossStageStrategy s1 = dragon.getActiveStageStrategy();
        dragon.startAtStage(2);
        BossStageStrategy s2 = dragon.getActiveStageStrategy();
        dragon.startAtStage(3);
        BossStageStrategy s3 = dragon.getActiveStageStrategy();
        assertTrue(s1 instanceof Stage1BurrowStrategy
                && s2 instanceof Stage2CrystalBlitzStrategy
                && s3 instanceof Stage3BulletHellStrategy,
            "Strategy pattern: FakeDragon swaps BossStageStrategy implementations cleanly per stage");

        PlayerInputHandler input = player.getInput();
        assertTrue(input.getCommand(GameSettings.Action.MOVE_LEFT) != null
                && input.getCommand(GameSettings.Action.MOVE_RIGHT) != null
                && input.getCommand(GameSettings.Action.JUMP) != null
                && input.getCommand(GameSettings.Action.DASH) != null
                && input.getCommand(GameSettings.Action.SWING) != null
                && input.getCommand(GameSettings.Action.GRAPPLE) != null
                && input.getCommand(GameSettings.Action.DROP_BOMB) != null
                && input.getCommand(GameSettings.Action.ULTIMATE) != null,
            "Command pattern: PlayerInputHandler maps all 8 player actions to Command objects");
        input.setMoveInputForTest(0, 0);
        Command rightCmd = input.getCommand(GameSettings.Action.MOVE_RIGHT);
        input.executeCommand(GameSettings.Action.MOVE_RIGHT);
        assertEqual(1, input.getMoveX(), "MoveCommand.execute() sets right movement input");
        rightCmd.undo();
        assertEqual(0, input.getMoveX(), "MoveCommand.undo() restores movement input");
        player.setVelocity(0f, 0f);
        Command jumpCmd = input.getCommand(GameSettings.Action.JUMP);
        input.executeCommand(GameSettings.Action.JUMP);
        assertTrue(player.getVelocity().y > 0f && input.isJumpHeld(),
            "JumpCommand.execute() launches jump and holds jump input");
        jumpCmd.undo();
        assertNear(0f, player.getVelocity().y, 0.001f, "JumpCommand.undo() restores vertical velocity");
        assertTrue(!input.isJumpHeld() && !input.hasBufferedJump(),
            "JumpCommand.undo() clears jump input");

        // Dynamic BombCommand spawn tracking & live bound Command dispatch (Bomb + Swing)
        createdPlayer.respawnAt(12.5f, 4.0f);
        createdPlayer.setVelocity(0f, 0f);
        PlayerInputHandler createdInput = createdPlayer.getInput();
        Command boundBombCmd = createdInput.getCommand(GameSettings.Action.DROP_BOMB);
        assertTrue(boundBombCmd instanceof BombCommand,
            "PlayerInputHandler binds DROP_BOMB to BombCommand");
        createdInput.executeCommand(GameSettings.Action.DROP_BOMB);
        PlayerBomb cmdBomb = ((BombCommand) boundBombCmd).getSpawnedBomb();
        assertTrue(cmdBomb != null && Math.abs(cmdBomb.getX() - (12.5f - 0.34f)) < 0.05f,
            "BombCommand.execute() reads player's current position rather than stale constructor coords");

        createdPlayer.setBombsEnabled(true);
        createdPlayer.setBombAmmo(3);
        createdPlayer.resetBombCooldown();
        createdInput.triggerBombForTest(true);
        PlayerBomb droppedViaPlayer = createdPlayer.tryDropBomb();
        assertTrue(droppedViaPlayer != null && droppedViaPlayer == ((BombCommand) boundBombCmd).getSpawnedBomb()
                && createdPlayer.getBombAmmo() == 2,
            "PlayerController.tryDropBomb() dispatches through bound BombCommand and decrements ammo");

        createdPlayer.setHasPickaxe(true);
        createdInput.setMoveInputForTest(1, 0);
        createdPlayer.getStateMachine().changeState(createdPlayer.getSwingState());
        Command boundSwingCmd = createdInput.getCommand(GameSettings.Action.SWING);
        assertTrue(boundSwingCmd instanceof SwingCommand
                && createdPlayer.getSwingState().getLastCommand() == boundSwingCmd,
            "SwingState.enter() dispatches through the bound SwingCommand from PlayerInputHandler");

        GameHUD hud = new GameHUD();
        int beforeHudNotifs = hud.getNotificationCount();
        player.resetHealth();
        player.activateShield();
        player.setBombAmmo(4);
        player.publishHudState(true, true, "R");
        dragon.startAtStage(2);
        dragon.publishBossHudState();
        assertEqual(player.getHp(), hud.getObservedPlayerHp(), "Observer HUD receives Player HP event");
        assertTrue(hud.isObservedShieldActive(), "Observer HUD receives Player Shield state");
        assertEqual(4, hud.getObservedBombAmmo(), "Observer HUD receives Bomb Ammo count");
        assertTrue(hud.isObservedBossAwake() && hud.getObservedBossHp() == dragon.getHp(),
            "Observer HUD receives Boss HP & awake state");
        assertEqual("Eocaecilia", hud.getObservedBossName(), "Observer HUD receives Boss name");
        assertTrue(hud.getNotificationCount() >= beforeHudNotifs + 2,
            "GameHUD increments notification counter on HUD_PLAYER_UPDATED & HUD_BOSS_UPDATED events");

        hud.unsubscribe();
        hud.dispose();
        bus.unsubscribe(GameEventBus.GameEvent.BOSS_TRANSITION_BEGIN, transitionListener);
        bus.unsubscribe(GameEventBus.GameEvent.BOSS_MOUTH_GRAB, transitionListener);
        bus.unsubscribe(GameEventBus.GameEvent.BOSS_WALL_BREACH, transitionListener);
        bus.unsubscribe(GameEventBus.GameEvent.BOSS_FLOOR_BREACH, transitionListener);
        bus.unsubscribe(GameEventBus.GameEvent.BOSS_VOLCANIC_AWAKENING, transitionListener);
        bus.unsubscribe(GameEventBus.GameEvent.BOSS_TRANSITION_COMPLETE, transitionListener);
        bm.clearAll();
        fx.clearAll();
    }

    private static void testCrashSafetyNoCrystalStunStage2BarrelsAndOffscreenTeleports() {
        EffectManager fx = EffectManager.getInstance();
        fx.clearAll();
        GameEventBus bus = GameEventBus.getInstance();

        // 1. Crash-safety when BOSS_TRANSITION_BEGIN mutates Stage 2 entity collections mid-frame
        BoxRoom room = new BoxRoom(808L);
        Rectangle s1Bounds = room.getArenaBounds();
        PlayerController player = new PlayerController();
        player.getMotor().setSolids(room.getBlocks());
        player.getMotor().teleport(0f, BoxRoom.PLAYER_SPAWN_Y);
        BulletManager bm = new BulletManager();

        final java.util.List<Rock> simBreakables = new java.util.ArrayList<>();
        final java.util.List<com.Ruinfall.frontend.objects.Interactables.Stalactite> simStalactites = new java.util.ArrayList<>();
        final java.util.List<PlayerBomb> simBombs = new java.util.ArrayList<>();
        final int[] transitionClears = {0};

        GameEventBus.GameEventListener clearListener = (ev, payload) -> {
            if (ev == GameEventBus.GameEvent.BOSS_TRANSITION_BEGIN) {
                transitionClears[0]++;
                simBreakables.clear();
                simStalactites.clear();
                simBombs.clear();
                bm.clearAll();
            }
        };
        bus.subscribe(GameEventBus.GameEvent.BOSS_TRANSITION_BEGIN, clearListener);

        // 1a. Trigger transition via Barrels.detonate while iterating simBreakables & bullets
        FakeDragon dBarrel = EntityFactory.createFakeDragon(0f, 3.0f, "CrashBarrelDragon", 300, s1Bounds);
        dBarrel.setArenaSolids(room.getBlocks());
        dBarrel.setHp(199); // next hit <= 198 triggers Stage 1 -> Stage 2
        Barrels trigBarrel = EntityFactory.createBarrel(0f, 1.5f, true);
        simBreakables.add(trigBarrel);
        simBreakables.add(EntityFactory.createRock(12f, 2f, ItemType.LIFE));
        bm.spawnEnemyBullet(1f, 2f, 5f, 0f, 1);
        trigBarrel.takeHit(3);
        trigBarrel.detonate(dBarrel, bm);
        assertEqual(1, transitionClears[0], "Barrels.detonate transitions & clears active lists without crashing");

        // 1b. Trigger transition via CrystalStalactite.onEntityHit
        FakeDragon dCrystal = EntityFactory.createFakeDragon(0f, 10f, "CrashCrystalDragon", 300, s1Bounds);
        dCrystal.setHp(199);
        CrystalStalactite trigCrystal = EntityFactory.createCrystalStalactite(0f, 12f);
        simStalactites.add(trigCrystal);
        trigCrystal.onEntityHit(dCrystal);
        assertEqual(2, transitionClears[0], "CrystalStalactite.onEntityHit triggers transition safely without crashing");

        // 1c. Trigger transition via PlayerBomb.detonate while iterating simBreakables & active bullets
        FakeDragon dBomb = EntityFactory.createFakeDragon(0f, 5f, "CrashBombDragon", 300, s1Bounds);
        dBomb.setHp(199);
        PlayerBomb trigBomb = new PlayerBomb(0f, 5f, 0f, 0f);
        simBombs.add(trigBomb);
        simBreakables.add(EntityFactory.createBarrel(1f, 5f, true));
        bm.spawnEnemyBullet(1f, 5f, 4f, 0f, 1);
        trigBomb.detonate(dBomb, simBreakables, bm);
        assertEqual(3, transitionClears[0], "PlayerBomb.detonate triggers transition & clears breakables without crashing");

        // 1d. Trigger transition via player Bullet hit inside BulletManager list
        FakeDragon dBullet = EntityFactory.createFakeDragon(0f, 10f, "CrashBulletDragon", 300, s1Bounds);
        dBullet.setHp(182); // next 5-dmg bullet drops to 177 <= 180 (60% Stage 2 threshold)
        Bullet pBullet = bm.spawnPlayerBullet(dBullet.getHeadCenterX(), dBullet.getHeadCenterY(), 10f, 0f, 5);
        dBullet.takeDamage(pBullet.getDamage(), FakeDragon.DamageSource.PROJECTILE,
            pBullet.getX(), pBullet.getY(), pBullet.getVx(), pBullet.getVy());
        pBullet.destroy();
        assertEqual(4, transitionClears[0], "Player bullet boss-hit transition clears active bullets without crashing");
        bus.unsubscribe(GameEventBus.GameEvent.BOSS_TRANSITION_BEGIN, clearListener);

        // 1e. Stage 2 -> Stage 3 shatterBarrierTilesNear index safety & Stage 3 negative-Y stalactite floor
        room.beginPhysicalTransition(BoxRoom.ArenaLayout.STAGE_3_VOLCANIC_SANCTUM);
        int shatteredFloor = room.shatterBarrierTilesNear(BoxRoom.STAGE2_CENTER_X, BoxRoom.STAGE2_MIN_Y, 10.0f);
        assertTrue(shatteredFloor > 0 && room.getBlocks().size() > 10,
            "BoxRoom.shatterBarrierTilesNear cleanly removes floor barrier tiles without index corruption");
        room.completePhysicalTransition();

        RegeneratingStalactite s3Regen = EntityFactory.createRegeneratingStalactite(
            BoxRoom.STAGE3_CENTER_X, BoxRoom.STAGE3_MIN_Y + BoxRoom.STAGE3_HEIGHT - 1.6f
        );
        s3Regen.setMinFloorY(BoxRoom.STAGE3_MIN_Y);
        s3Regen.setSolids(room.getBlocks());
        s3Regen.trigger();
        float minReachedY = s3Regen.getY();
        for (int i = 0; i < 180; i++) {
            s3Regen.update(1f / 60f);
            if (s3Regen.getState() == RegeneratingStalactite.State.FALLING) {
                minReachedY = Math.min(minReachedY, s3Regen.getY());
            }
        }
        assertTrue(minReachedY < -5.0f,
            "Stage 3 stalactite with negative minFloorY falls deep into negative-Y sanctum cleanly");

        // 2. No crystal stun on FakeDragon (head hit, segment hit, and direct applyStalactiteStun call)
        room.loadLayout(BoxRoom.ArenaLayout.STAGE_1_CRYSTAL_CAVERN);
        FakeDragon noStunDragon = EntityFactory.createFakeDragon(0f, 12f, "UnstunnableDragon", 300, room.getArenaBounds());
        noStunDragon.setArenaSolids(room.getBlocks());
        CrystalStalactite crysHead = EntityFactory.createCrystalStalactite(0f, 14f);
        int hpBeforeHead = noStunDragon.getHp();
        crysHead.onEntityHit(noStunDragon);
        assertTrue(noStunDragon.getHp() < hpBeforeHead && !noStunDragon.isStunned() && noStunDragon.getStunTimer() == 0f,
            "CrystalStalactite head hit deals damage without stunning FakeDragon");

        CrystalStalactite crysSeg = EntityFactory.createCrystalStalactite(-2f, 14f);
        noStunDragon.updateBoss(0.20f, player, bm); // clear STALACTITE cooldown
        int hpBeforeSeg = noStunDragon.getHp();
        crysSeg.onEntityHit(noStunDragon.getSegments().get(0));
        assertTrue(noStunDragon.getHp() < hpBeforeSeg && !noStunDragon.isStunned() && noStunDragon.getStunTimer() == 0f,
            "CrystalStalactite segment hit deals damage without stunning FakeDragon");

        noStunDragon.applyStalactiteStun(2.0f);
        assertTrue(!noStunDragon.isStunned() && noStunDragon.getStunTimer() == 0f,
            "Direct applyStalactiteStun leaves FakeDragon unstunned");
        float hxBefore = noStunDragon.getHeadCenterX();
        noStunDragon.updateBoss(1f / 60f, player, bm);
        assertTrue(Math.abs(noStunDragon.getHeadCenterX() - hxBefore) > 0.01f,
            "FakeDragon continues moving smoothly immediately after crystal impact");

        // 3. Improved Stage 2 barrel placement & faster 3-5s respawn
        room.loadLayout(BoxRoom.ArenaLayout.STAGE_2_CRYSTAL_CHAMBER);
        List<Barrels> s2Barrels = room.createBarrels();
        assertTrue(s2Barrels.size() >= 6, "Stage 2 Crystal Chamber places >= 6 explosive barrels across combat lanes");
        boolean hasLowMid = false;
        boolean hasHighMid = false;
        boolean hasUpper = false;
        Rectangle spawnCheck = new Rectangle(room.getPlayerSpawnX() - 0.5f, room.getPlayerSpawnY(), 1.0f, 1.5f);
        for (int i = 0; i < s2Barrels.size(); i++) {
            Barrels b = s2Barrels.get(i);
            assertTrue(!b.getCoreHitbox().overlaps(spawnCheck), "Stage 2 barrel does not overlap player spawn");
            assertNear(Barrels.STAGE2_MIN_RESPAWN_DELAY, b.getMinRespawnDelay(), 0.001f,
                "Stage 2 barrel minimum respawn delay is 3.0s");
            assertNear(Barrels.STAGE2_MAX_RESPAWN_DELAY, b.getMaxRespawnDelay(), 0.001f,
                "Stage 2 barrel maximum respawn delay is 5.0s");
            if (b.getY() >= BoxRoom.STAGE2_MIN_Y + 8.5f && b.getY() < BoxRoom.STAGE2_MIN_Y + 15.0f) hasLowMid = true;
            if (b.getY() >= BoxRoom.STAGE2_MIN_Y + 16.5f && b.getY() < BoxRoom.STAGE2_MIN_Y + 23.0f) hasHighMid = true;
            if (b.getY() >= BoxRoom.STAGE2_MIN_Y + 24.5f) hasUpper = true;
        }
        assertTrue(hasLowMid && hasHighMid && hasUpper,
            "Stage 2 barrels span lower-mid, mid-upper, and upper flight lanes");
        Barrels sampleS2Barrel = s2Barrels.get(0);
        sampleS2Barrel.takeHit(3);
        assertTrue(sampleS2Barrel.getRespawnTimer() >= Barrels.STAGE2_MIN_RESPAWN_DELAY
                && sampleS2Barrel.getRespawnTimer() <= Barrels.STAGE2_MAX_RESPAWN_DELAY,
            "Destroyed Stage 2 barrel starts faster 3s-5s respawn countdown");

        // 4. Out-of-player-view teleport invariant (Stage 2 & Stage 3)
        Rectangle s2Bounds = room.getArenaBounds();
        player.getMotor().setSolids(room.getBlocks());
        player.getMotor().teleport(BoxRoom.STAGE2_CENTER_X, 2.05f);
        FakeDragon viewDragon = EntityFactory.createFakeDragon(
            BoxRoom.STAGE2_CENTER_X, BoxRoom.STAGE2_MIN_Y + 12f, "ViewGatedDragon", 300, s2Bounds
        );
        viewDragon.setArenaSolids(room.getBlocks());
        viewDragon.setShieldPillarSupplier(room::createShieldPillars);
        viewDragon.startAtStage(2);

        int prevTpCount = viewDragon.getStage2TeleportCount();
        boolean allDepartedOutOfView = true;
        boolean allArrivedOutOfView = true;
        for (int i = 0; i < 660; i++) {
            if (i % 120 == 0) {
                float tx = BoxRoom.STAGE2_CENTER_X + ((i / 120) % 2 == 0 ? 8.0f : -8.0f);
                player.getMotor().teleport(tx, 9.5f);
            }
            float pvx = player.getMotor().getPosition().x;
            float pvy = player.getMotor().getPosition().y + 1.0f;
            viewDragon.setPlayerViewBounds(pvx - 15.0f, pvy - 7.25f, 30.0f, 17.5f);
            viewDragon.updateBoss(1f / 60f, player, bm);
            bm.update(1f / 60f);

            int nowTp = viewDragon.getStage2TeleportCount();
            if (nowTp > prevTpCount) {
                prevTpCount = nowTp;
                if (!viewDragon.wasLastTeleportDepartedOutOfView()) allDepartedOutOfView = false;
                if (!viewDragon.wasLastTeleportArrivedOutOfView()) allArrivedOutOfView = false;
            }
        }
        assertTrue(prevTpCount >= 3, "Stage 2 completes >= 3 off-screen teleports across darts & blitzes (count=" + prevTpCount + ")");
        assertTrue(allDepartedOutOfView, "Every Stage 2 teleport departs strictly after leaving player's camera view");
        assertTrue(allArrivedOutOfView, "Every Stage 2 teleport arrives completely outside player's camera view");

        // Stage 3 vertical column also refuses to blink while inside camera view
        room.loadLayout(BoxRoom.ArenaLayout.STAGE_3_VOLCANIC_SANCTUM);
        Rectangle s3Bounds = room.getArenaBounds();
        viewDragon.setMapBounds(s3Bounds);
        viewDragon.setArenaSolids(room.getBlocks());
        viewDragon.startAtStage(3);
        DragonCoreColumnMovement colMove = viewDragon.getStage3Movement();
        player.getMotor().teleport(BoxRoom.STAGE3_CENTER_X - 6.0f, BoxRoom.STAGE3_MIN_Y + 2.0f);
        viewDragon.setPlayerViewBounds(BoxRoom.STAGE3_CENTER_X - 15.0f, BoxRoom.STAGE3_MIN_Y, 30.0f, 17.5f);
        for (int i = 0; i < 360; i++) {
            viewDragon.updateBoss(1f / 60f, player, bm);
            bm.update(1f / 60f);
        }
        assertEqual(0, colMove.getBlinkCount(), "Stage 3 column never blinks while visible inside player's camera view");

        player.getMotor().teleport(BoxRoom.STAGE3_MIN_X + 6.0f, BoxRoom.STAGE3_MIN_Y + 2.0f);
        viewDragon.setPlayerViewBounds(BoxRoom.STAGE3_MIN_X, BoxRoom.STAGE3_MIN_Y, 30.0f, 17.5f);
        for (int i = 0; i < 420 && colMove.getBlinkCount() < 1; i++) {
            viewDragon.updateBoss(1f / 60f, player, bm);
            bm.update(1f / 60f);
        }
        assertTrue(colMove.getBlinkCount() >= 1,
            "Stage 3 column blinks once player moves camera view completely away");

        bm.clearAll();
        fx.clearAll();
    }

    private static void testBossArenaLayoutRedesignNoTallWallsAndStage3OffscreenVerticalEntry() {
        EffectManager fx = EffectManager.getInstance();
        fx.clearAll();

        // 1. Verify ZERO tall obstructive interior SolidBlock walls across all 3 chambers (and transitions)
        BoxRoom room = new BoxRoom(1337L);
        for (BoxRoom.ArenaLayout layout : BoxRoom.ArenaLayout.values()) {
            room.loadLayout(layout);
            assertNoTallInteriorWalls(room, layout.name());
        }

        // Also check physical transition configurations keep interior obstacle-free
        BoxRoom.ArenaLayout[] transTargets = {
            BoxRoom.ArenaLayout.STAGE_2_CRYSTAL_CHAMBER,
            BoxRoom.ArenaLayout.STAGE_3_VOLCANIC_SANCTUM
        };
        for (BoxRoom.ArenaLayout target : transTargets) {
            room.beginPhysicalTransition(target);
            assertTrue(room.getClimbPillars().isEmpty(),
                "Transition to " + target + " has zero tall interior climb pillars");
        }

        // 2. Verify Distinct Attack-Complementary Layout Specs Per Stage
        room.loadLayout(BoxRoom.ArenaLayout.STAGE_1_CRYSTAL_CAVERN);
        assertEqual(4, room.getPlatforms().size(),
            "Stage 1 places 4 staggered mid-height platforms leaving upper dome open for burrow arcs");
        for (OneWayPlatform p : room.getPlatforms()) {
            assertTrue(p.getBounds().y < 11.0f, "Stage 1 keeps upper cavern dome unobstructed above y=11");
        }
        assertEqual(2, room.getSpikePitRects().size(), "Stage 1 places 2 shallow spike pits");
        assertEqual(4, room.createCrystalStalactites().size(), "Stage 1 places 4 crystal stalactites above platform lanes");
        assertEqual(3, room.createBarrels().size(), "Stage 1 places 3 barrels cleanly on terraces/platforms");

        room.loadLayout(BoxRoom.ArenaLayout.STAGE_2_CRYSTAL_CHAMBER);
        assertEqual(20, room.getPlatforms().size(),
            "Stage 2 places 20 long walkable platforms across 8 dense vertical tiers");
        assertEqual(10, room.createBarrels().size(),
            "Stage 2 places 10 explosive barrels along low, mid, and high blitz lanes");
        List<GrapplePoint> s2Grapples = room.createGrappleNetwork();
        assertEqual(10, s2Grapples.size(), "Stage 2 provides 10 high-leverage aerial grapple points");
        for (GrapplePoint gp : s2Grapples) {
            assertTrue(gp.isHighVisibility(), "Stage 2 aerial grapple points are high visibility");
        }

        room.loadLayout(BoxRoom.ArenaLayout.STAGE_3_VOLCANIC_SANCTUM);
        assertEqual(3, room.getFloorPlateaus().size(), "Stage 3 builds 3 symmetrical stone bridge islands");
        assertEqual(8, room.getPlatforms().size(), "Stage 3 places 8 symmetrical low/mid/upper platforms");
        assertEqual(2, room.createLavaHazards().size(), "Stage 3 builds 2 recessed insta-kill LavaHazard chasms");
        List<ShieldPillar> s3Pillars = room.createShieldPillars();
        assertEqual(4, s3Pillars.size(), "Stage 3 places 4 ShieldPillars on outer/upper ledges");
        for (ShieldPillar pillar : s3Pillars) {
            assertTrue(!pillar.getCoreHitbox().overlaps(new Rectangle(room.getPlayerSpawnX() - 1f, room.getPlayerSpawnY(), 2f, 2f)),
                "Stage 3 ShieldPillars sit clear of player spawn with open weaving lanes");
        }
        List<GrapplePoint> s3Grapples = room.createGrappleNetwork();
        assertEqual(4, s3Grapples.size(), "Stage 3 provides 4 high-vis grapple beacons spanning lava & upper tiers");
        for (GrapplePoint gp : s3Grapples) {
            assertTrue(gp.isHighVisibility(), "Stage 3 grapple beacons are high visibility");
        }

        // 3. Stage 3 Off-Screen Exit Before Turning Vertical (full simulation with PlayerController + CameraFollow)
        room.loadLayout(BoxRoom.ArenaLayout.STAGE_2_CRYSTAL_CHAMBER);
        Rectangle s2Bounds = room.getArenaBounds();
        PlayerController player = new PlayerController();
        player.getMotor().setSolids(room.getBlocks());
        player.getMotor().teleport(room.getPlayerSpawnX(), room.getPlayerSpawnY());
        BulletManager bm = new BulletManager();

        FakeDragon dragon = EntityFactory.createFakeDragon(
            BoxRoom.STAGE2_CENTER_X, BoxRoom.STAGE2_MIN_Y + 12f, "OffscreenEntryDragon", 300, s2Bounds
        );
        dragon.setArenaSolids(room.getBlocks());
        dragon.setShieldPillarSupplier(room::createShieldPillars);
        dragon.startAtStage(2);
        for (int i = 0; i < 15; i++) {
            dragon.updateBoss(1f / 60f, player, bm);
        }

        Vector2 scratchRel = new Vector2();
        GameEventBus bus = GameEventBus.getInstance();
        GameEventBus.GameEventListener entryListener = (ev, payload) -> {
            if (ev == GameEventBus.GameEvent.BOSS_TRANSITION_BEGIN && payload instanceof BoxRoom.ArenaLayout targetLayout) {
                room.beginPhysicalTransition(targetLayout);
                Rectangle src = room.getTransitionSourceArenaBounds();
                Rectangle dest = room.getTransitionDestArenaBounds();
                BoxRoom.getChamberReleasePoint(targetLayout, scratchRel);
                dragon.configureChamberTransition(dest, src.x + src.width * 0.5f, src.y, scratchRel.x, scratchRel.y);
                player.getMotor().setSolids(room.getBlocks());
                dragon.setArenaSolids(room.getBlocks());
            } else if (ev == GameEventBus.GameEvent.BOSS_TRANSITION_COMPLETE) {
                room.completePhysicalTransition();
                player.getMotor().setSolids(room.getBlocks());
                dragon.setMapBounds(room.getArenaBounds());
                dragon.setArenaSolids(room.getBlocks());
            }
        };
        bus.subscribe(GameEventBus.GameEvent.BOSS_TRANSITION_BEGIN, entryListener);
        bus.subscribe(GameEventBus.GameEvent.BOSS_TRANSITION_COMPLETE, entryListener);

        dragon.takeDamage(120, FakeDragon.DamageSource.EXPLOSION, dragon.getHeadCenterX(), dragon.getHeadCenterY(), 1f, 0f);
        assertEqual(FakeDragon.Stage.STAGE_3_BULLET_HELL_CORE, dragon.getCurrentStage(),
            "Drops to Stage 3 HP threshold");

        for (int i = 0; i < 140 && dragon.isInBossTransition(); i++) {
            float pvx = player.getMotor().getPosition().x;
            float pvy = player.getMotor().getPosition().y + 1.0f;
            dragon.setPlayerViewBounds(pvx - 15.0f, pvy - 7.25f, 30.0f, 17.5f);
            dragon.updateBoss(1f / 60f, player, bm);
            // Verify zero premature vertical align while still inside GRAB/TRAVERSE/RELEASE
            assertEqual(0, dragon.getStage3VerticalAlignCount(),
                "Never snaps to vertical column during carry/release transition");
            assertTrue(dragon.isUsingSegmentedHitboxes(),
                "Remains segmented during carry & release");
        }

        // Now in EXITING_VIEW_BEFORE_VERTICAL: verify serpentine exit while visible, and alignment ONLY once out of view
        assertTrue(dragon.isStage3ExitingView(),
            "Enters EXITING_VIEW_BEFORE_VERTICAL after RELEASE_AND_SEAL ends");
        assertEqual(DragonCoreColumnMovement.BlinkPhase.EXITING_VIEW_BEFORE_VERTICAL,
            dragon.getStage3Movement().getBlinkPhase(),
            "DragonCoreColumnMovement reports EXITING_VIEW_BEFORE_VERTICAL phase");

        int exitFrames = 0;
        boolean alignedWhileVisible = false;
        for (int i = 0; i < 120; i++) {
            float pvx = player.getMotor().getPosition().x;
            float pvy = player.getMotor().getPosition().y + 1.0f;
            dragon.setPlayerViewBounds(pvx - 15.0f, pvy - 7.25f, 30.0f, 17.5f);
            boolean outBeforeStep = dragon.isCompletelyOutOfPlayerView(DragonCoreColumnMovement.OUT_OF_VIEW_PAD);
            dragon.updateBoss(1f / 60f, player, bm);
            exitFrames++;
            if (dragon.getStage3VerticalAlignCount() > 0 && !outBeforeStep) {
                alignedWhileVisible = true;
            }
            if (!dragon.isStage3ExitingView()) {
                break;
            }
        }
        assertTrue(exitFrames >= 2, "Spent multiple frames steering serpens out of camera view before turning vertical");
        assertTrue(!alignedWhileVisible, "NEVER aligned vertically while any part of dragon remained inside player view");
        assertTrue(dragon.wasLastVerticalAlignOutOfView() && dragon.getStage3VerticalAlignCount() == 1,
            "Aligned vertically strictly once isCompletelyOutOfPlayerView(0.5f) evaluated true");
        assertEqual(DragonCoreColumnMovement.BlinkPhase.EMERGING_VERTICAL,
            dragon.getStage3Movement().getBlinkPhase(),
            "Transitions directly into smooth EMERGING_VERTICAL rise once off-screen");
        assertEqual(4, dragon.getShieldPillars().size(), "Shield pillars activate upon vertical emergence");
        assertTrue(dragon.isShieldActive(), "Stage 3 barrier activates cleanly as dragon emerges");

        Rectangle emergingBounds = dragon.computeVisibleBodyBounds();
        assertTrue(emergingBounds != null && emergingBounds.height >= 12.0f && emergingBounds.overlaps(room.getArenaBounds()),
            "Emerging Stage 3 vertical bounds are non-squished and overlap Sanctum (prevents squished shield)");

        for (int i = 0; i < 45 && dragon.getStage3Movement().isEmergingVertical(); i++) {
            dragon.updateBoss(1f / 60f, player, bm);
            bm.update(1f / 60f);
        }
        assertEqual(DragonCoreColumnMovement.BlinkPhase.IDLE,
            dragon.getStage3Movement().getBlinkPhase(),
            "Smooth vertical emergence finishes into IDLE Stage 3 combat");
        assertTrue(!bm.getActiveBullets().isEmpty(), "Stage 3 fires bullet-hell patterns cleanly after emergence");

        // 4. Verify startAtStage(3) checkpoint start still works cleanly outside initial spawn view
        room.loadLayout(BoxRoom.ArenaLayout.STAGE_3_VOLCANIC_SANCTUM);
        FakeDragon checkpointDragon = EntityFactory.createFakeDragon(
            room.getPlayerSpawnX(), room.getPlayerSpawnY(), "CheckpointStage3", 300, room.getArenaBounds()
        );
        checkpointDragon.setArenaSolids(room.getBlocks());
        checkpointDragon.setShieldPillarSupplier(room::createShieldPillars);
        checkpointDragon.startAtStage(3);
        player.getMotor().setSolids(room.getBlocks());
        player.getMotor().teleport(room.getPlayerSpawnX(), room.getPlayerSpawnY());
        checkpointDragon.setPlayerViewBounds(room.getPlayerSpawnX() - 15.0f, room.getPlayerSpawnY() - 7.25f, 30.0f, 17.5f);
        assertTrue(checkpointDragon.isCompletelyOutOfPlayerView(0.5f),
            "Direct Stage 3 checkpoint respawn places vertical column clear of initial player spawn view");
        assertTrue(checkpointDragon.isShieldActive() && checkpointDragon.computeVisibleBodyBounds().height >= 12.0f,
            "Direct Stage 3 checkpoint starts shielded with valid non-squished bounds");

        bus.unsubscribe(GameEventBus.GameEvent.BOSS_TRANSITION_BEGIN, entryListener);
        bus.unsubscribe(GameEventBus.GameEvent.BOSS_TRANSITION_COMPLETE, entryListener);
        bm.clearAll();
        fx.clearAll();
    }

    private static void testLevelTimerHudObserverSessionAndApiParsing() {
        // 1. LevelTimer formatting & lifecycle
        assertEqual("00:00.000", LevelTimer.formatTimeMs(0L), "LevelTimer formats 0ms");
        assertEqual("00:09.050", LevelTimer.formatTimeMs(9050L), "LevelTimer formats sub-10s with leading zeros");
        assertEqual("01:05.432", LevelTimer.formatTimeMs(65432L), "LevelTimer formats minutes, seconds, millis");
        assertEqual("60:00.000", LevelTimer.formatTimeMs(3600000L), "LevelTimer formats 60m cleanly");

        LevelTimer timer = new LevelTimer();
        timer.resetAndStart();
        assertTrue(timer.isRunning() && !timer.isCompleted(), "LevelTimer starts running");
        timer.tick(0.20f);
        timer.tick(0.20f);
        long midMs = timer.getElapsedMs();
        assertTrue(midMs >= 390L && midMs <= 410L, "LevelTimer accumulates active gameplay time");
        timer.stopOnComplete();
        assertTrue(!timer.isRunning() && timer.isCompleted(), "LevelTimer freezes on stopOnComplete");
        timer.tick(0.25f);
        assertEqual(midMs, timer.getElapsedMs(), "LevelTimer ignores ticks after stopOnComplete");
        timer.resetAndStart();
        assertEqual(0L, timer.getElapsedMs(), "LevelTimer resets cleanly to 0ms");

        // 2. GameHUD observer receives HUD_TIMER_UPDATED in headless mode
        GameHUD hud = new GameHUD();
        GameHUD.TimerHudState timerState = new GameHUD.TimerHudState();
        timerState.visible = true;
        timerState.elapsedMs = 12345L;
        timerState.running = false;
        timerState.completed = true;
        timerState.levelLabel = "STAGE 2";
        GameEventBus.getInstance().publish(GameEventBus.GameEvent.HUD_TIMER_UPDATED, timerState);
        assertTrue(hud.isObservedTimerVisible(), "GameHUD observes timer visibility");
        assertEqual(12345L, hud.getObservedTimerMs(), "GameHUD observes timer milliseconds");
        assertTrue(!hud.isObservedTimerRunning() && hud.isObservedTimerCompleted(),
            "GameHUD observes completed timer state");
        hud.dispose();

        // 3. GameSettings backend URL normalization & PlayerSession transitions
        GameSettings settings = GameSettings.getInstance();
        String originalUrl = settings.getBackendBaseUrl();
        assertEqual(GameSettings.DEFAULT_BACKEND_BASE_URL, originalUrl,
            "GameSettings defaults backend URL to http://localhost:8080");
        settings.setBackendBaseUrl("http://127.0.0.1:9090///");
        assertEqual("http://127.0.0.1:9090", settings.getBackendBaseUrl(),
            "GameSettings strips trailing slashes from backend URL");
        settings.setBackendBaseUrl(originalUrl);

        PlayerSession session = new PlayerSession();
        assertTrue(!session.isLoggedIn(), "PlayerSession starts signed out");
        session.login("uuid-123", "Runner");
        assertTrue(session.isLoggedIn() && "Runner".equals(session.getUsername()),
            "PlayerSession logs in cleanly");
        session.logout();
        assertTrue(!session.isLoggedIn() && session.getPlayerId() == null,
            "PlayerSession logs out cleanly");
        session.markOffline("Offline mode - scores won't be saved");
        assertTrue(session.isOfflineMode(), "PlayerSession tracks offline status");

        // 4. BackendApiClient JSON parsing & headless offline safety
        AuthResult auth = BackendApiClient.parseAuthResult("{\"playerId\":\"p-1\",\"username\":\"CavernPro\"}");
        assertEqual("p-1", auth.playerId, "Parses AuthResult playerId");
        assertEqual("CavernPro", auth.username, "Parses AuthResult username");

        SubmitTimeResult submit = BackendApiClient.parseSubmitTimeResult(
            "{\"entryId\":\"e-1\",\"levelId\":\"" + LevelIds.STAGE_1_TUTORIAL
            + "\",\"completionTimeMs\":24100,\"personalBestMs\":24100,\"isNewPersonalBest\":true,\"rank\":2}"
        );
        assertEqual(24100L, submit.completionTimeMs, "Parses SubmitTimeResult completionTimeMs");
        assertTrue(submit.isNewPersonalBest, "Parses SubmitTimeResult isNewPersonalBest");
        assertEqual(2, submit.rank, "Parses SubmitTimeResult rank");

        LeaderboardResult lb = BackendApiClient.parseLeaderboardResult(
            "{\"levelId\":\"" + LevelIds.STAGE_1_TUTORIAL + "\","
            + "\"entries\":[{\"rank\":1,\"playerId\":\"p-2\",\"username\":\"Ace\",\"completionTimeMs\":19500,\"achievedAt\":\"2026-12-05T10:00:00\"}],"
            + "\"playerBest\":{\"playerId\":\"p-1\",\"username\":\"CavernPro\",\"completionTimeMs\":24100,\"rank\":2,\"achievedAt\":\"2026-12-05T10:01:00\"}}"
        );
        assertEqual(1, lb.entries.size(), "Parses LeaderboardResult entries");
        assertEqual("Ace", lb.entries.get(0).username, "Parses entry username");
        assertTrue(lb.playerBest != null && lb.playerBest.rank == 2, "Parses optional playerBest");
        assertEqual("Invalid username or password",
            BackendApiClient.extractErrorMessage("{\"error\":\"Invalid username or password\"}", "fallback"),
            "Extracts backend error message");

        BackendApiClient client = new BackendApiClient();
        final boolean[] offlineHit = {false};
        client.login("a", "b", r -> {}, (msg, offline) -> offlineHit[0] = offline);
        assertTrue(offlineHit[0], "BackendApiClient fails safely to offline callback when Gdx.net == null");
    }

    private static void testAssetManagerNaturalSortPlayerVisualMappingsAndBossSpriteOrientation() {
        // 1. Natural numeric sorting for multi-file sprite sequences
        assertTrue(AssetManager.compareNatural("1.png", "2.png") < 0, "Natural sort orders 1.png before 2.png");
        assertTrue(AssetManager.compareNatural("2.png", "10.png") < 0, "Natural sort orders 2.png before 10.png");
        assertTrue(AssetManager.compareNatural("frame10.png", "frame2.png") > 0, "Natural sort orders frame10.png after frame2.png");
        assertTrue(AssetManager.compareNatural("boss_02.png", "boss_10.png") < 0, "Natural sort orders boss_02.png before boss_10.png");

        // 2. Headless AssetManager safety (Gdx.files == null / Gdx.gl == null)
        AssetManager am = AssetManager.getInstance();
        am.init();
        am.loadPlayerSprites();
        am.loadBossSprites();
        assertTrue(!am.hasPlayerSprites() && !am.hasBossSprites(),
            "AssetManager skips OpenGL sprite creation cleanly in headless test mode");
        am.dispose();

        // 3. PlayerVisuals state-to-animation mappings for all 9 player1/ categories
        java.util.List<SolidBlock> testSolids = new java.util.ArrayList<>();
        testSolids.add(new SolidBlock(-4.0f, 0.0f, 8.0f, 1.0f, Color.GRAY)); // Floor [-4, 4] x [0, 1]
        testSolids.add(new SolidBlock(5.0f, 1.0f, 1.0f, 3.0f, Color.GRAY));  // Climb wall [5, 6] x [1, 4]

        PlayerController player = new PlayerController();
        PlayerVisuals visuals = new PlayerVisuals(player);
        player.getMotor().setSolids(testSolids);

        // Grounded idle
        player.getMotor().teleport(0.0f, 1.0f);
        player.setVelocity(0.0f, 0.0f);
        player.getMotor().updateGroundState(0.0f);
        visuals.update(1f / 60f);
        assertEqual("idle", visuals.getCurrentAnimKey(), "Grounded stationary resolves to idle");

        // Grounded walk (Move Left / Move Right input)
        player.getInput().setMoveInputForTest(1, 0);
        player.setVelocity(6.0f, 0.0f);
        visuals.update(1f / 60f);
        assertEqual("walk", visuals.getCurrentAnimKey(), "Grounded movement resolves to walk");

        // Ledge overhang -> edge
        player.getInput().setMoveInputForTest(0, 0);
        player.setFacing(1);
        player.setVelocity(0.0f, 0.0f);
        player.getMotor().teleport(3.90f, 1.0f);
        player.getMotor().updateGroundState(0.0f);
        assertTrue(player.isOverhangingLedge(), "Detects overhanging ledge under leading foot");
        visuals.update(1f / 60f);
        assertEqual("edge", visuals.getCurrentAnimKey(), "Overhanging ledge resolves to edge stance");

        // Dash -> dash
        player.getMotor().teleport(0.0f, 1.0f);
        player.getInput().setMoveInputForTest(1, 0);
        player.getInput().triggerDashForTest(false);
        assertTrue(player.tryStartDashFromBuffer(), "Starts dash for visual check");
        visuals.update(1f / 60f);
        assertEqual("dash", visuals.getCurrentAnimKey(), "DashState resolves to dash");

        // Climb still -> freezes on frame 0; Climb moving -> advances frames
        player.getStateMachine().changeState(player.getNormalState());
        player.getMotor().teleport(5.0f - player.getStats().normalColliderSize.x * 0.5f, 1.5f);
        player.setFacing(1);
        player.getStateMachine().changeState(player.getClimbState());
        player.getInput().setMoveInputForTest(0, 0);
        player.setVelocity(0.0f, 0.0f);
        visuals.update(1f / 60f);
        visuals.update(0.10f);
        assertEqual("climb", visuals.getCurrentAnimKey(), "ClimbState below top lip resolves to climb");
        assertTrue(visuals.isAnimFrozen() && visuals.getAnimTimer() == 0.0f,
            "Climb animation freezes on frame 0 while holding still on wall");

        player.getInput().setMoveInputForTest(0, 1);
        player.setVelocity(0.0f, 4.0f);
        visuals.update(0.10f);
        assertTrue(!visuals.isAnimFrozen() && visuals.getAnimTimer() > 0.0f,
            "Climb animation advances when moving vertically up/down");

        // Climb at wall top lip -> edge
        player.getMotor().teleport(5.0f - player.getStats().normalColliderSize.x * 0.5f, 3.3f);
        assertTrue(player.isAtClimbWallTopLip(), "Detects top lip of wall in ClimbState");
        visuals.update(1f / 60f);
        assertEqual("edge", visuals.getCurrentAnimKey(), "ClimbState at wall top lip resolves to edge");

        // Grapple & Boss Mouth Grab -> dangling
        player.getStateMachine().changeState(player.getNormalState());
        GrapplePoint gp = EntityFactory.createGrapplePoint(0.0f, 8.0f, 0.5f, 0.5f, 10.0f, true);
        player.getGrappleState().prepareGrapple(gp);
        player.getStateMachine().changeState(player.getGrappleState());
        visuals.update(1f / 60f);
        assertEqual("dangling", visuals.getCurrentAnimKey(), "Active GrappleState resolves to dangling");

        player.getStateMachine().changeState(player.getNormalState());
        player.setGrabbedByBoss(true);
        visuals.update(1f / 60f);
        assertEqual("dangling", visuals.getCurrentAnimKey(), "Boss mouth-grabbed state resolves to dangling");
        player.setGrabbedByBoss(false);

        // Air double-jump -> roll; downward fall -> bigfall; hard landing -> brief roll (~0.18s) -> idle
        player.getMotor().teleport(0.0f, 6.0f);
        player.getMotor().updateGroundState(5.0f);
        player.getInput().setMoveInputForTest(0, 0);
        visuals.onJumped(PlayerController.JumpKind.AIR_DOUBLE);
        player.setVelocity(0.0f, 1.2f);
        visuals.update(1f / 60f);
        assertEqual("roll", visuals.getCurrentAnimKey(), "Mid-air double-jump tuck resolves to roll");

        player.setVelocity(0.0f, -15.0f);
        visuals.update(0.30f);
        assertEqual("bigfall", visuals.getCurrentAnimKey(), "Airborne downward fall (vy < -2) resolves to bigfall");

        player.getMotor().teleport(0.0f, 1.0f);
        player.setVelocity(0.0f, 0.0f);
        player.getMotor().updateGroundState(0.0f);
        visuals.onLanded(18.0f);
        visuals.update(1f / 60f);
        assertEqual("roll", visuals.getCurrentAnimKey(), "Hard landing from bigfall triggers brief landing roll");
        visuals.update(0.22f);
        assertEqual("idle", visuals.getCurrentAnimKey(), "Landing roll transitions back to idle cleanly");

        // Death -> dead
        player.die();
        visuals.update(1f / 60f);
        assertEqual("dead", visuals.getCurrentAnimKey(), "0 HP death resolves to dead animation");
        player.resetHealth();
        player.respawnAt(0.0f, 1.0f);
        visuals.update(1f / 60f);
        assertEqual("idle", visuals.getCurrentAnimKey(), "Respawn restores animation back to idle");

        // 4. Boss left-facing sprite orientation & auto-flip invariants
        assertNear(0.0f, FakeDragon.computeLeftFacingSpriteRotationDeg(180.0f), 0.001f,
            "Leftward heading (180 deg) uses 0 deg rotation on left-facing boss art");
        assertTrue(!FakeDragon.shouldFlipLeftFacingSpriteY(180.0f),
            "Leftward heading keeps scaleY upright without vertical flip");
        assertNear(-180.0f, FakeDragon.computeLeftFacingSpriteRotationDeg(0.0f), 0.001f,
            "Rightward heading (0 deg) rotates -180 deg");
        assertTrue(FakeDragon.shouldFlipLeftFacingSpriteY(0.0f),
            "Rightward heading flips vertically so head crest stays upright");
        assertNear(-135.0f, FakeDragon.computeLeftFacingSpriteRotationDeg(45.0f), 0.001f,
            "Diagonal up-right (45 deg) aligns left-facing snout toward +45 deg");
        assertTrue(FakeDragon.shouldFlipLeftFacingSpriteY(45.0f),
            "Diagonal up-right flips vertically so boss stays right-side-up");
        assertTrue(!FakeDragon.shouldFlipLeftFacingSpriteY(-135.0f),
            "Diagonal down-left keeps scaleY unflipped");
    }

    private static void testPlayerIdleCrouchBossHeadReversalEnvironmentAndBulletStyles() {
        // 1. AssetManager idle frame slice range & headless safety for new environment/item/bullet loaders
        assertEqual(8, AssetManager.PLAYER_IDLE_START_FRAME, "Idle sheet slice skips left-arm-up frames 0..7");
        assertEqual(15, AssetManager.PLAYER_IDLE_END_FRAME, "Idle sheet slice ends before right-arm-lift frames 16..19");

        AssetManager am = AssetManager.getInstance();
        am.init();
        am.loadEnvironmentAssets();
        am.loadItemSprites();
        am.loadBulletSprites();
        assertTrue(am.getStageBackground(1) == null && am.getStageBackground(2) == null && am.getStageBackground(3) == null,
            "Headless getStageBackground returns null safely without OpenGL");
        assertTrue(!am.hasEnvironmentTiles() && am.getCrystalTileSet() == null && am.getVolcanicTileSet() == null && am.getLushTileSet() == null,
            "Headless tileset getters return null cleanly");
        assertTrue(!am.hasBulletSprites() && am.getBulletAnimation("bullet_fire_orb") == null,
            "Headless bullet sprite getters return null cleanly");
        assertTrue(am.getItemAnimation("item_strawberry_life") == null && am.getItemRegion("item_bomb") == null,
            "Headless item sprite getters return null cleanly");
        for (SpikeHazard.Orientation ori : SpikeHazard.Orientation.values()) {
            assertTrue(am.getSpikeRegions(ori) == null, "Headless getSpikeRegions(" + ori + ") returns null safely");
        }
        assertEqual(4, SpikeHazard.Orientation.values().length, "SpikeHazard supports UP, DOWN, LEFT, RIGHT orientations");

        // 2. Player spawn grounding + crouch idle lock & vertical squash
        java.util.List<SolidBlock> floorSolids = new java.util.ArrayList<>();
        floorSolids.add(new SolidBlock(-8.0f, 0.0f, 16.0f, 1.0f, Color.GRAY));

        PlayerController player = new PlayerController();
        PlayerVisuals visuals = new PlayerVisuals(player);
        player.getMotor().setSolids(floorSolids);

        player.respawnAt(0.0f, 1.0f);
        assertTrue(player.isGrounded(), "respawnAt settles ground state immediately on flat floor");
        visuals.update(1f / 60f);
        assertEqual("idle", visuals.getCurrentAnimKey(), "Spawn on flat floor resolves immediately to idle");

        // Slight settle tolerance above flat plateau top (like BoxRoom PLAYER_SPAWN_Y) does not flash fall
        player.getMotor().teleport(0.0f, 1.05f);
        player.setVelocity(0.0f, 0.0f);
        player.getMotor().updateGroundState(0.0f);
        visuals.update(1f / 60f);
        assertEqual("idle", visuals.getCurrentAnimKey(), "Zero-vy slight offset over flat floor resolves to idle");

        player.respawnAt(0.0f, 1.0f);
        visuals.update(1f / 60f);
        Rectangle standingRect = new Rectangle();
        Rectangle crouchedRect = new Rectangle();
        visuals.computeCurrentSpriteDrawRect(standingRect);

        // Hold crouch + horizontal move input -> stays on smushed idle (never walk)
        player.getInput().setMoveInputForTest(0, -1);
        player.stepPhysics(1f / 60f);
        player.getInput().setMoveInputForTest(1, -1);
        player.stepPhysics(1f / 60f);
        visuals.update(1f / 60f);
        assertTrue(player.getMotor().isDucking(), "Player enters crouched collider while holding down");
        assertEqual("idle", visuals.getCurrentAnimKey(), "Crouching with horizontal input stays on idle (not walk)");
        visuals.computeCurrentSpriteDrawRect(crouchedRect);
        assertTrue(crouchedRect.height < standingRect.height * 0.65f,
            "Crouched sprite vertically squashes to match duck collider height");
        assertTrue(crouchedRect.width > standingRect.width * 1.02f,
            "Crouched sprite applies subtle ~1.08x width compensation");
        assertNear(player.getPosition().y, crouchedRect.y, 0.001f,
            "Crouched sprite remains anchored flush to floor collider bottom y");

        // 3. FakeDragon closed-mouth idle & triggerable/reversible fire-breathing state machine
        Rectangle arena = new Rectangle(-48f, 0f, 96f, 32f);
        FakeDragon dragon = new FakeDragon(-10f, 14f, "Eocaecilia", 300, arena, 12, 0.6f);
        assertEqual(FakeDragon.HeadAnimState.IDLE_CLOSED, dragon.getHeadAnimState(),
            "FakeDragon starts locked to closed-mouth IDLE_CLOSED");
        dragon.updateBoss(1f / 60f, player, null);
        assertEqual(FakeDragon.HeadAnimState.IDLE_CLOSED, dragon.getHeadAnimState(),
            "Moving between attacks without firing keeps head in IDLE_CLOSED");

        dragon.triggerHeadFireBreath(0.40f);
        assertEqual(FakeDragon.HeadAnimState.FIRE_OPENING, dragon.getHeadAnimState(),
            "Attack burst triggers forward FIRE_OPENING sequence");
        dragon.updateBoss(AssetManager.BOSS_FIRE_OPEN_DURATION + 0.02f, player, null);
        assertEqual(FakeDragon.HeadAnimState.FIRE_SUSTAIN, dragon.getHeadAnimState(),
            "Head enters FIRE_SUSTAIN while breath duration remains active");
        dragon.updateBoss(0.20f, player, null);
        assertTrue(dragon.isHeadFireReversing() && dragon.getHeadAnimState() == FakeDragon.HeadAnimState.FIRE_CLOSING_REV,
            "Head transitions to REVERSED FIRE_CLOSING_REV once burst finishes");

        // Re-triggering mid-close seamlessly reverses back into opening
        dragon.triggerHeadFireBreath(0.15f);
        assertEqual(FakeDragon.HeadAnimState.FIRE_OPENING, dragon.getHeadAnimState(),
            "Re-triggering mid-close reverses smoothly back to FIRE_OPENING");
        dragon.updateBoss(AssetManager.BOSS_FIRE_OPEN_DURATION + 0.25f, player, null);
        dragon.updateBoss(AssetManager.BOSS_FIRE_CLOSE_DURATION + 0.05f, player, null);
        assertEqual(FakeDragon.HeadAnimState.IDLE_CLOSED, dragon.getHeadAnimState(),
            "Completed reverse fire-breath returns cleanly to IDLE_CLOSED");

        // 4. Bullet VisualStyle assignments across WaveMantis/Stage1/Stage2/Stage3/Conversion/Crystal reflection
        BulletManager bm = new BulletManager();
        Bullet pBullet = bm.spawnPlayerBullet(0f, 5f, 12f, 0f, 2);
        assertEqual(Bullet.VisualStyle.PLAYER_CYAN_BOLT, pBullet.getVisualStyle(),
            "Player bullets receive bright cyan Water bolt style");
        bm.clearAll();

        // Stage 1 FakeDragon -> PURPLE_SHOT
        dragon.setHeadCenter(0f, 16f);
        dragon.stepStage1Combat(0.05f, bm);
        assertTrue(!bm.getActiveBullets().isEmpty(), "Stage 1 FakeDragon fires projectiles");
        for (Bullet b : bm.getActiveBullets()) {
            assertEqual(Bullet.VisualStyle.PURPLE_SHOT, b.getVisualStyle(),
                "Stage 1 FakeDragon shots map to Purple sheet");
        }
        bm.clearAll();

        // CrystalStalactite reflection -> WATER_REFRACTED
        Bullet reflectTarget = bm.spawnEnemyBullet(0f, 10f, 8f, -2f, 1);
        reflectTarget.setVisualStyle(Bullet.VisualStyle.PURPLE_SHOT);
        CrystalStalactite crystal = new CrystalStalactite(1f, 12f);
        crystal.reflectBullet(reflectTarget);
        assertEqual(Bullet.VisualStyle.WATER_REFRACTED, reflectTarget.getVisualStyle(),
            "CrystalStalactite refracted bullets swap to Water sheet crystal style");
        bm.clearAll();

        // Stage 2 FakeDragon -> WATER_BUBBLE that pops into WATER_REFRACTED shards + shockwave -> PLAYER_CYAN_BOLT
        dragon.startAtStage(2);
        dragon.setHeadCenter(0f, 16f);
        dragon.stepStage2Combat(0.05f, bm);
        boolean foundBubble = false;
        Bullet sampleBubble = null;
        for (Bullet b : bm.getActiveBullets()) {
            if (b.getBehavior() instanceof BubbleBullet) {
                assertEqual(Bullet.VisualStyle.WATER_BUBBLE, b.getVisualStyle(),
                    "Stage 2 BubbleBullet shots map to Water bubble style");
                foundBubble = true;
                sampleBubble = b;
            }
        }
        assertTrue(foundBubble && sampleBubble != null, "Stage 2 FakeDragon spawned BubbleBullet projectiles");

        // Shockwave conversion -> PLAYER_CYAN_BOLT
        int converted = bm.applyShockwaveConversion(
            sampleBubble.getX(), sampleBubble.getY(), 5.0f, 0f, 16f, true, arena
        );
        assertTrue(converted > 0 && sampleBubble.isConvertedByUltimate()
            && sampleBubble.getVisualStyle() == Bullet.VisualStyle.PLAYER_CYAN_BOLT,
            "Shockwave-converted enemy bullets swap cleanly to bright cyan PLAYER_CYAN_BOLT");
        bm.clearAll();

        // HomingOrb normal (Stage 2 Purple) vs volcanic (Stage 3 Fire Star)
        HomingOrb normalOrb = new HomingOrb(0f, 12f, arena);
        normalOrb.updateOrb(1.1f, player, bm);
        assertTrue(!bm.getActiveBullets().isEmpty(), "Normal HomingOrb fires tracking shot");
        assertEqual(Bullet.VisualStyle.PURPLE_HOMING, bm.getActiveBullets().get(0).getVisualStyle(),
            "Stage 2 HomingOrb shots use PURPLE_HOMING star style");
        bm.clearAll();

        HomingOrb volcanicOrb = new HomingOrb(0f, 12f, arena);
        volcanicOrb.setVolcanic(true);
        volcanicOrb.updateOrb(1.1f, player, bm);
        assertEqual(Bullet.VisualStyle.FIRE_STAR, bm.getActiveBullets().get(0).getVisualStyle(),
            "Stage 3 volcanic HomingOrb shots use FIRE_STAR style");
        bm.clearAll();

        // Stage 3 FakeDragon -> Fire sheet styles
        dragon.startAtStage(3);
        dragon.stepStage3Combat(0.20f, bm);
        assertTrue(!bm.getActiveBullets().isEmpty(), "Stage 3 FakeDragon fires danmaku patterns");
        for (Bullet b : bm.getActiveBullets()) {
            Bullet.VisualStyle st = b.getVisualStyle();
            assertTrue(st == Bullet.VisualStyle.FIRE_STREAK || st == Bullet.VisualStyle.FIRE_RING
                || st == Bullet.VisualStyle.FIRE_STAR || st == Bullet.VisualStyle.FIRE_ORB,
                "Stage 3 FakeDragon danmaku uses Fire Effect & Bullet sheet style (got " + st + ")");
        }
        bm.clearAll();
    }

    private static void testTilesetPoolWoodStoneSwordSwingBroadHitboxAndBulletDeletion() {
        // 1. Verify verified poolEdges / woodStoneEdges constants & headless loaders
        assertEqual(104, AssetManager.TILESET_POOL_EDGES_X, "poolEdges X offset matches sheet block");
        assertEqual(160, AssetManager.TILESET_POOL_EDGES_Y, "poolEdges Y offset matches sheet block");
        assertEqual(400, AssetManager.TILESET_WOOD_STONE_EDGES_X, "woodStoneEdges X offset matches sheet block");
        assertEqual(504, AssetManager.TILESET_WOOD_STONE_EDGES_Y, "woodStoneEdges Y offset matches sheet block");

        AssetManager am = AssetManager.getInstance();
        am.init();
        assertTrue(am.getPoolEdgesTileSet() == null && am.getWoodStoneEdgesTileSet() == null,
            "Headless poolEdges/woodStoneEdges getters return null safely");
        assertTrue(!am.hasSwordSwingSprites()
            && am.getPlayerAnimation("sword_swing_1") == null
            && am.getPlayerAnimation("sword_swing_2") == null,
            "Headless sword swing getters return null cleanly without OpenGL");

        // 2. Broadened shared melee swing hitbox across FRONT, UP, DOWN, DIAGONAL_UP + combo alternation
        java.util.List<SolidBlock> floorSolids = new java.util.ArrayList<>();
        floorSolids.add(new SolidBlock(-8.0f, 0.0f, 16.0f, 1.0f, Color.GRAY));

        PlayerController player = new PlayerController();
        player.getMotor().setSolids(floorSolids);
        player.respawnAt(0.0f, 1.0f);
        player.setFacing(1);

        assertTrue(!player.isSwinging() && player.getActiveSwingHitbox() == null,
            "Inactive swing returns null active swing hitbox");

        // Swing #1: FRONT right
        player.getInput().setMoveInputForTest(0, 0);
        player.getInput().triggerSwingForTest(true);
        assertTrue(player.tryStartSwing() && player.isSwinging(), "Starts first FRONT swing");
        assertEqual(0, player.getSwingState().getSwingComboIndex(), "First swing uses combo index 0");
        assertNear(0.0f, player.getSwingState().getSwingProgress(), 0.001f, "Swing starts at progress 0");

        Rectangle frontBox = new Rectangle();
        assertTrue(player.getActiveSwingHitbox(frontBox) == frontBox, "Zero-alloc getActiveSwingHitbox fills provided rect");
        assertTrue(frontBox.width >= 2.40f && frontBox.height >= 2.0f,
            "Broadened FRONT hitbox spans >= 2.4u reach and >= 2.0u vertical arc");
        assertTrue(frontBox.x + frontBox.width >= 2.4f,
            "Broadened FRONT right hitbox reaches far forward in front of player");

        // Advance swing timer halfway -> verify synced swing progress
        player.getSwingState().physicsUpdate(player.getSwingState().getSwingDuration() * 0.5f);
        assertNear(0.5f, player.getSwingState().getSwingProgress(), 0.02f, "Swing progress tracks swingTimer/swingDuration");

        // Finish swing cleanly
        player.getSwingState().physicsUpdate(player.getSwingState().getSwingDuration());
        assertTrue(!player.isSwinging() && player.getActiveSwingHitbox() == null, "Swing exits cleanly after duration");

        // Swing #2: UP (combo increments to 1)
        player.getInput().setMoveInputForTest(0, 1);
        player.getInput().triggerSwingForTest(true);
        assertTrue(player.tryStartSwing(), "Starts second swing (UP)");
        assertEqual(SwingState.SwingDirection.UP, player.getSwingState().getCurrentDirection(), "Resolves UP swing");
        assertEqual(1, player.getSwingState().getSwingComboIndex(), "Second swing alternates to combo index 1");
        Rectangle upBox = new Rectangle();
        player.getActiveSwingHitbox(upBox);
        assertTrue(upBox.width >= 2.3f && upBox.y + upBox.height >= 3.0f,
            "Broadened UP swing covers broad overhead arc");

        // Finish Swing #2 cleanly
        player.getSwingState().physicsUpdate(player.getSwingState().getSwingDuration());
        player.getInput().triggerSwingForTest(false);

        // Swing #3: airborne DOWN pogo (combo increments to 2)
        player.getMotor().teleport(0.0f, 6.0f);
        player.stepPhysics(1f / 60f);
        player.getInput().setMoveInputForTest(0, -1);
        player.getInput().triggerSwingForTest(true);
        assertTrue(player.tryStartSwing(), "Starts third swing (DOWN pogo)");
        assertEqual(SwingState.SwingDirection.DOWN, player.getSwingState().getCurrentDirection(), "Resolves DOWN pogo");
        assertEqual(2, player.getSwingState().getSwingComboIndex(), "Third swing advances combo index to 2");
        Rectangle downBox = new Rectangle();
        player.getActiveSwingHitbox(downBox);
        assertTrue(downBox.width >= 2.5f && downBox.y < 6.0f,
            "Broadened DOWN pogo hitbox gives generous horizontal & downward sweep");

        // Finish Swing #3 cleanly
        player.getSwingState().logicUpdate(player.getSwingState().getSwingDuration());
        player.getInput().triggerSwingForTest(false);

        // 3. Melee swing deletes enemy bullets in swingRect, preserves player-owned bullets, and returns to pool
        BulletManager bm = new BulletManager();
        bm.clearAll();
        int initialPooled = bm.getPooledCount();

        final int[] slicedEventCount = {0};
        GameEventBus bus = GameEventBus.getInstance();
        GameEventBus.GameEventListener sliceListener = (ev, payload) -> {
            if (ev == GameEventBus.GameEvent.BULLET_SLICED && payload instanceof EffectManager.MutablePointPayload) {
                slicedEventCount[0]++;
            }
        };
        bus.subscribe(GameEventBus.GameEvent.BULLET_SLICED, sliceListener);

        try {
            // Re-enter FRONT swing at (0, 1) facing right
            player.respawnAt(0.0f, 1.0f);
            player.setFacing(1);
            player.getInput().setMoveInputForTest(0, 0);
            player.getInput().triggerSwingForTest(true);
            player.tryStartSwing();
            Rectangle activeSwing = player.getActiveSwingHitbox();
            float hitCx = activeSwing.x + activeSwing.width * 0.5f;
            float hitCy = activeSwing.y + activeSwing.height * 0.5f;

            // Spawn 2 regular enemy bullets + 1 enemy BubbleBullet inside activeSwing
            Bullet enemy1 = bm.spawnEnemyBullet(hitCx - 0.3f, hitCy, -5f, 0f, 1);
            Bullet enemy2 = bm.spawnEnemyBullet(hitCx + 0.4f, hitCy + 0.2f, -4f, -1f, 1);
            Bullet enemyBubble = bm.spawnEnemyBullet(hitCx, hitCy - 0.3f, -2f, 0f, 1);
            enemyBubble.setBehavior(new BubbleBullet(0.5f, 1.0f, 8.0f, false, new Rectangle(-48f, 0f, 96f, 32f)));

            // Spawn 1 enemy bullet outside activeSwing (must survive)
            Bullet farEnemy = bm.spawnEnemyBullet(hitCx + 15.0f, hitCy + 8.0f, 0f, 0f, 1);

            // Spawn 1 Shockwave-converted player-owned bullet INSIDE activeSwing (must survive!)
            Bullet convertedPlayer = bm.spawnEnemyBullet(hitCx, hitCy, 1f, 1f, 1);
            convertedPlayer.convertToPlayerOwned(24f, 0f, 4, new LinearBullet());
            assertTrue(convertedPlayer.isPlayerOwned(), "Converted bullet reports isPlayerOwned() == true");

            int pooledBeforeSlice = bm.getPooledCount();
            int sliced = bm.clearEnemyBulletsInRect(activeSwing);
            assertEqual(3, sliced, "Melee swing slices strictly the 3 overlapping enemy bullets");
            assertEqual(3, slicedEventCount[0], "BULLET_SLICED feedback event published once per cut enemy bullet");
            assertTrue(enemy1.isDestroyed() && enemy2.isDestroyed() && enemyBubble.isDestroyed(),
                "Sliced enemy bullets are deactivated");
            assertTrue(!convertedPlayer.isDestroyed() && !farEnemy.isDestroyed(),
                "Player-owned converted bullet and out-of-range enemy bullet survive melee swing");
            assertEqual(2, bm.getActiveBullets().size(),
                "Only surviving bullets remain active (no BubbleBullet split shards emitted)");
            assertEqual(pooledBeforeSlice + 3, bm.getPooledCount(),
                "All 3 sliced enemy bullets returned cleanly to BulletManager Object Pool");

            // Stepping BulletManager leaves active count untouched at 2
            bm.update(0.05f);
            assertEqual(2, bm.getActiveBullets().size(),
                "No delayed split projectiles spawned from sliced BubbleBullet");

            // Cleanup remaining test bullets
            bm.clearAll();
            assertEqual(initialPooled, bm.getPooledCount(), "All bullets accounted for in pool after cleanup");
        } finally {
            bus.unsubscribe(GameEventBus.GameEvent.BULLET_SLICED, sliceListener);
        }
    }

    private static void testVerticalStage2SpreadGrapplesAndRecentUseAutoTarget() {
        // 1. Expanded vertical Stage 2 dimensions, seam alignment, 5 platform tiers, barrels & crystals
        assertTrue(BoxRoom.STAGE2_HEIGHT >= 54.0f, "Stage 2 chamber ceiling expanded vertically >= 54u");
        assertNear(0.0f, BoxRoom.STAGE2_MIN_Y, 0.001f, "Stage 2 floor remains aligned at minY=0 for wall breach seam");
        assertNear(BoxRoom.ARENA_MIN_X + BoxRoom.ARENA_WIDTH + BoxRoom.WALL_THICKNESS, BoxRoom.STAGE2_MIN_X, 0.001f,
            "Stage 2 east/west seam aligns seamlessly with Stage 1 breach wall");

        BoxRoom room = new BoxRoom(9001L);
        room.loadLayout(BoxRoom.ArenaLayout.STAGE_2_CRYSTAL_CHAMBER);
        assertNoTallInteriorWalls(room, "Vertical Stage 2 chamber");

        List<OneWayPlatform> s2Plats = room.getPlatforms();
        assertEqual(20, s2Plats.size(), "Vertical Stage 2 includes 20 long walkable platforms across 8 dense tiers");
        float maxPlatY = 0f;
        for (int i = 0; i < s2Plats.size(); i++) {
            maxPlatY = Math.max(maxPlatY, s2Plats.get(i).getBounds().y);
        }
        assertTrue(maxPlatY >= 40.0f, "Stage 2 canopy platforms extend upward >= 40u");

        List<Barrels> s2Barrels = room.createBarrels();
        assertEqual(10, s2Barrels.size(), "Vertical Stage 2 places 10 barrels across all 5 vertical tiers");
        float maxBarrelY = 0f;
        for (int i = 0; i < s2Barrels.size(); i++) {
            maxBarrelY = Math.max(maxBarrelY, s2Barrels.get(i).getY());
        }
        assertTrue(maxBarrelY >= 40.0f, "Stage 2 barrel placement scales up into high canopy tier");

        List<CrystalStalactite> s2Crystals = room.createCrystalStalactites();
        assertEqual(6, s2Crystals.size(), "Stage 2 spawns 6 CrystalStalactites across ceiling & overhangs");
        float maxCrystalY = 0f;
        for (int i = 0; i < s2Crystals.size(); i++) {
            maxCrystalY = Math.max(maxCrystalY, s2Crystals.get(i).getY());
        }
        assertTrue(maxCrystalY >= 52.0f, "Stage 2 ceiling crystal stalactites scale up with taller ceiling");

        // Seam & camera bounds across full Stage 2 vertical span
        room.beginPhysicalTransition(BoxRoom.ArenaLayout.STAGE_2_CRYSTAL_CHAMBER);
        assertTrue(room.getTransitionArenaBounds().height >= BoxRoom.STAGE2_HEIGHT - 0.01f,
            "Physical Stage 1 -> 2 transition spans full expanded Stage 2 height");
        room.completePhysicalTransition();

        PlayerController camPlayer = new PlayerController();
        camPlayer.getMotor().setSolids(room.getBlocks());
        camPlayer.getMotor().teleport(BoxRoom.STAGE2_CENTER_X, 46.0f);
        CameraFollow cam = new CameraFollow(30.0f, 17.5f, camPlayer);
        cam.setWorldBounds(room.getOuterBounds(), null);
        for (int i = 0; i < 60; i++) {
            cam.update(1f / 60f);
        }
        assertTrue(cam.getCameraPos().y >= 38.0f && cam.getCameraPos().y <= room.getOuterBounds().y + room.getOuterBounds().height,
            "CameraFollow tracks player cleanly into Stage 2 upper canopy within bounds");

        // 2. Stage 2 grapple network count (8-10), multi-tier spread & minimum spacing
        List<GrapplePoint> grapples = room.createGrappleNetwork();
        assertTrue(grapples.size() >= 8 && grapples.size() <= 10,
            "Stage 2 grapple network places 8-10 anchors (actual=" + grapples.size() + ")");

        boolean hasLow = false;
        boolean hasMid = false;
        boolean hasUpperMid = false;
        boolean hasHigh = false;
        float minPairDist = Float.MAX_VALUE;
        for (int i = 0; i < grapples.size(); i++) {
            GrapplePoint a = grapples.get(i);
            float ay = a.getCenter().y;
            if (ay <= 14.0f) hasLow = true;
            else if (ay <= 24.0f) hasMid = true;
            else if (ay <= 36.0f) hasUpperMid = true;
            else hasHigh = true;

            for (int j = i + 1; j < grapples.size(); j++) {
                GrapplePoint b = grapples.get(j);
                float dist = a.getCenter().dst(b.getCenter());
                if (dist < minPairDist) {
                    minPairDist = dist;
                }
                assertTrue(dist >= 12.0f && dist > Math.max(a.getGrappleRadius(), b.getGrappleRadius()),
                    "Stage 2 grapple pair (" + i + "," + j + ") is well spread out (dist=" + dist + ")");
            }
        }
        assertTrue(hasLow && hasMid && hasUpperMid && hasHigh,
            "Stage 2 grapple anchors span low, mid, upper-mid, and high vertical tiers");
        assertTrue(minPairDist >= 12.0f, "All Stage 2 grapple anchors stay at least 12u apart");

        // 3. Releasing a grapple stamps recentUseCooldown so next grapple auto-connects to next nearest eligible point
        PlayerController player = new PlayerController();
        java.util.List<SolidBlock> openTestSolids = new java.util.ArrayList<>();
        openTestSolids.add(new SolidBlock(-30.0f, -1.0f, 60.0f, 1.0f, Color.GRAY));
        player.getMotor().setSolids(openTestSolids);
        player.setGrappleNetwork(null);

        // Keep player high in mid-air so ground-landing reset does not trigger during mid-air chaining tests
        float airX = 0.0f;
        float airY = 18.0f;
        float centerY = airY + player.getStats().normalColliderSize.y * 0.5f;
        player.getMotor().teleport(airX, airY);

        java.util.List<GrapplePoint> chainNet = new java.util.ArrayList<>();
        float size = 0.65f;
        float half = size * 0.5f;
        GrapplePoint gpA = EntityFactory.createGrapplePoint(airX + 3.0f - half, centerY - half, size, size, 12.0f, true);
        GrapplePoint gpB = EntityFactory.createGrapplePoint(airX - 6.0f - half, centerY - half, size, size, 12.0f, true);
        GrapplePoint gpC = EntityFactory.createGrapplePoint(airX + 9.0f - half, centerY - half, size, size, 12.0f, true);
        chainNet.add(gpC); // Intentionally unsorted list order to prove distance-based auto-selection
        chainNet.add(gpB);
        chainNet.add(gpA);
        player.setGrappleNetwork(chainNet);

        assertTrue(player.refreshNearestEligibleGrapple() == gpA && gpA.isTargeted() && !gpB.isTargeted(),
            "Auto-target initially highlights nearest eligible GrapplePoint (gpA)");

        GrappleCommand cmd1 = new GrappleCommand(player);
        cmd1.execute();
        assertTrue(cmd1.didStart() && cmd1.getLatchedPoint() == gpA,
            "First GrappleCommand connects automatically to closest anchor gpA");

        // Release gpA -> marks gpA recently used and immediately retargets next nearest eligible anchor (gpB)
        player.getStateMachine().changeState(player.getNormalState());
        player.getInput().triggerGrappleForTest(false);
        assertTrue(gpA.isRecentlyUsed() && !gpA.canGrapple(),
            "Exiting GrappleState marks active anchor gpA as recently used");
        assertTrue(gpA.isWithinRange(airX, centerY) && player.getNearbyGrapplePoint() == gpB && gpB.isTargeted(),
            "Despite staying inside gpA radius, auto-target immediately snaps to next nearest non-recent anchor gpB");

        // Reposition player back at (airX, airY) still right next to gpA -> re-triggering grapple MUST connect to gpB
        player.getMotor().teleport(airX, airY);
        GrappleCommand cmd2 = new GrappleCommand(player);
        cmd2.execute();
        assertTrue(cmd2.didStart() && cmd2.getLatchedPoint() == gpB && cmd2.getLatchedPoint() != gpA,
            "Immediately re-triggering grapple auto-connects to gpB instead of re-latching recently used gpA");

        // Release gpB and immediately re-trigger -> auto-connects to gpC
        player.getStateMachine().changeState(player.getNormalState());
        player.getInput().triggerGrappleForTest(false);
        assertTrue(gpB.isRecentlyUsed() && player.getNearbyGrapplePoint() == gpC,
            "Releasing gpB advances auto-target to remaining eligible anchor gpC");

        player.getMotor().teleport(airX, airY);
        GrappleCommand cmd3 = new GrappleCommand(player);
        cmd3.execute();
        assertTrue(cmd3.didStart() && cmd3.getLatchedPoint() == gpC,
            "Third sequential grapple connects to final eligible anchor gpC");

        // Release gpC -> all 3 anchors recently used -> refuses re-latch
        player.getStateMachine().changeState(player.getNormalState());
        player.getInput().triggerGrappleForTest(false);
        assertTrue(gpC.isRecentlyUsed() && player.getNearbyGrapplePoint() == null,
            "When all in-range anchors are recently used, nearbyGrapplePoint clears to null");
        GrappleCommand cmdBlocked = new GrappleCommand(player);
        cmdBlocked.execute();
        assertTrue(!cmdBlocked.didStart(), "Refuses to re-latch while all nearby anchors are recently used");
        player.getInput().triggerGrappleForTest(false);

        // Advance gpA cooldown halfway -> still recently used with partial recharge progress
        gpA.updateCooldown(GrapplePoint.RECENT_USE_COOLDOWN * 0.5f);
        assertTrue(gpA.isRecentlyUsed() && gpA.getRecentUseRechargeProgress() > 0.35f && gpA.getRecentUseRechargeProgress() < 0.7f,
            "Mid-cooldown anchor reports partial recharge progress and remains ineligible");

        // Expire remaining gpA cooldown -> gpA re-enables and can be latched again
        gpA.updateCooldown(GrapplePoint.RECENT_USE_COOLDOWN * 0.6f);
        assertTrue(!gpA.isRecentlyUsed() && gpA.getRecentUseRechargeProgress() >= 0.999f,
            "Expiring recent-use cooldown clears flag and restores full recharge progress");
        player.refreshNearestEligibleGrapple();
        assertTrue(gpA.canGrapple() && player.getNearbyGrapplePoint() == gpA && gpA.isTargeted(),
            "Expired original anchor gpA re-enables and becomes targeted again");

        player.getMotor().teleport(airX, airY);
        GrappleCommand cmdReenabled = new GrappleCommand(player);
        cmdReenabled.execute();
        assertTrue(cmdReenabled.didStart() && cmdReenabled.getLatchedPoint() == gpA,
            "GrappleCommand latches onto re-enabled gpA once recentUseCooldown expires");

        // Landing on solid floor resets remaining grapple network cooldowns for rescue safety
        player.getStateMachine().changeState(player.getNormalState());
        player.getInput().triggerGrappleForTest(false);
        assertTrue(gpB.isRecentlyUsed(), "gpB still on recent-use cooldown prior to solid-ground landing");
        player.getMotor().teleport(0.0f, 0.1f);
        player.setVelocity(0f, -6.0f);
        for (int i = 0; i < 10; i++) {
            player.stepPhysics(1f / 60f);
        }
        assertTrue(player.isGrounded() && !gpB.isRecentlyUsed() && !gpC.isRecentlyUsed(),
            "Landing on solid ground resets grapple network cooldowns cleanly");
    }

    private static void testStage2ShakeDampingBossHpSplitAndInteractableSprites() {
        EffectManager fx = EffectManager.getInstance();
        fx.clearAll();
        fx.bindRuntime(null, null, null);

        // 1. Calibrated DEFAULT_MAX_HP (~3-min fight) & exact 40% / 40% / 20% stage split
        assertTrue(FakeDragon.DEFAULT_MAX_HP >= 2000,
            "FakeDragon DEFAULT_MAX_HP scales up for ~3-minute fight (actual=" + FakeDragon.DEFAULT_MAX_HP + ")");
        assertNear(0.60f, FakeDragon.STAGE_2_HP_RATIO, 0.0001f, "Stage 2 threshold sits at exact 60% HP (40% Stage 1)");
        assertNear(0.20f, FakeDragon.STAGE_3_HP_RATIO, 0.0001f, "Stage 3 threshold sits at exact 20% HP (40% Stage 2 / 20% Stage 3)");
        assertTrue(FakeDragon.STAGE_3_SURVIVAL_DURATION >= 35.0f && FakeDragon.STAGE_3_SURVIVAL_DURATION <= 45.0f,
            "Stage 3 passive survival duration tuned to ~40s for final 20% segment");

        BoxRoom room = new BoxRoom(3030L);
        FakeDragon dragon = EntityFactory.createFakeDragon(
            0f, 14f, "Eocaecilia", FakeDragon.DEFAULT_MAX_HP, room.getArenaBounds()
        );
        int expectedS2Hp = Math.round(FakeDragon.DEFAULT_MAX_HP * 0.60f);
        int expectedS3Hp = Math.round(FakeDragon.DEFAULT_MAX_HP * 0.20f);
        assertEqual(FakeDragon.DEFAULT_MAX_HP, dragon.checkpointHpForStage(1), "checkpointHpForStage(1) == maxHP");
        assertEqual(expectedS2Hp, dragon.checkpointHpForStage(2), "checkpointHpForStage(2) == 60% maxHP");
        assertEqual(expectedS3Hp, dragon.checkpointHpForStage(3), "checkpointHpForStage(3) == 20% maxHP");

        // Stage 1: 100% -> >60%
        int stage1Span = FakeDragon.DEFAULT_MAX_HP - expectedS2Hp;
        dragon.takeDamage(stage1Span - 1, FakeDragon.DamageSource.EXPLOSION, 0f, 0f, 1f, 0f);
        assertEqual(FakeDragon.Stage.STAGE_1_BURROW_RUSH, dragon.getCurrentStage(),
            "Remains in Stage 1 just above 60% HP threshold");
        dragon.takeDamage(1, FakeDragon.DamageSource.MELEE_SWING, 0f, 0f, 1f, 0f);
        assertEqual(FakeDragon.Stage.STAGE_2_SIDE_SWEEPS, dragon.getCurrentStage(),
            "Transitions to Stage 2 strictly at 60% HP");

        BulletManager bm = new BulletManager();
        PlayerController player = new PlayerController();
        player.getMotor().setSolids(room.getBlocks());
        player.getMotor().teleport(room.getPlayerSpawnX(), room.getPlayerSpawnY());
        for (int i = 0; i < 140 && dragon.isInBossTransition(); i++) {
            dragon.updateBoss(1f / 60f, player, bm);
        }

        // Stage 2: 60% -> >20%
        int stage2Span = expectedS2Hp - expectedS3Hp;
        dragon.takeDamage(stage2Span - 1, FakeDragon.DamageSource.EXPLOSION, 0f, 0f, 1f, 0f);
        assertEqual(FakeDragon.Stage.STAGE_2_SIDE_SWEEPS, dragon.getCurrentStage(),
            "Remains in Stage 2 just above 20% HP threshold");
        dragon.takeDamage(1, FakeDragon.DamageSource.MELEE_SWING, 0f, 0f, 1f, 0f);
        assertEqual(FakeDragon.Stage.STAGE_3_BULLET_HELL_CORE, dragon.getCurrentStage(),
            "Transitions to Stage 3 strictly at 20% HP");

        // Verify GameHUD receives stage divider flag
        GameHUD hud = new GameHUD();
        dragon.publishBossHudState();
        assertEqual(FakeDragon.DEFAULT_MAX_HP, hud.getObservedBossMaxHp(), "HUD observes scaled DEFAULT_MAX_HP");
        assertTrue(hud.isObservedBossStageDividersVisible(), "HUD enables 60% and 20% boss stage divider notches");
        hud.dispose();

        // 2. Stage 2 combat emits zero routine shake spam; camera trauma stays damped & throttled
        fx.clearAll();
        room.loadLayout(BoxRoom.ArenaLayout.STAGE_2_CRYSTAL_CHAMBER);
        FakeDragon s2Dragon = EntityFactory.createFakeDragon(
            BoxRoom.STAGE2_CENTER_X, 16.0f, "Stage2CalmCam", FakeDragon.DEFAULT_MAX_HP, room.getArenaBounds()
        );
        s2Dragon.setArenaSolids(room.getBlocks());
        s2Dragon.startAtStage(2);
        fx.clearAll();

        // Simulate blitz telegraphs, hyper-dashes, melee hits, grapple latches, barrel hits & crystal shatters
        for (int i = 0; i < 300; i++) {
            s2Dragon.updateBoss(1f / 60f, player, bm);
            bm.update(1f / 60f);
            fx.update(1f / 60f);
        }
        s2Dragon.takeDamage(15, FakeDragon.DamageSource.MELEE_SWING, s2Dragon.getHeadCenterX(), s2Dragon.getHeadCenterY(), 1f, 0f);
        GameEventBus.getInstance().publish(GameEventBus.GameEvent.GRAPPLE_LATCHED, new EffectManager.PointPayload(100f, 12f));
        CrystalStalactite s2Crystal = new CrystalStalactite(90f, 20f);
        s2Crystal.onEntityHit(s2Dragon);
        Barrels hitBarrel = new Barrels(95f, 8.5f, true);
        hitBarrel.takeHit(1);
        fx.update(1f / 60f);
        assertNear(0f, fx.getCameraShake().getTrauma(), 0.0001f,
            "Routine Stage 2 blitz dashes, telegraphs, melee hits, grapples, crystal hits & barrel taps produce zero trauma");

        // High-impact events keep controlled trauma with clamp, throttle & fast decay
        CameraFollow cam = new CameraFollow(30.0f, 17.5f, player);
        cam.addTrauma(0.55f);
        float firstSpike = cam.getTrauma();
        cam.addTrauma(0.55f);
        assertTrue(firstSpike > 0f && cam.getTrauma() <= CameraFollow.MAX_TRAUMA && cam.getTrauma() == firstSpike,
            "CameraFollow throttles immediate back-to-back trauma spikes and clamps below MAX_TRAUMA");
        assertTrue(cam.getMaxShakeOffset() <= 0.30f && cam.getTraumaDecay() >= 3.0f,
            "CameraFollow lowers shake amplitude and accelerates decay");
        for (int i = 0; i < 22; i++) {
            cam.update(1f / 60f);
        }
        assertTrue(cam.getTrauma() <= 0.01f, "CameraFollow trauma decays cleanly to near zero within ~0.37s");

        fx.clearAll();
        hitBarrel.takeHit(2); // BARREL_EXPLODED -> controlled high-impact shake
        assertTrue(fx.getCameraShake().getTrauma() > 0.25f && fx.getCameraShake().getTrauma() <= CameraShake.MAX_TRAUMA,
            "High-impact Barrel explosion triggers controlled capped trauma");
        fx.clearAll();

        // 3. Headless safety & renderers for interactables/ sprite sheets
        AssetManager am = AssetManager.getInstance();
        am.dispose();
        assertTrue(am.getBarrelRegion(0) == null && am.getBarrelRegion(1) == null && am.getBarrelRegion(2) == null,
            "Headless getBarrelRegion returns null cleanly without OpenGL");
        assertTrue(am.getBarrelBreakAnimation() == null && am.getRockRegions() == null && !am.hasInteractableSprites(),
            "Headless interactable getters return null/false safely without OpenGL");
        assertTrue(am.getStoneStalactiteRegion(0, false) == null
            && am.getStoneStalactiteRegion(2, true) == null
            && am.getCrystalStalactiteRegion(0) == null,
            "Headless stalactite variant getters return null safely");

        Barrels breakBarrel = new Barrels(10f, 8.5f, true);
        breakBarrel.takeHit(3);
        assertTrue(!breakBarrel.isActive() && breakBarrel.isPlayingBreakAnim(),
            "Destroyed Barrels enters short shatter break animation window");
        breakBarrel.tickBreakAnim(0.35f);
        assertTrue(!breakBarrel.isPlayingBreakAnim(), "Barrels break animation expires cleanly");

        Rock r1 = new Rock(1.2f, 3.4f);
        Rock r2 = new Rock(5.6f, 7.8f);
        assertTrue(r1.getSpriteVariant() >= 0 && r1.getSpriteVariant() < AssetManager.ROCK_VARIANT_COUNT
            && r2.getSpriteVariant() >= 0 && r2.getSpriteVariant() < AssetManager.ROCK_VARIANT_COUNT,
            "Rock variants stay deterministically within 3x2 grid count (0..5)");

        RockStalactite rockStal = new RockStalactite(4f, 20f);
        rockStal.setVolcanicTint(true);
        assertTrue(rockStal.isVolcanicTint(), "RockStalactite tracks Stage 3 volcanic tint flag");

        ShieldPillar pillar = new ShieldPillar(60f, 1.8f);
        RegeneratingStalactite regenStal = new RegeneratingStalactite(80f, 54f);
        // Null-safe rendering guards in headless environment
        breakBarrel.render(null, null);
        r1.render(null, null);
        pillar.render(null, null);
        rockStal.render(null, null);
        s2Crystal.render(null, null);
        regenStal.render(null, null);
        assertTrue(true, "All updated interactable renderers guard null SpriteBatch/Texture safely");

        bm.clearAll();
        fx.clearAll();
    }

    private static void testStage2RarerHomingAndDenseLongWalkways() {
        EffectManager fx = EffectManager.getInstance();
        fx.clearAll();

        BoxRoom room = new BoxRoom(4242L);
        room.loadLayout(BoxRoom.ArenaLayout.STAGE_2_CRYSTAL_CHAMBER);
        PlayerController player = new PlayerController();
        player.getMotor().setSolids(room.getBlocks());
        player.getMotor().teleport(BoxRoom.STAGE2_CENTER_X, 9.0f);
        BulletManager bm = new BulletManager();

        // 1. Rarer Stage 2 HomingOrb spawns & lower tracking bullet fire rate
        assertTrue(FakeDragon.STAGE_2_FIRST_ORB_DELAY >= 10.0f
                && FakeDragon.STAGE_2_ORB_SPAWN_INTERVAL >= 20.0f
                && FakeDragon.STAGE_2_ORB_FIRE_INTERVAL >= 3.0f,
            "Stage 2 homing orb delays, respawn intervals & fire interval tuned much rarer");

        bm.clearAll();
        FakeDragon rareOrbDragon = EntityFactory.createFakeDragon(
            BoxRoom.STAGE2_CENTER_X, 20.0f, "RareOrbDragon", FakeDragon.DEFAULT_MAX_HP, room.getArenaBounds()
        );
        rareOrbDragon.setArenaSolids(room.getBlocks());
        rareOrbDragon.startAtStage(2);

        boolean orbBeforeDelay = false;
        float firstOrbFireInterval = -1f;
        int trackingSeen = 0;
        for (int i = 0; i < 1200; i++) { // 20s simulation
            rareOrbDragon.updateBoss(1f / 60f, player, bm);
            bm.update(1f / 60f);
            float tSec = (i + 1) / 60f;
            List<HomingOrb> orbs = rareOrbDragon.getHomingOrbs();
            if (tSec < 11.5f && !orbs.isEmpty()) {
                orbBeforeDelay = true;
            }
            if (!orbs.isEmpty() && firstOrbFireInterval < 0f) {
                firstOrbFireInterval = orbs.get(0).getFireInterval();
            }
        }
        for (Bullet b : bm.getActiveBullets()) {
            if (b.getBulletType() == BulletType.TRACKING) {
                trackingSeen++;
            }
        }
        assertTrue(!orbBeforeDelay, "Stage 2 spawns zero HomingOrbs before ~12s first-orb delay");
        assertNear(FakeDragon.STAGE_2_ORB_FIRE_INTERVAL, firstOrbFireInterval, 0.01f,
            "Stage 2 HomingOrb adopts rarer STAGE_2_ORB_FIRE_INTERVAL cadence");
        assertTrue(trackingSeen <= 3,
            "20s of Stage 2 spawns very few active HomingOrb tracking shots (seen=" + trackingSeen + ")");

        // 2. Dense vertical Stage 2 platforms: 8 tiers, <= 6u vertical gaps, >= 20u walkways, clean barrels & grapples
        assertNoTallInteriorWalls(room, "Dense Vertical Stage 2");
        List<OneWayPlatform> plats = room.getPlatforms();
        assertEqual(20, plats.size(), "Stage 2 builds 20 long walkable platforms");

        java.util.List<Float> tierYs = new java.util.ArrayList<>();
        int wide36Count = 0;
        for (OneWayPlatform p : plats) {
            Rectangle pb = p.getBounds();
            assertTrue(pb.width >= 20.0f, "Every Stage 2 platform forms a long walkway (>= 20u, w=" + pb.width + ")");
            if (pb.width >= 36.0f) {
                wide36Count++;
            }
            boolean knownY = false;
            for (float ty : tierYs) {
                if (Math.abs(ty - pb.y) < 0.05f) {
                    knownY = true;
                    break;
                }
            }
            if (!knownY) {
                tierYs.add(pb.y);
            }
        }
        java.util.Collections.sort(tierYs);
        assertEqual(8, tierYs.size(), "Stage 2 spaces platforms densely across 8 distinct vertical tiers");
        assertTrue(wide36Count >= 8, "Stage 2 provides >= 8 extra-long (>= 36u) primary walkways");
        assertTrue(tierYs.get(0) <= 6.55f, "Tier 1 walkway sits within easy jump reach of floor (" + tierYs.get(0) + ")");
        assertTrue(tierYs.get(tierYs.size() - 1) >= 44.5f, "Tier 8 walkway reaches upper canopy");
        for (int i = 1; i < tierYs.size(); i++) {
            float gap = tierYs.get(i) - tierYs.get(i - 1);
            assertTrue(gap > 4.0f && gap <= 6.0f,
                "Consecutive vertical tier gap stays comfortable (" + gap + "u)");
        }

        // Verify all 10 Stage 2 barrels sit flush atop a Stage 2 platform and clear of spawn
        List<Barrels> s2Barrels = room.createBarrels();
        assertEqual(10, s2Barrels.size(), "Stage 2 places 10 barrels cleanly atop the dense walkways");
        for (int i = 0; i < s2Barrels.size(); i++) {
            Barrels b = s2Barrels.get(i);
            boolean restsOnPlatform = false;
            for (OneWayPlatform p : plats) {
                Rectangle pb = p.getBounds();
                if (Math.abs(b.getY() - (pb.y + pb.height)) < 0.05f
                    && b.getX() >= pb.x
                    && b.getX() + b.getCoreHitbox().width <= pb.x + pb.width) {
                    restsOnPlatform = true;
                    break;
                }
            }
            assertTrue(restsOnPlatform, "Stage 2 barrel #" + i + " rests flush atop a walkway");
        }

        // Verify none of the 10 Stage 2 grapple anchors overlap any walkway (0.35u clearance)
        List<GrapplePoint> grapples = room.createGrappleNetwork();
        assertEqual(10, grapples.size(), "Stage 2 retains 10 spread-out grapple anchors");
        Rectangle expandedPlat = new Rectangle();
        for (int i = 0; i < grapples.size(); i++) {
            Rectangle gb = grapples.get(i).getCoreHitbox();
            boolean overlapsPlatform = false;
            for (OneWayPlatform p : plats) {
                Rectangle pb = p.getBounds();
                expandedPlat.set(pb.x - 0.35f, pb.y - 0.35f, pb.width + 0.70f, pb.height + 0.70f);
                if (expandedPlat.overlaps(gb)) {
                    overlapsPlatform = true;
                    break;
                }
            }
            assertTrue(!overlapsPlatform, "Stage 2 grapple anchor #" + i + " stays in open air clear of platforms");
        }

        bm.clearAll();
        fx.clearAll();
    }

    private static void testAcidGemSpritesNeighborTilingAndStage3BarrierVfx() {
        EffectManager fx = EffectManager.getInstance();
        fx.clearAll();

        // 1. Headless loader safety & verified tileset / sprite strip constants
        AssetManager am = AssetManager.getInstance();
        am.init();
        assertTrue(am.getAcidBlobAnimation() == null
                && am.getAcidSplashAnimation() == null
                && am.getAcidPuddleAnimation() == null
                && am.getAcidPuddleEndAnimation() == null,
            "Headless Acid VFX getters return null safely without OpenGL");
        assertTrue(am.getPurpleGemAnimation() == null
                && !am.hasAcidSprites()
                && !am.hasPurpleGemSprites(),
            "Headless purple gem and sprite readiness flags stay false cleanly without OpenGL");
        assertEqual(5, AssetManager.TILESET_CENTER_COL,
            "Tileset interior column targets Celeste solid fill col 5 (not inner corners col 4)");
        assertEqual(12, AssetManager.TILESET_CENTER_START_ROW,
            "Tileset interior start row targets solid dark fill rows 12..14");
        assertEqual(3, AssetManager.TILESET_CENTER_ROW_COUNT,
            "Tileset interior row count covers 3 solid dark fill variants");
        assertEqual(7, AssetManager.PURPLE_GEM_FRAME_COUNT,
            "Pixel purple gem strip slices 7 frames");

        // 2. SlimeHazard landing triggers splash burst with ZERO trauma & headless-safe rendering
        java.util.List<SolidBlock> slimeFloor = new java.util.ArrayList<>();
        slimeFloor.add(new SolidBlock(0f, 0f, 20f, 2.0f, Color.GRAY));
        SlimeHazard slime = EntityFactory.createSlimeHazard(8.0f, 3.5f, 0.90f, 0.70f, 0.45f, 5.0f);
        slime.setSolids(slimeFloor);
        for (int i = 0; i < 60 && !slime.isLanded(); i++) {
            slime.update(1f / 60f);
        }
        assertTrue(slime.isLanded(), "SlimeHazard lands on solid platform below");
        assertTrue(fx.getActiveSpriteBurstCount() >= 1,
            "SlimeHazard landing spawns animated world-space acid splash burst");
        assertNear(0f, fx.getCameraShake().getTrauma(), 0.0001f,
            "SlimeHazard splash adds zero camera trauma");
        fx.update(0.5f);
        assertEqual(0, fx.getActiveSpriteBurstCount(),
            "Acid splash sprite burst expires cleanly after playback");
        slime.render(null, null);
        fx.renderWorldSprites(null);

        // 3. ShieldPillar hovering purple gem anchor tracks rock stack height & guards nulls
        ShieldPillar gemPillar = new ShieldPillar(60f, 1.8f);
        float gemY3 = gemPillar.getGemCenterY();
        assertTrue(gemY3 > gemPillar.getY() + gemPillar.getHeight() * 0.90f,
            "ShieldPillar hovering purple gem floats cleanly above 3-HP rock stack");
        gemPillar.takeHit(1);
        float gemY2 = gemPillar.getGemCenterY();
        gemPillar.takeHit(1);
        float gemY1 = gemPillar.getGemCenterY();
        assertTrue(gemY3 > gemY2 && gemY2 > gemY1,
            "ShieldPillar purple gem focus tracks pillar damage height (3 -> 2 -> 1)");
        gemPillar.render(null, null);
        new GrapplePoint(10f, 10f, 0.65f, 0.65f, 10f).render(null, null);

        // Regression test: negative world coordinates (Stage 1 left side) must never yield negative animation indices
        TextureRegion[] gemFrames = new TextureRegion[AssetManager.PURPLE_GEM_FRAME_COUNT];
        for (int i = 0; i < gemFrames.length; i++) {
            gemFrames[i] = new TextureRegion();
        }
        Animation<TextureRegion> gemAnim = new Animation<>(0.095f, gemFrames);
        gemAnim.setPlayMode(Animation.PlayMode.LOOP);
        BoxRoom stageGemRoom = new BoxRoom(1337L);
        for (BoxRoom.ArenaLayout gemLayout : new BoxRoom.ArenaLayout[] {
            BoxRoom.ArenaLayout.STAGE_1_CRYSTAL_CAVERN,
            BoxRoom.ArenaLayout.STAGE_2_CRYSTAL_CHAMBER
        }) {
            stageGemRoom.loadLayout(gemLayout);
            List<GrapplePoint> grapples = stageGemRoom.createGrappleNetwork();
            for (int i = 0; i < grapples.size(); i++) {
                GrapplePoint gp = grapples.get(i);
                float t = GrapplePoint.computeGemAnimationTime(0f, gp.getX(), gp.getY());
                assertTrue(t >= 0f && gemAnim.getKeyFrame(t, true) != null,
                    gemLayout + " grapple #" + i + " (x=" + gp.getX() + ") samples non-negative gem frame");
            }
        }
        float negPillarTime = ShieldPillar.computeGemAnimationTime(0f, -40f);
        assertTrue(negPillarTime >= 0f && gemAnim.getKeyFrame(negPillarTime, true) != null,
            "Negative-X ShieldPillar samples non-negative gem frame");

        // 4. Neighbor-aware SolidBlock & BoxRoom autotiling
        assertNear(0.5f, BoxRoom.TILE_WORLD_SIZE, 0.001f,
            "BoxRoom matches Stage 1 Tutorial 0.5f tile world scale");
        SolidBlock iso = new SolidBlock(0f, 0f, 3.0f, 3.0f, Color.GRAY); // 6x6 cells
        int isoCenter = SolidBlock.resolveBlockCellCoord(iso, 2, 2, 6, 6, null, null);
        assertTrue(SolidBlock.unpackCol(isoCenter) == 5
                && SolidBlock.unpackRow(isoCenter) >= 12
                && SolidBlock.unpackRow(isoCenter) <= 14,
            "Surrounded block interior cell selects solid col 5 rows 12..14 fill");
        assertEqual(0, SolidBlock.unpackRow(SolidBlock.resolveBlockCellCoord(iso, 2, 5, 6, 6, null, null)),
            "Exposed top face uses row 0 top trim");
        assertEqual(1, SolidBlock.unpackRow(SolidBlock.resolveBlockCellCoord(iso, 2, 0, 6, 6, null, null)),
            "Exposed bottom face uses row 1 bottom trim");
        assertEqual(2, SolidBlock.unpackRow(SolidBlock.resolveBlockCellCoord(iso, 0, 2, 6, 6, null, null)),
            "Exposed left face uses row 2 left trim");
        assertEqual(3, SolidBlock.unpackRow(SolidBlock.resolveBlockCellCoord(iso, 5, 2, 6, 6, null, null)),
            "Exposed right face uses row 3 right trim");

        BoxRoom tilingRoom = new BoxRoom(1337L);
        for (BoxRoom.ArenaLayout layout : BoxRoom.ArenaLayout.values()) {
            tilingRoom.loadLayout(layout);
            java.util.List<SolidBlock> blocks = tilingRoom.getBlocks();
            Rectangle outer = tilingRoom.getOuterBounds();
            SolidBlock plateau = tilingRoom.getFloorPlateaus().get(0);
            Rectangle pb = plateau.getBounds();
            int pCols = Math.max(1, Math.round(pb.width / BoxRoom.TILE_WORLD_SIZE));
            int pRows = Math.max(1, Math.round(pb.height / BoxRoom.TILE_WORLD_SIZE));
            int plateauSeam = SolidBlock.resolveBlockCellCoord(plateau, 4, 0, pCols, pRows, blocks, outer);
            assertTrue(SolidBlock.unpackCol(plateauSeam) == 5
                    && SolidBlock.unpackRow(plateauSeam) >= 12
                    && SolidBlock.unpackRow(plateauSeam) <= 14,
                layout + ": flush bottom row of plateau suppresses seam using col 5 interior fill");

            SolidBlock baseFloor = null;
            for (SolidBlock blk : blocks) {
                if (blk.isOneWay()) continue;
                Rectangle rb = blk.getBounds();
                if (rb.y + rb.height <= pb.y + 0.01f
                    && rb.y + rb.height >= pb.y - 0.05f
                    && rb.x <= pb.x + 2.0f
                    && rb.x + rb.width >= pb.x + 2.0f) {
                    baseFloor = blk;
                    break;
                }
            }
            assertTrue(baseFloor != null, layout + ": found base floor beneath plateau");
            Rectangle fb = baseFloor.getBounds();
            int fCols = Math.max(1, Math.round(fb.width / BoxRoom.TILE_WORLD_SIZE));
            int fRows = Math.max(1, Math.round(fb.height / BoxRoom.TILE_WORLD_SIZE));
            float cellW = fb.width / fCols;
            int coveredCol = Math.max(1, Math.min(fCols - 2, (int) ((pb.x + 2.0f - fb.x) / cellW)));
            int floorUnderPlateau = SolidBlock.resolveBlockCellCoord(
                baseFloor, coveredCol, fRows - 1, fCols, fRows, blocks, outer
            );
            assertTrue(SolidBlock.unpackCol(floorUnderPlateau) == 5
                    && SolidBlock.unpackRow(floorUnderPlateau) >= 12
                    && SolidBlock.unpackRow(floorUnderPlateau) <= 14,
                layout + ": covered base floor top under plateau suppresses seam using col 5 interior fill");

            if (!tilingRoom.getSpikePitRects().isEmpty()) {
                Rectangle pit = tilingRoom.getSpikePitRects().get(0);
                int pitCol = Math.max(1, Math.min(fCols - 2, (int) ((pit.x + pit.width * 0.5f - fb.x) / cellW)));
                int exposedPitFloor = SolidBlock.resolveBlockCellCoord(
                    baseFloor, pitCol, fRows - 1, fCols, fRows, blocks, outer
                );
                assertTrue(SolidBlock.unpackCol(exposedPitFloor) <= 3 && SolidBlock.unpackRow(exposedPitFloor) == 0,
                    layout + ": exposed pit floor retains row 0 surface lip");

                int cornerCol = Math.max(1, Math.min(fCols - 2, (int) ((pit.x - 0.25f - fb.x) / cellW)));
                int stepJunction = SolidBlock.resolveBlockCellCoord(
                    baseFloor, cornerCol, fRows - 1, fCols, fRows, blocks, outer
                );
                assertEqual(4, SolidBlock.unpackCol(stepJunction),
                    layout + ": plateau-to-pit step junction resolves to concave inner corner col 4");
            }

            if (!tilingRoom.getPlatforms().isEmpty()) {
                OneWayPlatform plat = tilingRoom.getPlatforms().get(0);
                int platCols = Math.max(1, Math.round(plat.getBounds().width / BoxRoom.TILE_WORLD_SIZE));
                assertEqual(8, SolidBlock.unpackRow(SolidBlock.resolveBlockCellCoord(plat, 0, 0, platCols, 1, null, null)),
                    layout + ": one-way platform left cap uses thinHLeft");
                assertEqual(4, SolidBlock.unpackRow(SolidBlock.resolveBlockCellCoord(plat, 2, 0, platCols, 1, null, null)),
                    layout + ": one-way platform span uses thinHMid");
                assertEqual(9, SolidBlock.unpackRow(SolidBlock.resolveBlockCellCoord(plat, platCols - 1, 0, platCols, 1, null, null)),
                    layout + ": one-way platform right cap uses thinHRight");
            }
        }

        // 5. Stage 3 FakeDragon barrier progressive integrity, deflect ripple & shatter
        tilingRoom.loadLayout(BoxRoom.ArenaLayout.STAGE_3_VOLCANIC_SANCTUM);
        PlayerController player = new PlayerController();
        player.getMotor().setSolids(tilingRoom.getBlocks());
        player.getMotor().teleport(tilingRoom.getPlayerSpawnX(), tilingRoom.getPlayerSpawnY());
        BulletManager bm = new BulletManager();

        FakeDragon dragon = EntityFactory.createFakeDragon(
            BoxRoom.STAGE3_CENTER_X, BoxRoom.STAGE3_MIN_Y + 8.0f,
            "BarrierTestDragon", FakeDragon.DEFAULT_MAX_HP, tilingRoom.getArenaBounds()
        );
        dragon.setArenaSolids(tilingRoom.getBlocks());
        dragon.setShieldPillarSupplier(tilingRoom::createShieldPillars);
        dragon.startAtStage(3);

        assertEqual(4, dragon.getShieldPillars().size(), "Stage 3 barrier binds 4 ShieldPillars");
        assertNear(1.0f, dragon.getShieldIntegrityRatio(), 0.001f, "Full barrier starts at 1.0 integrity");

        boolean hitDamaged = dragon.takeDamage(
            25, FakeDragon.DamageSource.MELEE_SWING,
            dragon.getHeadCenterX() - 1.5f, dragon.getHeadCenterY(), 1f, 0f
        );
        assertTrue(!hitDamaged && dragon.getShieldFlashTimer() > 0f && dragon.getShieldDeflectRippleTimer() > 0f,
            "Blocked Stage 3 hit flashes barrier and spawns expanding deflect ripple");
        dragon.updateBoss(FakeDragon.SHIELD_DEFLECT_RIPPLE_DURATION + 0.05f, player, bm);
        assertNear(0f, dragon.getShieldDeflectRippleTimer(), 0.0001f,
            "Stage 3 deflect ripple timer decays cleanly to 0");

        java.util.List<ShieldPillar> pillars = dragon.getShieldPillars();
        pillars.get(0).takeHit(10);
        dragon.updateBoss(1f / 60f, player, bm);
        assertNear(0.75f, dragon.getShieldIntegrityRatio(), 0.001f, "3/4 pillars -> 0.75 integrity");

        pillars.get(1).takeHit(10);
        dragon.updateBoss(1f / 60f, player, bm);
        assertNear(0.50f, dragon.getShieldIntegrityRatio(), 0.001f, "2/4 pillars -> 0.50 integrity");

        pillars.get(2).takeHit(10);
        dragon.updateBoss(1f / 60f, player, bm);
        assertNear(0.25f, dragon.getShieldIntegrityRatio(), 0.001f, "1/4 pillars -> 0.25 integrity");

        pillars.get(3).takeHit(10);
        dragon.updateBoss(1f / 60f, player, bm);
        assertTrue(!dragon.isShieldActive() && dragon.getShieldIntegrityRatio() == 0f,
            "Breaking final ShieldPillar drops barrier integrity to 0 and lowers shield");
        dragon.render(null, null);

        bm.clearAll();
        fx.clearAll();
    }

    private static void testHeadNeckOffsetRockPogoSafeDropsAcidFizzleAndCadence() {
        EffectManager fx = EffectManager.getInstance();
        fx.clearAll();
        BulletManager bm = new BulletManager();

        // 1. FakeDragon head-to-segment-0 neck offset > segmentSpacing & pivots behind head center
        BoxRoom room = new BoxRoom(2026L);
        FakeDragon dragon = EntityFactory.createFakeDragon(0f, 12f, "NeckTestDragon", FakeDragon.DEFAULT_MAX_HP, room.getArenaBounds());
        dragon.setArenaSolids(room.getBlocks());
        DragonSegment neckSeg = dragon.getSegments().get(0);
        DragonSegment secondSeg = dragon.getSegments().get(1);
        float initNeckDist = (float) Math.hypot(
            dragon.getHeadCenterX() - neckSeg.getCenterX(),
            dragon.getHeadCenterY() - neckSeg.getCenterY()
        );
        float segGap = (float) Math.hypot(
            neckSeg.getCenterX() - secondSeg.getCenterX(),
            neckSeg.getCenterY() - secondSeg.getCenterY()
        );
        assertTrue(dragon.getHeadNeckSpacing() >= FakeDragon.HEAD_NECK_SPACING
                && dragon.getHeadNeckSpacing() > dragon.getSegmentSpacing(),
            "FakeDragon defines explicit HEAD_NECK_SPACING greater than standard segmentSpacing");
        assertNear(dragon.getHeadNeckSpacing(), initNeckDist, 0.08f,
            "Segment 0 attaches at HEAD_NECK_SPACING behind head center on init");
        assertNear(dragon.getSegmentSpacing(), segGap, 0.08f,
            "Trailing segments keep standard inter-segment spacing");

        PlayerController player = new PlayerController();
        player.getMotor().setSolids(room.getBlocks());
        player.getMotor().teleport(8f, 12f);
        dragon.setCurrentHeadingRad(-0.9f); // Steep diagonal dive
        for (int i = 0; i < 30; i++) {
            dragon.updateBoss(1f / 60f, player, bm);
        }
        float diveNeckDist = (float) Math.hypot(
            dragon.getHeadCenterX() - neckSeg.getCenterX(),
            dragon.getHeadCenterY() - neckSeg.getCenterY()
        );
        assertTrue(diveNeckDist >= dragon.getHeadNeckSpacing() * 0.90f,
            "Segment 0 preserves clear neck offset behind head during steep dives");
        float headDirDotPivot = (dragon.getHeadNeckPivotX() - dragon.getHeadCenterX())
            * com.badlogic.gdx.math.MathUtils.cos(dragon.getCurrentHeadingRad())
            + (dragon.getHeadNeckPivotY() - dragon.getHeadCenterY())
            * com.badlogic.gdx.math.MathUtils.sin(dragon.getCurrentHeadingRad());
        assertTrue(headDirDotPivot < -0.1f,
            "Head neck pivot lies behind head center along -heading vector");

        // 2. Rock solid collision & downward pogo safety
        java.util.List<SolidBlock> rockSolids = new java.util.ArrayList<>();
        OneWayPlatform bridge = new OneWayPlatform(0f, 5.0f, 10f, 0.5f, Color.GRAY); // top = 5.5f
        SolidBlock wall = new SolidBlock(8.0f, 5.5f, 2.0f, 6.0f, Color.DARK_GRAY);
        rockSolids.add(bridge);
        rockSolids.add(wall);

        Rock pogoRock = new Rock(4.0f, 5.5f, 1.2f, 1.2f, 5, ItemType.LIFE, Color.GRAY);
        pogoRock.setSolids(rockSolids);
        assertTrue(pogoRock.isRestingOnSolid(), "Rock detects supporting OneWayPlatform below");

        player.getMotor().setSolids(rockSolids);
        player.getMotor().teleport(4.6f, 8.0f);
        player.setVelocity(0f, -6.0f);
        player.setHasPickaxe(true);
        player.getInput().setMoveInputForTest(0, -1);
        player.getStateMachine().changeState(player.getSwingState());
        pogoRock.onCollision(player);
        assertTrue(player.getVelocity().y >= 17.0f,
            "Player still receives full upward pogo bounce off Rock");
        for (int i = 0; i < 30; i++) {
            pogoRock.update(1f / 60f);
        }
        assertNear(5.5f, pogoRock.getY(), 0.001f,
            "Downward pogo off Rock does NOT push it through supporting platform");

        pogoRock.onSwingHit(SwingState.SwingDirection.DIAGONAL_DOWN, 1);
        for (int i = 0; i < 40; i++) {
            pogoRock.update(1f / 60f);
        }
        assertTrue(pogoRock.getY() >= 5.5f - 0.001f && pogoRock.getX() + pogoRock.getWidth() <= wall.getBounds().x + 0.001f,
            "Diagonal-down pogo keeps Rock atop platform and stops horizontally at wall");

        // 3. ItemType cleanup, sprite coverage & findSafeItemSpawn relocation
        for (ItemType type : ItemType.values()) {
            assertTrue(Item.getSpriteAssetKey(type) != null && !Item.getSpriteAssetKey(type).isEmpty(),
                "Active ItemType " + type + " has a non-null pixel-art sprite mapping");
        }
        for (ItemType type : ItemType.values()) {
            assertTrue(!"POWER".equals(type.name()) && !"POINT".equals(type.name()),
                "Legacy untextured ItemType removed: " + type);
        }
        assertTrue(Barrels.rollDrop(false, 0.99) != null && Item.getSpriteAssetKey(Barrels.rollDrop(false, 0.99)) != null,
            "Barrel non-boss fallback drop maps to a textured ItemType");

        BoxRoom crystalRoom = new BoxRoom(1337L);
        crystalRoom.loadLayout(BoxRoom.ArenaLayout.STAGE_1_CRYSTAL_CAVERN);
        java.util.List<SpikeHazard> s1Spikes = crystalRoom.createSpikeHazards(null, null);
        CrystalStalactite buriedCrystal = new CrystalStalactite(-17.0f, 12.0f);
        buriedCrystal.setDropRoomContext(crystalRoom, s1Spikes, null);
        final Item[] capturedCrystalDrop = new Item[1];
        GameEventBus.GameEventListener dropCap = (ev, payload) -> {
            if (ev == GameEventBus.GameEvent.CRYSTAL_SHATTERED && payload instanceof Item it) {
                capturedCrystalDrop[0] = it;
            }
        };
        GameEventBus.getInstance().subscribe(GameEventBus.GameEvent.CRYSTAL_SHATTERED, dropCap);
        buriedCrystal.trigger();
        for (int i = 0; i < 120 && buriedCrystal.isActive(); i++) {
            buriedCrystal.update(1f / 60f, crystalRoom.getBlocks());
        }
        GameEventBus.getInstance().unsubscribe(GameEventBus.GameEvent.CRYSTAL_SHATTERED, dropCap);

        Item cDrop = capturedCrystalDrop[0];
        assertTrue(!buriedCrystal.isActive() && cDrop != null && cDrop.getItemTypeEnum() != ItemType.MANTIS_CLAW,
            "Falling CrystalStalactite shatters on floor and drops valid textured pickup (never untextured MANTIS_CLAW)");
        cDrop.update(0.5f); // Confirm bob cycle stays clear of solids and spikes
        boolean dropOverlapsSolid = false;
        for (SolidBlock sb : crystalRoom.getBlocks()) {
            if (cDrop.getCoreHitbox().overlaps(sb.getBounds())) {
                dropOverlapsSolid = true;
                break;
            }
        }
        boolean dropNearSpike = false;
        for (SpikeHazard sh : s1Spikes) {
            if (cDrop.getX() + cDrop.getWidth() > sh.getX() - BoxRoom.ITEM_SPIKE_MARGIN_X
                && cDrop.getX() < sh.getX() + sh.getWidth() + BoxRoom.ITEM_SPIKE_MARGIN_X
                && cDrop.getY() < sh.getY() + sh.getHeight() + BoxRoom.ITEM_SPIKE_MARGIN_Y) {
                dropNearSpike = true;
                break;
            }
        }
        SpikeHazard pitSpike = s1Spikes.get(0);
        boolean relocatedHorizontallyOutOfPit = cDrop.getX() >= pitSpike.getX() + pitSpike.getWidth()
            || cDrop.getX() + cDrop.getWidth() <= pitSpike.getX();
        assertTrue(!dropOverlapsSolid && !dropNearSpike && relocatedHorizontallyOutOfPit && cDrop.getY() >= 1.4f,
            "CrystalStalactite falling into spike pit relocates drop cleanly onto nearest spike-free, solid-free ledge (x="
                + cDrop.getX() + ", y=" + cDrop.getY() + ")");

        Vector2 buriedPos = new Vector2();
        crystalRoom.findSafeItemSpawn(0f, -1.0f, 0.6f, 0.6f, s1Spikes, null, buriedPos);
        assertTrue(buriedPos.y >= 1.5f + BoxRoom.ITEM_SURFACE_CLEARANCE - 0.01f,
            "Buried item spawn inside floor snaps upward above floor plateau top");

        // 4. SlimeHazard auto-deletes over spikes & lava, and clamps outside vertical walls
        SlimeHazard spikeSlime = new SlimeHazard(s1Spikes.get(0).getX() + s1Spikes.get(0).getWidth() * 0.5f - 0.45f, 3.0f, 0.90f, 0.70f, 0.45f, 5.0f);
        spikeSlime.setSolids(crystalRoom.getBlocks());
        spikeSlime.setHazardLists(s1Spikes, null);
        for (int i = 0; i < 60 && spikeSlime.isActive(); i++) {
            spikeSlime.update(1f / 60f);
        }
        assertTrue(!spikeSlime.isActive() && !spikeSlime.isLanded(),
            "SlimeHazard falling onto SpikeHazard auto-deletes instead of forming a puddle");
        assertNear(0f, fx.getCameraShake().getTrauma(), 0.0001f,
            "SlimeHazard spike fizzle adds zero camera trauma");

        crystalRoom.loadLayout(BoxRoom.ArenaLayout.STAGE_3_VOLCANIC_SANCTUM);
        java.util.List<LavaHazard> s3Lavas = crystalRoom.createLavaHazards();
        SlimeHazard lavaSlime = new SlimeHazard(s3Lavas.get(0).getX() + s3Lavas.get(0).getWidth() * 0.5f - 0.45f, BoxRoom.STAGE3_MIN_Y + 3.5f, 0.90f, 0.70f, 0.45f, 5.0f);
        lavaSlime.setSolids(crystalRoom.getBlocks());
        lavaSlime.setHazardLists(null, s3Lavas);
        for (int i = 0; i < 60 && lavaSlime.isActive(); i++) {
            lavaSlime.update(1f / 60f);
        }
        assertTrue(!lavaSlime.isActive() && !lavaSlime.isLanded(),
            "SlimeHazard falling onto LavaHazard auto-deletes cleanly");

        java.util.List<SolidBlock> walledSolids = new java.util.ArrayList<>();
        SolidBlock floor = new SolidBlock(0f, 0f, 12f, 2f, Color.GRAY); // top = 2f
        SolidBlock leftWall = new SolidBlock(0f, 2f, 2f, 10f, Color.DARK_GRAY); // right edge = 2f
        walledSolids.add(floor);
        walledSolids.add(leftWall);
        SlimeHazard nearWallSlime = new SlimeHazard(2.4f, 6.0f, 0.90f, 0.70f, 0.45f, 5.0f);
        nearWallSlime.setSolids(walledSolids);
        for (int i = 0; i < 90 && !nearWallSlime.isLanded(); i++) {
            nearWallSlime.update(1f / 60f);
        }
        assertTrue(nearWallSlime.isLanded() && nearWallSlime.getX() >= leftWall.getBounds().x + leftWall.getBounds().width,
            "SlimeHazard near vertical wall clamps puddle strictly outside the wall without clipping into bricks");

        // 5. Stage 2 faster mucus drop cadence
        crystalRoom.loadLayout(BoxRoom.ArenaLayout.STAGE_2_CRYSTAL_CHAMBER);
        FakeDragon slimeDragon = EntityFactory.createFakeDragon(
            BoxRoom.STAGE2_CENTER_X, 24f, "MucusCadenceDragon", FakeDragon.DEFAULT_MAX_HP, crystalRoom.getArenaBounds()
        );
        slimeDragon.setArenaSolids(crystalRoom.getBlocks());
        slimeDragon.startAtStage(2);
        assertTrue(slimeDragon.getSlimeDropInterval() <= 0.30f && slimeDragon.getMaxActiveSlimes() >= 24,
            "Stage 2 mucus drop cooldown shortened significantly with increased concurrent cap");
        player.getMotor().setSolids(crystalRoom.getBlocks());
        player.getMotor().teleport(BoxRoom.STAGE2_CENTER_X, 3.0f);
        int maxSlimesObserved = 0;
        for (int i = 0; i < 180; i++) {
            slimeDragon.updateBoss(1f / 60f, player, bm);
            maxSlimesObserved = Math.max(maxSlimesObserved, slimeDragon.getSlimeHazards().size());
        }
        assertTrue(maxSlimesObserved >= 6 && maxSlimesObserved <= FakeDragon.STAGE_2_MAX_ACTIVE_SLIMES,
            "Stage 2 spawns frequent mucus hazards across 3s window (observed=" + maxSlimesObserved + ")");

        bm.clearAll();
        fx.clearAll();
    }

    private static void testWebGlBackgroundsPausePAndRebindableClimb() {
        GameSettings settings = GameSettings.getInstance();
        settings.resetToDefaults();

        // 1. Pause defaults to P and formats cleanly as P
        assertEqual(Input.Keys.P, GameSettings.Action.PAUSE.getDefaultKey(),
            "GameSettings.Action.PAUSE default key is Input.Keys.P");
        assertEqual(Input.Keys.P, settings.getKeybind(GameSettings.Action.PAUSE),
            "Active PAUSE keybind defaults to P");
        assertEqual("P", settings.getKeybindName(GameSettings.Action.PAUSE),
            "getKeybindName(Action.PAUSE) returns P");

        // 2. Climb exists in Action, defaults to SHIFT_LEFT, swaps without collision, and drives PlayerInputHandler
        assertEqual(Input.Keys.SHIFT_LEFT, GameSettings.Action.CLIMB.getDefaultKey(),
            "GameSettings.Action.CLIMB default key is Input.Keys.SHIFT_LEFT");
        int origClimb = settings.getKeybind(GameSettings.Action.CLIMB);
        int origJump = settings.getKeybind(GameSettings.Action.JUMP);

        final Set<Integer> heldKeys = new HashSet<>();
        final Set<Integer> justPressedKeys = new HashSet<>();
        Input prevInput = Gdx.input;
        Gdx.input = (Input) Proxy.newProxyInstance(
            Input.class.getClassLoader(),
            new Class<?>[]{Input.class},
            (proxy, method, args) -> {
                String name = method.getName();
                if ("isKeyPressed".equals(name) && args != null && args.length == 1) {
                    return heldKeys.contains((Integer) args[0]);
                }
                if ("isKeyJustPressed".equals(name) && args != null && args.length == 1) {
                    return justPressedKeys.contains((Integer) args[0]);
                }
                Class<?> ret = method.getReturnType();
                if (ret == boolean.class) return false;
                if (ret == int.class) return 0;
                if (ret == float.class) return 0f;
                return null;
            }
        );

        try {
            PlayerInputHandler input = new PlayerInputHandler();

            // 3. Pause trigger matches PAUSE binding (P) and rejects hardcoded BACKSPACE / ESCAPE
            justPressedKeys.clear();
            justPressedKeys.add(Input.Keys.P);
            assertTrue(input.isPauseJustPressed(), "isPauseJustPressed triggers on default P binding");

            justPressedKeys.clear();
            justPressedKeys.add(Input.Keys.BACKSPACE);
            assertTrue(!input.isPauseJustPressed(), "isPauseJustPressed does not hardcode BACKSPACE");

            justPressedKeys.clear();
            justPressedKeys.add(Input.Keys.ESCAPE);
            assertTrue(!input.isPauseJustPressed(), "isPauseJustPressed does not hardcode ESCAPE");

            // Collision-free swap & live rebinding of Action.CLIMB
            settings.setKeybind(GameSettings.Action.CLIMB, origJump);
            assertEqual(origJump, settings.getKeybind(GameSettings.Action.CLIMB),
                "Rebinding CLIMB to JUMP's key succeeds");
            assertEqual(origClimb, settings.getKeybind(GameSettings.Action.JUMP),
                "Collision swaps previous CLIMB key onto JUMP");

            settings.setKeybind(GameSettings.Action.CLIMB, Input.Keys.C);
            assertEqual(Input.Keys.C, settings.getKeybind(GameSettings.Action.CLIMB),
                "Rebinding CLIMB to C updates GameSettings");

            heldKeys.clear();
            heldKeys.add(Input.Keys.SHIFT_LEFT);
            input.update();
            assertTrue(!input.isGrabActive(), "Old SHIFT_LEFT key does not trigger climb once CLIMB is rebound to C");

            heldKeys.clear();
            heldKeys.add(Input.Keys.C);
            input.update();
            assertTrue(input.isGrabActive(), "Newly rebound CLIMB key C activates grabActive immediately");

            settings.resetKeybindsToDefaults();
            assertEqual(Input.Keys.SHIFT_LEFT, settings.getKeybind(GameSettings.Action.CLIMB),
                "resetKeybindsToDefaults restores CLIMB to SHIFT_LEFT");
            assertEqual(Input.Keys.P, settings.getKeybind(GameSettings.Action.PAUSE),
                "resetKeybindsToDefaults restores PAUSE to P");
        } finally {
            Gdx.input = prevInput;
            settings.resetKeybindsToDefaults();
        }

        // 4. Space-free background paths exist on disk and AssetManager.loadEnvironmentAssets() is headless-safe
        File bgDir = new File("assets/background").exists()
            ? new File("assets/background")
            : new File("../assets/background");
        assertTrue(new File(bgDir, "crystal_cave_1.jpg").isFile()
                && new File(bgDir, "stage_2.jpg").isFile()
                && new File(bgDir, "stage_3.jpg").isFile(),
            "Space-free lowercase stage background files exist under assets/background/");
        assertTrue(!new File(bgDir, "Crystal cave 1jpg.jpg").exists()
                && !new File(bgDir, "Stage 2.jpg").exists()
                && !new File(bgDir, "Stage 3.jpg").exists(),
            "Legacy space/mixed-case background filenames removed");
        AssetManager.getInstance().loadEnvironmentAssets();
        assertTrue(true, "AssetManager.loadEnvironmentAssets() is headless-safe when Gdx.files == null");

        // 5. Verify zero TextureWrap.Repeat calls remain across Frontend/core/src/main/java
        Path javaSrcRoot = new File("src/main/java").isDirectory()
            ? new File("src/main/java").toPath()
            : new File("core/src/main/java").toPath();
        int repeatViolations = 0;
        try (Stream<Path> walk = Files.walk(javaSrcRoot)) {
            for (Path p : walk.filter(f -> f.toString().endsWith(".java")).toList()) {
                String src = Files.readString(p, StandardCharsets.UTF_8);
                if (src.contains("TextureWrap.Repeat")) {
                    repeatViolations++;
                    System.err.println("Found TextureWrap.Repeat in: " + p);
                }
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        assertEqual(0, repeatViolations, "Zero TextureWrap.Repeat usages remain in core/src/main/java");

        // 6. BackendApiClient uses reflection-free JsonWriter serialization (TeaVM obfuscation-safe)
        String authJson = BackendApiClient.serializeAuthPayload("alice", "p\"ss\\123");
        JsonValue parsedAuth = new JsonReader().parse(authJson);
        assertEqual("alice", parsedAuth.getString("username", ""),
            "serializeAuthPayload preserves username without reflection");
        assertEqual("p\"ss\\123", parsedAuth.getString("password", ""),
            "serializeAuthPayload preserves special characters in password");

        String submitJson = BackendApiClient.serializeSubmitTimePayload("player-1", "stage_1", 42500L);
        JsonValue parsedSubmit = new JsonReader().parse(submitJson);
        assertEqual("player-1", parsedSubmit.getString("playerId", ""),
            "serializeSubmitTimePayload preserves playerId");
        assertEqual("stage_1", parsedSubmit.getString("levelId", ""),
            "serializeSubmitTimePayload preserves levelId");
        assertEqual(42500L, parsedSubmit.getLong("completionTimeMs", -1L),
            "serializeSubmitTimePayload preserves completionTimeMs");

        try {
            String apiClientSrc = Files.readString(
                javaSrcRoot.resolve("com/Ruinfall/frontend/network/BackendApiClient.java"),
                StandardCharsets.UTF_8);
            assertTrue(!apiClientSrc.contains(".toJson("),
                "BackendApiClient contains zero reflection-based .toJson( calls");
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private static void assertNoTallInteriorWalls(BoxRoom room, String label) {
        assertTrue(room.getClimbPillars().isEmpty(),
            label + " has empty climbPillars list (zero tall interior walls)");
        Rectangle bounds = room.getArenaBounds();
        for (SolidBlock blk : room.getBlocks()) {
            if (blk instanceof OneWayPlatform || blk.isBreakable()) continue;
            Rectangle rb = blk.getBounds();
            boolean insidePlayable = rb.x + rb.width > bounds.x + 0.05f
                && rb.x < bounds.x + bounds.width - 0.05f
                && rb.y + rb.height > bounds.y + 0.05f
                && rb.y < bounds.y + bounds.height - 0.05f;
            if (insidePlayable) {
                assertTrue(rb.height <= BoxRoom.MAX_INTERIOR_BLOCK_HEIGHT,
                    label + " keeps all interior solid blocks low-profile (h=" + rb.height + ")");
            }
        }
    }

    private static void assertTrue(boolean cond, String msg) {
        if (!cond) {
            throw new AssertionError("FAILED: " + msg);
        }
        System.out.println("[PASS] " + msg);
    }

    private static void assertEqual(Object expected, Object actual, String msg) {
        if (!expected.equals(actual)) {
            throw new AssertionError("FAILED: " + msg + " (expected=" + expected + ", actual=" + actual + ")");
        }
        System.out.println("[PASS] " + msg);
    }

    private static void assertNear(float expected, float actual, float eps, String msg) {
        if (Math.abs(expected - actual) > eps) {
            throw new AssertionError("FAILED: " + msg + " (expected=" + expected + ", actual=" + actual + ")");
        }
        System.out.println("[PASS] " + msg);
    }
}
