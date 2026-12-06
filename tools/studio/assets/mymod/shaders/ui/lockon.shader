#domain ui

Properties {
    _Color ("Colour", color) = #ffd257
}

float line(float d, float half_width) { return 1.0 - smoothstep(half_width, half_width + 0.8, abs(d)); }

void surface(in CgUiInput i, inout CgUiSurface s) {
    float loop = CG_TIME / 3.36;
    float turn = loop * 6.2831853;
    vec2 p = i.local - i.size * 0.5;
    float r = length(p);
    float around = atan(p.y, p.x) / 6.2831853;

    vec2 q = abs(p) - (vec2(46.0, 38.0) + 5.0 * sin(turn * 2.0));      // a box that breathes
    float brackets = line(max(q.x, q.y), 1.4) * step(-14.0, q.x) * step(-14.0, q.y);   // only its corners
    float dashes = line(r - 26.0, 1.2) * step(0.4, fract((around + loop / 3.0) * 9.0));
    float ring = line(r - 17.0, 0.4) * step(0.5, fract((around - loop / 4.0) * 4.0));
    float cross = (line(p.x, 0.5) + line(p.y, 0.5)) * step(6.0, r) * step(r, 13.0);
    float dot_ = (1.0 - smoothstep(2.0, 3.0, r)) * (0.5 + 0.5 * sin(turn * 4.0));

    float down = fract(loop) * (i.size.y + 30.0) - i.local.y;          // a sweep, from the top down
    float sweep = down > 0.0 ? exp(-down / 9.0) * 0.55 : 0.0;

    float marks = clamp(brackets + dashes + ring + cross + dot_, 0.0, 1.0);
    s.color = vec4(_Color.rgb + sweep * 0.3, max(marks, sweep));
    s.premultiplied = false;
}
