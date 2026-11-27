#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D Sampler0;

layout(location = 0) in vec2 textureCoordinates;
layout(location = 1) flat in float animationTime;
layout(location = 3) flat in vec4 vertexColor;
layout(location = 0) out vec4 fragColor;

void main() {
    vec2 position = textureCoordinates - 0.5;
    float radius = length(position);
    float angle = radius * 11.6 - animationTime * 0.94;
    float sine = sin(angle);
    float cosine = cos(angle);
    vec2 samplePosition = vec2(position.x * cosine - position.y * sine,
            position.x * sine + position.y * cosine) + 0.5;
    vec4 color = texture(Sampler0, samplePosition) * exp(radius * -7.4) * 3.0 * vertexColor;
    color += clamp((0.16 - radius) / 0.12, 0.0, 1.0) * vertexColor.a;
    fragColor = color;
}
