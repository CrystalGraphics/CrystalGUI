#domain ui

void surface(in CgUiInput i, inout CgUiSurface s) {
    float d = length(i.local - i.size * 0.5);                       // CSS pixels from the middle
    float wave = 0.5 + 0.5 * cos(d * 0.25 - CG_TIME * 6.2831853 / 0.84);
    s.color = vec4(1.0, 1.0, 1.0, smoothstep(0.35, 0.65, wave));    // solid rings that spread outwards
    s.premultiplied = false;
}
