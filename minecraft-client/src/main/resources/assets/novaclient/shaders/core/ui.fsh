#version 330

// One shader for the whole NOVA interface, so it can be drawn in a single call.
//   shape.x <  0 : text or icon, "local" is the position in the distance field texture
//   shape.x >= 0 : rounded rectangle, "local" is the distance from its middle in pixels
uniform sampler2D Sampler0;

in vec4 vertexColor;
in vec2 local;
flat in ivec2 halfSize;
flat in ivec2 shape;
flat in float softness;

out vec4 fragColor;

float noise(vec2 p) {
    return fract(52.9829189 * fract(dot(p, vec2(0.06711056, 0.00583715))));
}

void main() {
    float alpha;
    if (shape.x < 0) {
        float field = texture(Sampler0, local).r - 0.5;
        alpha = clamp(field * softness + 0.54, 0.0, 1.0);
    } else {
        int corner = local.x < 0.0 ? (local.y < 0.0 ? 1 : 8) : (local.y < 0.0 ? 2 : 4);
        float radius = (shape.x & corner) != 0 ? float(shape.x >> 4) / 8.0 : 0.0;
        vec2 q = abs(local) - vec2(halfSize) / 8.0 + radius;
        float distance = min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - radius;
        float stroke = float(shape.y) / 8.0;
        if (stroke > 0.0) {
            distance = abs(distance + stroke * 0.5) - stroke * 0.5;
        }
        if (softness > 0.0) {
            float fall = 1.0 - smoothstep(-softness, softness, distance);
            alpha = fall * fall;
        } else {
            alpha = clamp(0.5 - distance, 0.0, 1.0);
        }
    }
    alpha *= vertexColor.a;
    if (alpha <= 0.001) {
        discard;
    }
    // A touch of noise hides the steps in dark gradients.
    vec3 color = vertexColor.rgb + (noise(gl_FragCoord.xy) - 0.5) / 255.0;
    fragColor = vec4(color, alpha);
}
