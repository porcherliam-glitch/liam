#version 330

// The look of the finished picture. Sampler0 = picture, Sampler1 = its blurred bright parts
uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
layout(std140) uniform NovaFx {
    vec4 P[16];
};
#define BLOOM P[0].x
#define SATURATION P[0].y
#define CONTRAST P[0].z
#define VIGNETTE P[0].w
#define WARMTH P[1].x
#define TINT_AMOUNT P[1].y
#define ASPECT P[1].z
#define TIME P[1].w
#define TINT P[2].rgb
#define SHARPEN P[3].x
#define GRAIN P[3].y
#define FRINGE P[3].z
#define BARS P[3].w
// Color of dark and of bright places, as in films; the last number is how strong
#define SHADOWS P[4]
#define LIGHTS P[5]
#define TEXEL P[6].xy
#define FADE P[6].z
#define STEPS P[6].w

in vec2 uv;
out vec4 fragColor;

float hash(vec2 p) {
    vec3 q = fract(vec3(p.xyx) * 0.1031);
    q += dot(q, q.yzx + 33.33);
    return fract((q.x + q.y) * q.z);
}

void main() {
    vec2 middle = uv - 0.5;
    vec3 color = texture(Sampler0, uv).rgb;
    if (FRINGE > 0.0) {
        // Lenses bend red and blue a little differently towards the edge.
        vec2 drift = middle * dot(middle, middle) * FRINGE * 0.035;
        color.r = texture(Sampler0, uv + drift).r;
        color.b = texture(Sampler0, uv - drift).b;
    }
    if (SHARPEN > 0.0) {
        vec3 around = texture(Sampler0, uv + vec2(TEXEL.x, 0.0)).rgb + texture(Sampler0, uv - vec2(TEXEL.x, 0.0)).rgb
                + texture(Sampler0, uv + vec2(0.0, TEXEL.y)).rgb + texture(Sampler0, uv - vec2(0.0, TEXEL.y)).rgb;
        vec3 edge = color - around * 0.25;
        color += clamp(edge, -0.12, 0.12) * SHARPEN * 1.6;
    }
    vec3 shine = texture(Sampler1, uv).rgb * BLOOM;
    color = 1.0 - (1.0 - clamp(color, 0.0, 1.0)) * (1.0 - clamp(shine, 0.0, 1.0));
    color *= vec3(1.0 + WARMTH * 0.10, 1.0 + WARMTH * 0.02, 1.0 - WARMTH * 0.10);
    float light = dot(color, vec3(0.299, 0.587, 0.114));
    color = mix(color, TINT * (0.35 + 1.1 * light), TINT_AMOUNT);
    color = mix(vec3(light), color, SATURATION);
    // Dark places lean to one color, bright ones to the other.
    // Only the color moves, not the brightness.
    vec3 weights = vec3(0.299, 0.587, 0.114);
    color += (SHADOWS.rgb - dot(SHADOWS.rgb, weights)) * SHADOWS.a * (1.0 - smoothstep(0.0, 0.65, light)) * (0.45 + light) * 1.35;
    color += (LIGHTS.rgb - dot(LIGHTS.rgb, weights)) * LIGHTS.a * smoothstep(0.35, 1.0, light);
    color = (color - 0.5) * CONTRAST + 0.5;
    color = mix(color, color * (1.0 - FADE) + FADE, 1.0);
    if (STEPS > 1.0) {
        // Flat colors as in a comic, with dark lines where they change
        float now = dot(clamp(color, 0.0, 1.0), vec3(0.299, 0.587, 0.114));
        float flat_ = (floor(now * STEPS) + 0.5) / STEPS;
        color *= mix(1.0, flat_ / max(now, 0.02), 0.65);
        float a = dot(texture(Sampler0, uv + TEXEL * 1.3).rgb - texture(Sampler0, uv - TEXEL * 1.3).rgb, vec3(0.4));
        float b = dot(texture(Sampler0, uv + TEXEL * vec2(1.3, -1.3)).rgb - texture(Sampler0, uv - TEXEL * vec2(1.3, -1.3)).rgb, vec3(0.4));
        color *= 1.0 - 0.75 * smoothstep(0.10, 0.30, sqrt(a * a + b * b));
    }
    if (GRAIN > 0.0) {
        float speck = hash(gl_FragCoord.xy + floor(TIME * 24.0) * 17.3) - 0.5;
        color += speck * GRAIN * 0.16 * (1.0 - 0.6 * light);
    }
    vec2 q = middle * vec2(mix(1.0, ASPECT, 0.35), 1.0);
    color *= 1.0 - VIGNETTE * smoothstep(0.32, 0.85, length(q));
    color *= step(BARS, uv.y) * step(uv.y, 1.0 - BARS);
    fragColor = vec4(clamp(color, 0.0, 1.0), 1.0);
}
