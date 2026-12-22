// What's behind the V menu, for a backdrop-filter: left alone as the wall, and below the horizon laid down as a floor of
// dark glass: it fans out toward the eye as the grid does, and is further out of focus the nearer it is. room.shader draws the grid and the light
// over this, from the same eye. No reflection of the wall: every shape at the horizon met its own copy there, a streak.
#domain ui

Properties {
    _Across  ("The turntable from the middle, in pixels", float) = 0
    _Centre  ("The turntable from the top, in pixels", float) = 880
    _Eye     ("perspective() in pixels, and rotateX() in degrees", vec2) = (1500, 70)
    _Soft    ("How far out of focus the floor is, at the horizon and at the bottom, in pixels", vec2) = (0, 20)
    _Lean    ("How far below the horizon the world has fanned out to twice its size, in pixels", float) = 520
    _Depth   ("How much of what's below the horizon is laid on the floor. The rest is the hotbar and the hand", float) = 0.72
    _Tint    ("The glass", color) = #1c7488
}

const int TAPS = 16;

// The backdrop round a point, averaged over a disc: a spiral, so a few reads cover it evenly.
vec3 soft(in CgUiInput i, mat2 pixel, vec2 from, float radius) {
    vec3 sum = vec3(0.0);
    for (int k = 0; k < TAPS; k++) {
        float turn = float(k) * 2.39996;
        vec2 at = from + radius * sqrt((float(k) + 0.5) / float(TAPS)) * vec2(cos(turn), sin(turn));
        sum += textureLod(_MainTex, i.uv + pixel * (clamp(at, vec2(1.0), i.size - 1.0) - i.local), 0.0).rgb;
    }
    return sum / float(TAPS);
}

void surface(in CgUiInput i, inout CgUiSurface s) {
    float tilt = radians(_Eye.y);
    float horizon = _Centre - _Eye.x * cos(tilt) / sin(tilt);
    float below = i.local.y - horizon;
    // A pixel right and a pixel down in the backdrop. Measured before the branch: it compares neighbouring pixels, and
    // inside one the row along the horizon has none to compare with, which drew a dark line there at some window sizes
    mat2 pixel = mat2(cg_ui_uv_offset(i, vec2(1.0, 0.0)) - i.uv, cg_ui_uv_offset(i, vec2(0.0, 1.0)) - i.uv);
    if (below > 0.0) {
        float deep = i.size.y - horizon, near = clamp(below / deep, 0.0, 1.0);
        // A picture lying on the floor, joined to the wall along the horizon
        float fan = _Lean / (_Lean + below);
        float middle = i.size.x * 0.5 + _Across;
        vec2 from = vec2(middle + (i.local.x - middle) * fan, horizon + _Depth * (deep + _Lean) * below / (below + _Lean));
        vec3 seen = soft(i, pixel, from, mix(_Soft.x, _Soft.y, near));
        float light = dot(seen, vec3(0.3, 0.59, 0.11));
        // It starts as nothing at the horizon and builds fast, so the floor begins there with no line drawn
        float glass = smoothstep(0.0, 110.0, below);
        s.color.rgb = mix(seen, light * _Tint.rgb * 2.8, 0.52 * glass) * mix(1.0, 0.84, glass);
    }
}
