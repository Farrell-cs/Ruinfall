package com.Ruinfall.frontend.objects.Interactables;

import com.Ruinfall.frontend.objects.items.ItemType;
import com.Ruinfall.frontend.objects.patterns.BreakBehavior;
import com.Ruinfall.frontend.states.SwingState;
import com.Ruinfall.frontend.systems.AssetManager;
import com.Ruinfall.frontend.systems.GameEventBus;
import com.Ruinfall.frontend.visuals.EffectManager;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;

/**
 * Stage 3 destructible crystal support pillar that powers the FakeDragon barrier field.
 * Extends {@link Rock} (own HP, swing/bomb/barrel interaction) but never drops items, never slides
 * from knockback, and emits dedicated hit-flash / shatter VFX events.
 */
public class ShieldPillar extends Rock {
    public static final int DEFAULT_HP = 3;
    public static final float DEFAULT_WIDTH = 1.3f;
    public static final float DEFAULT_HEIGHT = 3.0f;

    private float hitFlashTimer = 0f;
    private final Color prevBatchColor = new Color();

    public ShieldPillar(float x, float baseY) {
        super(x, baseY, DEFAULT_WIDTH, DEFAULT_HEIGHT, DEFAULT_HP, ItemType.LIFE, new Color(0.40f, 0.74f, 0.96f, 1f));
        // Pillars publish their own VFX events instead of the generic Rock break events.
        setBreakBehavior(new BreakBehavior() {
            @Override
            public void onHit(Rock rock, int damage) {
            }

            @Override
            public void onDestroy(Rock rock) {
            }
        });
    }

    @Override
    public void update(float delta) {
        super.update(delta);
        if (hitFlashTimer > 0f) {
            hitFlashTimer = Math.max(0f, hitFlashTimer - delta);
        }
    }

    @Override
    public void onSwingHit(SwingState.SwingDirection direction, int facingDir) {
        if (!active) return;
        takeHit(1);
    }

    @Override
    public void takeHit(int damage) {
        if (!active || damage <= 0) return;
        health = Math.max(0, health - damage);
        hitFlashTimer = 0.14f;

        EffectManager.PointPayload hitPoint = new EffectManager.PointPayload(getCenterX(), getCenterY());
        if (health <= 0) {
            GameEventBus.getInstance().publish(GameEventBus.GameEvent.SHIELD_PILLAR_SHATTERED, hitPoint);
            destroy();
        } else {
            GameEventBus.getInstance().publish(GameEventBus.GameEvent.SHIELD_PILLAR_HIT, hitPoint);
        }
    }

    @Override
    protected void spawnDrops() {
        drops.clear();
    }

    @Override
    public void reset() {
        super.reset();
        hitFlashTimer = 0f;
    }

    public float getCenterX() {
        return x + width * 0.5f;
    }

    public float getCenterY() {
        return y + height * 0.5f;
    }

    public float getHitFlashTimer() {
        return hitFlashTimer;
    }

    public float getHealthRatio() {
        return initialHealth > 0 ? health / (float) initialHealth : 0f;
    }

    public static float computeGemAnimationTime(float stateTime, float x) {
        float base = Float.isFinite(stateTime) ? Math.max(0f, stateTime) : 0f;
        float phase = Math.abs(x * 0.19f);
        return base + (Float.isFinite(phase) ? phase : 0f);
    }

    public float getGemCenterX() {
        return getCenterX();
    }

    public float getGemCenterY() {
        float ratio = getHealthRatio();
        float hover = MathUtils.sin(stateTime * 3.6f + x * 0.5f) * 0.08f;
        return y + height * (0.44f + 0.52f * ratio) + 0.36f + hover;
    }

    @Override
    public void render(SpriteBatch batch, Texture blockTexture) {
        if (!active || batch == null) return;
        prevBatchColor.set(batch.getColor());
        float pulse = 0.5f + 0.5f * MathUtils.sin(stateTime * 3.4f + x);
        float ratio = getHealthRatio();
        boolean flashing = hitFlashTimer > 0f;

        TextureRegion[] rockRegions = AssetManager.getInstance().getRockRegions();
        if (rockRegions != null && rockRegions.length >= 6) {
            if (blockTexture != null) {
                float haloW = width * (2.2f + 0.22f * pulse);
                float haloH = height * (1.28f + 0.08f * pulse);
                batch.setColor(0.58f, 0.54f, 1.0f, (0.14f + 0.10f * pulse) * (0.5f + 0.5f * ratio));
                batch.draw(blockTexture, getCenterX() - haloW * 0.5f, getCenterY() - haloH * 0.5f, haloW, haloH);

                // Central glowing crystal energy core behind stacked stones
                batch.setColor(flashing ? Color.WHITE : color);
                batch.draw(blockTexture, getCenterX() - width * 0.14f, y + height * 0.12f, width * 0.28f, height * (0.72f * (0.45f + 0.55f * ratio)));
            }

            // Cycle to smaller / more fractured rock variants as HP drops (3 -> 2 -> 1)
            float tint = flashing ? 1.0f : MathUtils.lerp(0.68f, 0.96f, ratio);
            if (flashing) {
                batch.setColor(Color.WHITE);
            } else {
                batch.setColor(tint * 0.78f, tint * 0.88f, Math.min(1f, tint * 1.06f), 1.0f);
            }
            if (health >= 3) {
                drawRockSegment(batch, rockRegions[5], y, width * 1.15f, height * 0.42f);
                drawRockSegment(batch, rockRegions[4], y + height * 0.30f, width * 0.96f, height * 0.36f);
                drawRockSegment(batch, rockRegions[0], y + height * 0.58f, width * 0.80f, height * 0.32f);
            } else if (health == 2) {
                drawRockSegment(batch, rockRegions[4], y, width * 1.10f, height * 0.40f);
                drawRockSegment(batch, rockRegions[1], y + height * 0.28f, width * 0.86f, height * 0.34f);
            } else {
                drawRockSegment(batch, rockRegions[2], y, width * 0.94f, height * 0.38f);
            }

            renderCrystalFocus(batch, blockTexture, pulse, ratio, flashing);
            batch.setColor(prevBatchColor);
            return;
        }

        if (blockTexture == null) {
            batch.setColor(prevBatchColor);
            return;
        }

        // Soft energy halo (stronger when healthy)
        float haloW = width * (2.1f + 0.2f * pulse);
        float haloH = height * (1.25f + 0.06f * pulse);
        batch.setColor(0.58f, 0.54f, 1.0f, (0.10f + 0.08f * pulse) * (0.5f + 0.5f * ratio));
        batch.draw(blockTexture, getCenterX() - haloW * 0.5f, getCenterY() - haloH * 0.5f, haloW, haloH);

        // Dark stone base slab
        batch.setColor(0.14f, 0.20f, 0.30f, 1f);
        batch.draw(blockTexture, x - 0.18f, y, width + 0.36f, 0.42f);

        // Crystal shaft
        if (flashing) {
            batch.setColor(Color.WHITE);
        } else {
            batch.setColor(
                MathUtils.lerp(0.30f, color.r, ratio),
                MathUtils.lerp(0.36f, color.g, ratio),
                MathUtils.lerp(0.48f, color.b, ratio),
                1f
            );
        }
        batch.draw(blockTexture, x, y + 0.42f, width, height - 1.0f);

        // Faceted highlight strip
        batch.setColor(0.86f, 0.97f, 1.0f, flashing ? 0.9f : 0.45f);
        batch.draw(blockTexture, x + width * 0.18f, y + 0.55f, width * 0.2f, height - 1.25f);

        // Hovering purple gem crystal focus above shaft
        renderCrystalFocus(batch, blockTexture, pulse, ratio, flashing);

        // Crack lines as damage accumulates
        if (ratio < 0.99f) {
            batch.setColor(0.05f, 0.08f, 0.14f, 0.9f);
            batch.draw(blockTexture, x + width * 0.55f, y + height * 0.35f, 0.07f, height * 0.28f);
            if (ratio < 0.67f) {
                batch.draw(blockTexture, x + width * 0.22f, y + height * 0.52f, width * 0.5f, 0.06f);
            }
        }
        batch.setColor(prevBatchColor);
    }

    private void renderCrystalFocus(
        SpriteBatch batch,
        Texture blockTexture,
        float pulse,
        float ratio,
        boolean flashing
    ) {
        float gemX = getGemCenterX();
        float gemY = getGemCenterY();
        Animation<TextureRegion> gemAnim = AssetManager.getInstance().getPurpleGemAnimation();
        if (gemAnim != null) {
            TextureRegion gemFrame = gemAnim.getKeyFrame(computeGemAnimationTime(stateTime, x), true);
            if (gemFrame != null) {
                float gemSize = width * (0.78f + 0.14f * ratio) * (1.0f + 0.06f * pulse);
                batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
                batch.setColor(0.74f, 0.44f, 1.0f, (0.34f + 0.22f * pulse) * (0.55f + 0.45f * ratio));
                float haloSize = gemSize * 1.45f;
                batch.draw(gemFrame, gemX - haloSize * 0.5f, gemY - haloSize * 0.5f, haloSize, haloSize);
                batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

                batch.setColor(Color.WHITE);
                batch.draw(gemFrame, gemX - gemSize * 0.5f, gemY - gemSize * 0.5f, gemSize, gemSize);
                if (flashing) {
                    batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
                    batch.setColor(1.0f, 1.0f, 1.0f, 0.65f);
                    batch.draw(gemFrame, gemX - gemSize * 0.5f, gemY - gemSize * 0.5f, gemSize, gemSize);
                    batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
                }
                return;
            }
        }

        if (blockTexture == null) return;
        if (flashing) {
            batch.setColor(Color.WHITE);
        } else {
            batch.setColor(0.62f, 0.94f, 1.0f, 0.88f + 0.12f * pulse);
        }
        float tip = width * (0.68f + 0.18f * ratio);
        batch.draw(
            blockTexture,
            gemX - tip * 0.5f, gemY - tip * 0.5f,
            tip * 0.5f, tip * 0.5f,
            tip, tip,
            1f, 1f,
            45f,
            0, 0,
            blockTexture.getWidth(), blockTexture.getHeight(),
            false, false
        );
    }

    private void drawRockSegment(SpriteBatch batch, TextureRegion reg, float segY, float segW, float segH) {
        batch.draw(reg, getCenterX() - segW * 0.5f, segY, segW, segH);
    }
}
