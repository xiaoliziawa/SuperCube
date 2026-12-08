#version 330
#extension GL_ARB_separate_shader_objects : require

#include "supercube:projection_proxy.glsl"
#include "supercube:mirror_polyhedron_bounds.glsl"

layout(location = 2) flat out int cameraInsideShell;
#if !defined(OIT_ALPHA_ONLY) && !defined(MIRROR_POLYHEDRON_GLOW_PASS)
layout(location = 8) flat out mat3 shellToWorld;
#endif

void main() {
    mat3 orientation = mirrorRotationAt(UV0.y);
    vec3 normal;
    vec3 corner = projectionProxyCorner(normal);
    projectExitFace(corner * MIRROR_POLYHEDRON_SCENE_RADIUS, normal, orientation);
    cameraInsideShell = int(mirrorFurthestPlane(mirrorPlanes(mirrorFoldedPosition(localCamera))) < 0.0);
    #if !defined(OIT_ALPHA_ONLY) && !defined(MIRROR_POLYHEDRON_GLOW_PASS)
    shellToWorld = orientation;
    #endif
}
