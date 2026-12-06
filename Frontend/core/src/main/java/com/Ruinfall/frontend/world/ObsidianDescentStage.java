package com.Ruinfall.frontend.world;

import com.Ruinfall.frontend.objects.Interactables.Barrels;
import com.Ruinfall.frontend.objects.Interactables.DashCrystal;
import com.Ruinfall.frontend.objects.Interactables.GrapplePoint;
import com.Ruinfall.frontend.objects.Interactables.Rock;
import com.Ruinfall.frontend.objects.Interactables.Stalactite;
import com.Ruinfall.frontend.objects.hazards.LavaHazard;
import com.Ruinfall.frontend.objects.hazards.SpikeHazard;
import com.Ruinfall.frontend.objects.items.ItemType;
import com.Ruinfall.frontend.systems.StalactiteFactory;
import com.Ruinfall.frontend.visuals.CelesteAutotiler;
import com.Ruinfall.frontend.visuals.ObsidianDescentTextures;
import com.Ruinfall.frontend.visuals.ReflectionTileSheets;
import com.Ruinfall.frontend.visuals.StageDecorHelper;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Stage 2: Obsidian Descent — 6-room pure-parkour gauntlet (zero enemies, zero bosses).
 *
 * <p>Transitions visually from deep emerald-slate (R1-R2) through fractured basalt & amber (R3-R4)
 * into glowing volcanic obsidian & magma (R5-R6), culminating in the Stage 3 Caldera Plunge.
 *
 * <p>Room sequence:
 * <ol>
 *   <li>R1: The Chasm Drop    — Open 3.0u ceiling entry shaft + DashCrystal chain over spikes</li>
 *   <li>R2: Grapple Canopy    — 3 chained GrapplePoints + mid-air DashCrystal + Strawberry #1</li>
 *   <li>R3: The Pogo Chimney  — Vertical wall-climb ascent + spike/stalactite pogo</li>
 *   <li>R4: Shatter Run       — 1-HP Rock barricades + Stalactites over explosive Barrels + Strawberry #2</li>
 *   <li>R5: Magma Crossing    — Lethal LavaHazard pits + obsidian islands + grapple/pogo + Strawberry #3</li>
 *   <li>R6: The Caldera Plunge — Full-kit synthesis (Dash -> Grapple -> Pogo -> Wall-climb) -> Stage 3 shaft</li>
 * </ol>
 */
public class ObsidianDescentStage {

    /**
     * Optional collectible Strawberry (Celeste-style follow-until-safe-ground).
     * Floats at (homeX, homeY), follows the player smoothly once touched, and finalizes
     * collection when the player is grounded outside hazards.
     */
    public static class Strawberry {
        public final float homeX;
        public final float homeY;
        public float x;
        public float y;
        public boolean following = false;
        public boolean collected = false;
        private float bobTime = 0f;

        public Strawberry(float homeX, float homeY) {
            this.homeX = homeX;
            this.homeY = homeY;
            this.x = homeX;
            this.y = homeY;
        }

        public float getX() { return x; }
        public float getY() { return y; }
        public float getHomeX() { return homeX; }
        public float getHomeY() { return homeY; }
        public boolean isFollowing() { return following; }
        public boolean isCollected() { return collected; }

        public void update(float dt) {
            bobTime += dt;
            if (!following && !collected) {
                x = homeX;
                y = homeY + MathUtils.sin(bobTime * 3.4f) * 0.18f;
            }
        }

        /**
         * Updates follow state and checks whether the strawberry is collected on safe ground.
         *
         * @return true on the exact frame this strawberry becomes collected (for SFX + VFX).
         */
        public boolean tryCollect(float dt, float playerX, float playerY, boolean playerGrounded, boolean inHazard) {
            if (collected) return false;
            if (!following) {
                float dx = playerX - x;
                float dy = (playerY + 0.5f) - y;
                if (dx * dx + dy * dy <= 1.35f * 1.35f) {
                    following = true;
                }
            }
            if (following) {
                float targetX = playerX - 0.75f;
                float targetY = playerY + 1.35f + MathUtils.sin(bobTime * 5.0f) * 0.12f;
                float lerp = Math.min(1.0f, dt * 7.0f);
                x = MathUtils.lerp(x, targetX, lerp);
                y = MathUtils.lerp(y, targetY, lerp);
                if (playerGrounded && !inHazard) {
                    collected = true;
                    following = false;
                    return true;
                }
            }
            return false;
        }

        /**
         * Resets an uncollected strawberry back to its home alcove on room respawn.
         */
        public void resetIfNotCollected() {
            if (!collected) {
                following = false;
                x = homeX;
                y = homeY;
            }
        }
    }

    private static class RockBarrier {
        final Rock rock;
        final SolidBlock backingBlock;

        RockBarrier(Rock rock, SolidBlock backingBlock) {
            this.rock = rock;
            this.backingBlock = backingBlock;
        }
    }

    // Core spawn & Stage 3 plunge coordinates
    public static final float START_SPAWN_X = 5.0f;
    public static final float START_SPAWN_Y = 5.5f;

    public static final float PLUNGE_SHAFT_MIN_X = 257.0f;
    public static final float PLUNGE_SHAFT_MAX_X = 265.0f;
    public static final float PLUNGE_SHAFT_BOTTOM_Y = -16.0f;
    public static final float STAGE3_TRIGGER_Y = -10.0f;

    private static final float TILE_UNIT = 0.5f;

    private final List<SolidBlock> blocks = new ArrayList<>();
    private final Set<SolidBlock> ceilingBlocks = new HashSet<>();
    private final Set<SolidBlock> bareStoneBlocks = new HashSet<>();
    private final List<LushCaveStage.SpikeHazard> spikes = new ArrayList<>();
    private final List<LavaHazard> lavaHazards = new ArrayList<>();
    private final List<GrapplePoint> grapplePoints = new ArrayList<>();
    private final List<DashCrystal> dashCrystals = new ArrayList<>();
    private final List<Stalactite> stalactites = new ArrayList<>();
    private final List<Rock> breakables = new ArrayList<>();
    private final List<RockBarrier> rockBarriers = new ArrayList<>();
    private final List<Strawberry> strawberries = new ArrayList<>();
    private final List<LushCaveStage.Room> rooms = new ArrayList<>();
    // Pre-computed darker crystal clusters, deeper overgrowth props, torches & seam overlays (built once at load time)
    private final List<StageDecorHelper.CrystalCluster> bgCrystalClusters = new ArrayList<>();
    private final List<StageDecorHelper.CrystalCluster> fgCrystalClusters = new ArrayList<>();
    private final List<StageDecorHelper.OvergrowthProp> overgrowthProps = new ArrayList<>();
    private final List<StageDecorHelper.TorchLight> torches = new ArrayList<>();
    private final List<StageDecorHelper.SeamOverlay> seamOverlays = new ArrayList<>();

    private SolidBlock r1RoofCapBlock;
    private boolean r1RoofSealed = false;
    private boolean solidsDirty = false;
    private float animTime = 0f;

    // Autotile grid (mirrors LushCaveStage)
    private float worldMinX, worldMaxX, worldMinY, worldMaxY;
    private float gridMinX, gridMinY;
    private int gridCols, gridRows;
    private byte[][] tileGrid;
    private int[][] resolvedTiles;

    // Zero-allocation reusable scratch colors & hitboxes for update()/render()/collision
    private final Color scratchTileColor = new Color(1f, 1f, 1f, 1f);
    private final Color emeraldSlateTint = new Color(0.68f, 0.90f, 0.84f, 1.0f);
    private final Color grassCanopyTint = new Color(0.84f, 0.96f, 0.88f, 1.0f);
    private final Color basaltAmberTint = new Color(0.62f, 0.54f, 0.56f, 1.0f);
    private final Color obsidianCoreTint = new Color(0.46f, 0.50f, 0.66f, 1.0f);
    private final Color crystalTransitionTint = new Color(0.56f, 0.90f, 1.0f, 1.0f);
    private final Rectangle scratchSpikeHitbox = new Rectangle();

    public ObsidianDescentStage() {
        buildRooms();
        buildGeometry();
        buildInteractables();
        buildAutotileGrid();
        buildSeamOverlays();
        buildCrystalClustersAndOvergrowth();
        buildTorches();
        validateAllSpikes();
    }

    private void buildRooms() {
        rooms.clear();
        // R1: The Chasm Drop
        rooms.add(new LushCaveStage.Room("The Chasm Drop", 0.0f, 44.0f, 0.0f, 16.0f, START_SPAWN_X, START_SPAWN_Y));
        // R2: Grapple Canopy
        rooms.add(new LushCaveStage.Room("Grapple Canopy", 44.0f, 94.0f, 0.0f, 20.0f, 46.5f, 6.0f));
        // R3: The Pogo Chimney
        rooms.add(new LushCaveStage.Room("The Pogo Chimney", 94.0f, 122.0f, 8.0f, 36.0f, 96.5f, 10.0f));
        // R4: Shatter Run
        rooms.add(new LushCaveStage.Room("Shatter Run", 122.0f, 172.0f, 24.0f, 38.0f, 124.5f, 28.0f));
        // R5: Magma Crossing
        rooms.add(new LushCaveStage.Room("Magma Crossing", 172.0f, 224.0f, 16.0f, 36.0f, 174.5f, 28.0f));
        // R6: The Caldera Plunge
        rooms.add(new LushCaveStage.Room("The Caldera Plunge", 224.0f, 268.0f, -16.0f, 36.0f, 226.5f, 25.0f));
    }

    private void buildGeometry() {
        // =========================================================================
        // R1: The Chasm Drop (x = 0..44, y = 0..16)
        // Open 3.0u ceiling shaft directly over (5.0, 5.5) at x=[3.5, 6.5]
        // =========================================================================
        addBareStone(-2.0f, -4.0f, 2.0f, 22.0f);       // West stage boundary wall
        addCeiling(0.0f, 14.0f, 3.5f, 4.0f);           // West ceiling lip (stops at x=3.5)
        addCeiling(6.5f, 14.0f, 37.5f, 4.0f);          // East ceiling (starts at x=6.5 -> 3.0u shaft)
        r1RoofCapBlock = new SolidBlock(3.5f, 14.0f, 3.0f, 1.5f, Color.DARK_GRAY); // Invisible physics-only cap

        addBlock(0.0f, 0.0f, 11.0f, 5.5f);             // Spawn landing platform (top y=5.5)
        addBlock(11.0f, 0.0f, 26.0f, 2.0f);            // Recessed spike bed floor (top y=2.0)
        spikes.add(new LushCaveStage.SpikeHazard(11.5f, 2.0f, 10.5f, 0.75f));
        addBareStone(22.5f, 2.0f, 3.5f, 4.0f);         // Mid-chasm stepping pillar (top y=6.0)
        spikes.add(new LushCaveStage.SpikeHazard(26.5f, 2.0f, 10.0f, 0.75f));
        addBlock(37.0f, 0.0f, 7.0f, 6.0f);             // East landing into R2 (top y=6.0)

        // =========================================================================
        // R2: Grapple Canopy (x = 44..94, y = 0..20)
        // 3 chained GrapplePoints + mid-room breather ledge + mid-air DashCrystal + Strawberry #1
        // =========================================================================
        addCeiling(44.0f, 19.0f, 50.0f, 2.0f);         // High canopy ceiling (3.5u above alcove)
        addBlock(44.0f, 0.0f, 6.0f, 6.0f);             // West launch deck (top y=6.0)
        addBlock(50.0f, 0.0f, 36.0f, 2.0f);            // Recessed chasm floor
        spikes.add(new LushCaveStage.SpikeHazard(50.5f, 2.0f, 15.5f, 0.75f));
        addBareStone(66.5f, 2.0f, 3.5f, 5.0f);         // Mid-room breather ledge (top y=7.0)
        spikes.add(new LushCaveStage.SpikeHazard(70.5f, 2.0f, 15.0f, 0.75f));
        addBareStone(61.0f, 14.5f, 5.0f, 1.0f);        // Upper alcove for Strawberry #1 (top y=15.5)
        addBareStone(86.0f, 0.0f, 8.0f, 10.0f);        // Elevated wall-climb exit into R3 (top y=10.0)

        // =========================================================================
        // R3: The Pogo Chimney (x = 94..122, y = 8..36)
        // Alternating wall-climb faces (5.0u spacing) + rest ledges <= 6.0u vertical
        // =========================================================================
        addCeiling(94.0f, 34.0f, 28.0f, 3.0f);         // Chimney roof
        addBlock(94.0f, 0.0f, 28.0f, 10.0f);           // Chimney base floor (top y=10.0)
        addBareStone(94.0f, 18.0f, 6.0f, 16.0f);       // West chimney wall (east face x=100.0)
        addBareStone(116.0f, 10.0f, 6.0f, 18.0f);      // East chimney wall -> R4 ridge (top y=28.0)

        addBareStone(104.0f, 10.0f, 3.5f, 2.5f);       // Step block on floor (top y=12.5)
        spikes.add(new LushCaveStage.SpikeHazard(100.5f, 10.0f, 3.0f, 0.75f)); // Optional pogo pad

        addBareStone(108.0f, 14.5f, 8.0f, 1.5f);       // Tier 1 east rest ledge (top y=16.0)
        spikes.add(new LushCaveStage.SpikeHazard(108.5f, 16.0f, 2.0f, 0.75f)); // Pogo lip on Tier 1

        addBareStone(100.0f, 20.5f, 5.0f, 1.5f);       // Tier 2 west rest ledge (top y=22.0)
        addBareStone(110.0f, 21.0f, 2.0f, 5.5f);       // Mid-chimney wall-jump pillar (5.0u from x=105)

        // =========================================================================
        // R4: Shatter Run (x = 122..172, y = 24..38)
        // 1-HP Rock barricades + Stalactites over explosive Barrels + Strawberry #2
        // =========================================================================
        addCeiling(122.0f, 36.0f, 50.0f, 3.0f);        // Corridor ceiling
        addBlock(122.0f, 24.0f, 24.0f, 4.0f);          // West run floor (top y=28.0)
        addBlock(146.0f, 24.0f, 8.0f, 2.0f);           // Recessed spike pit floor (top y=26.0)
        spikes.add(new LushCaveStage.SpikeHazard(146.5f, 26.0f, 7.0f, 0.75f));
        addBlock(154.0f, 24.0f, 18.0f, 4.0f);          // East run floor (top y=28.0)
        addBareStone(154.5f, 32.0f, 6.0f, 1.0f);       // Upper breakable nook for Strawberry #2 (top y=33.0)

        // =========================================================================
        // R5: Magma Crossing (x = 172..224, y = 16..36)
        // Lethal LavaHazard pits + narrow obsidian islands + grapple/pogo + Strawberry #3
        // =========================================================================
        addCeiling(172.0f, 34.5f, 52.0f, 3.0f);        // Volcanic cavern ceiling
        addBlock(172.0f, 16.0f, 6.0f, 12.0f);          // West entry ledge (top y=28.0)
        addBlock(178.0f, 16.0f, 40.0f, 2.0f);          // Magma basin floor (top y=18.0)
        addBareStone(191.0f, 18.0f, 3.5f, 6.0f);       // Obsidian Island 1 (top y=24.0)
        addBareStone(198.5f, 18.0f, 2.5f, 4.5f);       // Obsidian pogo tooth (top y=22.5)
        spikes.add(new LushCaveStage.SpikeHazard(198.5f, 22.5f, 2.5f, 0.75f));
        addBareStone(205.0f, 18.0f, 3.5f, 6.5f);       // Obsidian Island 2 (top y=24.5)
        addBlock(218.0f, 16.0f, 6.0f, 9.0f);           // East exit platform (top y=25.0)

        lavaHazards.add(new LavaHazard(178.0f, 18.0f, 13.0f, 1.5f));
        lavaHazards.add(new LavaHazard(194.5f, 18.0f, 4.0f, 1.5f));
        lavaHazards.add(new LavaHazard(201.0f, 18.0f, 4.0f, 1.5f));
        lavaHazards.add(new LavaHazard(208.5f, 18.0f, 9.5f, 1.5f));

        // =========================================================================
        // R6: The Caldera Plunge (x = 224..268, y = -16..36)
        // Full-kit synthesis (Dash -> Grapple -> Breather -> Pogo -> Wall-climb) -> Volcanic Plunge
        // =========================================================================
        addCeiling(224.0f, 34.5f, 44.0f, 3.0f);        // Caldera ceiling
        addBlock(224.0f, 16.0f, 5.0f, 9.0f);           // West entry ledge (top y=25.0)
        addBlock(229.0f, 16.0f, 25.0f, 2.0f);          // Caldera lava floor
        lavaHazards.add(new LavaHazard(229.0f, 18.0f, 13.5f, 1.5f));
        addBareStone(242.5f, 18.0f, 3.0f, 6.5f);       // Mid-room obsidian breather ledge (top y=24.5)
        lavaHazards.add(new LavaHazard(245.5f, 18.0f, 3.5f, 1.5f));
        addBareStone(249.0f, 18.0f, 2.5f, 6.0f);       // Caldera pogo tooth (top y=24.0)
        spikes.add(new LushCaveStage.SpikeHazard(249.0f, 24.0f, 2.5f, 0.75f));
        lavaHazards.add(new LavaHazard(251.5f, 18.0f, 2.5f, 1.5f));

        // Rim wall + Volcanic Plunge Shaft walls (x = [257.0, 265.0], open down to y=-16.0)
        addBareStone(254.0f, -16.0f, 3.0f, 44.5f);     // West shaft wall & climbable rim (top y=28.5)
        addBareStone(265.0f, -16.0f, 3.0f, 50.5f);     // East shaft boundary wall
    }

    private void buildInteractables() {
        // R1: Fast DashCrystal horizontal chain
        dashCrystals.add(new DashCrystal(16.5f, 7.2f));
        dashCrystals.add(new DashCrystal(31.5f, 7.5f));

        // R2: 3 chained GrapplePoints + mid-air DashCrystal + Strawberry #1
        grapplePoints.add(new GrapplePoint(54.5f, 11.5f, 0.55f, 0.55f, 6.5f));
        grapplePoints.add(new GrapplePoint(63.5f, 12.5f, 0.55f, 0.55f, 6.5f));
        dashCrystals.add(new DashCrystal(69.0f, 11.0f));
        grapplePoints.add(new GrapplePoint(75.5f, 12.5f, 0.55f, 0.55f, 6.5f));
        strawberries.add(new Strawberry(63.5f, 16.2f));

        // R3: Chimney stalactite + top DashCrystal
        stalactites.add(StalactiteFactory.createRock(107.5f, 33.8f));
        dashCrystals.add(new DashCrystal(107.5f, 25.5f));

        // R4: 1-HP Rock barricades + Stalactites over explosive Barrels + Strawberry #2
        addRockBarrier(132.0f, 28.0f, 1.5f, 3.0f);
        breakables.add(new Barrels(141.0f, 28.0f));
        stalactites.add(StalactiteFactory.createRock(141.7f, 35.8f));
        addRockBarrier(143.0f, 28.0f, 1.5f, 3.0f);

        dashCrystals.add(new DashCrystal(150.0f, 30.2f));

        addRockBarrier(155.0f, 33.0f, 1.2f, 2.5f);     // Upper nook guard rock
        strawberries.add(new Strawberry(158.5f, 34.0f));

        breakables.add(new Barrels(161.0f, 28.0f));
        stalactites.add(StalactiteFactory.createRock(161.7f, 35.8f));
        addRockBarrier(163.0f, 28.0f, 1.5f, 3.0f);

        // R5: GrapplePoint arcs + DashCrystal + Strawberry #3
        grapplePoints.add(new GrapplePoint(184.5f, 29.0f, 0.55f, 0.55f, 6.5f));
        dashCrystals.add(new DashCrystal(199.75f, 26.0f));
        grapplePoints.add(new GrapplePoint(213.0f, 29.0f, 0.55f, 0.55f, 6.5f));
        strawberries.add(new Strawberry(213.0f, 32.0f));

        // R6: Caldera Plunge full-kit synthesis (Dash -> Grapple -> Breather -> Pogo -> Wall-climb)
        dashCrystals.add(new DashCrystal(233.5f, 25.5f));
        grapplePoints.add(new GrapplePoint(240.0f, 29.5f, 0.55f, 0.55f, 6.5f));
        dashCrystals.add(new DashCrystal(250.25f, 27.5f));
    }

    private void addBlock(float x, float y, float w, float h) {
        blocks.add(new SolidBlock(x, y, w, h, Color.DARK_GRAY));
    }

    private void addCeiling(float x, float y, float w, float h) {
        SolidBlock sb = new SolidBlock(x, y, w, h, Color.DARK_GRAY);
        blocks.add(sb);
        ceilingBlocks.add(sb);
    }

    private void addBareStone(float x, float y, float w, float h) {
        SolidBlock sb = new SolidBlock(x, y, w, h, Color.DARK_GRAY);
        blocks.add(sb);
        bareStoneBlocks.add(sb);
    }

    private void addRockBarrier(float x, float y, float w, float h) {
        Rock rock = new Rock(x, y, w, h, 1, ItemType.LIFE, new Color(0.46f, 0.40f, 0.38f, 1.0f));
        SolidBlock backing = new SolidBlock(x, y, w, h, Color.DARK_GRAY);
        breakables.add(rock);
        blocks.add(backing);
        rockBarriers.add(new RockBarrier(rock, backing));
    }

    private boolean isDynamicBlock(SolidBlock block) {
        if (block == r1RoofCapBlock) return true;
        for (int i = 0; i < rockBarriers.size(); i++) {
            if (rockBarriers.get(i).backingBlock == block) return true;
        }
        return false;
    }

    public void update(float dt) {
        animTime += dt;
        for (int i = 0; i < dashCrystals.size(); i++) {
            dashCrystals.get(i).update(dt);
        }
        for (int i = 0; i < lavaHazards.size(); i++) {
            lavaHazards.get(i).update(dt);
        }
        for (int i = 0; i < strawberries.size(); i++) {
            strawberries.get(i).update(dt);
        }
        // Clear dynamic backing SolidBlocks as soon as their 1-HP Rock barricade shatters
        for (int i = 0; i < rockBarriers.size(); i++) {
            RockBarrier rb = rockBarriers.get(i);
            if (!rb.rock.isActive() && blocks.remove(rb.backingBlock)) {
                solidsDirty = true;
            }
        }
    }

    public boolean consumeSolidsDirty() {
        if (!solidsDirty) return false;
        solidsDirty = false;
        return true;
    }

    /**
     * Seals the Room 1 roof entry shaft with an invisible physics-only ceiling cap
     * after the player lands from the Stage 1 -> Stage 2 chasm plunge.
     */
    public void sealRoom1RoofCap() {
        if (!r1RoofSealed) {
            r1RoofSealed = true;
            if (r1RoofCapBlock != null && !blocks.contains(r1RoofCapBlock)) {
                blocks.add(r1RoofCapBlock);
                solidsDirty = true;
            }
        }
    }

    public boolean isRoom1RoofSealed() {
        return r1RoofSealed;
    }

    public boolean isInStage3Trigger(float x, float y) {
        return x >= PLUNGE_SHAFT_MIN_X - 1.0f
                && x <= PLUNGE_SHAFT_MAX_X + 1.0f
                && y <= STAGE3_TRIGGER_Y;
    }

    public void resetRoomInteractables(LushCaveStage.Room room) {
        if (room == null) return;
        for (int i = 0; i < stalactites.size(); i++) {
            Stalactite s = stalactites.get(i);
            if (room.contains(s.getInitialX(), s.getInitialY())
                    || (s.getInitialX() >= room.minX && s.getInitialX() < room.maxX)) {
                s.reset();
            }
        }
        for (int i = 0; i < breakables.size(); i++) {
            Rock r = breakables.get(i);
            if (room.contains(r.getInitialX(), r.getInitialY())
                    || (r.getInitialX() >= room.minX && r.getInitialX() < room.maxX)) {
                r.reset();
            }
        }
        for (int i = 0; i < rockBarriers.size(); i++) {
            RockBarrier rb = rockBarriers.get(i);
            if (rb.rock.isActive() && !blocks.contains(rb.backingBlock)) {
                blocks.add(rb.backingBlock);
                solidsDirty = true;
            }
        }
        for (int i = 0; i < dashCrystals.size(); i++) {
            DashCrystal dc = dashCrystals.get(i);
            if (room.contains(dc.getX(), dc.getY())
                    || (dc.getX() >= room.minX && dc.getX() < room.maxX)) {
                dc.reset();
            }
        }
        for (int i = 0; i < strawberries.size(); i++) {
            strawberries.get(i).resetIfNotCollected();
        }
    }

    public LushCaveStage.Room findRoomAt(float x, float y) {
        for (int i = 0; i < rooms.size(); i++) {
            LushCaveStage.Room r = rooms.get(i);
            if (r.contains(x, y)) return r;
        }
        LushCaveStage.Room nearest = rooms.get(0);
        float bestDistSq = Float.MAX_VALUE;
        for (int i = 0; i < rooms.size(); i++) {
            LushCaveStage.Room r = rooms.get(i);
            float cx = MathUtils.clamp(x, r.minX, r.maxX);
            float cy = MathUtils.clamp(y, r.minY, r.maxY);
            float dx = x - cx;
            float dy = y - cy;
            float distSq = dx * dx + dy * dy;
            if (distSq < bestDistSq) {
                bestDistSq = distSq;
                nearest = r;
            }
        }
        return nearest;
    }

    /**
     * Smooth 0..1 volcanic visual gradient:
     * 0.0 in R1-R2 (emerald-slate), 0.5 in R3-R4 (fractured basalt/amber),
     * 1.0 in R5-R6 (glowing obsidian/magma).
     */
    public float getVolcanicBlend(float camX, float camY) {
        if (camX <= 86.0f) return 0.0f;
        if (camX < 122.0f) {
            return 0.5f * smoothstep((camX - 86.0f) / 36.0f);
        }
        if (camX < 166.0f) {
            return 0.5f;
        }
        if (camX < 186.0f) {
            return 0.5f + 0.5f * smoothstep((camX - 166.0f) / 20.0f);
        }
        return 1.0f;
    }

    private static float smoothstep(float x) {
        float t = MathUtils.clamp(x, 0.0f, 1.0f);
        return t * t * (3.0f - 2.0f * t);
    }

    private void computeTileTint(float worldX, float worldY, Color out) {
        if (worldX >= PLUNGE_SHAFT_MIN_X - 3.5f && worldY <= 4.0f) {
            float crystalBlend = smoothstep((4.0f - worldY) / 14.0f);
            out.set(
                    MathUtils.lerp(obsidianCoreTint.r, crystalTransitionTint.r, crystalBlend),
                    MathUtils.lerp(obsidianCoreTint.g, crystalTransitionTint.g, crystalBlend),
                    MathUtils.lerp(obsidianCoreTint.b, crystalTransitionTint.b, crystalBlend),
                    1.0f
            );
            return;
        }
        float blend = getVolcanicBlend(worldX, worldY);
        if (blend <= 0.5f) {
            float t = blend * 2.0f;
            out.set(
                    MathUtils.lerp(emeraldSlateTint.r, basaltAmberTint.r, t),
                    MathUtils.lerp(emeraldSlateTint.g, basaltAmberTint.g, t),
                    MathUtils.lerp(emeraldSlateTint.b, basaltAmberTint.b, t),
                    1.0f
            );
        } else {
            float t = (blend - 0.5f) * 2.0f;
            out.set(
                    MathUtils.lerp(basaltAmberTint.r, obsidianCoreTint.r, t),
                    MathUtils.lerp(basaltAmberTint.g, obsidianCoreTint.g, t),
                    MathUtils.lerp(basaltAmberTint.b, obsidianCoreTint.b, t),
                    1.0f
            );
        }
    }

    private void buildAutotileGrid() {
        float minX = Float.MAX_VALUE;
        float maxX = -Float.MAX_VALUE;
        float minY = Float.MAX_VALUE;
        float maxY = -Float.MAX_VALUE;

        for (LushCaveStage.Room r : rooms) {
            minX = Math.min(minX, r.minX);
            maxX = Math.max(maxX, r.maxX);
            minY = Math.min(minY, r.minY);
            maxY = Math.max(maxY, r.maxY);
        }
        for (SolidBlock block : blocks) {
            if (isDynamicBlock(block)) continue;
            Rectangle b = block.getBounds();
            minX = Math.min(minX, b.x);
            maxX = Math.max(maxX, b.x + b.width);
            minY = Math.min(minY, b.y);
            maxY = Math.max(maxY, b.y + b.height);
        }

        worldMinX = minX;
        worldMaxX = maxX;
        worldMinY = minY;
        worldMaxY = maxY;

        gridMinX = (float) Math.floor((minX - 1.0f) / TILE_UNIT) * TILE_UNIT;
        gridMinY = (float) Math.floor((minY - 1.0f) / TILE_UNIT) * TILE_UNIT;
        float gridMaxX = (float) Math.ceil((maxX + 1.0f) / TILE_UNIT) * TILE_UNIT;
        float gridMaxY = (float) Math.ceil((maxY + 1.0f) / TILE_UNIT) * TILE_UNIT;

        gridCols = Math.max(1, Math.round((gridMaxX - gridMinX) / TILE_UNIT));
        gridRows = Math.max(1, Math.round((gridMaxY - gridMinY) / TILE_UNIT));

        tileGrid = new byte[gridCols][gridRows];
        resolvedTiles = new int[gridCols][gridRows];

        for (int x = 0; x < gridCols; x++) {
            for (int y = 0; y < gridRows; y++) {
                tileGrid[x][y] = CelesteAutotiler.EMPTY;
                resolvedTiles[x][y] = -1;
            }
        }

        for (SolidBlock block : blocks) {
            if (isDynamicBlock(block)) continue;
            Rectangle b = block.getBounds();
            int x0 = Math.max(0, Math.round((b.x - gridMinX) / TILE_UNIT));
            int x1 = Math.min(gridCols, Math.round((b.x + b.width - gridMinX) / TILE_UNIT));
            int y0 = Math.max(0, Math.round((b.y - gridMinY) / TILE_UNIT));
            int y1 = Math.min(gridRows, Math.round((b.y + b.height - gridMinY) / TILE_UNIT));
            boolean canBeLush = !bareStoneBlocks.contains(block) && b.y < 10.0f;
            for (int gx = x0; gx < x1; gx++) {
                float wx = gridMinX + gx * TILE_UNIT;
                for (int gy = y0; gy < y1; gy++) {
                    float stagger = ((gy * 3 + (gy & 1) * 2) % 5) * TILE_UNIT;
                    boolean lushEntry = canBeLush && wx < 48.5f + stagger;
                    tileGrid[gx][gy] = lushEntry ? CelesteAutotiler.GRASS : CelesteAutotiler.REFLECTION;
                }
            }
        }

        for (int x = 0; x < gridCols; x++) {
            for (int y = 0; y < gridRows; y++) {
                if (tileGrid[x][y] != CelesteAutotiler.EMPTY) {
                    resolvedTiles[x][y] = CelesteAutotiler.resolveTile(tileGrid, gridCols, gridRows, x, y);
                }
            }
        }
    }

    private void buildSeamOverlays() {
        seamOverlays.clear();
        float seamThickness = 0.45f;
        for (int gx = 0; gx < gridCols; gx++) {
            float wx = gridMinX + gx * TILE_UNIT;
            for (int gy = 0; gy < gridRows; gy++) {
                if (tileGrid[gx][gy] != CelesteAutotiler.GRASS) continue;
                float wy = gridMinY + gy * TILE_UNIT;
                if (gx > 0 && tileGrid[gx - 1][gy] == CelesteAutotiler.REFLECTION) {
                    seamOverlays.add(StageDecorHelper.buildSeamOverlay(
                            wx, wy, TILE_UNIT, seamThickness, StageDecorHelper.SeamEdge.LEFT, StageDecorHelper.SEAM_CRYSTAL_SHADOW));
                }
                if (gx + 1 < gridCols && tileGrid[gx + 1][gy] == CelesteAutotiler.REFLECTION) {
                    seamOverlays.add(StageDecorHelper.buildSeamOverlay(
                            wx, wy, TILE_UNIT, seamThickness, StageDecorHelper.SeamEdge.RIGHT, StageDecorHelper.SEAM_CRYSTAL_SHADOW));
                }
                if (gy > 0 && tileGrid[gx][gy - 1] == CelesteAutotiler.REFLECTION) {
                    seamOverlays.add(StageDecorHelper.buildSeamOverlay(
                            wx, wy, TILE_UNIT, seamThickness, StageDecorHelper.SeamEdge.BOTTOM, StageDecorHelper.SEAM_CRYSTAL_SHADOW));
                }
                if (gy + 1 < gridRows && tileGrid[gx][gy + 1] == CelesteAutotiler.REFLECTION) {
                    seamOverlays.add(StageDecorHelper.buildSeamOverlay(
                            wx, wy, TILE_UNIT, seamThickness, StageDecorHelper.SeamEdge.TOP, StageDecorHelper.SEAM_CRYSTAL_SHADOW));
                }
            }
        }
    }

    private void buildCrystalClustersAndOvergrowth() {
        // Darker crystal formation clusters across all 4 anchor normals (floor, ceiling, left-wall, right-wall)
        // R1-R2 (emerald-slate transition)
        bgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(2.5f, 5.5f, 1.30f, StageDecorHelper.AnchorNormal.FLOOR_UP, true));
        bgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(14.5f, 14.0f, 1.25f, StageDecorHelper.AnchorNormal.CEILING_DOWN, true));
        fgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(0.0f, 9.0f, 1.15f, StageDecorHelper.AnchorNormal.RIGHT_WALL, false));
        fgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(24.0f, 6.0f, 1.15f, StageDecorHelper.AnchorNormal.FLOOR_UP, false));
        fgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(39.5f, 6.0f, 1.25f, StageDecorHelper.AnchorNormal.FLOOR_UP, false));
        bgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(59.0f, 19.0f, 1.35f, StageDecorHelper.AnchorNormal.CEILING_DOWN, true));
        fgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(68.2f, 7.0f, 1.20f, StageDecorHelper.AnchorNormal.FLOOR_UP, false));
        fgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(86.0f, 6.0f, 1.15f, StageDecorHelper.AnchorNormal.LEFT_WALL, false));

        // R3-R4 (fractured basalt & amber)
        fgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(100.0f, 25.0f, 1.25f, StageDecorHelper.AnchorNormal.RIGHT_WALL, false));
        fgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(116.0f, 20.0f, 1.25f, StageDecorHelper.AnchorNormal.LEFT_WALL, false));
        bgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(108.0f, 34.0f, 1.35f, StageDecorHelper.AnchorNormal.CEILING_DOWN, true));
        fgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(112.5f, 16.0f, 1.20f, StageDecorHelper.AnchorNormal.FLOOR_UP, false));
        bgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(138.0f, 36.0f, 1.30f, StageDecorHelper.AnchorNormal.CEILING_DOWN, true));
        fgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(157.0f, 28.0f, 1.25f, StageDecorHelper.AnchorNormal.FLOOR_UP, false));

        // R5-R6 (obsidian core & Stage 3 crystal plunge)
        bgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(188.0f, 34.5f, 1.40f, StageDecorHelper.AnchorNormal.CEILING_DOWN, true));
        fgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(192.5f, 24.0f, 1.25f, StageDecorHelper.AnchorNormal.FLOOR_UP, false));
        fgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(206.5f, 24.5f, 1.25f, StageDecorHelper.AnchorNormal.FLOOR_UP, false));
        bgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(238.0f, 34.5f, 1.45f, StageDecorHelper.AnchorNormal.CEILING_DOWN, true));
        fgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(243.8f, 24.5f, 1.25f, StageDecorHelper.AnchorNormal.FLOOR_UP, false));
        fgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(PLUNGE_SHAFT_MIN_X, 10.0f, 1.35f, StageDecorHelper.AnchorNormal.RIGHT_WALL, false));
        fgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(PLUNGE_SHAFT_MAX_X, 2.0f, 1.35f, StageDecorHelper.AnchorNormal.LEFT_WALL, false));
        fgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(PLUNGE_SHAFT_MIN_X, -5.0f, 1.40f, StageDecorHelper.AnchorNormal.RIGHT_WALL, false));

        // Deeper overgrowth pass (pine/blue-green moss blending with dark crystals & basalt)
        Color pine = StageDecorHelper.DEEP_PINE_MOSS;
        Color shadow = StageDecorHelper.DEEP_SHADOW_MOSS;
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(3.5f, 5.5f, 1.0f, StageDecorHelper.OvergrowthKind.GRASS_TUFT, pine));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(8.2f, 5.5f, 0.95f, StageDecorHelper.OvergrowthKind.MUSHROOM, pine));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(23.8f, 6.0f, 0.95f, StageDecorHelper.OvergrowthKind.RUBBLE, pine));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(16.0f, 14.0f, 1.0f, StageDecorHelper.OvergrowthKind.HANGING_ALGAE, pine));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(38.5f, 6.0f, 1.0f, StageDecorHelper.OvergrowthKind.GRASS_TUFT, pine));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(46.5f, 6.0f, 0.95f, StageDecorHelper.OvergrowthKind.MUSHROOM, pine));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(67.8f, 7.0f, 0.95f, StageDecorHelper.OvergrowthKind.RUBBLE, pine));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(62.5f, 14.5f, 1.0f, StageDecorHelper.OvergrowthKind.HANGING_ALGAE, pine));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(88.5f, 10.0f, 1.0f, StageDecorHelper.OvergrowthKind.GRASS_TUFT, pine));

        // R3-R6: deep shadow moss mushrooms, rubble & hanging algae at crystal bases / overhangs
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(105.5f, 12.5f, 0.95f, StageDecorHelper.OvergrowthKind.RUBBLE, shadow));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(102.0f, 22.0f, 0.90f, StageDecorHelper.OvergrowthKind.MUSHROOM, shadow));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(126.0f, 28.0f, 0.95f, StageDecorHelper.OvergrowthKind.RUBBLE, shadow));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(156.0f, 32.0f, 0.95f, StageDecorHelper.OvergrowthKind.HANGING_ALGAE, shadow));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(175.0f, 28.0f, 0.95f, StageDecorHelper.OvergrowthKind.RUBBLE, shadow));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(192.2f, 24.0f, 0.90f, StageDecorHelper.OvergrowthKind.MUSHROOM, shadow));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(220.5f, 25.0f, 0.95f, StageDecorHelper.OvergrowthKind.RUBBLE, shadow));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(243.5f, 24.5f, 0.90f, StageDecorHelper.OvergrowthKind.MUSHROOM, shadow));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(255.2f, 28.5f, 0.95f, StageDecorHelper.OvergrowthKind.RUBBLE, shadow));
    }

    private void buildTorches() {
        torches.clear();
        // R1-R2: warm emerald-slate torches
        torches.add(StageDecorHelper.buildTorchLight(4.0f, 5.5f, 0.12f));
        torches.add(StageDecorHelper.buildTorchLight(24.2f, 6.0f, 0.18f));
        torches.add(StageDecorHelper.buildTorchLight(40.5f, 6.0f, 0.24f));
        torches.add(StageDecorHelper.buildTorchLight(47.0f, 6.0f, 0.28f));
        torches.add(StageDecorHelper.buildTorchLight(68.2f, 7.0f, 0.34f));
        torches.add(StageDecorHelper.buildTorchLight(89.5f, 10.0f, 0.42f));
        // R3-R4: fractured basalt torches -> arcane braziers
        torches.add(StageDecorHelper.buildTorchLight(112.0f, 16.0f, 0.55f));
        torches.add(StageDecorHelper.buildTorchLight(102.5f, 22.0f, 0.60f));
        torches.add(StageDecorHelper.buildTorchLight(125.5f, 28.0f, 0.68f));
        torches.add(StageDecorHelper.buildTorchLight(157.5f, 28.0f, 0.74f));
        // R5-R6: obsidian core & Stage 3 crystal plunge braziers
        torches.add(StageDecorHelper.buildTorchLight(175.0f, 28.0f, 0.85f));
        torches.add(StageDecorHelper.buildTorchLight(192.8f, 24.0f, 0.90f));
        torches.add(StageDecorHelper.buildTorchLight(206.8f, 24.5f, 0.94f));
        torches.add(StageDecorHelper.buildTorchLight(226.5f, 25.0f, 0.96f));
        torches.add(StageDecorHelper.buildTorchLight(244.0f, 24.5f, 1.00f));
        torches.add(StageDecorHelper.buildTorchLight(255.5f, 28.5f, 1.00f));
    }

    private void validateAllSpikes() {
        List<SpikeHazard> validationList = new ArrayList<>(spikes.size());
        for (int i = 0; i < spikes.size(); i++) {
            Rectangle b = spikes.get(i).bounds;
            validationList.add(new SpikeHazard(b.x, b.y, b.width, b.height, SpikeHazard.Orientation.UP));
        }
        StageDecorHelper.validateSpikeAnchors("ObsidianDescentStage", validationList, blocks);
    }

    public void render(SpriteBatch batch, Texture blockTexture) {
        if (batch == null || blockTexture == null) return;
        ReflectionTileSheets.ensureLoaded();
        ObsidianDescentTextures.ensureLoaded();

        // 0. Mid-ground ruined stone arches in R4-R6 (environmental storytelling silhouettes)
        if (ObsidianDescentTextures.ruinedArchBg != null) {
            batch.setColor(0.58f, 0.44f, 0.56f, 0.72f);
            batch.draw(ObsidianDescentTextures.ruinedArchBg, 134.5f, 28.0f, 5.4f, 4.5f);
            batch.draw(ObsidianDescentTextures.ruinedArchBg, 204.2f, 24.5f, 5.0f, 4.2f);
            batch.draw(ObsidianDescentTextures.ruinedArchBg, 241.5f, 24.5f, 5.2f, 4.3f);
        }

        // 0b. Recessed dark crystal clusters behind terrain
        for (int i = 0; i < bgCrystalClusters.size(); i++) {
            StageDecorHelper.renderCrystalCluster(batch, bgCrystalClusters.get(i));
        }

        // 1. Glowing Stage 3 Crystal-Cyan + Amber Caldera Plunge shaft at the end of R6
        float plungePulse = 0.84f + 0.16f * MathUtils.sin(animTime * 2.8f);
        float shaftW = PLUNGE_SHAFT_MAX_X - PLUNGE_SHAFT_MIN_X;
        batch.setColor(0.16f, 0.76f, 0.94f, 0.85f * plungePulse);
        batch.draw(blockTexture, PLUNGE_SHAFT_MIN_X, PLUNGE_SHAFT_BOTTOM_Y, shaftW, 6.5f);
        batch.setColor(0.28f, 0.90f, 0.98f, 0.42f * plungePulse);
        batch.draw(blockTexture, PLUNGE_SHAFT_MIN_X + 0.4f, PLUNGE_SHAFT_BOTTOM_Y + 6.5f, shaftW - 0.8f, 6.0f);
        batch.setColor(1.0f, 0.52f, 0.16f, 0.28f * plungePulse);
        batch.draw(blockTexture, PLUNGE_SHAFT_MIN_X + 0.8f, PLUNGE_SHAFT_BOTTOM_Y + 12.5f, shaftW - 1.6f, 9.0f);

        // 2. Iron chains anchoring every GrapplePoint to its overhead ceiling
        if (ObsidianDescentTextures.ironChainLink != null) {
            Texture chainTex = ObsidianDescentTextures.ironChainLink;
            int chainTexW = Math.max(1, chainTex.getWidth());
            int chainTexH = Math.max(1, chainTex.getHeight());
            batch.setColor(0.86f, 0.88f, 0.94f, 0.95f);
            for (int i = 0; i < grapplePoints.size(); i++) {
                GrapplePoint gp = grapplePoints.get(i);
                float gx = gp.getX();
                float gy = gp.getY() + 0.32f;
                float ceilY = (gx < 94.0f) ? 19.0f : 34.5f;
                float chainH = Math.max(0.5f, ceilY - gy);
                float remY = chainH;
                float curY = gy;
                while (remY > 0.001f) {
                    float dh = Math.min(1.4f, remY);
                    int srcH = Math.min(chainTexH, Math.max(1, Math.round((dh / 1.4f) * chainTexH)));
                    batch.draw(chainTex, gx - 0.28f, curY, 0.56f, dh, 0, 0, chainTexW, srcH, false, false);
                    curY += dh;
                    remY -= dh;
                }
            }
        }

        // 3. Render 3x3 auto-tiled terrain (grassTiles on R1-R2 entry -> slate -> basalt -> obsidian)
        for (int gx = 0; gx < gridCols; gx++) {
            float wx = gridMinX + gx * TILE_UNIT;
            for (int gy = 0; gy < gridRows; gy++) {
                int packed = resolvedTiles[gx][gy];
                if (packed < 0) continue;
                float wy = gridMinY + gy * TILE_UNIT;
                int col = CelesteAutotiler.unpackCol(packed);
                int row = CelesteAutotiler.unpackRow(packed);
                byte mat = tileGrid[gx][gy];
                if (mat == CelesteAutotiler.GRASS) {
                    batch.setColor(grassCanopyTint);
                    batch.draw(ReflectionTileSheets.grassTiles[col][row], wx, wy, TILE_UNIT, TILE_UNIT);
                } else {
                    computeTileTint(wx, wy, scratchTileColor);
                    batch.setColor(scratchTileColor);
                    batch.draw(ReflectionTileSheets.reflectionTiles[col][row], wx, wy, TILE_UNIT, TILE_UNIT);
                }
            }
        }

        // 3a. Alpha-feathered seam overlays softening grass <-> stone contact edges
        StageDecorHelper.renderSeamOverlays(batch, seamOverlays, -1000f, 1000f, -1000f, 1000f);

        // 3b. Glowing amber magma crack overlays on late R4 & R5-R6 obsidian blocks (plus cyan-amber veins in R6 shaft)
        if (ObsidianDescentTextures.obsidianCracksOverlay != null) {
            Texture cracksTex = ObsidianDescentTextures.obsidianCracksOverlay;
            int cracksW = Math.max(1, cracksTex.getWidth());
            int cracksH = Math.max(1, cracksTex.getHeight());
            float crackPulse = 0.72f + 0.28f * MathUtils.sin(animTime * 2.4f);
            for (int i = 0; i < blocks.size(); i++) {
                SolidBlock b = blocks.get(i);
                if (isDynamicBlock(b) || ceilingBlocks.contains(b)) continue;
                Rectangle r = b.getBounds();
                if (r.x + r.width < 150.0f) continue;
                if (r.x >= PLUNGE_SHAFT_MIN_X - 4.0f && r.y < 0.0f) {
                    batch.setColor(0.26f, 0.90f, 1.0f, 0.65f * crackPulse);
                } else {
                    float intensity = (r.x >= 172.0f) ? 0.78f : 0.42f;
                    batch.setColor(1.0f, 0.56f, 0.16f, intensity * crackPulse);
                }
                float remY = r.height;
                float curY = r.y;
                while (remY > 0.001f) {
                    float dh = Math.min(3.0f, remY);
                    int srcH = Math.min(cracksH, Math.max(1, Math.round((dh / 3.0f) * cracksH)));
                    float remX = r.width;
                    float curX = r.x;
                    while (remX > 0.001f) {
                        float dw = Math.min(3.0f, remX);
                        int srcW = Math.min(cracksW, Math.max(1, Math.round((dw / 3.0f) * cracksW)));
                        batch.draw(cracksTex, curX, curY, dw, dh, 0, 0, srcW, srcH, false, false);
                        curX += dw;
                        remX -= dw;
                    }
                    curY += dh;
                    remY -= dh;
                }
            }
        }

        // 3c. Lush hanging moss & cyan crystals in R1-R2; basalt stalactite ceilings in R3-R6
        if (ObsidianDescentTextures.hangingMossStrip != null) {
            batch.setColor(0.88f, 0.98f, 0.90f, 0.95f);
            batch.draw(ObsidianDescentTextures.hangingMossStrip, 1.2f, 12.6f, 2.0f, 1.5f);
            batch.draw(ObsidianDescentTextures.hangingMossStrip, 8.5f, 12.6f, 2.2f, 1.5f);
            batch.draw(ObsidianDescentTextures.hangingMossStrip, 18.0f, 12.6f, 2.0f, 1.5f);
            batch.draw(ObsidianDescentTextures.hangingMossStrip, 31.0f, 12.6f, 2.2f, 1.5f);
            batch.draw(ObsidianDescentTextures.hangingMossStrip, 45.5f, 17.6f, 2.2f, 1.5f);
            batch.draw(ObsidianDescentTextures.hangingMossStrip, 56.5f, 17.6f, 2.0f, 1.5f);
            batch.draw(ObsidianDescentTextures.hangingMossStrip, 71.0f, 17.6f, 2.4f, 1.5f);
        }
        if (ReflectionTileSheets.decalEmeraldCrystalBig != null) {
            batch.setColor(0.45f, 0.94f, 1.0f, 0.95f);
            batch.draw(ReflectionTileSheets.decalEmeraldCrystalBig, 1.4f, 5.5f, 1.3f, 2.0f);
            batch.draw(ReflectionTileSheets.decalEmeraldCrystalBig, 45.2f, 6.0f, 1.2f, 1.9f);
            batch.draw(ReflectionTileSheets.decalEmeraldCrystalBig, 61.6f, 15.5f, 1.1f, 1.7f);
            // Stage 3 Crystal Cavern transition veins in R6 Plunge Shaft
            batch.draw(ReflectionTileSheets.decalEmeraldCrystalBig, PLUNGE_SHAFT_MIN_X + 0.1f, -6.5f, 1.3f, 2.1f);
            batch.draw(ReflectionTileSheets.decalEmeraldCrystalBig, PLUNGE_SHAFT_MAX_X - 1.4f, -11.5f, 1.3f, 2.1f);
        }
        if (ObsidianDescentTextures.basaltStalactiteCeiling != null) {
            Texture ceilingTex = ObsidianDescentTextures.basaltStalactiteCeiling;
            int ceilTexW = Math.max(1, ceilingTex.getWidth());
            int ceilTexH = Math.max(1, ceilingTex.getHeight());
            batch.setColor(0.70f, 0.68f, 0.78f, 0.95f);
            for (SolidBlock cb : ceilingBlocks) {
                Rectangle r = cb.getBounds();
                if (r.x < 94.0f) continue;
                float remX = r.width;
                float curX = r.x;
                while (remX > 0.001f) {
                    float dw = Math.min(3.0f, remX);
                    int srcW = Math.min(ceilTexW, Math.max(1, Math.round((dw / 3.0f) * ceilTexW)));
                    batch.draw(ceilingTex, curX, r.y - 1.15f, dw, 1.25f, 0, 0, srcW, ceilTexH, false, false);
                    curX += dw;
                    remX -= dw;
                }
            }
        }

        // 4. Render LavaHazard pits + lavaVent cones
        for (int i = 0; i < lavaHazards.size(); i++) {
            LavaHazard lava = lavaHazards.get(i);
            lava.render(batch, blockTexture);
            if (ObsidianDescentTextures.lavaVent != null && lava.getWidth() >= 3.0f) {
                batch.setColor(Color.WHITE);
                float ventY = lava.getY() + lava.getHeight() - 0.55f;
                batch.draw(ObsidianDescentTextures.lavaVent,
                        lava.getX() + lava.getWidth() * 0.35f - 0.9f, ventY, 1.8f, 1.25f);
                if (lava.getWidth() >= 10.0f) {
                    batch.draw(ObsidianDescentTextures.lavaVent,
                            lava.getX() + lava.getWidth() * 0.72f - 0.9f, ventY, 1.8f, 1.25f);
                }
            }
        }

        // 4b. Foreground dark crystal clusters, deeper overgrowth props & opaque torch mounts
        for (int i = 0; i < fgCrystalClusters.size(); i++) {
            StageDecorHelper.renderCrystalCluster(batch, fgCrystalClusters.get(i));
        }
        for (int i = 0; i < overgrowthProps.size(); i++) {
            StageDecorHelper.renderOvergrowthProp(batch, overgrowthProps.get(i));
        }
        StageDecorHelper.renderTorchMounts(batch, torches, animTime, -1000f, 1000f, -1000f, 1000f);

        // 5. Render crisp crystal/obsidian spikes (tinted dark violet-steel)
        batch.setColor(StageDecorHelper.SPIKE_VIOLET_STEEL);
        for (int i = 0; i < spikes.size(); i++) {
            Rectangle r = spikes.get(i).bounds;
            int count = Math.max(1, Math.round(r.width));
            float tw = r.width / count;
            for (int k = 0; k < count; k++) {
                batch.draw(ReflectionTileSheets.spikeSprite, r.x + k * tw, r.y, tw, Math.max(0.75f, r.height));
            }
        }

        // 6. Render collectible Strawberries using animated sprite frames (with headless-safe fallback)
        TextureRegion berryFrame = ObsidianDescentTextures.getStrawberryFrame(animTime);
        for (int i = 0; i < strawberries.size(); i++) {
            Strawberry sb = strawberries.get(i);
            if (sb.collected) continue;
            float pulse = 0.85f + 0.15f * MathUtils.sin(animTime * 5.2f + i);
            batch.setColor(1.0f, 0.25f, 0.35f, 0.26f * pulse);
            batch.draw(blockTexture, sb.x - 0.50f, sb.y - 0.50f, 1.00f, 1.00f);
            if (berryFrame != null) {
                batch.setColor(Color.WHITE);
                batch.draw(berryFrame, sb.x - 0.48f, sb.y - 0.48f, 0.96f, 0.96f);
            } else {
                batch.setColor(0.95f, 0.14f, 0.24f, 1.0f);
                batch.draw(blockTexture, sb.x - 0.30f, sb.y - 0.34f, 0.60f, 0.62f);
                batch.setColor(1.0f, 0.78f, 0.80f, 0.92f);
                batch.draw(blockTexture, sb.x - 0.14f, sb.y - 0.08f, 0.10f, 0.10f);
                batch.draw(blockTexture, sb.x + 0.06f, sb.y - 0.18f, 0.10f, 0.10f);
                batch.setColor(0.24f, 0.86f, 0.38f, 1.0f);
                batch.draw(blockTexture, sb.x - 0.24f, sb.y + 0.26f, 0.48f, 0.16f);
            }
        }

        batch.setColor(Color.WHITE);
    }

    // --- Public API for Main.java & Tests ---

    public List<LushCaveStage.Room> getRooms() { return Collections.unmodifiableList(rooms); }
    public LushCaveStage.Room getStartRoom() { return rooms.get(0); }
    public float getStartSpawnX() { return START_SPAWN_X; }
    public float getStartSpawnY() { return START_SPAWN_Y; }

    public float getWorldMinX() { return worldMinX; }
    public float getWorldMaxX() { return worldMaxX; }
    public float getWorldMinY() { return worldMinY; }
    public float getWorldMaxY() { return worldMaxY; }

    public List<SolidBlock> getBlocks() { return Collections.unmodifiableList(blocks); }
    public List<LushCaveStage.SpikeHazard> getSpikes() { return Collections.unmodifiableList(spikes); }
    public List<StageDecorHelper.TorchLight> getTorches() { return Collections.unmodifiableList(torches); }

    /**
     * Returns a forgiving ~18% X / ~20% top-Y inset hitbox for a Stage 2 spike hazard
     * (keeping visual {@code spike.bounds} intact so near-misses feel heroic).
     */
    public Rectangle getInsetSpikeHitbox(LushCaveStage.SpikeHazard spike) {
        return getInsetSpikeHitbox(spike, scratchSpikeHitbox);
    }

    public Rectangle getInsetSpikeHitbox(LushCaveStage.SpikeHazard spike, Rectangle out) {
        if (spike == null || out == null) return out;
        Rectangle b = spike.bounds;
        float insetX = Math.min(0.16f, b.width * 0.18f);
        float insetYTop = Math.min(0.15f, b.height * 0.20f);
        out.set(
                b.x + insetX,
                b.y,
                Math.max(0.1f, b.width - insetX * 2f),
                Math.max(0.1f, b.height - insetYTop)
        );
        return out;
    }

    public boolean isPlayerHittingSpike(Rectangle playerCore) {
        if (playerCore == null) return false;
        for (int i = 0, n = spikes.size(); i < n; i++) {
            if (playerCore.overlaps(getInsetSpikeHitbox(spikes.get(i), scratchSpikeHitbox))) {
                return true;
            }
        }
        return false;
    }
    public List<LavaHazard> getLavaHazards() { return Collections.unmodifiableList(lavaHazards); }
    public List<DashCrystal> getDashCrystals() { return dashCrystals; }
    public List<GrapplePoint> getGrapplePoints() { return grapplePoints; }
    public List<Stalactite> getStalactites() { return stalactites; }
    public List<Rock> getBreakables() { return breakables; }
    public List<Strawberry> getStrawberries() { return Collections.unmodifiableList(strawberries); }

    public int getTotalStrawberryCount() { return strawberries.size(); }

    public int getCollectedStrawberryCount() {
        int count = 0;
        for (int i = 0; i < strawberries.size(); i++) {
            if (strawberries.get(i).collected) count++;
        }
        return count;
    }
}
