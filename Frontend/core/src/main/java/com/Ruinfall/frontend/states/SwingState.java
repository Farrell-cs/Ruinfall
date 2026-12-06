package com.Ruinfall.frontend.states;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.Ruinfall.frontend.PlayerController;
import com.Ruinfall.frontend.commands.Command;
import com.Ruinfall.frontend.commands.SwingCommand;
import com.Ruinfall.frontend.core.KinematicMotor2D;
import com.Ruinfall.frontend.data.PlayerMovementStats;
import com.Ruinfall.frontend.objects.enemies.Enemy;
import com.Ruinfall.frontend.systems.GameEventBus;
import com.Ruinfall.frontend.systems.GameSettings;

import java.util.HashSet;
import java.util.Set;

public class SwingState extends PlayerState {

    public enum SwingDirection {
        FRONT,
        UP,
        DOWN,
        DIAGONAL_UP,
        DIAGONAL_DOWN
    }

    private SwingDirection currentDirection = SwingDirection.FRONT;
    private final Vector2 swingVector = new Vector2();
    private final Vector2 hitboxOffset = new Vector2();

    // Tune these values or pull them from PlayerMovementStats
    private float swingDuration = 0.22f;
    private float swingTimer = 0f;
    private float reachDistance = 1.65f;
    private float pogoBounceVelocity = 18.0f;
    private boolean hasHitThisSwing = false;
    private int swingComboIndex = 0;
    private boolean hasSwungOnce = false;
    private final Set<Enemy> hitEnemies = new HashSet<>();

    private SwingCommand lastCommand;

    @Override
    public String getStateName() {
        return "Swing";
    }

    public SwingState(PlayerController player, PlayerStateMachine stateMachine) {
        super(player, stateMachine);
    }

    @Override
    public void enter() {
        swingTimer = 0f;
        hasHitThisSwing = false;
        hitEnemies.clear();
        if (hasSwungOnce) {
            swingComboIndex++;
        } else {
            hasSwungOnce = true;
        }

        determineSwingDirection();
        calculateHitboxOffset();

        Command bound = player.getInput().getCommand(GameSettings.Action.SWING);
        if (bound != null) {
            player.getInput().executeCommand(GameSettings.Action.SWING);
            if (bound instanceof SwingCommand sc) {
                lastCommand = sc;
            }
        } else {
            if (lastCommand == null) {
                lastCommand = new SwingCommand(this, player);
            }
            lastCommand.execute();
        }
    }

    @Override
    public void exit() {
        // Deactivate weapon hitbox when leaving the state
    }

    @Override
    public void logicUpdate(float dt) {
        // Swing duration and cancel windows run at fixed 60 Hz in physicsUpdate(dt)
    }

    @Override
    public void physicsUpdate(float dt) {
        swingTimer += dt;

        // Keep hitbox synced to the player as they move during the swing
        calculateHitboxOffset();

        if (swingTimer >= swingDuration) {
            transitionOut();
            return;
        }

        // After the active hit window, allow responsive dash, grapple, and grounded/coyote jump cancels
        if (swingTimer >= 0.11f) {
            if (player.tryStartDashFromBuffer()) {
                return;
            }
            if (player.tryStartGrapple()) {
                return;
            }
            if (player.getInput().hasBufferedJump() && (player.isGrounded() || player.getCoyoteTimer() > 0.0f)) {
                player.performGroundJump();
                transitionOut();
                return;
            }
        }

        // Allow the player to keep moving/falling normally while swinging
        PlayerMovementStats stats = player.getStats();
        boolean grounded = player.isGrounded();
        int effectiveMoveX = player.getEffectiveMoveX();

        if (effectiveMoveX != 0) {
            player.setFacing(effectiveMoveX);
        }

        float nextVx = com.Ruinfall.frontend.core.MovementMath.computeHorizontalVelocity(
            player.getVelocity().x,
            effectiveMoveX,
            stats.maxRun,
            stats.runAccel,
            stats.runReduce,
            stats.airMult,
            grounded,
            dt
        );
        player.getVelocity().x = nextVx;

        if (grounded && player.getVelocity().y <= 0.0f) {
            player.getVelocity().y = 0.0f;
        } else {
            float nextVy = com.Ruinfall.frontend.core.MovementMath.approach(
                player.getVelocity().y,
                -stats.maxFall,
                stats.gravity * dt
            );
            player.getVelocity().y = nextVy;
        }
    }

    /**
     * Resolves whether the player is swinging front, up, down, or diagonally
     * based on directional input and grounded state.
     */
    private void determineSwingDirection() {
        Vector2 input = player.getMoveInput();
        boolean isGrounded = player.isGrounded();
        int facingDir = player.getFacingDirection();

        float deadzone = 0.35f;
        boolean pressingUp = input.y > deadzone;
        boolean pressingDown = input.y < -deadzone;
        boolean pressingHorizontal = Math.abs(input.x) > deadzone;

        if (pressingHorizontal) {
            facingDir = input.x > 0 ? 1 : -1;
            player.setFacing(facingDir);
        }

        if (pressingUp && pressingHorizontal) {
            currentDirection = SwingDirection.DIAGONAL_UP;
            swingVector.set(facingDir, 1f).nor();
        } else if (pressingUp) {
            currentDirection = SwingDirection.UP;
            swingVector.set(0f, 1f);
        } else if (pressingDown && !isGrounded && pressingHorizontal) {
            currentDirection = SwingDirection.DIAGONAL_DOWN;
            swingVector.set(facingDir, -1f).nor();
        } else if (pressingDown && !isGrounded) {
            currentDirection = SwingDirection.DOWN;
            swingVector.set(0f, -1f);
        } else {
            currentDirection = SwingDirection.FRONT;
            swingVector.set(facingDir, 0f);
        }
    }

    /**
     * Computes the world-space position of the swing hitbox relative to the player's body center.
     */
    private void calculateHitboxOffset() {
        Vector2 pos = player.getPosition();
        Vector2 size = player.getMotor().getCurrentColliderSize();
        float centerY = pos.y + size.y * 0.5f;
        hitboxOffset.set(swingVector).scl(reachDistance).add(pos.x, centerY);
    }

    /**
     * Call this from your collision listener when the swing connects with an enemy, breakable, or hazard.
     */
    public void onSwingHit(boolean isPogoable) {
        if (hasHitThisSwing) return;
        hasHitThisSwing = true;

        // Apply upward pogo bounce if swinging downward or diagonally downward
        if (isPogoable && (currentDirection == SwingDirection.DOWN || currentDirection == SwingDirection.DIAGONAL_DOWN)) {
            float vx = player.getVelocity().x;
            if (currentDirection == SwingDirection.DIAGONAL_DOWN && Math.abs(swingVector.x) > 0.01f) {
                vx = -Math.signum(swingVector.x) * Math.max(Math.abs(vx), player.getStats().maxRun * 0.6f);
            }
            player.getVelocity().set(vx, pogoBounceVelocity);
            player.getDashes().forceRefill(); // Pogo refreshes Air Dash
            player.refillAirJumps();          // Pogo refreshes Air Double-Jump
            GameEventBus.getInstance().publish(GameEventBus.GameEvent.POGO_BOUNCE, player);
            System.out.println("[SwingState] POGO BOUNCE triggered! Velocity set to: " + pogoBounceVelocity);
        }
    }

    public boolean canHitEnemy(Enemy enemy) {
        return enemy != null && !hitEnemies.contains(enemy);
    }

    /**
     * Registers a single hit against an enemy for this swing activation, preventing
     * multi-segment double-hits while allowing independent pogo feedback.
     */
    public boolean registerEnemyHit(Enemy enemy, boolean isPogoable) {
        if (!canHitEnemy(enemy)) {
            return false;
        }
        hitEnemies.add(enemy);
        onSwingHit(isPogoable);
        return true;
    }

    public boolean hasHitThisSwing() {
        return hasHitThisSwing;
    }

    private void transitionOut() {
        stateMachine.changeState(player.getNormalState());
    }

    public SwingDirection getCurrentDirection() {
        return currentDirection;
    }

    public Vector2 getSwingVector() {
        return swingVector;
    }

    public Vector2 getHitboxOffset() {
        return hitboxOffset;
    }

    public float getPogoBounceVelocity() {
        return pogoBounceVelocity;
    }

    public void setPogoBounceVelocity(float pogoBounceVelocity) {
        this.pogoBounceVelocity = pogoBounceVelocity;
    }

    public float getSwingTimer() {
        return swingTimer;
    }

    public float getSwingDuration() {
        return swingDuration;
    }

    public float getSwingProgress() {
        return MathUtils.clamp(swingTimer / Math.max(0.001f, swingDuration), 0f, 1f);
    }

    public int getSwingComboIndex() {
        return swingComboIndex;
    }

    public SwingCommand getLastCommand() {
        return lastCommand;
    }

    /**
     * Populates {@code out} with the broadened directional melee hitbox anchored relative
     * to the player's body and facing direction with zero heap allocations.
     */
    public Rectangle computeSwingHitbox(Rectangle out) {
        Rectangle target = (out != null) ? out : new Rectangle();
        Vector2 pos = player.getPosition();
        Vector2 size = player.getMotor().getCurrentColliderSize();
        float centerY = pos.y + size.y * 0.5f;
        int facing = player.getFacingDirection();

        float w;
        float h;
        float cx;
        float cy;
        switch (currentDirection) {
            case UP -> {
                w = 2.35f;
                h = 2.20f;
                cx = pos.x;
                cy = centerY + 1.25f;
            }
            case DOWN -> {
                w = 2.55f;
                h = 2.15f;
                cx = pos.x;
                cy = pos.y + size.y * 0.25f - 0.85f;
            }
            case DIAGONAL_UP, DIAGONAL_DOWN -> {
                w = 2.45f;
                h = 2.25f;
                cx = pos.x + swingVector.x * 1.30f;
                cy = centerY + swingVector.y * 1.20f;
            }
            case FRONT -> {
                w = 2.40f;
                h = 2.15f;
                cx = pos.x + facing * 1.35f;
                cy = pos.y + size.y * 0.52f;
            }
            default -> {
                w = 2.40f;
                h = 2.15f;
                cx = pos.x + facing * 1.35f;
                cy = pos.y + size.y * 0.52f;
            }
        }
        return target.set(cx - w * 0.5f, cy - h * 0.5f, w, h);
    }
}
