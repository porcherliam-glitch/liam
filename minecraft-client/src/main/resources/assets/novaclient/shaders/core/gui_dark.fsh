#version 330

// The pictures of the windows of Minecraft consist of a few grays. This leaves out the gray plate, because
// the client draws its own one behind it, and keeps arrows, drawings and everything that has a color.
uniform sampler2D Sampler0;

layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
    mat4 TextureMat;
};

in vec2 texCoord0;
in vec4 vertexColor;

out vec4 fragColor;

void main() {
    vec4 color = texture(Sampler0, texCoord0) * vertexColor;
    if (color.a == 0.0) {
        discard;
    }
    float high = max(color.r, max(color.g, color.b));
    float low = min(color.r, min(color.g, color.b));
    float gray = high * 255.0;
    vec3 exact = texture(Sampler0, texCoord0).rgb * 255.0;
    if (distance(vertexColor.rgb, vec3(1.0)) > 0.02) {
        // A tinted arrow or bubble that fills up: only its white part counts.
        float white = exact.r;
        color = vec4(vertexColor.rgb, white > 230.0 ? vertexColor.a : white < 160.0 ? 0.35 * vertexColor.a : 0.0);
    } else if (high - low < 0.045) {
        float alpha = 0.0;
        if (gray > 120.0 && gray < 160.0) {
            alpha = 0.13;
        } else if (gray > 64.0 && gray < 120.0 && abs(gray - 85.0) > 6.0) {
            alpha = 0.20;
        }
        color = vec4(vec3(1.0), alpha * color.a);
    } else if (distance(exact, vec3(255.0, 0.0, 0.0)) < 4.0 || distance(exact, vec3(160.0, 145.0, 114.0)) < 5.0 || distance(exact, vec3(81.0, 73.0, 58.0)) < 5.0
            || distance(exact, vec3(107.0, 97.0, 76.0)) < 5.0
            || distance(exact, vec3(51.0, 46.0, 36.0)) < 5.0 || distance(exact, vec3(33.0, 29.0, 23.0)) < 5.0) {
        // Places for text fields and lists; the client has its own.
        color.a = 0.0;
    }
    if (color.a < 0.004) {
        discard;
    }
    fragColor = color * ColorModulator;
}
