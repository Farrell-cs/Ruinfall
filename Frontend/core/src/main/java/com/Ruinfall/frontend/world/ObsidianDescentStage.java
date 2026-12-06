package com.Ruinfall.frontend.world;

import com.Ruinfall.frontend.objects.Interactables.Barrels;
import com.Ruinfall.frontend.objects.Interactables.DashCrystal;
import com.Ruinfall.frontend.objects.Interactables.GrapplePoint;
import com.Ruinfall.frontend.objects.Interactables.Rock;
import com.Ruinfall.frontend.objects.Interactables.Stalactite;
import com.Ruinfall.frontend.objects.hazards.LavaHazard;
import com.Ruinfall.frontend.objects.items.ItemType;
import com.Ruinfall.frontend.systems.StalactiteFactory;
import com.Ruinfall.frontend.visuals.CelesteAutotiler;
import com.Ruinfall.frontend.visuals.ReflectionTileSheets;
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

    // Zero-allocation reusable scratch colors for render()
    private final Color scratchTileColor = new Color(1f, 1f, 1f, 1f);
    private final Color emeraldSlateTint = new Color(0.62f, 0.86f, 0.82f, 1.0f);
    private final Color basaltAmberTint = new Color(0.76f, 0.64f, 0.58f, 1.0f);
    private final Color obsidianCrimsonTint = new Color(0.74f, 0.42f, 0.44f, 1.0f);

    public ObsidianDescentStage() {
        buildRooms();
        buildGeometry();
        buildInteractables();
        buildAutotileGrid();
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
        spikes.add(new LushCaveStage.SpikeHazard(11.5f, 2.0f, 25.0f, 0.75f));
        addBareStone(22.5f, 2.0f, 3.5f, 4.0f);         // Mid-chasm stepping pillar (top y=6.0)
        addBlock(37.0f, 0.0f, 7.0f, 6.0f);             // East landing into R2 (top y=6.0)

        // =========================================================================
        // R2: Grapple Canopy (x = 44..94, y = 0..20)
        // 3 chained GrapplePoints + mid-air DashCrystal + Strawberry #1 alcove
        // =========================================================================
        addCeiling(44.0f, 18.0f, 50.0f, 3.0f);         // High canopy ceiling
        addBlock(44.0f, 0.0f, 6.0f, 6.0f);             // West launch deck (top y=6.0)
        addBlock(50.0f, 0.0f, 36.0f, 2.0f);            // Recessed chasm floor
        spikes.add(new LushCaveStage.SpikeHazard(50.5f, 2.0f, 35.0f, 0.75f));
        addBareStone(61.0f, 15.0f, 5.0f, 1.0f);        // Upper alcove for Strawberry #1 (top y=16.0)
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
        // Full-kit synthesis (Dash -> Grapple -> Pogo -> Wall-climb) -> Volcanic Plunge
        // =========================================================================
        addCeiling(224.0f, 34.5f, 44.0f, 3.0f);        // Caldera ceiling
        addBlock(224.0f, 16.0f, 5.0f, 9.0f);           // West entry ledge (top y=25.0)
        addBlock(229.0f, 16.0f, 25.0f, 2.0f);          // Caldera lava floor
        lavaHazards.add(new LavaHazard(229.0f, 18.0f, 16.5f, 1.5f));
        addBareStone(245.5f, 18.0f, 2.5f, 6.0f);       // Caldera pogo tooth (top y=24.0)
        spikes.add(new LushCaveStage.SpikeHazard(245.5f, 24.0f, 2.5f, 0.75f));
        lavaHazards.add(new LavaHazard(248.0f, 18.0f, 6.0f, 1.5f));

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
        strawberries.add(new Strawberry(63.5f, 16.6f));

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

        // R6: Caldera Plunge full-kit synthesis (Dash -> Grapple -> Pogo -> Wall-climb)
        dashCrystals.add(new DashCrystal(233.5f, 25.5f));
        grapplePoints.add(new GrapplePoint(240.0f, 29.5f, 0.55f, 0.55f, 6.5f));
        dashCrystals.add(new DashCrystal(249.5f, 26.5f));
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

    private void computeTileTint(float worldX, Color out) {
        float blend = getVolcanicBlend(worldX, 0f);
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
                    MathUtils.lerp(basaltAmberTint.r, obsidianCrimsonTint.r, t),
                    MathUtils.lerp(basaltAmberTint.g, obsidianCrimsonTint.g, t),
                    MathUtils.lerp(basaltAmberTint.b, obsidianCrimsonTint.b, t),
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
            for (int gx = x0; gx < x1; gx++) {
                for (int gy = y0; gy < y1; gy++) {
                    tileGrid[gx][gy] = CelesteAutotiler.REFLECTION;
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

    public void render(SpriteBatch batch, Texture blockTexture) {
        if (batch == null || blockTexture == null) return;
        ReflectionTileSheets.ensureLoaded();

        // 1. Glowing volcanic plunge shaft at the end of R6
        float plungePulse = 0.84f + 0.16f * MathUtils.sin(animTime * 2.8f);
        float shaftW = PLUNGE_SHAFT_MAX_X - PLUNGE_SHAFT_MIN_X;
        batch.setColor(1.0f, 0.34f, 0.08f, 0.90f * plungePulse);
        batch.draw(blockTexture, PLUNGE_SHAFT_MIN_X, PLUNGE_SHAFT_BOTTOM_Y, shaftW, 6.0f);
        batch.setColor(1.0f, 0.58f, 0.16f, 0.45f * plungePulse);
        batch.draw(blockTexture, PLUNGE_SHAFT_MIN_X + 0.4f, PLUNGE_SHAFT_BOTTOM_Y + 6.0f, shaftW - 0.8f, 7.0f);
        batch.setColor(0.95f, 0.28f, 0.08f, 0.18f * plungePulse);
        batch.draw(blockTexture, PLUNGE_SHAFT_MIN_X + 0.8f, PLUNGE_SHAFT_BOTTOM_Y + 13.0f, shaftW - 1.6f, 9.0f);

        // 2. Render 3x3 auto-tiled terrain tinted smoothly from emerald-slate -> basalt -> obsidian-crimson
        for (int gx = 0; gx < gridCols; gx++) {
            float wx = gridMinX + gx * TILE_UNIT;
            computeTileTint(wx, scratchTileColor);
            batch.setColor(scratchTileColor);
            for (int gy = 0; gy < gridRows; gy++) {
                int packed = resolvedTiles[gx][gy];
                if (packed < 0) continue;
                float wy = gridMinY + gy * TILE_UNIT;
                int col = CelesteAutotiler.unpackCol(packed);
                int row = CelesteAutotiler.unpackRow(packed);
                TextureRegion reg = ReflectionTileSheets.reflectionTiles[col][row];
                batch.draw(reg, wx, wy, TILE_UNIT, TILE_UNIT);
            }
        }

        // 3. Render LavaHazard pits
        for (int i = 0; i < lavaHazards.size(); i++) {
            lavaHazards.get(i).render(batch, blockTexture);
        }

        // 4. Render crisp crystal/obsidian spikes
        batch.setColor(0.98f, 0.36f, 0.38f, 1.0f);
        for (int i = 0; i < spikes.size(); i++) {
            Rectangle r = spikes.get(i).bounds;
            int count = Math.max(1, Math.round(r.width));
            float tw = r.width / count;
            for (int k = 0; k < count; k++) {
                batch.draw(ReflectionTileSheets.spikeSprite, r.x + k * tw, r.y, tw, Math.max(0.75f, r.height));
            }
        }

        // 5. Render collectible Strawberries (headless-safe pixel-block berry + leaf crown)
        for (int i = 0; i < strawberries.size(); i++) {
            Strawberry sb = strawberries.get(i);
            if (sb.collected) continue;
            float pulse = 0.85f + 0.15f * MathUtils.sin(animTime * 5.2f + i);
            // Soft outer aura
            batch.setColor(1.0f, 0.25f, 0.35f, 0.26f * pulse);
            batch.draw(blockTexture, sb.x - 0.50f, sb.y - 0.50f, 1.00f, 1.00f);
            // Crimson berry body
            batch.setColor(0.95f, 0.14f, 0.24f, 1.0f);
            batch.draw(blockTexture, sb.x - 0.30f, sb.y - 0.34f, 0.60f, 0.62f);
            // Highlight seeds
            batch.setColor(1.0f, 0.78f, 0.80f, 0.92f);
            batch.draw(blockTexture, sb.x - 0.14f, sb.y - 0.08f, 0.10f, 0.10f);
            batch.draw(blockTexture, sb.x + 0.06f, sb.y - 0.18f, 0.10f, 0.10f);
            // Emerald leaf crown
            batch.setColor(0.24f, 0.86f, 0.38f, 1.0f);
            batch.draw(blockTexture, sb.x - 0.24f, sb.y + 0.26f, 0.48f, 0.16f);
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
