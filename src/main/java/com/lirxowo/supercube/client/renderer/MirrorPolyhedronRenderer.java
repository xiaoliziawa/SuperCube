package com.lirxowo.supercube.client.renderer;

import com.lirxowo.supercube.block.entity.ProjectorBlockEntity;
import com.lirxowo.supercube.client.renderer.state.MirrorPolyhedronRenderState;
import com.lirxowo.supercube.config.MirrorPolyhedronConfig;
import com.lirxowo.supercube.projection.ProjectionSettings;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public class MirrorPolyhedronRenderer implements BlockEntityRenderer<ProjectorBlockEntity, MirrorPolyhedronRenderState> {
    @Override
    public MirrorPolyhedronRenderState createRenderState() {
        return new MirrorPolyhedronRenderState();
    }

    @Override
    public void extractRenderState(ProjectorBlockEntity blockEntity, MirrorPolyhedronRenderState state, float partialTicks,
                                   Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(blockEntity, state, partialTicks, cameraPosition, breakProgress);
        ProjectionSettings settings = blockEntity.getProjectionSettings();
        state.radius = MirrorPolyhedronConfig.RADIUS.get().floatValue() * settings.size();
        state.time = (float) (ProjectionRenderHelper.animationTime(blockEntity.getLevel(), partialTicks)
                * MirrorPolyhedronConfig.ANIMATION_SPEED.get());
        state.opacity = MirrorPolyhedronConfig.OPACITY.get().floatValue();
        state.quality = MirrorPolyhedronRenderTypes.encodeQuality(MirrorPolyhedronConfig.MAX_BOUNCES.get(),
                MirrorPolyhedronConfig.INNER_MARCH_STEPS.get(), MirrorPolyhedronConfig.OUTER_MARCH_STEPS.get(),
                MirrorPolyhedronConfig.SAMPLES.get());
        state.useImprovedTransparency = Minecraft.getInstance().gameRenderer.useImprovedTransparency();
        state.centerX = 0.5F + settings.offsetX();
        state.centerHeight = ProjectionRenderHelper.centerHeight(state.radius) + settings.offsetY();
        state.centerZ = 0.5F + settings.offsetZ();
        ProjectionRenderHelper.prepareBeam(state.beam, settings, state.centerHeight, state.radius, state.time,
                MirrorPolyhedronConfig.BEAM_ENABLED.get() ? MirrorPolyhedronConfig.BEAM_OPACITY.get().floatValue() * state.opacity : 0.0F);
    }

    @Override
    public void submit(MirrorPolyhedronRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.opacity <= 0.0F) {
            return;
        }
        poseStack.pushPose();
        poseStack.translate(state.centerX, state.centerHeight, state.centerZ);
        collector.submitCustomGeometry(poseStack, MirrorPolyhedronRenderTypes.MIRROR_POLYHEDRON, state);
        if (!state.useImprovedTransparency) {
            collector.order(1).submitCustomGeometry(poseStack, MirrorPolyhedronRenderTypes.MIRROR_POLYHEDRON_GLOW, state);
        }
        poseStack.popPose();
        ProjectionRenderHelper.submitBeam(state.beam, poseStack, collector);
    }

    @Override
    public boolean shouldRender(ProjectorBlockEntity blockEntity, Vec3 cameraPosition) {
        if (!MirrorPolyhedronConfig.ENABLED.get()) {
            return false;
        }
        double viewDistance = getViewDistance();
        return getRenderBoundingBox(blockEntity).distanceToSqr(cameraPosition) < viewDistance * viewDistance;
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    @Override
    public int getViewDistance() {
        return MirrorPolyhedronConfig.VIEW_DISTANCE.get();
    }

    @Override
    public AABB getRenderBoundingBox(ProjectorBlockEntity blockEntity) {
        ProjectionSettings settings = blockEntity.getProjectionSettings();
        double radius = MirrorPolyhedronConfig.RADIUS.get() * settings.size();
        return ProjectionRenderHelper.bounds(blockEntity.getBlockPos(), settings,
                ProjectionRenderHelper.centerHeight(radius) + settings.offsetY(), radius, radius);
    }
}
