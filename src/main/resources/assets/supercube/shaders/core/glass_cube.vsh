#version 330
#extension GL_ARB_separate_shader_objects : require

#include "supercube:projection_proxy.glsl"
#include "supercube:glass_cube_bounds.glsl"

void main() {
    const mat3 zUpToWorld = mat3(vec3(1.0, 0.0, 0.0), vec3(0.0, 0.0, -1.0), vec3(0.0, 1.0, 0.0));
    mat3 cubeToWorld = zUpToWorld * transpose(rotz(UV0.y * GLASS_CUBE_SPIN_SPEED));
    vec3 normal;
    vec3 corner = projectionProxyCorner(normal);
    float nearPadding = 0.051 * length(vec3(1.0 / ProjMat[0][0], 1.0 / ProjMat[1][1], 1.0)) / UV3.x;
    projectExitFace(corner * (GLASS_CUBE_BOX_DIMS + nearPadding), normal, cubeToWorld);
}
