#domain ui
Material { Reach 3 }

void surface(in CgUiInput i, inout CgUiSurface s) {
    float sideways = sin(i.local.y * 0.25 + CG_TIME * 4.0) * 3.0;   // up to 3 CSS pixels
    s.color = texture(_MainTex, cg_ui_uv_offset(i, vec2(sideways, 0.0)));
}
