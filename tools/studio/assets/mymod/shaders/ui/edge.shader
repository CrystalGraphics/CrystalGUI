#domain ui

void surface(in CgUiInput i, inout CgUiSurface s) {
    float near = cg_ui_edge_distance(i);                        // CSS pixels in from the border, round the
                                                                // card's own border-radius
    float edge = exp(-near / 2.5);                              // 1 at the border, fading inwards
    vec2 p = (i.param - 0.5) * i.size;                          // from the middle, in CSS pixels
    float turn = atan(p.y, p.x) / 6.2831853 - CG_TIME / 3.36;   // the angle, turning with time
    float light = 0.15 + pow(0.5 + 0.5 * cos(turn * 12.566371), 6.0);        // two bright spots
    s.color = vec4(i.color.rgb, min(edge * light, 1.0) * i.color.a);
    s.premultiplied = false;
}
