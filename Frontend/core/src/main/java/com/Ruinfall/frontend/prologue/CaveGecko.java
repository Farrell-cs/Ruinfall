package com.Ruinfall.frontend.prologue;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;

import java.util.HashMap;
import java.util.Map;

/**
 * Room 3 guide: a 6x12 bioluminescent Cave Gecko clinging vertically to Wall B (x=128.6),
 * scurrying between y=14 and y=20, displaying [GRAB] + up/down, and exiting into Room 4
 * at (154.5, 37) once player y > 25.
 */
public class CaveGecko extends AnimalGuide {
    private enum Phase {
        WALL_IDLE,
        SCURRY_TO_ROOM4,
        SETTLED
    }

    private final Texture[] frames = new Texture[3];
    private Phase phase = Phase.WALL_IDLE;
    private float travelTimer = 0f;
    private float startX, startY;

    public CaveGecko() {
        super(128.6f, 16.5f);
        buildFrames();
    }

    private void buildFrames() {
        Map<Character, Color> pal = new HashMap<>();
        pal.put('o', Color.valueOf("121e2cff"));
        pal.put('b', ProloguePalette.BIO_VIOLET);
        pal.put('t', ProloguePalette.BIO_TEAL);
        pal.put('s', ProloguePalette.FLASH_WHITE);

        // 6x12 vertical wall pose frames
        frames[0] = buildSprite(new String[]{
            "..oo..",
            ".otto.",
            "ootbto",
            "o.bb.o",
            "..bb..",
            ".obbo.",
            "o.bb.o",
            "..bt..",
            ".obbo.",
            "..oo..",
            "...o..",
            "..o..."
        }, pal);

        frames[1] = buildSprite(new String[]{
            "..oo..",
            ".otto.",
            ".obbt.",
            "o.bb.o",
            "..bt..",
            ".obbo.",
            "..bb.o",
            "o.bt..",
            ".obbo.",
            "..oo..",
            "..o...",
            "...o.."
        }, pal);

        frames[2] = buildSprite(new String[]{
            "..oo..",
            ".otto.",
            ".tbbo.",
            "o.bb..",
            "..bb.o",
            ".obbo.",
            "o.bt..",
            "..bb.o",
            ".obbo.",
            "..oo..",
            "...o..",
            "....o."
        }, pal);
    }

    @Override
    public void update(float dt, float playerX, float playerY, boolean slowMoActive, boolean crossedChasm) {
        animTime += dt;
        boolean showPrompt = false;

        switch (phase) {
            case WALL_IDLE -> {
                // Scurry gently up & down along Wall B (y 14..20)
                y = 17.0f + MathUtils.sin(animTime * 1.4f) * 2.8f;
                float dx = playerX - x;
                float dy = playerY - y;
                float dist = (float) Math.sqrt(dx * dx + dy * dy);
                if (dist <= 6.5f && playerY <= 25.0f) {
                    bubble.setMode(PromptBubble.Mode.GRAB);
                    showPrompt = true;
                    if (!promptShownOnce) {
                        promptShownOnce = true;
                        justPrompted = true;
                    }
                }
                if (playerY > 25.0f) {
                    phase = Phase.SCURRY_TO_ROOM4;
                    startX = x;
                    startY = y;
                    travelTimer = 0f;
                }
            }
            case SCURRY_TO_ROOM4 -> {
                travelTimer += dt;
                float t = MathUtils.clamp(travelTimer / 1.4f, 0f, 1f);
                if (t < 0.45f) {
                    float st = t / 0.45f;
                    x = MathUtils.lerp(startX, 134.0f, st);
                    y = MathUtils.lerp(startY, 37.5f, st);
                } else {
                    float st = (t - 0.45f) / 0.55f;
                    x = MathUtils.lerp(134.0f, 154.5f, st);
                    y = MathUtils.lerp(37.5f, 37.0f, st);
                }
                if (t >= 1f) {
                    x = 154.5f;
                    y = 37.0f;
                    phase = Phase.SETTLED;
                }
            }
            case SETTLED -> {
                // Settled quietly on Room 4 entry floor
            }
        }

        bubble.update(dt, showPrompt);
    }

    @Override
    public void render(SpriteBatch batch, PrologueArt art, Texture whitePixel, boolean gamepad) {
        int f = ((int) (animTime * 8.0f)) % 3;
        Texture tex = frames[phase == Phase.SETTLED ? 0 : f];
        if (tex != null) {
            float w = 6.0f / 8.0f;
            float h = 12.0f / 8.0f;
            batch.setColor(Color.WHITE);
            batch.draw(tex, PrologueCamera.snapToPixel(x - w * 0.5f), PrologueCamera.snapToPixel(y), w, h);
        }
        bubble.render(batch, whitePixel, x - 1.4f, y + 1.4f, gamepad);
    }

    @Override
    protected Color getGlowColor() {
        return ProloguePalette.BIO_VIOLET;
    }
}
