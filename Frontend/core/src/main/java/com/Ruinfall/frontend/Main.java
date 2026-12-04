package com.Ruinfall.frontend;

import com.Ruinfall.frontend.objects.Interactables.Barrels;
import com.Ruinfall.frontend.objects.Interactables.CrystalStalactite;
import com.Ruinfall.frontend.objects.Interactables.GrapplePoint;
import com.Ruinfall.frontend.objects.Interactables.PlayerBomb;
import com.Ruinfall.frontend.objects.Interactables.RegeneratingStalactite;
import com.Ruinfall.frontend.objects.Interactables.Rock;
import com.Ruinfall.frontend.objects.Interactables.ShieldPillar;
import com.Ruinfall.frontend.objects.Interactables.Stalactite;
import com.Ruinfall.frontend.objects.bullets.Bullet;
import com.Ruinfall.frontend.objects.bullets.BulletType;
import com.Ruinfall.frontend.objects.enemies.FakeDragon;
import com.Ruinfall.frontend.objects.enemies.HomingOrb;
import com.Ruinfall.frontend.objects.enemies.WaveMantis;
import com.Ruinfall.frontend.objects.hazards.LavaHazard;
import com.Ruinfall.frontend.objects.hazards.SpikeHazard;
import com.Ruinfall.frontend.objects.items.Item;
import com.Ruinfall.frontend.objects.items.ItemType;
import com.Ruinfall.frontend.objects.patterns.projectile.BubbleBullet;
import com.Ruinfall.frontend.states.SwingState;
import com.Ruinfall.frontend.systems.AssetManager;
import com.Ruinfall.frontend.systems.BulletManager;
import com.Ruinfall.frontend.systems.BossArenaSession;
import com.Ruinfall.frontend.systems.EntityFactory;
import com.Ruinfall.frontend.systems.GameEventBus;
import com.Ruinfall.frontend.systems.GameSettings;
import com.Ruinfall.frontend.visuals.CameraFollow;
import com.Ruinfall.frontend.visuals.CaveAtmosphereRenderer;
import com.Ruinfall.frontend.visuals.EffectManager;
import com.Ruinfall.frontend.visuals.MenuOverlayRenderer;
import com.Ruinfall.frontend.visuals.ParticleSystem;
import com.Ruinfall.frontend.visuals.PlayerVisuals;
import com.Ruinfall.frontend.visuals.ProceduralTextures;
import com.Ruinfall.frontend.visuals.VfxManager;
import com.Ruinfall.frontend.visuals.WorldHintRenderer;
import com.Ruinfall.frontend.world.BoxRoom;
import com.Ruinfall.frontend.world.LushCaveStage;
import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ExtendViewport;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public class Main extends ApplicationAdapter {
    public enum AppState {
        TITLE_SCREEN,
        MAIN_MENU,
        PLAYING
    }

    private static final float FIXED_DT = 1.0f / 60.0f;
    private static final float STAGE1_VIEW_W = 24.0f;
    private static final float STAGE1_VIEW_H = 14.0f;
    private static final float STAGE2_VIEW_W = 30.0f;
    private static final float STAGE2_VIEW_H = 17.5f;

    private SpriteBatch batch;
    private Texture blockTexture;

    private OrthographicCamera camera;
    private ExtendViewport viewport;

    private PlayerController player;
    private PlayerVisuals visuals;
    private CameraFollow cameraFollow;

    // Stage 1: Lush Mossy Caverns + Wave Mantis
    private LushCaveStage stage;
    private WaveMantis waveMantis;
    private VfxManager vfx;
    private ParticleSystem particles;
    private ParticleSystem stage2BgParticles;
    private ParticleSystem stage2FgParticles;
    private CaveAtmosphereRenderer atmosphere;
    private WorldHintRenderer hintRenderer;
    private MenuOverlayRenderer menuRenderer;
    private final Map<Stalactite, Float> arenaStalactiteRespawnTimers = new HashMap<>();

    private AppState appState = AppState.TITLE_SCREEN;
    private boolean isPaused = false;
    private float menuTime = 0f;

    // Stage 2: Crystal Cave + FakeDragon (Eocaecilia)
    private boolean inStage2 = false;
    private BoxRoom boxRoom;
    private FakeDragon fakeDragon;
    private BulletManager bulletManager;
    private final BossArenaSession bossSession = new BossArenaSession();
    private final List<GrapplePoint> stage2GrapplePoints = new ArrayList<>();
    private final List<Stalactite> stage2Stalactites = new ArrayList<>();
    private final List<Rock> stage2Breakables = new ArrayList<>();
    private final List<SpikeHazard> stage2SpikeHazards = new ArrayList<>();
    private final List<LavaHazard> stage2LavaHazards = new ArrayList<>();
    private final List<PlayerBomb> playerBombs = new ArrayList<>();

    private final List<Item> activeItems = new ArrayList<>();

    private float accumulator;
    private float playerHurtCooldown = 0f;
    private float bossParticleTimer = 0f;
    private float stalactiteDustTimer = 0f;
    private boolean wasGrappling = false;
    private GrapplePoint lastEngagedGrapple = null;
    private boolean handlingControlledRespawn = false;

    // Banner state for boss defeat / reward pickup / stage transition
    private String bannerTitle = "";
    private String bannerSubtitle = "";
    private float bannerTimer = 0f;
    private float bannerDuration = 3.5f;

    @Override
    public void create() {
        batch = new SpriteBatch();
        blockTexture = ProceduralTextures.getBlockTexture();

        camera = new OrthographicCamera();
        viewport = new ExtendViewport(STAGE1_VIEW_W, STAGE1_VIEW_H, camera);

        stage = new LushCaveStage();
        player = new PlayerController();
        waveMantis = EntityFactory.createWaveMantis(92.0f, 0.0f);
        vfx = new VfxManager();
        particles = new ParticleSystem();
        stage2BgParticles = new ParticleSystem();
        stage2FgParticles = new ParticleSystem();
        atmosphere = new CaveAtmosphereRenderer();
        hintRenderer = new WorldHintRenderer();
        menuRenderer = new MenuOverlayRenderer();
        GameSettings settings = GameSettings.getInstance();
        AssetManager.getInstance().syncAudioVolumes();
        if (settings.isFullscreen() || settings.getResolution() != GameSettings.Resolution.RES_1280_720) {
            settings.applyDisplayMode();
        }
        viewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());

        subscribeGameEvents();

        visuals = new PlayerVisuals(player);
        visuals.setParticles(particles);
        cameraFollow = new CameraFollow(camera, player);
        EffectManager.getInstance().bindRuntime(particles, vfx, cameraFollow);

        player.setEventListener(new PlayerController.PlayerEventListener() {
            @Override
            public void onJumped(PlayerController.JumpKind kind) {
                visuals.onJumped(kind);
            }

            @Override
            public void onDashed(Vector2 dir) {
                visuals.onDashed(dir);
                cameraFollow.triggerShake(dir);
                float px = player.getMotor().getPosition().x;
                float py = player.getMotor().getPosition().y + player.getStats().normalColliderSize.y * 0.5f;
                vfx.triggerDashRipple(px, py);
            }

            @Override
            public void onLanded(float impactSpeed) {
                visuals.onLanded(impactSpeed);
                if (impactSpeed > 18.0f) {
                    cameraFollow.addTrauma(0.22f);
                }
            }

            @Override
            public void onRespawned() {
                if (inStage2) {
                    visuals.onRespawned();
                    cameraFollow.snapToTarget();
                    if (!handlingControlledRespawn) {
                        resetInteractables();
                    }
                    return;
                }

                if (!handlingControlledRespawn) {
                    float rpx = player.getMotor().getPosition().x;
                    float rpy = player.getMotor().getPosition().y + player.getStats().normalColliderSize.y * 0.5f;
                    LushCaveStage.Room room = stage.findRoomAt(rpx, rpy);
                    resetRoomState(room);
                    if (room != null && room.minX >= LushCaveStage.ARENA_MIN_X && waveMantis.isAlive()
                            && waveMantis.getState() != WaveMantis.State.DEFEATED) {
                        waveMantis.reset();
                        stage.resetArena();
                        player.getMotor().setSolids(stage.getBlocks());
                        player.resetHealth();
                        playerHurtCooldown = 0f;
                    }
                    if (room != null && room != cameraFollow.getCurrentRoom()) {
                        cameraFollow.setInitialRoom(room);
                    }
                }
                visuals.onRespawned();
                cameraFollow.snapToTarget();
            }
        });

        enterTitleScreen();
    }

    public void enterTitleScreen() {
        setupMenuBackdrop();
        appState = AppState.TITLE_SCREEN;
        isPaused = false;
        menuRenderer.resetTitleState();
    }

    public void enterMainMenu() {
        setupMenuBackdrop();
        appState = AppState.MAIN_MENU;
        isPaused = false;
        menuRenderer.resetMainMenuState();
    }

    private void setupMenuBackdrop() {
        inStage2 = false;
        isPaused = false;
        bossSession.reset();
        player.setHitInvulnerabilityEnabled(false);
        viewport.setWorldSize(STAGE1_VIEW_W, STAGE1_VIEW_H);
        viewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        particles.clear();
        stage2BgParticles.clear();
        stage2FgParticles.clear();
        atmosphere.reset();
        EffectManager.getInstance().clearAll();

        LushCaveStage.Room previewRoom = stage.findRoomAt(48.0f, 5.0f);
        cameraFollow.clearFocus();
        cameraFollow.setInitialRoom(previewRoom);
        camera.position.set(48.0f, 5.5f, 0f);
        camera.update();
        for (int i = 0; i < 16; i++) {
            atmosphere.update(0.20f);
            atmosphere.updateParticles(0.20f, camera, stage, particles);
            particles.update(0.20f);
        }
    }

    private void subscribeGameEvents() {
        GameEventBus bus = GameEventBus.getInstance();
        bus.subscribe(GameEventBus.GameEvent.ROCK_SHATTERED, (event, payload) -> {
            if (payload instanceof Item item) {
                activeItems.add(item);
                emitShatterBurst(item.getX() + 0.3f, item.getY() + 0.3f, new Color(0.55f, 0.58f, 0.54f, 0.9f), 12);
            }
        });
        bus.subscribe(GameEventBus.GameEvent.CRYSTAL_SHATTERED, (event, payload) -> {
            if (payload instanceof Item item) {
                activeItems.add(item);
                emitSparkBurst(item.getX() + 0.3f, item.getY() + 0.3f, new Color(0.35f, 0.96f, 0.92f, 1f), Color.WHITE, 16);
            }
        });
        bus.subscribe(GameEventBus.GameEvent.STALACTITE_TRIGGERED, (event, payload) -> {
            if (payload instanceof Stalactite s) {
                emitShatterBurst(s.getX() + s.getWidth() * 0.5f, s.getY() + s.getHeight() * 0.8f,
                        new Color(0.52f, 0.60f, 0.56f, 0.85f), 6);
            }
        });
        bus.subscribe(GameEventBus.GameEvent.STALACTITE_LANDED, (event, payload) -> {
            if (payload instanceof Stalactite s) {
                emitShatterBurst(s.getX() + s.getWidth() * 0.5f, Math.max(0.1f, s.getY()),
                        new Color(0.45f, 0.52f, 0.48f, 0.95f), 14);
            }
        });
        bus.subscribe(GameEventBus.GameEvent.ROCK_BROKEN, (event, payload) -> {
            if (payload instanceof String hitInfo && hitInfo.startsWith("hit:")) {
                String[] parts = hitInfo.substring(4).split(",");
                if (parts.length == 2) {
                    try {
                        float hx = Float.parseFloat(parts[0]) + 0.6f;
                        float hy = Float.parseFloat(parts[1]) + 0.6f;
                        emitShatterBurst(hx, hy, new Color(0.58f, 0.62f, 0.56f, 0.9f), 6);
                    } catch (NumberFormatException ignored) {}
                }
            } else if (payload instanceof Rock rock) {
                activeItems.addAll(rock.getDrops());
                emitShatterBurst(rock.getX() + rock.getWidth() * 0.5f, rock.getY() + rock.getHeight() * 0.5f,
                        new Color(0.54f, 0.58f, 0.52f, 0.95f), 16);
            }
        });
        bus.subscribe(GameEventBus.GameEvent.BARREL_EXPLODED, (event, payload) -> {
            if (payload instanceof Barrels.BarrelExplosionPayload p) {
                activeItems.addAll(p.items);
            }
        });
        bus.subscribe(GameEventBus.GameEvent.SWING_EXECUTED, (event, payload) -> {
            if (payload instanceof SwingState swing) {
                Vector2 pos = swing.getHitboxOffset();
                Vector2 dir = swing.getSwingVector();
                float baseAngle = MathUtils.atan2(dir.y, dir.x);
                for (int i = 0; i < 7; i++) {
                    float angle = baseAngle + MathUtils.random(-0.75f, 0.75f);
                    float spd = MathUtils.random(3.5f, 8.0f);
                    particles.emitSpark(
                            pos.x + MathUtils.random(-0.25f, 0.25f),
                            pos.y + MathUtils.random(-0.25f, 0.25f),
                            MathUtils.cos(angle) * spd, MathUtils.sin(angle) * spd,
                            MathUtils.random(0.10f, 0.17f),
                            MathUtils.random(0.14f, 0.24f),
                            new Color(1.0f, 0.95f, 0.45f, 0.95f),
                            new Color(1.0f, 1.0f, 1.0f, 0f),
                            true
                    );
                }
            }
        });
        bus.subscribe(GameEventBus.GameEvent.POGO_BOUNCE, (event, payload) -> {
            float ppx = player.getMotor().getPosition().x;
            float ppy = player.getMotor().getPosition().y;
            emitSparkBurst(ppx, ppy, new Color(1.0f, 0.92f, 0.42f, 1f), new Color(0.42f, 0.96f, 0.95f, 0f), 12);
        });
        bus.subscribe(GameEventBus.GameEvent.BOSS_SHOCKWAVE, (event, payload) -> {
            if (payload instanceof WaveMantis boss) {
                cameraFollow.addTrauma(0.38f);
                vfx.triggerImpactRing(boss.getCenterX(), 0.4f, new Color(0.3f, 0.95f, 0.85f, 1f), 4.2f, 0.35f);
                emitSparkBurst(boss.getCenterX(), 0.4f, new Color(0.32f, 0.96f, 0.88f, 1f), Color.WHITE, 14);
            }
        });
        bus.subscribe(GameEventBus.GameEvent.BOSS_PARRIED, (event, payload) -> {
            if (payload instanceof WaveMantis boss) {
                vfx.triggerParryFlash(boss.getCenterX(), boss.getCenterY());
                cameraFollow.addTrauma(0.68f);
                emitSparkBurst(boss.getCenterX(), boss.getCenterY(), new Color(1.0f, 0.92f, 0.42f, 1f), Color.WHITE, 26);
            }
        });
        bus.subscribe(GameEventBus.GameEvent.BOSS_DAZED, (event, payload) -> {
            if (payload instanceof WaveMantis boss) {
                cameraFollow.addTrauma(0.55f);
                vfx.triggerImpactRing(boss.getCenterX(), boss.getCenterY(), new Color(0.85f, 0.65f, 1.0f, 1f), 3.0f, 0.3f);
                emitShatterBurst(boss.getCenterX(), boss.getCenterY(), new Color(0.45f, 0.52f, 0.48f, 0.9f), 12);
                emitSparkBurst(boss.getCenterX(), boss.getCenterY(), new Color(0.85f, 0.68f, 1.0f, 1f), new Color(1f, 0.95f, 0.45f, 0f), 14);
            }
        });
        bus.subscribe(GameEventBus.GameEvent.BOSS_DEFEATED, (event, payload) -> {
            if (payload instanceof WaveMantis boss) {
                vfx.triggerHitStop(0.18f);
                vfx.triggerScreenFlash(new Color(1.0f, 0.95f, 0.7f, 1.0f), 0.65f, 0.35f);
                vfx.triggerImpactRing(boss.getCenterX(), boss.getCenterY(), Color.GOLD, 6.0f, 0.5f);
                cameraFollow.addTrauma(1.0f);
                emitSparkBurst(boss.getCenterX(), boss.getCenterY(), Color.GOLD, new Color(0.38f, 0.96f, 0.72f, 0f), 38);

                activeItems.add(new Item(boss.getCenterX() - 0.3f, 1.4f, ItemType.MANTIS_CLAW));
                stage.unlockArenaAndOpenLavaShaft();
                player.getMotor().setSolids(stage.getBlocks());
                boolean firstUltUnlock = GameSettings.getInstance().unlockShockwaveUltimate();
                String ultKey = GameSettings.getInstance().getKeybindName(GameSettings.Action.ULTIMATE);
                if (firstUltUnlock) {
                    showBanner("WAVE MANTIS DEFEATED", "CLAIM MANTIS CLAW  |  SHOCKWAVE ULT [" + ultKey + "] UNLOCKED!", 4.2f);
                } else {
                    showBanner("WAVE MANTIS DEFEATED", "CLAIM THE MANTIS CLAW", 3.5f);
                }
            } else if (inStage2) {
                bossSession.onBossDefeated();
                showBanner("EOCAECILIA DEFEATED", "STAGE 2 COMPLETE", 4.5f);
            }
        });
        bus.subscribe(GameEventBus.GameEvent.ITEM_COLLECTED, (event, payload) -> {
            if (payload instanceof Item item) {
                ItemType type = item.getItemTypeEnum();
                Color c = Color.GOLD;
                if (type == ItemType.MANTIS_CLAW) {
                    c = new Color(0.35f, 1.0f, 0.72f, 1.0f);
                } else if (type == ItemType.LIFE) {
                    c = new Color(0.32f, 0.96f, 0.48f, 1.0f);
                } else if (type == ItemType.SHIELD) {
                    c = new Color(0.32f, 0.88f, 1.0f, 1.0f);
                }
                emitSparkBurst(item.getX() + 0.3f, item.getY() + 0.3f, c, Color.WHITE, 16);
                if (item.getItemTypeEnum() == ItemType.MANTIS_CLAW) {
                    vfx.triggerHitStop(0.08f);
                    vfx.triggerScreenFlash(new Color(0.45f, 1.0f, 0.78f, 1.0f), 0.45f, 0.3f);
                    cameraFollow.addTrauma(0.4f);
                    showBanner("MANTIS CLAW ACQUIRED", "LAVA SHAFT UNSEALED - DROP DOWN TO CONTINUE", 4.5f);
                }
            }
        });
        bus.subscribe(GameEventBus.GameEvent.BOSS_WALL_BREACH, (event, payload) -> {
            if (inStage2 && boxRoom != null && payload instanceof EffectManager.WallBreachPayload p) {
                boxRoom.breachOuterWall(p.wallSide, p.y);
                player.getMotor().setSolids(boxRoom.getBlocks());
                if (fakeDragon != null) {
                    fakeDragon.setArenaSolids(boxRoom.getBlocks());
                }
                cameraFollow.updateWorldBounds(boxRoom.getOuterBounds(), viewport);
                vfx.triggerHitStop(0.11f);
                vfx.triggerScreenFlash(new Color(1.0f, 0.84f, 0.52f, 1.0f), 0.55f, 0.22f);
                cameraFollow.addTrauma(0.95f);
                showBanner("WALL BREACHED!", "INNER CHAMBER EXPOSED — STAGE 2", 3.0f);
            }
        });
        bus.subscribe(GameEventBus.GameEvent.BOSS_VOLCANIC_AWAKENING, (event, payload) -> {
            if (inStage2) {
                activateStage2VolcanicEnvironment();
                vfx.triggerHitStop(0.09f);
                vfx.triggerScreenFlash(Color.WHITE, 0.72f, 0.28f);
                cameraFollow.addTrauma(1.0f);
                showBanner("VOLCANIC AWAKENING", "LAVA PITS IGNITED — STAY OFF THE FLOOR!", 3.6f);
            }
        });
    }

    private void activateStage2VolcanicEnvironment() {
        if (boxRoom == null) return;
        boxRoom.setVolcanicTheme(true);
        atmosphere.setVolcanicTheme(true);
        stage2SpikeHazards.clear();
        stage2LavaHazards.clear();
        stage2LavaHazards.addAll(boxRoom.createLavaHazards());
    }

    public void enterStage1LushCave() {
        appState = AppState.PLAYING;
        isPaused = false;
        inStage2 = false;
        bossSession.reset();
        player.setHitInvulnerabilityEnabled(false);
        viewport.setWorldSize(STAGE1_VIEW_W, STAGE1_VIEW_H);
        viewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());

        stage = new LushCaveStage();
        waveMantis = EntityFactory.createWaveMantis(92.0f, 0.0f);
        arenaStalactiteRespawnTimers.clear();
        activeItems.clear();
        playerBombs.clear();
        particles.clear();
        stage2BgParticles.clear();
        stage2FgParticles.clear();
        atmosphere.reset();
        EffectManager.getInstance().clearAll();

        LushCaveStage.Room startRoom = stage.findRoomAt(-10.5f, 5.2f);
        player.getMotor().setSolids(stage.getBlocks());
        player.resetHealth();
        playerHurtCooldown = 0f;
        handlingControlledRespawn = true;
        player.respawnAt(startRoom.spawnX, startRoom.spawnY);
        handlingControlledRespawn = false;

        visuals.setParticles(particles);
        accumulator = 0f;
        cameraFollow.clearFocus();
        cameraFollow.setInitialRoom(startRoom);
        showBanner("STAGE 1: LUSH CAVERNS", "REACH THE WAVE MANTIS ARENA", 3.0f);
    }

    public void enterStage2FakeDragon() {
        appState = AppState.PLAYING;
        isPaused = false;
        inStage2 = true;
        viewport.setWorldSize(STAGE2_VIEW_W, STAGE2_VIEW_H);
        viewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());

        boxRoom = new BoxRoom();
        bulletManager = new BulletManager();

        // Fresh boss-level entry: checkpoint always begins at Stage 1
        bossSession.reset();
        player.setHitInvulnerabilityEnabled(true);

        populateStage2ArenaEntities();
        fakeDragon = spawnBossForStage(1);
        syncShieldPillars();

        particles.clear();
        stage2BgParticles.clear();
        stage2FgParticles.clear();
        atmosphere.reset();
        EffectManager.getInstance().clearAll();
        visuals.setParticles(particles);

        player.getMotor().setSolids(boxRoom.getBlocks());
        player.resetHealth();
        playerHurtCooldown = 0.6f;
        handlingControlledRespawn = true;
        player.respawnAt(BoxRoom.PLAYER_SPAWN_X, BoxRoom.PLAYER_SPAWN_Y);
        handlingControlledRespawn = false;
        accumulator = 0f;

        cameraFollow.clearFocus();
        cameraFollow.setWorldBounds(boxRoom.getOuterBounds(), viewport);
        cameraFollow.snapToTarget();
        for (int i = 0; i < 12; i++) {
            atmosphere.update(0.20f);
            atmosphere.updateBossCavernParticles(0.20f, camera, boxRoom.getArenaBounds(), stage2BgParticles, stage2FgParticles);
            stage2BgParticles.update(0.20f);
            stage2FgParticles.update(0.20f);
        }
        vfx.triggerScreenFlash(new Color(0.85f, 0.55f, 1.0f, 1f), 0.45f, 0.30f);
        showBanner("STAGE 2: CRYSTAL CAVE", "EOCAECILIA AWAKENS", 3.5f);
    }

    private void showBanner(String title, String subtitle, float duration) {
        this.bannerTitle = title;
        this.bannerSubtitle = subtitle;
        this.bannerDuration = duration;
        this.bannerTimer = duration;
    }

    /**
     * Builds a fresh FakeDragon wired to the current arena, initialized at the start of the given
     * stage (1 = full HP; 2/3 = that stage's starting HP threshold, movement pattern and hazards).
     */
    private FakeDragon spawnBossForStage(int stageNumber) {
        FakeDragon dragon = EntityFactory.createFakeDragon(-34.0f, 16.0f, "Eocaecilia", 300, boxRoom.getArenaBounds());
        dragon.setArenaStalactites(stage2Stalactites);
        dragon.setArenaSolids(boxRoom.getBlocks());
        dragon.setShieldPillarSupplier(boxRoom::createShieldPillars);
        if (stageNumber > 1) {
            dragon.startAtStage(stageNumber);
        }
        bossSession.recordStage(dragon.getCurrentStage());
        return dragon;
    }

    /**
     * Registers newly spawned Stage 3 shield pillars with the arena breakables so swings, bombs
     * and barrel explosions can break them.
     */
    private void syncShieldPillars() {
        if (fakeDragon == null) return;
        for (ShieldPillar pillar : fakeDragon.getShieldPillars()) {
            if (pillar.isActive() && !stage2Breakables.contains(pillar)) {
                stage2Breakables.add(pillar);
            }
        }
    }

    /**
     * Player reached 0 HP during the boss fight: trigger the death burst/wipe, halt boss combat,
     * and auto-retry from the highest reached boss stage after a brief delay.
     */
    private void handleBossPlayerDeath() {
        bossSession.onPlayerDeath();
        int retryStage = bossSession.getHighestReachedBossStage();

        float px = player.getMotor().getPosition().x;
        float py = player.getMotor().getPosition().y + player.getStats().normalColliderSize.y * 0.5f;
        cameraFollow.addTrauma(0.85f);
        emitSparkBurst(px, py, new Color(1.0f, 0.38f, 0.42f, 1f), new Color(0.35f, 0.96f, 0.92f, 0f), 26);
        showBanner("DEFEATED", "RETRYING FROM STAGE " + retryStage, 1.5f);
        vfx.triggerDeathBurst(px, py, 1.0f, this::executeBossRetry);
    }

    /**
     * Retry: full-HP respawn, boss restarts at the start of {@code highestReachedBossStage}
     * (never regressing to Stage 1), with fresh arena hazards, breakables and Stage 3 pillars.
     */
    private void executeBossRetry() {
        int stageNumber = bossSession.getHighestReachedBossStage();

        bulletManager = new BulletManager();
        particles.clear();
        populateStage2ArenaEntities();
        fakeDragon = spawnBossForStage(stageNumber);
        syncShieldPillars();
        if (stageNumber >= 3) {
            activateStage2VolcanicEnvironment();
        } else {
            boxRoom.setVolcanicTheme(false);
            atmosphere.setVolcanicTheme(false);
        }

        player.getMotor().setSolids(boxRoom.getBlocks());
        player.resetHealth();
        playerHurtCooldown = 0.6f;
        handlingControlledRespawn = true;
        player.respawnAt(BoxRoom.PLAYER_SPAWN_X, BoxRoom.PLAYER_SPAWN_Y);
        handlingControlledRespawn = false;
        player.triggerInvulnerability(1.5f);

        accumulator = 0f;
        cameraFollow.clearFocus();
        cameraFollow.snapToTarget();
        bossSession.onRetry();
        showBanner("CHECKPOINT: STAGE " + stageNumber, "EOCAECILIA RETURNS", 2.2f);
    }

    @Override
    public void render() {
        float dt = Gdx.graphics.getDeltaTime();

        if (appState == AppState.TITLE_SCREEN || appState == AppState.MAIN_MENU) {
            renderMenuState(dt);
            return;
        }

        // Quick stage-selection hotkeys for testing both stages seamlessly
        if (!menuRenderer.isAwaitingKeybind()) {
            if (Gdx.input.isKeyJustPressed(Input.Keys.F1)) {
                enterStage1LushCave();
            } else if (Gdx.input.isKeyJustPressed(Input.Keys.F2)) {
                enterStage2FakeDragon();
            }
        }

        if (!menuRenderer.isAwaitingKeybind() && !vfx.isDeathActive() && player.getInput().isPauseJustPressed()) {
            if (!isPaused) {
                isPaused = true;
                menuRenderer.resetPauseState();
            } else if (menuRenderer.isInControlsSubwindow()) {
                menuRenderer.closeControlsSubwindow();
            } else if (menuRenderer.isInPauseSubmenu()) {
                menuRenderer.backToPauseRoot();
            } else {
                isPaused = false;
            }
        }

        if (!isPaused) {
            if (!vfx.isDeathActive()) {
                player.updateInput();
            }

            if (bannerTimer > 0f) {
                bannerTimer = Math.max(0f, bannerTimer - dt);
            }
            if (playerHurtCooldown > 0f) {
                playerHurtCooldown = Math.max(0f, playerHurtCooldown - dt);
            }

            // Single unified fixed-timestep simulation loop gated by VfxManager hit-stop, room pan, and death burst
            if (!vfx.updateHitStop(dt) && !cameraFollow.isTransitioning() && !vfx.isDeathActive()) {
                accumulator += Math.min(dt, 0.25f);
                while (accumulator >= FIXED_DT) {
                    boolean wasStage2 = inStage2;
                    if (inStage2) {
                        stepStage2Simulation(FIXED_DT);
                    } else {
                        stepStage1Simulation(FIXED_DT);
                    }
                    accumulator -= FIXED_DT;
                    if (!wasStage2 && inStage2) {
                        accumulator = 0f;
                        break;
                    }
                }
            }

            // Single unified visual & camera update
            vfx.update(dt);
            EffectManager.getInstance().update(dt);
            atmosphere.update(dt);
            float ambientScale = GameSettings.getInstance().getVfxIntensity().getAmbientParticleScale();
            if (inStage2) {
                if (ambientScale > 0f) {
                    if (boxRoom != null) {
                        atmosphere.updateBossCavernParticles(dt * ambientScale, camera, boxRoom.getArenaBounds(), stage2BgParticles, stage2FgParticles);
                    }
                    stage2BgParticles.update(dt);
                    stage2FgParticles.update(dt);
                } else {
                    stage2BgParticles.clear();
                    stage2FgParticles.clear();
                }
            } else {
                stage.update(dt);
                if (ambientScale > 0f) {
                    atmosphere.updateParticles(dt * ambientScale, camera, stage, particles);
                }
            }
            particles.update(dt);
            hintRenderer.update(dt);
            visuals.update(dt);
            if (inStage2) {
                if (fakeDragon != null && fakeDragon.isDying()) {
                    cameraFollow.focusOnPoint(fakeDragon.getHeadCenterX(), fakeDragon.getHeadCenterY(), 0.78f);
                } else if (cameraFollow.isFocusOverrideActive()) {
                    cameraFollow.clearFocus();
                }
            }
            cameraFollow.update(dt);
        }

        // Stage backdrop clear
        if (inStage2) {
            if (atmosphere != null && atmosphere.isVolcanicTheme()) {
                ScreenUtils.clear(0.14f, 0.04f, 0.04f, 1.0f);
            } else {
                ScreenUtils.clear(0.08f, 0.10f, 0.16f, 1.0f);
            }
        } else {
            ScreenUtils.clear(0.03f, 0.08f, 0.10f, 1.0f);
        }

        float px = player.getMotor().getPosition().x;
        float py = player.getMotor().getPosition().y + player.getStats().normalColliderSize.y * 0.5f;

        viewport.apply();
        batch.setProjectionMatrix(camera.combined);
        batch.begin();

        if (inStage2) {
            renderStage2World(px, py);
        } else {
            renderStage1World(px, py);
        }

        if (!vfx.isDeathActive()) {
            visuals.render(batch, blockTexture);
        }

        particles.render(batch, camera);
        batch.end();

        if (!inStage2) {
            atmosphere.renderLightShafts(camera);
        }
        vfx.renderWorld(camera);

        if (!inStage2 && !isPaused) {
            hintRenderer.render(batch, camera, stage.getHints(), px, py);
        }

        // Single unified screen-space HUD (stage 1 authoritative HUD)
        renderUnifiedHud();

        if (bannerTimer > 0f && !isPaused) {
            float alpha = Math.min(1.0f, bannerTimer / Math.min(0.6f, bannerDuration));
            hintRenderer.renderBanner(batch, bannerTitle, bannerSubtitle, alpha);
        }

        vfx.renderScreenOverlay();

        if (isPaused) {
            menuRenderer.update(dt);
            MenuOverlayRenderer.MenuAction action = menuRenderer.updateAndRenderPauseMenu(batch);
            handleMenuAction(action);
        }
    }

    private void renderMenuState(float dt) {
        menuTime += dt;
        menuRenderer.update(dt);
        atmosphere.update(dt);
        stage.update(dt);
        float ambientScale = GameSettings.getInstance().getVfxIntensity().getAmbientParticleScale();
        if (ambientScale > 0f) {
            atmosphere.updateParticles(dt * ambientScale, camera, stage, particles);
            particles.update(dt);
        } else {
            particles.clear();
        }

        ScreenUtils.clear(0.03f, 0.08f, 0.10f, 1.0f);
        viewport.apply();
        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        atmosphere.render(batch, blockTexture, camera);
        stage.render(batch, blockTexture);
        particles.render(batch, camera);
        batch.end();
        atmosphere.renderLightShafts(camera);

        MenuOverlayRenderer.MenuAction action;
        if (appState == AppState.TITLE_SCREEN) {
            menuRenderer.renderTitleScreen(batch, menuTime);
            action = menuRenderer.pollTitleInput();
        } else {
            action = menuRenderer.updateAndRenderMainMenu(batch);
        }
        handleMenuAction(action);
    }

    private void handleMenuAction(MenuOverlayRenderer.MenuAction action) {
        if (action == null || action == MenuOverlayRenderer.MenuAction.NONE) {
            return;
        }
        switch (action) {
            case OPEN_MAIN_MENU:
                appState = AppState.MAIN_MENU;
                menuRenderer.resetMainMenuState();
                break;
            case START_STAGE_1:
                enterStage1LushCave();
                break;
            case START_STAGE_2:
                enterStage2FakeDragon();
                break;
            case RESUME:
                isPaused = false;
                break;
            case RESTART_LEVEL:
                isPaused = false;
                if (inStage2) {
                    enterStage2FakeDragon();
                } else {
                    enterStage1LushCave();
                }
                break;
            case DISPLAY_MODE_CHANGED:
                if (Gdx.graphics != null) {
                    resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
                }
                break;
            case QUIT_TO_MENU:
                enterMainMenu();
                break;
            case QUIT_APP:
                Gdx.app.exit();
                break;
            default:
                break;
        }
    }

    private void renderUnifiedHud() {
        boolean showUlt = inStage2 || GameSettings.getInstance().hasShockwaveUltimate();
        String ultKey = GameSettings.getInstance().getKeybindName(GameSettings.Action.ULTIMATE);

        if (inStage2) {
            boolean bossAwake = fakeDragon != null && fakeDragon.isActive() && fakeDragon.isAlive();
            int bossHp = bossAwake ? fakeDragon.getHp() : 0;
            int bossMaxHp = bossAwake ? fakeDragon.getMaxHP() : 1;
            boolean shielded = bossAwake && fakeDragon.isShieldActive();
            int remainingPillars = shielded ? fakeDragon.getActiveShieldPillarCount() : 0;
            String bossName = bossAwake ? fakeDragon.getName() : "Eocaecilia";
            if (shielded) {
                bossName = bossName + " - SHIELDED (" + remainingPillars + (remainingPillars == 1 ? " PILLAR)" : " PILLARS)");
            }
            boolean finisherLocked = bossAwake && fakeDragon.isWaitingForFinisher() && !shielded;
            Color barColor = Color.SCARLET;
            if (bossAwake) {
                if (shielded) {
                    barColor = new Color(0.45f, 0.86f, 1.0f, 1.0f);
                } else {
                    switch (fakeDragon.getCurrentStage()) {
                        case STAGE_2_SIDE_SWEEPS:
                            barColor = Color.GOLD;
                            break;
                        case STAGE_3_BULLET_HELL_CORE:
                            barColor = Color.MAGENTA;
                            break;
                        default:
                            barColor = Color.SCARLET;
                            break;
                    }
                }
            }
            hintRenderer.renderHud(batch, player, true, showUlt, ultKey,
                    bossAwake, bossHp, bossMaxHp, bossName, barColor, finisherLocked);
        } else {
            boolean bossAwake = waveMantis.isAlive() && waveMantis.getState() != WaveMantis.State.SLEEPING;
            hintRenderer.renderHud(
                    batch, player, false, showUlt, ultKey,
                    bossAwake, waveMantis.getHp(), waveMantis.getMaxHP(), waveMantis.getName(),
                    new Color(0.95f, 0.28f, 0.36f, 0.96f), false
            );
        }
    }

    private void renderStage1World(float px, float py) {
        // Procedural parallax cave silhouettes, glowing crystals & hanging vines
        atmosphere.render(batch, blockTexture, camera);
        stage.render(batch, blockTexture);

        for (GrapplePoint gp : stage.getGrapplePoints()) {
            gp.render(batch, blockTexture);
            gp.renderTether(batch, blockTexture, px, py);
        }

        for (Stalactite s : stage.getStalactites()) {
            if (s.isActive()) {
                batch.setColor(s.getColor() != null ? s.getColor() : Color.GRAY);
                batch.draw(blockTexture, s.getX(), s.getY(), s.getWidth(), s.getHeight());
            }
        }

        for (Rock r : stage.getBreakables()) {
            if (r.isActive()) {
                if (r instanceof Barrels barrel) {
                    barrel.render(batch, blockTexture);
                } else {
                    batch.setColor(r.getColor() != null ? r.getColor() : Color.DARK_GRAY);
                    batch.draw(blockTexture, r.getX(), r.getY(), r.getWidth(), r.getHeight());
                }
            }
        }

        for (Item item : activeItems) {
            if (item.isActive()) {
                Color itemColor = (item.getItemTypeEnum() == ItemType.MANTIS_CLAW)
                        ? new Color(0.35f, 1.0f, 0.72f, 1.0f)
                        : (item.getColor() != null ? item.getColor() : Color.YELLOW);
                batch.setColor(itemColor);
                batch.draw(blockTexture, item.getX(), item.getY(), item.getWidth(), item.getHeight());
            }
        }
        batch.setColor(Color.WHITE);

        waveMantis.render(batch, blockTexture);
    }

    private void renderStage2World(float playerCenterX, float playerCenterY) {
        // Stage 1 environmental cavern backdrop & background particle layer (behind terrain & entities)
        atmosphere.renderBossCavernBackdrop(batch, blockTexture, camera, boxRoom.getArenaBounds());
        stage2BgParticles.render(batch, camera);
        batch.setColor(Color.WHITE);

        boxRoom.render(batch, blockTexture);

        // Stage 1 foreground environmental particle layer (in front of terrain, strictly behind entities & UI)
        stage2FgParticles.render(batch, camera);
        batch.setColor(Color.WHITE);

        for (GrapplePoint gp : stage2GrapplePoints) {
            gp.render(batch, blockTexture);
        }
        for (GrapplePoint gp : stage2GrapplePoints) {
            gp.renderTether(batch, blockTexture, playerCenterX, playerCenterY);
        }

        for (Stalactite s : stage2Stalactites) {
            if (!s.isActive()) continue;
            if (s instanceof CrystalStalactite crystal) {
                crystal.render(batch, blockTexture);
                continue;
            }
            batch.setColor(s.getColor() != null ? s.getColor() : Color.GRAY);
            if (s instanceof RegeneratingStalactite rs) {
                float scale = rs.getRenderScale();
                if (scale > 0.01f) {
                    float scaledW = s.getWidth() * scale;
                    float scaledH = s.getHeight() * scale;
                    float drawX = s.getX() + (s.getWidth() - scaledW) * 0.5f;
                    float drawY = (s.getY() + s.getHeight()) - scaledH;
                    batch.draw(blockTexture, drawX, drawY, scaledW, scaledH);
                }
            } else {
                batch.draw(blockTexture, s.getX(), s.getY(), s.getWidth(), s.getHeight());
            }
        }

        for (Rock r : stage2Breakables) {
            if (r.isActive()) {
                if (r instanceof Barrels barrel) {
                    barrel.render(batch, blockTexture);
                } else if (r instanceof ShieldPillar pillar) {
                    pillar.render(batch, blockTexture);
                } else {
                    batch.setColor(r.getColor() != null ? r.getColor() : Color.DARK_GRAY);
                    batch.draw(blockTexture, r.getX(), r.getY(), r.getWidth(), r.getHeight());
                }
            }
        }

        for (SpikeHazard spike : stage2SpikeHazards) {
            if (spike.isActive()) {
                spike.render(batch, blockTexture);
            }
        }

        for (LavaHazard lava : stage2LavaHazards) {
            if (lava.isActive()) {
                lava.render(batch, blockTexture);
            }
        }

        for (PlayerBomb bomb : playerBombs) {
            if (bomb.isActive()) {
                bomb.render(batch, blockTexture);
            }
        }

        for (Item item : activeItems) {
            if (item.isActive()) {
                Color col = item.getColor() != null ? item.getColor() : Color.YELLOW;
                float pulse = 0.5f + 0.5f * MathUtils.sin(item.getStateTime() * 6.0f);
                float haloPad = 0.14f + 0.06f * pulse;
                batch.setColor(col.r, col.g, col.b, 0.28f + 0.14f * pulse);
                batch.draw(
                    blockTexture,
                    item.getX() - haloPad,
                    item.getY() - haloPad,
                    item.getWidth() + haloPad * 2f,
                    item.getHeight() + haloPad * 2f
                );
                batch.setColor(col);
                batch.draw(blockTexture, item.getX(), item.getY(), item.getWidth(), item.getHeight());
            }
        }

        renderFakeDragonAndProjectiles();
        batch.setColor(Color.WHITE);
    }

    // ------------------------------------------------------------------ //
    //  Stage 1 Simulation & Collisions (LushCaveStage + WaveMantis)
    // ------------------------------------------------------------------ //

    private void stepStage1Simulation(float dt) {
        float px = player.getMotor().getPosition().x;
        float py = player.getMotor().getPosition().y + player.getStats().normalColliderSize.y * 0.5f;

        LushCaveStage.Room currentRoom = stage.findRoomAt(px, py);
        if (currentRoom != null) {
            player.setSpawnPosition(currentRoom.spawnX, currentRoom.spawnY);
            if (currentRoom != cameraFollow.getCurrentRoom()) {
                cameraFollow.transitionToRoom(currentRoom);
            }
        }

        if (!stage.isArenaLocked() && waveMantis.getState() == WaveMantis.State.SLEEPING && px >= LushCaveStage.ARENA_TRIGGER_X) {
            stage.lockArena();
            player.getMotor().setSolids(stage.getBlocks());
            waveMantis.activate();
            cameraFollow.addTrauma(0.35f);
            showBanner("WAVE MANTIS", "GUARDIAN OF THE LUSH CAVE", 2.6f);
        }

        updateGrappleNetwork(stage.getGrapplePoints(), dt, px, py);

        boolean isGrappling = player.getStateMachine().getCurrentState() == player.getGrappleState();
        if (isGrappling && !wasGrappling) {
            lastEngagedGrapple = player.getGrappleState().getActiveTarget();
            emitSparkBurst(px, py, new Color(0.32f, 0.96f, 1.0f, 1f), Color.WHITE, 12);
            if (lastEngagedGrapple != null) {
                emitSparkBurst(lastEngagedGrapple.getCenter().x, lastEngagedGrapple.getCenter().y,
                        new Color(1.0f, 0.92f, 0.42f, 1f), new Color(0.32f, 0.96f, 1.0f, 0f), 10);
            }
        } else if (!isGrappling && wasGrappling) {
            emitSparkBurst(px, py, new Color(0.55f, 1.0f, 0.85f, 1f), Color.WHITE, 10);
            lastEngagedGrapple = null;
        }
        wasGrappling = isGrappling;

        stalactiteDustTimer -= dt;
        boolean emitStalactiteDust = stalactiteDustTimer <= 0f;
        if (emitStalactiteDust) stalactiteDustTimer = 0.055f;

        for (Stalactite s : stage.getStalactites()) {
            if (!s.isActive()) {
                if (s.getInitialX() >= LushCaveStage.ARENA_MIN_X && waveMantis.isAlive()) {
                    float timer = arenaStalactiteRespawnTimers.getOrDefault(s, 4.5f) - dt;
                    if (timer <= 0f) {
                        s.reset();
                        arenaStalactiteRespawnTimers.remove(s);
                    } else {
                        arenaStalactiteRespawnTimers.put(s, timer);
                    }
                }
                continue;
            }
            if (!s.isTriggered() && Math.abs(px - (s.getX() + s.getWidth() * 0.5f)) < 1.8f && py < s.getY()) {
                s.trigger();
            }
            s.update(dt);
            if (emitStalactiteDust && s.isTriggered() && !s.isFalling()) {
                particles.emitDust(
                        s.getX() + MathUtils.random(0.05f, s.getWidth() - 0.05f),
                        s.getY(),
                        MathUtils.random(-0.5f, 0.5f), MathUtils.random(-2.2f, -0.8f),
                        MathUtils.random(0.10f, 0.16f), MathUtils.random(0.25f, 0.42f),
                        new Color(0.55f, 0.62f, 0.58f, 0.78f)
                );
            }
        }

        for (Rock r : stage.getBreakables()) {
            if (r.isActive()) {
                r.update(dt);
            }
        }

        for (Item item : activeItems) {
            if (item.isActive()) {
                item.update(dt);
            }
        }

        waveMantis.updateBoss(dt, px, py);
        emitWaveMantisParticles(dt);

        player.stepPhysics(dt);
        tryActivateShockwaveUltimate();
        // Drain any bombs dropped in Stage 1 so they don't accumulate across stages
        player.drainDroppedBombs();

        // Check Lava Shaft drop -> seamlessly enter Stage 2 (FakeDragon boss stage)
        if (stage.isLavaShaftOpen() && player.getMotor().getPosition().y < -7.5f) {
            enterStage2FakeDragon();
            return;
        }

        checkStage1Collisions();
    }

    private void emitWaveMantisParticles(float dt) {
        if (!waveMantis.isAlive() || waveMantis.getState() == WaveMantis.State.SLEEPING) return;

        bossParticleTimer -= dt;
        boolean tick = bossParticleTimer <= 0f;
        if (tick) bossParticleTimer = 0.045f;

        WaveMantis.State st = waveMantis.getState();
        if (tick) {
            if (st == WaveMantis.State.DASH_WINDUP) {
                float angle = MathUtils.random(0f, MathUtils.PI2);
                float dist = MathUtils.random(1.2f, 2.4f);
                float sx = waveMantis.getCenterX() + MathUtils.cos(angle) * dist;
                float sy = waveMantis.getCenterY() + MathUtils.sin(angle) * dist;
                particles.emitSpark(
                        sx, sy,
                        (waveMantis.getCenterX() - sx) * 3.5f, (waveMantis.getCenterY() - sy) * 3.5f,
                        MathUtils.random(0.11f, 0.18f), 0.25f,
                        new Color(1.0f, 0.85f, 0.28f, 0.95f), Color.WHITE, true
                );
            } else if (st == WaveMantis.State.DASH_ATTACK) {
                for (int i = 0; i < 2; i++) {
                    particles.emitSpark(
                            waveMantis.getCenterX() + MathUtils.random(-0.5f, 0.5f),
                            waveMantis.getY() + MathUtils.random(0.2f, waveMantis.getHeight() - 0.2f),
                            MathUtils.random(-3.5f, 3.5f), MathUtils.random(0.5f, 2.5f),
                            MathUtils.random(0.13f, 0.22f), 0.24f,
                            new Color(1.0f, 0.48f, 0.18f, 0.95f), new Color(1.0f, 0.90f, 0.35f, 0f),
                            true
                    );
                }
            } else if (st == WaveMantis.State.DAZED) {
                float orbitAngle = (System.nanoTime() * 1e-9f) * 6.5f;
                float ox = waveMantis.getCenterX() + MathUtils.cos(orbitAngle) * 0.85f;
                float oy = waveMantis.getY() + waveMantis.getHeight() + 0.45f + MathUtils.sin(orbitAngle) * 0.18f;
                particles.emitSpark(
                        ox, oy,
                        MathUtils.random(-0.4f, 0.4f), MathUtils.random(0.4f, 1.0f),
                        MathUtils.random(0.10f, 0.16f), 0.26f,
                        new Color(1.0f, 0.94f, 0.38f, 0.95f), new Color(0.78f, 0.55f, 1.0f, 0f),
                        false
                );
            }

            for (WaveMantis.Shockwave sw : waveMantis.getShockwaves()) {
                if (!sw.active) continue;
                particles.emitSpark(
                        sw.x + sw.width * 0.5f, sw.y + 0.18f,
                        -Math.signum(sw.vx) * MathUtils.random(1.0f, 3.0f), MathUtils.random(1.2f, 3.4f),
                        MathUtils.random(0.10f, 0.17f), 0.25f,
                        new Color(0.32f, 0.96f, 0.88f, 0.95f), Color.WHITE, true
                );
            }
        }
    }

    private void checkStage1Collisions() {
        Rectangle playerCore = player.getCoreHitbox();
        boolean isSwinging = player.getStateMachine().getCurrentState() == player.getSwingState();
        Vector2 swingHitboxPos = isSwinging ? player.getSwingState().getHitboxOffset() : null;
        Rectangle swingRect = isSwinging
                ? new Rectangle(swingHitboxPos.x - 0.7f, swingHitboxPos.y - 0.7f, 1.4f, 1.4f)
                : null;

        for (LushCaveStage.SpikeHazard spike : stage.getSpikes()) {
            if (playerCore.overlaps(spike.bounds)) {
                cameraFollow.addTrauma(0.55f);
                float deathX = player.getMotor().getPosition().x;
                float deathY = player.getMotor().getPosition().y + player.getStats().normalColliderSize.y * 0.5f;
                LushCaveStage.Room room = stage.findRoomAt(deathX, deathY);
                float spawnX = (room != null) ? room.spawnX : -10.5f;
                float spawnY = (room != null) ? room.spawnY : 5.2f;
                emitSparkBurst(deathX, deathY, new Color(0.35f, 0.96f, 0.92f, 1f), Color.WHITE, 18);
                vfx.triggerDeathBurst(deathX, deathY, () -> {
                    resetRoomState(room);
                    handlingControlledRespawn = true;
                    player.respawnAt(spawnX, spawnY);
                    handlingControlledRespawn = false;
                });
                return;
            }
        }

        for (Stalactite s : stage.getStalactites()) {
            if (!s.isActive()) continue;
            Rectangle sBounds = s.getCoreHitbox();

            if (s.isFalling() && waveMantis.isAlive() && sBounds.overlaps(waveMantis.getCoreHitbox())) {
                if (waveMantis.onStalactiteHit()) {
                    vfx.triggerHitStop(0.12f);
                    cameraFollow.addTrauma(0.85f);
                    vfx.triggerImpactRing(waveMantis.getCenterX(), waveMantis.getCenterY(), Color.ORANGE, 3.8f, 0.32f);
                    emitShatterBurst(waveMantis.getCenterX(), waveMantis.getCenterY(), new Color(0.50f, 0.52f, 0.48f, 0.95f), 14);
                    emitSparkBurst(waveMantis.getCenterX(), waveMantis.getCenterY(), Color.ORANGE, Color.YELLOW, 18);
                }
                s.onGroundHit();
                continue;
            }

            if (swingRect != null && !player.getSwingState().hasHitThisSwing() && swingRect.overlaps(sBounds)) {
                if (!s.isTriggered()) {
                    s.trigger();
                } else if (s.isPogoable()) {
                    player.getSwingState().onSwingHit(true);
                }
            } else if (s.isFalling() && playerCore.overlaps(sBounds)) {
                s.onCollision(player);
                if (playerHurtCooldown <= 0f) {
                    onStage1PlayerHit(s.getX() + s.getWidth() * 0.5f);
                }
            }
        }

        if (waveMantis.isAlive() && waveMantis.getState() != WaveMantis.State.SLEEPING) {
            if (swingRect != null) {
                if (waveMantis.tryParry(swingRect)) {
                    player.getSwingState().onSwingHit(false);
                } else if (swingRect.overlaps(waveMantis.getCoreHitbox()) && waveMantis.onPlayerSwingHit()) {
                    vfx.triggerHitStop(0.045f);
                    cameraFollow.addTrauma(0.28f);
                    emitSparkBurst(waveMantis.getCenterX(), waveMantis.getCenterY(), Color.WHITE, new Color(0.75f, 0.55f, 1.0f, 0f), 10);
                    player.getSwingState().onSwingHit(false);
                }
            }

            if (playerHurtCooldown <= 0f) {
                for (WaveMantis.Shockwave sw : waveMantis.getShockwaves()) {
                    if (playerCore.overlaps(sw.getBounds())) {
                        onStage1PlayerHit(sw.x + sw.width * 0.5f);
                        break;
                    }
                }
                if (playerHurtCooldown <= 0f && waveMantis.getState() != WaveMantis.State.DAZED
                        && playerCore.overlaps(waveMantis.getCoreHitbox())) {
                    onStage1PlayerHit(waveMantis.getCenterX());
                }
            }
        }

        for (Rock r : stage.getBreakables()) {
            if (!r.isActive()) continue;
            Rectangle rBounds = r.getCoreHitbox();
            if (swingRect != null && !player.getSwingState().hasHitThisSwing() && swingRect.overlaps(rBounds)) {
                r.onCollision(player);
                vfx.triggerHitStop(0.03f);
                cameraFollow.addTrauma(0.2f);
            } else if (playerCore.overlaps(rBounds)) {
                r.onCollision(player);
            }
        }

        for (Item item : activeItems) {
            if (!item.isActive()) continue;
            if (playerCore.overlaps(item.getCoreHitbox())) {
                item.onCollision(player);
            }
        }
    }

    private void resetRoomState(LushCaveStage.Room room) {
        if (room == null) return;
        stage.resetRoomInteractables(room);

        Iterator<Map.Entry<Stalactite, Float>> timerIt = arenaStalactiteRespawnTimers.entrySet().iterator();
        while (timerIt.hasNext()) {
            Stalactite s = timerIt.next().getKey();
            if (s.getInitialX() >= room.minX && s.getInitialX() < room.maxX) {
                timerIt.remove();
            }
        }

        Iterator<Item> itemIt = activeItems.iterator();
        while (itemIt.hasNext()) {
            Item item = itemIt.next();
            if (item.getItemTypeEnum() != ItemType.MANTIS_CLAW
                    && item.getX() >= room.minX && item.getX() < room.maxX) {
                itemIt.remove();
            }
        }
    }

    private void onStage1PlayerHit(float sourceX) {
        playerHurtCooldown = 0.85f;
        player.takeDamage(1);
        vfx.triggerHitStop(0.07f);
        vfx.triggerScreenFlash(new Color(0.95f, 0.2f, 0.25f, 1.0f), 0.35f, 0.2f);
        cameraFollow.addTrauma(0.55f);

        float px = player.getMotor().getPosition().x;
        float py = player.getMotor().getPosition().y + player.getStats().normalColliderSize.y * 0.5f;
        emitSparkBurst(px, py, new Color(1.0f, 0.32f, 0.32f, 1f), Color.WHITE, 14);

        float pushDir = (px < sourceX) ? -1.0f : 1.0f;
        player.getVelocity().set(pushDir * 9.0f, 7.5f);

        if (player.getHp() <= 0) {
            cameraFollow.addTrauma(0.85f);
            emitSparkBurst(px, py, new Color(1.0f, 0.38f, 0.42f, 1f), new Color(0.35f, 0.96f, 0.92f, 0f), 26);
            LushCaveStage.Room currentRoom = stage.findRoomAt(px, py);
            boolean inBossArena = stage.isArenaLocked()
                    || (currentRoom != null && currentRoom.minX >= LushCaveStage.ARENA_MIN_X);
            if (inBossArena) {
                showBanner("DEFEATED", "RETRYING WAVE MANTIS ARENA", 1.15f);
                vfx.triggerDeathBurst(px, py, 0.85f, this::executeArenaRetry);
            } else {
                LushCaveStage.Room respawnRoom = (currentRoom != null) ? currentRoom : stage.getRooms().get(0);
                showBanner("DEFEATED", "RESPAWNING IN " + respawnRoom.name.toUpperCase(), 1.15f);
                vfx.triggerDeathBurst(px, py, 0.85f, () -> executeRoomHealthRespawn(respawnRoom));
            }
        }
    }

    private void executeRoomHealthRespawn(LushCaveStage.Room room) {
        LushCaveStage.Room targetRoom = (room != null) ? room : stage.getRooms().get(0);
        resetRoomState(targetRoom);
        player.resetHealth();
        playerHurtCooldown = 0f;
        handlingControlledRespawn = true;
        player.respawnAt(targetRoom.spawnX, targetRoom.spawnY);
        handlingControlledRespawn = false;
        if (targetRoom != cameraFollow.getCurrentRoom()) {
            cameraFollow.setInitialRoom(targetRoom);
        } else {
            cameraFollow.snapToTarget();
        }
    }

    private void executeArenaRetry() {
        LushCaveStage.Room arenaRoom = stage.findRoomAt(LushCaveStage.ARENA_TRIGGER_X, 1.0f);
        resetRoomState(arenaRoom);
        if (waveMantis.isAlive() || waveMantis.getState() != WaveMantis.State.DEFEATED) {
            waveMantis.reset();
            stage.resetArena();
            player.getMotor().setSolids(stage.getBlocks());
        }
        player.resetHealth();
        playerHurtCooldown = 0f;
        handlingControlledRespawn = true;
        player.respawnAt(arenaRoom.spawnX, arenaRoom.spawnY);
        handlingControlledRespawn = false;
        cameraFollow.setInitialRoom(arenaRoom);
    }

    // ------------------------------------------------------------------ //
    //  Stage 2 Simulation & Collisions (BoxRoom + FakeDragon)
    // ------------------------------------------------------------------ //

    private void stepStage2Simulation(float dt) {
        // Boss combat is halted while the player death state is playing out
        if (bossSession.isPlayerDead()) {
            return;
        }

        float px = player.getMotor().getPosition().x;
        float py = player.getMotor().getPosition().y + player.getStats().normalColliderSize.y * 0.5f;
        updateGrappleNetwork(stage2GrapplePoints, dt, px, py);

        for (Stalactite s : stage2Stalactites) {
            if (!s.isActive()) continue;
            if (s instanceof RegeneratingStalactite rs) {
                rs.checkProximityTrigger(px, py);
            } else if (!s.isTriggered() && Math.abs(px - (s.getX() + s.getWidth() * 0.5f)) < 1.5f && py < s.getY()) {
                s.trigger();
            }
            s.update(dt);
        }

        for (Rock r : stage2Breakables) {
            if (r.isActive()) {
                r.update(dt);
            } else if (r instanceof Barrels barrel) {
                if (!barrel.hasDetonated()) {
                    barrel.detonate(fakeDragon, bulletManager);
                } else if (barrel.tickRespawn(dt)) {
                    Vector2 spawnPos = boxRoom.findValidBarrelSpawn(player, stage2SpikeHazards, stage2Breakables);
                    barrel.respawnAt(spawnPos.x, spawnPos.y);
                }
            }
        }

        for (Item item : activeItems) {
            if (item.isActive()) {
                item.update(dt);
            }
        }

        for (LavaHazard lava : stage2LavaHazards) {
            if (lava.isActive()) {
                lava.update(dt);
            }
        }

        player.stepPhysics(dt);
        tryActivateShockwaveUltimate();

        for (PlayerBomb dropped : player.drainDroppedBombs()) {
            dropped.setSolids(boxRoom.getBlocks());
            playerBombs.add(dropped);
        }

        for (int i = playerBombs.size() - 1; i >= 0; i--) {
            PlayerBomb bomb = playerBombs.get(i);
            bomb.update(dt);
            if (bomb.isReadyToDetonate()) {
                bomb.detonate(fakeDragon, stage2Breakables, bulletManager);
            }
            if (!bomb.isActive() || bomb.hasDetonated()) {
                playerBombs.remove(i);
            }
        }

        if (fakeDragon != null && fakeDragon.isActive()) {
            fakeDragon.updateBoss(dt, player, bulletManager);
            bossSession.recordStage(fakeDragon.getCurrentStage());
            syncShieldPillars();
        }
        bulletManager.update(dt);

        checkStage2Collisions();

        // Checkpoint tracking (stage may also advance from this frame's damage) & player death
        if (fakeDragon != null) {
            bossSession.recordStage(fakeDragon.getCurrentStage());
        }
        if (!player.isAlive() && bossSession.getState() == BossArenaSession.State.FIGHTING) {
            handleBossPlayerDeath();
        }
    }

    private void checkStage2Collisions() {
        Rectangle playerCore = player.getCoreHitbox();
        boolean isSwinging = player.getStateMachine().getCurrentState() == player.getSwingState();
        Vector2 swingHitboxPos = isSwinging ? player.getSwingState().getHitboxOffset() : null;
        Rectangle swingRect = isSwinging ? new Rectangle(swingHitboxPos.x - 0.5f, swingHitboxPos.y - 0.5f, 1.0f, 1.0f) : null;

        for (Stalactite s : stage2Stalactites) {
            if (!s.isActive()) continue;
            if (s instanceof RegeneratingStalactite rs && rs.getState() != RegeneratingStalactite.State.FALLING) {
                continue;
            }
            Rectangle sBounds = s.getCoreHitbox();
            boolean stalactiteConsumed = false;

            if (swingRect != null && !player.getSwingState().hasHitThisSwing() && swingRect.overlaps(sBounds)) {
                if (s.isPogoable()) {
                    player.getSwingState().onSwingHit(true);
                }
            } else if (playerCore.overlaps(sBounds)) {
                s.onCollision(player);
                stalactiteConsumed = true;
            } else if (fakeDragon != null && fakeDragon.isActive() && fakeDragon.isAlive()) {
                for (Rectangle box : fakeDragon.getActiveHitboxes()) {
                    if (sBounds.overlaps(box)) {
                        s.onCollision(fakeDragon);
                        stalactiteConsumed = true;
                        break;
                    }
                }
            }

            if (!stalactiteConsumed) {
                for (Rock r : stage2Breakables) {
                    if (r.isActive() && r instanceof Barrels && sBounds.overlaps(r.getCoreHitbox())) {
                        s.onCollision(r);
                        break;
                    }
                }
            }
        }

        for (Rock r : stage2Breakables) {
            if (!r.isActive()) continue;
            Rectangle rBounds = r.getCoreHitbox();
            if (swingRect != null && !player.getSwingState().hasHitThisSwing() && swingRect.overlaps(rBounds)) {
                r.onCollision(player);
                if (!r.isActive() && fakeDragon != null && !(r instanceof ShieldPillar)) {
                    fakeDragon.accelerateStage3Phase(0.75f);
                }
            } else if (!(r instanceof ShieldPillar) && fakeDragon != null && fakeDragon.isActive() && fakeDragon.isAlive()) {
                for (Rectangle box : fakeDragon.getActiveHitboxes()) {
                    if (rBounds.overlaps(box)) {
                        r.onCollision(fakeDragon);
                        break;
                    }
                }
            }
        }

        for (Item item : activeItems) {
            if (!item.isActive()) continue;
            if (playerCore.overlaps(item.getCoreHitbox())) {
                item.onCollision(player);
            }
        }

        if (fakeDragon != null && fakeDragon.isActive() && fakeDragon.isAlive()) {
            for (HomingOrb orb : fakeDragon.getHomingOrbs()) {
                if (!orb.isActive()) continue;
                if (swingRect != null && !player.getSwingState().hasHitThisSwing() && swingRect.overlaps(orb.getCoreHitbox())) {
                    orb.takeDamage(1);
                    player.getSwingState().onSwingHit(true);
                    break;
                }
            }
        }

        if (fakeDragon != null && fakeDragon.isActive() && fakeDragon.isAlive()) {
            List<Rectangle> bossBoxes = fakeDragon.getActiveHitboxes();
            boolean swingConnected = false;
            if (swingRect != null && player.getSwingState().canHitEnemy(fakeDragon)) {
                for (Rectangle box : bossBoxes) {
                    if (swingRect.overlaps(box)) {
                        float hitX = box.x + box.width * 0.5f;
                        float hitY = box.y + box.height * 0.5f;
                        Vector2 swingDir = player.getSwingState().getSwingVector();
                        fakeDragon.takeDamage(15, FakeDragon.DamageSource.MELEE_SWING, hitX, hitY, swingDir.x, swingDir.y);
                        player.getSwingState().registerEnemyHit(fakeDragon, true);
                        swingConnected = true;
                        break;
                    }
                }
            }
            if (!swingConnected) {
                for (Rectangle box : bossBoxes) {
                    if (playerCore.overlaps(box)) {
                        fakeDragon.onCollision(player);
                        break;
                    }
                }
            }
        }

        for (Stalactite s : stage2Stalactites) {
            if (!s.isActive() || !(s instanceof CrystalStalactite crystal)) continue;
            if (swingRect != null && !player.getSwingState().hasHitThisSwing() && swingRect.overlaps(crystal.getCoreHitbox())) {
                crystal.trigger();
                player.getSwingState().onSwingHit(crystal.isPogoable());
                break;
            }
        }

        for (SpikeHazard spike : stage2SpikeHazards) {
            if (!spike.isActive()) continue;
            Rectangle spikeBox = spike.getCoreHitbox();
            if (swingRect != null && !player.getSwingState().hasHitThisSwing() && swingRect.overlaps(spikeBox)) {
                player.getSwingState().onSwingHit(spike.isPogoable());
                break;
            }
            if (spike.overlaps(player)) {
                spike.applyTo(player);
                break;
            }
        }

        for (LavaHazard lava : stage2LavaHazards) {
            if (lava.isActive() && lava.overlaps(player)) {
                lava.applyTo(player);
                return;
            }
        }

        for (int i = playerBombs.size() - 1; i >= 0; i--) {
            PlayerBomb bomb = playerBombs.get(i);
            if (!bomb.isActive() || bomb.hasDetonated()) continue;
            if (fakeDragon != null && fakeDragon.isActive() && fakeDragon.isAlive()) {
                Rectangle bombBox = bomb.getCoreHitbox();
                for (Rectangle box : fakeDragon.getActiveHitboxes()) {
                    if (bombBox.overlaps(box)) {
                        bomb.onCollision(fakeDragon);
                        bomb.detonate(fakeDragon, stage2Breakables, bulletManager);
                        playerBombs.remove(i);
                        break;
                    }
                }
            }
        }

        List<Bullet> bullets = bulletManager.getActiveBullets();
        for (int i = bullets.size() - 1; i >= 0; i--) {
            Bullet b = bullets.get(i);
            if (b.isDestroyed()) continue;
            Rectangle bBox = b.getCoreHitbox();

            boolean reflected = false;
            if (!b.getIsPlayerBullet()) {
                for (Stalactite s : stage2Stalactites) {
                    if (s.isActive() && s instanceof CrystalStalactite crystal && bBox.overlaps(crystal.getCoreHitbox())) {
                        crystal.onCollision(b);
                        reflected = true;
                        break;
                    }
                }
            }
            if (reflected) continue;

            if (!b.getIsPlayerBullet() && playerCore.overlaps(bBox)) {
                b.onCollision(player);
            } else if (b.getIsPlayerBullet()) {
                boolean hitTarget = false;
                for (Rock r : stage2Breakables) {
                    if (r.isActive() && r instanceof Barrels barrel && bBox.overlaps(barrel.getCoreHitbox())) {
                        barrel.takeHit(b.getDamage());
                        b.destroy();
                        hitTarget = true;
                        break;
                    }
                }
                if (hitTarget) continue;

                if (fakeDragon != null && fakeDragon.isActive() && fakeDragon.isAlive()) {
                    for (HomingOrb orb : fakeDragon.getHomingOrbs()) {
                        if (orb.isActive() && bBox.overlaps(orb.getCoreHitbox())) {
                            orb.takeDamage(b.getDamage());
                            b.destroy();
                            hitTarget = true;
                            break;
                        }
                    }
                    if (hitTarget) continue;

                    for (ShieldPillar pillar : fakeDragon.getShieldPillars()) {
                        if (pillar.isActive() && bBox.overlaps(pillar.getCoreHitbox())) {
                            pillar.takeHit(b.getDamage());
                            b.destroy();
                            hitTarget = true;
                            break;
                        }
                    }
                    if (hitTarget) continue;

                    for (Rectangle box : fakeDragon.getActiveHitboxes()) {
                        if (bBox.overlaps(box)) {
                            float hitX = b.getX() + b.getWidth() * 0.5f;
                            float hitY = b.getY() + b.getHeight() * 0.5f;
                            fakeDragon.takeDamage(b.getDamage(), FakeDragon.DamageSource.PROJECTILE, hitX, hitY, b.getVx(), b.getVy());
                            b.destroy();
                            break;
                        }
                    }
                }
            }
        }
    }

    private void tryActivateShockwaveUltimate() {
        boolean unlocked = inStage2 || GameSettings.getInstance().hasShockwaveUltimate();
        if (!player.getInput().consumeUltimatePressed()) {
            return;
        }
        if (!player.tryTriggerShockwaveUltimate(unlocked)) {
            return;
        }

        float px = player.getMotor().getPosition().x;
        float py = player.getMotor().getPosition().y + player.getStats().normalColliderSize.y * 0.5f;
        float tx = px;
        float ty = py;
        boolean hasTarget = false;

        if (inStage2 && fakeDragon != null && fakeDragon.isActive() && fakeDragon.isAlive()) {
            if (fakeDragon.isShieldActive()) {
                float bestDist = Float.MAX_VALUE;
                for (ShieldPillar pillar : fakeDragon.getShieldPillars()) {
                    if (!pillar.isActive()) continue;
                    float cx = pillar.getCenterX();
                    float cy = pillar.getCenterY();
                    float dSq = (cx - px) * (cx - px) + (cy - py) * (cy - py);
                    if (dSq < bestDist) {
                        bestDist = dSq;
                        tx = cx;
                        ty = cy;
                        hasTarget = true;
                    }
                }
            }
            if (!hasTarget) {
                if (fakeDragon.getCurrentStage() == FakeDragon.Stage.STAGE_3_BULLET_HELL_CORE) {
                    Rectangle core = fakeDragon.getCoreHitbox();
                    tx = core.x + core.width * 0.5f;
                    ty = core.y + core.height * 0.5f;
                } else {
                    tx = fakeDragon.getHeadCenterX();
                    ty = fakeDragon.getHeadCenterY();
                }
                hasTarget = true;
            }
        } else if (inStage2 && fakeDragon != null) {
            float bestDist = Float.MAX_VALUE;
            for (HomingOrb orb : fakeDragon.getHomingOrbs()) {
                if (!orb.isActive()) continue;
                float dSq = (orb.getCenterX() - px) * (orb.getCenterX() - px) + (orb.getCenterY() - py) * (orb.getCenterY() - py);
                if (dSq < bestDist) {
                    bestDist = dSq;
                    tx = orb.getCenterX();
                    ty = orb.getCenterY();
                    hasTarget = true;
                }
            }
        } else if (!inStage2 && waveMantis != null && waveMantis.isAlive() && waveMantis.getState() != WaveMantis.State.SLEEPING) {
            tx = waveMantis.getCenterX();
            ty = waveMantis.getCenterY();
            hasTarget = true;
        }

        Rectangle bounds = (inStage2 && boxRoom != null) ? boxRoom.getArenaBounds() : null;
        int converted = (bulletManager != null)
            ? bulletManager.applyShockwaveConversion(px, py, PlayerController.SHOCKWAVE_ULTIMATE_RADIUS, tx, ty, hasTarget, bounds)
            : 0;
        GameEventBus.getInstance().publish(
            GameEventBus.GameEvent.PLAYER_SHOCKWAVE_ULTIMATE,
            new EffectManager.ShockwaveUltimatePayload(px, py, PlayerController.SHOCKWAVE_ULTIMATE_RADIUS, converted)
        );
    }

    private void renderFakeDragonAndProjectiles() {
        if (fakeDragon != null && fakeDragon.isActive()) {
            fakeDragon.render(batch, blockTexture);
        }

        for (Bullet b : bulletManager.getActiveBullets()) {
            if (b.isDestroyed()) continue;
            float bw = b.getWidth() * b.getScale();
            float bh = b.getHeight() * b.getScale();
            float bx = b.getX() + (b.getWidth() - bw) * 0.5f;
            float by = b.getY() + (b.getHeight() - bh) * 0.5f;
            if (b.getBehavior() instanceof BubbleBullet) {
                float wobble = 1.0f + 0.14f * MathUtils.sin(b.getStateTime() * 10.0f);
                float w = bw * wobble;
                float h = bh * (2.0f - wobble);
                batch.setColor(0.45f, 0.88f, 1.0f, 0.85f);
                batch.draw(blockTexture, bx + (bw - w) * 0.5f, by + (bh - h) * 0.5f, w, h);
            } else if (b.isConvertedByUltimate()) {
                // Converted shockwave bullets radiate cyan/gold energy with a crisp streak trail
                batch.setColor(0.28f, 0.96f, 1.0f, 0.42f);
                batch.draw(
                    blockTexture,
                    bx - bw * 0.35f,
                    by - bh * 0.35f,
                    bw * 1.70f,
                    bh * 1.70f
                );
                batch.setColor(0.32f, 0.96f, 1.0f, 0.55f);
                batch.draw(
                    blockTexture,
                    bx - b.getVx() * 0.025f,
                    by - b.getVy() * 0.025f,
                    bw * 0.9f,
                    bh * 0.9f
                );
                batch.setColor(1.0f, 0.95f, 0.56f, 1.0f);
                batch.draw(blockTexture, bx, by, bw, bh);
            } else {
                Color base = b.getIsPlayerBullet()
                    ? Color.CYAN
                    : (b.getBulletType() == BulletType.TRACKING ? new Color(0.94f, 0.34f, 1.0f, 1.0f) : Color.ORANGE);
                batch.setColor(base.r, base.g, base.b, 0.42f);
                batch.draw(
                    blockTexture,
                    bx - b.getVx() * 0.025f,
                    by - b.getVy() * 0.025f,
                    bw * 0.8f,
                    bh * 0.8f
                );
                batch.setColor(base);
                batch.draw(blockTexture, bx, by, bw, bh);
            }
        }
    }

    private void populateStage2ArenaEntities() {
        stage2GrapplePoints.clear();
        stage2GrapplePoints.addAll(boxRoom.createGrappleNetwork());

        stage2Stalactites.clear();
        float[] stalactiteLaneXs = {-28.0f, 0.0f, 28.0f};
        float stalactiteY = BoxRoom.ARENA_HEIGHT - 1.6f;
        for (float sx : stalactiteLaneXs) {
            RegeneratingStalactite rs = new RegeneratingStalactite(sx, stalactiteY);
            rs.configureRandomization(1.6f, 0.35f, 1.0f, 4.5f, 8.5f, 2.0f);
            rs.setSolids(boxRoom.getBlocks());
            stage2Stalactites.add(rs);
        }
        stage2Stalactites.addAll(boxRoom.createCrystalStalactites());

        stage2Breakables.clear();
        List<Barrels> generatedBarrels = boxRoom.createBarrels();
        stage2Breakables.addAll(generatedBarrels);
        stage2Breakables.addAll(boxRoom.createSupportRocks());

        stage2SpikeHazards.clear();
        stage2SpikeHazards.addAll(boxRoom.createSpikeHazards(generatedBarrels, stage2GrapplePoints));
        stage2LavaHazards.clear();

        playerBombs.clear();
        activeItems.clear();
    }

    private void updateGrappleNetwork(List<GrapplePoint> grapples, float dt, float px, float py) {
        GrapplePoint activeTarget = player.getGrappleState().getActiveTarget();
        GrapplePoint bestCandidate = null;
        float bestDistSq = Float.MAX_VALUE;

        for (GrapplePoint gp : grapples) {
            gp.update(dt);
            gp.checkPlayerRange(px, py);
            gp.setTargeted(false);

            if (gp.canGrapple()) {
                float distSq = gp.distanceSquaredTo(px, py);
                if (distSq < bestDistSq) {
                    bestDistSq = distSq;
                    bestCandidate = gp;
                }
            }
        }

        if (activeTarget != null && activeTarget.getState() == GrapplePoint.GrappleState.ACTIVE) {
            activeTarget.setTargeted(true);
            player.setNearbyGrapplePoint(activeTarget);
        } else if (bestCandidate != null) {
            bestCandidate.setTargeted(true);
            player.setNearbyGrapplePoint(bestCandidate);
        } else {
            player.setNearbyGrapplePoint(null);
        }
    }

    public void resetInteractables() {
        if (!inStage2 || boxRoom == null) return;
        boxRoom.regenerateLayout();
        player.getMotor().setSolids(boxRoom.getBlocks());
        populateStage2ArenaEntities();
        if (fakeDragon != null) {
            fakeDragon.setArenaStalactites(stage2Stalactites);
            fakeDragon.setArenaSolids(boxRoom.getBlocks());
            fakeDragon.rebuildShieldPillars();
            syncShieldPillars();
        }
    }

    private void emitSparkBurst(float x, float y, Color startCol, Color endCol, int count) {
        if (particles == null) return;
        for (int i = 0; i < count; i++) {
            float angle = MathUtils.random(0f, MathUtils.PI2);
            float spd = MathUtils.random(3.2f, 10.5f);
            particles.emitSpark(
                    x, y,
                    MathUtils.cos(angle) * spd, MathUtils.sin(angle) * spd,
                    MathUtils.random(0.11f, 0.21f),
                    MathUtils.random(0.22f, 0.42f),
                    startCol, endCol, i % 2 == 0
            );
        }
    }

    private void emitShatterBurst(float x, float y, Color chunkColor, int count) {
        if (particles == null) return;
        for (int i = 0; i < count; i++) {
            float angle = MathUtils.random(0.15f, MathUtils.PI - 0.15f);
            float spd = MathUtils.random(2.8f, 8.5f);
            particles.emitDebris(
                    x + MathUtils.random(-0.25f, 0.25f),
                    y + MathUtils.random(-0.20f, 0.20f),
                    MathUtils.cos(angle) * spd, MathUtils.sin(angle) * spd,
                    MathUtils.random(0.12f, 0.24f),
                    MathUtils.random(0.32f, 0.62f),
                    chunkColor
            );
        }
    }

    @Override
    public void resize(int width, int height) {
        if (width <= 0 || height <= 0) {
            return;
        }
        viewport.update(width, height);
        if (cameraFollow != null && inStage2 && boxRoom != null) {
            cameraFollow.updateWorldBounds(boxRoom.getOuterBounds(), viewport);
        }
    }

    @Override
    public void dispose() {
        batch.dispose();
        vfx.dispose();
        atmosphere.dispose();
        hintRenderer.dispose();
        if (menuRenderer != null) {
            menuRenderer.dispose();
        }
        AssetManager.getInstance().dispose();
        ProceduralTextures.dispose();
    }
}
