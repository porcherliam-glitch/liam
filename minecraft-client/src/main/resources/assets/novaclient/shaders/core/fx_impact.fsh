#version 330

// A hit shakes the finished picture: colors drift apart, the edges rush outwards, a flash. Sampler0 = picture
uniform sampler2D Sampler0;
layout(std140) uniform NovaFx {
    vec4 P[16];
};
#define ABERRATION P[0].x
#define RUSH P[0].y
#define FLASH P[0].z
#define ZOOM P[0].w
#define SPLIT P[1].x
#define SPEED_LINES P[1].y
#define SEED P[1].z
#define ASPECT P[1].w
#define TINT P[2].rgb
#define GLITCH P[3].x
#define SHATTER P[3].y
#define TIME P[3].z

in vec2 uv;
out vec4 fragColor;

float hash(float n) {
    return fract(sin(n * 127.1) * 43758.5453);
}

vec2 hash2(vec2 p) {
    return fract(sin(vec2(dot(p, vec2(127.1, 311.7)), dot(p, vec2(269.5, 183.3)))) * 43758.5453);
}

void main() {
    vec2 q = (uv - 0.5) * (1.0 - ZOOM);
    float crack = 0.0;
    if (SHATTER > 0.0) {
        // Broken glass: small pieces in the middle, large ones outside. Each slides and turns a little.
        vec2 p = (uv - 0.5) * vec2(ASPECT, 1.0);
        float far = length(p);
        vec2 polar = vec2(log(far + 0.05) * 3.2, atan(p.y, p.x) * 2.2) + SEED;
        vec2 cell = floor(polar);
        float first = 9.0;
        float second = 9.0;
        vec2 piece = vec2(0.0);
        for (int y = -1; y <= 1; y++) {
            for (int x = -1; x <= 1; x++) {
                vec2 at = cell + vec2(x, y);
                float away = length(polar - at - hash2(at));
                if (away < first) {
                    second = first;
                    first = away;
                    piece = hash2(at + 5.0) - 0.5;
                } else {
                    second = min(second, away);
                }
            }
        }
        crack = smoothstep(0.07, 0.0, second - first) * SHATTER;
        q += piece * 0.055 * SHATTER * smoothstep(0.03, 0.25, far);
    }
    if (GLITCH > 0.0) {
        float beat = floor(TIME * 22.0);
        float row = floor(uv.y * (14.0 + 26.0 * hash(beat)));
        float moved = step(0.62, hash(row * 3.1 + beat)) * (hash(row + beat * 7.0) - 0.5);
        q.x += moved * 0.14 * GLITCH;
        q.y += step(0.92, hash(beat * 1.7)) * 0.03 * GLITCH;
    }
    // A cut through the picture: both halves move apart along a slanted line.
    float side = sign(q.y * 1.0 + q.x * 0.55);
    q += side * vec2(0.55, -1.0) * 0.5 * SPLIT * -0.06 + side * vec2(1.0, 0.55) * SPLIT * 0.012;
    vec3 color = vec3(0.0);
    vec3 total = vec3(0.0);
    vec2 drift = q * length(q) * ABERRATION * 0.16;
    float start = hash(dot(floor(gl_FragCoord.xy), vec2(0.754, 0.569)));
    for (int i = 0; i < 12; i++) {
        float k = (float(i) + start) / 12.0;
        // Red on one side, blue on the other, everything in between: no doubled edges
        vec3 part = clamp(vec3(1.5 - 3.0 * abs(k - 0.15), 1.5 - 3.0 * abs(k - 0.5), 1.5 - 3.0 * abs(k - 0.85)), 0.0, 1.0);
        vec2 p = 0.5 + q * (1.0 - RUSH * k * dot(q, q) * 0.45) + drift * (0.5 - k);
        color += texture(Sampler0, clamp(p, 0.001, 0.999)).rgb * part;
        total += part;
    }
    color /= total;
    if (GLITCH > 0.0) {
        float scan = 0.5 + 0.5 * sin(gl_FragCoord.y * 1.6);
        float aside = 0.012 * GLITCH;
        color.r = mix(color.r, texture(Sampler0, clamp(0.5 + q + vec2(aside, 0.0), 0.001, 0.999)).r, GLITCH);
        color.b = mix(color.b, texture(Sampler0, clamp(0.5 + q - vec2(aside, 0.0), 0.001, 0.999)).b, GLITCH);
        color *= 1.0 - 0.18 * scan * GLITCH;
    }
    color = mix(color, mix(TINT, vec3(1.0), 0.75), crack * 0.85);
    vec2 wide = (uv - 0.5) * vec2(ASPECT, 1.0);
    float angle = atan(wide.y, wide.x);
    float cell = floor(angle * 28.0);
    float line = step(0.62, hash(cell + SEED)) * smoothstep(0.5, 0.0, abs(fract(angle * 28.0) - 0.5) * (1.4 + hash(cell))) * smoothstep(0.46 + 0.25 * hash(cell + 3.0), 1.0, length(wide));
    color = mix(color, mix(TINT, vec3(1.0), 0.6), line * SPEED_LINES);
    float edge = smoothstep(0.25, 0.95, length(wide));
    color += TINT * FLASH * (0.10 + 0.55 * edge);
    fragColor = vec4(clamp(color, 0.0, 1.0), 1.0);
}
