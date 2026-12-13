#version 330
#extension GL_ARB_separate_shader_objects : require

// Portal glow on End portals and gateways: a window onto layers of stars and slow clouds of light far below the
// surface, each further away than the last, so they slide past each other as you move.

#include <minecraft:fog.glsl>
#include <minecraft:globals.glsl>

layout(location = 0) in vec2 place;        // the point on the face, in blocks of the world
layout(location = 1) in vec4 vertexColor;  // r the axis the face points along (0 x, 0.5 y, 1 z), g speed, a strength
layout(location = 2) in vec3 fromEye;
layout(location = 3) in float sphericalVertexDistance;
layout(location = 4) in float cylindricalVertexDistance;

layout(location = 0) out vec4 fragColor;

float hash(vec2 p) {
    p = fract(p * vec2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1.0, 0.0)), f.x), mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), f.x), f.y);
}

float cloud(vec2 p) {
    return noise(p) * 0.55 + noise(p * 2.1 + 3.7) * 0.3 + noise(p * 4.3 - 8.1) * 0.15;
}

vec2 turn(vec2 v, float a) {
    return vec2(cos(a) * v.x - sin(a) * v.y, sin(a) * v.x + cos(a) * v.y);
}

// Stars in a grid of cells: a soft point in some of them, breathing slowly.
vec3 stars(vec2 p, float cells, float seed, float time) {
    vec2 g = p * cells;
    vec2 cell = floor(g);
    float pick = hash(cell + seed);
    if (pick < 0.55) {
        return vec3(0.0);
    }
    vec2 at = vec2(hash(cell + seed + 3.1), hash(cell + seed + 7.7)) * 0.6 + 0.2;
    float d = length(fract(g) - at);
    float size = mix(0.05, 0.13, hash(cell + seed + 1.9));
    float breathe = 0.7 + 0.3 * sin(time * (0.5 + pick) + pick * 40.0);
    float light = smoothstep(size, 0.0, d) + 0.35 * smoothstep(size * 3.2, 0.0, d);
    vec3 tint = mix(vec3(0.45, 1.0, 0.85), mix(vec3(0.75, 0.6, 1.0), vec3(1.0), step(0.85, pick)), step(0.72, pick));
    return tint * light * breathe;
}

void main() {
    float time = GameTime * 1200.0 * vertexColor.g;
    vec3 dir = normalize(fromEye);
    // The way into the surface, and along it.
    float into;
    vec2 along;
    if (vertexColor.r < 0.25) {
        into = abs(dir.x);
        along = dir.zy;
    } else if (vertexColor.r < 0.75) {
        into = abs(dir.y);
        along = dir.xz;
    } else {
        into = abs(dir.z);
        along = dir.xy;
    }
    vec2 slope = along / max(into, 0.16);
    float strength = vertexColor.a;

    vec3 color = vec3(0.004, 0.014, 0.028);
    // Clouds of light, deep down and drifting.
    vec2 deep = turn((place + slope * 7.0) * 0.16, 0.5) + vec2(time * 0.012, -time * 0.008);
    float mist = cloud(deep * 2.0 + cloud(deep * 3.0 + time * 0.02) * 1.3);
    float other = cloud(deep * 1.6 + 11.0 - time * 0.015);
    color += vec3(0.05, 0.55, 0.50) * pow(mist, 2.6) * 1.5 * strength;
    color += vec3(0.36, 0.14, 0.75) * pow(other, 2.8) * 1.5 * strength;

    // Six layers of stars, the far ones smaller and dimmer.
    for (int i = 0; i < 6; i++) {
        float far = 0.6 + float(i) * float(i) * 0.55 + float(i) * 0.7;
        vec2 q = turn((place + slope * far) / (1.0 + far * 0.22), float(i) * 1.1);
        q += vec2(time * 0.01, time * 0.006) * (1.0 + float(i) * 0.2);
        color += stars(q, 2.6, float(i) * 17.0, time) * (1.15 - float(i) * 0.14) * mix(0.45, 1.1, strength);
    }
    color = color / (1.0 + max(color - 1.0, 0.0) * 0.6);
    fragColor = apply_fog(vec4(color, 1.0), sphericalVertexDistance, cylindricalVertexDistance, FogEnvironmentalStart, FogEnvironmentalEnd,
        FogRenderDistanceStart, FogRenderDistanceEnd, FogColor);
}
