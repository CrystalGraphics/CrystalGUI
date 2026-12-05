// The ui-material-args gate's box material: a colour, a number, a sampler and a switched keyword.
#domain ui
Material { Primitive Element }

Keywords { HALF ("Half", switched) }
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
    s.color *= colour;
}
