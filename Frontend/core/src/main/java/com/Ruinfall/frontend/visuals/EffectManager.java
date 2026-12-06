package com.Ruinfall.frontend.visuals;

import com.Ruinfall.frontend.objects.Interactables.Barrels;
import com.Ruinfall.frontend.objects.Interactables.CrystalStalactite;
import com.Ruinfall.frontend.objects.Interactables.PlayerBomb;
import com.Ruinfall.frontend.objects.Interactables.Stalactite;
import com.Ruinfall.frontend.objects.items.Item;
import com.Ruinfall.frontend.objects.items.ItemType;
import com.Ruinfall.frontend.systems.AssetManager;
import com.Ruinfall.frontend.systems.GameEventBus;
import com.Ruinfall.frontend.systems.GameSettings;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;

/**
 * Central VFX & Game Feel coordinator (Singleton + GameEventBus Observer).
 * Owns ParticleSystem, CameraShake, HitstopManager, and screen flash frames.
 */
public class EffectManager {
    public static final class TunnelBreachPayload {
        public final float x, y, dirX, dirY;
        public TunnelBreachPayload(float x, float y, float dirX, float dirY) {
            this.x = x;
            this.y = y;
            this.dirX = dirX;
            this.dirY = dirY;
        }
    }

    public static final class StageChangePayload {
        public final float x, y;
        public final int stageNumber;
        public StageChangePayload(float x, float y, int stageNumber) {
            this.x = x;
            this.y = y;
            this.stageNumber = stageNumber;
        }
    }

    public static final class BulletVfxPayload {
        public final float x, y, vx, vy;
        public final boolean isBubble;
        public final boolean isPlayerBullet;
        public BulletVfxPayload(float x, float y, float vx, float vy, boolean isBubble, boolean isPlayerBullet) {
            this.x = x;
            this.y = y;
            this.vx = vx;
            this.vy = vy;
            this.isBubble = isBubble;
            this.isPlayerBullet = isPlayerBullet;
        }
    }

    public static final class BubblePopPayload {
        public final float x, y;
        public final boolean diagonal;
        public BubblePopPayload(float x, float y, boolean diagonal) {
            this.x = x;
            this.y = y;
            this.diagonal = diagonal;
        }
    }

    public static final class OrbPopPayload {
        public final float x, y;
        public final boolean destroyedByPlayer;
        public OrbPopPayload(float x, float y, boolean destroyedByPlayer) {
            this.x = x;
            this.y = y;
            this.destroyedByPlayer = destroyedByPlayer;
        }
    }

    public static final class BlinkPayload {
        public final float x, y;
        public final boolean arrival;
        public BlinkPayload(float x, float y, boolean arrival) {
            this.x = x;
            this.y = y;
            this.arrival = arrival;
        }
    }

    public static final class DashVfxPayload {
        public final float x, y, dirX, dirY;
        public DashVfxPayload(float x, float y, float dirX, float dirY) {
            this.x = x;
            this.y = y;
            this.dirX = dirX;
            this.dirY = dirY;
        }
    }

    public static final class PointPayload {
        public final float x, y;
        public PointPayload(float x, float y) {
            this.x = x;
            this.y = y;
        }
    }

    public static final class MutablePointPayload {
        public float x, y;
    }

    public static final class ShockwaveUltimatePayload {
        public final float x, y, radius;
        public final int convertedCount;
        public ShockwaveUltimatePayload(float x, float y, float radius, int convertedCount) {
            this.x = x;
            this.y = y;
            this.radius = radius;
            this.convertedCount = convertedCount;
        }
    }

    public static final class WallBreachPayload {
        public final float x, y;
        public final int wallSide;
        public WallBreachPayload(float x, float y, int wallSide) {
            this.x = x;
            this.y = y;
            this.wallSide = wallSide;
        }
    }

    public static final class BossHitPayload {
        public final float x, y, dirX, dirY;
        public final int damage;
        public final boolean melee;

        public BossHitPayload(float x, float y, float dirX, float dirY, int damage, boolean melee) {
            this.x = x;
            this.y = y;
            this.dirX = dirX;
            this.dirY = dirY;
            this.damage = damage;
            this.melee = melee;
        }
    }

    private static volatile EffectManager instance;

    private static final Color COL_DASH_START = new Color(0.75f, 0.92f, 1f, 0.9f);
    private static final Color COL_DASH_END = new Color(0.85f, 0.95f, 1f, 0.7f);
    private static final Color COL_GRAPPLE = new Color(1f, 0.92f, 0.35f, 1f);
    private static final Color COL_ROCK_SHARD = new Color(0.55f, 0.62f, 0.70f, 1f);
    private static final Color COL_ROCK_DUST = new Color(0.80f, 0.82f, 0.85f, 0.65f);
    private static final Color COL_BARREL_WOOD = new Color(0.55f, 0.34f, 0.16f, 1f);
    private static final Color COL_BARREL_GOLD = new Color(1.0f, 0.85f, 0.35f, 1f);
    private static final Color COL_BARREL_RING = new Color(1f, 0.75f, 0.25f, 0.95f);
    private static final Color COL_BARREL_FIRE = new Color(1f, 0.48f, 0.12f, 1f);
    private static final Color COL_BARREL_DARK = new Color(0.45f, 0.28f, 0.14f, 1f);
    private static final Color COL_BARREL_FLASH = new Color(1f, 0.88f, 0.55f, 0.45f);
    private static final Color COL_RESPAWN_RING = new Color(0.95f, 0.78f, 0.38f, 0.85f);
    private static final Color COL_RESPAWN_BURST = new Color(0.92f, 0.75f, 0.42f, 0.9f);
    private static final Color COL_BOSS_DEATH_FLASH = new Color(1f, 1f, 1f, 0.55f);
    private static final Color COL_BOSS_DEFEAT_RING = new Color(0.85f, 0.96f, 1.0f, 1.0f);
    private static final Color COL_BOSS_DEFEAT_GLOW = new Color(0.70f, 0.95f, 1.0f, 0.95f);
    private static final Color COL_BOSS_DEFEAT_FLASH = new Color(1f, 1f, 1f, 0.65f);
    private static final Color COL_BOMB_RING = new Color(1.0f, 0.78f, 0.22f, 0.95f);
    private static final Color COL_BOMB_FIRE = new Color(1.0f, 0.52f, 0.14f, 1f);
    private static final Color COL_BOMB_SMOKE = new Color(0.35f, 0.36f, 0.40f, 0.75f);
    private static final Color COL_BOMB_FLASH = new Color(1f, 0.82f, 0.40f, 0.32f);
    private static final Color COL_SPIKE_RED = new Color(0.95f, 0.22f, 0.26f, 1f);
    private static final Color COL_SPIKE_SPARK = new Color(1.0f, 0.85f, 0.45f, 0.9f);
    private static final Color COL_SPIKE_FLASH = new Color(0.95f, 0.18f, 0.20f, 0.28f);
    private static final Color COL_TUNNEL_DIRT = new Color(0.52f, 0.42f, 0.32f, 0.95f);
    private static final Color COL_TUNNEL_DUST = new Color(0.70f, 0.65f, 0.60f, 0.65f);
    private static final Color COL_STAGE2_TELE = new Color(1.0f, 0.65f, 0.15f, 0.90f);
    private static final Color COL_BOSS_HIT_GOLD = new Color(1.0f, 0.78f, 0.28f, 1f);
    private static final Color COL_BULLET_BUBBLE = new Color(0.55f, 0.90f, 1f, 0.8f);
    private static final Color COL_BULLET_ORANGE = new Color(1f, 0.78f, 0.30f, 0.9f);
    private static final Color COL_BUBBLE_POP = new Color(0.45f, 0.88f, 1f, 0.85f);
    private static final Color COL_ORB_PLAYER_POP = new Color(1.0f, 0.48f, 1.0f, 0.92f);
    private static final Color COL_ORB_EXP_POP = new Color(0.86f, 0.30f, 0.98f, 0.80f);
    private static final Color COL_ORB_BURST = new Color(0.92f, 0.36f, 1.0f, 0.92f);
    private static final Color COL_ORB_SPARK_S = new Color(1.0f, 0.88f, 1.0f, 0.95f);
    private static final Color COL_ORB_SPARK_E = new Color(0.82f, 0.24f, 1.0f, 0.0f);
    private static final Color COL_DEFLECT_S = new Color(0.80f, 0.94f, 1.0f, 0.98f);
    private static final Color COL_DEFLECT_E = new Color(0.45f, 0.62f, 1.0f, 0.0f);
    private static final Color COL_DEFLECT_RING = new Color(0.62f, 0.84f, 1.0f, 0.85f);
    private static final Color COL_DEFLECT_OUTER = new Color(0.68f, 0.48f, 1.0f, 0.80f);
    private static final Color COL_SHIELD_SHATTER = new Color(0.55f, 0.90f, 1.0f, 0.95f);
    private static final Color COL_SHIELD_VIOLET = new Color(0.76f, 0.44f, 1.0f, 0.96f);
    private static final Color COL_SHIELD_BURST = new Color(0.62f, 0.92f, 1.0f, 0.95f);
    private static final Color COL_SHIELD_FLASH = new Color(0.60f, 0.92f, 1.0f, 0.40f);
    private static final Color COL_PILLAR_HIT = new Color(0.55f, 0.88f, 1.0f, 0.95f);
    private static final Color COL_PILLAR_SHARD = new Color(0.46f, 0.80f, 0.98f, 1f);
    private static final Color COL_BLINK_TELE_RING = new Color(0.92f, 0.36f, 1.0f, 0.88f);
    private static final Color COL_BLINK_TELE_PART = new Color(0.94f, 0.50f, 1.0f, 0.9f);
    private static final Color COL_BLINK_ARR = new Color(1.0f, 0.55f, 1.0f, 0.95f);
    private static final Color COL_BLINK_DEP = new Color(0.65f, 0.40f, 1.0f, 0.80f);
    private static final Color COL_BLINK_FLASH = new Color(0.85f, 0.45f, 1.0f, 0.22f);
    private static final Color COL_PLAYER_SHIELD_RING = new Color(0.45f, 0.92f, 1.0f, 0.95f);
    private static final Color COL_PLAYER_SHIELD_BURST = new Color(0.35f, 0.90f, 1.0f, 0.96f);
    private static final Color COL_PLAYER_SHIELD_E = new Color(0.32f, 0.88f, 1.0f, 0.0f);
    private static final Color COL_ULT_RING = new Color(0.28f, 0.96f, 1.0f, 1.0f);
    private static final Color COL_ULT_INNER = new Color(1.0f, 0.92f, 0.42f, 0.96f);
    private static final Color COL_ULT_BURST = new Color(0.32f, 0.96f, 1.0f, 1f);
    private static final Color COL_ULT_FLASH = new Color(0.55f, 0.96f, 1.0f, 0.32f);
    private static final Color COL_ITEM_LIFE = new Color(0.32f, 0.98f, 0.48f, 0.95f);
    private static final Color COL_ITEM_SHIELD_RING = new Color(0.35f, 0.90f, 1.0f, 0.95f);
    private static final Color COL_ITEM_SHIELD_BURST = new Color(0.45f, 0.95f, 1.0f, 0.95f);
    private static final Color COL_BREACH_RING = new Color(1.0f, 0.78f, 0.35f, 0.95f);
    private static final Color COL_BREACH_OUT = new Color(0.45f, 0.42f, 0.48f, 0.96f);
    private static final Color COL_BREACH_IN = new Color(0.58f, 0.56f, 0.64f, 0.90f);
    private static final Color COL_BREACH_GLOW = new Color(1.0f, 0.72f, 0.30f, 0.95f);
    private static final Color COL_BREACH_FLASH = new Color(1.0f, 0.85f, 0.55f, 0.48f);
    private static final Color COL_VOLCANIC_RING = new Color(1.0f, 0.28f, 0.12f, 0.98f);
    private static final Color COL_VOLCANIC_FIRE = new Color(1.0f, 0.36f, 0.12f, 0.98f);
    private static final Color COL_VOLCANIC_GOLD = new Color(1.0f, 0.86f, 0.35f, 0.95f);
    private static final Color COL_VOLCANIC_FLASH = new Color(1.0f, 0.35f, 0.18f, 0.78f);
    private static final Color COL_LAVA_RING = new Color(1.0f, 0.42f, 0.12f, 0.96f);
    private static final Color COL_LAVA_FLASH = new Color(1.0f, 0.25f, 0.08f, 0.52f);
    private static final Color COL_BLITZ_TRAIL = new Color(0.42f, 0.78f, 1.0f, 0.90f);
    private static final Color COL_BLITZ_SPARK_S = new Color(0.75f, 0.96f, 1.0f, 0.95f);
    private static final Color COL_BLITZ_SPARK_E = new Color(0.55f, 0.40f, 1.0f, 0f);
    private static final Color COL_VOLC_END = new Color(0.95f, 0.12f, 0.04f, 0f);
    private static final Color COL_STAL_SHAKE = new Color(0.65f, 0.70f, 0.75f, 0.85f);
    private static final Color COL_STAL_REGEN = new Color(0.65f, 0.95f, 1f, 0.9f);
    private static final Color COL_SLIME_DEBUFF = new Color(0.35f, 0.95f, 0.25f, 0.85f);
    private static final Color COL_VEL_TRAIL = new Color(0.88f, 0.95f, 1f, 0.55f);
    private static final Color COL_FUSE_HOT = new Color(1.0f, 0.35f, 0.15f, 1.0f);
    private static final Color COL_FUSE_WARN = new Color(1.0f, 0.86f, 0.30f, 1.0f);
    private static final Color COL_DISSOLVE = new Color(0.72f, 0.96f, 1.0f, 0.95f);
    private static final Color COL_MOUTH_GRAB = new Color(1.0f, 0.42f, 0.24f, 0.95f);
    private static final Color COL_CARRY_CRYSTAL = new Color(0.55f, 0.88f, 1.0f, 0.92f);
    private static final Color COL_FLOOR_RING = new Color(1.0f, 0.48f, 0.16f, 0.96f);
    private static final Color COL_SLASH_CUT_CORE = new Color(1.0f, 0.98f, 0.86f, 0.96f);
    private static final Color COL_SLASH_CUT_SPARK = new Color(0.55f, 0.96f, 1.0f, 0.92f);
    private static final Color COL_SLASH_CUT_END = new Color(0.45f, 0.92f, 1.0f, 0.0f);

    private static final int MAX_SPRITE_BURSTS = 24;
    private static final int ANIM_ACID_SPLASH = 1;

    private static final class WorldSpriteBurst {
        boolean active;
        float x;
        float y;
        float width;
        float height;
        float elapsed;
        float duration;
        int animType;
    }

    private ParticleSystem particles = new ParticleSystem();
    private final CameraShake cameraShake = new CameraShake();
    private final HitstopManager hitstop = new HitstopManager();
    private final MutablePointPayload slashCutPayload = new MutablePointPayload();
    private final WorldSpriteBurst[] spriteBursts = new WorldSpriteBurst[MAX_SPRITE_BURSTS];
    private int spriteBurstCursor = 0;
    private VfxManager runtimeVfx;
    private CameraFollow runtimeCamera;

    private float flashTimer;
    private float flashDuration = 0.10f;
    private final Color flashColor = new Color(1f, 0.95f, 0.8f, 0.45f);
    private final Color scratchColor = new Color();
    private final Color prevBatchColor = new Color();

    private EffectManager() {
        for (int i = 0; i < spriteBursts.length; i++) {
            spriteBursts[i] = new WorldSpriteBurst();
        }
        subscribeToEvents();
    }

    public static EffectManager getInstance() {
        EffectManager current = instance;
        if (current == null) {
            synchronized (EffectManager.class) {
                current = instance;
                if (current == null) {
                    current = new EffectManager();
                    instance = current;
                }
            }
        }
        return current;
    }

    /**
     * Binds the active stage-1 runtime engine (ParticleSystem, VfxManager, CameraFollow)
     * so all GameEventBus VFX route through a single unified pipeline.
     */
    public void bindRuntime(ParticleSystem runtimeParticles, VfxManager vfx, CameraFollow camera) {
        if (runtimeParticles != null) {
            this.particles = runtimeParticles;
        }
        this.runtimeVfx = vfx;
        this.runtimeCamera = camera;
    }

    public boolean isRuntimeBound() {
        return runtimeVfx != null || runtimeCamera != null;
    }

    private void addTrauma(float amount) {
        float scale = GameSettings.getInstance().getVfxIntensity().getScreenShakeScale();
        if (scale <= 0f) return;
        cameraShake.addTrauma(amount * scale);
        if (runtimeCamera != null) {
            runtimeCamera.addTrauma(amount);
        }
    }

    private void triggerHitstop(float duration) {
        GameSettings.VfxIntensity intensity = GameSettings.getInstance().getVfxIntensity();
        if (!intensity.isHitstopEnabled()) return;
        float scaled = duration * intensity.getHitstopScale();
        if (scaled <= 0f) return;
        hitstop.trigger(scaled);
        if (runtimeVfx != null) {
            runtimeVfx.triggerHitStop(duration);
        }
    }

    private void emitRingVfx(float x, float y, float startRadius, float maxRadius, float thickness, float duration, Color color) {
        particles.emitShockwave(x, y, startRadius, maxRadius, thickness, duration, color);
        if (runtimeVfx != null) {
            runtimeVfx.triggerImpactRing(x, y, color, maxRadius, duration);
        }
    }

    public void subscribeToEvents() {
        GameEventBus bus = GameEventBus.getInstance();

        bus.subscribe(GameEventBus.GameEvent.PLAYER_DASH_START, (event, payload) -> {
            if (payload instanceof DashVfxPayload p) {
                float angleDeg = MathUtils.atan2(-p.dirY, -p.dirX) * MathUtils.radiansToDegrees;
                particles.emitDirectional(p.x, p.y, angleDeg, 55f, 10, 4f, 11f, 4f, 0f, 0.22f, 0.28f, COL_DASH_START);
            }
        });

        bus.subscribe(GameEventBus.GameEvent.PLAYER_DASH_END, (event, payload) -> {
            if (payload instanceof DashVfxPayload p) {
                float angleDeg = MathUtils.atan2(p.dirY, p.dirX) * MathUtils.radiansToDegrees;
                particles.emitDirectional(p.x, p.y, angleDeg, 70f, 6, 2f, 6f, 5f, 0f, 0.16f, 0.22f, COL_DASH_END);
            }
        });

        bus.subscribe(GameEventBus.GameEvent.GRAPPLE_LATCHED, (event, payload) -> {
            if (payload instanceof PointPayload p) {
                particles.emitBurst(p.x, p.y, 12, 3f, 9f, 5f, 4f, 0.12f, 0.22f, 0.18f, 0.30f, COL_GRAPPLE);
            }
        });

        bus.subscribe(GameEventBus.GameEvent.ROCK_SHATTERED, (event, payload) -> {
            if (payload instanceof Stalactite s) {
                float cx = s.getX() + s.getWidth() * 0.5f;
                float cy = s.getY() + s.getHeight() * 0.5f;
                particles.emitBurst(cx, cy, 14, 3f, 10f, 2f, 28f, 0.14f, 0.28f, 0.30f, 0.55f, COL_ROCK_SHARD);
                particles.emitBurst(cx, cy, 8, 1.5f, 4.5f, 4f, 0f, 0.25f, 0.45f, 0.25f, 0.45f, COL_ROCK_DUST);
            }
        });

        bus.subscribe(GameEventBus.GameEvent.CRYSTAL_SHATTERED, (event, payload) -> {
            if (payload instanceof CrystalStalactite s) {
                float cx = s.getX() + s.getWidth() * 0.5f;
                float cy = s.getY() + s.getHeight() * 0.5f;
                particles.emitBurst(cx, cy, 14, 3f, 10f, 2f, 22f, 0.12f, 0.24f, 0.28f, 0.50f, Color.CYAN);
            }
        });

        bus.subscribe(GameEventBus.GameEvent.BARREL_HIT, (event, payload) -> {
            if (payload instanceof Barrels.BarrelHitPayload p) {
                particles.emitBurst(p.x, p.y, 7, 2.5f, 7.5f, 2.5f, 22f, 0.12f, 0.22f, 0.20f, 0.36f, COL_BARREL_WOOD);
                particles.emitBurst(p.x, p.y, 6, 4.0f, 10.5f, 4.0f, 10f, 0.08f, 0.16f, 0.14f, 0.26f, COL_BARREL_GOLD);
            }
        });

        bus.subscribe(GameEventBus.GameEvent.BARREL_EXPLODED, (event, payload) -> {
            if (payload instanceof Barrels.BarrelExplosionPayload p) {
                float cx = p.x + 0.7f;
                float cy = p.y + 0.8f;
                emitRingVfx(cx, cy, 0.4f, 4.5f, 0.22f, 0.28f, COL_BARREL_RING);
                particles.emitBurst(cx, cy, 20, 4f, 14f, 3f, 5f, 0.18f, 0.36f, 0.28f, 0.52f, COL_BARREL_FIRE);
                particles.emitBurst(cx, cy, 12, 3f, 11f, 1.5f, 26f, 0.16f, 0.30f, 0.35f, 0.65f, COL_BARREL_DARK);
                addTrauma(0.42f);
                triggerHitstop(0.045f);
                triggerFlash(COL_BARREL_FLASH, 0.10f);
            }
        });

        bus.subscribe(GameEventBus.GameEvent.BARREL_RESPAWNED, (event, payload) -> {
            if (payload instanceof PointPayload p) {
                emitRingVfx(p.x, p.y, 0.2f, 2.0f, 0.12f, 0.25f, COL_RESPAWN_RING);
                particles.emitBurst(p.x, p.y, 10, 2f, 6f, 3.5f, -4f, 0.12f, 0.22f, 0.22f, 0.40f, COL_RESPAWN_BURST);
            }
        });

        bus.subscribe(GameEventBus.GameEvent.BOSS_DEATH_STARTED, (event, payload) -> {
            if (payload instanceof PointPayload p) {
                emitRingVfx(p.x, p.y, 0.5f, 8.0f, 0.30f, 0.45f, Color.WHITE);
                addTrauma(0.45f);
                triggerHitstop(0.07f);
                triggerFlash(COL_BOSS_DEATH_FLASH, 0.18f);
            }
        });

        bus.subscribe(GameEventBus.GameEvent.BOSS_DEFEATED, (event, payload) -> {
            if (payload instanceof PointPayload p) {
                emitRingVfx(p.x, p.y, 0.8f, 14.0f, 0.38f, 0.60f, COL_BOSS_DEFEAT_RING);
                particles.emitBurst(p.x, p.y, 40, 3f, 14f, 2.0f, -6f, 0.20f, 0.46f, 0.45f, 0.95f, Color.WHITE);
                particles.emitBurst(p.x, p.y, 24, 2f, 10f, 2.5f, -8f, 0.18f, 0.38f, 0.50f, 1.0f, COL_BOSS_DEFEAT_GLOW);
                addTrauma(0.60f);
                triggerFlash(COL_BOSS_DEFEAT_FLASH, 0.22f);
            }
        });

        bus.subscribe(GameEventBus.GameEvent.PLAYER_BOMB_EXPLODED, (event, payload) -> {
            if (payload instanceof PlayerBomb.BombExplosionPayload p) {
                emitRingVfx(p.x, p.y, 0.35f, p.radius, 0.20f, 0.26f, COL_BOMB_RING);
                particles.emitBurst(p.x, p.y, 22, 4f, 15f, 3f, 6f, 0.16f, 0.34f, 0.26f, 0.50f, COL_BOMB_FIRE);
                particles.emitBurst(p.x, p.y, 10, 2f, 7f, 4f, -4f, 0.20f, 0.38f, 0.30f, 0.55f, COL_BOMB_SMOKE);
                addTrauma(0.36f);
                triggerHitstop(0.035f);
                triggerFlash(COL_BOMB_FLASH, 0.08f);
            }
        });

        bus.subscribe(GameEventBus.GameEvent.PLAYER_HIT_SPIKES, (event, payload) -> {
            if (payload instanceof PointPayload p) {
                particles.emitBurst(p.x, p.y, 12, 3.5f, 9.5f, 3f, 18f, 0.10f, 0.20f, 0.18f, 0.34f, COL_SPIKE_RED);
                particles.emitBurst(p.x, p.y, 6, 2.5f, 6.5f, 4f, 4f, 0.08f, 0.16f, 0.14f, 0.24f, COL_SPIKE_SPARK);
                addTrauma(0.28f);
                triggerFlash(COL_SPIKE_FLASH, 0.09f);
            }
        });

        bus.subscribe(GameEventBus.GameEvent.BOSS_TUNNEL_BREACH, (event, payload) -> {
            if (payload instanceof TunnelBreachPayload p) {
                float backAngle = MathUtils.atan2(-p.dirY, -p.dirX) * MathUtils.radiansToDegrees;
                particles.emitDirectional(p.x, p.y, backAngle, 75f, 14, 3f, 10f, 2f, 22f, 0.22f, 0.45f, COL_TUNNEL_DIRT);
                particles.emitBurst(p.x, p.y, 8, 1.5f, 5f, 4f, 0f, 0.30f, 0.50f, 0.25f, 0.45f, COL_TUNNEL_DUST);
            }
        });

        bus.subscribe(GameEventBus.GameEvent.BOSS_STAGE_CHANGED, (event, payload) -> {
            if (payload instanceof StageChangePayload p) {
                Color ringColor = (p.stageNumber >= 3) ? Color.MAGENTA : Color.GOLD;
                emitRingVfx(p.x, p.y, 0.6f, 7.5f, 0.28f, 0.42f, ringColor);
                particles.emitBurst(p.x, p.y, 32, 5f, 16f, 2.5f, 4f, 0.20f, 0.40f, 0.35f, 0.70f, ringColor);
                addTrauma(0.45f);
                triggerHitstop(0.055f);
                scratchColor.set(ringColor.r, ringColor.g, ringColor.b, 0.35f);
                triggerFlash(scratchColor, 0.14f);
            }
        });

        bus.subscribe(GameEventBus.GameEvent.BOSS_STAGE2_TELEGRAPH, (event, payload) -> {
            if (payload instanceof PointPayload p) {
                emitRingVfx(p.x, p.y, 0.3f, 3.2f, 0.18f, 0.25f, COL_STAGE2_TELE);
                particles.emitBurst(p.x, p.y, 14, 3f, 9f, 4f, 0f, 0.14f, 0.28f, 0.18f, 0.32f, Color.GOLD);
            }
        });

        bus.subscribe(GameEventBus.GameEvent.BOSS_HIT, (event, payload) -> {
            if (payload instanceof BossHitPayload p) {
                float angleDeg = MathUtils.atan2(p.dirY, p.dirX) * MathUtils.radiansToDegrees;
                particles.emitDirectional(p.x, p.y, angleDeg, 75f, 10, 4f, 13f, 3.5f, 6f, 0.14f, 0.22f, Color.WHITE);
                particles.emitDirectional(p.x, p.y, angleDeg, 55f, 6, 3f, 10f, 4f, 12f, 0.12f, 0.24f, COL_BOSS_HIT_GOLD);
                if (p.melee) {
                    triggerHitstop(0.028f);
                }
            }
        });

        bus.subscribe(GameEventBus.GameEvent.BULLET_SPAWNED, (event, payload) -> {
            if (payload instanceof BulletVfxPayload p) {
                Color c = p.isBubble ? COL_BULLET_BUBBLE : COL_BULLET_ORANGE;
                particles.emitBurst(p.x, p.y, 3, 1.5f, 4.0f, 6f, 0f, 0.12f, 0.20f, 0.10f, 0.18f, c);
            }
        });

        bus.subscribe(GameEventBus.GameEvent.BUBBLE_POPPED, (event, payload) -> {
            if (payload instanceof BubblePopPayload p) {
                emitRingVfx(p.x, p.y, 0.2f, 1.6f, 0.12f, 0.20f, COL_BUBBLE_POP);
                float baseDeg = p.diagonal ? 45f : 0f;
                for (int i = 0; i < 4; i++) {
                    particles.emitDirectional(p.x, p.y, baseDeg + i * 90f, 18f, 3, 4f, 8f, 4f, 0f, 0.14f, 0.22f, Color.CYAN);
                }
            }
        });

        bus.subscribe(GameEventBus.GameEvent.HOMING_ORB_POPPED, (event, payload) -> {
            if (payload instanceof OrbPopPayload p) {
                Color ringCol = p.destroyedByPlayer ? COL_ORB_PLAYER_POP : COL_ORB_EXP_POP;
                emitRingVfx(p.x, p.y, 0.22f, p.destroyedByPlayer ? 2.1f : 1.65f, 0.13f, 0.22f, ringCol);
                int burstCount = p.destroyedByPlayer ? 12 : 9;
                float maxSpd = p.destroyedByPlayer ? 8.2f : 5.4f;
                particles.emitBurst(
                    p.x, p.y, burstCount, 1.8f, maxSpd, 3.6f, -1.5f,
                    0.16f, 0.34f, 0.14f, 0.26f,
                    COL_ORB_BURST
                );
                for (int i = 0; i < 5; i++) {
                    float a = MathUtils.random(0f, MathUtils.PI2);
                    float spd = MathUtils.random(1.5f, 4.5f);
                    particles.emitSpark(
                        p.x, p.y,
                        MathUtils.cos(a) * spd, MathUtils.sin(a) * spd,
                        MathUtils.random(0.10f, 0.16f),
                        MathUtils.random(0.18f, 0.32f),
                        COL_ORB_SPARK_S,
                        COL_ORB_SPARK_E,
                        false
                    );
                }
            }
        });

        bus.subscribe(GameEventBus.GameEvent.BOSS_SHIELD_DEFLECT, (event, payload) -> {
            if (payload instanceof PointPayload p) {
                for (int i = 0; i < 10; i++) {
                    float a = MathUtils.random(0f, MathUtils.PI2);
                    float spd = MathUtils.random(3.8f, 10.5f);
                    particles.emitSpark(
                        p.x, p.y,
                        MathUtils.cos(a) * spd, MathUtils.sin(a) * spd,
                        MathUtils.random(0.08f, 0.15f),
                        MathUtils.random(0.16f, 0.30f),
                        (i % 2 == 0) ? COL_DEFLECT_S : Color.WHITE,
                        COL_DEFLECT_E,
                        true
                    );
                }
                emitRingVfx(p.x, p.y, 0.15f, 1.15f, 0.10f, 0.16f, Color.WHITE);
                emitRingVfx(p.x, p.y, 0.22f, 1.95f, 0.12f, 0.24f, COL_DEFLECT_OUTER);
            }
        });

        bus.subscribe(GameEventBus.GameEvent.BOSS_SHIELD_SHATTERED, (event, payload) -> {
            if (payload instanceof PointPayload p) {
                emitRingVfx(p.x, p.y, 0.35f, 5.5f, 0.24f, 0.32f, Color.WHITE);
                emitRingVfx(p.x, p.y, 0.50f, 10.0f, 0.32f, 0.48f, COL_SHIELD_SHATTER);
                emitRingVfx(p.x, p.y, 0.70f, 14.0f, 0.34f, 0.62f, COL_SHIELD_VIOLET);
                particles.emitBurst(p.x, p.y, 28, 4f, 15f, 2.4f, 6f, 0.22f, 0.50f, 0.22f, 0.50f, COL_SHIELD_BURST);
                particles.emitBurst(p.x, p.y, 20, 4f, 14f, 2.2f, 4f, 0.20f, 0.46f, 0.24f, 0.54f, COL_SHIELD_VIOLET);
                particles.emitBurst(p.x, p.y, 18, 3f, 10f, 2.8f, 2f, 0.20f, 0.44f, 0.30f, 0.60f, Color.WHITE);
                addTrauma(0.52f);
                triggerHitstop(0.06f);
                triggerFlash(COL_SHIELD_FLASH, 0.14f);
            }
        });

        bus.subscribe(GameEventBus.GameEvent.SHIELD_PILLAR_HIT, (event, payload) -> {
            if (payload instanceof PointPayload p) {
                particles.emitBurst(p.x, p.y, 8, 2.5f, 8f, 3f, 18f, 0.14f, 0.28f, 0.16f, 0.32f, COL_PILLAR_HIT);
            }
        });

        bus.subscribe(GameEventBus.GameEvent.SHIELD_PILLAR_SHATTERED, (event, payload) -> {
            if (payload instanceof PointPayload p) {
                emitRingVfx(p.x, p.y, 0.3f, 3.4f, 0.20f, 0.30f, COL_SHIELD_SHATTER);
                particles.emitBurst(p.x, p.y, 20, 3f, 11f, 2.4f, 22f, 0.20f, 0.46f, 0.26f, 0.52f, COL_PILLAR_SHARD);
                particles.emitBurst(p.x, p.y, 10, 2f, 7f, 3f, 4f, 0.22f, 0.40f, 0.22f, 0.40f, Color.WHITE);
                addTrauma(0.36f);
                triggerHitstop(0.04f);
            }
        });

        bus.subscribe(GameEventBus.GameEvent.BOSS_BLINK_TELEGRAPH, (event, payload) -> {
            if (payload instanceof PointPayload p) {
                emitRingVfx(p.x, p.y, 0.4f, 2.6f, 0.16f, 0.45f, COL_BLINK_TELE_RING);
                particles.emitBurst(p.x, p.y, 10, 1.2f, 4.5f, 3.5f, -2f, 0.22f, 0.42f, 0.12f, 0.24f, COL_BLINK_TELE_PART);
            }
        });

        bus.subscribe(GameEventBus.GameEvent.BOSS_BLINK, (event, payload) -> {
            if (payload instanceof BlinkPayload p) {
                Color c = p.arrival ? COL_BLINK_ARR : COL_BLINK_DEP;
                emitRingVfx(p.x, p.y, 0.3f, p.arrival ? 3.6f : 2.4f, 0.20f, 0.26f, c);
                particles.emitBurst(p.x, p.y, p.arrival ? 22 : 12, 3f, p.arrival ? 12f : 7f, 2.6f, 0f, 0.18f, 0.40f, 0.16f, 0.34f, c);
                if (p.arrival) {
                    triggerFlash(COL_BLINK_FLASH, 0.08f);
                }
            }
        });

        bus.subscribe(GameEventBus.GameEvent.BULLET_HIT, (event, payload) -> {
            if (payload instanceof BulletVfxPayload p) {
                Color c = p.isPlayerBullet ? Color.CYAN : Color.ORANGE;
                particles.emitBurst(p.x, p.y, 6, 3f, 8f, 5f, 4f, 0.10f, 0.18f, 0.14f, 0.24f, c);
            }
        });

        bus.subscribe(GameEventBus.GameEvent.PLAYER_SHIELD_BROKEN, (event, payload) -> {
            if (payload instanceof PointPayload p) {
                emitRingVfx(p.x, p.y, 0.35f, 2.8f, 0.16f, 0.26f, COL_PLAYER_SHIELD_RING);
                particles.emitBurst(p.x, p.y, 14, 3.2f, 10.5f, 3.2f, 4f, 0.16f, 0.34f, 0.14f, 0.28f, COL_PLAYER_SHIELD_BURST);
                for (int i = 0; i < 8; i++) {
                    float a = (i / 8.0f) * MathUtils.PI2;
                    float spd = MathUtils.random(4.5f, 8.5f);
                    particles.emitSpark(
                        p.x, p.y,
                        MathUtils.cos(a) * spd, MathUtils.sin(a) * spd,
                        MathUtils.random(0.10f, 0.18f),
                        MathUtils.random(0.16f, 0.30f),
                        Color.WHITE,
                        COL_PLAYER_SHIELD_E,
                        true
                    );
                }
                addTrauma(0.26f);
            }
        });

        bus.subscribe(GameEventBus.GameEvent.PLAYER_SHOCKWAVE_ULTIMATE, (event, payload) -> {
            if (payload instanceof ShockwaveUltimatePayload p) {
                emitRingVfx(p.x, p.y, 0.55f, p.radius, 0.36f, 0.42f, COL_ULT_RING);
                emitRingVfx(p.x, p.y, 0.25f, p.radius * 0.72f, 0.22f, 0.30f, COL_ULT_INNER);
                particles.emitBurst(p.x, p.y, 26, 5.5f, 17.5f, 2.5f, 0f, 0.16f, 0.34f, 0.14f, 0.28f, COL_ULT_BURST);
                particles.emitBurst(p.x, p.y, 16, 4.0f, 14.0f, 3.0f, 0f, 0.14f, 0.28f, 0.12f, 0.24f, Color.GOLD);
                triggerHitstop(0.055f);
                addTrauma(0.45f);
                triggerFlash(COL_ULT_FLASH, 0.12f);
            }
        });

        bus.subscribe(GameEventBus.GameEvent.ITEM_COLLECTED, (event, payload) -> {
            if (payload instanceof Item item) {
                float cx = item.getX() + item.getWidth() * 0.5f;
                float cy = item.getY() + item.getHeight() * 0.5f;
                if (item.getItemTypeEnum() == ItemType.LIFE) {
                    particles.emitDirectional(cx, cy, 90f, 80f, 10, 2.2f, 6.2f, 3.0f, -2.5f, 0.22f, 0.44f, COL_ITEM_LIFE);
                    particles.emitDirectional(cx, cy, 90f, 65f, 6, 1.8f, 5.0f, 3.2f, -2.0f, 0.20f, 0.40f, Color.GOLD);
                } else if (item.getItemTypeEnum() == ItemType.SHIELD) {
                    emitRingVfx(cx, cy, 0.20f, 2.0f, 0.14f, 0.24f, COL_ITEM_SHIELD_RING);
                    particles.emitBurst(cx, cy, 10, 2.5f, 7.5f, 3.5f, 0f, 0.18f, 0.34f, 0.12f, 0.22f, COL_ITEM_SHIELD_BURST);
                }
            }
        });

        bus.subscribe(GameEventBus.GameEvent.BOSS_MOUTH_GRAB, (event, payload) -> {
            if (payload instanceof PointPayload p) {
                emitRingVfx(p.x, p.y, 0.35f, 4.2f, 0.22f, 0.28f, COL_MOUTH_GRAB);
                particles.emitBurst(p.x, p.y, 16, 4f, 12f, 2.8f, 4f, 0.16f, 0.32f, 0.18f, 0.36f, COL_MOUTH_GRAB);
                addTrauma(0.32f);
                triggerHitstop(0.055f);
            }
        });

        bus.subscribe(GameEventBus.GameEvent.BOSS_WALL_BREACH, (event, payload) -> {
            if (payload instanceof WallBreachPayload p) {
                float outDeg = p.wallSide >= 0 ? 0f : 180f;
                emitRingVfx(p.x, p.y, 0.6f, 8.5f, 0.32f, 0.36f, COL_BREACH_RING);
                particles.emitDirectional(p.x, p.y, outDeg, 70f, 22, 5f, 18f, 1.8f, 24f, 0.28f, 0.62f, COL_BREACH_OUT);
                particles.emitDirectional(p.x, p.y, outDeg + 180f, 85f, 14, 3f, 12f, 2.2f, 20f, 0.24f, 0.50f, COL_CARRY_CRYSTAL);
                particles.emitBurst(p.x, p.y, 18, 3f, 11f, 3.5f, 4f, 0.20f, 0.44f, 0.22f, 0.42f, COL_BREACH_GLOW);
                triggerHitstop(0.08f);
                addTrauma(0.58f);
            }
        });

        bus.subscribe(GameEventBus.GameEvent.BOSS_FLOOR_BREACH, (event, payload) -> {
            if (payload instanceof PointPayload p) {
                emitRingVfx(p.x, p.y, 0.7f, 10.5f, 0.34f, 0.42f, COL_FLOOR_RING);
                particles.emitDirectional(p.x, p.y, 270f, 65f, 26, 6f, 20f, 1.8f, 26f, 0.28f, 0.65f, COL_BREACH_OUT);
                particles.emitDirectional(p.x, p.y, 90f, 75f, 16, 4f, 14f, 2.0f, 22f, 0.24f, 0.52f, COL_CARRY_CRYSTAL);
                particles.emitBurst(p.x, p.y, 20, 4f, 13f, 3.0f, 4f, 0.22f, 0.48f, 0.22f, 0.44f, COL_VOLCANIC_GOLD);
                triggerHitstop(0.09f);
                addTrauma(0.62f);
            }
        });

        bus.subscribe(GameEventBus.GameEvent.BOSS_VOLCANIC_AWAKENING, (event, payload) -> {
            if (payload instanceof PointPayload p) {
                emitRingVfx(p.x, p.y, 0.8f, 14.0f, 0.42f, 0.52f, Color.WHITE);
                emitRingVfx(p.x, p.y, 0.5f, 9.5f, 0.32f, 0.44f, COL_VOLCANIC_RING);
                particles.emitBurst(p.x, p.y, 38, 5f, 19f, 2.2f, -4f, 0.28f, 0.65f, 0.22f, 0.50f, COL_VOLCANIC_FIRE);
                particles.emitBurst(p.x, p.y, 20, 4f, 15f, 2.8f, -6f, 0.24f, 0.55f, 0.18f, 0.42f, COL_VOLCANIC_GOLD);
                addTrauma(0.55f);
            }
        });

        bus.subscribe(GameEventBus.GameEvent.PLAYER_HIT_LAVA, (event, payload) -> {
            if (payload instanceof PointPayload p) {
                emitRingVfx(p.x, p.y, 0.3f, 3.2f, 0.20f, 0.28f, COL_LAVA_RING);
                particles.emitDirectional(p.x, p.y, 90f, 75f, 18, 4f, 14f, 2.2f, 22f, 0.20f, 0.45f, COL_BOMB_FIRE);
                addTrauma(0.48f);
                triggerFlash(COL_LAVA_FLASH, 0.22f);
            }
        });
    }

    public void onBossBlitzAfterimage(float x, float y, float headingRad) {
        float backDeg = headingRad * MathUtils.radiansToDegrees + 180f;
        particles.emitDirectional(
            x, y, backDeg, 28f, 2, 3.5f, 9.5f, 4.5f, 0f, 0.10f, 0.20f,
            COL_BLITZ_TRAIL
        );
        particles.emitSpark(
            x + MathUtils.random(-0.25f, 0.25f),
            y + MathUtils.random(-0.25f, 0.25f),
            MathUtils.random(-1.8f, 1.8f), MathUtils.random(0.8f, 2.6f),
            MathUtils.random(0.10f, 0.18f), 0.22f,
            COL_BLITZ_SPARK_S,
            COL_BLITZ_SPARK_E,
            true
        );
    }

    public void onVolcanicDragonTick(float x, float y, boolean emphasis) {
        float speed = emphasis ? MathUtils.random(2.4f, 5.2f) : MathUtils.random(1.4f, 3.2f);
        scratchColor.set(1.0f, MathUtils.random(0.28f, 0.62f), 0.10f, 0.95f);
        particles.emitEmber(
            x + MathUtils.random(-0.35f, 0.35f),
            y + MathUtils.random(-0.25f, 0.25f),
            MathUtils.random(-1.2f, 1.2f),
            speed,
            emphasis ? MathUtils.random(0.14f, 0.24f) : MathUtils.random(0.09f, 0.16f),
            emphasis ? MathUtils.random(0.28f, 0.54f) : MathUtils.random(0.22f, 0.42f),
            scratchColor,
            COL_VOLC_END
        );
    }

    public void onStalactiteShaking(float x, float y) {
        if (MathUtils.randomBoolean(0.35f)) {
            particles.emit(x + MathUtils.random(-0.25f, 0.25f), y, MathUtils.random(-0.5f, 0.5f), -1.5f, 0f, 18f, 0.12f, 0.3f, 0.35f, COL_STAL_SHAKE);
        }
    }

    public void onStalactiteRegenerating(float x, float y) {
        if (MathUtils.randomBoolean(0.18f)) {
            particles.emit(x + MathUtils.random(-0.3f, 0.3f), y + MathUtils.random(-0.2f, 0.2f), MathUtils.random(-0.6f, 0.6f), MathUtils.random(0.4f, 1.4f), 2f, 0f, 0.11f, 0.1f, 0.30f, COL_STAL_REGEN);
        }
    }

    public void onSlimeDebuffTick(float footX, float footY) {
        if (MathUtils.randomBoolean(0.28f)) {
            particles.emit(footX + MathUtils.random(-0.35f, 0.35f), footY + 0.05f, MathUtils.random(-0.8f, 0.8f), MathUtils.random(0.8f, 2.2f), 2f, 12f, 0.14f, 0.2f, 0.32f, COL_SLIME_DEBUFF);
        }
    }

    public void onHighVelocityTrail(float x, float y, float vx, float vy) {
        if (MathUtils.randomBoolean(0.4f)) {
            particles.emit(x, y, -vx * 0.12f, -vy * 0.12f, 5f, 0f, 0.14f, 0.1f, 0.20f, COL_VEL_TRAIL);
        }
    }

    public void onBombFuseTick(float x, float y, float progress) {
        Color sparkColor = progress > 0.65f ? COL_FUSE_HOT : COL_FUSE_WARN;
        particles.emit(
            x + MathUtils.random(-0.08f, 0.08f),
            y,
            MathUtils.random(-1.8f, 1.8f),
            MathUtils.random(1.8f, 4.2f),
            4f, 14f, 0.11f, 0.15f, 0.22f, sparkColor
        );
    }

    public void onBossSegmentDissolve(float x, float y) {
        particles.emitDirectional(x, y, 90f, 55f, 8, 3.0f, 9.5f, 1.8f, -5.0f, 0.22f, 0.55f, Color.WHITE);
        particles.emitDirectional(x, y, 90f, 70f, 5, 2.0f, 7.0f, 2.0f, -6.5f, 0.18f, 0.65f, COL_DISSOLVE);
    }

    public void onBarrierTileShatter(float x, float y, boolean volcanic) {
        Color shard = volcanic ? COL_VOLCANIC_FIRE : COL_CARRY_CRYSTAL;
        particles.emitBurst(x, y, 10, 4f, 14f, 2.0f, 20f, 0.22f, 0.48f, 0.18f, 0.36f, COL_BREACH_OUT);
        particles.emitBurst(x, y, 6, 3f, 11f, 2.5f, 16f, 0.18f, 0.42f, 0.16f, 0.32f, shard);
    }

    public void onBossCarryRumbleTick(float x, float y, boolean volcanic) {
        Color trail = volcanic ? COL_VOLCANIC_FIRE : COL_CARRY_CRYSTAL;
        particles.emitBurst(x, y, 4, 2.2f, 6.5f, 3.2f, 10f, 0.14f, 0.28f, 0.12f, 0.24f, trail);
        particles.emit(
            x + MathUtils.random(-0.5f, 0.5f),
            y + MathUtils.random(-0.5f, 0.5f),
            MathUtils.random(-1.5f, 1.5f),
            MathUtils.random(-1.2f, 1.2f),
            3.0f, 4.0f, 0.20f, 0.22f, 0.38f, COL_BREACH_IN
        );
    }

    /**
     * Emits a crisp zero-allocation slash-cut spark burst when a melee swing slices an enemy bullet.
     */
    public void onBulletSliced(float x, float y) {
        for (int i = 0; i < 6; i++) {
            float angle = i * (MathUtils.PI2 / 6.0f) + MathUtils.random(-0.35f, 0.35f);
            float speed = MathUtils.random(3.8f, 9.2f);
            Color start = (i % 2 == 0) ? COL_SLASH_CUT_CORE : COL_SLASH_CUT_SPARK;
            particles.emitSpark(
                x, y,
                MathUtils.cos(angle) * speed,
                MathUtils.sin(angle) * speed,
                MathUtils.random(0.10f, 0.16f),
                MathUtils.random(0.14f, 0.24f),
                start,
                COL_SLASH_CUT_END,
                true
            );
        }
        slashCutPayload.x = x;
        slashCutPayload.y = y;
        GameEventBus.getInstance().publish(GameEventBus.GameEvent.BULLET_SLICED, slashCutPayload);
    }

    /**
     * Triggers an animated acid splash sprite + upward toxic droplet burst when a falling
     * SlimeHazard lands, intentionally adding zero screen shake.
     */
    public void onSlimeSplash(float x, float y) {
        WorldSpriteBurst slot = null;
        for (int i = 0; i < spriteBursts.length; i++) {
            if (!spriteBursts[i].active) {
                slot = spriteBursts[i];
                break;
            }
        }
        if (slot == null) {
            slot = spriteBursts[spriteBurstCursor];
            spriteBurstCursor = (spriteBurstCursor + 1) % spriteBursts.length;
        }
        Animation<TextureRegion> splashAnim = AssetManager.getInstance().getAcidSplashAnimation();
        float dur = (splashAnim != null) ? splashAnim.getAnimationDuration() : 0.275f;
        slot.active = true;
        slot.x = x;
        slot.y = y;
        slot.width = 1.85f;
        slot.height = 1.50f;
        slot.elapsed = 0f;
        slot.duration = Math.max(0.05f, dur);
        slot.animType = ANIM_ACID_SPLASH;

        particles.emitDirectional(
            x, y + 0.06f, 90f, 75f, 8,
            2.2f, 6.8f, 2.6f, 24f,
            0.14f, 0.28f, COL_SLIME_DEBUFF
        );
    }

    /**
     * Emits a quick toxic fizzle/pop particle burst when falling acid hits spikes or lava
     * and self-deletes, intentionally adding zero screen shake.
     */
    public void onSlimeFizzle(float x, float y) {
        particles.emitDirectional(
            x, y + 0.08f, 90f, 80f, 6,
            2.0f, 5.6f, 2.2f, 18f,
            0.12f, 0.22f, COL_SLIME_DEBUFF
        );
        for (int i = 0; i < 4; i++) {
            float angle = MathUtils.random(0.35f, MathUtils.PI - 0.35f);
            float spd = MathUtils.random(1.8f, 4.4f);
            particles.emitSpark(
                x + MathUtils.random(-0.18f, 0.18f),
                y + 0.08f,
                MathUtils.cos(angle) * spd,
                MathUtils.sin(angle) * spd,
                MathUtils.random(0.08f, 0.14f),
                MathUtils.random(0.14f, 0.22f),
                COL_SLIME_DEBUFF,
                Color.WHITE,
                false
            );
        }
    }

    public int getActiveSpriteBurstCount() {
        int count = 0;
        for (int i = 0; i < spriteBursts.length; i++) {
            if (spriteBursts[i].active) {
                count++;
            }
        }
        return count;
    }

    public void renderWorldSprites(SpriteBatch batch) {
        if (batch == null) return;
        Animation<TextureRegion> acidSplash = AssetManager.getInstance().getAcidSplashAnimation();
        if (acidSplash == null) return;
        prevBatchColor.set(batch.getColor());
        batch.setColor(Color.WHITE);
        for (int i = 0; i < spriteBursts.length; i++) {
            WorldSpriteBurst b = spriteBursts[i];
            if (!b.active || b.animType != ANIM_ACID_SPLASH) continue;
            TextureRegion frame = acidSplash.getKeyFrame(b.elapsed, false);
            if (frame != null) {
                batch.draw(frame, b.x - b.width * 0.5f, b.y - 0.18f, b.width, b.height);
            }
        }
        batch.setColor(prevBatchColor);
    }

    public void triggerFlash(Color color, float duration) {
        this.flashColor.set(color);
        this.flashDuration = Math.max(0.02f, duration);
        this.flashTimer = this.flashDuration;
        if (runtimeVfx != null && color != null) {
            runtimeVfx.triggerScreenFlash(color, color.a, duration);
        }
    }

    public void update(float rawDt) {
        if (!isRuntimeBound()) {
            particles.update(rawDt);
        }
        for (int i = 0; i < spriteBursts.length; i++) {
            WorldSpriteBurst b = spriteBursts[i];
            if (!b.active) continue;
            b.elapsed += rawDt;
            if (b.elapsed >= b.duration) {
                b.active = false;
            }
        }
        cameraShake.update(rawDt);
        if (flashTimer > 0f) {
            flashTimer = Math.max(0f, flashTimer - rawDt);
        }
    }

    public void render(SpriteBatch batch, Texture pixelTexture, float camX, float camY, float viewW, float viewH) {
        if (isRuntimeBound()) {
            return;
        }
        if (flashTimer > 0f && batch != null && pixelTexture != null) {
            prevBatchColor.set(batch.getColor());
            float alpha = (flashTimer / flashDuration) * flashColor.a;
            batch.setColor(flashColor.r, flashColor.g, flashColor.b, alpha);
            batch.draw(pixelTexture, camX - viewW * 0.6f, camY - viewH * 0.6f, viewW * 1.2f, viewH * 1.2f);
            batch.setColor(prevBatchColor);
        }
    }

    public ParticleSystem getParticles() { return particles; }
    public CameraShake getCameraShake() { return cameraShake; }
    public HitstopManager getHitstop() { return hitstop; }

    public void clearAll() {
        particles.clear();
        for (int i = 0; i < spriteBursts.length; i++) {
            spriteBursts[i].active = false;
        }
        spriteBurstCursor = 0;
        cameraShake.reset();
        hitstop.reset();
        flashTimer = 0f;
    }
}
