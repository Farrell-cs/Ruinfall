package com.Ruinfall.frontend.world;

import com.Ruinfall.frontend.core.ISolid;
import com.Ruinfall.frontend.systems.AssetManager;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;

import java.util.List;

public class SolidBlock implements ISolid {
    private final Rectangle bounds;
    private final Vector2 liftSpeed = new Vector2();
    private final Color color;
    private final Color prevBatchColor = new Color();
    private boolean breakable = false;

    public SolidBlock(float x, float y, float width, float height, Color color) {
        this(x, y, width, height, color, false);
    }

    public SolidBlock(float x, float y, float width, float height, Color color, boolean breakable) {
        this.bounds = new Rectangle(x, y, width, height);
        this.color = (color != null) ? new Color(color) : new Color(Color.WHITE);
        this.breakable = breakable;
    }

    public boolean isBreakable() {
        return breakable;
    }

    public void setBreakable(boolean breakable) {
        this.breakable = breakable;
    }

    @Override
    public Rectangle getBounds() {
        return bounds;
    }

    @Override
    public Vector2 getLiftSpeed() {
        return liftSpeed;
    }

    public void render(SpriteBatch batch, Texture texture) {
        prevBatchColor.set(batch.getColor());
        batch.setColor(color);
        batch.draw(texture, bounds.x, bounds.y, bounds.width, bounds.height);
        batch.setColor(prevBatchColor);
    }

    /**
     * Tiles clean 8x8 foreground tileset regions across this solid's bounds according to
     * edge/corner/interior position, with zero per-frame heap allocations and clean fallback
     * when tileset sprites are not loaded.
     */
    public void renderTiled(
        SpriteBatch batch,
        Texture fallbackTexture,
        AssetManager.TileSetSlice tileSet,
        Color tint,
        float tileWorldSize
    ) {
        renderTiled(batch, fallbackTexture, tileSet, tint, tileWorldSize, null, null);
    }

    /**
     * Neighbor-aware variant of {@link #renderTiled(SpriteBatch, Texture, AssetManager.TileSetSlice, Color, float)}:
     * suppresses interior seams between flush-touching {@link SolidBlock}s, renders concave inner
     * corners where blocks step down, and fills surrounded interior cells strictly with solid inner
     * tiles (col 5, rows 12..14) without allocating heap objects.
     */
    public void renderTiled(
        SpriteBatch batch,
        Texture fallbackTexture,
        AssetManager.TileSetSlice tileSet,
        Color tint,
        float tileWorldSize,
        List<SolidBlock> neighborSolids,
        Rectangle outerBounds
    ) {
        if (batch == null) return;
        if (tileSet == null) {
            render(batch, fallbackTexture);
            return;
        }

        prevBatchColor.set(batch.getColor());
        Color effTint = (tint != null) ? tint : Color.WHITE;
        batch.setColor(effTint);

        float unit = Math.max(0.25f, tileWorldSize);
        int cols = Math.max(1, Math.round(bounds.width / unit));
        int rows = Math.max(1, Math.round(bounds.height / unit));
        float cellW = bounds.width / cols;
        float cellH = bounds.height / rows;

        for (int r = 0; r < rows; r++) {
            boolean isTop = (r == rows - 1);
            float drawH = isTop ? cellH : (cellH + 0.002f);
            float ty = bounds.y + r * cellH;

            for (int c = 0; c < cols; c++) {
                boolean isRight = (c == cols - 1);
                float drawW = isRight ? cellW : (cellW + 0.002f);
                float tx = bounds.x + c * cellW;

                int packed = resolveBlockCellCoord(this, c, r, cols, rows, neighborSolids, outerBounds);
                TextureRegion tile = tileSet.getTile(unpackCol(packed), unpackRow(packed));
                batch.draw(tile, tx, ty, drawW, drawH);
            }
        }
        batch.setColor(prevBatchColor);
    }

    public static int unpackCol(int packed) {
        return (packed >> 8) & 0xFF;
    }

    public static int unpackRow(int packed) {
        return packed & 0xFF;
    }

    /**
     * Resolves a cell's packed (col << 8) | row coordinate inside a standard 6x15 Celeste foreground
     * tileset using the 3x3 solid neighborhood of cell (c, r) within {@code self}.
     */
    public static int resolveBlockCellCoord(
        SolidBlock self,
        int c,
        int r,
        int cols,
        int rows,
        List<SolidBlock> neighborSolids,
        Rectangle outerBounds
    ) {
        Rectangle b = self.getBounds();
        int seedX = Math.round(b.x * 2.0f) + c;
        int seedY = Math.round(b.y * 2.0f) + r;

        if (c > 0 && c < cols - 1 && r > 0 && r < rows - 1) {
            return resolveTileGridCoord(true, true, true, true, true, true, true, true, seedX, seedY);
        }

        float cellW = b.width / Math.max(1, cols);
        float cellH = b.height / Math.max(1, rows);
        float cx = b.x + (c + 0.5f) * cellW;
        float cy = b.y + (r + 0.5f) * cellH;

        boolean n  = isCellNeighborSolid(self, c,     r + 1, cols, rows, cx,         cy + cellH, neighborSolids, outerBounds);
        boolean s  = isCellNeighborSolid(self, c,     r - 1, cols, rows, cx,         cy - cellH, neighborSolids, outerBounds);
        boolean w  = isCellNeighborSolid(self, c - 1, r,     cols, rows, cx - cellW, cy,         neighborSolids, outerBounds);
        boolean e  = isCellNeighborSolid(self, c + 1, r,     cols, rows, cx + cellW, cy,         neighborSolids, outerBounds);
        boolean nw = (c > 0 && r < rows - 1) || isCellNeighborSolid(self, c - 1, r + 1, cols, rows, cx - cellW, cy + cellH, neighborSolids, outerBounds);
        boolean ne = (c < cols - 1 && r < rows - 1) || isCellNeighborSolid(self, c + 1, r + 1, cols, rows, cx + cellW, cy + cellH, neighborSolids, outerBounds);
        boolean sw = (c > 0 && r > 0) || isCellNeighborSolid(self, c - 1, r - 1, cols, rows, cx - cellW, cy - cellH, neighborSolids, outerBounds);
        boolean se = (c < cols - 1 && r > 0) || isCellNeighborSolid(self, c + 1, r - 1, cols, rows, cx + cellW, cy - cellH, neighborSolids, outerBounds);

        return resolveTileGridCoord(nw, n, ne, w, e, sw, s, se, seedX, seedY);
    }

    private static boolean isCellNeighborSolid(
        SolidBlock self,
        int nc,
        int nr,
        int cols,
        int rows,
        float px,
        float py,
        List<SolidBlock> neighborSolids,
        Rectangle outerBounds
    ) {
        if (nc >= 0 && nc < cols && nr >= 0 && nr < rows) {
            return true;
        }
        if (neighborSolids == null) {
            return false;
        }
        if (outerBounds != null && (px < outerBounds.x || px > outerBounds.x + outerBounds.width
            || py < outerBounds.y || py > outerBounds.y + outerBounds.height)) {
            return true;
        }
        for (int i = 0, size = neighborSolids.size(); i < size; i++) {
            SolidBlock other = neighborSolids.get(i);
            if (other == null || other == self || other.isOneWay()) continue;
            Rectangle ob = other.getBounds();
            if (px >= ob.x - 0.001f && px <= ob.x + ob.width + 0.001f
                && py >= ob.y - 0.001f && py <= ob.y + ob.height + 0.001f) {
                return true;
            }
        }
        return false;
    }

    /**
     * Exact Celeste 6x15 foreground tileset mask resolver:
     * - Outer edges & corners on exposed faces -> cols 0..3, rows 0..14
     * - Concave inner corners where all 4 cardinals touch solid -> col 4, rows 0..14
     * - Deep surrounded interior cells -> col 5, rows 12..14 (clean solid fill, never repeating rims)
     */
    public static int resolveTileGridCoord(
        boolean nw, boolean n, boolean ne,
        boolean w,             boolean e,
        boolean sw, boolean s, boolean se,
        int seedX, int seedY
    ) {
        int hash = (seedX * 73856093) ^ (seedY * 19349663);
        int v = hash & 3;

        if (!n &&  w &&  e &&  s) return (v << 8) | 0;
        if ( n &&  w &&  e && !s) return (v << 8) | 1;
        if ( n && !w &&  e &&  s) return (v << 8) | 2;
        if ( n &&  w && !e &&  s) return (v << 8) | 3;

        if (!n &&  w &&  e && !s) return (v << 8) | 4;
        if ( n && !w && !e &&  s) return (v << 8) | 5;
        if (!n && !w && !e &&  s) return (v << 8) | 6;
        if ( n && !w && !e && !s) return (v << 8) | 7;
        if (!n && !w &&  e && !s) return (v << 8) | 8;
        if (!n &&  w && !e && !s) return (v << 8) | 9;
        if (!n && !w && !e && !s) return (v << 8) | 10;

        if (!n && !w &&  e &&  s) return (v << 8) | 11;
        if (!n &&  w && !e &&  s) return (v << 8) | 12;
        if ( n && !w &&  e && !s) return (v << 8) | 13;
        if ( n &&  w && !e && !s) return (v << 8) | 14;

        if ( nw &&  ne &&  sw && !se) return (4 << 8) | 0;
        if ( nw && !ne &&  sw &&  se) return (4 << 8) | 1;
        if ( nw &&  ne && !sw &&  se) return (4 << 8) | 2;
        if (!nw &&  ne &&  sw &&  se) return (4 << 8) | 3;

        if ( nw && !ne &&  sw && !se) return (4 << 8) | 4;
        if (!nw && !ne &&  sw &&  se) return (4 << 8) | 5;
        if (!nw &&  ne && !sw &&  se) return (4 << 8) | 6;
        if ( nw &&  ne && !sw && !se) return (4 << 8) | 7;

        if (!nw && !ne &&  sw && !se) return (4 << 8) | 8;
        if (!nw && !ne && !sw &&  se) return (4 << 8) | 9;
        if (!nw &&  ne && !sw && !se) return (4 << 8) | 10;
        if ( nw && !ne && !sw && !se) return (4 << 8) | 11;
        if (!nw && !ne && !sw && !se) return (4 << 8) | 12;
        if ( nw && !ne && !sw &&  se) return (4 << 8) | 13;
        if (!nw &&  ne &&  sw && !se) return (4 << 8) | 14;

        int centerRow = 12 + ((hash >>> 4) % 3);
        return (5 << 8) | centerRow;
    }
}
