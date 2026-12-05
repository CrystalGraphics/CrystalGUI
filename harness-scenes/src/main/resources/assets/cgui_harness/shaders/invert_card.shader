// The ui-material-filters gate: the picture's colours inverted, a second material to change to.
#domain ui
Material { Primitive Element }

Keywords { GREY ("Half grey instead") }

void surface(in CgUiInput i, inout CgUiSurface s) {
    vec4 t = texture(_MainTex, i.uv);
#ifdef GREY
    s.color = vec4(vec3(0.5 * t.a), t.a);
#else
    s.color = vec4(t.a - t.rgb, t.a);
#endif
}
