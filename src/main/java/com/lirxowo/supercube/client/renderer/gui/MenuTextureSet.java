package com.lirxowo.supercube.client.renderer.gui;

import com.lirxowo.supercube.SuperCube;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

public final class MenuTextureSet {
    private final Identifier first;
    private final @Nullable Identifier second;
    private final @Nullable Identifier third;
    private @Nullable TextureSetup cached;

    public MenuTextureSet(String first, @Nullable String second, @Nullable String third) {
        this.first = texture(first);
        this.second = second == null ? null : texture(second);
        this.third = third == null ? null : texture(third);
    }

    public TextureSetup get() {
        TextureManager textures = Minecraft.getInstance().getTextureManager();
        GpuTextureView firstView = textures.getTexture(first).getTextureView();
        GpuTextureView secondView = second == null ? null : textures.getTexture(second).getTextureView();
        GpuTextureView thirdView = third == null ? null : textures.getTexture(third).getTextureView();
        GpuSampler sampler = RenderSystem.getSamplerCache().getRepeat(FilterMode.LINEAR);
        TextureSetup setup = cached;
        if (setup == null || setup.texure0() != firstView || setup.texure1() != secondView || setup.texure2() != thirdView
                || setup.sampler0() != sampler) {
            cached = setup = new TextureSetup(firstView, secondView, thirdView, sampler,
                    secondView == null ? null : sampler, thirdView == null ? null : sampler);
        }
        return setup;
    }

    private static Identifier texture(String filename) {
        return Identifier.fromNamespaceAndPath(SuperCube.MODID, "textures/menu/" + filename);
    }
}
