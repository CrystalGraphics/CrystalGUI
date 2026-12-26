// assets/mymod/shaders/ui/hud-orb.shader
#domain ui
#include "crystalgraphics:shaders/lib/noise.glsl"

Properties {
    _Fill  ("How full it is", float) = 0              // 0 to 1
    _Ready ("How brightly it burns", float) = 0       // 0 to 1
    _Pale  ("Its light", color) = #e6c8ff
    _Deep  ("Its colour", color) = #8a3cff
}

// The energy of a spirit: it rises like water in a glass, and burns when the glass is full
void surface(in CgUiInput i, inout CgUiSurface s) {
    vec2 p = (i.param - 0.5) * 2.0; float r = length(p), t = CG_TIME, R = 0.62; vec2 aim = p / max(r, 0.0001);
    vec4 c = vec4(0.0);
    float disc = 1.0 - smoothstep(R - 0.02, R, r);
    c = vec4(vec3(0.05, 0.07, 0.17), 1.0) * disc * 0.52;
    float level = mix(R, -R, _Fill), wave = 0.030 * sin(p.x * 7.0 + t * 3.0) + 0.022 * sin(p.x * 12.0 - t * 4.1);
    float in_ = smoothstep(level + wave - 0.01, level + wave + 0.02, p.y) * disc * step(0.002, _Fill);
    float swirl = fbm4(p * 2.4 + vec2(0.0, t * 0.5));
    vec3 water = mix(_Deep.rgb * 0.62, mix(_Deep.rgb, _Pale.rgb, 0.45), smoothstep(0.34, 0.68, swirl) * 0.8 + 0.2 * (1.0 - r / R));
    c = mix(c, vec4(water, 1.0), in_ * 0.94);
    c.rgb += _Pale.rgb * exp(-abs(p.y - level - wave) * 46.0) * disc * step(0.002, _Fill) * (1.0 - smoothstep(0.97, 1.0, _Fill)) * 0.9;
    // The rim
    float rim = exp(-pow((r - R) / 0.022, 2.0)); c += vec4(mix(vec3(1.0) * 0.45, _Pale.rgb, _Ready), 0.8) * rim * mix(0.55, 1.1, _Ready);
    // The fire round it
    if (_Ready > 0.0) {
        float lick = fbm4(vec2(p.x * 3.0, p.y * 2.3 + t * 1.5) + 4.0) * 0.6 + fbm4(p * 5.2 + vec2(1.7, t * 2.6)) * 0.4;
        float high = (0.05 + 0.62 * smoothstep(0.30, 0.72, lick) * (0.62 + 0.38 * max(-aim.y, 0.0))) * _Ready, f = (1.0 - smoothstep(0.0, high, r - R)) * step(R - 0.02, r);
        c.rgb += (_Deep.rgb * f * 1.15 + _Pale.rgb * f * f * f * 0.80) * _Ready * (1.0 - smoothstep(0.88, 1.0, r));
        c.rgb += _Deep.rgb * exp(-pow((r - R) / 0.20, 2.0)) * 0.62 * _Ready;
        c.rgb += _Pale.rgb * disc * (0.10 + 0.10 * sin(t * 3.4)) * _Ready;
    }
    s.color = c * i.color;
    s.premultiplied = true;
}
