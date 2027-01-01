#version 330

uniform sampler2D Sampler0;
layout(std140) uniform NovaFx {
    vec4 P[16];
};

in vec2 uv;
out vec4 fragColor;

void main() {
    vec2 s = P[0].xy;
    vec4 sum = texture(Sampler0, uv) * 0.2270270;
    sum += (texture(Sampler0, uv + s * 1.3846154) + texture(Sampler0, uv - s * 1.3846154)) * 0.3162162;
    sum += (texture(Sampler0, uv + s * 3.2307692) + texture(Sampler0, uv - s * 3.2307692)) * 0.0702703;
    fragColor = sum;
}
