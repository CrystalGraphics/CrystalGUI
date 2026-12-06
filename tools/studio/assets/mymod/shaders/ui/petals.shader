#domain ui

Properties {
    _Color ("Colour", color) = #ffb3d6
}

float hash(vec2 v) { return fract(sin(dot(v, vec2(127.1, 311.7))) * 43758.5453); }

// One layer of falling petals, one to a square. They fall `rows` squares a loop, so the loop has no jump.
float layer(vec2 px, float square, float rows, float loop, float seed) {
    float turn = loop * 6.2831853;
    vec2 q = px / square - vec2(0.0, loop * rows);
    vec2 id = floor(q);
    vec2 f = fract(q) - 0.5;
    id.y = mod(id.y, rows);
    float h = hash(id + seed);
    f.x += (h - 0.5) * 0.3 + 0.12 * sin(turn + h * 6.2831853);        // swaying
    f.y += (hash(id + seed + 7.0) - 0.5) * 0.3;
    float a = h * 6.2831853 + (h > 0.5 ? turn : -turn);                // tumbling
    f = mat2(cos(a), -sin(a), sin(a), cos(a)) * f;
    f.y *= 1.7;
    float d = max(length(f) - 0.2, 0.08 - length(f - vec2(0.22, 0.0)));  // an oval with a notch
    float soft = 1.0 / square;
    return (1.0 - smoothstep(-soft, soft, d)) * step(0.25, hash(id + seed + 3.0));
}

void surface(in CgUiInput i, inout CgUiSurface s) {
    float loop = CG_TIME / 3.36;
    float far = layer(i.local, 20.0, 3.0, loop, 11.0);
    float near = layer(i.local + vec2(9.0, 5.0), 34.0, 3.0, loop, 29.0);
    vec3 colour = mix(_Color.rgb * 0.92, mix(_Color.rgb, vec3(1.0), 0.35), near);
    s.color = vec4(colour, max(far * 0.75, near));
    s.premultiplied = false;
}
