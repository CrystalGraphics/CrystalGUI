// assets/mymod/shaders/ui/hud-bloom.shader
#domain ui
#include "crystalgraphics:shaders/lib/noise.glsl"

Properties {
    _Time ("Seconds since it went off", float) = -1
    _Pale ("Its palest colour", color) = #e6d0ff
    _Deep ("Its deepest", color) = #6a22ff
}

vec2 two(vec2 p) { return vec2(hash12(p), hash12(p + 47.3)); }

// One bolt from a to b, crooked in a new way many times a second
float bolt(vec2 p, vec2 a, vec2 b, float seed) {
    vec2 d = b - a; float l = length(d), x = clamp(dot(p - a, d) / (l * l), 0.0, 1.0), y = dot(p - a, vec2(-d.y, d.x)) / l;
    float n = (value_noise(vec2(x * 7.0, seed)) - 0.5) * 0.26 + (value_noise(vec2(x * 23.0, seed + 5.0)) - 0.5) * 0.09;
    float dist = abs(y - n * sin(x * 3.14159)) + max(dot(p - a, d) / l - l, 0.0) + max(-dot(p - a, d) / l, 0.0);
    return 0.0045 / (dist + 0.0022) * exp(-dist * 7.0);
}

// The storm: bolts from above, a wall of light, and shards of crystal that burst outwards and hang there
void surface(in CgUiInput i, inout CgUiSurface s) {
    float t = _Time; vec4 c = vec4(0.0);
    if (t < 0.0) { s.color = c; s.premultiplied = true; return; }
    vec2 p = vec2((i.param.x - 0.5) * i.size.x / i.size.y, i.param.y - 0.50); float r = length(p); vec2 aim = p / max(r, 0.0001);
    float beat = floor(CG_TIME * 16.0), live = 1.0 - smoothstep(1.0, 1.7, t);
    c.rgb += _Deep.rgb * exp(-r * r * 4.5) * (0.35 + 1.3 * exp(-t * 3.0)) * (1.0 - smoothstep(1.4, 2.4, t));
    float at = 0.08 + 1.25 * (1.0 - exp(-t * 2.6)), wall = smoothstep(at - 0.22, at, r) * (1.0 - smoothstep(at, at + 0.012, r));
    c.rgb += mix(_Deep.rgb, _Pale.rgb, 0.5) * wall * exp(-t * 2.4) * 1.3;
    float ray = pow(value_noise(aim * 6.0 + 20.0) * 0.6 + value_noise(aim * 15.0 + 40.0) * 0.4, 2.6) * 3.4;
    c.rgb += _Pale.rgb * ray * exp(-r * 1.6) * exp(-t * 2.6) * 1.1;
    for (int k = 0; k < 7; k++) {
        vec2 h = two(vec2(float(k), beat)); if (h.x < 0.35) continue;
        float f = float(k) - 3.0;
        c.rgb += mix(_Pale.rgb, vec3(1.0), 0.5) * bolt(p, vec2(f * 0.24 + (h.y - 0.5) * 0.3, -0.62), vec2(f * 0.07, 0.02 + 0.16 * h.x), beat * 3.7 + float(k)) * live * 1.5;
    }
    for (int k = 0; k < 22; k++) {
        vec2 h = two(vec2(float(k), 61.0)), g = two(vec2(float(k), 71.0)); float a = (float(k) + h.x) * 0.2856, go = 1.0 - exp(-t * (3.0 + 2.0 * g.x));
        vec2 u = vec2(cos(a), sin(a)), q = p - u * (0.10 + (0.30 + 0.36 * h.y) * go) - vec2(0.0, 0.10 * t * t * (0.4 + g.y));
        float len = 0.10 + 0.12 * h.y, x = dot(q, u) / len + 0.5, y = (q.x * u.y - q.y * u.x) / (len * 0.20);
        if (x <= 0.0 || x >= 1.0) continue;
        float w = x < 0.6 ? pow(x / 0.6, 0.9) : (1.0 - x) / 0.4, on = (1.0 - smoothstep(w - 0.08, w + 0.08, abs(y))) * (1.0 - smoothstep(1.0 + 0.8 * g.y, 1.7 + 0.8 * g.y, t));
        vec3 face = y > 0.0 ? mix(_Deep.rgb, _Pale.rgb, 0.45) : _Pale.rgb; face = mix(face, vec3(1.0), 0.8 * exp(-abs(y) * 14.0));
        c = c * (1.0 - on * 0.92) + vec4(face, 1.0) * on * 0.92;
    }
    c.rgb += vec3(1.0) * exp(-t * 9.0) * 0.9;
    s.color = c * i.color;
    s.premultiplied = true;
}
