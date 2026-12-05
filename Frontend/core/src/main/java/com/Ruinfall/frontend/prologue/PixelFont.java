package com.Ruinfall.frontend.prologue;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;

import java.util.HashMap;
import java.util.Map;

/**
 * Crisp 3x5 bitmap pixel font drawn with 1-px quads using whitePixel texture.
 * Zero anti-aliasing; designed for 320x180 pixel space.
 */
public final class PixelFont {
    private static final Map<Character, int[]> GLYPHS = new HashMap<>();

    static {
        // Each glyph is 5 rows of 3-bit patterns (MSB = left pixel)
        put('A', 0b010, 0b101, 0b111, 0b101, 0b101);
        put('B', 0b110, 0b101, 0b110, 0b101, 0b110);
        put('C', 0b011, 0b100, 0b100, 0b100, 0b011);
        put('D', 0b110, 0b101, 0b101, 0b101, 0b110);
        put('E', 0b111, 0b100, 0b110, 0b100, 0b111);
        put('F', 0b111, 0b100, 0b110, 0b100, 0b100);
        put('G', 0b011, 0b100, 0b101, 0b101, 0b011);
        put('H', 0b101, 0b101, 0b111, 0b101, 0b101);
        put('I', 0b111, 0b010, 0b010, 0b010, 0b111);
        put('J', 0b001, 0b001, 0b001, 0b101, 0b010);
        put('K', 0b101, 0b101, 0b110, 0b101, 0b101);
        put('L', 0b100, 0b100, 0b100, 0b100, 0b111);
        put('M', 0b101, 0b111, 0b111, 0b101, 0b101);
        put('N', 0b110, 0b101, 0b101, 0b101, 0b101);
        put('O', 0b010, 0b101, 0b101, 0b101, 0b010);
        put('P', 0b110, 0b101, 0b110, 0b100, 0b100);
        put('Q', 0b010, 0b101, 0b101, 0b111, 0b011);
        put('R', 0b110, 0b101, 0b110, 0b101, 0b101);
        put('S', 0b011, 0b100, 0b010, 0b001, 0b110);
        put('T', 0b111, 0b010, 0b010, 0b010, 0b010);
        put('U', 0b101, 0b101, 0b101, 0b101, 0b111);
        put('V', 0b101, 0b101, 0b101, 0b101, 0b010);
        put('W', 0b101, 0b101, 0b111, 0b111, 0b101);
        put('X', 0b101, 0b101, 0b010, 0b101, 0b101);
        put('Y', 0b101, 0b101, 0b010, 0b010, 0b010);
        put('Z', 0b111, 0b001, 0b010, 0b100, 0b111);

        put('0', 0b111, 0b101, 0b101, 0b101, 0b111);
        put('1', 0b010, 0b110, 0b010, 0b010, 0b111);
        put('2', 0b111, 0b001, 0b111, 0b100, 0b111);
        put('3', 0b111, 0b001, 0b111, 0b001, 0b111);
        put('4', 0b101, 0b101, 0b111, 0b001, 0b001);
        put('5', 0b111, 0b100, 0b111, 0b001, 0b111);
        put('6', 0b111, 0b100, 0b111, 0b101, 0b111);
        put('7', 0b111, 0b001, 0b001, 0b010, 0b010);
        put('8', 0b111, 0b101, 0b111, 0b101, 0b111);
        put('9', 0b111, 0b101, 0b111, 0b001, 0b111);

        put(' ', 0b000, 0b000, 0b000, 0b000, 0b000);
        put('[', 0b110, 0b100, 0b100, 0b100, 0b110);
        put(']', 0b011, 0b001, 0b001, 0b001, 0b011);
        put('+', 0b000, 0b010, 0b111, 0b010, 0b000);
        put('-', 0b000, 0b000, 0b111, 0b000, 0b000);
        put('.', 0b000, 0b000, 0b000, 0b000, 0b010);
        put(':', 0b000, 0b010, 0b000, 0b010, 0b000);
        put('/', 0b001, 0b001, 0b010, 0b100, 0b100);
        put('%', 0b101, 0b001, 0b010, 0b100, 0b101);
        put('(', 0b010, 0b100, 0b100, 0b100, 0b010);
        put(')', 0b010, 0b001, 0b001, 0b001, 0b010);
        put('!', 0b010, 0b010, 0b010, 0b000, 0b010);
        put('?', 0b110, 0b001, 0b010, 0b000, 0b010);
        put(',', 0b000, 0b000, 0b000, 0b010, 0b100);
        // Arrows: '>' right, '<' left, '^' up, 'v' down
        put('>', 0b010, 0b001, 0b111, 0b001, 0b010);
        put('<', 0b010, 0b100, 0b111, 0b100, 0b010);
        put('^', 0b010, 0b111, 0b010, 0b010, 0b010);
        put('v', 0b010, 0b010, 0b010, 0b111, 0b010);
    }

    private PixelFont() {}

    private static void put(char c, int r0, int r1, int r2, int r3, int r4) {
        GLYPHS.put(c, new int[]{r0, r1, r2, r3, r4});
    }

    public static int measureWidth(String text, int scale) {
        if (text == null || text.isEmpty()) return 0;
        return (text.length() * 4 - 1) * scale;
    }

    public static void draw(SpriteBatch batch, Texture whitePixel, String text, float x, float y, int scale, Color color) {
        if (text == null || text.isEmpty() || whitePixel == null) return;
        String upper = text.toUpperCase();
        Color prev = batch.getColor();
        batch.setColor(color);
        float cursorX = Math.round(x);
        float baseY = Math.round(y);
        for (int i = 0; i < upper.length(); i++) {
            int[] rows = GLYPHS.getOrDefault(upper.charAt(i), GLYPHS.get(' '));
            for (int r = 0; r < 5; r++) {
                int bits = rows[r];
                int py = 4 - r; // y-up
                for (int c = 0; c < 3; c++) {
                    if (((bits >> (2 - c)) & 1) != 0) {
                        batch.draw(whitePixel, cursorX + c * scale, baseY + py * scale, scale, scale);
                    }
                }
            }
            cursorX += 4 * scale;
        }
        batch.setColor(prev);
    }

    public static void drawShadowed(SpriteBatch batch, Texture whitePixel, String text, float x, float y, int scale, Color color) {
        Color shadow = new Color(0.04f, 0.04f, 0.08f, color.a);
        draw(batch, whitePixel, text, x + scale, y - scale, scale, shadow);
        draw(batch, whitePixel, text, x, y, scale, color);
    }
}
