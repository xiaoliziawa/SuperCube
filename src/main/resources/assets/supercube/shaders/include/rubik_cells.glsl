const float CELL_PITCH = RUBIK_SLICE_BOUNDARY * 2.0;
const float CELL_CORE = 0.55;
const float CELL_BEVEL = 0.03;
const float CELL_EXTENT = CELL_CORE + CELL_BEVEL;
const float RAY_INFINITY = 1e20;
const float ROOT_TOLERANCE = 0.000002;

float rubikMin(vec3 values) {
    return min(values.x, min(values.y, values.z));
}

float rubikMax(vec3 values) {
    return max(values.x, max(values.y, values.z));
}

bool rubikBoxInterval(vec3 origin, vec3 direction, vec3 inverse, vec3 lower, vec3 upper, out vec2 interval) {
    vec3 first = (lower - origin) * inverse;
    vec3 last = (upper - origin) * inverse;
    bvec3 parallel = equal(direction, vec3(0.0));
    for (int axis = 0; axis < 3; axis++) {
        if (parallel[axis] && (origin[axis] < lower[axis] || origin[axis] > upper[axis])) return false;
    }
    interval = vec2(rubikMax(mix(min(first, last), vec3(-RAY_INFINITY), parallel)),
            rubikMin(mix(max(first, last), vec3(RAY_INFINITY), parallel)));
    return interval.y >= max(interval.x, 0.0);
}

bool rubikCellHit(vec3 origin, vec3 direction, vec3 inverse, float limit, out float distance) {
    vec2 interval;
    if (!rubikBoxInterval(origin, direction, inverse, vec3(-CELL_EXTENT), vec3(CELL_EXTENT), interval)) return false;
    float start = max(interval.x, 0.0);
    float end = min(interval.y, limit);
    if (start > end) return false;

    if (interval.x >= 0.0) {
        vec3 inset = abs(origin + start * direction) - CELL_CORE;
        if ((inset.x <= 0.0 && inset.y <= 0.0) || (inset.y <= 0.0 && inset.z <= 0.0) || (inset.z <= 0.0 && inset.x <= 0.0)) {
            distance = start;
            return true;
        }
    }

    vec3 lower = (-CELL_CORE - origin) * inverse;
    vec3 upper = (CELL_CORE - origin) * inverse;
    bvec3 parallel = equal(direction, vec3(0.0));
    vec3 coreEntry = mix(min(lower, upper), vec3(RAY_INFINITY), parallel);
    vec3 coreExit = mix(max(lower, upper), vec3(RAY_INFINITY), parallel);
    // Between crossings of the six core planes, squared distance to the core is one quadratic.
    for (int region = 0; region < 7 && start < end; region++) {
        vec3 next = mix(vec3(end), coreExit, greaterThan(coreExit, vec3(start)));
        next = mix(next, coreEntry, greaterThan(coreEntry, vec3(start)));
        float boundary = min(end, rubikMin(next));
        vec3 middle = origin + direction * ((start + boundary) * 0.5);
        vec3 mask = step(vec3(CELL_CORE), abs(middle));
        vec3 offset = (origin + direction * start - sign(middle) * CELL_CORE) * mask;
        vec3 velocity = direction * mask;
        float speedSquared = dot(velocity, velocity);
        float projection = dot(offset, velocity);
        float discriminant = projection * projection - speedSquared * (dot(offset, offset) - CELL_BEVEL * CELL_BEVEL);
        if (speedSquared > 0.0 && discriminant >= 0.0) {
            float root = sqrt(discriminant);
            float travel = (-projection - root) / speedSquared;
            if (travel < -ROOT_TOLERANCE) travel = (-projection + root) / speedSquared;
            if (travel >= -ROOT_TOLERANCE && travel <= boundary - start + ROOT_TOLERANCE) {
                distance = clamp(start + travel, start, boundary);
                return true;
            }
        }
        start = boundary;
    }
    return false;
}

bool rubikTraceGrid(vec3 origin, vec3 direction, ivec3 firstCell, ivec3 lastCell, inout float nearest,
        inout vec3 hitPoint, inout float facing) {
    bvec3 parallel = equal(direction, vec3(0.0));
    vec3 inverse = 1.0 / mix(direction, vec3(1.0), parallel);
    vec2 interval;
    if (!rubikBoxInterval(origin, direction, inverse, vec3(firstCell) * CELL_PITCH - CELL_EXTENT,
            vec3(lastCell) * CELL_PITCH + CELL_EXTENT, interval)) return false;
    float entry = max(interval.x - 0.0005, 0.0);
    float limit = min(interval.y, nearest) - entry;
    if (limit < 0.0) return false;
    vec3 gridOrigin = origin + direction * entry;
    ivec3 cell = clamp(ivec3(floor(gridOrigin / CELL_PITCH + 0.5)), firstCell, lastCell);
    ivec3 stride = ivec3(sign(direction));
    vec3 crossing = mix(((vec3(cell) + vec3(stride) * 0.5) * CELL_PITCH - gridOrigin) * inverse, vec3(RAY_INFINITY), parallel);
    for (int visit = 0; visit < 7; visit++) {
        vec3 center = vec3(cell) * CELL_PITCH;
        float travel;
        if (rubikCellHit(gridOrigin - center, direction, inverse, limit, travel)) {
            nearest = entry + travel;
            hitPoint = gridOrigin + direction * travel;
            vec3 offset = hitPoint - center;
            vec3 normal = normalize(offset - clamp(offset, vec3(-CELL_CORE), vec3(CELL_CORE)));
            facing = max(dot(normal, -direction), 0.0);
            return true;
        }
        int axis = crossing.x < crossing.y ? 0 : 1;
        if (crossing.z < crossing[axis]) axis = 2;
        if (crossing[axis] > limit) break;
        cell[axis] += stride[axis];
        if (cell[axis] < firstCell[axis] || cell[axis] > lastCell[axis]) break;
        crossing[axis] += abs(inverse[axis]) * CELL_PITCH;
    }
    return false;
}
