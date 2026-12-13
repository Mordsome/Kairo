#version 330
#extension GL_ARB_separate_shader_objects : require

// Portal glow on End portals: passes on where on the face a point is, the way you look at it and which way it faces.

#include <minecraft:fog.glsl>
#include <minecraft:dynamictransforms.glsl>
#include <minecraft:projection.glsl>

layout(location = 0) in vec3 Position;
layout(location = 1) in vec2 UV0;
layout(location = 2) in vec4 Color;

layout(location = 0) out vec2 place;
layout(location = 1) out vec4 vertexColor;
layout(location = 2) out vec3 fromEye;
layout(location = 3) out float sphericalVertexDistance;
layout(location = 4) out float cylindricalVertexDistance;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    place = UV0;
    vertexColor = Color;
    fromEye = Position;
    sphericalVertexDistance = fog_spherical_distance(Position);
    cylindricalVertexDistance = fog_cylindrical_distance(Position);
}
