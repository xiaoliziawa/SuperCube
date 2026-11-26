package com.lirxowo.supercube.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class MirrorPolyhedronConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue ENABLED;
    public static final ModConfigSpec.DoubleValue RADIUS;
    public static final ModConfigSpec.DoubleValue ANIMATION_SPEED;
    public static final ModConfigSpec.DoubleValue OPACITY;
    public static final ModConfigSpec.IntValue MAX_BOUNCES;
    public static final ModConfigSpec.IntValue INNER_MARCH_STEPS;
    public static final ModConfigSpec.IntValue OUTER_MARCH_STEPS;
    public static final ModConfigSpec.IntValue SAMPLES;
    public static final ModConfigSpec.BooleanValue BEAM_ENABLED;
    public static final ModConfigSpec.DoubleValue BEAM_OPACITY;
    public static final ModConfigSpec.IntValue VIEW_DISTANCE;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        ENABLED = builder.translation("supercube.configuration.mirrorPolyhedron.enabled").define("enabled", true);
        RADIUS = builder.translation("supercube.configuration.mirrorPolyhedron.radius").defineInRange("radius", 2.0, 0.25, 4.0);
        ANIMATION_SPEED = builder.translation("supercube.configuration.mirrorPolyhedron.animationSpeed").defineInRange("animationSpeed", 1.0, 0.0, 4.0);
        OPACITY = builder.translation("supercube.configuration.mirrorPolyhedron.opacity").defineInRange("opacity", 1.0, 0.0, 1.0);
        MAX_BOUNCES = builder.translation("supercube.configuration.mirrorPolyhedron.maxBounces").defineInRange("maxBounces", 6, 1, 8);
        INNER_MARCH_STEPS = builder.translation("supercube.configuration.mirrorPolyhedron.innerMarchSteps").defineInRange("innerMarchSteps", 50, 16, 96);
        OUTER_MARCH_STEPS = builder.translation("supercube.configuration.mirrorPolyhedron.outerMarchSteps").defineInRange("outerMarchSteps", 90, 32, 128);
        SAMPLES = builder.translation("supercube.configuration.mirrorPolyhedron.samples").defineInRange("samples", 1, 1, 4);
        BEAM_ENABLED = builder.translation("supercube.configuration.beamEnabled").define("beamEnabled", true);
        BEAM_OPACITY = builder.translation("supercube.configuration.beamOpacity").defineInRange("beamOpacity", 0.24, 0.0, 1.0);
        VIEW_DISTANCE = builder.translation("supercube.configuration.viewDistance").defineInRange("viewDistance", 64, 16, 128);
        SPEC = builder.build();
    }
}
