#ifndef SUPERCUBE_AVATAR_RIFT_SCENE_GLSL
#define SUPERCUBE_AVATAR_RIFT_SCENE_GLSL

const vec3 AVATAR_RIFT_GRADIENT[4] = vec3[4](vec3(27.0, 27.0, 39.0) / 255.0,
        vec3(62.0, 35.0, 50.0) / 255.0, vec3(84.0, 32.0, 49.0) / 255.0,
        vec3(229.0, 44.0, 43.0) / 255.0);

vec3 avatarRiftPalette(float interpolant) {
    float position = fract(interpolant) * 4.0;
    int first = clamp(int(position), 0, 3);
    return mix(vec3(AVATAR_RIFT_GRADIENT[first]), vec3(AVATAR_RIFT_GRADIENT[(first + 1) % 4]), fract(position));
}

vec3 avatarRift(vec2 coordinates, float time) {
    float noiseFirst = texture(Sampler0, coordinates * vec2(0.9, 2.15) + vec2(time * 0.05, 0.0)).r;
    float noiseAngle = noiseFirst * 16.0;
    vec2 noiseDirection = vec2(cos(noiseAngle), sin(noiseAngle)) * 0.03;
    float noiseSecond = (pow(texture(Sampler0, coordinates * vec2(1.2, 7.2) - noiseDirection).r, 1.5) + noiseFirst) * 0.5;
    noiseSecond = pow(noiseSecond, 1.4) * 1.8;
    float palettePosition = clamp(noiseSecond * 1.1, 0.0, 0.8) * 0.9;
    vec3 color = avatarRiftPalette(palettePosition);
    vec2 offsetFromTop = coordinates - vec2(0.5, 0.0);
    vec2 polar = vec2(atan(offsetFromTop.y, offsetFromTop.x) / 6.283 + 0.5, length(offsetFromTop));
    float darkeningNoise = texture(Sampler1, polar * vec2(3.0, 5.0) + time * vec2(0.1, -0.04) + noiseFirst * 0.5).r;
    float darkening = (1.0 - smoothstep(0.0, 0.25, palettePosition)) * darkeningNoise + smoothstep(0.2, 0.7, coordinates.y);
    return color * mix(1.0, 0.1, darkening);
}

#endif
