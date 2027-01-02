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

in vec2 uv;
out vec4 fragColor;

float hash(float n) {
    return fract(sin(n * 127.1) * 43758.5453);
}

void main() {
    vec2 q = (uv - 0.5) * (1.0 - ZOOM);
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
    vec2 wide = (uv - 0.5) * vec2(ASPECT, 1.0);
    float angle = atan(wide.y, wide.x);
    float cell = floor(angle * 28.0);
    float line = step(0.62, hash(cell + SEED)) * smoothstep(0.5, 0.0, abs(fract(angle * 28.0) - 0.5) * (1.4 + hash(cell))) * smoothstep(0.46 + 0.25 * hash(cell + 3.0), 1.0, length(wide));
    color = mix(color, mix(TINT, vec3(1.0), 0.6), line * SPEED_LINES);
    float edge = smoothstep(0.25, 0.95, length(wide));
    color += TINT * FLASH * (0.10 + 0.55 * edge);
    fragColor = vec4(clamp(color, 0.0, 1.0), 1.0);
}
