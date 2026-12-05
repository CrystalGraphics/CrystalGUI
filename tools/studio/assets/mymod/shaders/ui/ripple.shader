#domain ui
Properties { _Wave ("Wave", float) = 3 }
Material { Reach _Wave }

void surface(in CgUiInput i, inout CgUiSurface s) {
    float sideways = sin(i.local.y * 0.25 + CG_TIME * 4.0) * _Wave;   // up to _Wave CSS pixels
    s.color = texture(_MainTex, cg_ui_uv_offset(i, vec2(sideways, 0.0)));
}
