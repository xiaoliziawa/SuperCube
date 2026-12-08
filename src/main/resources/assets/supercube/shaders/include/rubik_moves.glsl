const float RUBIK_PI = 3.14159265359;
const float RUBIK_SLICE_BOUNDARY = 0.6;
const float RUBIK_PITCH = -0.955316618;
const float RUBIK_YAW = 0.785398163;
const mat3 RUBIK_TO_WORLD = mat3(vec3(cos(RUBIK_YAW), -sin(RUBIK_YAW) * sin(RUBIK_PITCH), sin(RUBIK_YAW) * cos(RUBIK_PITCH)),
        vec3(0.0, cos(RUBIK_PITCH), sin(RUBIK_PITCH)), vec3(-sin(RUBIK_YAW), -cos(RUBIK_YAW) * sin(RUBIK_PITCH), cos(RUBIK_YAW) * cos(RUBIK_PITCH)));

int rubikMove(int turn) {
    return min(turn, 15 - turn) % 6;
}

int rubikAxis(int move) {
    return (move + 1) % 3;
}

vec3 rubikTurn(vec3 point, int axis, vec2 rotation) {
    mat2 turn = mat2(rotation.x, rotation.y, -rotation.y, rotation.x);
    if (axis == 0) point.yz *= turn;
    else if (axis == 1) point.xz *= turn;
    else point.xy *= turn;
    return point;
}
