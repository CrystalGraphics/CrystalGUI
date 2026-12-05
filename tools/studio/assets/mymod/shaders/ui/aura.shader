#domain ui
#include "crystalgraphics:shaders/lib/noise.glsl"

Properties {
    _Inner ("Inner colour", color) = (1.00, 0.82, 0.25, 1)
    _Outer ("Outer colour", color) = (1.00, 0.16, 0.45, 1)
    _Speed ("Speed", float) = 1
}

void surface(in CgUiInput i, inout CgUiSurface s) {
    float turn = CG_TIME * _Speed * 6.2831853 / 3.36;
    vec2 drift = vec2(cos(turn), sin(turn)) * 1.4;                  // the noise moves round in a circle
    float wisps = fbm4(i.local / 13.0 + drift) * 0.6 + fbm4(i.local / 6.0 - drift.yx) * 0.4;
    float flame = smoothstep(0.38, 0.68, wisps);

    vec2 p = i.local - i.size * 0.5;                                // from the middle
    float lights = pow(0.5 + 0.5 * cos(atan(p.y, p.x) * 2.0 - turn * 2.0), 6.0);   // two, going round

    float close = i.distance.w;                                     // 1 near the card, 0 at the far end
    vec3 colour = mix(_Outer.rgb, _Inner.rgb, smoothstep(0.3, 1.0, close + flame * 0.35));
    colour += lights * 0.5 + pow(flame, 5.0) * 0.3;
    s.color = vec4(colour, clamp(flame * 1.3 + close * 0.45 + lights * 0.6, 0.0, 1.0));
    s.premultiplied = false;
}
