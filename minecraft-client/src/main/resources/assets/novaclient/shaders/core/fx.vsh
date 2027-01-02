#version 330

layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
    mat4 TextureMat;
};
layout(std140) uniform Projection {
    mat4 ProjMat;
};

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV1;
in ivec2 UV2;
in float LineWidth;

out vec4 vertexColor;
out vec2 local;
flat out int shape;
flat out float param;
flat out float glow;
flat out float aux;
flat out float phase;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    vertexColor = Color;
    local = UV0;
    shape = UV1.x;
    param = float(UV1.y) / 1000.0;
    glow = float(UV2.x) / 1000.0;
    aux = float(UV2.y) / 1000.0;
    phase = LineWidth;
}
