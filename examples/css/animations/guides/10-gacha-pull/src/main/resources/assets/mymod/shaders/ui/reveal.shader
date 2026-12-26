// assets/mymod/shaders/ui/reveal.shader
#domain ui
#include "crystalgraphics:shaders/lib/noise.glsl"
#include "mymod:shaders/lib/tiers.glsl"

Properties {
    _Pale   ("The tier's palest colour", color) = #9fe6ff
    _Deep   ("Its deepest", color) = #3a46ff
    _Aura   ("The colour it fills the room with", color) = #2c5fe6
    _First  ("Seconds since the first burst", float) = -1
    _Second ("Seconds since the second", float) = -1
    _Size   ("How large the bursts are", float) = 1
    _Splash ("The paint behind the prize", float) = 1
    _Fire   ("Whether the second burst burns", float) = 0
    _Bloom  ("Whether the shards gather into a flower", float) = 0
}

// One cut splinter of light, pointed at both ends and thickest near the front. Paints it over c
void shards(inout vec3 c, vec2 p, float t, float many, float seed) {
    if (t <= 0.0 || t > 1.3) return;
    float cell = 6.2831853 / many, mine = floor(atan(p.y, p.x) / cell);
    for (int j = -1; j <= 1; j++) {
        float k = mod(mine + float(j) + many, many);
        vec2 h = two(vec2(k, seed)), g = two(vec2(k, seed + 5.0));
        float a = (k + 0.5 + (h.x - 0.5) * 0.9) * cell, go = 1.0 - exp(-t * (2.7 + 1.5 * h.y));
        float life = 0.48 + 0.62 * g.y, left = smoothstep(0.0, 0.05, t) * (1.0 - smoothstep(life * 0.60, life, t));
        float len = (0.15 + 0.21 * h.y) * (0.60 + 0.80 * go), wide = len * (0.050 + 0.075 * g.x) * left;
        vec2 u = vec2(cos(a), sin(a)), d = p - u * (0.205 + 0.09 * g.x + (0.34 + 0.44 * h.x) * go + 0.03 * t);
        float lean = a + (g.y - 0.5) * 0.34; u = vec2(cos(lean), sin(lean));
        float x = dot(d, u) / len + 0.5, y = (d.x * u.y - d.y * u.x) / max(wide, 0.0001);
        if (x <= 0.0 || x >= 1.0 || left <= 0.0) continue;
        float w = x < 0.64 ? pow(x / 0.64, 1.35) : pow((1.0 - x) / 0.36, 0.8);
        w -= 0.45 * value_noise(vec2(x * 13.0, k * 3.0 + sign(y))) * (1.0 - x) * step(0.05, w);
        float on = 1.0 - smoothstep(w - 0.10, w + 0.10, abs(y));
        vec3 face = mix(mix(vec3(1.0), _Pale.rgb, 0.55), _Pale.rgb, step(0.0, y));
        face = mix(face, _Deep.rgb, smoothstep(0.35, 0.95, x + (h.x - 0.62) * 1.3) * step(0.52, h.x));
        c = mix(c, face, on * mix(0.25, 1.0, smoothstep(0.0, 0.42, x)));
    }
}

// A ring of ice petals. They rush in and close round the shadow, tighten, and open for good with the second burst
void petals(inout vec3 c, vec2 p, float one, float two_, float many, float seed, float far, float size, float dim) {
    float turn = 0.05 * CG_TIME * (seed > 4.0 ? -1.0 : 1.0) + 0.9 * exp(-one * 3.2), cs = cos(turn), sn = sin(turn);
    p = vec2(p.x * cs + p.y * sn, -p.x * sn + p.y * cs);
    float cell = 6.2831853 / many, mine = floor(atan(p.y, p.x) / cell), open = two_ > 0.0 ? 1.0 - exp(-two_ * 9.0) * cos(two_ * 13.0) : 0.0;
    for (int j = -1; j <= 1; j++) {
        float k = mod(mine + float(j) + many, many); vec2 h = two(vec2(k, seed));
        float a = (k + 0.5) * cell, come = clamp((one - 0.10 * h.x) / 0.40, 0.0, 1.0), in_ = 1.0 - pow(1.0 - come, 3.0);
        float at = mix(1.35, far, in_) - 0.022 * smoothstep(0.55, 1.20, one) * (1.0 - open) + 0.085 * open;
        float len = size * (0.88 + 0.24 * h.y) * (1.0 + 0.28 * open), wide = len * mix(0.13, 0.25, open);
        vec2 u = vec2(cos(a), sin(a)), d = p - u * at;
        float x = dot(d, u) / len + 0.5, y = (d.x * u.y - d.y * u.x) / wide;
        if (x <= 0.0 || x >= 1.0 || come <= 0.0) continue;
        float w = x < 0.42 ? pow(x / 0.42, 0.75) : pow((1.0 - x) / 0.58, 0.85), on = 1.0 - smoothstep(w - 0.05, w + 0.05, abs(y));
        float lit = 0.5 + 0.5 * sin(CG_TIME * 1.6 + k * 2.4);
        // Cut into four faces, with a bright spine and rim
        vec3 face = y > 0.0 ? mix(_Deep.rgb, _Aura.rgb, 0.35 + 0.4 * step(0.42, x)) : mix(_Aura.rgb, _Pale.rgb, 0.45 + 0.35 * step(0.42 + 0.3 * y, x));
        face = mix(face, _Pale.rgb, 0.22 * lit * smoothstep(0.3, 1.0, x)) * mix(0.55, 1.0, smoothstep(0.0, 0.55, x));
        face = mix(face, vec3(1.0), 0.85 * exp(-abs(y) * 26.0) + 0.70 * smoothstep(w - 0.16, w - 0.02, abs(y)));
        c = mix(c, face * dim * mix(0.80, 1.12, open), on * 0.94);
    }
}

void surface(in CgUiInput i, inout CgUiSurface s) {
    float ratio = i.size.x / i.size.y, t = CG_TIME;
    vec2 uv = i.param, p = vec2((uv.x - 0.5) * ratio, uv.y - 0.5);
    float one = _First, two_ = max(_Second, 0.0), r = length(p);
    vec2 aim = p / max(r, 0.0001);

    // A dark hall, out of focus: pillars, a lamp somewhere behind, and dust
    float pillars = value_noise(vec2(p.x * 7.0, 2.0)) * 0.6 + value_noise(vec2(p.x * 17.0, 9.0)) * 0.4, shelves = value_noise(vec2(p.x * 3.0, p.y * 9.0));
    vec3 c = mix(vec3(0.115, 0.120, 0.170), vec3(0.150, 0.165, 0.235), pillars * 0.7 + shelves * 0.3) * (1.0 - 0.38 * smoothstep(0.35, 1.0, r));
    float middle = exp(-p.x * p.x * 9.0);
    c += vec3(0.24, 0.120, 0.075) * middle * smoothstep(0.42, -0.45, p.y) * (0.45 + 0.75 * shelves);
    c += vec3(0.55, 0.22, 0.08) * exp(-dot(p - vec2(-0.07, -0.41), p - vec2(-0.07, -0.41)) * 170.0) * 0.8;
    for (int k = 0; k < 9; k++) {
        vec2 h = two(vec2(float(k), 61.0)); float e = length(p - vec2((h.x - 0.5) * 1.8, h.y - 0.5) - vec2(0.02 * sin(t * 0.2 + h.y * 9.0), 0.0)) / (0.022 + 0.020 * h.x);
        c += mix(vec3(0.10, 0.16, 0.30), vec3(0.24, 0.13, 0.22), h.y) * (1.0 - smoothstep(0.85, 1.05, e)) * 0.30;
    }

    // Burst one. The room fills with its colour, a soft wall of air goes out, then shards
    if (one > 0.0) {
        float fill = smoothstep(0.0, 0.10, one) * (0.42 + 0.58 * exp(-max(one - 0.25, 0.0) * 2.4));
        float glow = exp(-r * r * 3.4 / (_Size * _Size)) * 1.05 + 0.42 * smoothstep(0.10, 0.62, p.y);
        c = mix(c, _Aura.rgb * (0.62 + 0.55 * middle * shelves), clamp(glow * fill, 0.0, 0.92));
        c += _Aura.rgb * _Pale.rgb * exp(-r * r * 13.0) * fill * 0.45;
        float at = (0.20 + 0.88 * (1.0 - exp(-one * 2.7))) * _Size, thick = 0.030 + 0.06 * one;
        float wall = smoothstep(at - thick * 2.4, at, r) * (1.0 - smoothstep(at, at + thick, r));
        c = mix(c, mix(_Aura.rgb, _Pale.rgb, 0.22) * 0.85, wall * (1.0 - smoothstep(0.18, 0.62, one)) * mix(0.38, 0.62, _Fire));
        // Long beams, for the largest one only
        float beam = pow(value_noise(aim * 6.0 + 20.0) * 0.55 + value_noise(aim * 15.0 + 40.0) * 0.45, 2.2) * 2.6;
        c += mix(_Aura.rgb, _Pale.rgb, 0.35) * beam * _Fire * exp(-r * 0.9) * smoothstep(0.0, 0.3, one) * (0.30 + 0.70 * exp(-max(one - 0.5, 0.0) * 1.7)) * 0.75;
        if (_Bloom > 0.5) {
            // It holds its breath: the light behind the bud grows, and thin cracks of it get out
            float held = smoothstep(0.45, 1.20, one) * (1.0 - smoothstep(0.0, 0.5, two_));
            c += mix(_Aura.rgb, _Pale.rgb, 0.6) * held * (exp(-r * r * 11.0) * 0.9 + 0.55 * pow(value_noise(aim * 19.0 + 3.0), 7.0) * 9.0 * exp(-r * 2.4));
            petals(c, p, one - 0.07, two_, 14.0, 7.0, 0.415, 0.30, 0.62);
            petals(c, p, one, two_, 11.0, 2.0, 0.335, 0.27, 1.0);
        } else {
            shards(c, p / _Size, one, 31.0, 3.0);
            shards(c, p / (_Size * 0.82), one - 0.03, 23.0, 12.0);
        }
        // Sparkles with four points
        for (int k = 0; k < 22; k++) {
            vec2 h = two(vec2(float(k), 81.0)); float a = h.x * 6.2831853, go = 1.0 - exp(-one * 3.0), live = 1.0 - smoothstep(0.35 + 0.5 * h.y, 0.6 + 0.9 * h.y, one);
            vec2 q = abs(p - vec2(cos(a), sin(a)) * (0.10 + (0.25 + 0.55 * h.y) * go) * _Size) / ((0.005 + 0.010 * h.y) * live + 0.0001);
            c += mix(vec3(1.0), _Pale.rgb, 0.4) * (1.0 - smoothstep(0.0, 1.0, pow(q.x, 0.55) + pow(q.y, 0.55))) * live;
        }
    }

    // Burst two, behind the prize: rays that rush outwards, and fire in them
    if (_Second > 0.0) {
        float out_ = exp(-two_ * mix(3.6, 2.1, _Fire)), hole = smoothstep(0.17, 0.44, r);
        float rush = value_noise(aim * 12.0 + vec2(0.4, 0.7) * (r * 0.9 - two_ * 3.4)) * 0.6 + value_noise(aim * 26.0 + 5.0) * 0.4;
        c = mix(c, mix(_Aura.rgb, _Pale.rgb, smoothstep(0.45, 0.80, rush)) * 1.1, hole * smoothstep(0.26, 0.62, rush) * out_ * 0.95);
        float puff = fbm4(p * 2.6 - aim * two_ * 1.1 + 8.0);
        c = mix(c, mix(vec3(1.0, 0.40, 0.10), vec3(1.0, 0.88, 0.42), smoothstep(0.48, 0.64, puff)), _Fire * smoothstep(0.44, 0.56, puff) * smoothstep(0.12, 0.40, r) * out_);

        // The splash: torn white paint that stays
        float grow = 1.0 - exp(-two_ * 13.0), tear = fbm4(vec2(p.x + p.y * 0.5, p.y - p.x * 0.4) * vec2(11.0, 46.0)) - 0.5, reach = 0.150 + 0.050 * value_noise(aim * 2.2 + 31.0), best = reach - r;
        for (int k = 0; k < 9; k++) {
            vec2 h = two(vec2(float(k), 91.0)); float a = (float(k) + 0.8 * h.x) * 0.698; vec2 u = vec2(cos(a), sin(a));
            float x = dot(p, u), far = 0.29 + 0.23 * h.y, y = abs(p.x * u.y - p.y * u.x);
            if (x > 0.0) best = max(best, (0.030 + 0.075 * h.x) * (1.0 - x / far) * 1.8 - y);
        }
        float edge = best * grow + (grow - 1.0) * 0.3 + tear * 0.150 * smoothstep(0.08, 0.22, r);
        float on = smoothstep(-0.001, 0.003, edge);
        vec3 paint = mix(mix(vec3(1.0), _Pale.rgb, 0.20), mix(_Aura.rgb, vec3(0.62, 0.56, 0.72), 0.55), smoothstep(0.20, 0.40, r + tear * 0.1));
        c = mix(c, paint, on * _Splash * (1.0 - 0.45 * smoothstep(0.26, 0.48, r)));
        c += _Aura.rgb * exp(-r * r * 9.0) * 0.30 * grow * _Splash;
    }

    // Dust
    for (int k = 0; k < 2; k++) {
        float f = float(k), z = 13.0 + f * 12.0; vec2 w = p * z + vec2(f * 7.0, t * 0.10), id = floor(w);
        float l = length(fract(w) - 0.25 - 0.5 * two(id)) / z * 640.0;
        c += vec3(0.80, 0.88, 1.0) * step(0.86, hash12(id + 3.0)) * exp(-l * l) * (0.5 + 0.5 * sin(t * 1.3 + hash12(id) * 40.0)) * 0.7;
    }
    s.color = vec4(c + (hash12(i.local + t) - 0.5) / 255.0, 1.0) * i.color;
    s.premultiplied = false;
}
