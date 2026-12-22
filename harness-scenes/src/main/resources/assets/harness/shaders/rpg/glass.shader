// What's behind the V menu, for a backdrop-filter: left alone as the wall, and below the horizon seen in a floor of dark
// glass. Far off the glass mirrors the wall, as any floor does seen this low; near the eye it's looked down through,
// and what's under it is further out of focus. room.shader draws the grid and the light over this, from the same eye.
#domain ui

Properties {
    _Across  ("The turntable from the middle, in pixels", float) = 0
    _Centre  ("The turntable from the top, in pixels", float) = 880
    _Eye     ("perspective() in pixels, and rotateX() in degrees", vec2) = (1500, 70)
    _Soft    ("How far out of focus the floor is, at the horizon and at the bottom, in pixels", vec2) = (8, 46)
    _Tint    ("The glass", color) = #1c7488
}

const int TAPS = 16;

// The backdrop `to` pixels from this one, averaged over a disc: a spiral, so a few reads cover it evenly.
vec3 soft(in CgUiInput i, vec2 to, float radius) {
    vec3 sum = vec3(0.0);
    for (int k = 0; k < TAPS; k++) {
        float turn = float(k) * 2.39996;
        vec2 at = i.local + to + radius * sqrt((float(k) + 0.5) / float(TAPS)) * vec2(cos(turn), sin(turn));
        sum += texture(_MainTex, cg_ui_uv_offset(i, clamp(at, vec2(1.0), i.size - 1.0) - i.local)).rgb;
    }
    return sum / float(TAPS);
}

void surface(in CgUiInput i, inout CgUiSurface s) {
    float tilt = radians(_Eye.y);
    float horizon = _Centre - _Eye.x * cos(tilt) / sin(tilt);
    float below = i.local.y - horizon;
    if (below > 0.0) {
        float near = clamp(below / (i.size.y - horizon), 0.0, 1.0);
        float radius = mix(_Soft.x, _Soft.y, near);

        // The wall upside down, squeezed so it never runs out above
        float up = horizon * 0.9 * (1.0 - exp(-below / (horizon * 0.9)));
        vec3 mirrored = soft(i, vec2(0.0, -below - up), radius);
        vec3 under = soft(i, vec2(0.0), radius) * 0.8;
        float shine = 0.12 + 0.88 * pow(1.0 - near, 3.0);
        vec3 seen = mix(under, mirrored, shine);

        float light = dot(seen, vec3(0.3, 0.59, 0.11));
        // It takes its tint over the first of the floor, so the horizon is a soft edge and not a cut
        float glass = 0.35 + 0.65 * smoothstep(0.0, 110.0, below);
        s.color.rgb = mix(seen, light * _Tint.rgb * 2.8, 0.66 * glass) * mix(1.0, 0.8, glass);
    }
}
