#ifndef SUPERCUBE_STAR_NEST_SCENE_GLSL
#define SUPERCUBE_STAR_NEST_SCENE_GLSL

const float STAR_NEST_FORMULA_PARAMETER = 0.53;
const float STAR_NEST_STEP_SIZE = 0.1;
const float STAR_NEST_REFERENCE_STEPS = 20.0;
const float STAR_NEST_ZOOM = 0.8;
const float STAR_NEST_TILE = 0.85;
const float STAR_NEST_SPEED = 0.01;
const float STAR_NEST_BRIGHTNESS = 0.0015;
const float STAR_NEST_DARK_MATTER = 0.3;
const float STAR_NEST_DISTANCE_FADING = 0.73;
const float STAR_NEST_SATURATION = 0.85;
const float STAR_NEST_MIN_RADIUS_SQUARED = 0.000001;
const mat2 STAR_NEST_ROTATION_XZ = mat2(cos(0.5), sin(0.5), -sin(0.5), cos(0.5));
const mat2 STAR_NEST_ROTATION_XY = mat2(cos(0.8), sin(0.8), -sin(0.8), cos(0.8));

vec3 starNest(vec2 coordinates, float aspectRatio, float animationTime, int quality) {
    vec2 screenPosition = vec2(coordinates.x, 1.0 - coordinates.y) - 0.5;
    screenPosition.y *= aspectRatio;
    vec3 direction = vec3(screenPosition * STAR_NEST_ZOOM, 1.0);
    float time = animationTime * STAR_NEST_SPEED + 0.25;
    direction.xz *= STAR_NEST_ROTATION_XZ;
    direction.xy *= STAR_NEST_ROTATION_XY;
    vec3 origin = vec3(1.0, 0.5, 0.5) + vec3(time * 2.0, time, -2.0);
    origin.xz *= STAR_NEST_ROTATION_XZ;
    origin.xy *= STAR_NEST_ROTATION_XY;

    int iterations = clamp(quality & 31, 8, 24);
    int volumeSteps = clamp(quality >> STAR_NEST_VOLUME_STEP_SHIFT, 8, 32);
    float stepRatio = STAR_NEST_REFERENCE_STEPS / float(volumeSteps);
    float stepLength = STAR_NEST_STEP_SIZE * stepRatio;
    float distanceFade = pow(STAR_NEST_DISTANCE_FADING, stepRatio);
    float sampleDistance = 0.1;
    float fade = 1.0;
    vec3 radiance = vec3(0.0);
    for (int volumeStep = 0; volumeStep < volumeSteps; volumeStep++) {
        vec3 position = origin + sampleDistance * direction * 0.5;
        position = abs(vec3(STAR_NEST_TILE) - mod(position, vec3(STAR_NEST_TILE * 2.0)));
        float previousLength = 0.0;
        float activity = 0.0;
        for (int iteration = 0; iteration < iterations; iteration++) {
            position = abs(position) / max(dot(position, position), STAR_NEST_MIN_RADIUS_SQUARED) - STAR_NEST_FORMULA_PARAMETER;
            float currentLength = length(position);
            activity += abs(currentLength - previousLength);
            previousLength = currentLength;
        }
        float darkMatter = max(0.0, STAR_NEST_DARK_MATTER - activity * activity * 0.001);
        activity *= activity * activity;
        if (float(volumeStep) * stepRatio > 6.0) {
            fade *= 1.0 - darkMatter;
        }
        float distanceSquared = sampleDistance * sampleDistance;
        radiance += fade * stepRatio;
        radiance += vec3(sampleDistance, distanceSquared, distanceSquared * distanceSquared)
                * activity * STAR_NEST_BRIGHTNESS * fade * stepRatio;
        fade *= distanceFade;
        sampleDistance += stepLength;
    }
    radiance = mix(vec3(length(radiance)), radiance, STAR_NEST_SATURATION);
    return clamp(radiance * 0.01, 0.0, 1.0);
}

#endif
