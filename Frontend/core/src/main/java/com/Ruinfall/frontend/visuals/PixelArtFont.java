package com.Ruinfall.frontend.visuals;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

import java.util.HashMap;
import java.util.Map;

/**
 * Crisp programmatic 5x7 pixel-art bitmap font atlas generated entirely via LibGDX {@link Pixmap}
 * with {@link Texture.TextureFilter#Nearest} filtering (zero external assets, zero anti-aliasing).
 *
 * Designed for authentic Celeste-style {@code BirdTutorialGui} speech bubbles, keycaps, HUD labels,
 * and room banners at clean integer pixel scales.
 */
public class PixelArtFont {

    public static final int GLYPH_W = 5;
    public static final int GLYPH_H = 7;
    public static final int ADVANCE_X = 6; // 5px glyph + 1px kerning

    private static final int CELL_W = 6;
    private static final int CELL_H = 8;
    private static final int ATLAS_COLS = 16;

    private final Texture atlasTexture;
    private final Map<Character, TextureRegion> glyphs = new HashMap<>();
    private final Color tempColor = new Color();

    private static final String[][] RAW_GLYPHS = {
            // Letters A-Z (5x7)
            {"A", ".###.", "#...#", "#...#", "#####", "#...#", "#...#", "#...#"},
            {"B", "####.", "#...#", "#...#", "####.", "#...#", "#...#", "####."},
            {"C", ".####", "#....", "#....", "#....", "#....", "#....", ".####"},
            {"D", "####.", "#...#", "#...#", "#...#", "#...#", "#...#", "####."},
            {"E", "#####", "#....", "#....", "####.", "#....", "#....", "#####"},
            {"F", "#####", "#....", "#....", "####.", "#....", "#....", "#...."},
            {"G", ".####", "#....", "#....", "#..##", "#...#", "#...#", ".###."},
            {"H", "#...#", "#...#", "#...#", "#####", "#...#", "#...#", "#...#"},
            {"I", ".###.", "..#..", "..#..", "..#..", "..#..", "..#..", ".###."},
            {"J", "..###", "...#.", "...#.", "...#.", "#..#.", "#..#.", ".##.."},
            {"K", "#...#", "#..#.", "#.#..", "##...", "#.#..", "#..#.", "#...#"},
            {"L", "#....", "#....", "#....", "#....", "#....", "#....", "#####"},
            {"M", "#...#", "##.##", "#.#.#", "#...#", "#...#", "#...#", "#...#"},
            {"N", "#...#", "##..#", "#.#.#", "#..##", "#...#", "#...#", "#...#"},
            {"O", ".###.", "#...#", "#...#", "#...#", "#...#", "#...#", ".###."},
            {"P", "####.", "#...#", "#...#", "####.", "#....", "#....", "#...."},
            {"Q", ".###.", "#...#", "#...#", "#...#", "#.#.#", "#..#.", ".##.#"},
            {"R", "####.", "#...#", "#...#", "####.", "#.#..", "#..#.", "#...#"},
            {"S", ".####", "#....", "#....", ".###.", "....#", "....#", "####."},
            {"T", "#####", "..#..", "..#..", "..#..", "..#..", "..#..", "..#.."},
            {"U", "#...#", "#...#", "#...#", "#...#", "#...#", "#...#", ".###."},
            {"V", "#...#", "#...#", "#...#", "#...#", "#...#", ".#.#.", "..#.."},
            {"W", "#...#", "#...#", "#...#", "#...#", "#.#.#", "##.##", "#...#"},
            {"X", "#...#", "#...#", ".#.#.", "..#..", ".#.#.", "#...#", "#...#"},
            {"Y", "#...#", "#...#", ".#.#.", "..#..", "..#..", "..#..", "..#.."},
            {"Z", "#####", "....#", "...#.", "..#..", ".#...", "#....", "#####"},

            // Digits 0-9 (5x7)
            {"0", ".###.", "#..##", "#.#.#", "#.#.#", "##..#", "#...#", ".###."},
            {"1", "..#..", ".##..", "..#..", "..#..", "..#..", "..#..", ".###."},
            {"2", ".###.", "#...#", "....#", "..##.", ".#...", "#....", "#####"},
            {"3", "####.", "....#", "....#", ".###.", "....#", "....#", "####."},
            {"4", "#...#", "#...#", "#...#", "#####", "....#", "....#", "....#"},
            {"5", "#####", "#....", "####.", "....#", "....#", "#...#", ".###."},
            {"6", ".###.", "#....", "####.", "#...#", "#...#", "#...#", ".###."},
            {"7", "#####", "....#", "...#.", "..#..", ".#...", ".#...", ".#..."},
            {"8", ".###.", "#...#", "#...#", ".###.", "#...#", "#...#", ".###."},
            {"9", ".###.", "#...#", "#...#", ".####", "....#", "....#", ".###."},

            // Punctuation & connectors
            {"/", "....#", "...#.", "...#.", "..#..", ".#...", ".#...", "#...."},
            {"+", ".....", "..#..", "..#..", "#####", "..#..", "..#..", "....."},
            {"-", ".....", ".....", ".....", "#####", ".....", ".....", "....."},
            {":", ".....", "..#..", "..#..", ".....", "..#..", "..#..", "....."},
            {".", ".....", ".....", ".....", ".....", ".....", "..#..", "..#.."},
            {",", ".....", ".....", ".....", ".....", "..#..", "..#..", ".#..."},
            {"!", "..#..", "..#..", "..#..", "..#..", "..#..", ".....", "..#.."},
            {"?", ".###.", "#...#", "....#", "..##.", "..#..", ".....", "..#.."},
            {"'", "..#..", "..#..", ".#...", ".....", ".....", ".....", "....."},
            {"[", ".###.", ".#...", ".#...", ".#...", ".#...", ".#...", ".###."},
            {"]", ".###.", "...#.", "...#.", "...#.", "...#.", "...#.", ".###."},
            {"(", "...#.", "..#..", ".#...", ".#...", ".#...", "..#..", "...#."},
            {")", ".#...", "..#..", "...#.", "...#.", "...#.", "..#..", ".#..."},
            {"_", ".....", ".....", ".....", ".....", ".....", ".....", "#####"},
            {"%", "##..#", "##.#.", "..#..", "..#..", ".#.##", "#..##", "....."},
            {"#", ".#.#.", "#####", ".#.#.", ".#.#.", "#####", ".#.#.", "....."},
            {"&", ".##..", "#..#.", ".##..", ".#.#.", "#..#.", "#..#.", ".##.#"},
            {"|", "..#..", "..#..", "..#..", "..#..", "..#..", "..#..", "..#.."},
            {"*", ".....", "#.#.#", ".###.", "#####", ".###.", "#.#.#", "....."},
            {"\"", ".#.#.", ".#.#.", ".....", ".....", ".....", ".....", "....."},
            {"@", ".###.", "#...#", "#.###", "#.#.#", "#.###", "#....", ".###."},
            {"=", ".....", ".....", "#####", ".....", "#####", ".....", "....."},
            {"\u2014", ".....", ".....", ".....", "#####", ".....", ".....", "....."},

            // Directional arrows (< > ^ v and Unicode arrows)
            {"<", "....#", "..##.", "##...", "##...", "##...", "..##.", "....#"},
            {">", "#....", ".##..", "...##", "...##", "...##", ".##..", "#...."},
            {"^", "..#..", ".###.", "#####", "..#..", "..#..", "..#..", "..#.."},
            {"v", "..#..", "..#..", "..#..", "..#..", "#####", ".###.", "..#.."},
            {"\u2190", "..#..", ".#...", "#####", ".#...", "..#..", ".....", "....."},
            {"\u2192", "..#..", "...#.", "#####", "...#.", "..#..", ".....", "....."},
            {"\u2191", "..#..", ".###.", "#####", "..#..", "..#..", "..#..", "....."},
            {"\u2193", "..#..", "..#..", "..#..", "#####", ".###.", "..#..", "....."},

            // Space
            {" ", ".....", ".....", ".....", ".....", ".....", ".....", "....."}
    };

    public PixelArtFont() {
        int count = RAW_GLYPHS.length;
        int rows = (count + ATLAS_COLS - 1) / ATLAS_COLS;
        int atlasW = ATLAS_COLS * CELL_W;
        int atlasH = rows * CELL_H;

        Pixmap pm = new Pixmap(atlasW, atlasH, Pixmap.Format.RGBA8888);
        pm.setColor(0, 0, 0, 0);
        pm.fill();
        pm.setColor(Color.WHITE);

        for (int i = 0; i < count; i++) {
            int col = i % ATLAS_COLS;
            int row = i / ATLAS_COLS;
            int ox = col * CELL_W;
            int oy = row * CELL_H;
            String[] def = RAW_GLYPHS[i];
            for (int gy = 0; gy < GLYPH_H; gy++) {
                String line = def[gy + 1];
                for (int gx = 0; gx < GLYPH_W; gx++) {
                    if (line.charAt(gx) == '#') {
                        pm.drawPixel(ox + gx, oy + gy);
                    }
                }
            }
        }

        atlasTexture = new Texture(pm);
        atlasTexture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        pm.dispose();

        for (int i = 0; i < count; i++) {
            int col = i % ATLAS_COLS;
            int row = i / ATLAS_COLS;
            int ox = col * CELL_W;
            int oy = row * CELL_H;
            char ch = RAW_GLYPHS[i][0].charAt(0);
            glyphs.put(ch, new TextureRegion(atlasTexture, ox, oy, GLYPH_W, GLYPH_H));
        }
    }

    /**
     * Exact pixel width of {@code text} at the given pixel scale (e.g. 2f = 2x2 screen pixels per font texel).
     */
    public float measureWidth(String text, float pixelScale) {
        if (text == null || text.isEmpty()) return 0f;
        int len = text.length();
        return (len * ADVANCE_X - 1) * pixelScale;
    }

    /**
     * Exact pixel height of one line of text at {@code pixelScale}.
     */
    public float getLineHeight(float pixelScale) {
        return GLYPH_H * pixelScale;
    }

    /**
     * Draws {@code text} with bottom-left origin at {@code (x, y)}, snapped to integer screen pixels.
     */
    public void draw(SpriteBatch batch, String text, float x, float y, float pixelScale, Color color) {
        if (batch == null || text == null || text.isEmpty() || pixelScale <= 0f) return;
        float prevColorBits = batch.getPackedColor();
        batch.setColor(color);
        drawGlyphRun(batch, text, Math.round(x), Math.round(y), pixelScale);
        batch.setPackedColor(prevColorBits);
    }

    /**
     * Draws {@code text} with a crisp 1-texel drop shadow at {@code (+scale, -scale)}.
     */
    public void drawWithShadow(SpriteBatch batch, String text, float x, float y, float pixelScale,
                               Color color, Color shadowColor) {
        if (batch == null || text == null || text.isEmpty() || pixelScale <= 0f) return;
        float sx = Math.round(x);
        float sy = Math.round(y);
        float step = Math.max(1f, Math.round(pixelScale));
        float prevColorBits = batch.getPackedColor();

        batch.setColor(shadowColor);
        drawGlyphRun(batch, text, sx + step, sy - step, pixelScale);

        batch.setColor(color);
        drawGlyphRun(batch, text, sx, sy, pixelScale);

        batch.setPackedColor(prevColorBits);
    }

    /**
     * Draws {@code text} with a crisp 1-texel dark pixel outline (4-directional + drop shadow corner)
     * matching Celeste's high-contrast pixel-art typography.
     */
    public void drawOutlined(SpriteBatch batch, String text, float x, float y, float pixelScale,
                             Color color, Color outlineColor) {
        if (batch == null || text == null || text.isEmpty() || pixelScale <= 0f) return;
        float sx = Math.round(x);
        float sy = Math.round(y);
        float step = Math.max(1f, Math.round(pixelScale));
        float prevColorBits = batch.getPackedColor();

        batch.setColor(outlineColor);
        drawGlyphRun(batch, text, sx - step, sy, pixelScale);
        drawGlyphRun(batch, text, sx + step, sy, pixelScale);
        drawGlyphRun(batch, text, sx, sy - step, pixelScale);
        drawGlyphRun(batch, text, sx, sy + step, pixelScale);
        drawGlyphRun(batch, text, sx + step, sy - step, pixelScale);

        batch.setColor(color);
        drawGlyphRun(batch, text, sx, sy, pixelScale);

        batch.setPackedColor(prevColorBits);
    }

    /**
     * Convenience overload taking RGBA floats directly (avoids per-frame Color allocations).
     */
    public void draw(SpriteBatch batch, String text, float x, float y, float pixelScale,
                     float r, float g, float b, float a) {
        tempColor.set(r, g, b, a);
        draw(batch, text, x, y, pixelScale, tempColor);
    }

    private void drawGlyphRun(SpriteBatch batch, String text, float startX, float startY, float pixelScale) {
        float w = GLYPH_W * pixelScale;
        float h = GLYPH_H * pixelScale;
        float adv = ADVANCE_X * pixelScale;
        float curX = startX;

        for (int i = 0; i < text.length(); i++) {
            char raw = text.charAt(i);
            char c = (raw >= 'a' && raw <= 'z') ? Character.toUpperCase(raw) : raw;
            TextureRegion region = glyphs.get(c);
            if (region == null) {
                region = glyphs.get(' ');
            }
            if (c != ' ' && region != null) {
                batch.draw(region, curX, startY, w, h);
            }
            curX += adv;
        }
    }

    public void dispose() {
        if (atlasTexture != null) {
            atlasTexture.dispose();
        }
    }
}
