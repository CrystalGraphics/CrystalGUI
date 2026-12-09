#domain ui
#include "crystalgraphics:shaders/lib/noise.glsl"

// For an outline, a fill or a shadow, which draw with the Effect primitive
Material { Primitive Effect }

// Flames licking up from the letters, in a fill, an outline or a shadow alike. close is the layer's coverage
// (CgUiInput.distance.w): 1 on a fill or outline, and in a shadow 1 at the letter's edge falling to 0 at its far end, so
// the same flames fill the letters and burn away round them. The noise scrolls upward, two phases crossfaded so the
// loop of CG_TIME's 3.36 s has no jump; fire is hottest at the word's foot.
void surface(in CgUiInput i, inout CgUiSurface s) {
    vec2 run = cg_text_run_uv(i.param);                 // 0 to 1 across the whole text, y down
    float close = i.distance.w;
    float u = fract(CG_TIME / 3.36 * 3.0);
    vec2 p = vec2(run.x * 14.0, run.y * 2.6);
    float n = mix(fbm4(p + vec2(0.0, u * 1.6)), fbm4(p + vec2(0.0, (u - 1.0) * 1.6)), u);
    vec2 tp = p * vec2(2.2, 1.5) + vec2(n * 1.5, 0.0);
    float tongues = mix(fbm4(tp + vec2(0.0, u * 2.0)), fbm4(tp + vec2(0.0, (u - 1.0) * 2.0)), u);
    float f = close * 0.85 + (n - 0.5) * 2.0 + (tongues - 0.5) * 0.8 + (run.y - 0.5) * 0.5 - 0.15;
    vec3 c = mix(vec3(0.45, 0.02, 0.0), vec3(1.0, 0.25, 0.0), smoothstep(0.0, 0.45, f));
    c = mix(c, vec3(1.0, 0.68, 0.08), smoothstep(0.6, 1.1, f));
    c = mix(c, vec3(1.0, 0.95, 0.75), smoothstep(1.3, 1.8, f));
    float alpha = max(smoothstep(0.0, 0.07, f), smoothstep(0.85, 1.0, close));
    s.color = vec4(c, alpha) * i.color;
}
