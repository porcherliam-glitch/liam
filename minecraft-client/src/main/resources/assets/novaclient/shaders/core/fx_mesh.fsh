#version 330

// Light and materials of the 3D models. The numbers match build_models.py.
layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
    mat4 TextureMat;
};

in vec4 vertexColor;
in vec2 uv;
in vec3 normal;
in vec3 worldNormal;
in vec3 eye;
in vec3 place;
in float extra;
flat in float layer;
flat in int material;

out vec4 fragColor;

const float PI = 3.14159265;
// A big soft lamp over the left shoulder and a strong one behind, as in a photo studio
const vec3 KEY = vec3(-0.4575, 0.7117, 0.5330);
const vec3 BACK = vec3(0.6337, 0.3168, -0.7055);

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
    return noise(p) * 0.52 + noise(p * 2.1 + 7.3) * 0.28 + noise(p * 4.3 + 3.1) * 0.14 + noise(p * 8.7 + 1.7) * 0.06;
}

// What a mirror would show: sky, ground and the soft boxes of the studio
vec3 studio(vec3 d) {
    vec3 color = mix(vec3(0.07, 0.07, 0.11), vec3(0.24, 0.27, 0.36), smoothstep(-0.6, 0.15, d.y));
    color = mix(color, vec3(0.62, 0.70, 0.88), smoothstep(0.1, 1.0, d.y));
    color += vec3(1.9, 1.85, 1.75) * smoothstep(0.86, 0.93, dot(d, KEY));
    color += vec3(0.75, 0.85, 1.1) * smoothstep(0.90, 0.96, dot(d, normalize(vec3(0.85, 0.25, 0.45))));
    color += vec3(0.5, 0.45, 0.6) * smoothstep(0.7, 0.95, dot(d, BACK));
    return color;
}

float highlight(vec3 n, vec3 v, vec3 l, float rough) {
    float a = rough * rough;
    float nh = max(dot(n, normalize(v + l)), 0.0);
    float q = nh * nh * (a * a - 1.0) + 1.0;
    return min(a * a / (q * q) * 0.25, 12.0) * smoothstep(0.0, 0.15, dot(n, l));
}

float fresnel(float facing, float f0) {
    return f0 + (1.0 - f0) * pow(1.0 - facing, 5.0);
}

// Everything that is not metal, glass or light. "soft" lets light shine through the shadow side.
vec3 solid(vec3 base, vec3 n, vec3 v, float soft, float rough, float gloss) {
    float direct = dot(n, KEY);
    float lit = smoothstep(-soft, 1.0, direct);
    // Shadows keep their color instead of turning gray
    vec3 deep = base * base * mix(vec3(0.55, 0.5, 0.75), vec3(1.0), 0.3);
    vec3 color = mix(deep * (0.30 + 0.55 * soft), base, lit) * (0.34 + 0.80 * lit);
    color += base * mix(vec3(0.03, 0.03, 0.05), vec3(0.16, 0.18, 0.24), n.y * 0.5 + 0.5);
    float facing = max(dot(n, v), 0.0);
    float rim = pow(1.0 - facing, 3.0);
    color += mix(base, vec3(1.0), 0.4) * rim * (0.22 + 0.60 * max(dot(n, BACK), 0.0));
    color += studio(reflect(-v, n)) * fresnel(facing, 0.045) * gloss;
    color += vec3(1.0, 0.98, 0.94) * highlight(n, v, KEY, rough) * gloss;
    return color;
}

vec3 rainbow(float t) {
    return 0.5 + 0.5 * cos(2.0 * PI * (t + vec3(0.0, 0.33, 0.67)));
}

void main() {
    float time = ModelOffset.x;
    vec3 tint = ColorModulator.rgb;
    vec3 v = normalize(-eye);
    vec3 n = normalize(normal);
    vec3 up = normalize(worldNormal);
    if (!gl_FrontFacing) {
        n = -n;
        up = -up;
    }
    float facing = dot(n, v);
    vec3 base = mix(vertexColor.rgb, vertexColor.rgb * tint, vertexColor.a);
    vec3 white = vec3(1.0);
    vec3 color;
    float alpha = 1.0;
    // 1 = lights up by itself and only adds to what is behind
    float shine = 0.0;
    bool thin = false;
    float dark = mix(0.30, 1.0, ModelOffset.y);

    if (ModelOffset.z > 0.5 && material != 7) { // made of light
        float edge = pow(1.0 - clamp(abs(facing), 0.0, 1.0), 1.6);
        float flow = 0.5 + 0.5 * sin(place.y * 9.0 + place.x * 4.0 - time * 4.0);
        float lines = material == 10 ? 0.55 + 0.45 * smoothstep(0.35, 0.95, abs(uv.y)) + 0.6 * smoothstep(0.12, 0.0, abs(uv.y)) : 1.0;
        color = mix(tint, white, 0.04 + 0.42 * edge) * (0.62 + 0.75 * edge + 0.38 * flow) * lines;
        alpha = clamp(0.48 + 0.60 * edge + 0.18 * flow, 0.0, 1.0);
        shine = 0.35;
        dark = 1.0;
        thin = true;
    } else if (material == 0) { // candy: smooth, glossy, a little see-through
        color = solid(base, n, v, 0.45, 0.24, 1.0);
        float through = pow(clamp(dot(v, -KEY) * 0.5 + 0.5, 0.0, 1.0), 2.0) * (1.0 - facing);
        color += base * through * 0.35;
        // A second, sharper layer like clear varnish
        color += white * highlight(n, v, KEY, 0.11) * 0.65;
    } else if (material == 1) { // cut gem
        vec3 r = reflect(-v, n);
        vec3 inside = refract(-v, n, 0.60);
        // Light that bounced off the facets on the far side
        vec3 bounce1 = reflect(inside, normalize(-n + 0.55 * vec3(sin(n.x * 9.0), cos(n.y * 7.0), sin(n.z * 8.0))));
        vec3 bounce2 = reflect(inside, normalize(-n + 0.75 * vec3(cos(n.z * 11.0), sin(n.x * 10.0), cos(n.y * 12.0))));
        vec3 fire = vec3(studio(bounce1).r, studio(normalize(bounce1 + 0.05)).g, studio(normalize(bounce1 - 0.05)).b);
        vec3 body = base * (0.16 + 0.95 * fire + 0.55 * studio(bounce2)) + base * base * 0.35;
        float glint = smoothstep(0.80, 1.0, uv.x);
        body += mix(base, white, 0.7) * glint * glint * 0.55;
        color = mix(body, studio(r), fresnel(facing, 0.09));
        color += white * highlight(n, v, KEY, 0.16) * 0.9;
        color += base * 0.16 * (0.5 + 0.5 * sin(time * 2.0));
        alpha = 0.96;
    } else if (material == 2) { // ice
        vec3 inside = refract(-v, n, 0.76);
        vec3 cold = mix(base, white, 0.45);
        color = solid(cold, n, v, 0.7, 0.20, 1.2);
        color = mix(color, cold * (0.55 + studio(inside)), 0.35);
        color += white * pow(1.0 - clamp(facing, 0.0, 1.0), 2.5) * 0.55;
        color += white * step(0.985, hash(floor(place.xy * 34.0))) * (0.5 + 0.5 * sin(time * 5.0 + hash(floor(place.xy * 34.0) + 4.0) * 30.0)) * 0.9;
    } else if (material == 3) { // petal
        thin = true;
        vec3 inner = mix(mix(base, white, 0.55), base * vec3(1.0, 0.72, 0.82), smoothstep(0.55, 0.0, uv.x));
        vec3 outer = mix(inner, base, smoothstep(0.25, 1.0, abs(uv.y)) * 0.45 + smoothstep(0.7, 1.0, uv.x) * 0.25);
        float veins = smoothstep(0.10, 0.0, abs(fract(uv.y * (3.2 - uv.x * 1.2) + 0.5) - 0.5)) * smoothstep(1.0, 0.3, uv.x);
        color = solid(outer * (1.0 - 0.09 * veins), n, v, 0.9, 0.60, 0.18);
        // Light from behind makes it glow
        color += outer * vec3(1.0, 0.86, 0.9) * max(dot(-n, KEY), 0.0) * 0.45;
    } else if (material == 4) { // soap bubble
        thin = true;
        float f = clamp(abs(facing), 0.0, 1.0);
        float rim = pow(1.0 - f, 2.2);
        float film = f * 1.7 + place.y * 0.55 + 0.35 * clouds(place.xy * 2.2 + vec2(time * 0.10, time * 0.17));
        vec3 colors = mix(rainbow(film), tint, 0.45);
        vec3 mirror = studio(reflect(-v, n));
        float window = smoothstep(0.90, 0.95, dot(reflect(-v, n), KEY)) * (gl_FrontFacing ? 1.0 : 0.45);
        color = colors * (0.25 + 1.0 * rim) + mirror * 0.18 + white * window * 1.1;
        alpha = clamp(0.05 + 0.80 * rim + window * 0.9, 0.0, 1.0) * smoothstep(0.0, 0.12, f);
        shine = 0.35;
    } else if (material == 5) { // flame
        float h = clamp((place.y + 0.9) / 1.9, 0.0, 1.0);
        float f = clamp(facing, 0.0, 1.0);
        float lick = clouds(vec2(atan(place.x, place.z) * 1.6, place.y * 2.2 - time * 2.4));
        float heat = clamp(f * 1.20 - h * 1.15 + (lick - 0.5) * 0.95, 0.0, 1.3);
        vec3 cool = tint * tint * 0.95;
        // The hot color is a neighbor of the chosen one: yellow for orange, light cyan for blue
        vec3 hot = clamp(tint * 1.1 + vec3(0.12, 0.34, 0.16), 0.0, 1.0);
        color = mix(cool, tint * 1.2, smoothstep(0.02, 0.35, heat));
        color = mix(color, hot * 1.25, smoothstep(0.34, 0.72, heat));
        color = mix(color, vec3(1.15, 1.12, 1.0), smoothstep(0.72, 1.10, heat) * 0.85);
        color += tint * pow(1.0 - f, 2.0) * 0.45;
        alpha = smoothstep(0.0, 0.34, f) * mix(0.98, 0.72, h);
        shine = 0.25 + 0.3 * h;
        dark = 1.0;
    } else if (material == 6) { // ghost: milky and soft
        vec3 milk = mix(white, tint, 0.14);
        float h = clamp((place.y + 0.95) / 1.5, 0.0, 1.0);
        float lit = smoothstep(-0.9, 0.9, dot(n, KEY));
        vec3 shade = mix(mix(white, tint, 0.62) * 0.66, milk, lit);
        color = shade * (0.74 + 0.34 * lit);
        float f = clamp(facing, 0.0, 1.0);
        color += mix(tint, white, 0.35) * pow(1.0 - f, 2.6) * (0.50 + 0.6 * max(dot(n, BACK), 0.0));
        color = mix(mix(tint, white, 0.25) * 1.02, color, smoothstep(0.0, 0.62, h));
        color += white * highlight(n, v, KEY, 0.42) * 0.22;
        // Rosy cheeks
        if (place.z > 0.0) {
            float cheek = smoothstep(0.16, 0.03, length(vec2(abs(place.x) - 0.355, (place.y - 0.20) * 1.35)));
            color = mix(color, vec3(1.0, 0.50, 0.62) * (0.75 + 0.35 * lit), cheek * 0.62);
        }
        alpha = mix(0.35, 1.0, smoothstep(0.02, 0.45, h));
        dark = mix(dark, 1.0, 0.55);
    } else if (material == 7) { // eye: wet and black
        color = vertexColor.rgb * (0.35 + 0.65 * max(dot(n, KEY), 0.0)) + vec3(0.10, 0.09, 0.20) * pow(1.0 - clamp(facing, 0.0, 1.0), 2.0);
        color += vec3(0.16, 0.14, 0.34) * smoothstep(0.2, -0.9, n.y) * 0.9;
        color += studio(reflect(-v, n)) * fresnel(clamp(facing, 0.0, 1.0), 0.05);
        color += white * highlight(n, v, KEY, 0.16) * 0.5;
        dark = 1.0;
    } else if (material == 8) { // planet
        vec3 p = normalize(place);
        float turn = atan(p.x, p.z) / (2.0 * PI) + time * 0.02;
        float swirl = (clouds(vec2(turn * 14.0, p.y * 5.0)) - 0.5) * smoothstep(0.98, 0.80, abs(p.y));
        float y = p.y * 7.0 + swirl * 1.5;
        float bands = 0.5 + 0.5 * sin(y * 1.9) * (0.7 + 0.3 * sin(y * 4.7 + 1.0));
        float fine = mix(clouds(vec2(turn * 30.0 + swirl * 3.0, p.y * 26.0)), 0.5, smoothstep(0.80, 0.97, abs(p.y)));
        vec3 light = mix(base, white, 0.50);
        vec3 deep = base * mix(vec3(0.50, 0.42, 0.72), vec3(1.0), 0.25);
        vec3 ground = mix(deep, light, clamp(bands * 0.85 + (fine - 0.5) * 0.55, 0.0, 1.0));
        float storm = smoothstep(0.17, 0.09, length(vec2((fract(turn * 2.0 + 0.3) - 0.5) * 1.6, (p.y + 0.28) * 1.9)));
        ground = mix(ground, mix(base, vec3(1.0, 0.72, 0.55), 0.6) * 1.1, storm * 0.8);
        float lit = smoothstep(-0.18, 0.85, dot(n, KEY));
        color = ground * (0.07 + 1.05 * lit);
        float f = clamp(facing, 0.0, 1.0);
        color += mix(base, white, 0.35) * pow(1.0 - f, 2.4) * (0.22 + 1.05 * lit);
        color += white * highlight(n, v, KEY, 0.6) * 0.10;
        dark = mix(dark, 1.0, 0.5);
    } else if (material == 9) { // ring of the planet: uv.x from the inside to the outside
        thin = true;
        float grain = clouds(vec2(uv.x * 46.0, 3.0)) * 0.7 + 0.3 * noise(vec2(uv.x * 120.0, 9.0));
        float gap = smoothstep(0.035, 0.0, abs(uv.x - 0.62));
        float body = smoothstep(0.0, 0.06, uv.x) * smoothstep(1.0, 0.92, uv.x) * (0.30 + 0.75 * grain) * (1.0 - 0.92 * gap);
        vec3 dust = mix(mix(base, white, 0.62), mix(base, vec3(1.0, 0.85, 0.7), 0.5), noise(vec2(uv.x * 9.0, 2.0)));
        // The planet throws its shadow onto the ring
        vec3 sun = transpose(mat3(ModelViewMat)) * KEY;
        vec3 off = place - sun * dot(place, sun) / dot(sun, sun);
        float shadow = smoothstep(0.56, 0.44, length(off)) * step(dot(place, sun), 0.0);
        color = dust * (0.35 + 0.75 * abs(dot(n, KEY)) + 0.25) * (1.0 - 0.85 * shadow);
        alpha = clamp(body * 1.05, 0.0, 1.0);
        dark = mix(dark, 1.0, 0.5);
    } else if (material == 10) { // feather: uv.x from the quill to the tip, uv.y across
        thin = true;
        float across = abs(uv.y);
        // Barbs: fine diagonal lines, split open here and there near the edge
        float slant = uv.x * 52.0 - across * 9.0;
        float barb = 0.5 + 0.5 * sin(slant * PI);
        float split = step(0.80, hash(vec2(floor(slant * 0.5), floor(extra * 97.0) + sign(uv.y))));
        float cut = 1.0 - 0.34 * split * smoothstep(0.3, 1.0, uv.x);
        if (across + 0.05 * barb > cut) {
            discard;
        }
        vec3 b = mix(base * 0.86, mix(base, white, 0.25), smoothstep(0.0, 0.8, uv.x));
        b *= 0.88 + 0.12 * barb;
        vec3 bent = normalize(n + 0.10 * (barb - 0.5) * normalize(vec3(ModelViewMat * vec4(1.0, 0.0, 0.0, 0.0))));
        color = solid(b, bent, v, 0.75, 0.48, 0.45);
        // Sheen along the barbs, and darker where the next feather lies on top
        color += mix(tint, white, 0.6) * pow(1.0 - clamp(facing, 0.0, 1.0), 2.0) * 0.22;
        color *= 0.62 + 0.38 * smoothstep(0.0, 0.55, uv.x);
        float quill = smoothstep(0.075, 0.03, across) * smoothstep(1.0, 0.85, uv.x);
        color = mix(color, mix(b, white, 0.55) * (0.75 + 0.4 * max(dot(n, KEY), 0.0)), quill * 0.85);
    } else if (material == 11) { // polished metal
        if (extra > 0.5) { // engraved vines on the band: uv.y runs around, uv.x is the height
            vec2 q = vec2(uv.y * 48.0, (uv.x - 0.235) * 9.0);
            float vine = q.y - 0.42 * sin(q.x * PI);
            float curl = length(vec2(fract(q.x) - 0.5, (q.y + 0.42 * sign(sin(q.x * PI)) * -0.55) * 0.9)) - 0.20;
            float line = smoothstep(0.16, 0.02, abs(vine)) + smoothstep(0.10, 0.01, abs(curl));
            float inBand = smoothstep(0.085, 0.07, abs(uv.x - 0.235));
            n = normalize(n + vec3(dFdx(line), dFdy(line), 0.0) * -0.9 * inBand);
            base *= 1.0 - 0.35 * clamp(line, 0.0, 1.0) * inBand;
        }
        vec3 r = reflect(-v, n);
        float facingUp = clamp(facing, 0.0, 1.0);
        vec3 mirror = studio(r) * 1.15 + 0.10;
        mirror = mix(mirror, vec3(dot(mirror, vec3(0.333))), 0.35);
        color = base * (mirror * 1.15 + 0.16 + 0.42 * smoothstep(-0.6, 1.0, dot(n, KEY)));
        color += mix(base, white, 0.5) * pow(1.0 - facingUp, 4.0) * 0.55;
        color += mix(base, white, 0.65) * (highlight(n, v, KEY, 0.22) * 0.9 + highlight(n, v, BACK, 0.3) * 0.4);
    } else if (material == 12) { // pure light
        float f = clamp(abs(facing), 0.0, 1.0);
        color = mix(tint, white, 0.05 + 0.60 * smoothstep(0.35, 1.0, f)) * 1.12;
        shine = 0.3;
        dark = 1.0;
    } else if (material == 13) { // horn: uv.x from root to tip
        vec2 q = vec2(uv.y * 9.0, uv.x * 20.0);
        // Cracks: the borders between cells
        float d1 = 9.0;
        float d2 = 9.0;
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                vec2 cell = floor(q) + vec2(i, j);
                vec2 wrapped = vec2(mod(cell.x, 9.0), cell.y);
                float d = length(cell + 0.15 + 0.7 * vec2(hash(wrapped), hash(wrapped + 31.7)) - q);
                d2 = min(max(d, d1), d2);
                d1 = min(d, d1);
            }
        }
        float pulse = 0.75 + 0.25 * sin(time * 2.2 - uv.x * 9.0);
        float crack = smoothstep(0.13, 0.02, d2 - d1) * smoothstep(0.70, 0.30, uv.x) * smoothstep(0.03, 0.14, uv.x) * smoothstep(0.25, 0.65, noise(q * 0.45 + 3.0));
        float glowing = exp(-(d2 - d1) * 6.0) * smoothstep(0.62, 0.2, uv.x) * 0.22 * smoothstep(0.25, 0.65, noise(q * 0.45 + 3.0));
        float grain = noise(vec2(uv.y * 60.0, uv.x * 5.0));
        vec3 b = mix(base * (0.75 + 0.45 * grain), base * 1.5 + 0.03, extra * 0.6);
        color = solid(b, n, v, 0.15, 0.30, 1.1);
        // The tip glows like hot iron
        float tip = smoothstep(0.55, 1.0, uv.x);
        vec3 fire = mix(tint, vec3(1.0, 0.95, 0.85), 0.35);
        color = mix(color, tint * (0.55 + 0.6 * clamp(facing, 0.0, 1.0)) + color * 0.4, tip * 0.85);
        color += fire * (crack * 1.9 + glowing + tip * tip * 0.55) * pulse;
        dark = mix(dark, 1.0, clamp(crack + tip, 0.0, 1.0));
    } else if (material == 14) { // fur, drawn in several layers that get thinner towards the outside
        vec3 q = place * 62.0;
        vec3 cell = floor(q);
        float closest = 9.0;
        float strand = 0.0;
        for (int i = 0; i < 8; i++) {
            vec3 c = cell + vec3(i & 1, (i >> 1) & 1, (i >> 2) & 1) * sign(fract(q) - 0.5);
            float random = hash(c.xy + c.z * 17.3);
            vec3 at = c + 0.25 + 0.5 * vec3(random, hash(c.yz + 5.1 + c.x * 3.7), hash(c.zx + 9.4 + c.y * 7.1));
            float d = length(q - at);
            if (d < closest) {
                closest = d;
                strand = random;
            }
        }
        if (layer > 0.0 && closest > mix(0.62, 0.10, layer) * (0.7 + 0.6 * strand)) {
            discard;
        }
        thin = layer > 0.0;
        vec3 b = base * (0.50 + 0.50 * layer + 0.22 * (strand - 0.5));
        float lit = smoothstep(-0.8, 1.0, dot(n, KEY));
        color = mix(b * b * 0.6 + b * 0.2, b, lit) * (0.55 + 0.62 * lit);
        color += mix(base, white, 0.5) * pow(1.0 - clamp(facing, 0.0, 1.0), 2.5) * (0.18 + 0.35 * max(dot(n, BACK), 0.0)) * layer;
    } else if (material == 15) { // wing skin: uv from the bones to the edge
        thin = true;
        float vein = smoothstep(0.05, 0.0, abs(noise(uv * vec2(5.0, 9.0)) - 0.5)) * 0.5;
        vec3 b = mix(base, base * vec3(0.55, 0.45, 0.60), vein + 0.35 * smoothstep(0.75, 1.0, uv.x));
        color = solid(b, n, v, 0.35, 0.50, 0.35);
        color += tint * vec3(1.0, 0.75, 0.8) * max(dot(-n, KEY), 0.0) * 0.30;
        color += tint * pow(1.0 - clamp(abs(facing), 0.0, 1.0), 2.5) * 0.35;
    } else if (material == 16) { // braided straw: uv.x from tip to rim, uv.y around
        thin = true;
        float rows = uv.x * 34.0;
        float row = floor(rows);
        // Blades stay equally wide, so there are more of them further out
        float count = floor(6.0 + uv.x * 20.0) * 8.0;
        float along = uv.y * count + 0.5 * mod(row, 2.0);
        vec2 q = vec2(fract(along) - 0.5, fract(rows) - 0.5);
        float slant = mod(row, 2.0) * 2.0 - 1.0;
        float blade = q.x + slant * q.y * 0.8;
        blade = fract(blade + 0.5) - 0.5;
        float round_ = sqrt(max(1.0 - 3.4 * blade * blade, 0.0));
        float seam = smoothstep(0.50, 0.36, abs(blade)) * smoothstep(0.5, 0.40, abs(q.y));
        float fibre = noise(vec2(along * 9.0 + slant * rows * 6.0, rows * 1.5)) * 0.5 + noise(vec2(along * 23.0, rows * 3.0)) * 0.5;
        float id = hash(vec2(floor(along + slant * q.y * 0.8), row));
        vec3 b = mix(base * vec3(0.86, 0.76, 0.60), base * vec3(1.05, 1.06, 1.08), id * 0.55 + fibre * 0.45);
        b *= (0.42 + 0.58 * seam) * (0.70 + 0.30 * round_);
        vec3 bent = normalize(n + 0.45 * blade * normalize(cross(n, vec3(0.3, 1.0, 0.2))));
        color = solid(b, bent, v, 0.5, 0.48, 0.30);
        if (!gl_FrontFacing) { // light falls through from above
            color = b * vec3(0.50, 0.40, 0.30) + b * vec3(1.0, 0.75, 0.45) * 0.28 * (1.0 - seam * 0.5);
        }
    } else if (material == 17) { // white point of light in an eye
        color = white * 1.05;
        dark = 1.0;
    } else if (material == 19) { // soft light around something bright
        if (!gl_FrontFacing) {
            discard;
        }
        thin = true;
        float f = clamp(facing, 0.0, 1.0);
        color = mix(tint, white, 0.15 * f) * 1.1;
        alpha = pow(f, 3.2) * (0.42 + 0.06 * sin(time * 2.5));
        shine = 1.0;
        dark = 1.0;
    } else if (material == 20) { // pearl
        color = solid(base * vec3(0.95, 0.94, 0.96), n, v, 0.85, 0.26, 1.0);
        float f = clamp(facing, 0.0, 1.0);
        color += (rainbow(f * 0.9 + 0.25 * n.x) - 0.5) * 0.14 + white * 0.05;
    } else if (material == 21) { // velvet: dark when seen from the front, bright at the folds
        float f = clamp(facing, 0.0, 1.0);
        float pile = 0.5 * noise(place.xz * 42.0 + place.y * 23.0) + 0.5 * noise(place.xy * 95.0 + place.z * 50.0);
        float lit = smoothstep(-0.5, 1.0, dot(n, KEY));
        color = base * (0.26 + 0.62 * lit) * (0.82 + 0.36 * pile);
        float sheen = pow(1.0 - f, 2.2);
        color += mix(base, tint, 0.5) * sheen * (0.55 + 0.75 * lit) + mix(tint, white, 0.35) * sheen * sheen * 0.30;
        color += base * smoothstep(0.55, 0.95, dot(normalize(KEY + v), n)) * 0.16;
    } else if (material == 22) { // thick hairs and threads
        color = solid(base * (0.80 + 0.20 * uv.x), n, v, 0.85, 0.45, 0.30);
    } else if (material == 23) { // twisted cord: uv.y along it, uv.x around it
        float twist = 0.5 + 0.5 * sin((uv.y * 190.0 + uv.x * 2.0) * PI);
        twist = mix(twist, 0.5 + 0.5 * sin((uv.x * 46.0 + uv.y * 2.0) * PI), step(0.5, vertexColor.a));
        color = solid(base * (0.55 + 0.45 * twist), normalize(n + 0.25 * (twist - 0.5)), v, 0.5, 0.45, 0.35);
    } else if (material == 24) { // steel blade: uv.x from the edge (0) to the middle (1), uv.y from the guard to the tip
        vec3 r = reflect(-v, n);
        // Fine lines from polishing bend the light along the blade
        float line = noise(vec2(uv.x * 90.0, uv.y * 6.0)) * 0.6 + noise(vec2(uv.x * 210.0, uv.y * 11.0)) * 0.4;
        vec3 mirror = studio(normalize(r + vec3(0.0, (line - 0.5) * 0.16, 0.0)));
        mirror = mix(mirror, vec3(dot(mirror, vec3(0.333))), 0.45);
        float edge = smoothstep(0.50, 0.44, uv.x);
        vec3 steel = base * (0.90 + 0.20 * (line - 0.5));
        if (extra > 2.5) { // glass-like blade of the blossom sword
            steel = mix(base, white, 0.25);
            mirror = mirror * 0.75 + base * 0.30;
        } else if (extra > 1.5) { // engraved middle
            vec2 q = vec2((uv.x - 0.78) * 10.0, uv.y * 26.0);
            float vine = smoothstep(0.30, 0.05, abs(q.x - 1.1 * sin(q.y * 1.7))) * smoothstep(0.66, 0.56, uv.y) * step(0.56, uv.x);
            steel = mix(steel, vec3(1.0, 0.77, 0.34), vine * 0.85);
        } else if (extra > 0.5) { // the wavy line where a katana was hardened
            float wave = 0.30 + 0.07 * sin(uv.y * 60.0) + 0.05 * sin(uv.y * 23.0 + 1.0) + 0.05 * noise(vec2(uv.y * 80.0, 1.0));
            float hard = smoothstep(wave + 0.05, wave - 0.03, uv.x);
            steel = mix(steel * 0.78, vec3(1.0), hard * 0.70);
            steel += 0.25 * smoothstep(0.035, 0.0, abs(uv.x - wave));
        }
        float lit = smoothstep(-0.5, 1.0, dot(n, KEY));
        color = steel * (mirror * 0.90 + 0.10 + 0.26 * lit);
        color += white * (min(highlight(n, v, KEY, 0.20), 1.0) * 0.30 + highlight(n, v, BACK, 0.28) * 0.30);
        color += white * edge * (0.10 + 0.30 * pow(1.0 - clamp(facing, 0.0, 1.0), 2.0));
        // A glint runs along the blade from time to time
        float glint = exp(-pow((uv.y - fract(time * 0.16) * 2.6 + 0.4 + uv.x * 0.10) * 16.0, 2.0));
        color += white * glint * 0.55;
    } else if (material == 25) { // black metal with fire inside
        vec2 q = vec2(uv.x * 5.0 + 0.4 * noise(vec2(uv.y * 9.0, 2.0)), uv.y * 17.0);
        float d1 = 9.0;
        float d2 = 9.0;
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                vec2 cell = floor(q) + vec2(i, j);
                float d = length(cell + 0.15 + 0.7 * vec2(hash(cell), hash(cell + 31.7)) - q);
                d2 = min(max(d, d1), d2);
                d1 = min(d, d1);
            }
        }
        float pulse = 0.70 + 0.30 * sin(time * 2.4 - uv.y * 10.0);
        float crack = smoothstep(0.12, 0.015, d2 - d1);
        float heart = smoothstep(0.94, 1.0, uv.x);
        vec3 stone = base * (0.65 + 0.7 * noise(uv * vec2(40.0, 120.0)));
        color = solid(stone, n, v, 0.15, 0.24, 0.16);
        vec3 fire = mix(tint, vec3(1.0, 0.93, 0.80), 0.22);
        color += fire * (crack * 1.35 + heart * 1.4) * pulse + tint * exp(-(d2 - d1) * 5.0) * 0.30 * pulse;
        dark = mix(dark, 1.0, clamp(crack + heart, 0.0, 1.0));
    } else if (material == 26) { // handle wrapped with crossed silk, rough skin between the bands
        vec2 q = vec2(uv.y * 4.0, uv.x * 11.0);
        float a = abs(fract(q.x + q.y) - 0.5);
        float b = abs(fract(q.x - q.y) - 0.5);
        float band = max(smoothstep(0.30, 0.25, a), smoothstep(0.30, 0.25, b));
        float over = step(fract((floor(q.x + q.y) + floor(q.x - q.y)) * 0.5), 0.25);
        float round_ = mix(1.0 - 2.4 * a * a * 2.0, 1.0 - 2.4 * b * b * 2.0, over);
        float thread = 0.90 + 0.10 * sin((over > 0.5 ? q.x + q.y : q.x - q.y) * 90.0);
        vec3 silk = base * (0.50 + 0.50 * round_) * thread;
        vec3 skin = vec3(0.93, 0.90, 0.82) * (0.62 + 0.38 * noise(vec2(uv.y * 70.0, uv.x * 150.0)));
        color = solid(mix(skin * 0.8, silk, band), n, v, 0.6, 0.55, 0.25);
    } else if (material == 27) { // scales
        vec2 q = vec2(uv.y * 9.0, uv.x * 15.0);
        q.x += 0.5 * mod(floor(q.y), 2.0);
        vec2 f = vec2(fract(q.x) - 0.5, fract(q.y));
        float d = length(vec2(f.x, (f.y - 0.1) * 0.62));
        vec3 b = base * (0.45 + 0.85 * smoothstep(0.55, 0.05, d)) + tint * 0.22 * smoothstep(0.10, 0.0, abs(d - 0.46));
        color = solid(b, normalize(n + vec3(f.x, 0.3 - f.y, 0.0) * 0.45), v, 0.3, 0.30, 0.9);
    } else if (material == 28) { // core of a laser
        float f = clamp(facing, 0.0, 1.0);
        float flicker = 0.97 + 0.03 * sin(time * 50.0 + uv.x * 30.0);
        vec3 deep = pow(tint, vec3(1.7)) * 1.9;
        color = mix(deep, vec3(1.2), smoothstep(0.60, 0.98, f)) * flicker;
        dark = 1.0;
    } else if (material == 29) { // eye of the dragon: uv from -1 to 1
        float look = 0.10 * sin(time * 0.7) + 0.05 * sin(time * 2.3);
        vec2 q = uv - vec2(look, 0.0);
        float d = length(q);
        float a = atan(q.y, q.x);
        float fibre = noise(vec2(a * 12.0, d * 5.0)) * 0.6 + noise(vec2(a * 31.0, d * 9.0)) * 0.4;
        vec3 iris = mix(mix(tint, vec3(1.0, 0.92, 0.55), 0.55), tint * 0.45, smoothstep(0.15, 0.85, d)) * (0.65 + 0.7 * fibre);
        float blink = smoothstep(0.985, 1.0, sin(time * 0.9));
        float pupil = smoothstep(0.05, 0.0, abs(q.x) - 0.11 * sqrt(max(1.0 - q.y * q.y * 1.5, 0.0)));
        color = mix(iris, vec3(0.02, 0.01, 0.02), pupil);
        color = mix(color, vec3(0.05, 0.03, 0.04), smoothstep(0.84, 0.98, d));
        color = mix(color, vec3(0.16, 0.12, 0.15), blink);
        color += studio(reflect(-v, n)) * 0.10 + white * highlight(n, v, KEY, 0.14) * 0.7;
        dark = 1.0;
    } else { // mouth
        color = vertexColor.rgb * (0.7 + 0.4 * max(dot(n, KEY), 0.0));
        dark = 1.0;
    }

    color *= dark;
    // Bright light fades to white softly instead of being cut off
    color = mix(color, 1.0 - exp(-color * 1.35), 0.55);
    // Smooth edges: the outline of round shapes fades within one pixel
    if (!thin) {
        if (!gl_FrontFacing) {
            discard;
        }
        float smoothAt = fwidth(facing);
        alpha *= clamp(facing / max(smoothAt, 1.0e-4) + 0.25, 0.0, 1.0);
    }
    alpha *= ColorModulator.a;
    if (alpha < 0.01) {
        discard;
    }
    fragColor = vec4(color * alpha, alpha * (1.0 - shine));
}
