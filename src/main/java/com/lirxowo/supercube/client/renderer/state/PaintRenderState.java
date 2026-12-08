package com.lirxowo.supercube.client.renderer.state;

import com.lirxowo.supercube.client.paint.PaintMesh;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public record PaintRenderState(List<PaintMesh> meshes, Vec3 camera, float phase, int color)
        implements SubmitNodeCollector.CustomGeometryRenderer {
    public PaintRenderState {
        meshes = List.copyOf(meshes);
    }

    @Override
    public void render(PoseStack.Pose pose, VertexConsumer buffer) {
        Matrix4f matrix = pose.pose();
        for (PaintMesh mesh : meshes) {
            float offsetX = (float) (mesh.stroke().pos().getX() - camera.x);
            float offsetY = (float) (mesh.stroke().pos().getY() - camera.y);
            float offsetZ = (float) (mesh.stroke().pos().getZ() - camera.z);
            float[] vertices = mesh.vertices();
            int tint = mesh.tint() == 0 ? color : mesh.tint();
            float width = mesh.stroke().width();
            for (int vertex = 0; vertex < vertices.length; vertex += PaintMesh.VERTEX_STRIDE) {
                float x = vertices[vertex] + offsetX;
                float y = vertices[vertex + 1] + offsetY;
                float z = vertices[vertex + 2] + offsetZ;
                buffer.addVertex(matrix.m00() * x + matrix.m10() * y + matrix.m20() * z + matrix.m30(),
                                matrix.m01() * x + matrix.m11() * y + matrix.m21() * z + matrix.m31(),
                                matrix.m02() * x + matrix.m12() * y + matrix.m22() * z + matrix.m32())
                        .setColor(tint)
                        .setUv(vertices[vertex + 3], vertices[vertex + 4])
                        .setUv3(vertices[vertex + 5], vertices[vertex + 6] - phase)
                        .setLineWidth(width);
            }
        }
    }
}
