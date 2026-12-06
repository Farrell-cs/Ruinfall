package com.Ruinfall.frontend.visuals;

import com.Ruinfall.frontend.PlayerController;
import com.Ruinfall.frontend.core.MovementMath;
import com.Ruinfall.frontend.states.SwingState;
import com.Ruinfall.frontend.systems.AssetManager;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;

/**
 * Renders the player using the pixel-art sprite sheet from AssetManager
 * (with automatic procedural fallback), squash-and-stretch, facing flips,
 * dash/slime/invulnerability tinting, cooldown indicators, ghost trails,
 * and optional Stage 1 ambient/movement particles.
 */
public class PlayerVisuals implements PlayerController.PlayerEventListener {
    private static final Color ONE_DASH_COLOR = new Color(0.92f, 0.23f, 0.23f, 1.0f);
    private static final Color ZERO_DASH_COLOR = new Color(0.18f, 0.68f, 1.00f, 1.0f);
    private static final Color TWO_DASH_COLOR = new Color(1.00f, 0.46f, 0.72f, 1.0f);
    private static final Color TRAIL_DASH_INVULN = new Color(0.70f, 0.96f, 1.0f, 0.72f);
    private static final Color TRAIL_TWO_DASH = new Color(1.0f, 0.46f, 0.72f, 0.55f);
    private static final Color TRAIL_ONE_DASH = new Color(0.18f, 0.72f, 1.0f, 0.55f);
    private static final Color RUN_DUST_COLOR = new Color(0.68f, 0.86f, 0.76f, 0.65f);
    private static final Color WALL_LOW_STAM_COLOR = new Color(1.0f, 0.55f, 0.45f, 0.78f);
    private static final Color WALL_DUST_COLOR = new Color(0.55f, 0.82f, 0.66f, 0.65f);
    private static final Color SPARK_TWO_DASH = new Color(1.0f, 0.52f, 0.80f, 0.95f);
    private static final Color SPARK_ONE_DASH = new Color(0.32f, 0.94f, 1.0f, 0.95f);
    private static final Color SPARK_WHITE_END = new Color(1.0f, 1.0f, 1.0f, 0.0f);
    private static final Color TINT_ZERO_DASH = new Color(0.62f, 0.88f, 1.0f, 1.0f);
    private static final Color TINT_TWO_DASH = new Color(1.0f, 0.78f, 0.90f, 1.0f);
    private static final Color TINT_SLIME = new Color(0.30f, 0.90f, 0.28f, 1.0f);
    private static final Color TINT_LOW_STAM = new Color(1.0f, 0.45f, 0.45f, 1.0f);
    private static final Color JUMP_SPARK_BOOST = new Color(0.45f, 0.96f, 1.0f, 0.9f);
    private static final Color JUMP_DUST_COLOR = new Color(0.78f, 0.92f, 0.84f, 0.72f);
    private static final Color DASH_BURST_TWO = new Color(1.0f, 0.52f, 0.80f, 1.0f);
    private static final Color DASH_BURST_ONE = new Color(0.32f, 0.95f, 1.0f, 1.0f);
    private static final Color LAND_DUST_COLOR = new Color(0.75f, 0.90f, 0.80f, 0.75f);
    private static final Color RESPAWN_SPARK_COL = new Color(0.45f, 0.98f, 0.90f, 0.95f);
    private static final Color STAMINA_BORDER_COL = new Color(0.078f, 0.098f, 0.149f, 0.94f); // #141926
    private static final Color STAMINA_BG_COL = new Color(0.11f, 0.14f, 0.21f, 0.86f);
    private static final Color STAMINA_HIGH_COL = new Color(0.22f, 0.92f, 0.78f, 0.98f);
    private static final Color STAMINA_MID_COL = new Color(0.98f, 0.72f, 0.20f, 0.98f);
    private static final Color STAMINA_LOW_COL = new Color(0.96f, 0.22f, 0.28f, 0.98f);

    private final PlayerController player;
    private final GhostTrailEmitter ghostTrail = new GhostTrailEmitter();
    private final Vector2 currentScale = new Vector2(1.0f, 1.0f);
    private final float scaleReturnSpeed = 12.0f;
    private final Rectangle scratchRenderBounds = new Rectangle();
    private final Rectangle scratchSpriteRect = new Rectangle();
    private final Rectangle scratchSwingHitbox = new Rectangle();
    private final Color scratchTint = new Color();
    private final Color prevBatchColor = new Color();

    private ParticleSystem particles;
    private float runDustTimer = 0f;
    private float wallDustTimer = 0f;
    private float dashTrailTimer = 0f;
    private float airRollTimer = 0f;
    private float hardLandRollTimer = 0f;
    private boolean wasInHighBigFall = false;
    private boolean dyingOverride = false;
    private String introAnimOverride = null;
    private boolean animFrozen = false;

    private float flashTimer = 0f;
    private float animTimer = 0f;
    private float staminaBarAlpha = 0f;
    private String currentAnimKey = "idle";

    public PlayerVisuals(PlayerController player) {
        this.player = player;
        player.setEventListener(this);
        AssetManager.getInstance().loadPlayerSprites();
    }

    public void setParticles(ParticleSystem particles) {
        this.particles = particles;
    }

    public void setDyingOverride(boolean dyingOverride) {
        this.dyingOverride = dyingOverride;
    }

    public void setIntroAnimOverride(String animKey) {
        this.introAnimOverride = animKey;
    }

    public String getCurrentAnimKey() {
        return currentAnimKey;
    }

    public float getAnimTimer() {
        return animTimer;
    }

    public boolean isAnimFrozen() {
        return animFrozen;
    }

    public void update(float dt) {
        currentScale.x = MathUtils.clamp(MovementMath.approach(currentScale.x, 1.0f, scaleReturnSpeed * dt), 0.3f, 2.0f);
        currentScale.y = MathUtils.clamp(MovementMath.approach(currentScale.y, 1.0f, scaleReturnSpeed * dt), 0.3f, 2.0f);

        flashTimer += dt;
        airRollTimer = Math.max(0f, airRollTimer - dt);
        hardLandRollTimer = Math.max(0f, hardLandRollTimer - dt);

        boolean showStamina = player.isAlive() && !dyingOverride
                && (player.getStateMachine().getCurrentState() == player.getClimbState()
                || player.getStamina().getNormalized() < 0.999f);
        float targetStaminaAlpha = showStamina ? 1.0f : 0.0f;
        float fadeRate = showStamina ? 12.0f : 5.5f;
        staminaBarAlpha = MovementMath.approach(staminaBarAlpha, targetStaminaAlpha, fadeRate * dt);

        if (!player.getMotor().isGrounded() && player.getVelocity().y < -12.5f) {
            wasInHighBigFall = true;
        }

        String nextKey = resolveAnimationKey();
        if (!nextKey.equals(currentAnimKey)) {
            currentAnimKey = nextKey;
            animTimer = 0f;
            animFrozen = false;
        } else if ("climb".equals(currentAnimKey)) {
            boolean climbMoving = Math.abs(player.getVelocity().y) > 0.25f || player.getInput().getMoveY() != 0;
            if (climbMoving) {
                animTimer += dt;
                animFrozen = false;
            } else {
                animTimer = 0f;
                animFrozen = true;
            }
        } else {
            animTimer += dt;
            animFrozen = false;
        }

        boolean inDash = player.getStateMachine().getCurrentState() == player.getDashState();
        boolean dashInvuln = inDash && player.isDashInvulnerable();
        boolean emitTrail = player.isAlive() && !dyingOverride
            && (inDash || Math.abs(player.getVelocity().x) > 24.0f);

        Color trailColor = dashInvuln
            ? TRAIL_DASH_INVULN
            : (player.getDashes().getMaxDashes() >= 2 && player.getDashes().getCurrentDashes() >= 1
                ? TRAIL_TWO_DASH
                : TRAIL_ONE_DASH);

        Rectangle bounds = computeCurrentRenderBounds();
        TextureRegion trailFrame = resolveCurrentSpriteFrame();
        Rectangle trailBounds = (trailFrame != null)
            ? computeSpriteDrawRect(bounds, scratchSpriteRect)
            : bounds;
        ghostTrail.update(emitTrail, trailBounds, trailFrame, player.getFacingDirection() < 0, trailColor, dashInvuln, dt);

        if (!player.isCanDash()) {
            EffectManager.getInstance().onSlimeDebuffTick(
                player.getPosition().x,
                player.getPosition().y
            );
        }

        if (player.getVelocity().len2() > 256.0f) {
            EffectManager.getInstance().onHighVelocityTrail(
                player.getPosition().x,
                player.getPosition().y + 0.6f,
                player.getVelocity().x,
                player.getVelocity().y
            );
        }

        updateMovementParticles(dt, inDash, bounds);
    }

    private void updateMovementParticles(float dt, boolean inDash, Rectangle bounds) {
        if (particles == null || dt <= 0f) return;

        Vector2 pos = player.getMotor().getPosition();
        Vector2 vel = player.getVelocity();
        boolean grounded = player.getMotor().isGrounded();

        // Running footstep dust motes
        if (grounded && Math.abs(vel.x) > 4.2f) {
            runDustTimer -= dt;
            if (runDustTimer <= 0f) {
                runDustTimer = 0.11f;
                float dir = Math.signum(vel.x);
                particles.emitDust(
                    pos.x - dir * 0.25f, pos.y + 0.06f,
                    -dir * MathUtils.random(1.0f, 2.6f), MathUtils.random(0.6f, 1.6f),
                    MathUtils.random(0.12f, 0.20f), MathUtils.random(0.22f, 0.36f),
                    RUN_DUST_COLOR
                );
            }
        } else {
            runDustTimer = 0f;
        }

        // Wall-slide / climb friction dust
        boolean inClimb = player.getStateMachine().getCurrentState() == player.getClimbState();
        boolean slidingWall = !grounded && !inClimb && vel.y < -0.5f && player.getInput().getMoveX() != 0
            && player.getMotor().checkWall(player.getInput().getMoveX(), 0.08f);
        if (inClimb && (Math.abs(vel.y) > 0.6f || player.getStamina().isLowStamina()) || slidingWall) {
            wallDustTimer -= dt;
            if (wallDustTimer <= 0f) {
                wallDustTimer = 0.08f;
                int wallDir = inClimb ? player.getFacingDirection() : player.getInput().getMoveX();
                float wx = pos.x + wallDir * (bounds.width * 0.48f);
                float wy = pos.y + bounds.height * MathUtils.random(0.25f, 0.75f);
                Color col = player.getStamina().isLowStamina() ? WALL_LOW_STAM_COLOR : WALL_DUST_COLOR;
                particles.emitDust(
                    wx, wy,
                    -wallDir * MathUtils.random(0.8f, 2.0f), MathUtils.random(0.4f, 1.4f),
                    MathUtils.random(0.11f, 0.18f), MathUtils.random(0.20f, 0.34f),
                    col
                );
            }
        } else {
            wallDustTimer = 0f;
        }

        // Shimmering dash pixel trail
        if (inDash) {
            dashTrailTimer -= dt;
            if (dashTrailTimer <= 0f) {
                dashTrailTimer = 0.018f;
                boolean twoDash = player.getDashes().getMaxDashes() >= 2;
                Color startCol = twoDash ? SPARK_TWO_DASH : SPARK_ONE_DASH;
                for (int i = 0; i < 2; i++) {
                    particles.emitSpark(
                        pos.x + MathUtils.random(-0.28f, 0.28f),
                        pos.y + bounds.height * MathUtils.random(0.15f, 0.85f),
                        -vel.x * 0.12f + MathUtils.random(-1.5f, 1.5f),
                        -vel.y * 0.12f + MathUtils.random(-1.5f, 1.5f),
                        MathUtils.random(0.10f, 0.17f),
                        MathUtils.random(0.18f, 0.30f),
                        startCol, SPARK_WHITE_END, false
                    );
                }
            }
        } else {
            dashTrailTimer = 0f;
        }
    }

    private String resolveAnimationKey() {
        if (!player.isAlive() || dyingOverride) {
            return "dead";
        }
        if (introAnimOverride != null && !introAnimOverride.isEmpty()) {
            return introAnimOverride;
        }
        var state = player.getStateMachine().getCurrentState();
        if (player.isGrabbedByBoss() || state == player.getGrappleState()) {
            return "dangling";
        }
        if (state == player.getDashState()) {
            return "dash";
        }
        if (state == player.getClimbState()) {
            return player.isAtClimbWallTopLip() ? "edge" : "climb";
        }

        boolean motorGrounded = player.getMotor().isGrounded();
        boolean effectivelyGrounded = motorGrounded
            || (Math.abs(player.getVelocity().y) <= 0.1f
                && player.getMotor().hasFloorAtX(player.getPosition().x, 0.15f));

        if (!effectivelyGrounded) {
            if (player.getVelocity().y < -2.0f) {
                return "bigfall";
            }
            if (airRollTimer > 0f || player.getVelocity().y > 0.5f) {
                return "roll";
            }
            return "fall";
        }

        if (player.getMotor().isDucking()) {
            return "idle";
        }
        if (hardLandRollTimer > 0f) {
            return "roll";
        }
        if (Math.abs(player.getVelocity().x) >= 0.2f || player.getInput().getMoveX() != 0) {
            return "walk";
        }
        if (player.isOverhangingLedge()) {
            return "edge";
        }
        return "idle";
    }

    private TextureRegion resolveCurrentSpriteFrame() {
        AssetManager assets = AssetManager.getInstance();
        if (!assets.hasPlayerSprites()) {
            return null;
        }
        Animation<TextureRegion> anim = assets.getPlayerAnimation(currentAnimKey);
        if (anim == null && "fall".equals(currentAnimKey)) {
            anim = assets.getPlayerAnimation("bigfall");
        }
        if (anim == null) {
            anim = assets.getPlayerAnimation("idle");
        }
        return anim != null ? anim.getKeyFrame(animTimer) : null;
    }

    public Rectangle computeCurrentSpriteDrawRect(Rectangle out) {
        return computeSpriteDrawRect(computeCurrentRenderBounds(), out);
    }

    private Rectangle computeSpriteDrawRect(Rectangle colliderBounds, Rectangle out) {
        float centerX = colliderBounds.x + colliderBounds.width * 0.5f;
        if (player.getMotor().isDucking()) {
            float standingSpriteSize = player.getStats().normalColliderSize.y * 1.15f;
            float drawH = colliderBounds.height * 1.15f;
            float drawW = standingSpriteSize * 1.08f * currentScale.x;
            return out.set(centerX - drawW * 0.5f, colliderBounds.y, drawW, drawH);
        }
        float spriteSize = colliderBounds.height * 1.15f;
        float drawW = spriteSize * (currentScale.x / Math.max(0.01f, currentScale.y)) * 0.5f + spriteSize * 0.5f;
        return out.set(centerX - drawW * 0.5f, colliderBounds.y, drawW, spriteSize);
    }

    public void render(SpriteBatch batch, Texture blockTexture) {
        ghostTrail.render(batch, blockTexture);

        Rectangle bounds = computeCurrentRenderBounds();
        prevBatchColor.set(batch.getColor());
        float alpha = 1.0f;
        if (!"dead".equals(currentAnimKey) && player.getInvulnerabilityTimer() > 0.0f) {
            boolean blink = ((int) (flashTimer * 24.0f)) % 2 == 0;
            alpha = blink ? 0.35f : 0.95f;
        }

        // Render slimmer Diamond Pickaxe strapped cleanly on the player's back once unlocked (behind torso)
        if (player.hasPickaxe() && !player.isSwinging() && !"dead".equals(currentAnimKey)
                && LushCaveParallaxTextures.isLoaded() && LushCaveParallaxTextures.pickaxeItem != null) {
            int facing = player.getFacingDirection() < 0 ? -1 : 1;
            float pickSize = 0.88f;
            float backX = bounds.x + bounds.width * 0.5f - facing * 0.34f;
            float backY = bounds.y + bounds.height * (player.getMotor().isDucking() ? 0.56f : 0.66f);
            batch.setColor(0.96f, 0.99f, 1.0f, 0.96f * alpha);
            batch.draw(
                    LushCaveParallaxTextures.pickaxeItem,
                    backX - pickSize * 0.5f,
                    backY - pickSize * 0.5f,
                    pickSize * 0.5f,
                    pickSize * 0.5f,
                    pickSize,
                    pickSize,
                    -facing,
                    1f,
                    facing > 0 ? -10f : 10f,
                    0, 0,
                    LushCaveParallaxTextures.pickaxeItem.getWidth(),
                    LushCaveParallaxTextures.pickaxeItem.getHeight(),
                    false, false
            );
        }

        TextureRegion frame = resolveCurrentSpriteFrame();
        if (frame != null) {
            Rectangle drawRect = computeSpriteDrawRect(bounds, scratchSpriteRect);
            Color tint = "dead".equals(currentAnimKey) ? Color.WHITE : resolveSpriteTint();
            batch.setColor(tint.r, tint.g, tint.b, tint.a * alpha);
            if (player.getFacingDirection() < 0) {
                batch.draw(frame, drawRect.x + drawRect.width, drawRect.y, -drawRect.width, drawRect.height);
            } else {
                batch.draw(frame, drawRect.x, drawRect.y, drawRect.width, drawRect.height);
            }
        } else {
            Texture fallbackTex = AssetManager.getInstance().getProceduralPlayerFallbackTexture();
            if (fallbackTex != null) {
                Rectangle drawRect = computeSpriteDrawRect(bounds, scratchSpriteRect);
                Color tint = "dead".equals(currentAnimKey) ? Color.WHITE : resolveSpriteTint();
                batch.setColor(tint.r, tint.g, tint.b, tint.a * alpha);
                if (player.getFacingDirection() < 0) {
                    batch.draw(fallbackTex, drawRect.x + drawRect.width, drawRect.y, -drawRect.width, drawRect.height);
                } else {
                    batch.draw(fallbackTex, drawRect.x, drawRect.y, drawRect.width, drawRect.height);
                }
            } else {
                Color targetColor = resolveBlockColor();
                batch.setColor(targetColor.r, targetColor.g, targetColor.b, targetColor.a * alpha);
                batch.draw(blockTexture, bounds.x, bounds.y, bounds.width, bounds.height);
            }
        }

        // Translucent glowing protective shield aura around player when ItemType.SHIELD is active
        if (player.hasShield()) {
            renderShieldBubble(batch, blockTexture, bounds);
        }

        // Directional Diamond Pickaxe swing overlay (synced to swingTimer/swingDuration)
        if (player.isSwinging()) {
            renderPickaxeSwingOverlay(batch, blockTexture, bounds);
        }

        // World-space Climb Stamina Bar above player when climbing or stamina < 100%
        float indicatorY = bounds.y + bounds.height + 0.18f;
        if (staminaBarAlpha > 0.01f && player.isAlive() && !dyingOverride && blockTexture != null) {
            float staminaNorm = MathUtils.clamp(player.getStamina().getNormalized(), 0.0f, 1.0f);
            float barW = 1.0f;
            float barH = 0.11f;
            float border = 0.03f;
            float barX = bounds.x + (bounds.width - barW) * 0.5f;

            // Crisp dark #141926 outer border + subtle inner track
            batch.setColor(STAMINA_BORDER_COL.r, STAMINA_BORDER_COL.g, STAMINA_BORDER_COL.b,
                    STAMINA_BORDER_COL.a * staminaBarAlpha);
            batch.draw(blockTexture, barX - border, indicatorY - border, barW + border * 2f, barH + border * 2f);

            batch.setColor(STAMINA_BG_COL.r, STAMINA_BG_COL.g, STAMINA_BG_COL.b,
                    STAMINA_BG_COL.a * staminaBarAlpha);
            batch.draw(blockTexture, barX, indicatorY, barW, barH);

            if (staminaNorm > 0.005f) {
                if (staminaNorm >= 0.50f) {
                    float t = (1.0f - staminaNorm) / 0.50f;
                    scratchTint.set(STAMINA_HIGH_COL).lerp(STAMINA_MID_COL, t);
                } else if (staminaNorm >= 0.25f) {
                    float t = (0.50f - staminaNorm) / 0.25f;
                    scratchTint.set(STAMINA_MID_COL).lerp(STAMINA_LOW_COL, t);
                } else {
                    float lowPulse = 0.5f + 0.5f * MathUtils.sin(flashTimer * 16.0f);
                    scratchTint.set(
                            MathUtils.lerp(0.92f, 1.0f, lowPulse),
                            MathUtils.lerp(0.16f, 0.42f, lowPulse),
                            MathUtils.lerp(0.22f, 0.42f, lowPulse),
                            0.98f
                    );
                }
                batch.setColor(scratchTint.r, scratchTint.g, scratchTint.b, scratchTint.a * staminaBarAlpha);
                batch.draw(blockTexture, barX, indicatorY, barW * staminaNorm, barH);
            }
            indicatorY += barH + border * 2f + 0.08f;
        }

        // Dash cooldown indicator bar above player while recharging
        if (player.getDashes().getCooldownRemaining() > 0.0f) {
            float progress = player.getDashes().getCooldownProgress();
            float barW = 0.9f;
            float barH = 0.12f;
            float barX = bounds.x + (bounds.width - barW) * 0.5f;
            batch.setColor(0.12f, 0.12f, 0.16f, 0.85f);
            batch.draw(blockTexture, barX, indicatorY, barW, barH);
            batch.setColor(0.25f, 0.85f, 1.0f, 0.95f);
            batch.draw(blockTexture, barX, indicatorY, barW * progress, barH);
            indicatorY += 0.18f;
        }

        // Bomb cooldown indicator bar above player while recharging
        if (!player.canDropBomb() && player.getBombAmmo() > 0) {
            float progress = player.getBombCooldownProgress();
            float barW = 0.9f;
            float barH = 0.10f;
            float barX = bounds.x + (bounds.width - barW) * 0.5f;
            batch.setColor(0.12f, 0.12f, 0.16f, 0.85f);
            batch.draw(blockTexture, barX, indicatorY, barW, barH);
            batch.setColor(1.0f, 0.62f, 0.18f, 0.95f);
            batch.draw(blockTexture, barX, indicatorY, barW * progress, barH);
            indicatorY += 0.16f;
        }

        // Double-jump ready feather pip above player when airborne
        if (!player.isGrounded() && player.canAirJump()) {
            float pipW = 0.24f;
            float pipH = 0.14f;
            float pipX = bounds.x + (bounds.width - pipW) * 0.5f;
            batch.setColor(0.85f, 0.96f, 1.0f, 0.92f);
            batch.draw(blockTexture, pipX, indicatorY, pipW, pipH);
        }

        batch.setColor(prevBatchColor);
    }

    private void renderPickaxeSwingOverlay(SpriteBatch batch, Texture blockTexture, Rectangle bounds) {
        Rectangle swingBox = player.getActiveSwingHitbox(scratchSwingHitbox);
        if (swingBox == null) return;

        SwingState swing = player.getSwingState();
        Texture[] pickFrames = LushCaveParallaxTextures.isLoaded()
                ? LushCaveParallaxTextures.pickaxeSwingFrames
                : null;

        if (pickFrames != null && pickFrames.length > 0) {
            float progress = MathUtils.clamp(swing.getSwingProgress(), 0f, 0.999f);
            int frameIdx = MathUtils.clamp((int) (progress * pickFrames.length), 0, pickFrames.length - 1);
            Texture frame = pickFrames[frameIdx];
            if (frame != null) {
                float drawSize = Math.max(swingBox.width, swingBox.height) * 1.48f;
                float handX = bounds.x + bounds.width * 0.5f;
                float handY = bounds.y + bounds.height * 0.52f;
                float boxCx = swingBox.x + swingBox.width * 0.5f;
                float boxCy = swingBox.y + swingBox.height * 0.5f;
                float cx = MathUtils.lerp(handX, boxCx, 0.65f);
                float cy = MathUtils.lerp(handY, boxCy, 0.65f);

                int facing = player.getFacingDirection() < 0 ? -1 : 1;
                boolean flipY = (swing.getSwingComboIndex() % 2 == 1);
                float rotDeg = switch (swing.getCurrentDirection()) {
                    case UP -> facing < 0 ? -90f : 90f;
                    case DOWN -> facing < 0 ? 90f : -90f;
                    case DIAGONAL_UP -> facing < 0 ? -45f : 45f;
                    case DIAGONAL_DOWN -> facing < 0 ? 45f : -45f;
                    case FRONT -> 0f;
                };

                batch.setColor(1.0f, 1.0f, 1.0f, 0.98f);
                batch.draw(
                        frame,
                        cx - drawSize * 0.5f,
                        cy - drawSize * 0.5f,
                        drawSize * 0.5f,
                        drawSize * 0.5f,
                        drawSize,
                        drawSize,
                        facing,
                        flipY ? -1f : 1f,
                        rotDeg,
                        0, 0,
                        frame.getWidth(),
                        frame.getHeight(),
                        false, false
                );
                return;
            }
        }

        if (blockTexture == null) return;
        Vector2 swingVec = swing.getSwingVector();
        float slashAngle = MathUtils.atan2(swingVec.y, swingVec.x) * MathUtils.radiansToDegrees;
        float arcLen = Math.max(swingBox.width, swingBox.height) * 0.82f;
        float arcThick = 0.42f;
        float cx = swingBox.x + swingBox.width * 0.5f;
        float cy = swingBox.y + swingBox.height * 0.5f;

        batch.setColor(0.20f, 0.91f, 0.96f, 0.85f);
        batch.draw(
            blockTexture,
            cx - arcLen * 0.5f, cy - arcThick * 0.5f,
            arcLen * 0.5f, arcThick * 0.5f,
            arcLen, arcThick,
            1f, 1f, slashAngle,
            0, 0, blockTexture.getWidth(), blockTexture.getHeight(), false, false
        );
        batch.setColor(0.91f, 1.0f, 1.0f, 0.95f);
        batch.draw(
            blockTexture,
            cx - arcLen * 0.36f, cy - 0.10f,
            arcLen * 0.36f, 0.10f,
            arcLen * 0.72f, 0.20f,
            1f, 1f, slashAngle,
            0, 0, blockTexture.getWidth(), blockTexture.getHeight(), false, false
        );
    }

    private void renderShieldBubble(SpriteBatch batch, Texture tex, Rectangle bounds) {
        float pulse = 0.5f + 0.5f * MathUtils.sin(flashTimer * 6.5f);
        float cx = bounds.x + bounds.width * 0.5f;
        float cy = bounds.y + bounds.height * 0.5f;
        float radius = Math.max(bounds.width, bounds.height) * (0.86f + 0.06f * pulse);
        float size = radius * 2f;

        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);

        // Soft inner protective aura fill
        batch.setColor(0.28f, 0.88f, 1.0f, 0.18f + 0.08f * pulse);
        batch.draw(tex, cx - size * 0.5f, cy - size * 0.5f, size, size);

        // Glowing rim edges
        float rim = 0.07f;
        batch.setColor(0.62f, 0.96f, 1.0f, 0.65f + 0.25f * pulse);
        batch.draw(tex, cx - size * 0.5f, cy + size * 0.5f - rim, size, rim);
        batch.draw(tex, cx - size * 0.5f, cy - size * 0.5f, size, rim);
        batch.draw(tex, cx - size * 0.5f, cy - size * 0.5f, rim, size);
        batch.draw(tex, cx + size * 0.5f - rim, cy - size * 0.5f, rim, size);

        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
    }

    private Rectangle computeCurrentRenderBounds() {
        Vector2 pos = player.getMotor().getPosition();
        Vector2 colliderSize = player.getMotor().getCurrentColliderSize();

        float width = colliderSize.x * currentScale.x;
        float height = colliderSize.y * currentScale.y;
        float x = pos.x - width * 0.5f;
        float y = pos.y;

        return scratchRenderBounds.set(x, y, width, height);
    }

    private Color resolveSpriteTint() {
        int dashes = player.getDashes().getCurrentDashes();
        if (dashes == 0) {
            scratchTint.set(TINT_ZERO_DASH);
        } else if (dashes >= 2) {
            scratchTint.set(TINT_TWO_DASH);
        } else {
            scratchTint.set(Color.WHITE);
        }

        if (!player.isCanDash()) {
            scratchTint.lerp(TINT_SLIME, 0.55f);
        }

        if (player.getStamina().isLowStamina()) {
            boolean flashOn = ((int) (flashTimer * 14.0f)) % 2 == 0;
            if (flashOn) return TINT_LOW_STAM;
        }
        return scratchTint;
    }

    private Color resolveBlockColor() {
        int dashes = player.getDashes().getCurrentDashes();
        scratchTint.set(dashes >= 2 ? TWO_DASH_COLOR : (dashes == 1 ? ONE_DASH_COLOR : ZERO_DASH_COLOR));

        if (!player.isCanDash()) {
            scratchTint.lerp(TINT_SLIME, 0.55f);
        }

        if (player.getStamina().isLowStamina()) {
            boolean flashOn = ((int) (flashTimer * 14.0f)) % 2 == 0;
            return flashOn ? TINT_LOW_STAM : scratchTint;
        }

        return scratchTint;
    }

    @Override
    public void onJumped(PlayerController.JumpKind kind) {
        if (kind == PlayerController.JumpKind.HYPER) {
            currentScale.set(1.32f, 0.68f);
        } else {
            currentScale.set(0.70f, 1.32f);
        }
        airRollTimer = (kind == PlayerController.JumpKind.AIR_DOUBLE) ? 0.28f : 0.16f;
        hardLandRollTimer = 0f;
        wasInHighBigFall = false;

        if (particles == null) return;
        Vector2 pos = player.getMotor().getPosition();
        boolean boosted = kind == PlayerController.JumpKind.SUPER
            || kind == PlayerController.JumpKind.HYPER
            || kind == PlayerController.JumpKind.WALLBOUNCE;
        int count = boosted ? 10 : 6;
        for (int i = 0; i < count; i++) {
            float vx = MathUtils.random(-3.4f, 3.4f);
            float vy = MathUtils.random(0.4f, 2.4f);
            if (boosted) {
                particles.emitSpark(
                    pos.x + MathUtils.random(-0.25f, 0.25f), pos.y + 0.08f,
                    vx * 1.4f, vy * 1.2f,
                    MathUtils.random(0.11f, 0.18f), MathUtils.random(0.22f, 0.36f),
                    JUMP_SPARK_BOOST,
                    SPARK_WHITE_END,
                    false
                );
            } else {
                particles.emitDust(
                    pos.x + MathUtils.random(-0.25f, 0.25f), pos.y + 0.05f,
                    vx, vy,
                    MathUtils.random(0.14f, 0.24f), MathUtils.random(0.22f, 0.36f),
                    JUMP_DUST_COLOR
                );
            }
        }
    }

    @Override
    public void onDashed(Vector2 dir) {
        if (Math.abs(dir.x) > Math.abs(dir.y)) {
            currentScale.set(1.38f, 0.66f);
        } else if (Math.abs(dir.y) > Math.abs(dir.x)) {
            currentScale.set(0.66f, 1.38f);
        } else {
            currentScale.set(1.22f, 0.82f);
        }

        if (particles == null) return;
        Vector2 pos = player.getMotor().getPosition();
        float cy = pos.y + player.getStats().normalColliderSize.y * 0.5f;
        float baseAngle = MathUtils.atan2(-dir.y, -dir.x);
        boolean twoDash = player.getDashes().getMaxDashes() >= 2;
        Color startCol = twoDash ? DASH_BURST_TWO : DASH_BURST_ONE;

        for (int i = 0; i < 16; i++) {
            float angle = baseAngle + MathUtils.random(-0.85f, 0.85f);
            float spd = MathUtils.random(4.5f, 11.5f);
            particles.emitSpark(
                pos.x, cy,
                MathUtils.cos(angle) * spd, MathUtils.sin(angle) * spd,
                MathUtils.random(0.11f, 0.20f),
                MathUtils.random(0.20f, 0.38f),
                startCol, SPARK_WHITE_END,
                i % 2 == 0
            );
        }
    }

    @Override
    public void onLanded(float impactSpeed) {
        float t = MathUtils.clamp(impactSpeed / player.getStats().maxFall, 0.0f, 1.0f);
        currentScale.x = MathUtils.lerp(1.10f, 1.36f, t);
        currentScale.y = MathUtils.lerp(0.90f, 0.68f, t);
        if (wasInHighBigFall || impactSpeed >= 13.5f) {
            hardLandRollTimer = 0.18f;
        }
        wasInHighBigFall = false;
        airRollTimer = 0f;

        if (particles == null) return;
        Vector2 pos = player.getMotor().getPosition();
        int count = Math.round(MathUtils.lerp(4f, 14f, t));
        for (int i = 0; i < count; i++) {
            float side = (i % 2 == 0) ? 1f : -1f;
            float vx = side * MathUtils.random(1.4f, MathUtils.lerp(3.2f, 6.5f, t));
            float vy = MathUtils.random(0.3f, MathUtils.lerp(1.2f, 2.8f, t));
            particles.emitDust(
                pos.x + side * MathUtils.random(0.05f, 0.32f),
                pos.y + 0.04f,
                vx, vy,
                MathUtils.random(0.14f, MathUtils.lerp(0.22f, 0.32f, t)),
                MathUtils.random(0.20f, 0.38f),
                LAND_DUST_COLOR
            );
        }
    }

    @Override
    public void onRespawned() {
        currentScale.set(1.0f, 1.0f);
        ghostTrail.clear();
        airRollTimer = 0f;
        hardLandRollTimer = 0f;
        wasInHighBigFall = false;
        dyingOverride = false;
        introAnimOverride = null;
        animFrozen = false;
        animTimer = 0f;
        staminaBarAlpha = 0f;
        currentAnimKey = "idle";

        if (particles == null) return;
        Vector2 pos = player.getMotor().getPosition();
        float cy = pos.y + player.getStats().normalColliderSize.y * 0.5f;
        for (int i = 0; i < 14; i++) {
            float angle = i * (MathUtils.PI2 / 14f);
            float spd = MathUtils.random(2.4f, 5.2f);
            particles.emitSpark(
                pos.x, cy,
                MathUtils.cos(angle) * spd, MathUtils.sin(angle) * spd,
                MathUtils.random(0.14f, 0.24f),
                MathUtils.random(0.28f, 0.45f),
                RESPAWN_SPARK_COL,
                SPARK_WHITE_END,
                false
            );
        }
    }
}
