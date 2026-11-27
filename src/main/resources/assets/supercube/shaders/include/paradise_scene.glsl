#ifndef SUPERCUBE_PARADISE_SCENE_GLSL
#define SUPERCUBE_PARADISE_SCENE_GLSL

const int PARADISE_DETAIL_ITERATIONS = 11;
const float PARADISE_MENU_INTENSITY = 1.18;
const vec4 PARADISE_SKY_TINT = vec4(78.0, 78.0, 78.0, 193.0) / 255.0;

float paradiseDecode(ivec2 position, ivec2 dimensions) {
    position = (position % dimensions + dimensions) % dimensions;
    uvec4 bytes = uvec4(round(texelFetch(Sampler0, position, 0) * 255.0));
    return uintBitsToFloat((bytes.r << 24u) | (bytes.g << 16u) | (bytes.b << 8u) | bytes.a);
}

float paradiseFractal(vec2 coordinates, ivec2 dimensions) {
    vec2 position = fract(coordinates) * vec2(dimensions) - 0.5;
    ivec2 corner = ivec2(floor(position));
    vec2 fraction = fract(position);
    float top = mix(paradiseDecode(corner, dimensions), paradiseDecode(corner + ivec2(1, 0), dimensions), fraction.x);
    float bottom = mix(paradiseDecode(corner + ivec2(0, 1), dimensions), paradiseDecode(corner + ivec2(1, 1), dimensions), fraction.x);
    return mix(top, bottom, fraction.y);
}

vec3 paradise(vec2 coordinates, float time) {
    vec2 sceneCoordinates = coordinates * ScreenSize / max(ScreenSize.x, ScreenSize.y) * 0.56;
    const vec3 frontColor = vec3(1.0, 0.498039, 0.313725) * 0.5;
    const vec3 backColor = vec3(1.0, 1.0, 0.0) * 0.4;
    const vec2 offset = vec2(0.22, 0.05);
    ivec2 fractalDimensions = textureSize(Sampler0, 0);
    vec2 basePosition = (sceneCoordinates - offset) * (0.12 / 0.56) + offset;
    basePosition.y += 1.5;
    vec3 radiance = vec3(0.0);
    float layerFade = 1.0;
    for (int layer = 0; layer < PARADISE_DETAIL_ITERATIONS; layer++) {
        float scrollTime = time * layerFade * layerFade * 3.0;
        vec2 position = (basePosition + vec2(scrollTime * 0.0015)) / layerFade;
        radiance += mix(frontColor, backColor, float(layer) / float(PARADISE_DETAIL_ITERATIONS))
                * paradiseFractal(position, fractalDimensions) * layerFade;
        layerFade *= 0.92;
    }
    float firstChange = texture(Sampler1, sceneCoordinates * 1.5).r;
    float secondChange = texture(Sampler1, sceneCoordinates * 1.65 + time * 0.0015).r;
    float distanceFromBottom = abs(sceneCoordinates.y - 1.0);
    float exponent = 2.64 - (firstChange + secondChange) * 1.4 + pow(distanceFromBottom, 3.0) * 3.9;
    radiance = pow(max(radiance * 0.010714, vec3(0.0)), vec3(exponent)) * PARADISE_MENU_INTENSITY;
    radiance += vec3(-2.1, 0.5, 2.15) * dot(radiance, vec3(0.3333)) * firstChange * 0.6;
    radiance += vec3(2.4, -0.9, 5.8) * dot(radiance, vec3(0.3333)) * pow(secondChange, 4.0) * 0.81;
    vec3 color = radiance * 0.4;
    vec2 skyCoordinates = (coordinates * ScreenSize * 0.56 - vec2(0.0, 210.0))
            / vec2(max(ScreenSize.x, 1.0), max(ScreenSize.y - 120.0, 1.0));
    if (skyCoordinates.y >= 0.0 && skyCoordinates.y <= 1.0) {
        vec4 sky = texture(Sampler2, skyCoordinates) * PARADISE_SKY_TINT;
        color += sky.rgb * sky.a;
    }
    return max(color, vec3(0.0));
}

#endif
