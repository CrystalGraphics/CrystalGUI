// assets/mymod/shaders/ui/seed.shader
#domain ui

Properties {
    _Hot  ("The gem's colour", color) = #6ff0ff
    _Grow ("From a gem to nothing", float) = 0        // 0 to 1
}

// The gem a card grows out of, and two wisps that curl round it
void surface(in CgUiInput i, inout CgUiSurface s) {
    vec2 p = (i.param - 0.5) * i.size;
    float g = _Grow, tall = mix(9.0, 62.0, g * g), wide = mix(2.4, 12.0, g * g), live = smoothstep(0.0, 0.08, g) * (1.0 - smoothstep(0.42, 1.0, g));
    float gem = pow(abs(p.x) / wide, 1.25) + pow(abs(p.y) / tall, 1.8);
    vec3 c = mix(_Hot.rgb, vec3(1.0), 0.55) * (1.0 - smoothstep(1.0 - 0.75 * g, 1.0 + 0.10 + 0.5 * g, gem)) * live;
    c += _Hot.rgb * exp(-dot(p / vec2(1.0, 2.4), p / vec2(1.0, 2.4)) / mix(60.0, 520.0, g)) * 0.40 * live;
    for (int k = 0; k < 2; k++) {
        float f = float(k), a = atan(p.y - 70.0, p.x + 6.0) + g * 5.2 + f * 2.7, r = length(p - vec2(-6.0, 70.0)), at = mix(40.0, 15.0, g) + f * 7.0;
        float along = mod(a, 6.2831853) / 1.15, arc = along < 1.0 ? sin(along * 3.1415927) : 0.0;
        c += _Hot.rgb * (1.0 - smoothstep(0.55, 1.0, abs(r - at) / (0.2 + 2.0 * arc))) * step(0.02, arc) * 0.75 * smoothstep(0.0, 0.1, g) * (1.0 - smoothstep(0.55, 0.95, g));
    }
    s.color = vec4(c, 0.0) * i.color;                  // no cover, so it only adds
    s.premultiplied = true;
}
