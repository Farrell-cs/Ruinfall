package com.Ruinfall.frontend;

import com.Ruinfall.frontend.input.PlayerInputHandler;
import com.Ruinfall.frontend.objects.Interactables.Barrels;
import com.Ruinfall.frontend.objects.Interactables.DashCrystal;
import com.Ruinfall.frontend.objects.Interactables.GrapplePoint;
import com.Ruinfall.frontend.objects.Interactables.PickaxePickup;
import com.Ruinfall.frontend.objects.Interactables.Rock;
import com.Ruinfall.frontend.objects.Interactables.Stalactite;
import com.Ruinfall.frontend.objects.enemies.FakeDragon;
import com.Ruinfall.frontend.objects.enemies.WaveMantis;
import com.Ruinfall.frontend.states.SwingState;
import com.Ruinfall.frontend.systems.AssetManager;
import com.Ruinfall.frontend.systems.StalactiteFactory;
import com.Ruinfall.frontend.visuals.PrologueCutsceneRenderer;
import com.Ruinfall.frontend.visuals.StageIntroSequencer;
import com.Ruinfall.frontend.visuals.StageTransitionRenderer;
import com.Ruinfall.frontend.world.BoxRoom;
import com.Ruinfall.frontend.world.LushCaveStage;
import com.Ruinfall.frontend.world.CrystalOvergrowthStage;
import com.Ruinfall.frontend.world.ObsidianDescentStage;
import com.Ruinfall.frontend.world.SolidBlock;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;

import java.lang.reflect.Proxy;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Comprehensive headless verification suite for the Stage 1 Reflection-Flow & Lush Caves revamp:
 *  1. DashCrystal Celeste refill, non-waste, 2.5s respawn, and respawn-reset rules.
 *  2. Input binding separation (Grab/Swing/Grapple/Dash/Variable-Height W-Jump/Climb).
 *  3. Stalactite non-zero solid floor collision & WaveMantis arbitrary arenaFloorY support.
 *  4. Full 9-room LushCaveStage topology, spawn validity, zero-spike sandboxes, Tutorial Frog
 *     perches & keycaps, DashCrystal/GrapplePoint clearances, R6 barrier clearing, R7 stalactite-over-barrel,
 *     and R8 Crystal Waterfall Seal -> R9 Abyssal Chasm Plunge Stage 2 trigger.
 */
public class Stage1ReflectionFlowTests {

    public static void main(String[] args) {
        runAll();
        System.out.println("ALL STAGE 1 REFLECTION-FLOW TESTS PASSED!");
    }

    public static void runAll() {
        testDashCrystalCelesteRefillRule();
        testInputBindingSeparationAndVariableJump();
        testStalactiteNonZeroFloorAndWaveMantisArbitraryFloor();
        testAllNineStage1RoomsTopologyFrogsAndFlow();
        testPickaxeUnlockAndRoom6Discovery();
        testActionInputBuffersAndSingleConsumption();
        testSwingFixedTimestepAndPostHitDashCancel();
        testBombsGatingPreservesAmmo();
        testDebugCheatDashToggleGated();
        testHeadlessAudioNoOpSafety();
        testPrologueCutsceneFlowAndSkip();
        testStage1To2TransitionFlowAndSkip();
        testStageIntroSequencerAndIntroLock();
        testRoom1RoofEntryShaftClearAndSealsAfterLanding();
        testFakeDragonIntroVisualsRoarAndReset();
        testCrystalOvergrowthSixRoomsRoofCapStrawberriesAndTrigger();
        testWaveMantisPhase2EnrageLeapSlamDazedCapAndReset();
        testAllStagesSpikeAnchorsZeroFloating();
    }

    private static void testPickaxeUnlockAndRoom6Discovery() {
        LushCaveStage stage = new LushCaveStage();
        PickaxePickup pickup = stage.getPickaxePickup();
        assertTrue(pickup != null, "Stage 1 has an in-world PickaxePickup");
        assertTrue(!pickup.isCollected(), "PickaxePickup starts uncollected");
        LushCaveStage.Room r6 = stage.getRooms().get(5);
        assertTrue(r6.contains(pickup.getX(), pickup.getY()), "PickaxePickup is placed inside R6 Whispering Grotto");
        assertTrue(pickup.getX() < 231.0f, "PickaxePickup is placed before R6 cracked rock barrier");

        PlayerController player = new PlayerController();
        player.getMotor().setSolids(stage.getBlocks());
        player.setHasPickaxe(false);
        player.getMotor().getPosition().set(stage.getStartSpawnX(), stage.getStartSpawnY());
        player.getInput().triggerSwingForTest(true);
        assertTrue(!player.tryStartSwing(), "Player cannot swing before discovering the Pickaxe");

        player.getMotor().getPosition().set(pickup.getX(), pickup.getY() - 0.5f);
        assertTrue(pickup.tryCollect(player), "Overlapping PickaxePickup collects it");
        assertTrue(pickup.isCollected(), "PickaxePickup marked collected");
        assertTrue(player.hasPickaxe(), "Collecting PickaxePickup unlocks player pickaxe");
        assertTrue(!pickup.tryCollect(player), "PickaxePickup cannot be collected twice");

        player.getInput().triggerSwingForTest(true);
        assertTrue(player.tryStartSwing(), "Player can swing immediately after discovering the Pickaxe");
        System.out.println("[PASS] testPickaxeUnlockAndRoom6Discovery");
    }

    private static void testDashCrystalCelesteRefillRule() {
        PlayerController player = new PlayerController();
        DashCrystal crystal = new DashCrystal(10.0f, 5.0f);

        // Place player core hitbox directly over the crystal center (10.0, 5.0)
        float halfH = player.getStats().normalColliderSize.y * 0.5f;
        player.getMotor().getPosition().set(10.0f, 5.0f - halfH);

        // 1. Full dashes (1/1) + full stamina (110) -> must NOT waste crystal
        assertTrue(player.hasFullDashes(), "Player starts with full dashes");
        assertTrue(player.getStamina().getCurrentStamina() >= DashCrystal.STAMINA_REFILL_THRESHOLD,
                "Player starts with full stamina");
        assertTrue(!crystal.tryCollect(player), "DashCrystal must not trigger when dashes and stamina are full");
        assertTrue(crystal.isAvailable(), "DashCrystal stays available when not wasted");

        // 2. Spent dash (even during dash refillCooldownTimer) -> refills both dash & stamina
        assertTrue(player.getDashes().tryConsumeDash(), "Consume player dash");
        player.getStamina().drainClimbJump(); // drop stamina from 110 to 82.5
        assertTrue(!player.hasFullDashes(), "Player has 0 dashes");
        assertTrue(crystal.tryCollect(player), "DashCrystal triggers when dash is spent");
        assertTrue(player.hasFullDashes(), "DashCrystal refills dashes immediately (ignores refillCooldown)");
        assertEqual(player.getStats().climbMaxStamina, player.getStamina().getCurrentStamina(), 0.01f,
                "DashCrystal also refills climb stamina to max");
        assertTrue(!crystal.isAvailable(), "DashCrystal enters recharge state after collection");
        assertEqual(0.0f, crystal.getRespawnProgress(), 0.01f, "Respawn progress starts at 0");

        // 3. Recharging crystal cannot be collected again until 2.5s elapses
        assertTrue(player.getDashes().tryConsumeDash(), "Spend dash again");
        crystal.update(2.40f);
        assertTrue(!crystal.isAvailable(), "DashCrystal still recharging at 2.40s");
        assertTrue(!crystal.tryCollect(player), "Recharging DashCrystal cannot be collected");
        crystal.update(0.15f);
        assertTrue(crystal.isAvailable(), "DashCrystal respawns after 2.5s");
        assertEqual(1.0f, crystal.getRespawnProgress(), 0.001f, "Respawn progress is 1.0 when available");

        // 4. Full dashes + stamina >= 20 -> does NOT trigger; full dashes + stamina < 20 -> DOES trigger
        player.refillDashAndStamina();
        player.getStamina().drainClimbJump(); // 82.5
        player.getStamina().drainClimbJump(); // 55.0
        player.getStamina().drainClimbJump(); // 27.5 (>= 20)
        assertTrue(!crystal.tryCollect(player), "DashCrystal does not trigger when dashes full and stamina >= 20");
        player.getStamina().drainHold(1.0f);  // 17.5 (< 20)
        assertTrue(crystal.tryCollect(player), "DashCrystal triggers when stamina < 20 even with full dashes");
        assertEqual(player.getStats().climbMaxStamina, player.getStamina().getCurrentStamina(), 0.01f,
                "Low-stamina collection refills full stamina");
        assertTrue(!crystal.isAvailable(), "Crystal consumed on low-stamina refill");

        // 5. Reset immediately restores availability (player respawn)
        crystal.reset();
        assertTrue(crystal.isAvailable(), "crystal.reset() immediately restores availability");
        System.out.println("[PASS] testDashCrystalCelesteRefillRule");
    }

    private static void testInputBindingSeparationAndVariableJump() {
        final Set<Integer> heldKeys = new HashSet<>();
        final Set<Integer> justPressedKeys = new HashSet<>();
        final Set<Integer> justPressedButtons = new HashSet<>();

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
                    if ("isButtonJustPressed".equals(name) && args != null && args.length == 1) {
                        return justPressedButtons.contains((Integer) args[0]);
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

            // 1. Grab keys (SHIFT_LEFT, SHIFT_RIGHT) NEVER trigger Swing, Grapple, or Dash
            for (int grabKey : new int[]{Input.Keys.SHIFT_LEFT, Input.Keys.SHIFT_RIGHT}) {
                heldKeys.clear();
                justPressedKeys.clear();
                justPressedButtons.clear();
                heldKeys.add(grabKey);
                justPressedKeys.add(grabKey);
                input.update();
                assertTrue(input.isGrabActive(), "Grab key " + grabKey + " sets grabActive");
                assertTrue(!input.isSwingPressed(), "Grab key " + grabKey + " must NOT trigger swing");
                assertTrue(!input.isGrapplePressed(), "Grab key " + grabKey + " must NOT trigger grapple");
                assertTrue(!input.hasBufferedDash(), "Grab key " + grabKey + " must NOT trigger dash");
            }

            // 2. Swing keys (F, LMB) NEVER trigger Grab or Grapple
            for (int swingKey : new int[]{Input.Keys.F}) {
                heldKeys.clear();
                justPressedKeys.clear();
                justPressedButtons.clear();
                heldKeys.add(swingKey);
                justPressedKeys.add(swingKey);
                input.update();
                assertTrue(input.isSwingPressed(), "Swing key " + swingKey + " sets swingPressed");
                assertTrue(!input.isGrabActive(), "Swing key " + swingKey + " must NOT trigger grab");
                assertTrue(!input.isGrapplePressed(), "Swing key " + swingKey + " must NOT trigger grapple");
                input.consumeSwingBuffer();
            }
            heldKeys.clear();
            justPressedKeys.clear();
            justPressedButtons.clear();
            justPressedButtons.add(Input.Buttons.LEFT);
            input.update();
            assertTrue(input.isSwingPressed(), "LMB triggers swingPressed");
            assertTrue(!input.isGrabActive(), "LMB must NOT trigger grab");
            input.consumeSwingBuffer();

            // 3. Dedicated Grapple key E does NOT trigger Grab or Swing
            heldKeys.clear();
            justPressedKeys.clear();
            justPressedButtons.clear();
            heldKeys.add(Input.Keys.E);
            justPressedKeys.add(Input.Keys.E);
            input.update();
            assertTrue(input.isGrapplePressed(), "E triggers grapplePressed");
            assertTrue(!input.isGrabActive(), "E must NOT trigger grab");
            assertTrue(!input.isSwingPressed(), "E must NOT trigger swing");
            input.consumeGrappleBuffer();

            // 4. Dash key X does NOT trigger Grab or Swing
            heldKeys.clear();
            justPressedKeys.clear();
            justPressedButtons.clear();
            justPressedKeys.add(Input.Keys.X);
            input.update();
            assertTrue(input.hasBufferedDash(), "X buffers dash");
            assertTrue(!input.isGrabActive(), "X must NOT trigger grab");
            assertTrue(!input.isSwingPressed(), "X must NOT trigger swing");

            // 5. W is strictly directional UP (moveY=+1) and does NOT hijack jump; SPACE sets BOTH jumpPressed and jumpHeld
            PlayerInputHandler jumpInput = new PlayerInputHandler();
            heldKeys.clear();
            justPressedKeys.clear();
            justPressedButtons.clear();
            heldKeys.add(Input.Keys.W);
            justPressedKeys.add(Input.Keys.W);
            jumpInput.update();
            assertEqual(1, jumpInput.getMoveY(), 0.0f, "W sets moveY=+1");
            assertTrue(!jumpInput.hasBufferedJump(), "W must NOT hijack jumpPressed/jumpBuffer");
            assertTrue(!jumpInput.isJumpHeld(), "W must NOT hijack jumpHeld");

            heldKeys.clear();
            justPressedKeys.clear();
            heldKeys.add(Input.Keys.SPACE);
            justPressedKeys.add(Input.Keys.SPACE);
            jumpInput.update();
            assertTrue(jumpInput.hasBufferedJump(), "SPACE sets jumpPressed/jumpBuffer");
            assertTrue(jumpInput.isJumpHeld(), "SPACE sets jumpHeld for variable-height jump");

            // 6. Holding SHIFT + pressing W climbs upward WITHOUT triggering climb-jump
            PlayerInputHandler climbInput = new PlayerInputHandler();
            heldKeys.clear();
            justPressedKeys.clear();
            justPressedButtons.clear();
            heldKeys.add(Input.Keys.SHIFT_LEFT);
            heldKeys.add(Input.Keys.W);
            justPressedKeys.add(Input.Keys.W);
            climbInput.update();
            assertTrue(climbInput.isGrabActive(), "SHIFT+W keeps grabActive");
            assertEqual(1, climbInput.getMoveY(), 0.0f, "SHIFT+W sets moveY=+1 for upward climbing");
            assertTrue(!climbInput.hasBufferedJump(), "SHIFT+W must NOT trigger accidental climb-jump");

            // 7. Pressing C does NOT trigger grapple (Jump/Grapple conflict removed); pressing E near a GrapplePoint latches grapple
            PlayerController pc = new PlayerController();
            LushCaveStage stage = new LushCaveStage();
            pc.getMotor().setSolids(stage.getBlocks());
            pc.respawnAt(113.5f, 9.5f);
            GrapplePoint gp1 = stage.getGrapplePoints().get(0);
            gp1.checkPlayerRange(113.5f, 9.5f + pc.getStats().normalColliderSize.y * 0.5f);
            pc.setNearbyGrapplePoint(gp1);
            heldKeys.clear();
            justPressedKeys.clear();
            justPressedButtons.clear();
            heldKeys.add(Input.Keys.C);
            justPressedKeys.add(Input.Keys.C);
            pc.updateInput();
            assertTrue(!pc.getInput().isGrapplePressed(), "Pressing C must NOT trigger grapple");

            heldKeys.clear();
            justPressedKeys.clear();
            heldKeys.add(Input.Keys.E);
            justPressedKeys.add(Input.Keys.E);
            pc.updateInput();
            pc.stepPhysics(1.0f / 60.0f);
            assertTrue(pc.getStateMachine().getCurrentState() == pc.getGrappleState(),
                    "Pressing E in grapple range enters GrappleState");
            assertTrue(!pc.getInput().hasBufferedJump(),
                    "tryStartGrapple consumes jump buffer so grapple does not frame-1 self-cancel");

            System.out.println("[PASS] testInputBindingSeparationAndVariableJump");
        } finally {
            Gdx.input = prevInput;
        }
    }

    private static void testStalactiteNonZeroFloorAndWaveMantisArbitraryFloor() {
        LushCaveStage stage = new LushCaveStage();

        // 1. R7 stalactite at (249.0, 9.0) with ceiling tooth at y=10.5 and solid floor at y=4.5
        Stalactite r7Stal = StalactiteFactory.createRock(249.0f, 9.0f);
        r7Stal.setFloorY(4.5f);
        r7Stal.trigger();
        float dt = 1.0f / 60.0f;
        for (int i = 0; i < 120 && r7Stal.isActive(); i++) {
            r7Stal.update(dt, stage.getBlocks());
        }
        assertTrue(!r7Stal.isActive(), "R7 stalactite shatters upon hitting solid floor");
        assertEqual(4.5f, r7Stal.getY(), 0.05f,
                "R7 stalactite collides accurately with solid floor at y=4.5f (not y=0.0f)");

        // 2. Fallback floorY check (without solids list) at arbitrary non-zero elevation y=6.25f
        Stalactite fallbackStal = StalactiteFactory.createRock(10.0f, 12.0f);
        fallbackStal.setFloorY(6.25f);
        fallbackStal.trigger();
        for (int i = 0; i < 120 && fallbackStal.isActive(); i++) {
            fallbackStal.update(dt);
        }
        assertTrue(!fallbackStal.isActive(), "Fallback stalactite shatters at custom floorY");
        assertEqual(6.25f, fallbackStal.getY(), 0.05f, "Fallback stalactite stops at floorY=6.25f");

        // 3. WaveMantis at arbitrary non-zero arenaFloorY = 12.5f and custom X bounds [100, 140]
        WaveMantis boss = new WaveMantis(120.0f, 12.5f);
        boss.setArenaBounds(100.0f, 140.0f);
        assertEqual(12.5f, boss.getArenaFloorY(), 0.001f, "WaveMantis stores arbitrary arenaFloorY");
        boss.activate();

        // Step until boss fires shockwaves (attackToggle 1 = DASH, attackToggle 2 = SHOCKWAVE)
        boolean sawShockwave = false;
        for (int i = 0; i < 600; i++) {
            boss.updateBoss(dt, 110.0f, 12.5f);
            assertTrue(boss.getX() >= 100.0f && boss.getX() + boss.getWidth() <= 140.0f,
                    "WaveMantis stays clamped within custom arena bounds [100, 140]");
            assertTrue(boss.getY() >= 12.5f - 0.001f,
                    "WaveMantis Y stays clamped to arenaFloorY=12.5f");
            if (!boss.getShockwaves().isEmpty()) {
                sawShockwave = true;
                for (WaveMantis.Shockwave sw : boss.getShockwaves()) {
                    assertEqual(12.5f, sw.y, 0.001f, "Shockwave spawns at arbitrary arenaFloorY=12.5f");
                }
                break;
            }
        }
        assertTrue(sawShockwave, "WaveMantis fired shockwaves during arbitrary-floor simulation");

        boss.reset();
        assertEqual(120.0f, boss.getX(), 0.001f, "WaveMantis reset restores initial X");
        assertEqual(12.5f, boss.getY(), 0.001f, "WaveMantis reset restores arenaFloorY");
        System.out.println("[PASS] testStalactiteNonZeroFloorAndWaveMantisArbitraryFloor");
    }

    private static void testAllNineStage1RoomsTopologyFrogsAndFlow() {
        LushCaveStage stage = new LushCaveStage();
        List<LushCaveStage.Room> rooms = stage.getRooms();
        List<SolidBlock> blocks = stage.getBlocks();

        // 1. Exactly 9 rooms
        assertEqual(9, rooms.size(), 0.0f, "Stage 1 has 9 rooms (R1..R9)");
        assertTrue(stage.getStartRoom() == rooms.get(0), "getStartRoom() is R1");
        assertTrue(stage.getArenaRoom() == rooms.get(7), "getArenaRoom() is R8");
        assertTrue(stage.getPlungeRoom() == rooms.get(8), "getPlungeRoom() is R9");

        // 2. Pairwise non-overlapping Room.contains() bounds
        for (int i = 0; i < rooms.size(); i++) {
            LushCaveStage.Room a = rooms.get(i);
            assertTrue(a.maxX > a.minX && a.maxY > a.minY, "Room " + a.name + " has positive dimensions");
            for (int j = i + 1; j < rooms.size(); j++) {
                LushCaveStage.Room b = rooms.get(j);
                float ox0 = Math.max(a.minX, b.minX);
                float ox1 = Math.min(a.maxX, b.maxX);
                float oy0 = Math.max(a.minY, b.minY);
                float oy1 = Math.min(a.maxY, b.maxY);
                boolean overlapsInterior = (ox1 > ox0) && (oy1 > oy0);
                assertTrue(!overlapsInterior, "Rooms must not overlap: " + a.name + " vs " + b.name);
            }
        }

        // 3. Every room spawn is inside room bounds, directly above solid ground, unobstructed, and spike-free
        for (int i = 0; i < rooms.size(); i++) {
            LushCaveStage.Room r = rooms.get(i);
            assertTrue(r.contains(r.spawnX, r.spawnY),
                    "Spawn (" + r.spawnX + "," + r.spawnY + ") inside room " + r.name);
            assertTrue(hasSolidFloorAt(blocks, r.spawnX, r.spawnY, 0.05f),
                    "Room " + r.name + " spawn (" + r.spawnX + "," + r.spawnY + ") must rest on solid ground");

            Rectangle standingBox = new Rectangle(r.spawnX - 0.38f, r.spawnY + 0.04f, 0.76f, 1.32f);
            for (SolidBlock b : blocks) {
                assertTrue(!standingBox.overlaps(b.getBounds()),
                        "Room " + r.name + " spawn standing collider overlaps solid " + b.getBounds());
            }
            for (LushCaveStage.SpikeHazard spike : stage.getSpikes()) {
                assertTrue(!standingBox.overlaps(spike.bounds),
                        "Room " + r.name + " spawn overlaps spike");
            }
        }

        // 4. Zero spikes in tutorial sandbox rooms R1(0), R2(1), R3(2), R4(3), R6(5), R7(6) (+ R8, R9)
        int[] spikeFreeIndices = {0, 1, 2, 3, 5, 6, 7, 8};
        for (int idx : spikeFreeIndices) {
            LushCaveStage.Room r = rooms.get(idx);
            Rectangle roomRect = new Rectangle(r.minX, r.minY, r.maxX - r.minX, r.maxY - r.minY);
            for (LushCaveStage.SpikeHazard spike : stage.getSpikes()) {
                assertTrue(!roomRect.overlaps(spike.bounds),
                        "Sandbox/non-synthesis room " + r.name + " must have 0 spikes");
            }
        }
        assertTrue(!stage.getSpikes().isEmpty(), "R5 Hollows Crossing has spikes for synthesis escalation");

        // 5. All 6 Tutorial Frogs rest cleanly on solid ground, match cleaned-up bindings, and dismiss cleanly
        int frogCount = 0;
        for (LushCaveStage.HintZone h : stage.getHints()) {
            if (!h.hasFrog) continue;
            frogCount++;
            assertTrue(hasSolidFloorAt(blocks, h.frogX, h.frogY, 0.05f),
                    "Tutorial Frog #" + frogCount + " at (" + h.frogX + "," + h.frogY + ") must perch on solid ground");
            assertTrue(stage.findRoomAt(h.frogX, h.frogY + 0.2f).contains(h.frogX, h.frogY + 0.2f),
                    "Tutorial Frog #" + frogCount + " must lie inside a room");

            // Ensure no stale "Z" climb prompt exists
            if (h.label1 != null && h.label1.toUpperCase().contains("CLIMB")) {
                assertTrue("SHIFT".equalsIgnoreCase(h.key1), "Climb frog key must be SHIFT, got " + h.key1);
            }
            if (h.label1 != null && h.label1.toUpperCase().contains("DASH")) {
                assertTrue("X".equalsIgnoreCase(h.key1), "Dash frog key must be X, got " + h.key1);
            }
            if (h.label1 != null && h.label1.toUpperCase().contains("GRAPPLE")) {
                assertTrue("E".equalsIgnoreCase(h.key1), "Grapple frog key must be E, got " + h.key1);
            }

            // Dismiss threshold check
            boolean hasDismiss = !Float.isNaN(h.dismissX) || !Float.isNaN(h.dismissY);
            assertTrue(hasDismiss, "Tutorial Frog #" + frogCount + " must have a dismiss threshold");
            assertTrue(!h.isDismissedBy(h.frogX, h.frogY),
                    "Tutorial Frog #" + frogCount + " should not be dismissed at its own perch");
            float testX = !Float.isNaN(h.dismissX) ? (h.facingRight ? h.dismissX + 1.0f : h.dismissX - 1.0f) : h.frogX;
            float testY = !Float.isNaN(h.dismissY) ? h.dismissY + 1.0f : h.frogY;
            assertTrue(h.isDismissedBy(testX, testY),
                    "Tutorial Frog #" + frogCount + " dismisses cleanly once player crosses threshold");
        }
        assertEqual(6, frogCount, 0.0f, "Stage 1 has 6 Tutorial Frogs across R1, R2, R3, R4, R6, R7");

        // 6. All DashCrystals & GrapplePoints lie inside rooms and not embedded inside solids
        assertTrue(stage.getDashCrystals().size() >= 7, "Stage 1 places DashCrystals across R3, R4, R5, R8, R9");
        for (DashCrystal dc : stage.getDashCrystals()) {
            LushCaveStage.Room r = stage.findRoomAt(dc.getX(), dc.getY());
            assertTrue(r.contains(dc.getX(), dc.getY()),
                    "DashCrystal (" + dc.getX() + "," + dc.getY() + ") inside room " + r.name);
            for (SolidBlock b : blocks) {
                assertTrue(!b.getBounds().contains(dc.getX(), dc.getY()),
                        "DashCrystal (" + dc.getX() + "," + dc.getY() + ") must not be inside solid rock");
            }
        }
        assertTrue(stage.getGrapplePoints().size() >= 8, "Stage 1 places GrapplePoints across R4, R5, R8");
        for (GrapplePoint gp : stage.getGrapplePoints()) {
            LushCaveStage.Room r = stage.findRoomAt(gp.getCenter().x, gp.getCenter().y);
            assertTrue(r.contains(gp.getCenter().x, gp.getCenter().y),
                    "GrapplePoint (" + gp.getCenter().x + "," + gp.getCenter().y + ") inside room " + r.name);
            for (SolidBlock b : blocks) {
                assertTrue(!b.getBounds().contains(gp.getCenter().x, gp.getCenter().y),
                        "GrapplePoint (" + gp.getCenter().x + "," + gp.getCenter().y + ") must not be inside solid rock");
            }
        }

        // 7. R6 cracked-rock barrier clears solid collision when its Rock shatters
        assertTrue(hasSolidCoveringPoint(stage.getBlocks(), 232.0f, 5.2f),
                "R6 exit doorway initially blocked by dynamic r6BarrierBlock");
        Rock r6Rock = null;
        for (Rock r : stage.getBreakables()) {
            if (r.getInitialX() >= 230.0f && r.getInitialX() <= 234.0f) {
                r6Rock = r;
                break;
            }
        }
        assertTrue(r6Rock != null, "R6 cracked exit Rock exists");
        r6Rock.takeHit(5);
        assertTrue(!r6Rock.isActive(), "R6 cracked exit Rock shatters on melee slash");
        stage.update(1.0f / 60.0f);
        assertTrue(stage.consumeSolidsDirty(), "Shattering R6 Rock marks solidsDirty");
        assertTrue(!hasSolidCoveringPoint(stage.getBlocks(), 232.0f, 5.2f),
                "R6 exit doorway clears solid barrier once Rock shatters");

        // 8. R7 tutorial stalactite directly hits anchored R7 Barrel on fall
        Barrels r7Barrel = null;
        for (Rock r : stage.getBreakables()) {
            if (r instanceof Barrels b && b.getInitialX() >= 247.0f && b.getInitialX() <= 252.0f) {
                r7Barrel = b;
                break;
            }
        }
        Stalactite r7TutStal = null;
        for (Stalactite s : stage.getStalactites()) {
            if (s.getInitialX() >= 247.0f && s.getInitialX() <= 252.0f) {
                r7TutStal = s;
                break;
            }
        }
        assertTrue(r7Barrel != null && r7TutStal != null, "R7 tutorial stalactite & barrel both exist");
        r7TutStal.trigger();
        boolean barrelHitByStalactite = false;
        for (int i = 0; i < 120 && r7TutStal.isActive(); i++) {
            r7TutStal.update(1.0f / 60.0f, stage.getBlocks());
            if (r7TutStal.isFalling() && r7TutStal.getCoreHitbox().overlaps(r7Barrel.getCoreHitbox())) {
                r7Barrel.onHeavyImpact();
                r7TutStal.onGroundHit();
                barrelHitByStalactite = true;
                break;
            }
        }
        assertTrue(barrelHitByStalactite && !r7Barrel.isActive(),
                "R7 tutorial stalactite cleanly shatters anchored Barrel underneath");

        // 9. R8 Crystal Waterfall Seal opens on WaveMantis defeat -> R9 Abyssal Chasm Plunge triggers Stage 2
        assertTrue(!stage.isLavaShaftOpen(), "Eastern Crystal Waterfall Seal starts closed");
        assertTrue(hasSolidCoveringPoint(stage.getBlocks(), 305.0f, 5.0f),
                "Crystal Waterfall Seal initially blocks eastern passage (305, 5)");
        assertTrue(!stage.isInStage2Trigger(317.0f, -27.0f),
                "Stage 2 trigger inactive while Crystal Waterfall Seal is closed");

        stage.unlockArenaAndOpenLavaShaft();
        assertTrue(stage.consumeSolidsDirty(), "Opening Crystal Waterfall Seal marks solidsDirty");
        assertTrue(stage.isLavaShaftOpen() && stage.isChasmOpen(), "Chasm / Lava Shaft open after boss defeat");
        assertTrue(!hasSolidCoveringPoint(stage.getBlocks(), 305.0f, 5.0f),
                "Eastern Crystal Waterfall Seal cleared at (305, 5)");
        assertTrue(!stage.isInStage2Trigger(317.0f, -10.0f),
                "Mid-chasm plunge (y=-10) does not prematurely trigger Stage 2");
        assertTrue(stage.isInStage2Trigger(317.0f, -27.0f),
                "Bottom of R9 Abyssal Chasm (317, -27) triggers Stage 2 transition");

        System.out.println("[PASS] testAllNineStage1RoomsTopologyFrogsAndFlow");
    }

    private static void testActionInputBuffersAndSingleConsumption() {
        PlayerInputHandler input = new PlayerInputHandler();

        // Grapple 0.10s buffer & single-consumption
        input.triggerGrappleForTest(true);
        assertTrue(input.isGrapplePressed(), "Grapple press populates buffer");
        input.tickBuffers(0.05f);
        assertTrue(input.isGrapplePressed(), "Grapple buffer persists at 0.05s");
        assertTrue(input.consumeGrappleBuffer(), "First consumeGrappleBuffer returns true");
        assertTrue(!input.consumeGrappleBuffer(), "Second consumeGrappleBuffer returns false (no double-firing)");
        assertTrue(!input.isGrapplePressed(), "Grapple buffer cleared after consumption");

        // Swing 0.10s buffer & expiry
        input.triggerSwingForTest(true);
        assertTrue(input.isSwingPressed(), "Swing press populates buffer");
        input.tickBuffers(0.06f);
        assertTrue(input.isSwingPressed(), "Swing buffer persists at 0.06s");
        assertTrue(input.consumeSwingBuffer(), "First consumeSwingBuffer returns true");
        assertTrue(!input.consumeSwingBuffer(), "Second consumeSwingBuffer returns false");

        input.triggerSwingForTest(true);
        input.tickBuffers(0.11f);
        assertTrue(!input.isSwingPressed(), "Swing buffer expires after 0.10s");

        // Bomb 0.10s buffer & single-consumption
        input.triggerBombForTest(true);
        assertTrue(input.isBombPressed(), "Bomb press populates buffer");
        input.tickBuffers(0.05f);
        assertTrue(input.consumeBombBuffer(), "First consumeBombBuffer returns true");
        assertTrue(!input.consumeBombBuffer(), "Second consumeBombBuffer returns false");

        System.out.println("[PASS] testActionInputBuffersAndSingleConsumption");
    }

    private static void testSwingFixedTimestepAndPostHitDashCancel() {
        PlayerController pc = new PlayerController();
        pc.setHasPickaxe(true);
        pc.getMotor().getPosition().set(5.0f, 5.0f);
        pc.getInput().triggerSwingForTest(true);
        assertTrue(pc.tryStartSwing(), "Player starts SwingState");
        assertTrue(pc.getStateMachine().getCurrentState() == pc.getSwingState(), "In SwingState");

        SwingState swing = pc.getSwingState();
        // logicUpdate must NOT advance swingTimer (fixed-timestep physicsUpdate owns it)
        for (int i = 0; i < 10; i++) {
            swing.logicUpdate(0.05f);
        }
        assertEqual(0.0f, swing.getSwingTimer(), 0.0001f, "logicUpdate does not advance swingTimer");

        // Advance physicsUpdate to 0.06s (< 0.11s): dash cancel should NOT fire yet
        swing.physicsUpdate(0.06f);
        assertEqual(0.06f, swing.getSwingTimer(), 0.001f, "physicsUpdate advances swingTimer");
        pc.getInput().triggerDashForTest(true);
        swing.physicsUpdate(0.02f); // 0.08s total, still < 0.11s
        assertTrue(pc.getStateMachine().getCurrentState() == swing,
                "Dash does not cancel swing before 0.11s post-hit window");

        // Advance past 0.11s with buffered dash -> cancels into DashState
        pc.getInput().triggerDashForTest(true);
        swing.physicsUpdate(0.04f); // 0.12s total >= 0.11s
        assertTrue(pc.getStateMachine().getCurrentState() == pc.getDashState(),
                "Buffered dash cancels SwingState at >= 0.11s");

        System.out.println("[PASS] testSwingFixedTimestepAndPostHitDashCancel");
    }

    private static void testBombsGatingPreservesAmmo() {
        PlayerController pc = new PlayerController();
        int initialBombs = pc.getBombAmmo();
        assertTrue(initialBombs > 0, "Player starts with bomb ammo");

        pc.setBombsEnabled(false);
        assertTrue(!pc.isBombsEnabled(), "Bombs disabled");
        pc.getInput().triggerBombForTest(true);
        assertTrue(pc.tryDropBomb() == null, "tryDropBomb returns null when bombs disabled");
        assertEqual(initialBombs, pc.getBombAmmo(), 0.0f, "Disabled tryDropBomb does not consume bomb ammo");
        assertTrue(pc.drainDroppedBombs().isEmpty(), "No bomb spawned when bombs disabled");

        pc.setBombsEnabled(true);
        assertTrue(pc.isBombsEnabled(), "Bombs re-enabled");
        pc.getInput().triggerBombForTest(true);
        assertTrue(pc.tryDropBomb() != null, "tryDropBomb succeeds when bombs enabled");
        assertEqual(initialBombs - 1, pc.getBombAmmo(), 0.0f, "Enabled tryDropBomb consumes 1 bomb ammo");
        assertEqual(1, pc.drainDroppedBombs().size(), 0.0f, "Enabled tryDropBomb spawns 1 bomb");

        System.out.println("[PASS] testBombsGatingPreservesAmmo");
    }

    private static void testDebugCheatDashToggleGated() {
        final Set<Integer> justPressedKeys = new HashSet<>();
        Input prevInput = Gdx.input;
        Gdx.input = (Input) Proxy.newProxyInstance(
                Input.class.getClassLoader(),
                new Class<?>[]{Input.class},
                (proxy, method, args) -> {
                    if ("isKeyJustPressed".equals(method.getName()) && args != null && args.length == 1) {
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
            assertTrue(!input.isDebugCheatsEnabled(), "debugCheatsEnabled defaults to false");
            justPressedKeys.add(Input.Keys.T);
            input.update();
            assertTrue(!input.isToggleDashesPressedThisFrame(), "Pressing T does not toggle max dashes when debugCheatsEnabled == false");
        } finally {
            Gdx.input = prevInput;
        }
        System.out.println("[PASS] testDebugCheatDashToggleGated");
    }

    private static void testHeadlessAudioNoOpSafety() {
        AssetManager assets = AssetManager.getInstance();
        assets.loadAudio();
        assets.playSound("sfx_jump");
        assets.playSound("sfx_boss_roar", 0.75f);
        assets.playMusic("bgm_lush_cave");
        assets.updateMusicVolume();
        assets.stopMusic();
        System.out.println("[PASS] testHeadlessAudioNoOpSafety");
    }

    private static void testPrologueCutsceneFlowAndSkip() {
        PrologueCutsceneRenderer cutscene = new PrologueCutsceneRenderer();
        assertEqual(0, cutscene.getCurrentSlide(), 0.0f, "Fresh PrologueCutsceneRenderer starts at slide 0");
        assertTrue(!cutscene.isFinished(), "Fresh PrologueCutsceneRenderer is not finished");

        // Headless render safety (no GL context)
        cutscene.render(null, 1280, 720);

        final int[] blipCount = {0};
        Runnable onBlip = () -> blipCount[0]++;

        // Walk cleanly through all 5 slides: let fade-in & typewriter type, then advance & fade-out
        for (int slide = 0; slide < PrologueCutsceneRenderer.SLIDE_COUNT; slide++) {
            assertEqual(slide, cutscene.getCurrentSlide(), 0.0f, "Cutscene is on expected slide " + slide);
            assertTrue(!cutscene.isFinished(), "Cutscene not yet finished on slide " + slide);

            // Step through fade-in + partial typewriter reveal
            for (int f = 0; f < 60; f++) {
                boolean done = cutscene.update(1.0f / 60.0f, false, false, onBlip);
                assertTrue(!done, "Cutscene should not finish mid-slide " + slide);
            }
            // First advance snaps full slide text if still typing; second advance starts fade-out
            cutscene.update(1.0f / 60.0f, true, false, onBlip);
            cutscene.update(1.0f / 60.0f, true, false, onBlip);

            // Step through fade-out transition into next slide (or completion on last slide)
            boolean completedOnFinal = false;
            for (int f = 0; f < 45; f++) {
                if (cutscene.update(1.0f / 60.0f, false, false, onBlip)) {
                    completedOnFinal = true;
                    break;
                }
            }
            if (slide == PrologueCutsceneRenderer.SLIDE_COUNT - 1) {
                assertTrue(completedOnFinal && cutscene.isFinished(),
                        "Cutscene finishes cleanly after final slide fade-out");
            } else {
                assertTrue(!completedOnFinal && !cutscene.isFinished(),
                        "Cutscene transitions to next slide rather than finishing early");
            }
        }
        assertTrue(blipCount[0] > 0, "Typewriter narration triggers onTextBlip callback");

        // Reset + immediate skip
        cutscene.reset();
        assertEqual(0, cutscene.getCurrentSlide(), 0.0f, "reset() returns to slide 0");
        assertTrue(!cutscene.isFinished(), "reset() clears finished state");
        boolean skipped = cutscene.update(1.0f / 60.0f, false, true, onBlip);
        assertTrue(skipped && cutscene.isFinished(), "skipPressed = true immediately finishes the cutscene");

        cutscene.dispose();
        System.out.println("[PASS] testPrologueCutsceneFlowAndSkip");
    }

    private static void testStage1To2TransitionFlowAndSkip() {
        StageTransitionRenderer transition = new StageTransitionRenderer();
        assertTrue(!transition.isActive(), "Transition starts inactive");
        assertTrue(!transition.hasSwapped(), "Transition starts unswapped");
        assertEqual(1.0f, transition.getRevealAlpha(), 0.001f, "Inactive transition has revealAlpha=1");

        // Headless render safety (no GL context)
        transition.render(null, 1280, 720);

        final int[] swapCount = {0};
        transition.start(() -> swapCount[0]++);
        assertTrue(transition.isActive(), "start() activates transition");
        assertTrue(!transition.hasSwapped(), "Midpoint swap has not fired immediately on start()");
        assertEqual(0.0f, transition.getRevealAlpha(), 0.001f, "Reveal alpha starts at 0");

        // Advance through Phase 1 + early Phase 2 (1.0s < 1.35s midpoint)
        for (int i = 0; i < 60; i++) {
            boolean done = transition.update(1.0f / 60.0f, false);
            assertTrue(!done, "Transition should not finish at 1.0s");
        }
        assertEqual(0, swapCount[0], 0.0f, "Midpoint callback must not fire before 1.35s");
        assertTrue(!transition.hasSwapped(), "hasSwapped() remains false before midpoint");

        // Advance past midpoint (to ~1.8s)
        for (int i = 0; i < 48; i++) {
            boolean done = transition.update(1.0f / 60.0f, false);
            assertTrue(!done, "Transition should not finish before 2.65s");
        }
        assertEqual(1, swapCount[0], 0.0f, "Midpoint callback fires exactly once after 1.35s");
        assertTrue(transition.hasSwapped(), "hasSwapped() is true after midpoint");

        // Advance through Phase 3 fade-in to smooth completion
        boolean finished = false;
        boolean sawPartialReveal = false;
        for (int i = 0; i < 80; i++) {
            if (transition.update(1.0f / 60.0f, false)) {
                finished = true;
                break;
            }
            float reveal = transition.getRevealAlpha();
            if (reveal > 0.05f && reveal < 0.95f) {
                sawPartialReveal = true;
            }
        }
        assertTrue(finished, "Transition completes smoothly within ~2.65s");
        assertTrue(sawPartialReveal, "Phase 3 smoothly ramps revealAlpha from 0 -> 1");
        assertTrue(!transition.isActive(), "Completed transition becomes inactive");
        assertEqual(1, swapCount[0], 0.0f, "Midpoint callback never fires more than once");

        // Test immediate skip before midpoint: fires midpoint callback once and finishes immediately
        final int[] skipSwapCount = {0};
        transition.start(() -> skipSwapCount[0]++);
        assertTrue(transition.isActive() && !transition.hasSwapped(), "Restarted transition resets state");
        boolean skipped = transition.update(1.0f / 60.0f, true);
        assertTrue(skipped, "skipPressed = true completes transition immediately");
        assertTrue(!transition.isActive(), "Skipped transition is inactive");
        assertTrue(transition.hasSwapped(), "Skipped transition marks hasSwapped()");
        assertEqual(1, skipSwapCount[0], 0.0f, "Skip fires midpoint callback exactly once if not yet fired");

        transition.dispose();
        System.out.println("[PASS] testStage1To2TransitionFlowAndSkip");
    }

    private static void testStageIntroSequencerAndIntroLock() {
        // 1. 4-phase StageIntroSequencer progression: ROOF_DROP -> IMPACT_RECOVER -> BOSS_REVEAL -> HAND_OFF -> IDLE
        StageIntroSequencer seq = new StageIntroSequencer();
        final int[] impactCount = {0};
        final int[] revealStartCount = {0};
        final int[] completeCount = {0};

        seq.startStageIntro(
                10f, 5f,
                true, 30f, 12f, 0.85f, 1.0f,
                "EOCAECILIA", "SUBTERRANEAN GUARDIAN",
                () -> impactCount[0]++,
                () -> revealStartCount[0]++,
                () -> completeCount[0]++
        );
        assertTrue(seq.isActive(), "StageIntroSequencer active after startStageIntro");
        assertTrue(seq.getPhase() == StageIntroSequencer.Phase.ROOF_DROP, "Starts in ROOF_DROP");

        // Still airborne for a moment
        seq.update(0.1f, false, false, null);
        assertTrue(seq.getPhase() == StageIntroSequencer.Phase.ROOF_DROP, "Remains in ROOF_DROP while airborne");
        assertEqual(0, impactCount[0], 0f, "onImpact not fired while airborne");

        // Ground contact transitions to IMPACT_RECOVER and fires onImpact once
        seq.update(0.05f, true, false, null);
        assertTrue(seq.getPhase() == StageIntroSequencer.Phase.IMPACT_RECOVER, "Ground contact enters IMPACT_RECOVER");
        assertEqual(1, impactCount[0], 0f, "onImpact fires once on landing");

        // Wait through IMPACT_RECOVER_DURATION -> BOSS_REVEAL
        for (int i = 0; i < 6; i++) {
            seq.update(0.12f, true, false, null);
        }
        assertTrue(seq.getPhase() == StageIntroSequencer.Phase.BOSS_REVEAL, "Enters BOSS_REVEAL after IMPACT_RECOVER");
        assertEqual(1, revealStartCount[0], 0f, "onBossRevealStart fires once when entering BOSS_REVEAL");

        // Wait through bossRevealDuration (1.0s) -> HAND_OFF
        for (int i = 0; i < 12; i++) {
            seq.update(0.1f, true, false, null);
        }
        assertTrue(seq.getPhase() == StageIntroSequencer.Phase.HAND_OFF
                || seq.getPhase() == StageIntroSequencer.Phase.IDLE, "Transitions to HAND_OFF / IDLE after boss reveal");

        // Finish HAND_OFF
        for (int i = 0; i < 10; i++) {
            seq.update(0.1f, true, false, null);
        }
        assertTrue(!seq.isActive(), "Returns to IDLE after HAND_OFF");
        assertEqual(1, completeCount[0], 0f, "onComplete fires exactly once");

        // 2. Standalone startBossReveal jumps straight to BOSS_REVEAL -> HAND_OFF -> IDLE
        final int[] bossRevealStart = {0};
        final int[] bossRevealDone = {0};
        seq.startBossReveal(
                20f, 8f, 0.85f, 0.5f,
                "WAVE MANTIS", "GUARDIAN OF THE LUSH CAVE",
                () -> bossRevealStart[0]++,
                () -> bossRevealDone[0]++
        );
        assertTrue(seq.getPhase() == StageIntroSequencer.Phase.BOSS_REVEAL, "startBossReveal starts in BOSS_REVEAL");
        assertEqual(1, bossRevealStart[0], 0f, "startBossReveal fires onBossRevealStart immediately");
        for (int i = 0; i < 15; i++) {
            seq.update(0.1f, true, false, null);
        }
        assertTrue(!seq.isActive(), "startBossReveal completes to IDLE");
        assertEqual(1, bossRevealDone[0], 0f, "startBossReveal fires onComplete once");

        // 3. Skip from ROOF_DROP sets consumeSnapToSpawn() once and fires onComplete
        final int[] skipDone = {0};
        seq.startStageIntro(
                14f, 6f,
                false, 0f, 0f, 1f, 0f,
                null, null,
                null, null,
                () -> skipDone[0]++
        );
        seq.update(0.05f, false, true, null);
        assertTrue(!seq.isActive(), "Skip from ROOF_DROP immediately finishes intro");
        assertTrue(seq.consumeSnapToSpawn(), "Skip from ROOF_DROP requests snap-to-spawn");
        assertTrue(!seq.consumeSnapToSpawn(), "consumeSnapToSpawn() clears flag on read");
        assertEqual(14f, seq.getSpawnX(), 0.001f, "getSpawnX() matches configured spawnX");
        assertEqual(6f, seq.getSpawnY(), 0.001f, "getSpawnY() matches configured spawnY");
        assertEqual(1, skipDone[0], 0f, "Skip fires onComplete once");

        // 4. PlayerController.setIntroLocked(true): ignores input, gravity still falls, tryTakeDamage returns false
        PlayerController player = new PlayerController();
        LushCaveStage stage = new LushCaveStage();
        player.getMotor().setSolids(stage.getBlocks());
        float startX = stage.getStartSpawnX();
        float startY = stage.getStartSpawnY() + 6.0f;
        player.respawnAt(startX, startY);
        player.setIntroLocked(true);
        assertTrue(player.isIntroLocked(), "PlayerController reports isIntroLocked() == true");

        int hpBefore = player.getHp();
        assertTrue(!player.tryTakeDamage(1), "tryTakeDamage returns false while introLocked");
        assertEqual(hpBefore, player.getHp(), 0f, "HP unchanged while introLocked");

        // Feed horizontal move input while introLocked; updateInput(dt) clears it so player must NOT move horizontally, but MUST fall under gravity
        for (int i = 0; i < 12; i++) {
            player.getInput().setMoveInputForTest(1, 0);
            player.updateInput(1.0f / 60.0f);
            player.stepPhysics(1.0f / 60.0f);
        }
        assertEqual(startX, player.getMotor().getPosition().x, 0.01f, "Horizontal input ignored while introLocked");
        assertTrue(player.getMotor().getPosition().y < startY - 0.1f, "Gravity still pulls player downward while introLocked");

        player.setIntroLocked(false);
        assertTrue(!player.isIntroLocked(), "setIntroLocked(false) unlocks player");

        seq.dispose();
        System.out.println("[PASS] testStageIntroSequencerAndIntroLock");
    }

    private static void testRoom1RoofEntryShaftClearAndSealsAfterLanding() {
        LushCaveStage stage = new LushCaveStage();
        assertTrue(!stage.isRoom1RoofSealed(), "Room 1 roof cap starts unsealed for intro roof drop");

        float spawnX = stage.getStartSpawnX();
        float spawnY = stage.getStartSpawnY();
        Rectangle dropShaft = new Rectangle(spawnX - 1.2f, spawnY + 0.05f, 2.4f, 14.45f);
        for (SolidBlock b : stage.getBlocks()) {
            assertTrue(!dropShaft.overlaps(b.getBounds()),
                    "Room 1 roof drop shaft must be 100% clear of solids initially, hit: " + b.getBounds());
        }

        stage.sealRoom1RoofCap();
        assertTrue(stage.isRoom1RoofSealed(), "sealRoom1RoofCap() marks roof cap as sealed");
        assertTrue(stage.consumeSolidsDirty(), "sealRoom1RoofCap() marks solidsDirty");

        boolean blocked = false;
        for (SolidBlock b : stage.getBlocks()) {
            if (dropShaft.overlaps(b.getBounds())) {
                blocked = true;
                break;
            }
        }
        assertTrue(blocked, "Room 1 roof drop shaft is blocked by solid roof cap after sealRoom1RoofCap()");
        System.out.println("[PASS] testRoom1RoofEntryShaftClearAndSealsAfterLanding");
    }

    private static void testFakeDragonIntroVisualsRoarAndReset() {
        FakeDragon dragon = new FakeDragon("Eocaecilia", FakeDragon.DEFAULT_MAX_HP);
        float initX = dragon.getHeadCenterX();
        float initY = dragon.getHeadCenterY();

        dragon.triggerHeadFireBreath(1.35f);
        for (int i = 0; i < 6; i++) {
            dragon.updateIntroVisuals(0.05f);
        }
        assertEqual(initX, dragon.getHeadCenterX(), 0.0001f, "updateIntroVisuals() must not move FakeDragon X");
        assertEqual(initY, dragon.getHeadCenterY(), 0.0001f, "updateIntroVisuals() must not move FakeDragon Y");
        assertTrue(dragon.getHeadAnimState() != FakeDragon.HeadAnimState.IDLE_CLOSED,
                "updateIntroVisuals() advances FakeDragon roar jaw animation");

        dragon.resetIntroRoar();
        assertTrue(dragon.getHeadAnimState() == FakeDragon.HeadAnimState.IDLE_CLOSED,
                "resetIntroRoar() cleanly closes FakeDragon jaw");
        assertEqual(0f, dragon.getHeadAnimTimer(), 0.0001f,
                "resetIntroRoar() resets headAnimTimer to 0");
        System.out.println("[PASS] testFakeDragonIntroVisualsRoarAndReset");
    }

    private static void testCrystalOvergrowthSixRoomsRoofCapStrawberriesAndTrigger() {
        CrystalOvergrowthStage stage2 = new CrystalOvergrowthStage();
        assertEqual(6, stage2.getRooms().size(), 0.0f, "CrystalOvergrowthStage has exactly 6 rooms");
        assertTrue(!stage2.isRoom1RoofSealed(), "CrystalOvergrowthStage R1 roof cap starts unsealed");

        // Verify crystalBlend rises from Zone A (0.0) -> Zone B (~0.5) -> Zone C (1.0)
        LushCaveStage.Room r1 = stage2.getRooms().get(0);
        LushCaveStage.Room r4 = stage2.getRooms().get(3);
        LushCaveStage.Room r6 = stage2.getRooms().get(5);
        float blendR1 = stage2.getCrystalBlend(r1.minX + 4.0f, r1.minY + 4.0f);
        float blendR4 = stage2.getCrystalBlend((r4.minX + r4.maxX) * 0.5f, (r4.minY + r4.maxY) * 0.5f);
        float blendR6 = stage2.getCrystalBlend(r6.maxX - 4.0f, r6.minY + 4.0f);
        assertTrue(blendR1 <= 0.15f, "Crystal blend starts near 0.0 in Room 1, got " + blendR1);
        assertTrue(blendR4 > blendR1 && blendR4 < blendR6,
                "Crystal blend rises monotonically across R1 -> R4 -> R6: " + blendR1 + ", " + blendR4 + ", " + blendR6);
        assertTrue(blendR6 >= 0.85f, "Crystal blend approaches 1.0 in Room 6, got " + blendR6);

        // Verify Room 1 roof shaft is clear initially
        float sx = stage2.getStartSpawnX();
        float sy = stage2.getStartSpawnY();
        Rectangle dropShaft = new Rectangle(sx - 0.35f, sy + 0.1f, 0.7f, StageIntroSequencer.ROOF_DROP_HEIGHT_OFFSET);
        for (SolidBlock b : stage2.getBlocks()) {
            assertTrue(!dropShaft.overlaps(b.getBounds()),
                    "Crystal Overgrowth R1 roof shaft must be clear initially, hit: " + b.getBounds());
        }

        // Seal roof cap and verify solidsDirty + blocked shaft
        stage2.sealRoom1RoofCap();
        assertTrue(stage2.isRoom1RoofSealed(), "sealRoom1RoofCap() marks R1 roof sealed");
        assertTrue(stage2.consumeSolidsDirty(), "sealRoom1RoofCap() marks solidsDirty");
        boolean shaftBlocked = false;
        for (SolidBlock b : stage2.getBlocks()) {
            if (dropShaft.overlaps(b.getBounds())) {
                shaftBlocked = true;
                break;
            }
        }
        assertTrue(shaftBlocked, "Crystal Overgrowth R1 roof shaft is blocked after sealRoom1RoofCap()");

        // Verify 3 Strawberries follow-then-collect on safe ground
        assertEqual(3, stage2.getTotalStrawberryCount(), 0.0f, "CrystalOvergrowthStage has 3 collectible Strawberries");
        assertEqual(0, stage2.getCollectedStrawberryCount(), 0.0f, "0 Strawberries collected initially");
        CrystalOvergrowthStage.Strawberry sb0 = stage2.getStrawberries().get(0);
        boolean collectedAir = sb0.tryCollect(0.016f, sb0.getHomeX(), sb0.getHomeY() - 0.5f, false, false);
        assertTrue(!collectedAir, "Strawberry must not collect while player is airborne");
        assertTrue(sb0.isFollowing(), "Strawberry enters follow state when touched");
        boolean collectedHazard = sb0.tryCollect(0.016f, sb0.getHomeX(), sb0.getHomeY() - 0.5f, true, true);
        assertTrue(!collectedHazard, "Strawberry must not collect while player is in hazard");
        boolean collectedSafe = sb0.tryCollect(0.016f, sb0.getHomeX(), sb0.getHomeY() - 0.5f, true, false);
        assertTrue(collectedSafe, "Strawberry collects on safe ground");
        assertTrue(sb0.isCollected(), "Strawberry marked collected");
        assertEqual(1, stage2.getCollectedStrawberryCount(), 0.0f, "Collected count increments to 1");

        // Verify stalactites exist in R3/R4
        assertTrue(!stage2.getStalactites().isEmpty(), "CrystalOvergrowthStage has CrystalStalactites in R3/R4");

        // Verify forgiving inset spike hitbox
        assertTrue(!stage2.getSpikes().isEmpty(), "CrystalOvergrowthStage has spike hazards");
        LushCaveStage.SpikeHazard firstSpike = stage2.getSpikes().get(0);
        Rectangle inset = stage2.getInsetSpikeHitbox(firstSpike);
        assertTrue(inset.width < firstSpike.bounds.width || inset.height < firstSpike.bounds.height,
                "Spike hitbox is inset for forgiving Celeste-style feel");
        Rectangle grazingEdge = new Rectangle(firstSpike.bounds.x - 0.05f, firstSpike.bounds.y, 0.06f, 0.06f);
        assertTrue(!stage2.isPlayerHittingSpike(grazingEdge), "Grazing outer spike edge does not kill player");
        Rectangle coreHit = new Rectangle(inset.x + inset.width * 0.25f, inset.y + inset.height * 0.25f,
                Math.max(0.05f, inset.width * 0.5f), Math.max(0.05f, inset.height * 0.5f));
        assertTrue(stage2.isPlayerHittingSpike(coreHit), "Core spike overlap kills player");

        // Verify R4 rock barrier clearing removes backing solid block
        int initialBlocks = stage2.getBlocks().size();
        Rock r4Rock = null;
        for (Rock r : stage2.getBreakables()) {
            if (!(r instanceof Barrels)) {
                r4Rock = r;
                break;
            }
        }
        assertTrue(r4Rock != null, "CrystalOvergrowthStage R4 has at least one Rock barricade");
        r4Rock.takeHit(Math.max(1, r4Rock.getHealth()));
        stage2.update(0.016f);
        assertTrue(stage2.consumeSolidsDirty(), "Breaking R4 Rock barricade marks solidsDirty");
        assertTrue(stage2.getBlocks().size() < initialBlocks, "Breaking R4 Rock barricade removes backing SolidBlock");

        // Verify R6 Stage 3 plunge trigger
        assertTrue(!stage2.isInStage3Trigger(CrystalOvergrowthStage.START_SPAWN_X, CrystalOvergrowthStage.START_SPAWN_Y),
                "Start spawn is not inside Stage 3 trigger");
        float plungeMidX = (CrystalOvergrowthStage.PLUNGE_MIN_X + CrystalOvergrowthStage.PLUNGE_MAX_X) * 0.5f;
        assertTrue(stage2.isInStage3Trigger(plungeMidX, CrystalOvergrowthStage.STAGE3_TRIGGER_Y - 1.0f),
                "Crystal plunge shaft bottom triggers Stage 3");

        System.out.println("[PASS] testCrystalOvergrowthSixRoomsRoofCapStrawberriesAndTrigger");
    }

    private static void testWaveMantisPhase2EnrageLeapSlamDazedCapAndReset() {
        WaveMantis boss = new WaveMantis(100.0f, 10.0f);
        boss.setArenaBounds(80.0f, 120.0f);
        boss.activate();
        assertTrue(!boss.isPhase2(), "WaveMantis starts in Phase 1");

        // 1. P1 DAZED hit cap = 3 hits -> exits DAZED early (DEFENSIVE_HOP)
        for (int i = 0; i < 360 && boss.getState() != WaveMantis.State.DASH_ATTACK; i++) {
            boss.updateBoss(1.0f / 60.0f, 92.0f, 10.0f);
        }
        assertTrue(boss.tryParry(boss.getCoreHitbox()), "Parry during DASH_ATTACK dazes WaveMantis in P1");
        assertTrue(boss.getState() == WaveMantis.State.DAZED, "WaveMantis enters DAZED");
        assertTrue(boss.onPlayerSwingHit(), "P1 DAZED hit 1 succeeds");
        boss.updateBoss(0.30f, 95.0f, 10.0f);
        assertTrue(boss.onPlayerSwingHit(), "P1 DAZED hit 2 succeeds");
        assertTrue(boss.getState() == WaveMantis.State.DAZED, "Still DAZED after 2 hits in P1");
        boss.updateBoss(0.30f, 95.0f, 10.0f);
        assertTrue(boss.onPlayerSwingHit(), "P1 DAZED hit 3 succeeds"); // hit 3 -> cap reached!
        assertTrue(boss.getState() == WaveMantis.State.DEFENSIVE_HOP,
                "P1 DAZED caps at 3 hits and transitions to DEFENSIVE_HOP, got: " + boss.getState());

        // 2. Drop HP <= 50% -> enters Phase 2 + PHASE_ROAR + consumePhase2RoarEvent()
        int halfHp = boss.getMaxHP() / 2;
        if (boss.getHp() > halfHp) {
            boss.takeDamage(boss.getHp() - halfHp);
        }
        boss.updateBoss(0.016f, 95.0f, 10.0f);
        assertTrue(boss.isPhase2(), "WaveMantis enters Phase 2 at <= 50% HP");
        assertTrue(boss.consumePhase2RoarEvent(), "consumePhase2RoarEvent() fires once on Phase 2 transition");
        assertTrue(!boss.consumePhase2RoarEvent(), "consumePhase2RoarEvent() clears after consumption");

        // 3. P2 DAZED hit cap = 2 hits -> exits DAZED early
        for (int i = 0; i < 420 && boss.getState() != WaveMantis.State.DASH_ATTACK; i++) {
            boss.updateBoss(1.0f / 60.0f, 92.0f, 10.0f);
        }
        assertTrue(boss.tryParry(boss.getCoreHitbox()), "Parry during DASH_ATTACK dazes WaveMantis in P2");
        assertTrue(boss.getState() == WaveMantis.State.DAZED, "WaveMantis enters DAZED in P2");
        assertTrue(boss.onPlayerSwingHit(), "P2 DAZED hit 1 succeeds");
        assertTrue(boss.getState() == WaveMantis.State.DAZED, "Still DAZED after 1 hit in P2");
        boss.updateBoss(0.30f, 95.0f, 10.0f);
        assertTrue(boss.onPlayerSwingHit(), "P2 DAZED hit 2 succeeds"); // hit 2 -> cap reached in P2!
        assertTrue(boss.getState() == WaveMantis.State.DEFENSIVE_HOP,
                "P2 DAZED caps at 2 hits and transitions to DEFENSIVE_HOP, got: " + boss.getState());

        // 4. High-camping player triggers LEAP_SLAM and emits arena tremor X on landing
        boolean sawLeapSlam = false;
        boolean sawTremor = false;
        for (int i = 0; i < 240; i++) {
            boss.updateBoss(0.05f, boss.getCenterX() + 2.0f, boss.getArenaFloorY() + 6.5f);
            WaveMantis.State st = boss.getState();
            if (st == WaveMantis.State.LEAP_SLAM_ASCEND
                    || st == WaveMantis.State.LEAP_SLAM_LOCK
                    || st == WaveMantis.State.LEAP_SLAM_DROP) {
                sawLeapSlam = true;
            }
            float tremorX = boss.consumeArenaTremorX();
            if (!Float.isNaN(tremorX)) {
                sawTremor = true;
                if (sawLeapSlam) {
                    break;
                }
            }
        }
        assertTrue(sawLeapSlam, "High-camping player triggers WaveMantis LEAP_SLAM");
        assertTrue(sawTremor, "WaveMantis LEAP_SLAM landing emits arena tremor X");

        // 5. Clean reset() restores P1, full HP, SLEEPING, and clears events
        boss.reset();
        assertTrue(!boss.isPhase2(), "reset() clears Phase 2 flag");
        assertEqual(boss.getMaxHP(), boss.getHp(), 0.0f, "reset() restores full HP");
        assertTrue(boss.getState() == WaveMantis.State.SLEEPING, "reset() returns to SLEEPING");
        assertTrue(!boss.consumePhase2RoarEvent(), "reset() clears phase2RoarEvent");
        assertTrue(Float.isNaN(boss.consumeArenaTremorX()), "reset() clears pendingArenaTremorX");
        System.out.println("[PASS] testWaveMantisPhase2EnrageLeapSlamDazedCapAndReset");
    }

    private static void testAllStagesSpikeAnchorsZeroFloating() {
        java.io.PrintStream origErr = System.err;
        java.io.ByteArrayOutputStream errBuf = new java.io.ByteArrayOutputStream();
        System.setErr(new java.io.PrintStream(errBuf));
        try {
            new LushCaveStage();
            new CrystalOvergrowthStage();
            new ObsidianDescentStage();
            BoxRoom boxRoom = new BoxRoom();
            for (BoxRoom.ArenaLayout layout : BoxRoom.ArenaLayout.values()) {
                boxRoom.loadLayout(layout);
            }
        } finally {
            System.setErr(origErr);
        }
        String errText = errBuf.toString();
        assertTrue(!errText.contains("Unanchored SpikeHazard"),
                "Zero floating spikes across all 4 stages, but got:\n" + errText);
        System.out.println("[PASS] testAllStagesSpikeAnchorsZeroFloating");
    }

    private static boolean hasSolidFloorAt(List<SolidBlock> blocks, float x, float y, float tol) {
        for (SolidBlock b : blocks) {
            Rectangle r = b.getBounds();
            float top = r.y + r.height;
            if (x >= r.x - 0.1f && x <= r.x + r.width + 0.1f && Math.abs(top - y) <= tol) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasSolidCoveringPoint(List<SolidBlock> blocks, float x, float y) {
        for (SolidBlock b : blocks) {
            if (b.getBounds().contains(x, y)) {
                return true;
            }
        }
        return false;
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
