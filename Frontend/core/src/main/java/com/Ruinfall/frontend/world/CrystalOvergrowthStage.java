package com.Ruinfall.frontend.world;

import com.Ruinfall.frontend.objects.Interactables.Barrels;
import com.Ruinfall.frontend.objects.Interactables.DashCrystal;
import com.Ruinfall.frontend.objects.Interactables.GrapplePoint;
import com.Ruinfall.frontend.objects.Interactables.Rock;
import com.Ruinfall.frontend.objects.Interactables.Stalactite;
import com.Ruinfall.frontend.objects.hazards.SpikeHazard;
import com.Ruinfall.frontend.objects.items.ItemType;
import com.Ruinfall.frontend.systems.StalactiteFactory;
import com.Ruinfall.frontend.visuals.CelesteAutotiler;
import com.Ruinfall.frontend.visuals.CrystalOvergrowthTextures;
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
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Stage 2: Crystal Overgrowth — a 6-room Celeste-method traversal stage bridging
 * Stage 1 (Lush Mossy Caverns) into Stage 3 (Eocaecilia's Crystal Cave).
 *
 * Pure traversal & environmental puzzle showcase (ZERO lava, ZERO enemies, ZERO bosses):
 * - Zone A: Mossy Rim (R1–R2, crystalBlend 0.00 -> 0.35)
 *   R1: Mossy Sinkhole      — Open roof entry shaft + 2-DashCrystal horizontal chain & breather island
 *   R2: Vined Prism Span    — 3 chained GrapplePoints over crystal water + mid-air DashCrystal + Strawberry #1
 * - Zone B: Overgrown Geode (R3–R4, crystalBlend 0.35 -> 0.72)
 *   R3: Crystal Chimney     — Vertical grotto ascent with wall-climbs, spike pogos & CrystalStalactite tutorial
 *   R4: Geode Shatter Run   — High-momentum sprint breaking 1-HP Rock barricades & Stalactite->Barrel blasts + Strawberry #2
 * - Zone C: Deep Crystal Cavern (R5–R6, crystalBlend 0.72 -> 1.00)
 *   R5: Refraction Gauntlet — Tight crystal canyon with chained Grapple -> DashCrystal -> Stalactite Pogo + Strawberry #3
 *   R6: The Crystal Plunge  — Climactic full-kit synthesis with 2 breather pads ending in cyan-indigo plunge to Stage 3
 */
public class CrystalOvergrowthStage {

    /**
     * Collectible Celeste-style Strawberry:
     * Touched -> follows the player smoothly -> banks permanently when the player
     * touches safe ground (or resets to its home alcove on death/respawn).
     */
    public static class Strawberry {
        public static final float PICKUP_RADIUS = 1.05f;
        public static final float SIZE = 1.05f;

        private final int index;
        private final float homeX;
        private final float homeY;
        private float x;
        private float y;
        private boolean following = false;
        private boolean collected = false;
        private float bobPhase;

        public Strawberry(int index, float x, float y) {
            this.index = index;
            this.homeX = x;
            this.homeY = y;
            this.x = x;
            this.y = y;
            this.bobPhase = index * 1.9f;
        }

        public int getIndex() { return index; }
        public float getHomeX() { return homeX; }
        public float getHomeY() { return homeY; }
        public float getX() { return x; }
        public float getY() { return y; }
        public boolean isFollowing() { return following; }
        public boolean isCollected() { return collected; }

        /**
         * Starts following the player when the player touches the strawberry.
         */
        public boolean tryTouch(float playerCenterX, float playerCenterY) {
            if (collected || following) return false;
            float dx = playerCenterX - x;
            float dy = playerCenterY - y;
            if (dx * dx + dy * dy <= PICKUP_RADIUS * PICKUP_RADIUS) {
                following = true;
                return true;
            }
            return false;
        }

        /**
         * Smoothly trails behind the player while following.
         */
        public void updateFollow(float dt, float targetX, float targetY) {
            if (!following || collected) return;
            float alpha = MathUtils.clamp(dt * 8.5f, 0f, 1f);
            x += (targetX - x) * alpha;
            y += (targetY - y) * alpha;
        }

        /**
         * Banks the strawberry permanently once the player stands on safe ground.
         */
        public boolean bankIfFollowing() {
            if (!following || collected) return false;
            following = false;
            collected = true;
            return true;
        }

        /**
         * Convenience per-frame update: touches, follows behind player, and banks on safe ground.
         */
        public boolean tryCollect(float dt, float playerCenterX, float playerCenterY,
                                  boolean playerGrounded, boolean inHazard) {
            if (collected) return false;
            tryTouch(playerCenterX, playerCenterY);
            if (!following) return false;
            updateFollow(dt, playerCenterX, playerCenterY + 0.85f);
            if (playerGrounded && !inHazard) {
                return bankIfFollowing();
            }
            return false;
        }

        /**
         * Returns an unbanked following strawberry back to its alcove on room reset/death.
         */
        public void resetIfFollowing() {
            if (following && !collected) {
                following = false;
                x = homeX;
                y = homeY;
            }
        }

        public float getBobOffset(float animTime) {
            return MathUtils.sin(animTime * 3.2f + bobPhase) * 0.14f;
        }
    }

    // Core public coordinates
    public static final float START_SPAWN_X = 5.0f;
    public static final float START_SPAWN_Y = 5.5f;

    public static final float PLUNGE_MIN_X = 273.0f;
    public static final float PLUNGE_MAX_X = 281.0f;
    public static final float PLUNGE_BOTTOM_Y = -16.0f;
    public static final float STAGE3_TRIGGER_Y = -10.0f;

    private static final float TILE_UNIT = 0.5f;
    private static final float SPIKE_INSET_RATIO = 0.18f; // ~18% forgiving inset on left/right/top

    // Terrain & interactables (reusing LushCaveStage.Room / SpikeHazard / WaterPool / Waterfall)
    private final List<SolidBlock> blocks = new ArrayList<>();
    private final Set<SolidBlock> ceilingBlocks = new HashSet<>();
    private final Set<SolidBlock> grassIslandBlocks = new HashSet<>();
    private final Set<SolidBlock> bareStoneBlocks = new HashSet<>();
    private final Set<SolidBlock> altCrystalBlocks = new HashSet<>();
    private final List<LushCaveStage.SpikeHazard> spikes = new ArrayList<>();
    private final List<LushCaveStage.WaterPool> waterPools = new ArrayList<>();
    private final List<LushCaveStage.Waterfall> waterfalls = new ArrayList<>();
    private final List<GrapplePoint> grapplePoints = new ArrayList<>();
    private final List<DashCrystal> dashCrystals = new ArrayList<>();
    private final List<Stalactite> stalactites = new ArrayList<>();
    private final List<Rock> breakables = new ArrayList<>();
    private final List<Strawberry> strawberries = new ArrayList<>();
    private final List<LushCaveStage.Room> rooms = new ArrayList<>();

    // Dynamic solids: R1 invisible roof cap + R4 breakable barricade backing solids
    private SolidBlock r1RoofCapBlock;
    private boolean room1RoofSealed = false;
    private final Map<Rock, SolidBlock> barricadeSolids = new HashMap<>();
    private boolean solidsDirty = false;

    // Autotile grid (built once at load time, zero per-frame allocations)
    private float worldMinX, worldMaxX, worldMinY, worldMaxY;
    private float gridMinX, gridMinY;
    private int gridCols, gridRows;
    private byte[][] tileGrid;
    private boolean[][] altTileGrid;
    private int[][] resolvedTiles;
    private boolean[][] grassOverlay;

    // Environmental layers (all pre-built at construction time)
    // bgFoliageRects: {x, y, w, h, light}
    private final List<float[]> bgFoliageRects = new ArrayList<>();
    // bgCrystalWallRects: {x, y, w, h, light}
    private final List<float[]> bgCrystalWallRects = new ArrayList<>();
    // hangingVines: {x, topY, height, flipX}
    private final List<float[]> hangingVines = new ArrayList<>();
    // anchorChains: {centerX, anchorY, ceilingY}
    private final List<float[]> anchorChains = new ArrayList<>();
    // decals / bgDecals: {x, y, type, flipX, flipY}
    // type: 0=decalGrassTuft, 1=decalCrystalA, 2=decalCrystalB,
    //       3=decalMossWrappedCrystal, 4=decalCyanCrystalCluster, 5=decalVioletCrystalBig,
    //       6=decalDarkCrystalClusterWide, 7=decalBerryVine, 8=decalRuneTablet,
    //       9=decalBrazier (animated 0/1), 10=decalShrineStatue
    private final List<float[]> bgDecals = new ArrayList<>();
    private final List<float[]> fgDecals = new ArrayList<>();
    // Pre-computed darker crystal clusters, deeper overgrowth props, torches & seam overlays (built once at load time)
    private final List<StageDecorHelper.CrystalCluster> bgCrystalClusters = new ArrayList<>();
    private final List<StageDecorHelper.CrystalCluster> fgCrystalClusters = new ArrayList<>();
    private final List<StageDecorHelper.OvergrowthProp> overgrowthProps = new ArrayList<>();
    private final List<StageDecorHelper.TorchLight> torches = new ArrayList<>();
    private final List<StageDecorHelper.SeamOverlay> seamOverlays = new ArrayList<>();
    // prismLightShafts: {x, y, width, height, angleDeg, isLavender, phase}
    private final List<float[]> prismLightShafts = new ArrayList<>();

    // Pre-allocated scratch objects (ZERO per-frame allocations in update/render/collision)
    private final Rectangle scratchSpikeRect = new Rectangle();
    private final Color prevBatchColor = new Color();
    private final Color scratchTileColor = new Color(1f, 1f, 1f, 1f);

    private float animTime = 0f;

    public CrystalOvergrowthStage() {
        buildRooms();
        buildRoom1MossySinkhole();
        buildRoom2VinedPrismSpan();
        buildRoom3CrystalChimney();
        buildRoom4GeodeShatterRun();
        buildRoom5RefractionGauntlet();
        buildRoom6CrystalPlunge();

        buildAutotileGrid();
        buildSeamOverlays();
        buildBackgroundWalls();
        buildHangingVinesAndChains();
        buildDecals();
        buildCrystalClustersAndOvergrowth();
        buildTorches();
        buildPrismLightShafts();
        validateAllSpikes();
    }

    // ------------------------------------------------------------------ //
    //  Room Definitions (6-Room Celeste-Method Progression)
    // ------------------------------------------------------------------ //

    private void buildRooms() {
        // Zone A — Mossy Rim (crystalBlend 0.00 -> 0.35)
        rooms.add(new LushCaveStage.Room("Mossy Sinkhole",      0f,   44f,   0f,  16f,   5.0f,  5.5f));
        rooms.add(new LushCaveStage.Room("Vined Prism Span",   44f,   98f,   0f,  22f,  46.5f,  6.0f));
        // Zone B — Overgrown Geode (crystalBlend 0.35 -> 0.72)
        rooms.add(new LushCaveStage.Room("Crystal Chimney",    98f,  128f,   8f,  38f, 100.5f, 10.0f));
        rooms.add(new LushCaveStage.Room("Geode Shatter Run", 128f,  182f,  24f,  38f, 130.5f, 28.0f));
        // Zone C — Deep Crystal Cavern (crystalBlend 0.72 -> 1.00)
        rooms.add(new LushCaveStage.Room("Refraction Gauntlet", 182f, 232f, 16f,  36f, 184.5f, 28.0f));
        rooms.add(new LushCaveStage.Room("The Crystal Plunge",  232f, 284f, -16f, 36f, 234.5f, 25.0f));
    }

    // ------------------------------------------------------------------ //
    //  R1: Mossy Sinkhole (x=[0, 44], y=[0, 16], spawn=(5.0, 5.5))
    // ------------------------------------------------------------------ //

    private void buildRoom1MossySinkhole() {
        // West enclosing wall
        addBlock(0f, 0f, 2.0f, 20.0f);

        // Open 3.0u-wide roof entry shaft at x=[3.5, 6.5] clear past y=19.5
        addCeiling(2.0f, 13.5f, 1.5f, 6.5f);  // left shaft collar [2.0, 3.5]
        addCeiling(6.5f, 13.5f, 37.5f, 3.5f); // main R1 ceiling [6.5, 44.0]
        // Invisible physics-only roof cap (not added until sealRoom1RoofCap() is called)
        r1RoofCapBlock = new SolidBlock(3.5f, 13.5f, 3.0f, 1.0f, Color.WHITE);

        // West spawn bank (safe flat landing beneath entry shaft)
        addBlock(2.0f, 0f, 9.5f, 5.0f);

        // Chasm floor & reflective crystal water puddle
        addBlock(11.5f, 0f, 26.0f, 1.5f);
        waterPools.add(new LushCaveStage.WaterPool(11.5f, 1.5f, 26.0f, 1.0f));

        // Forgiving crystal spike beds on chasm floor (flanking the mid-chasm breather island)
        addSpike(12.5f, 1.5f, 8.5f, 0.75f);
        addSpike(27.0f, 1.5f, 9.5f, 0.75f);

        // Mid-chasm mossy breather island
        addGrassIsland(21.5f, 4.5f, 5.0f, 1.5f);

        // Crisp 2-DashCrystal horizontal chain across the two half-chasms
        dashCrystals.add(new DashCrystal(16.5f, 6.8f));
        dashCrystals.add(new DashCrystal(32.0f, 6.8f));

        // East landing terrace leading seamlessly into R2 (x=[37.5, 44.0], top y=5.0)
        addBlock(37.5f, 0f, 6.5f, 5.0f);
    }

    // ------------------------------------------------------------------ //
    //  R2: Vined Prism Span (x=[44, 98], y=[0, 22], spawn=(46.5, 6.0))
    // ------------------------------------------------------------------ //

    private void buildRoom2VinedPrismSpan() {
        // Ceiling across R2
        addCeiling(44.0f, 19.5f, 54.0f, 3.0f);

        // West entry ledge
        addBlock(44.0f, 0f, 6.5f, 5.0f);

        // Wide chasm floor + shimmering reflective crystal water
        addBlock(50.5f, 0f, 40.5f, 1.5f);
        waterPools.add(new LushCaveStage.WaterPool(50.5f, 1.5f, 40.5f, 1.4f));
        waterfalls.add(new LushCaveStage.Waterfall(72.5f, 1.5f, 19.5f, 1.8f, false));

        // Forgiving crystal spikes along chasm floor
        addSpike(51.5f, 1.5f, 16.0f, 0.75f);
        addSpike(73.5f, 1.5f, 16.5f, 0.75f);

        // Mid-room mossy breather ledge
        addGrassIsland(68.0f, 6.0f, 5.0f, 1.5f);

        // 3 chained GrapplePoints (anchored to ceiling via crystalAnchorChain) + mid-air DashCrystal
        addGrapple(55.5f, 13.5f, 7.5f, 19.5f);
        addGrapple(63.0f, 14.5f, 7.5f, 19.5f);
        addGrapple(79.0f, 14.5f, 7.5f, 19.5f);
        dashCrystals.add(new DashCrystal(85.5f, 11.2f));

        // Upper vined-crystal alcove off the main sightline — holds Strawberry #1
        addGrassIsland(60.5f, 16.5f, 4.5f, 1.0f);
        strawberries.add(new Strawberry(1, 62.75f, 18.2f));

        // Elevated wall-climb exit pillar into R3 (top y=9.5, opening [9.5, 19.5])
        addBlock(91.0f, 0f, 7.0f, 9.5f);
    }

    // ------------------------------------------------------------------ //
    //  R3: Crystal Chimney (x=[98, 128], y=[8, 38], spawn=(100.5, 10.0))
    // ------------------------------------------------------------------ //

    private void buildRoom3CrystalChimney() {
        // Lower floor & west/east chimney walls
        addBlock(98.0f, 0f, 30.0f, 9.5f);
        addBlock(98.0f, 19.5f, 2.0f, 19.5f);  // west upper wall above R2 entry
        addBlock(126.0f, 9.5f, 2.0f, 18.0f);  // east lower wall below R4 exit
        addCeiling(98.0f, 35.5f, 30.0f, 3.0f);

        // Decorative grotto waterfall cascading down the west-center shaft
        waterfalls.add(new LushCaveStage.Waterfall(104.0f, 9.5f, 35.5f, 2.0f, false));

        // Tier 1: Safe wall-climb column + Stamina Rest Ledge #1 (east side, y=15.0)
        addBlock(114.0f, 14.0f, 12.0f, 1.5f); // rest ledge 1 (top y=15.5)
        addSpike(115.0f, 9.5f, 9.5f, 0.75f);  // forgiving spikes on chimney floor under ledge

        // Tier 2: West wall-climb + CrystalStalactite #1 (clear jump/dash approach up to Tier 1 rest ledge)
        addBlock(100.0f, 20.5f, 7.5f, 1.5f);  // Stamina Rest Ledge #2 (top y=22.0)
        stalactites.add(StalactiteFactory.createCrystal(111.0f, 26.5f));
        addCeiling(109.5f, 27.5f, 4.0f, 1.5f); // crystal overhang holding stalactite #1

        // Tier 3: Mid-air DashCrystal + CrystalStalactite #2 teaching pogo/trigger ahead of Stage 3
        dashCrystals.add(new DashCrystal(112.5f, 24.5f));
        stalactites.add(StalactiteFactory.createCrystal(118.0f, 33.5f));
        addBareStone(116.5f, 23.0f, 3.5f, 1.5f); // crystal stepping island

        // East upper exit landing into R4 (x=[121.0, 128.0], top y=27.5)
        addBlock(121.0f, 26.0f, 7.0f, 1.5f);
    }

    // ------------------------------------------------------------------ //
    //  R4: Geode Shatter Run (x=[128, 182], y=[24, 38], spawn=(130.5, 28.0))
    // ------------------------------------------------------------------ //

    private void buildRoom4GeodeShatterRun() {
        // Continuous floor & ceiling framing the horizontal sprint
        addBlock(128.0f, 23.0f, 54.0f, 4.5f); // floor top y=27.5
        addCeiling(128.0f, 35.5f, 54.0f, 3.0f);

        // Grotto waterfall in the background
        waterfalls.add(new LushCaveStage.Waterfall(151.0f, 27.5f, 35.5f, 2.2f, false));

        // Barricade #1: 1-HP cracked Rock barricade with dynamic backing solid
        addBreakableBarricade(139.0f, 27.5f, 1.5f, 3.0f);
        addCeiling(138.5f, 30.5f, 2.5f, 5.0f); // stone arch above barricade #1

        // Mid-sprint spike dip + DashCrystal
        addSpike(144.0f, 27.5f, 5.0f, 0.75f);
        dashCrystals.add(new DashCrystal(146.5f, 30.2f));

        // Mid-room breather pad (x=[150.0, 156.0])
        // Upper breakable geode nook above breather pad — holds Strawberry #2
        addBareStone(150.5f, 31.5f, 6.0f, 1.0f);
        addBreakableBarricade(150.5f, 32.5f, 1.2f, 2.8f);
        strawberries.add(new Strawberry(2, 154.5f, 33.6f));

        // Stalactite -> Explosive Barrel blast puzzle to open the crystalline route
        stalactites.add(StalactiteFactory.createCrystal(162.0f, 33.5f));
        Barrels barrel1 = new Barrels(161.6f, 27.5f, false);
        breakables.add(barrel1);

        // Barricade #2 right beside the barrel (blasted open by barrel or slashed through)
        addBreakableBarricade(164.5f, 27.5f, 1.5f, 3.2f);
        addCeiling(164.0f, 30.7f, 2.5f, 4.8f);

        // Final sprint gap with CrystalStalactite + Barrel #2
        addSpike(168.5f, 27.5f, 4.5f, 0.75f);
        stalactites.add(StalactiteFactory.createCrystal(175.0f, 33.5f));
        Barrels barrel2 = new Barrels(174.6f, 27.5f, false);
        breakables.add(barrel2);
        addBreakableBarricade(177.2f, 27.5f, 1.5f, 3.0f);
        addCeiling(176.8f, 30.5f, 2.4f, 5.0f);
    }

    // ------------------------------------------------------------------ //
    //  R5: Refraction Gauntlet (x=[182, 232], y=[16, 36], spawn=(184.5, 28.0))
    // ------------------------------------------------------------------ //

    private void buildRoom5RefractionGauntlet() {
        // Pure Deep Crystal Cavern (zero moss — bareStone / altCrystal)
        addCeiling(182.0f, 34.5f, 50.0f, 2.5f);

        // West entry ledge (matches R4 exit at y=27.5)
        addBareStone(182.0f, 16.0f, 5.5f, 11.5f);

        // Canyon floor lined with dense forgiving crystal spikes
        addAltCrystal(187.5f, 16.0f, 38.5f, 2.0f);
        addSpike(188.0f, 18.0f, 37.5f, 0.8f);

        // Narrow crystal pillar #1
        addAltCrystal(195.0f, 18.0f, 2.5f, 7.5f); // top y=25.5
        addSpike(195.2f, 25.5f, 2.1f, 0.7f);      // pogoable crystal spike cap

        // Chained Grapple -> DashCrystal -> CrystalStalactite Pogo aerial reset #1
        addGrapple(192.0f, 30.5f, 7.2f, 34.5f);
        dashCrystals.add(new DashCrystal(201.0f, 27.0f));
        stalactites.add(StalactiteFactory.createCrystal(206.0f, 32.5f));

        // Mid-canyon narrow crystal pillar #2 (breather perch, top y=24.5)
        addBareStone(209.0f, 18.0f, 3.5f, 6.5f);

        // Sharp upper grapple detour — holds Strawberry #3
        addGrapple(212.5f, 31.0f, 7.2f, 34.5f);
        addAltCrystal(215.5f, 30.5f, 3.5f, 1.0f);
        strawberries.add(new Strawberry(3, 217.25f, 32.3f));

        // Final aerial chain: Grapple -> DashCrystal -> exit ledge
        addGrapple(219.5f, 29.0f, 7.2f, 34.5f);
        dashCrystals.add(new DashCrystal(223.5f, 25.5f));
        stalactites.add(StalactiteFactory.createCrystal(222.0f, 32.5f));

        // East exit terrace into R6 (x=[226.0, 232.0], top y=24.5)
        addBareStone(226.0f, 16.0f, 6.0f, 8.5f);
    }

    // ------------------------------------------------------------------ //
    //  R6: The Crystal Plunge (x=[232, 284], y=[-16, 36], spawn=(234.5, 25.0))
    // ------------------------------------------------------------------ //

    private void buildRoom6CrystalPlunge() {
        // Ceiling across R6
        addCeiling(232.0f, 34.5f, 52.0f, 2.5f);

        // West entry ledge (matches R5 exit at y=24.5)
        addBareStone(232.0f, 14.0f, 5.5f, 10.5f);

        // Abyss floor under the gauntlet section (left of plunge shaft)
        addAltCrystal(237.5f, 14.0f, 35.5f, 2.0f);
        addSpike(238.0f, 16.0f, 34.5f, 0.8f);

        // Segment 1: Dash -> Grapple -> Breather Pad #1
        dashCrystals.add(new DashCrystal(241.5f, 25.0f));
        addGrapple(246.5f, 29.5f, 7.5f, 34.5f);
        addBareStone(249.5f, 16.0f, 4.5f, 7.5f); // Breather Pad #1 (top y=23.5)

        // Segment 2: CrystalStalactite Pogo -> Wallbounce/Wall-climb pillar -> Breather Pad #2
        stalactites.add(StalactiteFactory.createCrystal(256.5f, 32.5f));
        dashCrystals.add(new DashCrystal(257.0f, 25.5f));
        addAltCrystal(259.5f, 22.0f, 2.0f, 8.5f); // tall crystal wallbounce/wall-climb pillar
        addGrapple(264.0f, 30.0f, 7.5f, 34.5f);

        // Calm crystal overlook (Breather Pad #2) right above the plunge shaft
        addBareStone(266.0f, -16.0f, 7.0f, 40.5f); // west wall of plunge shaft (x=[266, 273], top y=24.5)

        // Glowing cyan-indigo vertical plunge shaft: x=[273.0, 281.0], open from y=24.5 down to y=-16.0
        // East enclosing wall of plunge shaft
        addBareStone(281.0f, -16.0f, 3.0f, 52.0f);
    }

    // ------------------------------------------------------------------ //
    //  Builder Helpers
    // ------------------------------------------------------------------ //

    private SolidBlock addBlock(float x, float y, float w, float h) {
        SolidBlock b = new SolidBlock(x, y, w, h, Color.WHITE);
        blocks.add(b);
        return b;
    }

    private SolidBlock addCeiling(float x, float y, float w, float h) {
        SolidBlock b = new SolidBlock(x, y, w, h, Color.WHITE);
        blocks.add(b);
        ceilingBlocks.add(b);
        return b;
    }

    private SolidBlock addGrassIsland(float x, float y, float w, float h) {
        SolidBlock b = new SolidBlock(x, y, w, h, Color.WHITE);
        blocks.add(b);
        grassIslandBlocks.add(b);
        return b;
    }

    private SolidBlock addBareStone(float x, float y, float w, float h) {
        SolidBlock b = new SolidBlock(x, y, w, h, Color.WHITE);
        blocks.add(b);
        bareStoneBlocks.add(b);
        return b;
    }

    private SolidBlock addAltCrystal(float x, float y, float w, float h) {
        SolidBlock b = new SolidBlock(x, y, w, h, Color.WHITE);
        blocks.add(b);
        bareStoneBlocks.add(b);
        altCrystalBlocks.add(b);
        return b;
    }

    private void addSpike(float x, float y, float w, float h) {
        spikes.add(new LushCaveStage.SpikeHazard(x, y, w, h));
    }

    private void addGrapple(float x, float y, float radius, float ceilingY) {
        GrapplePoint gp = new GrapplePoint(x, y, 0.8f, 0.8f, radius);
        grapplePoints.add(gp);
        anchorChains.add(new float[]{x + 0.4f, y + 0.8f, ceilingY});
    }

    private void addBreakableBarricade(float x, float y, float w, float h) {
        Rock rock = new Rock(x, y, w, h, 1, ItemType.LIFE, new Color(0.38f, 0.72f, 0.88f, 1f));
        SolidBlock backing = new SolidBlock(x, y, w, h, Color.WHITE);
        breakables.add(rock);
        blocks.add(backing);
        barricadeSolids.put(rock, backing);
    }

    private boolean isDynamicBlock(SolidBlock block) {
        return block == r1RoofCapBlock || barricadeSolids.containsValue(block);
    }

    // ------------------------------------------------------------------ //
    //  Autotiling & Environmental Layers (Built Once at Load Time)
    // ------------------------------------------------------------------ //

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
        altTileGrid = new boolean[gridCols][gridRows];
        resolvedTiles = new int[gridCols][gridRows];
        grassOverlay = new boolean[gridCols][gridRows];
        boolean[][] allowGrassCrust = new boolean[gridCols][gridRows];

        for (int x = 0; x < gridCols; x++) {
            for (int y = 0; y < gridRows; y++) {
                tileGrid[x][y] = CelesteAutotiler.EMPTY;
                resolvedTiles[x][y] = -1;
            }
        }

        for (SolidBlock block : blocks) {
            if (isDynamicBlock(block)) continue;
            Rectangle b = block.getBounds();
            boolean isIsland = grassIslandBlocks.contains(block);
            boolean isAlt = altCrystalBlocks.contains(block);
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
                    if (isAlt) {
                        altTileGrid[gx][gy] = true;
                    }
                    if (canGrowMoss) {
                        allowGrassCrust[gx][gy] = true;
                    }
                }
            }
        }

        // Apply mossy grass crust in Zone A (R1-R2) and partial moss in Zone B (R3-R4);
        // Stagger the Zone B -> Zone C cutoff by 2-5 tiles so floors/walls/ceilings never switch on a straight column
        for (int gx = 0; gx < gridCols; gx++) {
            float wx = gridMinX + gx * TILE_UNIT;
            for (int gy = 0; gy < gridRows - 1; gy++) {
                float stagger = ((gy * 3 + (gy & 1) * 2) % 5) * TILE_UNIT;
                if (wx >= 180.5f + stagger) continue; // Zone C: pure crystal cavern, zero moss
                if (tileGrid[gx][gy] == CelesteAutotiler.REFLECTION
                        && allowGrassCrust[gx][gy]
                        && tileGrid[gx][gy + 1] == CelesteAutotiler.EMPTY) {
                    tileGrid[gx][gy] = CelesteAutotiler.GRASS;
                }
            }
        }

        for (int x = 0; x < gridCols; x++) {
            float wx = gridMinX + x * TILE_UNIT;
            for (int y = 0; y < gridRows; y++) {
                if (tileGrid[x][y] != CelesteAutotiler.EMPTY) {
                    resolvedTiles[x][y] = CelesteAutotiler.resolveTile(tileGrid, gridCols, gridRows, x, y);
                    float stagger = ((y * 3 + (y & 1) * 2) % 5) * TILE_UNIT;
                    grassOverlay[x][y] = (wx < 180.5f + stagger)
                            && CelesteAutotiler.needsGrassOverlay(tileGrid, gridCols, gridRows, x, y);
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
                byte mat = tileGrid[gx][gy];
                if (mat != CelesteAutotiler.GRASS) continue;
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

    private void buildBackgroundWalls() {
        // Zone A (R1–R2): Lush bgFoliageTile framing interlocked with subtle dark crystal backing
        bgFoliageRects.add(new float[]{2.0f, 5.0f, 8.0f, 8.5f, 0.92f});
        bgFoliageRects.add(new float[]{36.0f, 5.0f, 8.0f, 8.5f, 0.90f});
        bgFoliageRects.add(new float[]{44.0f, 5.0f, 7.5f, 14.5f, 0.88f});
        bgFoliageRects.add(new float[]{65.0f, 14.0f, 10.0f, 5.5f, 0.85f});
        bgFoliageRects.add(new float[]{89.0f, 9.5f, 9.0f, 10.0f, 0.85f});

        // Zone B (R3–R4): Layered bgCrystalWallTile behind geode shafts + receding foliage
        bgFoliageRects.add(new float[]{98.0f, 9.5f, 6.5f, 12.0f, 0.70f});
        bgCrystalWallRects.add(new float[]{100.0f, 9.5f, 26.0f, 26.0f, 0.80f});
        bgFoliageRects.add(new float[]{128.0f, 27.5f, 10.5f, 8.0f, 0.62f});
        bgCrystalWallRects.add(new float[]{136.0f, 27.5f, 46.0f, 8.0f, 0.86f});

        // Zone C (R5–R6): Full bgCrystalWallTile (zero foliage)
        bgCrystalWallRects.add(new float[]{182.0f, 18.0f, 50.0f, 16.5f, 0.92f});
        bgCrystalWallRects.add(new float[]{232.0f, 16.0f, 34.0f, 18.5f, 0.95f});
        bgCrystalWallRects.add(new float[]{273.0f, -16.0f, 8.0f, 50.5f, 1.00f});
    }

    private void buildHangingVinesAndChains() {
        // Hanging crystal vines in Zone A (R1–R2, lush) and Zone B (R3–R4, sparse)
        hangingVines.add(new float[]{8.5f, 13.5f, 2.4f, 1f});
        hangingVines.add(new float[]{10.5f, 13.5f, 3.0f, 0f});
        hangingVines.add(new float[]{18.0f, 13.5f, 2.2f, 0f});
        hangingVines.add(new float[]{23.5f, 13.5f, 3.5f, 1f});
        hangingVines.add(new float[]{31.0f, 13.5f, 2.5f, 1f});
        hangingVines.add(new float[]{38.5f, 13.5f, 2.8f, 0f});
        hangingVines.add(new float[]{48.5f, 19.5f, 4.0f, 0f});
        hangingVines.add(new float[]{53.0f, 19.5f, 2.8f, 1f});
        hangingVines.add(new float[]{62.0f, 19.5f, 2.5f, 1f});
        hangingVines.add(new float[]{72.5f, 19.5f, 4.2f, 0f});
        hangingVines.add(new float[]{83.5f, 19.5f, 3.0f, 0f});
        hangingVines.add(new float[]{89.5f, 19.5f, 3.5f, 1f});
        hangingVines.add(new float[]{102.5f, 35.5f, 4.0f, 0f});
        hangingVines.add(new float[]{133.5f, 35.5f, 2.6f, 1f});
        hangingVines.add(new float[]{155.5f, 35.5f, 2.8f, 0f});
    }

    private void addBgDecal(float x, float y, int type, boolean flipX, boolean flipY) {
        bgDecals.add(new float[]{x, y, type, flipX ? 1f : 0f, flipY ? 1f : 0f});
    }

    private void addFgDecal(float x, float y, int type, boolean flipX, boolean flipY) {
        fgDecals.add(new float[]{x, y, type, flipX ? 1f : 0f, flipY ? 1f : 0f});
    }

    private void buildDecals() {
        // Zone A (R1–R2): 60% moss / 40% dark crystals
        // Grass tufts, curled berry vines, and dense dark crystal clusters along ledge bases & ceiling overhangs
        addFgDecal(3.2f, 5.0f, 0, false, false);
        addFgDecal(7.8f, 5.0f, 0, true, false);
        addBgDecal(2.2f, 5.0f, 6, false, false);   // R1 spawn ledge base dark crystal cluster
        addBgDecal(8.8f, 5.0f, 6, true, false);
        addBgDecal(9.5f, 5.0f, 1, false, false);
        addBgDecal(13.0f, 12.1f, 6, false, true);  // R1 ceiling overhang dark crystal
        addBgDecal(27.5f, 12.1f, 6, true, true);   // R1 ceiling overhang dark crystal
        addFgDecal(22.5f, 6.0f, 0, false, false);
        addBgDecal(24.8f, 6.0f, 4, false, false);
        addBgDecal(21.8f, 3.2f, 7, false, false);  // curled berry vine under breather island
        addBgDecal(37.8f, 5.0f, 6, false, false);  // R1 east terrace base dark crystal
        addBgDecal(39.5f, 5.0f, 3, false, false);
        addFgDecal(41.5f, 5.0f, 7, true, false);

        // R2: Vined Prism Span
        addFgDecal(46.0f, 5.0f, 0, false, false);
        addBgDecal(44.5f, 5.0f, 6, false, false);
        addBgDecal(48.2f, 5.0f, 4, true, false);
        addBgDecal(46.0f, 18.1f, 6, false, true);  // R2 ceiling overhang dark crystal
        addBgDecal(59.0f, 18.1f, 7, false, false); // R2 upper berry vine near alcove
        addBgDecal(68.2f, 7.5f, 6, true, false);   // R2 breather ledge dark crystal
        addBgDecal(69.0f, 7.5f, 3, false, false);
        addBgDecal(76.0f, 18.1f, 6, true, true);   // R2 ceiling overhang dark crystal
        addBgDecal(91.2f, 9.5f, 6, false, false);  // R2 exit pillar dark crystal
        addBgDecal(93.0f, 9.5f, 4, false, false);
        addFgDecal(95.2f, 9.5f, 7, true, false);

        // Zone B (R3–R4): 40% moss / 60% dark crystals
        // Weathered rune tablets + flickering magenta braziers in breather alcoves + dark crystals
        addBgDecal(101.5f, 9.5f, 3, false, false);
        addBgDecal(105.0f, 9.5f, 6, false, false);
        addBgDecal(115.2f, 15.5f, 8, false, false); // R3 Rest Ledge #1 rune tablet
        addBgDecal(117.0f, 15.5f, 9, false, false); // R3 Rest Ledge #1 flickering brazier
        addBgDecal(118.5f, 15.5f, 3, true, false);
        addBgDecal(122.0f, 15.5f, 6, true, false);
        addBgDecal(100.8f, 22.0f, 8, true, false);  // R3 Rest Ledge #2 rune tablet
        addBgDecal(102.6f, 22.0f, 9, false, false); // R3 Rest Ledge #2 flickering brazier
        addBgDecal(104.2f, 22.0f, 4, false, false);
        addBgDecal(110.2f, 26.1f, 6, false, true);  // R3 overhang ceiling dark crystal
        addBgDecal(121.8f, 27.5f, 9, false, false); // R3 upper exit brazier
        addBgDecal(123.0f, 27.5f, 5, false, false);

        // R4: Geode Shatter Run
        addBgDecal(129.0f, 27.5f, 8, false, false); // R4 entry rune tablet
        addBgDecal(132.0f, 27.5f, 3, false, false);
        addBgDecal(134.5f, 27.5f, 6, true, false);
        addBgDecal(150.4f, 27.5f, 9, false, false); // R4 breather pad brazier
        addBgDecal(151.8f, 27.5f, 8, false, false); // R4 breather pad rune tablet
        addBgDecal(153.2f, 27.5f, 4, true, false);
        addBgDecal(154.6f, 27.5f, 9, true, false);  // R4 breather pad flanking brazier
        addBgDecal(158.0f, 34.1f, 6, false, true);  // R4 ceiling dark crystal
        addBgDecal(170.0f, 34.1f, 6, true, true);   // R4 ceiling dark crystal
        addBgDecal(179.0f, 27.5f, 5, false, false);
        addBgDecal(179.6f, 27.5f, 6, true, false);

        // Zone C (R5–R6): 20% moss / 80% dense dark crystals (packed bases, corners, ceilings)
        // R5: Refraction Gauntlet
        addBgDecal(182.2f, 27.5f, 6, false, false);
        addBgDecal(183.5f, 27.5f, 5, false, false);
        addBgDecal(185.5f, 27.5f, 4, true, false);
        addBgDecal(186.0f, 33.1f, 6, false, true);  // R5 ceiling dark crystal
        addBgDecal(194.8f, 33.1f, 6, true, true);
        addBgDecal(204.0f, 33.1f, 6, false, true);
        addBgDecal(209.0f, 24.5f, 6, false, false); // R5 mid-canyon perch
        addBgDecal(209.8f, 24.5f, 4, false, false);
        addBgDecal(211.0f, 24.5f, 5, true, false);
        addBgDecal(216.0f, 31.5f, 4, false, false); // R5 upper strawberry alcove
        addBgDecal(224.0f, 33.1f, 6, true, true);
        addBgDecal(226.2f, 24.5f, 6, false, false); // R5 east exit terrace
        addBgDecal(227.5f, 24.5f, 5, true, false);
        addBgDecal(229.6f, 24.5f, 4, false, false);

        // R6: The Crystal Plunge
        addBgDecal(232.2f, 24.5f, 6, false, false);
        addBgDecal(233.5f, 24.5f, 4, false, false);
        addBgDecal(235.2f, 24.5f, 5, true, false);
        addBgDecal(238.0f, 33.1f, 6, false, true);  // R6 ceiling dark crystals
        addBgDecal(247.5f, 33.1f, 6, true, true);
        addBgDecal(249.6f, 23.5f, 6, false, false); // R6 Breather Pad #1
        addBgDecal(250.5f, 23.5f, 5, false, false);
        addBgDecal(252.2f, 23.5f, 4, true, false);
        addBgDecal(259.0f, 33.1f, 6, false, true);
        addBgDecal(268.0f, 33.1f, 6, true, true);

        // R6 Calm Crystal Overlook (x=266..273, top y=24.5):
        // Glowing Shrine Statue + flanking magenta braziers + dense dark crystal clusters
        addBgDecal(266.0f, 24.5f, 6, false, false);
        addBgDecal(266.8f, 24.5f, 9, false, false);  // Left flanking magenta brazier
        addBgDecal(268.3f, 24.5f, 10, false, false); // Glowing Shrine Statue
        addBgDecal(270.8f, 24.5f, 9, true, false);   // Right flanking magenta brazier
        addBgDecal(271.2f, 24.5f, 4, false, false);
        addFgDecal(271.5f, 24.5f, 6, true, false);
    }

    private void buildCrystalClustersAndOvergrowth() {
        // Recessed background & foreground darker crystal clusters (4 anchor normals: floor, ceiling, left-wall, right-wall)
        // Zone A (R1-R2)
        bgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(3.0f, 5.0f, 1.35f, StageDecorHelper.AnchorNormal.FLOOR_UP, true));
        bgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(14.0f, 13.5f, 1.25f, StageDecorHelper.AnchorNormal.CEILING_DOWN, true));
        fgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(2.0f, 8.5f, 1.15f, StageDecorHelper.AnchorNormal.RIGHT_WALL, false));
        fgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(23.5f, 6.0f, 1.20f, StageDecorHelper.AnchorNormal.FLOOR_UP, false));
        fgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(40.0f, 5.0f, 1.30f, StageDecorHelper.AnchorNormal.FLOOR_UP, false));
        bgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(58.0f, 19.5f, 1.35f, StageDecorHelper.AnchorNormal.CEILING_DOWN, true));
        fgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(70.5f, 7.5f, 1.25f, StageDecorHelper.AnchorNormal.FLOOR_UP, false));
        fgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(91.0f, 5.5f, 1.15f, StageDecorHelper.AnchorNormal.LEFT_WALL, false));

        // Zone B (R3-R4)
        fgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(100.0f, 25.0f, 1.25f, StageDecorHelper.AnchorNormal.RIGHT_WALL, false));
        fgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(126.0f, 18.0f, 1.25f, StageDecorHelper.AnchorNormal.LEFT_WALL, false));
        bgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(114.0f, 35.5f, 1.40f, StageDecorHelper.AnchorNormal.CEILING_DOWN, true));
        fgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(118.0f, 24.5f, 1.15f, StageDecorHelper.AnchorNormal.FLOOR_UP, false));
        bgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(146.5f, 35.5f, 1.30f, StageDecorHelper.AnchorNormal.CEILING_DOWN, true));
        fgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(153.5f, 27.5f, 1.25f, StageDecorHelper.AnchorNormal.FLOOR_UP, false));

        // Zone C (R5-R6)
        bgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(192.0f, 34.5f, 1.45f, StageDecorHelper.AnchorNormal.CEILING_DOWN, true));
        fgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(210.5f, 24.5f, 1.30f, StageDecorHelper.AnchorNormal.FLOOR_UP, false));
        bgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(244.0f, 34.5f, 1.45f, StageDecorHelper.AnchorNormal.CEILING_DOWN, true));
        fgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(251.5f, 23.5f, 1.30f, StageDecorHelper.AnchorNormal.FLOOR_UP, false));
        fgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(273.0f, 12.0f, 1.35f, StageDecorHelper.AnchorNormal.RIGHT_WALL, false));
        fgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(281.0f, 4.0f, 1.35f, StageDecorHelper.AnchorNormal.LEFT_WALL, false));
        fgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(273.0f, -4.0f, 1.40f, StageDecorHelper.AnchorNormal.RIGHT_WALL, false));

        // Deeper overgrowth pass (pine/blue-green moss blending with dark crystals)
        Color pine = StageDecorHelper.DEEP_PINE_MOSS;
        Color shadow = StageDecorHelper.DEEP_SHADOW_MOSS;
        // R1-R2: grass tufts, hanging algae under overhangs/ceilings, mushrooms & rubble at crystal bases
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(4.2f, 5.0f, 1.0f, StageDecorHelper.OvergrowthKind.GRASS_TUFT, pine));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(9.0f, 5.0f, 0.95f, StageDecorHelper.OvergrowthKind.MUSHROOM, pine));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(22.0f, 6.0f, 1.0f, StageDecorHelper.OvergrowthKind.RUBBLE, pine));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(24.0f, 4.5f, 1.0f, StageDecorHelper.OvergrowthKind.HANGING_ALGAE, pine));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(16.0f, 13.5f, 1.05f, StageDecorHelper.OvergrowthKind.HANGING_ALGAE, pine));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(39.0f, 5.0f, 1.0f, StageDecorHelper.OvergrowthKind.GRASS_TUFT, pine));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(47.2f, 5.0f, 0.95f, StageDecorHelper.OvergrowthKind.MUSHROOM, pine));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(69.5f, 7.5f, 1.0f, StageDecorHelper.OvergrowthKind.GRASS_TUFT, pine));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(70.5f, 6.0f, 1.0f, StageDecorHelper.OvergrowthKind.HANGING_ALGAE, pine));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(92.5f, 9.5f, 1.0f, StageDecorHelper.OvergrowthKind.RUBBLE, pine));

        // R3-R4: deeper pine -> shadow moss transitions
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(102.5f, 9.5f, 0.95f, StageDecorHelper.OvergrowthKind.MUSHROOM, pine));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(116.5f, 15.5f, 1.0f, StageDecorHelper.OvergrowthKind.RUBBLE, shadow));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(111.0f, 27.5f, 1.0f, StageDecorHelper.OvergrowthKind.HANGING_ALGAE, shadow));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(131.5f, 27.5f, 0.95f, StageDecorHelper.OvergrowthKind.GRASS_TUFT, shadow));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(152.5f, 27.5f, 0.95f, StageDecorHelper.OvergrowthKind.MUSHROOM, shadow));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(160.0f, 35.5f, 1.0f, StageDecorHelper.OvergrowthKind.HANGING_ALGAE, shadow));

        // R5-R6: sparse shadow-moss mushrooms & rubble at crystal bases / landing pads
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(184.0f, 27.5f, 0.95f, StageDecorHelper.OvergrowthKind.RUBBLE, shadow));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(210.2f, 24.5f, 0.90f, StageDecorHelper.OvergrowthKind.MUSHROOM, shadow));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(228.5f, 24.5f, 0.95f, StageDecorHelper.OvergrowthKind.RUBBLE, shadow));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(251.0f, 23.5f, 0.90f, StageDecorHelper.OvergrowthKind.MUSHROOM, shadow));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(268.0f, 24.5f, 1.0f, StageDecorHelper.OvergrowthKind.RUBBLE, shadow));

        // Organic overlap dressing straddling exact moss <-> crystal biome seam coordinates
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(181.2f, 27.5f, 1.05f, StageDecorHelper.OvergrowthKind.GRASS_TUFT, shadow));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(182.0f, 27.5f, 1.0f, StageDecorHelper.OvergrowthKind.RUBBLE, shadow));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(181.5f, 35.5f, 1.05f, StageDecorHelper.OvergrowthKind.HANGING_ALGAE, shadow));
        fgCrystalClusters.add(StageDecorHelper.buildCrystalCluster(182.2f, 27.5f, 0.95f, StageDecorHelper.AnchorNormal.FLOOR_UP, false));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(91.2f, 9.5f, 1.0f, StageDecorHelper.OvergrowthKind.GRASS_TUFT, pine));
        overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(114.2f, 15.5f, 0.95f, StageDecorHelper.OvergrowthKind.RUBBLE, shadow));
    }

    private void buildTorches() {
        torches.clear();
        // R1-R2: Mossy Rim warm-to-cool transition torches
        torches.add(StageDecorHelper.buildTorchLight(4.0f, 5.0f, 0.15f));
        torches.add(StageDecorHelper.buildTorchLight(24.0f, 6.0f, 0.22f));
        torches.add(StageDecorHelper.buildTorchLight(40.5f, 5.0f, 0.28f));
        torches.add(StageDecorHelper.buildTorchLight(46.8f, 5.0f, 0.32f));
        torches.add(StageDecorHelper.buildTorchLight(70.2f, 7.5f, 0.38f));
        torches.add(StageDecorHelper.buildTorchLight(61.8f, 17.5f, 0.40f));
        torches.add(StageDecorHelper.buildTorchLight(93.8f, 9.5f, 0.45f));

        // R3-R4: Overgrown Geode arcane cyan-violet crystal braziers
        torches.add(StageDecorHelper.buildTorchLight(101.2f, 9.5f, 0.52f));
        torches.add(StageDecorHelper.buildTorchLight(117.0f, 15.5f, 0.58f));
        torches.add(StageDecorHelper.buildTorchLight(102.6f, 22.0f, 0.62f));
        torches.add(StageDecorHelper.buildTorchLight(122.2f, 27.5f, 0.66f));
        torches.add(StageDecorHelper.buildTorchLight(130.5f, 27.5f, 0.70f));
        torches.add(StageDecorHelper.buildTorchLight(151.0f, 27.5f, 0.74f));
        torches.add(StageDecorHelper.buildTorchLight(154.6f, 27.5f, 0.76f));
        torches.add(StageDecorHelper.buildTorchLight(179.5f, 27.5f, 0.82f));

        // R5-R6: Deep Crystal Cavern full arcane cyan-violet braziers
        torches.add(StageDecorHelper.buildTorchLight(184.0f, 27.5f, 0.90f));
        torches.add(StageDecorHelper.buildTorchLight(210.5f, 24.5f, 0.94f));
        torches.add(StageDecorHelper.buildTorchLight(216.5f, 31.5f, 0.96f));
        torches.add(StageDecorHelper.buildTorchLight(228.5f, 24.5f, 0.98f));
        torches.add(StageDecorHelper.buildTorchLight(234.0f, 24.5f, 1.00f));
        torches.add(StageDecorHelper.buildTorchLight(251.5f, 23.5f, 1.00f));
        torches.add(StageDecorHelper.buildTorchLight(267.2f, 24.5f, 1.00f));
        torches.add(StageDecorHelper.buildTorchLight(271.2f, 24.5f, 1.00f));
    }

    private void validateAllSpikes() {
        List<SpikeHazard> validationList = new ArrayList<>(spikes.size());
        for (int i = 0; i < spikes.size(); i++) {
            Rectangle b = spikes.get(i).bounds;
            validationList.add(new SpikeHazard(b.x, b.y, b.width, b.height, SpikeHazard.Orientation.UP));
        }
        StageDecorHelper.validateSpikeAnchors("CrystalOvergrowthStage", validationList, blocks);
    }

    private void buildPrismLightShafts() {
        // Subtle angled translucent cyan & lavender prism light shafts diagonally across R3–R4 grottos
        // {x, y, width, height, angleDeg, isLavender, phase}
        prismLightShafts.add(new float[]{103.5f, 12.0f, 2.6f, 24.0f, -22f, 0f, 0.0f});
        prismLightShafts.add(new float[]{112.0f, 15.0f, 2.2f, 21.0f, -24f, 1f, 1.4f});
        prismLightShafts.add(new float[]{120.0f, 18.0f, 2.0f, 18.0f, -20f, 0f, 2.6f});
        prismLightShafts.add(new float[]{135.0f, 27.0f, 2.4f, 11.0f, -25f, 1f, 0.8f});
        prismLightShafts.add(new float[]{150.5f, 27.0f, 2.8f, 11.0f, -22f, 0f, 2.1f});
        prismLightShafts.add(new float[]{166.0f, 27.0f, 2.2f, 11.0f, -24f, 1f, 3.5f});
    }

    // ------------------------------------------------------------------ //
    //  Public API — Rooms, Triggers, Hitboxes, Interactables, Blend
    // ------------------------------------------------------------------ //

    public List<LushCaveStage.Room> getRooms() {
        return Collections.unmodifiableList(rooms);
    }

    public LushCaveStage.Room getStartRoom() {
        return rooms.get(0);
    }

    public LushCaveStage.Room findRoomAt(float x, float y) {
        for (LushCaveStage.Room r : rooms) {
            if (r.contains(x, y)) return r;
        }
        LushCaveStage.Room nearest = rooms.get(0);
        float bestDistSq = Float.MAX_VALUE;
        for (LushCaveStage.Room r : rooms) {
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

    public float getStartSpawnX() { return START_SPAWN_X; }
    public float getStartSpawnY() { return START_SPAWN_Y; }

    public float getWorldMinX() { return worldMinX; }
    public float getWorldMaxX() { return worldMaxX; }
    public float getWorldMinY() { return worldMinY; }
    public float getWorldMaxY() { return worldMaxY; }

    public float getPlungeMinX() { return PLUNGE_MIN_X; }
    public float getPlungeMaxX() { return PLUNGE_MAX_X; }
    public float getStage3TriggerY() { return STAGE3_TRIGGER_Y; }

    /**
     * Seals the invisible physics-only Room 1 roof cap once the player lands from Stage 1.
     */
    public void sealRoom1RoofCap() {
        if (!room1RoofSealed) {
            room1RoofSealed = true;
            if (!blocks.contains(r1RoofCapBlock)) {
                blocks.add(r1RoofCapBlock);
                solidsDirty = true;
            }
        }
    }

    public boolean isRoom1RoofSealed() {
        return room1RoofSealed;
    }

    /**
     * Returns true when the player plunges deep enough in R6's crystal shaft to enter Stage 3.
     */
    public boolean isInStage3Trigger(float x, float y) {
        return x >= PLUNGE_MIN_X - 1.5f && x <= PLUNGE_MAX_X + 1.5f && y <= STAGE3_TRIGGER_Y;
    }

    /**
     * Returns a forgiving (~18% inset) spike hitbox using a pre-allocated scratch Rectangle.
     */
    public Rectangle getInsetSpikeHitbox(LushCaveStage.SpikeHazard spike) {
        Rectangle b = spike.bounds;
        float insetX = Math.min(b.width * SPIKE_INSET_RATIO, 0.25f);
        float insetTop = b.height * SPIKE_INSET_RATIO;
        scratchSpikeRect.set(
                b.x + insetX,
                b.y,
                Math.max(0.1f, b.width - insetX * 2f),
                Math.max(0.1f, b.height - insetTop)
        );
        return scratchSpikeRect;
    }

    /**
     * Zero-allocation forgiving spike overlap test against the player's core hitbox.
     */
    public boolean isPlayerHittingSpike(Rectangle playerCore) {
        if (playerCore == null) return false;
        for (int i = 0; i < spikes.size(); i++) {
            if (getInsetSpikeHitbox(spikes.get(i)).overlaps(playerCore)) {
                return true;
            }
        }
        return false;
    }

    public List<SolidBlock> getBlocks() { return Collections.unmodifiableList(blocks); }
    public List<LushCaveStage.SpikeHazard> getSpikes() { return Collections.unmodifiableList(spikes); }
    public List<DashCrystal> getDashCrystals() { return dashCrystals; }
    public List<GrapplePoint> getGrapplePoints() { return grapplePoints; }
    public List<Stalactite> getStalactites() { return stalactites; }
    public List<Rock> getBreakables() { return breakables; }
    public List<LushCaveStage.WaterPool> getWaterPools() { return Collections.unmodifiableList(waterPools); }
    public List<LushCaveStage.Waterfall> getWaterfalls() { return Collections.unmodifiableList(waterfalls); }
    public List<Strawberry> getStrawberries() { return Collections.unmodifiableList(strawberries); }
    public List<StageDecorHelper.TorchLight> getTorches() { return Collections.unmodifiableList(torches); }

    public int getCollectedStrawberryCount() {
        int count = 0;
        for (int i = 0; i < strawberries.size(); i++) {
            if (strawberries.get(i).isCollected()) count++;
        }
        return count;
    }

    public int getTotalStrawberryCount() {
        return strawberries.size();
    }

    public boolean consumeSolidsDirty() {
        boolean dirty = solidsDirty;
        solidsDirty = false;
        return dirty;
    }

    /**
     * Resets all interactables in the given room on player death/respawn,
     * restoring shattered R4 barricade backing solids and returning unbanked Strawberries.
     */
    public void resetRoomInteractables(LushCaveStage.Room room) {
        if (room == null) return;
        for (int i = 0; i < stalactites.size(); i++) {
            Stalactite s = stalactites.get(i);
            if (s.getInitialX() >= room.minX && s.getInitialX() < room.maxX) {
                s.reset();
            }
        }
        for (int i = 0; i < breakables.size(); i++) {
            Rock r = breakables.get(i);
            if (r.getInitialX() >= room.minX && r.getInitialX() < room.maxX) {
                r.reset();
                SolidBlock backing = barricadeSolids.get(r);
                if (backing != null && !blocks.contains(backing)) {
                    blocks.add(backing);
                    solidsDirty = true;
                }
            }
        }
        for (int i = 0; i < dashCrystals.size(); i++) {
            DashCrystal dc = dashCrystals.get(i);
            if (dc.getX() >= room.minX && dc.getX() < room.maxX) {
                dc.reset();
            }
        }
        for (int i = 0; i < grapplePoints.size(); i++) {
            GrapplePoint gp = grapplePoints.get(i);
            if (gp.getX() >= room.minX && gp.getX() < room.maxX) {
                gp.resetCooldown();
            }
        }
        for (int i = 0; i < strawberries.size(); i++) {
            strawberries.get(i).resetIfFollowing();
        }
    }

    /**
     * Smooth 0..1 visual blend from Mossy Rim (Zone A: 0.0 -> 0.35)
     * through Overgrown Geode (Zone B: 0.35 -> 0.72)
     * into Deep Crystal Cavern (Zone C: 0.72 -> 1.00).
     */
    public float getCrystalBlend(float camX, float camY) {
        if (camX <= 0f) return 0f;
        if (camX < 98f) {
            return 0.35f * smoothstep(camX / 98f);
        }
        if (camX < 182f) {
            return 0.35f + 0.37f * smoothstep((camX - 98f) / 84f);
        }
        if (camX < 250f) {
            return 0.72f + 0.28f * smoothstep((camX - 182f) / 68f);
        }
        return 1.0f;
    }

    private static float smoothstep(float x) {
        float t = MathUtils.clamp(x, 0f, 1f);
        return t * t * (3f - 2f * t);
    }

    // ------------------------------------------------------------------ //
    //  Update & Render (ZERO per-frame allocations!)
    // ------------------------------------------------------------------ //

    public void update(float dt) {
        if (dt <= 0f) return;
        animTime += dt;

        // Clear backing solids whenever a breakable R4 barricade shatters
        for (Map.Entry<Rock, SolidBlock> entry : barricadeSolids.entrySet()) {
            Rock rock = entry.getKey();
            SolidBlock backing = entry.getValue();
            if (!rock.isActive() && blocks.remove(backing)) {
                solidsDirty = true;
            }
        }

        for (int i = 0; i < dashCrystals.size(); i++) {
            dashCrystals.get(i).update(dt);
        }
    }

    public void render(SpriteBatch batch, Texture blockTexture) {
        ReflectionTileSheets.ensureLoaded();
        CrystalOvergrowthTextures.ensureLoaded();
        prevBatchColor.set(batch.getColor());

        // 1. Background foliage & crystal cavern walls
        renderBackgroundWalls(batch);

        // 1b. Angled translucent cyan/lavender prism light shafts in R3–R4 grottos
        renderPrismLightShafts(batch, blockTexture);

        // 1c. Tall cyan pixel waterfalls (background curtains)
        renderWaterfalls(batch, blockTexture);

        // 2. Glowing cyan-indigo plunge shaft ambiance in R6
        renderPlungeGlow(batch, blockTexture);

        // 3. Background decals, recessed crystal clusters, grapple anchor chains & hanging crystal vines
        renderDecalList(batch, bgDecals);
        for (int i = 0; i < bgCrystalClusters.size(); i++) {
            StageDecorHelper.renderCrystalCluster(batch, bgCrystalClusters.get(i));
        }
        renderAnchorChains(batch);
        renderHangingVines(batch);

        // 4. Reflective crystal water pools
        renderWaterPools(batch, blockTexture);

        // 5. Auto-tiled terrain (grassTiles / reflectionTiles / reflectionAltTiles) with spatial biome color grading
        for (int gx = 0; gx < gridCols; gx++) {
            float wx = gridMinX + gx * TILE_UNIT;
            float localBlend = MathUtils.clamp((wx - 168.0f) / 18.0f, 0f, 1f);
            for (int gy = 0; gy < gridRows; gy++) {
                int packed = resolvedTiles[gx][gy];
                if (packed < 0) continue;
                float wy = gridMinY + gy * TILE_UNIT;
                int col = CelesteAutotiler.unpackCol(packed);
                int row = CelesteAutotiler.unpackRow(packed);
                TextureRegion reg;
                if (tileGrid[gx][gy] == CelesteAutotiler.GRASS) {
                    reg = ReflectionTileSheets.grassTiles[col][row];
                    StageDecorHelper.gradeMossTileColor(scratchTileColor, localBlend);
                    batch.setColor(scratchTileColor);
                } else if (altTileGrid[gx][gy]) {
                    reg = ReflectionTileSheets.reflectionAltTiles[col][row];
                    StageDecorHelper.gradeCrystalTileColor(scratchTileColor, localBlend);
                    batch.setColor(scratchTileColor);
                } else {
                    reg = ReflectionTileSheets.reflectionTiles[col][row];
                    StageDecorHelper.gradeCrystalTileColor(scratchTileColor, localBlend);
                    batch.setColor(scratchTileColor);
                }
                batch.draw(reg, wx, wy, TILE_UNIT, TILE_UNIT);

                if (grassOverlay[gx][gy] && ReflectionTileSheets.grassTopBlades != null) {
                    batch.draw(ReflectionTileSheets.grassTopBlades, wx, wy + TILE_UNIT, TILE_UNIT, TILE_UNIT * 0.625f);
                }
            }
        }
        batch.setColor(Color.WHITE);

        // 5b. Alpha-feathered seam overlays softening grass <-> crystal contact edges
        StageDecorHelper.renderSeamOverlays(batch, seamOverlays, -1000f, 1000f, -1000f, 1000f);

        // 6. Foreground decals, dark crystal clusters, deeper overgrowth props & opaque torch mounts
        renderDecalList(batch, fgDecals);
        for (int i = 0; i < fgCrystalClusters.size(); i++) {
            StageDecorHelper.renderCrystalCluster(batch, fgCrystalClusters.get(i));
        }
        for (int i = 0; i < overgrowthProps.size(); i++) {
            StageDecorHelper.renderOvergrowthProp(batch, overgrowthProps.get(i));
        }
        StageDecorHelper.renderTorchMounts(batch, torches, animTime, -1000f, 1000f, -1000f, 1000f);

        // 7. Forgiving crystal spikes (tinted crisp dark-crystal icy cyan)
        batch.setColor(StageDecorHelper.SPIKE_ICY_CYAN);
        for (int i = 0; i < spikes.size(); i++) {
            Rectangle r = spikes.get(i).bounds;
            int count = Math.max(1, Math.round(r.width));
            float tw = r.width / count;
            float drawH = Math.max(0.75f, r.height);
            for (int s = 0; s < count; s++) {
                batch.draw(ReflectionTileSheets.spikeSprite, r.x + s * tw, r.y, tw, drawH);
            }
        }

        // 8. Collectible Strawberries (animated via CrystalOvergrowthTextures.getStrawberryFrame)
        renderStrawberries(batch);

        batch.setColor(prevBatchColor);
    }

    private void renderBackgroundWalls(SpriteBatch batch) {
        Texture foliage = ReflectionTileSheets.bgFoliageTile;
        if (foliage != null) {
            for (int i = 0; i < bgFoliageRects.size(); i++) {
                float[] r = bgFoliageRects.get(i);
                float light = r[4];
                batch.setColor(light * 0.85f, light * 0.95f, light * 0.92f, 0.94f);
                drawTiledWorldRect(batch, foliage, r[0], r[1], r[2], r[3], 16f);
            }
        }
        Texture crystalWall = CrystalOvergrowthTextures.bgCrystalWallTile;
        if (crystalWall != null) {
            for (int i = 0; i < bgCrystalWallRects.size(); i++) {
                float[] r = bgCrystalWallRects.get(i);
                float light = r[4];
                batch.setColor(light * 0.90f, light * 0.95f, light, 0.94f);
                drawTiledWorldRect(batch, crystalWall, r[0], r[1], r[2], r[3], 16f);
            }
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

    private void renderPlungeGlow(SpriteBatch batch, Texture blockTexture) {
        float pulse = 0.82f + 0.18f * MathUtils.sin(animTime * 2.6f);
        float w = PLUNGE_MAX_X - PLUNGE_MIN_X;
        batch.setColor(0.22f, 0.84f, 1.0f, 0.55f * pulse);
        batch.draw(blockTexture, PLUNGE_MIN_X, PLUNGE_BOTTOM_Y, w, 6.0f);
        batch.setColor(0.30f, 0.56f, 0.98f, 0.30f * pulse);
        batch.draw(blockTexture, PLUNGE_MIN_X + 0.4f, PLUNGE_BOTTOM_Y + 6.0f, w - 0.8f, 8.0f);
        batch.setColor(0.18f, 0.32f, 0.80f, 0.14f * pulse);
        batch.draw(blockTexture, PLUNGE_MIN_X + 0.8f, PLUNGE_BOTTOM_Y + 14.0f, w - 1.6f, 10.0f);
        batch.setColor(Color.WHITE);
    }

    private void renderAnchorChains(SpriteBatch batch) {
        Texture chain = CrystalOvergrowthTextures.crystalAnchorChain;
        if (chain == null) return;
        batch.setColor(Color.WHITE);
        float chainW = 0.5f;
        for (int i = 0; i < anchorChains.size(); i++) {
            float[] c = anchorChains.get(i);
            float cx = c[0] - chainW * 0.5f;
            float y0 = c[1];
            float y1 = c[2];
            float h = y1 - y0;
            if (h <= 0.1f) continue;
            int srcH = Math.max(1, Math.round(h * 16f));
            batch.draw(chain, cx, y0, chainW, h, 0, 0, chain.getWidth(), srcH, false, false);
        }
    }

    private void renderHangingVines(SpriteBatch batch) {
        Texture vine = CrystalOvergrowthTextures.hangingVineCrystal;
        if (vine == null) return;
        batch.setColor(Color.WHITE);
        for (int i = 0; i < hangingVines.size(); i++) {
            float[] v = hangingVines.get(i);
            float x = v[0];
            float topY = v[1];
            float h = v[2];
            boolean flipX = v[3] > 0.5f;
            float w = 1.0f;
            batch.draw(vine, x, topY - h, w, h, 0, 0, vine.getWidth(), vine.getHeight(), flipX, false);
        }
    }

    private void renderPrismLightShafts(SpriteBatch batch, Texture blockTexture) {
        if (blockTexture == null || prismLightShafts.isEmpty()) return;
        int texW = blockTexture.getWidth();
        int texH = blockTexture.getHeight();
        for (int i = 0; i < prismLightShafts.size(); i++) {
            float[] s = prismLightShafts.get(i);
            float pulse = 0.78f + 0.22f * MathUtils.sin(animTime * 1.4f + s[6]);
            boolean isLavender = s[5] > 0.5f;
            if (isLavender) {
                batch.setColor(0.66f, 0.44f, 1.0f, 0.085f * pulse);
            } else {
                batch.setColor(0.22f, 0.85f, 1.0f, 0.095f * pulse);
            }
            batch.draw(blockTexture, s[0], s[1], 0f, 0f, s[2], s[3],
                    1f, 1f, s[4], 0, 0, texW, texH, false, false);
        }
        batch.setColor(Color.WHITE);
    }

    private void renderWaterfalls(SpriteBatch batch, Texture blockTexture) {
        if (blockTexture == null || waterfalls.isEmpty()) return;
        for (int i = 0; i < waterfalls.size(); i++) {
            LushCaveStage.Waterfall wf = waterfalls.get(i);
            float h = wf.topY - wf.bottomY;
            if (h <= 0.1f) continue;

            // Crisp translucent cyan water curtain (#38d9ff)
            batch.setColor(0.220f, 0.851f, 1.0f, 0.46f);
            batch.draw(blockTexture, wf.x, wf.bottomY, wf.width, h);

            // Darker cyan edge framing (#2a8fb8) for pixel-art depth
            float edgeW = 0.125f;
            batch.setColor(0.165f, 0.561f, 0.722f, 0.42f);
            batch.draw(blockTexture, wf.x, wf.bottomY, edgeW, h);
            batch.draw(blockTexture, wf.x + wf.width - edgeW, wf.bottomY, edgeW, h);

            // Animated crisp white-cyan vertical foam streaks (#a8f9ff) scrolling downward
            int streakCols = Math.max(2, Math.round(wf.width * 2.5f));
            float colStep = (wf.width - 0.25f) / streakCols;
            float scrollSpeed = 5.5f;
            float segPeriod = 3.2f;
            batch.setColor(0.659f, 0.976f, 1.0f, 0.82f);
            for (int c = 0; c < streakCols; c++) {
                float sx = wf.x + 0.125f + c * colStep + (c % 2) * 0.0625f;
                float streakW = (c % 2 == 0) ? 0.09f : 0.0625f;
                float streakLen = (c % 2 == 0) ? 1.35f : 0.95f;
                float offset = (animTime * scrollSpeed + c * 1.15f) % segPeriod;
                for (float y = wf.topY - offset; y > wf.bottomY - streakLen; y -= segPeriod) {
                    float drawBottom = Math.max(wf.bottomY, y);
                    float drawTop = Math.min(wf.topY, y + streakLen);
                    float drawH = drawTop - drawBottom;
                    if (drawH > 0.05f) {
                        batch.draw(blockTexture, sx, drawBottom, streakW, drawH);
                    }
                }
            }

            // Crisp animated splash foam bar at waterfall base (#a8f9ff)
            float splashPulse = 0.80f + 0.20f * MathUtils.sin(animTime * 8.0f + wf.x);
            batch.setColor(0.659f, 0.976f, 1.0f, 0.85f * splashPulse);
            batch.draw(blockTexture, wf.x - 0.125f, wf.bottomY, wf.width + 0.25f, 0.16f);
        }
        batch.setColor(Color.WHITE);
    }

    private void renderDecalList(SpriteBatch batch, List<float[]> list) {
        batch.setColor(Color.WHITE);
        boolean brazierFrame0 = (((int) (animTime / 0.22f)) & 1) == 0;
        for (int i = 0; i < list.size(); i++) {
            float[] d = list.get(i);
            int type = (int) d[2];
            boolean flipX = d[3] > 0.5f;
            boolean flipY = d.length > 4 && d[4] > 0.5f;
            Texture tex;
            float w;
            float h;
            switch (type) {
                case 0 -> { tex = ReflectionTileSheets.decalGrassTuft;                  w = 1.0f;  h = 0.5f; }
                case 1 -> { tex = ReflectionTileSheets.decalCrystalA;                   w = 0.75f; h = 1.25f; }
                case 2 -> { tex = ReflectionTileSheets.decalCrystalB;                   w = 0.85f; h = 1.0f; }
                case 3 -> { tex = CrystalOvergrowthTextures.decalMossWrappedCrystal;    w = 1.25f; h = 1.6f; }
                case 4 -> { tex = CrystalOvergrowthTextures.decalCyanCrystalCluster;    w = 1.35f; h = 1.55f; }
                case 5 -> { tex = CrystalOvergrowthTextures.decalVioletCrystalBig;      w = 1.25f; h = 1.9f; }
                case 6 -> { tex = CrystalOvergrowthTextures.decalDarkCrystalClusterWide; w = 2.4f; h = 1.4f; }
                case 7 -> { tex = ReflectionTileSheets.decalBerryVine;                  w = 1.5f;  h = 1.5f; }
                case 8 -> { tex = CrystalOvergrowthTextures.decalRuneTablet;            w = 1.2f;  h = 1.75f; }
                case 9 -> {
                    tex = brazierFrame0
                            ? CrystalOvergrowthTextures.decalBrazierFrame0
                            : CrystalOvergrowthTextures.decalBrazierFrame1;
                    w = 1.0f;
                    h = 1.45f;
                }
                case 10 -> { tex = CrystalOvergrowthTextures.decalShrineStatue;         w = 2.0f;  h = 3.0f; }
                default -> { tex = ReflectionTileSheets.decalCrystalA;                  w = 0.75f; h = 1.25f; }
            }
            if (tex == null) continue;
            batch.draw(tex, d[0], d[1], w, h, 0, 0, tex.getWidth(), tex.getHeight(), flipX, flipY);
        }
    }

    private void renderWaterPools(SpriteBatch batch, Texture blockTexture) {
        for (int i = 0; i < waterPools.size(); i++) {
            LushCaveStage.WaterPool pool = waterPools.get(i);
            // Calm #2a8fb8 reflective basin
            batch.setColor(0.165f, 0.561f, 0.722f, 0.78f);
            batch.draw(blockTexture, pool.x, pool.y, pool.width, pool.height);

            // Subtle upper cyan reflection sheen
            float upperH = Math.min(pool.height * 0.45f, 0.55f);
            batch.setColor(0.220f, 0.851f, 1.0f, 0.32f);
            batch.draw(blockTexture, pool.x, pool.y + pool.height - upperH, pool.width, upperH);

            // Subtle 1-pixel horizontal sine ripples across the basin
            float pxH = 0.0625f;
            batch.setColor(0.659f, 0.976f, 1.0f, 0.34f);
            for (int r = 0; r < 3; r++) {
                float ry = pool.y + pool.height - 0.28f - r * 0.24f;
                if (ry < pool.y + 0.1f) break;
                float rippleStep = 3.2f + r * 0.8f;
                for (float rx = pool.x + 0.6f + r * 0.9f; rx < pool.x + pool.width - 1.4f; rx += rippleStep) {
                    float drift = MathUtils.sin(animTime * 1.9f + rx * 0.7f + r * 1.7f) * 0.28f;
                    float rw = 0.75f + 0.25f * MathUtils.sin(animTime * 2.4f + rx);
                    batch.draw(blockTexture, rx + drift, ry, rw, pxH);
                }
            }

            // Bright #a8f9ff surface line
            float surfaceY = pool.y + pool.height - 0.09f;
            float shimmer = 0.85f + 0.15f * MathUtils.sin(animTime * 2.6f + pool.x);
            batch.setColor(0.659f, 0.976f, 1.0f, 0.92f * shimmer);
            batch.draw(blockTexture, pool.x, surfaceY, pool.width, 0.09f);
        }
        batch.setColor(Color.WHITE);
    }

    private void renderStrawberries(SpriteBatch batch) {
        TextureRegion frame = CrystalOvergrowthTextures.getStrawberryFrame(animTime);
        if (frame == null) return;
        batch.setColor(Color.WHITE);
        for (int i = 0; i < strawberries.size(); i++) {
            Strawberry sb = strawberries.get(i);
            if (sb.isCollected()) continue;
            float drawX = sb.getX() - Strawberry.SIZE * 0.5f;
            float drawY = sb.getY() - Strawberry.SIZE * 0.5f + sb.getBobOffset(animTime);
            batch.draw(frame, drawX, drawY, Strawberry.SIZE, Strawberry.SIZE);
        }
    }
}
