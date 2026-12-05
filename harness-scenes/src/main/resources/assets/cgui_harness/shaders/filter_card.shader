// The ui-material-filters gate: the picture read _Shift units to the right, tinted.
#domain ui
Material { Primitive Element  Reach _Reach }

Keywords { SWAP ("Red and blue swapped") }

Properties {
    _Tint  ("Tint", color) = (1.0, 1.0, 1.0, 1.0)
    _Shift ("Shift", float) = 0
    _Reach ("Reach", float) = 0
}

void surface(in CgUiInput i, inout CgUiSurface s) {
    s.color = texture(_MainTex, cg_ui_uv_offset(i, vec2(_Shift, 0.0))) * _Tint;
#ifdef SWAP
    s.color = s.color.bgra;
#endif
}
