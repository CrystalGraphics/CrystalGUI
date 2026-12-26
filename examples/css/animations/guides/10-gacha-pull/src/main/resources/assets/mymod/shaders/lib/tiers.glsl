// What the skies share

// Two random numbers from 0 to 1
vec2 two(vec2 p) { return vec2(hash12(p), hash12(p + 47.3)); }

// How near p is to the piece of line from a to b
float stick(vec2 p, vec2 a, vec2 b) {
    vec2 d = b - a;
    return length(p - a - d * clamp(dot(p - a, d) / dot(d, d), 0.0, 1.0));
}

// The air: indigo above, clear blue below. y is 0 at the top and 1 at the horizon
vec3 air(float y) {
    vec3 c = mix(vec3(0.092, 0.075, 0.245), vec3(0.108, 0.125, 0.33), smoothstep(0.0, 0.30, y));
    c = mix(c, vec3(0.185, 0.285, 0.60), smoothstep(0.22, 0.66, y));
    c = mix(c, vec3(0.27, 0.44, 0.78), smoothstep(0.58, 0.88, y));
    return mix(c, vec3(0.47, 0.67, 0.95), smoothstep(0.84, 1.0, y));
}

// Gold as violet, for a call whose best is a 4-star. White stays white
vec3 as_violet(vec3 c, float on) {
    float gold = max(c.r - 0.7 * c.b, 0.0);
    return mix(c, vec3(c.r - 0.30 * gold, c.g - 0.28 * gold, max(c.r, c.b)), on);
}
