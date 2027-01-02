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
    } else if (shape == 12) { // slash
        float angle = atan(local.y, local.x);
        float t = (angle + 1.75) / 3.5;
        float head = 1.0 - pow(1.0 - clamp(param * 2.2, 0.0, 1.0), 3.0);
        float n = noise(vec2(angle * 5.0 + phase * 13.0, d * 9.0 - param * 6.0));
        float wide = 0.34 * sin(PI * clamp(t, 0.0, 1.0)) * (1.0 - 0.75 * smoothstep(0.35, 1.0, param));
        float outer = 0.90;
        if (aux > 2.5 && aux < 3.5) { // ice: straight broken edges
            float cell = floor(angle * 9.0 + phase * 5.0);
            outer += 0.10 * (hash(vec2(cell, 3.0)) - 0.35);
            wide *= 0.7 + 0.7 * hash(vec2(cell, 9.0));
        } else if (aux > 0.5 && aux < 1.5) {
            outer += 0.10 * (n - 0.5);
        }
        float q = (outer - d) / max(wide, 1.0e-3);
        float body = smoothstep(0.0, 0.10, q) * pow(clamp(1.0 - q, 0.0, 1.0), 1.6);
        float since = head - t;
        float shown = smoothstep(-0.02, 0.03, since) * smoothstep(0.0, 0.06, t) * step(t, 1.0);
        float late = 1.0 - smoothstep(0.45, 1.0, param);
        float core = smoothstep(0.02, 0.10, q) * smoothstep(0.55, 0.10, q);
        float halo = exp(-abs(d - outer) * 13.0) * 0.45 * sin(PI * clamp(t, 0.0, 1.0));
        a = (body + halo) * shown * late;
        if (aux > 0.5 && aux < 1.5) { // fire
            a *= 0.55 + 0.9 * n;
            color = mix(mix(vec3(0.85, 0.12, 0.02), vec3(1.0, 0.62, 0.12), clamp(body * 1.6 + n * 0.3, 0.0, 1.0)), white, core * 0.75);
        } else if (aux > 1.5 && aux < 2.5) { // lightning
            float bolt = abs(d - outer + 0.20 * (noise(vec2(angle * 7.0, floor(param * 14.0) + phase * 9.0)) - 0.5)) ;
            float line = exp(-bolt * bolt * 2600.0) + 0.5 * exp(-bolt * 26.0);
            a = clamp(line + body * 0.35, 0.0, 1.0) * shown * late * sin(PI * clamp(t, 0.0, 1.0));
            color = mix(color, white, clamp(line, 0.0, 1.0) * 0.8);
        } else if (aux > 3.5) { // shadow: dark inside, bright edge
            float rim = exp(-abs(q - 0.08) * 11.0);
            color = mix(color * 0.10, mix(color, white, 0.4), rim);
            a = clamp(body * 1.5 + rim * 0.9, 0.0, 1.0) * shown * late;
        } else {
            color = mix(color, white, core * 0.92);
        }
        a = clamp(a * 1.25, 0.0, 1.0) * smoothstep(1.0, 0.90, max(abs(local.x), abs(local.y)));
    } else if (shape == 13) { // aura
        float v = (local.y + 1.0) * 0.5;
        float flow = noise(vec2(local.x * 3.2 + 7.0, v * 3.4 - phase * 2.6));
        float fine = noise(vec2(local.x * 9.0, v * 7.0 - phase * 5.2));
        float hull = 0.56 * pow(max(1.0 - v, 0.0), 0.55) * smoothstep(-0.10, 0.16, v) + (flow - 0.5) * 0.34 * v + (fine - 0.5) * 0.10;
        float e = hull - abs(local.x);
        float inside = smoothstep(0.0, 0.10, e);
        float rim = exp(-e * e * 130.0) + 0.55 * exp(-abs(e) * 11.0) * step(-0.25, e);
        float tongues = pow(clamp(fine * 1.25, 0.0, 1.0), 3.0) * inside * 0.55;
        a = (rim * 0.85 + inside * 0.10 + tongues) * smoothstep(1.0, 0.55, v) * smoothstep(-0.02, 0.07, v);
        if (aux > 0.5 && aux < 1.5) {
            color = mix(vec3(0.95, 0.20, 0.03), vec3(1.0, 0.80, 0.30), clamp(rim * 0.8 - v * 0.5 + flow * 0.5, 0.0, 1.0));
        } else if (aux > 1.5 && aux < 2.5) {
            float jag = abs(local.x - (noise(vec2(v * 7.0, floor(phase * 9.0))) - 0.5) * 1.0);
            float jag2 = abs(local.x - (noise(vec2(v * 6.0 + 31.0, floor(phase * 7.0) + 5.0)) - 0.5) * 1.1);
            float bolts = exp(-jag * 70.0) + 0.3 * exp(-jag * 14.0) + exp(-jag2 * 70.0) + 0.3 * exp(-jag2 * 14.0);
            a = a * 0.55 + bolts * 0.75 * smoothstep(1.0, 0.6, v) * smoothstep(0.0, 0.1, v);
            color = mix(color, white, clamp(bolts, 0.0, 1.0) * 0.75);
        } else if (aux > 2.5) {
            color = mix(color * 0.12, color, clamp(rim, 0.0, 1.0));
            a = clamp(a + inside * 0.35 * (1.0 - v), 0.0, 1.0);
        }
        color = mix(color, white, clamp(rim - 0.55, 0.0, 1.0) * 0.5);
        a = clamp(a, 0.0, 1.0);
    } else if (shape == 14) { // cracks
        float angle = atan(local.y, local.x) / (2.0 * PI) + 0.5;
        float lines = 0.0;
        for (int i = 0; i < 2; i++) {
            float count = i == 0 ? 9.0 : 17.0;
            float bent = angle + (noise(vec2(d * 7.0, phase * 17.0 + float(i) * 4.0)) - 0.5) * 0.11 + (noise(vec2(d * 21.0, phase * 5.0)) - 0.5) * 0.03;
            float cell = bent * count;
            float id = mod(floor(cell), count);
            float len = (0.45 + 0.55 * hash(vec2(id, phase * 31.0 + float(i)))) * (i == 0 ? 1.0 : 0.62) * param;
            float off = abs(fract(cell) - 0.5) / count * 2.0 * PI * d;
            float w = 0.040 * clamp(1.0 - d / max(len, 1.0e-3), 0.0, 1.0);
            lines = max(lines, smoothstep(w + 0.012, w * 0.3, off) * step(d, len) + 0.35 * exp(-off * 24.0) * smoothstep(len, len * 0.4, d));
        }
        float middle = exp(-d * d * 34.0) * 0.8;
        a = clamp(lines + middle, 0.0, 1.0) * smoothstep(1.0, 0.9, d);
        color = mix(color, white, clamp(lines - 0.45, 0.0, 1.0) * 0.8);
    } else if (shape == 15) { // sweep
        float v = clamp(local.y * 0.5 + 0.5, 0.0, 1.0);
        // Fine lines along the way, as if the air was combed
        float comb = 0.55 * noise(vec2(v * 23.0, phase)) + 0.45 * noise(vec2(v * 71.0, phase + 9.0));
        float body = pow(v, 2.2) * (0.25 + 0.95 * comb) * smoothstep(1.0, 0.94, v);
        float edge = exp(-pow((v - 0.93) / 0.045, 2.0));
        a = clamp(body * 0.85 + edge, 0.0, 1.0);
        color = mix(color, white, edge * 0.65);
    }

    a *= vertexColor.a;
    if (a < 0.003) {
        discard;
    }
    // Light adds to what is behind it. It also covers a little, or every color would turn white in front of bright grass.
    fragColor = vec4(color * a, a * (1.0 - glow * 0.62));
}
