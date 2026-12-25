// assets/mymod/shaders/ui/sky.shader
#domain ui
#include "crystalgraphics:shaders/lib/noise.glsl"
#include "mymod:shaders/lib/tiers.glsl"

Properties {
    _Tilt ("How far the camera leans", float) = 0
    _Gold ("How gold the comet is", float) = 0
}

// The land of cloud far below: haze, long streaks, torn white sheets, and deep blue between them
vec3 ground(vec2 p, float low, float t) {
    float z = 1.0 / (low * 0.80 + 0.10);
    vec2 q = vec2(p.x * z * 1.35 + t * 0.10, z * 2.3);
    vec3 c = mix(vec3(0.70, 0.84, 0.995), vec3(0.53, 0.69, 0.95), smoothstep(0.0, 0.42, low));
    c = mix(c, vec3(0.44, 0.60, 0.92), smoothstep(0.40, 1.0, low));
    float streak = fbm4(q * vec2(0.55, 3.6));
    c = mix(c, vec3(0.74, 0.86, 1.0), smoothstep(0.52, 0.74, streak) * 0.55);
    c = mix(c, vec3(0.45, 0.60, 0.92), (1.0 - smoothstep(0.28, 0.46, streak)) * 0.45);
    float torn = (value_noise(vec2(q.x * 2.2, q.y * 26.0)) - 0.5) * 0.34;
    float deep = fbm4(vec2(q.x * 0.80 + torn * 0.7, q.y * 1.7) + 11.0);
    c = mix(c, vec3(0.22, 0.40, 0.79), smoothstep(0.545, 0.575, deep) * smoothstep(0.38, 0.80, low) * 0.62);
    float sheet = fbm4(vec2(q.x * 1.15 + torn, q.y * 2.1) + 4.0);
    c = mix(c, vec3(0.87, 0.91, 1.0), smoothstep(0.625, 0.645, sheet) * smoothstep(0.10, 0.34, low) * 0.88);
    return c;
}

void surface(in CgUiInput i, inout CgUiSurface s) {
    float ratio = i.size.x / i.size.y, t = CG_TIME, level = 0.795;
    vec2 p = vec2((i.param.x - 0.5) * ratio, i.param.y);
    float y = p.y + p.x * _Tilt, low = (y - level) / (1.02 - level);
    vec3 c = air(y / level);
    // A few faint stars, high up
    vec2 cell = p * 34.0, id = floor(cell); vec2 h = two(id);
    c += vec3(0.8, 0.88, 1.0) * step(0.93, h.x) * exp(-dot(fract(cell) - 0.3 - 0.4 * h, fract(cell) - 0.3 - 0.4 * h) * 420.0) * (1.0 - smoothstep(0.10, 0.50, p.y)) * (0.35 + 0.30 * sin(t * 2.0 + h.y * 40.0));
    // Gold dims the sky round it, and warms it
    c = mix(c, vec3(0.20, 0.13, 0.235), _Gold * exp(-distance(p, vec2(0.07, 0.55)) * 1.25) * (1.0 - smoothstep(0.35, 0.80, p.y)) * 0.55);
    if (low > 0.0) c = mix(c, ground(p, clamp(low, 0.0, 1.4), t), smoothstep(0.0, 0.10, low));
    c = mix(c, vec3(0.70, 0.85, 1.0), exp(-pow(abs(y - level) * 21.0, 1.5)) * 0.62);
    s.color = vec4(c + (hash12(i.local + t) - 0.5) / 255.0, 1.0) * i.color;
    s.premultiplied = false;
}
