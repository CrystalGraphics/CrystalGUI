#domain ui

Properties {
    _Color ("Colour", color) = #58b8ff
}

// How far from the middle of a hexagon, 0.5 at its sides
float hexagon(vec2 p) {
    p = abs(p);
    return max(dot(p, vec2(0.5, 0.8660254)), p.x);
}

void surface(in CgUiInput i, inout CgUiSurface s) {
    float loop = CG_TIME / 3.36;
    float turn = loop * 6.2831853;

    vec2 q = i.local / 17.0;
    vec2 cell = vec2(1.0, 1.7320508);
    vec2 a = mod(q, cell) - cell * 0.5;
    vec2 b = mod(q - cell * 0.5, cell) - cell * 0.5;
    vec2 g = dot(a, a) < dot(b, b) ? a : b;                            // the nearest hexagon's middle
    vec2 id = floor((q - g) * 2.0 + 0.5);
    float lines = 1.0 - smoothstep(0.03, 0.09, 0.5 - hexagon(g));

    float d = length((i.local - i.size * 0.5) / (i.size * vec2(0.44, 0.47)));   // 1 on the dome's edge
    float dome = 1.0 - smoothstep(0.98, 1.02, d);
    float wave = pow(fract(d * 0.9 - loop), 5.0);                      // spreading outwards
    float spark = pow(max(sin(turn + fract(sin(dot(id, vec2(12.9, 78.2))) * 43758.5) * 6.2831853), 0.0), 12.0);

    float inside = dome * (lines * (0.18 + 0.8 * wave + 0.5 * d * d * d) + spark * 0.45 + 0.28 * d * d * d * d);
    float rim = exp(-abs(d - 1.0) * 22.0);
    float amount = clamp(inside + rim, 0.0, 1.0);
    s.color = vec4(mix(_Color.rgb, vec3(1.0), clamp(rim * 0.6 + lines * wave * 0.6, 0.0, 0.8)), amount);
    s.premultiplied = false;
}
