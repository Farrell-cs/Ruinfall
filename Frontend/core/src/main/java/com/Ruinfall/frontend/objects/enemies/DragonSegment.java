package com.Ruinfall.frontend.objects.enemies;

import com.Ruinfall.frontend.objects.Collidable;
import com.Ruinfall.frontend.objects.GameObject;
import com.Ruinfall.frontend.objects.Player;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;

/**
 * Trailing body segment of {@link FakeDragon} (Eocaecilia silhouette).
 * Routes all damage and collisions to the owner boss, supports white hit-flash,
 * and renders articulated front/hind limbs on anterior and posterior segments.
 */
public class DragonSegment extends GameObject {
    private static final Color NORMAL_LIMB_COLOR = new Color(0.28f, 0.16f, 0.22f, 1f);
    private final Color prevBatchColor = new Color();
    private final FakeDragon owner;
    private final int segmentIndex;
    private final boolean hasLimbs;
    private float rotationDeg;

    public DragonSegment(
        FakeDragon owner,
        int segmentIndex,
        float x,
        float y,
        float width,
        float height,
        Color color,
        boolean hasLimbs
    ) {
        super(x, y, width, height, 0f, color);
        this.owner = owner;
        this.segmentIndex = segmentIndex;
        this.hasLimbs = hasLimbs;
    }

    public boolean takeDamage(int damage) {
        return takeDamage(damage, FakeDragon.DamageSource.GENERIC, getCenterX(), getCenterY(), 0f, 1f);
    }

    public boolean takeDamage(
        int damage,
        FakeDragon.DamageSource source,
        float hitX,
        float hitY,
        float dirX,
        float dirY
    ) {
        if (owner == null || !active) {
            return false;
        }
        return owner.takeDamage(damage, source, hitX, hitY, dirX, dirY);
    }

    @Override
    public void onCollision(Collidable other) {
        if (!active || owner == null) {
            return;
        }
        if (other instanceof Player player) {
            owner.onSegmentCollision(this, player);
        }
    }

    public void render(SpriteBatch batch, Texture blockTexture, float hitFlashTimer, float telegraphPulse) {
        render(batch, blockTexture, hitFlashTimer, telegraphPulse, false);
    }

    public void render(SpriteBatch batch, Texture blockTexture, float hitFlashTimer, float telegraphPulse, boolean volcanicForm) {
        if (!active || batch == null || blockTexture == null) {
            return;
        }
        prevBatchColor.set(batch.getColor());
        float cx = getCenterX();
        float cy = getCenterY();
        float magmaPulse = volcanicForm ? (0.5f + 0.5f * MathUtils.sin(owner.getStateTime() * 8.5f + segmentIndex * 0.45f)) : 0f;

        // Render Eocaecilia front/hind limbs perpendicular to body rotation
        if (hasLimbs) {
            float rad = rotationDeg * MathUtils.degreesToRadians;
            float perpX = -MathUtils.sin(rad);
            float perpY = MathUtils.cos(rad);
            float stride = MathUtils.sin(owner.getStateTime() * 11.0f + segmentIndex * 1.4f) * 14f;
            float limbLen = width * 0.78f;
            float limbThick = width * 0.26f;

            if (hitFlashTimer > 0f) {
                batch.setColor(Color.WHITE);
            } else if (volcanicForm) {
                batch.setColor(0.95f, 0.28f + 0.22f * magmaPulse, 0.10f, 1f);
            } else {
                batch.setColor(NORMAL_LIMB_COLOR);
            }

            for (int side = -1; side <= 1; side += 2) {
                float lx = cx + perpX * (width * 0.42f * side);
                float ly = cy + perpY * (width * 0.42f * side);
                float angle = rotationDeg + (90f * side) + (stride * side);
                batch.draw(
                    blockTexture,
                    lx,
                    ly - limbThick * 0.5f,
                    0f,
                    limbThick * 0.5f,
                    limbLen,
                    limbThick,
                    1f, 1f,
                    angle,
                    0, 0,
                    blockTexture.getWidth(),
                    blockTexture.getHeight(),
                    false, false
                );
            }
        }

        // Segment body with hit-flash, Stage 3 volcanic molten crimson, or Stage 2 telegraph highlight
        if (hitFlashTimer > 0f) {
            batch.setColor(Color.WHITE);
        } else if (volcanicForm) {
            boolean even = (segmentIndex % 2 == 0);
            batch.setColor(
                even ? 0.96f : 0.78f,
                (even ? 0.20f : 0.12f) + 0.16f * magmaPulse,
                0.08f + 0.06f * magmaPulse,
                1.0f
            );
        } else if (telegraphPulse > 0f) {
            batch.setColor(
                MathUtils.lerp(color.r, 0.62f, telegraphPulse * 0.65f),
                MathUtils.lerp(color.g, 0.90f, telegraphPulse * 0.65f),
                MathUtils.lerp(color.b, 1.0f, telegraphPulse * 0.65f),
                1.0f
            );
        } else {
            batch.setColor(color);
        }

        batch.draw(
            blockTexture,
            x, y,
            width * 0.5f, height * 0.5f,
            width, height,
            1f, 1f,
            rotationDeg,
            0, 0,
            blockTexture.getWidth(),
            blockTexture.getHeight(),
            false, false
        );

        // Glowing magma fissure spine core when transformed into volcanic crimson form
        if (volcanicForm && hitFlashTimer <= 0f) {
            float coreW = width * 0.48f;
            float coreH = height * 0.48f;
            batch.setColor(1.0f, 0.55f + 0.35f * magmaPulse, 0.14f, 0.85f);
            batch.draw(
                blockTexture,
                cx - coreW * 0.5f, cy - coreH * 0.5f,
                coreW * 0.5f, coreH * 0.5f,
                coreW, coreH,
                1f, 1f,
                rotationDeg,
                0, 0,
                blockTexture.getWidth(),
                blockTexture.getHeight(),
                false, false
            );
        }
        batch.setColor(prevBatchColor);
    }

    public FakeDragon getOwner() {
        return owner;
    }

    public int getSegmentIndex() {
        return segmentIndex;
    }

    public boolean hasLimbs() {
        return hasLimbs;
    }

    public float getRotationDeg() {
        return rotationDeg;
    }

    public void setRotationDeg(float rotationDeg) {
        this.rotationDeg = rotationDeg;
    }

    public void setCenter(float cx, float cy) {
        this.x = cx - width * 0.5f;
        this.y = cy - height * 0.5f;
    }

    public float getCenterX() {
        return x + width * 0.5f;
    }

    public float getCenterY() {
        return y + height * 0.5f;
    }
}
