#version 330
#extension GL_ARB_separate_shader_objects : require

// Kairo Void's cloud styles: light along the edges and undersides, or bright outlines, in your colour.

#include <minecraft:fog.glsl>
#include <minecraft:oit.glsl>

layout(std140) uniform CloudInfo {
    vec4 CloudColor;
    vec3 CloudOffset;
    vec3 CellSize;
};

layout(std140) uniform KairoClouds {
    vec4 Glow;
    vec4 Style;
    vec4 Origin;
};

layout(location = 0) in float vertexDistance;
layout(location = 1) in vec4 vertexColor;
layout(location = 2) in vec3 inCell;
layout(location = 3) flat in int direction;
layout(location = 4) flat in vec4 sides;
layout(location = 5) flat in vec4 corners;
layout(location = 6) in vec2 cellPos;

layout(location = 0) out vec4 fragColor;

const float FAR = 1000.0;

vec3 hue(float h) {
    return clamp(abs(mod(h * 6.0 + vec3(0.0, 4.0, 2.0), 6.0) - 3.0) - 1.0, 0.0, 1.0);
}

// Distance (blocks) from here to the nearest edge of the cloud's outline.
float outline() {
    vec3 far = CellSize - inCell; // to the east, top and south sides
    float d = FAR;
    if (direction <= 1) {
        d = min(d, sides.x > 0.5 ? inCell.z : FAR);
        d = min(d, sides.y > 0.5 ? far.z : FAR);
        d = min(d, sides.z > 0.5 ? inCell.x : FAR);
        d = min(d, sides.w > 0.5 ? far.x : FAR);
        // Inner corners, so the light turns them without a gap.
        d = min(d, corners.x > 0.5 ? length(inCell.xz) : FAR);
        d = min(d, corners.y > 0.5 ? length(vec2(far.x, inCell.z)) : FAR);
        d = min(d, corners.z > 0.5 ? length(vec2(inCell.x, far.z)) : FAR);
        d = min(d, corners.w > 0.5 ? length(far.xz) : FAR);
        return d;
    }
    // A wall: its top and bottom, and its ends where the cloud turns a corner (either way).
    d = min(inCell.y, far.y);
    bool north = direction == 2;
    if (north || direction == 3) {
        bool west = sides.z > 0.5 || (north ? corners.x : corners.z) < 0.5;
        bool east = sides.w > 0.5 || (north ? corners.y : corners.w) < 0.5;
        d = min(d, west ? inCell.x : FAR);
        d = min(d, east ? far.x : FAR);
    } else {
        bool isWest = direction == 4;
        bool toNorth = sides.x > 0.5 || (isWest ? corners.x : corners.y) < 0.5;
        bool toSouth = sides.y > 0.5 || (isWest ? corners.z : corners.w) < 0.5;
        d = min(d, toNorth ? inCell.z : FAR);
        d = min(d, toSouth ? far.z : FAR);
    }
    return d;
}

void main() {
    vec3 light = Glow.rgb;
    int mode = int(Style.y + 0.5);
    float across = (cellPos.x + cellPos.y) * 0.035;
    if (mode == 1) {
        light = mix(hue(fract(across + Style.z * 0.02)), vec3(1.0), 0.2);
    } else if (mode == 2) {
        light = mix(light, vec3(1.0), 0.5 + 0.5 * sin(across * 9.0 + Style.z * 0.5));
    }
    float bright = Glow.w;
    float d = outline();
    vec4 color = vertexColor;
    if (Style.x > 0.5) {
        // Neon: a solid line that never gets thinner than a pixel, with a soft spread of light either side.
        float pixel = max(fwidth(inCell.x) + fwidth(inCell.y) + fwidth(inCell.z), 0.0001);
        float w = max(0.22, pixel * 0.9);
        float line = 1.0 - smoothstep(w, w + pixel * 1.2, d);
        float spread = exp(-d * 0.85);
        // By day the line takes its colour pure and the cloud tints towards it; at night it can run whiter and glow.
        float day = smoothstep(0.25, 0.8, max(max(color.r, color.g), color.b));
        vec3 pure = light * light / max(max(light.r, light.g), max(light.b, 0.001));
        color.rgb = mix(color.rgb, color.rgb * 0.55 + light * 0.12, 0.55 * (1.0 - day));
        color.rgb = mix(color.rgb, mix(light, pure, day), clamp(spread * mix(0.3, 0.75, day) * bright, 0.0, 1.0));
        color.rgb += light * spread * 0.3 * bright * (1.0 - day);
        color.rgb = mix(color.rgb, mix(mix(light, vec3(1.0), 0.3), pure * 0.95, day) * min(bright, 1.2), line);
        color.a = mix(color.a, 1.0, max(line, spread * 0.4));
    } else {
        // Soft glow: light gathers along the edges and pools underneath.
        float edge = exp(-d * 0.3);
        float under = direction == 0 ? 0.55 : direction == 1 ? 0.0 : 0.6 * pow(1.0 - inCell.y / max(CellSize.y, 0.001), 1.5);
        float k = clamp((edge * 0.75 + under) * bright, 0.0, 1.0);
        vec3 lit = light * (0.35 + 0.65 * max(max(color.r, color.g), color.b)) + light * 0.15;
        color.rgb = mix(color.rgb, lit, k * 0.85);
    }
    color.a *= 1.0 - linear_fog_value(vertexDistance, 0, FogCloudsEnd);
    color.rgb = clamp(color.rgb, 0.0, 1.0);
    #ifdef OIT_ACCUMULATE
    color = sampleColorForAccumulation(color);
    #endif
    fragColor = color;
}
