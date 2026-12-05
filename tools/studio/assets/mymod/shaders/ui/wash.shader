#domain ui

void surface(in CgUiInput i, inout CgUiSurface s) {
    float t = CG_TIME * 6.2831853 / 3.36;                       // once round every 3.36 seconds
    vec2 p = i.param;
    float a = 0.5 + 0.5 * sin(p.x * 3.0 + p.y * 2.0 + t);       // two slow waves, from 0 to 1
    float b = 0.5 + 0.5 * sin(p.y * 3.0 - p.x * 2.0 - t);
    vec3 colour = mix(vec3(0.10, 0.09, 0.22), vec3(0.10, 0.34, 0.45), a);    // navy to teal
    colour = mix(colour, vec3(0.45, 0.18, 0.42), b * 0.6);                   // with some plum
    s.color = vec4(colour, 1.0) * i.color;
    s.premultiplied = false;
}
