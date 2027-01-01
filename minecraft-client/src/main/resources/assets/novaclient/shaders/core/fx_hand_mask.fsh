#version 330

// The depth picture is empty before the hand is drawn, so everything in it is the hand.
uniform sampler2D Sampler0;
layout(std140) uniform NovaFx {
    vec4 P[16];
};

in vec2 uv;
out vec4 fragColor;

void main() {
    fragColor = texture(Sampler0, uv).r < 1.0 ? vec4(P[0].rgb, 1.0) : vec4(0.0);
}
