#domain ui

// The distance in from the border, with the corner rounded instead of a sharp turn.
// inset: how far from the left or right border, and from the top or bottom one
float roundedDistance(vec2 inset, float radius) {
    float gap = inset.x - inset.y;
    if (abs(gap) >= radius) return min(inset.x, inset.y);
    return (inset.x + inset.y + sqrt(2.0 * radius * radius - gap * gap)) * 0.5 - radius;
}

void surface(in CgUiInput i, inout CgUiSurface s) {
    vec2 p = (i.param - 0.5) * i.size;                          // from the middle, in CSS pixels
    vec2 inset = i.size * 0.5 - abs(p);                         // how far from each border
    float near = roundedDistance(inset, cg_ui_corner_radius(i));    // follows the card's border-radius
    float edge = exp(-near / 5.0);                              // 1 at the border, fading inwards
    float turn = atan(p.y, p.x) / 6.2831853 - CG_TIME / 3.36;   // the angle, turning with time
    float light = 0.15 + pow(0.5 + 0.5 * cos(turn * 12.566371), 6.0);        // two bright spots
    s.color = vec4(i.color.rgb, min(edge * light, 1.0) * i.color.a);
    s.premultiplied = false;
}
