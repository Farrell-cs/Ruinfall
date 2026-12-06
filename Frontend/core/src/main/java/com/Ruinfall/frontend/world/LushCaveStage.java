package com.Ruinfall.frontend.world;

import com.Ruinfall.frontend.objects.Interactables.Barrels;
import com.Ruinfall.frontend.objects.Interactables.GrapplePoint;
import com.Ruinfall.frontend.objects.Interactables.Rock;
import com.Ruinfall.frontend.objects.Interactables.Stalactite;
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
import java.util.List;

/**
 * Stage 1: Lush Mossy Caverns (Celeste Reflection-inspired alcoves, vertical drops,
 * shimmering reflective cave water pools -> Wave Mantis Arena -> Lava Shaft Drop).
 * Built purely procedurally with zero external assets.
 */
public class LushCaveStage {

    public static class HintZone {
        public final float x;
        public final float y;
        public final float triggerRadius;
        public final String key1;
        public final String label1;
        public final String key2;
        public final String label2;

        public HintZone(float x, float y, float triggerRadius, String key1, String label1) {
            this(x, y, triggerRadius, key1, label1, null, null);
        }

        public HintZone(float x, float y, float triggerRadius, String key1, String label1, String key2, String label2) {
            this.x = x;
            this.y = y;
            this.triggerRadius = triggerRadius;
            this.key1 = key1;
            this.label1 = label1;
            this.key2 = key2;
            this.label2 = label2;
        }
    }

    public static class SpikeHazard {
        public final Rectangle bounds;

        public SpikeHazard(float x, float y, float width, float height) {
            this.bounds = new Rectangle(x, y, width, height);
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

    public static class Room {
        public final String name;
        public final float minX, maxX, minY, maxY;
        public final float spawnX, spawnY;
        public final boolean singleScreen;

        public Room(String name, float minX, float maxX, float minY, float maxY, float spawnX, float spawnY) {
            this(name, minX, maxX, minY, maxY, spawnX, spawnY, false);
        }

        public Room(String name, float minX, float maxX, float minY, float maxY, float spawnX, float spawnY, boolean singleScreen) {
            this.name = name;
            this.minX = minX;
            this.maxX = maxX;
            this.minY = minY;
            this.maxY = maxY;
            this.spawnX = spawnX;
            this.spawnY = spawnY;
            this.singleScreen = singleScreen;
        }

        public boolean contains(float x, float y) {
            return x >= minX && x < maxX && y >= minY - 4.0f && y <= maxY + 4.0f;
        }
    }

    // Arena coordinates
    public static final float ARENA_MIN_X = 74.0f;
    public static final float ARENA_MAX_X = 104.0f;
    public static final float ARENA_TRIGGER_X = 76.5f;
    public static final float LAVA_SHAFT_X = 98.0f;
    public static final float LAVA_SHAFT_WIDTH = 6.0f;

    private final List<SolidBlock> blocks = new ArrayList<>();
    private final List<SpikeHazard> spikes = new ArrayList<>();
    private final List<WaterPool> waterPools = new ArrayList<>();
    private final List<GrapplePoint> grapplePoints = new ArrayList<>();
    private final List<Stalactite> stalactites = new ArrayList<>();
    private final List<Rock> breakables = new ArrayList<>();
    private final List<HintZone> hints = new ArrayList<>();
    private final List<Room> rooms = new ArrayList<>();

    private SolidBlock arenaLeftGate;
    private SolidBlock lavaShaftSeal;
    private boolean arenaLocked = false;
    private boolean lavaShaftOpen = false;
    private float waterTime = 0f;

    // 0.5-world-unit Celeste 3x3 autotile grid (x in [-16..108], y in [-10..17])
    private static final float TILE_UNIT = 0.5f;
    private static final float GRID_ORIGIN_X = -16.0f;
    private static final float GRID_ORIGIN_Y = -10.0f;
    private static final int GRID_W = 248;
    private static final int GRID_H = 54;
    private final byte[][] tileGrid = new byte[GRID_W][GRID_H];
    private final int[][] resolvedTiles = new int[GRID_W][GRID_H];
    private final boolean[][] grassOverlay = new boolean[GRID_W][GRID_H];
    private final List<float[]> decals = new ArrayList<>(); // {x, y, type(0=mush,1=crystal)}

    // Lush Mossy Caverns palette (deep forest teal stone + bright jade moss + warm amber hints)
    private final Color stoneDeep = new Color(0.08f, 0.17f, 0.19f, 1.0f);
    private final Color stoneMid = new Color(0.12f, 0.24f, 0.26f, 1.0f);
    private final Color stoneHighlight = new Color(0.18f, 0.34f, 0.35f, 1.0f);
    private final Color jadeMoss = new Color(0.22f, 0.66f, 0.42f, 1.0f);
    private final Color jadeMossBright = new Color(0.38f, 0.84f, 0.54f, 1.0f);
    private final Color gateColor = new Color(0.32f, 0.56f, 0.46f, 1.0f);
    private final Color lavaGlowColor = new Color(0.95f, 0.36f, 0.12f, 0.88f);
    private final Color spikeColor = new Color(0.86f, 0.28f, 0.28f, 1.0f);

    public LushCaveStage() {
        buildRooms();
        buildGeometry();
        buildInteractables();
        buildHints();
        buildAutotileGrid();
    }

    private void buildRooms() {
        rooms.add(new Room("Mossy Alcove", -14.0f, 16.0f, -3.0f, 14.0f, -10.5f, 5.2f, false));
        rooms.add(new Room("Sunken Moss Shaft", 16.0f, 38.0f, -2.0f, 12.0f, 17.5f, 1.2f, true));
        rooms.add(new Room("Reflection Lake", 38.0f, 58.0f, -2.5f, 11.5f, 38.6f, 7.6f, true));
        rooms.add(new Room("Stalactite Grotto", 58.0f, 74.0f, -1.8f, 12.2f, 59.5f, 2.5f, true));
        rooms.add(new Room("Wave Mantis Lair", 74.0f, 106.0f, -2.0f, 14.0f, 76.0f, 1.2f, false));
    }

    public Room findRoomAt(float x, float y) {
        for (Room r : rooms) {
            if (r.contains(x, y)) return r;
        }
        for (Room r : rooms) {
            if (x >= r.minX && x < r.maxX) return r;
        }
        return rooms.get(0);
    }

    public List<Room> getRooms() {
        return Collections.unmodifiableList(rooms);
    }

    private void buildGeometry() {
        // --- Outer Ceiling & Left Boundary (with sculpted cavern ceiling steps) ---
        blocks.add(new SolidBlock(-16.0f, 13.5f, 124.0f, 3.0f, stoneDeep));
        blocks.add(new SolidBlock(-16.0f, -4.0f, 2.0f, 20.0f, stoneDeep));
        // Cozy ceiling overhang above Room 1 entry alcove
        blocks.add(new SolidBlock(-14.0f, 10.5f, 7.0f, 3.0f, stoneDeep));

        // --- Room 1: Reflection Lake Entry (Ch. 6 lvl_00 inspired multi-tier crystal cave & lake, -14 to 16) ---
        // Stepped crystal entry cliff descending toward the lake
        blocks.add(new SolidBlock(-14.0f, 0.0f, 7.5f, 4.5f, stoneMid));
        blocks.add(new SolidBlock(-6.5f, 0.0f, 2.5f, 2.5f, stoneMid));
        blocks.add(new SolidBlock(-4.0f, 0.0f, 2.0f, 1.0f, stoneMid));
        // Overhanging crystal ceiling arches framing the cavern opening
        blocks.add(new SolidBlock(-7.0f, 11.5f, 5.0f, 2.0f, stoneDeep));
        blocks.add(new SolidBlock(10.0f, 11.0f, 6.0f, 2.5f, stoneDeep));
        // Upper floating grass sanctuary shelf (Ch. 6 Reflection overhanging grass platform)
        blocks.add(new SolidBlock(-2.0f, 6.5f, 5.0f, 1.0f, stoneMid));
        blocks.add(new SolidBlock(-1.0f, 5.5f, 3.0f, 1.0f, stoneDeep));
        // Lower cavern floor under the drop
        blocks.add(new SolidBlock(-14.0f, -3.5f, 20.0f, 3.5f, stoneMid));
        // Recessed shimmering reflective water basin (x = 6 to 14, bed top = -1.8, safe 0.54x jump-out)
        blocks.add(new SolidBlock(6.0f, -4.5f, 8.0f, 2.7f, stoneDeep));
        waterPools.add(new WaterPool(6.0f, -1.8f, 8.0f, 1.2f));
        // Floating grass-topped Reflection island over the lake (top = 2.0)
        blocks.add(new SolidBlock(8.0f, 1.0f, 4.2f, 1.0f, stoneMid));
        // Exit shore into Room 2
        blocks.add(new SolidBlock(14.0f, -3.5f, 10.0f, 3.5f, stoneMid));

        // --- Room 2: Crystal Hollows Shaft (Ch. 6 lvl_01 / lvl_02 staggered vertical hollow, 16 to 38) ---
        // Multi-tier sculpted ceiling arch creating a dramatic vertical shaft opening
        blocks.add(new SolidBlock(16.0f, 11.2f, 6.5f, 2.3f, stoneDeep));
        blocks.add(new SolidBlock(22.5f, 12.0f, 4.0f, 1.5f, stoneDeep));
        blocks.add(new SolidBlock(31.5f, 11.5f, 6.5f, 2.0f, stoneDeep));
        // Main climbable crystal-and-grass pillar with stepped base outcrop
        blocks.add(new SolidBlock(24.0f, 0.0f, 2.6f, 7.2f, stoneMid));
        blocks.add(new SolidBlock(22.5f, 0.0f, 1.5f, 1.5f, stoneMid));
        // Staggered left grass alcove + upper hanging crystal outcrop
        blocks.add(new SolidBlock(19.0f, 3.6f, 3.2f, 0.9f, stoneMid));
        blocks.add(new SolidBlock(16.0f, 7.2f, 2.5f, 1.0f, stoneMid));
        // Sunken floor under upper ledge with shallow reflective pool + spikes
        blocks.add(new SolidBlock(24.0f, -3.5f, 14.0f, 2.5f, stoneMid));
        waterPools.add(new WaterPool(26.6f, -1.0f, 11.4f, 1.1f));
        spikes.add(new SpikeHazard(27.2f, -1.0f, 8.8f, 0.55f));
        // Multi-tier Reflection cliff landing overlooking the Waterfall Chasm
        blocks.add(new SolidBlock(29.2f, 6.2f, 6.5f, 1.1f, stoneMid));
        blocks.add(new SolidBlock(30.2f, 5.2f, 4.5f, 1.0f, stoneDeep));
        blocks.add(new SolidBlock(31.2f, 4.2f, 2.5f, 1.0f, stoneDeep));
        // Safe Room 3 entry perch inside [38.0, 58.0)
        blocks.add(new SolidBlock(37.6f, 6.2f, 2.2f, 1.1f, stoneMid));

        // --- Room 3: The Waterfall Chasm (Ch. 6 lvl_03 / lvl_04b lake chasm, 38 to 58) ---
        blocks.add(new SolidBlock(38.0f, -4.2f, 20.0f, 2.0f, stoneDeep));
        waterPools.add(new WaterPool(38.0f, -2.2f, 20.0f, 2.1f));
        spikes.add(new SpikeHazard(38.5f, -2.2f, 19.0f, 0.55f));
        // Two-tier floating grass-and-crystal sanctuary island in the lake
        blocks.add(new SolidBlock(46.0f, 2.0f, 3.8f, 1.2f, stoneMid));
        blocks.add(new SolidBlock(46.8f, 1.0f, 2.2f, 1.0f, stoneDeep));
        // Sculpted stepped crystal ceiling arch above the lake
        blocks.add(new SolidBlock(44.5f, 11.5f, 7.0f, 2.0f, stoneDeep));
        blocks.add(new SolidBlock(46.0f, 10.5f, 4.0f, 1.0f, stoneDeep));

        // --- Room 4: Dripstone Hollow (Stepped crystal descent into Boss Sanctum, 58 to 74) ---
        blocks.add(new SolidBlock(58.0f, -2.0f, 6.5f, 4.2f, stoneMid));
        blocks.add(new SolidBlock(64.5f, -2.5f, 9.5f, 2.5f, stoneMid));
        waterPools.add(new WaterPool(65.0f, -0.3f, 5.5f, 0.45f));
        blocks.add(new SolidBlock(65.5f, 11.4f, 6.0f, 2.1f, stoneDeep));
        blocks.add(new SolidBlock(60.0f, 11.8f, 4.5f, 1.7f, stoneDeep));
        blocks.add(new SolidBlock(71.5f, 8.2f, 2.5f, 5.3f, stoneDeep));

        // --- Room 5: Wave Mantis Sanctum (74 to 104) ---
        blocks.add(new SolidBlock(74.0f, -2.0f, 24.0f, 2.0f, stoneMid));
        blocks.add(new SolidBlock(74.5f, 4.6f, 2.6f, 0.85f, stoneMid));
        blocks.add(new SolidBlock(100.8f, 4.6f, 3.0f, 0.85f, stoneMid));
        blocks.add(new SolidBlock(74.0f, 11.5f, 5.5f, 2.0f, stoneDeep));
        blocks.add(new SolidBlock(98.5f, 11.5f, 5.5f, 2.0f, stoneDeep));
        blocks.add(new SolidBlock(104.0f, -10.0f, 2.5f, 26.0f, stoneDeep));
        blocks.add(new SolidBlock(95.5f, -10.0f, 2.5f, 8.0f, stoneDeep));

        // Sealed floor over the Lava Shaft (removed when Wave Mantis is defeated)
        lavaShaftSeal = new SolidBlock(LAVA_SHAFT_X, -2.0f, LAVA_SHAFT_WIDTH, 2.0f, gateColor);
        blocks.add(lavaShaftSeal);

        // Arena left gate (added when player enters arena, removed when boss is defeated)
        arenaLeftGate = new SolidBlock(72.5f, 0.0f, 1.5f, 8.2f, gateColor);
    }

    private void buildInteractables() {
        // Grapple points across the Reflection Lake chasm
        grapplePoints.add(new GrapplePoint(42.0f, 8.5f, 0.55f, 0.55f, 5.5f));
        grapplePoints.add(new GrapplePoint(53.8f, 7.2f, 0.55f, 0.55f, 7.5f));

        // Breakables in Room 4 grotto (elevated alcove + lower floor)
        breakables.add(new Rock(61.0f, 2.2f, ItemType.LIFE));
        breakables.add(new Barrels(66.5f, 0.0f));

        // Tutorial stalactite in Room 4 (anchored to sculpted ceiling overhang at y = 11.4)
        stalactites.add(StalactiteFactory.createRock(69.5f, 10.2f));

        // Boss arena stalactites (3 ceiling stalactites that can be dropped on dazed Wave Mantis)
        stalactites.add(StalactiteFactory.createRock(80.5f, 12.6f));
        stalactites.add(StalactiteFactory.createRock(88.5f, 12.6f));
        stalactites.add(StalactiteFactory.createRock(95.5f, 12.6f));
    }

    private void buildHints() {
        hints.add(new HintZone(-9.5f, 7.6f, 7.5f, "A / D", "Move", "SPACE", "Jump"));
        hints.add(new HintZone(21.0f, 5.4f, 7.5f, "HOLD Z", "Wall Climb", "W / S", "Up / Down"));
        hints.add(new HintZone(38.6f, 9.2f, 8.5f, "SHIFT", "Dash", "E", "Grapple"));
        hints.add(new HintZone(61.5f, 5.4f, 7.5f, "LMB / F", "Swing", "S + F", "Pogo"));
        hints.add(new HintZone(69.5f, 6.2f, 6.2f, "LMB / F", "Drop Stalactite"));
        hints.add(new HintZone(89.0f, 10.0f, 16.0f, "LMB / F", "Parry Dash", "STALACTITE", "Crush Dazed Boss"));
    }

    public void update(float dt) {
        waterTime += dt;
    }

    public void lockArena() {
        if (!arenaLocked) {
            arenaLocked = true;
            if (!blocks.contains(arenaLeftGate)) {
                blocks.add(arenaLeftGate);
            }
        }
    }

    public void unlockArenaAndOpenLavaShaft() {
        arenaLocked = false;
        blocks.remove(arenaLeftGate);
        if (!lavaShaftOpen) {
            lavaShaftOpen = true;
            blocks.remove(lavaShaftSeal);
            hints.add(new HintZone(LAVA_SHAFT_X + 3.0f, 2.5f, 12.0f, "DROP", "Enter Lava Shaft"));
        }
    }

    public void resetRoomInteractables(Room room) {
        if (room == null) return;
        for (Stalactite s : stalactites) {
            if (s.getInitialX() >= room.minX && s.getInitialX() < room.maxX) {
                s.reset();
            }
        }
        for (Rock r : breakables) {
            if (r.getInitialX() >= room.minX && r.getInitialX() < room.maxX) {
                r.reset();
            }
        }
    }

    public void resetArena() {
        arenaLocked = false;
        blocks.remove(arenaLeftGate);
        for (Stalactite s : stalactites) {
            if (s.getInitialX() >= ARENA_MIN_X) {
                s.reset();
            }
        }
    }

    public List<SolidBlock> getBlocks() {
        return Collections.unmodifiableList(blocks);
    }

    public List<SpikeHazard> getSpikes() {
        return Collections.unmodifiableList(spikes);
    }

    public List<WaterPool> getWaterPools() {
        return Collections.unmodifiableList(waterPools);
    }

    public List<GrapplePoint> getGrapplePoints() {
        return grapplePoints;
    }

    public List<Stalactite> getStalactites() {
        return stalactites;
    }

    public List<Rock> getBreakables() {
        return breakables;
    }

    public List<HintZone> getHints() {
        return hints;
    }

    public boolean isArenaLocked() {
        return arenaLocked;
    }

    public boolean isLavaShaftOpen() {
        return lavaShaftOpen;
    }

    private void buildAutotileGrid() {
        for (int x = 0; x < GRID_W; x++) {
            for (int y = 0; y < GRID_H; y++) {
                tileGrid[x][y] = CelesteAutotiler.EMPTY;
                resolvedTiles[x][y] = -1;
                grassOverlay[x][y] = false;
            }
        }

        // Rasterize static SolidBlocks: floating mossy islands & top ledges use GRASS (id="h"),
        // cavern walls/ceilings/deep rock use REFLECTION crystal rock (id="g")
        for (SolidBlock block : blocks) {
            if (block == arenaLeftGate || block == lavaShaftSeal) continue;
            Rectangle b = block.getBounds();
            boolean isGrassIsland = (b.y + b.height < 11.5f && b.height <= 2.2f && b.width >= 1.8f);
            boolean hasGrassCrust = (!isGrassIsland && b.y + b.height < 11.5f && b.y + b.height >= -0.5f && b.width >= 2.0f);

            int x0 = Math.max(0, Math.round((b.x - GRID_ORIGIN_X) / TILE_UNIT));
            int x1 = Math.min(GRID_W, Math.round((b.x + b.width - GRID_ORIGIN_X) / TILE_UNIT));
            int y0 = Math.max(0, Math.round((b.y - GRID_ORIGIN_Y) / TILE_UNIT));
            int y1 = Math.min(GRID_H, Math.round((b.y + b.height - GRID_ORIGIN_Y) / TILE_UNIT));

            for (int gx = x0; gx < x1; gx++) {
                for (int gy = y0; gy < y1; gy++) {
                    if (isGrassIsland) {
                        tileGrid[gx][gy] = CelesteAutotiler.GRASS;
                    } else if (hasGrassCrust && gy >= y1 - 2) {
                        tileGrid[gx][gy] = CelesteAutotiler.GRASS;
                    } else {
                        tileGrid[gx][gy] = CelesteAutotiler.REFLECTION;
                    }
                }
            }
        }

        // Run exact Celeste ForegroundTiles.xml 3x3 autotiler pass
        for (int x = 0; x < GRID_W; x++) {
            for (int y = 0; y < GRID_H; y++) {
                if (tileGrid[x][y] != CelesteAutotiler.EMPTY) {
                    resolvedTiles[x][y] = CelesteAutotiler.resolveTile(tileGrid, GRID_W, GRID_H, x, y);
                    grassOverlay[x][y] = CelesteAutotiler.needsGrassOverlay(tileGrid, GRID_W, GRID_H, x, y);
                }
            }
        }

        // Place real extracted Chapter 6 environmental decals along walkable shores & islands
        // types: 0=mushA, 1=crystalA, 2=grassA, 3=algaeA, 4=mushB, 5=crystalB
        decals.clear();
        decals.add(new float[]{-12.0f, 4.5f, 0f});
        decals.add(new float[]{-9.0f, 4.5f, 2f});
        decals.add(new float[]{-7.5f, 4.5f, 1f});
        decals.add(new float[]{-0.5f, 7.5f, 4f});
        decals.add(new float[]{1.5f, 0.0f, 2f});
        decals.add(new float[]{4.5f, 0.0f, 3f});
        decals.add(new float[]{9.5f, 2.0f, 5f});
        decals.add(new float[]{15.5f, 0.0f, 0f});
        decals.add(new float[]{20.0f, 4.5f, 1f});
        decals.add(new float[]{31.0f, 7.3f, 2f});
        decals.add(new float[]{33.5f, 7.3f, 4f});
        decals.add(new float[]{47.2f, 3.2f, 1f});
        decals.add(new float[]{48.4f, 3.2f, 2f});
        decals.add(new float[]{59.5f, 2.2f, 0f});
        decals.add(new float[]{68.0f, 0.0f, 3f});
        decals.add(new float[]{75.2f, 5.45f, 5f});
        decals.add(new float[]{101.6f, 5.45f, 1f});
    }

    public void render(SpriteBatch batch, Texture blockTexture) {
        ReflectionTileSheets.ensureLoaded();

        // Render warm lava glow at the bottom of the shaft
        batch.setColor(lavaGlowColor);
        batch.draw(blockTexture, LAVA_SHAFT_X, -10.0f, LAVA_SHAFT_WIDTH, 2.8f);
        batch.setColor(1.0f, 0.72f, 0.25f, 0.35f);
        batch.draw(blockTexture, LAVA_SHAFT_X + 0.4f, -7.2f, LAVA_SHAFT_WIDTH - 0.8f, 2.5f);

        // Render shimmering reflective cave water pools (behind terrain edges)
        renderWaterPools(batch, blockTexture);

        // Render 3x3 auto-tiled Celeste Chapter 6 Reflection & Grass terrain
        batch.setColor(Color.WHITE);
        for (int gx = 0; gx < GRID_W; gx++) {
            float wx = GRID_ORIGIN_X + gx * TILE_UNIT;
            for (int gy = 0; gy < GRID_H; gy++) {
                int packed = resolvedTiles[gx][gy];
                if (packed < 0) continue;
                float wy = GRID_ORIGIN_Y + gy * TILE_UNIT;
                int col = CelesteAutotiler.unpackCol(packed);
                int row = CelesteAutotiler.unpackRow(packed);
                TextureRegion reg = (tileGrid[gx][gy] == CelesteAutotiler.GRASS)
                        ? ReflectionTileSheets.grassTiles[col][row]
                        : ReflectionTileSheets.reflectionTiles[col][row];
                batch.draw(reg, wx, wy, TILE_UNIT, TILE_UNIT);

                // Overlay grass_top_a blades sticking above top-exposed grass tiles
                if (grassOverlay[gx][gy]) {
                    batch.draw(ReflectionTileSheets.grassTopBlades, wx, wy + TILE_UNIT, TILE_UNIT, TILE_UNIT * 0.625f);
                }
            }
        }

        // Render dynamic gates/seals
        for (SolidBlock block : blocks) {
            if (block == arenaLeftGate || block == lavaShaftSeal) {
                Rectangle b = block.getBounds();
                batch.draw(ReflectionTileSheets.gateTile, b.x, b.y, b.width, b.height);
            }
        }

        // Render extracted Chapter 6 environmental decals
        for (float[] d : decals) {
            int type = (int) d[2];
            switch (type) {
                case 0 -> batch.draw(ReflectionTileSheets.decalMushroomA, d[0], d[1], 0.7f, 0.7f);
                case 1 -> batch.draw(ReflectionTileSheets.decalCrystalA, d[0], d[1], 0.7f, 1.25f);
                case 2 -> batch.draw(ReflectionTileSheets.decalGrassA, d[0], d[1], 0.95f, 0.95f);
                case 3 -> batch.draw(ReflectionTileSheets.decalAlgaeA, d[0], d[1], 0.95f, 1.05f);
                case 4 -> batch.draw(ReflectionTileSheets.decalMushroomB, d[0], d[1], 0.75f, 0.75f);
                default -> batch.draw(ReflectionTileSheets.decalCrystalB, d[0], d[1], 0.8f, 1.0f);
            }
        }

        // Render crisp pixel-art crimson-magenta crystal spikes
        for (SpikeHazard spike : spikes) {
            Rectangle r = spike.bounds;
            int count = Math.max(1, (int) Math.round(r.width));
            float tw = r.width / count;
            for (int i = 0; i < count; i++) {
                batch.draw(ReflectionTileSheets.spikeSprite, r.x + i * tw, r.y, tw, Math.max(0.75f, r.height));
            }
        }
        batch.setColor(Color.WHITE);
    }

    private void renderWaterPools(SpriteBatch batch, Texture blockTexture) {
        for (WaterPool pool : waterPools) {
            // Deep translucent forest-jade water body
            batch.setColor(0.06f, 0.24f, 0.28f, 0.78f);
            batch.draw(blockTexture, pool.x, pool.y, pool.width, pool.height);

            // Soft teal-emerald reflective surface band
            float surfaceY = pool.y + pool.height - 0.14f;
            batch.setColor(0.32f, 0.82f, 0.74f, 0.62f);
            batch.draw(blockTexture, pool.x, surfaceY, pool.width, 0.14f);

            // Animated horizontal Reflection-style shimmer ripples
            int rippleRows = Math.max(2, (int) (pool.height * 2.2f));
            for (int r = 0; r < rippleRows; r++) {
                float ry = surfaceY - 0.28f - r * 0.36f;
                if (ry < pool.y + 0.1f) break;
                float phase = waterTime * (1.4f + r * 0.35f) + pool.x;
                int segments = Math.max(2, (int) (pool.width / 2.6f));
                for (int s = 0; s < segments; s++) {
                    float segW = 0.75f + 0.45f * MathUtils.sin(phase + s * 1.9f);
                    float rx = pool.x + ((s + 0.5f) / segments) * (pool.width - segW)
                             + MathUtils.sin(phase * 0.8f + s) * 0.35f;
                    rx = MathUtils.clamp(rx, pool.x + 0.1f, pool.x + pool.width - segW - 0.1f);
                    float alpha = (0.36f - r * 0.06f) * (0.65f + 0.35f * MathUtils.cos(phase + s * 2.1f));
                    // Warm golden-jade reflection glint
                    batch.setColor(0.75f, 0.96f, 0.78f, Math.max(0.06f, alpha));
                    batch.draw(blockTexture, rx, ry, segW, 0.07f);
                }
            }
        }
    }
}
