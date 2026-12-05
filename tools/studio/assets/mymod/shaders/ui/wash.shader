#domain ui

Properties {
    _First  ("First colour", color)  = #1a1738   // navy
    _Second ("Second colour", color) = #1a5773   // teal
    _Third  ("Third colour", color)  = #732e6b   // plum
}

void surface(in CgUiInput i, inout CgUiSurface s) {
    float t = CG_TIME * 6.2831853 / 3.36;                       // once round every 3.36 seconds
    vec2 p = i.param;
    float a = 0.5 + 0.5 * sin(p.x * 3.0 + p.y * 2.0 + t);       // two slow waves, from 0 to 1
    float b = 0.5 + 0.5 * sin(p.y * 3.0 - p.x * 2.0 - t);
    vec3 colour = mix(_First.rgb, _Second.rgb, a);              // first to second
    colour = mix(colour, _Third.rgb, b * 0.6);                  // with some of the third
    s.color = vec4(colour, 1.0) * i.color;
    s.premultiplied = false;
}
