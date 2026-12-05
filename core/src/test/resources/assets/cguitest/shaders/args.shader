// MaterialArgumentsTest's: one property of each kind, a switched keyword, a one-of and a plain keyword.
#domain ui
Material { Primitive Element }

Keywords { GLOW ("Glows", switched)  SHAPE ("Shape") = SOFT | HARD  FIXED ("A material file's") }
Properties {
    _First  ("First colour", color) = (0.0, 0.0, 1.0, 1.0)
    _Speed  ("Speed", float) = 1
    _Offset ("Offset", vec2) = (2, 4)
    _Mask   ("Mask", sampler2D) = "white"
}

void surface(in CgUiInput i, inout CgUiSurface s) {
    s.color *= _First * texture(_Mask, i.param.xy + _Offset + _Speed);
}
