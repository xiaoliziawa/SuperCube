#version 330
#extension GL_ARB_separate_shader_objects : require

#include <globals.glsl>
#include "supercube:star_nest_scene.glsl"

layout(location = 0) in vec2 textureCoordinates;
layout(location = 1) flat in float animationTime;
layout(location = 2) flat in int quality;
layout(location = 3) flat in vec4 vertexColor;

layout(location = 0) out vec4 fragColor;

void main() {
    vec3 color = starNest(textureCoordinates, ScreenSize.y / max(ScreenSize.x, 1.0), animationTime, quality);
    fragColor = vec4(color, 1.0) * vertexColor;
}
