#domain ui
#include "crystalgraphics:shaders/lib/noise.glsl"

void surface(in CgUiInput i, inout CgUiSurface s) {
    float spot = fbm4(i.local / 22.0);                              // blotches, 0 to 1
    float level = 0.5 + 0.35 * sin(CG_TIME * 6.2831853 / 3.36);     // sweeps up and down
    s.color = vec4(1.0, 1.0, 1.0, smoothstep(level - 0.04, level + 0.04, spot));
    s.premultiplied = false;
}
