#version 330

// Shrinks a silhouette; colors are weighted with their opacity, so the empty part does not darken them.
uniform sampler2D Sampler0;
layout(std140) uniform NovaFx {
    vec4 P[16];
};

in vec2 uv;
out vec4 fragColor;

void main() {
    vec4 color = texture(Sampler0, uv);
    fragColor = vec4(color.rgb * color.a, color.a);
}
