#domain ui

Properties {
    _First  ("First colour", color)  = #0dd9ff   // cyan: the wash and the light start here
    _Second ("Second colour", color) = #8540ff   // violet: both blend from cyan towards it
    _Third  ("Third colour", color)  = #ff33a1   // pink: mixed in over the other two
    _Inside ("Inside colour", color) = #0f121f   // near black: the card between the lights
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
    float near = cg_ui_edge_distance(i);                         // in from the border, round the card's
                                                                 // own border-radius, so CSS shapes the light
    float wide = max(cg_ui_edge_distance(i, 20.0, 6.0), 0.0);    // a rounder turn, for the soft light further in
    float turn = atan(p.y, p.x) / 6.2831853 - CG_TIME / 3.36;
    float light = 0.55 + 0.8 * pow(0.5 + 0.5 * cos(turn * 12.566371), 3.0);
    float glow = min((exp(-near / 1.5) + exp(-wide / 11.0) * 0.5) * light, 1.0);

    // New: the light changes colour as it goes round
    float c = 0.5 + 0.5 * cos(turn * 6.2831853);
    float d = 0.5 + 0.5 * sin(turn * 6.2831853);
    vec3 rim = mix(_First.rgb, _Second.rgb, c);
    rim = mix(rim, _Third.rgb, d * d);

    // Put together: a dark card with a little of the wash in it, and the light on top
    vec3 inside = _Inside.rgb + wash * 0.13;
    s.color = vec4(mix(inside, rim, glow) + pow(glow, 6.0) * 0.35, 1.0) * i.color;
    s.premultiplied = false;
}
