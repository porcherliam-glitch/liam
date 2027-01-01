#version 330

// Every shape the NOVA Client draws into the world. The numbers match the order in Shape.java.
uniform sampler2D Sampler0;

in vec4 vertexColor;
in vec2 local;
flat in int shape;
flat in float param;
flat in float glow;
flat in float aux;
flat in float phase;

out vec4 fragColor;

const float PI = 3.14159265;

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
    return noise(p) * 0.55 + noise(p * 2.1 + 7.3) * 0.28 + noise(p * 4.3 + 3.1) * 0.17;
}

// Edge that is always one pixel soft.
float fill(float distance) {
    return clamp(0.5 - distance / max(fwidth(distance), 1.0e-5), 0.0, 1.0);
}

mat2 turn(float angle) {
    float c = cos(angle);
    float s = sin(angle);
    return mat2(c, -s, s, c);
}

void main() {
    vec3 color = vertexColor.rgb;
    vec3 white = vec3(1.0);
    float a = 1.0;
    float d = length(local);

    if (shape == 1) { // glow
        a = exp(-d * d * 5.0) * smoothstep(1.0, 0.6, d);
        color = mix(color, white, param * smoothstep(0.42, 0.0, d));
    } else if (shape == 2) { // ring
        float off = abs(d - param);
        a = exp(-off * off / max(aux * aux, 1.0e-5)) + 0.35 * exp(-off / max(aux * 3.0, 1.0e-4));
        a *= smoothstep(1.0, 0.94, d);
        color = mix(color, white, 0.55 * exp(-off * off / max(aux * aux * 0.16, 1.0e-5)));
    } else if (shape == 3) { // spark
        vec2 q = abs(local);
        float rays = exp(-q.x * 22.0) * smoothstep(1.0, 0.0, q.y) + exp(-q.y * 22.0) * smoothstep(1.0, 0.0, q.x);
        float middle = exp(-d * d * 26.0);
        a = clamp(rays * rays * 0.9 + middle + 0.25 * exp(-d * 5.0) * smoothstep(1.0, 0.5, d), 0.0, 1.0);
        color = mix(color, white, clamp(middle * 1.2 + rays * 0.35, 0.0, 1.0));
    } else if (shape == 4) { // smoke
        float n = clouds(local * 1.9 + phase * 7.0);
        a = smoothstep(1.0, 0.1, d + (n - 0.5) * 0.9) * (0.45 + 0.55 * n);
        color = mix(color * 0.65, color, n);
    } else if (shape == 5) { // text
        float field = texture(Sampler0, local).r - 0.5;
        float soft = max(fwidth(field), 1.0e-4);
        float letter = clamp(field / soft + 0.54, 0.0, 1.0);
        a = letter;
        if (param > 0.5) {
            float edge = clamp((field + 0.20) / soft + 0.5, 0.0, 1.0);
            color = mix(vec3(0.03, 0.03, 0.06), color, letter);
            a = max(letter, edge * 0.85);
        }
    } else if (shape == 6) { // plate: aux = width per height / 10
        vec2 q = abs(local) - vec2(aux * 10.0, 1.0) + param;
        a = fill(min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - param);
    } else if (shape == 7) { // ribbon
        float across = abs(local.y);
        float core = smoothstep(0.34, 0.08, across);
        a = core * 0.95 + 0.55 * pow(1.0 - across, 2.5);
        a = min(a, 1.0);
        color = mix(color, white, core * 0.5);
    } else if (shape == 8) { // rune circle
        float angle = atan(local.y, local.x);
        float w = max(fwidth(d), 1.0e-4) + 0.008;
        float lines = smoothstep(w, 0.0, abs(d - 0.93)) + smoothstep(w, 0.0, abs(d - 0.80)) + 0.8 * smoothstep(w, 0.0, abs(d - 0.46));
        float cell = (angle + phase * 0.6) / (2.0 * PI) * 30.0;
        float id = floor(cell);
        vec2 sign_ = vec2(fract(cell) - 0.5, (d - 0.865) / 0.05);
        float mark = step(0.32, hash(vec2(id, 1.0))) * smoothstep(0.16, 0.08, abs(sign_.x - 0.18 * (hash(vec2(id, 2.0)) - 0.5)));
        mark = max(mark, step(0.45, hash(vec2(id, 3.0))) * smoothstep(0.35, 0.15, abs(sign_.y - 0.6 * (hash(vec2(id, 4.0)) - 0.5) * 2.0)) * step(abs(sign_.x), 0.34));
        lines += mark * smoothstep(0.95, 0.75, abs(sign_.y)) * 0.9;
        for (int i = 0; i < 2; i++) {
            vec2 q = turn((i == 0 ? phase : -phase) * 0.8 + float(i) * PI / 6.0) * local;
            float t = atan(q.x, q.y);
            float e = cos(floor(0.5 + t / (2.0 * PI / 3.0)) * (2.0 * PI / 3.0) - t) * d;
            lines += smoothstep(w, 0.0, abs(e - 0.395)) * step(d, 0.80);
        }
        float shine = 0.20 * exp(-abs(d - 0.865) * 11.0) + 0.10 * smoothstep(0.9, 0.0, d);
        a = clamp(lines, 0.0, 1.0) * 0.95 + shine;
        a *= smoothstep(1.0, 0.96, d);
        color = mix(color, white, clamp(lines, 0.0, 1.0) * 0.35);
    } else if (shape == 9) { // beam
        float across = abs(local.x);
        float fade = pow(1.0 - local.y, 1.4);
        float core = exp(-across * across * 26.0);
        float streak = 0.75 + 0.25 * noise(vec2(local.x * 9.0, local.y * 5.0 - phase * 3.0));
        a = (core + 0.45 * exp(-across * 4.2) * (1.0 - across)) * fade * streak;
        color = mix(color, white, core * 0.55 * fade);
    } else if (shape == 10) { // shockwave
        float inside = smoothstep(param - 0.42, param, d) * step(d, param);
        float edge = exp(-pow((d - param) / 0.035, 2.0));
        a = (inside * inside * 0.55 + edge) * smoothstep(1.0, 0.95, d);
        a *= 0.75 + 0.25 * noise(vec2(atan(local.y, local.x) * 5.0, phase));
        color = mix(color, white, edge * 0.6);
    } else if (shape == 11) { // brackets
        vec2 q = abs(local);
        float e = abs(max(q.x, q.y) - 0.80) - 0.055;
        e = max(e, 0.42 - min(q.x, q.y));
        a = fill(e) + 0.35 * exp(-max(e, 0.0) * 16.0) * smoothstep(1.0, 0.85, max(q.x, q.y));
        a = min(a, 1.0);
    }

    a *= vertexColor.a;
    if (a < 0.003) {
        discard;
    }
    // Light adds to what is behind it. It also covers a little, or every color would turn white in front of bright grass.
    fragColor = vec4(color * a, a * (1.0 - glow * 0.62));
}
