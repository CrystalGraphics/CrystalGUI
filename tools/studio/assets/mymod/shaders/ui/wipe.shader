#domain ui

Properties {
    _To       ("To", sampler2D) = "black"
    _Progress ("Progress", float) = 0
}

void surface(in CgUiInput i, inout CgUiSurface s) {
    float edge = i.uv.x + i.uv.y * 0.25;                          // a line that leans
    if (edge < _Progress * 1.25) s.color = texture(_To, i.uv);
}
