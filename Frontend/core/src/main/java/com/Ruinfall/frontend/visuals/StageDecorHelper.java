package com.Ruinfall.frontend.visuals;

import com.Ruinfall.frontend.core.ISolid;
import com.Ruinfall.frontend.objects.hazards.SpikeHazard;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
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
