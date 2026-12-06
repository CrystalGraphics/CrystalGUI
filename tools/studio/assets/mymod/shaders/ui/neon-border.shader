#domain ui

Properties {
    _First  ("First colour", color)  = #0dd9ff   // cyan
    _Second ("Second colour", color) = #8540ff   // violet
    _Third  ("Third colour", color)  = #ff33a1   // pink
    _Inside ("Inside colour", color) = #0f121f   // near black: between the two lines of light
    _Width  ("Border width", float)  = 16        // the same as the border's, in CSS pixels
}

void surface(in CgUiInput i, inout CgUiSurface s) {
    // the wash, as in neon.shader
    float t = CG_TIME * 6.2831853 / 3.36;
    float a = 0.5 + 0.5 * sin(i.param.x * 3.0 + i.param.y * 2.0 + t);
    float b = 0.5 + 0.5 * sin(i.param.y * 3.0 - i.param.x * 2.0 - t);
    vec3 wash = mix(_First.rgb, _Second.rgb, a);
    wash = mix(wash, _Third.rgb, b * 0.7);

    // New: how far this pixel is from each edge of the border
    float outer = cg_ui_edge_distance(i);            // in from the outer edge, as in neon.shader
    float inner = max(_Width - outer, 0.0);          // in from the inner edge
    float near = min(outer, inner);                  // from whichever is closer

    // the light that runs round, as in neon.shader
    vec2 p = (i.param - 0.5) * i.size;
    float turn = atan(p.y, p.x) / 6.2831853 - CG_TIME / 3.36;
    float light = 0.55 + 0.8 * pow(0.5 + 0.5 * cos(turn * 12.566371), 3.0);
    float glow = min((exp(-near / 1.5) + exp(-near / 5.0) * 0.4) * light, 1.0);

    // the light's colour, as in neon.shader
    float c = 0.5 + 0.5 * cos(turn * 6.2831853);
    float d = 0.5 + 0.5 * sin(turn * 6.2831853);
    vec3 rim = mix(_First.rgb, _Second.rgb, c);
    rim = mix(rim, _Third.rgb, d * d);

    vec3 inside = _Inside.rgb + wash * 0.13;
    s.color = vec4(mix(inside, rim, glow) + pow(glow, 6.0) * 0.35, 1.0) * i.color;
    s.premultiplied = false;
}
