#version 330

// Sampler0 = picture, Sampler1 = dark corners and rays
uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
layout(std140) uniform NovaFx {
    vec4 P[16];
};

in vec2 uv;
out vec4 fragColor;

void main() {
    vec3 color = texture(Sampler0, uv).rgb;
    vec2 shade = texture(Sampler1, uv).rg;
    color *= mix(vec3(1.0), vec3(0.16, 0.15, 0.24), clamp(shade.r * P[0].x, 0.0, 0.9));
    vec3 rays = P[1].rgb * shade.g * P[0].y;
    color = 1.0 - (1.0 - color) * (1.0 - clamp(rays, 0.0, 1.0));
    fragColor = vec4(color, 1.0);
}
