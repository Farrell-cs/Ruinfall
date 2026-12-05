package com.Ruinfall.frontend.prologue;

import com.badlogic.gdx.graphics.Color;

/**
 * Lush Mossy Caverns palette modeled directly on stage-1-tutorial (deep forest-teal stone,
 * bright jade moss, warm golden-amber light shafts & crystal halos, reflective jade water,
 * and crimson spikes) while preserving crisp figure-ground separation for Celeste feel.
 */
public final class ProloguePalette {
    // Deep forest-teal cavern backdrop & parallax layers
    public static final Color BG_DEEP = Color.valueOf("08141aff");
    public static final Color BG_MID = Color.valueOf("0a1a1fff");
    public static final Color BG_FAR_WALL = Color.valueOf("12262bff");
    public static final Color BG_SLATE = Color.valueOf("173238ff");

    // Carved forest-teal cavern stone (stage-1-tutorial stoneDeep / stoneMid / stoneHighlight)
    public static final Color EARTH_DARK = Color.valueOf("142b30ff");
    public static final Color EARTH_MID = Color.valueOf("1f3d42ff");
    public static final Color EARTH_ROOT = Color.valueOf("2a4a4dff");

    public static final Color LIME_DARK = Color.valueOf("1a3538ff");
    public static final Color LIME_MID = Color.valueOf("244649ff");
    public static final Color LIME_LIGHT = Color.valueOf("2e5759ff");

    // Bright jade moss top edges & hanging vines
    public static final Color MOSS_DARK = Color.valueOf("1c5438ff");
    public static final Color MOSS_MID = Color.valueOf("38a86bff");
    public static final Color MOSS_LIGHT = Color.valueOf("61d68aff");

    // Bioluminescent jade core + warm golden-amber halos & light shafts
    public static final Color BIO_TEAL = Color.valueOf("6bf0b8ff");
    public static final Color BIO_VIOLET = Color.valueOf("e0b847ff");
    public static final Color AMBER_LIGHT = Color.valueOf("ffdb73ff");
    public static final Color GLOW_PINK = Color.valueOf("ff5f8fff");

    // Reflective emerald-teal water & golden-jade shimmers
    public static final Color WATER_DEEP = Color.valueOf("0f3d47ff");
    public static final Color WATER_MID = Color.valueOf("206b73ff");
    public static final Color WATER_TOP = Color.valueOf("52d1bdff");
    public static final Color WATER_SHIMMER = Color.valueOf("bff5c7ff");

    // Jagged crimson spikes
    public static final Color THORN_DARK = Color.valueOf("5c161eff");
    public static final Color THORN_MID = Color.valueOf("db4747ff");
    public static final Color THORN_BRIGHT = Color.valueOf("ff9999ff");

    // Protagonist scarf/hair & UI status colors
    public static final Color HAIR_CORAL = Color.valueOf("ff7a4dff");
    public static final Color HAIR_AMBER = Color.valueOf("ffb347ff");
    public static final Color HAIR_CYAN = Color.valueOf("4fd8ffff");
    public static final Color HAIR_OUTLINE = Color.valueOf("0c161aff");
    public static final Color FLASH_WHITE = Color.valueOf("ffffffff");
    public static final Color LOW_STAMINA_RED = Color.valueOf("ff4242ff");

    private ProloguePalette() {}
}
