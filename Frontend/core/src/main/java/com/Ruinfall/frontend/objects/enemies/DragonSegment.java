package com.Ruinfall.frontend.objects.enemies;

import com.Ruinfall.frontend.objects.Collidable;
import com.Ruinfall.frontend.objects.GameObject;
import com.Ruinfall.frontend.objects.Player;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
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
        render(batch, blockTexture, null, null, rotationDeg, false, hitFlashTimer, telegraphPulse, volcanicForm, 1.0f);
    }

    public void render(
        SpriteBatch batch,
        Texture blockTexture,
        TextureRegion bodyFrame,
        TextureRegion whiteBodyFrame,
        float tangentDeg,
        boolean uprightFront,
        float hitFlashTimer,
        float telegraphPulse,
        boolean volcanicForm,
        float tailTaperScale
    ) {
        if (!active || batch == null || (blockTexture == null && bodyFrame == null)) {
            return;
        }
        prevBatchColor.set(batch.getColor());
        float cx = getCenterX();
        float cy = getCenterY();
        float magmaPulse = volcanicForm ? (0.5f + 0.5f * MathUtils.sin(owner.getStateTime() * 8.5f + segmentIndex * 0.45f)) : 0f;

        if (bodyFrame != null) {
            float aspect = bodyFrame.getRegionWidth() / (float) Math.max(1, bodyFrame.getRegionHeight());
            float taper = uprightFront ? 1.0f : Math.max(0.45f, tailTaperScale);
            float drawH = height * (uprightFront ? 1.15f : 1.32f) * taper;
            float drawW = drawH * aspect;
            float drawRot = uprightFront ? 0f : FakeDragon.computeLeftFacingSpriteRotationDeg(tangentDeg);
            float scaleY = uprightFront ? 1f : (FakeDragon.shouldFlipLeftFacingSpriteY(tangentDeg) ? -1f : 1f);

            drawTintedBossSprite(
                batch,
                bodyFrame,
                whiteBodyFrame,
                cx,
                cy,
                drawW,
                drawH,
                drawRot,
                scaleY,
                hitFlashTimer,
                telegraphPulse,
                volcanicForm,
                magmaPulse
            );
            batch.setColor(prevBatchColor);
            return;
        }

        if (blockTexture == null) {
            batch.setColor(prevBatchColor);
            return;
        }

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

    public static void drawTintedBossSprite(
        SpriteBatch batch,
        TextureRegion frame,
        TextureRegion whiteFrame,
        float cx,
        float cy,
        float drawW,
        float drawH,
        float rotationDeg,
        float scaleY,
        float hitFlashTimer,
        float telegraphPulse,
        boolean volcanicForm,
        float magmaPulse
    ) {
        drawTintedBossSprite(
            batch, frame, whiteFrame,
            cx, cy, drawW, drawH,
            0.5f, 0.5f,
            rotationDeg, scaleY,
            hitFlashTimer, telegraphPulse, volcanicForm, magmaPulse
        );
    }

    public static void drawTintedBossSprite(
        SpriteBatch batch,
        TextureRegion frame,
        TextureRegion whiteFrame,
        float pivotX,
        float pivotY,
        float drawW,
        float drawH,
        float originXRatio,
        float originYRatio,
        float rotationDeg,
        float scaleY,
        float hitFlashTimer,
        float telegraphPulse,
        boolean volcanicForm,
        float magmaPulse
    ) {
        float originX = drawW * originXRatio;
        float originY = drawH * originYRatio;
        float drawX = pivotX - originX;
        float drawY = pivotY - originY;
        if (hitFlashTimer > 0f) {
            TextureRegion flashRegion = (whiteFrame != null) ? whiteFrame : frame;
            batch.setColor(Color.WHITE);
            batch.draw(flashRegion, drawX, drawY, originX, originY, drawW, drawH, 1f, scaleY, rotationDeg);
        } else if (volcanicForm) {
            batch.setColor(1.0f, 0.40f + 0.16f * magmaPulse, 0.20f + 0.08f * magmaPulse, 1.0f);
            batch.draw(frame, drawX, drawY, originX, originY, drawW, drawH, 1f, scaleY, rotationDeg);
            if (whiteFrame != null) {
                batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
                batch.setColor(0.95f, 0.20f + 0.16f * magmaPulse, 0.04f, 0.48f);
                batch.draw(whiteFrame, drawX, drawY, originX, originY, drawW, drawH, 1f, scaleY, rotationDeg);
                batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
            }
        } else if (telegraphPulse > 0f) {
            batch.setColor(
                MathUtils.lerp(1.0f, 0.65f, telegraphPulse * 0.55f),
                MathUtils.lerp(1.0f, 0.94f, telegraphPulse * 0.55f),
                1.0f,
                1.0f
            );
            batch.draw(frame, drawX, drawY, originX, originY, drawW, drawH, 1f, scaleY, rotationDeg);
        } else {
            batch.setColor(Color.WHITE);
            batch.draw(frame, drawX, drawY, originX, originY, drawW, drawH, 1f, scaleY, rotationDeg);
        }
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
