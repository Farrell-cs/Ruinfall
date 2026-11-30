package com.Ruinfall.frontend;

import com.Ruinfall.frontend.objects.GameObject;
import com.Ruinfall.frontend.objects.Interactables.*;
import com.Ruinfall.frontend.objects.bullets.Bullet;
import com.Ruinfall.frontend.objects.enemies.FakeDragon;
import com.Ruinfall.frontend.objects.enemies.HomingOrb;
import com.Ruinfall.frontend.objects.hazards.SpikeHazard;
import com.Ruinfall.frontend.objects.items.Item;
import com.Ruinfall.frontend.objects.items.ItemType;
import com.Ruinfall.frontend.objects.patterns.projectile.BubbleBullet;
import com.Ruinfall.frontend.systems.BulletManager;
import com.Ruinfall.frontend.systems.EntityFactory;
import com.Ruinfall.frontend.systems.GameEventBus;
import com.Ruinfall.frontend.systems.StalactiteFactory;
import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.Ruinfall.frontend.visuals.CameraFollow;
import com.Ruinfall.frontend.visuals.EffectManager;
import com.Ruinfall.frontend.visuals.GameHUD;
import com.Ruinfall.frontend.visuals.PlayerVisuals;
import com.Ruinfall.frontend.visuals.ProceduralTextures;
import com.Ruinfall.frontend.world.BoxRoom;

import java.util.ArrayList;
import java.util.List;

public class Main extends ApplicationAdapter {
    private static final float FIXED_DT = 1.0f / 60.0f;

    private SpriteBatch batch;
    private Texture blockTexture;

    private OrthographicCamera camera;
    private Viewport viewport;

    private PlayerController player;
    private PlayerVisuals visuals;
    private CameraFollow cameraFollow;
    private GameHUD gameHUD;
    private BoxRoom boxRoom;
    private final List<GrapplePoint> grapplePoints = new ArrayList<>();
    private BulletManager bulletManager;
    private FakeDragon fakeDragon;

    private final List<Stalactite> stalactites = new ArrayList<>();
    private final List<Rock> breakables = new ArrayList<>();
    private final List<SpikeHazard> spikeHazards = new ArrayList<>();
    private final List<PlayerBomb> playerBombs = new ArrayList<>();
    private final List<Item> activeItems = new ArrayList<>();

    private float accumulator;

    @Override
    public void create() {
        batch = new SpriteBatch();
        blockTexture = ProceduralTextures.getBlockTexture();

        camera = new OrthographicCamera();
        viewport = new ExtendViewport(30.0f, 17.5f, camera);

        boxRoom = new BoxRoom();
        player = new PlayerController();
        player.respawn();
        bulletManager = new BulletManager();
        fakeDragon = EntityFactory.createFakeDragon(-34.0f, 16.0f, "Eocaecilia", 300, boxRoom.getArenaBounds());

        populateArenaEntities();
        fakeDragon.setArenaStalactites(stalactites);
        fakeDragon.setArenaSolids(boxRoom.getBlocks());

        // Subscribe to GameEventBus to receive dropped items
        GameEventBus.getInstance().subscribe(GameEventBus.GameEvent.ROCK_SHATTERED, (event, payload) -> {
            if (payload instanceof Item item) activeItems.add(item);
        });
        GameEventBus.getInstance().subscribe(GameEventBus.GameEvent.CRYSTAL_SHATTERED, (event, payload) -> {
            if (payload instanceof Item item) activeItems.add(item);
        });
        GameEventBus.getInstance().subscribe(GameEventBus.GameEvent.ROCK_BROKEN, (event, payload) -> {
            if (payload instanceof Rock rock) activeItems.addAll(rock.getDrops());
        });
        GameEventBus.getInstance().subscribe(GameEventBus.GameEvent.BARREL_EXPLODED, (event, payload) -> {
            if (payload instanceof Barrels.BarrelExplosionPayload p) activeItems.addAll(p.items);
        });

        player.getMotor().setSolids(boxRoom.getBlocks());

        visuals = new PlayerVisuals(player);
        cameraFollow = new CameraFollow(camera, player);
        cameraFollow.setWorldBounds(boxRoom.getOuterBounds(), viewport);
        gameHUD = new GameHUD();

        player.setEventListener(new PlayerController.PlayerEventListener() {
            @Override
            public void onJumped(PlayerController.JumpKind kind) {
                visuals.onJumped(kind);
            }

            @Override
            public void onDashed(Vector2 dir) {
                visuals.onDashed(dir);
                cameraFollow.triggerShake(dir);
            }

            @Override
            public void onLanded(float impactSpeed) {
                visuals.onLanded(impactSpeed);
            }

            @Override
            public void onRespawned() {
                visuals.onRespawned();
                cameraFollow.snapToTarget();
                resetInteractables();
            }
        });
    }

    @Override
    public void render() {
        float dt = Gdx.graphics.getDeltaTime();
        player.updateInput();

        float effectiveDt = EffectManager.getInstance().getHitstop().computeEffectiveDt(dt);

        // 2. Single merged fixed-timestep loop
        accumulator += Math.min(effectiveDt, 0.25f);
        while (accumulator >= FIXED_DT) {
            // Update grapple network & select closest in-range anchor
            float px = player.getMotor().getPosition().x;
            float py = player.getMotor().getPosition().y + player.getStats().normalColliderSize.y * 0.5f;
            updateGrappleNetwork(FIXED_DT, px, py);

            // Update stalactites & check player proximity for trigger
            for (Stalactite s : stalactites) {
                if (!s.isActive()) continue;
                if (s instanceof RegeneratingStalactite rs) {
                    rs.checkProximityTrigger(px, py);
                } else if (!s.isTriggered() && Math.abs(px - (s.getX() + s.getWidth() * 0.5f)) < 1.5f && py < s.getY()) {
                    s.trigger();
                }
                s.update(FIXED_DT);
            }

            // Update breakables (rocks, barrels), trigger pending barrel detonations & random barrel respawns
            for (Rock r : breakables) {
                if (r.isActive()) {
                    r.update(FIXED_DT);
                } else if (r instanceof Barrels barrel) {
                    if (!barrel.hasDetonated()) {
                        barrel.detonate(fakeDragon, bulletManager);
                    } else if (barrel.tickRespawn(FIXED_DT)) {
                        Vector2 spawnPos = boxRoom.findValidBarrelSpawn(player, spikeHazards, breakables);
                        barrel.respawnAt(spawnPos.x, spawnPos.y);
                    }
                }
            }

            // Update items
            for (Item item : activeItems) {
                if (item.isActive()) {
                    item.update(FIXED_DT);
                }
            }

            player.stepPhysics(FIXED_DT);

            // Collect newly dropped player bombs and bind arena solids
            for (PlayerBomb dropped : player.drainDroppedBombs()) {
                dropped.setSolids(boxRoom.getBlocks());
                playerBombs.add(dropped);
            }

            // Update active player bombs & detonate when fuse expires
            for (int i = playerBombs.size() - 1; i >= 0; i--) {
                PlayerBomb bomb = playerBombs.get(i);
                bomb.update(FIXED_DT);
                if (bomb.isReadyToDetonate()) {
                    bomb.detonate(fakeDragon, breakables, bulletManager);
                }
                if (!bomb.isActive() || bomb.hasDetonated()) {
                    playerBombs.remove(i);
                }
            }

            if (fakeDragon != null && fakeDragon.isActive()) {
                fakeDragon.updateBoss(FIXED_DT, player, bulletManager);
            }
            bulletManager.update(FIXED_DT);

            // Collisions
            checkCollisions();

            accumulator -= FIXED_DT;
        }

        visuals.update(dt);
        EffectManager.getInstance().update(dt);
        if (fakeDragon != null && fakeDragon.isDying()) {
            cameraFollow.focusOnPoint(fakeDragon.getHeadCenterX(), fakeDragon.getHeadCenterY(), 0.78f);
        } else if (cameraFollow.isFocusOverrideActive()) {
            cameraFollow.clearFocus();
        }
        cameraFollow.update(dt);

        ScreenUtils.clear(0.08f, 0.10f, 0.16f, 1.0f);

        viewport.apply();
        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        boxRoom.render(batch, blockTexture);
        float playerCenterX = player.getMotor().getPosition().x;
        float playerCenterY = player.getMotor().getPosition().y + player.getStats().normalColliderSize.y * 0.5f;
        for (GrapplePoint gp : grapplePoints) {
            gp.render(batch, blockTexture);
        }
        for (GrapplePoint gp : grapplePoints) {
            gp.renderTether(batch, blockTexture, playerCenterX, playerCenterY);
        }

        // Render stalactites (with grow-down scale during REGENERATING)
        for (Stalactite s : stalactites) {
            if (!s.isActive()) continue;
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

        // Render breakables (rock, barrel)
        for (Rock r : breakables) {
            if (r.isActive()) {
                if (r instanceof Barrels barrel) {
                    barrel.render(batch, blockTexture);
                } else {
                    batch.setColor(r.getColor() != null ? r.getColor() : Color.DARK_GRAY);
                    batch.draw(blockTexture, r.getX(), r.getY(), r.getWidth(), r.getHeight());
                }
            }
        }

        // Render floor & platform spike hazards
        for (SpikeHazard spike : spikeHazards) {
            if (spike.isActive()) {
                spike.render(batch, blockTexture);
            }
        }

        // Render player-dropped bombs
        for (PlayerBomb bomb : playerBombs) {
            if (bomb.isActive()) {
                bomb.render(batch, blockTexture);
            }
        }

        // Render items
        for (Item item : activeItems) {
            if (item.isActive()) {
                batch.setColor(item.getColor() != null ? item.getColor() : Color.YELLOW);
                batch.draw(blockTexture, item.getX(), item.getY(), item.getWidth(), item.getHeight());
            }
        }

        renderWormBossAndProjectiles();
        batch.setColor(Color.WHITE);

        visuals.render(batch, blockTexture);
        EffectManager.getInstance().render(
            batch,
            ProceduralTextures.getWhitePixel(),
            camera.position.x,
            camera.position.y,
            viewport.getWorldWidth(),
            viewport.getWorldHeight()
        );
        gameHUD.render(batch, blockTexture, camera, viewport, player, fakeDragon);
        batch.end();
    }

    private void checkCollisions() {
        Rectangle playerCore = player.getCoreHitbox();
        boolean isSwinging = player.getStateMachine().getCurrentState() == player.getSwingState();
        Vector2 swingHitboxPos = isSwinging ? player.getSwingState().getHitboxOffset() : null;
        Rectangle swingRect = isSwinging ? new Rectangle(swingHitboxPos.x - 0.5f, swingHitboxPos.y - 0.5f, 1.0f, 1.0f) : null;

        // Player, Boss & Barrels vs Stalactites
        for (Stalactite s : stalactites) {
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
                for (Rock r : breakables) {
                    if (r.isActive() && r instanceof Barrels && sBounds.overlaps(r.getCoreHitbox())) {
                        s.onCollision(r);
                        break;
                    }
                }
            }
        }

        // Player & Boss vs Breakables (Rock, Barrel)
        for (Rock r : breakables) {
            if (!r.isActive()) continue;
            Rectangle rBounds = r.getCoreHitbox();
            if (swingRect != null && !player.getSwingState().hasHitThisSwing() && swingRect.overlaps(rBounds)) {
                r.onCollision(player);
                if (!r.isActive() && fakeDragon != null) {
                    fakeDragon.accelerateStage3Phase(0.75f);
                }
            } else if (fakeDragon != null && fakeDragon.isActive() && fakeDragon.isAlive()) {
                for (Rectangle box : fakeDragon.getActiveHitboxes()) {
                    if (rBounds.overlaps(box)) {
                        r.onCollision(fakeDragon);
                        break;
                    }
                }
            }
        }

        // Player vs Items
        for (Item item : activeItems) {
            if (!item.isActive()) continue;
            if (playerCore.overlaps(item.getCoreHitbox())) {
                item.onCollision(player);
            }
        }

        // Player & Swing vs Stage 2 HomingOrb spheres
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

        // Player & Swing vs FakeDragon (per-swing enemy tracking + unified multi-segment hurtbox)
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

        // Player & Swing vs CrystalStalactites (knock down or pogo) and Floor/Platform Spike Hazards
        for (Stalactite s : stalactites) {
            if (!s.isActive() || !(s instanceof CrystalStalactite crystal)) continue;
            if (swingRect != null && !player.getSwingState().hasHitThisSwing() && swingRect.overlaps(crystal.getCoreHitbox())) {
                crystal.trigger();
                player.getSwingState().onSwingHit(crystal.isPogoable());
                break;
            }
        }

        // Player vs Floor & Platform Spike Hazards (FakeDragon passes through unaffected; downward slash pogos!)
        for (SpikeHazard spike : spikeHazards) {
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

        // PlayerBombs vs FakeDragon (direct contact triggers immediate detonation)
        for (int i = playerBombs.size() - 1; i >= 0; i--) {
            PlayerBomb bomb = playerBombs.get(i);
            if (!bomb.isActive() || bomb.hasDetonated()) continue;
            if (fakeDragon != null && fakeDragon.isActive() && fakeDragon.isAlive()) {
                Rectangle bombBox = bomb.getCoreHitbox();
                for (Rectangle box : fakeDragon.getActiveHitboxes()) {
                    if (bombBox.overlaps(box)) {
                        bomb.onCollision(fakeDragon);
                        bomb.detonate(fakeDragon, breakables, bulletManager);
                        playerBombs.remove(i);
                        break;
                    }
                }
            }
        }

        // Projectiles vs Player, CrystalStalactites & FakeDragon
        List<Bullet> bullets = bulletManager.getActiveBullets();
        for (int i = bullets.size() - 1; i >= 0; i--) {
            Bullet b = bullets.get(i);
            if (b.isDestroyed()) continue;
            Rectangle bBox = b.getCoreHitbox();

            boolean reflected = false;
            if (!b.getIsPlayerBullet()) {
                for (Stalactite s : stalactites) {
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
            } else if (b.getIsPlayerBullet() && fakeDragon != null && fakeDragon.isActive() && fakeDragon.isAlive()) {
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

    private void renderWormBossAndProjectiles() {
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
            } else {
                Color base = b.getIsPlayerBullet() ? Color.CYAN : Color.ORANGE;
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

    private void renderBossHpBar() {
        if (fakeDragon == null || !fakeDragon.isActive() || !fakeDragon.isAlive()) {
            return;
        }
        float ratio = Math.max(0f, Math.min(1f, fakeDragon.getHp() / (float) fakeDragon.getMaxHP()));
        float barWidth = 14.0f;
        float barHeight = 0.45f;
        float barX = camera.position.x - barWidth * 0.5f;
        float barY = camera.position.y + viewport.getWorldHeight() * 0.5f - 1.0f;

        Color stageColor;
        switch (fakeDragon.getCurrentStage()) {
            case STAGE_2_SIDE_SWEEPS:
                stageColor = Color.GOLD;
                break;
            case STAGE_3_BULLET_HELL_CORE:
                stageColor = Color.MAGENTA;
                break;
            default:
                stageColor = Color.SCARLET;
                break;
        }

        batch.setColor(0.10f, 0.10f, 0.14f, 0.85f);
        batch.draw(blockTexture, barX - 0.1f, barY - 0.1f, barWidth + 0.2f, barHeight + 0.2f);
        batch.setColor(stageColor);
        batch.draw(blockTexture, barX, barY, barWidth * ratio, barHeight);
        batch.setColor(Color.WHITE);
    }

    private void renderBombHud() {
        float hudW = 2.8f;
        float hudH = 0.26f;
        float hudX = camera.position.x - viewport.getWorldWidth() * 0.5f + 0.6f;
        float topY = camera.position.y + viewport.getWorldHeight() * 0.5f - 0.95f;

        // 1. Bomb cooldown bar (orange/gold)
        float bombProgress = player.getBombCooldownProgress();
        boolean bombReady = player.canDropBomb();
        batch.setColor(0.10f, 0.10f, 0.14f, 0.85f);
        batch.draw(blockTexture, hudX - 0.08f, topY - 0.08f, hudW + 0.16f, hudH + 0.16f);
        batch.setColor(bombReady ? new Color(1.0f, 0.78f, 0.18f, 1.0f) : new Color(0.75f, 0.36f, 0.12f, 0.9f));
        batch.draw(blockTexture, hudX, topY, hudW * bombProgress, hudH);

        // 2. Dash cooldown / charge bar (cyan)
        float dashY = topY - 0.44f;
        float dashProgress = player.getDashes().getCooldownProgress();
        boolean dashReady = player.getDashes().canDash();
        batch.setColor(0.10f, 0.10f, 0.14f, 0.85f);
        batch.draw(blockTexture, hudX - 0.08f, dashY - 0.08f, hudW + 0.16f, hudH + 0.16f);
        batch.setColor(dashReady ? new Color(0.25f, 0.88f, 1.0f, 1.0f) : new Color(0.15f, 0.45f, 0.65f, 0.9f));
        batch.draw(blockTexture, hudX, dashY, hudW * dashProgress, hudH);

        // 3. Double-jump charge pip (bright white-blue)
        float airJumpY = dashY - 0.42f;
        float pipSize = 0.28f;
        batch.setColor(0.10f, 0.10f, 0.14f, 0.85f);
        batch.draw(blockTexture, hudX - 0.06f, airJumpY - 0.06f, pipSize + 0.12f, pipSize + 0.12f);
        batch.setColor(player.canAirJump() ? new Color(0.88f, 0.98f, 1.0f, 1.0f) : new Color(0.28f, 0.32f, 0.38f, 0.7f));
        batch.draw(blockTexture, hudX, airJumpY, pipSize, pipSize);

        batch.setColor(Color.WHITE);
    }

    private void populateArenaEntities() {
        // Multi-anchor grapple network snapped to generated platforms & open air lanes
        grapplePoints.clear();
        grapplePoints.addAll(boxRoom.createGrappleNetwork());

        // Decluttered, widely spaced ceiling stalactites + 2 interactive CrystalStalactites
        stalactites.clear();
        float[] stalactiteLaneXs = {-28.0f, 0.0f, 28.0f};
        float stalactiteY = BoxRoom.ARENA_HEIGHT - 1.6f;
        for (float sx : stalactiteLaneXs) {
            RegeneratingStalactite rs = new RegeneratingStalactite(sx, stalactiteY);
            rs.configureRandomization(1.6f, 0.35f, 1.0f, 4.5f, 8.5f, 2.0f);
            rs.setSolids(boxRoom.getBlocks());
            stalactites.add(rs);
        }
        stalactites.addAll(boxRoom.createCrystalStalactites());

        // Stationary explosive barrels + breakable support rocks on elevated ledges
        breakables.clear();
        List<Barrels> generatedBarrels = boxRoom.createBarrels();
        breakables.addAll(generatedBarrels);
        breakables.addAll(boxRoom.createSupportRocks());

        // Static floor & platform spike strips (safe landing zones & spawn clearance preserved)
        spikeHazards.clear();
        spikeHazards.addAll(boxRoom.createSpikeHazards(generatedBarrels, grapplePoints));

        playerBombs.clear();
        activeItems.clear();
    }

    private void updateGrappleNetwork(float dt, float px, float py) {
        GrapplePoint activeTarget = player.getGrappleState().getActiveTarget();
        GrapplePoint bestCandidate = null;
        float bestDistSq = Float.MAX_VALUE;

        for (GrapplePoint gp : grapplePoints) {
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
        boxRoom.regenerateLayout();
        player.getMotor().setSolids(boxRoom.getBlocks());
        populateArenaEntities();
        if (fakeDragon != null) {
            fakeDragon.setArenaStalactites(stalactites);
            fakeDragon.setArenaSolids(boxRoom.getBlocks());
        }
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height);
    }

    @Override
    public void dispose() {
        batch.dispose();
        ProceduralTextures.dispose();
    }
}
