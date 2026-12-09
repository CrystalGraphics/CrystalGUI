// The ui-material-args gate's text material: one colour.
#domain ui
Material { Primitive Effect }

Properties { _Tint ("Tint", color) = (0.0, 1.0, 0.0, 1.0) }

void surface(in CgUiInput i, inout CgUiSurface s) {
    s.color = _Tint * i.color.a;
}
