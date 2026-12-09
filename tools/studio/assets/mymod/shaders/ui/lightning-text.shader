#domain ui
#include "crystalgraphics:shaders/lib/noise.glsl"

// For an outline, a fill or a shadow, which draw with the Effect primitive
Material { Primitive Effect }

// Lightning, in a fill, an outline or a shadow alike; close is the layer's coverage (CgUiInput.distance.w): 1 on a fill
// or outline, and in a shadow 1 at the letter's edge falling to 0 at its far end. Ten arcs, each struck anew 48 times a
// loop of CG_TIME's 3.36 s (about 14 a second) on its own path and fading within its strike, only some lit at once. An
// arc is a thin jagged line, a broad bend with a fine crackle on it, running across the word or down it, with a fork
// leaving it; a bright core in a tight glow, over a dark, mottled blue charge that is brightest beside the letter.
void surface(in CgUiInput i, inout CgUiSurface s) {
    vec2 run = cg_text_run_uv(i.param);                 // 0 to 1 across the whole text, y down
    float close = i.distance.w;
    float t = CG_TIME;
    float phase = fract(t / 3.36) * 48.0;
    vec2 q = vec2(run.x * 3.0, run.y);                  // in heights of the word, which is about three wide
    float cores = 0.0, glow = 0.0;
    for (int k = 0; k < 10; k++) {
        float fk = float(k);
        float local = phase + fk * 4.8;                 // each arc strikes on its own beat
        float strike = floor(mod(local, 48.0)) + fk * 17.0;
        float age = fract(local);
        float lit = step(0.5, hash12(vec2(strike, 1.3)));
        bool across = hash12(vec2(strike, 2.9)) > 0.5;
        float a = across ? q.x : q.y;
        float b = across ? q.y : q.x;
        float range = across ? 1.0 : 3.0;
        float centre = hash12(vec2(strike, 4.1)) * (across ? 3.0 : 1.0);
        float span = mix(0.5, 1.4, hash12(vec2(strike, 7.9)));
        float along = 1.0 - smoothstep(span * 0.55, span, abs(a - centre));
        float line = hash12(vec2(strike, 5.3)) * range;
        float bend = (value_noise(vec2(a * 3.2 + strike * 3.1, fk * 5.7)) - 0.5) * 0.5;
        float crackle = (value_noise(vec2(a * 17.0 + strike * 1.7, fk * 2.3)) - 0.5) * 0.1;
        float d = b - line - bend - crackle;
        // a fork leaving the arc at its centre, one side of it
        float side = hash12(vec2(strike, 8.7)) > 0.5 ? 1.0 : -1.0;
        float fork = d - side * max((a - centre) * side, 0.0) * 0.55
                - (value_noise(vec2(a * 22.0 + strike, fk * 9.1)) - 0.5) * 0.08;
        float on = lit * along * (1.0 - 0.55 * age);
        cores += on * (exp(-(d * d) / 0.00035) + 0.6 * exp(-(fork * fork) / 0.0003) * step(centre * side, a * side));
        glow += on * (exp(-abs(d) * 16.0) + 0.5 * exp(-abs(fork) * 20.0));
    }
    // the charge: a dark, mottled storm cloud whose pattern drifts round a circle so it closes with the loop
    float w = t / 3.36 * 6.2831853;
    float mottle = fbm4(vec2(run.x * 9.0, run.y * 3.5) + vec2(cos(w), sin(w)) * 0.7);
    vec3 charge = mix(vec3(0.01, 0.04, 0.3), vec3(0.06, 0.28, 0.95), smoothstep(0.25, 0.75, mottle)) * (0.25 + close * 0.75);
    vec3 c = charge + vec3(0.35, 0.65, 1.0) * glow * 0.55 + vec3(1.0) * cores;
    float alpha = clamp(close * 0.75 + (cores * 0.9 + glow * 0.45) * (0.35 + 0.65 * sqrt(close)), 0.0, 1.0);
    s.color = vec4(min(c, vec3(1.0)), max(alpha, smoothstep(0.85, 1.0, close))) * i.color;
}
