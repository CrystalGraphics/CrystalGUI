#domain ui

Keywords {
    SHAPE ("Shape") = STRIPES | DOTS      // a list of choices: the first is used unless CSS picks another
    PULSE ("Pulse", switched)             // on or off: off unless CSS turns it on
}

void surface(in CgUiInput i, inout CgUiSurface s) {
#ifdef SHAPE_DOTS
    float shown = step(length(fract(i.local / 14.0) - 0.5), 0.3);          // a dot in each 14px square
#else
    float shown = step(0.5, fract((i.local.x + i.local.y) / 14.0));        // diagonal stripes
#endif
#ifdef PULSE
    shown *= 0.55 + 0.45 * sin(CG_TIME * 4.0);                             // fade in and out
#endif
    s.color = vec4(i.color.rgb, shown * i.color.a);
    s.premultiplied = false;
}
