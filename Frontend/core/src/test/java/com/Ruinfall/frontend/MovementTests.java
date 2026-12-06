package com.Ruinfall.frontend;

import com.Ruinfall.frontend.core.MovementMath;
import com.Ruinfall.frontend.data.PlayerMovementStats;
import com.Ruinfall.frontend.objects.Interactables.Barrels;
import com.Ruinfall.frontend.objects.Interactables.DashCrystal;
import com.Ruinfall.frontend.objects.Interactables.GrapplePoint;
import com.Ruinfall.frontend.objects.Interactables.Rock;
import com.Ruinfall.frontend.objects.Interactables.Stalactite;
import com.Ruinfall.frontend.objects.enemies.WaveMantis;
import com.Ruinfall.frontend.objects.items.Item;
import com.Ruinfall.frontend.objects.items.ItemType;
import com.Ruinfall.frontend.subsystems.DashManager;
import com.Ruinfall.frontend.subsystems.StaminaSystem;
import com.Ruinfall.frontend.visuals.CameraFollow;
import com.Ruinfall.frontend.visuals.ParticleSystem;
import com.Ruinfall.frontend.world.LushCaveStage;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;

import java.lang.reflect.Proxy;
import java.util.HashSet;
import java.util.Set;

public class MovementTests {
    public static void main(String[] args) {
        testHorizontalAcceleration();
        testHyperMomentumRetention();
        testEightWayAimQuantization();
        testStaminaDrainOnClimbJumps();
        testDashManagerWavedashRefillWindow();
        testStage1CriticalPathReachAndSafety();
        testRoom4GrappleTrajectories60Hz();
        testCameraFollowDeadzoneLookAheadSingleScreenAndSnap();
        testRoomResetAndBossArenaRetry();
        testParticleSystemPoolLifecycle();
        Stage1ReflectionFlowTests.runAll();

        System.out.println("ALL 14 LIBGDX MOVEMENT & STAGE 1 REFLECTION-FLOW TESTS PASSED!");
    }

    private static void testHorizontalAcceleration() {
        float vx = MovementMath.computeHorizontalVelocity(
            0.0f,
            1,
            11.25f,
            125.0f,
            50.0f,
            0.65f,
            true,
            0.05f
        );

        assertEqual(6.25f, vx, 0.001f, "Horizontal acceleration below MaxRun");
        System.out.println("[PASS] testHorizontalAcceleration");
    }

    private static void testHyperMomentumRetention() {
        float hyperVx = 40.625f;
        float nextVx = MovementMath.computeHorizontalVelocity(
            hyperVx,
            1,
            11.25f,
            125.0f,
            50.0f,
            0.65f,
            false,
            1.0f / 60.0f
        );

        float expectedDecay = 50.0f * 0.65f * (1.0f / 60.0f);
        assertEqual(hyperVx - expectedDecay, nextVx, 0.001f, "Over-max momentum uses RunReduce rate");
        assertTrue(nextVx > 40.0f, "Hyper speed retained smoothly");
        System.out.println("[PASS] testHyperMomentumRetention");
    }

    private static void testEightWayAimQuantization() {
        Vector2 fallback = MovementMath.quantizeEightWayAim(new Vector2(0.0f, 0.0f), -1, 0.25f);
        assertEqual(-1.0f, fallback.x, 0.001f, "Fallback aim facing left");
        assertEqual(0.0f, fallback.y, 0.001f, "Fallback aim facing y");

        Vector2 downRight = MovementMath.quantizeEightWayAim(new Vector2(0.8f, -0.7f), 1, 0.25f);
        float invSqrt2 = 1.0f / (float) Math.sqrt(2.0);
        assertEqual(invSqrt2, downRight.x, 0.001f, "Diagonal snap X");
        assertEqual(-invSqrt2, downRight.y, 0.001f, "Diagonal snap Y");
        System.out.println("[PASS] testEightWayAimQuantization");
    }

    private static void testStaminaDrainOnClimbJumps() {
        StaminaSystem stamina = new StaminaSystem();
        stamina.configure(110.0f, 45.4545f, 10.0f, 27.5f, 20.0f);

        for (int i = 0; i < 3; i++) {
            stamina.drainClimbJump();
            assertTrue(!stamina.isExhausted(), "Not exhausted after hop " + (i + 1));
        }

        stamina.drainClimbJump();
        assertEqual(0.0f, stamina.getCurrentStamina(), 0.001f, "Full exhaustion after 4 climb jumps");
        assertTrue(stamina.isExhausted(), "Stamina exhausted flag");

        stamina.refill();
        assertEqual(110.0f, stamina.getCurrentStamina(), 0.001f, "Stamina refilled");
        System.out.println("[PASS] testStaminaDrainOnClimbJumps");
    }

    private static void testDashManagerWavedashRefillWindow() {
        DashManager dashes = new DashManager();
        dashes.configure(1, 0.20f, 0.10f, 0.30f, 0.05f);

        assertTrue(dashes.tryConsumeDash(), "Dash consumed");
        assertEqual(0, dashes.getCurrentDashes(), 0.0f, "0 dashes left");
        assertTrue(dashes.isFrozen(), "Dash frozen");

        dashes.tick(0.05f);
        assertTrue(!dashes.isFrozen(), "Unfrozen after freeze time");
        assertTrue(!dashes.tryRefillOnGround(), "Cannot refill during refill cooldown");

        dashes.tick(0.11f);
        assertTrue(dashes.inDashAttack(), "Still inside dash attack window");
        assertTrue(dashes.tryRefillOnGround(), "Ground refill succeeded");
        assertEqual(1, dashes.getCurrentDashes(), 0.0f, "Dash refilled for Wavedash");
        System.out.println("[PASS] testDashManagerWavedashRefillWindow");
    }

    private static void testStage1CriticalPathReachAndSafety() {
        PlayerMovementStats stats = new PlayerMovementStats();
        float dt = 1.0f / 60.0f;

        // Simulate exact 60Hz full-hold jump using NormalState rules
        float vy = stats.jumpSpeed;
        float vx = stats.maxRun + stats.jumpHBoost;
        float y = 0f;
        float x = 0f;
        float maxY = 0f;
        float varJumpTimer = stats.varJumpTime;

        for (int step = 0; step < 120; step++) {
            varJumpTimer = Math.max(0f, varJumpTimer - dt);
            if (varJumpTimer > 0f) {
                vy = Math.max(vy, stats.jumpSpeed);
            } else {
                float gravMult = (Math.abs(vy) < stats.halfGravThreshold) ? 0.5f : 1.0f;
                vy = MovementMath.approach(vy, -stats.maxFall, stats.gravity * gravMult * dt);
            }
            vx = MovementMath.computeHorizontalVelocity(vx, 1, stats.maxRun, stats.runAccel, stats.runReduce, stats.airMult, false, dt);
            x += vx * dt;
            y += vy * dt;
            if (y > maxY) maxY = y;
            if (y <= 0f && vy < 0f) {
                break;
            }
        }

        float realVertReach = maxY;
        float realHorizReach = x;
        float realClimbReach = stats.climbUpSpeed * (stats.climbMaxStamina / stats.climbUpCost);

        assertTrue(realVertReach > 3.2f && realVertReach < 3.8f, "Measured 60Hz vertical reach reasonable: " + realVertReach);
        assertTrue(realHorizReach > 7.2f, "Measured 60Hz horizontal reach reasonable: " + realHorizReach);

        LushCaveStage stage = new LushCaveStage();

        // 1. R1 Cenote Lake (x: [0, 36)) is 100% spike-free and jumps <= 0.70x real reach
        LushCaveStage.Room r1 = stage.getRooms().get(0);
        Rectangle r1Bounds = new Rectangle(r1.minX, r1.minY, r1.maxX - r1.minX, r1.maxY - r1.minY);
        for (LushCaveStage.SpikeHazard spike : stage.getSpikes()) {
            assertTrue(!spike.bounds.overlaps(r1Bounds), "R1 Cenote Lake must have zero spikes");
        }
        assertTrue(1.5f <= 0.70f * realVertReach, "R1 stepping island (+1.5u V) <= 0.70x vertical reach");
        assertTrue(2.5f <= 0.70f * realHorizReach, "R1 stepping island (2.5u H) <= 0.70x horizontal reach");

        // 2. R2 Limestone Chimney climb heights (5.5, 3.3, 2.8, 4.0) <= 0.70x climb reach; shaft spacing 4.5u <= 0.70x horiz
        assertTrue(5.5f <= 0.70f * realClimbReach, "R2 Tier 1 climb (5.5u) <= 0.70x climb reach");
        assertTrue(4.0f <= 0.70f * realClimbReach, "R2 final overlook climb (4.0u) <= 0.70x climb reach");
        assertTrue(4.5f <= 0.70f * realHorizReach, "R2 shaft wall-kick width (4.5u) <= 0.70x horizontal reach");

        // 3. R3 Hollows Plunge & Basin: Dash gap (7.5u) exceeds basic jump safely and sits inside Jump+Dash reach;
        //    First DashCrystal (93.5, 11.2) inside R3 bounds
        LushCaveStage.Room r3 = stage.getRooms().get(2);
        DashCrystal r3Crystal = stage.getDashCrystals().get(0);
        assertTrue(r3.contains(r3Crystal.getX(), r3Crystal.getY()), "R3 DashCrystal lies inside R3 bounds");
        assertTrue(7.5f <= 0.70f * (realHorizReach + 4.66f), "R3 guided Dash gap (7.5u) <= 0.70x Jump+Dash reach");

        // 4. R4 Vine Canopy: GP #1..#3 & DashCrystal inside R4 bounds and directly reachable from banks
        LushCaveStage.Room r4 = stage.getRooms().get(3);
        assertTrue(r4.contains(r4.spawnX, r4.spawnY), "R4 spawn inside R4 bounds");
        GrapplePoint gp1 = stage.getGrapplePoints().get(0);
        GrapplePoint gp2 = stage.getGrapplePoints().get(1);
        GrapplePoint gp3 = stage.getGrapplePoints().get(2);
        assertTrue(r4.contains(gp1.getCenter().x, gp1.getCenter().y), "GP1 inside R4 bounds");
        assertTrue(r4.contains(gp2.getCenter().x, gp2.getCenter().y), "GP2 inside R4 bounds");
        assertTrue(r4.contains(gp3.getCenter().x, gp3.getCenter().y), "GP3 inside R4 bounds");

        float playerHalfH = stats.normalColliderSize.y * 0.5f;
        float distWestEdgeToGp1 = (float) Math.hypot(113.5f - gp1.getCenter().x, (9.5f + playerHalfH) - gp1.getCenter().y);
        assertTrue(distWestEdgeToGp1 <= gp1.getGrappleRadius(),
                "GP1 directly reachable from R4 west bank edge (113.5, 9.5): " + distWestEdgeToGp1 + " <= " + gp1.getGrappleRadius());
        float distMidIslandToGp2 = (float) Math.hypot(128.0f - gp2.getCenter().x, (9.5f + playerHalfH) - gp2.getCenter().y);
        assertTrue(distMidIslandToGp2 <= gp2.getGrappleRadius(),
                "GP2 directly reachable from R4 mid island edge (128.0, 9.5): " + distMidIslandToGp2 + " <= " + gp2.getGrappleRadius());

        // 5. R5 Hollows Crossing Path B stepping stones <= 0.75x reach
        assertTrue(3.5f <= 0.70f * realHorizReach, "R5 Path B flat gap (3.5u) <= 0.70x horizontal reach");
        assertTrue(2.0f <= 0.70f * realVertReach, "R5 Path B step up (+2.0u V) <= 0.70x vertical reach");

        System.out.println("[PASS] testStage1CriticalPathReachAndSafety (vert=" + realVertReach + ", horiz=" + realHorizReach + ")");
    }

    private static void testRoom4GrappleTrajectories60Hz() {
        // 1a. Direct E + D from R4 west bank edge (113.5, 9.5) onto GP1 (118.5, 13.5) -> lands on Mid Island [123.5, 128.5]
        Vector2 landGp1Direct = simulateRoom4Grapple(113.5f, 9.5f, 0, 0, false);
        assertTrue(landGp1Direct.x >= 123.1f && landGp1Direct.x <= 128.9f && Math.abs(landGp1Direct.y - 9.5f) < 0.06f,
                "GP1 direct E+D from (113.5, 9.5) must land on R4 Mid Island [123.5, 128.5], got " + landGp1Direct);

        // 1b. Neutral E (no D) from (113.5, 9.5) onto GP1 -> settles cleanly on Mid Island
        Vector2 landGp1Neutral = simulateRoom4GrappleEx(113.5f, 9.5f, 0, 0, false, 999, false, -1, false);
        assertTrue(landGp1Neutral.x >= 123.1f && landGp1Neutral.x <= 128.9f && Math.abs(landGp1Neutral.y - 9.5f) < 0.06f,
                "GP1 neutral E from (113.5, 9.5) must settle on R4 Mid Island, got " + landGp1Neutral);

        // 1c. Jump -> E from (113.5, 9.5) onto GP1 -> lands cleanly on Mid Island
        Vector2 landGp1JumpE = simulateRoom4Grapple(113.5f, 9.5f, 5, 5, false);
        assertTrue(landGp1JumpE.x >= 123.1f && landGp1JumpE.x <= 128.9f && Math.abs(landGp1JumpE.y - 9.5f) < 0.06f,
                "GP1 Jump->E from (113.5, 9.5) must land on R4 Mid Island, got " + landGp1JumpE);

        // 2. Mid Island (128.0, 9.5) -> GP2 (132.5, 13.5) -> X Dash -> lands cleanly on East Shore [144.0, 152.0]
        Vector2 landGp2Dash = simulateRoom4Grapple(128.0f, 9.5f, 0, 0, true);
        assertTrue(landGp2Dash.x >= 141.5f && landGp2Dash.y >= 6.9f,
                "GP2 + X Dash from (128.0, 9.5) must reach East Shore / step-out cleanly, got " + landGp2Dash);

        System.out.println("[PASS] testRoom4GrappleTrajectories60Hz (GP1_E+D=" + landGp1Direct
                + ", GP1_Neutral=" + landGp1Neutral + ", GP1_JumpE=" + landGp1JumpE
                + ", GP2_XDash=" + landGp2Dash + ")");
    }

    private static Vector2 simulateRoom4Grapple(float startX, float startY, int jumpFrames, int grappleAtFrame, boolean dashAfterRelease) {
        return simulateRoom4Grapple(startX, startY, jumpFrames, grappleAtFrame, dashAfterRelease, false);
    }

    private static Vector2 simulateRoom4Grapple(float startX, float startY, int jumpFrames, int grappleAtFrame,
                                                boolean dashAfterRelease, boolean dashDownRight) {
        return simulateRoom4GrappleEx(startX, startY, jumpFrames, grappleAtFrame, true, -3, dashAfterRelease, -1, dashDownRight);
    }

    // releaseDFrame: 999=never, -2=onGrappleEnd, -3=onFirstLand, >=0=at frame
    private static Vector2 simulateRoom4GrappleEx(float startX, float startY, int jumpFrames, int grappleAtFrame,
                                                  boolean holdD, int releaseDFrame, boolean dashAfterRelease,
                                                  int jumpCancelFrame, boolean dashDownRight) {
        LushCaveStage stage = new LushCaveStage();
        PlayerController player = new PlayerController();
        player.getMotor().setSolids(stage.getBlocks());
        player.respawnAt(startX, startY);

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
            float dt = 1.0f / 60.0f;
            boolean grappleStarted = false;
            boolean grappleFinished = false;
            int grappleStartFrame = -1;
            int firstLandFrame = -1;
            Vector2 firstLandPos = null;
            boolean dReleased = false;
            int dashFrame = -1;

            for (int frame = 0; frame < 180; frame++) {
                heldKeys.clear();
                justPressedKeys.clear();

                if (releaseDFrame >= 0 && frame >= releaseDFrame) dReleased = true;
                if (releaseDFrame == -2 && grappleFinished) dReleased = true;
                if (releaseDFrame == -3 && firstLandFrame >= 0) dReleased = true;

                if (holdD && !dReleased) {
                    heldKeys.add(Input.Keys.D);
                }
                if (frame < jumpFrames) {
                    heldKeys.add(Input.Keys.SPACE);
                    if (frame == 0) justPressedKeys.add(Input.Keys.SPACE);
                }
                if (frame == grappleAtFrame) {
                    heldKeys.add(Input.Keys.E);
                    justPressedKeys.add(Input.Keys.E);
                }
                if (jumpCancelFrame >= 0 && grappleStarted && !grappleFinished && (frame - grappleStartFrame) == jumpCancelFrame) {
                    heldKeys.add(Input.Keys.SPACE);
                    justPressedKeys.add(Input.Keys.SPACE);
                }
                if (dashAfterRelease && grappleFinished && dashFrame < 0) {
                    justPressedKeys.add(Input.Keys.X);
                    dashFrame = frame;
                }
                if (dashDownRight && dashFrame >= 0 && frame <= dashFrame + 5) {
                    heldKeys.add(Input.Keys.S);
                }

                float px = player.getMotor().getPosition().x;
                float py = player.getMotor().getPosition().y + player.getStats().normalColliderSize.y * 0.5f;
                GrapplePoint nearest = null;
                float bestDist = Float.MAX_VALUE;
                for (GrapplePoint gp : stage.getGrapplePoints()) {
                    gp.update(dt);
                    gp.checkPlayerRange(px, py);
                    if (gp.canGrapple()) {
                        float d = (float) Math.hypot(px - gp.getX(), py - gp.getY());
                        if (d < bestDist) {
                            bestDist = d;
                            nearest = gp;
                        }
                    }
                }
                if (nearest != null) {
                    player.setNearbyGrapplePoint(nearest);
                } else if (player.getNearbyGrapplePoint() != null
                        && player.getNearbyGrapplePoint().getState() != GrapplePoint.GrappleState.ACTIVE) {
                    player.setNearbyGrapplePoint(null);
                }

                player.updateInput();
                player.stepPhysics(dt);

                // Collect any DashCrystal overlapped mid-air (mirrors Main.checkCollisions)
                for (DashCrystal dc : stage.getDashCrystals()) {
                    dc.update(dt);
                    dc.tryCollect(player);
                }

                boolean inGrapple = player.getStateMachine().getCurrentState() == player.getGrappleState();
                if (inGrapple && !grappleStarted) {
                    grappleStarted = true;
                    grappleStartFrame = frame;
                } else if (!inGrapple && grappleStarted) {
                    grappleFinished = true;
                }

                Rectangle core = player.getCoreHitbox();
                for (LushCaveStage.SpikeHazard spike : stage.getSpikes()) {
                    assertTrue(!core.overlaps(spike.bounds),
                            "Player hit spike at frame " + frame + " pos=" + player.getMotor().getPosition());
                }

                if (grappleFinished && firstLandFrame < 0 && player.isGrounded() && frame > grappleAtFrame + 5) {
                    firstLandFrame = frame;
                    firstLandPos = new Vector2(player.getMotor().getPosition());
                }
            }

            assertTrue(grappleStarted, "Grapple never started from (" + startX + ", " + startY + ")");
            assertTrue(firstLandPos != null, "Player did not land cleanly after grapple from (" + startX + ", " + startY
                    + "), final pos=" + player.getMotor().getPosition());
            assertTrue(player.isGrounded(), "Player did not remain grounded after landing from (" + startX + ", " + startY
                    + "), final pos=" + player.getMotor().getPosition());
            return firstLandPos;
        } finally {
            Gdx.input = prevInput;
        }
    }

    private static void testCameraFollowDeadzoneLookAheadSingleScreenAndSnap() {
        LushCaveStage stage = new LushCaveStage();
        PlayerController player = new PlayerController();
        LushCaveStage.Room room1 = stage.getStartRoom();
        player.getMotor().getPosition().set(room1.spawnX, room1.spawnY);
        player.setFacing(1);

        CameraFollow cf = new CameraFollow(24.89f, 14.0f, player);
        cf.setInitialRoom(room1);

        // 1. Calm Deadzone: small movement within deadzone does not move deadzoneFocus
        Vector2 startFocus = new Vector2(cf.getDeadzoneFocus());
        player.getMotor().getPosition().set(room1.spawnX + 0.9f, room1.spawnY + 0.6f);
        cf.update(1.0f / 60.0f);
        assertEqual(startFocus.x, cf.getDeadzoneFocus().x, 0.001f, "Deadzone holds X on small movement");
        assertEqual(startFocus.y, cf.getDeadzoneFocus().y, 0.001f, "Deadzone holds Y on small movement");

        // 2. Smoothly eased look-ahead without direction-flip whip
        for (int i = 0; i < 90; i++) {
            cf.update(1.0f / 60.0f);
        }
        assertTrue(cf.getCurrentLookAheadX() > 1.30f && cf.getCurrentLookAheadX() <= 1.41f,
                "Holding right eases lookAhead smoothly toward +1.4");

        // Rapid left-right taps (< 0.18s hysteresis) cause zero whip
        player.setFacing(-1);
        cf.update(0.05f);
        player.setFacing(1);
        cf.update(0.05f);
        player.setFacing(-1);
        cf.update(0.05f);
        assertTrue(cf.getCurrentLookAheadX() > 1.30f, "Quick taps do not whip lookAheadX: " + cf.getCurrentLookAheadX());

        // Holding left past hysteresis eases smoothly toward -1.4 without snapping
        player.setFacing(-1);
        for (int i = 0; i < 15; i++) {
            cf.update(1.0f / 60.0f);
        }
        assertTrue(cf.getCurrentLookAheadX() > 0.0f && cf.getCurrentLookAheadX() < 1.35f,
                "LookAhead eases gradually after flip rather than snapping: " + cf.getCurrentLookAheadX());
        for (int i = 0; i < 90; i++) {
            cf.update(1.0f / 60.0f);
        }
        assertTrue(cf.getCurrentLookAheadX() < -1.25f, "Sustained left hold reaches negative lookAhead");

        // 3. Vertical velocity look-ahead (Ch. 6 plunge & climb lead)
        player.getVelocity().set(0f, -20.0f);
        for (int i = 0; i < 45; i++) {
            cf.update(1.0f / 60.0f);
        }
        assertTrue(cf.getCurrentLookAheadY() < -2.2f,
                "Plunging eases vertical lookAheadY smoothly downward: " + cf.getCurrentLookAheadY());

        player.getVelocity().set(0f, 12.0f);
        for (int i = 0; i < 60; i++) {
            cf.update(1.0f / 60.0f);
        }
        assertTrue(cf.getCurrentLookAheadY() > 0.8f,
                "Climbing/rising eases vertical lookAheadY smoothly upward: " + cf.getCurrentLookAheadY());
        player.getVelocity().setZero();

        // 4. Single-screen room locking check + R1..R9 clamping
        LushCaveStage.Room single = new LushCaveStage.Room("TestSingle", 0f, 24.89f, 0f, 14.0f, 4f, 4f, true);
        cf.setInitialRoom(single);
        player.getMotor().getPosition().set(1.0f, 1.0f);
        cf.update(0.5f);
        assertEqual(12.445f, cf.getCameraPos().x, 0.01f, "Single-screen X locked centered");
        assertEqual(7.0f, cf.getCameraPos().y, 0.01f, "Single-screen Y locked centered");

        // 5. Zero slingshot on snapToTarget()
        LushCaveStage.Room arenaRoom = stage.getArenaRoom();
        cf.transitionToRoom(arenaRoom);
        cf.addTrauma(0.9f);
        assertTrue(cf.isTransitioning(), "Transition started");
        player.getMotor().getPosition().set(arenaRoom.spawnX, arenaRoom.spawnY);
        cf.snapToTarget();
        assertTrue(!cf.isTransitioning(), "snapToTarget clears transitioning");
        assertEqual(0.0f, cf.getCurrentLookAheadX(), 0.001f, "snapToTarget resets lookAheadX");
        assertEqual(0.0f, cf.getCurrentLookAheadY(), 0.001f, "snapToTarget resets lookAheadY");
        assertEqual(cf.getBaseCamPos().x, cf.getCameraPos().x, 0.001f, "snapToTarget clears shake offset X");

        System.out.println("[PASS] testCameraFollowDeadzoneLookAheadSingleScreenAndSnap");
    }

    private static void testRoomResetAndBossArenaRetry() {
        LushCaveStage stage = new LushCaveStage();
        PlayerController player = new PlayerController();

        // 1. Player respawnAt refills dashes, stamina, HP/state
        player.getDashes().tryConsumeDash();
        player.getStamina().drainClimbJump();
        player.getStateMachine().changeState(player.getDashState());
        player.respawnAt(stage.getStartSpawnX(), stage.getStartSpawnY());
        assertEqual(1, player.getDashes().getCurrentDashes(), 0.0f, "respawnAt refills dash");
        assertEqual(110.0f, player.getStamina().getCurrentStamina(), 0.01f, "respawnAt refills stamina");
        assertTrue(player.getStateMachine().getCurrentState() == player.getNormalState(), "respawnAt restores NormalState");
        assertEqual(stage.getStartSpawnX(), player.getMotor().getPosition().x, 0.001f, "respawnAt sets X");

        // 2. R6 & R7 breakables + stalactites reset via resetRoomInteractables
        LushCaveStage.Room r6 = stage.getRooms().get(5);
        LushCaveStage.Room r7 = stage.getRooms().get(6);
        Rock r6Barrier = null;
        Barrels r6Barrel = null;
        for (Rock r : stage.getBreakables()) {
            if (r.getInitialX() >= r6.minX && r.getInitialX() < r6.maxX) {
                if (r instanceof Barrels b) r6Barrel = b;
                else r6Barrier = r;
            }
        }
        Stalactite r7Stal = stage.getStalactites().get(0);
        assertTrue(r6Barrier != null && r6Barrel != null, "R6 contains both Barrels and exit Rock");
        r6Barrier.takeHit(5);
        r6Barrel.takeHit(5);
        stage.update(1.0f / 60.0f);
        assertTrue(stage.consumeSolidsDirty(), "Shattering R6 exit rock flags solidsDirty");
        r7Stal.trigger();
        r7Stal.onGroundHit();
        assertTrue(!r6Barrier.isActive() && !r6Barrel.isActive() && !r7Stal.isActive(), "R6/R7 interactables destroyed");

        stage.resetRoomInteractables(r6);
        stage.resetRoomInteractables(r7);
        assertTrue(stage.consumeSolidsDirty(), "Resetting R6 restores barrier solid and flags solidsDirty");
        assertTrue(r6Barrier.isActive() && r6Barrel.isActive() && r7Stal.isActive(), "resetRoomInteractables restores R6/R7");
        assertEqual(1, r6Barrier.getHealth(), 0.0f, "R6 cracked rock health restored");
        assertEqual(3, r6Barrel.getHealth(), 0.0f, "R6 barrel health restored");

        // 3. Player HP + LIFE item heal
        assertEqual(5, player.getHp(), 0.0f, "Player starts with 5 HP");
        player.takeDamage(3);
        assertEqual(2, player.getHp(), 0.0f, "Player HP decremented");
        Item lifeItem = new Item(0f, 0f, ItemType.LIFE);
        lifeItem.applyBonus(player);
        int expectedHealedHp = Math.min(player.getMaxHp(), 2 + ItemType.LIFE.getHpBonus());
        assertEqual(expectedHealedHp, player.getHp(), 0.0f, "LIFE item heals by ItemType.LIFE hpBonus");
        player.resetHealth();
        assertEqual(5, player.getHp(), 0.0f, "resetHealth restores max HP");

        // 4. WaveMantis parry -> daze -> stalactite crush & reset using stage getters
        WaveMantis boss = new WaveMantis(stage.getBossSpawnX(), stage.getBossSpawnY());
        boss.setArenaBounds(stage.getArenaMinX(), stage.getArenaMaxX());
        stage.lockArena();
        assertTrue(stage.isArenaLocked(), "Arena locked");
        boss.activate();
        // Advance until DASH_ATTACK
        for (int i = 0; i < 160 && boss.getState() != WaveMantis.State.DASH_ATTACK; i++) {
            boss.updateBoss(1.0f / 60.0f, stage.getArenaTriggerX(), stage.getArenaFloorY());
        }
        assertTrue(boss.getState() == WaveMantis.State.DASH_ATTACK, "Boss enters DASH_ATTACK");
        boolean parried = boss.tryParry(boss.getCoreHitbox());
        assertTrue(parried, "Parry succeeds during DASH_ATTACK");
        assertTrue(boss.getState() == WaveMantis.State.DAZED, "Parry puts boss into DAZED");
        assertTrue(boss.onStalactiteHit(), "Stalactite damages dazed boss");
        assertEqual(65, boss.getHp(), 0.0f, "Dazed stalactite deals 35 damage");

        // Reset boss & arena
        boss.reset();
        stage.resetArena();
        assertTrue(boss.isAlive(), "Boss alive after reset");
        assertEqual(100, boss.getHp(), 0.0f, "Boss HP restored after reset");
        assertTrue(boss.getState() == WaveMantis.State.SLEEPING, "Boss back to SLEEPING");
        assertEqual(stage.getBossSpawnX(), boss.getX(), 0.001f, "Boss X restored");
        assertTrue(!stage.isArenaLocked(), "Arena gate unlocked on resetArena");

        System.out.println("[PASS] testRoomResetAndBossArenaRetry");
    }

    private static void testParticleSystemPoolLifecycle() {
        ParticleSystem ps = new ParticleSystem();
        assertEqual(0, ps.getActiveCount(), 0.0f, "ParticleSystem starts empty");
        ps.emitSpark(0f, 0f, 1f, 1f, 0.2f, 0.2f, Color.CYAN, Color.WHITE, true);
        ps.emitDust(0f, 0f, -1f, 0.5f, 0.2f, 0.2f, Color.WHITE);
        assertEqual(2, ps.getActiveCount(), 0.0f, "Particles spawned into pool");
        ps.update(0.1f);
        assertEqual(2, ps.getActiveCount(), 0.0f, "Particles stay alive mid-life");
        ps.update(0.15f);
        assertEqual(0, ps.getActiveCount(), 0.0f, "Expired particles reclaimed by pool");

        // Saturation ring-overwrite check: fill pool with 0.2s particles, then burst 512 1.0s particles
        for (int i = 0; i < ParticleSystem.MAX_PARTICLES; i++) {
            ps.emitSpark(0f, 0f, 0f, 0f, 0.1f, 0.2f, Color.CYAN, Color.WHITE, false);
        }
        assertEqual(ParticleSystem.MAX_PARTICLES, ps.getActiveCount(), 0.0f, "Pool capped at MAX_PARTICLES");
        for (int i = 0; i < 512; i++) {
            ps.emitSpark(0f, 0f, 0f, 0f, 0.1f, 1.0f, Color.GOLD, Color.WHITE, false);
        }
        assertEqual(ParticleSystem.MAX_PARTICLES, ps.getActiveCount(), 0.0f, "Pool stays capped on overflow");
        ps.update(0.3f);
        assertEqual(512, ps.getActiveCount(), 0.0f, "Ring overwrite cursor preserved all 512 newer burst particles");
        ps.update(0.8f);
        assertEqual(0, ps.getActiveCount(), 0.0f, "All particles decay cleanly to 0");
        System.out.println("[PASS] testParticleSystemPoolLifecycle");
    }

    private static void assertEqual(float expected, float actual, float tolerance, String msg) {
        if (Math.abs(expected - actual) > tolerance) {
            throw new AssertionError(msg + " - Expected: " + expected + ", Actual: " + actual);
        }
    }

    private static void assertTrue(boolean condition, String msg) {
        if (!condition) {
            throw new AssertionError("Assertion failed: " + msg);
        }
    }
}
