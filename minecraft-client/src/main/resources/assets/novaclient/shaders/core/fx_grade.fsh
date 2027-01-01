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
#define TINT P[2].rgb

in vec2 uv;
out vec4 fragColor;

void main() {
    vec3 color = texture(Sampler0, uv).rgb;
    vec3 shine = texture(Sampler1, uv).rgb * BLOOM;
    color = 1.0 - (1.0 - color) * (1.0 - clamp(shine, 0.0, 1.0));
    color *= vec3(1.0 + WARMTH * 0.10, 1.0 + WARMTH * 0.02, 1.0 - WARMTH * 0.10);
    float light = dot(color, vec3(0.299, 0.587, 0.114));
    color = mix(color, TINT * (0.35 + 1.1 * light), TINT_AMOUNT);
    color = mix(vec3(light), color, SATURATION);
    color = (color - 0.5) * CONTRAST + 0.5;
    vec2 q = (uv - 0.5) * vec2(mix(1.0, ASPECT, 0.35), 1.0);
    color *= 1.0 - VIGNETTE * smoothstep(0.32, 0.85, length(q));
    fragColor = vec4(clamp(color, 0.0, 1.0), 1.0);
}
