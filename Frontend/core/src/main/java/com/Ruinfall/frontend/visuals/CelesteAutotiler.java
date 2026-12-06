package com.Ruinfall.frontend.visuals;

/**
 * Exact implementation of Celeste's ForegroundTiles.xml 3x3 autotiler rules
 * (<Tileset id="z" path="template">, id="g" reflection, id="h" grass ignores="*").
 *
 * Returns a (col, row) pair in the 6x15 tileset grid (48x120 px, 8x8 per tile):
 * - cols 0..3, rows 0..14: 4 randomized variants for each outer edge/corner shape
 * - col 4, rows 0..14: 15 inner-corner shapes
 * - col 5, rows 0..11: 12 "padding" transition tiles (1 tile inside an outer crust)
 * - col 5, rows 12..14: 3 deep "center" interior tiles
 */
public final class CelesteAutotiler {

    public static final byte EMPTY = 0;
    public static final byte REFLECTION = 1; // id="g"
    public static final byte GRASS = 2;      // id="h" (ignores="*")

    private CelesteAutotiler() {}

    private static boolean isSolidFor(byte[][] grid, int w, int h, int x, int y, byte selfType, boolean ignoreOthers) {
        if (x < 0 || x >= w || y < 0 || y >= h) {
            return true; // treat out-of-bounds as solid like Celeste's Autotiler
        }
        byte t = grid[x][y];
        if (t == EMPTY) return false;
        if (ignoreOthers) return t == selfType;
        return true;
    }

    /**
     * Computes (col << 8) | row for tile (x, y) in a Y-up grid.
     * Note: Celeste XML masks are top-to-bottom (row0=y+1, row1=y, row2=y-1).
     */
    public static int resolveTile(byte[][] grid, int w, int h, int x, int y) {
        byte self = grid[x][y];
        if (self == EMPTY) return -1;
        boolean ignoreOthers = (self == GRASS);

        // 3x3 neighborhood (Y-up: N is y+1, S is y-1)
        boolean nw = isSolidFor(grid, w, h, x - 1, y + 1, self, ignoreOthers);
        boolean n  = isSolidFor(grid, w, h, x,     y + 1, self, ignoreOthers);
        boolean ne = isSolidFor(grid, w, h, x + 1, y + 1, self, ignoreOthers);
        boolean ww = isSolidFor(grid, w, h, x - 1, y,     self, ignoreOthers);
        boolean ee = isSolidFor(grid, w, h, x + 1, y,     self, ignoreOthers);
        boolean sw = isSolidFor(grid, w, h, x - 1, y - 1, self, ignoreOthers);
        boolean s  = isSolidFor(grid, w, h, x,     y - 1, self, ignoreOthers);
        boolean se = isSolidFor(grid, w, h, x + 1, y - 1, self, ignoreOthers);

        int hash = Math.abs(x * 73856093 ^ y * 19349663);
        int variant4 = hash & 3;

        // 15 outer edge / corner masks (cols 0..3)
        if (!n &&  ww &&  ee &&  s) return pack(variant4, 0);  // x0x-111-x1x (top edge)
        if ( n &&  ww &&  ee && !s) return pack(variant4, 1);  // x1x-111-x0x (bottom edge)
        if ( n && !ww &&  ee &&  s) return pack(variant4, 2);  // x1x-011-x1x (left edge)
        if ( n &&  ww && !ee &&  s) return pack(variant4, 3);  // x1x-110-x1x (right edge)

        if (!n &&  ww &&  ee && !s) return pack(variant4, 4);  // x0x-111-x0x (horizontal bridge)
        if ( n && !ww && !ee &&  s) return pack(variant4, 5);  // x1x-010-x1x (vertical pillar)
        if (!n && !ww && !ee &&  s) return pack(variant4, 6);  // x0x-010-x1x (pillar top)
        if ( n && !ww && !ee && !s) return pack(variant4, 7);  // x1x-010-x0x (pillar bottom)
        if (!n && !ww &&  ee && !s) return pack(variant4, 8);  // x0x-011-x0x (left tip)
        if (!n &&  ww && !ee && !s) return pack(variant4, 9);  // x0x-110-x0x (right tip)
        if (!n && !ww && !ee && !s) return pack(variant4, 10); // x0x-010-x0x (single isolated tile)

        if (!n && !ww &&  ee &&  s) return pack(variant4, 11); // x0x-011-x1x (top-left outer corner)
        if (!n &&  ww && !ee &&  s) return pack(variant4, 12); // x0x-110-x1x (top-right outer corner)
        if ( n && !ww &&  ee && !s) return pack(variant4, 13); // x1x-011-x0x (bottom-left outer corner)
        if ( n &&  ww && !ee && !s) return pack(variant4, 14); // x1x-110-x0x (bottom-right outer corner)

        // All 4 cardinals are solid -> check 15 inner-corner masks (col 4)
        if ( nw &&  ne &&  sw && !se) return pack(4, 0);
        if ( nw && !ne &&  sw &&  se) return pack(4, 1);
        if ( nw &&  ne && !sw &&  se) return pack(4, 2);
        if (!nw &&  ne &&  sw &&  se) return pack(4, 3);

        if ( nw && !ne &&  sw && !se) return pack(4, 4);
        if (!nw && !ne &&  sw &&  se) return pack(4, 5);
        if (!nw &&  ne && !sw &&  se) return pack(4, 6);
        if ( nw &&  ne && !sw && !se) return pack(4, 7);

        if (!nw && !ne &&  sw && !se) return pack(4, 8);
        if (!nw && !ne && !sw &&  se) return pack(4, 9);
        if (!nw &&  ne && !sw && !se) return pack(4, 10);
        if ( nw && !ne && !sw && !se) return pack(4, 11);
        if (!nw && !ne && !sw && !se) return pack(4, 12);
        if ( nw && !ne && !sw &&  se) return pack(4, 13);
        if (!nw &&  ne &&  sw && !se) return pack(4, 14);

        // Fully surrounded 3x3 -> check 2-tile radius for Celeste's "padding" vs "center"
        boolean nearAir = !isSolidFor(grid, w, h, x, y + 2, self, ignoreOthers)
                || !isSolidFor(grid, w, h, x, y - 2, self, ignoreOthers)
                || !isSolidFor(grid, w, h, x - 2, y, self, ignoreOthers)
                || !isSolidFor(grid, w, h, x + 2, y, self, ignoreOthers);

        if (nearAir) {
            return pack(5, hash % 12); // padding: col 5, rows 0..11
        }
        return pack(5, 12 + (hash % 3)); // center: col 5, rows 12..14
    }

    public static boolean needsGrassOverlay(byte[][] grid, int w, int h, int x, int y) {
        if (grid[x][y] != GRASS) return false;
        return !isSolidFor(grid, w, h, x, y + 1, GRASS, true);
    }

    public static int unpackCol(int packed) { return (packed >> 8) & 0xFF; }
    public static int unpackRow(int packed) { return packed & 0xFF; }
    private static int pack(int col, int row) { return (col << 8) | row; }
}
