// assets/mymod/shaders/ui/plunge.shader
#domain ui
#include "crystalgraphics:shaders/lib/noise.glsl"
#include "mymod:shaders/lib/tiers.glsl"

Properties {
    _Time ("Seconds since it began", float) = 0
    _Violet ("Violet instead of gold", float) = 0         // 0 or 1
}

vec2 turned(vec2 p, float a) { float s = sin(a), c = cos(a); return vec2(p.x * c + p.y * s, -p.x * s + p.y * c); }

// One crystal that dives past: a long cut head, light streaming off it, and thin lines that trail along its sides.
// from and to are where its tip is as it comes and as it goes, lean is how far from straight down it flies
void dive(inout vec3 c, vec2 p, float start, float last, vec2 from, vec2 to, float lean, float size, float seed) {
    float k = (_Time - start) / last;
    if (k < -0.1 || k > 1.1) return;
    float t = CG_TIME;
    vec2 q = turned(p - mix(from, to, k), -lean * (1.0 - 0.45 * clamp(k, 0.0, 1.0))) / size;     // the tip is at 0, up is minus y
    float back = -q.y;
    float sway = sin(back * 0.6 + t * 5.0 + seed) * 0.018 * max(back - 1.5, 0.0);
    float x = q.x - sway, wide = 0.46 + 0.10 * max(back - 1.4, 0.0);
    float gone = exp(-max(back - 1.0, 0.0) * 0.17) * (1.0 - smoothstep(0.80, 1.05, k));
    if (back > -0.6) {
        c += vec3(0.02, 0.20, 0.95) * exp(-x * x / (wide * wide * 6.5)) * gone * smoothstep(-0.6, 0.8, back) * 0.62;
        float flow = value_noise(vec2(x * 4.0 / wide + seed, back * 0.45 - t * 6.0)) * 0.65 + value_noise(vec2(x * 9.0 / wide + seed, back * 0.8 - t * 9.0)) * 0.35;
        float in_it = 1.0 - smoothstep(0.75, 1.10, abs(x) / wide);
        c = mix(c, vec3(0.20, 0.66, 1.0), in_it * gone * smoothstep(0.30, 0.56, flow) * smoothstep(0.7, 1.8, back) * 0.85);
        float core = exp(-x * x / 0.075) * exp(-max(back - 0.9, 0.0) * 0.22) * smoothstep(0.4, 1.0, back);
        c = mix(c, vec3(0.66, 0.95, 1.0), clamp(core * 1.15, 0.0, 1.0));
        // The lines that trail: bright edges of the light round it
        float bow = 0.44 + 0.075 * back + 0.07 * sin(back * 1.1 - t * 5.0 + seed);
        float line = exp(-pow(abs(abs(x) - bow * smoothstep(0.6, 2.2, back)) / 0.055, 1.6)) * gone * smoothstep(1.4, 2.6, back);
        c += vec3(0.16, 0.66, 1.0) * line * 0.62;
    }
    // The head: six sides, longer behind than in front
    float half_w = back < 0.75 ? 0.33 * pow(max(back, 0.0) / 0.75, 0.85) : 0.33 - 0.17 * (back - 0.75) / 1.05;
    float cut = max(abs(q.x) - half_w, back - 1.8);
    if (back < 0.0) cut = length(q);
    c += vec3(0.10, 0.55, 1.0) * exp(-max(cut, 0.0) * 3.2) * 0.85;
    if (back > 0.0) {
        float side = q.x + 0.10 * (back - 0.5);
        vec3 face = side > 0.0 ? vec3(0.88, 0.98, 1.0) : vec3(0.98, 1.0, 1.0);
        if (back < 0.75) face = side > 0.0 ? vec3(0.94, 1.0, 1.0) : vec3(0.84, 0.97, 1.0);
        c = mix(c, face, 1.0 - smoothstep(-0.06, 0.05, cut));
    }
}

void surface(in CgUiInput i, inout CgUiSurface s) {
    float ratio = i.size.x / i.size.y, t = CG_TIME;
    vec2 p = vec2((i.param.x - 0.5) * ratio, i.param.y);
    vec3 c = air(i.param.y * 1.02);
    float warm = smoothstep(1.42, 1.80, _Time);
    vec2 gold = mix(vec2(0.24, -0.16), vec2(0.075, 0.68), 1.0 - pow(1.0 - clamp((_Time - 0.98) / 0.92, 0.0, 1.0), 1.55));
    c = mix(c, mix(vec3(0.24, 0.08, 0.17), vec3(0.42, 0.27, 0.56), i.param.y), warm * 0.90);

    // The blue ones, the far ones first
    dive(c, p, -0.22, 1.05, vec2(0.62, -0.10), vec2(1.02, 0.52), 0.52, 0.090, 2.0);
    dive(c, p, -0.10, 1.10, vec2(-0.90, -0.02), vec2(-0.60, 1.40), 0.46, 0.098, 5.0);
    dive(c, p,  0.10, 1.20, vec2(-0.62, -0.10), vec2(-0.22, 1.02), 0.30, 0.078, 1.0);
    dive(c, p, -0.30, 1.35, vec2(-0.42, -0.06), vec2(0.62, 1.10), 0.62, 0.128, 3.0);
    dive(c, p, -0.20, 1.20, vec2(-0.72, -0.12), vec2(0.02, 1.16), 0.50, 0.146, 4.0);
    dive(c, p,  0.42, 1.12, vec2(-0.46, -0.14), vec2(-0.28, 1.24), 0.20, 0.098, 7.0);
    dive(c, p,  0.72, 1.35, vec2(-0.66, -0.16), vec2(-0.42, 0.78), 0.26, 0.120, 8.0);

    // The golden one comes last, and fills everything
    if (_Time > 0.9) {
        float grow = 0.40 + 1.05 * smoothstep(1.0, 1.95, _Time), size = 0.105 * grow;
        vec2 d = p - gold; float r = length(d);
        float glare = 0.55 + 0.75 * grow;
        c = mix(c, vec3(1.0, 0.74, 0.32), clamp(exp(-r * 5.2 / glare) * 1.25, 0.0, 1.0));
        c += vec3(0.50, 0.24, 0.16) * exp(-r * r * 8.0 / glare) * 0.35;
        vec2 q = turned(d, -0.36) / size; float back = -q.y;
        float wide = 0.55 + 0.27 * max(back, 0.0);
        if (back > -0.4) {
            float x = q.x / wide, flow = fbm4(vec2(x * 2.3 + 4.0, back * 0.32 - t * 5.5));
            float in_it = (1.0 - smoothstep(0.62, 1.10, abs(x) + (flow - 0.5) * 0.55)) * smoothstep(-0.4, 0.4, back);
            vec3 fire = mix(vec3(1.0, 0.62, 0.26), vec3(1.0, 0.90, 0.48), smoothstep(0.34, 0.60, flow));
            c += vec3(0.90, 0.36, 0.08) * exp(-x * x * 0.75) * smoothstep(-0.4, 1.0, back) * 0.45;
            c = mix(c, fire, in_it * 0.92);
            c = mix(c, vec3(1.0, 0.985, 0.86), clamp(exp(-x * x * 2.6) * smoothstep(0.36, 0.62, flow + 0.20 - back * 0.010) * in_it * 1.2, 0.0, 1.0));
            for (int k = 0; k < 4; k++) {
                float f = float(k), at = (f < 2.0 ? -1.0 : 1.0) * (1.02 + 0.24 * mod(f, 2.0)) + 0.035 * sin(back * 1.3 - t * 8.0 + f * 2.0);
                c += vec3(1.0, 0.78, 0.46) * exp(-pow(abs(x - at) * wide / 0.045, 1.5)) * smoothstep(0.2, 1.4, back) * 0.65;
            }
        }
        float four = pow(abs(d.x) * 0.92, 0.66) + pow(abs(d.y), 0.66);
        c = mix(c, vec3(1.0, 0.995, 0.92), clamp((1.0 - smoothstep(0.0, pow(0.175 * grow, 0.66), four)) * 1.7 + exp(-r * r * 190.0 / (grow * grow)) * 1.3, 0.0, 1.0));
        c += vec3(1.0, 0.70, 0.30) * exp(-pow(abs(d.y) / 0.0042, 1.3)) * exp(-pow(abs(d.x) / (0.27 * glare), 1.6)) * 1.1;
    }
    c = as_violet(c, _Violet);
    float white = smoothstep(1.90, 2.10, _Time);
    c = mix(c, vec3(1.0, 0.93, 0.90), smoothstep(1.80, 2.0, _Time) * exp(-distance(p, gold) * (1.6 - 1.6 * white)));
    c = mix(c, vec3(1.0, 0.99, 0.96), white);
    s.color = vec4(c + (hash12(i.local + t) - 0.5) / 255.0, 1.0) * i.color;
    s.premultiplied = false;
}
