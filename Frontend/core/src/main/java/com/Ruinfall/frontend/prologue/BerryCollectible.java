package com.Ruinfall.frontend.prologue;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;

/**
 * Secret Glowing Cave Berry collectible in Room 4.
 * Bobs at its anchor, trails behind the protagonist's hair with a ~0.15s lag on touch,
 * collects once grounded on non-collapsing solid ground for 0.25s, and resets on death.
 * Headless-safe.
 */
public class BerryCollectible {
    public enum State {
        IDLE,
        FOLLOWING,
        COLLECTED
    }

    private final float anchorX;
    private final float anchorY;
    private final Rectangle pickupBox;

    private State state = State.IDLE;
    private float x;
    private float y;
    private float animTime = 0f;
    private float groundedHoldTimer = 0f;
    private float popupTimer = 0f;
    private float popupX = 0f;
    private float popupY = 0f;
    private boolean justPickedUp = false;
    private boolean justCollected = false;

    public BerryCollectible(float anchorX, float anchorY) {
        this.anchorX = anchorX;
        this.anchorY = anchorY;
        this.x = anchorX;
        this.y = anchorY;
        this.pickupBox = new Rectangle(anchorX - 0.65f, anchorY - 0.65f, 1.3f, 1.3f);
    }

    public void update(float dt, Rectangle playerHitbox, float followTargetX, float followTargetY,
                       boolean playerGrounded, boolean standingOnCollapsing) {
        animTime += dt;
        justPickedUp = false;
        justCollected = false;
        if (popupTimer > 0f) {
            popupTimer = Math.max(0f, popupTimer - dt);
            popupY += 1.5f * dt;
        }

        if (state == State.IDLE) {
            x = anchorX;
            y = anchorY + MathUtils.sin(animTime * 3.0f) * 0.22f;
            if (playerHitbox != null && playerHitbox.overlaps(pickupBox)) {
                state = State.FOLLOWING;
                groundedHoldTimer = 0f;
                justPickedUp = true;
            }
        } else if (state == State.FOLLOWING) {
            float lagAlpha = Math.min(1.0f, dt / 0.15f);
            x = MathUtils.lerp(x, followTargetX, lagAlpha);
            y = MathUtils.lerp(y, followTargetY, lagAlpha);

            if (playerGrounded && !standingOnCollapsing) {
                groundedHoldTimer += dt;
                if (groundedHoldTimer >= 0.25f) {
                    state = State.COLLECTED;
                    justCollected = true;
                    popupTimer = 1.0f;
                    popupX = x;
                    popupY = y + 0.6f;
                }
            } else {
                groundedHoldTimer = 0f;
            }
        }
    }

    public void resetOnDeath() {
        if (state != State.COLLECTED) {
            state = State.IDLE;
            x = anchorX;
            y = anchorY;
            groundedHoldTimer = 0f;
            justPickedUp = false;
            justCollected = false;
        }
    }

    public void render(SpriteBatch batch, PrologueArt art, Texture whitePixel) {
        if (state != State.COLLECTED && art != null) {
            int frame = ((int) (animTime * 4.0f)) % 2;
            Texture tex = art.getBerryFrame(frame);
            if (tex != null) {
                float w = 10.0f / 8.0f;
                float h = 10.0f / 8.0f;
                batch.setColor(Color.WHITE);
                batch.draw(tex, PrologueCamera.snapToPixel(x - w * 0.5f), PrologueCamera.snapToPixel(y - h * 0.5f), w, h);
            }
        }

        if (popupTimer > 0f && whitePixel != null) {
            final float px = 1.0f / 8.0f;
            float a = MathUtils.clamp(popupTimer, 0f, 1f);
            batch.setColor(ProloguePalette.GLOW_PINK.r, ProloguePalette.GLOW_PINK.g, ProloguePalette.GLOW_PINK.b, a);
            // Draw tiny pixel "+1"
            float sx = PrologueCamera.snapToPixel(popupX - 0.5f);
            float sy = PrologueCamera.snapToPixel(popupY);
            // '+'
            batch.draw(whitePixel, sx + px, sy, px, 3 * px);
            batch.draw(whitePixel, sx, sy + px, 3 * px, px);
            // '1'
            batch.draw(whitePixel, sx + 5 * px, sy, px, 4 * px);
            batch.draw(whitePixel, sx + 4 * px, sy + 3 * px, px, px);
            batch.setColor(Color.WHITE);
        }
    }

    public State getState() { return state; }
    public boolean isCollected() { return state == State.COLLECTED; }
    public boolean isVisibleInWorld() { return state != State.COLLECTED; }
    public float getX() { return x; }
    public float getY() { return y; }
    public boolean consumeJustPickedUp() { boolean v = justPickedUp; justPickedUp = false; return v; }
    public boolean consumeJustCollected() { boolean v = justCollected; justCollected = false; return v; }
}
