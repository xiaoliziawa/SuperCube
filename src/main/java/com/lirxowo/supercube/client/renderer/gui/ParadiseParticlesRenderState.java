package com.lirxowo.supercube.client.renderer.gui;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.util.ARGB;

public record ParadiseParticlesRenderState(RenderPipeline pipeline, TextureSetup textureSetup, ScreenRectangle bounds,
                                          float time, boolean galaxies) implements GuiElementRenderState {
    private static final TextureTransform IDENTITY = new TextureTransform(1.0F, 0.0F, 0.0F, 1.0F);
    private static final List<Galaxy> GALAXIES = createGalaxies();
    private static final List<Smoke> SMOKE = createSmoke();

    @Override
    public void buildVertices(VertexConsumer consumer) {
        float pixelScale = bounds.height() / (1440.0F * 0.56F);
        if (galaxies) {
            float horizontalScale = bounds.width() / (2560.0F * 0.56F);
            for (Galaxy galaxy : GALAXIES) {
                float centerX = galaxy.centerX * horizontalScale;
                float centerY = galaxy.centerY * pixelScale;
                float radius = 256.0F * galaxy.scale * pixelScale;
                quad(consumer, centerX, centerY, radius, 1.0F, 0.0F, galaxy.outerColor, galaxy.transform);
                quad(consumer, centerX, centerY, radius * 0.8F, 1.0F, 0.0F, galaxy.innerColor, galaxy.transform);
            }
            return;
        }
        float frames = time * 60.0F;
        float horizontalScale = bounds.width() / 0.56F;
        float spawnHeight = bounds.height() / 0.56F + 372.0F * pixelScale;
        float radius = 128.0F * 1.56F * pixelScale;
        for (Smoke smoke : SMOKE) {
            float age = (frames + smoke.phase) % smoke.lifetime;
            int elapsedTicks = (int) age + 1;
            int alpha = ARGB.alpha(smoke.color) - elapsedTicks;
            float opacity = Math.clamp((smoke.lifetime - elapsedTicks - 1.0F) / 14.0F, 0.0F, 1.0F);
            if (alpha <= 0 || opacity <= 0.0F) {
                continue;
            }
            float distance = (1.0F - (float) Math.pow(0.983, age)) / 0.017F;
            float centerX = smoke.centerX * horizontalScale + smoke.velocityX * distance * pixelScale;
            float centerY = spawnHeight + smoke.velocityY * distance * pixelScale;
            if (outsideBounds(centerX, centerY, radius * 1.41421356F)) {
                continue;
            }
            float rotation = smoke.rotation + smoke.velocityX * 0.00983F * distance;
            int color = ARGB.color(alpha, Math.max(ARGB.red(smoke.color) - elapsedTicks, 0),
                    Math.max(ARGB.green(smoke.color) - elapsedTicks, 0), Math.max(ARGB.blue(smoke.color) - elapsedTicks, 0));
            color = scaleSourceColor(color, opacity);
            color = scaleSourceColor(color, 1.18F);
            color = scaleSourceColor(color, 0.44F);
            quad(consumer, centerX, centerY, radius, (float) Math.cos(rotation), (float) Math.sin(rotation), color, IDENTITY);
        }
    }

    private static int scaleSourceColor(int color, float scale) {
        return ARGB.color(Math.clamp((int) (ARGB.alpha(color) * scale), 0, 255),
                Math.clamp((int) (ARGB.red(color) * scale), 0, 255), Math.clamp((int) (ARGB.green(color) * scale), 0, 255),
                Math.clamp((int) (ARGB.blue(color) * scale), 0, 255));
    }

    private void quad(VertexConsumer consumer, float centerX, float centerY, float radius, float cosine, float sine,
                      int color, TextureTransform transform) {
        float extent = radius * (Math.abs(cosine) + Math.abs(sine));
        if (outsideBounds(centerX, centerY, extent)) {
            return;
        }
        vertex(consumer, centerX, centerY, radius, cosine, sine, color, transform, -1.0F, -1.0F);
        vertex(consumer, centerX, centerY, radius, cosine, sine, color, transform, -1.0F, 1.0F);
        vertex(consumer, centerX, centerY, radius, cosine, sine, color, transform, 1.0F, 1.0F);
        vertex(consumer, centerX, centerY, radius, cosine, sine, color, transform, 1.0F, -1.0F);
    }

    private boolean outsideBounds(float centerX, float centerY, float extent) {
        return centerX + extent < 0.0F || centerX - extent > bounds.width()
                || centerY + extent < 0.0F || centerY - extent > bounds.height();
    }

    private void vertex(VertexConsumer consumer, float centerX, float centerY, float radius, float cosine, float sine,
                        int color, TextureTransform transform, float cornerX, float cornerY) {
        float screenX = centerX + radius * (cornerX * cosine - cornerY * sine);
        float screenY = centerY + radius * (cornerX * sine + cornerY * cosine);
        float textureX = (cornerX * transform.horizontalX + cornerY * transform.verticalX) * 0.5F + 0.5F;
        float textureY = (cornerX * transform.horizontalY + cornerY * transform.verticalY) * 0.5F + 0.5F;
        consumer.addVertex(screenX, screenY, 0.0F).setColor(color).setUv(textureX, textureY).setUv3(time, 0.0F);
    }

    private static List<Galaxy> createGalaxies() {
        Random random = new Random(774L);
        List<Galaxy> galaxies = new ArrayList<>(45);
        int failedAttempts = 0;
        while (galaxies.size() < 45) {
            TextureTransform transform = new TextureTransform(0.7F + random.nextFloat() * 0.6F,
                    -0.3F + random.nextFloat() * 0.6F, 0.2F + random.nextFloat() * 0.1F, 0.7F + random.nextFloat() * 0.6F);
            float scale = 0.09F + 0.52F * (float) Math.pow(random.nextFloat(), 6.3);
            float centerX = 100.0F + random.nextFloat() * 1800.0F;
            float centerY = 100.0F + random.nextFloat() * 260.0F;
            boolean overlapping = false;
            for (Galaxy galaxy : galaxies) {
                float horizontalDistance = galaxy.centerX - centerX;
                float verticalDistance = galaxy.centerY - centerY;
                if (horizontalDistance * horizontalDistance + verticalDistance * verticalDistance < 3600.0F) {
                    overlapping = true;
                    break;
                }
            }
            if (overlapping) {
                if (++failedAttempts >= 30) {
                    break;
                }
                continue;
            }
            float hue = random.nextFloat();
            float strength = 0.2F + 0.8F * Math.clamp((scale - 0.4F) / 0.5F, 0.0F, 1.0F);
            galaxies.add(new Galaxy(centerX, centerY, scale, transform,
                    galaxyColor(hue, strength, 2.0F), galaxyColor(hue + 0.11F, strength, 3.0F)));
            failedAttempts = 0;
        }
        return List.copyOf(galaxies);
    }

    private static int galaxyColor(float hue, float strength, float greenDivisor) {
        return ARGB.colorFromFloat(strength, hueChannel(hue) * strength,
                hueChannel(hue + 2.0F / 3.0F) * strength / greenDivisor, hueChannel(hue + 1.0F / 3.0F) * strength);
    }

    private static float hueChannel(float hue) {
        float fraction = hue - (float) Math.floor(hue);
        return 0.34F + 0.66F * Math.clamp(Math.abs(fraction * 6.0F - 3.0F) - 1.0F, 0.0F, 1.0F);
    }

    private static List<Smoke> createSmoke() {
        Random random = new Random(774L);
        List<Smoke> particles = new ArrayList<>(200);
        for (int particle = 0; particle < 200; particle++) {
            int lifetime = 120 + random.nextInt(360);
            float position = -400.0F / 2560.0F + random.nextFloat() * (1.0F + 800.0F / 2560.0F);
            float angle = random.nextFloat() * (float) (Math.PI * 2.0);
            float speed = (float) Math.sqrt(random.nextFloat()) * 3.0F;
            float velocityX = (float) Math.cos(angle) * speed;
            float velocityY = -5.0F - random.nextFloat() * 18.0F + (float) Math.sin(angle) * speed;
            float tint = 0.5F + random.nextFloat() * 0.35F;
            int color = ARGB.color(255, (int) (255.0F - 10.0F * tint), (int) (127.0F + 95.0F * tint), (int) (80.0F + 99.0F * tint));
            particles.add(new Smoke(position, velocityX, velocityY, random.nextFloat() * (float) (Math.PI * 2.0),
                    scaleSourceColor(color, 0.9F), lifetime, random.nextFloat() * lifetime));
        }
        return List.copyOf(particles);
    }

    @Override
    public ScreenRectangle scissorArea() {
        return bounds;
    }

    private record TextureTransform(float horizontalX, float horizontalY, float verticalX, float verticalY) {}

    private record Galaxy(float centerX, float centerY, float scale, TextureTransform transform, int outerColor, int innerColor) {}

    private record Smoke(float centerX, float velocityX, float velocityY, float rotation, int color, int lifetime, float phase) {}
}
