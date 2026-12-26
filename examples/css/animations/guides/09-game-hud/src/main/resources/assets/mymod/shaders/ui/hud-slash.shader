// assets/mymod/shaders/ui/hud-slash.shader
#domain ui
#include "crystalgraphics:shaders/lib/noise.glsl"

Properties {
    _At   ("How far through it is", float) = 0       // 0 to 1
    _Edge ("Its colour", color) = #ff8a2a
}

// One stroke: a crescent that is drawn from one end to the other, and burns away behind itself
void surface(in CgUiInput i, inout CgUiSurface s) {
    vec2 p = (i.param - 0.5) * 2.0;
    vec2 q = p - vec2(0.0, 0.62);
    float r = length(q), a = atan(q.x, -q.y) / 1.25;                       // -1 at its left end, 1 at its right
    float head = mix(-1.2, 1.9, 1.0 - pow(1.0 - _At, 2.2)), tail = head - 1.25;
    float along = clamp((a - tail) / (head - tail), 0.0, 1.0), in_ = step(tail, a) * step(a, head) * step(abs(a), 1.0);
    float thick = 0.50 * pow(max(1.0 - a * a, 0.0), 0.8) * pow(along, 0.5);
    float d = (r - 1.05) / max(thick, 0.001);                              // 0 at its outer edge, -1 at its inner one
    float torn = fbm4(vec2(a * 4.0 - _At * 5.0, r * 16.0));
    float body = smoothstep(-1.0 + torn * 0.9 * (1.0 - along), -0.15, d) * (1.0 - smoothstep(0.0, 0.16, d)) * in_;
    float core = exp(-pow((d + 0.10) * 5.0, 2.0)) * in_ * along;
    float glow = exp(-abs(r - 1.02) * 10.0) * in_ * along * 0.5 * max(1.0 - a * a, 0.0) * (1.0 - smoothstep(0.75, 1.0, max(abs(p.x), abs(p.y))));
    float fade = 1.0 - smoothstep(0.62, 1.0, _At);
    vec3 c = _Edge.rgb * (body * 1.05 + glow) + vec3(1.0, 0.98, 0.92) * (core * 1.5 + body * smoothstep(-0.55, 0.0, d) * along * 0.75);
    s.color = vec4(c * fade, clamp(body * 0.55, 0.0, 1.0) * fade) * i.color;
    s.premultiplied = true;
}
