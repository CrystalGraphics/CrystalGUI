// assets/mymod/shaders/ui/hud-hit.shader
#domain ui
#include "crystalgraphics:shaders/lib/noise.glsl"

Properties {
    _At   ("How far through it is", float) = 0       // 0 to 1
    _Edge ("Its colour", color) = #ff8a2a
}

vec2 two(vec2 p) { return vec2(hash12(p), hash12(p + 47.3)); }

// Where a blow lands: a star, a ring that rushes out, and splinters
void surface(in CgUiInput i, inout CgUiSurface s) {
    vec2 p = (i.param - 0.5) * 2.0;
    float r = length(p), out_ = 1.0 - pow(1.0 - _At, 3.0), left = 1.0 - _At;
    vec3 c = vec3(0.0);
    vec2 aim = p / max(r, 0.0001);
    float ray = pow(value_noise(aim * 7.0 + 3.0) * 0.6 + value_noise(aim * 17.0 + 9.0) * 0.4, 3.0) * 4.2;
    c += mix(_Edge.rgb, vec3(1.0), 0.55) * ray * exp(-r * (4.2 + 5.0 * _At)) * left * left * 1.0;
    float four = pow(abs(p.x), 0.55) + pow(abs(p.y), 0.55);
    c += vec3(1.0, 0.97, 0.90) * (1.0 - smoothstep(0.0, 0.80 * pow(left, 1.4) + 0.02, four)) * 1.4;
    float at = 0.12 + 0.72 * out_, wall = smoothstep(at - 0.16 * left - 0.02, at, r) * (1.0 - smoothstep(at, at + 0.02, r));
    c += _Edge.rgb * wall * left * 0.75;
    for (int k = 0; k < 16; k++) {
        vec2 h = two(vec2(float(k), 5.0)), g = two(vec2(float(k), 11.0)); float a = h.x * 6.2831853;
        vec2 u = vec2(cos(a), sin(a)), q = p - u * (0.15 + (0.35 + 0.50 * h.y) * out_) - vec2(0.0, 0.30 * _At * _At);
        float x = dot(q, u) / (0.05 + 0.07 * g.x), y = (q.x * u.y - q.y * u.x) / (0.012 + 0.018 * g.y);
        c += mix(_Edge.rgb, vec3(1.0), 0.6) * (1.0 - smoothstep(0.7, 1.0, abs(x) + abs(y))) * (1.0 - smoothstep(0.5 + 0.4 * g.x, 1.0, _At));
    }
    c += _Edge.rgb * exp(-r * r * 7.0) * left * left * 0.45;
    s.color = vec4(c * (1.0 - smoothstep(0.82, 1.0, r)), 0.0) * i.color;
    s.premultiplied = true;
}
