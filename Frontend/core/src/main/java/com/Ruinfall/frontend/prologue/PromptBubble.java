package com.Ruinfall.frontend.prologue;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;

/**
 * Diegetic crisp pixel-art speech bubble displaying a key-cap icon (auto-switching
 * between Keyboard and Gamepad labels) and a tiny ~7x7 looping pixel mini-animation.
 */
public class PromptBubble {
    public enum Mode {
        NONE,
        JUMP,
        RUN,
        GRAB,
        DASH
    }

    private Mode mode = Mode.NONE;
    private float openProgress = 0f;
    private float animTime = 0f;

    public void setMode(Mode mode) {
        this.mode = mode != null ? mode : Mode.NONE;
    }

    public Mode getMode() {
        return mode;
    }

    public void update(float dt, boolean visible) {
        animTime += dt;
        float target = (visible && mode != Mode.NONE) ? 1.0f : 0.0f;
        float rate = visible ? 7.5f : 9.0f;
        openProgress = MathUtils.clamp(openProgress + Math.signum(target - openProgress) * Math.min(Math.abs(target - openProgress), rate * dt), 0f, 1f);
    }

    public boolean isVisible() {
        return openProgress > 0.05f && mode != Mode.NONE;
    }

    public void render(SpriteBatch batch, Texture whitePixel, float anchorX, float anchorY, boolean gamepad) {
        if (!isVisible() || whitePixel == null) return;
        final float px = 1.0f / 8.0f;

        String keyLabel;
        String actionLabel;
        switch (mode) {
            case JUMP -> {
                keyLabel = gamepad ? "[A]" : "[Z]";
                actionLabel = "JUMP";
            }
            case RUN -> {
                keyLabel = "[>]";
                actionLabel = "RUN";
            }
            case GRAB -> {
                keyLabel = gamepad ? "[RT]" : "[C]";
                actionLabel = "^v";
            }
            case DASH -> {
                keyLabel = gamepad ? "[X]" : "[X]";
                actionLabel = ">DASH";
            }
            default -> {
                return;
            }
        }

        // Measure pixel dimensions inside 320x180 world
        int textW = PixelFont.measureWidth(keyLabel, 1) + 3 + PixelFont.measureWidth(actionLabel, 1);
        int boxW = Math.max(28, textW + 14);
        int boxH = 17;

        float scale = openProgress;
        int scaledW = Math.max(4, Math.round(boxW * scale));
        int scaledH = Math.max(4, Math.round(boxH * scale));

        float bx = PrologueCamera.snapToPixel(anchorX - (scaledW * 0.5f) * px);
        float by = PrologueCamera.snapToPixel(anchorY + 0.6f);

        // Dark border + indigo fill + crisp tail
        batch.setColor(ProloguePalette.BIO_TEAL);
        batch.draw(whitePixel, bx - px, by - px, (scaledW + 2) * px, (scaledH + 2) * px);
        batch.setColor(ProloguePalette.BG_DEEP);
        batch.draw(whitePixel, bx, by, scaledW * px, scaledH * px);

        // Tail triangle (3x2 pixels centered)
        float tailX = PrologueCamera.snapToPixel(anchorX - px);
        batch.setColor(ProloguePalette.BIO_TEAL);
        batch.draw(whitePixel, tailX, by - 2 * px, 2 * px, px);
        batch.draw(whitePixel, tailX + px * 0.5f, by - 3 * px, px, px);

        if (scale < 0.75f) {
            batch.setColor(Color.WHITE);
            return;
        }

        // Draw key-cap badge + text + 7x7 mini-animation via 320x180 pixel grid coordinates
        // Note: PixelFont.draw treats x,y in whatever units batch uses; for 1px = 1/8 unit we draw directly in pixel quads
        float contentX = bx + 2 * px;
        float contentY = by + 9 * px;
        drawMiniText(batch, whitePixel, keyLabel, contentX, contentY, px, ProloguePalette.HAIR_AMBER);
        drawMiniText(batch, whitePixel, actionLabel, contentX + (PixelFont.measureWidth(keyLabel, 1) + 2) * px, contentY, px, ProloguePalette.FLASH_WHITE);

        // 7x7 mini looping animation on right side of lower strip
        float animX = bx + (boxW - 9) * px;
        float animY = by + 2 * px;
        drawMiniAnim(batch, whitePixel, animX, animY, px);
        batch.setColor(Color.WHITE);
    }

    private void drawMiniAnim(SpriteBatch batch, Texture whitePixel, float ax, float ay, float px) {
        int frame = ((int) (animTime * 5.0f)) % 4;
        if (mode == Mode.JUMP) {
            // Tiny floor + leaping 2x3 figure
            batch.setColor(ProloguePalette.MOSS_MID);
            batch.draw(whitePixel, ax, ay, 7 * px, px);
            int dy = (frame == 1) ? 3 : (frame == 2 ? 4 : (frame == 3 ? 2 : 1));
            int h = (frame == 0) ? 2 : 3;
            batch.setColor(ProloguePalette.HAIR_CORAL);
            batch.draw(whitePixel, ax + 2 * px, ay + dy * px, 2 * px, h * px);
        } else if (mode == Mode.RUN) {
            batch.setColor(ProloguePalette.MOSS_MID);
            batch.draw(whitePixel, ax, ay, 7 * px, px);
            int fx = frame * 1;
            batch.setColor(ProloguePalette.HAIR_CORAL);
            batch.draw(whitePixel, ax + (1 + fx) * px, ay + px, 2 * px, 3 * px);
        } else if (mode == Mode.GRAB) {
            // Vertical wall + climbing figure moving up/down
            batch.setColor(ProloguePalette.LIME_MID);
            batch.draw(whitePixel, ax + 5 * px, ay, 2 * px, 7 * px);
            int cy = (frame < 2) ? (1 + frame * 2) : (5 - frame);
            batch.setColor(ProloguePalette.BIO_TEAL);
            batch.draw(whitePixel, ax + 3 * px, ay + cy * px, 2 * px, 3 * px);
        } else if (mode == Mode.DASH) {
            // Horizontal zip + cyan afterimage dot
            int fx = frame + 1;
            batch.setColor(ProloguePalette.HAIR_CYAN);
            batch.draw(whitePixel, ax + Math.max(0, fx - 1) * px, ay + 2 * px, 2 * px, 2 * px);
            batch.setColor(ProloguePalette.FLASH_WHITE);
            batch.draw(whitePixel, ax + (fx + 1) * px, ay + 2 * px, 2 * px, 3 * px);
        }
    }

    private void drawMiniText(SpriteBatch batch, Texture whitePixel, String text, float wx, float wy, float px, Color col) {
        // Render 3x5 bitmap glyphs scaled to exact 1-px (1/8 world unit) squares
        String upper = text.toUpperCase();
        batch.setColor(col);
        float cursorX = wx;
        for (int i = 0; i < upper.length(); i++) {
            int[] rows = getGlyph(upper.charAt(i));
            for (int r = 0; r < 5; r++) {
                int bits = rows[r];
                int py = 4 - r;
                for (int c = 0; c < 3; c++) {
                    if (((bits >> (2 - c)) & 1) != 0) {
                        batch.draw(whitePixel, cursorX + c * px, wy + py * px, px, px);
                    }
                }
            }
            cursorX += 4 * px;
        }
    }

    private static int[] getGlyph(char c) {
        return switch (c) {
            case 'A' -> new int[]{0b010, 0b101, 0b111, 0b101, 0b101};
            case 'B' -> new int[]{0b110, 0b101, 0b110, 0b101, 0b110};
            case 'C' -> new int[]{0b011, 0b100, 0b100, 0b100, 0b011};
            case 'D' -> new int[]{0b110, 0b101, 0b101, 0b101, 0b110};
            case 'E' -> new int[]{0b111, 0b100, 0b110, 0b100, 0b111};
            case 'G' -> new int[]{0b011, 0b100, 0b101, 0b101, 0b011};
            case 'H' -> new int[]{0b101, 0b101, 0b111, 0b101, 0b101};
            case 'J' -> new int[]{0b001, 0b001, 0b001, 0b101, 0b010};
            case 'M' -> new int[]{0b101, 0b111, 0b111, 0b101, 0b101};
            case 'N' -> new int[]{0b110, 0b101, 0b101, 0b101, 0b101};
            case 'P' -> new int[]{0b110, 0b101, 0b110, 0b100, 0b100};
            case 'R' -> new int[]{0b110, 0b101, 0b110, 0b101, 0b101};
            case 'S' -> new int[]{0b011, 0b100, 0b010, 0b001, 0b110};
            case 'T' -> new int[]{0b111, 0b010, 0b010, 0b010, 0b010};
            case 'U' -> new int[]{0b101, 0b101, 0b101, 0b101, 0b111};
            case 'X' -> new int[]{0b101, 0b101, 0b010, 0b101, 0b101};
            case 'Z' -> new int[]{0b111, 0b001, 0b010, 0b100, 0b111};
            case '[' -> new int[]{0b110, 0b100, 0b100, 0b100, 0b110};
            case ']' -> new int[]{0b011, 0b001, 0b001, 0b001, 0b011};
            case '>' -> new int[]{0b010, 0b001, 0b111, 0b001, 0b010};
            case '^' -> new int[]{0b010, 0b111, 0b010, 0b010, 0b010};
            case 'V' -> new int[]{0b010, 0b010, 0b010, 0b111, 0b010};
            default -> new int[]{0b000, 0b000, 0b000, 0b000, 0b000};
        };
    }
}
