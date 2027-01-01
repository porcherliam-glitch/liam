#version 330

// Keeps the depth picture as a color, because the game goes on drawing into it. Sampler0 = depth
uniform sampler2D Sampler0;
layout(std140) uniform NovaFx {
    vec4 P[16];
};

in vec2 uv;
out vec4 fragColor;

void main() {
    float d = min(texture(Sampler0, uv).r, 0.9999999);
    vec3 parts = fract(d * vec3(1.0, 255.0, 65025.0));
    parts -= parts.yzz * vec3(1.0 / 255.0, 1.0 / 255.0, 0.0);
    fragColor = vec4(parts, 1.0);
}
