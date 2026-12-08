#version 330
#extension GL_ARB_separate_shader_objects : require

#include <projection.glsl>
#include <fog.glsl>

vec4 projectionFragmentCoordinates;
#define gl_FragCoord projectionFragmentCoordinates
#include <oit.glsl>
#undef gl_FragCoord

#include "supercube:rubik_moves.glsl"
#include "supercube:rubik_cells.glsl"

layout(location = 0) in vec3 localPosition;
layout(location = 1) flat in vec3 localCamera;
layout(location = 3) in vec3 viewPosition;
layout(location = 4) flat in vec4 projectionColor;
layout(location = 6) flat in float worldScale;
layout(location = 8) flat in int currentTurn;
layout(location = 9) flat in vec2 turnRotation;

#ifndef OIT_ALPHA_ONLY
layout(location = 0) out vec4 fragColor;

vec3 rubikMaterial(vec3 point) {
    if (currentTurn < 16) {
        for (int turn = currentTurn - 1; turn >= 0; turn--) {
            int move = rubikMove(turn);
            int axis = rubikAxis(move);
            if ((move < 3 ? point[axis] : -point[axis]) >= RUBIK_SLICE_BOUNDARY) {
                if (axis == 0) point.yz = -point.yz;
                else if (axis == 1) point.xz = -point.xz;
                else point.xy = -point.xy;
            }
        }
    }
    if (point.x > 1.73) return vec3(0.92, 0.04, 0.04);
    if (point.y > 1.73) return vec3(0.96, 0.96, 0.92);
    if (point.z > 1.73) return vec3(0.05, 0.22, 0.95);
    if (point.x < -1.73) return vec3(1.0, 0.32, 0.03);
    if (point.z < -1.73) return vec3(0.02, 0.62, 0.12);
    if (point.y < -1.73) return vec3(1.0, 0.84, 0.02);
    return vec3(0.08, 0.75, 0.12);
}
#endif

void main() {
    vec3 ray = localPosition - localCamera;
    float rayLength = length(ray);
    if (rayLength <= 0.0005 || projectionColor.a < 0.001) discard;
    vec3 direction = ray / rayLength;
    float nearest = rayLength;
    float facing = 0.0;
    vec3 hitPoint = vec3(0.0);
    bool hit;
    if (currentTurn >= 16) {
        hit = rubikTraceGrid(localCamera, direction, ivec3(-1), ivec3(1), nearest, hitPoint, facing);
    } else {
        int move = rubikMove(currentTurn);
        int axis = rubikAxis(move);
        int side = move < 3 ? 1 : -1;
        ivec3 lower = ivec3(-1);
        ivec3 upper = ivec3(1);
        if (side > 0) upper[axis] = 0;
        else lower[axis] = 0;
        hit = rubikTraceGrid(localCamera, direction, lower, upper, nearest, hitPoint, facing);
        lower[axis] = side;
        upper[axis] = side;
        if (rubikTraceGrid(rubikTurn(localCamera, axis, turnRotation), rubikTurn(direction, axis, turnRotation),
                lower, upper, nearest, hitPoint, facing)) hit = true;
    }
    if (!hit) discard;
    vec3 surfaceView = viewPosition * (max(nearest, 0.051 / worldScale) / rayLength);
    vec4 clip = ProjMat * vec4(surfaceView, 1.0);
    float depth = clip.z / clip.w;
    #ifndef RENDERPEARL_DEPTH_IS_ZERO_TO_ONE
    depth = depth * 0.5 + 0.5;
    #endif
    gl_FragDepth = depth;
    projectionFragmentCoordinates = vec4(gl_FragCoord.xy, depth, gl_FragCoord.w);
    float edge = (1.0 - facing) * (1.0 - facing);
    float alpha = min(0.98, projectionColor.a * (0.94 + edge * 0.04));
    if (alpha < 0.001) discard;
    #ifdef OIT_ALPHA_ONLY
    executeAlphaOnlyPhase(depth, alpha);
    #else
    vec3 color = mix(rubikMaterial(hitPoint), vec3(1.0), edge * 0.08);
    vec3 worldHit = RUBIK_TO_WORLD * ((localCamera + direction * nearest) * worldScale);
    vec4 result = apply_fog(vec4(color * projectionColor.rgb, alpha), fog_spherical_distance(worldHit), fog_cylindrical_distance(worldHit),
            FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd, FogColor);
    #ifdef OIT_ACCUMULATE
    fragColor = sampleColorForAccumulation(result);
    #else
    fragColor = result;
    #endif
    #endif
}
