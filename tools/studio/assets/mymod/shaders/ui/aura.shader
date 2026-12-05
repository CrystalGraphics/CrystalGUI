#domain ui

void surface(in CgUiInput i, inout CgUiSurface s) {
    float rings = 0.6 + 0.4 * sin(i.distance.x * 0.9 + CG_TIME * 4.0);  // rings that move outwards
    s.color = vec4(1.0, 0.78, 0.25, rings);
    s.premultiplied = false;
}
