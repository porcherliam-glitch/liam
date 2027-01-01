#version 330

// All skies of the NOVA Client. SKY_STYLE selects one, so every sky is compiled on its own.
layout(std140) uniform NovaFx {
    vec4 P[16];
};
#define TOP P[4].rgb
#define TIME P[4].w
#define HORIZON P[5].rgb
#define BRIGHTNESS P[5].w
#define ACCENT P[6].rgb
#define DETAIL int(P[6].w)
#define STARS P[7].x

in vec3 ray;
out vec4 fragColor;

const float PI = 3.14159265;

float hash(vec3 p) {
    p = fract(p * vec3(0.1031, 0.1030, 0.0973));
    p += dot(p, p.yxz + 33.33);
    return fract((p.x + p.y) * p.z);
}

vec3 hash3(vec3 p) {
    p = fract(p * vec3(0.1031, 0.1030, 0.0973));
    p += dot(p, p.yxz + 33.33);
    return fract((p.xxy + p.yxx) * p.zyx);
}

float noise(vec3 p) {
    vec3 cell = floor(p);
    vec3 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(
        mix(mix(hash(cell), hash(cell + vec3(1, 0, 0)), f.x), mix(hash(cell + vec3(0, 1, 0)), hash(cell + vec3(1, 1, 0)), f.x), f.y),
        mix(mix(hash(cell + vec3(0, 0, 1)), hash(cell + vec3(1, 0, 1)), f.x), mix(hash(cell + vec3(0, 1, 1)), hash(cell + vec3(1, 1, 1)), f.x), f.y),
        f.z);
}

float clouds(vec3 p, int octaves) {
    float sum = 0.0;
    float weight = 0.5;
    for (int i = 0; i < octaves; i++) {
        sum += weight * noise(p);
        // Turning every layer hides the grid.
        p = mat3(0.00, 1.60, 1.20, -1.60, 0.72, -0.96, -1.20, -0.96, 1.28) * p;
        weight *= 0.5;
    }
    return sum / (1.0 - weight * 2.0 + 0.0001);
}

// Small round stars; the size follows the resolution, so they never flicker.
vec3 stars(vec3 dir, float scale, float share, float twinkle) {
    vec3 p = dir * scale;
    vec3 cell = floor(p);
    vec3 random = hash3(cell);
    if (random.x > share) {
        return vec3(0.0);
    }
    vec3 star = normalize(cell + 0.25 + 0.5 * hash3(cell + 7.7));
    float d = length(dir - star) * scale;
    float pixel = max(length(fwidth(dir)) * scale, 0.02);
    float power = 0.35 + 0.65 * fract(random.y * 17.0);
    float shine = smoothstep(pixel * 1.1 + 0.02, 0.0, d) * min(1.0, 0.10 / pixel + 0.30);
    shine *= 1.0 - twinkle * (0.5 + 0.5 * sin(TIME * (1.0 + random.z * 3.0) + random.y * 40.0));
    vec3 tint = mix(vec3(1.0, 0.82, 0.68), vec3(0.7, 0.84, 1.0), random.z);
    return tint * shine * power * 1.5;
}

// A few big stars with rays.
vec3 bigStars(vec3 dir, float scale, float share) {
    vec3 p = dir * scale;
    vec3 cell = floor(p);
    vec3 random = hash3(cell + 91.0);
    if (random.x > share) {
        return vec3(0.0);
    }
    // Only where the sky runs through the middle of the cell, or the rays would be cut off.
    if (abs(length(cell + 0.5) - scale) > 0.22) {
        return vec3(0.0);
    }
    vec3 star = normalize(cell + 0.5);
    vec3 side = normalize(cross(star, vec3(0.13, 1.0, 0.21)));
    vec2 q = vec2(dot(dir, side), dot(dir, cross(side, star))) * scale;
    float d = length(q);
    float rays = exp(-abs(q.x) * 38.0) * exp(-abs(q.y) * 7.0) + exp(-abs(q.y) * 38.0) * exp(-abs(q.x) * 7.0);
    float pulse = 0.75 + 0.25 * sin(TIME * 1.3 + random.y * 30.0);
    float shine = (exp(-d * d * 420.0) * 1.6 + rays * 0.8 * pulse + exp(-d * 9.0) * 0.16) * smoothstep(0.42, 0.15, d);
    return mix(vec3(1.0, 0.86, 0.75), vec3(0.75, 0.87, 1.0), random.z) * shine * step(0.2, dot(dir, star));
}

vec3 allStars(vec3 dir) {
    // The small ones come in groups, like in a real sky.
    float crowd = smoothstep(0.35, 0.75, noise(dir * 5.0 + 40.0));
    return (stars(dir, 60.0, 0.05, 0.6) * 1.3 + stars(dir, 130.0, 0.02 + 0.05 * crowd, 0.4) * 0.8 + bigStars(dir, 7.0, 0.20)) * STARS;
}

#if SKY_STYLE == 0
// Colored gas clouds between the stars.
vec3 sky(vec3 dir) {
    vec3 p = dir * 2.1 + vec3(0.0, TIME * 0.006, TIME * 0.009);
    vec3 warp = vec3(clouds(p + 1.7, 3), clouds(p + 9.2, 3), clouds(p + 4.1, 3)) - 0.5;
    float gas = clouds(p + warp * 2.2, DETAIL);
    float veil = clouds(p * 1.7 - warp * 1.6 + 11.0, DETAIL);
    float dark = clouds(p * 2.6 + warp * 2.6 + 23.0, DETAIL);
    vec3 color = mix(HORIZON, TOP, smoothstep(-0.15, 0.7, dir.y));
    float body = smoothstep(0.44, 0.80, gas);
    vec3 second = mix(ACCENT, ACCENT.brg, 0.55);
    color += mix(ACCENT, second, smoothstep(0.38, 0.66, veil)) * body * (0.55 + 0.9 * body);
    color += second * smoothstep(0.50, 0.85, veil) * 0.38;
    float core = smoothstep(0.66, 0.92, gas);
    color += mix(ACCENT, vec3(1.0), 0.65) * core * core * 1.1;
    float dust = smoothstep(0.52, 0.72, dark) * 0.72;
    color *= 1.0 - dust;
    return color + allStars(dir) * (1.0 - dust) * (1.0 - body * 0.35);
}

#elif SKY_STYLE == 1
// Curtains of light: many thin slices above each other.
vec3 sky(vec3 dir) {
    vec3 color = mix(HORIZON, TOP, smoothstep(-0.05, 0.55, dir.y));
    vec3 light = vec3(0.0);
    if (dir.y > 0.02) {
        int steps = 8 + DETAIL * 6;
        float jitter = hash(vec3(gl_FragCoord.xy, 3.0));
        for (int i = 0; i < steps; i++) {
            float level = (float(i) + jitter) / float(steps);
            float height = 1.0 + level * 0.95;
            vec2 at = dir.xz / (dir.y + 0.12) * height;
            float bend = noise(vec3(at * 0.55, TIME * 0.035)) * 2.6 + noise(vec3(at * 1.5, TIME * 0.06 + 5.0)) * 0.7;
            float line = abs(sin(at.x * 0.55 + at.y * 1.05 + bend * 2.0));
            float curtain = pow(1.0 - line, 7.0);
            float folds = 0.45 + 0.55 * noise(vec3(at * vec2(7.0, 3.0), TIME * 0.35));
            float patches = smoothstep(0.22, 0.62, noise(vec3(at * 0.35 + 7.0, TIME * 0.02)));
            float fall = exp(-level * 2.6) * smoothstep(0.0, 0.07, level);
            vec3 tint = mix(ACCENT, mix(ACCENT.brg, vec3(0.75, 0.25, 1.0), 0.5), smoothstep(0.05, 0.75, level));
            light += tint * curtain * folds * patches * fall;
        }
        light *= 10.0 / float(steps) * smoothstep(0.02, 0.24, dir.y);
    }
    color += ACCENT * 0.10 * exp(-max(dir.y, 0.0) * 5.0);
    float cover = clamp(dot(light, vec3(0.5)), 0.0, 1.0);
    return color + allStars(dir) * (1.0 - cover) + light;
}

#elif SKY_STYLE == 2
// The Milky Way across the whole sky.
vec3 sky(vec3 dir) {
    vec3 axis = normalize(vec3(0.55, 0.42, 0.72));
    float away = dot(dir, axis);
    vec3 p = dir * 3.0;
    float wave = clouds(p + 3.0, 3) - 0.5;
    float band = exp(-pow((away + wave * 0.22) * 4.2, 2.0));
    float fine = clouds(p * 2.4 + 17.0, DETAIL);
    float dust = smoothstep(0.42, 0.66, clouds(p * vec3(1.6) + wave + 31.0, DETAIL)) * exp(-pow((away + wave * 0.1) * 8.5, 2.0));
    vec3 middle = normalize(cross(axis, vec3(0.2, 1.0, -0.3)));
    float heart = pow(max(dot(dir, middle), 0.0), 5.0);
    vec3 color = mix(HORIZON, TOP, smoothstep(-0.1, 0.6, dir.y));
    vec3 glow = mix(ACCENT, vec3(1.0, 0.82, 0.66), 0.25 + 0.6 * heart);
    color += glow * band * (0.12 + 0.95 * fine * fine) * (0.8 + 1.7 * heart);
    color += ACCENT.brg * band * smoothstep(0.58, 0.85, clouds(p * 3.1 + 51.0, DETAIL)) * 0.55;
    color *= 1.0 - 0.82 * dust;
    vec3 many = stars(dir, 210.0, 0.02 + 0.22 * band, 0.15) * (0.25 + 0.6 * band) * STARS;
    return color + (allStars(dir) + many) * (1.0 - 0.75 * dust);
}

#elif SKY_STYLE == 3
// A striped sun low above the horizon, like on old music covers.
vec3 sky(vec3 dir) {
    vec3 sunDir = normalize(vec3(0.0, 0.17, -1.0));
    float h = dir.y;
    vec3 color = mix(HORIZON, mix(HORIZON, TOP, 0.62), smoothstep(-0.02, 0.28, h));
    color = mix(color, TOP, smoothstep(0.16, 0.75, h));
    float toSun = max(dot(dir, sunDir), 0.0);
    color += mix(HORIZON, ACCENT, 0.5) * pow(toSun, 5.0) * 0.55;
    color += allStars(dir) * smoothstep(0.30, 0.75, h);
    // Long thin clouds
    vec2 around = normalize(dir.xz + 1.0e-4) * 2.2;
    float streaks = smoothstep(0.52, 0.80, clouds(vec3(around.x + TIME * 0.012, h * 15.0, around.y), DETAIL)) * smoothstep(0.0, 0.1, h) * smoothstep(0.62, 0.15, h);
    color = mix(color, mix(ACCENT, HORIZON, 0.45) * 1.1, streaks * 0.55);
    if (dir.z < 0.0) {
        vec2 q = vec2(dir.x, h - sunDir.y) / -dir.z;
        float d = length(q);
        float pixel = fwidth(d);
        float disc = smoothstep(0.30 + pixel, 0.30 - pixel, d);
        float y = (q.y + 0.30) / 0.60;
        float stripe = fract(y * 9.0 - TIME * 0.05);
        float gap = mix(0.62, 0.0, smoothstep(0.0, 0.62, y));
        float soft = fwidth(y * 9.0) + 0.01;
        float cut = smoothstep(gap - soft, gap + soft, stripe) + step(0.62, y);
        vec3 sun = mix(vec3(1.0, 0.22, 0.52), ACCENT + 0.08, smoothstep(0.05, 0.85, y)) * 1.15;
        color = mix(color, sun, disc * clamp(cut, 0.0, 1.0));
        color += mix(HORIZON, ACCENT, 0.5) * exp(-max(d - 0.30, 0.0) * 7.0) * 0.42 * (1.0 - disc);
    }
    return color;
}

#elif SKY_STYLE == 4
// Light is bent around the hole, so the stars and the glowing disc wrap over it.
vec3 sky(vec3 dir) {
    vec3 hole = normalize(vec3(0.25, 0.48, -1.0));
    vec3 side = normalize(cross(vec3(0.0, 1.0, 0.0), hole));
    vec3 above = cross(hole, side);
    float tilt = 0.32;
    vec3 tilted = above * cos(tilt) + side * sin(tilt);
    side = side * cos(tilt) - above * sin(tilt);
    above = tilted;
    float facing = dot(dir, hole);
    vec2 q = vec2(dot(dir, side), dot(dir, above)) / max(facing, 0.05);
    float d = length(q);
    const float R = 0.13;
    float near = smoothstep(1.2, 0.25, d) * step(0.05, facing);
    float bend = near * R * R * 1.9 / max(d * d, 0.006);
    vec3 bent = normalize(dir - (side * q.x + above * q.y) / max(d, 0.001) * bend * 0.55);
    vec3 color = mix(HORIZON, TOP, smoothstep(-0.1, 0.5, dir.y));
    float haze = clouds(bent * 2.3 + vec3(0.0, TIME * 0.004, 2.0), DETAIL);
    color += ACCENT * smoothstep(0.5, 0.9, haze) * 0.20;
    color += allStars(bent);
    if (near > 0.0) {
        float shadow = smoothstep(R * 1.02, R * 0.95, d);
        float spin = TIME * 0.45;
        // The far half of the disc, bent over the top and the bottom of the hole.
        float angle = atan(q.y, q.x);
        float swirl = clouds(vec3(d * 30.0, sin(angle + 6.0 * d - spin) * 2.2, cos(angle + 6.0 * d - spin) * 2.2), DETAIL);
        float halo = smoothstep(R * 1.0, R * 1.10, d) * exp(-max(d - R * 1.10, 0.0) * 24.0);
        float light = halo * (0.30 + 1.05 * swirl) * (1.0 - 0.35 * q.x / max(d, 0.001));
        color *= 1.0 - shadow;
        // The near half runs across in front of the hole.
        vec2 e = vec2(q.x, q.y * 8.5);
        float r = length(e);
        float a = atan(e.y, e.x);
        float bands = clouds(vec3(r * 34.0, sin(a + 5.0 * r - spin) * 2.0, cos(a + 5.0 * r - spin) * 2.0), DETAIL);
        float disc = smoothstep(R * 1.15, R * 1.55, r) * exp(-max(r - R * 1.55, 0.0) * 5.2) * smoothstep(1.15, 0.55, r);
        float front = smoothstep(0.25, -0.35, e.y / R);
        float across = disc * (0.25 + 1.35 * bands) * (1.0 - 0.40 * q.x / max(r, 0.001)) * mix(0.55 * (1.0 - shadow), 1.0, front);
        light = light * (1.0 - 0.7 * clamp(across, 0.0, 1.0)) + across;
        vec3 hot = mix(ACCENT * vec3(1.0, 0.55, 0.38), mix(ACCENT, vec3(1.0), 0.8), smoothstep(0.25, 1.25, light));
        color = color * (1.0 - clamp(across * 0.9, 0.0, 1.0)) + hot * light * 1.5;
        color += mix(ACCENT, vec3(1.0), 0.6) * exp(-abs(d - R * 1.02) * 240.0) * 0.9 * (1.0 - clamp(across, 0.0, 1.0));
        color += ACCENT * exp(-max(d - R, 0.0) * 5.0) * 0.20 * (1.0 - shadow);
    }
    return color;
}

#elif SKY_STYLE == 5
// Rolling clouds, lit from inside by lightning.
vec3 sky(vec3 dir) {
    vec3 color = mix(HORIZON, TOP, smoothstep(0.0, 0.5, dir.y));
    vec2 at = dir.xz / (max(dir.y, 0.0) + 0.16);
    vec3 p = vec3(at * 0.75 + vec2(TIME * 0.02, TIME * 0.012), TIME * 0.018);
    float warp = clouds(p * 0.8 + 5.0, 3);
    float cloud = clouds(p + warp * 1.5, DETAIL);
    float lit = clouds(p + warp * 1.5 + vec3(0.10, 0.14, 0.0), DETAIL);
    float relief = clamp((cloud - lit) * 5.5 + 0.45, 0.0, 1.0);
    vec3 body = mix(TOP * 0.55, mix(HORIZON, ACCENT, 0.16) * 1.7, relief * smoothstep(0.30, 0.72, cloud));
    color = mix(color, body, smoothstep(-0.02, 0.18, dir.y));
    for (int i = 0; i < 3; i++) {
        float slot = floor(TIME * 0.45 + float(i) * 0.37);
        float since = fract(TIME * 0.45 + float(i) * 0.37);
        vec3 random = hash3(vec3(slot, float(i) * 13.0, 5.0));
        if (random.x > 0.5) {
            vec3 place = normalize(vec3(cos(random.y * 2.0 * PI), 0.16 + 0.5 * random.z, sin(random.y * 2.0 * PI)));
            float flash = exp(-since * 9.0) + 0.7 * exp(-abs(since - 0.14) * 40.0) + 0.5 * exp(-abs(since - 0.24) * 50.0);
            float near = pow(max(dot(dir, place), 0.0), 14.0);
            color += ACCENT * near * flash * (0.25 + 1.6 * smoothstep(0.35, 0.8, cloud));
            // The bolt itself
            vec3 side = normalize(cross(place, vec3(0.0, 1.0, 0.0)));
            float x = dot(dir, side);
            float y = dir.y;
            float zig = (noise(vec3(y * 22.0, slot, 1.0)) - 0.5) * 0.10 + (noise(vec3(y * 70.0, slot, 2.0)) - 0.5) * 0.03;
            float bolt = exp(-abs(x - zig) * 420.0) + 0.18 * exp(-abs(x - zig) * 60.0);
            color += mix(ACCENT, vec3(1.0), 0.7) * bolt * flash * smoothstep(place.y + 0.05, place.y - 0.05, y) * smoothstep(-0.05, 0.02, y)
                * step(0.0, dot(dir, place)) * 1.6;
        }
    }
    return color;
}

#elif SKY_STYLE == 6
// Soft pastel clouds.
vec3 sky(vec3 dir) {
    float h = dir.y;
    vec3 color = mix(HORIZON, mix(HORIZON, TOP, 0.5), smoothstep(-0.05, 0.22, h));
    color = mix(color, TOP, smoothstep(0.12, 0.85, h));
    vec3 sunDir = normalize(vec3(0.6, 0.35, -0.7));
    color += ACCENT * pow(max(dot(dir, sunDir), 0.0), 24.0) * 0.30;
    vec3 p = vec3(dir.xz / (max(h, 0.0) + 0.30) * 1.15, 0.0) + vec3(TIME * 0.010, TIME * 0.004, TIME * 0.006);
    float warp = clouds(p * 0.9 + 3.0, 3);
    float cloud = clouds(p * 1.15 + warp, DETAIL);
    float cover = smoothstep(0.43, 0.62, cloud);
    float lit = clouds(p * 1.15 + warp + vec3(0.16, 0.12, 0.0), DETAIL);
    float relief = clamp((cloud - lit) * 3.0 + 0.55, 0.0, 1.0);
    vec3 body = mix(mix(TOP, HORIZON, 0.72) * 0.94, ACCENT, relief);
    color = mix(color, body, cover * 0.92 * smoothstep(-0.02, 0.10, h));
    vec3 glitter = bigStars(dir, 9.0, 0.16) * 0.8 * STARS;
    return color + glitter * (1.0 - cover) * smoothstep(0.1, 0.5, h);
}

#else
// Three colors and a soft sun.
vec3 sky(vec3 dir) {
    vec3 sunDir = normalize(vec3(0.0, 0.10, -1.0));
    float h = clamp(dir.y, 0.0, 1.0);
    vec3 color = mix(HORIZON, TOP, pow(smoothstep(0.0, 0.85, h), 0.75));
    float toSun = max(dot(dir, sunDir), 0.0);
    color = mix(color, ACCENT, pow(toSun, 9.0) * 0.55);
    color += ACCENT * pow(toSun, 220.0) * 0.55;
    return color + allStars(dir) * smoothstep(0.35, 0.95, h) * 0.8;
}
#endif

void main() {
    vec3 dir = normalize(ray);
    vec3 color = sky(dir);
    // Everything melts into the color of the fog at the horizon.
    color = mix(color, HORIZON, smoothstep(0.03, -0.10, dir.y));
    color *= BRIGHTNESS;
    color = mix(color, 1.0 - exp(-color * 1.25), 0.45);
    color += (hash(vec3(gl_FragCoord.xy, 1.0)) - 0.5) / 255.0;
    fragColor = vec4(color, 1.0);
}
