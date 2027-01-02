#version 330

// The terrain shader of the game with one addition: vertices of plants carry a mark in their light
// coordinates, which only the module "Waving Foliage" sets: bits 8 to 10 are the strength of the wind,
// bits 11 and 12 its speed. Without marks nothing changes.

#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:globals.glsl>
#moj_import <minecraft:chunksection.glsl>
#moj_import <minecraft:projection.glsl>

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV2;
in vec3 Normal;

uniform sampler2D Sampler2;

out float sphericalVertexDistance;
out float cylindricalVertexDistance;
out vec4 vertexColor;
out vec2 texCoord0;

vec4 minecraft_sample_lightmap(sampler2D lightMap, ivec2 uv) {
    return texture(lightMap, clamp((uv / 256.0) + 0.5 / 16.0, vec2(0.5 / 16.0), vec2(15.5 / 16.0)));
}

void main() {
    vec3 pos = Position + (ChunkPosition - CameraBlockPos) + CameraOffset;
    bool leaves = (UV2.x >> 8 & 7) != 0;
    bool plant = (UV2.y >> 8 & 7) != 0;
    if (leaves || plant) {
        int mark = leaves ? UV2.x : UV2.y;
        float strength = float(mark >> 8 & 7) / 3.0;
        vec3 place = Position + vec3(ChunkPosition & 1023);
        // Every speed is a round number of waves per day, or the plants would jump at midnight.
        float time = GameTime * 24000.0 / 20.0 * (0.5 + 0.5 * float(mark >> 11 & 3));
        // A slow gust that wanders over the land, and a quick tremble
        float gust = 0.55 + 0.45 * sin(time * 0.55 + place.x * 0.11 + place.z * 0.07);
        vec2 sway = vec2(sin(time * 1.9 + place.x * 0.9 + place.y * 0.6 + place.z * 0.4), cos(time * 1.6 + place.z * 0.8 + place.x * 0.5 + place.y * 0.7));
        vec2 tremble = vec2(sin(time * 5.3 + place.z * 2.1 + place.y * 1.7), cos(time * 4.7 + place.x * 2.4));
        vec2 shift = (sway * 0.75 + tremble * 0.25) * gust;
        pos.xz += shift * (leaves ? 0.055 : 0.13) * strength;
        pos.y += (leaves ? 0.03 * sway.x * sway.y * gust : -0.05 * dot(shift, shift)) * strength;
    }
    gl_Position = ProjMat * ModelViewMat * vec4(pos, 1.0);

    sphericalVertexDistance = fog_spherical_distance(pos);
    cylindricalVertexDistance = fog_cylindrical_distance(pos);
    vertexColor = Color * minecraft_sample_lightmap(Sampler2, UV2 & 255);
    texCoord0 = UV0;
}
