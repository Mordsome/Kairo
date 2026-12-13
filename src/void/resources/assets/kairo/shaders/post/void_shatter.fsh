#version 330
#extension GL_ARB_separate_shader_objects : require

// Death: one shard of the last picture, with light along its sides.

uniform sampler2D InSampler;

layout(std140) uniform ShatterConfig {
    vec4 Info;
    vec4 Light;
};

layout(location = 0) in vec2 texCoord;
layout(location = 1) in vec3 edge;
layout(location = 2) flat in float fall;
layout(location = 3) flat in float tint;

layout(location = 0) out vec4 fragColor;

void main() {
    vec3 color = texture(InSampler, texCoord).rgb;
    if (Light.w > 0.5) {
        // Fewer flashes or Reduce motion: the picture just fades.
        fragColor = vec4(color, 1.0 - smoothstep(Info.z, Info.z + Info.w, Info.x));
        return;
    }
    vec3 d = edge / max(fwidth(edge), vec3(0.00001));
    float side = min(d.x, min(d.y, d.z));
    // Cracks run out from the middle while the picture holds.
    float reach = smoothstep(0.0, Info.z, Info.x) * 1.3;
    float away = length((texCoord - 0.5) * vec2(Info.y, 1.0));
    float cracked = smoothstep(away, away + 0.12, reach);
    float line = (1.0 - smoothstep(0.4, 1.5, side)) * cracked;
    float glow = exp(-side * 0.11) * cracked;
    // Glass: each piece catches the light a little differently once it's loose.
    color *= 1.0 + (tint - 0.5) * 0.35 * cracked;
    float moving = smoothstep(0.0, 0.08, fall);
    color *= 1.0 - 0.25 * moving * tint;
    color = mix(color, mix(Light.rgb, vec3(1.0), 0.35), line * (0.45 + 0.4 * moving));
    color += Light.rgb * glow * (0.1 + 0.3 * moving);
    color = mix(color, Light.rgb, fall * 0.45);
    fragColor = vec4(min(color, vec3(1.0)), 1.0 - smoothstep(0.45, 1.0, fall));
}
