#version 330

// Turns silhouettes into glowing shapes: a sharp edge, light around it and a pattern inside.
// Sampler0 = silhouettes, Sampler1 = the same, blurred and weighted with opacity
uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
layout(std140) uniform NovaFx {
    vec4 P[16];
};
#define EDGE P[0].x
#define LIGHT P[0].y
#define FILL P[0].z
#define STYLE int(P[0].w)
#define TEXEL P[1].xy
#define TIME P[1].z
#define ASPECT P[1].w
#define SECOND P[2].rgb

in vec2 uv;
out vec4 fragColor;

float hash(vec2 p) {
    vec3 q = fract(vec3(p.xyx) * 0.1031);
    q += dot(q, q.yzx + 33.33);
    return fract((q.x + q.y) * q.z);
}

float noise(vec2 p) {
    vec2 cell = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(cell), hash(cell + vec2(1, 0)), f.x), mix(hash(cell + vec2(0, 1)), hash(cell + vec2(1, 1)), f.x), f.y);
}

float clouds(vec2 p) {
    return noise(p) * 0.5 + noise(p * 2.0 + 7.3) * 0.27 + noise(p * 4.1 + 3.1) * 0.15 + noise(p * 8.3 + 9.7) * 0.08;
}

void main() {
    vec4 here = texture(Sampler0, uv);
    vec4 soft = texture(Sampler1, uv);
    float inside = step(0.02, here.a);
    vec4 near = vec4(here.rgb * inside, inside);
    for (int i = 0; i < 12; i++) {
        float angle = float(i) * 0.5235988;
        vec4 other = texture(Sampler0, uv + vec2(cos(angle), sin(angle)) * EDGE * TEXEL);
        float there = step(0.02, other.a);
        near += vec4(other.rgb * there, there);
    }
    if (near.a < 0.5 && soft.a < 0.004) {
        discard;
    }
    vec3 base = near.a > 0.5 ? near.rgb / near.a : soft.rgb / max(soft.a, 0.001);
    vec2 at = vec2(uv.x * ASPECT, uv.y);
    vec3 color = base;
    float a;
    if (inside < 0.5) {
        float edge = near.a > 0.5 ? clamp(near.a / 4.0, 0.0, 1.0) : 0.0;
        float light = clamp(soft.a * 1.9, 0.0, 1.0);
        light *= light * LIGHT;
        a = max(edge, light);
        color = mix(base, vec3(1.0), 0.35 * edge);
        // Light is added, the edge covers.
        fragColor = vec4(color * a, edge);
        return;
    }
    // How close to the outline: blurred silhouettes are weaker there.
    float rim = clamp(1.0 - (soft.a - 0.45) * 1.9, 0.0, 1.0);
    float pattern = FILL;
    if (STYLE == 1) { // plain color
        a = FILL;
    } else if (STYLE == 2) { // hologram: thin lines moving up
        float lines = 0.5 + 0.5 * sin((uv.y / TEXEL.y) * 1.25 - TIME * 6.0);
        float sweep = exp(-pow((fract(uv.y * 1.3 - TIME * 0.35) - 0.5) * 9.0, 2.0));
        a = FILL * (0.35 + 0.55 * lines) + sweep * 0.35 * FILL;
        color = mix(base, vec3(1.0), sweep * 0.5);
    } else if (STYLE == 3) { // nebula
        float warp = clouds(at * 7.0 + vec2(TIME * 0.10, -TIME * 0.06));
        float gas = clouds(at * 9.0 + warp * 3.0 - vec2(0.0, TIME * 0.12));
        color = mix(base * 0.30, mix(base, SECOND, smoothstep(0.35, 0.7, warp)), smoothstep(0.28, 0.62, gas));
        color += vec3(1.0) * smoothstep(0.62, 0.85, gas) * 0.7;
        vec2 cell = floor(at * 150.0);
        color += vec3(1.0) * step(0.985, hash(cell)) * (0.5 + 0.5 * sin(TIME * 3.0 + hash(cell + 3.0) * 20.0));
        a = mix(FILL, 1.0, 0.45);
    } else if (STYLE == 4) { // glass: clear in the middle, bright at the rim
        a = FILL * 0.18 + rim * rim * (0.35 + 0.5 * FILL);
        color = mix(base, vec3(1.0), rim * 0.35);
    } else if (STYLE == 5) { // flowing gradient between both colors
        float wave = 0.5 + 0.5 * sin((at.x + at.y) * 9.0 - TIME * 2.2);
        color = mix(base, SECOND, wave);
        a = FILL;
    } else if (STYLE == 6) { // the night sky: stars in three depths and a band of gas
        vec3 deep = mix(base * 0.12, SECOND * 0.20, uv.y);
        float gas = clouds(at * 6.0 + vec2(TIME * 0.05, TIME * 0.02));
        deep += mix(base, SECOND, gas) * smoothstep(0.42, 0.78, gas) * 0.75;
        for (int i = 0; i < 3; i++) {
            float size = 60.0 + float(i) * 55.0;
            vec2 p = at * size + vec2(TIME * (0.6 - float(i) * 0.15), float(i) * 13.0);
            vec2 cell = floor(p);
            float luck = hash(cell + float(i) * 31.0);
            vec2 middle = vec2(hash(cell + 3.7), hash(cell + 9.1)) * 0.6 + 0.2;
            float star = smoothstep(0.22, 0.0, length(fract(p) - middle)) * step(0.72, luck);
            deep += vec3(1.0, 0.96, 0.9) * star * (0.55 + 0.45 * sin(TIME * 3.0 + luck * 40.0)) * 1.6;
        }
        color = deep;
        a = mix(FILL, 1.0, 0.55);
    } else if (STYLE == 7) { // fire that climbs up the body
        vec2 p = vec2(at.x * 16.0, at.y * 9.0 - TIME * 1.5);
        float heat = clouds(p + vec2(clouds(p * 0.7 + 4.0) * 2.2, 0.0));
        heat = smoothstep(0.25, 0.80, heat + rim * 0.25);
        color = mix(base * 0.35, base, smoothstep(0.1, 0.45, heat));
        color = mix(color, mix(base, vec3(1.0, 0.85, 0.35), 0.75), smoothstep(0.45, 0.75, heat));
        color = mix(color, vec3(1.0, 0.98, 0.85), smoothstep(0.80, 1.0, heat));
        a = FILL * 0.5 + (0.35 + 0.65 * heat) * (0.35 + 0.65 * FILL);
    } else if (STYLE == 8) { // rainbow
        float hue = fract((at.x * 0.7 + at.y) * 1.6 - TIME * 0.18);
        color = clamp(abs(mod(hue * 6.0 + vec3(0.0, 4.0, 2.0), 6.0) - 3.0) - 1.0, 0.0, 1.0);
        color = mix(vec3(dot(color, vec3(0.333))), color, 0.85);
        a = FILL;
    } else if (STYLE == 9) { // waves that run from the middle of the body outwards
        float wave = fract(soft.a * 5.0 + TIME * 0.9);
        float band = smoothstep(0.0, 0.12, wave) * smoothstep(0.55, 0.12, wave);
        color = mix(base, mix(SECOND, vec3(1.0), 0.25), band);
        a = FILL * 0.25 + band * (0.25 + 0.75 * FILL);
    } else {
        a = 0.0;
    }
    a = clamp(a + rim * 0.22 * LIGHT, 0.0, 1.0);
    fragColor = vec4(color * a, a * 0.92);
}
