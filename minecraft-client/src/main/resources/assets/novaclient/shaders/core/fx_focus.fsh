#version 330

// Far things get soft, as through a camera. Sampler0 = picture, Sampler1 = the same blurred, Sampler2 = depth
uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform sampler2D Sampler2;
layout(std140) uniform NovaFx {
    vec4 P[16];
};
#define STRENGTH P[4].x
#define FOCUS P[4].y

in vec2 uv;
out vec4 fragColor;

void main() {
    mat4 toWorld = mat4(P[0], P[1], P[2], P[3]);
    float depth = texture(Sampler2, uv).r;
    vec4 place = toWorld * vec4(uv * 2.0 - 1.0, depth * 2.0 - 1.0, 1.0);
    float away = depth >= 1.0 ? 1000.0 : length(place.xyz / place.w);
    float soft = smoothstep(FOCUS * 1.25 + 2.0, FOCUS * 4.0 + 22.0, away);
    soft = max(soft, 0.7 * smoothstep(FOCUS * 0.45 - 0.5, 0.3, away) * step(4.0, FOCUS));
    vec3 sharp = texture(Sampler0, uv).rgb;
    vec3 blurred = texture(Sampler1, uv).rgb;
    fragColor = vec4(mix(sharp, blurred, soft * STRENGTH), 1.0);
}
