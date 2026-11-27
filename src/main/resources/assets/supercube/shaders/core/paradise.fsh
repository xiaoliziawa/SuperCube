#version 330
#extension GL_ARB_separate_shader_objects : require

#include <globals.glsl>
uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform sampler2D Sampler2;
#include "supercube:paradise_scene.glsl"

layout(location = 0) in vec2 textureCoordinates;
layout(location = 1) flat in float animationTime;
layout(location = 3) flat in vec4 vertexColor;
layout(location = 0) out vec4 fragColor;

void main() {
    fragColor = vec4(paradise(textureCoordinates, animationTime), 1.0) * vertexColor;
}
