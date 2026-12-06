package com.Ruinfall.frontend.world;

import com.Ruinfall.frontend.objects.Interactables.Barrels;
import com.Ruinfall.frontend.objects.Interactables.DashCrystal;
import com.Ruinfall.frontend.objects.Interactables.GrapplePoint;
import com.Ruinfall.frontend.objects.Interactables.PickaxePickup;
import com.Ruinfall.frontend.objects.Interactables.Rock;
import com.Ruinfall.frontend.objects.Interactables.Stalactite;
import com.Ruinfall.frontend.objects.items.ItemType;
import com.Ruinfall.frontend.systems.StalactiteFactory;
import com.Ruinfall.frontend.visuals.CelesteAutotiler;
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
 * Stage 1: Lush Mossy Caverns — designed directly from Celeste Chapter 6 (Reflection)
 * gameplay pacing and Celeste's 4-Step Tutorial Cadence:
 *
 * R1: Cenote Lake             (Safe opening, Move & Jump, 0 spikes)
 * R2: Limestone Chimney       (Vertical Climb & Wall-Jump ascent, 0 spikes)
 * R3: Hollows Plunge & Basin  (17.5u waterfall plunge into safe water + Dash & DashCrystal sandbox, 0 spikes)
 * R4: Vine Canopy             (Grapple & Grapple+DashCrystal chain over safe water, 0 spikes)
 * R5: Hollows Crossing        (Ch. 6 braided High Canopy A / Low Mossy B escalation — first spikes)
 * R6: Whispering Grotto       (Ch. 6 b-00 quiet mirror-pond breather + Melee Slash breakable arch, 0 spikes)
 * R7: Dripstone Antechamber   (Tension shift + Stalactite drop tutorial + stepped descent)
 * R8: Wave Mantis Sanctum     (Boss arena w/ 3 grapples, 3 stalactites, 1 DashCrystal, Eastern Crystal Waterfall Seal)
 * R9: Abyssal Chasm Plunge    (28u dramatic vertical plunge transitioning to magma glow -> Stage 2)
 */
public class LushCaveStage {

    public static class HintZone {
        public final float x;
        public final float y;
        public final float promptX;
        public final float promptY;
        public final float triggerRadius;
        public final String key1;
        public final String label1;
        public final String key2;
        public final String label2;

        // Tutorial Frog fields (Celeste tutorial crow equivalent)
        public final boolean hasFrog;
        public final float frogX;
        public final float frogY;
        public final boolean facingRight;
        public final boolean frogFacingRight;
        public final float dismissX;
        public final float dismissY;

        public HintZone(float x, float y, float triggerRadius, String key1, String label1) {
            this(x, y, triggerRadius, key1, label1, null, null, false, x, y, true, Float.NaN, Float.NaN);
        }

        public HintZone(float x, float y, float triggerRadius, String key1, String label1, String key2, String label2) {
            this(x, y, triggerRadius, key1, label1, key2, label2, false, x, y, true, Float.NaN, Float.NaN);
        }

        public HintZone(float promptX, float promptY, float triggerRadius,
                        String key1, String label1, String key2, String label2,
                        boolean hasFrog, float frogX, float frogY, boolean facingRight,
                        float dismissX, float dismissY) {
            this.x = promptX;
            this.y = promptY;
            this.promptX = promptX;
            this.promptY = promptY;
            this.triggerRadius = triggerRadius;
            this.key1 = key1;
            this.label1 = label1;
            this.key2 = key2;
            this.label2 = label2;
            this.hasFrog = hasFrog;
            this.frogX = frogX;
            this.frogY = frogY;
            this.facingRight = facingRight;
            this.frogFacingRight = facingRight;
            this.dismissX = dismissX;
            this.dismissY = dismissY;
        }

        /**
         * Returns true once the player has crossed past the frog's dismiss threshold.
         */
        public boolean isDismissedBy(float playerX, float playerY) {
            boolean hasX = !Float.isNaN(dismissX);
            boolean hasY = !Float.isNaN(dismissY);
            if (!hasX && !hasY) return false;
            boolean xCrossed = hasX && (facingRight ? (playerX >= dismissX) : (playerX <= dismissX));
            boolean yCrossed = hasY && (playerY >= dismissY);
            if (hasX && hasY) {
                return xCrossed || yCrossed;
            }
            return xCrossed || yCrossed;
        }
    }

    public static class SpikeHazard {
        public final Rectangle bounds;
        public final Rectangle visualBounds;
        public final com.Ruinfall.frontend.objects.hazards.SpikeHazard.Orientation orientation;

        public SpikeHazard(float x, float y, float width, float height) {
            this(x, y, width, height, com.Ruinfall.frontend.objects.hazards.SpikeHazard.Orientation.UP);
        }

        public SpikeHazard(float x, float y, float width, float height,
                           com.Ruinfall.frontend.objects.hazards.SpikeHazard.Orientation orientation) {
            this.orientation = (orientation != null)
                    ? orientation
                    : com.Ruinfall.frontend.objects.hazards.SpikeHazard.Orientation.UP;
            this.visualBounds = new Rectangle(x, y, width, height);
            // Inset damage hitbox ~18% inside the visual sprite while keeping visualBounds flush to its solid anchor
            float insetX = Math.min(0.16f, width * 0.18f);
            float insetY = Math.min(0.16f, height * 0.18f);
            switch (this.orientation) {
                case DOWN:
                    this.bounds = new Rectangle(x + insetX, y + insetY, Math.max(0.1f, width - insetX * 2f), Math.max(0.1f, height - insetY));
                    break;
                case LEFT:
                    this.bounds = new Rectangle(x + insetX, y + insetY, Math.max(0.1f, width - insetX), Math.max(0.1f, height - insetY * 2f));
                    break;
                case RIGHT:
                    this.bounds = new Rectangle(x, y + insetY, Math.max(0.1f, width - insetX), Math.max(0.1f, height - insetY * 2f));
                    break;
                case UP:
                default:
                    this.bounds = new Rectangle(x + insetX, y, Math.max(0.1f, width - insetX * 2f), Math.max(0.1f, height - insetY));
                    break;
            }
        }
    }

    public static class WaterPool {
        public final float x, y, width, height;

        public WaterPool(float x, float y, float width, float height) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
        }
    }

    public static class Waterfall {
        public final float x;
        public final float bottomY;
        public final float topY;
        public final float width;
        public final boolean foreground;

        public Waterfall(float x, float bottomY, float topY, float width) {
            this(x, bottomY, topY, width, false);
        }

        public Waterfall(float x, float bottomY, float topY, float width, boolean foreground) {
            this.x = x;
            this.bottomY = bottomY;
            this.topY = topY;
            this.width = width;
            this.foreground = foreground;
        }
    }

    public static class Skylight {
        public final float topX;
        public final float x;
        public final float topY;
        public final float bottomY;
        public final float width;
        public final float slant;
        public final float slantX;
        public final float intensity;

        public Skylight(float topX, float topY, float bottomY, float width, float slant, float intensity) {
            this.topX = topX;
            this.x = topX;
            this.topY = topY;
            this.bottomY = bottomY;
            this.width = width;
            this.slant = slant;
            this.slantX = slant;
            this.intensity = intensity;
        }
    }

    public static class Room {
        public final String name;
        public final float minX, maxX, minY, maxY;
        public final float spawnX, spawnY;
        public final boolean singleScreen;
        public final float cameraBiasX;
        public final float cameraBiasY;

        public Room(String name, float minX, float maxX, float minY, float maxY, float spawnX, float spawnY) {
            this(name, minX, maxX, minY, maxY, spawnX, spawnY, false, 0f, 0f);
        }

        public Room(String name, float minX, float maxX, float minY, float maxY,
                    float spawnX, float spawnY, boolean singleScreen) {
            this(name, minX, maxX, minY, maxY, spawnX, spawnY, singleScreen, 0f, 0f);
        }

        public Room(String name, float minX, float maxX, float minY, float maxY,
                    float spawnX, float spawnY, boolean singleScreen,
                    float cameraBiasX, float cameraBiasY) {
            this.name = name;
            this.minX = minX;
            this.maxX = maxX;
            this.minY = minY;
            this.maxY = maxY;
            this.spawnX = spawnX;
            this.spawnY = spawnY;
            this.singleScreen = singleScreen;
            this.cameraBiasX = cameraBiasX;
            this.cameraBiasY = cameraBiasY;
        }

        /**
         * Exact half-open containment [minX, maxX) x [minY, maxY) — safe for vertically stacked rooms.
         */
        public boolean contains(float x, float y) {
            return x >= minX && x < maxX && y >= minY && y < maxY;
        }
    }

    // Core public arena & chasm coordinates (kept in sync for WaveMantis, Main, and Atmosphere)
    public static final float START_SPAWN_X = 4.0f;
    public static final float START_SPAWN_Y = 4.5f;

    public static final float ARENA_MIN_X = 270.0f;
    public static final float ARENA_MAX_X = 304.0f;
    public static final float ARENA_TRIGGER_X = 273.5f;
    public static final float ARENA_FLOOR_Y = 0.0f;
    public static final float BOSS_SPAWN_X = 294.0f;
    public static final float BOSS_SPAWN_Y = ARENA_FLOOR_Y;

    // Redesigned Stage 2 Exit: R9 Abyssal Chasm Plunge (east of shattered Crystal Waterfall Seal)
    public static final float LAVA_SHAFT_X = 311.0f;
    public static final float LAVA_SHAFT_WIDTH = 12.0f;
    public static final float CHASM_MIN_X = LAVA_SHAFT_X;
    public static final float CHASM_MAX_X = LAVA_SHAFT_X + LAVA_SHAFT_WIDTH;
    public static final float CHASM_BOTTOM_Y = -32.0f;
    public static final float STAGE2_TRIGGER_Y = -26.5f;

    private final List<SolidBlock> blocks = new ArrayList<>();
    private final Set<SolidBlock> ceilingBlocks = new HashSet<>();
    private final Set<SolidBlock> grassIslandBlocks = new HashSet<>();
    private final Set<SolidBlock> bareStoneBlocks = new HashSet<>();
    private final List<SpikeHazard> spikes = new ArrayList<>();
    private final List<WaterPool> waterPools = new ArrayList<>();
    private final List<Waterfall> waterfalls = new ArrayList<>();
    private final List<Skylight> skylights = new ArrayList<>();
    private final List<GrapplePoint> grapplePoints = new ArrayList<>();
    private final List<DashCrystal> dashCrystals = new ArrayList<>();
    private final List<Stalactite> stalactites = new ArrayList<>();
    private final List<Rock> breakables = new ArrayList<>();
    private final List<HintZone> hints = new ArrayList<>();
    private final List<Room> rooms = new ArrayList<>();

    private SolidBlock arenaLeftGate;
    private SolidBlock chasmSealGate;
    private SolidBlock r6BarrierBlock;
    private SolidBlock r1RoofCapBlock;
    private Rock r6BarrierRock;
    private PickaxePickup pickaxePickup;
    private boolean arenaLocked = false;
    private boolean lavaShaftOpen = false;
    private boolean r1RoofSealed = false;
    private boolean solidsDirty = false;
    private float waterTime = 0f;

    // Dynamic 0.5-world-unit Celeste 3x3 autotile grid (computed from actual stage bounds)
    private static final float TILE_UNIT = 0.5f;
    private float gridMinX;
    private float gridMinY;
    private int gridCols;
    private int gridRows;
    private byte[][] tileGrid;
    private int[][] resolvedTiles;
    private boolean[][] grassOverlay;
    private float[][] tileLocalBlend;
    private float worldMinX, worldMaxX, worldMinY, worldMaxY;
    // Layered dark-emerald background foliage wall framing ceilings, overhangs & alcoves: {x, y, w, h, darkFactor}
    private final List<float[]> bgFoliageRects = new ArrayList<>();
    // Stacked emerald crystal support pillars framing overhangs & doorways: {x, y, w, h}
    private final List<float[]> crystalPillars = new ArrayList<>();
    // Background-layer decals (drawn behind foreground terrain edges): {x, y, type, flipX}
    private final List<float[]> bgDecals = new ArrayList<>();
    // Foreground environmental decals: {x, y, type, flipX}
    // types: 0=mushA, 1=crysA, 2=grassA, 3=algaeA, 4=mushB, 5=crysB,
    //        6=berryVine, 7=redFlowerBush, 8=emeraldCrystalBig, 9=roseCrystal, 10=grassTuft, 11=woodBridge
    private final List<float[]> decals = new ArrayList<>();

    // Pre-computed crystal clusters, overgrowth props, torches & seam overlays (zero per-frame allocations)
    private final List<StageDecorHelper.CrystalCluster> bgCrystalClusters = new ArrayList<>();
    private final List<StageDecorHelper.CrystalCluster> fgCrystalClusters = new ArrayList<>();
    private final List<StageDecorHelper.OvergrowthProp> overgrowthProps = new ArrayList<>();
    private final List<StageDecorHelper.TorchLight> torches = new ArrayList<>();
    private final List<StageDecorHelper.SeamOverlay> seamOverlays = new ArrayList<>();
    private final Color tileTintScratch = new Color();

    // Lush Mossy Caverns palette
    private static final Color CHASM_SEAL_TINT = new Color(0.55f, 0.96f, 0.92f, 0.92f);
    private final Color stoneDeep = new Color(0.08f, 0.17f, 0.19f, 1.0f);
    private final Color stoneMid = new Color(0.12f, 0.24f, 0.26f, 1.0f);
    private final Color gateColor = new Color(0.32f, 0.56f, 0.46f, 1.0f);
    private final Color crystalSealColor = new Color(0.32f, 0.88f, 0.82f, 0.92f);
    private final Color lavaGlowColor = new Color(0.95f, 0.36f, 0.12f, 0.88f);

    public LushCaveStage() {
        buildRooms();
        buildGeometry();
        buildInteractables();
        buildWaterfallsAndSkylights();
        buildHints();
        buildAutotileGrid();
        buildBackgroundFoliage();
        buildDecals();
        buildCrystalClustersAndOvergrowth();
        validateStageSpikes();
    }

    private void buildRooms() {
        // R1..R9 partition [0, 330) with exact non-overlapping half-open bounds [minX, maxX) x [minY, maxY)
        rooms.add(new Room("Cenote Lake",            0.0f,  36.0f,   0.0f, 16.0f,   4.0f,  4.5f, false, 0.5f,  0.0f));
        rooms.add(new Room("Limestone Chimney",     36.0f,  58.0f,   0.0f, 34.0f,  38.0f,  2.5f, false, 0.0f,  1.0f));
        rooms.add(new Room("Hollows Plunge & Basin",58.0f, 108.0f,   4.0f, 34.0f,  59.5f, 24.0f, false, 0.4f, -0.4f));
        rooms.add(new Room("Vine Canopy",          108.0f, 152.0f,   4.0f, 22.0f, 110.0f,  9.5f, false, 0.5f,  0.0f));
        rooms.add(new Room("Hollows Crossing",     152.0f, 206.0f,   4.0f, 24.0f, 154.0f,  9.5f, false, 0.5f,  0.0f));
        rooms.add(new Room("Whispering Grotto",    206.0f, 238.0f,   2.0f, 18.0f, 208.0f,  9.5f, false, 0.3f,  0.0f));
        rooms.add(new Room("Dripstone Antechamber",238.0f, 270.0f,  -2.0f, 16.0f, 239.5f,  4.5f, false, 0.4f,  0.0f));
        rooms.add(new Room("Wave Mantis Sanctum",  270.0f, 306.0f,  -2.0f, 16.0f, 272.0f,  0.0f, false, 0.0f,  0.2f));
        rooms.add(new Room("Abyssal Chasm Plunge", 306.0f, 330.0f, -32.0f, 14.0f, 308.0f,  0.0f, false, 0.0f, -2.2f));
    }

    private SolidBlock addTerrain(float x, float y, float w, float h) {
        SolidBlock b = new SolidBlock(x, y, w, h, stoneMid);
        blocks.add(b);
        return b;
    }

    private SolidBlock addBareStone(float x, float y, float w, float h) {
        SolidBlock b = new SolidBlock(x, y, w, h, stoneDeep);
        blocks.add(b);
        bareStoneBlocks.add(b);
        return b;
    }

    private SolidBlock addCeiling(float x, float y, float w, float h) {
        SolidBlock b = new SolidBlock(x, y, w, h, stoneDeep);
        blocks.add(b);
        ceilingBlocks.add(b);
        return b;
    }

    private SolidBlock addIsland(float x, float y, float w, float h) {
        SolidBlock b = new SolidBlock(x, y, w, h, stoneMid);
        blocks.add(b);
        grassIslandBlocks.add(b);
        return b;
    }

    private void buildGeometry() {
        // =========================================================================
        // R1: CENOTE LAKE (x: [0, 36), y: [0, 16) — Safe Opening, Move & Jump, 0 spikes)
        // =========================================================================
        // Outer west cavern boundary wall
        addCeiling(-2.0f, -2.0f, 2.0f, 20.0f);
        // Sculpted ceiling with west roof entry shaft (x: 2.5..5.5) and central sunlit sinkhole skylight (x: 10..24)
        addCeiling(0.0f, 13.0f, 1.5f, 3.0f);
        addCeiling(1.5f, 13.5f, 1.0f, 2.5f);    // stepped left cavern rock lip framing roof entry shaft
        addCeiling(5.5f, 13.5f, 1.0f, 2.5f);    // stepped right cavern rock lip framing roof entry shaft
        addCeiling(6.5f, 13.0f, 3.5f, 3.0f);
        addCeiling(10.0f, 15.5f, 14.0f, 2.0f);
        addCeiling(24.0f, 12.5f, 12.0f, 3.5f);
        // Invisible post-intro ceiling cap sealing the roof entry shaft (not added to blocks until sealRoom1RoofCap())
        r1RoofCapBlock = new SolidBlock(2.5f, 14.5f, 3.0f, 1.5f, stoneDeep);

        // West spawn bank & gentle stepped mossy shore into reflective cenote pool
        addTerrain(0.0f, -2.0f, 9.0f, 6.5f);    // top = 4.5 (spawn bank)
        addTerrain(9.0f, -2.0f, 2.5f, 5.0f);    // top = 3.0 (-1.5u step)
        addTerrain(11.5f, -2.0f, 2.0f, 4.0f);   // top = 2.0 (-1.0u shore lip)

        // Wide shallow reflective cenote pool (bed = 1.0, surface = 2.3, 1.0u hop out!)
        addBareStone(13.5f, -2.0f, 16.5f, 3.0f); // top = 1.0
        waterPools.add(new WaterPool(13.5f, 1.0f, 16.5f, 1.3f));

        // Stepped mossy islands across pool (2.5u H / 1.5u V -> <=64% safe jump)
        addIsland(16.0f, 2.5f, 4.0f, 1.0f);     // top = 3.5
        addIsland(22.5f, 3.5f, 4.5f, 1.0f);     // top = 4.5
        // Water step-out stone on east side of pool
        addTerrain(27.5f, 1.0f, 2.5f, 1.5f);    // top = 2.5
        // East shore leading smoothly into R2
        addTerrain(30.0f, -2.0f, 6.0f, 4.5f);   // top = 2.5

        // =========================================================================
        // R2: LIMESTONE CHIMNEY (x: [36, 58), y: [0, 34) — Climb & Wall-Jump, 0 spikes)
        // =========================================================================
        // Left vertical divider wall above R1 doorway (y: 12.5..35.0)
        addCeiling(34.0f, 12.5f, 2.0f, 22.5f);
        // High chimney ceiling (8.0u headroom above y=24 overlook)
        addCeiling(34.0f, 32.0f, 24.0f, 3.0f);

        // Safe chimney base entry & shallow reflective water catch-net
        addTerrain(36.0f, -2.0f, 6.0f, 4.5f);   // top = 2.5 (entry floor)
        addBareStone(42.0f, -2.0f, 12.0f, 3.0f);// top = 1.0 (pool bed)
        waterPools.add(new WaterPool(42.0f, 1.0f, 12.0f, 1.3f));

        // Tier 1: Footing step + 5.5u climb wall -> broad mossy terrace (40% stamina!)
        addTerrain(43.5f, 1.0f, 3.0f, 2.0f);    // top = 3.0 (Frog #2 perch)
        addTerrain(46.5f, 1.0f, 7.5f, 7.5f);    // left climb face x=46.5, top = 8.5

        // Tier 2: Staggered left climb wall & rest alcove (4.5u gap across shaft, 3.3u climb)
        addTerrain(36.0f, 9.0f, 6.0f, 5.5f);    // right face x=42.0, top = 14.5 (6.5u clearance over R2 entry)

        // Tier 3: Staggered right climb wall & rest terrace (4.5u gap, 2.8u climb)
        addTerrain(46.5f, 15.0f, 7.5f, 5.0f);   // left face x=46.5, top = 20.0

        // Tier 4: Left wall-kick rebound face + final 4.0u climb onto sunlit overlook cliff!
        addBareStone(36.0f, 20.5f, 6.0f, 7.0f); // right kick face x=42.0, y=20.5..27.5
        addBareStone(54.0f, -2.0f, 4.0f, 22.0f);// east cliff body beneath rim
        addTerrain(50.5f, 20.0f, 7.5f, 4.0f);   // left face x=50.5 (4.0u climb), top = 24.0 overlook!

        // =========================================================================
        // R3: HOLLOWS PLUNGE & BASIN (x: [58, 108), y: [4, 34) — 17.5u Plunge + Dash + DashCrystal, 0 spikes)
        // =========================================================================
        // High plunge skylight ceiling & sculpted basin ceiling (y: 18..34 east of plunge shaft)
        addCeiling(58.0f, 32.0f, 12.0f, 3.0f);
        addCeiling(70.0f, 18.0f, 38.0f, 16.0f);

        // West plunge shaft wall & cliff lip (10.0u-wide waterfall plunge shaft x=60..70!)
        addBareStone(58.0f, 2.0f, 2.0f, 20.0f);
        addTerrain(58.0f, 22.0f, 2.5f, 2.0f);   // top = 24.0 (plunge lip)

        // Continuous wide safe reflective water basin (bed = 5.0, surface = 6.5, 0 spikes!)
        addBareStone(58.0f, 2.0f, 50.0f, 3.0f); // top = 5.0
        waterPools.add(new WaterPool(60.0f, 5.0f, 38.5f, 1.5f));

        // West climb-out step & mossy Dash Launch Dock
        addTerrain(67.5f, 5.0f, 2.5f, 1.5f);    // top = 6.5 (+1.5u from bed)
        addTerrain(70.0f, 5.0f, 5.0f, 3.0f);    // top = 8.0 (Frog #3 perch & Dash runway)

        // Obstacle 1: Guided Dash Gap (7.5u H, +1.5u V -> needs Dash, 61% of Jump+Dash)
        addIsland(82.5f, 8.5f, 5.0f, 1.0f);     // top = 9.5 (Middle Mossy Isle)
        addBareStone(84.0f, 5.0f, 2.0f, 3.5f);  // climbable water recovery pillar under island

        // Obstacle 2: First DashCrystal Gap (11.0u span: 6.0u to Crystal @ 93.5, 5.0u to East Shore)
        addTerrain(98.5f, 5.0f, 9.5f, 4.5f);    // top = 9.5 (East Shore into R4)

        // =========================================================================
        // R4: VINE CANOPY (x: [108, 152), y: [4, 22) — Grapple Sandbox & Chain, 0 spikes)
        // =========================================================================
        // Airy canopy ceiling with sculpted limestone arches
        addCeiling(108.0f, 19.5f, 44.0f, 2.5f);
        addCeiling(124.0f, 18.0f, 6.0f, 1.5f);
        addCeiling(139.0f, 18.0f, 5.0f, 1.5f);

        // Continuous safe reflective water pool beneath all grapple points
        addBareStone(108.0f, 2.0f, 44.0f, 3.0f); // top = 5.0
        waterPools.add(new WaterPool(114.0f, 5.0f, 30.0f, 1.5f));

        // West launch bank + water step-out
        addTerrain(108.0f, 5.0f, 6.0f, 4.5f);   // top = 9.5 (Frog #4 perch)
        addTerrain(114.0f, 5.0f, 2.0f, 2.0f);   // top = 7.0 (step-out from water)

        // Mid Sanctuary Island (landing from GP #1, launch for GP #2 -> Crystal -> GP #3)
        addIsland(123.5f, 8.5f, 5.0f, 1.0f);    // top = 9.5
        addBareStone(125.0f, 5.0f, 2.0f, 3.5f); // climbable water recovery pillar

        // East exit shore + water step-out
        addTerrain(142.0f, 5.0f, 2.0f, 2.0f);   // top = 7.0 (step-out)
        addTerrain(144.0f, 5.0f, 8.0f, 4.5f);   // top = 9.5 (into R5)

        // =========================================================================
        // R5: HOLLOWS CROSSING (x: [152, 206), y: [4, 24) — Ch. 6 Braided A/B Escalation, FIRST SPIKES)
        // =========================================================================
        addCeiling(152.0f, 21.5f, 54.0f, 2.5f);

        // West entry, Mid Sanctuary breather island, East exit threshold
        addTerrain(152.0f, 3.5f, 6.0f, 6.0f);   // top = 9.5
        addTerrain(176.5f, 3.5f, 6.0f, 6.0f);   // top = 9.5 (Mid Sanctuary Island)
        addTerrain(199.0f, 3.5f, 7.0f, 6.0f);   // top = 9.5 (East Exit into R6)

        // Recessed spike pit beds with shallow cave runoff
        addBareStone(158.0f, 3.5f, 18.5f, 2.0f);// top = 5.5
        addBareStone(182.5f, 3.5f, 16.5f, 2.0f);// top = 5.5
        waterPools.add(new WaterPool(158.0f, 5.5f, 18.5f, 0.7f));
        waterPools.add(new WaterPool(182.5f, 5.5f, 16.5f, 0.7f));
        spikes.add(new SpikeHazard(158.5f, 5.5f, 7.0f, 0.55f));
        spikes.add(new SpikeHazard(168.5f, 5.5f, 7.5f, 0.55f));
        spikes.add(new SpikeHazard(183.0f, 5.5f, 15.5f, 0.55f));

        // --- PATH B (Low Mossy — Deliberate climb/wall-kick/stepping stones) ---
        addIsland(161.5f, 8.0f, 2.0f, 1.0f);    // B1 top = 9.0 (3.5u from west)
        addTerrain(165.5f, 5.5f, 3.0f, 5.5f);   // B2 climb pillar top = 11.0 (2.0u H, +2.0u V)
        addIsland(171.5f, 8.0f, 2.5f, 1.0f);    // B3 top = 9.0 (3.0u from B2, 2.5u to Mid)
        addTerrain(188.0f, 7.5f, 2.0f, 4.5f);   // B4 climb/kick pillar top = 12.0 (5.5u from Mid)
        addIsland(193.5f, 8.5f, 2.5f, 1.0f);    // B5 top = 9.5 (3.5u from B4, 3.0u to East)

        // --- PATH A (High Canopy — Faster aerial DashCrystal/Grapple chain + bonus Rock) ---
        addIsland(160.0f, 14.0f, 4.0f, 1.0f);   // A1 launch arch top = 15.0
        addIsland(178.0f, 15.0f, 5.0f, 1.0f);   // A2 high reward arch top = 16.0 (5.5u clearance over Mid)

        // =========================================================================
        // R6: WHISPERING GROTTO (x: [206, 238), y: [2, 18) — Quiet Breather + Melee Slash Arch, 0 spikes)
        // =========================================================================
        addCeiling(206.0f, 16.0f, 32.0f, 2.0f);
        // Low mossy exit archway (ceiling at y = 6.5 -> 2.0u doorway blocked by breakable Rock!)
        addCeiling(230.5f, 6.5f, 7.5f, 9.5f);

        // Gentle stepped descent from 9.5 -> 7.5 -> 6.0 into quiet mirror pond
        addTerrain(206.0f, 1.5f, 4.5f, 8.0f);   // top = 9.5
        addTerrain(210.5f, 1.5f, 2.5f, 6.0f);   // top = 7.5
        addTerrain(213.0f, 1.5f, 2.5f, 4.5f);   // top = 6.0

        // Serene reflective mirror pond + mossy Barrels nook island
        addBareStone(215.5f, 1.5f, 9.5f, 2.0f); // bed top = 3.5
        waterPools.add(new WaterPool(215.5f, 3.5f, 9.5f, 1.1f));
        addTerrain(217.5f, 3.5f, 3.5f, 1.5f);   // top = 5.0 (Barrels cache nook)

        // East grotto shore & exit arch floor
        addTerrain(225.0f, 1.5f, 13.0f, 3.0f);  // top = 4.5 (Frog #5 perch & exit doorway)

        // Dynamic solid backing inside R6 cracked boulder (removed the moment r6BarrierRock shatters!)
        r6BarrierBlock = new SolidBlock(231.7f, 4.5f, 1.0f, 2.0f, gateColor);
        blocks.add(r6BarrierBlock);

        // =========================================================================
        // R7: DRIPSTONE ANTECHAMBER (x: [238, 270), y: [-2, 16) — Dark Shift + Stalactite Tutorial)
        // =========================================================================
        addCeiling(238.0f, 13.5f, 32.0f, 2.5f);
        // Dripstone tooth anchoring tutorial stalactite cleanly at y = 10.5
        addCeiling(246.5f, 10.5f, 5.5f, 3.0f);
        // Boss sanctum entrance lintel (doorway height 9.0u)
        addCeiling(267.5f, 9.0f, 2.5f, 4.5f);

        // Flat safe corridor + stepped descent overlooking Wave Mantis Sanctum
        addTerrain(238.0f, 1.5f, 22.0f, 3.0f);  // top = 4.5 (Frog #6 & stalactite drop zone)
        addTerrain(260.0f, -2.0f, 3.5f, 5.0f);  // top = 3.0
        addTerrain(263.5f, -2.0f, 3.5f, 3.5f);  // top = 1.5
        addBareStone(267.0f, -2.0f, 3.0f, 2.0f);// top = 0.0 (sanctum threshold)

        // =========================================================================
        // R8: WAVE MANTIS SANCTUM (x: [270, 306), y: [-2, 16) — Boss Arena)
        // =========================================================================
        addCeiling(270.0f, 14.0f, 36.0f, 2.0f);
        addCeiling(270.0f, 12.0f, 5.0f, 2.0f);
        addCeiling(299.0f, 12.0f, 5.0f, 2.0f);
        // Upper stone above tall eastern Crystal Waterfall Seal (y: 10.5..16.0)
        addCeiling(304.0f, 10.5f, 2.0f, 5.5f);

        // Clean flat dark stone arena floor (high silhouette contrast for Wave Mantis & shockwaves)
        addBareStone(270.0f, -2.0f, 36.0f, 2.0f); // top = 0.0

        // 2 elevated mossy wall-climb side perches for dodging / breathing room
        addIsland(271.0f, 4.5f, 3.0f, 1.0f);    // top = 5.5
        addIsland(300.0f, 4.5f, 3.0f, 1.0f);    // top = 5.5

        // Left entrance gate (added when boss activates, removed on defeat or reset)
        arenaLeftGate = new SolidBlock(268.5f, 0.0f, 1.5f, 9.0f, gateColor);

        // Tall Eastern Crystal Waterfall Seal (shatters when Wave Mantis is defeated!)
        chasmSealGate = new SolidBlock(304.0f, 0.0f, 2.0f, 10.5f, crystalSealColor);
        blocks.add(chasmSealGate);

        // =========================================================================
        // R9: ABYSSAL CHASM PLUNGE (x: [306, 330), y: [-32, 14) — Dramatic 28u Stage 2 Plunge)
        // =========================================================================
        addCeiling(306.0f, 12.0f, 24.0f, 2.0f);
        // West plunge cliff lip (top y=0.0) & deep vertical cliff face down to y=-32
        addTerrain(306.0f, -3.0f, 5.0f, 3.0f);    // top = 0.0 (lush mossy plunge lip)
        addBareStone(306.0f, -32.0f, 5.0f, 29.0f);// deep cavern west wall
        // East sheer chasm wall (12.0u open plunge width x=311..323!)
        addBareStone(323.0f, -32.0f, 7.0f, 44.0f);
        // Safety bottom floor below Stage 2 trigger (y = -26.5 trigger, floor at -32.0)
        addBareStone(306.0f, -34.0f, 24.0f, 2.0f);

        // 2 optional sculpted side wall perches (leaving >=9.5u clear freefall lane)
        addIsland(311.0f, -9.0f, 2.5f, 1.0f);     // upper mossy shelf
        addBareStone(320.5f, -18.0f, 2.5f, 1.0f); // deep basalt shelf
    }

    private void buildInteractables() {
        // --- R3: First DashCrystal (Zero-Punishment Sandbox over safe water basin) ---
        dashCrystals.add(new DashCrystal(93.5f, 11.2f));

        // --- R4: Vine Canopy Grapple Sandbox + Guided Grapple/Crystal Chain (0 spikes) ---
        // Single forgiving grapple across water (dist 6.13u from standing edge, radius 6.5u)
        grapplePoints.add(new GrapplePoint(118.5f, 13.5f, 0.55f, 0.55f, 6.5f));
        // Guided two-point Grapple + DashCrystal chain over safe water
        grapplePoints.add(new GrapplePoint(132.5f, 13.5f, 0.55f, 0.55f, 6.5f));
        dashCrystals.add(new DashCrystal(136.25f, 13.2f));
        grapplePoints.add(new GrapplePoint(139.5f, 13.5f, 0.55f, 0.55f, 6.5f));

        // --- R5: Hollows Crossing High Canopy Path A (Aerial Chain + Bonus LIFE Rock) ---
        dashCrystals.add(new DashCrystal(158.5f, 12.5f));
        dashCrystals.add(new DashCrystal(169.0f, 16.5f));
        grapplePoints.add(new GrapplePoint(174.0f, 17.5f, 0.55f, 0.55f, 6.5f));
        Rock canopyRock = new Rock(180.0f, 16.0f, ItemType.LIFE);
        canopyRock.setSolids(blocks);
        breakables.add(canopyRock);
        dashCrystals.add(new DashCrystal(187.5f, 16.5f));
        grapplePoints.add(new GrapplePoint(192.5f, 17.5f, 0.55f, 0.55f, 6.5f));
        dashCrystals.add(new DashCrystal(196.5f, 15.5f));

        // --- R6: Whispering Grotto (Optional Barrels Cache + Exit Cracked Boulder) ---
        breakables.add(new Barrels(218.5f, 5.0f));
        r6BarrierRock = new Rock(231.5f, 4.5f, 1.4f, 1.9f, 1, ItemType.LIFE, new Color(0.42f, 0.50f, 0.44f, 1f));
        r6BarrierRock.setSolids(blocks);
        breakables.add(r6BarrierRock);

        // --- R7: Dripstone Antechamber (Stalactite Drop Tutorial directly over anchored Barrel) ---
        breakables.add(new Barrels(248.7f, 4.5f));
        Stalactite r7TutStal = StalactiteFactory.createRock(249.0f, 9.0f);  // anchored to tooth at y=10.5
        r7TutStal.setFloorY(4.5f);
        stalactites.add(r7TutStal);
        Stalactite r7ExtraStal = StalactiteFactory.createRock(256.5f, 12.0f); // anchored to ceiling at y=13.5
        r7ExtraStal.setFloorY(4.5f);
        stalactites.add(r7ExtraStal);

        // --- R8: Wave Mantis Sanctum (3 Overhead Grapples, 3 Stalactites, 1 Mid-Arena DashCrystal) ---
        grapplePoints.add(new GrapplePoint(278.5f, 9.0f, 0.55f, 0.55f, 6.5f));
        grapplePoints.add(new GrapplePoint(287.0f, 9.5f, 0.55f, 0.55f, 6.5f));
        grapplePoints.add(new GrapplePoint(295.5f, 9.0f, 0.55f, 0.55f, 6.5f));

        float[] arenaStalXs = {279.0f, 287.0f, 295.0f};
        for (float sx : arenaStalXs) {
            Stalactite s = StalactiteFactory.createRock(sx, 12.5f);
            s.setFloorY(ARENA_FLOOR_Y);
            stalactites.add(s);
        }

        dashCrystals.add(new DashCrystal(287.0f, 6.2f));

        // --- R9: Abyssal Chasm Plunge (Mid-Plunge DashCrystal for aerial style) ---
        dashCrystals.add(new DashCrystal(317.0f, -13.0f));
    }

    private void buildWaterfallsAndSkylights() {
        // R1: Cenote Lake sinkhole cascades & sunbeams (including subtle beam through west roof entry shaft)
        waterfalls.add(new Waterfall(14.5f, 2.2f, 15.5f, 1.8f, false));
        waterfalls.add(new Waterfall(26.0f, 2.2f, 12.5f, 1.2f, false));
        skylights.add(new Skylight(2.75f, 16.0f, 4.5f, 2.5f, 0.4f, 0.72f));
        skylights.add(new Skylight(12.0f, 15.5f, 1.5f, 5.5f, 3.5f, 1.0f));
        skylights.add(new Skylight(18.5f, 15.5f, 1.5f, 4.5f, 3.0f, 0.85f));

        // R2: Limestone Chimney vertical cascade & dappled sunbeam
        waterfalls.add(new Waterfall(44.0f, 2.2f, 32.0f, 1.2f, false));
        skylights.add(new Skylight(42.5f, 32.0f, 3.0f, 5.0f, 1.5f, 0.90f));

        // R3: Dramatic Plunge Waterfall + Basin Crystal Spotlight
        waterfalls.add(new Waterfall(62.5f, 6.4f, 32.0f, 3.6f, false));
        waterfalls.add(new Waterfall(63.5f, 6.4f, 32.0f, 1.4f, true));
        waterfalls.add(new Waterfall(91.5f, 6.4f, 18.0f, 1.8f, false));
        skylights.add(new Skylight(61.0f, 32.0f, 6.5f, 6.5f, 2.5f, 1.0f));
        skylights.add(new Skylight(88.0f, 18.0f, 6.5f, 5.0f, 3.0f, 0.85f));

        // R4: Vine Canopy twin cascades & sunbeams
        waterfalls.add(new Waterfall(119.5f, 6.4f, 19.5f, 1.6f, false));
        waterfalls.add(new Waterfall(136.0f, 6.4f, 19.5f, 2.0f, false));
        skylights.add(new Skylight(116.0f, 19.5f, 6.5f, 5.0f, 3.0f, 0.90f));
        skylights.add(new Skylight(133.5f, 19.5f, 6.5f, 5.5f, 3.0f, 0.85f));

        // R5: Hollows Crossing dual cascades & filtered rays
        waterfalls.add(new Waterfall(166.5f, 6.2f, 21.5f, 1.8f, false));
        waterfalls.add(new Waterfall(191.0f, 6.2f, 21.5f, 2.0f, false));
        skylights.add(new Skylight(163.0f, 21.5f, 6.0f, 5.5f, 3.5f, 0.80f));
        skylights.add(new Skylight(185.0f, 21.5f, 6.0f, 5.0f, 3.5f, 0.70f));

        // R6: Whispering Grotto calm mirror-pond cascade & softening farewell ray
        waterfalls.add(new Waterfall(216.0f, 4.5f, 16.0f, 1.5f, false));
        skylights.add(new Skylight(215.5f, 16.0f, 4.5f, 4.0f, 2.5f, 0.45f));

        // R7: Dripstone Antechamber — zero skylights (god-rays gone), faint seepage cascade
        waterfalls.add(new Waterfall(244.0f, 4.5f, 13.5f, 0.8f, false));

        // R8: Eastern Crystal Waterfall Seal cascade
        waterfalls.add(new Waterfall(304.2f, 0.0f, 14.0f, 1.8f, false));

        // R9: Abyssal Chasm Plunge dramatic descending waterfall mist
        waterfalls.add(new Waterfall(311.2f, -26.0f, 12.0f, 2.4f, false));
        waterfalls.add(new Waterfall(312.0f, -24.0f, 10.0f, 1.0f, true));
    }

    private void buildHints() {
        // 6 Tutorial Frogs (1 new verb per tutorial room, clean keycap labels matching PlayerInputHandler)
        // Frog #1 (R1): Move & Jump
        hints.add(new HintZone(
                9.8f, 7.2f, 8.5f,
                "A/D", "MOVE", "SPACE", "JUMP",
                true, 8.2f, 4.5f, true, 18.0f, Float.NaN
        ));
        // Frog #2 (R2): Wall Climb & Wall Jump
        hints.add(new HintZone(
                44.8f, 6.2f, 8.0f,
                "SHIFT", "CLIMB", "SPACE", "WALL JUMP",
                true, 44.8f, 3.0f, true, Float.NaN, 14.0f
        ));
        // Frog #3 (R3): Dash (right before guided Dash gap over safe water)
        hints.add(new HintZone(
                76.5f, 11.4f, 8.0f,
                "X", "DASH", null, null,
                true, 74.0f, 8.0f, true, 84.0f, Float.NaN
        ));
        // Frog #4 (R4): Grapple (right before forgiving single GrapplePoint over safe water)
        hints.add(new HintZone(
                116.5f, 12.2f, 8.0f,
                "E", "GRAPPLE", null, null,
                true, 113.0f, 9.5f, true, 124.5f, Float.NaN
        ));
        // Ancient Pickaxe discovery embedded on the east shore of R6 Whispering Grotto
        pickaxePickup = new PickaxePickup(225.8f, 5.35f);

        // Frog #5 (R6): Pickaxe Mine (right before cracked breakable boulder in exit arch)
        hints.add(new HintZone(
                230.0f, 7.6f, 7.5f,
                "F", "MINE", null, null,
                true, 228.5f, 4.5f, true, 234.5f, Float.NaN
        ));
        // Frog #6 (R7): Strike / Drop Stalactite
        hints.add(new HintZone(
                248.0f, 8.2f, 7.5f,
                "F", "STRIKE", null, null,
                true, 244.5f, 4.5f, true, 254.0f, Float.NaN
        ));
        // Non-frog minimalist boss reminder in R8 Wave Mantis Sanctum
        hints.add(new HintZone(287.0f, 11.2f, 16.0f, "F", "PARRY", "STALACTITE", "CRUSH"));
    }

    public void update(float dt) {
        waterTime += dt;
        for (DashCrystal dc : dashCrystals) {
            dc.update(dt);
        }
        if (pickaxePickup != null) {
            pickaxePickup.update(dt);
        }
        // Remove the invisible backing solid block the instant R6's breakable boulder shatters
        if (r6BarrierRock != null && !r6BarrierRock.isActive() && blocks.remove(r6BarrierBlock)) {
            solidsDirty = true;
        }
    }

    public PickaxePickup getPickaxePickup() {
        return pickaxePickup;
    }

    /**
     * Returns true once whenever dynamic stage solids (gates, seals, R6 boulder) were added or removed,
     * so Main.java can refresh player.getMotor().setSolids(stage.getBlocks()).
     */
    public boolean consumeSolidsDirty() {
        if (!solidsDirty) return false;
        solidsDirty = false;
        return true;
    }

    /**
     * Seals the Room 1 roof entry shaft with an invisible physics-only ceiling cap
     * so the player cannot climb, double-jump, or dash back out of bounds after landing.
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

    public void lockArena() {
        if (!arenaLocked) {
            arenaLocked = true;
            if (!blocks.contains(arenaLeftGate)) {
                blocks.add(arenaLeftGate);
                solidsDirty = true;
            }
        }
    }

    public void unlockArenaAndOpenLavaShaft() {
        arenaLocked = false;
        if (blocks.remove(arenaLeftGate)) {
            solidsDirty = true;
        }
        if (!lavaShaftOpen) {
            lavaShaftOpen = true;
            if (blocks.remove(chasmSealGate)) {
                solidsDirty = true;
            }
            hints.add(new HintZone(306.5f, 4.5f, 14.0f, "PLUNGE", "ABYSSAL CHASM"));
        }
    }

    public void resetRoomInteractables(Room room) {
        if (room == null) return;
        for (Stalactite s : stalactites) {
            if (room.contains(s.getInitialX(), s.getInitialY())
                    || (s.getInitialX() >= room.minX && s.getInitialX() < room.maxX)) {
                s.reset();
            }
        }
        for (Rock r : breakables) {
            if (room.contains(r.getInitialX(), r.getInitialY())
                    || (r.getInitialX() >= room.minX && r.getInitialX() < room.maxX)) {
                r.reset();
                if (r == r6BarrierRock && !blocks.contains(r6BarrierBlock)) {
                    blocks.add(r6BarrierBlock);
                    solidsDirty = true;
                }
            }
        }
        for (DashCrystal dc : dashCrystals) {
            if (room.contains(dc.getX(), dc.getY())
                    || (dc.getX() >= room.minX && dc.getX() < room.maxX)) {
                dc.reset();
            }
        }
    }

    public void resetArena() {
        arenaLocked = false;
        if (blocks.remove(arenaLeftGate)) {
            solidsDirty = true;
        }
        for (Stalactite s : stalactites) {
            if (s.getInitialX() >= ARENA_MIN_X && s.getInitialX() <= ARENA_MAX_X + 2.0f) {
                s.reset();
            }
        }
        for (DashCrystal dc : dashCrystals) {
            if (dc.getX() >= ARENA_MIN_X && dc.getX() <= ARENA_MAX_X) {
                dc.reset();
            }
        }
    }

    public Room findRoomAt(float x, float y) {
        // 1. Exact containment pass (handles horizontally and vertically stacked rooms cleanly)
        for (Room r : rooms) {
            if (r.contains(x, y)) return r;
        }
        // 2. Fallback: nearest room by Euclidean distance to clamped room rectangle
        Room nearest = rooms.get(0);
        float bestDistSq = Float.MAX_VALUE;
        for (Room r : rooms) {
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

    // --- Stage & Room Queries (Zero Hardcoded Coordinates in Main / Atmosphere) ---

    public List<Room> getRooms() { return Collections.unmodifiableList(rooms); }
    public Room getStartRoom() { return rooms.get(0); }
    public Room getArenaRoom() { return rooms.get(7); }
    public Room getPlungeRoom() { return rooms.get(8); }

    public float getStartSpawnX() { return START_SPAWN_X; }
    public float getStartSpawnY() { return START_SPAWN_Y; }
    public float getBossSpawnX() { return BOSS_SPAWN_X; }
    public float getBossSpawnY() { return BOSS_SPAWN_Y; }
    public float getArenaFloorY() { return ARENA_FLOOR_Y; }
    public float getArenaTriggerX() { return ARENA_TRIGGER_X; }
    public float getArenaMinX() { return ARENA_MIN_X; }
    public float getArenaMaxX() { return ARENA_MAX_X; }
    public float getChasmMinX() { return CHASM_MIN_X; }
    public float getChasmMaxX() { return CHASM_MAX_X; }
    public float getChasmBottomY() { return CHASM_BOTTOM_Y; }
    public float getStage2TriggerY() { return STAGE2_TRIGGER_Y; }

    public boolean isInArena(float x, float y) {
        return getArenaRoom().contains(x, y);
    }

    public boolean isInStage2Trigger(float x, float y) {
        return lavaShaftOpen && x >= CHASM_MIN_X - 2.0f && x <= CHASM_MAX_X + 2.0f && y <= STAGE2_TRIGGER_Y;
    }

    /**
     * Smooth 0..1 atmosphere blend: 0.0 in sunlit cenote/hollows (R1–R5),
     * softens across R6 Whispering Grotto (0.0 -> 0.45) and R7 Dripstone Antechamber (0.45 -> 0.92),
     * reaching 1.0 in R8 Wave Mantis Sanctum (disables god-rays & deepens cave shadows).
     */
    public float getBossAtmosphereBlend(float camX, float camY) {
        if (camX <= 206.0f) return 0.0f;
        if (camX < 238.0f) {
            float t = smoothstep((camX - 206.0f) / 32.0f);
            return 0.45f * t;
        }
        if (camX < 270.0f) {
            float t = smoothstep((camX - 238.0f) / 32.0f);
            return 0.45f + 0.47f * t;
        }
        if (camX < 278.0f) {
            float t = smoothstep((camX - 270.0f) / 8.0f);
            return 0.92f + 0.08f * t;
        }
        return 1.0f;
    }

    /**
     * Smooth 0..1 plunge magma-glow blend: 0.0 above the Sanctum, gently warming once
     * the eastern seal opens and ramping smoothly from 0 -> 1 as camera plunges down R9.
     */
    public float getPlungeAtmosphereBlend(float camX, float camY) {
        if (camX < 300.0f) return 0.0f;
        float horizWeight = smoothstep((camX - 300.0f) / 8.0f);
        float depthWeight = smoothstep((2.0f - camY) / 26.0f);
        float baseGlow = lavaShaftOpen ? 0.12f : 0.0f;
        return MathUtils.clamp(horizWeight * Math.max(baseGlow, depthWeight), 0.0f, 1.0f);
    }

    private static float smoothstep(float x) {
        float t = MathUtils.clamp(x, 0.0f, 1.0f);
        return t * t * (3.0f - 2.0f * t);
    }

    public float getWorldMinX() { return worldMinX; }
    public float getWorldMaxX() { return worldMaxX; }
    public float getWorldMinY() { return worldMinY; }
    public float getWorldMaxY() { return worldMaxY; }

    public List<SolidBlock> getBlocks() { return Collections.unmodifiableList(blocks); }
    public List<SpikeHazard> getSpikes() { return Collections.unmodifiableList(spikes); }
    public List<WaterPool> getWaterPools() { return Collections.unmodifiableList(waterPools); }
    public List<Waterfall> getWaterfalls() { return Collections.unmodifiableList(waterfalls); }
    public List<Skylight> getSkylights() { return Collections.unmodifiableList(skylights); }
    public List<GrapplePoint> getGrapplePoints() { return grapplePoints; }
    public List<DashCrystal> getDashCrystals() { return dashCrystals; }
    public List<Stalactite> getStalactites() { return stalactites; }
    public List<Rock> getBreakables() { return breakables; }
    public List<HintZone> getHints() { return hints; }
    public List<StageDecorHelper.TorchLight> getTorches() { return Collections.unmodifiableList(torches); }

    public boolean isArenaLocked() { return arenaLocked; }
    public boolean isLavaShaftOpen() { return lavaShaftOpen; }
    public boolean isChasmOpen() { return lavaShaftOpen; }

    private boolean isDynamicBlock(SolidBlock block) {
        return block == arenaLeftGate || block == chasmSealGate || block == r6BarrierBlock || block == r1RoofCapBlock;
    }

    private void buildAutotileGrid() {
        // 1. Compute dynamic world & grid bounds across all static blocks and rooms
        float minX = Float.MAX_VALUE;
        float maxX = -Float.MAX_VALUE;
        float minY = Float.MAX_VALUE;
        float maxY = -Float.MAX_VALUE;

        for (Room r : rooms) {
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

        // Add 1.0u (2-tile) padding snapped cleanly to TILE_UNIT
        gridMinX = (float) Math.floor((minX - 1.0f) / TILE_UNIT) * TILE_UNIT;
        gridMinY = (float) Math.floor((minY - 1.0f) / TILE_UNIT) * TILE_UNIT;
        float gridMaxX = (float) Math.ceil((maxX + 1.0f) / TILE_UNIT) * TILE_UNIT;
        float gridMaxY = (float) Math.ceil((maxY + 1.0f) / TILE_UNIT) * TILE_UNIT;

        gridCols = Math.max(1, Math.round((gridMaxX - gridMinX) / TILE_UNIT));
        gridRows = Math.max(1, Math.round((gridMaxY - gridMinY) / TILE_UNIT));

        tileGrid = new byte[gridCols][gridRows];
        resolvedTiles = new int[gridCols][gridRows];
        grassOverlay = new boolean[gridCols][gridRows];
        tileLocalBlend = new float[gridCols][gridRows];
        boolean[][] allowGrassCrust = new boolean[gridCols][gridRows];

        for (int x = 0; x < gridCols; x++) {
            for (int y = 0; y < gridRows; y++) {
                tileGrid[x][y] = CelesteAutotiler.EMPTY;
                resolvedTiles[x][y] = -1;
                grassOverlay[x][y] = false;
                allowGrassCrust[x][y] = false;
            }
        }

        // 2. Rasterize static SolidBlocks: floating mossy islands use GRASS, terrain/ceilings use REFLECTION
        for (SolidBlock block : blocks) {
            if (isDynamicBlock(block)) continue;
            Rectangle b = block.getBounds();
            boolean isIsland = grassIslandBlocks.contains(block);
            boolean canGrowMoss = !ceilingBlocks.contains(block) && !bareStoneBlocks.contains(block);

            int x0 = Math.max(0, Math.round((b.x - gridMinX) / TILE_UNIT));
            int x1 = Math.min(gridCols, Math.round((b.x + b.width - gridMinX) / TILE_UNIT));
            int y0 = Math.max(0, Math.round((b.y - gridMinY) / TILE_UNIT));
            int y1 = Math.min(gridRows, Math.round((b.y + b.height - gridMinY) / TILE_UNIT));

            for (int gx = x0; gx < x1; gx++) {
                for (int gy = y0; gy < y1; gy++) {
                    if (isIsland) {
                        tileGrid[gx][gy] = CelesteAutotiler.GRASS;
                    } else if (tileGrid[gx][gy] != CelesteAutotiler.GRASS) {
                        tileGrid[gx][gy] = CelesteAutotiler.REFLECTION;
                    }
                    if (canGrowMoss) {
                        allowGrassCrust[gx][gy] = true;
                    }
                }
            }
        }

        // 3. Dual-material foreground tileset contrast:
        //    - Sunlit grassy ledges & terraces get a crisp 1-tile vibrant GRASS cap so the aqua-rimmed
        //      REFLECTION rock undercut remains prominently visible beneath them (just like Celeste Ch. 6).
        //    - Steep stepped cliffs & water-edge shore lips stay pure aqua-rimmed REFLECTION rock!
        for (int gx = 0; gx < gridCols; gx++) {
            float wx = gridMinX + gx * TILE_UNIT;
            for (int gy = 0; gy < gridRows - 1; gy++) {
                // Stagger vertical rock/grass transitions by 2-5 tiles so floors/walls/ceilings never switch on a straight column
                float stagger = (((gy * 7 + gx * 3) & 3) - 1.5f) * TILE_UNIT;
                float swx = wx + stagger;
                boolean isRockCliffZone = (swx >= 9.0f && swx < 13.5f)
                        || (swx >= 27.5f && swx < 30.0f)
                        || (swx >= 42.0f && swx < 46.5f)
                        || (swx >= 58.0f && swx < 70.0f)
                        || (swx >= 114.0f && swx < 116.0f)
                        || (swx >= 142.0f && swx < 144.0f)
                        || (swx >= 210.5f && swx < 215.5f)
                        || (swx >= 260.0f && swx < 270.0f);
                if (isRockCliffZone) continue;

                if (tileGrid[gx][gy] == CelesteAutotiler.REFLECTION
                        && allowGrassCrust[gx][gy]
                        && tileGrid[gx][gy + 1] == CelesteAutotiler.EMPTY) {
                    tileGrid[gx][gy] = CelesteAutotiler.GRASS;
                }
            }
        }

        // 3b. Hanging grassy canopy blocks on select sunlit cavern ceiling teeth (R1, R3, R4, R5)
        //     Purely visual tileset swap on existing ceiling blocks — zero collision changes!
        float[][] hangingCanopyZones = {
                {6.0f, 13.0f, 4.0f, 1.5f},     // R1 west skylight rim
                {24.0f, 12.5f, 4.5f, 1.5f},    // R1 east skylight rim
                {70.0f, 18.0f, 7.0f, 1.5f},    // R3 basin west canopy tooth
                {96.0f, 18.0f, 8.0f, 1.5f},    // R3 east canopy
                {124.0f, 18.0f, 6.0f, 1.5f},   // R4 center canopy arch
                {139.0f, 18.0f, 5.0f, 1.5f},   // R4 east canopy arch
                {160.0f, 21.5f, 8.0f, 1.5f},   // R5 high canopy trim
                {182.0f, 21.5f, 8.0f, 1.5f}    // R5 east canopy trim
        };
        for (float[] cz : hangingCanopyZones) {
            int cx0 = Math.max(0, Math.round((cz[0] - gridMinX) / TILE_UNIT));
            int cx1 = Math.min(gridCols, Math.round((cz[0] + cz[2] - gridMinX) / TILE_UNIT));
            int cy0 = Math.max(0, Math.round((cz[1] - gridMinY) / TILE_UNIT));
            int cy1 = Math.min(gridRows, Math.round((cz[1] + cz[3] - gridMinY) / TILE_UNIT));
            for (int gx = cx0; gx < cx1; gx++) {
                for (int gy = cy0; gy < cy1; gy++) {
                    if (tileGrid[gx][gy] == CelesteAutotiler.REFLECTION) {
                        tileGrid[gx][gy] = CelesteAutotiler.GRASS;
                    }
                }
            }
        }

        // 4. Run exact Celeste ForegroundTiles.xml 3x3 autotiler pass
        for (int x = 0; x < gridCols; x++) {
            for (int y = 0; y < gridRows; y++) {
                if (tileGrid[x][y] != CelesteAutotiler.EMPTY) {
                    resolvedTiles[x][y] = CelesteAutotiler.resolveTile(tileGrid, gridCols, gridRows, x, y);
                    grassOverlay[x][y] = CelesteAutotiler.needsGrassOverlay(tileGrid, gridCols, gridRows, x, y);
                }
            }
        }

        // 5. Pre-compute spatial per-tile color-grading blend & alpha-feathered SeamOverlays at GRASS <-> REFLECTION edges
        seamOverlays.clear();
        for (int x = 0; x < gridCols; x++) {
            for (int y = 0; y < gridRows; y++) {
                byte t = tileGrid[x][y];
                if (t == CelesteAutotiler.EMPTY) continue;
                byte other = (t == CelesteAutotiler.GRASS) ? CelesteAutotiler.REFLECTION : CelesteAutotiler.GRASS;
                float wx = gridMinX + x * TILE_UNIT;
                float wy = gridMinY + y * TILE_UNIT;

                // Direct neighbor seam checks
                boolean adjLeft = (x > 0 && tileGrid[x - 1][y] == other);
                boolean adjRight = (x + 1 < gridCols && tileGrid[x + 1][y] == other);
                boolean adjDown = (y > 0 && tileGrid[x][y - 1] == other);
                boolean adjUp = (y + 1 < gridRows && tileGrid[x][y + 1] == other);

                if (adjLeft || adjRight || adjDown || adjUp) {
                    tileLocalBlend[x][y] = 0.85f;
                    // Emit SeamOverlay once per contact edge (from the GRASS side into REFLECTION)
                    if (t == CelesteAutotiler.GRASS) {
                        if (adjRight) {
                            seamOverlays.add(StageDecorHelper.buildSeamOverlay(
                                    wx + TILE_UNIT, wy, TILE_UNIT, 0.45f,
                                    StageDecorHelper.SeamEdge.LEFT, StageDecorHelper.SEAM_CRYSTAL_SHADOW
                            ));
                        }
                        if (adjLeft) {
                            seamOverlays.add(StageDecorHelper.buildSeamOverlay(
                                    wx - 0.45f, wy, TILE_UNIT, 0.45f,
                                    StageDecorHelper.SeamEdge.RIGHT, StageDecorHelper.SEAM_CRYSTAL_SHADOW
                            ));
                        }
                        if (adjDown) {
                            seamOverlays.add(StageDecorHelper.buildSeamOverlay(
                                    wx, wy - 0.40f, TILE_UNIT, 0.40f,
                                    StageDecorHelper.SeamEdge.TOP, StageDecorHelper.SEAM_MOSS_SHADOW
                            ));
                        }
                        if (adjUp) {
                            seamOverlays.add(StageDecorHelper.buildSeamOverlay(
                                    wx, wy + TILE_UNIT, TILE_UNIT, 0.40f,
                                    StageDecorHelper.SeamEdge.BOTTOM, StageDecorHelper.SEAM_MOSS_SHADOW
                            ));
                        }
                    }
                } else {
                    // 2-tile soft falloff for spatial tile color grading
                    boolean near = (x > 1 && tileGrid[x - 2][y] == other)
                            || (x + 2 < gridCols && tileGrid[x + 2][y] == other)
                            || (y > 1 && tileGrid[x][y - 2] == other)
                            || (y + 2 < gridRows && tileGrid[x][y + 2] == other);
                    if (near) {
                        tileLocalBlend[x][y] = 0.42f;
                    }
                }
            }
        }
    }

    /**
     * Builds the layered dark-emerald background foliage wall framing cavern ceilings,
     * overhangs, and alcoves (drawn BEFORE foreground terrain tiles) while leaving open
     * golden-amber cavern sightlines in the center of rooms.
     */
    private void buildBackgroundFoliage() {
        bgFoliageRects.clear();
        // Helper format: {x, y, w, h, lightTint (1.0=lush sunlit, 0.72=deeper grotto, 0.52=boss sanctum)}

        // R1: Cenote Lake — lush leafy cavern framing around roof entry shaft, skylight & behind banks
        bgFoliageRects.add(new float[]{0.0f, 8.5f, 2.5f, 5.0f, 1.0f});
        bgFoliageRects.add(new float[]{5.5f, 8.5f, 3.0f, 5.0f, 1.0f});
        bgFoliageRects.add(new float[]{7.5f, 10.5f, 3.5f, 3.5f, 1.0f});
        bgFoliageRects.add(new float[]{22.5f, 9.5f, 4.5f, 4.0f, 1.0f});
        bgFoliageRects.add(new float[]{26.0f, 7.5f, 10.0f, 6.0f, 1.0f});
        bgFoliageRects.add(new float[]{0.0f, 4.0f, 6.5f, 4.5f, 0.92f});
        bgFoliageRects.add(new float[]{14.5f, 1.8f, 6.5f, 3.2f, 0.88f});
        bgFoliageRects.add(new float[]{28.5f, 2.0f, 7.5f, 5.5f, 0.94f});

        // R2: Limestone Chimney — leafy wall alcoves & high canopy rim
        bgFoliageRects.add(new float[]{36.0f, 2.0f, 6.5f, 7.5f, 0.92f});
        bgFoliageRects.add(new float[]{46.0f, 8.0f, 8.5f, 7.5f, 0.96f});
        bgFoliageRects.add(new float[]{36.0f, 14.0f, 6.5f, 6.5f, 0.94f});
        bgFoliageRects.add(new float[]{46.5f, 19.5f, 8.0f, 5.0f, 0.96f});
        bgFoliageRects.add(new float[]{36.0f, 27.5f, 22.0f, 5.0f, 1.0f});

        // R3: Hollows Plunge & Basin — hanging canopy curtain & lush basin banks
        bgFoliageRects.add(new float[]{58.0f, 24.0f, 5.5f, 8.5f, 0.95f});
        bgFoliageRects.add(new float[]{69.0f, 14.5f, 13.5f, 4.5f, 1.0f});
        bgFoliageRects.add(new float[]{85.0f, 15.0f, 23.0f, 4.0f, 1.0f});
        bgFoliageRects.add(new float[]{69.5f, 7.5f, 6.5f, 4.5f, 0.92f});
        bgFoliageRects.add(new float[]{81.5f, 6.0f, 7.0f, 5.0f, 0.90f});
        bgFoliageRects.add(new float[]{98.0f, 9.0f, 10.0f, 6.0f, 0.95f});

        // R4: Vine Canopy — rich overarching foliage arches & sanctuary backing
        bgFoliageRects.add(new float[]{108.0f, 15.5f, 14.0f, 4.5f, 1.0f});
        bgFoliageRects.add(new float[]{122.0f, 14.0f, 9.5f, 5.5f, 1.0f});
        bgFoliageRects.add(new float[]{135.5f, 14.5f, 16.5f, 5.5f, 1.0f});
        bgFoliageRects.add(new float[]{108.0f, 9.0f, 6.5f, 5.0f, 0.94f});
        bgFoliageRects.add(new float[]{122.5f, 6.0f, 7.0f, 5.0f, 0.92f});
        bgFoliageRects.add(new float[]{143.5f, 9.0f, 8.5f, 5.5f, 0.94f});

        // R5: Hollows Crossing — canopy ceiling drapes & mid-sanctuary backdrop
        bgFoliageRects.add(new float[]{152.0f, 17.5f, 16.0f, 4.5f, 0.95f});
        bgFoliageRects.add(new float[]{172.0f, 18.0f, 14.0f, 4.0f, 0.95f});
        bgFoliageRects.add(new float[]{190.0f, 17.5f, 16.0f, 4.5f, 0.95f});
        bgFoliageRects.add(new float[]{152.0f, 9.0f, 6.5f, 5.5f, 0.90f});
        bgFoliageRects.add(new float[]{175.5f, 9.0f, 8.0f, 6.5f, 0.92f});
        bgFoliageRects.add(new float[]{198.5f, 9.0f, 7.5f, 6.0f, 0.90f});

        // R6: Whispering Grotto — quiet darkened leafy alcoves framing mirror pond
        bgFoliageRects.add(new float[]{206.0f, 12.5f, 25.0f, 4.0f, 0.76f});
        bgFoliageRects.add(new float[]{206.0f, 8.5f, 5.5f, 4.5f, 0.72f});
        bgFoliageRects.add(new float[]{224.5f, 4.5f, 6.5f, 6.5f, 0.74f});

        // R7: Dripstone Antechamber — sparse deep-cave ceiling foliage
        bgFoliageRects.add(new float[]{238.0f, 10.5f, 9.0f, 3.5f, 0.62f});
        bgFoliageRects.add(new float[]{252.0f, 10.5f, 15.5f, 3.5f, 0.58f});

        // R8: Wave Mantis Sanctum — restrained dark framing on outer corners (keeps center clean!)
        bgFoliageRects.add(new float[]{270.0f, 9.5f, 6.0f, 3.0f, 0.50f});
        bgFoliageRects.add(new float[]{298.0f, 9.5f, 6.0f, 3.0f, 0.50f});
    }

    private void buildDecals() {
        // types: 0=mushA, 1=crystalA, 2=grassA, 3=algaeA, 4=mushB, 5=crystalB,
        //        6=berryVine, 7=redFlowerBush, 8=emeraldCrystalBig, 9=roseCrystal, 10=grassTuft, 11=woodBridge
        decals.clear();
        bgDecals.clear();
        crystalPillars.clear();

        // === Stacked Emerald Crystal Support Pillars (framing overhangs & doorways) ===
        crystalPillars.add(new float[]{33.2f, 2.5f, 0.75f, 2.0f});    // R1: east doorway frame
        crystalPillars.add(new float[]{36.4f, 14.5f, 0.75f, 2.0f});   // R2: Tier 2 alcove frame
        crystalPillars.add(new float[]{56.8f, 24.0f, 0.75f, 2.0f});   // R2: overlook frame
        crystalPillars.add(new float[]{108.4f, 9.5f, 0.75f, 2.0f});   // R4: west canopy entry
        crystalPillars.add(new float[]{150.6f, 9.5f, 0.75f, 2.0f});   // R4: east doorway frame
        crystalPillars.add(new float[]{176.9f, 9.5f, 0.75f, 5.5f});   // R5: supporting High Canopy A2 over Mid Sanctuary
        crystalPillars.add(new float[]{204.8f, 9.5f, 0.75f, 2.0f});   // R5: east exit frame
        crystalPillars.add(new float[]{229.6f, 4.5f, 0.75f, 2.0f});   // R6: framing mossy exit archway
        crystalPillars.add(new float[]{271.4f, 0.0f, 0.75f, 4.5f});   // R8: supporting west Sanctum perch
        crystalPillars.add(new float[]{301.8f, 0.0f, 0.75f, 4.5f});   // R8: supporting east Sanctum perch

        // === R1: Cenote Lake ===
        decals.add(new float[]{1.2f, 4.5f, 7f, 0f});      // red-flower bush on west spawn bank
        decals.add(new float[]{2.9f, 4.5f, 10f, 0f});     // grass tuft
        decals.add(new float[]{5.5f, 4.5f, 7f, 1f});      // red-flower bush
        decals.add(new float[]{6.8f, 4.5f, 10f, 0f});     // grass tuft
        decals.add(new float[]{10.0f, 3.0f, 4f, 0f});     // mushroom B on shore step
        bgDecals.add(new float[]{13.7f, 2.1f, 6f, 0f});   // curled red-berry vine arching over west cenote pool
        bgDecals.add(new float[]{20.1f, 2.1f, 6f, 1f});   // curled red-berry vine arching over mid cenote pool
        decals.add(new float[]{16.3f, 3.5f, 7f, 0f});     // red-flower bush on island 1
        decals.add(new float[]{18.3f, 3.5f, 10f, 0f});    // grass tuft on island 1
        decals.add(new float[]{22.9f, 4.5f, 10f, 0f});    // grass tuft on island 2
        bgDecals.add(new float[]{24.3f, 4.4f, 9f, 0f});   // rose crystal shard accent on island 2
        bgDecals.add(new float[]{25.4f, 4.4f, 8f, 0f});   // large emerald crystal on island 2
        bgDecals.add(new float[]{26.6f, 3.4f, 11f, 0f});  // decorative wooden bridge trim beside east shore
        decals.add(new float[]{30.8f, 2.5f, 7f, 0f});     // red-flower bush on east shore
        decals.add(new float[]{32.1f, 2.5f, 10f, 0f});    // grass tuft on east shore

        // === R2: Limestone Chimney ===
        decals.add(new float[]{37.4f, 2.5f, 7f, 0f});     // red-flower bush
        decals.add(new float[]{39.5f, 2.5f, 0f, 0f});     // mushroom A
        bgDecals.add(new float[]{40.4f, 2.4f, 9f, 0f});   // rose crystal accent
        decals.add(new float[]{48.0f, 8.5f, 7f, 1f});     // red-flower bush on Tier 1
        decals.add(new float[]{49.8f, 8.5f, 10f, 0f});    // grass tuft on Tier 1
        bgDecals.add(new float[]{51.6f, 8.4f, 8f, 0f});   // large emerald crystal on Tier 1
        decals.add(new float[]{37.8f, 14.5f, 10f, 0f});   // grass tuft on Tier 2
        bgDecals.add(new float[]{39.6f, 14.4f, 9f, 1f});  // rose crystal on Tier 2
        decals.add(new float[]{48.2f, 20.0f, 7f, 0f});    // red-flower bush on Tier 3
        bgDecals.add(new float[]{51.8f, 19.9f, 8f, 0f});  // large emerald crystal on Tier 3
        decals.add(new float[]{52.0f, 24.0f, 10f, 0f});   // grass tuft on overlook
        decals.add(new float[]{54.4f, 24.0f, 7f, 0f});    // red-flower bush on overlook

        // === R3: Hollows Plunge & Basin ===
        bgDecals.add(new float[]{58.6f, 23.9f, 9f, 0f});  // rose crystal on plunge lip
        bgDecals.add(new float[]{60.0f, 18.0f, 8f, 0f});  // emerald crystal embedded along plunge wall
        bgDecals.add(new float[]{60.0f, 12.2f, 9f, 1f});  // rose crystal along plunge shaft
        bgDecals.add(new float[]{69.3f, 7.6f, 11f, 0f});  // wooden bridge trim at Dash launch dock
        decals.add(new float[]{70.5f, 8.0f, 10f, 0f});    // grass tuft
        decals.add(new float[]{71.6f, 8.0f, 7f, 0f});     // red-flower bush
        bgDecals.add(new float[]{76.4f, 6.3f, 6f, 0f});   // curled red-berry vine over west basin water
        bgDecals.add(new float[]{89.2f, 6.3f, 6f, 1f});   // curled red-berry vine over east basin water
        decals.add(new float[]{83.0f, 9.5f, 7f, 0f});     // red-flower bush on mid island
        bgDecals.add(new float[]{84.7f, 9.4f, 9f, 0f});   // rose crystal on mid island
        decals.add(new float[]{85.8f, 9.5f, 10f, 0f});    // grass tuft on mid island
        bgDecals.add(new float[]{97.8f, 9.1f, 11f, 0f});  // wooden bridge trim at east shore lip
        decals.add(new float[]{100.2f, 9.5f, 7f, 1f});    // red-flower bush
        decals.add(new float[]{102.0f, 9.5f, 10f, 0f});   // grass tuft
        bgDecals.add(new float[]{103.6f, 9.4f, 8f, 0f});  // large emerald crystal
        decals.add(new float[]{105.6f, 9.5f, 0f, 0f});    // mushroom A

        // === R4: Vine Canopy ===
        decals.add(new float[]{109.8f, 9.5f, 7f, 0f});    // red-flower bush on west launch
        decals.add(new float[]{111.4f, 9.5f, 10f, 0f});   // grass tuft
        bgDecals.add(new float[]{116.8f, 6.3f, 6f, 0f});  // curled red-berry vine over west grapple pool
        bgDecals.add(new float[]{130.4f, 6.3f, 6f, 1f});  // curled red-berry vine over east grapple pool
        decals.add(new float[]{124.1f, 9.5f, 7f, 0f});    // red-flower bush on Mid Sanctuary
        decals.add(new float[]{125.5f, 9.5f, 10f, 0f});   // grass tuft
        bgDecals.add(new float[]{126.7f, 9.4f, 9f, 0f});  // rose crystal shard
        decals.add(new float[]{145.2f, 9.5f, 7f, 1f});    // red-flower bush on east shore
        decals.add(new float[]{146.8f, 9.5f, 10f, 0f});   // grass tuft
        bgDecals.add(new float[]{148.6f, 9.4f, 8f, 0f});  // large emerald crystal

        // === R5: Hollows Crossing (Braided A/B — ZERO decals on spike beds!) ===
        decals.add(new float[]{153.2f, 9.5f, 7f, 0f});    // red-flower bush on west entry
        decals.add(new float[]{155.4f, 9.5f, 10f, 0f});   // grass tuft
        bgDecals.add(new float[]{157.2f, 9.1f, 11f, 0f}); // wooden bridge trim
        decals.add(new float[]{160.5f, 15.0f, 10f, 0f});  // grass tuft on High Canopy A1
        bgDecals.add(new float[]{162.3f, 14.9f, 9f, 0f}); // rose crystal on A1
        decals.add(new float[]{166.4f, 11.0f, 10f, 0f});  // grass tuft on B2 pillar
        decals.add(new float[]{178.4f, 9.5f, 7f, 0f});    // red-flower bush on Mid Sanctuary
        decals.add(new float[]{180.5f, 9.5f, 10f, 0f});   // grass tuft
        bgDecals.add(new float[]{181.8f, 9.1f, 11f, 0f}); // wooden bridge trim
        bgDecals.add(new float[]{181.3f, 15.9f, 8f, 0f}); // large emerald crystal on High Canopy A2
        decals.add(new float[]{200.4f, 9.5f, 7f, 1f});    // red-flower bush on east exit
        bgDecals.add(new float[]{202.6f, 9.4f, 9f, 0f});  // rose crystal on east exit

        // === R6: Whispering Grotto ===
        decals.add(new float[]{207.2f, 9.5f, 7f, 0f});    // red-flower bush
        decals.add(new float[]{208.9f, 9.5f, 10f, 0f});   // grass tuft
        decals.add(new float[]{218.0f, 5.0f, 0f, 0f});    // mushroom A beside Barrels nook
        bgDecals.add(new float[]{222.2f, 4.4f, 6f, 1f});  // curled red-berry vine arching over mirror pond
        decals.add(new float[]{225.8f, 4.5f, 7f, 0f});    // red-flower bush on east grotto shore
        decals.add(new float[]{227.2f, 4.5f, 10f, 0f});   // grass tuft

        // === R7: Dripstone Antechamber ===
        bgDecals.add(new float[]{240.0f, 4.4f, 8f, 0f});  // large emerald crystal
        bgDecals.add(new float[]{242.4f, 4.4f, 9f, 0f});  // rose crystal shard
        bgDecals.add(new float[]{253.2f, 4.4f, 8f, 1f});  // large emerald crystal
        bgDecals.add(new float[]{258.0f, 4.4f, 9f, 1f});  // rose crystal shard
        decals.add(new float[]{261.2f, 3.0f, 5f, 0f});    // crystal B on stepped descent

        // === R8: Wave Mantis Sanctum (perches only — arena floor kept 100% clean!) ===
        bgDecals.add(new float[]{271.1f, 5.4f, 8f, 0f});  // large emerald crystal on west perch
        bgDecals.add(new float[]{272.5f, 5.4f, 9f, 0f});  // rose crystal on west perch
        bgDecals.add(new float[]{300.5f, 5.4f, 9f, 1f});  // rose crystal on east perch
        bgDecals.add(new float[]{301.8f, 5.4f, 8f, 1f});  // large emerald crystal on east perch

        // === R9: Abyssal Chasm Plunge ===
        decals.add(new float[]{307.2f, 0.0f, 10f, 0f});   // grass tuft on plunge lip
        bgDecals.add(new float[]{309.2f, -0.1f, 9f, 0f}); // rose crystal on plunge lip
        bgDecals.add(new float[]{311.5f, -8.1f, 8f, 0f}); // emerald crystal on upper chasm shelf
        bgDecals.add(new float[]{321.1f, -17.1f, 9f, 1f});// rose crystal on deep basalt shelf
    }

    /**
     * Pre-computes darker crystal formation clusters (2-4 overlapping shards across all 4 anchor normals)
     * and depth-shaded overgrowth props (grass tufts, hanging algae, mushrooms, rubble) once at load time.
     */
    private void buildCrystalClustersAndOvergrowth() {
        bgCrystalClusters.clear();
        fgCrystalClusters.clear();
        overgrowthProps.clear();

        // --- Recessed background crystal clusters (framing walls, ceilings & alcoves) ---
        bgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(7.8f, 13.0f, 0.95f, StageDecorHelper.AnchorNormal.CEILING_DOWN, true));
        bgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(27.5f, 12.5f, 1.05f, StageDecorHelper.AnchorNormal.CEILING_DOWN, true));
        bgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(42.0f, 11.5f, 0.90f, StageDecorHelper.AnchorNormal.RIGHT_WALL, true));
        bgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(46.5f, 17.5f, 0.95f, StageDecorHelper.AnchorNormal.LEFT_WALL, true));
        bgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(60.0f, 15.0f, 1.10f, StageDecorHelper.AnchorNormal.RIGHT_WALL, true));
        bgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(127.0f, 18.0f, 1.00f, StageDecorHelper.AnchorNormal.CEILING_DOWN, true));
        bgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(170.0f, 21.5f, 1.05f, StageDecorHelper.AnchorNormal.CEILING_DOWN, true));
        bgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(220.0f, 16.0f, 1.00f, StageDecorHelper.AnchorNormal.CEILING_DOWN, true));
        bgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(251.5f, 10.5f, 1.05f, StageDecorHelper.AnchorNormal.CEILING_DOWN, true));
        bgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(274.0f, 12.0f, 1.00f, StageDecorHelper.AnchorNormal.CEILING_DOWN, true));
        bgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(300.0f, 12.0f, 1.00f, StageDecorHelper.AnchorNormal.CEILING_DOWN, true));
        bgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(311.0f, -14.0f, 1.15f, StageDecorHelper.AnchorNormal.RIGHT_WALL, true));
        bgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(323.0f, -12.0f, 1.15f, StageDecorHelper.AnchorNormal.LEFT_WALL, true));

        // --- Foreground darker crystal clusters (FLOOR_UP, CEILING_DOWN, LEFT_WALL, RIGHT_WALL) ---
        fgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(25.0f, 4.5f, 0.85f, StageDecorHelper.AnchorNormal.FLOOR_UP, false));
        fgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(52.5f, 8.5f, 0.90f, StageDecorHelper.AnchorNormal.FLOOR_UP, false));
        fgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(42.0f, 23.5f, 0.85f, StageDecorHelper.AnchorNormal.RIGHT_WALL, false));
        fgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(50.5f, 22.0f, 0.85f, StageDecorHelper.AnchorNormal.LEFT_WALL, false));
        fgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(104.2f, 9.5f, 0.90f, StageDecorHelper.AnchorNormal.FLOOR_UP, false));
        fgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(149.0f, 9.5f, 0.90f, StageDecorHelper.AnchorNormal.FLOOR_UP, false));
        fgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(181.8f, 16.0f, 0.92f, StageDecorHelper.AnchorNormal.FLOOR_UP, false));
        fgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(203.2f, 9.5f, 0.88f, StageDecorHelper.AnchorNormal.FLOOR_UP, false));
        fgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(241.2f, 4.5f, 0.95f, StageDecorHelper.AnchorNormal.FLOOR_UP, false));
        fgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(254.0f, 4.5f, 0.95f, StageDecorHelper.AnchorNormal.FLOOR_UP, false));
        fgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(272.2f, 5.5f, 0.88f, StageDecorHelper.AnchorNormal.FLOOR_UP, false));
        fgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(301.2f, 5.5f, 0.88f, StageDecorHelper.AnchorNormal.FLOOR_UP, false));
        fgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(312.2f, -8.0f, 0.95f, StageDecorHelper.AnchorNormal.FLOOR_UP, false));
        fgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(321.5f, -17.0f, 0.95f, StageDecorHelper.AnchorNormal.FLOOR_UP, false));

        // --- Overgrowth pass: sunlit emerald (R1-R5) -> deeper pine moss (R6-R7) -> deep shadow moss (R8-R9) ---
        // R1-R5: Sunlit Lush Emerald
        Color lush = StageDecorHelper.LUSH_EMERALD;
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(4.2f, 4.5f, 1.0f, StageDecorHelper.OvergrowthKind.GRASS_TUFT, lush));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(17.5f, 3.5f, 0.95f, StageDecorHelper.OvergrowthKind.GRASS_TUFT, lush));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(25.0f, 4.5f, 0.90f, StageDecorHelper.OvergrowthKind.RUBBLE, lush));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(8.2f, 13.0f, 1.05f, StageDecorHelper.OvergrowthKind.HANGING_ALGAE, lush));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(25.5f, 12.5f, 1.10f, StageDecorHelper.OvergrowthKind.HANGING_ALGAE, lush));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(38.5f, 9.0f, 1.0f, StageDecorHelper.OvergrowthKind.HANGING_ALGAE, lush));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(52.5f, 8.5f, 0.90f, StageDecorHelper.OvergrowthKind.MUSHROOM, lush));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(73.0f, 18.0f, 1.10f, StageDecorHelper.OvergrowthKind.HANGING_ALGAE, lush));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(85.0f, 9.5f, 0.95f, StageDecorHelper.OvergrowthKind.GRASS_TUFT, lush));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(104.2f, 9.5f, 0.90f, StageDecorHelper.OvergrowthKind.RUBBLE, lush));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(126.5f, 18.0f, 1.15f, StageDecorHelper.OvergrowthKind.HANGING_ALGAE, lush));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(141.5f, 18.0f, 1.05f, StageDecorHelper.OvergrowthKind.HANGING_ALGAE, lush));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(125.0f, 9.5f, 0.90f, StageDecorHelper.OvergrowthKind.MUSHROOM, lush));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(149.0f, 9.5f, 0.90f, StageDecorHelper.OvergrowthKind.RUBBLE, lush));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(163.0f, 21.5f, 1.15f, StageDecorHelper.OvergrowthKind.HANGING_ALGAE, lush));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(179.5f, 9.5f, 0.95f, StageDecorHelper.OvergrowthKind.GRASS_TUFT, lush));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(181.8f, 16.0f, 0.90f, StageDecorHelper.OvergrowthKind.RUBBLE, lush));

        // R6-R7: Deeper Pine Moss
        Color pine = StageDecorHelper.DEEP_PINE_MOSS;
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(212.0f, 16.0f, 1.10f, StageDecorHelper.OvergrowthKind.HANGING_ALGAE, pine));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(219.2f, 5.0f, 0.95f, StageDecorHelper.OvergrowthKind.MUSHROOM, pine));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(226.5f, 4.5f, 0.95f, StageDecorHelper.OvergrowthKind.GRASS_TUFT, pine));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(241.2f, 4.5f, 0.95f, StageDecorHelper.OvergrowthKind.RUBBLE, pine));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(243.5f, 13.5f, 1.05f, StageDecorHelper.OvergrowthKind.HANGING_ALGAE, pine));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(254.0f, 4.5f, 0.90f, StageDecorHelper.OvergrowthKind.MUSHROOM, pine));

        // R8-R9: Deep Shadow Moss (perches & plunge shelves only — boss floor stays clean)
        Color shadow = StageDecorHelper.DEEP_SHADOW_MOSS;
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(272.2f, 5.5f, 0.85f, StageDecorHelper.OvergrowthKind.RUBBLE, shadow));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(301.2f, 5.5f, 0.85f, StageDecorHelper.OvergrowthKind.RUBBLE, shadow));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(308.2f, 0.0f, 0.95f, StageDecorHelper.OvergrowthKind.GRASS_TUFT, shadow));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(312.2f, -8.0f, 0.90f, StageDecorHelper.OvergrowthKind.MUSHROOM, shadow));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(321.5f, -17.0f, 0.90f, StageDecorHelper.OvergrowthKind.RUBBLE, shadow));

        // --- Organic seam-straddling overlap dressing at key grass <-> reflection transitions ---
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(9.0f, 4.5f, 0.95f, StageDecorHelper.OvergrowthKind.GRASS_TUFT, lush));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(30.0f, 2.5f, 0.95f, StageDecorHelper.OvergrowthKind.RUBBLE, lush));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(70.0f, 8.0f, 0.95f, StageDecorHelper.OvergrowthKind.GRASS_TUFT, lush));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(210.5f, 9.5f, 0.90f, StageDecorHelper.OvergrowthKind.RUBBLE, pine));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(260.0f, 4.5f, 0.95f, StageDecorHelper.OvergrowthKind.RUBBLE, pine));

        // --- Pre-computed TorchLights & Crystal Braziers (warm amber in R1-R5 -> arcane cyan-violet in R6-R9) ---
        torches.clear();
        // R1: Cenote Lake
        torches.add(StageDecorHelper.buildTorchLight(3.0f, 4.5f, 0.0f));
        torches.add(StageDecorHelper.buildTorchLight(32.5f, 2.5f, 0.05f));
        // R2: Limestone Chimney
        torches.add(StageDecorHelper.buildTorchLight(38.5f, 2.5f, 0.08f));
        torches.add(StageDecorHelper.buildTorchLight(48.5f, 8.5f, 0.10f));
        torches.add(StageDecorHelper.buildTorchLight(38.5f, 14.5f, 0.12f));
        torches.add(StageDecorHelper.buildTorchLight(53.5f, 24.0f, 0.14f));
        // R3: Hollows Plunge & Basin
        torches.add(StageDecorHelper.buildTorchLight(72.0f, 8.0f, 0.15f));
        torches.add(StageDecorHelper.buildTorchLight(85.0f, 9.5f, 0.18f));
        torches.add(StageDecorHelper.buildTorchLight(101.5f, 9.5f, 0.20f));
        // R4: Vine Canopy
        torches.add(StageDecorHelper.buildTorchLight(111.0f, 9.5f, 0.22f));
        torches.add(StageDecorHelper.buildTorchLight(126.0f, 9.5f, 0.25f));
        torches.add(StageDecorHelper.buildTorchLight(146.5f, 9.5f, 0.28f));
        // R5: Hollows Crossing
        torches.add(StageDecorHelper.buildTorchLight(155.0f, 9.5f, 0.30f));
        torches.add(StageDecorHelper.buildTorchLight(179.5f, 9.5f, 0.35f));
        torches.add(StageDecorHelper.buildTorchLight(201.5f, 9.5f, 0.40f));
        // R6: Whispering Grotto (warm -> cool transition)
        torches.add(StageDecorHelper.buildTorchLight(208.0f, 9.5f, 0.50f));
        torches.add(StageDecorHelper.buildTorchLight(227.0f, 4.5f, 0.62f));
        // R7: Dripstone Antechamber (arcane crystal braziers)
        torches.add(StageDecorHelper.buildTorchLight(241.0f, 4.5f, 0.80f));
        torches.add(StageDecorHelper.buildTorchLight(257.0f, 4.5f, 0.88f));
        // R8: Wave Mantis Sanctum (outer perches only, keeping boss floor clean)
        torches.add(StageDecorHelper.buildTorchLight(272.0f, 5.5f, 0.95f));
        torches.add(StageDecorHelper.buildTorchLight(301.5f, 5.5f, 0.95f));
        // R9: Abyssal Chasm Plunge
        torches.add(StageDecorHelper.buildTorchLight(308.5f, 0.0f, 1.0f));
    }

    /**
     * Load-time validation guaranteeing 0 floating spikes in LushCaveStage.
     */
    private void validateStageSpikes() {
        List<com.Ruinfall.frontend.objects.hazards.SpikeHazard> adapted = new ArrayList<>(spikes.size());
        for (int i = 0; i < spikes.size(); i++) {
            SpikeHazard s = spikes.get(i);
            Rectangle vb = s.visualBounds;
            adapted.add(new com.Ruinfall.frontend.objects.hazards.SpikeHazard(
                    vb.x, vb.y, vb.width, vb.height, s.orientation
            ));
        }
        StageDecorHelper.validateSpikeAnchors("LushCaveStage", adapted, blocks);
    }

    public void render(SpriteBatch batch, Texture blockTexture) {
        ReflectionTileSheets.ensureLoaded();

        // 1. Render deep magma glow at the bottom of R9 Abyssal Chasm Plunge
        float magmaPulse = 0.85f + 0.15f * MathUtils.sin(waterTime * 2.4f);
        batch.setColor(lavaGlowColor.r, lavaGlowColor.g, lavaGlowColor.b, 0.90f * magmaPulse);
        batch.draw(blockTexture, CHASM_MIN_X, CHASM_BOTTOM_Y, LAVA_SHAFT_WIDTH, 5.5f);
        batch.setColor(1.0f, 0.62f, 0.18f, 0.42f * magmaPulse);
        batch.draw(blockTexture, CHASM_MIN_X + 0.4f, CHASM_BOTTOM_Y + 5.5f, LAVA_SHAFT_WIDTH - 0.8f, 5.5f);
        batch.setColor(0.95f, 0.32f, 0.10f, 0.16f * magmaPulse);
        batch.draw(blockTexture, CHASM_MIN_X + 0.8f, CHASM_BOTTOM_Y + 11.0f, LAVA_SHAFT_WIDTH - 1.6f, 6.0f);

        // 1b. Layered dark-emerald background foliage wall pass (BEFORE foreground terrain tiles!)
        renderBackgroundFoliage(batch);

        // 1c. Background-layer environmental storytelling props (crystal pillars, recessed crystal clusters, berry vines, crystals, bridge trims)
        renderCrystalPillars(batch);
        for (int i = 0; i < bgCrystalClusters.size(); i++) {
            StageDecorHelper.renderCrystalCluster(batch, bgCrystalClusters.get(i));
        }
        renderDecalList(batch, bgDecals);

        // 2. Render shimmering bright aqua-cyan reflective cave water pools (behind foreground terrain edges)
        renderWaterPools(batch, blockTexture);

        // 3. Render dynamic 3x3 auto-tiled Lush Caves terrain (dual-material grass + aqua-rimmed reflection rock)
        //    with spatial per-tile color grading near grass <-> reflection seams (zero per-frame allocations)
        batch.setColor(Color.WHITE);
        for (int gx = 0; gx < gridCols; gx++) {
            float wx = gridMinX + gx * TILE_UNIT;
            for (int gy = 0; gy < gridRows; gy++) {
                int packed = resolvedTiles[gx][gy];
                if (packed < 0) continue;
                float wy = gridMinY + gy * TILE_UNIT;
                int col = CelesteAutotiler.unpackCol(packed);
                int row = CelesteAutotiler.unpackRow(packed);
                boolean isGrass = (tileGrid[gx][gy] == CelesteAutotiler.GRASS);
                TextureRegion reg = isGrass
                        ? ReflectionTileSheets.grassTiles[col][row]
                        : ReflectionTileSheets.reflectionTiles[col][row];
                float blend = tileLocalBlend[gx][gy];
                if (blend > 0.001f) {
                    if (isGrass) {
                        StageDecorHelper.gradeMossTileColor(tileTintScratch, blend);
                    } else {
                        StageDecorHelper.gradeCrystalTileColor(tileTintScratch, 1.0f - blend);
                    }
                    batch.setColor(tileTintScratch);
                } else {
                    batch.setColor(Color.WHITE);
                }
                batch.draw(reg, wx, wy, TILE_UNIT, TILE_UNIT);

                if (grassOverlay[gx][gy]) {
                    batch.draw(ReflectionTileSheets.grassTopBlades, wx, wy + TILE_UNIT, TILE_UNIT, TILE_UNIT * 0.625f);
                }
            }
        }
        batch.setColor(Color.WHITE);

        // 3b. Alpha-feathered seam overlays softening grass <-> reflection contact edges
        StageDecorHelper.renderSeamOverlays(batch, seamOverlays, -1e6f, 1e6f, -1e6f, 1e6f);

        // 4. Render dynamic gates & Eastern Crystal Waterfall Seal
        if (blocks.contains(arenaLeftGate)) {
            renderTiledGate(batch, arenaLeftGate.getBounds(), Color.WHITE);
        }
        if (blocks.contains(chasmSealGate)) {
            Rectangle b = chasmSealGate.getBounds();
            float shimmer = 0.78f + 0.22f * MathUtils.sin(waterTime * 3.6f);
            renderTiledGate(batch, b, CHASM_SEAL_TINT);
            batch.setColor(0.65f, 1.0f, 0.95f, 0.35f * shimmer);
            batch.draw(blockTexture, b.x + b.width * 0.28f, b.y + 0.3f, b.width * 0.16f, b.height - 0.6f);
            batch.draw(blockTexture, b.x + b.width * 0.60f, b.y + 0.6f, b.width * 0.12f, b.height - 1.2f);
            batch.setColor(Color.WHITE);
        }

        // 5. Render foreground surface decals, darker crystal clusters, overgrowth & opaque torch mounts
        for (int i = 0; i < fgCrystalClusters.size(); i++) {
            StageDecorHelper.renderCrystalCluster(batch, fgCrystalClusters.get(i));
        }
        renderDecalList(batch, decals);
        for (int i = 0; i < overgrowthProps.size(); i++) {
            StageDecorHelper.renderOvergrowthProp(batch, overgrowthProps.get(i));
        }
        StageDecorHelper.renderTorchMounts(batch, torches, waterTime, -1e6f, 1e6f, -1e6f, 1e6f);

        // 6. Render crisp dark-crystal spikes (rotated/flipped to match anchor normal, R5 Hollows Crossing)
        renderSpikes(batch);
    }

    private void renderSpikes(SpriteBatch batch) {
        Texture spikeTex = ReflectionTileSheets.spikeSprite;
        if (spikeTex == null) return;
        batch.setColor(StageDecorHelper.SPIKE_ICY_CYAN);
        int texW = spikeTex.getWidth();
        int texH = spikeTex.getHeight();
        for (int sIdx = 0; sIdx < spikes.size(); sIdx++) {
            SpikeHazard spike = spikes.get(sIdx);
            Rectangle r = spike.visualBounds;
            switch (spike.orientation) {
                case DOWN: {
                    int count = Math.max(1, Math.round(r.width));
                    float tw = r.width / count;
                    float th = Math.max(0.75f, r.height);
                    float drawY = r.y + r.height - th;
                    for (int i = 0; i < count; i++) {
                        batch.draw(spikeTex, r.x + i * tw, drawY, tw, th, 0, 0, texW, texH, false, true);
                    }
                    break;
                }
                case LEFT: {
                    int count = Math.max(1, Math.round(r.height));
                    float th = r.height / count;
                    float tw = Math.max(0.75f, r.width);
                    for (int i = 0; i < count; i++) {
                        batch.draw(spikeTex, r.x, r.y + i * th, tw * 0.5f, th * 0.5f, th, tw,
                                1f, 1f, 90f, 0, 0, texW, texH, false, false);
                    }
                    break;
                }
                case RIGHT: {
                    int count = Math.max(1, Math.round(r.height));
                    float th = r.height / count;
                    float tw = Math.max(0.75f, r.width);
                    for (int i = 0; i < count; i++) {
                        batch.draw(spikeTex, r.x, r.y + i * th, tw * 0.5f, th * 0.5f, th, tw,
                                1f, 1f, -90f, 0, 0, texW, texH, false, false);
                    }
                    break;
                }
                case UP:
                default: {
                    int count = Math.max(1, Math.round(r.width));
                    float tw = r.width / count;
                    float th = Math.max(0.75f, r.height);
                    for (int i = 0; i < count; i++) {
                        batch.draw(spikeTex, r.x + i * tw, r.y, tw, th);
                    }
                    break;
                }
            }
        }
        batch.setColor(Color.WHITE);
    }

    private void renderBackgroundFoliage(SpriteBatch batch) {
        Texture foliage = ReflectionTileSheets.bgFoliageTile;
        if (foliage == null) return;
        for (float[] r : bgFoliageRects) {
            float x = r[0];
            float y = r[1];
            float w = r[2];
            float h = r[3];
            float light = r[4];
            batch.setColor(light * 0.88f, light * 0.96f, light * 0.90f, 0.94f);
            drawTiledWorldRect(batch, foliage, x, y, w, h, 16f);
        }
        batch.setColor(Color.WHITE);
    }

    private static void drawTiledWorldRect(
            SpriteBatch batch, Texture tex,
            float x, float y, float w, float h,
            float pixelsPerUnit
    ) {
        int texW = Math.max(1, tex.getWidth());
        int texH = Math.max(1, tex.getHeight());
        float tileW = texW / pixelsPerUnit;
        float tileH = texH / pixelsPerUnit;
        float remY = h;
        float curY = y;
        while (remY > 0.001f) {
            float dh = Math.min(tileH, remY);
            int srcH = Math.min(texH, Math.max(1, Math.round(dh * pixelsPerUnit)));
            float remX = w;
            float curX = x;
            while (remX > 0.001f) {
                float dw = Math.min(tileW, remX);
                int srcW = Math.min(texW, Math.max(1, Math.round(dw * pixelsPerUnit)));
                batch.draw(tex, curX, curY, dw, dh, 0, 0, srcW, srcH, false, false);
                curX += dw;
                remX -= dw;
            }
            curY += dh;
            remY -= dh;
        }
    }

    private void renderCrystalPillars(SpriteBatch batch) {
        Texture pillar = ReflectionTileSheets.decalCrystalPillar;
        if (pillar == null) return;
        batch.setColor(Color.WHITE);
        for (float[] p : crystalPillars) {
            float x = p[0];
            float y = p[1];
            float w = p[2];
            float totalH = p[3];
            float segH = 2.0f; // 12x32 @ 16px/u = 0.75u x 2.0u
            float curY = y;
            while (curY < y + totalH - 0.05f) {
                float drawH = Math.min(segH, (y + totalH) - curY);
                int srcH = Math.max(1, Math.round((drawH / segH) * pillar.getHeight()));
                batch.draw(pillar, x, curY, w, drawH, 0, pillar.getHeight() - srcH, pillar.getWidth(), srcH, false, false);
                curY += drawH;
            }
        }
    }

    private void renderDecalList(SpriteBatch batch, List<float[]> list) {
        batch.setColor(Color.WHITE);
        for (float[] d : list) {
            int type = (int) d[2];
            boolean flipX = d.length > 3 && d[3] > 0.5f;
            Texture tex;
            float w;
            float h;
            switch (type) {
                case 0 -> { tex = ReflectionTileSheets.decalMushroomA;         w = 0.7f;   h = 0.7f; }
                case 1 -> { tex = ReflectionTileSheets.decalCrystalA;          w = 0.7f;   h = 1.25f; }
                case 2 -> { tex = ReflectionTileSheets.decalGrassA;            w = 0.95f;  h = 0.95f; }
                case 3 -> { tex = ReflectionTileSheets.decalAlgaeA;            w = 0.95f;  h = 1.05f; }
                case 4 -> { tex = ReflectionTileSheets.decalMushroomB;         w = 0.75f;  h = 0.75f; }
                case 5 -> { tex = ReflectionTileSheets.decalCrystalB;          w = 0.8f;   h = 1.0f; }
                case 6 -> { tex = ReflectionTileSheets.decalBerryVine;         w = 1.5f;   h = 1.5f; }
                case 7 -> { tex = ReflectionTileSheets.decalRedFlowerBush;     w = 1.25f;  h = 1.0f; }
                case 8 -> { tex = ReflectionTileSheets.decalEmeraldCrystalBig; w = 1.125f; h = 1.75f; }
                case 9 -> { tex = ReflectionTileSheets.decalRoseCrystal;       w = 1.0f;   h = 1.625f; }
                case 10 -> { tex = ReflectionTileSheets.decalGrassTuft;        w = 1.0f;   h = 0.5f; }
                case 11 -> { tex = ReflectionTileSheets.decalWoodBridge;       w = 1.5f;   h = 0.5f; }
                default -> { tex = ReflectionTileSheets.decalCrystalB;         w = 0.8f;   h = 1.0f; }
            }
            if (tex == null) continue;
            batch.draw(tex, d[0], d[1], w, h, 0, 0, tex.getWidth(), tex.getHeight(), flipX, false);
        }
    }

    private void renderTiledGate(SpriteBatch batch, Rectangle b, Color tint) {
        batch.setColor(tint);
        int rows = Math.max(1, Math.round(b.height / Math.max(1.0f, b.width)));
        float segH = b.height / rows;
        for (int i = 0; i < rows; i++) {
            batch.draw(ReflectionTileSheets.gateTile, b.x, b.y + i * segH, b.width, segH);
        }
        batch.setColor(Color.WHITE);
    }

    private void renderWaterPools(SpriteBatch batch, Texture blockTexture) {
        for (WaterPool pool : waterPools) {
            // Vibrant translucent aqua-cyan reflective water body (matching Celeste Ch. 6 water!)
            batch.setColor(0.11f, 0.56f, 0.74f, 0.74f);
            batch.draw(blockTexture, pool.x, pool.y, pool.width, pool.height);

            // Brighter upper aqua water band for crystalline shallow depth
            float upperH = Math.min(pool.height * 0.55f, 0.85f);
            batch.setColor(0.26f, 0.80f, 0.92f, 0.48f);
            batch.draw(blockTexture, pool.x, pool.y + pool.height - upperH, pool.width, upperH);

            // Animated diagonal light caustics sweeping gently across the water body
            int causticCount = Math.max(3, (int) (pool.width / 2.2f));
            for (int c = 0; c < causticCount; c++) {
                float drift = (waterTime * 0.55f + c * 1.37f) % 1.0f;
                float baseCx = pool.x + ((c + drift * 0.55f) / causticCount) * (pool.width - 0.8f);
                float shimmer = 0.55f + 0.45f * MathUtils.sin(waterTime * 2.4f + c * 1.9f);
                int steps = 4;
                float sliceH = Math.max(0.12f, (pool.height - 0.16f) / steps);
                for (int s = 0; s < steps; s++) {
                    float sx = baseCx - s * 0.16f;
                    float sy = pool.y + pool.height - 0.16f - (s + 1) * sliceH;
                    if (sx < pool.x + 0.06f || sx + 0.45f > pool.x + pool.width - 0.06f || sy < pool.y + 0.04f) {
                        continue;
                    }
                    float a = (0.28f - s * 0.05f) * shimmer;
                    batch.setColor(0.72f, 0.98f, 1.0f, Math.max(0.05f, a));
                    batch.draw(blockTexture, sx, sy, 0.42f + (s % 2) * 0.14f, sliceH);
                }
            }

            // Crisp bright foam surface line with subtle aqua-white wave highlights
            float surfaceY = pool.y + pool.height - 0.14f;
            batch.setColor(0.62f, 0.96f, 1.0f, 0.88f);
            batch.draw(blockTexture, pool.x, surfaceY, pool.width, 0.14f);
            batch.setColor(0.92f, 1.0f, 1.0f, 0.94f);
            batch.draw(blockTexture, pool.x, surfaceY + 0.08f, pool.width, 0.06f);

            // Animated horizontal Reflection-style shimmer ripples
            int rippleRows = Math.max(2, (int) (pool.height * 2.2f));
            for (int r = 0; r < rippleRows; r++) {
                float ry = surfaceY - 0.24f - r * 0.34f;
                if (ry < pool.y + 0.08f) break;
                float phase = waterTime * (1.5f + r * 0.35f) + pool.x;
                int segments = Math.max(2, (int) (pool.width / 2.4f));
                for (int s = 0; s < segments; s++) {
                    float segW = 0.80f + 0.45f * MathUtils.sin(phase + s * 1.9f);
                    float rx = pool.x + ((s + 0.5f) / segments) * (pool.width - segW)
                             + MathUtils.sin(phase * 0.8f + s) * 0.35f;
                    rx = MathUtils.clamp(rx, pool.x + 0.1f, pool.x + pool.width - segW - 0.1f);
                    float alpha = (0.44f - r * 0.08f) * (0.65f + 0.35f * MathUtils.cos(phase + s * 2.1f));
                    batch.setColor(0.84f, 0.99f, 1.0f, Math.max(0.08f, alpha));
                    batch.draw(blockTexture, rx, ry, segW, 0.07f);
                }
            }
        }
        batch.setColor(Color.WHITE);
    }
}
