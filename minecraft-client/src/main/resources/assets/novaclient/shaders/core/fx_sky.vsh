#version 330

layout(std140) uniform NovaFx {
    vec4 P[16];
};

out vec3 ray;

void main() {
    vec2 corner = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2) * 2.0 - 1.0;
    mat4 toWorld = mat4(P[0], P[1], P[2], P[3]);
    vec4 near = toWorld * vec4(corner, -1.0, 1.0);
    vec4 far = toWorld * vec4(corner, 1.0, 1.0);
    ray = far.xyz / far.w - near.xyz / near.w;
    gl_Position = vec4(corner, 0.0, 1.0);
}
