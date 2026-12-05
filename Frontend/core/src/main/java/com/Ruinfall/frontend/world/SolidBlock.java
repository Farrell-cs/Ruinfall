package com.Ruinfall.frontend.world;

import com.Ruinfall.frontend.core.ISolid;
import com.Ruinfall.frontend.systems.AssetManager;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;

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
        this.color = new Color(color);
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
        int baseSeedX = Math.round(bounds.x * 2.0f);
        int baseSeedY = Math.round(bounds.y * 2.0f);

        for (int r = 0; r < rows; r++) {
            boolean isBottom = (r == 0);
            boolean isTop = (r == rows - 1);
            float drawH = isTop ? cellH : (cellH + 0.002f);
            float ty = bounds.y + r * cellH;

            for (int c = 0; c < cols; c++) {
                boolean isLeft = (c == 0);
                boolean isRight = (c == cols - 1);
                float drawW = isRight ? cellW : (cellW + 0.002f);
                float tx = bounds.x + c * cellW;

                TextureRegion[] pool = selectTilePool(tileSet, rows, cols, isTop, isBottom, isLeft, isRight);
                int hash = ((baseSeedX + c) * 73856093) ^ ((baseSeedY + r) * 19349663);
                TextureRegion tile = pool[(hash >>> 4) % pool.length];
                batch.draw(tile, tx, ty, drawW, drawH);
            }
        }
        batch.setColor(prevBatchColor);
    }

    private static TextureRegion[] selectTilePool(
        AssetManager.TileSetSlice ts,
        int rows,
        int cols,
        boolean isTop,
        boolean isBottom,
        boolean isLeft,
        boolean isRight
    ) {
        if (rows == 1 && cols == 1) return ts.single;
        if (rows == 1) {
            if (isLeft) return ts.thinHLeft;
            if (isRight) return ts.thinHRight;
            return ts.thinHMid;
        }
        if (cols == 1) {
            if (isTop) return ts.thinVTop;
            if (isBottom) return ts.thinVBottom;
            return ts.thinVMid;
        }
        if (isTop && isLeft) return ts.topLeft;
        if (isTop && isRight) return ts.topRight;
        if (isBottom && isLeft) return ts.bottomLeft;
        if (isBottom && isRight) return ts.bottomRight;
        if (isTop) return ts.top;
        if (isBottom) return ts.bottom;
        if (isLeft) return ts.left;
        if (isRight) return ts.right;
        return ts.center;
    }
}
