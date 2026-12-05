package com.Ruinfall.frontend.prologue;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;

import java.util.HashMap;
import java.util.Map;

/**
 * Room 4 guide: a 10x8 Crystal Moth with glowing cyan/white wings.
 * - Starts fluttering at (160, 40)
 * - Moves to (175.5, 41) over the chasm during slow-motion Dash Awakening and shows [DASH] prompt
 * - Flies to (228, 40) once player crosses the chasm (crossedChasm == true).
 */
public class CrystalMoth extends AnimalGuide {
    private final Texture[] frames = new Texture[3];
    private float targetX = 160.0f;
    private float targetY = 40.0f;
    private float baseX = 160.0f;
    private float baseY = 40.0f;

    public CrystalMoth() {
        super(160.0f, 40.0f);
        buildFrames();
    }

    private void buildFrames() {
        Map<Character, Color> pal = new HashMap<>();
        pal.put('o', Color.valueOf("102638ff"));
        pal.put('c', ProloguePalette.HAIR_CYAN);
        pal.put('t', ProloguePalette.BIO_TEAL);
        pal.put('w', ProloguePalette.FLASH_WHITE);

        // 10x8 wings up
        frames[0] = buildSprite(new String[]{
            ".oo....oo.",
            "ocwo..owco",
            "octo..otco",
            ".ocwoowco.",
            "..oooooo..",
            "...otwo...",
            "....oo....",
            ".........."
        }, pal);

        // 10x8 wings mid
        frames[1] = buildSprite(new String[]{
            "..........",
            "oo......oo",
            "ocwoooowco",
            "octctwctco",
            "oooccccooo",
            "...oooo...",
            "..........",
            ".........."
        }, pal);

        // 10x8 wings down
        frames[2] = buildSprite(new String[]{
            "..........",
            "....oo....",
            "...otwo...",
            "..oooooo..",
            ".ocwoowco.",
            "octo..otco",
            "ocwo..owco",
            ".oo....oo."
        }, pal);
    }

    @Override
    public void update(float dt, float playerX, float playerY, boolean slowMoActive, boolean crossedChasm) {
        animTime += dt;

        if (crossedChasm) {
            targetX = 228.0f;
            targetY = 40.0f;
        } else if (slowMoActive) {
            targetX = 175.5f;
            targetY = 41.0f;
        } else {
            targetX = 160.0f;
            targetY = 40.0f;
        }

        // Smooth glide toward target (use unscaled feel speed even in slowmo)
        float step = Math.min(1f, dt * 6.5f);
        baseX = MathUtils.lerp(baseX, targetX, step);
        baseY = MathUtils.lerp(baseY, targetY, step);
        x = baseX + MathUtils.cos(animTime * 2.2f) * 0.35f;
        y = baseY + MathUtils.sin(animTime * 3.6f) * 0.45f;

        boolean showPrompt = slowMoActive && !crossedChasm;
        if (showPrompt) {
            bubble.setMode(PromptBubble.Mode.DASH);
            if (!promptShownOnce) {
                promptShownOnce = true;
                justPrompted = true;
            }
        } else if (!slowMoActive) {
            promptShownOnce = false;
        }

        bubble.update(dt, showPrompt);
    }

    @Override
    public void render(SpriteBatch batch, PrologueArt art, Texture whitePixel, boolean gamepad) {
        int f = ((int) (animTime * 10.0f)) % 3;
        Texture tex = frames[f];
        if (tex != null) {
            float w = 10.0f / 8.0f;
            float h = 8.0f / 8.0f;
            batch.setColor(Color.WHITE);
            batch.draw(tex, PrologueCamera.snapToPixel(x - w * 0.5f), PrologueCamera.snapToPixel(y - h * 0.5f), w, h);
        }
        bubble.render(batch, whitePixel, x, y + 0.6f, gamepad);
    }

    @Override
    protected Color getGlowColor() {
        return ProloguePalette.HAIR_CYAN;
    }
}
