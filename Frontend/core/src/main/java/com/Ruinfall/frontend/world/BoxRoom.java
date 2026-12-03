package com.Ruinfall.frontend.world;

import com.Ruinfall.frontend.objects.Interactables.Barrels;
import com.Ruinfall.frontend.objects.Interactables.CrystalStalactite;
import com.Ruinfall.frontend.objects.Interactables.GrapplePoint;
import com.Ruinfall.frontend.objects.Interactables.Rock;
import com.Ruinfall.frontend.objects.Interactables.ShieldPillar;
import com.Ruinfall.frontend.objects.hazards.SpikeHazard;
import com.Ruinfall.frontend.objects.items.ItemType;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Spacious subterranean crystal cavern boss arena (~2x+ scale) with clean,
 * decluttered platforming zones, flanking climbable pillars, recessed spike pits,
 * and wide clear corridors for readable FakeDragon combat.
 */
public class BoxRoom {
    public static final float ARENA_MIN_X = -48.0f;
    public static final float ARENA_MIN_Y = 0.0f;
    public static final float ARENA_WIDTH = 96.0f;
    public static final float ARENA_HEIGHT = 32.0f;
    public static final float WALL_THICKNESS = 2.5f;

    public static final float PLAYER_SPAWN_X = 0.0f;
    public static final float PLAYER_SPAWN_Y = 1.55f;

    public static final float MIN_UPPER_PLATFORM_Y = 11.5f;
    public static final float MIN_HIGH_PLATFORM_Y = 4.6f;

    private static final float PLATFORM_HEIGHT = 0.5f;
    private static final float WALL_CLEARANCE = 4.0f;
    private static final float CEILING_CLEARANCE = 8.0f;
    private static final float MIN_HORIZONTAL_GAP = 6.5f;
    private static final float MIN_VERTICAL_GAP = 3.5f;
    private static final float MAX_REACH_HORIZONTAL = 18.0f;

    private final List<SolidBlock> blocks = new ArrayList<>();
    private final List<SolidBlock> floorPlateaus = new ArrayList<>();
    private final List<SolidBlock> climbPillars = new ArrayList<>();
    private final List<Rectangle> spikePitRects = new ArrayList<>();
    private final List<OneWayPlatform> platforms = new ArrayList<>();
    private long layoutSeed;

    public BoxRoom() {
        this(new Random().nextLong());
    }

    public BoxRoom(long seed) {
        regenerateLayout(seed);
    }

    public final void regenerateLayout() {
        regenerateLayout(new Random().nextLong());
    }

    public final void regenerateLayout(long seed) {
        this.layoutSeed = seed;
        Random rng = new Random(seed);

        blocks.clear();
        floorPlateaus.clear();
        climbPillars.clear();
        spikePitRects.clear();
        platforms.clear();

        Color baseFloorColor = new Color(0.20f, 0.26f, 0.38f, 1.0f);
        Color plateauColor = new Color(0.29f, 0.38f, 0.53f, 1.0f);
        Color pillarColor = new Color(0.25f, 0.33f, 0.47f, 1.0f);
        Color wallColor = new Color(0.17f, 0.22f, 0.33f, 1.0f);
        Color platformColor = new Color(0.42f, 0.56f, 0.74f, 1.0f);

        float outerMinX = ARENA_MIN_X - WALL_THICKNESS;
        float outerWidth = ARENA_WIDTH + WALL_THICKNESS * 2.0f;
        float arenaMaxX = ARENA_MIN_X + ARENA_WIDTH;
        float arenaMaxY = ARENA_MIN_Y + ARENA_HEIGHT;

        // Enclosing perimeter cavern geometry
        blocks.add(new SolidBlock(outerMinX, ARENA_MIN_Y - WALL_THICKNESS, outerWidth, WALL_THICKNESS, baseFloorColor));
        blocks.add(new SolidBlock(outerMinX, arenaMaxY, outerWidth, WALL_THICKNESS, wallColor));
        blocks.add(new SolidBlock(outerMinX, ARENA_MIN_Y, WALL_THICKNESS, ARENA_HEIGHT, wallColor));
        blocks.add(new SolidBlock(arenaMaxX, ARENA_MIN_Y, WALL_THICKNESS, ARENA_HEIGHT, wallColor));

        // Layer 1: 3 wide floor plateaus separated by 2 clean sunken spike pits
        addFloorPlateau(-48.0f, 26.0f, 1.6f, plateauColor); // [-48.0, -22.0]
        spikePitRects.add(new Rectangle(-22.0f, 0.0f, 8.0f, 0.45f));
        addFloorPlateau(-14.0f, 28.0f, 1.5f, plateauColor); // [-14.0, 14.0] (center spawn plateau)
        spikePitRects.add(new Rectangle(14.0f, 0.0f, 8.0f, 0.45f));
        addFloorPlateau(22.0f, 26.0f, 1.6f, plateauColor);  // [22.0, 48.0]

        // Flanking climbable stone pillars (wide open central airspace for FakeDragon)
        addClimbPillar(-34.0f, 1.6f, 1.6f, 10.5f, pillarColor); // Left tall pillar (top 12.1)
        addClimbPillar(32.4f, 1.6f, 1.6f, 10.5f, pillarColor);  // Right tall pillar (top 12.1)

        // Layer 2: 3 wide, cleanly spaced mid-height stepping ledges (y in [4.8, 6.2])
        List<OneWayPlatform> midTier = generateTierPlatforms(
            rng, 3, 4.8f, 6.2f, 7.0f, 9.2f, null, platformColor
        );

        // Layer 3: 3 wide upper crystal perches (y in [11.8, 14.2]) with generous vertical clearance
        generateTierPlatforms(
            rng, 3, 11.8f, 14.2f, 6.5f, 8.8f, midTier, platformColor
        );
    }

    private void addFloorPlateau(float x, float width, float topHeight, Color color) {
        SolidBlock plateau = new SolidBlock(x, ARENA_MIN_Y, width, topHeight, color);
        floorPlateaus.add(plateau);
        blocks.add(plateau);
    }

    private void addClimbPillar(float x, float y, float width, float height, Color color) {
        SolidBlock pillar = new SolidBlock(x, y, width, height, color);
        climbPillars.add(pillar);
        blocks.add(pillar);
    }

    private List<OneWayPlatform> generateTierPlatforms(
        Random rng,
        int count,
        float minY,
        float maxY,
        float minW,
        float maxW,
        List<OneWayPlatform> supportTier,
        Color color
    ) {
        List<OneWayPlatform> tier = new ArrayList<>();
        float usableMinX = ARENA_MIN_X + WALL_CLEARANCE;
        float usableMaxX = ARENA_MIN_X + ARENA_WIDTH - WALL_CLEARANCE;
        float totalSpan = usableMaxX - usableMinX;
        float slotWidth = totalSpan / count;
        float maxAllowedY = Math.min(maxY, ARENA_MIN_Y + ARENA_HEIGHT - CEILING_CLEARANCE - PLATFORM_HEIGHT);
        float effectiveMinY = Math.max(minY, MIN_HIGH_PLATFORM_Y);

        for (int i = 0; i < count; i++) {
            float slotStart = usableMinX + i * slotWidth;
            float slotEnd = slotStart + slotWidth;

            OneWayPlatform placed = null;
            for (int attempt = 0; attempt < 24; attempt++) {
                float w = randomRange(rng, minW, Math.min(maxW, slotWidth - 3.0f));
                float minX = Math.max(usableMinX, slotStart + 1.5f);
                float maxX = Math.min(usableMaxX - w, slotEnd - w - 1.5f);
                if (maxX < minX) {
                    maxX = minX;
                }
                float x = randomRange(rng, minX, maxX);
                float y = randomRange(rng, effectiveMinY, maxAllowedY);

                if (isValidPlatformPlacement(x, y, w, tier, supportTier)) {
                    placed = addPlatform(x, y, w, PLATFORM_HEIGHT, color);
                    tier.add(placed);
                    break;
                }
            }

            if (placed == null) {
                float w = Math.min(minW, Math.max(5.5f, slotWidth - 4.0f));
                float x = MathUtils.clamp(slotStart + (slotWidth - w) * 0.5f, usableMinX, usableMaxX - w);
                float y = (effectiveMinY + maxAllowedY) * 0.5f;
                if (supportTier != null && !supportTier.isEmpty()) {
                    OneWayPlatform nearest = findNearestHorizontal(x + w * 0.5f, supportTier);
                    y = Math.max(y, nearest.getBounds().y + PLATFORM_HEIGHT + MIN_VERTICAL_GAP);
                    y = Math.min(y, maxAllowedY);
                }
                placed = addPlatform(x, y, w, PLATFORM_HEIGHT, color);
                tier.add(placed);
            }
        }
        return tier;
    }

    private boolean isValidPlatformPlacement(
        float x,
        float y,
        float w,
        List<OneWayPlatform> sameTier,
        List<OneWayPlatform> supportTier
    ) {
        if (!isNonOverlappingWithTier(x, y, w, sameTier)) {
            return false;
        }
        // Keep clear of flanking climb pillars
        for (SolidBlock pillar : climbPillars) {
            Rectangle pb = pillar.getBounds();
            if (x < pb.x + pb.width + 1.5f && x + w > pb.x - 1.5f
                && y < pb.y + pb.height + 1.5f && y + PLATFORM_HEIGHT > pb.y - 1.5f) {
                return false;
            }
        }
        if (supportTier != null && !supportTier.isEmpty()) {
            OneWayPlatform nearest = findNearestHorizontal(x + w * 0.5f, supportTier);
            Rectangle nb = nearest.getBounds();
            if (horizontalGap(x, x + w, nb.x, nb.x + nb.width) > MAX_REACH_HORIZONTAL) {
                return false;
            }
        }
        return true;
    }

    private static boolean isNonOverlappingWithTier(float x, float y, float w, List<OneWayPlatform> tier) {
        for (OneWayPlatform other : tier) {
            Rectangle ob = other.getBounds();
            if (horizontalGap(x, x + w, ob.x, ob.x + ob.width) < MIN_HORIZONTAL_GAP) {
                return false;
            }
        }
        return true;
    }

    private static float horizontalGap(float aMin, float aMax, float bMin, float bMax) {
        if (aMax < bMin) return bMin - aMax;
        if (bMax < aMin) return aMin - bMax;
        return 0f;
    }

    private static OneWayPlatform findNearestHorizontal(float cx, List<OneWayPlatform> list) {
        OneWayPlatform best = list.get(0);
        float bestDist = Float.MAX_VALUE;
        for (OneWayPlatform p : list) {
            float pcx = p.getBounds().x + p.getBounds().width * 0.5f;
            float d = Math.abs(pcx - cx);
            if (d < bestDist) {
                bestDist = d;
                best = p;
            }
        }
        return best;
    }

    private static float randomRange(Random rng, float min, float max) {
        if (max <= min) return min;
        return min + rng.nextFloat() * (max - min);
    }

    private OneWayPlatform addPlatform(float x, float y, float width, float height, Color color) {
        OneWayPlatform platform = new OneWayPlatform(x, y, width, height, color);
        platforms.add(platform);
        blocks.add(platform);
        return platform;
    }

    public List<SolidBlock> getBlocks() {
        return Collections.unmodifiableList(blocks);
    }

    public List<SolidBlock> getFloorPlateaus() {
        return Collections.unmodifiableList(floorPlateaus);
    }

    public List<SolidBlock> getClimbPillars() {
        return Collections.unmodifiableList(climbPillars);
    }

    public List<Rectangle> getSpikePitRects() {
        return Collections.unmodifiableList(spikePitRects);
    }

    public List<OneWayPlatform> getPlatforms() {
        return Collections.unmodifiableList(platforms);
    }

    public Rectangle getArenaBounds() {
        return new Rectangle(ARENA_MIN_X, ARENA_MIN_Y, ARENA_WIDTH, ARENA_HEIGHT);
    }

    public Rectangle getOuterBounds() {
        return new Rectangle(
            ARENA_MIN_X - WALL_THICKNESS,
            ARENA_MIN_Y - WALL_THICKNESS,
            ARENA_WIDTH + WALL_THICKNESS * 2.0f,
            ARENA_HEIGHT + WALL_THICKNESS * 2.0f
        );
    }

    /**
     * Trimmed, deliberate GrapplePoint layout (4 essential anchors total):
     * - 2 pit-crossing anchors centered over the wide sunken spike pits
     * - 2 widely separated upper-tier flank anchors
     * Eliminates overlapping mid-lane and ceiling chains so traversal relies on platforming,
     * wall-jumps, air-dashes, and boss pogos rather than endless grapple chaining.
     */
    public List<GrapplePoint> createGrappleNetwork() {
        List<GrapplePoint> anchors = new ArrayList<>();
        float nodeSize = 0.65f;
        float half = nodeSize * 0.5f;

        // 1. Essential pit-crossing anchors centered above the 2 wide sunken spike pits
        for (Rectangle pit : spikePitRects) {
            float px = pit.x + pit.width * 0.5f;
            float py = findOpenAirY(px, 6.2f, nodeSize, 4.8f, 7.6f);
            anchors.add(new GrapplePoint(px - half, py - half, nodeSize, nodeSize, 9.2f));
        }

        // 2. Essential upper-tier flank anchors (widely separated; no central ceiling chain)
        float[] upperFlankXs = {-26.0f, 26.0f};
        for (float hx : upperFlankXs) {
            float hy = findOpenAirY(hx, 17.2f, nodeSize, 16.0f, 18.5f);
            anchors.add(new GrapplePoint(hx - half, hy - half, nodeSize, nodeSize, 9.4f));
        }

        return anchors;
    }

    /**
     * Places 4 breakable crystal shield pillars for Stage 3: one on each outer floor plateau
     * and two on elevated platforms (one mid-tier, one upper-tier on opposite sides) so breaking
     * them forces the player across the whole arena while the dragon blinks around.
     */
    public List<ShieldPillar> createShieldPillars() {
        List<ShieldPillar> pillars = new ArrayList<>();
        float pw = ShieldPillar.DEFAULT_WIDTH;

        // 2 outer floor pillars (clear of the center spawn plateau, pits, and flanking climb pillars)
        if (!floorPlateaus.isEmpty()) {
            Rectangle left = floorPlateaus.get(0).getBounds();
            pillars.add(new ShieldPillar(left.x + 5.0f, left.y + left.height));
            Rectangle right = floorPlateaus.get(floorPlateaus.size() - 1).getBounds();
            pillars.add(new ShieldPillar(right.x + right.width - 5.0f - pw, right.y + right.height));
        }

        // 2 elevated pillars on opposite-side outer platforms of the mid and upper tiers
        if (platforms.size() >= 6) {
            boolean flip = (layoutSeed & 1L) == 0L;
            Rectangle mid = platforms.get(flip ? 0 : 2).getBounds();
            Rectangle upper = platforms.get(flip ? 5 : 3).getBounds();
            pillars.add(new ShieldPillar(
                flip ? mid.x + 0.5f : mid.x + mid.width - 0.5f - pw,
                mid.y + mid.height
            ));
            pillars.add(new ShieldPillar(
                flip ? upper.x + upper.width - 0.5f - pw : upper.x + 0.5f,
                upper.y + upper.height
            ));
        }
        return pillars;
    }

    /**
     * Places a clean, decluttered set of 3 stationary explosive barrels on outer plateaus
     * and a mid platform.
     */
    public List<Barrels> createBarrels() {
        List<Barrels> barrels = new ArrayList<>();
        Random rng = new Random(layoutSeed ^ 0x9E3779B97F4A7C15L);
        float barrelW = 1.4f;

        // 2 barrels on the outer floor plateaus (clear of center spawn and pits)
        for (SolidBlock plateau : floorPlateaus) {
            Rectangle pb = plateau.getBounds();
            if (pb.x <= 0f && pb.x + pb.width >= 0f) continue;
            float bx = randomRange(rng, pb.x + 3.0f, pb.x + pb.width - barrelW - 3.0f);
            barrels.add(new Barrels(bx, pb.y + pb.height, true));
        }

        // 1 barrel on a mid-tier platform
        if (!platforms.isEmpty()) {
            Rectangle pb = platforms.get(0).getBounds();
            float bx = pb.x + pb.width * 0.5f - barrelW * 0.5f;
            barrels.add(new Barrels(bx, pb.y + pb.height, true));
        }

        return barrels;
    }

    /**
     * Places SpikeHazard strips neatly recessed inside the 2 sunken floor pits.
     */
    public List<SpikeHazard> createSpikeHazards(List<Barrels> barrels, List<GrapplePoint> grapples) {
        List<SpikeHazard> spikes = new ArrayList<>();
        for (Rectangle pit : spikePitRects) {
            float margin = 0.4f;
            float sx = pit.x + margin;
            float sw = Math.max(2.0f, pit.width - margin * 2f);
            spikes.add(new SpikeHazard(sx, ARENA_MIN_Y, sw, 0.45f, SpikeHazard.Orientation.UP));
        }
        return spikes;
    }

    /**
     * Spawns 2 spaced-out CrystalStalactites on upper overhangs for bullet reflection / boss drops.
     */
    public List<CrystalStalactite> createCrystalStalactites() {
        List<CrystalStalactite> crystals = new ArrayList<>();
        float cy = ARENA_HEIGHT - 1.6f;
        crystals.add(new CrystalStalactite(-14.0f, cy));
        crystals.add(new CrystalStalactite(14.0f, cy));
        return crystals;
    }

    /**
     * Spawns 2 breakable support rocks on elevated platforms for Stage 3 phase acceleration.
     */
    public List<Rock> createSupportRocks() {
        List<Rock> rocks = new ArrayList<>();
        int count = 0;
        for (int i = platforms.size() - 1; i >= 0 && count < 2; i--) {
            Rectangle pb = platforms.get(i).getBounds();
            float rx = pb.x + pb.width * 0.5f - 0.6f;
            ItemType drop = (count == 0) ? ItemType.LIFE : ItemType.POWER;
            rocks.add(new Rock(rx, pb.y + pb.height, drop));
            count++;
        }
        return rocks;
    }

    private float findOpenAirY(float cx, float preferredY, float size, float minY, float maxY) {
        float[] offsets = {0f, 1.0f, -1.0f, 2.0f, -2.0f};
        for (float off : offsets) {
            float testY = MathUtils.clamp(preferredY + off, minY, maxY);
            if (!overlapsAnyPlatform(cx - size * 0.5f, testY - size * 0.5f, size, size, 0.6f)) {
                return testY;
            }
        }
        return preferredY;
    }

    private boolean overlapsAnyPlatform(float x, float y, float w, float h, float pad) {
        Rectangle probe = new Rectangle(x - pad, y - pad, w + pad * 2f, h + pad * 2f);
        for (OneWayPlatform p : platforms) {
            if (probe.overlaps(p.getBounds())) {
                return true;
            }
        }
        return false;
    }

    /**
     * Finds a valid random anchor on a raised floor plateau or elevated platform top
     * that does not overlap the player, spike pits/hazards, or existing active barrels.
     */
    public com.badlogic.gdx.math.Vector2 findValidBarrelSpawn(
        com.Ruinfall.frontend.PlayerController player,
        List<SpikeHazard> spikes,
        List<Rock> existingBreakables
    ) {
        float barrelW = 1.4f;
        float barrelH = 1.6f;
        List<Rectangle> surfaces = new ArrayList<>();
        for (SolidBlock plateau : floorPlateaus) {
            surfaces.add(plateau.getBounds());
        }
        for (OneWayPlatform platform : platforms) {
            surfaces.add(platform.getBounds());
        }

        Random rng = new Random();
        Rectangle playerBox = player != null ? player.getCoreHitbox() : null;

        for (int attempt = 0; attempt < 36 && !surfaces.isEmpty(); attempt++) {
            Rectangle surface = surfaces.get(rng.nextInt(surfaces.size()));
            if (surface.width < barrelW + 1.6f) continue;
            float bx = randomRange(rng, surface.x + 0.8f, surface.x + surface.width - barrelW - 0.8f);
            float by = surface.y + surface.height;
            Rectangle candidate = new Rectangle(bx - 0.4f, by, barrelW + 0.8f, barrelH);

            if (playerBox != null && candidate.overlaps(playerBox)) continue;

            boolean blocked = false;
            if (spikes != null) {
                for (SpikeHazard s : spikes) {
                    if (s.isActive() && candidate.overlaps(s.getCoreHitbox())) {
                        blocked = true;
                        break;
                    }
                }
            }
            if (blocked) continue;

            if (existingBreakables != null) {
                for (Rock r : existingBreakables) {
                    if (r.isActive() && candidate.overlaps(r.getCoreHitbox())) {
                        blocked = true;
                        break;
                    }
                }
            }
            if (!blocked) {
                return new com.badlogic.gdx.math.Vector2(bx, by);
            }
        }
        // Fallback onto center plateau away from spawn
        return new com.badlogic.gdx.math.Vector2(-8.0f, 1.5f);
    }

    public long getLayoutSeed() {
        return layoutSeed;
    }

    public void render(SpriteBatch batch, Texture blockTexture) {
        for (SolidBlock block : blocks) {
            block.render(batch, blockTexture);
        }
    }
}
