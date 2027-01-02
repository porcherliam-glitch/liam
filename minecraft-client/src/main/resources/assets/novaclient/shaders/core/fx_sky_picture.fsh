#version 330

// A large picture of the sky, wrapped around the world.
layout(std140) uniform NovaFx {
    vec4 P[16];
};
#define TIME P[4].w
#define HORIZON P[5].rgb
#define BRIGHTNESS P[5].w
#define ACCENT P[6].rgb
#define STARS P[7].x
#define TURN P[7].y
#define TINT P[7].z

uniform sampler2D Sampler0;

in vec3 ray;
out vec4 fragColor;

const float PI = 3.14159265;

float hash(vec2 p) {
    vec3 q = fract(vec3(p.xyx) * 0.1031);
    q += dot(q, q.yzx + 33.33);
    return fract((q.x + q.y) * q.z);
}

// Soft between the pixels of the picture, so that it does not look blocky when zooming in
vec3 picture(vec2 uv) {
    vec2 size = vec2(textureSize(Sampler0, 0));
    vec2 place = uv * size - 0.5;
    vec2 cell = floor(place);
    vec2 f = place - cell;
    f = f * f * (3.0 - 2.0 * f);
    vec3 sum = vec3(0.0);
    for (int y = 0; y < 2; y++) {
        for (int x = 0; x < 2; x++) {
            ivec2 at = ivec2(cell) + ivec2(x, y);
            at.x = int(mod(float(at.x), size.x));
            at.y = clamp(at.y, 0, int(size.y) - 1);
            sum += texelFetch(Sampler0, at, 0).rgb * (x == 0 ? 1.0 - f.x : f.x) * (y == 0 ? 1.0 - f.y : f.y);
        }
    }
    return sum;
}

void main() {
    vec3 dir = normalize(ray);
    vec2 uv = vec2(atan(dir.x, -dir.z) / (2.0 * PI) + 0.5 + TURN, 0.5 - asin(clamp(dir.y, -1.0, 1.0)) / PI);
    vec3 color = picture(vec2(fract(uv.x), uv.y));
    float light = dot(color, vec3(0.299, 0.587, 0.114));
    // Bright points in the dark are stars: they twinkle a little.
    float star = smoothstep(0.35, 0.8, light) * STARS;
    float pulse = 0.5 + 0.5 * sin(TIME * (1.5 + 2.5 * hash(floor(uv * vec2(900.0, 450.0)))) + 40.0 * hash(floor(uv * vec2(900.0, 450.0)) + 7.0));
    color *= 1.0 + star * (pulse - 0.5) * 0.5;
    // In the colors of the theme, if wanted
    color = mix(color, light * (ACCENT * 1.3 + 0.15), TINT);
    color *= BRIGHTNESS;
    color += (hash(gl_FragCoord.xy) - 0.5) / 255.0;
    fragColor = vec4(color, 1.0);
}
