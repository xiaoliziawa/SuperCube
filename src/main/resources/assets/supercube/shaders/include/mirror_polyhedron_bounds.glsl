#ifndef SUPERCUBE_MIRROR_POLYHEDRON_BOUNDS_GLSL
#define SUPERCUBE_MIRROR_POLYHEDRON_BOUNDS_GLSL

const float MIRROR_PI = 3.141592654;
const float MIRROR_ROTATION_SPEED = 0.25;
const float MIRROR_POLY_U = 1.0;
const float MIRROR_POLY_V = 0.5;
const float MIRROR_POLY_W = 1.0;
const int MIRROR_POLY_TYPE = 3;
const float MIRROR_POLY_ZOOM = 2.0;
const float MIRROR_TOLERANCE = 0.0005;
const float MIRROR_NORMAL_OFFSET = 0.005;
const float MIRROR_CORNER_RADIUS = 0.0125;
const float MIRROR_EDGE_RADIUS = 0.002;
const float MIRROR_HALO_RADIUS = 0.075;

const float MIRROR_COS_PIN = cos(MIRROR_PI / float(MIRROR_POLY_TYPE));
const float MIRROR_SIN_PIN = sqrt(0.75 - MIRROR_COS_PIN * MIRROR_COS_PIN);
const vec3 MIRROR_FOLD_NORMAL = vec3(-0.5, -MIRROR_COS_PIN, MIRROR_SIN_PIN);
const vec3 MIRROR_PLANE_AB = vec3(0.0, 0.0, 1.0);
const vec3 MIRROR_VERTEX_BC = vec3(MIRROR_SIN_PIN, 0.0, 0.5);
const vec3 MIRROR_VERTEX_CA = vec3(0.0, MIRROR_SIN_PIN, MIRROR_COS_PIN);
const vec3 MIRROR_POLY_VERTEX = normalize(MIRROR_POLY_U * MIRROR_PLANE_AB
        + MIRROR_POLY_V * MIRROR_VERTEX_BC + MIRROR_POLY_W * MIRROR_VERTEX_CA);
const vec3 MIRROR_PLANE_BC = normalize(MIRROR_VERTEX_BC);
const vec3 MIRROR_PLANE_CA = normalize(MIRROR_VERTEX_CA);

mat3 mirrorRotation;

mat3 mirrorAlign(vec3 direction, vec3 reference) {
    vec3 crossAxis = cross(reference, direction);
    float cosine = dot(reference, direction);
    if (cosine < -0.9999) {
        vec3 axis = normalize(cross(reference, abs(reference.x) < 0.9
                ? vec3(1.0, 0.0, 0.0) : vec3(0.0, 1.0, 0.0)));
        return 2.0 * outerProduct(axis, axis) - mat3(1.0);
    }
    float factor = 1.0 / (1.0 + cosine);
    return mat3(crossAxis.x * crossAxis.x * factor + cosine,
                crossAxis.y * crossAxis.x * factor - crossAxis.z,
                crossAxis.z * crossAxis.x * factor + crossAxis.y,
                crossAxis.x * crossAxis.y * factor + crossAxis.z,
                crossAxis.y * crossAxis.y * factor + cosine,
                crossAxis.z * crossAxis.y * factor - crossAxis.x,
                crossAxis.x * crossAxis.z * factor - crossAxis.y,
                crossAxis.y * crossAxis.z * factor + crossAxis.x,
                crossAxis.z * crossAxis.z * factor + cosine);
}

mat3 mirrorRotationAt(float time) {
    float angle = time * MIRROR_ROTATION_SPEED;
    vec3 direction = vec3(1.0, sin(vec2(sqrt(0.5), 1.0) * angle));
    vec3 reference = vec3(cos(vec2(sqrt(0.5), 1.0) * 0.913 * angle), 1.0);
    return mirrorAlign(normalize(direction), normalize(reference));
}

vec3 mirrorShape(vec3 position) {
    vec3 folded = position * mirrorRotation / MIRROR_POLY_ZOOM;
    for (int fold = 0; fold < MIRROR_POLY_TYPE; fold++) {
        folded.xy = abs(folded.xy);
        folded -= 2.0 * min(0.0, dot(folded, MIRROR_FOLD_NORMAL)) * MIRROR_FOLD_NORMAL;
    }
    folded -= MIRROR_POLY_VERTEX;
    float planeDistance = max(dot(folded, MIRROR_PLANE_AB),
            max(dot(folded, MIRROR_PLANE_BC), dot(folded, MIRROR_PLANE_CA)));
    vec3 edgeAB = vec3(max(folded.x, 0.0), folded.yz);
    vec3 edgeCA = vec3(folded.x, max(folded.y, 0.0), folded.z);
    vec3 edgeBC = folded - min(0.0, dot(folded, MIRROR_FOLD_NORMAL)) * MIRROR_FOLD_NORMAL;
    float edgeDistance = sqrt(min(dot(edgeAB, edgeAB),
            min(dot(edgeCA, edgeCA), dot(edgeBC, edgeBC)))) - MIRROR_EDGE_RADIUS;
    return vec3(planeDistance, edgeDistance, length(folded) - MIRROR_CORNER_RADIUS) * MIRROR_POLY_ZOOM;
}

float mirrorOuterDistance(vec3 position, bool inside) {
    vec3 distances = mirrorShape(position);
    return min(inside ? -distances.x : distances.x, min(distances.y, distances.z));
}

bool mirrorRayBounds(vec3 origin, vec3 direction, out vec2 rayRange) {
    float projection = dot(origin, direction);
    float discriminant = projection * projection - dot(origin, origin)
            + MIRROR_POLYHEDRON_SCENE_RADIUS * MIRROR_POLYHEDRON_SCENE_RADIUS;
    if (discriminant <= 0.0) {
        rayRange = vec2(0.0);
        return false;
    }
    float root = sqrt(discriminant);
    rayRange = vec2(max(-projection - root, 0.0), -projection + root);
    return rayRange.y > rayRange.x;
}

bool mirrorTraceOuter(vec3 origin, vec3 direction, vec2 rayRange, bool inside, int marchSteps,
                      out float surfaceDistance, out vec2 glowDistances, out float glowRayDistance, out int iterations) {
    surfaceDistance = rayRange.x;
    glowDistances = vec2(1000.0);
    glowRayDistance = rayRange.x;
    iterations = 0;
    for (; iterations < marchSteps; iterations++) {
        vec3 distances = mirrorShape(origin + direction * surfaceDistance);
        if (distances.y < glowDistances.x) {
            glowRayDistance = surfaceDistance;
        }
        glowDistances = min(glowDistances, distances.yz);
        float distanceToSurface = min(inside ? -distances.x : distances.x, min(distances.y, distances.z));
        if (distanceToSurface < MIRROR_TOLERANCE) {
            return true;
        }
        surfaceDistance += distanceToSurface;
        if (surfaceDistance > rayRange.y) {
            break;
        }
    }
    return false;
}

vec3 mirrorOuterNormal(vec3 position, bool inside) {
    vec2 offset = vec2(MIRROR_NORMAL_OFFSET, 0.0);
    return normalize(vec3(mirrorOuterDistance(position + offset.xyy, inside) - mirrorOuterDistance(position - offset.xyy, inside),
            mirrorOuterDistance(position + offset.yxy, inside) - mirrorOuterDistance(position - offset.yxy, inside),
            mirrorOuterDistance(position + offset.yyx, inside) - mirrorOuterDistance(position - offset.yyx, inside)));
}

float mirrorHaloOpacity(float edgeDistance) {
    return 1.0 - smoothstep(0.0, MIRROR_HALO_RADIUS, max(edgeDistance, 0.0));
}

#endif
