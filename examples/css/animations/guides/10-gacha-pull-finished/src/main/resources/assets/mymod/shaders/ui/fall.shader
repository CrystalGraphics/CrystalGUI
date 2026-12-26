// assets/mymod/shaders/ui/fall.shader
#domain ui
#include "crystalgraphics:shaders/lib/noise.glsl"
#include "mymod:shaders/lib/tiers.glsl"

Properties {
    _Split ("From one light to ten", float) = 1      // 0 to 1
    _White ("How close the end is", float) = 0        // 0 to 1
    _Violet ("Violet instead of gold", float) = 0         // 0 or 1
}

// One comet, as a brush would paint it: a round head, and a tail of long strands that opens behind it.
// Every distance is measured from its curve or from its head, whichever is nearer, so its light has no edge
void comet(inout vec3 c, vec2 p, vec2 head, float size, float len, float seed, vec3 near, vec3 far, float thick, float on) {
    float t = CG_TIME, b = head.x - p.x, back = max(b, 0.0);
    float path = head.y - back * (0.10 + 0.05 * sin(seed * 3.1)) - back * back * 0.045
            + 0.030 * sin(back * 2.7 - t * 2.6 + seed * 2.1) * min(back * 1.4, 1.0);
    vec2 off = vec2(min(b, 0.0), p.y - path);
    float reach = length(off);
    float wide = size * (0.62 + 2.1 * sqrt(back / len) * (1.0 - 0.35 * back / (back + len)));
    float side = (p.y - path) / wide;

    // Its edge is torn, more and more towards the end
    float torn = (fbm4(vec2(back * 3.2 - t * 5.0, side * 1.5 + seed * 7.0)) - 0.5) * 1.5 * min(back * 2.2 / len, 1.0);
    float v = reach / wide + torn;
    float fade = exp(-back * (1.55 - 0.55 * thick) / len);
    float body = (1.0 - smoothstep(0.30, 1.05, v)) * fade;

    // Strands run the whole length, and gaps open between them
    float strand = fbm4(vec2(side * 2.4 + seed * 9.0, back * 0.9 - t * 2.4));
    float fine = fbm4(vec2(side * 6.5 + seed * 5.0, back * 1.5 - t * 3.6));
    float open = min(back * 2.6 / len, 1.0);
    float paint = mix(1.0, smoothstep(0.30, 0.62, strand) * 1.25 + 0.12, open * (0.85 - 0.45 * thick));

    vec3 colour = mix(near, far, smoothstep(0.0, 0.9, back / len));
    c += colour * exp(-reach / (size * 2.6)) * exp(-back * 1.9 / len) * 0.34 * on;                   // light in the air
    c = mix(c, colour, clamp(body * paint, 0.0, 1.0) * 0.92 * on);
    c += mix(colour, vec3(1.0), 0.45) * smoothstep(0.50, 0.74, fine) * body * open * 0.55 * on;       // bright threads
    float heart = exp(-v * v * 3.6) * exp(-back * 5.2 / len);
    c = mix(c, vec3(1.0), clamp(heart * 1.35, 0.0, 1.0) * on);                                        // white where it is hottest
}

void surface(in CgUiInput i, inout CgUiSurface s) {
    float ratio = i.size.x / i.size.y, t = CG_TIME;
    vec2 uv = i.param, p = vec2((uv.x - 0.5) * ratio, uv.y);
    p += vec2(sin(t * 27.0) + sin(t * 17.0), cos(t * 23.0)) * 0.0016;                                  // the camera shakes a little
    vec2 gold = vec2(0.30, 0.60);

    // Dusk above, and light coming up from below
    vec3 c = mix(vec3(0.105, 0.085, 0.36), vec3(0.24, 0.26, 0.80), smoothstep(-0.05, 0.62, uv.y));
    c = mix(c, vec3(0.50, 0.62, 1.0), smoothstep(0.52, 1.0, uv.y));
    c = mix(c, vec3(0.16, 0.30, 0.98), 0.62 * (1.0 - smoothstep(-0.95, 0.35, p.x)));
    float haze = fbm4(vec2(p.x * 0.9 + t * 0.5, (p.y - p.x * 0.12) * 3.2));
    c += vec3(0.20, 0.24, 0.62) * smoothstep(0.42, 0.80, haze) * 0.55;
    c = mix(c, vec3(1.0, 0.60, 0.72), 0.50 * exp(-pow(abs(p.y - 0.74) * 3.1, 2.0)) * smoothstep(-0.5, 0.75, p.x));
    // Far lights, drawn out by the speed
    for (int k = 0; k < 2; k++) {
        float f = float(k); vec2 q = vec2(p.x * 1.5 + t * (2.6 + f * 1.8), (p.y - p.x * 0.12) * (26.0 + f * 18.0)), id = floor(q);
        vec2 e = fract(q) - vec2(0.5, 0.3 + 0.4 * hash12(id + 4.0));
        c += vec3(0.75, 0.86, 1.0) * step(0.89, hash12(id + f * 9.0)) * exp(-e.x * e.x * 26.0 - e.y * e.y * 200.0) * 0.20;
    }

    // Nine beside it: seven blue, two violet. The far ones are small, and come first
    vec3 blue = vec3(0.10, 0.74, 1.0), deep = vec3(0.10, 0.25, 1.0), violet = vec3(0.78, 0.38, 1.0), plum = vec3(0.32, 0.16, 0.95);
    float o = _Split, u = smoothstep(0.0, 0.35, _Split);
    comet(c, p, gold + vec2(-0.92, -0.18) * o, 0.016, 0.62, 1.0, blue, deep, 0.0, u);
    comet(c, p, gold + vec2(-0.40, -0.47) * o, 0.022, 0.85, 2.0, blue, deep, 0.0, u);
    comet(c, p, gold + vec2(-0.70, -0.38) * o, 0.025, 0.90, 3.0, violet, plum, 0.0, u);
    comet(c, p, gold + vec2(-0.66,  0.10) * o, 0.022, 0.80, 4.0, blue, deep, 0.0, u);
    comet(c, p, gold + vec2(-1.02, 0.05) * o, 0.018, 0.70, 11.0, blue, deep, 0.0, u);
    comet(c, p, gold + vec2(-0.30, -0.31) * o, 0.036, 1.10, 5.0, blue, deep, 0.0, u);

    // The golden one, twice as large
    comet(c, p, gold + vec2(0.150, 0.012), 0.070, 1.60, 6.0, as_violet(vec3(1.0, 0.68, 0.16), _Violet), as_violet(vec3(1.0, 0.27, 0.42), _Violet), 1.0, 1.0);

    comet(c, p, gold + vec2(-0.52, -0.16) * o, 0.036, 1.10, 7.0, blue, deep, 0.0, u);
    comet(c, p, gold + vec2(-0.34,  0.17) * o, 0.038, 1.15, 8.0, violet, plum, 0.0, u);
    comet(c, p, gold + vec2(-0.78,  0.26) * o, 0.046, 1.20, 9.0, blue, deep, 0.0, u);

    c = c / (1.0 + max(max(c.r, c.g), c.b) * 0.12) * 1.12;
    c = mix(c, vec3(1.0, 0.985, 0.94) * 1.12, clamp(_White * (0.6 + 1.4 * exp(-distance(p, gold) * 1.2)), 0.0, 1.0));
    s.color = vec4(c + (hash12(i.local + t) - 0.5) / 255.0, 1.0) * i.color;
    s.premultiplied = false;
}
