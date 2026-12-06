package com.Ruinfall.frontend.systems;

import com.Ruinfall.frontend.PlayerController;
import com.Ruinfall.frontend.objects.Interactables.Barrels;
import com.Ruinfall.frontend.objects.Interactables.CrystalStalactite;
import com.Ruinfall.frontend.objects.Interactables.GrapplePoint;
import com.Ruinfall.frontend.objects.Interactables.RegeneratingStalactite;
import com.Ruinfall.frontend.objects.Interactables.Rock;
import com.Ruinfall.frontend.objects.Interactables.RockStalactite;
import com.Ruinfall.frontend.objects.Interactables.ShieldPillar;
import com.Ruinfall.frontend.objects.enemies.Enemy;
import com.Ruinfall.frontend.objects.enemies.Fairy;
import com.Ruinfall.frontend.objects.enemies.FakeDragon;
import com.Ruinfall.frontend.objects.enemies.HomingOrb;
import com.Ruinfall.frontend.objects.enemies.WaveMantis;
import com.Ruinfall.frontend.objects.hazards.LavaHazard;
import com.Ruinfall.frontend.objects.hazards.SlimeHazard;
import com.Ruinfall.frontend.objects.hazards.SpikeHazard;
import com.Ruinfall.frontend.objects.items.Item;
import com.Ruinfall.frontend.objects.items.ItemType;
import com.Ruinfall.frontend.world.BoxRoom;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;

import java.util.List;

/**
 * Unified Factory pattern for instantiating bosses, enemies, arena interactables,
 * environmental hazards, and collectible item drops cleanly in one place.
 */
public final class EntityFactory {
    private EntityFactory() {}

    public static PlayerController createPlayer() {
        return new PlayerController();
    }

    public static FakeDragon createFakeDragon(
        float x,
        float y,
        String name,
        int hp,
        Rectangle arenaBounds
    ) {
        return new FakeDragon(
            x, y, name, hp, arenaBounds,
            FakeDragon.DEFAULT_SEGMENT_COUNT,
            FakeDragon.DEFAULT_SEGMENT_SPACING
        );
    }

    public static FakeDragon createFakeDragon(
        float x,
        float y,
        String name,
        int hp,
        Rectangle arenaBounds,
        int segmentCount,
        float segmentSpacing
    ) {
        return new FakeDragon(x, y, name, hp, arenaBounds, segmentCount, segmentSpacing);
    }

    public static WaveMantis createWaveMantis(float x, float y) {
        return new WaveMantis(x, y);
    }

    public static Enemy createFairy(String name, int hp) {
        return new Fairy(name, hp);
    }

    public static HomingOrb createHomingOrb(float x, float y, Rectangle arenaBounds) {
        return new HomingOrb(x, y, arenaBounds);
    }

    public static Barrels createBarrel(float x, float y, boolean bossStage) {
        return new Barrels(x, y, bossStage);
    }

    public static CrystalStalactite createCrystalStalactite(float x, float y) {
        return (CrystalStalactite) StalactiteFactory.createCrystal(x, y);
    }

    public static RockStalactite createRockStalactite(float x, float y) {
        return (RockStalactite) StalactiteFactory.createRock(x, y);
    }

    public static RegeneratingStalactite createRegeneratingStalactite(float x, float y) {
        return new RegeneratingStalactite(x, y);
    }

    public static Rock createRock(float x, float y, ItemType dropType) {
        return new Rock(x, y, dropType);
    }

    public static GrapplePoint createGrapplePoint(
        float x,
        float y,
        float width,
        float height,
        float grappleRadius,
        boolean highVisibility
    ) {
        GrapplePoint gp = new GrapplePoint(x, y, width, height, grappleRadius);
        gp.setHighVisibility(highVisibility);
        return gp;
    }

    public static ShieldPillar createShieldPillar(float x, float baseY) {
        return new ShieldPillar(x, baseY);
    }

    public static LavaHazard createLavaHazard(float x, float y, float width, float height) {
        return new LavaHazard(x, y, width, height);
    }

    public static SpikeHazard createSpikeHazard(
        float x,
        float y,
        float width,
        float height,
        SpikeHazard.Orientation orientation
    ) {
        return new SpikeHazard(x, y, width, height, orientation);
    }

    public static SlimeHazard createSlimeHazard(
        float x,
        float y,
        float width,
        float height,
        float speedMultiplier,
        float maxLifetime
    ) {
        return new SlimeHazard(x, y, width, height, speedMultiplier, maxLifetime);
    }

    public static Item createItem(float x, float y, ItemType type) {
        return ItemFactory.createItem(x, y, type);
    }

    public static Item createSafeItem(
        BoxRoom room,
        float desiredX,
        float desiredY,
        ItemType type,
        List<SpikeHazard> spikes,
        List<LavaHazard> lavas,
        Vector2 scratch
    ) {
        if (room != null) {
            Vector2 out = (scratch != null) ? scratch : new Vector2();
            room.findSafeItemSpawn(desiredX, desiredY, 0.6f, 0.6f, spikes, lavas, out);
            return ItemFactory.createItem(out.x, out.y, type);
        }
        return ItemFactory.createItem(desiredX, desiredY, type);
    }
}
