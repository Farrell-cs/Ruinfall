package com.Ruinfall.frontend;

import com.Ruinfall.frontend.commands.BombCommand;
import com.Ruinfall.frontend.commands.Command;
import com.Ruinfall.frontend.objects.Collidable;
import com.Ruinfall.frontend.objects.GameObject;
import com.Ruinfall.frontend.objects.Interactables.GrapplePoint;
import com.Ruinfall.frontend.objects.Interactables.PlayerBomb;
import com.Ruinfall.frontend.objects.Player;
import com.Ruinfall.frontend.states.*;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.Ruinfall.frontend.core.KinematicMotor2D;
import com.Ruinfall.frontend.core.MovementMath;
import com.Ruinfall.frontend.data.PlayerMovementStats;
import com.Ruinfall.frontend.input.PlayerInputHandler;
import com.Ruinfall.frontend.subsystems.DashManager;
import com.Ruinfall.frontend.subsystems.StaminaSystem;
import com.Ruinfall.frontend.systems.GameEventBus;
import com.Ruinfall.frontend.systems.GameSettings;
import com.Ruinfall.frontend.visuals.EffectManager;
import com.Ruinfall.frontend.visuals.GameHUD;
import java.util.List;

public class PlayerController extends GameObject implements Player {
    public enum JumpKind {
        GROUND,
        AIR_DOUBLE,
        WALL_KICK,
        NEUTRAL_WALL,
        CLIMB,
        SUPER,
        HYPER,
        WALLBOUNCE
    }

    public interface PlayerEventListener {
        void onJumped(JumpKind kind);
        void onDashed(Vector2 dir);
        void onLanded(float impactSpeed);
        void onRespawned();
    }

    private final PlayerMovementStats stats = new PlayerMovementStats();
    private final KinematicMotor2D motor = new KinematicMotor2D();
    private final PlayerInputHandler input = new PlayerInputHandler();
    private final StaminaSystem stamina = new StaminaSystem();
    private final DashManager dashes = new DashManager();
    private final PlayerStateMachine stateMachine = new PlayerStateMachine();

    private final NormalState normalState;
    private final ClimbState climbState;
    private final DashState dashState;
    private final SwingState swingState;
    private final GrappleState grappleState;

    private final Vector2 velocity = new Vector2();
    private int facingDirection = 1;
    private boolean hasPickaxe = true;

    private float coyoteTimer;
    private float varJumpTimer;
    private float varJumpSpeed;
    private float grabCooldownTimer;

    private final Vector2 lastDashDirection = new Vector2();
    private boolean lastDashWasDemodash;
    private final Vector2 spawnPosition = new Vector2(-10.5f, 5.2f);

    private int maxHp = 5;
    private int hp = 5;

    private int forcedMoveXDir;
    private float forcedMoveXTimer;
    private boolean wasGroundedLastStep;
    private boolean pendingAirborneUltra;
    private int pendingUltraSignX;
    private float grappleCoastTimer;
    private GrapplePoint nearbyGrapplePoint;
    private List<GrapplePoint> activeGrappleNetwork;

    private PlayerEventListener listener;
    private boolean canDash = true;
    private float movementSpeedMultiplier = 1.0f;

    private boolean bombsEnabled = true;
    private float bombCooldownDuration = 3.0f;
    private float bombCooldownTimer = 0.0f;
    private final int maxBombs = 5;
    private final int startingBombs = 3;
    private int bombAmmo = startingBombs;
    private float invulnerabilityTimer = 0.0f;
    private boolean dashInvulnerable = false;
    private boolean grabbedByBoss = false;
    private boolean introLocked = false;
    private boolean shieldActive = false;
    private boolean grappleMomentumActive = false;
    private int currentAirJumps = 1;
    private float ultimateCooldownTimer = 0.0f;
    private final Rectangle cachedSwingHitbox = new Rectangle();
    private final Vector2 scratchMoveInput = new Vector2();
    private final java.util.List<PlayerBomb> pendingDroppedBombs = new java.util.ArrayList<>();
    private final GameHUD.PlayerHudState hudStatePayload = new GameHUD.PlayerHudState();
    private boolean hudShowBombs = false;
    private boolean hudShowUltimate = false;
    private String hudUltKeyLabel = "R";

    public PlayerController() {
        normalState = new NormalState(this, stateMachine);
        climbState = new ClimbState(this, stateMachine);
        dashState = new DashState(this, stateMachine);
        swingState = new SwingState(this, stateMachine);
        grappleState = new GrappleState(this, stateMachine);

        applyConfiguration();
        stateMachine.initialize(normalState);
        input.bindDefaultPlayerCommands(this);
    }

    public void setEventListener(PlayerEventListener listener) {
        this.listener = listener;
    }

    public void applyConfiguration() {
        motor.configure(
            stats.normalColliderSize,
            stats.duckColliderSize,
            stats.cornerCorrectionDistance,
            stats.dashFloorPopDistance,
            stats.maxLiftBoostX,
            stats.maxLiftBoostY,
            stats.liftBoostGraceTime
        );

        input.configure(stats.jumpBufferTime, stats.dashBufferTime);

        stamina.configure(
            stats.climbMaxStamina,
            stats.climbUpCost,
            stats.climbStillCost,
            stats.climbJumpCost,
            stats.climbTiredThreshold
        );

        dashes.configure(
            stats.maxDashes,
            stats.dashCooldown,
            stats.dashRefillCooldown,
            stats.dashAttackTime,
            stats.dashFreezeTime
        );
    }

    public void updateInput() {
        updateInput(1.0f / 60.0f);
    }

    public void updateInput(float dt) {
        if (grabbedByBoss) {
            return;
        }
        if (introLocked) {
            input.clearAllInputs();
            return;
        }
        input.update();

        if (input.isToggleDashesPressedThisFrame()) {
            int nextMax = dashes.getMaxDashes() == 1 ? 2 : 1;
            dashes.setMaxDashes(nextMax);
        }

        if (stateMachine.getCurrentState() != null) {
            stateMachine.getCurrentState().logicUpdate(dt);
        }
    }

    public void stepPhysics(float dt) {
        if (grabbedByBoss) {
            tickMovementTimers(dt);
            return;
        }
        boolean wasFrozen = dashes.isFrozen();
        dashes.tick(dt);

        if (wasFrozen || dashes.isFrozen()) {
            return;
        }

        input.tickBuffers(dt);
        motor.tickTimers(dt);
        tickMovementTimers(dt);
        tryDropBomb();

        motor.updateGroundState(velocity.y);
        if (motor.isGrounded()) {
            coyoteTimer = stats.coyoteTime;
            stamina.refill();
            dashes.tryRefillOnGround();
            refillAirJumps();

            if (!wasGroundedLastStep) {
                handleLandingTransition();
            }
        }
        wasGroundedLastStep = motor.isGrounded();

        if (stateMachine.getCurrentState() != null) {
            stateMachine.getCurrentState().physicsUpdate(dt);
        }

        motor.setPreferredCeilingNudgeDir(Math.abs(velocity.x) > 0.1f ? (velocity.x > 0.0f ? 1 : -1) : 0);

        motor.move(velocity, dt, this::handleHorizontalCollision, this::handleVerticalCollision);

        if (motor.isGrounded()) {
            coyoteTimer = stats.coyoteTime;
            stamina.refill();
            dashes.tryRefillOnGround();
            refillAirJumps();

            if (!wasGroundedLastStep) {
                handleLandingTransition();
                wasGroundedLastStep = true;
            }
        }
    }

    public boolean tryStartDashFromBuffer() {
        if (!canDash || !input.hasBufferedDash() || !dashes.canDash()) {
            return false;
        }

        boolean[] crouchDash = new boolean[1];
        if (!input.consumeDashBuffer(crouchDash)) {
            return false;
        }

        if (!dashes.tryConsumeDash()) {
            return false;
        }

        clearPendingUltra();
        clearGrappleCoast();
        dashState.prepareDash(crouchDash[0]);
        stateMachine.changeState(dashState);
        return true;
    }

    public boolean tryStartGrapple() {
        if (!input.isGrapplePressed() || stateMachine.getCurrentState() == grappleState) {
            return false;
        }
        GrapplePoint target = (activeGrappleNetwork != null && !activeGrappleNetwork.isEmpty())
            ? refreshNearestEligibleGrapple()
            : nearbyGrapplePoint;
        if (target != null && target.canGrapple() && !target.isRecentlyUsed()) {
            input.consumeGrappleBuffer();
            input.consumeJumpBuffer();
            grappleState.prepareGrapple(target);
            stateMachine.changeState(grappleState);
            return true;
        }
        return false;
    }

    public boolean hasFullDashes() {
        return dashes.getCurrentDashes() >= dashes.getMaxDashes();
    }

    public void refillDashAndStamina() {
        dashes.forceRefill();
        stamina.refill();
    }

    public boolean hasPickaxe() {
        return hasPickaxe;
    }

    public void setHasPickaxe(boolean hasPickaxe) {
        this.hasPickaxe = hasPickaxe;
    }

    public boolean tryStartSwing() {
        if (!hasPickaxe) {
            return false;
        }
        if (input.isSwingPressed()) {
            input.consumeSwingBuffer();
            clearGrappleCoast();
            stateMachine.changeState(swingState);
            return true;
        }
        return false;
    }

    public boolean isBombsEnabled() {
        return bombsEnabled;
    }

    public void setBombsEnabled(boolean bombsEnabled) {
        this.bombsEnabled = bombsEnabled;
    }

    public PlayerBomb tryDropBomb() {
        if (!bombsEnabled || !canDropBomb() || !input.isBombPressed()) {
            return null;
        }
        input.consumeBombBuffer();
        Command bound = input.getCommand(GameSettings.Action.DROP_BOMB);
        PlayerBomb bomb = null;
        if (bound instanceof BombCommand bombCmd) {
            input.executeCommand(GameSettings.Action.DROP_BOMB);
            bomb = bombCmd.getSpawnedBomb();
        } else {
            BombCommand fallback = new BombCommand(this);
            fallback.execute();
            bomb = fallback.getSpawnedBomb();
        }
        if (bomb != null) {
            bombAmmo = Math.max(0, bombAmmo - 1);
            bombCooldownTimer = bombCooldownDuration;
            pendingDroppedBombs.add(bomb);
            notifyHudObservers();
        }
        return bomb;
    }

    public boolean canDropBomb() {
        return bombsEnabled && bombAmmo > 0 && bombCooldownTimer <= 0.0f;
    }

    public int getBombAmmo() {
        return bombAmmo;
    }

    public int getMaxBombs() {
        return maxBombs;
    }

    public void addBombAmmo(int amount) {
        if (amount > 0) {
            bombAmmo = Math.min(maxBombs, bombAmmo + amount);
            notifyHudObservers();
        }
    }

    public void setBombAmmo(int ammo) {
        this.bombAmmo = Math.max(0, Math.min(maxBombs, ammo));
        notifyHudObservers();
    }

    public float getBombCooldownRemaining() {
        return bombCooldownTimer;
    }

    public float getBombCooldownDuration() {
        return bombCooldownDuration;
    }

    public float getBombCooldownProgress() {
        if (bombCooldownDuration <= 0.0f) return 1.0f;
        return 1.0f - Math.max(0.0f, Math.min(1.0f, bombCooldownTimer / bombCooldownDuration));
    }

    public void resetBombCooldown() {
        bombCooldownTimer = 0.0f;
    }

    public java.util.List<PlayerBomb> drainDroppedBombs() {
        if (pendingDroppedBombs.isEmpty()) {
            return java.util.Collections.emptyList();
        }
        java.util.List<PlayerBomb> drained = new java.util.ArrayList<>(pendingDroppedBombs);
        pendingDroppedBombs.clear();
        return drained;
    }

    public boolean isInvulnerable() {
        return grabbedByBoss || introLocked || invulnerabilityTimer > 0.0f || dashInvulnerable;
    }

    public boolean isIntroLocked() {
        return introLocked;
    }

    public void setIntroLocked(boolean introLocked) {
        this.introLocked = introLocked;
        if (introLocked) {
            input.clearAllInputs();
        }
    }

    public boolean isGrabbedByBoss() {
        return grabbedByBoss;
    }

    public void setGrabbedByBoss(boolean grabbed) {
        this.grabbedByBoss = grabbed;
        if (grabbed) {
            velocity.setZero();
            cancelVarJump();
            clearPendingUltra();
            forcedMoveXTimer = 0.0f;
            dashInvulnerable = false;
            motor.setDucking(false);
            if (stateMachine.getCurrentState() != normalState) {
                stateMachine.changeState(normalState);
            }
            triggerInvulnerability(0.85f);
        }
    }

    public void snapToBossMouth(float mouthX, float mouthY) {
        velocity.setZero();
        motor.teleport(mouthX, mouthY);
    }

    public boolean isDashInvulnerable() {
        return dashInvulnerable;
    }

    public void setDashInvulnerable(boolean dashInvulnerable) {
        this.dashInvulnerable = dashInvulnerable;
    }

    public boolean hasShield() {
        return shieldActive;
    }

    public void activateShield() {
        this.shieldActive = true;
        notifyHudObservers();
    }

    public void clearShield() {
        this.shieldActive = false;
        notifyHudObservers();
    }

    public float getInvulnerabilityTimer() {
        return invulnerabilityTimer;
    }

    public void triggerInvulnerability(float duration) {
        invulnerabilityTimer = Math.max(invulnerabilityTimer, duration);
    }

    public void clearInvulnerability() {
        invulnerabilityTimer = 0.0f;
    }

    public boolean isGrappleMomentumActive() {
        return grappleMomentumActive;
    }

    public void setGrappleMomentumActive(boolean active) {
        this.grappleMomentumActive = active;
    }

    public void recordDashLaunch(Vector2 dir, boolean wasDemodash) {
        lastDashDirection.set(dir);
        lastDashWasDemodash = wasDemodash;
        if (listener != null) {
            listener.onDashed(dir);
        }
    }

    public boolean canAirJump() {
        return currentAirJumps > 0;
    }

    public void refillAirJumps() {
        currentAirJumps = stats.maxAirJumps;
    }

    public int getCurrentAirJumps() {
        return currentAirJumps;
    }

    public int getMaxAirJumps() {
        return stats.maxAirJumps;
    }

    public void performAirDoubleJump() {
        if (currentAirJumps <= 0) {
            return;
        }
        currentAirJumps--;
        input.consumeJumpBuffer();
        coyoteTimer = 0.0f;
        motor.setDucking(false);

        int moveX = getEffectiveMoveX();
        float vx = velocity.x;
        if (moveX != 0) {
            vx = (Math.signum(vx) == moveX && Math.abs(vx) > stats.maxRun)
                ? vx
                : moveX * Math.max(Math.abs(vx), stats.maxRun * 0.88f);
        }
        float vy = stats.airJumpSpeed;

        velocity.set(vx, vy);
        varJumpSpeed = vy;
        varJumpTimer = stats.varJumpTime * 0.85f;

        if (listener != null) {
            listener.onJumped(JumpKind.AIR_DOUBLE);
        }
    }

    public void performGroundJump() {
        input.consumeJumpBuffer();
        coyoteTimer = 0.0f;
        motor.setDucking(false);

        Vector2 lift = motor.getClampedLiftBoost();
        int moveX = getEffectiveMoveX();

        float vx = velocity.x + moveX * stats.jumpHBoost + lift.x;
        float vy = stats.jumpSpeed + lift.y;

        velocity.set(vx, vy);
        varJumpSpeed = vy;
        varJumpTimer = stats.varJumpTime;

        if (listener != null) {
            listener.onJumped(JumpKind.GROUND);
        }
    }

    public void performSuperOrHyperJump(boolean isHyper) {
        input.consumeJumpBuffer();
        coyoteTimer = 0.0f;
        dashes.cancelDashAttack();
        clearPendingUltra();

        if (input.getMoveX() != 0) {
            setFacing(input.getMoveX());
        }

        float vx = facingDirection * stats.superJumpH;
        float vy = stats.superJumpSpeed;

        if (isHyper) {
            vx *= stats.hyperJumpHMult;
            vy *= stats.hyperJumpVertMult;
            motor.setDucking(true);
        } else {
            motor.setDucking(false);
        }

        Vector2 lift = motor.getClampedLiftBoost();
        vx += lift.x;
        vy += lift.y;

        velocity.set(vx, vy);
        varJumpSpeed = vy;
        varJumpTimer = stats.varJumpTime;

        if (listener != null) {
            listener.onJumped(isHyper ? JumpKind.HYPER : JumpKind.SUPER);
        }
    }

    public void performWallJump(int pushDir) {
        input.consumeJumpBuffer();
        coyoteTimer = 0.0f;
        motor.setDucking(false);
        setGrabCooldown(0.12f);

        boolean isNeutral = input.getMoveX() == 0;
        if (!isNeutral) {
            forceMoveX(pushDir, stats.wallJumpForceTime);
            setFacing(pushDir);
        }

        Vector2 lift = motor.getClampedLiftBoost();
        float vx = pushDir * stats.wallJumpHSpeed + lift.x;
        float vy = stats.jumpSpeed + lift.y;

        velocity.set(vx, vy);
        varJumpSpeed = vy;
        varJumpTimer = stats.varJumpTime;

        if (listener != null) {
            listener.onJumped(isNeutral ? JumpKind.NEUTRAL_WALL : JumpKind.WALL_KICK);
        }
    }

    public void performClimbJump(int wallDir) {
        input.consumeJumpBuffer();
        coyoteTimer = 0.0f;
        stamina.drainClimbJump();
        setGrabCooldown(0.10f);

        Vector2 lift = motor.getClampedLiftBoost();
        float vx = velocity.x + lift.x;
        float vy = stats.jumpSpeed + lift.y;

        velocity.set(vx, vy);
        varJumpSpeed = vy;
        varJumpTimer = stats.varJumpTime;

        if (listener != null) {
            listener.onJumped(JumpKind.CLIMB);
        }
    }

    public void performWallbounce(int pushDir) {
        input.consumeJumpBuffer();
        coyoteTimer = 0.0f;
        dashes.cancelDashAttack();
        forcedMoveXTimer = 0.0f;
        motor.setDucking(false);
        setFacing(pushDir);

        Vector2 lift = motor.getClampedLiftBoost();
        float vx = pushDir * stats.superWallJumpH + lift.x;
        float vy = stats.superWallJumpSpeed + lift.y;

        velocity.set(vx, vy);
        varJumpSpeed = vy;
        varJumpTimer = stats.superWallJumpVarTime;

        if (listener != null) {
            listener.onJumped(JumpKind.WALLBOUNCE);
        }
    }

    public void setSpawnPosition(float x, float y) {
        spawnPosition.set(x, y);
    }

    public Vector2 getSpawnPosition() {
        return spawnPosition;
    }

    public void respawnAt(float x, float y) {
        setSpawnPosition(x, y);
        respawn();
    }

    public void respawn() {
        velocity.setZero();
        cancelVarJump();
        clearPendingUltra();
        clearGrappleCoast();
        forcedMoveXTimer = 0.0f;
        coyoteTimer = 0.0f;
        grabCooldownTimer = 0.0f;
        nearbyGrapplePoint = null;
        input.consumeJumpBuffer();
        input.consumeDashBuffer(null);
        input.consumeGrappleBuffer();
        input.consumeSwingBuffer();
        input.consumeBombBuffer();
        motor.setDucking(false);
        motor.teleport(spawnPosition.x, spawnPosition.y);
        motor.updateGroundState(0.0f);
        wasGroundedLastStep = motor.isGrounded();
        stamina.refill();
        dashes.forceRefill();
        dashes.cancelDashAttack();
        refillAirJumps();
        canDash = true;
        movementSpeedMultiplier = 1.0f;
        bombCooldownTimer = 0.0f;
        bombAmmo = startingBombs;
        invulnerabilityTimer = 0.0f;
        dashInvulnerable = false;
        grabbedByBoss = false;
        introLocked = false;
        shieldActive = false;
        resetGrappleNetworkCooldowns();
        nearbyGrapplePoint = null;
        grappleMomentumActive = false;
        pendingDroppedBombs.clear();
        stateMachine.changeState(normalState);

        if (listener != null) {
            listener.onRespawned();
        }
    }

    public int getEffectiveMoveX() {
        return forcedMoveXTimer > 0.0f ? forcedMoveXDir : input.getMoveX();
    }

    public void forceMoveX(int dir, float duration) {
        forcedMoveXDir = dir;
        forcedMoveXTimer = duration;
    }

    public void setGrabCooldown(float duration) {
        grabCooldownTimer = Math.max(grabCooldownTimer, duration);
    }

    public void setFacing(int dir) {
        if (dir != 0) {
            facingDirection = dir > 0 ? 1 : -1;
        }
    }

    public void cancelVarJump() {
        varJumpTimer = 0.0f;
    }

    public void startVarJump(float speed, float duration) {
        varJumpSpeed = speed;
        varJumpTimer = duration;
    }

    public void startGrappleCoast(float duration) {
        grappleCoastTimer = Math.max(grappleCoastTimer, duration);
    }

    public void clearGrappleCoast() {
        grappleCoastTimer = 0.0f;
    }

    public boolean isGrappleCoasting() {
        return grappleCoastTimer > 0.0f;
    }

    public void markPendingAirborneUltra(int dirSignX) {
        pendingAirborneUltra = true;
        pendingUltraSignX = dirSignX;
    }

    public void clearPendingUltra() {
        pendingAirborneUltra = false;
    }

    private void tickMovementTimers(float dt) {
        if (coyoteTimer > 0.0f) {
            coyoteTimer = Math.max(0.0f, coyoteTimer - dt);
        }
        if (varJumpTimer > 0.0f) {
            varJumpTimer = Math.max(0.0f, varJumpTimer - dt);
        }
        if (forcedMoveXTimer > 0.0f) {
            forcedMoveXTimer = Math.max(0.0f, forcedMoveXTimer - dt);
        }
        if (grabCooldownTimer > 0.0f) {
            grabCooldownTimer = Math.max(0.0f, grabCooldownTimer - dt);
        }
        if (bombCooldownTimer > 0.0f) {
            bombCooldownTimer = Math.max(0.0f, bombCooldownTimer - dt);
        }
        if (invulnerabilityTimer > 0.0f) {
            invulnerabilityTimer = Math.max(0.0f, invulnerabilityTimer - dt);
        }
        if (ultimateCooldownTimer > 0.0f) {
            ultimateCooldownTimer = Math.max(0.0f, ultimateCooldownTimer - dt);
        }
        if (grappleCoastTimer > 0.0f) {
            grappleCoastTimer = Math.max(0.0f, grappleCoastTimer - dt);
        }
    }

    private void handleHorizontalCollision() {
        clearPendingUltra();
        clearGrappleCoast();
        velocity.x = 0.0f;
    }

    private void handleVerticalCollision() {
        if (velocity.y > 0.0f) {
            cancelVarJump();
        } else if (velocity.y < 0.0f && stateMachine.getCurrentState() == dashState) {
            dashState.onVerticalGroundHitDuringDash();
            return;
        }
        velocity.y = 0.0f;
    }

    private void handleLandingTransition() {
        float impactSpeed = Math.abs(velocity.y);
        if (pendingAirborneUltra &&
            (int) Math.signum(velocity.x) == pendingUltraSignX &&
            Math.abs(velocity.x) >= stats.maxRun) {
            velocity.x *= stats.ultraSpeedMult;
            motor.setDucking(true);
        }

        clearPendingUltra();
        if (!motor.isStandingOnOneWayPlatform()) {
            resetGrappleNetworkCooldowns();
        }
        if (listener != null) {
            listener.onLanded(impactSpeed);
        }
    }

    public PlayerMovementStats getStats() { return stats; }
    public KinematicMotor2D getMotor() { return motor; }
    public PlayerInputHandler getInput() { return input; }
    public StaminaSystem getStamina() { return stamina; }
    public DashManager getDashes() { return dashes; }
    public PlayerStateMachine getStateMachine() { return stateMachine; }
    public NormalState getNormalState() { return normalState; }
    public ClimbState getClimbState() { return climbState; }
    public DashState getDashState() { return dashState; }
    public Vector2 getVelocity() { return velocity; }
    public void setVelocity(float x, float y) { velocity.set(x, y); }
    public int getFacingDirection() { return facingDirection; }
    public float getCoyoteTimer() { return coyoteTimer; }
    public float getVarJumpTimer() { return varJumpTimer; }
    public float getVarJumpSpeed() { return varJumpSpeed; }
    public float getGrabCooldownTimer() { return grabCooldownTimer; }
    public Vector2 getLastDashDirection() { return lastDashDirection; }
    public boolean isLastDashDemodash() { return lastDashWasDemodash; }
    public SwingState getSwingState() { return swingState; }

    public boolean isSwinging() {
        return !grabbedByBoss && stateMachine.getCurrentState() == swingState;
    }

    /**
     * Populates {@code out} with the active broadened melee hitbox while swinging, or returns {@code null}.
     */
    public Rectangle getActiveSwingHitbox(Rectangle out) {
        if (!isSwinging()) {
            return null;
        }
        return swingState.computeSwingHitbox(out);
    }

    public Rectangle getActiveSwingHitbox() {
        return getActiveSwingHitbox(cachedSwingHitbox);
    }
    public GrappleState getGrappleState() { return grappleState; }
    public GrapplePoint getNearbyGrapplePoint() { return nearbyGrapplePoint; }
    public void setNearbyGrapplePoint(GrapplePoint point) { this.nearbyGrapplePoint = point; }
    public List<GrapplePoint> getGrappleNetwork() { return activeGrappleNetwork; }
    public void setGrappleNetwork(List<GrapplePoint> grapples) { this.activeGrappleNetwork = grapples; }

    public static GrapplePoint findNearestEligibleGrapple(List<GrapplePoint> grapples, float px, float py) {
        if (grapples == null || grapples.isEmpty()) {
            return null;
        }
        GrapplePoint bestCandidate = null;
        float bestDistSq = Float.MAX_VALUE;
        for (int i = 0, n = grapples.size(); i < n; i++) {
            GrapplePoint gp = grapples.get(i);
            if (gp == null || !gp.isActive()) {
                continue;
            }
            gp.checkPlayerRange(px, py);
            if (gp.getState() != GrapplePoint.GrappleState.ACTIVE
                && gp.canGrapple()
                && !gp.isRecentlyUsed()) {
                float distSq = gp.distanceSquaredTo(px, py);
                if (distSq < bestDistSq) {
                    bestDistSq = distSq;
                    bestCandidate = gp;
                }
            }
        }
        return bestCandidate;
    }

    public GrapplePoint refreshNearestEligibleGrapple() {
        if (activeGrappleNetwork == null || activeGrappleNetwork.isEmpty()) {
            if (nearbyGrapplePoint != null
                && (!nearbyGrapplePoint.isActive() || nearbyGrapplePoint.isRecentlyUsed() || !nearbyGrapplePoint.canGrapple())) {
                nearbyGrapplePoint.setTargeted(false);
                nearbyGrapplePoint = null;
            }
            return nearbyGrapplePoint;
        }

        Vector2 pos = motor.getPosition();
        float px = pos.x;
        float py = pos.y + motor.getCurrentColliderSize().y * 0.5f;
        GrapplePoint activeTarget = grappleState.getActiveTarget();
        GrapplePoint bestCandidate = null;
        float bestDistSq = Float.MAX_VALUE;

        for (int i = 0, n = activeGrappleNetwork.size(); i < n; i++) {
            GrapplePoint gp = activeGrappleNetwork.get(i);
            if (gp == null) {
                continue;
            }
            gp.checkPlayerRange(px, py);
            gp.setTargeted(false);
            if (gp.getState() != GrapplePoint.GrappleState.ACTIVE
                && gp.canGrapple()
                && !gp.isRecentlyUsed()) {
                float distSq = gp.distanceSquaredTo(px, py);
                if (distSq < bestDistSq) {
                    bestDistSq = distSq;
                    bestCandidate = gp;
                }
            }
        }

        if (activeTarget != null && activeTarget.getState() == GrapplePoint.GrappleState.ACTIVE) {
            activeTarget.setTargeted(true);
            nearbyGrapplePoint = activeTarget;
        } else if (bestCandidate != null) {
            bestCandidate.setTargeted(true);
            nearbyGrapplePoint = bestCandidate;
        } else {
            nearbyGrapplePoint = null;
        }
        return bestCandidate;
    }

    public void onGrappleReleased(GrapplePoint released) {
        if (nearbyGrapplePoint == released) {
            nearbyGrapplePoint = null;
        }
        if (activeGrappleNetwork != null && !activeGrappleNetwork.isEmpty()) {
            refreshNearestEligibleGrapple();
        }
    }

    public void resetGrappleNetworkCooldowns() {
        if (activeGrappleNetwork == null || activeGrappleNetwork.isEmpty()) {
            return;
        }
        for (int i = 0, n = activeGrappleNetwork.size(); i < n; i++) {
            GrapplePoint gp = activeGrappleNetwork.get(i);
            if (gp != null) {
                gp.resetCooldown();
            }
        }
    }
    public boolean isCanDash() { return canDash; }
    public void setCanDash(boolean canDash) { this.canDash = canDash; }
    public float getMovementSpeedMultiplier() { return movementSpeedMultiplier; }
    public void setMovementSpeedMultiplier(float multiplier) {
        this.movementSpeedMultiplier = Math.max(0.05f, multiplier);
    }

    public boolean isGrounded() {
        return motor.isGrounded();
    }

    public boolean isOverhangingLedge() {
        return motor.isOverhangingLedge(facingDirection);
    }

    public boolean isAtClimbWallTopLip() {
        if (stateMachine.getCurrentState() != climbState) {
            return false;
        }
        int wallDir = climbState.getWallDir() != 0 ? climbState.getWallDir() : facingDirection;
        return motor.isAtClimbWallTopLip(wallDir);
    }

    public Vector2 getPosition() {
        return motor.getPosition();
    }

    public Vector2 getMoveInput() {
        return scratchMoveInput.set(input.getMoveX(), input.getMoveY());
    }

    @Override
    public Rectangle getCoreHitbox() {
        Vector2 pos = motor.getPosition();
        Vector2 size = motor.getCurrentColliderSize();
        cachedCoreHitbox.set(pos.x - size.x * 0.5f, pos.y, size.x, size.y);
        return cachedCoreHitbox;
    }

    @Override
    public Rectangle getGrazeHitbox() {
        Rectangle core = getCoreHitbox();
        cachedGrazeHitbox.set(core.x - 0.2f, core.y - 0.2f, core.width + 0.4f, core.height + 0.4f);
        return cachedGrazeHitbox;
    }

    /**
     * Publishes updated player HUD telemetry via {@link GameEventBus.GameEvent#HUD_PLAYER_UPDATED}
     * without heap allocations so {@link GameHUD} updates via Observer pattern.
     */
    public void publishHudState(boolean showBombs, boolean showUltimate, String ultimateKeyLabel) {
        this.hudShowBombs = showBombs;
        this.hudShowUltimate = showUltimate;
        this.hudUltKeyLabel = ultimateKeyLabel != null ? ultimateKeyLabel : "R";
        notifyHudObservers();
    }

    public void notifyHudObservers() {
        hudStatePayload.hp = hp;
        hudStatePayload.maxHp = maxHp;
        hudStatePayload.dashes = dashes.getCurrentDashes();
        hudStatePayload.maxDashes = dashes.getMaxDashes();
        hudStatePayload.dashCooldownProgress = dashes.getCooldownProgress();
        hudStatePayload.showAirJump = true;
        hudStatePayload.airJumpReady = canAirJump();
        hudStatePayload.showBombs = hudShowBombs;
        hudStatePayload.bombAmmo = bombAmmo;
        hudStatePayload.maxBombs = maxBombs;
        hudStatePayload.bombCooldownProgress = bombAmmo > 0 ? getBombCooldownProgress() : 0f;
        hudStatePayload.shieldActive = shieldActive;
        hudStatePayload.showUltimate = hudShowUltimate;
        hudStatePayload.ultimateCooldownProgress = getUltimateCooldownProgress();
        hudStatePayload.ultimateCooldownRemaining = ultimateCooldownTimer;
        hudStatePayload.ultimateKeyLabel = hudUltKeyLabel;
        GameEventBus.getInstance().publish(GameEventBus.GameEvent.HUD_PLAYER_UPDATED, hudStatePayload);
    }

    public GameHUD.PlayerHudState getHudStatePayload() {
        return hudStatePayload;
    }

    public void setUltimateCooldownRemaining(float seconds) {
        this.ultimateCooldownTimer = Math.max(0.0f, seconds);
    }

    @Override
    public String getName() {
        return "Player";
    }

    public int getHp() {
        return hp;
    }

    public int getMaxHp() {
        return maxHp;
    }

    public void heal(int amount) {
        if (amount <= 0) return;
        hp = Math.min(maxHp, hp + amount);
        notifyHudObservers();
    }

    public void resetHealth() {
        hp = maxHp;
        resetUltimateCooldown();
        notifyHudObservers();
    }

    /**
     * Instantly kills the player regardless of remaining HP, shield, or dash i-frames
     * (used by lethal environmental hazards such as Stage 2 molten lava pits).
     */
    public void die() {
        hp = 0;
        shieldActive = false;
        invulnerabilityTimer = 0.0f;
        dashInvulnerable = false;
        notifyHudObservers();
    }

    public static final float SHOCKWAVE_ULTIMATE_COOLDOWN = 18.0f;
    public static final float SHOCKWAVE_ULTIMATE_RADIUS = 13.5f;

    public boolean canUseShockwaveUltimate(boolean unlocked) {
        return unlocked && isAlive() && ultimateCooldownTimer <= 0.0f;
    }

    public boolean tryTriggerShockwaveUltimate(boolean unlocked) {
        if (!canUseShockwaveUltimate(unlocked)) {
            return false;
        }
        ultimateCooldownTimer = SHOCKWAVE_ULTIMATE_COOLDOWN;
        notifyHudObservers();
        return true;
    }

    public float getUltimateCooldownRemaining() {
        return ultimateCooldownTimer;
    }

    public float getUltimateCooldownProgress() {
        return 1.0f - Math.max(0.0f, Math.min(1.0f, ultimateCooldownTimer / SHOCKWAVE_ULTIMATE_COOLDOWN));
    }

    public void resetUltimateCooldown() {
        ultimateCooldownTimer = 0.0f;
    }

    public boolean canDash() {
        return canDash;
    }

    public boolean isAlive() {
        return hp > 0;
    }

    @Override
    public void takeDamage(int damage) {
        tryTakeDamage(damage);
    }

    /**
     * Applies damage to the player and returns {@code true} only if HP actually decreased.
     * Returns {@code false} if ignored by invulnerability, intro lock, dash i-frames,
     * or absorbed by an active shield (which is cleanly deactivated on hit).
     */
    public boolean tryTakeDamage(int amount) {
        if (amount <= 0 || hp <= 0 || grabbedByBoss || introLocked) return false;
        // True dash invincibility: completely ignore damage without consuming active shield
        if (dashInvulnerable) return false;
        // Boss-arena mode: honor i-frames (boss-death grace, shield-break grace, post-hit grace)
        if (hitInvulnerabilityEnabled && invulnerabilityTimer > 0.0f) return false;

        if (shieldActive) {
            shieldActive = false;
            triggerInvulnerability(SHIELD_BREAK_INVULNERABILITY_SECONDS);
            float cx = motor.getPosition().x;
            float cy = motor.getPosition().y + motor.getCurrentColliderSize().y * 0.5f;
            EffectManager.getInstance();
            GameEventBus.getInstance().publish(
                GameEventBus.GameEvent.PLAYER_SHIELD_BROKEN,
                new EffectManager.PointPayload(cx, cy)
            );
            notifyHudObservers();
            return false;
        }

        int prevHp = hp;
        hp = Math.max(0, hp - amount);
        if (hitInvulnerabilityEnabled && hp > 0) {
            triggerInvulnerability(HIT_INVULNERABILITY_SECONDS);
        }
        notifyHudObservers();
        return hp < prevHp;
    }

    public static final float HIT_INVULNERABILITY_SECONDS = 0.8f;
    public static final float SHIELD_BREAK_INVULNERABILITY_SECONDS = 0.75f;
    private boolean hitInvulnerabilityEnabled = false;

    public void setHitInvulnerabilityEnabled(boolean enabled) {
        this.hitInvulnerabilityEnabled = enabled;
    }

    public boolean isHitInvulnerabilityEnabled() {
        return hitInvulnerabilityEnabled;
    }
}
