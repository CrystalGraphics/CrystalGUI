#domain ui

Properties {
    _Color ("Colour", color) = #6ff4ff
}

float glow(float d, float width) { return exp(-d * d / (width * width)); }

// The distance to the outline of a triangle with corners `size` from the middle
float triangle(vec2 p, float angle, float size) {
    float d = -1000.0;
    for (int k = 0; k < 3; k++) {
        float t = angle + float(k) * 2.0943951;
        d = max(d, dot(p, vec2(cos(t), sin(t))));
    }
    return abs(d - size * 0.5);
}

void surface(in CgUiInput i, inout CgUiSurface s) {
    float loop = CG_TIME / 3.36;
    float turn = loop * 6.2831853;
    vec2 p = i.local - i.size * 0.5;
    float size = min(i.size.x, i.size.y) * 0.46;
    float r = length(p);
    float around = atan(p.y, p.x) / 6.2831853;

    float lines = glow(r - size, 1.1) + glow(r - size * 0.78, 0.8) + glow(r - size * 0.34, 0.8);
    lines += glow(triangle(p, turn / 3.0, size * 0.78), 0.8);                 // two triangles, turning apart
    lines += glow(triangle(p, 1.0471976 - turn / 3.0, size * 0.78), 0.8);

    // marks between the two outer rings: every fourth is the same, and they move four places a loop
    float place = around * 20.0 - loop * 4.0;
    float mark = mod(floor(place), 4.0);
    vec2 in_mark = vec2(fract(place), (r - size * 0.82) / (size * 0.14));
    float inside = step(0.25, in_mark.x) * step(in_mark.x, 0.75) * step(0.0, in_mark.y) * step(in_mark.y, 1.0);
    float bits = step(0.45, fract(sin(mark * 12.9 + floor(in_mark.x * 6.0) * 7.7 + floor(in_mark.y * 3.0) * 3.1) * 43758.5));
    lines += inside * bits;

    float pulse = 0.85 + 0.15 * sin(turn * 2.0);
    float haze = glow(r - size, 7.0) * 0.35 + glow(r, size * 0.3) * 0.25;
    float amount = clamp((lines + haze) * pulse, 0.0, 1.0);
    s.color = vec4(mix(_Color.rgb, vec3(1.0), clamp(lines - 0.55, 0.0, 0.7)), amount);
    s.premultiplied = false;
}
