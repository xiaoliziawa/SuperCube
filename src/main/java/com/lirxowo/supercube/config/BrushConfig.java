package com.lirxowo.supercube.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class BrushConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.DoubleValue REACH;
    public static final ModConfigSpec.IntValue POINTS_PER_CHUNK;
    public static final ModConfigSpec.IntValue REQUESTS_PER_TICK;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        REACH = builder.translation("supercube.configuration.brush.reach").defineInRange("reach", 16.0, 1.0, 32.0);
        POINTS_PER_CHUNK = builder.translation("supercube.configuration.brush.pointsPerChunk")
                .defineInRange("pointsPerChunk", 8192, 256, 32768);
        REQUESTS_PER_TICK = builder.translation("supercube.configuration.brush.requestsPerTick")
                .defineInRange("requestsPerTick", 16, 1, 32);
        SPEC = builder.build();
    }
}
