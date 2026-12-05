#domain ui

Properties { _Size ("Size", float) = 6 }

void surface(in CgUiInput i, inout CgUiSurface s) {
    vec2 middle = (floor(i.local / _Size) + 0.5) * _Size;       // the middle of this pixel's block
    s.color = texture(_MainTex, cg_ui_uv_offset(i, middle - i.local));
}
