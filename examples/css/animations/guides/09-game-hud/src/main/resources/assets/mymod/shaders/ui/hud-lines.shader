// assets/mymod/shaders/ui/hud-lines.shader
#domain ui
#include "crystalgraphics:shaders/lib/noise.glsl"

Properties {
    _Pale ("Its light", color) = #e6c8ff
    _Deep ("Its colour", color) = #5a18d8
}

// Streaks that rush past behind somebody
void surface(in CgUiInput i, inout CgUiSurface s) {
    vec2 p = i.param; float t = CG_TIME;
    float a = value_noise(vec2(p.x * 1.6 + t * 9.0, p.y * 34.0)), b = value_noise(vec2(p.x * 2.6 + t * 15.0, p.y * 90.0));
    vec3 c = mix(_Deep.rgb * 0.30, _Deep.rgb, smoothstep(0.0, 1.0, p.x) * 0.8 + 0.2 * p.y);
    c = mix(c, _Pale.rgb, smoothstep(0.62, 0.92, a) * 0.60);
    c = mix(c, vec3(1.0), smoothstep(0.80, 0.98, b) * 0.75);
    s.color = vec4(c, 1.0) * i.color;
    s.premultiplied = false;
}
