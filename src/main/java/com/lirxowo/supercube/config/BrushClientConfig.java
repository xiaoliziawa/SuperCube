package com.lirxowo.supercube.config;

import com.lirxowo.supercube.paint.PaintStroke;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class BrushClientConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.DoubleValue WIDTH;
    public static final ModConfigSpec.DoubleValue ANIMATION_SPEED;
    public static final ModConfigSpec.IntValue COLOR;
    public static final ModConfigSpec.IntValue VIEW_DISTANCE;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        WIDTH = builder.translation("supercube.configuration.brush.width")
                .defineInRange("width", (double) PaintStroke.DEFAULT_WIDTH, PaintStroke.MIN_WIDTH, PaintStroke.MAX_WIDTH);
        ANIMATION_SPEED = builder.translation("supercube.configuration.brush.animationSpeed")
                .defineInRange("animationSpeed", 0.2, 0.0, 5.0);
        COLOR = builder.translation("supercube.configuration.brush.color").defineInRange("color", 0x4080FF, 0, 0xFFFFFF);
        VIEW_DISTANCE = builder.translation("supercube.configuration.brush.viewDistance")
                .defineInRange("viewDistance", 64, 16, 256);
        SPEC = builder.build();
    }
}
