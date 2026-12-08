#version 330
#extension GL_ARB_separate_shader_objects : require

#include <dynamictransforms.glsl>
#include <projection.glsl>
#include <fog.glsl>

layout(location = 0) in vec3 Position;
layout(location = 1) in vec4 Color;
layout(location = 2) in vec2 UV0;
layout(location = 3) in vec2 UV3;
layout(location = 4) in float LineWidth;

layout(location = 0) out vec2 lineCoordinates;
layout(location = 1) flat out float lineLength;
layout(location = 2) flat out float lineRadius;
layout(location = 3) flat out float flowPhase;
layout(location = 4) flat out vec4 lineColor;
layout(location = 5) out float sphericalVertexDistance;
layout(location = 6) out float cylindricalVertexDistance;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    lineCoordinates = UV0;
    lineLength = UV3.x;
    flowPhase = UV3.y;
    lineRadius = LineWidth * 0.5;
    lineColor = Color * ColorModulator;
    sphericalVertexDistance = fog_spherical_distance(Position);
    cylindricalVertexDistance = fog_cylindrical_distance(Position);
}
