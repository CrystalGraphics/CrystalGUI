// assets/mymod/shaders/ui/spikes.shader
#domain ui
#include "crystalgraphics:shaders/lib/noise.glsl"
#include "mymod:shaders/lib/tiers.glsl"

Properties {
    _Pale ("The tier's palest colour", color) = #9fe6ff
    _Deep ("Its deepest", color) = #3a46ff
    _Second  ("Seconds since the second burst", float) = -1
    _Size ("How large it is", float) = 1
}

// The second burst, in front of the prize: a pale flash, then great spikes that shoot out past us
void surface(in CgUiInput i, inout CgUiSurface s) {
    vec2 p = vec2((i.param.x - 0.5) * i.size.x / i.size.y, i.param.y - 0.5);
    vec4 c = vec4(0.0);
    float flash = smoothstep(-0.10, 0.02, _Second) * exp(-max(_Second, 0.0) * 6.0) * 0.72;
    c = vec4(mix(vec3(0.86, 0.86, 0.90), _Pale.rgb, 0.25), 1.0) * flash;
    if (_Second > 0.0 && _Second < 1.6) {
        float t = _Second / mix(1.0, 1.35, _Size - 1.0), many = 17.0, cell = 6.2831853 / many, mine = floor(atan(p.y, p.x) / cell);
        for (int set = 0; set < 2; set++) for (int j = -1; j <= 1; j++) {
            float k = mod(mine + float(j) + many, many), f = float(set);
            vec2 h = two(vec2(k, 7.0 + f * 20.0)), g = two(vec2(k, 13.0 + f * 20.0));
            if (h.y < 0.30) continue;
            float a = (k + 0.5 + (h.x - 0.5) * 0.9) * cell, tip = 0.24 + 0.16 * g.x + 1.05 * pow(1.0 - exp(-t * (2.2 + 1.2 * g.y)), 1.25);
            vec2 u = vec2(cos(a), sin(a));
            float x = dot(p, u) - tip, y = (p.x * u.y - p.y * u.x);
            if (x <= 0.0) continue;
            float w = min(x * (0.075 + 0.20 * g.y * h.x), 0.014 + 0.105 * g.y * h.x) * (1.0 - smoothstep(0.55, 1.25, x)) * (1.0 - smoothstep(0.50, 0.95, t));
            float bristle = value_noise(vec2(y / max(w, 0.001) * 2.6 + k * 9.0, x * 2.4)) , v = abs(y) / max(w, 0.0001);
            float on = (1.0 - smoothstep(0.86, 1.06, v + (bristle - 0.5) * 0.85 * smoothstep(0.35, 0.9, v)));
            vec3 tint = mix(vec3(1.0), _Pale.rgb, clamp(smoothstep(0.10, 0.55, x) * 0.85 + v * 0.25, 0.0, 1.0));
            tint = mix(tint, _Deep.rgb, smoothstep(0.62, 0.86, bristle) * smoothstep(0.15, 0.6, x) * 0.55);
            c = c * (1.0 - on) + vec4(tint, 1.0) * on;
        }
        for (int k = 0; k < 20; k++) {
            vec2 h = two(vec2(float(k), 181.0)); float a = h.x * 6.2831853, live = (1.0 - smoothstep(0.45 + 0.5 * h.y, 0.9 + 0.6 * h.y, _Second)) * smoothstep(0.0, 0.08, _Second);
            vec2 q = abs(p - vec2(cos(a) * 1.35, sin(a)) * (0.24 + (0.12 + 0.30 * h.y) * (1.0 - exp(-_Second * 3.0)))) / ((0.007 + 0.013 * h.y) * live + 0.0001);
            c.rgb += mix(vec3(1.0), _Pale.rgb, 0.3) * (1.0 - smoothstep(0.0, 1.0, pow(q.x, 0.55) + pow(q.y, 0.55))) * live;
        }
    }
    s.color = c * i.color;
    s.premultiplied = true;
}
