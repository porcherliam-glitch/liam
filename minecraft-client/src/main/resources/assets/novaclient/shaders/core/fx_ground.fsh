#version 330

// Changes the finished terrain: 0 snow, 1 rain puddles that mirror the world, 2 a neon grid, 3 another color, 4 real water.
// Sampler0 = picture, Sampler1 = depth, Sampler2 = height of the highest block for every column around the camera,
// for water the packed depth of what is below it
uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform sampler2D Sampler2;
layout(std140) uniform NovaFx {
    vec4 P[16];
};
#define CAMERA P[4].xyz
#define TIME P[4].w
#define STYLE int(P[5].x)
#define AMOUNT P[5].y
#define GLOSS P[5].z
#define OUTSIDE P[5].w
#define TINT P[6].rgb
#define HORIZON P[7].rgb
#define TOP P[8].rgb
#define MAP P[9].xy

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
    return noise(p) * 0.55 + noise(p * 2.1 + 7.3) * 0.28 + noise(p * 4.3 + 3.1) * 0.17;
}

// Place relative to the camera
vec3 placeAt(vec2 at) {
    vec4 p = mat4(P[0], P[1], P[2], P[3]) * vec4(vec3(at, texture(Sampler1, at).r) * 2.0 - 1.0, 1.0);
    return p.xyz / p.w;
}

// Rings of falling drops
vec2 drops(vec2 p) {
    vec2 bend = vec2(0.0);
    for (int i = 0; i < 2; i++) {
        vec2 q = p * (i == 0 ? 1.3 : 2.1) + float(i) * 17.0;
        vec2 cell = floor(q);
        float start = hash(cell + float(i) * 5.0);
        float age = fract(TIME * 0.9 + start);
        vec2 off = fract(q) - 0.5 - 0.5 * (vec2(hash(cell + 3.0 + floor(TIME * 0.9 + start)), hash(cell + 8.0 + floor(TIME * 0.9 + start))) - 0.5);
        float d = length(off);
        float ring = sin((d - age * 0.45) * 48.0) * smoothstep(0.07, 0.0, abs(d - age * 0.45)) * (1.0 - age);
        bend += off / max(d, 0.02) * ring;
    }
    return bend;
}

// What a ray sees: first on the screen, else in the sky
vec3 mirrored(vec3 place, vec3 r, float away) {
    vec3 seen = mix(HORIZON, TOP, smoothstep(0.0, 0.7, r.y));
    mat4 toScreen = mat4(P[10], P[11], P[12], P[13]);
    float stride = 0.25 + away * 0.05;
    vec3 at = place + r * stride * (0.4 + 0.6 * hash(gl_FragCoord.xy));
    for (int i = 0; i < 26; i++) {
        vec4 clip = toScreen * vec4(at, 1.0);
        vec2 spot = clip.xy / clip.w * 0.5 + 0.5;
        if (clip.w <= 0.0 || any(lessThan(spot, vec2(0.0))) || any(greaterThan(spot, vec2(1.0)))) {
            break;
        }
        float there = texture(Sampler1, spot).r;
        float mine = clip.z / clip.w * 0.5 + 0.5;
        if (there < mine && there < 1.0) {
            float behind = length(at) - length(placeAt(spot));
            if (behind < stride * 2.5) {
                vec2 border = smoothstep(vec2(0.0), vec2(0.12), spot) * smoothstep(vec2(1.0), vec2(0.88), spot);
                seen = mix(seen, texture(Sampler0, spot).rgb, border.x * border.y);
                break;
            }
        }
        at += r * stride;
        stride *= 1.16;
    }
    return seen;
}

float waveHeight(vec2 p) {
    return noise(p * 0.55 + TIME * 0.35) * 0.55 + noise(p.yx * 1.3 - TIME * 0.5) * 0.28 + noise(p * 2.9 + vec2(TIME * 0.9, -TIME * 0.6)) * 0.17;
}

vec3 water(vec3 scene, vec3 place, vec3 world, vec3 n, float away) {
    vec3 packed_ = texture(Sampler2, uv).rgb;
    float below = dot(packed_, vec3(1.0, 1.0 / 255.0, 1.0 / 65025.0));
    float now = texture(Sampler1, uv).r;
    float level = fract(world.y + 0.002);
    // Only what the see-through blocks have changed, and only tops that are a little lower than a full block
    if (below - now < 1.0e-6 || n.y < 0.55 || level < 0.03 || level > 0.97) {
        return scene;
    }
    vec4 ground = mat4(P[0], P[1], P[2], P[3]) * vec4(vec3(uv, below) * 2.0 - 1.0, 1.0);
    float thick = below >= 0.99999 ? 30.0 : max(length(ground.xyz / ground.w) - away, 0.0);
    vec2 p = world.xz;
    float near = smoothstep(60.0, 5.0, away);
    float e = 0.12;
    vec2 slope = vec2(waveHeight(p + vec2(e, 0.0)) - waveHeight(p - vec2(e, 0.0)), waveHeight(p + vec2(0.0, e)) - waveHeight(p - vec2(0.0, e))) / (2.0 * e);
    vec3 m = normalize(vec3(-slope.x * 0.22 * (0.25 + near) * AMOUNT * 1.6, 1.0, -slope.y * 0.22 * (0.25 + near) * AMOUNT * 1.6));
    vec3 v = normalize(place);
    // The bottom bends with the waves
    vec2 bent = clamp(uv + m.xz * 0.05 * min(thick, 2.0) / max(away * 0.35, 1.0), 0.001, 0.999);
    vec3 through = texture(Sampler0, texture(Sampler1, bent).r < now - 0.0005 ? uv : bent).rgb;
    vec3 deep = TINT * (0.05 + 0.30 * dot(HORIZON, vec3(0.333)));
    vec3 body = mix(deep, mix(through, through * (0.55 + TINT * 0.9), 0.55), exp(-thick * 0.22));
    vec3 r = reflect(v, m);
    r.y = abs(r.y);
    float f = 0.03 + 0.97 * pow(1.0 - max(dot(-v, m), 0.0), 5.0);
    vec3 color = mix(body, mirrored(place, r, away), clamp(f * GLOSS * 1.25, 0.0, 0.95));
    // Glitter of the sun
    vec3 sun = P[14].xyz;
    color += P[15].rgb * pow(max(dot(r, sun), 0.0), 260.0) * 2.2 * P[14].w;
    // Light patterns on the bottom and foam along the shore
    float net = 1.0 - abs(noise(p * 1.9 + TIME * 0.6) - noise(p * 1.7 - TIME * 0.5)) * 3.2;
    color += through * smoothstep(0.72, 1.0, net) * 0.35 * exp(-thick * 0.5) * near;
    float foam = smoothstep(0.30, 0.02, thick * abs(v.y)) * smoothstep(0.35, 0.75, noise(p * 6.0 + TIME * 0.8) + 0.25);
    return mix(color, vec3(0.92, 0.96, 1.0) * (0.25 + 0.75 * dot(HORIZON, vec3(0.333))), foam * 0.55);
}

void main() {
    vec3 scene = texture(Sampler0, uv).rgb;
    float depth = texture(Sampler1, uv).r;
    if (depth >= 1.0) {
        fragColor = vec4(scene, 1.0);
        return;
    }
    vec2 texel = 1.0 / vec2(textureSize(Sampler1, 0));
    vec3 place = placeAt(uv);
    // The flatter of both neighbors, so that edges of blocks stay sharp
    vec3 right = placeAt(uv + vec2(texel.x, 0.0)) - place;
    vec3 left = place - placeAt(uv - vec2(texel.x, 0.0));
    vec3 up = placeAt(uv + vec2(0.0, texel.y)) - place;
    vec3 down = place - placeAt(uv - vec2(0.0, texel.y));
    vec3 n = normalize(cross(dot(right, right) < dot(left, left) ? right : left, dot(up, up) < dot(down, down) ? up : down));
    if (dot(n, place) > 0.0) {
        n = -n;
    }
    float away = length(place);
    vec3 world = place + CAMERA;
    float flat_ = smoothstep(0.75, 0.95, n.y);
    float light = dot(scene, vec3(0.299, 0.587, 0.114));

    // Only where nothing is above the ground
    float open = 1.0;
    if (OUTSIDE > 0.5) {
        vec2 column = floor(place.xz - MAP - n.xz * 0.02);
        if (all(greaterThanEqual(column, vec2(0.0))) && all(lessThan(column, vec2(128.0)))) {
            vec4 raw = texelFetch(Sampler2, ivec2(column), 0);
            float top = floor(raw.r * 255.0 + 0.5) * 256.0 + floor(raw.g * 255.0 + 0.5) - 512.0;
            open = smoothstep(top - 1.2, top - 0.6, place.y + P[9].z);
        }
    }

    vec3 color = scene;
    if (STYLE == 0) { // snow
        float drift = clouds(world.xz * 0.9) * 0.6 + clouds(world.xz * 4.3 + 5.0) * 0.4;
        // Snow also sticks to the upper edge of the sides
        float side = (1.0 - flat_) * smoothstep(0.70 + 0.2 * drift, 0.98, fract(world.y - 0.001)) * step(-0.3, n.y);
        float cover = clamp(flat_ * smoothstep(0.92 - AMOUNT, 1.12 - AMOUNT, 1.0 - drift) + side * AMOUNT, 0.0, 1.0) * open;
        float shade = clamp(light * 2.3, 0.10, 1.0);
        vec3 snow = mix(vec3(0.62, 0.72, 0.92), vec3(0.97, 0.985, 1.0), 0.55 + 0.45 * drift) * shade;
        vec2 grain = floor(world.xz * 52.0);
        float spark = step(0.9935, hash(grain)) * step(0.75, fract(hash(grain + 9.0) + dot(normalize(place), vec3(2.0, 3.0, 1.0))));
        snow += spark * shade * 0.9 * smoothstep(18.0, 4.0, away);
        color = mix(scene, snow, cover);
    } else if (STYLE == 1) { // wet
        float pool = smoothstep(1.0 - AMOUNT, 1.10 - AMOUNT, clouds(world.xz * 0.33 + 3.0) * 1.15);
        float wet = open * (0.45 + 0.55 * flat_);
        color = scene * mix(1.0, 0.62, wet * 0.85);
        color = mix(vec3(dot(color, vec3(0.333))), color, 1.0 + 0.25 * wet);
        float mirror = flat_ * open * mix(0.20, 1.0, pool) * GLOSS;
        if (mirror > 0.01) {
            vec3 v = normalize(place);
            vec2 wave = (drops(world.xz) * 0.10 + (vec2(noise(world.xz * 3.0 + TIME * 0.5), noise(world.zx * 3.0 - TIME * 0.4)) - 0.5) * 0.035) * mix(0.5, 1.0, pool)
                * smoothstep(40.0, 6.0, away);
            vec3 m = normalize(vec3(wave.x, 1.0, wave.y));
            vec3 r = reflect(v, m);
            r.y = abs(r.y);
            vec3 seen = mirrored(place, r, away);
            float f = 0.06 + 0.94 * pow(1.0 - max(dot(-v, m), 0.0), 4.0);
            color = mix(color, seen, clamp(f * mirror * 1.35, 0.0, 0.92));
        }
    } else if (STYLE == 3) { // another color
        color = mix(scene, light * 1.5 * mix(TINT, vec3(1.0), 0.15) + scene * 0.12, AMOUNT);
    } else if (STYLE == 4) {
        color = water(scene, place, world, n, away);
    } else { // neon grid
        vec3 cell = abs(fract(world + 0.5) - 0.5);
        vec3 side = abs(n);
        vec2 q = side.y > 0.5 ? cell.xz : side.x > 0.5 ? cell.yz : cell.xy;
        float d = min(q.x, q.y);
        float width = 0.010 + away * 0.0012;
        float line = smoothstep(width * 2.0, width * 0.5, d) + 0.45 * exp(-d * 15.0);
        float pulse = 0.65 + 0.35 * sin(length(world.xz - CAMERA.xz) * 0.55 - TIME * 2.6);
        float fade = smoothstep(70.0, 20.0, away);
        color = mix(scene, scene * 0.16 + TINT * 0.02, AMOUNT * 0.92);
        color += mix(TINT, vec3(1.0), 0.35 * smoothstep(width, 0.0, d)) * line * pulse * fade * (0.35 + 0.9 * AMOUNT);
    }
    fragColor = vec4(color, 1.0);
}
