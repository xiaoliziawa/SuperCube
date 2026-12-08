#version 330
#extension GL_ARB_separate_shader_objects : require

#include "supercube:projection_proxy.glsl"
#include "supercube:rubik_moves.glsl"

layout(location = 8) flat out int currentTurn;
layout(location = 9) flat out vec2 turnRotation;

void main() {
    vec3 normal;
    vec3 corner = projectionProxyCorner(normal);
    projectExitFace(corner * RUBIK_CUBE_SCENE_RADIUS, normal, RUBIK_TO_WORLD);
    float phase = mod(UV0.y * 3.0, RUBIK_PI * 9.0) / (RUBIK_PI * 0.5);
    currentTurn = min(int(phase), 16);
    float angle = (currentTurn < 8 ? RUBIK_PI : -RUBIK_PI) * smoothstep(0.0, 1.0, fract(phase));
    turnRotation = vec2(cos(angle), sin(angle));
}
