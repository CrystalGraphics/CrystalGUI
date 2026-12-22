// The V menu's room: a lit floor whose grid runs to the horizon, and the glow behind the fighter. The floor is
// seen exactly as .stage-floor's transform in status.css sees it, so its lines stay under the turntable.
#domain ui
Material { Primitive Element }

Keywords { GROUND ("Only the grid, to lie on a world's own ground", switched) }
Properties {
    _Turn    ("The floor's turn, in degrees", float) = 0
    _Across  ("The turntable from the middle, in pixels", float) = 0
    _Centre  ("The turntable from the top, in pixels", float) = 880
    _Eye     ("perspective() in pixels, and rotateX() in degrees", vec2) = (1500, 70)
    _Cell    ("A cell's side, in pixels", float) = 140
    _Night   ("The room's dark", color) = #020d14
    _Floor   ("The floor", color) = #052430
    _Haze    ("The light at the horizon", color) = #1c7488
    _Line    ("The grid's lines", color) = #7fe3f2
    _Reach   ("How far the grid's lines run before they fade, in pixels of floor", float) = 1500
    _Thin    ("How fast a line fades once it's thinner than a pixel: 1 as fast as it thins, less keeps it", float) = 1
    _World   ("How much of what's behind the room shows at the horizon, 0 to 1", float) = 0
    _Glass   ("And through the floor, which glass.shader makes look like glass", float) = 0
}

// Lines a fraction `width` of a cell wide, kept a pixel wide where they are thinner, and faded to their average
// where a cell is smaller than a pixel: no shimmer at the horizon.
float grid(vec2 cell, vec2 width, float thin) {
    vec2 pixel = max(fwidth(cell), vec2(1e-6));
    vec2 drawn = clamp(width, pixel, vec2(0.5));
    vec2 soft = pixel * 1.2;
    vec2 off = abs(fract(cell - 0.5) - 0.5) * 2.0;
    vec2 line = smoothstep(drawn + soft, drawn - soft, off) * pow(clamp(width / drawn, 0.0, 1.0), vec2(thin));
    line = mix(line, width, clamp(pixel * 2.0 - 1.0, 0.0, 1.0));
    return line.x + line.y - line.x * line.y;
}

void surface(in CgUiInput i, inout CgUiSurface s) {
    vec2 at = i.local - vec2(i.size.x * 0.5 + _Across, _Centre);
    float tilt = radians(_Eye.y), turn = radians(_Turn);
    float horizon = -_Eye.x * cos(tilt) / sin(tilt);

    // The wall of light the floor runs into: brightest behind the fighter, dark overhead and to the sides
    float up = max(horizon - at.y, 0.0);
    float side = at.x / 980.0;
    float spread = exp(-side * side);
    vec3 far = mix(_Floor.rgb, _Haze.rgb, 0.25 + 0.75 * spread);
    vec3 colour = mix(_Night.rgb, far, exp(-up / 210.0));
    // The room is solid underfoot, and dissolves into the world with distance: most at the horizon, less overhead
    float open = _World * (0.4 + 0.6 * exp(-up / 260.0));

    // Clamped just below the horizon, so the lines' widths there never divide by nothing
    float below = max(at.y - horizon, 0.5);
    float y = horizon + below;
    float forward = y * _Eye.x / (_Eye.x * cos(tilt) + y * sin(tilt));
    float across = at.x * (_Eye.x - forward * sin(tilt)) / _Eye.x;
    vec2 ground = vec2(across * cos(turn) + forward * sin(turn), forward * cos(turn) - across * sin(turn));
    float away = length(vec2(across, forward));

    float lines = 0.75 * grid(ground / _Cell, vec2(0.016), _Thin) + 0.25 * grid(ground / _Cell * 2.0, vec2(0.02), 1.0);
#ifdef GROUND
    float seen = step(horizon, at.y) * lines * (0.12 + 0.7 * exp(-away / 1100.0)) * exp(min(forward, 0.0) / 4200.0)
            / (1.0 + max(forward, 0.0) / 420.0);
    float ring = exp(-away / 420.0) * step(horizon, at.y);
    s.premultiplied = false;
    s.color = vec4(mix(_Line.rgb, _Haze.rgb, ring * (1.0 - lines)), clamp(seen + 0.45 * ring, 0.0, 1.0));
#else
    if (at.y > horizon) {
        // Light falls on the turntable and spreads from it; the lines nearest the eye are the quietest
        float pool = exp(-away / 620.0);
        float near = 1.0 / (1.0 + max(forward, 0.0) / 420.0);
        vec3 lit = _Floor.rgb * (0.45 + 0.5 * spread) + _Haze.rgb * 0.95 * pool * near;
        float fog = 1.0 - exp(-max(-forward, 0.0) / 5200.0);
        float clear = exp(-max(-forward, 0.0) / (_Reach * 3.47));
        colour = mix(lit, far, fog) + _Line.rgb * lines * (0.16 + 0.55 * exp(-away / _Reach)) * near * clear;
        open = mix(_Glass * (1.0 - 0.75 * pool), _World, smoothstep(1200.0, 12000.0, -forward));
        open *= 1.0 - 0.8 * clamp(lines * 2.5, 0.0, 1.0) * clear;
    }

    // Under a step of eight-bit colour, so the long fades don't band
    colour += (fract(sin(dot(i.local, vec2(12.9898, 78.233))) * 43758.5453) - 0.5) / 255.0;
    // The light at the horizon stays, so the fighter keeps a glow behind them and the floor an end
    float off = (at.y - horizon) / 150.0;
    float glow = spread * exp(-off * off);
    s.premultiplied = false;
    s.color = vec4(colour + _World * 0.18 * glow * _Haze.rgb, 1.0 - open * (1.0 - 0.34 * glow));
#endif
}
