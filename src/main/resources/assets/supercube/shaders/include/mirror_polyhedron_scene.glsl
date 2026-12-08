#ifndef SUPERCUBE_MIRROR_POLYHEDRON_SCENE_GLSL
#define SUPERCUBE_MIRROR_POLYHEDRON_SCENE_GLSL

const float MIRROR_INNER_SPHERE = 1.0;
const float MIRROR_REFRACTION_INDEX = 0.9;
const float MIRROR_INNER_EDGE_THICKNESS = 0.005;
const vec3 MIRROR_LIGHT_DIRECTION = normalize(vec3(0.0, -1.0, 5.0));
const vec4 MIRROR_HSV_K = vec4(1.0, 2.0 / 3.0, 1.0 / 3.0, 3.0);

#define MIRROR_HSV2RGB(color) ((color).z * mix(MIRROR_HSV_K.xxx, clamp(abs(fract((color).xxx + MIRROR_HSV_K.xyz) * 6.0 - MIRROR_HSV_K.www) - MIRROR_HSV_K.xxx, 0.0, 1.0), (color).y))
const vec3 MIRROR_LIGHT_COLOR = MIRROR_HSV2RGB(vec3(0.06, 0.9, 0.01));
const vec3 MIRROR_BOTTOM_COLOR = MIRROR_HSV2RGB(vec3(0.66, 0.8, 0.5));
const vec3 MIRROR_TOP_COLOR = MIRROR_HSV2RGB(vec3(0.6, 0.9, 1.0));
const vec3 MIRROR_OUTER_GLOW_COLOR = MIRROR_HSV2RGB(vec3(0.05, 0.7, 0.001));
const vec3 MIRROR_INNER_GLOW_COLOR = MIRROR_HSV2RGB(vec3(0.95, 0.7, 0.001));
const vec3 MIRROR_ABSORPTION_COLOR = -MIRROR_HSV2RGB(vec3(0.65, 0.7, 2.0));
#undef MIRROR_HSV2RGB

vec3 mirrorToneMap(vec3 color) {
    vec3 scaled = max(color, vec3(0.0)) * 0.6;
    return sqrt(clamp((scaled * (2.51 * scaled + 0.03))
            / (scaled * (2.43 * scaled + 0.59) + 0.14), 0.0, 1.0));
}

vec3 mirrorEdgeGlow(float edgeDistance, float fresnel) {
    return MIRROR_OUTER_GLOW_COLOR * (1.0 + fresnel) / max(edgeDistance, 0.0003);
}

#ifndef MIRROR_POLYHEDRON_GLOW_PASS
float mirrorLightBox(vec2 position) {
    vec2 delta = abs(position) - vec2(5.0, 9.0);
    return length(max(delta, 0.0)) + min(max(delta.x, delta.y), 0.0) - 3.0;
}

vec3 mirrorEnvironment(vec3 shellOrigin, vec3 shellDirection) {
    vec3 origin = shellToWorld * shellOrigin;
    vec3 direction = shellToWorld * shellDirection;
    vec3 color = vec3(0.0);
    float planeDistance = (6.0 - origin.y) / max(abs(direction.y), 0.00001);
    vec2 planePosition = (origin + planeDistance * direction).xz;
    if (direction.y < 0.0) {
        color += MIRROR_BOTTOM_COLOR * exp(-0.5 * length(planePosition));
    } else if (direction.y > 0.0) {
        float boxDistance = mirrorLightBox(planePosition);
        color += MIRROR_TOP_COLOR * direction.y * direction.y * (1.0 - smoothstep(0.0, 0.25, boxDistance));
        color += 0.2 * MIRROR_TOP_COLOR * exp(-0.5 * max(boxDistance, 0.0));
        color += 0.05 * sqrt(MIRROR_TOP_COLOR) * max(-boxDistance, 0.0);
    }
    return color + MIRROR_LIGHT_COLOR / (1.001 - dot(MIRROR_LIGHT_DIRECTION, direction));
}

vec3 mirrorInnerDistances(vec3 position) {
    vec3 folded = mirrorFoldedPosition(position);
    return vec3(-mirrorFurthestPlane(mirrorPlanes(folded)) * MIRROR_POLY_ZOOM,
            mirrorEdgeDistance(folded) * MIRROR_POLY_ZOOM - MIRROR_INNER_EDGE_THICKNESS, length(position) - MIRROR_INNER_SPHERE);
}

float mirrorInnerDistance(vec3 position) {
    vec3 distances = mirrorInnerDistances(position);
    return min(distances.x, min(distances.y, distances.z));
}

float mirrorTraceInner(vec3 origin, vec3 direction, float initialDistance, int marchSteps, out vec2 glowDistances) {
    float rayDistance = max(initialDistance, 2.0 * MIRROR_TOLERANCE);
    float closestDistance = 1e10;
    float closestRayDistance = rayDistance;
    glowDistances = vec2(1000.0);
    for (int iteration = 0; iteration < marchSteps; iteration++) {
        vec3 distances = mirrorInnerDistances(origin + direction * rayDistance);
        glowDistances = min(glowDistances, distances.yz);
        float distanceToSurface = min(distances.x, min(distances.y, distances.z));
        if (distanceToSurface < closestDistance) {
            closestDistance = distanceToSurface;
            closestRayDistance = rayDistance;
        }
        if (distanceToSurface < MIRROR_TOLERANCE) {
            return rayDistance;
        }
        rayDistance += distanceToSurface;
    }
    return closestRayDistance;
}

vec3 mirrorSurfaceNormal(vec3 position, bool inner, bool inward) {
    vec3 folded = position / MIRROR_POLY_ZOOM;
    int reflections = 0;
    float foldClearance = 1000.0;
    for (int fold = 0; fold < MIRROR_POLY_TYPE; fold++) {
        int flips = int(folded.x < 0.0) | (int(folded.y < 0.0) << 1);
        folded.xy = abs(folded.xy);
        float side = dot(folded, MIRROR_FOLD_NORMAL);
        foldClearance = min(foldClearance, min(abs(side), min(folded.x, folded.y)));
        folded -= 2.0 * min(0.0, side) * MIRROR_FOLD_NORMAL;
        reflections = (reflections << 3) | flips | (int(side < 0.0) << 2);
    }
    folded -= MIRROR_POLY_VERTEX;
    vec3 planes = mirrorPlanes(folded) * MIRROR_POLY_ZOOM;
    int face = planes.x > planes.y ? 0 : 1;
    if (planes.z > planes[face]) face = 2;
    float plane = inward ? -planes[face] : planes[face];
    float edge = mirrorEdgeDistance(folded) * MIRROR_POLY_ZOOM - (inner ? MIRROR_INNER_EDGE_THICKNESS : 0.0);
    float roundPart = inner ? length(position) - MIRROR_INNER_SPHERE : (length(folded) - MIRROR_CORNER_RADIUS) * MIRROR_POLY_ZOOM;
    const float margin = 2.0 * MIRROR_NORMAL_OFFSET;
    if (inner && roundPart + margin < min(plane, edge)) return normalize(position);
    float runnerUp = max(planes[(face + 1) % 3], planes[(face + 2) % 3]);
    if (foldClearance * MIRROR_POLY_ZOOM > MIRROR_NORMAL_OFFSET && planes[face] - runnerUp > margin && plane + margin < min(edge, roundPart)) {
        vec3 normal = face == 0 ? MIRROR_PLANE_AB : face == 1 ? MIRROR_PLANE_BC : MIRROR_PLANE_CA;
        for (int fold = 0; fold < MIRROR_POLY_TYPE; fold++) {
            if ((reflections & 4) != 0) normal = reflect(normal, MIRROR_FOLD_NORMAL);
            if ((reflections & 1) != 0) normal.x = -normal.x;
            if ((reflections & 2) != 0) normal.y = -normal.y;
            reflections >>= 3;
        }
        return inward ? -normal : normal;
    }
    mat3 worldToShell = transpose(shellToWorld);
    vec3 gradient;
    for (int axis = 0; axis < 3; axis++) {
        vec3 offset = worldToShell[axis] * MIRROR_NORMAL_OFFSET;
        gradient[axis] = inner ? mirrorInnerDistance(position + offset) - mirrorInnerDistance(position - offset)
                : mirrorOuterDistance(position + offset, inward) - mirrorOuterDistance(position - offset, inward);
    }
    return normalize(worldToShell * gradient);
}

vec3 mirrorRenderInner(vec3 origin, vec3 direction, float edgeDistance, int bounces, int marchSteps) {
    vec3 radiance = vec3(0.0);
    float reflectionWeight = 1.0;
    float totalDistance = 0.0;
    if (length(origin) < MIRROR_INNER_SPHERE) {
        float projection = dot(origin, direction);
        totalDistance = -projection + sqrt(max(projection * projection - dot(origin, origin)
                + MIRROR_INNER_SPHERE * MIRROR_INNER_SPHERE, 0.0));
        origin += direction * (totalDistance + 2.0 * MIRROR_TOLERANCE);
    }
    for (int bounce = 0; bounce < bounces; bounce++) {
        if (reflectionWeight < 0.1) {
            break;
        }
        vec2 glowDistances;
        float rayDistance = mirrorTraceInner(origin, direction, min(edgeDistance + 0.05, 0.3), marchSteps, glowDistances);
        totalDistance += rayDistance;
        vec3 position = origin + direction * rayDistance;
        vec3 normal = mirrorSurfaceNormal(position, true, true);
        float fresnel = clamp(1.0 + dot(normal, direction), 0.0, 1.0);
        vec3 attenuation = reflectionWeight * exp(0.2 * MIRROR_ABSORPTION_COLOR * totalDistance);
        radiance += MIRROR_INNER_GLOW_COLOR * attenuation * ((1.0 + totalDistance * totalDistance * 0.04)
                * 6.0 / max(glowDistances.x, 0.0005 + totalDistance * totalDistance * 0.0002 / reflectionWeight));
        if (glowDistances.y <= MIRROR_TOLERANCE) {
            reflectionWeight *= 1.0 - 0.9 * fresnel;
        } else {
            vec3 refracted = refract(direction, normal, 1.0 / MIRROR_REFRACTION_INDEX);
            if (dot(refracted, refracted) > 0.00001) {
                radiance += 0.2 * attenuation * mirrorEnvironment(position, refracted);
            }
            reflectionWeight *= 0.8;
        }
        origin = position;
        direction = reflect(direction, normal);
        edgeDistance = glowDistances.x;
    }
    return radiance;
}

vec3 mirrorRenderSurface(vec3 origin, vec3 direction, float surfaceDistance, vec2 glowDistances,
                        bool inside, int iterations, int outerSteps, int bounces, int innerSteps) {
    vec3 position = origin + direction * surfaceDistance;
    vec3 normal = mirrorSurfaceNormal(position, false, inside);
    float fresnel = clamp(1.0 + dot(direction, normal), 0.0, 1.0);
    fresnel *= fresnel;
    float confidence = mix(0.5, 1.0, 1.0 - smoothstep(0.9, 1.0, float(iterations) / float(outerSteps)));
    vec3 radiance;
    if (inside) {
        radiance = mirrorRenderInner(origin, direction, glowDistances.x, bounces, innerSteps);
    } else {
        radiance = mirrorEnvironment(position, reflect(direction, normal)) * (0.5 + 0.5 * fresnel) * confidence;
        vec3 refracted = refract(direction, normal, MIRROR_REFRACTION_INDEX);
        if (glowDistances.x > MIRROR_TOLERANCE && glowDistances.y > MIRROR_TOLERANCE
                && dot(refracted, refracted) > 0.00001) {
            radiance += mirrorRenderInner(position, refracted, glowDistances.x, bounces, innerSteps)
                    * (1.0 - 0.75 * fresnel) * confidence;
        }
    }
    return radiance + mirrorEdgeGlow(glowDistances.x, fresnel);
}

vec2 mirrorSampleOffset(int sampleIndex, int sampleCount) {
    if (sampleCount == 2) {
        return sampleIndex == 0 ? vec2(-0.25) : vec2(0.25);
    }
    if (sampleCount == 3) {
        return sampleIndex == 0 ? vec2(-0.3, -0.2)
                : sampleIndex == 1 ? vec2(0.3, -0.2) : vec2(0.0, 0.4);
    }
    const vec2 offsets[4] = vec2[4](vec2(-0.375, -0.125), vec2(0.125, -0.375),
            vec2(-0.125, 0.375), vec2(0.375, 0.125));
    return vec2(offsets[sampleIndex]);
}

#endif
#endif
