#ifndef SUPERCUBE_ASCENT_SCENE_GLSL
#define SUPERCUBE_ASCENT_SCENE_GLSL

const vec3 ASCENT_TOP_COLOR = vec3(0.086, 0.306, 0.588);
const vec3 ASCENT_BOTTOM_COLOR = vec3(1.0, 0.682, 0.647);
const vec3 ASCENT_ISLAND_COLOR = vec3(0.914, 0.667, 0.529);

float ascentClouds(vec2 coordinates, float time, float layer) {
    vec2 position = coordinates * vec2(3.5, 7.0) + vec2(-time * 0.009 * layer, layer * 9.37);
    float density = texture(Sampler0, position).r * 0.65 + texture(Sampler0, position * 2.13).r * 0.25
            + texture(Sampler0, position * 4.17).r * 0.1;
    return smoothstep(0.52, 0.76, density) * (1.0 - smoothstep(0.72, 0.98, coordinates.y));
}

vec3 ascent(vec2 coordinates, float time) {
    vec3 color = mix(ASCENT_TOP_COLOR, ASCENT_BOTTOM_COLOR, pow(clamp(coordinates.y, 0.0, 1.0), 0.56));
    float rearClouds = ascentClouds(coordinates, time, 1.0);
    color = mix(color, mix(ASCENT_TOP_COLOR, ASCENT_BOTTOM_COLOR, 0.45), rearClouds * 0.75);
    for (int island = 0; island < 4; island++) {
        float seed = float(island);
        vec2 center = vec2(0.13 + seed * 0.29, 0.38 + sin(seed * 2.3) * 0.08);
        vec2 relative = coordinates - center;
        relative.x -= sin(time * 0.03 + seed) * 0.004;
        float noise = texture(Sampler0, coordinates * vec2(18.0, 11.0) + seed * 7.0).r;
        float horizontal = abs(relative.x) / (0.09 + seed * 0.006);
        float top = -0.012 + noise * 0.01;
        float bottom = 0.11 * max(0.0, 1.0 - horizontal) * (0.7 + noise * 0.3);
        float silhouette = (1.0 - smoothstep(0.88, 1.0, horizontal))
                * smoothstep(top - 0.002, top + 0.002, relative.y)
                * (1.0 - smoothstep(bottom - 0.002, bottom + 0.002, relative.y));
        vec3 rock = ASCENT_ISLAND_COLOR * mix(0.4, 0.72, noise);
        color = mix(color, rock, silhouette * 0.65);
    }
    float frontClouds = ascentClouds(coordinates + vec2(0.21, -0.045), time, 1.85);
    color = mix(color, mix(ASCENT_TOP_COLOR, ASCENT_BOTTOM_COLOR, 0.7) * 1.132, frontClouds * 0.65);
    vec2 mistCoordinates = coordinates;
    float offsetNoise = sqrt(texture(Sampler0, coordinates * 5.0 + vec2(0.15, time * 0.11)).r
            * texture(Sampler0, coordinates * 4.0 + time * vec2(0.03, 0.2)).r);
    mistCoordinates += vec2((texture(Sampler0, coordinates * 2.3 + offsetNoise * 0.15).r - 0.5) * 0.1);
    float mist = smoothstep(0.7, 1.0, mistCoordinates.y);
    return mix(color, vec3(1.0), mist);
}

#endif
