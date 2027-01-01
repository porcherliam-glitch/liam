#version 330

// r = dark corners, g = rays of the sun. Drawn small and blurred afterwards. Sampler0 = depth
uniform sampler2D Sampler0;
layout(std140) uniform NovaFx {
    vec4 P[16];
};
#define SUN P[4].xy
#define SUN_VISIBLE P[4].z
#define ASPECT P[4].w
#define RADIUS P[5].x

in vec2 uv;
out vec4 fragColor;

vec3 placeAt(vec2 at) {
    vec4 p = mat4(P[0], P[1], P[2], P[3]) * vec4(vec3(at, texture(Sampler0, at).r) * 2.0 - 1.0, 1.0);
    return p.xyz / p.w;
}

float random(vec2 p) {
    return fract(52.9829189 * fract(dot(p, vec2(0.06711056, 0.00583715))));
}

void main() {
    float depth = texture(Sampler0, uv).r;
    float turn = random(gl_FragCoord.xy);
    float dark = 0.0;
    if (depth < 1.0) {
        vec2 texel = 1.0 / vec2(textureSize(Sampler0, 0));
        vec3 place = placeAt(uv);
        vec3 right = placeAt(uv + vec2(texel.x, 0.0)) - place;
        vec3 left = place - placeAt(uv - vec2(texel.x, 0.0));
        vec3 up = placeAt(uv + vec2(0.0, texel.y)) - place;
        vec3 down = place - placeAt(uv - vec2(0.0, texel.y));
        vec3 n = normalize(cross(dot(right, right) < dot(left, left) ? right : left, dot(up, up) < dot(down, down) ? up : down));
        if (dot(n, place) > 0.0) {
            n = -n;
        }
        float away = length(place);
        float reach = clamp(RADIUS * 0.62 / away, 0.004, 0.16);
        for (int i = 0; i < 14; i++) {
            float angle = (float(i) + turn) * 2.3999632;
            float far = sqrt((float(i) + 0.5) / 14.0) * reach;
            vec3 other = placeAt(uv + vec2(cos(angle) / ASPECT, sin(angle)) * far) - place;
            float d = length(other);
            dark += max(dot(other / max(d, 1.0e-4), n) - 0.10, 0.0) * smoothstep(RADIUS * 1.6, RADIUS * 0.4, d);
        }
        dark = clamp(dark / 14.0 * 2.6, 0.0, 1.0) * smoothstep(90.0, 45.0, away);
    }
    float rays = 0.0;
    if (SUN_VISIBLE > 0.01) {
        vec2 way = SUN - uv;
        for (int i = 0; i < 22; i++) {
            vec2 at = uv + way * (float(i) + turn) / 22.0;
            vec2 inside = step(vec2(0.0), at) * step(at, vec2(1.0));
            rays += step(1.0, texture(Sampler0, clamp(at, 0.0, 1.0)).r) * inside.x * inside.y * (1.0 - float(i) / 30.0);
        }
        rays /= 22.0;
        rays *= exp(-length(way * vec2(ASPECT, 1.0)) * 1.9) * SUN_VISIBLE;
    }
    fragColor = vec4(dark, rays, 0.0, 1.0);
}
