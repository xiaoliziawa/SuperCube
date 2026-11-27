package com.lirxowo.supercube.mixin.client;

import com.lirxowo.supercube.client.renderer.gui.MenuBackgroundRenderer;
import com.lirxowo.supercube.config.StarNestConfig;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public abstract class ScreenMixin {
    @Inject(method = "extractPanorama", at = @At("HEAD"), cancellable = true)
    private void supercube$extractTitleBackground(GuiGraphicsExtractor graphics, float partialTick, CallbackInfo callback) {
        if (!((Object) this instanceof TitleScreen) || !StarNestConfig.ENABLED.get()) {
            return;
        }
        MenuBackgroundRenderer.extractRenderState(graphics);
        callback.cancel();
    }
}
