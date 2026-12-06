package com.Ruinfall.frontend.network;

/**
 * Canonical level identifiers shared between Frontend and Backend.
 */
public final class LevelIds {
    public static final String STAGE_1_TUTORIAL = "STAGE_1_TUTORIAL";
    public static final String STAGE_2_OBSIDIAN_DESCENT = "STAGE_2_OBSIDIAN_DESCENT";
    public static final String STAGE_2_CRYSTAL_OVERGROWTH = "STAGE_2_CRYSTAL_OVERGROWTH";
    public static final String STAGE_2_FAKE_DRAGON = "STAGE_2_FAKE_DRAGON";

    private LevelIds() {
    }

    public static String displayName(String levelId) {
        if (STAGE_1_TUTORIAL.equals(levelId)) {
            return "STAGE 1: LUSH CAVERNS";
        }
        if (STAGE_2_CRYSTAL_OVERGROWTH.equals(levelId)) {
            return "STAGE 2: CRYSTAL OVERGROWTH";
        }
        if (STAGE_2_OBSIDIAN_DESCENT.equals(levelId)) {
            return "STAGE 2: OBSIDIAN DESCENT";
        }
        if (STAGE_2_FAKE_DRAGON.equals(levelId)) {
            return "STAGE 3: CRYSTAL CAVE";
        }
        return levelId != null ? levelId : "";
    }
}
