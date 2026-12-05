#domain ui

Properties {
    _First  ("First colour", color)  = (0.05, 0.85, 1.00, 1)
    _Second ("Second colour", color) = (0.52, 0.25, 1.00, 1)
    _Third  ("Third colour", color)  = (1.00, 0.20, 0.63, 1)
}

// The distance in from the border, with the corner rounded instead of a sharp turn.
// inset: how far from the left or right border, and from the top or bottom one
float roundedDistance(vec2 inset, float radius) {
    float gap = inset.x - inset.y;
    if (abs(gap) >= radius) return min(inset.x, inset.y);
    return (inset.x + inset.y + sqrt(2.0 * radius * radius - gap * gap)) * 0.5 - radius;
}

void surface(in CgUiInput i, inout CgUiSurface s) {
    // From wash.shader: two slow waves, here in brighter colours
    float t = CG_TIME * 6.2831853 / 3.36;
    float a = 0.5 + 0.5 * sin(i.param.x * 3.0 + i.param.y * 2.0 + t);
    float b = 0.5 + 0.5 * sin(i.param.y * 3.0 - i.param.x * 2.0 - t);
    vec3 wash = mix(_First.rgb, _Second.rgb, a);                       // first to second
    wash = mix(wash, _Third.rgb, b * 0.7);                              // with the third

    // From edge.shader: the light round the edges
    vec2 p = (i.param - 0.5) * i.size;
    vec2 inset = i.size * 0.5 - abs(p);
    float near = roundedDistance(inset, cg_ui_corner_radius(i)); // follows the card's border-radius
    vec2 soft = i.size * 0.5 - sqrt(p * p + 144.0);              // as inset, with no sharp turn at the middle
    float wide = max(roundedDistance(soft, 40.0), 0.0);          // rounder, for the soft light further in
    float turn = atan(p.y, p.x) / 6.2831853 - CG_TIME / 3.36;
    float light = 0.55 + 0.8 * pow(0.5 + 0.5 * cos(turn * 12.566371), 3.0);
    float glow = min((exp(-near / 3.0) + exp(-wide / 22.0) * 0.5) * light, 1.0);

    // New: the light changes colour as it goes round
    float c = 0.5 + 0.5 * cos(turn * 6.2831853);
    float d = 0.5 + 0.5 * sin(turn * 6.2831853);
    vec3 rim = mix(_First.rgb, _Second.rgb, c);
    rim = mix(rim, _Third.rgb, d * d);

    // Put together: a dark card with a little of the wash in it, and the light on top
    vec3 inside = vec3(0.06, 0.07, 0.12) + wash * 0.13;
    s.color = vec4(mix(inside, rim, glow) + pow(glow, 6.0) * 0.35, 1.0) * i.color;
    s.premultiplied = false;
}
