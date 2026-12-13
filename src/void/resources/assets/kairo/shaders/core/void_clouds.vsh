#version 330
#extension GL_ARB_separate_shader_objects : require

// Kairo Void's cloud styles. Reads the cloud faces Minecraft (or Sodium) built and places them exactly where
// Minecraft does, and works out which sides of each cell have no cloud next to them (where the outline runs).

#include <minecraft:fog.glsl>
#include <minecraft:dynamictransforms.glsl>
#include <minecraft:projection.glsl>

layout(std140) uniform CloudInfo {
    vec4 CloudColor;
    vec3 CloudOffset;
    vec3 CellSize;
};

layout(std140) uniform KairoClouds {
    vec4 Glow;   // rgb colour, w brightness
    vec4 Style;  // x 1 neon / 0 soft glow, y colour choice, z time (s)
    vec4 Origin; // xy the camera's cell, zw the map's size
};

uniform isamplerBuffer CloudFaces;
uniform sampler2D CloudMap;

layout(location = 0) out float vertexDistance;
layout(location = 1) out vec4 vertexColor;
layout(location = 2) out vec3 inCell;          // 0..CellSize inside this cell
layout(location = 3) flat out int direction;   // 0 down, 1 up, 2 north, 3 south, 4 west, 5 east
layout(location = 4) flat out vec4 sides;      // 1 where the north, south, west, east neighbour is empty
layout(location = 5) flat out vec4 corners;    // 1 where the nw, ne, sw, se neighbour is empty
layout(location = 6) out vec2 cellPos;         // position in cells, for the rainbow

// The corners of each face, as x + 2y + 4z, in the order the faces are drawn.
const int CORNERS[24] = int[](
    1, 5, 4, 0,  2, 6, 7, 3,  0, 2, 3, 1,  5, 7, 6, 4,  4, 6, 2, 0,  1, 3, 7, 5
);
const float SHADE[6] = float[](0.7, 1.0, 0.8, 0.8, 0.9, 0.9);

float emptyAt(ivec2 cell) {
    ivec2 c = ivec2(mod(vec2(cell), Origin.zw));
    return texelFetch(CloudMap, c, 0).r > 0.5 ? 0.0 : 1.0;
}

void main() {
    int face = (gl_VertexIndex / 4) * 3;
    int corner = gl_VertexIndex % 4;
    int flags = texelFetch(CloudFaces, face + 2).r;
    ivec2 cell = ivec2((texelFetch(CloudFaces, face).r << 1) | ((flags >> 7) & 1), (texelFetch(CloudFaces, face + 1).r << 1) | ((flags >> 6) & 1));
    direction = flags & 7;
    bool inside = ((flags >> 4) & 1) == 1;
    int bits = CORNERS[direction * 4 + (inside ? 3 - corner : corner)];
    vec3 at = vec3(float(bits & 1), float((bits >> 1) & 1), float((bits >> 2) & 1));
    vec3 pos = (at * CellSize) + (vec3(cell.x, 0, cell.y) * CellSize) + CloudOffset;
    gl_Position = ProjMat * ModelViewMat * vec4(pos, 1.0);

    vertexDistance = fog_spherical_distance(pos);
    bool top = ((flags >> 5) & 1) == 1;
    vertexColor = vec4(vec3(top ? 1.0 : SHADE[direction]), 1.0) * CloudColor;
    inCell = at * CellSize;
    ivec2 map = cell + ivec2(Origin.xy);
    cellPos = vec2(map) + at.xz;
    sides = vec4(emptyAt(map + ivec2(0, -1)), emptyAt(map + ivec2(0, 1)), emptyAt(map + ivec2(-1, 0)), emptyAt(map + ivec2(1, 0)));
    corners = vec4(emptyAt(map + ivec2(-1, -1)), emptyAt(map + ivec2(1, -1)), emptyAt(map + ivec2(-1, 1)), emptyAt(map + ivec2(1, 1)));
}
