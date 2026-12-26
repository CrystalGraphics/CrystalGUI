// assets/mymod/shaders/ui/hud-foam.shader
#domain ui
#include "crystalgraphics:shaders/lib/noise.glsl"

Properties {
    _Up ("How far he has come out of the water", float) = 0      // 0 to 1
}

// White water where he stands: a column of it while he rises, and rings that run out
void surface(in CgUiInput i, inout CgUiSurface s) {
    vec2 p = vec2((i.param.x - 0.5) * 2.0, i.param.y);
    float t = CG_TIME, burst = sin(clamp(_Up, 0.0, 1.0) * 3.14159);
    float y = (p.y - 0.78) / 0.22, near = 1.0 - smoothstep(0.55, 1.0, abs(p.x));
    float ring = 0.0;
    for (int k = 0; k < 3; k++) {
        float a = fract(t * 0.16 + float(k) / 3.0), r = length(vec2(p.x, y * 0.42)) - (0.35 + 0.65 * a);
        ring += exp(-abs(r) * 46.0) * (1.0 - a) * smoothstep(0.42, 0.62, value_noise(vec2(p.x * 9.0 + float(k) * 5.0, y * 4.0 + t)));
    }
    float churn = fbm4(vec2(p.x * 6.0, p.y * 9.0 - t * 0.5)), line = exp(-pow(y * 3.6, 2.0)) * near * smoothstep(0.38, 0.60, churn);
    float tall = 0.70 * burst * (0.45 + 0.75 * value_noise(vec2(p.x * 11.0, t * 1.5))) * (1.0 - p.x * p.x);
    float up = 0.80 - p.y, spray = fbm4(vec2(p.x * 9.0, p.y * 5.0 + t * 3.2));
    float jet = smoothstep(0.0, 0.03, up) * (1.0 - smoothstep(tall * 0.35, tall + 0.01, up + (spray - 0.5) * 0.35)) * near;
    float a = clamp(line * 0.9 + ring * 0.8 * _Up + jet * smoothstep(0.32, 0.62, spray + burst * 0.18), 0.0, 1.0);
    s.color = vec4(mix(vec3(0.72, 0.80, 1.0), vec3(1.0, 0.94, 0.90), smoothstep(0.3, 0.8, spray)), a * 0.94) * i.color;
    s.premultiplied = false;
}
