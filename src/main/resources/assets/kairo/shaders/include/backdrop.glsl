#ifndef KAIRO_BACKDROP_GLSL
#define KAIRO_BACKDROP_GLSL

// What Kairo hands a backdrop (dev.mordo.kairo.api.Backdrop), and a few helpers. Places are in scene units: x from 0
// to aspect(), y from 0 (top) to 1 (bottom).

layout(std140) uniform BackdropConfig {
    vec4 Info;       // x time (s), y aspect, z darken 0..1, w 1 = moving, 0 = Reduce motion
    vec4 Mouse;      // xy place, z how fast it moves 0..1, w screen height in pixels
    vec4 Accent;     // rgb: the player's colour
    vec4 Options;    // Frame.options
    vec4 Pictures;   // x, y width / height of PictureA and PictureB (0 = none), z how far A has faded in over B, w Fewer flashes
    vec4 Clicks[12]; // newest first: xy place, z seconds ago (-1 = none), w 0..1, its own
    vec4 Trail[24];  // where the mouse was, newest first: the same
    vec4 Music[8];   // 32 levels, low notes first
    vec4 Data[96];   // Frame.data
};

uniform sampler2D PictureA;
uniform sampler2D PictureB;

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

const float PI = 3.14159265;

float aspect() {
    return Info.y;
}

// This pixel, in scene units.
vec2 scene() {
    return vec2(texCoord.x * Info.y, 1.0 - texCoord.y);
}

// smoothstep that may also run downwards (from > to), which GLSL's own leaves undefined.
float ramp(float from, float to, float x) {
    float t = clamp((x - from) / (to - from), 0.0, 1.0);
    return t * t * (3.0 - 2.0 * t);
}

float hash(float n) {
    return fract(sin(n * 127.1) * 43758.5453);
}

float hash(vec2 p) {
    vec3 q = fract(vec3(p.xyx) * 0.1031);
    q += dot(q, q.yzx + 33.33);
    return fract((q.x + q.y) * q.z);
}

float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1.0, 0.0)), f.x), mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), f.x), f.y);
}

float fbm(vec2 p) {
    float sum = 0.0;
    float amp = 0.5;
    for (int i = 0; i < 5; i++) {
        sum += amp * noise(p);
        p = mat2(1.6, 1.2, -1.2, 1.6) * p + 3.7;
        amp *= 0.5;
    }
    return sum;
}

vec2 turn(vec2 v, float a) {
    float c = cos(a);
    float s = sin(a);
    return vec2(c * v.x - s * v.y, s * v.x + c * v.y);
}

// Distance from p to the line from a to b.
float segment(vec2 p, vec2 a, vec2 b) {
    vec2 ab = b - a;
    return length(p - a - ab * clamp(dot(p - a, ab) / max(dot(ab, ab), 1e-6), 0.0, 1.0));
}

vec3 rainbow(float t) {
    return 0.5 + 0.5 * cos(2.0 * PI * (t + vec3(0.0, 0.33, 0.67)));
}

float musicLevel(float at) {
    float i = clamp(at, 0.0, 1.0) * 31.0;
    int low = int(floor(i));
    int high = min(low + 1, 31);
    return mix(Music[low / 4][low % 4], Music[high / 4][high % 4], fract(i));
}

// Twinkling stars. scale: how many across, density 0..1.
vec3 stars(vec2 p, float scale, float density, float time) {
    vec2 cell = floor(p * scale);
    float h = hash(cell);
    if (h > density) {
        return vec3(0.0);
    }
    vec2 f = fract(p * scale) - 0.5 - (vec2(hash(cell + 3.1), hash(cell + 7.3)) - 0.5) * 0.6;
    float size = 0.03 + 0.07 * hash(cell + 1.7);
    float twinkle = 0.7 + 0.3 * sin(time * (0.8 + 2.0 * hash(cell + 9.0)) + h * 900.0);
    return mix(vec3(0.72, 0.84, 1.0), vec3(1.0, 0.88, 0.76), hash(cell + 4.0)) * exp(-dot(f, f) / (size * size)) * twinkle;
}

// The last thing every backdrop does: the player's Darken and the fade in, and no banding in dark skies.
void finish(vec3 color) {
    float grain = (hash(gl_FragCoord.xy) - 0.5) / 255.0;
    fragColor = vec4(max(color, 0.0) * (1.0 - Info.z) + grain, 1.0);
}

#endif
