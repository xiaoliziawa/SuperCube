#include "supercube:projection_proxy.glsl"

layout(location = 2) flat out vec3 faceNormal;

void main() {
    vec3 normal;
    vec3 corner = projectionProxyCorner(normal);
    projectExitFace(corner * PROJECTION_SCENE_RADIUS, normal, mat3(1.0));
    faceNormal = normal;
}
