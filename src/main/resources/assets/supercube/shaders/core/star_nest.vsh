#version 330
#extension GL_ARB_separate_shader_objects : require

#include <dynamictransforms.glsl>
#include <projection.glsl>

layout(location = 0) in vec3 Position;
layout(location = 1) in vec4 Color;
layout(location = 2) in vec2 UV3;

layout(location = 0) out vec2 textureCoordinates;
layout(location = 1) flat out float animationTime;
layout(location = 2) flat out int quality;
layout(location = 3) flat out vec4 vertexColor;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    textureCoordinates = Position.xy * abs(vec2(ProjMat[0][0], ProjMat[1][1])) * 0.5;
    animationTime = UV3.x;
    quality = int(UV3.y + 0.5);
    vertexColor = Color * ColorModulator;
}
