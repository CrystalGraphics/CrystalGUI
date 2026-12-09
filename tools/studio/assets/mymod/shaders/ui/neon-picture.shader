#domain ui

// For an outline, a fill or a shadow, which draw with the Effect primitive
Material { Primitive Effect }

Properties {
    _First  ("First colour", color)  = #0dd9ff   // cyan
    _Second ("Second colour", color) = #8540ff   // violet
    _Third  ("Third colour", color)  = #ff33a1   // pink
}

void surface(in CgUiInput i, inout CgUiSurface s) {
    vec2 p = i.local - i.size * 0.5;
    float turn = atan(p.y, p.x) / 6.2831853 - CG_TIME / 3.36;
    float light = 0.55 + 0.8 * pow(0.5 + 0.5 * cos(turn * 12.566371), 3.0);
    float glow = clamp(pow(i.distance.w, 1.5) * light, 0.0, 1.0);
    float c = 0.5 + 0.5 * cos(turn * 6.2831853);
    float d = 0.5 + 0.5 * sin(turn * 6.2831853);
    vec3 rim = mix(_First.rgb, _Second.rgb, c);
    rim = mix(rim, _Third.rgb, d * d);
    s.color = vec4(rim + pow(glow, 6.0) * 0.35, clamp(glow * 1.15, 0.0, 1.0));
    s.premultiplied = false;
}
