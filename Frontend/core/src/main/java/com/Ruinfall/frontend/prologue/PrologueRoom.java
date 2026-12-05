package com.Ruinfall.frontend.prologue;

import com.badlogic.gdx.math.Rectangle;

/**
 * Discrete camera and checkpoint room within the Bioluminescent Cave Prologue.
 */
public class PrologueRoom {
    public final int index;
    public final String name;
    public final Rectangle bounds;
    public final float spawnX;
    public final float spawnY;

    public PrologueRoom(int index, String name, float x, float y, float width, float height, float spawnX, float spawnY) {
        this.index = index;
        this.name = name;
        this.bounds = new Rectangle(x, y, width, height);
        this.spawnX = spawnX;
        this.spawnY = spawnY;
    }

    public boolean contains(float x, float y) {
        return x >= bounds.x && x < bounds.x + bounds.width
            && y >= bounds.y && y < bounds.y + bounds.height;
    }

    public float minX() { return bounds.x; }
    public float maxX() { return bounds.x + bounds.width; }
    public float minY() { return bounds.y; }
    public float maxY() { return bounds.y + bounds.height; }
}
