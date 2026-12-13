#version 330
#extension GL_ARB_separate_shader_objects : require

// Death: the screen as a grid of uneven shards (two triangles per cell, no vertex buffer). Each one hangs for a
// moment, then turns and falls away, the ones nearest the middle first.

layout(std140) uniform ShatterConfig {
    vec4 Info;  // x age (s), y aspect, z when it breaks, w how long the shards fall
    vec4 Light; // rgb colour of the light in the cracks, w 1: a plain fade instead (no shards)
};

const ivec2 GRID = ivec2(13, 8);

layout(location = 0) out vec2 texCoord;
layout(location = 1) out vec3 edge;        // distance to each side of the shard
layout(location = 2) flat out float fall;  // 0 hanging .. 1 gone
layout(location = 3) flat out float tint;

float hash(vec2 p) {
    p = fract(p * vec2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

vec2 corner(ivec2 c) {
    vec2 at = vec2(c) / vec2(GRID);
    if (c.x > 0 && c.y > 0 && c.x < GRID.x && c.y < GRID.y) {
        at += (vec2(hash(vec2(c) + 0.5), hash(vec2(c) + 7.5)) - 0.5) * 0.95 / vec2(GRID);
    }
    return at;
}

void main() {
    int tri = gl_VertexIndex / 3;
    int cell = tri / 2;
    ivec2 c = ivec2(cell % GRID.x, cell / GRID.x);
    bool flip = hash(vec2(c) + 3.1) > 0.5;
    ivec2 a0 = flip ? ivec2(0, 0) : ivec2(1, 0);
    ivec2 a1 = flip ? ivec2(1, 1) : ivec2(0, 1);
    ivec2 a2 = tri % 2 == 0 ? (flip ? ivec2(1, 0) : ivec2(0, 0)) : (flip ? ivec2(0, 1) : ivec2(1, 1));
    vec2 p0 = corner(c + a0);
    vec2 p1 = corner(c + a1);
    vec2 p2 = corner(c + a2);
    int k = gl_VertexIndex % 3;
    vec2 uv = k == 0 ? p0 : k == 1 ? p1 : p2;
    edge = vec3(k == 0, k == 1, k == 2);
    texCoord = uv;

    vec2 middle = (p0 + p1 + p2) / 3.0;
    vec2 from = (middle - 0.5) * vec2(Info.y, 1.0);
    float seed = hash(vec2(float(tri), 1.7));
    float start = Info.z + length(from) * 0.22 + seed * 0.12;
    float t = Light.w > 0.5 ? 0.0 : max(0.0, Info.x - start);
    fall = clamp(t / Info.w, 0.0, 1.0);
    tint = seed;

    // Turn about its own middle (a tumble seen flat: one way narrows), drift outwards and drop.
    vec2 v = (uv - middle) * vec2(Info.y, 1.0);
    float spin = (seed - 0.5) * 7.0 * t;
    float tumble = cos((2.0 + 5.0 * hash(vec2(float(tri), 9.2))) * t);
    v = vec2(cos(spin) * v.x - sin(spin) * v.y, sin(spin) * v.x + cos(spin) * v.y);
    v.x *= tumble;
    v *= 1.0 - 0.35 * fall;
    vec2 at = from + v + normalize(from + vec2(0.0001)) * t * (0.12 + 0.25 * seed) + vec2(0.0, 0.10 * t - 1.5 * t * t);
    gl_Position = vec4(at / vec2(Info.y, 1.0) * 2.0, 0.0, 1.0);
}
