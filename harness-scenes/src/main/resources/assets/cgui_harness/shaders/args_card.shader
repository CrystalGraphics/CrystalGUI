// The ui-material-args gate's box material: a colour, a number, a sampler, a switched keyword and a plain one.
#domain ui
Material { Primitive Element }

Keywords { HALF ("Half", switched)  RIGHT ("The right half alone") }
Properties {
    _Tint   ("Tint", color) = (0.0, 1.0, 0.0, 1.0)
    _Amount ("Amount", float) = 1
    _Map    ("Map", sampler2D) = "white"
}

void surface(in CgUiInput i, inout CgUiSurface s) {
    vec4 colour = vec4(_Tint.rgb * _Amount, 1.0) * texture(_Map, i.param.xy);
#ifdef HALF
    colour *= step(i.param.x, 0.5);
#endif
#ifdef RIGHT
    colour *= step(0.5, i.param.x);
#endif
    s.color *= colour;
}
