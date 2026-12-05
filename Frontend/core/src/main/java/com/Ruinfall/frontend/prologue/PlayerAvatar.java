package com.Ruinfall.frontend.prologue;

import com.Ruinfall.frontend.PlayerController;
import com.Ruinfall.frontend.core.MovementMath;
import com.Ruinfall.frontend.systems.AssetManager;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;

/**
 * Renders the 16x16 protagonist sprite sheet from AssetManager, procedural
 * 5-node trailing HairChain (coral/amber ready, cyan spent, white flash on refill),
 * squash-and-stretch, dash cyan afterimages, and low-stamina red flash & sweat drops.
 */
public class PlayerAvatar {
    private static class Afterimage {
        boolean active;
        TextureRegion frame;
        float x, y, w, h;
        int facing;
        float age, maxAge;
    }

    private static final int MAX_AFTERIMAGES = 4;

    private final PlayerController player;
    private final HairChain hair = new HairChain();
    private final PixelParticles particles;
    private final Afterimage[] afterimages = new Afterimage[MAX_AFTERIMAGES];

    private float scaleX = 1.0f;
    private float scaleY = 1.0f;
    private float animTimer = 0f;
    private float flashTimer = 0f;
    private float recoverTimer = 0f;
    private float sweatTimer = 0f;
    private float afterimageTimer = 0f;
    private float runDustTimer = 0f;
    private float wallFlakeTimer = 0f;
    private float prevVx = 0f;
    private String currentAnimKey = "idle";
    private int afterimageCursor = 0;

    public PlayerAvatar(PlayerController player, PixelParticles particles) {
        this.player = player;
        this.particles = particles;
        for (int i = 0; i < MAX_AFTERIMAGES; i++) {
            afterimages[i] = new Afterimage();
        }
        resetHair();
    }

    public void resetHair() {
        Vector2 pos = player.getMotor().getPosition();
        int facing = player.getFacingDirection();
        hair.reset(pos.x - facing * 0.1875f, pos.y + 1.50f);
        for (Afterimage a : afterimages) a.active = false;
    }

    public void onJumped() {
        scaleX = 0.75f;
        scaleY = 1.25f;
        if (particles != null) {
            Vector2 pos = player.getMotor().getPosition();
            particles.emitDustPuff(pos.x, pos.y, 5, 0f);
        }
    }

    public void onDashed(Vector2 dir) {
        if (Math.abs(dir.x) >= Math.abs(dir.y)) {
            scaleX = 1.25f;
            scaleY = 0.80f;
        } else {
            scaleX = 0.80f;
            scaleY = 1.25f;
        }
        afterimageTimer = 0f;
        if (particles != null) {
            Vector2 pos = player.getMotor().getPosition();
            particles.emitDashBurst(pos.x, pos.y + 0.7f, -dir.x, -dir.y);
        }
    }

    public void onLanded(float impactSpeed) {
        float t = MathUtils.clamp(impactSpeed / player.getStats().maxFall, 0f, 1f);
        scaleX = MathUtils.lerp(1.12f, 1.30f, t);
        scaleY = MathUtils.lerp(0.88f, 0.75f, t);
        if (t > 0.65f) {
            recoverTimer = 0.25f;
        }
        if (particles != null) {
            Vector2 pos = player.getMotor().getPosition();
            particles.emitDustPuff(pos.x, pos.y, Math.round(MathUtils.lerp(3f, 8f, t)), 0f);
        }
    }

    public void update(float dt) {
        scaleX = MovementMath.approach(scaleX, 1.0f, 12.0f * dt);
        scaleY = MovementMath.approach(scaleY, 1.0f, 12.0f * dt);
        flashTimer += dt;
        if (recoverTimer > 0f) {
            recoverTimer = Math.max(0f, recoverTimer - dt);
        }

        Vector2 pos = player.getMotor().getPosition();
        Vector2 vel = player.getVelocity();
        int facing = player.getFacingDirection();

        // Update trailing hair chain
        float anchorX = pos.x - facing * 0.1875f;
        float anchorY = pos.y + 1.50f;
        int dashCount = player.isCanDash() ? player.getDashes().getCurrentDashes() : 1;
        hair.update(dt, anchorX, anchorY, vel.x, vel.y, facing, dashCount);

        // Resolve animation
        String nextKey = resolveAnimKey();
        if (!nextKey.equals(currentAnimKey)) {
            currentAnimKey = nextKey;
            animTimer = 0f;
        } else {
            // Pause climb frame when stationary on wall
            boolean pauseClimb = "climb".equals(currentAnimKey) && Math.abs(vel.y) < 0.2f;
            if (!pauseClimb) {
                animTimer += dt;
            }
        }

        // Update fading dash afterimages
        for (Afterimage a : afterimages) {
            if (!a.active) continue;
            a.age += dt;
            if (a.age >= a.maxAge) a.active = false;
        }

        boolean inDash = player.getStateMachine().getCurrentState() == player.getDashState();
        if (inDash) {
            afterimageTimer -= dt;
            if (afterimageTimer <= 0f) {
                afterimageTimer = 0.04f;
                spawnAfterimage(pos, facing);
            }
        }

        // Movement particles: sharp turn dust, running puffs, wall flakes, low-stamina sweat
        boolean grounded = player.getMotor().isGrounded();
        if (grounded) {
            if (Math.abs(vel.x) > 4.5f) {
                if (Math.abs(prevVx) > 4.5f && Math.signum(prevVx) != Math.signum(vel.x)) {
                    particles.emitTurnDust(pos.x, pos.y, (int) Math.signum(vel.x));
                }
                runDustTimer -= dt;
                if (runDustTimer <= 0f) {
                    runDustTimer = 0.14f;
                    particles.emitDustPuff(pos.x - Math.signum(vel.x) * 0.25f, pos.y, 1, -vel.x * 0.12f);
                }
            } else {
                runDustTimer = 0f;
            }
        }

        boolean inClimb = player.getStateMachine().getCurrentState() == player.getClimbState();
        boolean wallSliding = !grounded && !inClimb && vel.y < -0.5f && player.getInput().getMoveX() != 0
            && player.getMotor().checkWall(player.getInput().getMoveX(), 0.08f);
        if ((inClimb && Math.abs(vel.y) > 0.5f) || wallSliding) {
            wallFlakeTimer -= dt;
            if (wallFlakeTimer <= 0f) {
                wallFlakeTimer = 0.09f;
                int wDir = inClimb ? facing : player.getInput().getMoveX();
                particles.emitWallFlake(pos.x + wDir * 0.42f, pos.y + MathUtils.random(0.25f, 1.0f), wDir);
            }
        } else {
            wallFlakeTimer = 0f;
        }

        if (inClimb && player.getStamina().isLowStamina()) {
            sweatTimer -= dt;
            if (sweatTimer <= 0f) {
                sweatTimer = 0.25f;
                particles.emitSweatDrop(pos.x, pos.y + 1.55f, facing);
            }
        } else {
            sweatTimer = 0f;
        }

        prevVx = vel.x;
    }

    private void spawnAfterimage(Vector2 pos, int facing) {
        TextureRegion frame = getCurrentFrame();
        if (frame == null) return;
        Afterimage a = afterimages[afterimageCursor];
        afterimageCursor = (afterimageCursor + 1) % MAX_AFTERIMAGES;
        a.active = true;
        a.frame = frame;
        a.w = 2.0f * scaleX;
        a.h = 2.0f * scaleY;
        a.x = PrologueCamera.snapToPixel(pos.x - a.w * 0.5f);
        a.y = PrologueCamera.snapToPixel(pos.y);
        a.facing = facing;
        a.age = 0f;
        a.maxAge = 0.25f;
    }

    private String resolveAnimKey() {
        var state = player.getStateMachine().getCurrentState();
        if (state == player.getDashState()) return "dash";
        if (state == player.getClimbState()) return "climb";

        boolean grounded = player.getMotor().isGrounded();
        Vector2 vel = player.getVelocity();
        if (!grounded) {
            boolean sliding = vel.y < -0.5f && player.getInput().getMoveX() != 0
                && player.getMotor().checkWall(player.getInput().getMoveX(), 0.08f);
            if (sliding) return "dangling";
            if (vel.y > 0.5f) return "rise";
            if (vel.y < -15.0f) return "bigfall";
            return "fall";
        }
        if (recoverTimer > 0f && Math.abs(vel.x) < 1.5f) return "fall_recover";
        if (Math.abs(vel.x) > 0.6f) return "run";

        // Standing near a ledge edge -> edge teeter animation
        int facing = player.getFacingDirection();
        if (player.getMotor().checkOpenSpaceAtOffset(facing * 0.55f, -0.35f)) {
            return "edge";
        }
        return "idle";
    }

    private TextureRegion getCurrentFrame() {
        AssetManager am = AssetManager.getInstance();
        if ("rise".equals(currentAnimKey)) {
            Animation<TextureRegion> fall = am.getPlayerAnimation("fall");
            return fall != null ? fall.getKeyFrame(0f) : null;
        }
        Animation<TextureRegion> anim = am.getPlayerAnimation(currentAnimKey);
        if (anim == null) anim = am.getPlayerAnimation("idle");
        return anim != null ? anim.getKeyFrame(animTimer) : null;
    }

    public void render(SpriteBatch batch, Texture whitePixel) {
        if (whitePixel == null) return;

        // 1. Dash cyan afterimages
        for (Afterimage a : afterimages) {
            if (!a.active || a.frame == null) continue;
            float alpha = (1.0f - a.age / a.maxAge) * 0.55f;
            batch.setColor(ProloguePalette.HAIR_CYAN.r, ProloguePalette.HAIR_CYAN.g, ProloguePalette.HAIR_CYAN.b, alpha);
            if (a.facing < 0) {
                batch.draw(a.frame, a.x + a.w, a.y, -a.w, a.h);
            } else {
                batch.draw(a.frame, a.x, a.y, a.w, a.h);
            }
        }

        // 2. Trailing hair/scarf behind sprite
        renderHair(batch, whitePixel);

        // 3. Protagonist 16x16 sprite
        Vector2 pos = player.getMotor().getPosition();
        float drawW = 2.0f * scaleX;
        float drawH = 2.0f * scaleY;
        float drawX = PrologueCamera.snapToPixel(pos.x - drawW * 0.5f);
        float drawY = PrologueCamera.snapToPixel(pos.y);

        boolean lowStamFlash = player.getStateMachine().getCurrentState() == player.getClimbState()
            && player.getStamina().isLowStamina()
            && (((int) (flashTimer * 20.0f)) % 2 == 0);

        batch.setColor(lowStamFlash ? ProloguePalette.LOW_STAMINA_RED : Color.WHITE);
        TextureRegion frame = getCurrentFrame();
        if (frame != null) {
            if (player.getFacingDirection() < 0) {
                batch.draw(frame, drawX + drawW, drawY, -drawW, drawH);
            } else {
                batch.draw(frame, drawX, drawY, drawW, drawH);
            }
        } else {
            batch.draw(whitePixel, drawX + 0.6f, drawY, 0.8f, 1.375f);
        }
        batch.setColor(Color.WHITE);
    }

    private void renderHair(SpriteBatch batch, Texture whitePixel) {
        final float px = 1.0f / 8.0f;
        boolean hasDash = !player.isCanDash() || player.getDashes().getCurrentDashes() > 0;
        boolean flash = hair.isWhiteFlash();

        // Pass 1: 1-px dark outline around each hair circle
        batch.setColor(ProloguePalette.HAIR_OUTLINE);
        for (int i = 0; i < HairChain.NODE_COUNT; i++) {
            int r = (i < 2) ? 2 : 1;
            drawPixelDisk(batch, whitePixel, hair.getNodePxX(i), hair.getNodePxY(i), r + 1, px);
        }

        // Pass 2: inner colored hair pixels (coral->amber ready, cyan spent, white on refill)
        for (int i = 0; i < HairChain.NODE_COUNT; i++) {
            int r = (i < 2) ? 2 : 1;
            if (flash) {
                batch.setColor(ProloguePalette.FLASH_WHITE);
            } else if (!hasDash) {
                batch.setColor(ProloguePalette.HAIR_CYAN);
            } else {
                float t = (float) i / (HairChain.NODE_COUNT - 1);
                batch.setColor(
                    MathUtils.lerp(ProloguePalette.HAIR_CORAL.r, ProloguePalette.HAIR_AMBER.r, t),
                    MathUtils.lerp(ProloguePalette.HAIR_CORAL.g, ProloguePalette.HAIR_AMBER.g, t),
                    MathUtils.lerp(ProloguePalette.HAIR_CORAL.b, ProloguePalette.HAIR_AMBER.b, t),
                    1.0f
                );
            }
            drawPixelDisk(batch, whitePixel, hair.getNodePxX(i), hair.getNodePxY(i), r, px);
        }
        batch.setColor(Color.WHITE);
    }

    private void drawPixelDisk(SpriteBatch batch, Texture whitePixel, float cxPx, float cyPx, int radiusPx, float px) {
        int cx = Math.round(cxPx);
        int cy = Math.round(cyPx);
        for (int dy = -radiusPx; dy <= radiusPx; dy++) {
            for (int dx = -radiusPx; dx <= radiusPx; dx++) {
                if (dx * dx + dy * dy <= radiusPx * radiusPx) {
                    batch.draw(whitePixel, (cx + dx) * px, (cy + dy) * px, px, px);
                }
            }
        }
    }

    public Vector2 getHairTipWorld() {
        return hair.getNodeWorld(HairChain.NODE_COUNT - 1);
    }
}
