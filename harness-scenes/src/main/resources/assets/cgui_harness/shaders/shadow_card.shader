// The ui-material-filters gate: a shadow in _Tint.
#domain ui
Material { Primitive Element }

Properties {
    _Tint ("Tint", color) = (1.0, 1.0, 1.0, 1.0)
}

void surface(in CgUiInput i, inout CgUiSurface s) {
    s.color *= _Tint;
}
