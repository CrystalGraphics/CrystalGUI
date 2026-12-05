// The ui-material-filters gate: an image change wiping in from the left.
#domain ui
Material { Primitive Element }

Properties {
    _To       ("To", sampler2D) = "black"
    _Progress ("Progress", float) = 0
}

void surface(in CgUiInput i, inout CgUiSurface s) {
    if (i.uv.x < _Progress) s.color = texture(_To, i.uv);
}
