package com.Ruinfall.frontend.objects.Interactables;

import com.Ruinfall.frontend.objects.GameObject;
import com.Ruinfall.frontend.systems.AssetManager;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Circle;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;

public class GrapplePoint extends GameObject {

    public enum GrappleState {
        IDLE,       // Player is out of range
        IN_RANGE,   // Player is inside grappleRadius (ready to hook)
        ACTIVE      // Player is currently grappling to this point
    }

    public static final float RECENT_USE_COOLDOWN = 1.35f;

    private GrappleState currentState = GrappleState.IDLE;
    private float grappleRadius;
    private float cooldownTimer = 0f;
    private float recentUseCooldown = 0f;
    private final float cooldownDuration = 0.18f;
    private boolean targeted = false;
    private boolean highVisibility = false;

    private final Circle rangeCircle;
    private final Vector2 centerPos;
    private final Color prevBatchColor = new Color();

    public GrapplePoint(float x, float y, float width, float height, float grappleRadius) {
        super(x, y, width, height, 0f, Color.CYAN);
        this.grappleRadius = grappleRadius;
        this.centerPos = new Vector2(x + width * 0.5f, y + height * 0.5f);
        this.rangeCircle = new Circle(centerPos.x, centerPos.y, grappleRadius);
    }

    @Override
    public void update(float delta) {
        super.update(delta);

        centerPos.set(x + width * 0.5f, y + height * 0.5f);
        rangeCircle.setPosition(centerPos);
        updateCooldown(delta);
    }

    public void updateCooldown(float dt) {
        if (dt > 0f) {
            if (cooldownTimer > 0f) {
                cooldownTimer = Math.max(0f, cooldownTimer - dt);
            }
            if (recentUseCooldown > 0f) {
                recentUseCooldown = Math.max(0f, recentUseCooldown - dt);
            }
        }
        if ((cooldownTimer > 0f || recentUseCooldown > 0f) && currentState != GrappleState.ACTIVE) {
            currentState = GrappleState.IDLE;
            targeted = false;
        }
    }

    public void markRecentlyUsed() {
        recentUseCooldown = RECENT_USE_COOLDOWN;
        targeted = false;
        if (currentState != GrappleState.ACTIVE) {
            currentState = GrappleState.IDLE;
        }
    }

    public boolean isRecentlyUsed() {
        return recentUseCooldown > 0f;
    }

    public float getRecentUseCooldown() {
        return recentUseCooldown;
    }

    public float getRecentUseRechargeProgress() {
        if (RECENT_USE_COOLDOWN <= 0f) {
            return 1f;
        }
        return 1f - MathUtils.clamp(recentUseCooldown / RECENT_USE_COOLDOWN, 0f, 1f);
    }

    public void resetCooldown() {
        cooldownTimer = 0f;
        recentUseCooldown = 0f;
    }

    // THIS IS checkPlayerRange
    public void checkPlayerRange(float playerCenterX, float playerCenterY) {
        if (!active || currentState == GrappleState.ACTIVE) {
            return;
        }
        if (cooldownTimer > 0f || isRecentlyUsed()) {
            currentState = GrappleState.IDLE;
            targeted = false;
            return;
        }

        if (rangeCircle.contains(playerCenterX, playerCenterY)) {
            currentState = GrappleState.IN_RANGE;
        } else {
            currentState = GrappleState.IDLE;
            targeted = false;
        }
    }

    public boolean isWithinRange(float playerCenterX, float playerCenterY) {
        return distanceSquaredTo(playerCenterX, playerCenterY) <= grappleRadius * grappleRadius;
    }

    public boolean canGrapple() {
        return active && currentState == GrappleState.IN_RANGE && cooldownTimer <= 0f && !isRecentlyUsed();
    }

    public float distanceSquaredTo(float px, float py) {
        float dx = centerPos.x - px;
        float dy = centerPos.y - py;
        return dx * dx + dy * dy;
    }

    public void setTargeted(boolean targeted) {
        this.targeted = targeted;
    }

    public boolean isTargeted() {
        return targeted;
    }

    public void setHighVisibility(boolean highVisibility) {
        this.highVisibility = highVisibility;
    }

    public boolean isHighVisibility() {
        return highVisibility;
    }

    public float getGrappleRadius() {
        return grappleRadius;
    }

    public void engage() {
        if (canGrapple()) {
            currentState = GrappleState.ACTIVE;
            targeted = true;
        }
    }

    public static float computeGemAnimationTime(float stateTime, float x, float y) {
        float base = Float.isFinite(stateTime) ? Math.max(0f, stateTime) : 0f;
        float phase = Math.abs(x * 0.13f + y * 0.07f);
        return base + (Float.isFinite(phase) ? phase : 0f);
    }

    public void release() {
        currentState = GrappleState.IDLE;
        targeted = false;
        cooldownTimer = cooldownDuration;
        markRecentlyUsed();
    }

    public void render(SpriteBatch batch, Texture blockTexture) {
        if (batch == null || !active) return;

        prevBatchColor.set(batch.getColor());
        float pulse = 0.5f + 0.5f * MathUtils.sin(stateTime * 5.0f);
        boolean recentlyUsed = isRecentlyUsed() && currentState != GrappleState.ACTIVE;

        if (blockTexture != null) {
            // High-visibility beacons above hazards emit a crisp always-on perimeter ring when eligible
            if (highVisibility && currentState == GrappleState.IDLE && !recentlyUsed) {
                drawRing(batch, blockTexture, centerPos.x, centerPos.y, Math.max(width, height) * (1.35f + 0.20f * pulse), 0.06f, 20, 1.0f, 0.92f, 0.38f, 0.65f + 0.25f * pulse);
                drawRing(batch, blockTexture, centerPos.x, centerPos.y, grappleRadius, 0.035f, 28, 0.38f, 0.94f, 1.0f, 0.12f + 0.06f * pulse);
            }

            if (recentlyUsed) {
                float rechargeRadius = Math.max(width, height) * 1.15f;
                drawRing(batch, blockTexture, centerPos.x, centerPos.y, rechargeRadius, 0.045f, 20, 0.18f, 0.24f, 0.30f, 0.40f);
                drawPartialRing(batch, blockTexture, centerPos.x, centerPos.y, rechargeRadius, 0.06f, 24, getRecentUseRechargeProgress(), 0.45f, 0.85f, 1.0f, 0.82f);
            } else if (currentState == GrappleState.IN_RANGE || currentState == GrappleState.ACTIVE) {
                if (currentState == GrappleState.ACTIVE) {
                    drawRing(batch, blockTexture, centerPos.x, centerPos.y, grappleRadius, 0.06f, 32, 0.35f, 1.0f, 0.55f, 0.28f);
                } else if (targeted) {
                    float ringAlpha = 0.28f + 0.16f * pulse;
                    drawRing(batch, blockTexture, centerPos.x, centerPos.y, grappleRadius, 0.065f, 32, 1.0f, 0.92f, 0.30f, ringAlpha);
                    // Double pulsing lock-on reticle rings around nearest eligible auto-target
                    float innerLockRadius = Math.max(width, height) * (1.05f + 0.22f * pulse);
                    drawRing(batch, blockTexture, centerPos.x, centerPos.y, innerLockRadius, 0.065f, 18, 1.0f, 0.94f, 0.32f, 0.95f);
                    float outerLockRadius = Math.max(width, height) * (1.55f + 0.26f * pulse);
                    drawRing(batch, blockTexture, centerPos.x, centerPos.y, outerLockRadius, 0.045f, 22, 0.88f, 0.98f, 1.0f, 0.65f + 0.25f * pulse);
                } else {
                    drawRing(batch, blockTexture, centerPos.x, centerPos.y, grappleRadius, 0.045f, 28, 0.55f, 0.92f, 1.0f, 0.16f);
                }
            }
        }

        Animation<TextureRegion> gemAnim = AssetManager.getInstance().getPurpleGemAnimation();
        if (gemAnim != null) {
            TextureRegion gemFrame = gemAnim.getKeyFrame(computeGemAnimationTime(stateTime, x, y), true);
            if (gemFrame != null) {
                float bobY = (currentState == GrappleState.ACTIVE || recentlyUsed)
                    ? 0f
                    : MathUtils.sin(stateTime * 3.6f + x) * 0.05f;
                float baseSize = Math.max(width, height) * 1.48f;
                float drawSize = (currentState == GrappleState.ACTIVE)
                    ? (baseSize * 1.18f)
                    : (targeted ? (baseSize * (1.12f + 0.08f * pulse)) : baseSize);

                if (!recentlyUsed) {
                    batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
                    if (currentState == GrappleState.ACTIVE) {
                        batch.setColor(0.35f, 1.0f, 0.72f, 0.45f);
                    } else if (targeted) {
                        batch.setColor(0.95f, 0.75f, 1.0f, 0.42f + 0.18f * pulse);
                    } else if (currentState == GrappleState.IN_RANGE) {
                        batch.setColor(0.84f, 0.56f, 1.0f, 0.34f + 0.12f * pulse);
                    } else {
                        batch.setColor(0.68f, 0.40f, 0.96f, 0.24f + 0.10f * pulse);
                    }
                    float haloSize = drawSize * 1.38f;
                    batch.draw(gemFrame, centerPos.x - haloSize * 0.5f, centerPos.y + bobY - haloSize * 0.5f, haloSize, haloSize);
                    batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
                }

                if (recentlyUsed) {
                    batch.setColor(0.42f, 0.45f, 0.54f, 0.48f);
                } else if (currentState == GrappleState.ACTIVE) {
                    batch.setColor(0.88f, 1.0f, 0.94f, 1.0f);
                } else if (targeted) {
                    batch.setColor(1.0f, 0.96f, 1.0f, 1.0f);
                } else {
                    batch.setColor(Color.WHITE);
                }
                batch.draw(gemFrame, centerPos.x - drawSize * 0.5f, centerPos.y + bobY - drawSize * 0.5f, drawSize, drawSize);
                batch.setColor(prevBatchColor);
                return;
            }
        }

        if (blockTexture == null) {
            batch.setColor(prevBatchColor);
            return;
        }

        // Subtle ambient glow halo around the anchor node
        float haloScale = recentlyUsed
            ? 1.25f
            : ((targeted || currentState == GrappleState.ACTIVE)
                ? (1.75f + 0.22f * pulse)
                : (1.45f + 0.12f * pulse));
        float haloW = width * haloScale;
        float haloH = height * haloScale;
        if (recentlyUsed) {
            batch.setColor(0.35f, 0.45f, 0.55f, 0.12f);
        } else if (currentState == GrappleState.ACTIVE) {
            batch.setColor(0.30f, 1.0f, 0.55f, 0.32f);
        } else if (currentState == GrappleState.IN_RANGE) {
            batch.setColor(1.0f, 0.92f, 0.30f, targeted ? 0.36f : 0.22f);
        } else {
            batch.setColor(0.25f, 0.85f, 1.0f, 0.18f + 0.06f * pulse);
        }
        batch.draw(blockTexture, centerPos.x - haloW * 0.5f, centerPos.y - haloH * 0.5f, haloW, haloH);

        // Dark outer rim for crisp contrast against arena background
        float rimPad = 0.06f;
        batch.setColor(0.08f, 0.12f, 0.18f, recentlyUsed ? 0.55f : 0.95f);
        batch.draw(blockTexture, x - rimPad, y - rimPad, width + rimPad * 2f, height + rimPad * 2f);

        // Tint anchor body by state (dimmed when recently used)
        if (recentlyUsed) {
            batch.setColor(0.38f, 0.48f, 0.56f, 0.58f);
        } else {
            switch (currentState) {
                case IDLE:
                    batch.setColor(0.25f, 0.88f, 0.98f, 1f);
                    break;
                case IN_RANGE:
                    if (targeted) {
                        batch.setColor(1.0f, 0.88f, 0.22f, 1f);
                    } else {
                        batch.setColor(0.95f, 0.95f, 0.55f, 1f);
                    }
                    break;
                case ACTIVE:
                    batch.setColor(0.35f, 1.0f, 0.52f, 1f);
                    break;
            }
        }
        batch.draw(blockTexture, x, y, width, height);

        // Center pip
        float pipW = width * 0.42f;
        float pipH = height * 0.42f;
        if (recentlyUsed) {
            batch.setColor(0.62f, 0.72f, 0.80f, 0.55f);
        } else {
            batch.setColor(1f, 1f, 1f, 0.92f);
        }
        batch.draw(blockTexture, centerPos.x - pipW * 0.5f, centerPos.y - pipH * 0.5f, pipW, pipH);
        batch.setColor(prevBatchColor);
    }

    private static void drawPartialRing(
        SpriteBatch batch,
        Texture tex,
        float cx,
        float cy,
        float radius,
        float thickness,
        int totalSegments,
        float fraction,
        float r,
        float g,
        float b,
        float a
    ) {
        if (totalSegments <= 0 || fraction <= 0.01f) {
            return;
        }
        int activeSegments = Math.min(totalSegments, Math.max(1, Math.round(totalSegments * MathUtils.clamp(fraction, 0f, 1f))));
        batch.setColor(r, g, b, a);
        float segLen = (MathUtils.PI2 * radius) / totalSegments * 1.05f;
        int texW = tex.getWidth();
        int texH = tex.getHeight();
        for (int i = 0; i < activeSegments; i++) {
            // Fill clockwise starting from top (90 deg)
            float angleRad = MathUtils.PI * 0.5f - (i / (float) totalSegments) * MathUtils.PI2;
            float px = cx + MathUtils.cos(angleRad) * radius;
            float py = cy + MathUtils.sin(angleRad) * radius;
            float tangentDeg = angleRad * MathUtils.radiansToDegrees + 90f;
            batch.draw(
                tex,
                px - segLen * 0.5f,
                py - thickness * 0.5f,
                segLen * 0.5f,
                thickness * 0.5f,
                segLen,
                thickness,
                1f, 1f,
                tangentDeg,
                0, 0,
                texW, texH,
                false, false
            );
        }
    }

    private static void drawRing(
        SpriteBatch batch,
        Texture tex,
        float cx,
        float cy,
        float radius,
        float thickness,
        int segments,
        float r,
        float g,
        float b,
        float a
    ) {
        batch.setColor(r, g, b, a);
        float segLen = (MathUtils.PI2 * radius) / segments * 1.05f;
        int texW = tex.getWidth();
        int texH = tex.getHeight();
        for (int i = 0; i < segments; i++) {
            float angleRad = (i / (float) segments) * MathUtils.PI2;
            float px = cx + MathUtils.cos(angleRad) * radius;
            float py = cy + MathUtils.sin(angleRad) * radius;
            float tangentDeg = angleRad * MathUtils.radiansToDegrees + 90f;
            batch.draw(
                tex,
                px - segLen * 0.5f,
                py - thickness * 0.5f,
                segLen * 0.5f,
                thickness * 0.5f,
                segLen,
                thickness,
                1f, 1f,
                tangentDeg,
                0, 0,
                texW, texH,
                false, false
            );
        }
    }

    public void renderTether(SpriteBatch batch, Texture blockTexture, float playerCenterX, float playerCenterY) {
        if (currentState != GrappleState.ACTIVE) return;

        float dx = centerPos.x - playerCenterX;
        float dy = centerPos.y - playerCenterY;
        float length = (float) Math.sqrt(dx * dx + dy * dy);
        float angleDeg = (float) Math.toDegrees(Math.atan2(dy, dx));
        float thickness = 0.08f;

        batch.setColor(Color.WHITE);
        batch.draw(
            blockTexture,
            playerCenterX,
            playerCenterY - thickness * 0.5f,
            0f,
            thickness * 0.5f,
            length,
            thickness,
            1f, 1f,
            angleDeg,
            0, 0,
            blockTexture.getWidth(),
            blockTexture.getHeight(),
            false, false
        );
    }

    @Override
    public Rectangle getGrazeHitbox() {
        cachedGrazeHitbox.set(
            centerPos.x - grappleRadius,
            centerPos.y - grappleRadius,
            grappleRadius * 2f,
            grappleRadius * 2f
        );
        return cachedGrazeHitbox;
    }

    public Vector2 getCenter() {
        return centerPos;
    }


    public GrappleState getState() {
        return currentState;
    }
}
