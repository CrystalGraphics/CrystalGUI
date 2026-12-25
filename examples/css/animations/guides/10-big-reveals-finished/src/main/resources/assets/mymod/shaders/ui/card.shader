// assets/mymod/shaders/ui/card.shader
#domain ui
#include "crystalgraphics:shaders/lib/noise.glsl"
#include "mymod:shaders/lib/tiers.glsl"

Properties {
    _Top   ("Its ends", color) = #4c617e
    _Light ("Its middle", color) = #c8cdb0
    _Ink   ("What is drawn on it", color) = #ffffff
    _Kind  ("3 has stars, 4 a flower of ice, 5 a sun", float) = 3
    _Over  ("Only the sheen, to lay over the picture", float) = 0
    _Seed  ("Makes each card's sheen its own", float) = 0
}

float spark(vec2 q, float size) { return 1.0 - smoothstep(0.80, 1.0, pow(abs(q.x) / size, 0.62) + pow(abs(q.y) / size, 0.62)); }

// Round flecks, one at most in each cell of a grid, never on its edge
float flecks(vec2 p, float cell, float many, float size) {
    vec2 id = floor(p / cell), h = two(id + 5.0), q = p - (id + 0.25 + 0.5 * h) * cell;
    return step(1.0 - many, hash12(id + 31.0)) * exp(-dot(q, q) / (size * size)) * (0.35 + 0.65 * h.x);
}

void surface(in CgUiInput i, inout CgUiSurface s) {
    vec2 p = (i.param - 0.5) * i.size;                                     // 106 by 470, with 0 in the middle
    float t = CG_TIME, y = p.y / i.size.y + 0.5;
    if (_Over > 0.5) {
        // A band of rainbow light that slides across now and then, with glitter in it
        float at = fract(t * 0.21 - _Seed * 0.11) * 3.4 - 1.2, d = (p.x * 0.9 + p.y * 0.42) / 160.0 - at;
        float band = exp(-d * d * 26.0) + 0.5 * exp(-(d + 0.30) * (d + 0.30) * 300.0);
        vec3 bow = 0.62 + 0.38 * cos(6.2831853 * (d * 1.7 + p.y * 0.0022 + vec3(0.0, 0.33, 0.67)));
        vec2 id = floor(p / 9.0); vec2 h = two(id + 3.0), q = p - (id + 0.3 + 0.4 * h) * 9.0;
        float glitter = step(0.55, h.x) * spark(q, 1.2 + 3.6 * h.y) * pow(0.5 + 0.5 * sin(t * 4.0 + h.x * 50.0), 2.0);
        s.color = vec4(bow * band * (0.30 + 1.1 * glitter), 0.0) * i.color;
        s.premultiplied = true;
        return;
    }
    vec2 heart = p - vec2(0.0, _Kind > 3.5 ? -44.0 : 34.0);                // where it is brightest
    float lit = _Kind > 3.5 ? exp(-pow(abs(heart.y) / 148.0, 2.6)) : smoothstep(0.10, 0.62, y) * (1.0 - smoothstep(0.68, 0.95, y));
    vec3 c = mix(_Top.rgb, _Light.rgb, lit);
    c = mix(c, _Top.rgb * 0.82, smoothstep(0.86, 1.0, y) * 0.6);
    c += (value_noise(p * vec2(0.05, 0.016) + _Seed * 9.0) - 0.5) * 0.045;   // a little cloudy, like paint

    if (_Kind < 3.5) {
        // Small stars on a lattice, largest at the heart of the card and gone before its edges. A wave of light passes through
        for (int k = 0; k < 2; k++) {
            vec2 cell = vec2(17.0, 25.0), o = p + (k == 0 ? vec2(0.0) : cell * 0.5) + vec2(8.5, 0.0), id = floor(o / cell), q = o - (id + 0.5) * cell, mid = p - q;
            float near = max(1.0 - length((mid - vec2(0.0, 34.0)) / vec2(82.0, 118.0)), 0.0), wave = 0.72 + 0.45 * sin(t * 1.1 - mid.y * 0.045 + mid.x * 0.02);
            c = mix(c, _Ink.rgb, spark(q, 1.0 + 7.6 * near) * smoothstep(0.0, 0.35, near) * 0.52 * wave);
        }
    } else if (_Kind < 4.5) {
        // The flower of ice, very slowly turning
        for (int ring = 0; ring < 2; ring++) {
            float f = float(ring), many = 12.0, spin = t * (0.05 - 0.09 * f), cell = 6.2831853 / many, a = atan(heart.y, heart.x) + spin;
            float fold = (fract(a / cell) - 0.5) * cell, r = length(heart); vec2 q = r * vec2(cos(fold), sin(fold));
            float x = (q.x - 46.0 - 34.0 * f) / (76.0 + 18.0 * f), w = x < 0.45 ? pow(max(x, 0.0) / 0.45, 0.8) : pow(max(1.0 - x, 0.0) / 0.55, 0.9), v = abs(q.y) / (15.0 + 7.0 * f);
            if (x > 0.0 && x < 1.0) {
                float on = 1.0 - smoothstep(w - 0.06, w + 0.02, v);
                c = mix(c, mix(_Top.rgb, _Ink.rgb, q.y > 0.0 ? 0.80 : 0.34), on * (0.62 - 0.12 * f));
                c += _Ink.rgb * (exp(-v * 24.0) * 0.40 + smoothstep(w - 0.20, w - 0.04, v) * 0.42) * on * (0.9 - 0.3 * f);
            }
        }
    } else {
        // The sun: rays that turn against each other, and fine rings
        float r = length(heart), a = atan(heart.y, heart.x);
        float rays = smoothstep(0.35, 0.75, sin(a * 12.0 + t * 0.16)) * 0.55 + smoothstep(0.55, 0.9, sin(a * 20.0 - t * 0.11)) * 0.40;
        c = mix(c, _Ink.rgb, rays * exp(-r / 210.0) * 0.55);
        c += _Ink.rgb * exp(-r * r / 6200.0) * 0.30;
        float rings = exp(-abs(r - 92.0) * 1.3) + exp(-abs(r - 98.0) * 2.0) * 0.7 + exp(-abs(r - 150.0) * 1.6) * 0.6;
        rings += smoothstep(0.86, 0.96, cos(a * 48.0 + t * 0.4)) * smoothstep(99.0, 101.0, r) * (1.0 - smoothstep(107.0, 109.0, r));
        c = mix(c, _Ink.rgb, clamp(rings, 0.0, 1.0) * 0.60);
    }

    // Three stars at the top, and fine flecks
    c = mix(c, vec3(1.0), clamp(spark(p - vec2(0.0, -208.0), 7.5) + spark(p - vec2(0.0, -170.0), 14.5) + spark(p - vec2(0.0, -131.0), 7.5), 0.0, 1.0) * 0.95);
    c += (flecks(p + _Seed * 40.0, 8.0, 0.30, 0.65) + flecks(p + 90.0 + _Seed * 20.0, 13.0, 0.35, 0.95)) * 0.38 * (1.0 - lit * 0.6);
    // Light that comes in from both sides
    float in_ = 53.0 - abs(p.x);
    c += mix(_Ink.rgb, vec3(1.0), 0.4) * (exp(-in_ / 7.0) * 0.34 + exp(-pow(abs(in_ - 7.0) / 0.8, 2.0)) * 0.20);
    s.color = vec4(c, 1.0) * i.color;
    s.premultiplied = false;
}
