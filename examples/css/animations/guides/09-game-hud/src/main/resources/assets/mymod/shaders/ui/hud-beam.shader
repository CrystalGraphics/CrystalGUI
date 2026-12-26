// assets/mymod/shaders/ui/hud-beam.shader
#domain ui
#include "crystalgraphics:shaders/lib/noise.glsl"

Properties {
    _Up   ("How far it has risen", float) = 1       // 0 to 1
    _Tint ("Its colour", color) = #5fd8ec
}

// Something lies on the ground here: a pillar of light, sparks that rise in it, and a pool of light round its foot
void surface(in CgUiInput i, inout CgUiSurface s) {
    float t = CG_TIME, foot = 0.855, x = (i.param.x - 0.5) * 2.0, up = (foot - i.param.y) / foot;
    float high = up / max(_Up, 0.001), fade = up < 0.0 ? 0.0 : pow(max(1.0 - high, 0.0), 1.25);
    float wave = 0.82 + 0.18 * value_noise(vec2(x * 6.0, up * 3.0 - t * 1.3));
    vec3 c = _Tint.rgb * (exp(-x * x * 60.0) * 0.95 + exp(-x * x * 9.0) * 0.30) * fade * wave;
    c += mix(_Tint.rgb, vec3(1.0), 0.75) * exp(-x * x * 700.0) * fade;
    for (int k = 0; k < 9; k++) {
        float f = float(k), a = fract(t * (0.22 + 0.14 * hash12(vec2(f, 3.0))) + hash12(vec2(f, 7.0)));
        vec2 at = vec2((hash12(vec2(f, 11.0)) - 0.5) * 0.75 + 0.05 * sin(t * 2.0 + f), a * 0.85), d = (vec2(x, up) - at) * i.size * vec2(0.5, foot);
        c += mix(_Tint.rgb, vec3(1.0), 0.5) * exp(-dot(d, d) * 0.55) * sin(a * 3.14159) * _Up * 1.2;
    }
    vec2 g = vec2(x, (i.param.y - foot) * i.size.y / i.size.x * 2.0 * 3.2); float r = length(g);
    c += _Tint.rgb * (exp(-r * r * 6.0) * 0.75 + exp(-pow((r - 0.62 - 0.05 * sin(t * 2.4)) * 13.0, 2.0)) * 0.38) * _Up;
    c += vec3(1.0) * exp(-r * r * 60.0) * 0.9 * _Up;
    s.color = vec4(c, 0.0) * i.color;
    s.premultiplied = true;
}
