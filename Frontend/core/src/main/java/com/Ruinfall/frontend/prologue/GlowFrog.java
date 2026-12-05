package com.Ruinfall.frontend.prologue;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;

import java.util.HashMap;
import java.util.Map;

/**
 * Room 1 & Room 2 guide: a 12x10 bioluminescent Glow-Frog with a pulsing teal throat sac.
 * - Room 1 (9, 5): hops rhythmically, prompts [JUMP] within 6 tiles, hops away at x > 34.
 * - Room 2 (52, 7): prompts [RUN] within 6 tiles, hops across bridge at x > 58 to settle at (108, 7).
 */
public class GlowFrog extends AnimalGuide {
    private enum Phase {
        ROOM1_IDLE,
        TRAVEL_TO_ROOM2,
        ROOM2_IDLE,
        TRAVEL_TO_EXIT,
        SETTLED
    }

    private final Texture[] frames = new Texture[4]; // idle, crouch, leap, land
    private Phase phase = Phase.ROOM1_IDLE;
    private float hopCycle = 0f;
    private float hopArcTimer = 0f;
    private float hopStartX, hopStartY, hopTargetX, hopTargetY;
    private float visualOffsetY = 0f;
    private int currentFrame = 0;

    public GlowFrog() {
        super(9.0f, 5.0f);
        buildFrames();
    }

    private void buildFrames() {
        Map<Character, Color> pal = new HashMap<>();
        pal.put('o', Color.valueOf("0e2228ff"));
        pal.put('g', ProloguePalette.MOSS_MID);
        pal.put('l', ProloguePalette.MOSS_LIGHT);
        pal.put('t', ProloguePalette.BIO_TEAL);
        pal.put('w', ProloguePalette.FLASH_WHITE);
        pal.put('e', ProloguePalette.HAIR_AMBER);

        // 12x10 idle
        frames[0] = buildSprite(new String[]{
            "............",
            "..ooo..ooo..",
            ".oewgoogweo.",
            ".oggggggggo.",
            "..ogttttgo..",
            ".oggttttggo.",
            "oggllllllggo",
            "ogggoooooggo",
            "o..o....o..o",
            "............"
        }, pal);

        // 12x10 crouch
        frames[1] = buildSprite(new String[]{
            "............",
            "............",
            "..ooo..ooo..",
            ".oewgoogweo.",
            ".oggggggggo.",
            "oggttttttggo",
            "ogllllllllgo",
            "ogggoooooggo",
            "oo.o....o.oo",
            "............"
        }, pal);

        // 12x10 leap
        frames[2] = buildSprite(new String[]{
            "..ooo..ooo..",
            ".oewgoogweo.",
            ".oggggggggo.",
            "..ogttttgo..",
            "..ogttttgo..",
            "..ogllllgo..",
            "..oggggggo..",
            ".oo..oo..oo.",
            "o..........o",
            "............"
        }, pal);

        // 12x10 land
        frames[3] = buildSprite(new String[]{
            "............",
            "..ooo..ooo..",
            ".oewgoogweo.",
            ".oggggggggo.",
            "..ogttttgo..",
            "oggllllllggo",
            "ogggoooooggo",
            "o.o......o.o",
            "............",
            "............"
        }, pal);
    }

    @Override
    public void update(float dt, float playerX, float playerY, boolean slowMoActive, boolean crossedChasm) {
        animTime += dt;
        boolean showPrompt = false;

        switch (phase) {
            case ROOM1_IDLE -> {
                updateIdleHop(dt);
                float dist = VectorDist(playerX, playerY, x, y);
                if (dist <= 6.0f && playerX <= 34.0f) {
                    bubble.setMode(PromptBubble.Mode.JUMP);
                    showPrompt = true;
                    if (!promptShownOnce) {
                        promptShownOnce = true;
                        justPrompted = true;
                    }
                }
                if (playerX > 34.0f) {
                    phase = Phase.TRAVEL_TO_ROOM2;
                    startParabolicTravel(52.0f, 7.0f);
                    promptShownOnce = false;
                }
            }
            case TRAVEL_TO_ROOM2 -> {
                if (updateParabolicTravel(dt, 1.35f, 3)) {
                    phase = Phase.ROOM2_IDLE;
                }
            }
            case ROOM2_IDLE -> {
                updateIdleHop(dt);
                float dist = VectorDist(playerX, playerY, x, y);
                if (dist <= 6.0f && playerX <= 58.0f) {
                    bubble.setMode(PromptBubble.Mode.RUN);
                    showPrompt = true;
                    if (!promptShownOnce) {
                        promptShownOnce = true;
                        justPrompted = true;
                    }
                }
                if (playerX > 58.0f) {
                    phase = Phase.TRAVEL_TO_EXIT;
                    startParabolicTravel(108.0f, 7.0f);
                }
            }
            case TRAVEL_TO_EXIT -> {
                if (updateParabolicTravel(dt, 1.85f, 4)) {
                    phase = Phase.SETTLED;
                }
            }
            case SETTLED -> {
                updateIdleHop(dt);
            }
        }

        bubble.update(dt, showPrompt);
    }

    private void updateIdleHop(float dt) {
        hopCycle = (hopCycle + dt) % 1.2f;
        if (hopCycle < 0.72f) {
            currentFrame = 0;
            visualOffsetY = 0f;
        } else if (hopCycle < 0.85f) {
            currentFrame = 1;
            visualOffsetY = 0f;
        } else if (hopCycle < 1.08f) {
            currentFrame = 2;
            float t = (hopCycle - 0.85f) / 0.23f;
            visualOffsetY = 4f * t * (1f - t) * 0.75f;
        } else {
            currentFrame = 3;
            visualOffsetY = 0f;
        }
    }

    private void startParabolicTravel(float tx, float ty) {
        hopStartX = x;
        hopStartY = y;
        hopTargetX = tx;
        hopTargetY = ty;
        hopArcTimer = 0f;
        facing = tx >= x ? 1 : -1;
    }

    private boolean updateParabolicTravel(float dt, float duration, int hops) {
        hopArcTimer += dt;
        float t = MathUtils.clamp(hopArcTimer / duration, 0f, 1f);
        x = MathUtils.lerp(hopStartX, hopTargetX, t);
        float baseY = MathUtils.lerp(hopStartY, hopTargetY, t);
        float hopPhase = (t * hops) % 1.0f;
        visualOffsetY = 4f * hopPhase * (1f - hopPhase) * 2.2f;
        y = baseY;
        currentFrame = hopPhase < 0.75f ? 2 : 3;
        if (t >= 1f) {
            x = hopTargetX;
            y = hopTargetY;
            visualOffsetY = 0f;
            currentFrame = 0;
            return true;
        }
        return false;
    }

    @Override
    public void render(SpriteBatch batch, PrologueArt art, Texture whitePixel, boolean gamepad) {
        Texture tex = frames[currentFrame];
        if (tex != null) {
            float w = 12.0f / 8.0f;
            float h = 10.0f / 8.0f;
            float dx = PrologueCamera.snapToPixel(x - w * 0.5f);
            float dy = PrologueCamera.snapToPixel(y + visualOffsetY);
            batch.setColor(Color.WHITE);
            if (facing < 0) {
                batch.draw(tex, dx + w, dy, -w, h);
            } else {
                batch.draw(tex, dx, dy, w, h);
            }
        }
        bubble.render(batch, whitePixel, x, y + visualOffsetY + 1.1f, gamepad);
    }

    @Override
    protected Color getGlowColor() {
        return ProloguePalette.BIO_TEAL;
    }

    private static float VectorDist(float x1, float y1, float x2, float y2) {
        float dx = x1 - x2;
        float dy = y1 - y2;
        return (float) Math.sqrt(dx * dx + dy * dy);
    }
}
