#version 330

// Traces of the hand that fade away. Style 0: Sampler0 = old traces, Sampler1 = hand now, result = new traces.
// Style 1: Sampler0 = picture, Sampler1 = traces, Sampler2 = hand now, result = picture with traces
uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform sampler2D Sampler2;
layout(std140) uniform NovaFx {
    vec4 P[16];
};

in vec2 uv;
out vec4 fragColor;

void main() {
    if (P[0].x < 0.5) {
        // Old traces drift outwards and upwards a little.
        vec2 from = uv + (vec2(0.5, 0.42) - uv) * P[0].z;
        vec4 old = texture(Sampler0, from) * P[0].y;
        vec4 now = texture(Sampler1, uv);
        fragColor = max(old - 0.004, now);
        return;
    }
    vec3 color = texture(Sampler0, uv).rgb;
    vec2 texel = 1.0 / vec2(textureSize(Sampler1, 0));
    float trace = texture(Sampler1, uv).a;
    float edge = abs(texture(Sampler1, uv + vec2(texel.x * 2.0, 0.0)).a - texture(Sampler1, uv - vec2(texel.x * 2.0, 0.0)).a)
        + abs(texture(Sampler1, uv + vec2(0.0, texel.y * 2.0)).a - texture(Sampler1, uv - vec2(0.0, texel.y * 2.0)).a);
    float free = 1.0 - texture(Sampler2, uv).a;
    vec3 tint = mix(P[1].rgb, P[2].rgb, smoothstep(0.15, 0.85, trace));
    vec3 light = tint * (trace * 0.55 + min(edge, 1.0) * 0.9) * free * P[0].w;
    fragColor = vec4(1.0 - (1.0 - color) * (1.0 - clamp(light, 0.0, 1.0)), 1.0);
}
