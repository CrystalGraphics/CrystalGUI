// assets/mymod/shaders/ui/flame.shader
#domain ui
#include "crystalgraphics:shaders/lib/noise.glsl"
#include "mymod:shaders/lib/tiers.glsl"

Properties {
    _Hot   ("Its hottest colour", color) = #fff6c4
    _Fire  ("The flame", color) = #ffae28
    _Edge  ("Where it goes out", color) = #d2660c
    _Burn  ("How strongly it burns", float) = 1
    _Tall  ("How high it stands", float) = 1
    _Left  ("How much light falls to its left", float) = 1
    _Seed  ("Makes each card's flame its own", float) = 0
}

// The card is 106 by 470, in the middle of this. How far below its point its outline is, at x from its middle line
float outline(float x) {
    float y = mix(0.0, 17.0, smoothstep(0.0, 1.0, pow(clamp(x / 21.0, 0.0, 1.0), 0.8)));
    y = mix(y, 37.0, smoothstep(21.0, 35.0, x));
    y = mix(y, 43.0, smoothstep(35.0, 45.0, x));
    return mix(y, 58.0, smoothstep(45.0, 52.5, x));
}

void surface(in CgUiInput i, inout CgUiSurface s) {
    vec2 p = (i.param - 0.5) * i.size;
    float t = CG_TIME + _Seed * 3.7, x = abs(p.x), down = step(0.0, p.y), top = 235.0 - abs(p.y);
    float burn = _Burn, over_ = outline(min(x, 53.0)) - top;              // how far past its point, above or below
    vec3 c = vec3(0.0);

    // The flame stands on the outline, tallest over the point, in streaks that climb
    float lick = value_noise(vec2(p.x * 0.085 + _Seed * 5.0, abs(p.y) * 0.018 - t * 2.1)) * 0.6 + value_noise(vec2(p.x * 0.24 + 9.0, abs(p.y) * 0.030 - t * 3.4 + down * 7.0)) * 0.4;
    float high = (13.0 + 46.0 * exp(-x * x / 190.0) + 20.0 * exp(-x * x / 1500.0)) * (0.55 + 0.90 * lick) * _Tall * burn;
    float inside = 1.0 - smoothstep(47.0, 55.0, x);
    float f = over_ > -3.0 ? exp(-max(over_, 0.0) / max(high, 0.5)) * inside * min(burn, 1.0) : 0.0;
    c += _Edge.rgb * f * 0.75 + _Fire.rgb * smoothstep(0.22, 0.85, f) * 1.05 + _Hot.rgb * smoothstep(0.62, 1.0, f) * 0.85;

    // A slim light down its sides
    if (over_ < 0.0 || x > 53.0) {
        float d = max(x - 53.0, 0.0), ends = smoothstep(-6.0, 40.0, top - 40.0), side = p.x < 0.0 ? _Left : 1.0;
        float flick = 0.80 + 0.40 * value_noise(vec2(abs(p.y) * 0.02 - t * 0.9, 3.0 + down));
        c += (_Hot.rgb * exp(-d / 1.6) * 1.0 + _Fire.rgb * exp(-d / 5.5) * 0.85 + _Edge.rgb * exp(-d / 17.0) * 0.50) * ends * side * flick * min(burn, 1.3);
    }

    // Sparks fly off both ends: dots, slivers and twinkles
    for (int k = 0; k < 34; k++) {
        float n = float(k); vec2 h = two(vec2(n, 7.0 + _Seed)), g = two(vec2(n, 19.0 + _Seed)), a = two(vec2(n, 31.0 + _Seed));
        float speed = 0.45 + 0.55 * g.x, life = fract(h.x + t * speed * 0.55), way = h.y < 0.56 ? -1.0 : 1.0;
        float px = (g.y - 0.5) * 100.0 + 5.0 * sin(t * 1.3 + n), py = 235.0 - outline(abs(px)) * 0.8 + life * (52.0 + 62.0 * a.x) * _Tall;
        vec2 q = p - vec2(px, way * py);
        float show = sin(min(life * 1.35, 1.0) * 3.1415927) * clamp((burn * 1.7 - a.y) * _Tall * 1.4, 0.0, 1.0), big = (0.8 + 1.7 * a.x * a.x) * (0.65 + 0.55 * _Tall);
        float shape = n < 22.0 ? exp(-dot(q, q) / (big * big * 1.5)) * 1.2 + exp(-dot(q, q) / (big * big * 11.0)) * 0.35
                : n < 29.0 ? exp(-q.x * q.x / 0.75) * exp(-pow(abs(q.y) / (7.0 + 6.0 * a.x), 4.0))
                : 1.0 - smoothstep(0.0, 1.0, pow(abs(q.x) / 7.5, 0.55) + pow(abs(q.y) / 7.5, 0.55));
        c += mix(_Hot.rgb, _Fire.rgb, 0.42) * 1.25 * shape * show * step(0.02, burn);
    }
    s.color = vec4(c, 0.0) * i.color;                                     // no cover, so it only adds
    s.premultiplied = true;
}
