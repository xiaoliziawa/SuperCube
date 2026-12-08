#version 330
#extension GL_ARB_separate_shader_objects : require

/* Adapted from the supplied plasma-lines fragment, licensed under CC BY-NC-SA 3.0.
 * https://creativecommons.org/licenses/by-nc-sa/3.0/deed.en_US
 */

#include <fog.glsl>
#include <oit.glsl>

layout(location = 0) in vec2 lineCoordinates;
layout(location = 1) flat in float lineLength;
layout(location = 2) flat in float lineRadius;
layout(location = 3) flat in float flowPhase;
layout(location = 4) flat in vec4 lineColor;
layout(location = 5) in float sphericalVertexDistance;
layout(location = 6) in float cylindricalVertexDistance;

#ifndef OIT_ALPHA_ONLY
layout(location = 0) out vec4 fragColor;
#endif

float plasmaRandom(float value) {
    return (cos(value) + cos(value * 1.3 + 1.3) + cos(value * 1.4 + 1.4)) / 3.0;
}

void main() {
    float along = clamp(lineCoordinates.x, 0.0, lineLength);
    float phase = along + flowPhase;
    float radius = max(lineRadius, 0.0001);
    float antialias = max(fwidth(lineCoordinates.y), 0.0001);
    float endDistance = lineCoordinates.x - along;
    float distanceToLine = length(vec2(endDistance, lineCoordinates.y));
    float coverage = 1.0 - smoothstep(radius - antialias, radius + antialias, distanceToLine);
    float warp = plasmaRandom(phase * 0.5) * radius * 0.14;
    float coreRadius = radius * (0.58 + plasmaRandom(phase * 0.2) * 0.08);
    float coreDistance = length(vec2(endDistance, lineCoordinates.y - warp));
    float core = 1.0 - smoothstep(coreRadius - antialias, coreRadius + antialias, coreDistance);
    float glow = exp(-3.0 * distanceToLine * distanceToLine / (radius * radius));
    float spark = pow(0.5 + 0.5 * cos(phase * 2.0), 24.0) * core;
    float fogVisibility = 1.0 - total_fog_value(sphericalVertexDistance, cylindricalVertexDistance,
            FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd);
    float alpha = min(0.99, (core * 0.76 + glow * 0.22) * coverage * lineColor.a * fogVisibility);
    if (alpha < 0.001) discard;

    #ifdef OIT_ALPHA_ONLY
    executeAlphaOnlyPhase(gl_FragCoord.z, alpha);
    #else
    vec3 tint = mix(lineColor.rgb, vec3(0.78, 0.92, 1.0), core * 0.2 + spark * 0.65);
    vec4 color = vec4(tint * (1.0 + spark * 0.5), alpha);
        #ifdef OIT_ACCUMULATE
        fragColor = sampleColorForAccumulation(color);
        #else
        fragColor = color;
        #endif
    #endif
}
