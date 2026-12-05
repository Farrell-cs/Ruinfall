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
    public enum Profile { DEFAULT, PROLOGUE }

    private final Map<GameSettings.Action, Command> actionCommands = new EnumMap<>(GameSettings.Action.class);
    private final Vector2 rawMove = new Vector2();
    private final GamepadState gamepadState = new GamepadState();
    private Profile profile = Profile.DEFAULT;
    private int moveX;
    private int moveY;

    private boolean jumpHeld;
    private boolean grabActive;
    private boolean grapplePressed;
    private boolean swingPressed;
    private boolean bombPressed;
    private boolean ultimatePressed;
    private boolean toggleDashesPressedThisFrame;

    private float jumpBufferTimer;
    private float dashBufferTimer;
    private float ultimateBufferTimer;
    private boolean crouchDashBuffered;

    private float jumpBufferDuration = 0.10f;
    private float dashBufferDuration = 0.10f;

    public void setProfile(Profile profile) {
        this.profile = profile != null ? profile : Profile.DEFAULT;
    }

    public Profile getProfile() {
        return profile;
    }

    public void configure(float jumpBuffer, float dashBuffer) {
        jumpBufferDuration = jumpBuffer;
        dashBufferDuration = dashBuffer;
    }

    public void update() {
        if (profile == Profile.PROLOGUE) {
            updatePrologue();
            return;
        }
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

        boolean jumpPressed = Gdx.input.isKeyJustPressed(Input.Keys.W) ||
                              Gdx.input.isKeyJustPressed(jumpKey) ||
                              Gdx.input.isKeyJustPressed(Input.Keys.K);

        jumpHeld = Gdx.input.isKeyPressed(Input.Keys.C) ||
                   Gdx.input.isKeyPressed(jumpKey) ||
                   Gdx.input.isKeyPressed(Input.Keys.K);

        if (jumpPressed) {
            jumpBufferTimer = jumpBufferDuration;
        }

        boolean normalDash = Gdx.input.isKeyJustPressed(Input.Keys.X) ||
                            Gdx.input.isKeyJustPressed(dashKey) ||
                            Gdx.input.isKeyJustPressed(Input.Keys.J);

        boolean crouchDash = Gdx.input.isKeyJustPressed(Input.Keys.V) ||
                            Gdx.input.isKeyJustPressed(Input.Keys.CONTROL_LEFT);

        if (normalDash || crouchDash) {
            dashBufferTimer = dashBufferDuration;
            crouchDashBuffered = crouchDash;
        }

        grabActive = Gdx.input.isKeyPressed(Input.Keys.Z) ||
                     Gdx.input.isKeyPressed(Input.Keys.L) ||
                     Gdx.input.isKeyPressed(grappleKey);

        grapplePressed = Gdx.input.isKeyJustPressed(grappleKey) ||
                         Gdx.input.isKeyJustPressed(Input.Keys.C);

        swingPressed = Gdx.input.isKeyJustPressed(swingKey) ||
                       Gdx.input.isButtonJustPressed(Input.Buttons.LEFT);

        bombPressed = Gdx.input.isKeyJustPressed(Input.Keys.B) ||
                      Gdx.input.isKeyJustPressed(bombKey) ||
                      Gdx.input.isButtonJustPressed(Input.Buttons.RIGHT);

        ultimatePressed = Gdx.input.isKeyJustPressed(ultimateKey);
        if (ultimatePressed) {
            ultimateBufferTimer = 0.12f;
        }
        toggleDashesPressedThisFrame = Gdx.input.isKeyJustPressed(Input.Keys.T);
    }

    private void updatePrologue() {
        gamepadState.update();

        boolean kLeft = Gdx.input.isKeyPressed(Input.Keys.LEFT) || Gdx.input.isKeyPressed(Input.Keys.A);
        boolean kRight = Gdx.input.isKeyPressed(Input.Keys.RIGHT) || Gdx.input.isKeyPressed(Input.Keys.D);
        boolean kDown = Gdx.input.isKeyPressed(Input.Keys.DOWN) || Gdx.input.isKeyPressed(Input.Keys.S);
        boolean kUp = Gdx.input.isKeyPressed(Input.Keys.UP) || Gdx.input.isKeyPressed(Input.Keys.W);

        int kx = (kRight ? 1 : 0) - (kLeft ? 1 : 0);
        int ky = (kUp ? 1 : 0) - (kDown ? 1 : 0);

        boolean kJumpPressed = Gdx.input.isKeyJustPressed(Input.Keys.Z) || Gdx.input.isKeyJustPressed(Input.Keys.SPACE);
        boolean kJumpHeld = Gdx.input.isKeyPressed(Input.Keys.Z) || Gdx.input.isKeyPressed(Input.Keys.SPACE);

        boolean kDashPressed = Gdx.input.isKeyJustPressed(Input.Keys.X)
            || Gdx.input.isKeyJustPressed(Input.Keys.SHIFT_LEFT)
            || Gdx.input.isKeyJustPressed(Input.Keys.SHIFT_RIGHT);

        boolean kGrabHeld = Gdx.input.isKeyPressed(Input.Keys.C)
            || Gdx.input.isKeyPressed(Input.Keys.CONTROL_LEFT)
            || Gdx.input.isKeyPressed(Input.Keys.CONTROL_RIGHT);

        if (kx != 0 || ky != 0 || kJumpHeld || kDashPressed || kGrabHeld) {
            gamepadState.clearGamepadFlag();
        }

        moveX = kx != 0 ? kx : gamepadState.getMoveX();
        moveY = ky != 0 ? ky : gamepadState.getMoveY();
        rawMove.set(moveX, moveY);

        if (kJumpPressed || gamepadState.isJumpJustPressed()) {
            jumpBufferTimer = jumpBufferDuration;
        }
        jumpHeld = kJumpHeld || gamepadState.isJumpHeld();

        if (kDashPressed || gamepadState.isDashJustPressed()) {
            dashBufferTimer = dashBufferDuration;
            crouchDashBuffered = false;
        }

        grabActive = kGrabHeld || gamepadState.isGrabHeld();
        grapplePressed = false;
        swingPressed = false;
        bombPressed = false;
        ultimatePressed = false;
        toggleDashesPressedThisFrame = false;
    }

    public boolean isLastInputWasGamepad() {
        return gamepadState.isLastInputWasGamepad();
    }

    public boolean isDebugTogglePressed() {
        boolean keyPressed = Gdx.input != null && Gdx.input.isKeyJustPressed(Input.Keys.F3);
        return keyPressed || gamepadState.isDebugJustPressed();
    }

    public boolean isPauseJustPressed() {
        int pauseKey = GameSettings.getInstance().getKeybind(GameSettings.Action.PAUSE);
        boolean keyPause = Gdx.input != null && (Gdx.input.isKeyJustPressed(pauseKey) || Gdx.input.isKeyJustPressed(Input.Keys.P));
        if (profile == Profile.PROLOGUE) {
            return keyPause || gamepadState.isPauseJustPressed();
        }
        return keyPause;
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
        if (ultimateBufferTimer > 0.0f) {
            ultimateBufferTimer = Math.max(0.0f, ultimateBufferTimer - dt);
        }
    }

    public boolean hasBufferedJump() {
        return jumpBufferTimer > 0.0f;
    }

    public float getJumpBufferTimer() {
        return jumpBufferTimer;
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
        return grapplePressed;
    }

    public boolean isSwingPressed() {
        return swingPressed;
    }

    public boolean isBombPressed() {
        return bombPressed;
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
        this.grapplePressed = pressed;
    }

    public void triggerDashForTest(boolean crouchDash) {
        this.dashBufferTimer = dashBufferDuration;
        this.crouchDashBuffered = crouchDash;
    }

    public void triggerSwingForTest(boolean pressed) {
        this.swingPressed = pressed;
    }

    public void triggerBombForTest(boolean pressed) {
        this.bombPressed = pressed;
    }

    public void triggerUltimateForTest(boolean pressed) {
        this.ultimatePressed = pressed;
        this.ultimateBufferTimer = pressed ? 0.12f : 0.0f;
    }
}
