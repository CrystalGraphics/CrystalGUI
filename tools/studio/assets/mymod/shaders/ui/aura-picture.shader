#domain ui
#include "crystalgraphics:shaders/lib/noise.glsl"

// For an outline, a fill or a shadow, which draw with the Effect primitive
Material { Primitive Effect }

Properties {
    _Inner ("Inner colour", color) = #1af2ff
    _Outer ("Outer colour", color) = #ff1ad9
    _Speed ("Speed", float) = 1
}

void surface(in CgUiInput i, inout CgUiSurface s) {
    float turn = CG_TIME * _Speed * 6.2831853 / 3.36;
    vec2 p = i.local - i.size * 0.5;                                    // from the middle
    float around = atan(p.y, p.x) / 6.2831853;                          // 0 to 1, round the card
    float close = i.distance.w;                                         // 1 beside the card, 0 at the far end

    vec2 drift = vec2(cos(turn), sin(turn)) * 1.6;                      // noise moving in a circle, so it loops
    float noise = fbm4(i.local / 12.0 + drift);
    float arcs = pow(1.0 - abs(noise - fbm4(i.local / 9.0 - drift.yx)), 12.0);    // thin crackling lines
    float tail = fract(around * 2.0 - turn / 6.2831853);                // 0 to 1, twice round the card
    float comet = pow(tail, 4.0) * smoothstep(1.0, 0.9, tail);          // two bright heads with long tails

    // the colour flows round the card, and burns towards white where it is hottest
    vec3 colour = mix(_Outer.rgb, _Inner.rgb, 0.5 + 0.5 * sin(around * 12.566371 - turn + noise * 4.0));
    float hot = pow(close, 5.0) * 0.4 + arcs * 0.45 + comet * close * 0.7;
    colour = colour * (1.15 + comet * 0.6) + hot * 0.55;

    s.color = vec4(colour, clamp(close * 0.9 + comet * 0.9 + arcs, 0.0, 1.0));
    s.premultiplied = false;
}
