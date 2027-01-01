#version 330

layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    // Color chosen in the menu and opacity
    vec4 ColorModulator;
    // x = time, y = brightness of the surroundings, z = special look (1 = made of light)
    vec3 ModelOffset;
    // Turns the model into the world, without the camera. [3].x = layer of fur from 0 to 1
    mat4 TextureMat;
};
layout(std140) uniform Projection {
    mat4 ProjMat;
};

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV1;
in vec3 Normal;

out vec4 vertexColor;
out vec2 uv;
out vec3 normal;
out vec3 worldNormal;
out vec3 eye;
out vec3 place;
out float extra;
flat out float layer;
flat out int material;

void main() {
    vec3 p = Position;
    vec3 n = Normal;
    float time = ModelOffset.x;
    material = UV1.x;
    extra = float(UV1.y) / 1000.0;
    if (material == 5) { // flames lick upwards
        float h = clamp((p.y + 0.9) / 1.9, 0.0, 1.0);
        float sway = h * h;
        p.x += sway * (0.16 * sin(time * 5.0 - h * 5.0) + 0.07 * sin(time * 9.3 - h * 9.0 + 1.0));
        p.z += sway * (0.13 * cos(time * 4.3 - h * 4.5) + 0.06 * sin(time * 8.1 - h * 8.0));
        p.y += sway * 0.09 * sin(time * 7.0 + p.x * 3.0);
    } else if (material == 6) { // the tail of the ghost swings
        float h = clamp((-p.y - 0.05) / 0.95, 0.0, 1.0);
        p.x += h * h * 0.20 * sin(time * 2.6 - h * 2.5);
        p.z += h * h * 0.14 * cos(time * 2.1 - h * 2.0);
    } else if (material == 10 && extra > 0.0) { // feathers bend a little against the wind
        p.z += extra * extra * 0.10 * sin(time * 3.0 - extra * 3.0);
    }
    layer = TextureMat[3].x;
    if (layer > 0.0) { // one more layer of fur; everything else was drawn before
        if (material != 14) {
            gl_Position = vec4(2.0, 2.0, 2.0, 1.0);
            return;
        }
        // Hair hangs down a little at the ends
        p += n * layer * 0.085 * extra + vec3(0.0, -0.030, 0.0) * layer * layer * extra;
    }
    vec4 view = ModelViewMat * vec4(p, 1.0);
    gl_Position = ProjMat * view;
    eye = view.xyz;
    place = material == 14 ? Position : p;
    normal = mat3(ModelViewMat) * n;
    worldNormal = mat3(TextureMat) * n;
    vertexColor = Color;
    uv = UV0;
}
