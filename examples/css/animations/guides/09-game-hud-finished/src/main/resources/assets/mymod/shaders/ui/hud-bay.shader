// assets/mymod/shaders/ui/hud-bay.shader
#domain ui
#include "crystalgraphics:shaders/lib/noise.glsl"

Properties {
    _Far  ("The far mountains", sampler2D) = "black"
    _Near ("The near ones", sampler2D) = "black"
    _Rage ("How dark and cold it has got", float) = 0      // 0 to 1
    _Look ("How far the pointer is to one side", float) = 0 // -1 to 1
}

const float SEA = 0.640;      // where the water meets the sky
const float SUN = 0.095;      // where the sun stands

vec3 dusk(float y, float x) {
    vec3 c = mix(vec3(0.045, 0.075, 0.27), vec3(0.13, 0.17, 0.48), smoothstep(0.0, 0.40, y));
    c = mix(c, vec3(0.36, 0.28, 0.60), smoothstep(0.30, 0.64, y));
    c = mix(c, vec3(0.80, 0.45, 0.56), smoothstep(0.56, 0.84, y));
    float at = exp(-pow((x - SUN) / 0.62, 2.0));
    return mix(c, mix(vec3(0.93, 0.56, 0.52), vec3(1.0, 0.74, 0.44), at), smoothstep(0.76, 1.0, y));
}

vec3 sky(vec2 p) {
    float y = clamp(p.y / SEA, 0.0, 1.0), t = CG_TIME;
    vec3 c = dusk(y, p.x);
    vec2 to_sun = vec2(p.x - SUN, (p.y - SEA + 0.030) * 1.25); float r = length(to_sun);
    // Two sheets of cloud. The sun is under them, so their lower edges burn and their backs are violet
    for (int k = 0; k < 2; k++) {
        float f = float(k); vec2 q = vec2(p.x * (0.9 + 0.8 * f) + t * (0.004 + 0.003 * f) + f * 9.0, y * (4.2 + 3.2 * f) + p.x * 0.16);
        q += (fbm4(q * 1.4 + 2.0) - 0.5) * 0.55;
        float a = fbm4(q * vec2(1.0, 1.7)), b = fbm4(q * vec2(1.0, 1.7) + vec2(0.0, 0.16));
        float on = smoothstep(0.49 + 0.02 * f, 0.66, a) * smoothstep(0.04, 0.30, y) * (1.0 - 0.75 * smoothstep(0.80, 1.0, y));
        float under = clamp((a - b) * 5.0 + 0.30, 0.0, 1.0), near = exp(-r * 1.9);
        vec3 back = mix(vec3(0.20, 0.19, 0.50), vec3(0.50, 0.34, 0.60), smoothstep(0.30, 0.9, y));
        vec3 fire = mix(vec3(0.78, 0.44, 0.66), vec3(1.0, 0.66, 0.42), clamp(near * 1.7, 0.0, 1.0));
        c = mix(c, mix(back, fire, under * smoothstep(0.10, 0.62, y + near * 0.5)), on * (0.78 - 0.18 * f));
    }
    // The sun itself has nearly gone
    c += vec3(1.0, 0.55, 0.26) * exp(-r * 4.4) * 0.50 + vec3(1.0, 0.80, 0.52) * exp(-r * r * 150.0) * 0.55;
    vec2 g = p * 46.0, id = floor(g); float h = hash12(id);
    c += vec3(0.85, 0.92, 1.0) * step(0.965, h) * exp(-dot(fract(g) - 0.5, fract(g) - 0.5) * 110.0) * (1.0 - smoothstep(0.05, 0.42, y)) * (0.55 + 0.45 * sin(t * 1.3 + h * 60.0));
    return c;
}

// The mountains at a place on the screen: their picture is 1.15 screens wide, and stands on the water
vec3 hills(vec3 c, vec2 p, float ratio) {
    float wide = ratio * 1.15, high = wide * 780.0 / 2640.0, up = 1.0 - (SEA + 0.004 - p.y) / high;
    if (up <= 0.0 || up >= 1.0) return c;
    vec4 a = texture(_Far, vec2(0.5 + (p.x + _Look * 0.004) / wide, up)); c = mix(c, pow(a.rgb, vec3(0.66)), a.a);
    vec4 b = texture(_Near, vec2(0.5 + (p.x + _Look * 0.010) / wide, up)); return mix(c, pow(b.rgb, vec3(0.72)), b.a);
}

void surface(in CgUiInput i, inout CgUiSurface s) {
    float ratio = i.size.x / i.size.y, t = CG_TIME;
    vec2 p = vec2((i.param.x - 0.5) * ratio, i.param.y);
    vec3 c;
    if (p.y < SEA) {
        c = hills(sky(p), p, ratio);
        // Mist lies on the water
        c = mix(c, mix(vec3(0.72, 0.58, 0.80), vec3(1.0, 0.74, 0.55), exp(-pow((p.x - SUN) / 0.45, 2.0))), exp(-(SEA - p.y) * 42.0) * 0.55);
    } else {
        // Still water: it shows the sky and the hills upside down, pulled into strokes by small waves
        float low = p.y - SEA, z = 1.0 / (low + 0.030);
        vec2 q = vec2(p.x * z * 0.55, z * 1.9 + t * 0.10);
        float slow = fbm4(q * vec2(0.55, 1.6) + vec2(t * 0.03, 0.0)) - 0.5, fine = fbm4(q * vec2(1.7, 6.0) + vec2(0.0, t * 0.25)) - 0.5;
        float calm = smoothstep(0.0, 0.10, low);
        vec2 m = vec2(p.x + (slow * 0.05 + fine * 0.05) * calm, SEA - low * 1.45 - (slow * 0.20 + fine * 0.14) * calm);
        m.y = min(m.y, SEA - 0.002);
        c = hills(sky(m), m, ratio);
        // It drinks some of the light, and more of it near us, where we look down into it
        float deep = smoothstep(0.02, 0.36, low);
        c = mix(c * vec3(0.86, 0.86, 0.95), vec3(0.055, 0.095, 0.30), 0.10 + 0.52 * deep);
        // The far bank of the bay is a thin bright line
        c = mix(c, vec3(0.98, 0.74, 0.66), exp(-low * 210.0) * 0.55);
        // The sun's road: short flecks on the tops of the waves
        float road = exp(-pow((p.x - SUN) / (0.020 + 0.34 * low), 2.0)), fleck = smoothstep(0.10, 0.20, fine + slow * 0.35);
        c = mix(c, vec3(1.0, 0.74, 0.46), road * fleck * (0.85 - 0.9 * deep * 0.5));
        c += vec3(0.55, 0.60, 0.95) * smoothstep(0.17, 0.26, fine) * (1.0 - road) * 0.10;
        // Floes of ice, thicker on the side towards us
        vec2 f = vec2(p.x * z * 0.40 + 7.0, z * 0.95);
        float ice = value_noise(f * 2.2) * 0.62 + value_noise(f * 5.3) * 0.38, far_ = smoothstep(0.03, 0.10, low);
        vec2 g = vec2(p.x / (low - 0.006 + 0.030) * 0.40 + 7.0, 0.95 / (low - 0.006 + 0.030));
        float above = value_noise(g * 2.2) * 0.62 + value_noise(g * 5.3) * 0.38, on = smoothstep(0.645, 0.655, ice) * far_, side = smoothstep(0.645, 0.655, above) * far_ * (1.0 - on);
        c = mix(c, vec3(0.24, 0.30, 0.66), side * 0.9);
        c = mix(c, mix(vec3(0.50, 0.55, 0.90), mix(vec3(0.80, 0.70, 0.92), vec3(1.0, 0.80, 0.68), exp(-pow((p.x - SUN) / 0.40, 2.0))), smoothstep(0.65, 0.76, ice)), on * 0.94);
    }
    float grey = dot(c, vec3(0.3, 0.5, 0.2));
    c = mix(c, mix(vec3(grey), c, 0.62) * vec3(0.40, 0.50, 0.90), _Rage * 0.75);
    s.color = vec4(c + (hash12(i.local + t) - 0.5) / 255.0, 1.0) * i.color;
    s.premultiplied = false;
}
