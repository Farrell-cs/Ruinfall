package com.Ruinfall.frontend.input;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Vector2;
import com.Ruinfall.frontend.PlayerController;
import com.Ruinfall.frontend.commands.BombCommand;
import com.Ruinfall.frontend.commands.Command;
import com.Ruinfall.frontend.commands.DashCommand;
import com.Ruinfall.frontend.commands.GrappleCommand;
import com.Ruinfall.frontend.commands.JumpCommand;
import com.Ruinfall.frontend.commands.MoveCommand;
import com.Ruinfall.frontend.commands.SwingCommand;
import com.Ruinfall.frontend.commands.UltimateCommand;
import com.Ruinfall.frontend.core.MovementMath;
import com.Ruinfall.frontend.systems.GameSettings;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

public class PlayerInputHandler {
    private final Map<GameSettings.Action, Command> actionCommands = new EnumMap<>(GameSettings.Action.class);
    private final Vector2 rawMove = new Vector2();
    private int moveX;
    private int moveY;

    private boolean jumpHeld;
    private boolean grabActive;
    private boolean ultimatePressed;
    private boolean toggleDashesPressedThisFrame;
    private boolean debugCheatsEnabled = false;

    private float jumpBufferTimer;
    private float dashBufferTimer;
    private float grappleBufferTimer;
    private float swingBufferTimer;
    private float bombBufferTimer;
    private float ultimateBufferTimer;
    private boolean crouchDashBuffered;

    private float jumpBufferDuration = 0.10f;
    private float dashBufferDuration = 0.10f;
    private static final float ACTION_BUFFER_DURATION = 0.10f;

    public void configure(float jumpBuffer, float dashBuffer) {
        jumpBufferDuration = jumpBuffer;
        dashBufferDuration = dashBuffer;
    }

    public void update() {
        GameSettings settings = GameSettings.getInstance();
        int leftKey = settings.getKeybind(GameSettings.Action.MOVE_LEFT);
        int rightKey = settings.getKeybind(GameSettings.Action.MOVE_RIGHT);
        int jumpKey = settings.getKeybind(GameSettings.Action.JUMP);
        int dashKey = settings.getKeybind(GameSettings.Action.DASH);
        int swingKey = settings.getKeybind(GameSettings.Action.SWING);
        int grappleKey = settings.getKeybind(GameSettings.Action.GRAPPLE);
        int bombKey = settings.getKeybind(GameSettings.Action.DROP_BOMB);
        int ultimateKey = settings.getKeybind(GameSettings.Action.ULTIMATE);

        boolean left = Gdx.input.isKeyPressed(Input.Keys.LEFT) || Gdx.input.isKeyPressed(leftKey);
        boolean right = Gdx.input.isKeyPressed(Input.Keys.RIGHT) || Gdx.input.isKeyPressed(rightKey);
        boolean down = Gdx.input.isKeyPressed(Input.Keys.DOWN) || Gdx.input.isKeyPressed(Input.Keys.S);
        boolean up = Gdx.input.isKeyPressed(Input.Keys.UP) || Gdx.input.isKeyPressed(Input.Keys.W);

        moveX = (right ? 1 : 0) - (left ? 1 : 0);
        moveY = (up ? 1 : 0) - (down ? 1 : 0);
        rawMove.set(moveX, moveY);

        grabActive = Gdx.input.isKeyPressed(Input.Keys.SHIFT_LEFT) ||
                     Gdx.input.isKeyPressed(Input.Keys.SHIFT_RIGHT) ||
                     Gdx.input.isKeyPressed(Input.Keys.J) ||
                     Gdx.input.isKeyPressed(Input.Keys.L);

        boolean dedicatedJumpPressed = Gdx.input.isKeyJustPressed(jumpKey) ||
                                       Gdx.input.isKeyJustPressed(Input.Keys.SPACE) ||
                                       Gdx.input.isKeyJustPressed(Input.Keys.K);
        boolean upKeyJumpPressed = !grabActive &&
                                   (Gdx.input.isKeyJustPressed(Input.Keys.W) ||
                                    Gdx.input.isKeyJustPressed(Input.Keys.UP));
        boolean jumpPressed = dedicatedJumpPressed || upKeyJumpPressed;

        jumpHeld = Gdx.input.isKeyPressed(jumpKey) ||
                   Gdx.input.isKeyPressed(Input.Keys.SPACE) ||
                   Gdx.input.isKeyPressed(Input.Keys.W) ||
                   Gdx.input.isKeyPressed(Input.Keys.UP) ||
                   Gdx.input.isKeyPressed(Input.Keys.K);

        if (jumpPressed) {
            jumpBufferTimer = jumpBufferDuration;
        }

        boolean normalDash = Gdx.input.isKeyJustPressed(Input.Keys.X) ||
                            Gdx.input.isKeyJustPressed(dashKey) ||
                            Gdx.input.isKeyJustPressed(Input.Keys.U);

        boolean crouchDash = Gdx.input.isKeyJustPressed(Input.Keys.V) ||
                            Gdx.input.isKeyJustPressed(Input.Keys.CONTROL_LEFT);

        if (normalDash || crouchDash) {
            dashBufferTimer = dashBufferDuration;
            crouchDashBuffered = crouchDash;
        }

        boolean grappleJustPressed = Gdx.input.isKeyJustPressed(grappleKey) ||
                                     Gdx.input.isKeyJustPressed(Input.Keys.E);
        if (grappleJustPressed) {
            grappleBufferTimer = ACTION_BUFFER_DURATION;
        }

        boolean swingJustPressed = Gdx.input.isKeyJustPressed(swingKey) ||
                                   Gdx.input.isKeyJustPressed(Input.Keys.Z) ||
                                   Gdx.input.isButtonJustPressed(Input.Buttons.LEFT);
        if (swingJustPressed) {
            swingBufferTimer = ACTION_BUFFER_DURATION;
        }

        boolean bombJustPressed = Gdx.input.isKeyJustPressed(Input.Keys.B) ||
                                  Gdx.input.isKeyJustPressed(bombKey) ||
                                  Gdx.input.isButtonJustPressed(Input.Buttons.RIGHT);
        if (bombJustPressed) {
            bombBufferTimer = ACTION_BUFFER_DURATION;
        }

        ultimatePressed = Gdx.input.isKeyJustPressed(ultimateKey);
        if (ultimatePressed) {
            ultimateBufferTimer = 0.12f;
        }
        toggleDashesPressedThisFrame = debugCheatsEnabled && Gdx.input.isKeyJustPressed(Input.Keys.T);
    }

    public boolean isPauseJustPressed() {
        int pauseKey = GameSettings.getInstance().getKeybind(GameSettings.Action.PAUSE);
        return Gdx.input.isKeyJustPressed(pauseKey) || Gdx.input.isKeyJustPressed(Input.Keys.P);
    }

    public void tickBuffers(float dt) {
        if (jumpBufferTimer > 0.0f) {
            jumpBufferTimer = Math.max(0.0f, jumpBufferTimer - dt);
        }

        if (dashBufferTimer > 0.0f) {
            dashBufferTimer = Math.max(0.0f, dashBufferTimer - dt);
            if (dashBufferTimer <= 0.0f) {
                crouchDashBuffered = false;
            }
        }
        if (grappleBufferTimer > 0.0f) {
            grappleBufferTimer = Math.max(0.0f, grappleBufferTimer - dt);
        }
        if (swingBufferTimer > 0.0f) {
            swingBufferTimer = Math.max(0.0f, swingBufferTimer - dt);
        }
        if (bombBufferTimer > 0.0f) {
            bombBufferTimer = Math.max(0.0f, bombBufferTimer - dt);
        }
        if (ultimateBufferTimer > 0.0f) {
            ultimateBufferTimer = Math.max(0.0f, ultimateBufferTimer - dt);
        }
    }

    public boolean hasBufferedJump() {
        return jumpBufferTimer > 0.0f;
    }

    public boolean hasBufferedDash() {
        return dashBufferTimer > 0.0f;
    }

    public boolean consumeJumpBuffer() {
        if (jumpBufferTimer <= 0.0f) {
            return false;
        }
        jumpBufferTimer = 0.0f;
        return true;
    }

    public boolean consumeDashBuffer(boolean[] outCrouchDash) {
        if (dashBufferTimer <= 0.0f) {
            if (outCrouchDash != null && outCrouchDash.length > 0) outCrouchDash[0] = false;
            return false;
        }
        if (outCrouchDash != null && outCrouchDash.length > 0) {
            outCrouchDash[0] = crouchDashBuffered;
        }
        dashBufferTimer = 0.0f;
        crouchDashBuffered = false;
        return true;
    }

    public Vector2 getEightWayDashDirection(int fallbackFacing) {
        return MovementMath.quantizeEightWayAim(rawMove, fallbackFacing, 0.25f);
    }

    public int getMoveX() {
        return moveX;
    }

    public int getMoveY() {
        return moveY;
    }

    public Vector2 getRawMove() {
        return rawMove;
    }

    public boolean isJumpHeld() {
        return jumpHeld;
    }

    public boolean isGrabActive() {
        return grabActive;
    }

    public boolean isGrapplePressed() {
        return grappleBufferTimer > 0.0f;
    }

    public boolean consumeGrappleBuffer() {
        if (grappleBufferTimer <= 0.0f) {
            return false;
        }
        grappleBufferTimer = 0.0f;
        return true;
    }

    public boolean isSwingPressed() {
        return swingBufferTimer > 0.0f;
    }

    public boolean consumeSwingBuffer() {
        if (swingBufferTimer <= 0.0f) {
            return false;
        }
        swingBufferTimer = 0.0f;
        return true;
    }

    public boolean isBombPressed() {
        return bombBufferTimer > 0.0f;
    }

    public boolean consumeBombBuffer() {
        if (bombBufferTimer <= 0.0f) {
            return false;
        }
        bombBufferTimer = 0.0f;
        return true;
    }

    public boolean isDebugCheatsEnabled() {
        return debugCheatsEnabled;
    }

    public void setDebugCheatsEnabled(boolean debugCheatsEnabled) {
        this.debugCheatsEnabled = debugCheatsEnabled;
    }

    public boolean isUltimatePressed() {
        return ultimatePressed || ultimateBufferTimer > 0.0f;
    }

    public boolean consumeUltimatePressed() {
        if (!isUltimatePressed()) {
            return false;
        }
        ultimatePressed = false;
        ultimateBufferTimer = 0.0f;
        return true;
    }

    public boolean isToggleDashesPressedThisFrame() {
        return toggleDashesPressedThisFrame;
    }

    public void bindDefaultPlayerCommands(PlayerController player) {
        if (player == null) return;
        actionCommands.put(GameSettings.Action.MOVE_LEFT, new MoveCommand(player, -1, 0));
        actionCommands.put(GameSettings.Action.MOVE_RIGHT, new MoveCommand(player, 1, 0));
        actionCommands.put(GameSettings.Action.JUMP, new JumpCommand(player));
        actionCommands.put(GameSettings.Action.DASH, new DashCommand(player));
        actionCommands.put(GameSettings.Action.SWING, new SwingCommand(player.getSwingState(), player));
        actionCommands.put(GameSettings.Action.GRAPPLE, new GrappleCommand(player));
        actionCommands.put(GameSettings.Action.DROP_BOMB, new BombCommand(player));
        actionCommands.put(GameSettings.Action.ULTIMATE, new UltimateCommand(player));
    }

    public void bindCommand(GameSettings.Action action, Command command) {
        if (action == null) return;
        if (command == null) {
            actionCommands.remove(action);
        } else {
            actionCommands.put(action, command);
        }
    }

    public Command getCommand(GameSettings.Action action) {
        return action != null ? actionCommands.get(action) : null;
    }

    public Map<GameSettings.Action, Command> getActionCommands() {
        return Collections.unmodifiableMap(actionCommands);
    }

    public boolean executeCommand(GameSettings.Action action) {
        Command cmd = actionCommands.get(action);
        if (cmd == null) {
            return false;
        }
        cmd.execute();
        return true;
    }

    /**
     * Test/automation helper to inject directional and action inputs without a live Gdx window.
     */
    public void setMoveInputForTest(int moveX, int moveY) {
        this.moveX = Integer.compare(moveX, 0);
        this.moveY = Integer.compare(moveY, 0);
        this.rawMove.set(this.moveX, this.moveY);
    }

    public void triggerJumpForTest(boolean pressed) {
        this.jumpHeld = pressed;
        this.jumpBufferTimer = pressed ? jumpBufferDuration : 0.0f;
    }

    public void triggerGrappleForTest(boolean pressed) {
        this.grappleBufferTimer = pressed ? ACTION_BUFFER_DURATION : 0.0f;
    }

    public void triggerDashForTest(boolean crouchDash) {
        this.dashBufferTimer = dashBufferDuration;
        this.crouchDashBuffered = crouchDash;
    }

    public void triggerSwingForTest(boolean pressed) {
        this.swingBufferTimer = pressed ? ACTION_BUFFER_DURATION : 0.0f;
    }

    public void triggerBombForTest(boolean pressed) {
        this.bombBufferTimer = pressed ? ACTION_BUFFER_DURATION : 0.0f;
    }

    public void triggerUltimateForTest(boolean pressed) {
        this.ultimatePressed = pressed;
        this.ultimateBufferTimer = pressed ? 0.12f : 0.0f;
    }
}
