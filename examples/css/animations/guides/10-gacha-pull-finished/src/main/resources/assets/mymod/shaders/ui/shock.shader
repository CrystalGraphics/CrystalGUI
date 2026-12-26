// assets/mymod/shaders/ui/shock.shader
#domain ui
#include "crystalgraphics:shaders/lib/noise.glsl"
#include "mymod:shaders/lib/tiers.glsl"

Properties {
    _Violet ("Violet instead of gold", float) = 0         // 0 or 1
}

// The fire and the pushed air round the crystal, added on top of it
void surface(in CgUiInput i, inout CgUiSurface s) {
    float ratio = i.size.x / i.size.y, t = CG_TIME;
    vec2 p = vec2((i.param.x - 0.5) * ratio, i.param.y);
    p += vec2(sin(t * 27.0) + sin(t * 17.0), cos(t * 23.0)) * 0.0016;
    vec2 q = p - vec2(0.468, 0.615);                       // from its tip
    q.y += min(q.x, 0.0) * -0.115;                         // along the way it flies
    vec3 c = vec3(0.0);

    // Air pushed aside: a bow that bends back on both sides
    float bow = q.x + 3.4 * q.y * q.y + 0.35 * abs(q.y);
    float along = abs(q.y), wave = (fbm4(vec2(along * 7.0 - t * 5.0, q.y > 0.0 ? 3.0 : 8.0)) - 0.5) * 0.030 * min(along * 8.0, 1.0);
    float shell = bow - 0.020 + wave;
    c += vec3(1.0, 0.86, 0.80) * exp(-abs(shell) * 150.0) * exp(-along * 7.5) * 1.05;
    c += vec3(1.0, 0.48, 0.62) * exp(-abs(shell) * 26.0) * exp(-along * 6.0) * 0.42;
    float second = bow - 0.052 - wave * 1.6;
    c += vec3(0.85, 0.80, 1.0) * exp(-abs(second) * 240.0) * exp(-along * 11.0) * 0.45;

    // Fire that runs back over it
    if (q.x < 0.06) {
        float back = max(-q.x, 0.0), v = q.y / (0.040 + back * 0.24);
        float flame = fbm4(vec2(v * 2.2 + 3.0, back * 5.0 - t * 6.5)), lick = smoothstep(0.50, 0.76, flame) * (1.0 - smoothstep(0.55, 1.15, abs(v)));
        c += mix(vec3(1.0, 0.86, 0.46), vec3(1.0, 0.42, 0.24), smoothstep(0.0, 0.42, back)) * lick * smoothstep(0.02, 0.14, back) * exp(-back * 2.2) * 1.15;
    }

    // The tip burns white, and lights the air ahead
    float r = length(q);
    c += vec3(1.0, 0.95, 0.84) * exp(-r * r * 2600.0) * 1.6 + vec3(1.0, 0.72, 0.40) * exp(-r * 17.0) * 0.75 + vec3(1.0, 0.50, 0.50) * exp(-r * 5.0) * 0.26;
    float ahead = max(q.x, 0.0);
    c += vec3(1.0, 0.86, 0.82) * exp(-q.y * q.y * (9000.0 / (1.0 + ahead * 26.0))) * smoothstep(-0.01, 0.04, q.x) * exp(-ahead * 2.6) * 0.75;

    // Splinters that it sheds
    for (int k = 0; k < 18; k++) {
        float f = float(k), h = hash12(vec2(f, 3.0)), g = hash12(vec2(f, 8.0));
        float life = fract(h + t * (0.75 + 0.7 * g));
        vec2 w = q - vec2(-0.05 - life * (0.9 + g), (g - 0.5) * (0.10 + life * 0.62));
        float size = 0.0028 + 0.0052 * h, turn = life * 9.0 + f;
        vec2 z = abs(vec2(w.x * cos(turn) - w.y * sin(turn), w.x * sin(turn) + w.y * cos(turn)));
        float chip = 1.0 - smoothstep(size * 0.7, size, z.x + z.y * 0.55);
        c += mix(vec3(1.0, 0.80, 0.36), vec3(1.0, 0.45, 0.50), life) * (chip * 1.1 + exp(-dot(w, w) / (size * size * 9.0)) * 0.35) * (1.0 - life);
    }
    s.color = vec4(as_violet(c, _Violet), 0.0) * i.color;                       // no cover, so it only adds
    s.premultiplied = true;
}
