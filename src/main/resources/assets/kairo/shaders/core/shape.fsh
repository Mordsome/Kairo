#version 330
#extension GL_ARB_separate_shader_objects : require

// GLASS variant: Sampler0 is a blurred copy of the world; the shape shows it (saturation boosted) under a tint.

#ifdef GLASS
uniform sampler2D Sampler0;
#endif

layout(location = 0) in vec4 fillColor;
layout(location = 1) flat in vec4 strokeColor;
layout(location = 2) in vec2 localPos;
layout(location = 3) flat in ivec2 shapeInfo;
layout(location = 4) flat in vec4 params;
layout(location = 5) flat in vec4 extra;
layout(location = 6) in vec2 screenUv;

layout(location = 0) out vec4 fragColor;

#define SHAPE_RECT 0
#define SHAPE_SECTOR 1
#define SHAPE_SEGMENT 2
#define SHAPE_BACKDROP 3
#define SHAPE_TRIANGLE 4
// Liquid glass (since 0.5.0): the glass itself (refraction, colour fringe, gradient tint) and its light (rim, glow).
#define SHAPE_LIQUID_RECT 5
#define SHAPE_LIQUID_SECTOR 6
#define SHAPE_LIGHT_RECT 7
#define SHAPE_LIGHT_SECTOR 8
#define FLAG_SOFT 16

float sdRoundRect(vec2 p, vec2 halfSize, float r) {
    r = min(r, min(halfSize.x, halfSize.y));
    vec2 q = abs(p) - halfSize + r;
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}

// Intersection of two SDFs with rounded corners.
float roundIntersect(float a, float b, float r) {
    vec2 u = max(vec2(r + a, r + b), vec2(0.0));
    return min(-r, max(a, b)) + length(u);
}

// Ring sector centred on +X. The straight edges are pushed inwards by gapHalf, so neighbouring
// sectors keep a constant gap in pixels no matter the radius.
float sdSector(vec2 p, float innerR, float outerR, float halfAngle, float gapHalf, float cornerR) {
    float r = length(p);
    float ring = max(r - outerR, innerR - r);
    if (halfAngle >= 3.1415) {
        return ring;
    }
    vec2 n = vec2(-sin(halfAngle), cos(halfAngle));
    float edge = dot(vec2(p.x, abs(p.y)), n) + gapHalf;
    return cornerR > 0.0 ? roundIntersect(ring, edge, cornerR) : max(ring, edge);
}

// Capsule along X from -halfLength to +halfLength.
float sdSegment(vec2 p, float halfLength, float halfThickness) {
    vec2 q = vec2(p.x - clamp(p.x, -halfLength, halfLength), p.y);
    return length(q) - halfThickness;
}

// Isosceles triangle, tip at the origin, base q.y below it, half-width q.x (Inigo Quilez).
float sdTriangleIsosceles(vec2 p, vec2 q) {
    p.x = abs(p.x);
    vec2 a = p - q * clamp(dot(p, q) / dot(q, q), 0.0, 1.0);
    vec2 b = p - q * vec2(clamp(p.x / q.x, 0.0, 1.0), 1.0);
    float s = -sign(q.y);
    vec2 d = min(vec2(dot(a, a), s * (p.x * q.y - p.y * q.x)), vec2(dot(b, b), s * (p.y - q.y)));
    return -sqrt(d.x) * sign(d.y);
}

// The signed distance of a liquid shape (rect or sector) at p.
float liquidSdf(int type, vec2 p) {
    if (type == SHAPE_LIQUID_RECT || type == SHAPE_LIGHT_RECT) {
        return sdRoundRect(p, params.xy, params.z);
    }
    return sdSector(p, params.x, params.y, params.z, params.w, extra.x * 64.0);
}

// The outward normal of a liquid shape at p (from the distance field).
vec2 liquidNormal(int type, vec2 p) {
    vec2 e = vec2(0.35, 0.0);
    vec2 g = vec2(liquidSdf(type, p + e.xy) - liquidSdf(type, p - e.xy), liquidSdf(type, p + e.yx) - liquidSdf(type, p - e.yx));
    float len = length(g);
    return len > 1e-5 ? g / len : vec2(0.0, -1.0);
}

// One screen pixel of antialiasing, whatever the transform.
float aa(float d) {
    float w = max(fwidth(d), 1e-5);
    return clamp(0.5 - d / w, 0.0, 1.0);
}

void main() {
    int type = shapeInfo.x & 15;
    int flags = shapeInfo.x & ~15;
    float strokeWidth = float(shapeInfo.y) / 64.0;

#ifdef GLASS
#ifdef IMAGE
    // IMAGE: Sampler0 is a picture of the shape's own size (a live preview); params.xy = half size.
    // params.w = 1: upside down (a render target); 2: as big as the screen, showing the part at this place;
    // 3: the same, with bright parts held back so white text on it stays readable.
    vec2 imageUv = localPos / (2.0 * params.xy) + 0.5;
    if (params.w > 0.5) {
        imageUv.y = 1.0 - imageUv.y;
    }
    if (params.w > 1.5) {
        imageUv = screenUv;
    }
    vec3 behind = texture(Sampler0, imageUv).rgb;
    if (params.w > 2.5) {
        behind /= 1.0 + max(0.0, dot(behind, vec3(0.299, 0.587, 0.114)) - 0.3) * 2.0;
    }
#else
    vec3 behind = texture(Sampler0, screenUv).rgb;
#endif
    if (type == SHAPE_BACKDROP) {
        // params: x = vignette strength, y = dim, zw = half screen size (localPos is centred GUI pixels).
        float vignette = smoothstep(0.25, 1.5, length(localPos / params.zw)) * params.x;
        vec3 c = behind * (1.0 - params.y) * (1.0 - vignette);
        fragColor = vec4(c, 1.0) * extra.y;
        return;
    }
#endif

    if (type >= SHAPE_LIQUID_RECT && type <= SHAPE_LIGHT_SECTOR) {
        float ld = liquidSdf(type, localPos);
        float cover = aa(ld);
        float lopacity = extra.y;
        vec2 n = liquidNormal(type, localPos);
        if (type == SHAPE_LIGHT_RECT || type == SHAPE_LIGHT_SECTOR) {
            // The light: a rim brightest where the edge faces the light point, and a soft glow around that point.
            // Light point: UV2.y packs x and y (7 bits each, -4..4 in steps of 1/16) of the shape's size.
            float size = type == SHAPE_LIGHT_RECT ? max(params.x, params.y) : params.y;
            int lightBits = shapeInfo.y;
            vec2 light = (vec2(float((lightBits >> 7) & 127), float(lightBits & 127)) / 16.0 - 4.0) * size;
            vec2 toLight = light - localPos;
            float facing = max(dot(n, normalize(toLight + vec2(1e-4))), 0.0);
            float band = clamp(aa(ld) - aa(ld + 1.6), 0.0, 1.0);
            float rimA = band * (0.18 + 0.82 * facing * facing) * strokeColor.a;
            float glowA = exp(-dot(toLight, toLight) / max(size * size * 0.45, 1.0)) * fillColor.a * cover;
            vec4 lc = vec4(strokeColor.rgb * rimA, rimA);
            lc += vec4(fillColor.rgb * glowA, glowA) * (1.0 - lc.a);
            lc *= lopacity;
            if (lc.a <= 0.0) {
                discard;
            }
            fragColor = lc;
            return;
        }
        // The glass: tint is the vertex colour (a top-to-bottom gradient).
        float edge = float((shapeInfo.y >> 8) & 127);
        float lstroke = float(shapeInfo.y & 255) / 16.0;
        vec4 lcol;
#ifdef GLASS
        float refraction = extra.z * 32.0;
        float dispersion = float((shapeInfo.x >> 5) & 127) / 127.0;
        // In the band along the edge the picture behind is pushed inwards, more strongly near the rim (a lens).
        float t = clamp(-ld / max(edge, 0.001), 0.0, 1.0);
        float bend = edge > 0.0 ? refraction * (1.0 - sqrt(max(0.0, 1.0 - (1.0 - t) * (1.0 - t)))) : 0.0;
        // Shape units -> screen UV, from the derivatives, so any pose (rotation, scale) works.
        mat2 dLocal = mat2(dFdx(localPos), dFdy(localPos));
        mat2 dUv = mat2(dFdx(screenUv), dFdy(screenUv));
        float det = determinant(dLocal);
        vec2 offUv = abs(det) > 1e-9 ? dUv * inverse(dLocal) * (-n * bend) : vec2(0.0);
        float spread = dispersion * 0.35;
        vec3 seen = vec3(texture(Sampler0, screenUv + offUv * (1.0 + spread)).r,
                         texture(Sampler0, screenUv + offUv).g,
                         texture(Sampler0, screenUv + offUv * (1.0 - spread)).b);
        float lluma = dot(seen, vec3(0.2126, 0.7152, 0.0722));
        vec3 glass = mix(vec3(lluma), seen, 1.4);
        glass = mix(glass, fillColor.rgb, fillColor.a);
        lcol = vec4(glass, 1.0) * (cover * lopacity);
#else
        // No blur to bend: the gradient tint on its own.
        lcol = vec4(fillColor.rgb * fillColor.a, fillColor.a) * cover * lopacity;
#endif
        if (lstroke > 0.0 && strokeColor.a > 0.0) {
            float ds = max(ld, -(ld + lstroke));
            float sa = aa(ds) * strokeColor.a * lopacity;
            lcol = vec4(strokeColor.rgb * sa, sa) + lcol * (1.0 - sa);
        }
        if (lcol.a <= 0.0) {
            discard;
        }
        fragColor = lcol;
        return;
    }

    float d;
    if (type == SHAPE_RECT) {
        d = sdRoundRect(localPos, params.xy, params.z);
    } else if (type == SHAPE_SECTOR) {
        d = sdSector(localPos, params.x, params.y, params.z, params.w, extra.x * 64.0);
    } else if (type == SHAPE_SEGMENT) {
        d = sdSegment(localPos, params.x, params.y);
    } else {
        // Triangle centred on its box: shift so the tip sits at the origin, then round the corners.
        d = sdTriangleIsosceles(localPos + vec2(0.0, params.y * 0.5), params.xy) - params.z;
    }

    float coverage;
    if ((flags & FLAG_SOFT) != 0) {
        float soft = max(params.w, 0.001);
        coverage = 1.0 - smoothstep(-soft, soft, d);
    } else {
        coverage = aa(d);
    }

    // Everything is premultiplied from here on.
    vec4 color;
#ifdef GLASS
    float opacity = extra.y;
    float luma = dot(behind, vec3(0.2126, 0.7152, 0.0722));
    vec3 glass = mix(vec3(luma), behind, 1.0 + extra.z);
    glass = mix(glass, fillColor.rgb, fillColor.a);
    color = vec4(glass, 1.0) * (coverage * opacity);
#else
    float opacity = 1.0;
    color = vec4(fillColor.rgb * fillColor.a, fillColor.a) * coverage;
#endif

    if (strokeWidth > 0.0 && strokeColor.a > 0.0) {
        // Inner stroke: the band between the edge and strokeWidth inside it.
        float ds = max(d, -(d + strokeWidth));
        float s = aa(ds) * strokeColor.a * opacity;
        color = vec4(strokeColor.rgb * s, s) + color * (1.0 - s);
    }

    if (color.a <= 0.0) {
        discard;
    }
    fragColor = color;
}
