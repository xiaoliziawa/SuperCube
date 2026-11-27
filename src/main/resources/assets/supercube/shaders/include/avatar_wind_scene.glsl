#ifndef SUPERCUBE_AVATAR_WIND_SCENE_GLSL
#define SUPERCUBE_AVATAR_WIND_SCENE_GLSL

const float AVATAR_WIND_SPEED = 0.6;
const float AVATAR_WIND_PREVALENCE = 1.22;
const float AVATAR_WIND_MASK_DETAIL = 22.5;
const float AVATAR_WIND_MASK_VARIANCE = 0.56;
const float AVATAR_WIND_ARC_CURVATURE = 3.4;
const float AVATAR_WIND_VIGNETTE_POWER = 3.2;
const vec3 AVATAR_WIND_BASE_COLOR = vec3(0.0, 0.0, 0.021);
const vec3 AVATAR_WIND_VIGNETTE_COLOR = vec3(0.29, 0.0, 0.38);
const int AVATAR_WIND_GRADIENT_COUNT = 4;
const vec3 AVATAR_WIND_GRADIENT[4] = vec3[4](
        vec3(0.050981, 0.031373, 0.050981),
        vec3(0.145098, 0.003922, 0.019607),
        vec3(0.266667, 0.003922, 0.031373),
        vec3(0.470588, 0.027451, 0.062745));

vec3 avatarWindPalette(float interpolant) {
    float palettePosition = interpolant * float(AVATAR_WIND_GRADIENT_COUNT);
    int startIndex = clamp(int(palettePosition), 0, AVATAR_WIND_GRADIENT_COUNT - 1);
    int endIndex = (startIndex + 1) % AVATAR_WIND_GRADIENT_COUNT;
    return mix(vec3(AVATAR_WIND_GRADIENT[startIndex]), vec3(AVATAR_WIND_GRADIENT[endIndex]), fract(palettePosition));
}

vec3 avatarWind(vec2 coordinates, float animationTime) {
    float time = animationTime * AVATAR_WIND_SPEED;
    float verticalOffset = coordinates.y - 0.5;
    float windDirection = pow(abs(verticalOffset), 0.75) * sign(verticalOffset);
    float horizontalOffset = fract(coordinates.x) - 0.5;
    vec2 scrollOffset = vec2(time * 0.2,
            horizontalOffset * horizontalOffset * windDirection * -AVATAR_WIND_ARC_CURVATURE);
    vec2 curvedWindCoordinates = (coordinates * 3.1 + scrollOffset) * vec2(0.2, 0.6);

    float brightnessInterpolant = (texture(Sampler0, curvedWindCoordinates * 1.1
            + vec2(time * 0.14, sin(coordinates.x * 8.0 + time * 3.1) * 0.03)).r
            + texture(Sampler0, curvedWindCoordinates * 1.35
            + vec2(time * 0.09, sin(coordinates.x * 9.0 + time * 4.4) * 0.02)).r) * 0.5;
    brightnessInterpolant -= texture(Sampler1, curvedWindCoordinates * AVATAR_WIND_MASK_DETAIL
            + vec2(time * 0.6, 0.0)).r * 0.09;
    float brightnessMask = smoothstep(0.5 - AVATAR_WIND_MASK_VARIANCE * 0.5, 0.5, brightnessInterpolant);

    float hueDetail = texture(Sampler0, curvedWindCoordinates * 0.8 + vec2(time * 0.14, 0.0)).r * 0.2;
    float noiseVerticalOffset = sin(coordinates.x * 72.0 + time * 9.2) * 0.013 + hueDetail;
    float hueBase = 0.6 - texture(Sampler1, curvedWindCoordinates * 2.0
            + vec2(time * 0.05, noiseVerticalOffset)).r;
    float hue = clamp(hueBase * AVATAR_WIND_PREVALENCE - brightnessMask, 0.0, 1.0) * 0.8;

    float colorExponent = mix(0.9, 1.5, brightnessMask);
    float bandingNoise = texture(Sampler0, coordinates * 50.0).r * 0.05;
    vec3 vignette = AVATAR_WIND_VIGNETTE_COLOR
            * pow(length(coordinates - vec2(0.5)) + bandingNoise, AVATAR_WIND_VIGNETTE_POWER);
    vec3 windColor = pow(avatarWindPalette(hue), vec3(colorExponent)) + AVATAR_WIND_BASE_COLOR + vignette;

    vec2 offsetFromTop = coordinates - vec2(0.5, -0.3);
    vec2 polar = vec2(atan(offsetFromTop.y, offsetFromTop.x) / 6.283 + 0.5, length(offsetFromTop));
    float darkeningNoise = texture(Sampler2, polar * vec2(3.0, 3.3)
            + time * vec2(0.1, -0.04) + brightnessInterpolant * 0.75).r;
    float darkening = (1.0 - smoothstep(0.0, 0.25, hue)) * darkeningNoise;
    return windColor * mix(1.5, 0.1, darkening);
}

#endif
