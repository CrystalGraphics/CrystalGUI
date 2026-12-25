// assets/mymod/shaders/ui/comet.shader
#domain ui
#include "crystalgraphics:shaders/lib/noise.glsl"
#include "mymod:shaders/lib/tiers.glsl"

Properties {
    _Age   ("Seconds since it came", float) = 0
    _Gold  ("From blue to gold", float) = 0               // 0 to 1
    _Flare ("How large its star is", float) = 1
    _Ring  ("How far the rainbow has opened", float) = 0  // 0 to 1
    _Burst ("The explosion", float) = 0                   // 0 to 1
    _Violet ("Violet instead of gold", float) = 0         // 0 or 1
}

// Paints x over what is there. c.a is how much it covers
void over(inout vec4 c, vec3 x, float a) { c = c * (1.0 - a) + vec4(x, 1.0) * a; }

// Adds light, but less where it's already bright, so a white cloud behind it doesn't burn out
void light(inout vec4 c, vec3 x, float hides) { float a = min(max(max(x.r, x.g), x.b) * hides, 1.0); c = c * (1.0 - a) + vec4(x, a); }

void surface(in CgUiInput i, inout CgUiSurface s) {
    float t = CG_TIME;
    vec2 uv = i.param, p = vec2((uv.x - 0.5) * i.size.x / i.size.y, uv.y);
    vec4 c = vec4(0.0);
    vec2 head = vec2(0.074 + 0.03 * exp(-_Age * 2.4), 0.548 + 0.06 * exp(-_Age * 3.0));
    vec2 d = p - head;
    float r = length(d), turn = atan(d.y, d.x), gold = _Gold;
    vec2 aim = d / max(r, 0.0001);

    // The tail: a flat, painted fan. Its bands keep their angle all the way out
    vec2 way = vec2(-cos(0.567), -sin(0.567));                           // up and to the left
    float along = dot(d, way), side = d.x * way.y - d.y * way.x;          // side is positive below the tail
    if (along > 0.0) {
        float wide = 0.0075 + 0.172 * pow(along, 1.42);
        float v = side / wide, blur = 0.05 + 0.05 * along;
        float slow = t * 0.55;
        float bands = value_noise(vec2(v * 1.9 + 5.3 + slow * 0.35, along * 0.55 - slow)) * 0.62 + value_noise(vec2(v * 4.6 + slow * 0.5, along * 0.8 - slow * 1.6)) * 0.38;
        float inside = (1.0 - smoothstep(1.0 - blur, 1.0 + blur, abs(v)));
        // Deep light under it
        float under = 1.0 - smoothstep(0.7, 2.7, abs(v - 0.55));
        over(c, vec3(0.055, 0.065, 0.62), under * smoothstep(0.10, 0.55, along) * 0.72 * mix(1.0, 0.75, gold));
        vec3 bright = mix(vec3(0.115, 0.47, 1.0), vec3(0.30, 0.36, 0.82), gold), mid = mix(vec3(0.085, 0.30, 0.90), vec3(0.19, 0.25, 0.74), gold);
        vec3 paint = mix(mid, bright, smoothstep(0.38, 0.50, bands));
        paint = mix(paint, vec3(0.05, 0.12, 0.62), (1.0 - smoothstep(0.24, 0.35, bands)) * 0.8);
        vec3 close = mix(vec3(0.52, 0.86, 1.0), vec3(0.90, 0.62, 0.72), gold);
        paint = mix(paint, close, exp(-along * mix(5.6, 3.6, gold)) * mix(1.0, 0.85, gold));
        over(c, paint, inside * mix(0.95, 0.70, gold) * (1.0 - 0.55 * gold * smoothstep(0.25, 1.0, along)));
        float beam = exp(-side * side / (0.000055 + 0.00052 * along)) * exp(-along * 7.5);
        over(c, mix(vec3(0.93, 0.98, 1.0), vec3(1.0, 0.86, 0.72), gold), clamp(beam * 1.5, 0.0, 1.0));
    }

    // Splinters it threw off as it came: flat, bright, and tumbling past us
    if (_Age < 1.6) for (int k = 0; k < 11; k++) {
        float f = float(k); vec2 h = two(vec2(f, 5.0));
        float life = _Age * (0.75 + 0.7 * h.y) - h.x * 0.55;
        if (life < 0.0 || life > 1.0) continue;
        float far = pow(life, 1.7), a = 2.5 + (h.x - 0.45) * 2.3;
        vec2 q = d - vec2(cos(a), -sin(a) * 0.8) * (0.05 + far * 1.0);
        float spin = f + life * (5.0 + 6.0 * h.y), size = 0.006 + 0.062 * far * (0.4 + h.y);
        q = vec2(q.x * cos(spin) - q.y * sin(spin), q.x * sin(spin) + q.y * cos(spin)) / size;
        float bent = q.y - 0.35 * abs(q.x) + 0.10;
        float shape = max(abs(q.x) * 0.9 + abs(bent) * 2.6 - 0.9, -q.y - 0.55);
        float on = (1.0 - smoothstep(-0.05, 0.05, shape)) * (1.0 - smoothstep(0.75, 1.0, life));
        c.rgb += vec3(0.05, 0.22, 0.75) * exp(-dot(q, q) * 0.55) * (1.0 - life) * 0.8;
        over(c, vec3(0.20, 0.86, 1.0), on);
    }

    // Embers: small glows with a scratch of light in each
    for (int k = 0; k < 30; k++) {
        float f = float(k); vec2 h = two(vec2(f, 23.0));
        float speed = 0.24 + 0.20 * h.y, life = fract(h.x + _Age * speed);
        float a = 0.567 + (h.y - 0.28) * 1.25;
        vec2 at = head - vec2(cos(a), sin(a)) * (0.045 + pow(life, 1.25) * (0.42 + 0.55 * h.x));
        vec2 q = p - at; float l = dot(q, q), size = 0.0055 + 0.0085 * h.y * (0.5 + life);
        float show = smoothstep(0.0, 0.08, life) * (1.0 - smoothstep(0.55, 1.0, life)) * smoothstep(h.x * 0.8, h.x * 0.8 + 0.15, _Age);
        vec3 tint = mix(vec3(0.13, 0.48, 0.95), vec3(0.95, 0.62, 0.22), gold * (1.0 - smoothstep(0.08, 0.36, distance(at, head))));
        float ta = a + (h.x - 0.5) * 2.0; vec2 u = vec2(q.x * cos(ta) + q.y * sin(ta), -q.x * sin(ta) + q.y * cos(ta));
        float scratch = exp(-pow(abs(u.x) / (size * 0.9), 4.0)) * (exp(-pow(abs(u.y) / 0.0011, 2.0)) + 0.8 * exp(-pow(abs(u.y - size * 0.42) / 0.0009, 2.0)) * step(0.5, h.y));
        c.rgb += (tint * exp(-l / (size * size * 1.4)) * 0.85 + mix(tint, vec3(0.92, 1.0, 1.0), 0.75) * scratch * 0.95) * show;
    }

    {
        float size = _Flare;
        // Its light in the air: violet at first, then a warm ball inside a rose one
        vec3 glow = mix(vec3(0.36, 0.40, 1.0) * exp(-r * 15.0 / size) * 0.95 + vec3(0.42, 0.26, 0.80) * exp(-r * r * 46.0 / (size * size)) * 0.22,
                        vec3(1.0, 0.58, 0.20) * exp(-r * 8.0 / size) * 0.62 + vec3(0.42, 0.25, 0.33) * exp(-r * r * 15.0 / (size * size)) * smoothstep(0.0, 0.7, _Ring), gold);
        over(c, vec3(1.0, 0.80, 0.42), clamp(exp(-r * 12.5 / size) * 1.75, 0.0, 1.0) * gold);
        light(c, glow, 0.66);
        // A star with four points, that boils over when it is gold
        float four = pow(abs(d.x) * 1.05, 0.62) + pow(abs(d.y), 0.62);
        float star = 1.0 - smoothstep(0.0, pow(0.105 * size, 0.62), four);
        float edge = value_noise(aim * 3.2 + vec2(9.0, t * 2.0)) * 0.5 + value_noise(aim * 7.0 - vec2(2.0, t * 3.0)) * 0.5;
        float ball = 1.0 - smoothstep(0.010, 0.125, r / (size * (0.42 + 0.66 * _Ring)) + (edge - 0.5) * 0.030);
        float hot = max(star * 1.5, exp(-r * r * 3600.0 / (size * size)) * 1.4) + ball * ball * gold * 1.5;
        over(c, mix(vec3(0.96, 0.97, 1.0), vec3(1.0, 0.985, 0.88), gold), clamp(hot, 0.0, 1.0));
        c.rgb += vec3(1.0, 0.78, 0.36) * gold * (ball * (1.0 - ball)) * 0.8;
        // The lens: one thin level line, and a spike straight down
        float reach = mix(0.135, 0.255, gold) * size;
        float line = exp(-pow(abs(d.y) / (0.0017 + 0.0018 * gold), 1.4)) * exp(-pow(abs(d.x) / reach, 1.5));
        c.rgb += mix(vec3(0.62, 0.66, 1.0), vec3(1.0, 0.74, 0.44), gold) * line * 1.05;
        float spike = exp(-pow(abs(d.x) / 0.0055, 1.3)) * smoothstep(0.0, 0.03, d.y) * exp(-pow(max(d.y, 0.0) / (0.115 * size), 3.0));
        c.rgb += vec3(1.0, 0.90, 0.72) * spike * gold;
        // Rays: wide where they leave the ball, and drawn out to nothing
        for (int k = 0; k < 8; k++) {
            float f = float(k); vec2 h = two(vec2(f, 41.0));
            float a = f * 0.785 + (h.x - 0.5) * 0.62 + 0.25;
            vec2 u = vec2(cos(a), sin(a));
            float far = dot(d, u), over_ = abs(d.x * u.y - d.y * u.x), flick = 0.62 + 0.38 * sin(t * (9.0 + f * 2.3) + f * 4.0);
            float len = (0.120 + 0.100 * h.y) * size * flick, left = 1.0 - far / len;
            if (far > 0.0 && left > 0.0) c.rgb += vec3(1.0, 0.76, 0.50) * exp(-pow(over_ / (0.0012 + 0.0105 * left * left), 1.3)) * smoothstep(0.0, 0.45, left) * gold * 0.75 * smoothstep(0.72, 1.0, _Ring);
        }
        // The rainbow is light and nothing else, so it's only ever added. Everything is measured from one line, where it's
        // green: inside it, cyan melts into blue, and outside it, yellow goes through orange to rose. It turns as it opens
        if (_Ring > 0.01) {
            float middle = -0.524 - 0.244 * clamp((1.03 - _Ring) / 0.26, 0.0, 1.6);
            float bend = abs(mod(turn - middle + 1.5708, 3.14159) - 1.5708);                 // 0 in the middle of either half
            float show = pow(max(cos(min(bend * 2.05, 1.5708)), 0.0), 1.35);
            float e = (r - 0.364 * _Ring) / (_Ring * (0.36 + 0.64 * show)), in_ = max(-e, 0.0), out_ = max(e, 0.0);
            vec3 bow = vec3(smoothstep(-0.009, 0.007, e) * 0.66 * exp(-pow(out_ / 0.043, 2.0)),
                            0.62 * exp(-pow(in_ / 0.040, 1.5)) * exp(-pow(out_ / 0.021, 1.2)),
                            0.10 * exp(-pow(out_ / 0.034, 2.0)) + 0.40 * (1.0 - smoothstep(-0.010, 0.010, e)) * (1.0 - smoothstep(0.036, 0.074, in_)));
            light(c, bow * show * 1.04, 0.30);
        }
        // It breaks: yellow, then white
        float ray = pow(value_noise(aim * 8.0 + 3.0), 3.0);
        float blast = clamp(_Burst * (1.9 - r * 0.9 + ray * 1.2), 0.0, 1.0);
        vec3 fire = mix(vec3(1.0, 0.66, 0.44), vec3(1.0, 0.93, 0.44), clamp(1.30 - r * 1.1, 0.0, 1.0));
        fire = mix(fire, vec3(1.0, 0.98, 0.80), smoothstep(0.50, 0.72, value_noise(aim * 10.0 + 3.0) * 0.6 + value_noise(aim * 24.0 + 7.0) * 0.4));
        fire = mix(fire.bgr, fire, gold);                                        // a comet that stays blue breaks in blue
        c.rgb += fire * blast * (1.0 - blast) * 1.4;
        over(c, fire, smoothstep(0.0, 0.62, blast));
        over(c, vec3(1.0, 1.0, 0.94), clamp(_Burst * 2.1 - r * 1.75, 0.0, 1.0));
    }

    c.rgb = as_violet(c.rgb, _Violet);
    s.color = c * i.color;
    s.premultiplied = true;
}
