package com.Ruinfall.frontend.world;

import com.Ruinfall.frontend.objects.Interactables.Barrels;
import com.Ruinfall.frontend.objects.Interactables.CrystalStalactite;
import com.Ruinfall.frontend.objects.Interactables.GrapplePoint;
import com.Ruinfall.frontend.objects.Interactables.Rock;
import com.Ruinfall.frontend.objects.Interactables.ShieldPillar;
import com.Ruinfall.frontend.objects.hazards.LavaHazard;
import com.Ruinfall.frontend.objects.hazards.SpikeHazard;
import com.Ruinfall.frontend.objects.items.ItemType;
import com.Ruinfall.frontend.systems.AssetManager;
import com.Ruinfall.frontend.systems.EntityFactory;
import com.Ruinfall.frontend.visuals.EffectManager;
import com.Ruinfall.frontend.visuals.ReflectionTileSheets;
import com.Ruinfall.frontend.visuals.StageDecorHelper;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Multi-chamber boss arena builder supporting three physically connected configurations for Eocaecilia:
 * 1) STAGE_1_CRYSTAL_CAVERN  ([-48, 48] x [0, 32]) — Wide open Crystal Cave dome with low plateaus, spike pits & 4 staggered mid platforms.
 * 2) STAGE_2_CRYSTAL_CHAMBER ([50.5, 154.5] x [0, 56]) — Tall vertical Crystal Cave flight chamber with 8 dense platform tiers (20 long walkways), 10 barrels, 10 spread-out grapples & zero tall walls.
 * 3) STAGE_3_VOLCANIC_SANCTUM ([54.5, 150.5] x [-36.5, -2.5]) — Symmetrical Volcanic Core sanctum with insta-kill LavaHazard chasms, bridge islands & 4 ShieldPillars.
 */
public class BoxRoom {
    public enum ArenaLayout {
        STAGE_1_CRYSTAL_CAVERN,
        STAGE_2_CRYSTAL_CHAMBER,
        STAGE_3_VOLCANIC_SANCTUM;

        public static ArenaLayout forBossStage(int stageNumber) {
            if (stageNumber == 2) return STAGE_2_CRYSTAL_CHAMBER;
            if (stageNumber >= 3) return STAGE_3_VOLCANIC_SANCTUM;
            return STAGE_1_CRYSTAL_CAVERN;
        }
    }

    public static final float ARENA_MIN_X = -48.0f;
    public static final float ARENA_MIN_Y = 0.0f;
    public static final float ARENA_WIDTH = 96.0f;
    public static final float ARENA_HEIGHT = 32.0f;
    public static final float WALL_THICKNESS = 2.5f;
    public static final float BREACH_ALCOVE_DEPTH = 10.0f;

    public static final float STAGE2_MIN_X = 50.5f;
    public static final float STAGE2_MIN_Y = 0.0f;
    public static final float STAGE2_WIDTH = 104.0f;
    public static final float STAGE2_HEIGHT = 56.0f;
    public static final float STAGE2_CENTER_X = STAGE2_MIN_X + STAGE2_WIDTH * 0.5f; // 102.5f

    public static final float STAGE3_WIDTH = 96.0f;
    public static final float STAGE3_HEIGHT = 34.0f;
    public static final float STAGE3_MIN_X = STAGE2_CENTER_X - STAGE3_WIDTH * 0.5f; // 54.5f
    public static final float STAGE3_MAX_Y = -WALL_THICKNESS;                      // -2.5f
    public static final float STAGE3_MIN_Y = STAGE3_MAX_Y - STAGE3_HEIGHT;         // -36.5f
    public static final float STAGE3_CENTER_X = STAGE2_CENTER_X;                   // 102.5f

    public static final float WALL_BREACH_MIN_Y = 3.5f;
    public static final float WALL_BREACH_MAX_Y = 20.5f;
    public static final float FLOOR_SHAFT_HALF_W = 8.0f;
    public static final float MAX_INTERIOR_BLOCK_HEIGHT = 2.6f;

    public static final float PLAYER_SPAWN_X = 0.0f;
    public static final float PLAYER_SPAWN_Y = 1.55f;

    public static final float MIN_UPPER_PLATFORM_Y = 11.5f;
    public static final float MIN_HIGH_PLATFORM_Y = 4.6f;

    private static final float PLATFORM_HEIGHT = 0.5f;

    private static final Color BASE_FLOOR_COLOR = new Color(0.20f, 0.26f, 0.38f, 1.0f);
    private static final Color PLATEAU_COLOR = new Color(0.29f, 0.38f, 0.53f, 1.0f);
    private static final Color WALL_COLOR = new Color(0.17f, 0.22f, 0.33f, 1.0f);
    private static final Color PLATFORM_COLOR = new Color(0.42f, 0.56f, 0.74f, 1.0f);
    private static final Color BREAKAWAY_STONE_COLOR = new Color(0.36f, 0.46f, 0.64f, 1.0f);

    private static final Color LAVA_WALL_COLOR = new Color(0.16f, 0.07f, 0.08f, 1.0f);
    private static final Color LAVA_STONE_COLOR = new Color(0.26f, 0.11f, 0.10f, 1.0f);
    private static final Color LAVA_PLATFORM_COLOR = new Color(0.56f, 0.22f, 0.14f, 1.0f);

    private static final Color JAGGED_WALL_COLOR = new Color(0.26f, 0.19f, 0.28f, 1.0f);
    private static final Color ALCOVE_STONE_COLOR = new Color(0.19f, 0.14f, 0.22f, 1.0f);

    public static final float TILE_WORLD_SIZE = 0.5f;
    public static final float ITEM_SURFACE_CLEARANCE = 0.28f;
    public static final float ITEM_SPIKE_MARGIN_X = 1.05f;
    public static final float ITEM_SPIKE_MARGIN_Y = 0.85f;
    public static final float ITEM_LAVA_MARGIN_Y = 1.25f;
    private static final Color CRYSTAL_TILE_TINT = new Color(0.94f, 0.96f, 1.0f, 1.0f);
    private static final Color CRYSTAL_PLATFORM_TINT = new Color(1.0f, 1.0f, 1.0f, 1.0f);
    private static final Color CRYSTAL_BREAKAWAY_TINT = new Color(0.84f, 0.94f, 1.0f, 1.0f);
    private static final Color VOLCANIC_TILE_TINT = new Color(0.86f, 0.56f, 0.54f, 1.0f);
    private static final Color VOLCANIC_PLATFORM_TINT = new Color(1.0f, 0.72f, 0.64f, 1.0f);

    private final List<SolidBlock> blocks = new ArrayList<>();
    private final List<SolidBlock> floorPlateaus = new ArrayList<>();
    private final List<SolidBlock> climbPillars = new ArrayList<>();
    private final List<Rectangle> spikePitRects = new ArrayList<>();
    private final List<OneWayPlatform> platforms = new ArrayList<>();
    private final List<SolidBlock> breakawayBarrierTiles = new ArrayList<>();
    private final List<StageDecorHelper.CrystalCluster> crystalClusters = new ArrayList<>();
    private final List<StageDecorHelper.OvergrowthProp> overgrowthProps = new ArrayList<>();
    private final List<StageDecorHelper.TorchLight> torches = new ArrayList<>();
    private float decorAnimTime = 0f;
    private final Rectangle cachedArenaBounds = new Rectangle();
    private final Rectangle cachedOuterBounds = new Rectangle();
    private final Rectangle cachedOverlapProbe = new Rectangle();
    private final Rectangle transitionSourceArenaBounds = new Rectangle();
    private final Rectangle transitionDestArenaBounds = new Rectangle();
    private final Rectangle cachedTransitionUnionOuter = new Rectangle();
    private final Rectangle cachedTransitionUnionArena = new Rectangle();
    private final Color prevBatchColor = new Color();

    private ArenaLayout currentLayout = ArenaLayout.STAGE_1_CRYSTAL_CAVERN;
    private float activeArenaMinX = ARENA_MIN_X;
    private float activeArenaMinY = ARENA_MIN_Y;
    private float activeArenaWidth = ARENA_WIDTH;
    private float activeArenaHeight = ARENA_HEIGHT;
    private float playerSpawnX = PLAYER_SPAWN_X;
    private float playerSpawnY = PLAYER_SPAWN_Y;

    private SolidBlock leftWallBlock;
    private SolidBlock rightWallBlock;
    private boolean wallBreached = false;
    private int breachedWallSide = 0;
    private float breachedWallY = 12.0f;
    private boolean volcanicTheme = false;
    private long layoutSeed;

    private boolean transitionOpen = false;
    private ArenaLayout transitionFromLayout = ArenaLayout.STAGE_1_CRYSTAL_CAVERN;
    private ArenaLayout transitionToLayout = ArenaLayout.STAGE_1_CRYSTAL_CAVERN;
    private int volcanicBlocksStartIndex = Integer.MAX_VALUE;
    private int shatteredBarrierTileCount = 0;

    public BoxRoom() {
        this(new Random().nextLong());
    }

    public BoxRoom(long seed) {
        loadLayout(ArenaLayout.STAGE_1_CRYSTAL_CAVERN, seed);
    }

    public static void getChamberArenaBounds(ArenaLayout layout, Rectangle out) {
        if (out == null) return;
        ArenaLayout resolved = layout != null ? layout : ArenaLayout.STAGE_1_CRYSTAL_CAVERN;
        switch (resolved) {
            case STAGE_2_CRYSTAL_CHAMBER:
                out.set(STAGE2_MIN_X, STAGE2_MIN_Y, STAGE2_WIDTH, STAGE2_HEIGHT);
                break;
            case STAGE_3_VOLCANIC_SANCTUM:
                out.set(STAGE3_MIN_X, STAGE3_MIN_Y, STAGE3_WIDTH, STAGE3_HEIGHT);
                break;
            case STAGE_1_CRYSTAL_CAVERN:
            default:
                out.set(ARENA_MIN_X, ARENA_MIN_Y, ARENA_WIDTH, ARENA_HEIGHT);
                break;
        }
    }

    public static void getChamberReleasePoint(ArenaLayout layout, Vector2 out) {
        if (out == null) return;
        ArenaLayout resolved = layout != null ? layout : ArenaLayout.STAGE_1_CRYSTAL_CAVERN;
        switch (resolved) {
            case STAGE_2_CRYSTAL_CHAMBER:
                out.set(STAGE2_CENTER_X, 8.5f);
                break;
            case STAGE_3_VOLCANIC_SANCTUM:
                // Safe left bridge island ([54.5, 77.5], top at -34.7f) away from central column & lava pits
                out.set(STAGE3_CENTER_X - 32.0f, STAGE3_MIN_Y + 6.5f);
                break;
            case STAGE_1_CRYSTAL_CAVERN:
            default:
                out.set(PLAYER_SPAWN_X, 5.0f);
                break;
        }
    }

    public final void regenerateLayout() {
        loadLayout(currentLayout, new Random().nextLong());
    }

    public final void regenerateLayout(long seed) {
        loadLayout(ArenaLayout.STAGE_1_CRYSTAL_CAVERN, seed);
    }

    public final void loadLayout(ArenaLayout layout) {
        loadLayout(layout, layoutSeed != 0L ? layoutSeed : new Random().nextLong());
    }

    public final void loadLayout(ArenaLayout layout, long seed) {
        this.currentLayout = layout != null ? layout : ArenaLayout.STAGE_1_CRYSTAL_CAVERN;
        this.layoutSeed = seed;

        clearRoomLists();
        transitionOpen = false;
        transitionFromLayout = this.currentLayout;
        transitionToLayout = this.currentLayout;
        volcanicBlocksStartIndex = Integer.MAX_VALUE;
        shatteredBarrierTileCount = 0;

        switch (this.currentLayout) {
            case STAGE_2_CRYSTAL_CHAMBER:
                buildStage2CrystalChamber(false, false);
                break;
            case STAGE_3_VOLCANIC_SANCTUM:
                buildStage3VolcanicSanctum(false);
                break;
            case STAGE_1_CRYSTAL_CAVERN:
            default:
                buildStage1CrystalCavern(seed, false);
                break;
        }
        buildChamberDecor();
    }

    private void clearRoomLists() {
        blocks.clear();
        floorPlateaus.clear();
        climbPillars.clear();
        spikePitRects.clear();
        platforms.clear();
        breakawayBarrierTiles.clear();
        crystalClusters.clear();
        overgrowthProps.clear();
        torches.clear();
        leftWallBlock = null;
        rightWallBlock = null;
        wallBreached = false;
        breachedWallSide = 0;
    }

    /**
     * Opens a physical continuous passage between the active chamber and {@code targetLayout},
     * populating breakaway {@link SolidBlock} divider tiles across the shared wall/floor barrier so
     * FakeDragon can drag the player directly through the geometry while CameraFollow tracks smoothly.
     */
    public void beginPhysicalTransition(ArenaLayout targetLayout) {
        ArenaLayout dest = targetLayout != null ? targetLayout : ArenaLayout.STAGE_2_CRYSTAL_CHAMBER;
        ArenaLayout src = (dest == ArenaLayout.STAGE_3_VOLCANIC_SANCTUM)
            ? ArenaLayout.STAGE_2_CRYSTAL_CHAMBER
            : ArenaLayout.STAGE_1_CRYSTAL_CAVERN;

        clearRoomLists();
        transitionOpen = true;
        transitionFromLayout = src;
        transitionToLayout = dest;
        shatteredBarrierTileCount = 0;
        volcanicBlocksStartIndex = Integer.MAX_VALUE;

        getChamberArenaBounds(src, transitionSourceArenaBounds);
        getChamberArenaBounds(dest, transitionDestArenaBounds);

        if (src == ArenaLayout.STAGE_1_CRYSTAL_CAVERN && dest == ArenaLayout.STAGE_2_CRYSTAL_CHAMBER) {
            buildStage1CrystalCavern(layoutSeed, true);
            buildStage2CrystalChamber(true, false);
            volcanicTheme = false;
            volcanicBlocksStartIndex = Integer.MAX_VALUE;
        } else {
            buildStage2CrystalChamber(false, true);
            volcanicBlocksStartIndex = blocks.size();
            buildStage3VolcanicSanctum(true);
            volcanicTheme = false;
        }

        // Compute seamless union outer & arena bounds across both connected chambers
        float minX = Math.min(transitionSourceArenaBounds.x, transitionDestArenaBounds.x);
        float minY = Math.min(transitionSourceArenaBounds.y, transitionDestArenaBounds.y);
        float maxX = Math.max(
            transitionSourceArenaBounds.x + transitionSourceArenaBounds.width,
            transitionDestArenaBounds.x + transitionDestArenaBounds.width
        );
        float maxY = Math.max(
            transitionSourceArenaBounds.y + transitionSourceArenaBounds.height,
            transitionDestArenaBounds.y + transitionDestArenaBounds.height
        );
        cachedTransitionUnionArena.set(minX, minY, maxX - minX, maxY - minY);
        cachedTransitionUnionOuter.set(
            minX - WALL_THICKNESS,
            minY - WALL_THICKNESS,
            (maxX - minX) + WALL_THICKNESS * 2.0f,
            (maxY - minY) + WALL_THICKNESS * 2.0f
        );
        buildChamberDecor();
    }

    /**
     * Breaks any intersecting breakaway barrier tiles within {@code radius} of {@code (cx, cy)}
     * and emits rock/crystal or molten debris bursts via {@link EffectManager}.
     */
    public int shatterBarrierTilesNear(float cx, float cy, float radius) {
        if (breakawayBarrierTiles.isEmpty()) {
            return 0;
        }
        cachedOverlapProbe.set(cx - radius, cy - radius, radius * 2.0f, radius * 2.0f);
        boolean volcanic = (transitionToLayout == ArenaLayout.STAGE_3_VOLCANIC_SANCTUM);
        int shatteredNow = 0;
        for (int i = breakawayBarrierTiles.size() - 1; i >= 0; i--) {
            SolidBlock tile = breakawayBarrierTiles.get(i);
            Rectangle tb = tile.getBounds();
            if (cachedOverlapProbe.overlaps(tb)) {
                breakawayBarrierTiles.remove(i);
                int blockIdx = blocks.indexOf(tile);
                if (blockIdx >= 0) {
                    blocks.remove(blockIdx);
                    if (volcanicBlocksStartIndex != Integer.MAX_VALUE && blockIdx < volcanicBlocksStartIndex) {
                        volcanicBlocksStartIndex--;
                    }
                }
                shatteredNow++;
                shatteredBarrierTileCount++;
                EffectManager.getInstance().onBarrierTileShatter(
                    tb.x + tb.width * 0.5f,
                    tb.y + tb.height * 0.5f,
                    volcanic
                );
            }
        }
        return shatteredNow;
    }

    /**
     * Finalizes the physical chamber carry: seals the entry passage behind the player and locks
     * active arena state strictly to the destination layout.
     */
    public void completePhysicalTransition() {
        if (!transitionOpen) {
            return;
        }
        ArenaLayout dest = transitionToLayout;
        loadLayout(dest, layoutSeed);
    }

    private void addPerimeterWalls(
        float minX,
        float minY,
        float width,
        float height,
        Color baseFloorColor,
        Color wallColor,
        boolean openLeftCorridor,
        boolean openRightCorridor,
        boolean openCenterFloorShaft,
        boolean omitTopCeiling
    ) {
        float outerMinX = minX - WALL_THICKNESS;
        float outerWidth = width + WALL_THICKNESS * 2.0f;
        float maxX = minX + width;
        float maxY = minY + height;
        float centerX = minX + width * 0.5f;

        if (openCenterFloorShaft) {
            float shaftMinX = centerX - FLOOR_SHAFT_HALF_W;
            float shaftMaxX = centerX + FLOOR_SHAFT_HALF_W;
            blocks.add(new SolidBlock(outerMinX, minY - WALL_THICKNESS, shaftMinX - outerMinX, WALL_THICKNESS, baseFloorColor));
            blocks.add(new SolidBlock(shaftMaxX, minY - WALL_THICKNESS, (maxX + WALL_THICKNESS) - shaftMaxX, WALL_THICKNESS, baseFloorColor));
        } else {
            blocks.add(new SolidBlock(outerMinX, minY - WALL_THICKNESS, outerWidth, WALL_THICKNESS, baseFloorColor));
        }

        if (!omitTopCeiling) {
            blocks.add(new SolidBlock(outerMinX, maxY, outerWidth, WALL_THICKNESS, wallColor));
        }

        if (openLeftCorridor) {
            blocks.add(new SolidBlock(outerMinX, minY, WALL_THICKNESS, WALL_BREACH_MIN_Y - minY, wallColor));
            blocks.add(new SolidBlock(outerMinX, WALL_BREACH_MAX_Y, WALL_THICKNESS, maxY - WALL_BREACH_MAX_Y, wallColor));
        } else {
            SolidBlock lw = new SolidBlock(outerMinX, minY, WALL_THICKNESS, height, wallColor);
            blocks.add(lw);
            if (!transitionOpen || leftWallBlock == null) {
                leftWallBlock = lw;
            }
        }

        if (openRightCorridor) {
            blocks.add(new SolidBlock(maxX, minY, WALL_THICKNESS, WALL_BREACH_MIN_Y - minY, wallColor));
            blocks.add(new SolidBlock(maxX, WALL_BREACH_MAX_Y, WALL_THICKNESS, maxY - WALL_BREACH_MAX_Y, wallColor));
        } else {
            SolidBlock rw = new SolidBlock(maxX, minY, WALL_THICKNESS, height, wallColor);
            blocks.add(rw);
            if (!transitionOpen || rightWallBlock == null) {
                rightWallBlock = rw;
            }
        }
    }

    private void addBreakawayWallTiles(float x, float minY, float totalWidth, float totalHeight, int cols, int rows, Color col) {
        float tw = totalWidth / Math.max(1, cols);
        float th = totalHeight / Math.max(1, rows);
        for (int c = 0; c < cols; c++) {
            for (int r = 0; r < rows; r++) {
                SolidBlock tile = new SolidBlock(
                    x + c * tw,
                    minY + r * th,
                    tw,
                    th,
                    col,
                    true
                );
                breakawayBarrierTiles.add(tile);
                blocks.add(tile);
            }
        }
    }

    private void buildStage1CrystalCavern(long seed, boolean withEastBreakawayBarrier) {
        Random rng = new Random(seed);
        this.activeArenaMinX = ARENA_MIN_X;
        this.activeArenaMinY = ARENA_MIN_Y;
        this.activeArenaWidth = ARENA_WIDTH;
        this.activeArenaHeight = ARENA_HEIGHT;
        this.playerSpawnX = PLAYER_SPAWN_X;
        this.playerSpawnY = PLAYER_SPAWN_Y;
        this.volcanicTheme = false;

        addPerimeterWalls(
            ARENA_MIN_X, ARENA_MIN_Y, ARENA_WIDTH, ARENA_HEIGHT,
            BASE_FLOOR_COLOR, WALL_COLOR,
            false, withEastBreakawayBarrier, false, false
        );

        if (withEastBreakawayBarrier) {
            addBreakawayWallTiles(
                ARENA_MIN_X + ARENA_WIDTH,
                WALL_BREACH_MIN_Y,
                WALL_THICKNESS,
                WALL_BREACH_MAX_Y - WALL_BREACH_MIN_Y,
                2, 5,
                BREAKAWAY_STONE_COLOR
            );
        }

        // Layer 1: gently stepped low-profile crystal-stone plateaus flanking 2 shallow recessed spike pits
        // (no tall interior walls — open sightlines for burrowing arcs, stalactites, and spine pogoing)
        addFloorPlateau(-48.0f, 0.0f, 13.0f, 2.2f, PLATEAU_COLOR);
        addFloorPlateau(-35.0f, 0.0f, 14.0f, 1.4f, PLATEAU_COLOR);
        spikePitRects.add(new Rectangle(-21.0f, 0.0f, 8.0f, 0.45f));
        addFloorPlateau(-13.0f, 0.0f, 26.0f, 1.5f, PLATEAU_COLOR);
        spikePitRects.add(new Rectangle(13.0f, 0.0f, 8.0f, 0.45f));
        addFloorPlateau(21.0f, 0.0f, 14.0f, 1.4f, PLATEAU_COLOR);
        addFloorPlateau(35.0f, 0.0f, 13.0f, 2.2f, PLATEAU_COLOR);

        // 4 staggered mid-height pass-through platforms beneath ceiling stalactite lanes;
        // upper cavern dome stays unobstructed for burrowing arcs and aerial pogo follow-ups
        buildStage1StaggeredPlatforms(rng);
    }

    /**
     * Layout 2 (Stage 2 — Crystal Chamber, east of Chamber 1 at [50.5, 154.5] x [0, 56]):
     * Tall vertical Crystal Cave flight chamber with zero tall interior walls, generous flat landing
     * shelves (so falling SlimeHazard puddles never coat every route), 20 long continuous walkways
     * across 8 dense vertical tiers (5.5u apart), and wide flight chutes up into the canopy.
     */
    private void buildStage2CrystalChamber(boolean openWestWallForEntry, boolean withFloorShaftBarrier) {
        if (!openWestWallForEntry) {
            this.activeArenaMinX = STAGE2_MIN_X;
            this.activeArenaMinY = STAGE2_MIN_Y;
            this.activeArenaWidth = STAGE2_WIDTH;
            this.activeArenaHeight = STAGE2_HEIGHT;
            this.playerSpawnX = STAGE2_CENTER_X;
            this.playerSpawnY = 1.85f;
            this.volcanicTheme = false;
        }

        float cx = STAGE2_CENTER_X;
        addPerimeterWalls(
            STAGE2_MIN_X, STAGE2_MIN_Y, STAGE2_WIDTH, STAGE2_HEIGHT,
            BASE_FLOOR_COLOR, WALL_COLOR,
            openWestWallForEntry, false, withFloorShaftBarrier, false
        );

        // 3 crystal-stone landing shelves separated by 2 sunken SpikeHazard pits (zero tall dividers)
        addFloorPlateau(STAGE2_MIN_X, STAGE2_MIN_Y, 22.0f, 1.8f, PLATEAU_COLOR);
        if (!withFloorShaftBarrier) {
            spikePitRects.add(new Rectangle(cx - 30.0f, STAGE2_MIN_Y, 16.0f, 0.45f));
            addFloorPlateau(cx - 14.0f, STAGE2_MIN_Y, 28.0f, 1.8f, PLATEAU_COLOR);
            spikePitRects.add(new Rectangle(cx + 14.0f, STAGE2_MIN_Y, 16.0f, 0.45f));
        } else {
            addFloorPlateau(cx - 14.0f, STAGE2_MIN_Y, 14.0f - FLOOR_SHAFT_HALF_W, 1.8f, PLATEAU_COLOR);
            addBreakawayWallTiles(
                cx - FLOOR_SHAFT_HALF_W,
                STAGE2_MIN_Y - WALL_THICKNESS,
                FLOOR_SHAFT_HALF_W * 2.0f,
                WALL_THICKNESS + 1.8f,
                4, 2,
                BREAKAWAY_STONE_COLOR
            );
            addFloorPlateau(cx + FLOOR_SHAFT_HALF_W, STAGE2_MIN_Y, 14.0f - FLOOR_SHAFT_HALF_W, 1.8f, PLATEAU_COLOR);
        }
        addFloorPlateau(STAGE2_MIN_X + STAGE2_WIDTH - 22.0f, STAGE2_MIN_Y, 22.0f, 1.8f, PLATEAU_COLOR);

        // 20 long walkable platforms across 8 dense vertical tiers (5.5u vertical spacing, zero tall walls)
        // Tier 1 (low: y = 6.5) — twin 36u walkways framing the center floor shaft/spawn lane
        addPlatform(cx - 46.0f, 6.5f, 36.0f, PLATFORM_HEIGHT, PLATFORM_COLOR);
        addPlatform(cx + 10.0f, 6.5f, 36.0f, PLATFORM_HEIGHT, PLATFORM_COLOR);

        // Tier 2 (lower: y = 12.0) — 40u center grand runway + 22u outer wings
        addPlatform(cx - 50.0f, 12.0f, 22.0f, PLATFORM_HEIGHT, PLATFORM_COLOR);
        addPlatform(cx - 20.0f, 12.0f, 40.0f, PLATFORM_HEIGHT, PLATFORM_COLOR);
        addPlatform(cx + 28.0f, 12.0f, 22.0f, PLATFORM_HEIGHT, PLATFORM_COLOR);

        // Tier 3 (lower-mid: y = 17.5) — twin 36u walkways
        addPlatform(cx - 46.0f, 17.5f, 36.0f, PLATFORM_HEIGHT, PLATFORM_COLOR);
        addPlatform(cx + 10.0f, 17.5f, 36.0f, PLATFORM_HEIGHT, PLATFORM_COLOR);

        // Tier 4 (mid: y = 23.0) — 40u center grand runway + 22u outer wings
        addPlatform(cx - 50.0f, 23.0f, 22.0f, PLATFORM_HEIGHT, PLATFORM_COLOR);
        addPlatform(cx - 20.0f, 23.0f, 40.0f, PLATFORM_HEIGHT, PLATFORM_COLOR);
        addPlatform(cx + 28.0f, 23.0f, 22.0f, PLATFORM_HEIGHT, PLATFORM_COLOR);

        // Tier 5 (mid-high: y = 28.5) — twin 36u walkways
        addPlatform(cx - 46.0f, 28.5f, 36.0f, PLATFORM_HEIGHT, PLATFORM_COLOR);
        addPlatform(cx + 10.0f, 28.5f, 36.0f, PLATFORM_HEIGHT, PLATFORM_COLOR);

        // Tier 6 (upper-mid: y = 34.0) — 40u center grand runway + 22u outer wings
        addPlatform(cx - 50.0f, 34.0f, 22.0f, PLATFORM_HEIGHT, PLATFORM_COLOR);
        addPlatform(cx - 20.0f, 34.0f, 40.0f, PLATFORM_HEIGHT, PLATFORM_COLOR);
        addPlatform(cx + 28.0f, 34.0f, 22.0f, PLATFORM_HEIGHT, PLATFORM_COLOR);

        // Tier 7 (upper: y = 39.5) — twin 36u walkways
        addPlatform(cx - 46.0f, 39.5f, 36.0f, PLATFORM_HEIGHT, PLATFORM_COLOR);
        addPlatform(cx + 10.0f, 39.5f, 36.0f, PLATFORM_HEIGHT, PLATFORM_COLOR);

        // Tier 8 (high canopy: y = 45.0) — 44u grand canopy runway + 20u outer canopy wings
        addPlatform(cx - 48.0f, 45.0f, 20.0f, PLATFORM_HEIGHT, PLATFORM_COLOR);
        addPlatform(cx - 22.0f, 45.0f, 44.0f, PLATFORM_HEIGHT, PLATFORM_COLOR);
        addPlatform(cx + 28.0f, 45.0f, 20.0f, PLATFORM_HEIGHT, PLATFORM_COLOR);
    }

    /**
     * Layout 3 (Stage 3 — Volcanic Core Sanctum, below Chamber 2 at [54.5, 150.5] x [-36.5, -2.5]):
     * Symmetrical tiered volcanic chamber with zero tall interior walls, 2 recessed insta-kill
     * LavaHazard chasms flanked by generous stone bridge islands, staggered low/mid/upper platforms,
     * and open bullet-weaving lanes around 4 accessible ShieldPillars.
     */
    private void buildStage3VolcanicSanctum(boolean omitSharedCeiling) {
        if (!omitSharedCeiling) {
            this.activeArenaMinX = STAGE3_MIN_X;
            this.activeArenaMinY = STAGE3_MIN_Y;
            this.activeArenaWidth = STAGE3_WIDTH;
            this.activeArenaHeight = STAGE3_HEIGHT;
            this.playerSpawnX = STAGE3_CENTER_X - 32.0f;
            this.playerSpawnY = STAGE3_MIN_Y + 1.85f;
            this.volcanicTheme = true;
        }

        float cx = STAGE3_CENTER_X;
        float minY = STAGE3_MIN_Y;
        addPerimeterWalls(
            STAGE3_MIN_X, STAGE3_MIN_Y, STAGE3_WIDTH, STAGE3_HEIGHT,
            LAVA_WALL_COLOR, LAVA_WALL_COLOR,
            false, false, false, omitSharedCeiling
        );

        // Generous flat stone bridge islands flanking 2 recessed insta-kill LavaHazard chasms
        addFloorPlateau(STAGE3_MIN_X, minY, 23.0f, 1.8f, LAVA_STONE_COLOR);
        if (!omitSharedCeiling) {
            spikePitRects.add(new Rectangle(cx - 25.0f, minY, 13.0f, 1.0f));
        }
        addFloorPlateau(cx - 12.0f, minY, 24.0f, 1.8f, LAVA_STONE_COLOR);
        if (!omitSharedCeiling) {
            spikePitRects.add(new Rectangle(cx + 12.0f, minY, 13.0f, 1.0f));
        }
        addFloorPlateau(cx + 25.0f, minY, 23.0f, 1.8f, LAVA_STONE_COLOR);

        // Symmetrical low, mid, and upper volcanic ledges with clean jump + air-dash spacing
        addPlatform(cx - 32.0f, minY + 5.6f, 10.0f, PLATFORM_HEIGHT, LAVA_PLATFORM_COLOR);
        addPlatform(cx + 22.0f, minY + 5.6f, 10.0f, PLATFORM_HEIGHT, LAVA_PLATFORM_COLOR);

        addPlatform(cx - 43.0f, minY + 10.8f, 8.5f, PLATFORM_HEIGHT, LAVA_PLATFORM_COLOR);
        addPlatform(cx - 20.5f, minY + 10.8f, 10.0f, PLATFORM_HEIGHT, LAVA_PLATFORM_COLOR);
        addPlatform(cx + 10.5f, minY + 10.8f, 10.0f, PLATFORM_HEIGHT, LAVA_PLATFORM_COLOR);
        addPlatform(cx + 34.5f, minY + 10.8f, 8.5f, PLATFORM_HEIGHT, LAVA_PLATFORM_COLOR);

        addPlatform(cx - 35.0f, minY + 16.4f, 12.0f, PLATFORM_HEIGHT, LAVA_PLATFORM_COLOR);
        addPlatform(cx + 23.0f, minY + 16.4f, 12.0f, PLATFORM_HEIGHT, LAVA_PLATFORM_COLOR);
    }

    private void addFloorPlateau(float x, float baseY, float width, float topHeight, Color color) {
        SolidBlock plateau = new SolidBlock(x, baseY, width, topHeight, color);
        floorPlateaus.add(plateau);
        blocks.add(plateau);
    }

    private void buildStage1StaggeredPlatforms(Random rng) {
        float outerLeftW = randomRange(rng, 7.6f, 9.2f);
        float outerLeftX = randomRange(rng, -37.0f, -23.0f - outerLeftW);
        float outerLeftY = randomRange(rng, 5.2f, 6.2f);
        addPlatform(outerLeftX, outerLeftY, outerLeftW, PLATFORM_HEIGHT, PLATFORM_COLOR);

        float innerLeftW = randomRange(rng, 7.6f, 9.2f);
        float innerLeftX = randomRange(rng, -18.5f, -7.0f - innerLeftW);
        float innerLeftY = randomRange(rng, 8.8f, 10.2f);
        addPlatform(innerLeftX, innerLeftY, innerLeftW, PLATFORM_HEIGHT, PLATFORM_COLOR);

        float innerRightW = randomRange(rng, 7.6f, 9.2f);
        float innerRightX = randomRange(rng, 7.0f, 18.5f - innerRightW);
        float innerRightY = randomRange(rng, 8.8f, 10.2f);
        addPlatform(innerRightX, innerRightY, innerRightW, PLATFORM_HEIGHT, PLATFORM_COLOR);

        float outerRightW = randomRange(rng, 7.6f, 9.2f);
        float outerRightX = randomRange(rng, 23.0f, 37.0f - outerRightW);
        float outerRightY = randomRange(rng, 5.2f, 6.2f);
        addPlatform(outerRightX, outerRightY, outerRightW, PLATFORM_HEIGHT, PLATFORM_COLOR);
    }

    private static float randomRange(Random rng, float min, float max) {
        if (max <= min) return min;
        return min + rng.nextFloat() * (max - min);
    }

    private OneWayPlatform addPlatform(float x, float y, float width, float height, Color color) {
        OneWayPlatform platform = new OneWayPlatform(x, y, width, height, color);
        platforms.add(platform);
        blocks.add(platform);
        return platform;
    }

    public List<SolidBlock> getBlocks() {
        return Collections.unmodifiableList(blocks);
    }

    public List<SolidBlock> getFloorPlateaus() {
        return Collections.unmodifiableList(floorPlateaus);
    }

    public List<SolidBlock> getClimbPillars() {
        return Collections.unmodifiableList(climbPillars);
    }

    public List<Rectangle> getSpikePitRects() {
        return Collections.unmodifiableList(spikePitRects);
    }

    public List<OneWayPlatform> getPlatforms() {
        return Collections.unmodifiableList(platforms);
    }

    public List<SolidBlock> getBreakawayBarrierTiles() {
        return Collections.unmodifiableList(breakawayBarrierTiles);
    }

    public List<StageDecorHelper.TorchLight> getTorches() {
        return Collections.unmodifiableList(torches);
    }

    public boolean isTransitionOpen() {
        return transitionOpen;
    }

    public ArenaLayout getTransitionToLayout() {
        return transitionToLayout;
    }

    public int getShatteredBarrierTileCount() {
        return shatteredBarrierTileCount;
    }

    public Rectangle getTransitionOuterBounds() {
        return new Rectangle(cachedTransitionUnionOuter);
    }

    public Rectangle getTransitionArenaBounds() {
        return cachedTransitionUnionArena;
    }

    public Rectangle getTransitionSourceArenaBounds() {
        return transitionSourceArenaBounds;
    }

    public Rectangle getTransitionDestArenaBounds() {
        return transitionDestArenaBounds;
    }

    public ArenaLayout getCurrentLayout() {
        return currentLayout;
    }

    public float getActiveArenaMinX() {
        return activeArenaMinX;
    }

    public float getActiveArenaMinY() {
        return activeArenaMinY;
    }

    public float getActiveArenaWidth() {
        return activeArenaWidth;
    }

    public float getActiveArenaHeight() {
        return activeArenaHeight;
    }

    public float getPlayerSpawnX() {
        return playerSpawnX;
    }

    public float getPlayerSpawnY() {
        return playerSpawnY;
    }

    public Rectangle getArenaBounds() {
        cachedArenaBounds.set(activeArenaMinX, activeArenaMinY, activeArenaWidth, activeArenaHeight);
        return cachedArenaBounds;
    }

    public Rectangle getOuterBounds() {
        if (transitionOpen) {
            return new Rectangle(cachedTransitionUnionOuter);
        }
        float minX = activeArenaMinX - WALL_THICKNESS;
        float maxX = activeArenaMinX + activeArenaWidth + WALL_THICKNESS;
        if (wallBreached) {
            if (breachedWallSide < 0) {
                minX -= BREACH_ALCOVE_DEPTH;
            } else if (breachedWallSide > 0) {
                maxX += BREACH_ALCOVE_DEPTH;
            }
        }
        cachedOuterBounds.set(
            minX,
            activeArenaMinY - WALL_THICKNESS,
            maxX - minX,
            activeArenaHeight + WALL_THICKNESS * 2.0f
        );
        return new Rectangle(cachedOuterBounds);
    }

    /**
     * Standalone single-chamber wall breach (preserved for wall-breach unit tests when not using
     * full multi-chamber physical carry transition).
     */
    public void breachOuterWall(int side, float impactY) {
        if (wallBreached || transitionOpen) {
            return;
        }
        int dir = (side < 0) ? -1 : 1;
        SolidBlock targetWall = (dir < 0) ? leftWallBlock : rightWallBlock;
        if (targetWall == null) {
            return;
        }
        wallBreached = true;
        breachedWallSide = dir;
        float safeY = MathUtils.clamp(impactY, activeArenaMinY + 6.5f, activeArenaMinY + activeArenaHeight - 6.5f);
        breachedWallY = safeY;

        float openingHalfH = 4.6f;
        float openMinY = Math.max(activeArenaMinY + 1.8f, safeY - openingHalfH);
        float openMaxY = Math.min(activeArenaMinY + activeArenaHeight - 2.0f, safeY + openingHalfH);

        Rectangle wallRect = new Rectangle(targetWall.getBounds());
        blocks.remove(targetWall);

        float lowerH = openMinY - wallRect.y;
        if (lowerH > 0.2f) {
            blocks.add(new SolidBlock(wallRect.x, wallRect.y, wallRect.width, lowerH, JAGGED_WALL_COLOR));
        }
        float upperH = (wallRect.y + wallRect.height) - openMaxY;
        if (upperH > 0.2f) {
            blocks.add(new SolidBlock(wallRect.x, openMaxY, wallRect.width, upperH, JAGGED_WALL_COLOR));
        }

        float alcoveStartX = (dir < 0) ? (wallRect.x - BREACH_ALCOVE_DEPTH) : (wallRect.x + wallRect.width);
        float backWallX = (dir < 0) ? (alcoveStartX - WALL_THICKNESS) : (alcoveStartX + BREACH_ALCOVE_DEPTH);
        blocks.add(new SolidBlock(alcoveStartX, Math.max(activeArenaMinY, openMinY - 0.8f), BREACH_ALCOVE_DEPTH, 1.0f, ALCOVE_STONE_COLOR));
        blocks.add(new SolidBlock(alcoveStartX, openMaxY, BREACH_ALCOVE_DEPTH, 1.5f, ALCOVE_STONE_COLOR));
        blocks.add(new SolidBlock(backWallX, activeArenaMinY, WALL_THICKNESS, activeArenaHeight, ALCOVE_STONE_COLOR));
    }

    public boolean isWallBreached() {
        return wallBreached || shatteredBarrierTileCount > 0;
    }

    public int getBreachedWallSide() {
        return breachedWallSide;
    }

    public void setVolcanicTheme(boolean volcanicTheme) {
        this.volcanicTheme = volcanicTheme;
    }

    public boolean isVolcanicTheme() {
        return volcanicTheme;
    }

    /**
     * Trimmed, deliberate GrapplePoint network tailored per ArenaLayout via EntityFactory.
     */
    public List<GrapplePoint> createGrappleNetwork() {
        List<GrapplePoint> anchors = new ArrayList<>();
        float nodeSize = 0.65f;
        float half = nodeSize * 0.5f;
        float cx = activeArenaMinX + activeArenaWidth * 0.5f;
        float minY = activeArenaMinY;

        if (currentLayout == ArenaLayout.STAGE_2_CRYSTAL_CHAMBER) {
            // 10 high-visibility aerial grapple anchors centered cleanly in vertical chutes & open air across 4 tiers
            anchors.add(EntityFactory.createGrapplePoint(cx - 24.0f - half, minY + 9.5f - half, nodeSize, nodeSize, 11.0f, true));
            anchors.add(EntityFactory.createGrapplePoint(cx + 24.0f - half, minY + 9.5f - half, nodeSize, nodeSize, 11.0f, true));

            anchors.add(EntityFactory.createGrapplePoint(cx - 38.0f - half, minY + 20.5f - half, nodeSize, nodeSize, 11.2f, true));
            anchors.add(EntityFactory.createGrapplePoint(cx - half, minY + 18.0f - half, nodeSize, nodeSize, 11.2f, true));
            anchors.add(EntityFactory.createGrapplePoint(cx + 38.0f - half, minY + 20.5f - half, nodeSize, nodeSize, 11.2f, true));

            anchors.add(EntityFactory.createGrapplePoint(cx - 24.0f - half, minY + 34.0f - half, nodeSize, nodeSize, 11.4f, true));
            anchors.add(EntityFactory.createGrapplePoint(cx + 24.0f - half, minY + 34.0f - half, nodeSize, nodeSize, 11.4f, true));

            anchors.add(EntityFactory.createGrapplePoint(cx - 38.0f - half, minY + 48.5f - half, nodeSize, nodeSize, 11.4f, true));
            anchors.add(EntityFactory.createGrapplePoint(cx - half, minY + 49.0f - half, nodeSize, nodeSize, 11.4f, true));
            anchors.add(EntityFactory.createGrapplePoint(cx + 38.0f - half, minY + 48.5f - half, nodeSize, nodeSize, 11.4f, true));
            return anchors;
        }

        if (currentLayout == ArenaLayout.STAGE_3_VOLCANIC_SANCTUM) {
            anchors.add(EntityFactory.createGrapplePoint(cx - 18.5f - half, minY + 7.2f - half, nodeSize, nodeSize, 10.2f, true));
            anchors.add(EntityFactory.createGrapplePoint(cx + 18.5f - half, minY + 7.2f - half, nodeSize, nodeSize, 10.2f, true));
            anchors.add(EntityFactory.createGrapplePoint(cx - 26.0f - half, minY + 20.5f - half, nodeSize, nodeSize, 10.5f, true));
            anchors.add(EntityFactory.createGrapplePoint(cx + 26.0f - half, minY + 20.5f - half, nodeSize, nodeSize, 10.5f, true));
            return anchors;
        }

        for (Rectangle pit : spikePitRects) {
            float px = pit.x + pit.width * 0.5f;
            float py = findOpenAirY(px, minY + 6.2f, nodeSize, minY + 4.8f, minY + 7.6f);
            anchors.add(EntityFactory.createGrapplePoint(px - half, py - half, nodeSize, nodeSize, 9.2f, true));
        }

        float[] upperFlankXs = {cx - 26.0f, cx + 26.0f};
        for (float hx : upperFlankXs) {
            float hy = findOpenAirY(hx, minY + 17.2f, nodeSize, minY + 16.0f, minY + 18.5f);
            anchors.add(EntityFactory.createGrapplePoint(hx - half, hy - half, nodeSize, nodeSize, 9.4f, false));
        }

        return anchors;
    }

    /**
     * Places 4 breakable crystal ShieldPillars via EntityFactory.
     * In Layout 3 (Volcanic Sanctum), spreads them across accessible outer/upper ledges with open weaving lanes.
     */
    public List<ShieldPillar> createShieldPillars() {
        List<ShieldPillar> pillars = new ArrayList<>();
        float pw = ShieldPillar.DEFAULT_WIDTH;
        float cx = activeArenaMinX + activeArenaWidth * 0.5f;
        float minY = activeArenaMinY;

        if (currentLayout == ArenaLayout.STAGE_3_VOLCANIC_SANCTUM) {
            float floorTop = !floorPlateaus.isEmpty()
                ? floorPlateaus.get(0).getBounds().y + floorPlateaus.get(0).getBounds().height
                : (minY + 1.8f);
            pillars.add(EntityFactory.createShieldPillar(cx - 40.0f, floorTop));
            pillars.add(EntityFactory.createShieldPillar(cx + 40.0f - pw, floorTop));
            pillars.add(EntityFactory.createShieldPillar(cx - 32.5f, minY + 16.9f));
            pillars.add(EntityFactory.createShieldPillar(cx + 32.5f - pw, minY + 16.9f));
            return pillars;
        }

        if (!floorPlateaus.isEmpty()) {
            Rectangle left = floorPlateaus.get(0).getBounds();
            pillars.add(EntityFactory.createShieldPillar(left.x + 5.0f, left.y + left.height));
            Rectangle right = floorPlateaus.get(floorPlateaus.size() - 1).getBounds();
            pillars.add(EntityFactory.createShieldPillar(right.x + right.width - 5.0f - pw, right.y + right.height));
        }

        if (platforms.size() >= 4) {
            boolean flip = (layoutSeed & 1L) == 0L;
            Rectangle leftPlat = platforms.get(flip ? 0 : 1).getBounds();
            Rectangle rightPlat = platforms.get(flip ? 3 : 2).getBounds();
            pillars.add(EntityFactory.createShieldPillar(
                flip ? leftPlat.x + 0.5f : leftPlat.x + leftPlat.width - 0.5f - pw,
                leftPlat.y + leftPlat.height
            ));
            pillars.add(EntityFactory.createShieldPillar(
                flip ? rightPlat.x + rightPlat.width - 0.5f - pw : rightPlat.x + 0.5f,
                rightPlat.y + rightPlat.height
            ));
        }
        return pillars;
    }

    /**
     * Places explosive barrels for the active ArenaLayout via EntityFactory.
     */
    public List<Barrels> createBarrels() {
        List<Barrels> barrels = new ArrayList<>();
        Random rng = new Random(layoutSeed ^ 0x9E3779B97F4A7C15L);
        float barrelW = 1.4f;
        float cx = activeArenaMinX + activeArenaWidth * 0.5f;
        float minY = activeArenaMinY;

        if (currentLayout == ArenaLayout.STAGE_2_CRYSTAL_CHAMBER) {
            float[] bxCoords = {
                cx - 28.0f, cx + 26.6f,
                cx - 0.7f,
                cx - 28.0f, cx + 26.6f,
                cx - 0.7f,
                cx - 28.0f, cx + 26.6f,
                cx - 0.7f,
                cx - 0.7f
            };
            float[] byCoords = {
                minY + 7.0f, minY + 7.0f,
                minY + 12.5f,
                minY + 18.0f, minY + 18.0f,
                minY + 23.5f,
                minY + 29.0f, minY + 29.0f,
                minY + 34.5f,
                minY + 45.5f
            };
            for (int i = 0; i < bxCoords.length; i++) {
                Barrels b = EntityFactory.createBarrel(bxCoords[i], byCoords[i], true);
                b.setRespawnDelayRange(Barrels.STAGE2_MIN_RESPAWN_DELAY, Barrels.STAGE2_MAX_RESPAWN_DELAY);
                barrels.add(b);
            }
            return barrels;
        }

        if (currentLayout == ArenaLayout.STAGE_3_VOLCANIC_SANCTUM) {
            barrels.add(EntityFactory.createBarrel(cx - 27.7f, minY + 6.1f, true));
            barrels.add(EntityFactory.createBarrel(cx + 26.3f, minY + 6.1f, true));
            barrels.add(EntityFactory.createBarrel(cx - 16.2f, minY + 11.3f, true));
            barrels.add(EntityFactory.createBarrel(cx + 14.8f, minY + 11.3f, true));
            return barrels;
        }

        if (floorPlateaus.size() >= 4) {
            int[] terraceIndices = {1, 3};
            for (int idx : terraceIndices) {
                Rectangle pb = floorPlateaus.get(idx).getBounds();
                float bx = randomRange(rng, pb.x + 2.5f, Math.max(pb.x + 2.5f, pb.x + pb.width - barrelW - 2.5f));
                barrels.add(EntityFactory.createBarrel(bx, pb.y + pb.height, true));
            }
        } else {
            for (SolidBlock plateau : floorPlateaus) {
                Rectangle pb = plateau.getBounds();
                if (pb.x <= cx && pb.x + pb.width >= cx) continue;
                float bx = randomRange(rng, pb.x + 2.5f, Math.max(pb.x + 2.5f, pb.x + pb.width - barrelW - 2.5f));
                barrels.add(EntityFactory.createBarrel(bx, pb.y + pb.height, true));
            }
        }

        if (!platforms.isEmpty()) {
            Rectangle pb = platforms.get(0).getBounds();
            float bx = pb.x + pb.width * 0.5f - barrelW * 0.5f;
            barrels.add(EntityFactory.createBarrel(bx, pb.y + pb.height, true));
        }

        return barrels;
    }

    /**
     * Places SpikeHazard strips recessed inside sunken pits across BOTH Crystal Cave layouts (Stage 1 & Stage 2).
     * Returns empty for Stage 3 Volcanic Sanctum (which uses molten LavaHazards exclusively).
     */
    public List<SpikeHazard> createSpikeHazards(List<Barrels> barrels, List<GrapplePoint> grapples) {
        List<SpikeHazard> spikes = new ArrayList<>();
        if (currentLayout == ArenaLayout.STAGE_3_VOLCANIC_SANCTUM) {
            return spikes;
        }
        for (Rectangle pit : spikePitRects) {
            float margin = 0.4f;
            float sx = pit.x + margin;
            float sw = Math.max(2.0f, pit.width - margin * 2f);
            spikes.add(EntityFactory.createSpikeHazard(sx, activeArenaMinY, sw, 0.45f, SpikeHazard.Orientation.UP));
        }
        StageDecorHelper.validateSpikeAnchors("BoxRoom:" + currentLayout.name(), spikes, blocks);
        return spikes;
    }

    /**
     * Creates insta-kill molten LavaHazards for Stage 3's Volcanic Sanctum chasms
     * (also callable for standalone lava hazard verification tests).
     */
    public List<LavaHazard> createLavaHazards() {
        List<LavaHazard> lavas = new ArrayList<>();
        float pitHeight = (currentLayout == ArenaLayout.STAGE_3_VOLCANIC_SANCTUM) ? 1.15f : 0.72f;
        for (Rectangle pit : spikePitRects) {
            float margin = 0.15f;
            float lx = pit.x + margin;
            float lw = Math.max(2.0f, pit.width - margin * 2f);
            lavas.add(EntityFactory.createLavaHazard(lx, pit.y, lw, pitHeight));
        }
        return lavas;
    }

    /**
     * Spawns interactive CrystalStalactites via EntityFactory across ceiling & upper overhangs.
     */
    public List<CrystalStalactite> createCrystalStalactites() {
        List<CrystalStalactite> crystals = new ArrayList<>();
        float cx = activeArenaMinX + activeArenaWidth * 0.5f;
        float minY = activeArenaMinY;
        float cy = minY + activeArenaHeight - 1.6f;

        if (currentLayout == ArenaLayout.STAGE_2_CRYSTAL_CHAMBER) {
            crystals.add(EntityFactory.createCrystalStalactite(cx - 28.0f, cy));
            crystals.add(EntityFactory.createCrystalStalactite(cx + 28.0f, cy));
            crystals.add(EntityFactory.createCrystalStalactite(cx - 32.0f, minY + 38.1f));
            crystals.add(EntityFactory.createCrystalStalactite(cx + 31.3f, minY + 38.1f));
            crystals.add(EntityFactory.createCrystalStalactite(cx - 18.0f, minY + 27.1f));
            crystals.add(EntityFactory.createCrystalStalactite(cx + 17.3f, minY + 27.1f));
            return crystals;
        }

        if (currentLayout == ArenaLayout.STAGE_3_VOLCANIC_SANCTUM) {
            crystals.add(EntityFactory.createCrystalStalactite(cx - 18.0f, cy));
            crystals.add(EntityFactory.createCrystalStalactite(cx + 18.0f, cy));
            crystals.add(EntityFactory.createCrystalStalactite(cx - 29.0f, minY + 14.9f));
            crystals.add(EntityFactory.createCrystalStalactite(cx + 28.3f, minY + 14.9f));
            return crystals;
        }

        crystals.add(EntityFactory.createCrystalStalactite(cx - 33.0f, cy));
        crystals.add(EntityFactory.createCrystalStalactite(cx - 13.5f, cy));
        crystals.add(EntityFactory.createCrystalStalactite(cx + 13.5f, cy));
        crystals.add(EntityFactory.createCrystalStalactite(cx + 33.0f, cy));
        return crystals;
    }

    /**
     * Spawns breakable support rocks on elevated platforms via EntityFactory.
     */
    public List<Rock> createSupportRocks() {
        List<Rock> rocks = new ArrayList<>();
        int count = 0;
        for (int i = platforms.size() - 1; i >= 0 && count < 2; i--) {
            Rectangle pb = platforms.get(i).getBounds();
            float rx = pb.x + (count == 0 ? pb.width * 0.24f : pb.width * 0.68f) - 0.6f;
            ItemType drop = (count == 0) ? ItemType.LIFE : ItemType.SHIELD;
            Rock rock = EntityFactory.createRock(rx, pb.y + pb.height, drop);
            rock.setSolids(this.blocks);
            rocks.add(rock);
            count++;
        }
        return rocks;
    }

    /**
     * Zero-allocation safe item drop resolver: rejects any spot overlapping SolidBlocks (including
     * the ±0.15u vertical item bob), SpikeHazards (with safety margin), or LavaHazards, and snaps
     * invalid positions horizontally/outward to the nearest clear, spike-free, lava-free surface.
     */
    public Vector2 findSafeItemSpawn(
        float desiredX,
        float desiredY,
        float itemW,
        float itemH,
        List<SpikeHazard> spikes,
        List<LavaHazard> lavas,
        Vector2 outPos
    ) {
        if (outPos == null) return null;
        float w = Math.max(0.2f, itemW);
        float h = Math.max(0.2f, itemH);
        Rectangle arena = transitionOpen ? cachedTransitionUnionArena : getArenaBounds();

        if (isSafeItemCandidate(desiredX, desiredY, w, h, arena, spikes, lavas)) {
            return outPos.set(desiredX, desiredY);
        }

        boolean bestFound = false;
        float bestDistSq = Float.MAX_VALUE;
        float bestX = playerSpawnX;
        float bestY = playerSpawnY + ITEM_SURFACE_CLEARANCE;

        for (int i = 0, n = blocks.size(); i < n; i++) {
            SolidBlock sb = blocks.get(i);
            if (sb == null || sb.isBreakable()) continue;
            Rectangle r = sb.getBounds();
            if (r.width < w + 0.30f) continue;

            float surfaceY = r.y + r.height;
            if (surfaceY < arena.y - 0.05f || surfaceY > arena.y + arena.height - h - 0.60f) {
                continue;
            }
            float candY = surfaceY + ITEM_SURFACE_CLEARANCE;
            float edgeMargin = (r.width >= w + 0.70f) ? 0.35f : 0.15f;
            float minX = r.x + edgeMargin;
            float maxX = r.x + r.width - w - edgeMargin;
            if (maxX < minX) continue;

            float baseX = MathUtils.clamp(desiredX, minX, maxX);
            if (isSafeItemCandidate(baseX, candY, w, h, arena, spikes, lavas)) {
                float dx = baseX - desiredX;
                float dy = candY - desiredY;
                float distSq = dx * dx + dy * dy;
                if (!bestFound || distSq < bestDistSq) {
                    bestFound = true;
                    bestDistSq = distSq;
                    bestX = baseX;
                    bestY = candY;
                }
                continue;
            }

            for (float step = 0.5f; step <= r.width; step += 0.5f) {
                float rightX = Math.min(maxX, baseX + step);
                float leftX = Math.max(minX, baseX - step);
                boolean hitOnStep = false;

                if (isSafeItemCandidate(rightX, candY, w, h, arena, spikes, lavas)) {
                    float dx = rightX - desiredX;
                    float dy = candY - desiredY;
                    float distSq = dx * dx + dy * dy;
                    if (!bestFound || distSq < bestDistSq) {
                        bestFound = true;
                        bestDistSq = distSq;
                        bestX = rightX;
                        bestY = candY;
                    }
                    hitOnStep = true;
                }
                if (leftX != rightX && isSafeItemCandidate(leftX, candY, w, h, arena, spikes, lavas)) {
                    float dx = leftX - desiredX;
                    float dy = candY - desiredY;
                    float distSq = dx * dx + dy * dy;
                    if (!bestFound || distSq < bestDistSq) {
                        bestFound = true;
                        bestDistSq = distSq;
                        bestX = leftX;
                        bestY = candY;
                    }
                    hitOnStep = true;
                }
                if (hitOnStep || (rightX >= maxX && leftX <= minX)) {
                    break;
                }
            }
        }

        if (bestFound) {
            return outPos.set(bestX, bestY);
        }
        return outPos.set(playerSpawnX, playerSpawnY + ITEM_SURFACE_CLEARANCE);
    }

    private boolean isSafeItemCandidate(
        float cx,
        float cy,
        float w,
        float h,
        Rectangle arena,
        List<SpikeHazard> spikes,
        List<LavaHazard> lavas
    ) {
        if (cx < arena.x + 0.25f || cx + w > arena.x + arena.width - 0.25f
            || cy < arena.y + 0.05f || cy + h > arena.y + arena.height - 0.25f) {
            return false;
        }
        // Account for Item's +-0.15u vertical floating bob so items never dip into SolidBlocks
        cachedOverlapProbe.set(cx - 0.04f, cy - 0.16f, w + 0.08f, h + 0.20f);
        for (int i = 0, n = blocks.size(); i < n; i++) {
            SolidBlock sb = blocks.get(i);
            if (sb != null && cachedOverlapProbe.overlaps(sb.getBounds())) {
                return false;
            }
        }
        if (spikes != null) {
            for (int i = 0, n = spikes.size(); i < n; i++) {
                SpikeHazard s = spikes.get(i);
                if (s == null || !s.isActive()) continue;
                if (cx + w > s.getX() - ITEM_SPIKE_MARGIN_X
                    && cx < s.getX() + s.getWidth() + ITEM_SPIKE_MARGIN_X
                    && cy + h > s.getY() - 0.25f
                    && cy < s.getY() + s.getHeight() + ITEM_SPIKE_MARGIN_Y) {
                    return false;
                }
            }
        }
        if (lavas != null) {
            for (int i = 0, n = lavas.size(); i < n; i++) {
                LavaHazard l = lavas.get(i);
                if (l == null || !l.isActive()) continue;
                if (cx + w > l.getX() - ITEM_SPIKE_MARGIN_X
                    && cx < l.getX() + l.getWidth() + ITEM_SPIKE_MARGIN_X
                    && cy + h > l.getY() - 0.25f
                    && cy < l.getY() + l.getHeight() + ITEM_LAVA_MARGIN_Y) {
                    return false;
                }
            }
        }
        return true;
    }

    private float findOpenAirY(float cx, float preferredY, float size, float minY, float maxY) {
        float[] offsets = {0f, 1.0f, -1.0f, 2.0f, -2.0f};
        for (float off : offsets) {
            float testY = MathUtils.clamp(preferredY + off, minY, maxY);
            if (!overlapsAnyPlatform(cx - size * 0.5f, testY - size * 0.5f, size, size, 0.6f)) {
                return testY;
            }
        }
        return preferredY;
    }

    private boolean overlapsAnyPlatform(float x, float y, float w, float h, float pad) {
        cachedOverlapProbe.set(x - pad, y - pad, w + pad * 2f, h + pad * 2f);
        for (OneWayPlatform p : platforms) {
            if (cachedOverlapProbe.overlaps(p.getBounds())) {
                return true;
            }
        }
        return false;
    }

    public Vector2 findValidBarrelSpawn(
        com.Ruinfall.frontend.PlayerController player,
        List<SpikeHazard> spikes,
        List<Rock> existingBreakables
    ) {
        float barrelW = 1.4f;
        float barrelH = 1.6f;
        List<Rectangle> surfaces = new ArrayList<>();
        for (SolidBlock plateau : floorPlateaus) {
            surfaces.add(plateau.getBounds());
        }
        for (OneWayPlatform platform : platforms) {
            surfaces.add(platform.getBounds());
        }

        Random rng = new Random();
        Rectangle playerBox = player != null ? player.getCoreHitbox() : null;

        boolean biasPlatforms = (currentLayout == ArenaLayout.STAGE_2_CRYSTAL_CHAMBER && !platforms.isEmpty());
        for (int attempt = 0; attempt < 36 && (!surfaces.isEmpty() || biasPlatforms); attempt++) {
            Rectangle surface;
            if (biasPlatforms && (floorPlateaus.isEmpty() || rng.nextFloat() < 0.75f)) {
                surface = platforms.get(rng.nextInt(platforms.size())).getBounds();
            } else if (biasPlatforms) {
                surface = floorPlateaus.get(rng.nextInt(floorPlateaus.size())).getBounds();
            } else {
                surface = surfaces.get(rng.nextInt(surfaces.size()));
            }
            if (surface.width < barrelW + 1.6f) continue;
            float bx = randomRange(rng, surface.x + 0.8f, surface.x + surface.width - barrelW - 0.8f);
            float by = surface.y + surface.height;
            cachedOverlapProbe.set(bx - 0.4f, by, barrelW + 0.8f, barrelH);

            if (playerBox != null && cachedOverlapProbe.overlaps(playerBox)) continue;

            boolean blocked = false;
            if (spikes != null) {
                for (SpikeHazard s : spikes) {
                    if (s.isActive() && cachedOverlapProbe.overlaps(s.getCoreHitbox())) {
                        blocked = true;
                        break;
                    }
                }
            }
            if (blocked) continue;

            if (existingBreakables != null) {
                for (Rock r : existingBreakables) {
                    if (r.isActive() && cachedOverlapProbe.overlaps(r.getCoreHitbox())) {
                        blocked = true;
                        break;
                    }
                }
            }
            if (!blocked) {
                return new Vector2(bx, by);
            }
        }
        return new Vector2(playerSpawnX - 4.0f, playerSpawnY);
    }

    public long getLayoutSeed() {
        return layoutSeed;
    }

    private Rectangle getRenderOuterBounds() {
        if (transitionOpen) {
            return cachedTransitionUnionOuter;
        }
        float minX = activeArenaMinX - WALL_THICKNESS;
        float maxX = activeArenaMinX + activeArenaWidth + WALL_THICKNESS;
        if (wallBreached) {
            if (breachedWallSide < 0) {
                minX -= BREACH_ALCOVE_DEPTH;
            } else if (breachedWallSide > 0) {
                maxX += BREACH_ALCOVE_DEPTH;
            }
        }
        return cachedOuterBounds.set(
            minX,
            activeArenaMinY - WALL_THICKNESS,
            maxX - minX,
            activeArenaHeight + WALL_THICKNESS * 2.0f
        );
    }

    public void render(SpriteBatch batch, Texture blockTexture) {
        prevBatchColor.set(batch.getColor());
        AssetManager assets = AssetManager.getInstance();
        AssetManager.TileSetSlice poolEdgesSet = assets.getPoolEdgesTileSet();
        AssetManager.TileSetSlice woodStoneSet = assets.getWoodStoneEdgesTileSet();
        AssetManager.TileSetSlice volcanicSet = assets.getVolcanicTileSet();
        Rectangle renderOuter = getRenderOuterBounds();

        int totalBlocks = blocks.size();
        for (int i = 0; i < totalBlocks; i++) {
            SolidBlock block = blocks.get(i);
            boolean blockVolcanic = transitionOpen
                ? (i >= volcanicBlocksStartIndex)
                : (volcanicTheme || currentLayout == ArenaLayout.STAGE_3_VOLCANIC_SANCTUM);
            Rectangle b = block.getBounds();

            if (blockVolcanic) {
                if (volcanicSet != null) {
                    Color tint = block.isOneWay() ? VOLCANIC_PLATFORM_TINT : VOLCANIC_TILE_TINT;
                    if (block.isOneWay()) {
                        block.renderTiled(batch, blockTexture, volcanicSet, tint, TILE_WORLD_SIZE);
                    } else {
                        block.renderTiled(batch, blockTexture, volcanicSet, tint, TILE_WORLD_SIZE, blocks, renderOuter);
                    }
                } else {
                    batch.setColor(0.24f, 0.11f, 0.11f, 1.0f);
                    batch.draw(blockTexture, b.x, b.y, b.width, b.height);
                }
                if (volcanicSet == null || block.isOneWay()) {
                    batch.setColor(0.92f, 0.30f, 0.12f, 0.45f);
                    batch.draw(blockTexture, b.x, b.y + b.height - 0.10f, b.width, 0.10f);
                }
            } else {
                AssetManager.TileSetSlice chosenSet = (block.isOneWay() && woodStoneSet != null)
                    ? woodStoneSet
                    : poolEdgesSet;
                if (chosenSet != null) {
                    Color tint = block.isBreakable()
                        ? CRYSTAL_BREAKAWAY_TINT
                        : (block.isOneWay() ? CRYSTAL_PLATFORM_TINT : CRYSTAL_TILE_TINT);
                    if (block.isOneWay()) {
                        block.renderTiled(batch, blockTexture, chosenSet, tint, TILE_WORLD_SIZE);
                    } else {
                        block.renderTiled(batch, blockTexture, chosenSet, tint, TILE_WORLD_SIZE, blocks, renderOuter);
                    }
                } else {
                    block.render(batch, blockTexture);
                }
                if (block.isBreakable()) {
                    // Subtle crystal fissure highlight showing the physical breakaway barrier
                    batch.setColor(0.55f, 0.84f, 1.0f, 0.36f);
                    batch.draw(blockTexture, b.x + 0.08f, b.y + b.height * 0.45f, Math.max(0.2f, b.width - 0.16f), 0.10f);
                }
            }
        }
        batch.setColor(prevBatchColor);
        decorAnimTime += com.badlogic.gdx.Gdx.graphics != null ? com.badlogic.gdx.Gdx.graphics.getDeltaTime() : 0.016f;
        ReflectionTileSheets.ensureLoaded();
        for (int i = 0, n = crystalClusters.size(); i < n; i++) {
            StageDecorHelper.renderCrystalCluster(batch, crystalClusters.get(i));
        }
        for (int i = 0, n = overgrowthProps.size(); i < n; i++) {
            StageDecorHelper.renderOvergrowthProp(batch, overgrowthProps.get(i));
        }
        StageDecorHelper.renderTorchMounts(batch, torches, decorAnimTime, -1e6f, 1e6f, -1e6f, 1e6f);
        batch.setColor(prevBatchColor);
    }

    /**
     * Pre-computes darker crystal formation clusters (across floor, ceiling, left/right walls)
     * and depth-shaded overgrowth props once per layout load. Zero per-frame allocations.
     */
    private void buildChamberDecor() {
        crystalClusters.clear();
        overgrowthProps.clear();
        torches.clear();

        float minX = activeArenaMinX;
        float maxX = activeArenaMinX + activeArenaWidth;
        float minY = activeArenaMinY;
        float maxY = activeArenaMinY + activeArenaHeight;
        float cx = minX + activeArenaWidth * 0.5f;

        boolean isVolcanic = volcanicTheme || currentLayout == ArenaLayout.STAGE_3_VOLCANIC_SANCTUM;
        Color mossTint = isVolcanic ? StageDecorHelper.DEEP_SHADOW_MOSS : StageDecorHelper.DEEP_PINE_MOSS;
        float torchBiomeBlend = isVolcanic ? 0.0f : 0.92f;

        // Floor plateau crystal clusters, braziers & base rubble/mushrooms (never inside spike/lava pits)
        for (int i = 0, n = floorPlateaus.size(); i < n; i++) {
            Rectangle p = floorPlateaus.get(i).getBounds();
            float topY = p.y + p.height;
            if (p.width >= 10.0f) {
                float leftX = p.x + 2.2f;
                float rightX = p.x + p.width - 2.2f;
                crystalClusters.add(StageDecorHelper.buildCrystalCluster(
                    leftX, topY, 0.90f, StageDecorHelper.AnchorNormal.FLOOR_UP, false
                ));
                crystalClusters.add(StageDecorHelper.buildCrystalCluster(
                    rightX, topY, 0.85f, StageDecorHelper.AnchorNormal.FLOOR_UP, false
                ));
                torches.add(StageDecorHelper.buildTorchLight(
                    p.x + p.width * 0.5f, topY, torchBiomeBlend
                ));
                overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(
                    leftX + 0.9f, topY, 0.90f, StageDecorHelper.OvergrowthKind.RUBBLE, mossTint
                ));
                if (!isVolcanic) {
                    overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(
                        rightX - 1.1f, topY, 0.90f, StageDecorHelper.OvergrowthKind.MUSHROOM, mossTint
                    ));
                    overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(
                        p.x + p.width * 0.5f, topY, 0.95f, StageDecorHelper.OvergrowthKind.GRASS_TUFT, mossTint
                    ));
                }
            }
        }

        // Ceiling crystal clusters & hanging algae along the chamber dome
        float[] ceilOffsets = {-34.0f, -14.0f, 14.0f, 34.0f};
        for (int i = 0; i < ceilOffsets.length; i++) {
            float x = cx + ceilOffsets[i];
            if (x > minX + 4.0f && x < maxX - 4.0f) {
                crystalClusters.add(StageDecorHelper.buildCrystalCluster(
                    x, maxY, 1.05f, StageDecorHelper.AnchorNormal.CEILING_DOWN, true
                ));
                if (!isVolcanic) {
                    overgrowthProps.add(StageDecorHelper.buildOvergrowthProp(
                        x + 2.4f, maxY, 1.10f, StageDecorHelper.OvergrowthKind.HANGING_ALGAE, mossTint
                    ));
                }
            }
        }

        // Left & right perimeter wall crystal clusters
        float wallLowY = minY + Math.min(10.0f, activeArenaHeight * 0.30f);
        float wallHighY = minY + Math.min(24.0f, activeArenaHeight * 0.68f);
        crystalClusters.add(StageDecorHelper.buildCrystalCluster(minX, wallLowY, 0.95f, StageDecorHelper.AnchorNormal.RIGHT_WALL, true));
        crystalClusters.add(StageDecorHelper.buildCrystalCluster(minX, wallHighY, 1.00f, StageDecorHelper.AnchorNormal.RIGHT_WALL, true));
        crystalClusters.add(StageDecorHelper.buildCrystalCluster(maxX, wallLowY, 0.95f, StageDecorHelper.AnchorNormal.LEFT_WALL, true));
        crystalClusters.add(StageDecorHelper.buildCrystalCluster(maxX, wallHighY, 1.00f, StageDecorHelper.AnchorNormal.LEFT_WALL, true));
    }
}
