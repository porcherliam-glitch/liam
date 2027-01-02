"""Paints the large sky pictures (panoramas that go all around). Everything is calculated, no photos are used.

Usage: python build_skies.py [names...] [--width 6144]      (needs numpy and Pillow)
"""
import pathlib
import sys
from multiprocessing import Pool

import numpy as np
from PIL import Image

OUT = pathlib.Path(sys.argv[sys.argv.index('--out') + 1]) if '--out' in sys.argv else pathlib.Path(__file__).resolve().parents[2] / 'src/main/resources/assets/novaclient/textures/sky'
ROWS = 128


# ---------------------------------------------------------------------- noise on a ball, without a seam

GRADIENTS = np.random.default_rng(99).normal(size=(256, 3)).astype(np.float32)
GRADIENTS /= np.linalg.norm(GRADIENTS, axis=1, keepdims=True)
TABLE = np.random.default_rng(5).permutation(256).astype(np.int32)
TABLE = np.concatenate([TABLE, TABLE, TABLE])


def perlin(x, y, z):
    xi, yi, zi = np.floor(x).astype(np.int32), np.floor(y).astype(np.int32), np.floor(z).astype(np.int32)
    xf, yf, zf = (x - xi).astype(np.float32), (y - yi).astype(np.float32), (z - zi).astype(np.float32)
    u, v, w = (f * f * f * (f * (f * 6 - 15) + 10) for f in (xf, yf, zf))
    total = 0
    for dx in (0, 1):
        a = TABLE[(xi + dx) & 255]
        wx = u if dx else 1 - u
        for dy in (0, 1):
            b = TABLE[a + ((yi + dy) & 255)]
            wy = wx * (v if dy else 1 - v)
            for dz in (0, 1):
                g = GRADIENTS[TABLE[b + ((zi + dz) & 255)]]
                total = total + wy * (w if dz else 1 - w) * (g[..., 0] * (xf - dx) + g[..., 1] * (yf - dy) + g[..., 2] * (zf - dz))
    return total * 1.5


def fbm(p, scale, octaves=6, gain=0.5, seed=0.0, ridged=False):
    """Clouds: the same noise again and again, always finer and weaker."""
    total, level, weight = 0, 1.0, 0
    for i in range(octaves):
        s = scale * 2.03 ** i
        n = perlin(p[0] * s + seed * 17.3 + i * 5.1, p[1] * s + seed * 9.7 - i * 3.7, p[2] * s + seed * 13.1 + i * 7.9)
        if ridged:
            n = 1 - 2 * np.abs(n)
        total = total + n * level
        weight += level
        level *= gain
    return total / weight


def bent(p, scale, strength, seed=0.0, octaves=3):
    """Pushes the places around, which makes swirls."""
    return tuple(p[i] + strength * fbm(p, scale, octaves, seed=seed + 3.3 * (i + 1)) for i in range(3))


def soft(a, b, x):
    t = np.clip((x - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


def rgb(text):
    return np.array([int(text[i:i + 2], 16) / 255 for i in (0, 2, 4)], np.float32) ** 2.2


def mix(a, b, t):
    return a + (b - a) * np.asarray(t)[..., None]


def ramp(t, *stops):
    """Color out of several stops (place, color)."""
    result = np.broadcast_to(stops[0][1], np.shape(t) + (3,))
    for (a, _), (b, color) in zip(stops, stops[1:]):
        result = mix(result, color, soft(a, b, t))
    return result


def unit(x, y, z):
    v = np.array([x, y, z], np.float32)
    return v / np.linalg.norm(v)


def dot(p, v):
    return p[0] * v[0] + p[1] * v[1] + p[2] * v[2]


# ---------------------------------------------------------------------- stars

def star_list(seed, count, band=None):
    random = np.random.default_rng(seed)
    places = random.normal(size=(count, 3))
    places /= np.linalg.norm(places, axis=1, keepdims=True)
    if band is not None:
        axis, width, share = band
        part = int(count * share)
        off = places[:part] @ axis
        places[:part] -= np.outer(off, axis)
        places[:part] += axis * (random.normal(size=part) * width)[:, None] * 1
        places /= np.linalg.norm(places, axis=1, keepdims=True)
    light = random.pareto(1.7, count) * 0.055 + 0.03
    warm = random.normal(size=count)
    tint = np.stack([1 + 0.30 * np.clip(warm, 0, 2), np.ones(count), 1 + 0.38 * np.clip(-warm, 0, 2)], 1)
    return places, np.minimum(light, 3.5), tint


def draw_stars(picture, stars, width, height, veil=None, power=1.0):
    """Round points of light, the brightest ones with fine rays."""
    places, light, tint = stars
    lon = np.arctan2(places[:, 0], -places[:, 2])
    lat = np.arcsin(np.clip(places[:, 1], -1, 1))
    px = (lon / (2 * np.pi) + 0.5) * width
    py = (0.5 - lat / np.pi) * height
    stretch = 1 / np.maximum(np.cos(lat), 0.05)
    for i in np.argsort(light):
        b = light[i] * power
        k = width / 4096
        r = round((2 if b < 0.35 else 5 if b < 1.1 else 22) * max(k, 0.5)) + 1
        rx = int(min(width // 4, r * stretch[i])) + 1
        x0, y0 = int(px[i]), int(py[i])
        ys = np.arange(max(0, y0 - r), min(height, y0 + r + 1))
        xs = np.arange(x0 - rx, x0 + rx + 1)
        dx = (xs - px[i]) / stretch[i]
        dy = (ys - py[i])[:, None]
        dx, dy = dx / k, dy / k
        d2 = dx[None, :] ** 2 + dy ** 2
        size = 0.55 + 0.35 * min(b, 1.5)
        glow = np.exp(-d2 / (2 * size * size)) * min(1.6, 0.25 + b * 1.6)
        if b > 0.35:
            glow = glow + 0.10 * b / (1 + d2 * 0.45)
        if b > 1.1:
            glow = glow + 0.35 * b * (np.exp(-np.abs(dx)[None, :] * 0.34 - np.abs(dy) * 2.6) + np.exp(-np.abs(dy) * 0.34 - np.abs(dx)[None, :] * 2.6))
        seen = 1 if veil is None else veil[ys[0]:ys[-1] + 1][:, xs % width]
        picture[ys[0]:ys[-1] + 1][:, xs % width] += (glow * seen)[..., None] * tint[i]


# ---------------------------------------------------------------------- pictures; they return light and how much of the stars is visible

def nebula(p):
    """Glowing gas in teal, rose and gold with dark dust in front."""
    q = bent(p, 1.3, 0.55, 1.0, 4)
    r = bent(q, 3.1, 0.22, 2.0, 4)
    heart = unit(0.35, 0.28, -1)
    near = np.exp(-(1 - dot(p, heart)) * 2.6)
    shape = fbm(r, 1.5, 9, 0.55, 3.0)
    gas = np.clip(shape * 1.25 + 0.36 * near - 0.10, 0, 1.2)
    teal = np.clip(fbm(r, 2.1, 9, 0.55, 8.0) * 1.25 + 0.30 * near - 0.14, 0, 1.2)
    threads = np.clip(fbm(r, 3.4, 9, 0.60, 5.0, True) - 0.22, 0, None) ** 2
    dust = soft(0.02, 0.50, fbm(bent(q, 2.0, 0.4, 12.0, 4), 2.0, 9, 0.58, 21.0) + 0.10 * near)
    light = rgb('070818') + np.zeros(p[0].shape + (3,), np.float32)
    light += (np.clip(shape + 0.35, 0, 1) * 0.16)[..., None] * rgb('3d2c9c')
    light += ramp(np.clip(gas * 1.3, 0, 1), (0, rgb('12041c')), (0.35, rgb('5a1650')), (0.7, rgb('d0405a')), (1, rgb('ffc090'))) * (gas ** 1.4 * 1.15)[..., None]
    light += ramp(np.clip(teal * 1.3, 0, 1), (0, rgb('02101c')), (0.4, rgb('0d4a70')), (0.8, rgb('27b4bd')), (1, rgb('d2fff4'))) * (teal ** 1.3 * 0.95)[..., None]
    light += (threads * (0.10 + 1.3 * near ** 2) * 1.5)[..., None] * rgb('ffd9a0')
    light += (near ** 16 * 0.9)[..., None] * rgb('fff0d8')
    light *= (1 - 0.90 * dust)[..., None]
    light += (dust * near ** 3 * threads * 1.6)[..., None] * rgb('ff7a3c')
    return light, np.clip(1.05 - 0.8 * dust - 0.45 * np.clip(gas, 0, 1), 0.05, 1)


MILKY = unit(0.42, 0.78, 0.46)


def milky_way(p):
    """Our galaxy from the side, as on the darkest night."""
    q = bent(p, 2.2, 0.16, 4.0, 4)
    away = dot(q, MILKY)
    core = unit(0.25, 0.20, -1)
    core = core - MILKY * np.dot(core, MILKY)
    core /= np.linalg.norm(core)
    center = np.exp(-(1 - dot(p, core)) * 2.4)
    width = 0.10 + 0.13 * center
    band = np.exp(-(away / width) ** 2)
    wide = np.exp(-(away / (width * 2.6)) ** 2)
    clouds = 0.55 + 0.9 * np.clip(fbm(bent(p, 4, 0.10, 6.0), 5.0, 9, 0.60, 2.0) + 0.25, 0, 1)
    lane = np.exp(-((away + 0.018 * np.sin(9 * p[0])) / (width * 0.55)) ** 2)
    torn = fbm(bent(p, 3, 0.22, 9.0), 3.6, 9, 0.62, 7.0)
    dust = np.clip(soft(-0.55, 0.40, torn + 0.45 * lane - 0.25) * (0.20 + 0.85 * lane), 0, 0.95)
    light = rgb('060914') + np.zeros(p[0].shape + (3,), np.float32)
    light += (wide * 0.10 * clouds)[..., None] * rgb('8fa6e8')
    light += (band * clouds * (0.30 + 0.9 * center))[..., None] * ramp(center, (0, rgb('9fb4ee')), (0.5, rgb('e9c9a8')), (1, rgb('ffd9a2')))
    knots = np.clip(fbm(p, 15, 5, 0.6, 31.0) - 0.28, 0, 1) * band
    light += (knots * 2.2)[..., None] * rgb('ff5b7f')
    light *= (1 - dust)[..., None]
    low = np.clip(p[1], -1, 1)
    glow = np.exp(-np.abs(low + 0.02) * 9)
    light += (glow * 0.10)[..., None] * rgb('57c98a') + (np.exp(-np.abs(low + 0.05) * 22) * 0.16)[..., None] * rgb('ff9c5a')
    return light, np.clip(1 - 0.9 * dust, 0.03, 1)


def cloud_deck(p, height, scale, seed, cover, octaves=8):
    """Thickness of a layer of clouds high above."""
    up = np.maximum(p[1], 0.0) + height
    x, z = p[0] / up * scale, p[2] / up * scale
    q = (x, z, np.full_like(x, seed))
    q = bent(q, 0.5, 0.55, seed, 3)
    return np.clip(fbm(q, 1.0, octaves, 0.54, seed) + cover, 0, 1)


def sunset(p):
    """The last light below burning clouds, above a quiet sea."""
    sun = unit(0.0, 0.055, -1)
    mirrored = p[1] < 0
    ripple = np.where(mirrored, 0.05 * perlin(p[0] / (np.abs(p[1]) + 0.02) * 6, p[2] / (np.abs(p[1]) + 0.02) * 6, np.zeros_like(p[0])), 0)
    y = np.abs(p[1]) + np.abs(ripple) * 0.5
    d = (p[0] + ripple * 0.5, y, p[2])
    toward = np.clip(dot(d, sun), -1, 1)
    base = ramp(np.clip(y, 0, 1), (0, rgb('ff9a4a')), (0.10, rgb('f0617a')), (0.28, rgb('8a4fa8')), (0.55, rgb('3a3a86')), (1, rgb('141a45')))
    far = soft(-0.2, 0.9, toward)
    base = base * (0.34 + 0.85 * far)[..., None]
    base += (np.exp(-(1 - toward) * 26) * 0.9)[..., None] * rgb('ffb45e') + (np.exp(-(1 - toward) * 420) * 6)[..., None] * rgb('fff2cf')
    light = base
    for height, scale, seed, cover, strength in ((0.30, 1.5, 2.0, 0.03, 0.75), (0.16, 1.15, 7.0, 0.07, 1.0)):
        thick = cloud_deck(d, height, scale, seed, cover)
        # The side towards the sun is bright, behind it falls shadow.
        step = 0.045
        lit = cloud_deck((d[0] + sun[0] * step, d[1] + 0.006, d[2] + sun[2] * step), height, scale, seed, cover, 6)
        rim = np.clip((thick - lit) * 5 + 0.45, 0, 1.6)
        alpha = soft(0.02, 0.30, thick) * strength * soft(0.0, 0.05, y)
        tone = ramp(np.clip(rim, 0, 1), (0, rgb('4a3566')), (0.45, rgb('c9566e')), (0.8, rgb('ff9a55')), (1, rgb('ffe0a8')))
        tone = tone * (0.40 + 0.95 * far + 1.1 * np.exp(-(1 - toward) * 9))[..., None]
        light = mix(light, tone, alpha)
    sea = light * 0.62 * rgb('c6cfff') + (np.exp(-np.abs(d[0]) * 9) * soft(0, 1, -p[2]) * (0.5 + 4 * np.abs(ripple)) * np.exp(-y * 3.2))[..., None] * rgb('ffb066') * 1.2
    light = np.where(mirrored[..., None], sea, light)
    return light, np.clip(soft(0.35, 0.95, p[1]) * 0.45, 0, 1)


def giant(p):
    """A huge striped planet with rings and two moons."""
    light = rgb('04050d') + np.zeros(p[0].shape + (3,), np.float32)
    q = bent(p, 1.6, 0.45, 15.0, 4)
    haze = np.clip(fbm(q, 1.9, 8, 0.56, 18.0) + 0.06, 0, None)
    light += (haze * 0.9)[..., None] * rgb('3b2a86') + (np.clip(haze - 0.2, 0, 1) * 1.4)[..., None] * rgb('c0529c')
    stars = np.ones_like(haze) - 0.5 * np.clip(haze, 0, 1)
    sun = unit(0.75, 0.35, 0.25)
    for where, size, kind in ((unit(0.15, 0.42, -1), 0.46, 'planet'), (unit(-0.95, 0.60, -0.9), 0.075, 'ice'), (unit(1.0, 0.22, -0.75), 0.045, 'rock')):
        side = np.cross(where, unit(0.25, 1, 0.1))
        side /= np.linalg.norm(side)
        top = np.cross(side, where)
        ahead = dot(p, where)
        front = ahead > 0
        x = dot(p, side) / np.maximum(ahead, 0.01) / size
        y = dot(p, top) / np.maximum(ahead, 0.01) / size
        r = np.sqrt(x * x + y * y)
        edge = 0.004 / size
        ball = front * soft(1 + edge, 1 - edge, r)
        z = np.sqrt(np.clip(1 - r * r, 0, 1))
        normal = tuple(side[i] * x + top[i] * y - where[i] * z for i in range(3))
        shine = dot(normal, sun)
        day = soft(-0.10, 0.75, shine)
        if kind == 'planet':
            lat = y * 0.97 + z * 0.10
            wind = fbm((x * 1.2, lat * 6, z * 1.2), 1.6, 7, 0.55, 40.0) * 0.14
            storm = np.exp(-(((x - 0.28) / 0.20) ** 2 + ((lat + 0.33) / 0.09) ** 2) * 1.6)
            line = np.sin((lat + wind * (1 + storm)) * 21) * 0.5 + 0.5 * np.sin((lat + wind) * 47 + 1)
            tone = ramp(line * 0.5 + 0.5, (0, rgb('7a4a6e')), (0.35, rgb('c98a72')), (0.65, rgb('f0cfa0')), (1, rgb('fff0d8')))
            tone = mix(tone, rgb('d8603c'), storm * 0.8)
            tone = tone * (0.85 + 0.3 * fbm((x, lat * 3, z), 9, 5, 0.6, 50.0))[..., None]
            body = tone * (0.012 + 1.15 * day)[..., None] + ((1 - z) ** 3 * (0.15 + 0.9 * day))[..., None] * rgb('ffb9a0')
            # Rings in the plane of the equator, seen from slightly above
            ring_y = y / 0.24
            ring = np.sqrt(x * x + ring_y * ring_y)
            bands = (0.45 + 0.55 * np.sin(ring * 60) * np.sin(ring * 23 + 1)) * 0.5 + 0.5
            grains = 0.75 + 0.5 * perlin(ring * 90, np.zeros_like(ring), np.zeros_like(ring))
            there = front * soft(1.28, 1.34, ring) * soft(2.35, 2.25, ring) * (1 - 0.85 * np.exp(-((ring - 1.86) / 0.035) ** 2)) * np.clip(bands * grains, 0.1, 1)
            hidden = soft(1.0, 0.93, np.sqrt((x + y * 1.1) ** 2 + (y * 0.4) ** 2)) * (y > 0)
            ring_light = ramp(soft(1.3, 2.3, ring), (0, rgb('8c6f78')), (0.5, rgb('f0d9b8')), (1, rgb('a89ac0'))) * (1.0 - 0.8 * hidden)[..., None]
            light = mix(light, ring_light, there * 0.9 * (y > 0))
            stars = stars * (1 - there * 0.8)
            shadow = np.exp(-((y * 1.0 + 0.10 - 0.13 * x * x) / 0.045) ** 2)
            light = mix(light, body * (1 - 0.55 * shadow)[..., None], ball)
            light = mix(light, ring_light, there * 0.9 * (y <= 0))
            light += (front * np.exp(-np.clip(r - 1, 0, None) * 9) * (r > 1) * 0.16)[..., None] * rgb('ffb090')
        else:
            craters = fbm((x, y, z), 2.6, 7, 0.6, 61.0 if kind == 'ice' else 73.0)
            tone = mix(rgb('7f93b8') if kind == 'ice' else rgb('8c6f62'), rgb('e8f4ff') if kind == 'ice' else rgb('d9b9a0'), np.clip(craters + 0.5, 0, 1))
            light = mix(light, tone * (0.01 + 1.1 * day)[..., None], ball)
        stars = stars * (1 - ball)
    return light, stars


def north(p):
    """Northern lights above snowy mountains and a frozen lake."""
    mirrored = p[1] < -0.012
    shake = np.where(mirrored, 0.03 * perlin(p[0] / (np.abs(p[1]) + 0.03) * 5, p[2] / (np.abs(p[1]) + 0.03) * 5, np.zeros_like(p[0])), 0)
    y = np.where(mirrored, np.abs(p[1]) - 0.012 + shake, p[1])
    flat = np.sqrt(p[0] ** 2 + p[2] ** 2) + 1e-6
    ax, az = p[0] / flat, p[2] / flat
    light = ramp(np.clip(y, 0, 1), (0, rgb('16314a')), (0.25, rgb('0b1c38')), (1, rgb('050a1a')))
    glow = 0
    for i, (low_edge, tall, seed, strength) in enumerate(((0.16, 0.34, 1.0, 1.0), (0.28, 0.42, 4.0, 0.8), (0.10, 0.22, 9.0, 0.6))):
        curve = fbm((ax, az, np.full_like(ax, seed)), 1.3, 4, 0.5, seed) * 0.20
        rays = 0.45 + 0.8 * np.clip(fbm((ax * 1.0, az * 1.0, np.full_like(ax, seed * 2)), 16, 4, 0.7, seed) + 0.25, 0, 1)
        there = 0.12 + 0.88 * soft(-0.30, 0.30, fbm((ax, az, np.full_like(ax, seed + 2)), 1.0, 3, 0.5, seed + 5) + 0.12)
        height = (y - low_edge - curve) / tall
        veil = np.where(height > 0, np.exp(-np.clip(height, 0, 9) * 2.6), np.exp(np.clip(height, -1, 0) * 42)) * rays * there * strength
        light = light + veil[..., None] * ramp(np.clip(height, 0, 1), (0, rgb('7dffb0')), (0.25, rgb('25e08a')), (0.6, rgb('3c8fd0')), (1, rgb('b04be0'))) * 1.5
        glow = glow + veil
    stars = np.clip(1 - 0.5 * glow, 0, 1) * soft(0.02, 0.2, y)
    for k, (base, tall, scale, tone, snow) in enumerate(((0.05, 0.42, 1.5, '1c3350', '86aacb'), (0.02, 0.25, 2.3, '0e1e33', '4f7296'), (0.004, 0.06, 7.0, '050c16', '16263a'))):
        top = base + tall * np.clip(0.55 * fbm((ax, az, np.full_like(ax, 20.0 + k)), scale, 9, 0.42, 30.0 + k, True), 0, 1)
        slope = fbm((ax * 1.0, y * 2.2, az * 1.0), scale * 5, 7, 0.6, 50.0 + k)
        white = soft(0.0, 0.22, slope + (y - top * 0.5) * 1.6)
        face = mix(rgb(tone), rgb(snow), white * (0.85 if k < 2 else 0.25))
        face = face * (0.55 + 0.9 * np.clip(glow, 0, 1) * 0.4 + 0.25)[..., None] + (white * 0.05)[..., None] * rgb('5dffb0')
        inside = soft(top + 0.0022, top - 0.0022, y)
        light = mix(light, face, inside)
        stars = stars * (1 - inside)
    light = np.where(mirrored[..., None], light * 0.55 + rgb('0a1a28') * 0.35, light)
    return light, np.where(mirrored, stars * 0.25, stars)


def heaps():
    """Summer clouds as heaps of balls: (distance, [(longitude, height, radius, depth)]), the far ones first."""
    random = np.random.default_rng(11)
    clouds = []
    for far, count, low, high, wide, tall in ((1.0, 15, 0.015, 0.05, 0.30, 0.10), (0.6, 9, 0.05, 0.13, 0.42, 0.20), (0.15, 6, 0.10, 0.26, 0.52, 0.34)):
        for k in range(count):
            middle = (k + random.uniform(-0.32, 0.32)) / count * 2 * np.pi - np.pi + far * 0.7
            foot, width, height = random.uniform(low, high), wide * random.uniform(0.55, 1.15), tall * random.uniform(0.55, 1.1)
            towers = [(random.uniform(-0.6, 0.6), random.uniform(0.5, 1.0), random.uniform(0.22, 0.42)) for _ in range(4)] + [(0, 0.45, 0.9)]
            balls = []
            for n in range(150):
                x = random.uniform(-1, 1)
                roof = max(size * np.exp(-((x - at) / spread) ** 2) for at, size, spread in towers) * (1 - x ** 4)
                up = random.random() ** 0.75
                radius = height * (0.10 + 0.20 * random.random() ** 2) * (1.15 - 0.45 * up) * (0.55 + 0.45 * (1 - x * x))
                balls.append((middle + x * width, foot + max(0.0, roof * height * up - radius * 0.3), radius, random.uniform(-0.3, 0.3) * height))
            clouds.append((far, foot, height, balls))
    return clouds


HEAPS = heaps()


def summer(p):
    """A bright day with white clouds that pile up."""
    sun = unit(0.55, 0.62, -0.6)
    y = np.clip(p[1], 0, 1)
    light = ramp(y ** 0.8, (0, rgb('d6eeff')), (0.14, rgb('9fd2fb')), (0.45, rgb('4697ea')), (1, rgb('1a56b8')))
    toward = dot(p, sun)
    light = light + (np.exp(-(1 - toward) * 14) * 0.30 + np.exp(-(1 - toward) * 1500) * 7)[..., None] * rgb('fff6dd')
    lat, lon = np.arcsin(np.clip(p[1], -1, 1)), np.arctan2(p[0], -p[2])
    wisps = cloud_deck(p, 0.25, 0.8, 33.0, -0.10) * soft(0.20, 0.55, p[1])
    light = mix(light, rgb('ffffff'), np.clip(wisps * 1.2, 0, 0.45))
    if lat.max() > -0.05 and lat.min() < 0.75:
        push = [fbm(p, 9, 6, 0.55, 71.0 + k) for k in range(2)]
        fine = fbm(p, 42, 5, 0.6, 77.0)
        across, upwards = lon[0], lat[:, 0]
        for far, foot, height, balls in HEAPS:
            depth, shade = np.full(lat.shape, -9, np.float32), np.zeros(lat.shape, np.float32)
            cover = np.zeros(lat.shape, np.float32)
            for middle, up, radius, lift in balls:
                reach = radius * 1.5
                rows = np.nonzero(np.abs(upwards - up) < reach)[0]
                if not len(rows):
                    continue
                away = (across - middle + np.pi) % (2 * np.pi) - np.pi
                columns = np.nonzero(np.abs(away) < reach * 1.15)[0]
                spot = np.ix_(rows, columns)
                dx = away[columns][None, :] + push[0][spot] * radius * 0.95
                dy = (upwards[rows] - up)[:, None] + push[1][spot] * radius * 0.95
                d = np.sqrt(dx * dx + dy * dy) / radius + fine[spot] * 0.30
                here = soft(1.0, 0.80, d)
                front = np.sqrt(np.clip(1 - d * d, 0, 1))
                z = front * radius + lift
                # The side of the ball that looks to the sun is bright.
                side = np.sin(((np.arctan2(sun[0], -sun[2]) - middle) + np.pi) % (2 * np.pi) - np.pi)
                tone = np.clip(0.52 + 0.34 * dy / radius + 0.24 * side * dx / radius + 0.16 * front + fine[spot] * 0.30, 0, 1)
                new = z > depth[spot]
                share = here * np.where(new, 1.0, np.clip(1 - cover[spot], 0, 1))
                shade[spot] = shade[spot] * (1 - share) + tone * share
                depth[spot] = np.where(new & (here > 0.5), z, depth[spot])
                cover[spot] = np.maximum(cover[spot], here)
            if cover.max() <= 0:
                continue
            high = np.clip((lat - foot) / height, 0, 1)
            value = np.clip(shade * 1.18 - 0.26 + 0.34 * high, 0, 1)
            tone = ramp(value, (0, rgb('6f8cbb')), (0.35, rgb('9db7db')), (0.62, rgb('e0ecfa')), (0.84, rgb('ffffff')), (1, rgb('fffdf6') * 1.5))
            base = soft(foot - height * 0.10, foot + height * 0.03, lat + push[1] * height * 0.10)
            light = mix(light, mix(tone, rgb('bfe0fb'), np.full(lat.shape, far * 0.55)), cover * base)
    below = soft(0.03, -0.08, p[1])
    light = mix(light, ramp(np.clip(-p[1], 0, 1), (0, rgb('dcf0fd')), (0.4, rgb('9cc6ec')), (1, rgb('5d97d6'))), below)
    return light, np.zeros(p[1].shape)


def disk(p, where, size):
    """Places on a ball in the sky: (x, y, z towards us, how much a pixel belongs to it, its own axes)."""
    side = np.cross(where, unit(0.25, 1, 0.1))
    side /= np.linalg.norm(side)
    top = np.cross(side, where)
    ahead = dot(p, where)
    x = dot(p, side) / np.maximum(ahead, 0.01) / size
    y = dot(p, top) / np.maximum(ahead, 0.01) / size
    r = np.sqrt(x * x + y * y)
    edge = 0.0035 / size
    return x, y, np.sqrt(np.clip(1 - r * r, 0, 1)), (ahead > 0) * soft(1 + edge, 1 - edge, r), r, (ahead > 0), (side, top)


def earth(p):
    """Our planet above the gray hills of the moon."""
    light = rgb('02030a') + np.zeros(p[0].shape + (3,), np.float32)
    haze = np.clip(fbm(bent(p, 1.5, 0.45, 25.0, 4), 1.8, 8, 0.56, 28.0) + 0.02, 0, None)
    light += (haze * 0.55)[..., None] * rgb('2a3a8e') + (np.clip(haze - 0.18, 0, 1) * 0.9)[..., None] * rgb('7a4aa8')
    stars = np.ones_like(haze)
    where, sun = unit(0.12, 0.40, -1), unit(0.85, 0.42, 0.18)
    x, y, z, ball, r, front, (side, top) = disk(p, where, 0.44)
    normal = tuple(side[i] * x + top[i] * y - where[i] * z for i in range(3))
    shine = dot(normal, sun)
    day = soft(-0.08, 0.55, shine)
    # Turned a little, so that the axis leans
    u, v = x * 0.92 - y * 0.39, x * 0.39 + y * 0.92
    place = (u * 1.0, v * 1.0, z)
    land = fbm(bent(place, 1.4, 0.35, 41.0, 4), 1.25, 9, 0.56, 42.0) + 0.02
    ground = soft(0.030, 0.050, land)
    height = np.clip(land * 4, 0, 1)
    dry = soft(0.40, 0.12, np.abs(v)) * np.clip(fbm(place, 2.6, 6, 0.55, 47.0) + 0.45, 0, 1)
    soil = mix(ramp(height, (0, rgb('3f6b32')), (0.5, rgb('5d7a3a')), (1, rgb('7d6a4a'))), rgb('c9a66a'), dry * 0.85)
    ice = soft(0.74, 0.90, np.abs(v) + 0.10 * fbm(place, 4, 5, 0.6, 51.0))
    soil = mix(soil, rgb('eef6ff'), ice)
    sea = ramp(soft(-0.10, 0.03, land), (0, rgb('05183f')), (0.7, rgb('0b3a78')), (1, rgb('2c8fa8')))
    sea = mix(sea, rgb('dcecfa'), ice * 0.9)
    body = mix(sea, soil, ground)
    # Glitter of the sun on the water
    half = np.array(sun) - where
    half /= np.linalg.norm(half)
    gleam = np.clip(dot(normal, half), 0, 1)
    body = body * (0.004 + 1.25 * day)[..., None]
    body += ((1 - ground) * (gleam ** 60 * 0.9 + gleam ** 9 * 0.10) * day)[..., None] * rgb('fff0cf')
    swirl = bent(bent(place, 1.7, 0.50, 61.0, 4), 5.0, 0.10, 62.0, 4)
    cloud = soft(0.02, 0.36, fbm(swirl, 2.3, 9, 0.60, 63.0) + 0.05 * np.cos(v * 9))
    shadow = soft(0.02, 0.36, fbm(tuple(swirl[i] + 0.035 * (sun[0], sun[1], 0)[i] for i in range(3)), 2.3, 6, 0.60, 63.0))
    body = body * (1 - 0.35 * shadow * day)[..., None]
    body = mix(body, rgb('ffffff') * (0.006 + 1.25 * day)[..., None], cloud * 0.92)
    # Towns at night, bright points along the coasts
    night = soft(0.02, -0.14, shine)
    towns = np.clip(fbm(place, 34, 4, 0.75, 71.0) - 0.16, 0, 1) * soft(0.00, 0.14, fbm(place, 5, 4, 0.6, 72.0) + 0.05) * ground * soft(0.62, 0.45, np.abs(v))
    body += (towns * night * (1 - 0.8 * cloud) * 7)[..., None] * rgb('ffb45a')
    # Evening light where day and night meet, and the blue air around everything
    body += (np.exp(-((shine - 0.02) / 0.075) ** 2) * 0.16 * (0.35 + cloud))[..., None] * rgb('ff8a4a')
    body += ((1 - z) ** 3.2 * (0.03 + 1.25 * soft(-0.25, 0.5, shine)))[..., None] * rgb('5aa8ff')
    light = mix(light, body, ball)
    air = front * (r > 1) * np.exp(-np.clip(r - 1, 0, None) * 30) * soft(-0.35, 0.5, (x * np.dot(side, sun) + y * np.dot(top, sun)))
    wide = front * (r > 1) * np.exp(-np.clip(r - 1, 0, None) * 6.5) * soft(-0.3, 0.7, (x * np.dot(side, sun) + y * np.dot(top, sun)))
    light += (air * 0.95)[..., None] * rgb('63b4ff') + (wide * 0.16)[..., None] * rgb('3f78e0')
    stars = stars * (1 - ball) * (1 - 0.8 * np.clip(air + wide * 0.4, 0, 1))
    # Hills of the moon
    flat = np.sqrt(p[0] ** 2 + p[2] ** 2) + 1e-6
    ax, az = p[0] / flat, p[2] / flat
    for k, (base, tall, scale) in enumerate(((0.012, 0.10, 2.2), (-0.015, 0.06, 4.0), (-0.05, 0.035, 8.0))):
        line = base + tall * np.clip(fbm((ax, az, np.full_like(ax, 30.0 + k)), scale, 8, 0.45, 81.0 + k) + 0.25, 0, 1)
        inside = soft(line + 0.0018, line - 0.0018, p[1])
        down = np.maximum(line - p[1], 0) + 0.02
        gx, gz = ax / (down * 3 + 0.05), az / (down * 3 + 0.05)
        rough = fbm((gx, gz, np.full_like(ax, 5.0 + k)), 1.6, 8, 0.58, 85.0 + k)
        pits = fbm((gx, gz, np.full_like(ax, 9.0)), 3.2, 4, 0.6, 88.0, True)
        face = np.clip(0.30 + 0.75 * rough + 0.18 * pits + 0.35 * (ax * sun[0] + az * sun[2]), 0.03, 1)
        tone = mix(rgb('2a2b33'), rgb('b9b6b4'), face) * (0.55 + 0.20 * k)
        tone = tone + (soft(line - 0.012, line, p[1]) * 0.16 * soft(-0.3, 0.8, ax * sun[0] + az * sun[2]))[..., None] * rgb('ffffff')
        light = mix(light, tone, inside)
        stars = stars * (1 - inside)
    return light, stars


def rose(p):
    """Cotton clouds in the last pink light, and a large moon."""
    y = np.clip(p[1], 0, 1)
    moon = unit(-0.34, 0.44, -1)
    sun = unit(0.55, 0.03, -0.8)
    far = soft(-0.4, 1.0, dot(p, sun))
    light = ramp(y, (0, rgb('ffb48a')), (0.08, rgb('f5809c')), (0.24, rgb('a85cb4')), (0.50, rgb('45409a')), (1, rgb('121748')))
    light = light * (0.42 + 0.42 * far)[..., None] + (np.exp(-(1 - dot(p, sun)) * 11) * 0.34)[..., None] * rgb('ffc890')
    x, v, z, ball, r, front, axes = disk(p, moon, 0.135)
    crater = fbm((x, v, z), 1.9, 8, 0.58, 91.0)
    sea = soft(-0.02, -0.22, fbm((x, v, z), 1.1, 5, 0.5, 92.0))
    face = mix(rgb('fff4e6'), rgb('8f7aa6'), np.clip(0.62 * sea + 0.9 * np.clip(-crater, 0, 1) + 0.06, 0, 1)) * (0.55 + 0.30 * z)[..., None]
    light += (front * np.exp(-np.clip(r - 1, 0, None) * 1.9) * 0.30)[..., None] * rgb('ffe2f0')
    light = mix(light, face, ball)
    stars = soft(0.30, 0.75, p[1]) * (1 - front * np.exp(-np.clip(r - 1, 0, None) * 1.2)) * 0.9
    for height, scale, seed, cover, strength in ((0.40, 1.30, 12.0, -0.09, 0.55), (0.22, 1.00, 17.0, -0.05, 0.85), (0.10, 0.62, 23.0, -0.01, 0.95)):
        thick = cloud_deck(p, height, scale, seed, cover)
        lit = cloud_deck((p[0] + sun[0] * 0.05, p[1] + 0.012, p[2] + sun[2] * 0.05), height, scale, seed, cover, 6)
        rim = np.clip((thick - lit) * 4.6 + 0.48, 0, 1.5)
        alpha = soft(0.01, 0.26, thick) * strength * soft(0.0, 0.05, y)
        tone = ramp(np.clip(rim, 0, 1), (0, rgb('5c3f8c')), (0.42, rgb('b85a9c')), (0.78, rgb('f58fb0')), (1, rgb('ffd6c8')))
        tone = tone * (0.36 + 0.42 * far + 0.40 * np.exp(-(1 - dot(p, sun)) * 8))[..., None]
        light = mix(light, tone, alpha)
        stars = stars * (1 - alpha)
    below = soft(0.02, -0.06, p[1])
    light = mix(light, ramp(np.clip(-p[1], 0, 1), (0, rgb('ffc2b4')), (0.3, rgb('c67ab8')), (1, rgb('4a3a8a'))), below)
    return light, np.clip(stars, 0, 1)


def blood(p):
    """A red moon behind torn black clouds."""
    y = np.clip(p[1], 0, 1)
    moon = unit(0.06, 0.40, -1)
    toward = dot(p, moon)
    light = ramp(y, (0, rgb('8e1c18')), (0.12, rgb('551018')), (0.45, rgb('260a18')), (1, rgb('0c0410')))
    light += (np.exp(-(1 - toward) * 7) * 0.30)[..., None] * rgb('c0202a') + (np.exp(-(1 - toward) * 40) * 0.35)[..., None] * rgb('ff4a3a')
    x, v, z, ball, r, front, axes = disk(p, moon, 0.235)
    crater = fbm((x, v, z), 2.1, 9, 0.60, 101.0)
    sea = soft(0.06, -0.20, fbm(bent((x, v, z), 1.2, 0.2, 102.0), 1.2, 6, 0.55, 103.0))
    face = ramp(np.clip(0.66 + 0.60 * crater - 0.42 * sea, 0, 1), (0, rgb('3a0509')), (0.45, rgb('9c1a1c')), (0.8, rgb('e2452f')), (1, rgb('ffa070')))
    face = face * (0.55 + 0.75 * z)[..., None] + ((1 - z) ** 3 * 0.25)[..., None] * rgb('ff6a4a')
    light = mix(light, face * 1.35, ball)
    stars = soft(0.10, 0.5, p[1]) * (1 - front * np.exp(-np.clip(r - 1, 0, None) * 1.6))
    for height, scale, seed, cover, strength in ((0.30, 1.9, 31.0, 0.02, 0.80), (0.15, 1.3, 37.0, 0.06, 0.97)):
        thick = cloud_deck(p, height, scale, seed, cover)
        lit = cloud_deck((p[0], p[1] + 0.016, p[2] - 0.05), height, scale, seed, cover, 6)
        rim = np.clip((thick - lit) * 5 + 0.16, 0, 1)
        near = np.exp(-(1 - toward) * 11)
        alpha = soft(0.03, 0.34, thick) * strength * soft(0.0, 0.05, y) * (1 - 0.94 * ball * soft(0.10, 0.28, p[1]))
        tone = rgb('120609') + rim[..., None] * ramp(near, (0, rgb('4a141c')), (0.5, rgb('c43428')), (1, rgb('ff8a5a'))) * 1.0 + ((1 - soft(0.0, 0.5, thick)) * near * 0.55)[..., None] * rgb('ff3a2a')
        light = mix(light, tone, alpha)
        stars = stars * (1 - alpha)
    flat = np.sqrt(p[0] ** 2 + p[2] ** 2) + 1e-6
    ax, az = p[0] / flat, p[2] / flat
    for k, (base, tall, scale, tone) in enumerate(((0.01, 0.16, 3.4, '2a080e'), (-0.005, 0.10, 6.0, '160509'))):
        line = base + tall * np.clip(fbm((ax, az, np.full_like(ax, 40.0 + k)), scale, 9, 0.52, 111.0 + k, True) + 0.18, 0, 1)
        inside = soft(line + 0.002, line - 0.002, p[1])
        light = mix(light, rgb(tone) + (np.exp(-np.clip(p[1], 0, 1) * 22) * 0.20 * (1 - k))[..., None] * rgb('a01a1e'), inside)
        stars = stars * (1 - inside)
    return light, np.clip(stars, 0, 1) * 0.7


PICTURES = {
    'nebula': (nebula, (1, 9000, None, 0.9)), 'milky_way': (milky_way, (2, 26000, (MILKY, 0.17, 0.72), 0.75)), 'sunset': (sunset, (3, 2500, None, 0.6)),
    'giant': (giant, (4, 9000, None, 0.9)), 'north': (north, (5, 7000, None, 0.8)), 'summer': (summer, None),
    'earth': (earth, (6, 9000, None, 0.9)), 'rose': (rose, (7, 3500, None, 0.7)), 'blood': (blood, (8, 4000, None, 0.6)),
}


def strip(job):
    name, width, height, top = job
    rows = np.arange(top, min(height, top + ROWS)) + 0.5
    lat = (0.5 - rows / height) * np.pi
    lon = ((np.arange(width) + 0.5) / width - 0.5) * 2 * np.pi
    p = (np.outer(np.cos(lat), np.sin(lon)).astype(np.float32), np.outer(np.sin(lat), np.ones(width)).astype(np.float32), -np.outer(np.cos(lat), np.cos(lon)).astype(np.float32))
    light, seen = PICTURES[name][0](p)
    return top, light.astype(np.float32), np.asarray(seen, np.float32)


def build(name, width):
    height = width // 2
    picture = np.zeros((height, width, 3), np.float32)
    veil = np.zeros((height, width), np.float32)
    with Pool(4) as pool:
        for top, light, seen in pool.imap_unordered(strip, [(name, width, height, top) for top in range(0, height, ROWS)]):
            picture[top:top + light.shape[0]] = light
            veil[top:top + light.shape[0]] = seen
    if PICTURES[name][1]:
        seed, count, band, power = PICTURES[name][1]
        draw_stars(picture, star_list(seed, int(count * (width / 4096) ** 0.7), band), width, height, veil, power)
    # Like a camera: bright places do not burn out at once.
    picture = np.clip(picture, 0, None)
    picture = picture * (2.51 * picture + 0.03) / (picture * (2.43 * picture + 0.59) + 0.14)
    picture = np.clip(picture, 0, 1) ** (1 / 2.2) * 255
    # A little grain against visible steps in dark areas
    grain = np.random.default_rng(1).uniform(-0.5, 0.5, picture.shape[:2])[..., None]
    OUT.mkdir(parents=True, exist_ok=True)
    target = OUT / (name + '.jpg')
    Image.fromarray(np.clip(np.round(picture + grain), 0, 255).astype(np.uint8)).save(target, quality=95, subsampling=0, optimize=True)
    print(f'{name}: {width} x {height}, {target.stat().st_size / 1e6:.1f} MB', flush=True)


if __name__ == '__main__':
    words = sys.argv[1:]
    size = int(words[words.index('--width') + 1]) if '--width' in words else 6144
    for key in [word for word in words if word in PICTURES] or PICTURES:
        build(key, size)
