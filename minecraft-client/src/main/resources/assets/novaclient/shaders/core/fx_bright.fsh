#version 330

// Keeps only what is bright enough to shine.
uniform sampler2D Sampler0;
layout(std140) uniform NovaFx {
    vec4 P[16];
};

in vec2 uv;
out vec4 fragColor;

void main() {
    vec2 s = P[0].xy;
    vec3 color = (texture(Sampler0, uv + s * vec2(-1, -1)).rgb + texture(Sampler0, uv + s * vec2(1, -1)).rgb
        + texture(Sampler0, uv + s * vec2(-1, 1)).rgb + texture(Sampler0, uv + s * vec2(1, 1)).rgb) * 0.25;
    float light = max(color.r, max(color.g, color.b));
    float keep = smoothstep(P[0].z, P[0].z + 0.35, light);
    fragColor = vec4(color * keep, 1.0);
}
