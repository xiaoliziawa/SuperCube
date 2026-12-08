#version 330
#extension GL_ARB_separate_shader_objects : require

#include <projection.glsl>
#include <fog.glsl>

vec4 projectionFragmentCoordinates;
#define gl_FragCoord projectionFragmentCoordinates
#include <oit.glsl>
#undef gl_FragCoord

#include "supercube:mirror_polyhedron_bounds.glsl"
#ifndef OIT_ALPHA_ONLY
#ifndef MIRROR_POLYHEDRON_GLOW_PASS
layout(location = 8) flat in mat3 shellToWorld;
#endif
#include "supercube:mirror_polyhedron_scene.glsl"
layout(location = 0) out vec4 fragColor;
#endif

layout(location = 0) in vec3 localPosition;
layout(location = 1) flat in vec3 localCamera;
layout(location = 2) flat in int cameraInsideShell;
layout(location = 3) in vec3 viewPosition;
layout(location = 4) flat in vec4 projectionColor;
layout(location = 6) flat in float worldScale;
layout(location = 7) flat in int quality;

const float MIN_VIEW_DEPTH = 0.051;

void main() {
    vec3 rayVector = localPosition - localCamera;
    float rayLength = length(rayVector);
    if (rayLength <= 0.00001) {
        discard;
    }
    vec3 rayDirection = rayVector / rayLength;
    #if !defined(OIT_ALPHA_ONLY) && !defined(MIRROR_POLYHEDRON_GLOW_PASS)
    vec3 pixelStepX = dFdx(rayDirection);
    vec3 pixelStepY = dFdy(rayDirection);
    #endif
    if (projectionColor.a < 0.001) {
        discard;
    }
    vec2 rayRange;
    if (!mirrorRayBounds(localCamera, rayDirection, rayRange)) {
        discard;
    }
    rayRange.x = max(rayRange.x, MIN_VIEW_DEPTH / worldScale);
    if (rayRange.y <= rayRange.x) {
        discard;
    }
    bool inside = cameraInsideShell != 0;
    #ifdef MIRROR_POLYHEDRON_GLOW_PASS
    const float innerBound = 0.5 * MIRROR_POLY_ZOOM * min(dot(MIRROR_POLY_VERTEX, MIRROR_PLANE_AB),
            min(dot(MIRROR_POLY_VERTEX, MIRROR_PLANE_BC), dot(MIRROR_POLY_VERTEX, MIRROR_PLANE_CA)));
    float closest = clamp(-dot(localCamera, rayDirection), rayRange.x, rayRange.y);
    vec3 closestPoint = localCamera + closest * rayDirection;
    if (dot(closestPoint, closestPoint) < innerBound * innerBound) {
        discard;
    }
    #endif
    int outerSteps = clamp((quality >> MIRROR_POLYHEDRON_OUTER_STEP_SHIFT) & 255, 32, 128);
    float surfaceDistance;
    vec2 glowDistances;
    float glowRayDistance;
    int iterations;
    bool hit = mirrorTraceOuter(localCamera, rayDirection, rayRange, inside, outerSteps,
            surfaceDistance, glowDistances, glowRayDistance, iterations);
    #ifdef MIRROR_POLYHEDRON_CORE_PASS
    if (!hit) {
        discard;
    }
    #elif defined(MIRROR_POLYHEDRON_GLOW_PASS)
    if (hit) {
        discard;
    }
    #endif
    float alpha = projectionColor.a * (hit ? 1.0 : mirrorHaloOpacity(glowDistances.x));
    float writtenDistance = max(hit ? surfaceDistance : glowRayDistance, MIN_VIEW_DEPTH / worldScale);
    vec3 surfaceView = normalize(viewPosition) * (writtenDistance * worldScale);
    if (!hit) {
        alpha *= 1.0 - total_fog_value(fog_spherical_distance(surfaceView), fog_cylindrical_distance(surfaceView),
                FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd);
    }
    if (alpha < 0.001) {
        discard;
    }
    vec4 clipPosition = ProjMat * vec4(surfaceView, 1.0);
    float depth = clipPosition.z / clipPosition.w;
    #ifndef RENDERPEARL_DEPTH_IS_ZERO_TO_ONE
    depth = depth * 0.5 + 0.5;
    #endif
    gl_FragDepth = depth;
    projectionFragmentCoordinates = vec4(gl_FragCoord.xy, depth, gl_FragCoord.w);
    #ifdef OIT_ALPHA_ONLY
    executeAlphaOnlyPhase(depth, alpha);
    #else
    vec3 radiance = vec3(0.0);
    #ifndef MIRROR_POLYHEDRON_GLOW_PASS
    if (hit) {
        int bounces = clamp(quality & 15, 1, 8);
        int innerSteps = clamp((quality >> MIRROR_POLYHEDRON_INNER_STEP_SHIFT) & 127, 16, 96);
        int samples = clamp(quality >> MIRROR_POLYHEDRON_SAMPLE_SHIFT, 1, inside ? 2 : 4);
        if (samples == 1) {
            radiance = mirrorRenderSurface(localCamera, rayDirection, surfaceDistance, glowDistances,
                    inside, iterations, outerSteps, bounces, innerSteps);
        } else {
            for (int sampleIndex = 0; sampleIndex < samples; sampleIndex++) {
                vec2 offset = mirrorSampleOffset(sampleIndex, samples);
                vec3 sampleDirection = normalize(rayDirection + offset.x * pixelStepX + offset.y * pixelStepY);
                vec2 sampleRange;
                float sampleDistance;
                vec2 sampleGlow;
                float sampleGlowDistance;
                int sampleIterations;
                if (mirrorRayBounds(localCamera, sampleDirection, sampleRange)) {
                    sampleRange.x = max(sampleRange.x, MIN_VIEW_DEPTH / worldScale);
                    if (mirrorTraceOuter(localCamera, sampleDirection, sampleRange, inside, outerSteps,
                            sampleDistance, sampleGlow, sampleGlowDistance, sampleIterations)) {
                        radiance += mirrorRenderSurface(localCamera, sampleDirection, sampleDistance, sampleGlow,
                                inside, sampleIterations, outerSteps, bounces, innerSteps);
                    } else {
                        radiance += mirrorEdgeGlow(sampleGlow.x, 0.0);
                    }
                }
            }
            radiance /= float(samples);
        }
    } else
    #endif
    {
        radiance = mirrorEdgeGlow(glowDistances.x, 0.0);
    }
    vec4 result = vec4(mirrorToneMap(radiance) * projectionColor.rgb, alpha);
    if (hit) {
        result = apply_fog(result, fog_spherical_distance(surfaceView), fog_cylindrical_distance(surfaceView),
                FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd, FogColor);
    }
    #ifdef OIT_ACCUMULATE
    fragColor = sampleColorForAccumulation(result);
    #else
    fragColor = result;
    #endif
    #endif
}
