package com.lirxowo.supercube.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class StarNestConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue ENABLED;
    public static final ModConfigSpec.BooleanValue MUSIC_ENABLED;
    public static final ModConfigSpec.EnumValue<MenuTheme> THEME;
    public static final ModConfigSpec.DoubleValue ANIMATION_SPEED;
    public static final ModConfigSpec.IntValue ITERATIONS;
    public static final ModConfigSpec.IntValue VOLUME_STEPS;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        ENABLED = builder.translation("supercube.configuration.starNest.enabled").define("enabled", true);
        MUSIC_ENABLED = builder.translation("supercube.configuration.starNest.musicEnabled").define("musicEnabled", true);
        THEME = builder.translation("supercube.configuration.starNest.theme").defineEnum("theme", MenuTheme.AVATAR_WIND);
        ANIMATION_SPEED = builder.translation("supercube.configuration.starNest.animationSpeed").defineInRange("animationSpeed", 1.0, 0.0, 4.0);
        ITERATIONS = builder.translation("supercube.configuration.starNest.iterations").defineInRange("iterations", 17, 8, 24);
        VOLUME_STEPS = builder.translation("supercube.configuration.starNest.volumeSteps").defineInRange("volumeSteps", 20, 8, 32);
        SPEC = builder.build();
    }
}
