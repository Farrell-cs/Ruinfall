package com.Ruinfall.frontend.visuals;

import com.Ruinfall.frontend.core.ISolid;
import com.Ruinfall.frontend.objects.hazards.SpikeHazard;
import com.Ruinfall.frontend.systems.GameSettings;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;

import java.util.ArrayList;
import java.util.List;

/**
 * Reusable load-time decoration builder, zero-allocation renderer, and spike-anchor validator
 * for Ruinfall's cave stages. Composes procedural crystal clusters and overgrowth props
 * exclusively from existing Celeste Ch. 6 decals in {@link ReflectionTileSheets}.
 */
public final class StageDecorHelper {

    // -------------------------------------------------------------------------
    // Hoisted Static Color Constants (Zero Per-Frame Allocations)
    // -------------------------------------------------------------------------

    // Dark-shaded crystal palette
    public static final Color OBSIDIAN_CORE = new Color(0.22f, 0.24f, 0.40f, 1.0f);
    public static final Color MIDNIGHT_AMETHYST = new Color(0.42f, 0.24f, 0.68f, 1.0f);
    public static final Color ABYSSAL_SAPPHIRE = new Color(0.18f, 0.36f, 0.66f, 1.0f);
    public static final Color DEEP_SHADOW_TEAL = new Color(0.16f, 0.48f, 0.56f, 1.0f);
    public static final Color RECESSED_BG_CRYSTAL = new Color(0.14f, 0.16f, 0.28f, 0.85f);

    // Overgrowth depth tints
    public static final Color LUSH_EMERALD = new Color(0.85f, 1.0f, 0.88f, 1.0f);
    public static final Color DEEP_PINE_MOSS = new Color(0.32f, 0.58f, 0.52f, 1.0f);
    public static final Color DEEP_SHADOW_MOSS = new Color(0.22f, 0.42f, 0.44f, 1.0f);

    // Spike highlight tints
    public static final Color SPIKE_ICY_CYAN = new Color(0.55f, 0.82f, 0.98f, 1.0f);
    public static final Color SPIKE_VIOLET_STEEL = new Color(0.62f, 0.50f, 0.88f, 1.0f);

    // Torch & Crystal Brazier palette (hoisted, zero per-frame allocations)
    public static final Color TORCH_AMBER_GOLD = Color.valueOf("ffb84d");
    public static final Color TORCH_DEEP_ORANGE = Color.valueOf("ff7b29");
    public static final Color TORCH_CORE_CREAM = new Color(1.0f, 0.94f, 0.72f, 1.0f);
    public static final Color BRAZIER_ARCANE_CYAN = Color.valueOf("5ce1e6");
    public static final Color BRAZIER_ARCANE_VIOLET = Color.valueOf("b56bff");
    public static final Color BRAZIER_CORE_ICE = new Color(0.88f, 0.98f, 1.0f, 1.0f);
    public static final Color TORCH_MOUNT_STONE = new Color(0.24f, 0.28f, 0.34f, 1.0f);
    public static final Color TORCH_MOUNT_IRON = new Color(0.16f, 0.18f, 0.24f, 1.0f);

    // Biome seam color-grading & edge-blend targets
    public static final Color MOSS_EDGE_COOL = new Color(0.38f, 0.68f, 0.60f, 1.0f);
    public static final Color CRYSTAL_EDGE_WARM = new Color(0.62f, 0.85f, 0.88f, 1.0f);
    public static final Color SEAM_MOSS_SHADOW = new Color(0.10f, 0.24f, 0.22f, 0.42f);
    public static final Color SEAM_CRYSTAL_SHADOW = new Color(0.12f, 0.16f, 0.30f, 0.44f);

    // Reusable scratch colors for zero-GC rendering
    private static final Color SCRATCH_PRIMARY = new Color();
    private static final Color SCRATCH_SECONDARY = new Color();
    private static final Color SCRATCH_CORE = new Color();

    private static final float ANCHOR_EPSILON = 0.16f;
    private static final float MIN_OVERLAP = 0.04f;

    private StageDecorHelper() {}

    // -------------------------------------------------------------------------
    // Crystal Cluster Data & Builder
    // -------------------------------------------------------------------------

    public enum AnchorNormal {
        FLOOR_UP,
        CEILING_DOWN,
        LEFT_WALL,
        RIGHT_WALL
    }

    public static final class CrystalShard {
        public final float offsetX;
        public final float offsetY;
        public final float width;
        public final float height;
        public final float rotationDeg;
        public final boolean flipX;
        public final boolean flipY;
        public final boolean useVariantB;
        public final boolean useDarkSheet;
        public final Color tint;

        public CrystalShard(
                float offsetX, float offsetY,
                float width, float height,
                float rotationDeg,
                boolean flipX, boolean flipY,
                boolean useVariantB, boolean useDarkSheet,
                Color tint
        ) {
            this.offsetX = offsetX;
            this.offsetY = offsetY;
            this.width = width;
            this.height = height;
            this.rotationDeg = rotationDeg;
            this.flipX = flipX;
            this.flipY = flipY;
            this.useVariantB = useVariantB;
            this.useDarkSheet = useDarkSheet;
            this.tint = tint;
        }
    }

    public static final class CrystalCluster {
        public final float x;
        public final float y;
        public final float cullRadius;
        public final AnchorNormal normal;
        public final CrystalShard[] shards;

        public CrystalCluster(float x, float y, float cullRadius, AnchorNormal normal, CrystalShard[] shards) {
            this.x = x;
            this.y = y;
            this.cullRadius = cullRadius;
            this.normal = normal;
            this.shards = shards;
        }
    }

    /**
     * Builds a deterministic 2-4 shard crystal cluster seeded from world coordinates.
     * Back shards use darker obsidian/sapphire shading; front shard uses amethyst/teal
     * (or {@link #RECESSED_BG_CRYSTAL} when {@code recessedBg} is true).
     */
    public static CrystalCluster buildCrystalCluster(
            float worldX, float worldY,
            float baseSize,
            AnchorNormal normal,
            boolean recessedBg
    ) {
        AnchorNormal anchor = (normal != null) ? normal : AnchorNormal.FLOOR_UP;
        int seed = hashCoords(worldX, worldY, anchor.ordinal() + (recessedBg ? 97 : 13));
        Color backTint = recessedBg
                ? RECESSED_BG_CRYSTAL
                : (((seed & 1) == 0) ? OBSIDIAN_CORE : ABYSSAL_SAPPHIRE);
        Color frontTint = recessedBg
                ? RECESSED_BG_CRYSTAL
                : ((((seed >>> 1) & 1) == 0) ? MIDNIGHT_AMETHYST : DEEP_SHADOW_TEAL);
        return buildCrystalCluster(worldX, worldY, baseSize, anchor, backTint, frontTint, true);
    }

    /**
     * Builds a deterministic 2-4 shard crystal cluster with explicit back/front tint colors.
     */
    public static CrystalCluster buildCrystalCluster(
            float worldX, float worldY,
            float baseSize,
            AnchorNormal normal,
            Color backTint,
            Color frontTint,
            boolean useDarkSheet
    ) {
        AnchorNormal anchor = (normal != null) ? normal : AnchorNormal.FLOOR_UP;
        int seed = hashCoords(worldX, worldY, anchor.ordinal() * 31 + 7);
        int shardCount = 2 + (Math.abs(seed) % 3); // 2..4 overlapping shards

        float baseRot;
        boolean baseFlipY = false;
        switch (anchor) {
            case CEILING_DOWN:
                baseRot = 0f;
                baseFlipY = true;
                break;
            case LEFT_WALL:
                baseRot = -90f;
                break;
            case RIGHT_WALL:
                baseRot = 90f;
                break;
            case FLOOR_UP:
            default:
                baseRot = 0f;
                break;
        }

        CrystalShard[] shards = new CrystalShard[shardCount];
        float maxExtent = baseSize * 1.6f;

        for (int i = 0; i < shardCount; i++) {
            seed = nextSeed(seed);
            boolean isFront = (i == shardCount - 1);

            // Deterministic scale in 0.65x..1.45x (back shards slightly broader/taller, front crisp)
            float scaleRand = seedUnit(seed);
            float scale = MathUtils.lerp(0.65f, 1.45f, scaleRand);
            if (!isFront && i == 0) {
                scale = MathUtils.clamp(scale * 1.08f, 0.75f, 1.45f);
            }

            seed = nextSeed(seed);
            float tiltDeg = MathUtils.lerp(-22f, 22f, seedUnit(seed));

            seed = nextSeed(seed);
            boolean flipX = (seed & 1) != 0;
            boolean useVariantB = ((seed >>> 1) & 1) != 0;

            // Spread shards slightly along the anchor tangent so they fan out organically
            float spreadNorm = (shardCount == 1) ? 0f : ((i / (float) (shardCount - 1)) - 0.5f);
            float tangentOffset = spreadNorm * baseSize * 0.55f;
            float ox;
            float oy;
            if (anchor == AnchorNormal.LEFT_WALL || anchor == AnchorNormal.RIGHT_WALL) {
                ox = 0f;
                oy = tangentOffset;
            } else {
                ox = tangentOffset;
                oy = 0f;
            }

            float w = baseSize * scale;
            float h = baseSize * scale * (useVariantB ? 1.15f : 1.0f);
            if (Math.max(w, h) + Math.abs(tangentOffset) > maxExtent) {
                maxExtent = Math.max(w, h) + Math.abs(tangentOffset);
            }

            Color shardTint = isFront
                    ? (frontTint != null ? frontTint : MIDNIGHT_AMETHYST)
                    : (backTint != null ? backTint : OBSIDIAN_CORE);

            shards[i] = new CrystalShard(
                    ox, oy, w, h,
                    baseRot + tiltDeg,
                    flipX, baseFlipY,
                    useVariantB, useDarkSheet,
                    shardTint
            );
        }

        return new CrystalCluster(worldX, worldY, maxExtent, anchor, shards);
    }

    /**
     * Renders a single {@link CrystalCluster} with zero per-frame allocations.
     */
    public static void renderCrystalCluster(SpriteBatch batch, CrystalCluster cluster) {
        if (batch == null || cluster == null || cluster.shards == null) return;
        ReflectionTileSheets.ensureLoaded();

        float prevPacked = batch.getPackedColor();
        for (int i = 0; i < cluster.shards.length; i++) {
            CrystalShard s = cluster.shards[i];
            Texture tex = resolveCrystalTexture(s.useVariantB, s.useDarkSheet);
            if (tex == null) continue;

            batch.setColor(s.tint);
            float drawX = cluster.x + s.offsetX - s.width * 0.5f;
            float drawY = cluster.y + s.offsetY;
            float originX = s.width * 0.5f;
            float originY = (cluster.normal == AnchorNormal.CEILING_DOWN) ? s.height : 0f;
            if (cluster.normal == AnchorNormal.CEILING_DOWN) {
                drawY = cluster.y + s.offsetY - s.height;
            } else if (cluster.normal == AnchorNormal.LEFT_WALL || cluster.normal == AnchorNormal.RIGHT_WALL) {
                drawY = cluster.y + s.offsetY - s.height * 0.5f;
                originY = s.height * 0.5f;
            }

            batch.draw(
                    tex,
                    drawX, drawY,
                    originX, originY,
                    s.width, s.height,
                    1f, 1f,
                    s.rotationDeg,
                    0, 0,
                    tex.getWidth(), tex.getHeight(),
                    s.flipX, s.flipY
            );
        }
        batch.setPackedColor(prevPacked);
    }

    /**
     * Frustum-culled batch renderer for a list of pre-computed {@link CrystalCluster}s.
     * Zero per-frame allocations.
     */
    public static void renderCrystalClusters(
            SpriteBatch batch,
            List<CrystalCluster> clusters,
            float viewLeft, float viewRight,
            float viewBottom, float viewTop
    ) {
        if (batch == null || clusters == null || clusters.isEmpty()) return;
        for (int i = 0; i < clusters.size(); i++) {
            CrystalCluster c = clusters.get(i);
            float r = c.cullRadius;
            if (c.x + r < viewLeft || c.x - r > viewRight || c.y + r < viewBottom || c.y - r > viewTop) {
                continue;
            }
            renderCrystalCluster(batch, c);
        }
    }

    private static Texture resolveCrystalTexture(boolean variantB, boolean darkSheet) {
        if (darkSheet) {
            Texture dark = variantB ? ReflectionTileSheets.decalCrystalDarkB : ReflectionTileSheets.decalCrystalDarkA;
            if (dark != null) return dark;
        }
        return variantB ? ReflectionTileSheets.decalCrystalB : ReflectionTileSheets.decalCrystalA;
    }

    // -------------------------------------------------------------------------
    // Overgrowth Placement Data, Builder & Renderer
    // -------------------------------------------------------------------------

    public enum OvergrowthKind {
        GRASS_TUFT,
        HANGING_ALGAE,
        MUSHROOM,
        RUBBLE
    }

    public static final class OvergrowthProp {
        public final float x;
        public final float y;
        public final float width;
        public final float height;
        public final boolean flipX;
        public final boolean useVariantB;
        public final OvergrowthKind kind;
        public final Color tint;

        public OvergrowthProp(
                float x, float y,
                float width, float height,
                boolean flipX, boolean useVariantB,
                OvergrowthKind kind, Color tint
        ) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            this.flipX = flipX;
            this.useVariantB = useVariantB;
            this.kind = kind;
            this.tint = tint;
        }
    }

    /**
     * Returns a hoisted static overgrowth tint matching cavern depth (0 = sunlit lush, 1 = deep shadow).
     */
    public static Color getDepthOvergrowthTint(float depthProgress) {
        if (depthProgress < 0.35f) return LUSH_EMERALD;
        if (depthProgress < 0.70f) return DEEP_PINE_MOSS;
        return DEEP_SHADOW_MOSS;
    }

    /**
     * Builds a deterministic overgrowth prop (grass tuft, hanging algae, mushroom, or rubble)
     * seeded from world coordinates with depth-matched shading.
     */
    public static OvergrowthProp buildOvergrowthProp(
            float worldX, float worldY,
            float scale,
            OvergrowthKind kind,
            Color depthTint
    ) {
        OvergrowthKind k = (kind != null) ? kind : OvergrowthKind.GRASS_TUFT;
        int seed = hashCoords(worldX, worldY, k.ordinal() * 53 + 19);
        boolean flipX = (seed & 1) != 0;
        boolean useVariantB = ((seed >>> 1) & 1) != 0;
        float jitterScale = scale * MathUtils.lerp(0.85f, 1.18f, seedUnit(nextSeed(seed)));

        float w;
        float h;
        switch (k) {
            case HANGING_ALGAE:
                w = 0.85f * jitterScale;
                h = 1.15f * jitterScale;
                break;
            case MUSHROOM:
                w = 0.72f * jitterScale;
                h = 0.72f * jitterScale;
                break;
            case RUBBLE:
                w = 0.90f * jitterScale;
                h = 0.60f * jitterScale;
                break;
            case GRASS_TUFT:
            default:
                w = 0.95f * jitterScale;
                h = 0.65f * jitterScale;
                break;
        }

        Color tint = (depthTint != null) ? depthTint : LUSH_EMERALD;
        return new OvergrowthProp(worldX, worldY, w, h, flipX, useVariantB, k, tint);
    }

    /**
     * Renders a single {@link OvergrowthProp} with zero per-frame allocations.
     */
    public static void renderOvergrowthProp(SpriteBatch batch, OvergrowthProp prop) {
        if (batch == null || prop == null) return;
        ReflectionTileSheets.ensureLoaded();

        Texture tex = resolveOvergrowthTexture(prop.kind, prop.useVariantB);
        if (tex == null) return;

        float prevPacked = batch.getPackedColor();
        batch.setColor(prop.tint);
        float drawX = prop.x - prop.width * 0.5f;
        float drawY = (prop.kind == OvergrowthKind.HANGING_ALGAE) ? (prop.y - prop.height) : prop.y;
        batch.draw(
                tex,
                drawX, drawY,
                prop.width, prop.height,
                0, 0,
                tex.getWidth(), tex.getHeight(),
                prop.flipX, false
        );
        batch.setPackedColor(prevPacked);
    }

    /**
     * Frustum-culled batch renderer for a list of pre-computed {@link OvergrowthProp}s.
     * Zero per-frame allocations.
     */
    public static void renderOvergrowthProps(
            SpriteBatch batch,
            List<OvergrowthProp> props,
            float viewLeft, float viewRight,
            float viewBottom, float viewTop
    ) {
        if (batch == null || props == null || props.isEmpty()) return;
        for (int i = 0; i < props.size(); i++) {
            OvergrowthProp p = props.get(i);
            float halfW = p.width * 0.5f;
            float minY = (p.kind == OvergrowthKind.HANGING_ALGAE) ? (p.y - p.height) : p.y;
            float maxY = (p.kind == OvergrowthKind.HANGING_ALGAE) ? p.y : (p.y + p.height);
            if (p.x + halfW < viewLeft || p.x - halfW > viewRight || maxY < viewBottom || minY > viewTop) {
                continue;
            }
            renderOvergrowthProp(batch, p);
        }
    }

    private static Texture resolveOvergrowthTexture(OvergrowthKind kind, boolean variantB) {
        switch (kind) {
            case HANGING_ALGAE:
                return ReflectionTileSheets.decalAlgaeA;
            case MUSHROOM:
                return variantB ? ReflectionTileSheets.decalMushroomB : ReflectionTileSheets.decalMushroomA;
            case RUBBLE:
                return ReflectionTileSheets.decalRubbleA;
            case GRASS_TUFT:
            default:
                return variantB ? ReflectionTileSheets.decalGrassB : ReflectionTileSheets.decalGrassA;
        }
    }

    // -------------------------------------------------------------------------
    // Load-Time Spike Anchor Validator
    // -------------------------------------------------------------------------

    /**
     * Validates at load time that every {@link SpikeHazard} touches at least one {@link ISolid}
     * face along its anchor edge (UP -> bottom edge on solid top, DOWN -> top edge on solid bottom,
     * LEFT -> right edge on solid left, RIGHT -> left edge on solid right).
     * Logs any violations and returns the list of violation descriptions (empty when all anchored).
     */
    public static List<String> validateSpikeAnchors(
            String stageName,
            List<SpikeHazard> spikes,
            List<? extends ISolid> solids
    ) {
        List<String> violations = new ArrayList<>();
        if (spikes == null || spikes.isEmpty()) {
            return violations;
        }
        String label = (stageName != null && !stageName.isEmpty()) ? stageName : "UnknownStage";

        for (int i = 0; i < spikes.size(); i++) {
            SpikeHazard spike = spikes.get(i);
            if (spike == null) continue;
            if (!isSpikeAnchored(spike, solids)) {
                String msg = "[" + label + "] Unanchored SpikeHazard #" + i
                        + " (" + spike.getOrientation() + ") at ("
                        + spike.getX() + ", " + spike.getY() + ", "
                        + spike.getWidth() + "x" + spike.getHeight() + ")";
                violations.add(msg);
                if (Gdx.app != null) {
                    Gdx.app.error("StageDecorHelper", msg);
                } else {
                    System.err.println("StageDecorHelper: " + msg);
                }
            }
        }
        return violations;
    }

    private static boolean isSpikeAnchored(SpikeHazard spike, List<? extends ISolid> solids) {
        if (solids == null || solids.isEmpty()) return false;

        float sx = spike.getX();
        float sy = spike.getY();
        float sw = spike.getWidth();
        float sh = spike.getHeight();
        SpikeHazard.Orientation orient = spike.getOrientation();

        for (int i = 0; i < solids.size(); i++) {
            ISolid solid = solids.get(i);
            if (solid == null) continue;
            Rectangle r = solid.getBounds();
            if (r == null) continue;

            float overlapX = Math.min(sx + sw, r.x + r.width) - Math.max(sx, r.x);
            float overlapY = Math.min(sy + sh, r.y + r.height) - Math.max(sy, r.y);

            switch (orient) {
                case UP:
                    if (overlapX > MIN_OVERLAP && Math.abs(sy - (r.y + r.height)) <= ANCHOR_EPSILON) {
                        return true;
                    }
                    break;
                case DOWN:
                    if (overlapX > MIN_OVERLAP && Math.abs((sy + sh) - r.y) <= ANCHOR_EPSILON) {
                        return true;
                    }
                    break;
                case LEFT:
                    if (overlapY > MIN_OVERLAP && Math.abs((sx + sw) - r.x) <= ANCHOR_EPSILON) {
                        return true;
                    }
                    break;
                case RIGHT:
                    if (overlapY > MIN_OVERLAP && Math.abs(sx - (r.x + r.width)) <= ANCHOR_EPSILON) {
                        return true;
                    }
                    break;
            }
        }
        return false;
    }

    // -------------------------------------------------------------------------
    // TorchLight Data, Opaque Mounts & Single-Pass Additive Lighting
    // -------------------------------------------------------------------------

    public static final class TorchLight {
        public final float worldX;
        public final float worldY;
        public final float flameY;
        public final float biomeBlend;
        public final boolean isCrystalBrazier;
        public final float seed;
        public final float rayAngle;
        public final int rayCount;

        public TorchLight(
                float worldX, float worldY,
                float biomeBlend,
                boolean isCrystalBrazier,
                float seed,
                float rayAngle,
                int rayCount
        ) {
            this.worldX = worldX;
            this.worldY = worldY;
            this.flameY = worldY + 0.62f;
            this.biomeBlend = MathUtils.clamp(biomeBlend, 0f, 1f);
            this.isCrystalBrazier = isCrystalBrazier;
            this.seed = seed;
            this.rayAngle = rayAngle;
            this.rayCount = MathUtils.clamp(rayCount, 2, 3);
        }
    }

    /**
     * Pre-computes a deterministic {@link TorchLight} at load time.
     */
    public static TorchLight buildTorchLight(float worldX, float worldY, float biomeBlend) {
        int h = hashCoords(worldX, worldY, 701);
        float seed = (h & 0xFFFF) * 0.01f;
        float blend = MathUtils.clamp(biomeBlend, 0f, 1f);
        boolean isBrazier = blend >= 0.55f;
        int rayCount = ((h >>> 2) & 1) == 0 ? 2 : 3;
        return new TorchLight(worldX, worldY, blend, isBrazier, seed, 0f, rayCount);
    }

    public static TorchLight buildTorchLight(
            float worldX, float worldY,
            float biomeBlend,
            boolean isCrystalBrazier,
            float rayAngle,
            int rayCount
    ) {
        int h = hashCoords(worldX, worldY, isCrystalBrazier ? 733 : 701);
        float seed = (h & 0xFFFF) * 0.01f;
        return new TorchLight(worldX, worldY, biomeBlend, isCrystalBrazier, seed, rayAngle, rayCount);
    }

    /**
     * Renders opaque torch mounts / crystal braziers and 3-layer animated pixel flames.
     * Call during the opaque props pass (zero per-frame allocations).
     */
    public static void renderTorchMounts(
            SpriteBatch batch,
            List<TorchLight> torches,
            float time,
            float viewLeft, float viewRight,
            float viewBottom, float viewTop
    ) {
        if (batch == null || torches == null || torches.isEmpty()) return;
        ReflectionTileSheets.ensureLoaded();
        Texture whiteTex = ProceduralTextures.getWhitePixel();
        Texture rubbleTex = ReflectionTileSheets.decalRubbleA;
        if (whiteTex == null) return;

        float prevPacked = batch.getPackedColor();
        for (int i = 0; i < torches.size(); i++) {
            TorchLight t = torches.get(i);
            if (t.worldX + 2.0f < viewLeft || t.worldX - 2.0f > viewRight
                    || t.worldY + 2.5f < viewBottom || t.worldY - 1.0f > viewTop) {
                continue;
            }

            float colorT = t.isCrystalBrazier ? Math.max(t.biomeBlend, 0.85f) : t.biomeBlend;
            SCRATCH_PRIMARY.set(TORCH_AMBER_GOLD).lerp(BRAZIER_ARCANE_CYAN, colorT);
            SCRATCH_SECONDARY.set(TORCH_DEEP_ORANGE).lerp(BRAZIER_ARCANE_VIOLET, colorT);
            SCRATCH_CORE.set(TORCH_CORE_CREAM).lerp(BRAZIER_CORE_ICE, colorT);

            // Base stone/iron mount
            if (rubbleTex != null) {
                batch.setColor(TORCH_MOUNT_STONE);
                batch.draw(rubbleTex, t.worldX - 0.34f, t.worldY - 0.04f, 0.68f, 0.34f);
            }
            batch.setColor(TORCH_MOUNT_IRON);
            batch.draw(whiteTex, t.worldX - 0.08f, t.worldY + 0.08f, 0.16f, 0.44f);
            batch.draw(whiteTex, t.worldX - 0.18f, t.worldY + 0.46f, 0.36f, 0.12f);

            // 3-layer animated pixel flame shifting vertically with seeded phase offset
            float phase = time * 8.5f + t.seed;
            float lift1 = MathUtils.sin(phase) * 0.05f;
            float lift2 = MathUtils.sin(phase * 1.45f + 1.2f) * 0.07f;
            float sway = MathUtils.cos(phase * 0.9f) * 0.03f;

            // Outer flame
            batch.setColor(SCRATCH_SECONDARY.r, SCRATCH_SECONDARY.g, SCRATCH_SECONDARY.b, 0.92f);
            batch.draw(whiteTex, t.worldX - 0.15f + sway * 0.5f, t.worldY + 0.54f, 0.30f, 0.28f + lift1);

            // Mid flame
            batch.setColor(SCRATCH_PRIMARY.r, SCRATCH_PRIMARY.g, SCRATCH_PRIMARY.b, 0.96f);
            batch.draw(whiteTex, t.worldX - 0.10f + sway, t.worldY + 0.58f + lift1 * 0.4f, 0.20f, 0.26f + lift2);

            // Bright hot core
            batch.setColor(SCRATCH_CORE.r, SCRATCH_CORE.g, SCRATCH_CORE.b, 1.0f);
            batch.draw(whiteTex, t.worldX - 0.05f + sway * 0.7f, t.worldY + 0.60f + lift1 * 0.2f, 0.10f, 0.14f);
        }
        batch.setPackedColor(prevPacked);
    }

    /**
     * Renders ALL torch lighting (inner flame halo, ambient cavern wash, and 2-3 swaying light rays)
     * in ONE batched additive pass ({@code GL_SRC_ALPHA, GL_ONE}), then restores standard alpha blending.
     * Zero per-frame allocations.
     */
    public static void renderTorchLightingAdditive(
            SpriteBatch batch,
            List<TorchLight> torches,
            float time,
            float viewLeft, float viewRight,
            float viewBottom, float viewTop
    ) {
        if (batch == null || torches == null || torches.isEmpty()) return;
        Texture radialGlow = ProceduralTextures.getRadialGlowTexture();
        Texture lightRay = ProceduralTextures.getLightRayTexture();
        if (radialGlow == null) return;

        GameSettings.VfxIntensity vfx = GameSettings.getInstance().getVfxIntensity();
        float rayScale = (vfx == GameSettings.VfxIntensity.FULL) ? 1.0f
                : (vfx == GameSettings.VfxIntensity.REDUCED ? 0.60f : 0.25f);

        float prevPacked = batch.getPackedColor();
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);

        for (int i = 0; i < torches.size(); i++) {
            TorchLight t = torches.get(i);
            if (t.worldX + 7.5f < viewLeft || t.worldX - 7.5f > viewRight
                    || t.flameY + 7.5f < viewBottom || t.flameY - 7.5f > viewTop) {
                continue;
            }

            float flicker = 0.90f
                    + 0.06f * MathUtils.sin(time * 7.3f + t.seed)
                    + 0.04f * MathUtils.sin(time * 16.7f + t.seed * 2.1f);

            float colorT = t.isCrystalBrazier ? Math.max(t.biomeBlend, 0.85f) : t.biomeBlend;
            SCRATCH_PRIMARY.set(TORCH_AMBER_GOLD).lerp(BRAZIER_ARCANE_CYAN, colorT);
            SCRATCH_SECONDARY.set(TORCH_DEEP_ORANGE).lerp(BRAZIER_ARCANE_VIOLET, colorT);

            // 1. Ambient Cavern Wash (radius ~6.0u, alpha 0.12-0.18)
            float washRadius = 6.0f * (0.96f + 0.04f * flicker);
            batch.setColor(SCRATCH_SECONDARY.r, SCRATCH_SECONDARY.g, SCRATCH_SECONDARY.b, 0.15f * flicker);
            batch.draw(radialGlow, t.worldX - washRadius, t.flameY - washRadius, washRadius * 2f, washRadius * 2f);

            // 2. Inner Flame Halo (radius ~1.9u, alpha 0.35-0.45)
            float haloRadius = 1.9f * flicker;
            batch.setColor(SCRATCH_PRIMARY.r, SCRATCH_PRIMARY.g, SCRATCH_PRIMARY.b, 0.40f * flicker);
            batch.draw(radialGlow, t.worldX - haloRadius, t.flameY - haloRadius, haloRadius * 2f, haloRadius * 2f);

            // 3. 2-3 overlapping angled lightRay beams fanning outward/upward (swaying +-2.5 deg)
            if (lightRay != null && rayScale > 0.01f) {
                int count = t.rayCount;
                for (int r = 0; r < count; r++) {
                    float spreadNorm = (count == 2) ? (r == 0 ? -0.5f : 0.5f) : (r - 1f);
                    float swayDeg = 2.5f * MathUtils.sin(time * (1.1f + r * 0.35f) + t.seed + r * 1.9f);
                    float angleDeg = t.rayAngle + spreadNorm * 28f + swayDeg;
                    float beamW = 2.0f + (r % 2) * 0.45f;
                    float beamH = (4.6f + (r == 1 ? 0.9f : 0f)) * flicker;
                    float alpha = (0.095f + (r == 1 ? 0.025f : 0f)) * flicker * rayScale;

                    batch.setColor(SCRATCH_PRIMARY.r, SCRATCH_PRIMARY.g, SCRATCH_PRIMARY.b, alpha);
                    batch.draw(
                            lightRay,
                            t.worldX - beamW * 0.5f, t.flameY - 0.12f,
                            beamW * 0.5f, 0.12f,
                            beamW, beamH,
                            1f, 1f,
                            angleDeg,
                            0, 0,
                            lightRay.getWidth(), lightRay.getHeight(),
                            false, false
                    );
                }
            }
        }

        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        batch.setPackedColor(prevPacked);
    }

    // -------------------------------------------------------------------------
    // Biome Seam Softening & Spatial Per-Tile Color Grading
    // -------------------------------------------------------------------------

    public enum SeamEdge {
        LEFT,
        RIGHT,
        TOP,
        BOTTOM
    }

    public static final class SeamOverlay {
        public final float x;
        public final float y;
        public final float width;
        public final float height;
        public final SeamEdge edge;
        public final Color tint;

        public SeamOverlay(float x, float y, float width, float height, SeamEdge edge, Color tint) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            this.edge = edge;
            this.tint = tint;
        }
    }

    /**
     * Pre-computes a feathered alpha edge-blend strip (recommended thickness 0.35u-0.65u)
     * at a horizontal or vertical grass &lt;-&gt; crystal contact edge.
     */
    public static SeamOverlay buildSeamOverlay(
            float x, float y,
            float length, float thickness,
            SeamEdge edge,
            Color tint
    ) {
        SeamEdge e = (edge != null) ? edge : SeamEdge.RIGHT;
        Color c = (tint != null) ? tint : SEAM_CRYSTAL_SHADOW;
        if (e == SeamEdge.TOP || e == SeamEdge.BOTTOM) {
            return new SeamOverlay(x, y, length, thickness, e, c);
        }
        return new SeamOverlay(x, y, thickness, length, e, c);
    }

    /**
     * Renders pre-computed {@link SeamOverlay} strips using {@link ProceduralTextures#getEdgeFadeTexture()}.
     * Zero per-frame allocations.
     */
    public static void renderSeamOverlays(
            SpriteBatch batch,
            List<SeamOverlay> seams,
            float viewLeft, float viewRight,
            float viewBottom, float viewTop
    ) {
        if (batch == null || seams == null || seams.isEmpty()) return;
        Texture edgeFade = ProceduralTextures.getEdgeFadeTexture();
        if (edgeFade == null) return;

        float prevPacked = batch.getPackedColor();
        int texW = edgeFade.getWidth();
        int texH = edgeFade.getHeight();

        for (int i = 0; i < seams.size(); i++) {
            SeamOverlay s = seams.get(i);
            if (s.x + s.width < viewLeft || s.x > viewRight
                    || s.y + s.height < viewBottom || s.y > viewTop) {
                continue;
            }
            batch.setColor(s.tint);
            switch (s.edge) {
                case RIGHT:
                    batch.draw(edgeFade, s.x, s.y, s.width, s.height, 0, 0, texW, texH, false, false);
                    break;
                case LEFT:
                    batch.draw(edgeFade, s.x, s.y, s.width, s.height, 0, 0, texW, texH, true, false);
                    break;
                case TOP:
                    batch.draw(edgeFade, s.x, s.y, 0f, 0f, s.height, s.width, 1f, 1f, 90f, 0, 0, texW, texH, false, false);
                    break;
                case BOTTOM:
                    batch.draw(edgeFade, s.x + s.width, s.y + s.height, 0f, 0f, s.height, s.width, 1f, 1f, -90f, 0, 0, texW, texH, false, false);
                    break;
            }
        }
        batch.setPackedColor(prevPacked);
    }

    /**
     * Spatial per-tile color grading for emerald moss tiles approaching a crystal biome seam.
     * {@code localBlend = 0} -> full bright moss (white); {@code localBlend = 1} -> cool moss edge (0.38, 0.68, 0.60).
     * Mutates and returns {@code out} with zero allocations.
     */
    public static Color gradeMossTileColor(Color out, float localBlend) {
        float t = MathUtils.clamp(localBlend, 0f, 1f);
        return out.set(Color.WHITE).lerp(MOSS_EDGE_COOL, t);
    }

    /**
     * Spatial per-tile color grading for the first crystal stone tiles emerging from a moss seam.
     * {@code localBlend = 0} -> warmed transition crystal (0.62, 0.85, 0.88); {@code localBlend = 1} -> full crystal (white).
     * Mutates and returns {@code out} with zero allocations.
     */
    public static Color gradeCrystalTileColor(Color out, float localBlend) {
        float t = MathUtils.clamp(localBlend, 0f, 1f);
        return out.set(CRYSTAL_EDGE_WARM).lerp(Color.WHITE, t);
    }

    // -------------------------------------------------------------------------
    // Deterministic Coordinate Hashing
    // -------------------------------------------------------------------------

    private static int hashCoords(float x, float y, int salt) {
        int ix = Math.round(x * 16f);
        int iy = Math.round(y * 16f);
        int h = ix * 374761393 + iy * 668265263 + salt * 1442695041;
        h = (h ^ (h >>> 13)) * 1274126177;
        return h ^ (h >>> 16);
    }

    private static int nextSeed(int seed) {
        return seed * 1664525 + 1013904223;
    }

    private static float seedUnit(int seed) {
        return ((seed >>> 8) & 0xFFFF) / 65535f;
    }
}
