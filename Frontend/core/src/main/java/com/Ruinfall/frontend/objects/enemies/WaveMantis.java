package com.Ruinfall.frontend.objects.enemies;

import com.Ruinfall.frontend.systems.AssetManager;
import com.Ruinfall.frontend.systems.GameEventBus;
import com.Ruinfall.frontend.world.LushCaveStage;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Wave Mantis: Stage 1 (Lush Cave) Boss.
 * Uses ground shockwaves and a high-speed dash.
 * Can be dazed by either parrying its dash with a melee swing or luring it into an arena wall,
 * then heavily damaged by dropping ceiling stalactites onto it.
 */
public class WaveMantis extends Boss {

    public enum State {
        SLEEPING,
        STALK,
        PHASE_ROAR,
        HOP_FEINT,
        SHOCKWAVE_WINDUP,
        SHOCKWAVE_RECOVER,
        DASH_WINDUP,
        DASH_ATTACK,
        LEAP_SLAM_ASCEND,
        LEAP_SLAM_LOCK,
        LEAP_SLAM_DROP,
        DEFENSIVE_HOP,
        DAZED,
        DEFEATED
    }

    private enum AttackType {
        DASH,
        SHOCKWAVE,
        LEAP_SLAM
    }

    public static class Shockwave {
        public float x, y, width, height, vx, life, maxLife;
        public boolean active = true;
        private final Rectangle bounds = new Rectangle();

        public Shockwave(float x, float y, float vx) {
            this(x, y, 1.4f, 1.2f, vx, 2.6f);
        }

        public Shockwave(float x, float y, float width, float height, float vx, float life) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            this.vx = vx;
            this.life = life;
            this.maxLife = life;
        }

        public Rectangle getBounds() {
            return bounds.set(x, y, width, height);
        }
    }

    private final float initialX;
    private final float initialY;
    private final float arenaFloorY;
    private float arenaMinX = LushCaveStage.ARENA_MIN_X;
    private float arenaMaxX = LushCaveStage.ARENA_MAX_X;

    private State state = State.SLEEPING;
    private float stateTimer = 0f;
    private float animTime = 0f;
    private int facing = -1; // -1 left, +1 right
    private float dashSpeed = 24.0f;
    private float stalkSpeed = 4.2f;
    private float hitFlashTimer = 0f;
    private float swingHurtCooldown = 0f;

    // Phase 2 & expanded attack state
    private boolean phase2 = false;
    private boolean pendingPhase2RoarEvent = false;
    private float pendingTremorX = Float.NaN;
    private int dazedHitsTaken = 0;
    private float playerHighTimer = 0f;
    private AttackType lastAttackType = null;
    private int consecutiveSameAttack = 0;
    private int attackCycleCounter = 0;
    private boolean dashChainAvailable = false;
    private boolean secondWavePending = false;
    private float secondWaveDelay = 0f;
    private float slamTargetX = 0f;

    private final List<Shockwave> shockwaves = new ArrayList<>();

    private final Color bodySleeping = new Color(0.58f, 0.72f, 0.65f, 1.0f);
    private final Color bodyNormal = new Color(0.95f, 1.0f, 0.96f, 1.0f);
    private final Color bodyWindupShock = new Color(0.45f, 1.0f, 0.90f, 1.0f);
    private final Color bodyWindupDash = new Color(1.0f, 0.88f, 0.36f, 1.0f);
    private final Color bodyDash = new Color(0.55f, 1.0f, 0.92f, 1.0f);
    private final Color bodyDazed = new Color(0.68f, 0.56f, 0.94f, 1.0f);
    private final Color bodyPhaseRoar = new Color(1.0f, 0.24f, 0.36f, 1.0f);
    private final Color bodyPhase2Crimson = new Color(1.0f, 0.36f, 0.44f, 1.0f);
    private final Color bodyLeapLock = new Color(1.0f, 0.30f, 0.38f, 1.0f);
    private final Color shockwaveColor = new Color(0.32f, 0.95f, 0.85f, 0.95f);
    private final Color prevBatchColor = new Color();
    private final Color scratchColor = new Color();

    public WaveMantis(float x, float y) {
        super(x, y, "Wave Mantis", 100);
        this.initialX = x;
        this.initialY = y;
        this.arenaFloorY = y;
        this.width = 2.1f;
        this.height = 2.7f;
        this.color = bodyNormal;
    }

    public void reset() {
        this.x = initialX;
        this.y = arenaFloorY;
        this.hp = maxHP;
        this.active = true;
        this.state = State.SLEEPING;
        this.stateTimer = 0f;
        this.animTime = 0f;
        this.facing = -1;
        this.hitFlashTimer = 0f;
        this.swingHurtCooldown = 0f;
        this.phase2 = false;
        this.pendingPhase2RoarEvent = false;
        this.pendingTremorX = Float.NaN;
        this.dazedHitsTaken = 0;
        this.playerHighTimer = 0f;
        this.lastAttackType = null;
        this.consecutiveSameAttack = 0;
        this.attackCycleCounter = 0;
        this.dashChainAvailable = false;
        this.secondWavePending = false;
        this.secondWaveDelay = 0f;
        this.slamTargetX = initialX;
        this.shockwaves.clear();
        this.color = bodyNormal;
    }

    public void activate() {
        if (state == State.SLEEPING) {
            state = State.STALK;
            stateTimer = 1.4f;
        }
    }

    public void updateBoss(float dt, float playerX, float playerY) {
        if (state == State.DEFEATED || !isAlive()) {
            updateShockwaves(dt);
            return;
        }

        if (hitFlashTimer > 0f) hitFlashTimer -= dt;
        if (swingHurtCooldown > 0f) swingHurtCooldown -= dt;
        animTime += dt;

        updateShockwaves(dt);

        if (state == State.SLEEPING) {
            return;
        }

        // Check Phase 2 transition in case HP was reduced directly via takeDamage()
        checkPhase2Transition();

        // Track elevated player anti-cheese timer
        if (playerY > arenaFloorY + 3.5f) {
            playerHighTimer += dt;
        } else if (playerHighTimer > 0f) {
            playerHighTimer = Math.max(0f, playerHighTimer - dt * 1.5f);
        }

        // Handle staggered twin shockwave second wave in Phase 2
        if (secondWavePending) {
            secondWaveDelay -= dt;
            if (secondWaveDelay <= 0f) {
                secondWavePending = false;
                spawnSecondStaggeredWave();
            }
        }

        stateTimer -= dt;
        float centerX = x + width * 0.5f;
        float recoveryScale = phase2 ? 0.70f : 1.0f;
        float currentDashSpeed = phase2 ? dashSpeed * 1.2f : dashSpeed;
        float currentShockwaveSpeed = phase2 ? 13.5f * 1.2f : 13.5f;

        switch (state) {
            case PHASE_ROAR -> {
                y = arenaFloorY;
                facing = (playerX >= centerX) ? 1 : -1;
                if (stateTimer <= 0f) {
                    state = State.STALK;
                    stateTimer = 0.75f;
                }
            }
            case STALK -> {
                y = arenaFloorY;
                facing = (playerX >= centerX) ? 1 : -1;
                float currentStalkSpeed = phase2 ? stalkSpeed * 1.15f : stalkSpeed;
                x += facing * currentStalkSpeed * dt;
                clampToArena();
                if (stateTimer <= 0f) {
                    selectAndStartNextAttack(playerX, playerY);
                }
            }
            case HOP_FEINT -> {
                facing = (playerX >= centerX) ? 1 : -1;
                float feintProgress = 1.0f - MathUtils.clamp(stateTimer / 0.22f, 0f, 1f);
                y = arenaFloorY + MathUtils.sin(feintProgress * MathUtils.PI) * 1.35f;
                if (stateTimer <= 0f) {
                    y = arenaFloorY;
                    state = State.DASH_WINDUP;
                    stateTimer = 0.52f;
                }
            }
            case SHOCKWAVE_WINDUP -> {
                y = arenaFloorY;
                facing = (playerX >= centerX) ? 1 : -1;
                if (stateTimer <= 0f) {
                    if (phase2) {
                        // Phase 2: fast low first wave, followed 0.28s later by a taller second wave
                        float arenaCenterX = (arenaMinX + arenaMaxX) * 0.5f;
                        if (Math.abs(centerX - arenaCenterX) < 5.0f) {
                            shockwaves.add(new Shockwave(centerX - 0.7f, arenaFloorY, 1.4f, 1.0f, -currentShockwaveSpeed, 2.6f));
                            shockwaves.add(new Shockwave(centerX - 0.7f, arenaFloorY, 1.4f, 1.0f, currentShockwaveSpeed, 2.6f));
                        } else {
                            shockwaves.add(new Shockwave(centerX - 0.7f, arenaFloorY, 1.4f, 1.0f, facing * currentShockwaveSpeed, 2.6f));
                        }
                        secondWavePending = true;
                        secondWaveDelay = 0.28f;
                    } else {
                        // Phase 1: dual ground shockwaves at arena floor elevation
                        shockwaves.add(new Shockwave(centerX - 0.7f, arenaFloorY, -currentShockwaveSpeed));
                        shockwaves.add(new Shockwave(centerX - 0.7f, arenaFloorY, currentShockwaveSpeed));
                    }
                    GameEventBus.getInstance().publish(GameEventBus.GameEvent.BOSS_SHOCKWAVE, this);
                    state = State.SHOCKWAVE_RECOVER;
                    stateTimer = 0.9f * recoveryScale;
                }
            }
            case SHOCKWAVE_RECOVER -> {
                y = arenaFloorY;
                if (stateTimer <= 0f) {
                    state = State.STALK;
                    stateTimer = 1.2f * recoveryScale;
                }
            }
            case DASH_WINDUP -> {
                y = arenaFloorY;
                facing = (playerX >= centerX) ? 1 : -1;
                if (stateTimer <= 0f) {
                    state = State.DASH_ATTACK;
                    stateTimer = 0.95f;
                }
            }
            case DASH_ATTACK -> {
                y = arenaFloorY;
                x += facing * currentDashSpeed * dt;
                // Check wall crash -> Phase 2 rebounds once, otherwise dazes Wave Mantis!
                if (x <= arenaMinX + 0.2f || x + width >= arenaMaxX - 0.2f) {
                    clampToArena();
                    if (phase2 && dashChainAvailable) {
                        dashChainAvailable = false;
                        triggerArenaTremor(getCenterX());
                        facing = -facing;
                        state = State.DASH_WINDUP;
                        stateTimer = 0.35f;
                    } else {
                        enterDazed(3.5f);
                    }
                } else if (stateTimer <= 0f) {
                    dashChainAvailable = false;
                    state = State.STALK;
                    stateTimer = 1.0f * recoveryScale;
                }
            }
            case LEAP_SLAM_ASCEND -> {
                float targetApexY = arenaFloorY + 7.5f;
                y += 22.0f * dt;
                // Smoothly track playerX horizontally while ascending
                float desiredX = MathUtils.clamp(playerX - width * 0.5f, arenaMinX + 0.6f, arenaMaxX - width - 0.6f);
                x += (desiredX - x) * Math.min(1f, dt * 6.5f);
                facing = (playerX >= getCenterX()) ? 1 : -1;
                if (y >= targetApexY || stateTimer <= 0f) {
                    y = targetApexY;
                    slamTargetX = getCenterX();
                    state = State.LEAP_SLAM_LOCK;
                    stateTimer = 0.45f;
                }
            }
            case LEAP_SLAM_LOCK -> {
                // Locked mid-air for 0.45s with crisp crimson vertical telegraph beam
                if (stateTimer <= 0f) {
                    state = State.LEAP_SLAM_DROP;
                    stateTimer = 0.6f;
                }
            }
            case LEAP_SLAM_DROP -> {
                y -= 34.0f * dt;
                if (y <= arenaFloorY || stateTimer <= 0f) {
                    y = arenaFloorY;
                    float slamCenterX = getCenterX();
                    shockwaves.add(new Shockwave(slamCenterX - 0.7f, arenaFloorY, 1.4f, 1.25f, -currentShockwaveSpeed, 2.4f));
                    shockwaves.add(new Shockwave(slamCenterX - 0.7f, arenaFloorY, 1.4f, 1.25f, currentShockwaveSpeed, 2.4f));
                    triggerArenaTremor(slamCenterX);
                    GameEventBus.getInstance().publish(GameEventBus.GameEvent.BOSS_SHOCKWAVE, this);
                    playerHighTimer = 0f;
                    state = State.SHOCKWAVE_RECOVER;
                    stateTimer = 0.9f * recoveryScale;
                }
            }
            case DEFENSIVE_HOP -> {
                float hopProgress = 1.0f - MathUtils.clamp(stateTimer / 0.32f, 0f, 1f);
                y = arenaFloorY + MathUtils.sin(hopProgress * MathUtils.PI) * 1.65f;
                x -= facing * 6.5f * dt;
                clampToArena();
                if (stateTimer <= 0f) {
                    y = arenaFloorY;
                    state = State.STALK;
                    stateTimer = 0.85f * recoveryScale;
                }
            }
            case DAZED -> {
                y = arenaFloorY;
                if (stateTimer <= 0f) {
                    dazedHitsTaken = 0;
                    state = State.STALK;
                    stateTimer = 1.1f * recoveryScale;
                }
            }
            default -> {}
        }
    }

    private void selectAndStartNextAttack(float playerX, float playerY) {
        attackCycleCounter++;
        float distX = Math.abs(playerX - getCenterX());
        AttackType chosen;

        if (playerHighTimer > 1.8f && (lastAttackType != AttackType.LEAP_SLAM || consecutiveSameAttack < 2)) {
            chosen = AttackType.LEAP_SLAM;
        } else if (distX > 11.0f) {
            chosen = AttackType.SHOCKWAVE;
        } else if (distX >= 4.5f) {
            chosen = AttackType.DASH;
        } else {
            chosen = (phase2 || attackCycleCounter % 2 == 0) ? AttackType.LEAP_SLAM : AttackType.DASH;
        }

        // Never repeat the exact same attack more than twice in a row
        if (chosen == lastAttackType && consecutiveSameAttack >= 2) {
            if (chosen == AttackType.DASH) {
                chosen = (distX > 8.0f) ? AttackType.SHOCKWAVE : AttackType.LEAP_SLAM;
            } else if (chosen == AttackType.SHOCKWAVE) {
                chosen = AttackType.DASH;
            } else {
                chosen = (distX > 11.0f) ? AttackType.SHOCKWAVE : AttackType.DASH;
            }
        }

        if (chosen == lastAttackType) {
            consecutiveSameAttack++;
        } else {
            lastAttackType = chosen;
            consecutiveSameAttack = 1;
        }

        switch (chosen) {
            case DASH -> {
                dashChainAvailable = phase2;
                if (phase2 && attackCycleCounter % 2 == 1) {
                    state = State.HOP_FEINT;
                    stateTimer = 0.22f;
                } else {
                    state = State.DASH_WINDUP;
                    stateTimer = phase2 ? 0.55f : 0.65f;
                }
            }
            case SHOCKWAVE -> {
                state = State.SHOCKWAVE_WINDUP;
                stateTimer = phase2 ? 0.62f : 0.75f;
            }
            case LEAP_SLAM -> {
                state = State.LEAP_SLAM_ASCEND;
                stateTimer = 0.45f;
            }
        }
    }

    private void spawnSecondStaggeredWave() {
        float centerX = getCenterX();
        float waveSpeed = 14.8f;
        shockwaves.add(new Shockwave(centerX - 0.75f, arenaFloorY, 1.5f, 1.75f, -waveSpeed, 2.4f));
        shockwaves.add(new Shockwave(centerX - 0.75f, arenaFloorY, 1.5f, 1.75f, waveSpeed, 2.4f));
        GameEventBus.getInstance().publish(GameEventBus.GameEvent.BOSS_SHOCKWAVE, this);
    }

    private void triggerArenaTremor(float worldX) {
        this.pendingTremorX = worldX;
    }

    private void checkPhase2Transition() {
        if (!phase2 && isAlive() && state != State.DEFEATED && hp <= maxHP * 0.5f) {
            phase2 = true;
            pendingPhase2RoarEvent = true;
            state = State.PHASE_ROAR;
            stateTimer = 0.65f;
            dazedHitsTaken = 0;
            dashChainAvailable = false;
            secondWavePending = false;
            secondWaveDelay = 0f;
            y = arenaFloorY;
        }
    }

    private void triggerDefensiveBreakout() {
        dazedHitsTaken = 0;
        float centerX = getCenterX();
        float shortSpeed = phase2 ? 12.5f : 10.5f;
        shockwaves.add(new Shockwave(centerX - 0.6f, arenaFloorY, 1.2f, 1.0f, -shortSpeed, 0.85f));
        shockwaves.add(new Shockwave(centerX - 0.6f, arenaFloorY, 1.2f, 1.0f, shortSpeed, 0.85f));
        GameEventBus.getInstance().publish(GameEventBus.GameEvent.BOSS_SHOCKWAVE, this);
        state = State.DEFENSIVE_HOP;
        stateTimer = 0.32f;
    }

    private void updateShockwaves(float dt) {
        Iterator<Shockwave> it = shockwaves.iterator();
        while (it.hasNext()) {
            Shockwave sw = it.next();
            sw.x += sw.vx * dt;
            sw.life -= dt;
            if (sw.life <= 0f || sw.x < arenaMinX - 2f || sw.x > arenaMaxX + 2f) {
                sw.active = false;
                it.remove();
            }
        }
    }

    private void clampToArena() {
        x = MathUtils.clamp(x, arenaMinX + 0.1f, arenaMaxX - width - 0.1f);
        if (y < arenaFloorY) {
            y = arenaFloorY;
        }
    }

    private void enterDazed(float duration) {
        state = State.DAZED;
        stateTimer = phase2 ? duration * 0.75f : duration;
        dazedHitsTaken = 0;
        dashChainAvailable = false;
        GameEventBus.getInstance().publish(GameEventBus.GameEvent.BOSS_DAZED, this);
    }

    @Override
    public boolean takeDamage(int amount) {
        if (state == State.PHASE_ROAR || state == State.DEFEATED || !isAlive()) {
            return false;
        }
        boolean defeated = super.takeDamage(amount);
        if (!defeated) {
            checkPhase2Transition();
        }
        return defeated;
    }

    /**
     * Attempts to parry Wave Mantis's dash with the player's melee swing.
     * @return true if a parry occurred.
     */
    public boolean tryParry(Rectangle swingRect) {
        if (state == State.DASH_ATTACK && swingRect != null && swingRect.overlaps(getCoreHitbox())) {
            hitFlashTimer = 0.25f;
            enterDazed(3.8f);
            GameEventBus.getInstance().publish(GameEventBus.GameEvent.BOSS_PARRIED, this);
            return true;
        }
        return false;
    }

    /**
     * Called when a falling stalactite strikes Wave Mantis.
     */
    public boolean onStalactiteHit() {
        if (state == State.DEFEATED || state == State.PHASE_ROAR || !isAlive()) return false;
        int dmg = (state == State.DAZED) ? 35 : 12;
        hitFlashTimer = 0.22f;
        boolean defeated = takeDamage(dmg);
        if (defeated) {
            onDefeated();
        }
        return true;
    }

    /**
     * Called when the player's sword swing hits Wave Mantis while dazed.
     */
    public boolean onPlayerSwingHit() {
        if (state != State.DAZED || swingHurtCooldown > 0f || !isAlive()) return false;
        swingHurtCooldown = 0.28f;
        hitFlashTimer = 0.12f;
        dazedHitsTaken++;
        boolean defeated = takeDamage(8);
        if (defeated) {
            onDefeated();
            return true;
        }
        // Cap melee punish window so boss cannot be stunlocked to death in one opening
        int maxDazedHits = phase2 ? 2 : 3;
        if (state == State.DAZED && dazedHitsTaken >= maxDazedHits) {
            triggerDefensiveBreakout();
        }
        return true;
    }

    private void onDefeated() {
        state = State.DEFEATED;
        secondWavePending = false;
        shockwaves.clear();
        GameEventBus.getInstance().publish(GameEventBus.GameEvent.BOSS_DEFEATED, this);
    }

    public State getState() { return state; }
    public List<Shockwave> getShockwaves() { return shockwaves; }
    public float getCenterX() { return x + width * 0.5f; }
    public float getCenterY() { return y + height * 0.5f; }
    public float getArenaFloorY() { return arenaFloorY; }
    public boolean isPhase2() { return phase2; }
    public int getDazedHitsTaken() { return dazedHitsTaken; }

    public boolean consumePhase2RoarEvent() {
        if (!pendingPhase2RoarEvent) return false;
        pendingPhase2RoarEvent = false;
        return true;
    }

    public float consumeArenaTremorX() {
        float val = pendingTremorX;
        pendingTremorX = Float.NaN;
        return val;
    }

    public void setArenaBounds(float minX, float maxX) {
        this.arenaMinX = minX;
        this.arenaMaxX = maxX;
    }

    public void render(SpriteBatch batch, Texture blockTexture) {
        if (batch == null) return;
        prevBatchColor.set(batch.getColor());
        AssetManager assets = AssetManager.getInstance();
        Animation<TextureRegion> crescentAnim = assets.getBulletAnimation("bullet_green_crescent");
        Animation<TextureRegion> greenOrbAnim = assets.getBulletAnimation("bullet_green_orb");
        Animation<TextureRegion> greenStarAnim = assets.getBulletAnimation("bullet_green_star");

        // Render active shockwaves with Green Effect & Bullet 16x16 crescent arcs (fallback to blocks)
        for (Shockwave sw : shockwaves) {
            if (crescentAnim != null) {
                float elapsed = Math.max(0f, sw.maxLife - sw.life);
                TextureRegion arcFrame = crescentAnim.getKeyFrame(elapsed, true);
                if (greenOrbAnim != null) {
                    TextureRegion orbFrame = greenOrbAnim.getKeyFrame(elapsed, true);
                    float trailX = sw.x + sw.width * 0.5f - Math.signum(sw.vx) * 0.55f;
                    if (phase2) {
                        batch.setColor(1.0f, 0.45f, 0.55f, 0.70f);
                    } else {
                        batch.setColor(0.85f, 1.0f, 0.90f, 0.65f);
                    }
                    batch.draw(orbFrame, trailX - 0.35f, sw.y + 0.15f, 0.70f, 0.70f);
                }
                float drawW = sw.width * 1.15f;
                float drawH = sw.height * 1.35f;
                float cx = sw.x + sw.width * 0.5f;
                float cy = sw.y + drawH * 0.45f;
                float scaleX = (sw.vx < 0f) ? -1f : 1f;
                if (phase2) {
                    batch.setColor(1.0f, 0.72f, 0.76f, 1.0f);
                } else {
                    batch.setColor(Color.WHITE);
                }
                batch.draw(
                    arcFrame,
                    cx - drawW * 0.5f, cy - drawH * 0.5f,
                    drawW * 0.5f, drawH * 0.5f,
                    drawW, drawH,
                    scaleX, 1f, 0f
                );
            } else if (blockTexture != null) {
                batch.setColor(phase2 ? bodyPhase2Crimson : shockwaveColor);
                batch.draw(blockTexture, sw.x, sw.y, sw.width, sw.height);
                batch.setColor(1.0f, 1.0f, 1.0f, 0.85f);
                batch.draw(blockTexture, sw.x + 0.2f, sw.y + 0.2f, sw.width - 0.4f, sw.height * 0.45f);
            }
        }

        if (state == State.DEFEATED || !isAlive()) {
            batch.setColor(prevBatchColor);
            return;
        }

        // Aerial Dive-Slam vertical crimson telegraph beam during LEAP_SLAM_LOCK
        if (state == State.LEAP_SLAM_LOCK && blockTexture != null) {
            float beamH = Math.max(0.5f, (y + height * 0.5f) - arenaFloorY);
            float beamPulse = 0.65f + 0.35f * MathUtils.sin(animTime * 28f);
            float beamX = getCenterX();
            batch.setColor(0.95f, 0.14f, 0.24f, 0.32f * beamPulse);
            batch.draw(blockTexture, beamX - 0.75f, arenaFloorY, 1.50f, beamH);
            batch.setColor(1.0f, 0.35f, 0.42f, 0.75f * beamPulse);
            batch.draw(blockTexture, beamX - 0.22f, arenaFloorY, 0.44f, beamH);
            batch.setColor(1.0f, 0.92f, 0.94f, 0.90f * beamPulse);
            batch.draw(blockTexture, beamX - 0.08f, arenaFloorY, 0.16f, beamH);
        }

        // Determine sprite tint based on state, hit flash & Phase 2 crimson enrage shift
        Color drawColor = bodyNormal;
        if (hitFlashTimer > 0f) {
            drawColor = Color.WHITE;
        } else if (state == State.SLEEPING) {
            drawColor = bodySleeping;
        } else if (state == State.PHASE_ROAR) {
            drawColor = ((int) (stateTimer * 24f) % 2 == 0) ? Color.WHITE : bodyPhaseRoar;
        } else if (state == State.SHOCKWAVE_WINDUP || state == State.SHOCKWAVE_RECOVER) {
            drawColor = bodyWindupShock;
        } else if (state == State.DASH_WINDUP) {
            // Rapid sunlit amber-gold telegraph pulse for parry timing
            drawColor = ((int) (stateTimer * 20f) % 2 == 0) ? Color.WHITE : bodyWindupDash;
        } else if (state == State.DASH_ATTACK) {
            drawColor = bodyDash;
        } else if (state == State.LEAP_SLAM_LOCK || state == State.LEAP_SLAM_DROP) {
            drawColor = bodyLeapLock;
        } else if (state == State.DAZED) {
            drawColor = bodyDazed;
        }

        // Persistent Phase 2 crimson-tinted pulse accent (zero allocations via scratchColor)
        if (phase2 && hitFlashTimer <= 0f && state != State.SLEEPING && state != State.DAZED) {
            float enragePulse = 0.28f + 0.18f * (0.5f + 0.5f * MathUtils.sin(animTime * 12f));
            scratchColor.set(drawColor).lerp(bodyPhase2Crimson, enragePulse);
            drawColor = scratchColor;
        }

        Animation<TextureRegion> bodyWalkAnim = assets.getMantisBodyWalkAnim();
        Animation<TextureRegion> headAnim = assets.getMantisHeadAnim();
        Animation<TextureRegion> tailAttackAnim = assets.getMantisTailAttackAnim();
        TextureRegion tailSilentRegion = assets.getMantisTailSilentRegion();

        if (bodyWalkAnim != null) {
            // Native boss tutorial/ sheets face LEFT (facing == -1); mirror when facing RIGHT
            float dirSign = (facing > 0) ? -1f : 1f;
            float phasePulseScale = phase2 ? (1.0f + 0.03f * MathUtils.sin(animTime * 14f)) : 1.0f;
            float drawW = 4.65f * phasePulseScale;
            float drawH = 3.10f * phasePulseScale;
            float crouchScaleY = (state == State.DASH_WINDUP || state == State.HOP_FEINT) ? 0.90f : 1.0f;
            float dazedWobbleX = (state == State.DAZED) ? MathUtils.sin(animTime * 16f) * 0.08f : 0f;
            float roarShakeX = (state == State.PHASE_ROAR) ? MathUtils.sin(animTime * 42f) * 0.12f : 0f;
            float baseCenterX = getCenterX() + dazedWobbleX + roarShakeX;
            float baseFloorY = y - 0.06f;

            // Select body walk frame
            float animSpeedMul = phase2 ? 1.35f : 1.0f;
            TextureRegion bodyFrame;
            if (state == State.DASH_ATTACK) {
                bodyFrame = bodyWalkAnim.getKeyFrame(animTime * 2.4f * animSpeedMul, true);
            } else if (state == State.STALK || state == State.LEAP_SLAM_ASCEND) {
                bodyFrame = bodyWalkAnim.getKeyFrame(animTime * animSpeedMul, true);
            } else {
                bodyFrame = bodyWalkAnim.getKeyFrame(0f, false);
            }

            // Select tail frame (active snapping pincer during windups/attacks, resting otherwise)
            TextureRegion tailFrame;
            boolean attackingTail = (state == State.DASH_WINDUP
                || state == State.DASH_ATTACK
                || state == State.SHOCKWAVE_WINDUP
                || state == State.SHOCKWAVE_RECOVER
                || state == State.PHASE_ROAR
                || state == State.LEAP_SLAM_LOCK
                || state == State.LEAP_SLAM_DROP);
            if (attackingTail && tailAttackAnim != null) {
                tailFrame = tailAttackAnim.getKeyFrame(animTime * 1.4f * animSpeedMul, true);
            } else {
                tailFrame = (tailSilentRegion != null)
                    ? tailSilentRegion
                    : (tailAttackAnim != null ? tailAttackAnim.getKeyFrame(0f, false) : null);
            }

            // Select head frame (0 = calm, 1 = growl, 2 = roaring)
            TextureRegion headFrame = null;
            if (headAnim != null) {
                TextureRegion[] headFrames = headAnim.getKeyFrames();
                if (headFrames.length > 0) {
                    int headIdx = 0;
                    if (state == State.DASH_WINDUP || state == State.DASH_ATTACK || state == State.SHOCKWAVE_WINDUP
                        || state == State.PHASE_ROAR || state == State.LEAP_SLAM_LOCK || state == State.LEAP_SLAM_DROP) {
                        headIdx = Math.min(2, headFrames.length - 1);
                    } else if (state == State.SHOCKWAVE_RECOVER || state == State.HOP_FEINT || state == State.DEFENSIVE_HOP) {
                        headIdx = Math.min(1, headFrames.length - 1);
                    }
                    headFrame = headFrames[headIdx];
                }
            }

            batch.setColor(drawColor);

            // 1. Tail (back layer, arched over rear of body)
            if (tailFrame != null) {
                float tailOffX = 0.42f * dirSign;
                float tailOffY = 0.52f * crouchScaleY;
                drawMantisPart(batch, tailFrame, baseCenterX + tailOffX, baseFloorY + tailOffY, drawW, drawH, dirSign, crouchScaleY);
            }

            // 2. Body (middle layer, anchored flush to arenaFloorY)
            drawMantisPart(batch, bodyFrame, baseCenterX, baseFloorY, drawW, drawH, dirSign, crouchScaleY);

            // 3. Head (front layer, mounted on front shoulders)
            if (headFrame != null) {
                float headOffX = -0.98f * dirSign;
                float headOffY = 0.36f * crouchScaleY;
                drawMantisPart(batch, headFrame, baseCenterX + headOffX, baseFloorY + headOffY, drawW, drawH, dirSign, crouchScaleY);
            }
        } else if (blockTexture != null) {
            // Headless / fallback rectangle rendering
            batch.setColor(drawColor);
            batch.draw(blockTexture, x, y, width, height);

            batch.setColor(0.90f, 0.98f, 0.92f, 0.9f);
            float armX = (facing > 0) ? (x + width - 0.1f) : (x - 0.7f);
            batch.draw(blockTexture, armX, y + height * 0.45f, 0.8f, 0.35f);
        }

        if (state == State.SHOCKWAVE_WINDUP && greenOrbAnim != null) {
            TextureRegion chargeOrb = greenOrbAnim.getKeyFrame(stateTimer, true);
            float chargeSize = 1.15f + 0.25f * MathUtils.sin(stateTimer * 18f);
            batch.setColor(Color.WHITE);
            batch.draw(chargeOrb, getCenterX() - chargeSize * 0.5f, y + height * 0.25f, chargeSize, chargeSize);
        }

        // Dazed indicator orbiting star/bars above head
        if (state == State.DAZED) {
            float wobble = MathUtils.sin(stateTimer * 12f) * 0.55f;
            if (greenStarAnim != null) {
                TextureRegion starFrame = greenStarAnim.getKeyFrame(stateTimer, true);
                batch.setColor(Color.WHITE);
                batch.draw(starFrame, getCenterX() + wobble - 0.32f, y + height + 0.20f, 0.64f, 0.64f);
            } else if (blockTexture != null) {
                batch.setColor(1.0f, 0.95f, 0.35f, 0.95f);
                batch.draw(blockTexture, getCenterX() + wobble - 0.2f, y + height + 0.35f, 0.4f, 0.22f);
            }
        }

        // Boss HP bar above head (when awake)
        if (state != State.SLEEPING && blockTexture != null) {
            float barW = 2.6f;
            float barH = 0.22f;
            float barX = getCenterX() - barW * 0.5f;
            float barY = y + height + 0.75f;
            float ratio = MathUtils.clamp((float) hp / (float) maxHP, 0f, 1f);

            batch.setColor(0.1f, 0.1f, 0.14f, 0.85f);
            batch.draw(blockTexture, barX, barY, barW, barH);
            batch.setColor(0.95f, 0.25f, 0.32f, 0.95f);
            batch.draw(blockTexture, barX + 0.04f, barY + 0.04f, (barW - 0.08f) * ratio, barH - 0.08f);
        }

        batch.setColor(prevBatchColor);
    }

    private void drawMantisPart(
        SpriteBatch batch,
        TextureRegion region,
        float centerX,
        float bottomY,
        float drawW,
        float drawH,
        float scaleX,
        float scaleY
    ) {
        batch.draw(
            region,
            centerX - drawW * 0.5f,
            bottomY,
            drawW * 0.5f,
            0f,
            drawW,
            drawH,
            scaleX,
            scaleY,
            0f
        );
    }
}
