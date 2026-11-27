package com.lirxowo.supercube.client.renderer.gui;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import org.jspecify.annotations.Nullable;

public record MenuBackgroundRenderState(RenderPipeline pipeline, TextureSetup textureSetup, ScreenRectangle bounds,
                                        float time, int quality) implements GuiElementRenderState {
    @Override
    public void buildVertices(VertexConsumer consumer) {
        int width = bounds.width();
        int height = bounds.height();
        vertex(consumer, 0, 0);
        vertex(consumer, 0, height);
        vertex(consumer, width, height);
        vertex(consumer, width, 0);
    }

    private void vertex(VertexConsumer consumer, float screenX, float screenY) {
        consumer.addVertex(screenX, screenY, 0).setColor(-1).setUv3(time, quality);
    }

    @Override
    public @Nullable ScreenRectangle scissorArea() {
        return null;
    }
}
