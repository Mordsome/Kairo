#version 330
#extension GL_ARB_separate_shader_objects : require

// Portal glow on a Nether portal: a slow vortex in the portal's own purple, turning round its middle.

#include <minecraft:fog.glsl>
#include <minecraft:globals.glsl>
#include <minecraft:oit.glsl>

layout(location = 0) in vec2 place;        // blocks from the portal's middle
layout(location = 1) in vec4 vertexColor;  // rg half size / 16, b speed, a strength
layout(location = 2) in float sphericalVertexDistance;
layout(location = 3) in float cylindricalVertexDistance;

#ifndef OIT_ALPHA_ONLY
layout(location = 0) out vec4 fragColor;
#endif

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

vec2 turn(vec2 v, float a) {
    return vec2(cos(a) * v.x - sin(a) * v.y, sin(a) * v.x + cos(a) * v.y);
}

void main() {
    vec2 halfSize = vertexColor.rg * 16.0;
    float time = GameTime * 1200.0 * vertexColor.b;
    // Round in the middle, filling the frame's shape towards the edges.
    vec2 p = place / halfSize;
    float r = mix(length(p), max(abs(p.x), abs(p.y)), 0.35);
    vec2 q = place / min(halfSize.x, halfSize.y);
    float a = atan(q.y, q.x);
    float lr = log(max(length(q), 0.02));
    // Three arms winding in, broken up by noise that is pulled along with them.
    float arms = pow(0.5 + 0.5 * cos((a + lr * 2.2 + time * 0.4) * 3.0), 1.5);
    vec2 drag = turn(q, lr * 1.3 + time * 0.3);
    float grain = noise(drag * 3.1 + 7.0) * 0.6 + noise(drag * 7.3 - 3.0) * 0.4;
    float swirl = clamp(arms * (0.55 + 0.9 * grain), 0.0, 1.0);
    float heart = exp(-r * r * 9.0);

    vec3 deep = vec3(0.07, 0.01, 0.17);
    vec3 violet = vec3(0.50, 0.13, 0.95);
    vec3 pale = vec3(0.92, 0.66, 1.0);
    vec3 color = mix(deep, violet, smoothstep(0.08, 0.6, swirl));
    color = mix(color, pale, smoothstep(0.5, 1.0, swirl) * 0.85);
    color *= 1.0 - heart * 0.75;                       // the dark middle everything winds into
    color += violet * exp(-pow((r - 0.22) * 9.0, 2.0)) * 0.35;
    float rim = smoothstep(0.72, 1.0, max(abs(p.x), abs(p.y)));
    color += violet * rim * 0.4;                       // light gathering along the frame

    float alpha = min(1.0, (0.9 + 0.1 * max(swirl, heart)) * vertexColor.a * 1.15);
    float fog = 1.0 - total_fog_value(sphericalVertexDistance, cylindricalVertexDistance, FogEnvironmentalStart, FogEnvironmentalEnd,
        FogRenderDistanceStart, FogRenderDistanceEnd);
#if defined(OIT_ALPHA_ONLY)
    executeAlphaOnlyPhase(gl_FragCoord.z, alpha * fog); // Improved Transparency draws in stages
#elif defined(OIT_ACCUMULATE)
    fragColor = sampleColorForAccumulation(vec4(min(color, 1.0), alpha * fog));
#else
    fragColor = vec4(color * alpha, alpha) * fog;
#endif
}
