package com.lirxowo.supercube.mixin.client;

import com.lirxowo.supercube.client.renderer.gui.MenuBackgroundContext;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(GuiGraphicsExtractor.class)
public abstract class GuiGraphicsExtractorMixin implements MenuBackgroundContext {
    @Unique
    private static final Identifier SUPERCUBE_MENU_LIST_BACKGROUND = Identifier.withDefaultNamespace("textures/gui/menu_list_background.png");
    @Unique
    private @Nullable Screen supercube$themedScreen;

    @Override
    public void supercube$markThemedScreen(Screen screen) {
        supercube$themedScreen = screen;
    }

    @Override
    public boolean supercube$isThemedScreen(Screen screen) {
        return supercube$themedScreen == screen;
    }

    @WrapWithCondition(method = "blit(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIFFIIII)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blit(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIFFIIIIII)V"))
    private boolean supercube$allowMenuTexture(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier texture,
            int left, int top, float textureU, float textureV, int width, int height,
            int sourceWidth, int sourceHeight, int textureWidth, int textureHeight) {
        return supercube$themedScreen == null || pipeline != RenderPipelines.GUI_TEXTURED
                || !(Screen.MENU_BACKGROUND.equals(texture) || SUPERCUBE_MENU_LIST_BACKGROUND.equals(texture)
                || CreateWorldScreen.TAB_HEADER_BACKGROUND.equals(texture));
    }
}
