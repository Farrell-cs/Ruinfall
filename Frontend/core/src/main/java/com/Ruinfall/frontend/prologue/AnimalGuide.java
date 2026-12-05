package com.Ruinfall.frontend.prologue;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Base class for diegetic pixel-art cave animal guides (Glow-Frog, Cave Gecko, Crystal Moth).
 * Manages sprite frame allocation, proximity prompt triggers, chirp events, and transitions.
 */
public abstract class AnimalGuide {
    protected final List<Texture> ownedTextures = new ArrayList<>();
    protected final PromptBubble bubble = new PromptBubble();

    protected float x;
    protected float y;
    protected int facing = 1;
    protected float animTime = 0f;
    protected boolean promptShownOnce = false;
    protected boolean justPrompted = false;

    public AnimalGuide(float x, float y) {
        this.x = x;
        this.y = y;
    }

    protected Texture buildSprite(String[] rows, Map<Character, Color> pal) {
        if (Gdx.graphics == null) return null;
        int h = rows.length;
        int w = rows[0].length();
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        pm.setColor(0f, 0f, 0f, 0f);
        pm.fill();
        for (int py = 0; py < h; py++) {
            String row = rows[py];
            for (int px = 0; px < w; px++) {
                Color col = pal.get(row.charAt(px));
                if (col != null) {
                    pm.setColor(col);
                    pm.drawPixel(px, py);
                }
            }
        }
        Texture tex = new Texture(pm);
        tex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        pm.dispose();
        ownedTextures.add(tex);
        return tex;
    }

    public abstract void update(float dt, float playerX, float playerY, boolean slowMoActive, boolean crossedChasm);

    public abstract void render(SpriteBatch batch, PrologueArt art, Texture whitePixel, boolean gamepad);

    public void renderGlow(SpriteBatch batch, PrologueArt art) {
        art.drawGlow(batch, x, y + 0.5f, 3.0f, getGlowColor(), 0.45f);
    }

    protected abstract Color getGlowColor();

    public boolean consumeJustPrompted() {
        boolean v = justPrompted;
        justPrompted = false;
        return v;
    }

    public float getX() { return x; }
    public float getY() { return y; }

    public void dispose() {
        for (Texture t : ownedTextures) {
            if (t != null) t.dispose();
        }
        ownedTextures.clear();
    }
}
