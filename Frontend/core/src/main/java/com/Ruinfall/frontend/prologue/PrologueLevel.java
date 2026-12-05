package com.Ruinfall.frontend.prologue;

import com.Ruinfall.frontend.core.ISolid;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Headless-safe level definition, autotile mask grid, collapsing root-bridge
 * wave controller, and decor/animal anchor data for the 4-room Cave Prologue.
 * Coordinates are in world units (1 unit = 1 8x8 tile, Y-up).
 */
public class PrologueLevel {
    public static final int GRID_WIDTH = 232;
    public static final int GRID_HEIGHT = 53;

    public static final float EXIT_TRIGGER_X = 229.0f;
    public static final float CHASM_AWAKENING_X = 169.5f;
    public static final float CHASM_LANDING_X = 182.0f;
    public static final float BERRY_X = 182.0f;
    public static final float BERRY_Y = 48.0f;
    public static final float CRYSTAL_X = 190.0f;
    public static final float CRYSTAL_Y = 48.5f;

    public static class StaticSolid implements ISolid {
        public final Rectangle bounds;
        private final Vector2 zeroLift = new Vector2();

        public StaticSolid(float x, float y, float w, float h) {
            this.bounds = new Rectangle(x, y, w, h);
        }

        @Override
        public Rectangle getBounds() { return bounds; }

        @Override
        public Vector2 getLiftSpeed() { return zeroLift; }
    }

    public static class LightShaft {
        public final float x, topY, bottomY, width;
        public LightShaft(float x, float topY, float bottomY, float width) {
            this.x = x;
            this.topY = topY;
            this.bottomY = bottomY;
            this.width = width;
        }
    }

    public static class VineAnchor {
        public final float x, topY;
        public final int segments;
        public VineAnchor(float x, float topY, int segments) {
            this.x = x;
            this.topY = topY;
            this.segments = segments;
        }
    }

    public static class PointAnchor {
        public final float x, y;
        public PointAnchor(float x, float y) {
            this.x = x;
            this.y = y;
        }
    }

    public static class DripSource {
        public final float x, y, waterSurfaceY;
        public DripSource(float x, float y, float waterSurfaceY) {
            this.x = x;
            this.y = y;
            this.waterSurfaceY = waterSurfaceY;
        }
    }

    private final List<PrologueRoom> rooms = new ArrayList<>();
    private final List<StaticSolid> staticSolids = new ArrayList<>();
    private final List<CollapsingTile> collapsingTiles = new ArrayList<>();
    private final List<ISolid> liveSolids = new ArrayList<>();
    private final List<Rectangle> thornHazards = new ArrayList<>();
    private final List<Rectangle> waterPools = new ArrayList<>();
    private final List<LightShaft> lightShafts = new ArrayList<>();
    private final List<PointAnchor> mushrooms = new ArrayList<>();
    private final List<PointAnchor> crystals = new ArrayList<>();
    private final List<PointAnchor> glowBerries = new ArrayList<>();
    private final List<VineAnchor> vines = new ArrayList<>();
    private final List<PointAnchor> mossTufts = new ArrayList<>();
    private final List<DripSource> dripSources = new ArrayList<>();

    private final boolean[][] solidGrid = new boolean[GRID_WIDTH][GRID_HEIGHT];

    // Room 2 collapsing bridge wave fronts (+9 tiles/s)
    private static final float BRIDGE_FRONT_SPEED = 9.0f;
    private boolean segAFrontActive = false;
    private float segAFrontX = 56.0f;
    private boolean segBFrontActive = false;
    private float segBFrontX = 89.0f;

    public PrologueLevel() {
        buildRooms();
        buildGeometry();
        buildDecor();
        rasterStaticGrid();
        rebuildLiveSolids();
    }

    private void buildRooms() {
        rooms.add(new PrologueRoom(0, "Mossy Entry", 0f, 0f, 48f, 23f, 3.0f, 4.0f));
        rooms.add(new PrologueRoom(1, "Collapsing Root Bridge", 48f, 0f, 64f, 23f, 50.0f, 7.0f));
        rooms.add(new PrologueRoom(2, "Sunken Shaft", 112f, 0f, 40f, 46f, 114.5f, 7.0f));
        rooms.add(new PrologueRoom(3, "Abyssal Leap", 152f, 30f, 80f, 23f, 155.0f, 37.0f));
    }

    private void buildGeometry() {
        // --- Room 1: Mossy Entry (0..48, y 0..23) ---
        addSolid(0, 0, 20, 4);     // floor A
        addSolid(20, 0, 6, 3);     // puddle bed
        waterPools.add(new Rectangle(20, 3, 6, 1));
        addSolid(26, 0, 4, 4);     // floor B
        addSolid(30, 0, 3, 5);     // step 1
        addSolid(33, 0, 3, 7);     // step 2
        addSolid(36, 0, 3, 1);     // pit bottom
        thornHazards.add(new Rectangle(36f, 1f, 3f, 0.5f));
        addSolid(39, 0, 9, 7);     // exit floor
        addSolid(8, 4, 2, 1);      // frog rock
        addSolid(0, 4, 1, 19);     // left wall
        addSolid(0, 20, 48, 3);    // ceiling
        addSolid(14, 18, 3, 2);    // stalactite chunk 1
        addSolid(22, 19, 2, 1);    // stalactite chunk 2 (drip source)

        // --- Room 2: Collapsing Root Bridge (48..112, y 0..23) ---
        addSolid(48, 0, 8, 7);     // entry platform
        addSolid(86, 0, 3, 7);     // stone pier
        addSolid(100, 0, 12, 7);   // exit platform
        addSolid(48, 20, 64, 3);   // ceiling
        addSolid(60, 18, 2, 2);
        addSolid(72, 17, 3, 3);
        addSolid(93, 18, 2, 2);

        // Bridge collapsing tiles (1x1 at y=6, top=7)
        for (int x = 56; x <= 75; x++) {
            collapsingTiles.add(new CollapsingTile(x, 6, 1, CollapsingTile.Style.ROOT_BRIDGE_A, 0.30f));
        }
        // Broken 3-tile gap at 76, 77, 78
        for (int x = 79; x <= 85; x++) {
            collapsingTiles.add(new CollapsingTile(x, 6, 1, CollapsingTile.Style.ROOT_BRIDGE_A, 0.30f));
        }
        for (int x = 89; x <= 99; x++) {
            collapsingTiles.add(new CollapsingTile(x, 6, 1, CollapsingTile.Style.ROOT_BRIDGE_B, 0.30f));
        }

        // --- Room 3: Sunken Shaft (112..152, y 0..46) ---
        addSolid(112, 0, 40, 7);   // floor
        addSolid(112, 10, 4, 36);  // left wall (corridor y 7..10 open)
        addSolid(116, 12, 8, 30);  // wall A (right face at x=124, top=42)
        addSolid(129, 7, 13, 24);  // wall B (left face at x=129, top=31)
        addSolid(124, 20, 2, 1);   // rest ledge
        addSolid(134, 31, 8, 6);   // exit step (top=37)
        addSolid(142, 0, 10, 37);  // right wall lower (tunnel floor at 37)
        addSolid(142, 41, 10, 5);  // right wall upper (tunnel ceiling at 41)
        addSolid(116, 44, 26, 2);  // ceiling

        // --- Room 4: Abyssal Leap (152..232, y 30..53) ---
        addSolid(152, 30, 14, 7);  // entry floor
        addSolid(182, 30, 14, 7);  // landing
        addSolid(196, 30, 3, 17);  // berry column (top 47, climbable left face at x=196)
        addSolid(180, 46, 4, 1);   // berry ledge (top 47)
        addSolid(199, 30, 33, 7);  // exit floor
        addSolid(152, 51, 80, 2);  // ceiling
        addSolid(172, 49, 2, 2);   // stalactite chunk
        addSolid(231, 37, 1, 14);  // far right cap beyond trigger

        // Crumble lip at x=166, 167, 168, y=36 (0.25s shake)
        for (int x = 166; x <= 168; x++) {
            collapsingTiles.add(new CollapsingTile(x, 36, 3, CollapsingTile.Style.CRUMBLE_LIP, 0.25f));
        }
    }

    private void buildDecor() {
        // Light shafts
        lightShafts.add(new LightShaft(12f, 20f, 4f, 4.5f));
        lightShafts.add(new LightShaft(30f, 20f, 5f, 4.0f));
        lightShafts.add(new LightShaft(126f, 44f, 7f, 3.8f));
        lightShafts.add(new LightShaft(173f, 51f, 30f, 5.0f));

        // Drip sources
        dripSources.add(new DripSource(23.0f, 19.0f, 4.0f));

        // Glow mushrooms
        mushrooms.add(new PointAnchor(5f, 4f));
        mushrooms.add(new PointAnchor(27f, 4f));
        mushrooms.add(new PointAnchor(41f, 7f));
        mushrooms.add(new PointAnchor(46f, 7f));
        mushrooms.add(new PointAnchor(51f, 7f));
        mushrooms.add(new PointAnchor(87.5f, 7f));
        mushrooms.add(new PointAnchor(103f, 7f));
        mushrooms.add(new PointAnchor(114f, 7f));
        mushrooms.add(new PointAnchor(158f, 37f));
        mushrooms.add(new PointAnchor(185f, 37f));
        mushrooms.add(new PointAnchor(205f, 37f));
        mushrooms.add(new PointAnchor(223f, 37f));

        // Crystal clusters (Room 3 alcoves & Room 4)
        for (int cx = 118; cx <= 122; cx += 2) {
            crystals.add(new PointAnchor(cx + 0.5f, 42f));
        }
        for (int cx = 136; cx <= 141; cx += 2) {
            crystals.add(new PointAnchor(cx + 0.5f, 37f));
        }
        crystals.add(new PointAnchor(197.5f, 47f));
        crystals.add(new PointAnchor(214f, 37f));

        // Hanging glow-berries (decorative ambient lights on ceiling)
        glowBerries.add(new PointAnchor(6f, 19.6f));
        glowBerries.add(new PointAnchor(34f, 19.6f));
        glowBerries.add(new PointAnchor(65f, 19.6f));
        glowBerries.add(new PointAnchor(97f, 19.6f));
        glowBerries.add(new PointAnchor(132f, 43.6f));
        glowBerries.add(new PointAnchor(162f, 50.6f));
        glowBerries.add(new PointAnchor(188f, 50.6f));
        glowBerries.add(new PointAnchor(218f, 50.6f));

        // Hanging interactive vines
        vines.add(new VineAnchor(10f, 20f, 6));
        vines.add(new VineAnchor(17f, 18f, 5));
        vines.add(new VineAnchor(25f, 20f, 7));
        vines.add(new VineAnchor(38f, 20f, 6));
        vines.add(new VineAnchor(44f, 20f, 5));
        vines.add(new VineAnchor(54f, 20f, 6));
        vines.add(new VineAnchor(88f, 20f, 6));
        vines.add(new VineAnchor(106f, 20f, 6));
        vines.add(new VineAnchor(127f, 44f, 8));
        vines.add(new VineAnchor(160f, 51f, 7));
        vines.add(new VineAnchor(185f, 51f, 6));
        vines.add(new VineAnchor(210f, 51f, 7));

        // Interactive moss tufts along walkable floors
        for (int x = 2; x <= 18; x += 2) mossTufts.add(new PointAnchor(x + 0.5f, 4f));
        for (int x = 27; x <= 29; x += 2) mossTufts.add(new PointAnchor(x + 0.5f, 4f));
        for (int x = 40; x <= 46; x += 2) mossTufts.add(new PointAnchor(x + 0.5f, 7f));
        for (int x = 49; x <= 54; x += 2) mossTufts.add(new PointAnchor(x + 0.5f, 7f));
        for (int x = 101; x <= 110; x += 2) mossTufts.add(new PointAnchor(x + 0.5f, 7f));
        for (int x = 154; x <= 164; x += 2) mossTufts.add(new PointAnchor(x + 0.5f, 37f));
        for (int x = 183; x <= 194; x += 2) mossTufts.add(new PointAnchor(x + 0.5f, 37f));
        for (int x = 201; x <= 227; x += 2) mossTufts.add(new PointAnchor(x + 0.5f, 37f));
    }

    private void addSolid(int x, int y, int w, int h) {
        staticSolids.add(new StaticSolid(x, y, w, h));
    }

    private void rasterStaticGrid() {
        for (StaticSolid s : staticSolids) {
            int x0 = Math.max(0, (int) Math.floor(s.bounds.x));
            int y0 = Math.max(0, (int) Math.floor(s.bounds.y));
            int x1 = Math.min(GRID_WIDTH, (int) Math.ceil(s.bounds.x + s.bounds.width));
            int y1 = Math.min(GRID_HEIGHT, (int) Math.ceil(s.bounds.y + s.bounds.height));
            for (int x = x0; x < x1; x++) {
                for (int y = y0; y < y1; y++) {
                    solidGrid[x][y] = true;
                }
            }
        }
    }

    public boolean isStaticSolidAt(int tx, int ty) {
        if (tx < 0 || ty < 0 || tx >= GRID_WIDTH || ty >= GRID_HEIGHT) {
            return true;
        }
        return solidGrid[tx][ty];
    }

    /** 4-neighbour bitmask: bit0=N(y+1), bit1=E(x+1), bit2=S(y-1), bit3=W(x-1). */
    public int getAutotileMask(int tx, int ty) {
        int mask = 0;
        if (isStaticSolidAt(tx, ty + 1)) mask |= 1;
        if (isStaticSolidAt(tx + 1, ty)) mask |= 2;
        if (isStaticSolidAt(tx, ty - 1)) mask |= 4;
        if (isStaticSolidAt(tx - 1, ty)) mask |= 8;
        return mask;
    }

    private void rebuildLiveSolids() {
        liveSolids.clear();
        liveSolids.addAll(staticSolids);
        for (CollapsingTile ct : collapsingTiles) {
            if (ct.isSolid()) {
                liveSolids.add(ct);
            }
        }
    }

    /**
     * Triggers any collapsing tile the player is standing on and advances the
     * Room 2 collapse wave fronts. Returns true if any tile changed solidity.
     */
    public boolean updateCollapsibles(float dt, float playerX, float playerY, boolean playerGrounded, float colliderHalfW) {
        if (playerGrounded) {
            for (CollapsingTile ct : collapsingTiles) {
                if (!ct.isSolid()) continue;
                float top = ct.getTileY() + 1.0f;
                if (Math.abs(playerY - top) <= 0.08f
                        && playerX + colliderHalfW > ct.getTileX()
                        && playerX - colliderHalfW < ct.getTileX() + 1.0f) {
                    onPlayerStandOnTile(ct);
                }
            }
        }

        if (segAFrontActive) {
            segAFrontX += BRIDGE_FRONT_SPEED * dt;
            for (CollapsingTile ct : collapsingTiles) {
                if (ct.getStyle() == CollapsingTile.Style.ROOT_BRIDGE_A && ct.getTileX() <= segAFrontX) {
                    ct.trigger();
                }
            }
            if (segAFrontX > 86.0f) {
                segAFrontActive = false;
            }
        }

        if (segBFrontActive) {
            segBFrontX += BRIDGE_FRONT_SPEED * dt;
            for (CollapsingTile ct : collapsingTiles) {
                if (ct.getStyle() == CollapsingTile.Style.ROOT_BRIDGE_B && ct.getTileX() <= segBFrontX) {
                    ct.trigger();
                }
            }
            if (segBFrontX > 100.0f) {
                segBFrontActive = false;
            }
        }

        boolean solidityChanged = false;
        for (CollapsingTile ct : collapsingTiles) {
            ct.update(dt);
            if (ct.consumeSolidityChanged()) {
                solidityChanged = true;
            }
        }

        if (solidityChanged) {
            rebuildLiveSolids();
        }
        return solidityChanged;
    }

    public void onPlayerStandOnTile(CollapsingTile tile) {
        tile.trigger();
        if (tile.getStyle() == CollapsingTile.Style.ROOT_BRIDGE_A && !segAFrontActive) {
            segAFrontActive = true;
            segAFrontX = 56.0f;
            // Immediately trigger tile at front start
            for (CollapsingTile ct : collapsingTiles) {
                if (ct.getStyle() == CollapsingTile.Style.ROOT_BRIDGE_A && ct.getTileX() <= segAFrontX) {
                    ct.trigger();
                }
            }
        } else if (tile.getStyle() == CollapsingTile.Style.ROOT_BRIDGE_B && !segBFrontActive) {
            segBFrontActive = true;
            segBFrontX = 89.0f;
            for (CollapsingTile ct : collapsingTiles) {
                if (ct.getStyle() == CollapsingTile.Style.ROOT_BRIDGE_B && ct.getTileX() <= segBFrontX) {
                    ct.trigger();
                }
            }
        }
    }

    public boolean resetRoomCollapsibles(int roomIndex) {
        boolean changed = false;
        for (CollapsingTile ct : collapsingTiles) {
            if (ct.getRoomIndex() == roomIndex) {
                ct.reset();
                if (ct.consumeSolidityChanged()) {
                    changed = true;
                }
            }
        }
        if (roomIndex == 1) {
            segAFrontActive = false;
            segAFrontX = 56.0f;
            segBFrontActive = false;
            segBFrontX = 89.0f;
        }
        if (changed) {
            rebuildLiveSolids();
        }
        return changed;
    }

    public boolean isAnyBridgeCollapsing() {
        for (CollapsingTile ct : collapsingTiles) {
            if (ct.getRoomIndex() == 1 && ct.getState() != CollapsingTile.State.IDLE) {
                return true;
            }
        }
        return segAFrontActive || segBFrontActive;
    }

    public boolean isStandingOnCollapsingTile(float playerX, float playerY, float halfW) {
        for (CollapsingTile ct : collapsingTiles) {
            if (!ct.isSolid()) continue;
            float top = ct.getTileY() + 1.0f;
            if (Math.abs(playerY - top) <= 0.1f
                    && playerX + halfW > ct.getTileX()
                    && playerX - halfW < ct.getTileX() + 1.0f) {
                return true;
            }
        }
        return false;
    }

    public PrologueRoom findRoomAt(float x, float y) {
        for (PrologueRoom r : rooms) {
            if (r.contains(x, y)) return r;
        }
        for (PrologueRoom r : rooms) {
            if (x >= r.minX() && x < r.maxX()) return r;
        }
        return x < 0f ? rooms.get(0) : rooms.get(rooms.size() - 1);
    }

    public List<PrologueRoom> getRooms() { return Collections.unmodifiableList(rooms); }
    public List<StaticSolid> getStaticSolids() { return Collections.unmodifiableList(staticSolids); }
    public List<CollapsingTile> getCollapsingTiles() { return Collections.unmodifiableList(collapsingTiles); }
    public List<ISolid> getLiveSolids() { return Collections.unmodifiableList(liveSolids); }
    public List<Rectangle> getThornHazards() { return Collections.unmodifiableList(thornHazards); }
    public List<Rectangle> getWaterPools() { return Collections.unmodifiableList(waterPools); }
    public List<LightShaft> getLightShafts() { return Collections.unmodifiableList(lightShafts); }
    public List<PointAnchor> getMushrooms() { return Collections.unmodifiableList(mushrooms); }
    public List<PointAnchor> getCrystals() { return Collections.unmodifiableList(crystals); }
    public List<PointAnchor> getGlowBerries() { return Collections.unmodifiableList(glowBerries); }
    public List<VineAnchor> getVines() { return Collections.unmodifiableList(vines); }
    public List<PointAnchor> getMossTufts() { return Collections.unmodifiableList(mossTufts); }
    public List<DripSource> getDripSources() { return Collections.unmodifiableList(dripSources); }
    public boolean isSegAFrontActive() { return segAFrontActive; }
    public boolean isSegBFrontActive() { return segBFrontActive; }
}
