// The ui-material-filters gate: the picture's colours inverted, a second material to change to.
#domain ui
Material { Primitive Element }

void surface(in CgUiInput i, inout CgUiSurface s) {
    vec4 t = texture(_MainTex, i.uv);
    s.color = vec4(t.a - t.rgb, t.a);
}
