// The ui-material-precache gate's box material: a switched keyword and a one-of, six programs.
#domain ui
Material { Primitive Element }

Keywords { STRIPES ("Stripes", switched)  SHAPE ("Shape") = SOFT | HARD }

void surface(in CgUiInput i, inout CgUiSurface s) {
    float edge = i.param.x;
#ifdef SHAPE_SOFT
    edge = smoothstep(0.2, 0.8, edge);
#endif
#ifdef SHAPE_HARD
    edge = step(0.5, edge);
#endif
#ifdef STRIPES
    edge *= step(0.5, fract(i.param.y * 6.0));
#endif
    s.color *= vec4(edge, 0.6, 1.0 - edge, 1.0);
}
