// The ui-material-precache gate's text material: its own switched keyword beside the Effect primitive's two.
#domain ui
Material { Primitive Effect }

Keywords { WAVES ("Waves", switched) }

void surface(in CgUiInput i, inout CgUiSurface s) {
    vec2 run = cg_text_run_uv(i.param);
#ifdef WAVES
    run.x += 0.1 * sin(run.y * 20.0);
#endif
    s.color = vec4(run.x, 0.8, 1.0 - run.x, 1.0) * i.color;
}
