#version 330

// Mixes the new picture with what was on screen before.
uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
layout(std140) uniform NovaFx {
    vec4 P[16];
};

in vec2 uv;
out vec4 fragColor;

void main() {
    vec3 now = texture(Sampler0, uv).rgb;
    vec3 before = texture(Sampler1, uv).rgb;
    vec3 mixed = mix(now, before, P[0].x);
    // Very small differences would stay on screen forever, because colors only have 256 steps.
    vec3 difference = now - mixed;
    mixed += sign(difference) * min(abs(difference), vec3(1.0 / 255.0));
    fragColor = vec4(mixed, 1.0);
}
