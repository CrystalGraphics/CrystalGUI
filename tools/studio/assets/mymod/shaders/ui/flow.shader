#domain ui

// For an outline, a fill or a shadow, which draw with the Effect primitive
Material { Primitive Effect }

void surface(in CgUiInput i, inout CgUiSurface s) {
    vec2 p = i.param - 0.5;
    float around = atan(p.y, p.x) / 6.2831853;                         // 0 to 1, round the picture
    float hue = around * 2.0 - CG_TIME / 3.36;                         // turning with time
    vec3 colour = 0.55 + 0.45 * cos(6.2831853 * (hue + vec3(0.0, 0.33, 0.67)));
    s.color = vec4(colour, 1.0);
    s.premultiplied = false;
}
