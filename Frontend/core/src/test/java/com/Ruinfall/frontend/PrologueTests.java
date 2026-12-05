package com.Ruinfall.frontend;

import com.Ruinfall.frontend.core.ISolid;
import com.Ruinfall.frontend.input.PlayerInputHandler;
import com.Ruinfall.frontend.prologue.BerryCollectible;
import com.Ruinfall.frontend.prologue.CollapsingTile;
import com.Ruinfall.frontend.prologue.DashAwakeningController;
import com.Ruinfall.frontend.prologue.HairChain;
import com.Ruinfall.frontend.prologue.ProceduralAudio;
import com.Ruinfall.frontend.prologue.PrologueLevel;
import com.Ruinfall.frontend.prologue.PrologueRoom;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.List;
import java.util.Random;

public class PrologueTests {
    private static final float DT = 1.0f / 60.0f;

    public static void main(String[] args) {
        testRoomGeometryAndSpawns();
        testCollapsingTileTiming();
        testBridgeCollapseFront();
        testCoyoteJumpBufferAndNoDoubleJump();
        testBerryCollectibleLifecycle();
        testHairChainSegmentBounds();
        testDashAwakeningTimeScale();
        testChasmDashFeasibility();
        testProceduralAudioSynthesis();

        System.out.println("ALL PROLOGUE TESTS PASSED!");
    }

    private static void testRoomGeometryAndSpawns() {
        PrologueLevel level = new PrologueLevel();
        List<PrologueRoom> rooms = level.getRooms();
        assertTrue(rooms.size() == 4, "Should have 4 rooms");

        for (int i = 0; i < rooms.size(); i++) {
            PrologueRoom r = rooms.get(i);
            assertTrue(r.bounds.width >= 40.0f, "Room " + r.name + " width >= 40");
            assertTrue(r.bounds.height >= 22.5f, "Room " + r.name + " height >= 22.5");

            if (i + 1 < rooms.size()) {
                PrologueRoom next = rooms.get(i + 1);
                assertEqual(r.maxX(), next.minX(), 0.001f, "Adjacent rooms share X boundary");
            }

            // Spawn collider (0.8 x 1.375) must not overlap any solid
            Rectangle spawnCol = new Rectangle(r.spawnX - 0.4f, r.spawnY, 0.8f, 1.375f);
            Rectangle groundProbe = new Rectangle(r.spawnX - 0.38f, r.spawnY - 0.05f, 0.76f, 0.05f);
            boolean hasGroundBelow = false;
            for (ISolid s : level.getLiveSolids()) {
                assertTrue(!spawnCol.overlaps(s.getBounds()), "Spawn in " + r.name + " overlaps solid: " + s.getBounds());
                if (groundProbe.overlaps(s.getBounds())) {
                    hasGroundBelow = true;
                }
            }
            assertTrue(hasGroundBelow, "Spawn in " + r.name + " has solid ground within 0.05 below");
        }

        // Water pool rect must be non-solid
        for (Rectangle water : level.getWaterPools()) {
            for (ISolid s : level.getLiveSolids()) {
                assertTrue(!water.overlaps(s.getBounds()), "Water pool must not overlap solid");
            }
        }
        System.out.println("[PASS] testRoomGeometryAndSpawns");
    }

    private static void testCollapsingTileTiming() {
        CollapsingTile tile = new CollapsingTile(60, 6, 1, CollapsingTile.Style.ROOT_BRIDGE_A, 0.30f);
        assertTrue(tile.isSolid(), "Starts solid");
        assertTrue(tile.getState() == CollapsingTile.State.IDLE, "Starts IDLE");

        tile.trigger();
        assertTrue(tile.getState() == CollapsingTile.State.SHAKING, "Becomes SHAKING on trigger");
        assertTrue(tile.isSolid(), "Remains solid while SHAKING");

        // Advance 0.25s (< 0.30s)
        for (int i = 0; i < 15; i++) {
            tile.update(DT);
        }
        assertTrue(tile.getState() == CollapsingTile.State.SHAKING, "Still SHAKING at 0.25s");
        assertTrue(tile.isSolid(), "Still solid at 0.25s");

        // Advance past 0.30s
        for (int i = 0; i < 5; i++) {
            tile.update(DT);
        }
        assertTrue(tile.getState() == CollapsingTile.State.FALLING, "Transitions to FALLING after 0.30s");
        assertTrue(!tile.isSolid(), "Non-solid once FALLING");

        tile.reset();
        assertTrue(tile.getState() == CollapsingTile.State.IDLE, "Reset restores IDLE");
        assertTrue(tile.isSolid(), "Reset restores solidity");
        System.out.println("[PASS] testCollapsingTileTiming");
    }

    private static void testBridgeCollapseFront() {
        PrologueLevel level = new PrologueLevel();
        CollapsingTile firstA = findTile(level, 56);
        CollapsingTile endA = findTile(level, 75);
        CollapsingTile firstB = findTile(level, 89);

        assertTrue(firstA != null && endA != null && firstB != null, "Bridge tiles exist");

        // Stand on first A tile to start segment A wave front
        level.updateCollapsibles(DT, 56.5f, 7.0f, true, 0.4f);
        assertTrue(level.isSegAFrontActive(), "Seg A front starts");
        assertTrue(!level.isSegBFrontActive(), "Seg B front not started");

        // Advance ~20/9 seconds (134 frames at 60 Hz = 2.233s)
        for (int i = 0; i < 134; i++) {
            level.updateCollapsibles(DT, 50.0f, 7.0f, false, 0.4f);
        }

        assertTrue(endA.getState() != CollapsingTile.State.IDLE, "Tile x=75 triggered by 20/9s");
        assertTrue(firstB.getState() == CollapsingTile.State.IDLE, "Seg A front never triggers pier-side B tiles");
        System.out.println("[PASS] testBridgeCollapseFront");
    }

    private static void testCoyoteJumpBufferAndNoDoubleJump() {
        PrologueLevel level = new PrologueLevel();
        PlayerController player = createHeadlessProloguePlayer(level);

        // 1. Coyote time: step off ledge x=20 (floor A ends at x=20, y=4; puddle bed top is y=3)
        // Put player at x=19.5, y=4.0, moving right so they walk off at x=20.4 (collider left clears x=20)
        // Wait: better to test on a ledge drop where ground is far below, e.g. Room 2 entry x=55.5, y=7.0, walking right with bridge gone!
        // Remove bridge tiles first or just walk off Room 1 step2 (x=35.5, y=7.0 -> pit at y=1.0)
        player.respawnAt(35.8f, 7.0f);
        stepPlayer(player, 1, 0, false, false); // grounded on step2
        assertTrue(player.getMotor().isGrounded(), "Starts grounded on ledge");

        // Walk right off the ledge until just ungrounded
        int airFrames = 0;
        for (int i = 0; i < 30; i++) {
            stepPlayer(player, 1, 0, false, false);
            if (!player.getMotor().isGrounded()) {
                airFrames++;
                if (airFrames == 4) {
                    // Frame 5 after leaving ground: press jump!
                    stepPlayer(player, 1, 0, true, false);
                    break;
                }
            }
        }
        assertTrue(player.getVelocity().y > 5.0f, "Coyote jump on frame 5 succeeds (vy=" + player.getVelocity().y + ")");

        // Now test frame 8 after leaving ground (> 6 frames coyote) -> must fail
        PlayerController playerLate = createHeadlessProloguePlayer(level);
        playerLate.respawnAt(35.8f, 7.0f);
        stepPlayer(playerLate, 1, 0, false, false);
        airFrames = 0;
        for (int i = 0; i < 40; i++) {
            stepPlayer(playerLate, 1, 0, false, false);
            if (!playerLate.getMotor().isGrounded()) {
                airFrames++;
                if (airFrames == 8) {
                    stepPlayer(playerLate, 1, 0, true, false);
                    break;
                }
            }
        }
        assertTrue(playerLate.getVelocity().y <= 0.0f, "Jump on frame 8 after ledge does NOT succeed (vy=" + playerLate.getVelocity().y + ")");

        // 2. No double jump when airborne after coyote expires
        assertTrue(playerLate.getMaxAirJumps() == 0, "Prologue disables air double jump");
        stepPlayer(playerLate, 0, 0, true, false);
        assertTrue(playerLate.getVelocity().y <= 0.0f, "Mid-air jump does nothing with maxAirJumps=0");

        // 3. Jump buffer: 5 frames (0.0833s). Drop from y=5.5 onto floor at y=4.0
        // Press jump 4 frames before landing -> succeeds on landing
        PlayerController pBufHit = createHeadlessProloguePlayer(level);
        pBufHit.respawnAt(5.0f, 4.5f);
        // Let fall a tiny bit so coyote = 0 and player is falling toward y=4.0
        pBufHit.setVelocity(0f, -15.0f);
        // At vy=-15, dy per frame = -0.25; in ~2-3 frames lands. Trigger jump now!
        pBufHit.getInput().triggerJumpForTest(true);
        boolean jumpedOnLand = false;
        for (int i = 0; i < 5; i++) {
            if (pBufHit.getStateMachine().getCurrentState() != null) {
                pBufHit.getStateMachine().getCurrentState().logicUpdate(DT);
            }
            pBufHit.stepPhysics(DT);
            if (pBufHit.getVelocity().y > 5.0f) {
                jumpedOnLand = true;
                break;
            }
        }
        assertTrue(jumpedOnLand, "Jump pressed within 5 frames before landing executes on landing");

        // Press jump 7 frames before landing -> expires before landing
        PlayerController pBufMiss = createHeadlessProloguePlayer(level);
        pBufMiss.respawnAt(5.0f, 5.2f);
        pBufMiss.setVelocity(0f, -8.0f); // ~9 frames to fall 1.2 units
        pBufMiss.getInput().triggerJumpForTest(true);
        boolean jumpedLate = false;
        for (int i = 0; i < 12; i++) {
            if (i > 0) pBufMiss.getInput().triggerJumpForTest(false);
            if (pBufMiss.getStateMachine().getCurrentState() != null) {
                pBufMiss.getStateMachine().getCurrentState().logicUpdate(DT);
            }
            pBufMiss.stepPhysics(DT);
            if (pBufMiss.getVelocity().y > 5.0f) {
                jumpedLate = true;
            }
        }
        assertTrue(!jumpedLate, "Jump pressed >5 frames before landing does NOT fire on landing");

        System.out.println("[PASS] testCoyoteJumpBufferAndNoDoubleJump");
    }

    private static void testBerryCollectibleLifecycle() {
        BerryCollectible berry = new BerryCollectible(182.0f, 48.0f);
        assertTrue(berry.getState() == BerryCollectible.State.IDLE, "Berry starts IDLE");

        // Touch berry
        Rectangle touchBox = new Rectangle(181.6f, 47.4f, 0.8f, 1.375f);
        berry.update(DT, touchBox, 180.0f, 48.5f, false, false);
        assertTrue(berry.getState() == BerryCollectible.State.FOLLOWING, "Berry switches to FOLLOWING on touch");

        // Reset on death while following returns to IDLE
        berry.resetOnDeath();
        assertTrue(berry.getState() == BerryCollectible.State.IDLE, "Berry resets to IDLE on death");
        assertEqual(182.0f, berry.getX(), 0.001f, "Berry returns to anchor X");

        // Touch again, follow, test collapsing ground does NOT collect
        berry.update(DT, touchBox, 180.0f, 48.5f, false, false);
        for (int i = 0; i < 30; i++) {
            berry.update(DT, touchBox, 183.0f, 38.0f, true, true);
        }
        assertTrue(berry.getState() == BerryCollectible.State.FOLLOWING, "Does not collect on collapsing ground");

        // Stand on non-collapsing ground for 0.25s -> collects!
        for (int i = 0; i < 16; i++) {
            berry.update(DT, touchBox, 183.0f, 38.0f, true, false);
        }
        assertTrue(berry.isCollected(), "Collects after 0.25s on solid non-collapsing ground");
        System.out.println("[PASS] testBerryCollectibleLifecycle");
    }

    private static void testHairChainSegmentBounds() {
        HairChain chain = new HairChain();
        chain.reset(10.0f, 5.0f);
        Random rng = new Random(42L);
        float ax = 10.0f;
        float ay = 5.0f;

        for (int step = 0; step < 300; step++) {
            float vx = (rng.nextFloat() * 2f - 1f) * 30.0f;
            float vy = (rng.nextFloat() * 2f - 1f) * 30.0f;
            ax += vx * DT;
            ay += vy * DT;
            chain.update(DT, ax, ay, vx, vy, vx >= 0 ? 1 : -1, step % 2);
            for (int i = 1; i < HairChain.NODE_COUNT; i++) {
                float dx = chain.getNodePxX(i) - chain.getNodePxX(i - 1);
                float dy = chain.getNodePxY(i) - chain.getNodePxY(i - 1);
                float dist = (float) Math.sqrt(dx * dx + dy * dy);
                assertTrue(dist <= HairChain.MAX_SEG_LEN_PX + 0.001f,
                    "Hair segment " + i + " exceeded max length: " + dist);
            }
        }
        System.out.println("[PASS] testHairChainSegmentBounds");
    }

    private static void testDashAwakeningTimeScale() {
        DashAwakeningController ctrl = new DashAwakeningController();
        // Before chasm: stays 1.0
        ctrl.update(DT, 165.0f, false, false);
        assertEqual(1.0f, ctrl.getTimeScale(), 0.001f, "Before awakening X, timeScale is 1.0");
        assertTrue(!ctrl.isAwakeningActive(), "Not active before awakening X");

        // Airborne past 169.5 -> triggers and eases to 0.25 over 0.10s
        for (int i = 0; i < 10; i++) {
            ctrl.update(DT, 170.5f, false, false);
        }
        assertTrue(ctrl.isAwakeningActive(), "Awakening active");
        assertTrue(ctrl.isDashUnlocked(), "Dash unlocked");
        assertEqual(0.25f, ctrl.getTimeScale(), 0.01f, "timeScale reaches 0.25 during slowmo");

        // Dash starts -> ends slowmo and eases back to 1.0 over 0.15s
        ctrl.update(DT, 171.0f, false, true);
        assertTrue(!ctrl.isAwakeningActive(), "Awakening ends when dashing");
        for (int i = 0; i < 15; i++) {
            ctrl.update(DT, 175.0f, false, false);
        }
        assertEqual(1.0f, ctrl.getTimeScale(), 0.01f, "timeScale returns to 1.0 after dash");
        System.out.println("[PASS] testDashAwakeningTimeScale");
    }

    private static void testChasmDashFeasibility() {
        // Run 1: Run off Room 4 crumble lip, jump at edge, hold right, dash right at apex -> MUST land at x >= 182
        PrologueLevel levelWithDash = new PrologueLevel();
        PlayerController pDash = createHeadlessProloguePlayer(levelWithDash);
        pDash.respawnAt(165.5f, 37.0f);

        boolean jumped = false;
        boolean dashed = false;
        boolean landedFarSide = false;
        for (int i = 0; i < 180; i++) {
            Vector2 pos = pDash.getMotor().getPosition();
            float halfW = pDash.getMotor().getCurrentColliderSize().x * 0.5f;
            boolean jumpPress = false;
            boolean dashPress = false;

            if (!jumped && pos.x >= 168.0f && pDash.getMotor().isGrounded()) {
                jumpPress = true;
                jumped = true;
            }
            if (jumped && !dashed && !pDash.getMotor().isGrounded() && pos.x > 169.5f && pDash.getVelocity().y <= 0.8f) {
                pDash.setCanDash(true);
                pDash.getDashes().forceRefill();
                dashPress = true;
                dashed = true;
            }

            pDash.getInput().setMoveInputForTest(1, 0);
            pDash.getInput().triggerJumpForTest(jumpPress || (jumped && pDash.getVelocity().y > 0f));
            if (dashPress) {
                pDash.getInput().triggerDashForTest(false);
            }
            if (pDash.getStateMachine().getCurrentState() != null) {
                pDash.getStateMachine().getCurrentState().logicUpdate(DT);
            }
            pDash.stepPhysics(DT);
            if (levelWithDash.updateCollapsibles(DT, pos.x, pos.y, pDash.getMotor().isGrounded(), halfW)) {
                pDash.getMotor().setSolids(levelWithDash.getLiveSolids());
            }

            pos = pDash.getMotor().getPosition();
            if (pDash.getMotor().isGrounded() && pos.x >= PrologueLevel.CHASM_LANDING_X) {
                landedFarSide = true;
                break;
            }
        }
        assertTrue(jumped && dashed, "Scripted dash run executed both jump and dash");
        assertTrue(landedFarSide, "Jump + right dash at apex lands on far side x >= 182 (finalX="
            + pDash.getMotor().getPosition().x + ")");

        // Run 2: Same jump WITHOUT dash -> MUST fall into chasm (x < 182 when y < 36)
        PrologueLevel levelNoDash = new PrologueLevel();
        PlayerController pNoDash = createHeadlessProloguePlayer(levelNoDash);
        pNoDash.respawnAt(165.5f, 37.0f);

        boolean jumpedNoDash = false;
        boolean fellShort = false;
        for (int i = 0; i < 180; i++) {
            Vector2 pos = pNoDash.getMotor().getPosition();
            float halfW = pNoDash.getMotor().getCurrentColliderSize().x * 0.5f;
            boolean jumpPress = false;
            if (!jumpedNoDash && pos.x >= 168.0f && pNoDash.getMotor().isGrounded()) {
                jumpPress = true;
                jumpedNoDash = true;
            }
            pNoDash.getInput().setMoveInputForTest(1, 0);
            pNoDash.getInput().triggerJumpForTest(jumpPress || (jumpedNoDash && pNoDash.getVelocity().y > 0f));
            if (pNoDash.getStateMachine().getCurrentState() != null) {
                pNoDash.getStateMachine().getCurrentState().logicUpdate(DT);
            }
            pNoDash.stepPhysics(DT);
            if (levelNoDash.updateCollapsibles(DT, pos.x, pos.y, pNoDash.getMotor().isGrounded(), halfW)) {
                pNoDash.getMotor().setSolids(levelNoDash.getLiveSolids());
            }

            pos = pNoDash.getMotor().getPosition();
            if (pos.y < 36.0f && pos.x < PrologueLevel.CHASM_LANDING_X) {
                fellShort = true;
                break;
            }
        }
        assertTrue(jumpedNoDash && fellShort, "Jump without dash falls short of landing (x="
            + pNoDash.getMotor().getPosition().x + ")");

        System.out.println("[PASS] testChasmDashFeasibility");
    }

    private static void testProceduralAudioSynthesis() {
        long t0 = System.nanoTime();
        byte[][] sfx = {
            ProceduralAudio.synthStepMoss(0),
            ProceduralAudio.synthStepMoss(1),
            ProceduralAudio.synthStepMoss(2),
            ProceduralAudio.synthJump(),
            ProceduralAudio.synthLand(),
            ProceduralAudio.synthGrab(),
            ProceduralAudio.synthDash(),
            ProceduralAudio.synthRefill(),
            ProceduralAudio.synthDeath(),
            ProceduralAudio.synthRespawn(),
            ProceduralAudio.synthCrack(),
            ProceduralAudio.synthDrip(),
            ProceduralAudio.synthBerry(),
            ProceduralAudio.synthSlowmo(),
            ProceduralAudio.synthFrogCroak(),
            ProceduralAudio.synthGeckoChirp(),
            ProceduralAudio.synthMothTrill(),
            ProceduralAudio.synthDialogueBlip()
        };
        for (int i = 0; i < sfx.length; i++) {
            verifyWav(sfx[i], "SFX#" + i);
        }

        byte[] amb = ProceduralAudio.synthMusicAmbient();
        byte[] pulse = ProceduralAudio.synthMusicPulse();
        int ambSamples = verifyWav(amb, "music_ambient");
        int pulseSamples = verifyWav(pulse, "music_pulse");
        assertTrue(Math.abs(ambSamples - pulseSamples) <= 1, "Music loop sample counts match (" + ambSamples + " vs " + pulseSamples + ")");

        long elapsedMs = (System.nanoTime() - t0) / 1_000_000L;
        System.out.println("[INFO] Full procedural audio generation took " + elapsedMs + " ms");
        assertTrue(elapsedMs < 3000, "Audio generation completes under 3 seconds (" + elapsedMs + "ms)");
        System.out.println("[PASS] testProceduralAudioSynthesis");
    }

    private static int verifyWav(byte[] wav, String name) {
        assertTrue(wav != null && wav.length > 44, name + " WAV non-empty");
        ByteBuffer bb = ByteBuffer.wrap(wav).order(ByteOrder.LITTLE_ENDIAN);
        assertTrue(bb.get(0) == 'R' && bb.get(1) == 'I' && bb.get(2) == 'F' && bb.get(3) == 'F', name + " RIFF");
        assertTrue(bb.get(8) == 'W' && bb.get(9) == 'A' && bb.get(10) == 'V' && bb.get(11) == 'E', name + " WAVE");
        assertTrue(bb.getShort(20) == 1, name + " PCM format");
        assertTrue(bb.getShort(22) == 1, name + " mono");
        assertTrue(bb.getInt(24) == ProceduralAudio.SAMPLE_RATE, name + " sampleRate");
        int dataBytes = bb.getInt(40);
        assertTrue(dataBytes == wav.length - 44, name + " data chunk length matches");
        int samples = dataBytes / 2;
        int peak = 0;
        for (int i = 0; i < samples; i++) {
            short s = bb.getShort(44 + i * 2);
            int abs = Math.abs((int) s);
            if (abs > peak) peak = abs;
        }
        assertTrue(peak > 1000, name + " peak > 1000 (peak=" + peak + ")");
        return samples;
    }

    private static PlayerController createHeadlessProloguePlayer(PrologueLevel level) {
        PlayerController p = new PlayerController();
        p.getInput().setProfile(PlayerInputHandler.Profile.PROLOGUE);
        p.getStats().maxAirJumps = 0;
        p.getStats().jumpBufferTime = 5.0f / 60.0f;
        p.applyConfiguration();
        p.setCanDash(false);
        p.setHitInvulnerabilityEnabled(false);
        p.getMotor().setSolids(level.getLiveSolids());
        return p;
    }

    private static void stepPlayer(PlayerController p, int mx, int my, boolean jump, boolean dash) {
        p.getInput().setMoveInputForTest(mx, my);
        if (jump) {
            p.getInput().triggerJumpForTest(true);
        }
        if (dash) {
            p.getInput().triggerDashForTest(false);
        }
        if (p.getStateMachine().getCurrentState() != null) {
            p.getStateMachine().getCurrentState().logicUpdate(DT);
        }
        p.stepPhysics(DT);
    }

    private static CollapsingTile findTile(PrologueLevel level, int tileX) {
        for (CollapsingTile ct : level.getCollapsingTiles()) {
            if (ct.getTileX() == tileX) return ct;
        }
        return null;
    }

    private static void assertEqual(float expected, float actual, float eps, String msg) {
        if (Math.abs(expected - actual) > eps) {
            throw new AssertionError(msg + " (expected=" + expected + ", actual=" + actual + ")");
        }
    }

    private static void assertTrue(boolean cond, String msg) {
        if (!cond) {
            throw new AssertionError(msg);
        }
    }
}
