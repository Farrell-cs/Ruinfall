package com.Ruinfall.frontend.prologue;

import com.Ruinfall.frontend.PlayerController;
import com.Ruinfall.frontend.core.ISolid;
import com.Ruinfall.frontend.input.PlayerInputHandler;
import com.Ruinfall.frontend.systems.AssetManager;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.FrameBuffer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.ScreenUtils;

/**
 * Orchestrates the 320x180 pixel-art Bioluminescent Cave Prologue stage:
 * fixed 60 Hz Celeste simulation, discrete room transitions, death iris wipe,
 * completion sequence, and integer-scaled FrameBuffer rendering.
 */
public class PrologueScene {
    public static final int NATIVE_W = 320;
    public static final int NATIVE_H = 180;
    private static final float FIXED_DT = 1.0f / 60.0f;

    private enum DeathPhase {
        NONE,
        BURST_OUT,
        IRIS_CLOSE,
        IRIS_OPEN
    }

    private final SpriteBatch batch;
    private final PrologueLevel level;
    private final PrologueCamera camera;
    private final PlayerController player;
    private final PrologueArt art;
    private final PixelParticles particles;
    private final PlayerAvatar avatar;
    private final CaveFlora flora;
    private final GlowFrog frog;
    private final CaveGecko gecko;
    private final CrystalMoth moth;
    private final AnimalGuide[] animals;
    private final DashCrystal dashCrystal;
    private final BerryCollectible berry;
    private final DashAwakeningController awakening;
    private final PrologueAudio audio;
    private final PrologueDebugOverlay debugOverlay;
    private final OrthographicCamera pixelUiCam;
    private final FrameBuffer fbo;
    private final Texture whitePixel;

    private PrologueRoom currentRoom;
    private float accumulator = 0f;
    private float timeScale = 1.0f;
    private float sceneFreeze = 0f;

    // Death & instant respawn state
    private DeathPhase deathPhase = DeathPhase.NONE;
    private float deathTimer = 0f;
    private float deathOriginX = 0f;
    private float deathOriginY = 0f;
    private int deathScreenX = NATIVE_W / 2;
    private int deathScreenY = NATIVE_H / 2;

    // Completion state
    private boolean completing = false;
    private float completeTimer = 0f;
    private boolean complete = false;
    private boolean berryCollected = false;

    // Debug toggle
    private boolean debugEnabled = false;

    // Screen size for integer letterboxed scaling
    private int screenW = 1280;
    private int screenH = 720;

    private float pebbleSpawnTimer = 0f;
    private float bridgePulseHoldTimer = 0f;
    private boolean wasClimbing = false;

    // Celeste dash ripple ring & slow-motion atmospheric wash
    private boolean dashRippleActive = false;
    private float dashRippleTimer = 0f;
    private float dashRippleX = 0f;
    private float dashRippleY = 0f;
    private float slowMoWash = 0f;

    public PrologueScene(SpriteBatch batch) {
        this.batch = batch;
        this.level = new PrologueLevel();
        this.camera = new PrologueCamera();
        this.whitePixel = AssetManager.getInstance().getWhitePixel();
        AssetManager.getInstance().init();
        this.art = new PrologueArt();
        this.particles = new PixelParticles();
        this.flora = new CaveFlora(level);
        this.frog = new GlowFrog();
        this.gecko = new CaveGecko();
        this.moth = new CrystalMoth();
        this.animals = new AnimalGuide[]{ frog, gecko, moth };
        this.dashCrystal = new DashCrystal(PrologueLevel.CRYSTAL_X, PrologueLevel.CRYSTAL_Y);
        this.berry = new BerryCollectible(PrologueLevel.BERRY_X, PrologueLevel.BERRY_Y);
        this.awakening = new DashAwakeningController();
        this.audio = new PrologueAudio();
        this.debugOverlay = new PrologueDebugOverlay();

        this.pixelUiCam = new OrthographicCamera(NATIVE_W, NATIVE_H);
        this.pixelUiCam.position.set(NATIVE_W * 0.5f, NATIVE_H * 0.5f, 0f);
        this.pixelUiCam.update();

        this.fbo = new FrameBuffer(Pixmap.Format.RGBA8888, NATIVE_W, NATIVE_H, false);
        this.fbo.getColorBufferTexture().setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);

        this.player = new PlayerController();
        this.player.getInput().setProfile(PlayerInputHandler.Profile.PROLOGUE);
        this.player.getStats().maxAirJumps = 0;
        this.player.getStats().jumpBufferTime = 5.0f / 60.0f;
        this.player.applyConfiguration();
        this.player.setCanDash(false);
        this.player.setHitInvulnerabilityEnabled(false);
        this.player.getMotor().setSolids(level.getLiveSolids());

        this.currentRoom = level.getRooms().get(0);
        this.player.respawnAt(currentRoom.spawnX, currentRoom.spawnY);
        this.avatar = new PlayerAvatar(this.player, this.particles);
        this.camera.snapToRoom(currentRoom, currentRoom.spawnX, currentRoom.spawnY, 1);

        this.player.setEventListener(new PlayerController.PlayerEventListener() {
            @Override
            public void onJumped(PlayerController.JumpKind kind) {
                avatar.onJumped();
                audio.playSfx("jump", 0.78f);
            }

            @Override
            public void onDashed(Vector2 dir) {
                sceneFreeze = player.getStats().dashFreezeTime;
                camera.triggerDirectionalShake(dir.x, dir.y, 2.0f, 0.15f);
                avatar.onDashed(dir);
                Vector2 p = player.getMotor().getPosition();
                dashRippleActive = true;
                dashRippleTimer = 0f;
                dashRippleX = p.x;
                dashRippleY = p.y + 0.7f;
                audio.playSfx("dash", 0.88f);
            }

            @Override
            public void onLanded(float impactSpeed) {
                avatar.onLanded(impactSpeed);
                audio.playSfx("land", MathUtils.clamp(impactSpeed / 22.0f, 0.35f, 0.90f));
            }

            @Override
            public void onRespawned() {
                avatar.resetHair();
            }
        });

        if (Gdx.graphics != null) {
            this.screenW = Math.max(1, Gdx.graphics.getWidth());
            this.screenH = Math.max(1, Gdx.graphics.getHeight());
        }
    }

    public void update(float dt) {
        if (complete) return;

        if (player.getInput().isDebugTogglePressed()) {
            debugEnabled = !debugEnabled;
        }

        if (completing) {
            completeTimer += dt;
            if (completeTimer >= 1.25f) {
                complete = true;
            }
            return;
        }

        updateDeathSequence(dt);
        art.update(dt);

        boolean simBlocked = camera.isPanning()
            || deathPhase == DeathPhase.BURST_OUT
            || deathPhase == DeathPhase.IRIS_CLOSE;

        if (!simBlocked) {
            player.updateInput();
            if (currentRoom.index == 3) {
                Vector2 pPos = player.getMotor().getPosition();
                boolean isDashing = player.getStateMachine().getCurrentState() == player.getDashState();
                awakening.update(dt, pPos.x, player.getMotor().isGrounded(), isDashing);
                if (awakening.consumeJustTriggered()) {
                    player.setCanDash(true);
                    player.getDashes().forceRefill();
                    audio.playSfx("slowmo", 0.85f);
                }
                timeScale = awakening.getTimeScale();
            } else {
                timeScale = 1.0f;
            }
        }

        float clampedDt = Math.min(dt, 0.25f);
        accumulator += clampedDt * timeScale;
        while (accumulator >= FIXED_DT) {
            accumulator -= FIXED_DT;
            if (!simBlocked) {
                stepFixed(FIXED_DT);
            }
        }

        Vector2 pos = player.getMotor().getPosition();
        camera.update(dt, pos.x, pos.y, player.getFacingDirection());
        particles.update(dt * timeScale, camera.getCamera().position.x, camera.getCamera().position.y, level, currentRoom.index);

        if (dashRippleActive) {
            dashRippleTimer += dt;
            if (dashRippleTimer >= 0.24f) {
                dashRippleActive = false;
            }
        }
        float targetWash = awakening.isAwakeningActive() ? 1.0f : 0.0f;
        slowMoWash = MathUtils.clamp(slowMoWash + Math.signum(targetWash - slowMoWash) * Math.min(Math.abs(targetWash - slowMoWash), 6.0f * dt), 0f, 1f);

        if (particles.consumeDripLanded()) {
            audio.playSfx("drip", 0.50f);
        }
        for (AnimalGuide animal : animals) {
            animal.update(dt, pos.x, pos.y, awakening.isAwakeningActive(), awakening.isCrossedChasm());
            if (animal.consumeJustPrompted()) {
                audio.playAnimalPrompt(animal);
            }
        }

        boolean climbing = player.getStateMachine().getCurrentState() == player.getClimbState();
        if (climbing && !wasClimbing) {
            audio.playSfx("grab", 0.72f);
        }
        wasClimbing = climbing;

        if (currentRoom.index == 1 && level.isAnyBridgeCollapsing() && pos.x < 100.0f) {
            bridgePulseHoldTimer = 1.0f;
        } else if (bridgePulseHoldTimer > 0f) {
            bridgePulseHoldTimer = Math.max(0f, bridgePulseHoldTimer - dt);
        }

        boolean pulseDesired = bridgePulseHoldTimer > 0f
            || awakening.isAwakeningActive()
            || (currentRoom.index == 3 && awakening.isDashUnlocked() && !awakening.isCrossedChasm());
        boolean runningGrounded = !simBlocked && player.getMotor().isGrounded() && Math.abs(player.getVelocity().x) > 1.5f;
        audio.update(dt, pulseDesired, runningGrounded);
    }

    private void stepFixed(float dt) {
        if (sceneFreeze > 0f) {
            sceneFreeze = Math.max(0f, sceneFreeze - dt);
            player.stepPhysics(dt);
            return;
        }

        player.stepPhysics(dt);
        Vector2 pos = player.getMotor().getPosition();
        Vector2 vel = player.getVelocity();
        float halfW = player.getMotor().getCurrentColliderSize().x * 0.5f;

        boolean solidsChanged = level.updateCollapsibles(dt, pos.x, pos.y, player.getMotor().isGrounded(), halfW);
        if (solidsChanged) {
            player.getMotor().setSolids(level.getLiveSolids());
        }

        // Emit bridge/crumble pebbles when tiles shake or break away
        pebbleSpawnTimer -= dt;
        boolean allowShakePebble = pebbleSpawnTimer <= 0f;
        if (allowShakePebble) pebbleSpawnTimer = 0.08f;
        for (CollapsingTile ct : level.getCollapsingTiles()) {
            boolean justShake = ct.consumeJustStartedShaking();
            boolean justFall = ct.consumeJustStartedFalling();
            if (justShake || justFall) {
                audio.playCrack();
            }
            if (justFall) {
                particles.emitPebbles(ct.getTileX(), ct.getTileY(), 4);
            } else if (allowShakePebble && ct.getState() == CollapsingTile.State.SHAKING) {
                particles.emitPebbles(ct.getTileX(), ct.getTileY(), 1);
            }
        }

        avatar.update(dt);
        flora.update(dt, pos.x, pos.y, vel.x, vel.y);

        Rectangle pBox = player.getCoreHitbox();
        if (dashCrystal.update(dt, pBox, player.getDashes().getCurrentDashes(), player.getDashes().getMaxDashes())) {
            player.getDashes().forceRefill();
            particles.emitSparkles(dashCrystal.getX(), dashCrystal.getY(), ProloguePalette.BIO_TEAL, 10);
            audio.playSfx("refill", 0.82f);
        }
        if (dashCrystal.consumeJustRespawned()) {
            particles.emitSparkles(dashCrystal.getX(), dashCrystal.getY(), ProloguePalette.FLASH_WHITE, 6);
        }

        Vector2 hairTip = avatar.getHairTipWorld();
        boolean onCollapsing = level.isStandingOnCollapsingTile(pos.x, pos.y, halfW);
        berry.update(dt, pBox, hairTip.x, hairTip.y, player.getMotor().isGrounded(), onCollapsing);
        if (berry.consumeJustPickedUp()) {
            particles.emitSparkles(berry.getX(), berry.getY(), ProloguePalette.GLOW_PINK, 8);
            audio.playSfx("refill", 0.65f);
        }
        if (berry.consumeJustCollected()) {
            berryCollected = true;
            particles.emitSparkles(berry.getX(), berry.getY(), ProloguePalette.GLOW_PINK, 14);
            audio.playSfx("berry", 0.90f);
        }

        // Check completion trigger at Room 4 exit
        if (currentRoom.index == 3 && pos.x >= PrologueLevel.EXIT_TRIGGER_X) {
            completing = true;
            completeTimer = 0f;
            return;
        }

        // Check hazards (thorns or falling below room floor)
        for (Rectangle thorn : level.getThornHazards()) {
            if (pBox.overlaps(thorn)) {
                triggerDeath();
                return;
            }
        }
        if (pos.y < currentRoom.minY() - 1.0f) {
            triggerDeath();
            return;
        }

        // Check room transitions
        float centerY = pos.y + player.getMotor().getCurrentColliderSize().y * 0.5f;
        PrologueRoom nextRoom = level.findRoomAt(pos.x, centerY);
        if (nextRoom != null && nextRoom != currentRoom) {
            nudgePlayerIntoRoom(currentRoom, nextRoom);
            currentRoom = nextRoom;
            Vector2 updatedPos = player.getMotor().getPosition();
            camera.startRoomTransition(currentRoom, updatedPos.x, updatedPos.y, player.getFacingDirection());
        }
    }

    private void nudgePlayerIntoRoom(PrologueRoom prev, PrologueRoom next) {
        Vector2 pos = player.getMotor().getPosition();
        float nx = pos.x;
        float ny = pos.y;
        if (next.minX() >= prev.maxX() - 0.1f) {
            nx = Math.max(nx, next.minX() + 0.5f);
        } else if (next.maxX() <= prev.minX() + 0.1f) {
            nx = Math.min(nx, next.maxX() - 0.5f);
        }
        player.getMotor().teleport(nx, ny);
    }

    private void triggerDeath() {
        if (deathPhase != DeathPhase.NONE && deathPhase != DeathPhase.IRIS_OPEN) return;
        Vector2 pos = player.getMotor().getPosition();
        deathOriginX = pos.x;
        deathOriginY = pos.y + player.getMotor().getCurrentColliderSize().y * 0.5f;
        updateDeathScreenCoords(deathOriginX, deathOriginY);
        deathPhase = DeathPhase.BURST_OUT;
        deathTimer = 0f;
        camera.triggerDirectionalShake(0f, 1f, 3.0f, 0.25f);
        audio.playSfx("death", 0.85f);
    }

    private void updateDeathScreenCoords(float worldX, float worldY) {
        OrthographicCamera cam = camera.getCamera();
        float relX = (worldX - (cam.position.x - PrologueCamera.VIEW_W * 0.5f)) / PrologueCamera.VIEW_W;
        float relY = (worldY - (cam.position.y - PrologueCamera.VIEW_H * 0.5f)) / PrologueCamera.VIEW_H;
        deathScreenX = MathUtils.clamp(Math.round(relX * NATIVE_W), 0, NATIVE_W);
        deathScreenY = MathUtils.clamp(Math.round(relY * NATIVE_H), 0, NATIVE_H);
    }

    private void updateDeathSequence(float dt) {
        if (deathPhase == DeathPhase.NONE) return;
        deathTimer += dt;

        if (deathPhase == DeathPhase.BURST_OUT && deathTimer >= 0.40f) {
            deathPhase = DeathPhase.IRIS_CLOSE;
            deathTimer = 0f;
        } else if (deathPhase == DeathPhase.IRIS_CLOSE && deathTimer >= 0.20f) {
            performRespawn();
            deathPhase = DeathPhase.IRIS_OPEN;
            deathTimer = 0f;
        } else if (deathPhase == DeathPhase.IRIS_OPEN && deathTimer >= 0.25f) {
            deathPhase = DeathPhase.NONE;
            deathTimer = 0f;
        }
    }

    private void performRespawn() {
        level.resetRoomCollapsibles(currentRoom.index);
        player.getMotor().setSolids(level.getLiveSolids());
        player.respawnAt(currentRoom.spawnX, currentRoom.spawnY);
        avatar.resetHair();
        dashCrystal.reset();
        berry.resetOnDeath();
        awakening.resetOnDeath();
        timeScale = 1.0f;
        player.getStamina().refill();
        player.getDashes().forceRefill();
        camera.snapToRoom(currentRoom, currentRoom.spawnX, currentRoom.spawnY, 1);
        updateDeathScreenCoords(currentRoom.spawnX, currentRoom.spawnY + 0.7f);
        accumulator = 0f;
        sceneFreeze = 0f;
        bridgePulseHoldTimer = 0f;
        audio.playSfx("respawn", 0.80f);
    }

    public void render() {
        renderIntoFbo();
        drawFboToScreen();
    }

    private void renderIntoFbo() {
        fbo.begin();
        Gdx.gl.glViewport(0, 0, NATIVE_W, NATIVE_H);
        ScreenUtils.clear(ProloguePalette.BG_DEEP.r, ProloguePalette.BG_DEEP.g, ProloguePalette.BG_DEEP.b, 1.0f);

        batch.setProjectionMatrix(camera.getCamera().combined);
        batch.begin();
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        // 1. Parallax cavern layers
        art.renderParallax(batch, camera);

        // 2. Back decor & additive radial lights
        art.renderBackDecorAndLights(batch, level, camera, whitePixel,
            berry.getX(), berry.getY(), berry.isVisibleInWorld(),
            dashCrystal.getX(), dashCrystal.getY(), dashCrystal.isActive());

        // 3. Autotiled 8x8 terrain, thorns, and collapsing planks/crumble lips
        art.renderTiles(batch, level, camera);

        // 4. Interactive hanging vines & floor moss tufts
        flora.render(batch, whitePixel, camera.getCamera().position.x);

        // Slow-motion atmospheric wash behind Moth & Protagonist during Dash Awakening
        if (slowMoWash > 0.01f && whitePixel != null) {
            batch.setColor(0.03f, 0.09f, 0.12f, 0.34f * slowMoWash);
            float cl = camera.getCamera().position.x - PrologueCamera.VIEW_W * 0.5f;
            float cb = camera.getCamera().position.y - PrologueCamera.VIEW_H * 0.5f;
            batch.draw(whitePixel, cl, cb, PrologueCamera.VIEW_W, PrologueCamera.VIEW_H);
            batch.setColor(Color.WHITE);
        }

        // 4b. Animated pixel-art animal guides (soft glow pass + sprite + prompt bubbles)
        batch.flush();
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
        for (AnimalGuide animal : animals) {
            animal.renderGlow(batch, art);
        }
        batch.flush();
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        boolean usingPad = player.getInput().isLastInputWasGamepad();
        for (AnimalGuide animal : animals) {
            animal.render(batch, art, whitePixel, usingPad);
        }

        // 4c. Dash Crystal & Collectible Berry
        dashCrystal.render(batch, art);
        berry.render(batch, art, whitePixel);

        // 5. Protagonist sprite, trailing hair, and dash afterimages
        if (deathPhase != DeathPhase.BURST_OUT && deathPhase != DeathPhase.IRIS_CLOSE) {
            avatar.render(batch, whitePixel);
        }

        // Death / Respawn 8-orb ring
        if (deathPhase == DeathPhase.BURST_OUT) {
            float progress = MathUtils.clamp(deathTimer / 0.40f, 0f, 1f);
            drawOrbs(deathOriginX, deathOriginY, progress * 3.5f, 1f - progress * 0.3f);
        } else if (deathPhase == DeathPhase.IRIS_OPEN) {
            float progress = MathUtils.clamp(deathTimer / 0.25f, 0f, 1f);
            Vector2 pos = player.getMotor().getPosition();
            drawOrbs(pos.x, pos.y + 0.7f, (1f - progress) * 3.2f, 1f - progress);
        }

        // 6. Pooled pixel particles (normal then additive glow pass)
        particles.render(batch, whitePixel, false);
        batch.flush();
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
        particles.render(batch, whitePixel, true);
        if (dashRippleActive && whitePixel != null) {
            float t = MathUtils.clamp(dashRippleTimer / 0.24f, 0f, 1f);
            float radius = MathUtils.lerp(0.35f, 2.5f, t);
            float a = 1.0f - t;
            Color c = t < 0.35f ? ProloguePalette.FLASH_WHITE : ProloguePalette.HAIR_CYAN;
            batch.setColor(c.r, c.g, c.b, a * 0.85f);
            final float px = 1.0f / 8.0f;
            int steps = 20;
            for (int i = 0; i < steps; i++) {
                float ang = i * (MathUtils.PI2 / steps);
                float rx = PrologueCamera.snapToPixel(dashRippleX + MathUtils.cos(ang) * radius);
                float ry = PrologueCamera.snapToPixel(dashRippleY + MathUtils.sin(ang) * radius);
                batch.draw(whitePixel, rx, ry, px, px);
            }
            batch.setColor(Color.WHITE);
        }
        batch.flush();
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        // 7. Foreground daylight shafts
        art.renderForegroundLightShafts(batch, level, camera);

        if (debugEnabled) {
            debugOverlay.renderWorldOutlines(batch, whitePixel, level, currentRoom, player);
        }

        batch.end();

        // 8. Screen-space pixel UI (320x180)
        batch.setProjectionMatrix(pixelUiCam.combined);
        batch.begin();
        renderIrisWipe();
        renderCompletionOverlay();
        renderDebugOverlay();
        batch.end();

        fbo.end();
    }

    private void drawOrbs(float cx, float cy, float radius, float alpha) {
        if (whitePixel == null) return;
        batch.setColor(0.30f, 0.95f, 0.85f, alpha);
        for (int i = 0; i < 8; i++) {
            float ang = i * (MathUtils.PI2 / 8.0f);
            float ox = PrologueCamera.snapToPixel(cx + MathUtils.cos(ang) * radius - 0.1875f);
            float oy = PrologueCamera.snapToPixel(cy + MathUtils.sin(ang) * radius - 0.1875f);
            batch.draw(whitePixel, ox, oy, 0.375f, 0.375f);
        }
        batch.setColor(Color.WHITE);
    }

    private void renderIrisWipe() {
        if (whitePixel == null) return;
        float radius;
        if (deathPhase == DeathPhase.IRIS_CLOSE) {
            float t = MathUtils.clamp(deathTimer / 0.20f, 0f, 1f);
            radius = MathUtils.lerp(200f, 0f, t);
        } else if (deathPhase == DeathPhase.IRIS_OPEN) {
            float t = MathUtils.clamp(deathTimer / 0.25f, 0f, 1f);
            radius = MathUtils.lerp(0f, 200f, t);
        } else {
            return;
        }

        batch.setColor(0f, 0f, 0f, 1f);
        float r2 = radius * radius;
        for (int y = 0; y < NATIVE_H; y++) {
            float dy = y - deathScreenY;
            float rem = r2 - dy * dy;
            if (rem <= 0f) {
                batch.draw(whitePixel, 0, y, NATIVE_W, 1);
            } else {
                int dx = (int) Math.sqrt(rem);
                int leftW = Math.max(0, deathScreenX - dx);
                int rightX = Math.min(NATIVE_W, deathScreenX + dx);
                if (leftW > 0) {
                    batch.draw(whitePixel, 0, y, leftW, 1);
                }
                if (rightX < NATIVE_W) {
                    batch.draw(whitePixel, rightX, y, NATIVE_W - rightX, 1);
                }
            }
        }
        batch.setColor(Color.WHITE);
    }

    private void renderCompletionOverlay() {
        if (!completing || whitePixel == null) return;
        float alpha = MathUtils.clamp(completeTimer / 1.0f, 0f, 1f);
        batch.setColor(0f, 0f, 0f, alpha * 0.92f);
        batch.draw(whitePixel, 0, 0, NATIVE_W, NATIVE_H);

        String title = "PROLOGUE COMPLETE";
        String sub = "BERRY " + (berryCollected ? "1/1" : "0/1");
        int titleW = PixelFont.measureWidth(title, 2);
        int subW = PixelFont.measureWidth(sub, 1);
        Color col = new Color(0.95f, 0.98f, 0.90f, alpha);
        Color subCol = berryCollected ? new Color(1.0f, 0.45f, 0.62f, alpha) : new Color(0.55f, 0.85f, 0.82f, alpha);
        PixelFont.drawShadowed(batch, whitePixel, title, (NATIVE_W - titleW) * 0.5f, 96, 2, col);
        PixelFont.drawShadowed(batch, whitePixel, sub, (NATIVE_W - subW) * 0.5f, 76, 1, subCol);
        batch.setColor(Color.WHITE);
    }

    private void renderDebugOverlay() {
        if (!debugEnabled || whitePixel == null) return;
        debugOverlay.renderPixelHud(batch, whitePixel, currentRoom, player, timeScale);
    }

    private void drawFboToScreen() {
        Gdx.gl.glViewport(0, 0, screenW, screenH);
        ScreenUtils.clear(0f, 0f, 0f, 1f);

        int intScale = Math.min(screenW / NATIVE_W, screenH / NATIVE_H);
        float drawW;
        float drawH;
        if (intScale >= 1) {
            drawW = NATIVE_W * intScale;
            drawH = NATIVE_H * intScale;
        } else {
            float fit = Math.min((float) screenW / NATIVE_W, (float) screenH / NATIVE_H);
            drawW = NATIVE_W * fit;
            drawH = NATIVE_H * fit;
        }
        float drawX = (float) Math.floor((screenW - drawW) * 0.5f);
        float drawY = (float) Math.floor((screenH - drawH) * 0.5f);

        OrthographicCamera screenCam = new OrthographicCamera(screenW, screenH);
        screenCam.position.set(screenW * 0.5f, screenH * 0.5f, 0f);
        screenCam.update();

        batch.setProjectionMatrix(screenCam.combined);
        batch.begin();
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        batch.setColor(Color.WHITE);
        Texture fboTex = fbo.getColorBufferTexture();
        batch.draw(fboTex, drawX, drawY, drawW, drawH, 0f, 0f, 1f, 1f);
        batch.end();

        // Leave SpriteBatch clean for Main's pause/HUD overlays
        batch.setColor(Color.WHITE);
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
    }

    /**
     * Captures a 320x180 Pixmap of a specific room for automated visual verification.
     */
    public Pixmap captureRoomSnapshot(int roomIndex, boolean withDebug) {
        PrologueRoom target = level.getRooms().get(MathUtils.clamp(roomIndex, 0, level.getRooms().size() - 1));
        currentRoom = target;
        deathPhase = DeathPhase.NONE;
        completing = false;
        complete = false;
        debugEnabled = withDebug;
        level.resetRoomCollapsibles(target.index);
        player.getMotor().setSolids(level.getLiveSolids());
        player.respawnAt(target.spawnX, target.spawnY);
        avatar.resetHair();
        particles.clear();
        camera.snapToRoom(target, target.spawnX, target.spawnY, 1);
        for (int i = 0; i < 120; i++) {
            art.update(FIXED_DT);
            stepFixed(FIXED_DT);
            particles.update(FIXED_DT, camera.getCamera().position.x, camera.getCamera().position.y, level, target.index);
            Vector2 p = player.getMotor().getPosition();
            for (AnimalGuide animal : animals) {
                animal.update(FIXED_DT, p.x, p.y, false, false);
            }
        }
        camera.snapToRoom(target, player.getMotor().getPosition().x, player.getMotor().getPosition().y, 1);

        renderIntoFbo();
        fbo.begin();
        Pixmap raw = Pixmap.createFromFrameBuffer(0, 0, NATIVE_W, NATIVE_H);
        fbo.end();

        // Flip vertically because OpenGL framebuffer origin is bottom-left
        Pixmap flipped = new Pixmap(NATIVE_W, NATIVE_H, Pixmap.Format.RGBA8888);
        for (int y = 0; y < NATIVE_H; y++) {
            flipped.drawPixmap(raw, 0, y, 0, NATIVE_H - 1 - y, NATIVE_W, 1);
        }
        raw.dispose();
        return flipped;
    }

    public void resize(int width, int height) {
        if (width <= 0 || height <= 0) return;
        this.screenW = width;
        this.screenH = height;
    }

    public boolean isPauseJustPressed() {
        return player.getInput().isPauseJustPressed();
    }

    public boolean isComplete() {
        return complete;
    }

    public PlayerController getPlayer() {
        return player;
    }

    public PrologueLevel getLevel() {
        return level;
    }

    public void stopAudio() {
        audio.dispose();
    }

    public void dispose() {
        stopAudio();
        for (AnimalGuide animal : animals) {
            animal.dispose();
        }
        art.dispose();
        fbo.dispose();
    }
}
