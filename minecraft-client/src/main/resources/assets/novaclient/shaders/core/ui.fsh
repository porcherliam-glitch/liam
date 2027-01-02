#version 330

// One shader for the whole NOVA interface, so it can be drawn in a single call.
//   shape.x <  0 : text or icon, "local" is the position in the distance field texture
//   shape.x >= 0 : rounded rectangle, "local" is the distance from its middle in pixels
// The upper bits of shape.y say what "softness" means for a rectangle:
//   0 : softness is the blur of a shadow
//   1 to 126 : light around a point, this many times 8 pixels wide; softness holds the point
//   127 : part of a ring; softness holds where it starts and how long it is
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
        int kind = shape.y >> 8;
        float stroke = float(shape.y & 255) / 8.0;
        float blur = kind == 0 ? softness : 0.0;
        float light = 1.0;
        float distance;
        if (kind == 127) {
            int code = int(softness + 0.5);
            float start = float(code / 4096) / 4096.0 * 6.2831853;
            float sweep = float(code % 4096) / 4095.0 * 6.2831853;
            float radius = float(halfSize.x) / 8.0 - stroke * 0.5;
            float turned = mod(atan(local.x, -local.y) - start, 6.2831853);
            distance = abs(length(local) - radius) - stroke * 0.5;
            if (turned > sweep) {
                vec2 first = radius * vec2(sin(start), -cos(start));
                vec2 last = radius * vec2(sin(start + sweep), -cos(start + sweep));
                distance = min(length(local - first), length(local - last)) - stroke * 0.5;
            }
        } else {
            int corner = local.x < 0.0 ? (local.y < 0.0 ? 1 : 8) : (local.y < 0.0 ? 2 : 4);
            float radius = (shape.x & corner) != 0 ? float(shape.x >> 4) / 8.0 : 0.0;
            vec2 q = abs(local) - vec2(halfSize) / 8.0 + radius;
            distance = min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - radius;
            if (stroke > 0.0) {
                distance = abs(distance + stroke * 0.5) - stroke * 0.5;
            }
            if (kind > 0) {
                int code = int(softness + 0.5);
                vec2 point = vec2(code / 4096 - 2048, code % 4096 - 2048);
                float close = clamp(1.0 - length(local - point) / (float(kind) * 8.0), 0.0, 1.0);
                light = close * close * (3.0 - 2.0 * close);
            }
        }
        if (blur > 0.0) {
            float fall = 1.0 - smoothstep(-blur, blur, distance);
            alpha = fall * fall;
        } else {
            alpha = clamp(0.5 - distance, 0.0, 1.0) * light;
        }
    }
    alpha *= vertexColor.a;
    if (alpha <= 0.001) {
        discard;
    }
    // A touch of noise hides the steps in dark gradients.
    float grain = (noise(gl_FragCoord.xy) - 0.5) / 255.0;
    fragColor = vec4(vertexColor.rgb + grain, alpha + grain * step(alpha, 0.98));
}
