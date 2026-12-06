package com.Ruinfall.frontend.visuals;

import com.Ruinfall.frontend.world.LushCaveStage;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Renders the Lush Caves Tutorial Frog NPCs (inspired by Celeste's tutorial crow!).
 *
 * Each frog perches at {@code (hint.frogX, hint.frogY)}, breathes & blinks idly,
 * perks up with a cute excited hop + inflated throat croak when the player enters
 * its trigger radius, pops up a spring-animated minimalist keycap badge tethered
 * cleanly above the frog/obstacle, and playfully hops away once the player clears
 * the obstacle's dismiss threshold (resetting automatically if the player respawns
 * in that room).
 */
public class TutorialFrogRenderer {

    private enum FrogPhase {
        PERCHED,
        HOPPING_AWAY,
        DISMISSED
    }

    private static final class FrogState {
        FrogPhase phase = FrogPhase.PERCHED;
        float posX, posY;
        float vx, vy;
        float hopOffsetY = 0f;
        float hopVelY = 0f;
        boolean facingRight = true;

        float breathPhase = 0f;
        float blinkTimer = 2.4f;
        float blinkDuration = 0f;
        float croakTimer = 0f;
        float croakCooldown = 0f;

        boolean playerInside = false;
        float promptProgress = 0f; // 0..1 driver for spring scale-in
        float promptVelocity = 0f; // damped spring velocity
        float promptScale = 0f;

        int escapeHopsLeft = 3;
        float alpha = 1f;
        boolean initialized = false;
    }

    private static final float FROG_WORLD_SIZE = 1.0f; // Crisp 16x16 @ 16 px/world-unit

    private final Map<LushCaveStage.HintZone, FrogState> states = new IdentityHashMap<>();
    private final WorldHintRenderer ownedBadgeRenderer;
    private final WorldHintRenderer badgeRenderer;

    public TutorialFrogRenderer() {
        this.ownedBadgeRenderer = new WorldHintRenderer();
        this.badgeRenderer = this.ownedBadgeRenderer;
    }

    public TutorialFrogRenderer(WorldHintRenderer sharedHintRenderer) {
        if (sharedHintRenderer != null) {
            this.ownedBadgeRenderer = null;
            this.badgeRenderer = sharedHintRenderer;
        } else {
            this.ownedBadgeRenderer = new WorldHintRenderer();
            this.badgeRenderer = this.ownedBadgeRenderer;
        }
    }

    public void update(float dt, float playerX, float playerY, List<LushCaveStage.HintZone> hints) {
        update(dt, playerX, playerY, hints, null);
    }

    public void update(float dt, float playerX, float playerY, List<LushCaveStage.HintZone> hints, ParticleSystem particles) {
        if (dt <= 0f || hints == null) return;
        if (ownedBadgeRenderer != null) {
            ownedBadgeRenderer.update(dt);
        }

        for (int i = 0; i < hints.size(); i++) {
            LushCaveStage.HintZone hint = hints.get(i);
            if (!hint.hasFrog) continue;

            FrogState st = getOrInitState(hint, i);
            st.breathPhase += dt;

            if (st.phase == FrogPhase.PERCHED) {
                // Check dismiss condition first (player progressed past taught obstacle)
                if (hint.isDismissedBy(playerX, playerY)) {
                    st.phase = FrogPhase.HOPPING_AWAY;
                    st.escapeHopsLeft = 3;
                    st.facingRight = hint.facingRight;
                    float dir = st.facingRight ? 1f : -1f;
                    st.vx = dir * 5.2f;
                    st.vy = 7.4f;
                    emitHopParticles(particles, st.posX, st.posY, 6);
                    continue;
                }

                // Distance check to trigger prompt & greeting hop/croak
                float distToFrog = (float) Math.hypot(playerX - hint.frogX, playerY - hint.frogY);
                float distToPrompt = (float) Math.hypot(playerX - hint.promptX, playerY - hint.promptY);
                boolean inside = Math.min(distToFrog, distToPrompt) <= hint.triggerRadius;

                // Track facing subtly toward player when close, otherwise default perch facing
                if (inside && Math.abs(playerX - st.posX) > 0.6f) {
                    st.facingRight = playerX >= st.posX;
                } else {
                    st.facingRight = hint.facingRight;
                }

                // Trigger joyful greeting hop + croak when player first approaches
                if (inside && !st.playerInside) {
                    st.hopVelY = 4.6f;
                    st.croakTimer = 0.44f;
                    st.croakCooldown = 2.8f;
                    emitCroakParticles(particles, st.posX + (st.facingRight ? 0.35f : -0.35f), st.posY + 0.55f);
                }
                st.playerInside = inside;

                // Periodic playful croak while teaching
                if (inside) {
                    if (st.croakTimer > 0f) {
                        st.croakTimer = Math.max(0f, st.croakTimer - dt);
                    } else {
                        st.croakCooldown -= dt;
                        if (st.croakCooldown <= 0f) {
                            st.croakTimer = 0.40f;
                            st.croakCooldown = MathUtils.random(2.6f, 4.0f);
                            st.hopVelY = 2.8f;
                            emitCroakParticles(particles, st.posX + (st.facingRight ? 0.35f : -0.35f), st.posY + 0.55f);
                        }
                    }
                } else {
                    st.croakTimer = Math.max(0f, st.croakTimer - dt);
                }

                // Periodic idle blink
                if (st.blinkDuration > 0f) {
                    st.blinkDuration = Math.max(0f, st.blinkDuration - dt);
                } else {
                    st.blinkTimer -= dt;
                    if (st.blinkTimer <= 0f) {
                        st.blinkDuration = 0.13f;
                        st.blinkTimer = MathUtils.random(2.4f, 4.6f);
                    }
                }

                // Local greeting bounce physics
                if (st.hopOffsetY > 0f || st.hopVelY > 0f) {
                    st.hopVelY -= 24.0f * dt;
                    st.hopOffsetY += st.hopVelY * dt;
                    if (st.hopOffsetY <= 0f) {
                        st.hopOffsetY = 0f;
                        st.hopVelY = 0f;
                    }
                }

                // Damped spring animation for spatial keycap badge pop-in / fade-out
                float target = inside ? 1.0f : 0.0f;
                float stiffness = inside ? 175.0f : 120.0f;
                float damping = inside ? 15.5f : 18.0f;
                float force = (target - st.promptScale) * stiffness;
                st.promptVelocity = (st.promptVelocity + force * dt) * (float) Math.exp(-damping * dt);
                st.promptScale = MathUtils.clamp(st.promptScale + st.promptVelocity * dt, 0f, 1.25f);
                st.promptProgress = MathUtils.clamp(st.promptProgress + (inside ? 4.5f : -5.0f) * dt, 0f, 1f);

            } else if (st.phase == FrogPhase.HOPPING_AWAY) {
                // Shrink prompt out cleanly
                st.promptProgress = Math.max(0f, st.promptProgress - dt * 6.0f);
                st.promptScale = Math.max(0f, st.promptScale - dt * 5.0f);

                // Playful multi-hop parabolic escape arc
                st.vy -= 26.0f * dt;
                st.posX += st.vx * dt;
                st.posY += st.vy * dt;

                if (st.posY <= hint.frogY && st.vy < 0f) {
                    st.posY = hint.frogY;
                    st.escapeHopsLeft--;
                    if (st.escapeHopsLeft > 0) {
                        float dir = st.facingRight ? 1f : -1f;
                        st.vx = dir * (5.5f + (3 - st.escapeHopsLeft) * 0.9f);
                        st.vy = 6.8f + (3 - st.escapeHopsLeft) * 0.6f;
                        emitHopParticles(particles, st.posX, st.posY, 4);
                    } else {
                        // Final leap fades away gracefully
                        st.vy = 5.6f;
                    }
                }

                if (st.escapeHopsLeft <= 0) {
                    st.alpha = Math.max(0f, st.alpha - dt * 2.4f);
                    if (st.alpha <= 0.01f) {
                        st.phase = FrogPhase.DISMISSED;
                        st.alpha = 0f;
                    }
                }
            }
        }
    }

    /**
     * Resets all tutorial frogs back to their perches (e.g., full stage restart).
     */
    public void reset() {
        states.clear();
    }

    /**
     * Resets tutorial frogs belonging to the given room so players who respawn
     * in that room see the guide frog perched and ready again.
     */
    public void resetRoom(LushCaveStage.Room room) {
        if (room == null) return;
        for (Map.Entry<LushCaveStage.HintZone, FrogState> entry : states.entrySet()) {
            LushCaveStage.HintZone hint = entry.getKey();
            if (hint.frogX >= room.minX && hint.frogX < room.maxX
                    && hint.frogY >= room.minY - 2f && hint.frogY <= room.maxY + 2f) {
                FrogState st = entry.getValue();
                st.phase = FrogPhase.PERCHED;
                st.posX = hint.frogX;
                st.posY = hint.frogY;
                st.vx = 0f;
                st.vy = 0f;
                st.hopOffsetY = 0f;
                st.hopVelY = 0f;
                st.facingRight = hint.facingRight;
                st.playerInside = false;
                st.promptProgress = 0f;
                st.promptScale = 0f;
                st.promptVelocity = 0f;
                st.croakTimer = 0f;
                st.alpha = 1f;
            }
        }
    }

    /**
     * Renders the world-space 16x16 pixel-art Tutorial Frog sprites.
     * Call inside {@code batch.begin() ... batch.end()} with world camera projection.
     */
    public void renderFrogs(SpriteBatch batch, OrthographicCamera camera, List<LushCaveStage.HintZone> hints) {
        if (batch == null || camera == null || hints == null) return;
        LushCaveParallaxTextures.ensureLoaded();

        float left = camera.position.x - camera.viewportWidth * 0.65f;
        float right = camera.position.x + camera.viewportWidth * 0.65f;
        float bottom = camera.position.y - camera.viewportHeight * 0.65f;
        float top = camera.position.y + camera.viewportHeight * 0.65f;

        Color prev = batch.getColor();
        for (int i = 0; i < hints.size(); i++) {
            LushCaveStage.HintZone hint = hints.get(i);
            if (!hint.hasFrog) continue;

            FrogState st = getOrInitState(hint, i);
            if (st.phase == FrogPhase.DISMISSED || st.alpha <= 0.01f) continue;

            float drawX = st.posX;
            float drawY = st.posY + st.hopOffsetY;
            if (drawX + 1.5f < left || drawX - 1.5f > right || drawY + 1.5f < bottom || drawY - 1.5f > top) {
                continue;
            }

            // Pick crisp 16x16 pixel-art sprite frame
            Texture tex;
            boolean airborne = (st.phase == FrogPhase.HOPPING_AWAY && (st.posY > hint.frogY + 0.05f || st.vy > 0.2f))
                    || st.hopOffsetY > 0.08f;
            if (airborne) {
                tex = LushCaveParallaxTextures.frogHop;
            } else if (st.croakTimer > 0f) {
                tex = LushCaveParallaxTextures.frogCroak;
            } else if (st.blinkDuration > 0f) {
                tex = LushCaveParallaxTextures.frogBlink;
            } else {
                tex = LushCaveParallaxTextures.frogIdle;
            }

            // Subtle breathing / croak puff / hop stretch squash-and-stretch
            float scaleX = 1.0f;
            float scaleY = 1.0f;
            if (airborne) {
                scaleX = 1.08f;
                scaleY = 0.94f;
            } else if (st.croakTimer > 0f) {
                float puff = MathUtils.sin((st.croakTimer / 0.44f) * MathUtils.PI);
                scaleX = 1.0f + 0.10f * puff;
                scaleY = 1.0f + 0.06f * puff;
            } else {
                float breath = MathUtils.sin(st.breathPhase * 3.2f + i * 1.1f);
                scaleY = 1.0f + 0.045f * breath;
                scaleX = 1.0f - 0.035f * breath;
            }

            float w = FROG_WORLD_SIZE * scaleX;
            float h = FROG_WORLD_SIZE * scaleY;

            // Soft contact shadow directly under perched frog
            if (st.phase == FrogPhase.PERCHED) {
                float shadowScale = MathUtils.clamp(1.0f - st.hopOffsetY * 0.45f, 0.35f, 1.0f);
                batch.setColor(0.02f, 0.07f, 0.08f, 0.42f * st.alpha * shadowScale);
                batch.draw(
                        ProceduralTextures.getWhitePixel(),
                        st.posX - 0.34f * shadowScale, st.posY - 0.04f,
                        0.68f * shadowScale, 0.11f
                );
            }

            batch.setColor(1f, 1f, 1f, st.alpha);
            boolean flipX = !st.facingRight;
            batch.draw(
                    tex,
                    drawX - w * 0.5f, drawY - 0.06f,
                    w * 0.5f, 0f,
                    w, h,
                    1f, 1f,
                    0f,
                    0, 0, tex.getWidth(), tex.getHeight(),
                    flipX, false
            );
        }
        batch.setColor(prev);
    }

    /**
     * Renders the screen-space spring-animated pixel-art Celeste speech bubbles floating cleanly
     * above each perched Tutorial Frog with its downward pixel pointer tail aimed at the frog.
     * Call OUTSIDE {@code batch.begin() ... batch.end()}.
     */
    public void renderPrompts(SpriteBatch batch, OrthographicCamera camera, List<LushCaveStage.HintZone> hints) {
        if (batch == null || camera == null || hints == null) return;

        for (int i = 0; i < hints.size(); i++) {
            LushCaveStage.HintZone hint = hints.get(i);
            if (!hint.hasFrog) continue;

            FrogState st = states.get(hint);
            if (st == null || st.promptProgress <= 0.02f || st.promptScale <= 0.05f) continue;

            float alpha = st.promptProgress * st.promptProgress * (3.0f - 2.0f * st.promptProgress);
            // Float the pixel-art speech bubble cleanly above the perched Tutorial Frog
            float bubbleX = st.posX;
            float bubbleY = st.posY + 2.35f + st.hopOffsetY * 0.25f;
            badgeRenderer.renderKeycapBadge(
                    batch, camera,
                    bubbleX, bubbleY,
                    st.posX,
                    hint.key1, hint.label1,
                    hint.key2, hint.label2,
                    st.promptScale, alpha, i
            );
        }
    }

    /**
     * Convenience all-in-one render method.
     * - If called inside an active {@code batch.begin()}, renders world-space frogs only.
     * - If called outside {@code batch.begin()}, draws world-space frogs and then screen-space prompts.
     */
    public void render(SpriteBatch batch, OrthographicCamera camera, List<LushCaveStage.HintZone> hints) {
        if (batch == null || camera == null || hints == null) return;
        if (batch.isDrawing()) {
            renderFrogs(batch, camera, hints);
        } else {
            batch.setProjectionMatrix(camera.combined);
            batch.begin();
            renderFrogs(batch, camera, hints);
            batch.end();
            renderPrompts(batch, camera, hints);
        }
    }

    private FrogState getOrInitState(LushCaveStage.HintZone hint, int idx) {
        FrogState st = states.get(hint);
        if (st == null) {
            st = new FrogState();
            st.posX = hint.frogX;
            st.posY = hint.frogY;
            st.facingRight = hint.facingRight;
            st.breathPhase = idx * 1.17f;
            st.blinkTimer = MathUtils.random(1.5f, 3.8f);
            st.initialized = true;
            states.put(hint, st);
        }
        return st;
    }

    private void emitHopParticles(ParticleSystem particles, float x, float y, int count) {
        if (particles == null) return;
        for (int i = 0; i < count; i++) {
            boolean leaf = (i % 2 == 0);
            Color start = leaf
                    ? new Color(0.42f, 0.94f, 0.56f, 0.90f)
                    : new Color(0.62f, 0.98f, 0.88f, 0.85f);
            Color end = new Color(start.r, start.g, start.b, 0f);
            particles.spawn(
                    x + MathUtils.random(-0.25f, 0.25f), y + 0.08f,
                    MathUtils.random(-2.4f, 2.4f), MathUtils.random(1.8f, 4.0f),
                    0f, -14.0f, 1.8f,
                    MathUtils.random(0.28f, 0.52f),
                    MathUtils.random(0.09f, 0.14f), 0.02f,
                    start, end, !leaf, ParticleSystem.Shape.DIAMOND
            );
        }
    }

    private void emitCroakParticles(ParticleSystem particles, float x, float y) {
        if (particles == null) return;
        for (int i = 0; i < 3; i++) {
            particles.emitSpore(
                    x, y,
                    MathUtils.random(-0.8f, 0.8f), MathUtils.random(0.8f, 1.6f),
                    MathUtils.random(0.08f, 0.12f),
                    MathUtils.random(0.35f, 0.55f),
                    new Color(1.0f, 0.94f, 0.58f, 0.88f)
            );
        }
    }

    public void dispose() {
        if (ownedBadgeRenderer != null) {
            ownedBadgeRenderer.dispose();
        }
    }
}
