package com.lirxowo.supercube.mixin.client;

import com.lirxowo.supercube.client.renderer.gui.MenuBackgroundContext;
import com.lirxowo.supercube.client.renderer.gui.MenuBackgroundRenderer;
import com.lirxowo.supercube.config.StarNestConfig;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public abstract class ScreenMixin {
    @Inject(method = "extractPanorama", at = @At("HEAD"), cancellable = true)
    private void supercube$extractMenuTheme(GuiGraphicsExtractor graphics, float partialTick, CallbackInfo callback) {
        Screen screen = (Screen) (Object) this;
        if (screen.getMinecraft().level == null && StarNestConfig.SPEC.isLoaded() && StarNestConfig.ENABLED.get()
                && MenuBackgroundRenderer.extractRenderState(graphics)) {
            ((MenuBackgroundContext) graphics).supercube$markThemedScreen(screen);
            callback.cancel();
        }
    }

    @WrapWithCondition(method = "extractBlurredBackground", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blurBeforeThisStratum()V"))
    private boolean supercube$allowBackgroundBlur(GuiGraphicsExtractor graphics) {
        return !((MenuBackgroundContext) graphics).supercube$isThemedScreen((Screen) (Object) this);
    }
}
