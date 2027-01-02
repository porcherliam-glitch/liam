"""Paints the capes of the NOVA Client. Every picture is calculated, nothing is imported.

Needs: pip install numpy scipy pillow
Usage: python build_capes.py <output folder> [names...]
"""
import pathlib
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFilter
from scipy.ndimage import gaussian_filter, zoom

SCALE = 32                       # pixels per pixel of a normal cape
W, H = 10 * SCALE, 16 * SCALE    # visible side of the cape
BIG = 2                          # everything is painted larger and then reduced
K = SCALE * BIG / 48             # sizes in pixels were once measured at 48
w, h = W * BIG, H * BIG
Y, X = np.mgrid[0:h, 0:w] / h    # x from 0 to 0.625, y from 0 to 1
MID = w / h / 2


def rng(seed):
    return np.random.default_rng(seed)


def noise(seed, cells, octaves=5, warp=None):
    """Soft clouds between 0 and 1."""
    total, weight = np.zeros((h, w)), 0
    for octave in range(octaves):
        n = int(cells * 2 ** octave)
        grid = rng(seed + octave).random((n + 4, int(n * w / h) + 5))
        layer = zoom(grid, (h / n + 0.01, h / n + 0.01), order=3)[:h, :w]
        total += layer * 0.5 ** octave
        weight += 0.5 ** octave
    total = total / weight
    return np.clip((total - 0.5) * 1.6 + 0.5, 0, 1)


def color(value):
    return np.array([(value >> 16) & 255, (value >> 8) & 255, value & 255]) / 255


def ramp(t, *stops):
    """Color gradient through (position, color)."""
    t = np.asarray(t)[..., None]
    result = np.broadcast_to(color(stops[0][1]), t.shape[:-1] + (3,)).copy()
    for (a, ca), (b, cb) in zip(stops, stops[1:]):
        k = np.clip((t - a) / (b - a), 0, 1)
        k = k * k * (3 - 2 * k)
        result = result * (1 - k) + color(cb) * k
    return result


def step(a, b, x):
    t = np.clip((x - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


def screen(picture, light):
    return 1 - (1 - np.clip(picture, 0, 1)) * (1 - np.clip(light, 0, 1))


def stars(picture, seed, count, strength=1.0, area=None):
    random = rng(seed)
    layer = np.zeros((h, w))
    for _ in range(count):
        x, y = random.integers(0, w), random.integers(0, h)
        if area is not None and random.random() > area[y, x]:
            continue
        layer[y, x] += random.random() ** 5 * 60 + 5
    glow = (gaussian_filter(layer, 1.15 * K) * 1.1 + gaussian_filter(layer, 4 * K) * 1.2) * K * K
    return screen(picture, glow[..., None] * np.array((0.9, 0.95, 1.0)) * strength)


def big_star(picture, x, y, size, tint):
    dx, dy = (X - x) / size, (Y - y) / size
    d = np.hypot(dx, dy)
    light = np.exp(-np.abs(dx) * 14) * np.exp(-np.abs(dy) * 2.2) + np.exp(-np.abs(dy) * 14) * np.exp(-np.abs(dx) * 2.2) + np.exp(-d * d * 30) * 1.4 + np.exp(-d * 4) * 0.25
    return screen(picture, light[..., None] * color(tint))


def polygon(points):
    image = Image.new('L', (w, h), 0)
    ImageDraw.Draw(image).polygon([(x * h, y * h) for x, y in points], fill=255)
    return np.asarray(image) / 255


def border(picture, tint, strength=0.9):
    """A woven golden or silver edge."""
    edge = np.minimum(np.minimum(X, 2 * MID - X), np.minimum(Y, 1 - Y))
    line = step(0.012, 0.016, edge) * step(0.034, 0.030, edge)
    inner = step(0.040, 0.042, edge) * step(0.047, 0.045, edge)
    weave = 0.72 + 0.28 * np.sin((X + Y) * 420) * np.sin((X - Y) * 420)
    a = np.clip(line * weave + inner * 0.8, 0, 1)[..., None] * strength
    return picture * (1 - a) + color(tint) * a * (0.8 + 0.4 * (1 - Y))[..., None]


def cloth(picture):
    """Folds and a fine weave."""
    fold = 0.94 + 0.06 * np.sin(X * 31 + np.sin(Y * 3) * 1.5) + 0.03 * np.sin(X * 67 + 1)
    return np.clip(picture * fold[..., None], 0, 1)


def nova():
    gas, veil, dust = noise(1, 3), noise(9, 4), noise(17, 6)
    picture = ramp(Y * 0.7 + gas * 0.3, (0, 0x0A0618), (0.5, 0x1A0E3C), (1, 0x2A1560))
    picture = screen(picture, step(0.45, 0.85, gas)[..., None] * color(0x9565FF) * 0.75)
    picture = screen(picture, step(0.50, 0.9, veil)[..., None] * color(0x537DFF) * 0.65)
    picture *= 1 - 0.6 * step(0.55, 0.8, dust)[..., None]
    picture = stars(picture, 3, 420)
    # The logo
    s, ox, oy = 0.0205, MID - 12 * 0.0205, 0.36 - 12 * 0.0205
    place = lambda points: [(ox + x * s, oy + y * s) for x, y in points]
    logo = np.maximum.reduce([polygon(place(p)) for p in ([(2.2, 2.2), (13.6, 10.4), (21.8, 21.8), (10.4, 13.6)], [(4.2, 8.4), (7.9, 11.3), (7.9, 20.2), (4.2, 20.2)],
                                                         [(16.1, 3.8), (19.8, 3.8), (19.8, 15.6), (16.1, 12.7)])])
    for radius, strength in ((34, 0.9), (12, 0.8)):
        picture = screen(picture, gaussian_filter(logo, radius * K)[..., None] * color(0x8F6BFF) * strength)
    shade = ramp((X - ox) / (24 * s) * 0.6 + (Y - oy) / (24 * s) * 0.4, (0, 0xE9DDFF), (0.5, 0xB79BFF), (1, 0x7FA0FF))
    picture = picture * (1 - logo[..., None]) + shade * logo[..., None]
    for x, y, size, tint in ((0.12, 0.13, 0.10, 0xFFFFFF), (0.50, 0.22, 0.07, 0xC9B8FF), (0.16, 0.72, 0.08, 0xB8CCFF), (0.47, 0.80, 0.12, 0xFFFFFF)):
        picture = big_star(picture, x, y, size, tint)
    return border(picture, 0xB79BFF, 0.75)


def galaxy():
    x, y = X - MID, (Y - 0.45)
    c, s = np.cos(-0.5), np.sin(-0.5)
    u, v = x * c - y * s, (x * s + y * c) * 1.9
    r, a = np.hypot(u, v) * 0.62, np.arctan2(v, u)
    cloud = noise(31, 5)
    arms = (0.5 + 0.5 * np.cos(2 * (a - np.log(r + 0.012) * 2.6))) ** 1.6
    light = np.exp(-r * 6.5) * (0.25 + 1.5 * arms * (0.5 + cloud))
    picture = ramp(Y + cloud * 0.2, (0, 0x02030C), (1, 0x0B1238))
    picture = screen(picture, light[..., None] * ramp(r * 3.2, (0, 0xFFE9C4), (0.25, 0xFF9EC9), (0.55, 0x8A7BFF), (1, 0x3F7BFF)) * 1.15)
    picture = screen(picture, np.exp(-(r / 0.045) ** 2)[..., None] * color(0xFFF3DC))
    picture *= 1 - 0.55 * (step(0.55, 0.75, noise(45, 9)) * np.exp(-r * 3) * step(0.03, 0.08, r))[..., None]
    picture = stars(picture, 5, 500)
    picture = stars(picture, 6, 900, 0.8, np.clip(light * 1.5, 0, 1))
    for px, py, size in ((0.10, 0.10, 0.09), (0.53, 0.13, 0.07), (0.50, 0.86, 0.11)):
        picture = big_star(picture, px, py, size, 0xDCE8FF)
    return border(picture, 0x9DB8FF, 0.6)


def aurora():
    picture = ramp(Y, (0, 0x020614), (0.55, 0x07203A), (0.80, 0x0E3B4A))
    picture = stars(picture, 8, 380, 1, 1 - Y)
    for seed, height, tint, top in ((1, 0.50, 0x3BFFB0, 0x7A4BFF), (2, 0.38, 0x38E8FF, 0xB04BFF), (3, 0.62, 0x6BFF8A, 0x38A8FF)):
        wave = noise(60 + seed, 2, 3)[h // 2]
        base = height + (wave - 0.5) * 0.45 + 0.05 * np.sin(np.arange(w) / h * 14 + seed)
        above = base[None, :] - Y
        folds = (0.35 + 0.65 * noise(70 + seed, 22, 2)[h // 3])[None, :]
        light = step(-0.012, 0.004, above) * np.exp(-np.maximum(above, 0) * 6.5) * folds
        picture = screen(picture, light[..., None] * ramp(np.clip(above * 3, 0, 1), (0, tint), (1, top)) * 0.95)
    for seed, height, tone in ((80, 0.76, 0x0B2A3A), (81, 0.84, 0x061824), (82, 0.92, 0x020A12)):
        ridge = height + (noise(seed, 4, 6)[h // 2] - 0.5) * 0.22
        mountain = step(0, 0.004, Y - ridge[None, :])[..., None]
        picture = picture * (1 - mountain) + color(tone) * mountain
    return border(picture, 0x8FFFD8, 0.5)


def dragon():
    """Overlapping scales, dark red at the edges and glowing in the middle."""
    picture = np.zeros((h, w, 3))
    size = 0.0625
    grid = noise(90, 30, 2)
    # From bottom to top, because every row lies on the one below it
    for row in range(33, -2, -1):
        cy = row * size * 0.52
        shift = (row % 2) * size / 2
        cx = np.round((X - shift) / size) * size + shift
        dx, dy = (X - cx) / size, (Y - cy) / size
        shape = np.hypot(dx * 1.0, np.maximum(dy, 0) * 0.56 + np.minimum(dy, 0) * 0.3) + 0.05 * np.abs(dx)
        mask = step(0.52, 0.50, shape) * (dy > -0.6)
        heat = np.exp(-((cx - MID) / 0.13) ** 2) * np.exp(-((cy - 0.44) / 0.34) ** 2)
        base = ramp(np.clip(heat + 0.10 * np.sin(cx * 90 + cy * 50), 0, 1), (0, 0x2A0710), (0.45, 0x8E1420), (0.8, 0xE8501E), (1, 0xFFC35A))
        light = 0.50 + 0.75 * step(0.55, -0.1, dy) * (1 - np.abs(dx) * 0.9) + 0.25 * step(0.10, 0.0, np.abs(dx)) - 0.35 * step(0.40, 0.52, shape)
        rim = step(0.44, 0.48, shape) * step(0.52, 0.50, shape)
        scale = base * light[..., None] * (0.88 + 0.24 * grid[..., None]) + color(0xFFB36A) * (rim * 0.35)[..., None]
        picture = picture * (1 - mask[..., None]) + scale * mask[..., None]
    return border(picture, 0xFFC861)


def blossom():
    picture = ramp(Y + noise(100, 2) * 0.2, (0, 0xFFF0F6), (0.5, 0xFFC4DC), (1, 0xF08DB8))
    glow = np.exp(-(((X - 0.46) / 0.16) ** 2 + ((Y - 0.19) / 0.16) ** 2))
    picture = screen(picture, glow[..., None] * color(0xFFF6DC) * 0.75)
    image = Image.fromarray((picture * 255).astype(np.uint8)).convert('RGBA')
    draw = ImageDraw.Draw(image)
    random = rng(7)
    ends = []

    def branch(x, y, angle, length_, width):
        for _ in range(int(length_ * 60)):
            nx, ny = x + np.cos(angle) / 60, y + np.sin(angle) / 60
            draw.line([(x * h, y * h), (nx * h, ny * h)], fill=(74, 40, 52, 255), width=max(2, int(width * h)))
            draw.ellipse([(nx - width / 2) * h, (ny - width / 2) * h, (nx + width / 2) * h, (ny + width / 2) * h], fill=(74, 40, 52, 255))
            x, y = nx, ny
            angle += random.normal(0, 0.10)
            width *= 0.975
            if random.random() < 0.11 and width > 0.004:
                branch(x, y, angle + random.choice((-1, 1)) * random.uniform(0.4, 0.9), length_ * 0.55, width * 0.65)
            if random.random() < 0.20:
                ends.append((x, y))
        ends.append((x, y))
    branch(-0.02, 0.60, -0.62, 0.62, 0.024)
    branch(0.64, 0.98, -2.25, 0.50, 0.018)

    def flower(x, y, size, turn, tone):
        for i in range(5):
            a = turn + i * 2 * np.pi / 5
            points = []
            for k in np.linspace(0, 1, 26):
                v = k * 2 * np.pi
                reach = 0.5 - 0.5 * np.cos(v)
                side = np.sin(v) * 0.42 * (0.4 + 0.6 * reach)
                reach -= 0.16 * np.exp(-((k - 0.5) / 0.045) ** 2)
                points.append(((x + (np.cos(a) * reach - np.sin(a) * side) * size) * h, (y + (np.sin(a) * reach + np.cos(a) * side) * size) * h))
            layer = Image.new('RGBA', image.size, (0, 0, 0, 0))
            ImageDraw.Draw(layer).polygon(points, fill=tone + (255,), outline=(232, 120, 168, 255))
            image.alpha_composite(layer)
        for i in range(9):
            a = turn + i * 2 * np.pi / 9
            tip = ((x + np.cos(a) * size * 0.36) * h, (y + np.sin(a) * size * 0.36) * h)
            ImageDraw.Draw(image).line([(x * h, y * h), tip], fill=(214, 70, 120, 255), width=max(2, round(2 * K)))
            ImageDraw.Draw(image).ellipse([tip[0] - 3 * K, tip[1] - 3 * K, tip[0] + 3 * K, tip[1] + 3 * K], fill=(255, 214, 110, 255))
    random.shuffle(ends)
    for i, (x, y) in enumerate(ends[:34]):
        tone = ((255, 246, 250), (255, 226, 238), (255, 208, 228))[i % 3]
        flower(x + random.normal(0, 0.012), y + random.normal(0, 0.012), random.uniform(0.030, 0.052), random.random() * 6, tone)
    picture = np.asarray(image.convert('RGB')) / 255
    return border(picture, 0xE56A9C, 0.8)


def ocean():
    """Waves as on Japanese cloth, with the moon."""
    picture = ramp(Y, (0, 0x06122E), (0.45, 0x0E3A6E), (1, 0x1B7FA8))
    picture = stars(picture, 12, 260, 1, np.clip(1 - Y * 2.4, 0, 1))
    moon = np.hypot(X - 0.42, Y - 0.16)
    picture = screen(picture, np.exp(-moon * 11)[..., None] * color(0x9FD0FF) * 0.6)
    disc = step(0.082, 0.079, moon)[..., None]
    picture = picture * (1 - disc) + (color(0xFFF7E2) * (0.86 + 0.14 * noise(130, 9))[..., None]) * disc
    size = 0.125
    for row in range(0, 16):
        cy = 0.50 + row * size * 0.25
        shift = (row % 2) * size / 2
        cx = np.round((X - shift) / size) * size + shift
        sway = 0.012 * np.sin(cx * 12 + 1)
        d = np.hypot(X - cx, Y - cy - sway) / (size / 2)
        mask = step(1.0, 0.98, d)
        rings = 0.5 + 0.5 * np.cos(d * np.pi * 7)
        depth = np.clip((cy - 0.5) / 0.5, 0, 1)
        tone = ramp(np.full_like(X, 0) + depth, (0, 0x2E9FC8), (0.5, 0x1566A0), (1, 0x0A2F66))
        wave = tone * (0.55 + 0.5 * rings)[..., None] + color(0xDDF7FF) * (step(0.86, 0.94, d) * step(1.0, 0.97, d) * 0.85)[..., None]
        picture = picture * (1 - mask[..., None]) + wave * mask[..., None]
    return border(picture, 0xE9D9A0, 0.8)


def ember():
    """Cooling lava: dark plates with glowing cracks."""
    random = rng(21)
    centers = np.stack([random.random(150) * 0.72 - 0.05, random.random(150) * 1.1 - 0.05], 1)
    wx, wy = X + (noise(140, 8, 3) - 0.5) * 0.06, Y + (noise(150, 8, 3) - 0.5) * 0.06
    distance = np.stack([np.hypot(wx - x, wy - y) for x, y in centers])
    order = np.sort(distance, 0)
    gap = order[1] - order[0]
    plate = np.argmin(distance, 0)
    heat = np.clip(Y * 1.15 - 0.15 + (noise(160, 3) - 0.5) * 0.5, 0, 1)
    stone = color(0x1B1316) * (0.75 + 0.5 * noise(170, 26, 3))[..., None] * (0.8 + 0.4 * random.random(150)[plate])[..., None]
    picture = stone + color(0x5A2018) * (heat * 0.25)[..., None]
    picture = screen(picture, (np.exp(-gap * 55) * (0.25 + 1.0 * heat))[..., None] * color(0xFF4A12) * 0.85)
    picture = screen(picture, (step(0.016 * (0.35 + heat), 0.0, gap) * (0.35 + 0.8 * heat))[..., None] * ramp(heat, (0, 0xFF5A1A), (1, 0xFFE07A)))
    sparks = np.zeros((h, w))
    for _ in range(90):
        sparks[random.integers(0, h), random.integers(0, w)] = 40 * random.random() + 20
    picture = screen(picture, ((gaussian_filter(sparks, 1.6 * K) + gaussian_filter(sparks, 6 * K) * 2) * K * K)[..., None] * color(0xFFB04A))
    return border(picture, 0xFF8A3C, 0.7)


def lines(strokes, width):
    """Draws (points, strength) as lines; width in parts of the height."""
    image = Image.new('L', (w, h), 0)
    draw = ImageDraw.Draw(image)
    thick = max(1, round(width * h))
    for points, strength in strokes:
        places = [(x * h, y * h) for x, y in points]
        draw.line(places, fill=int(255 * strength), width=thick, joint='curve')
        for x, y in (places[0], places[-1]):
            draw.ellipse([x - thick / 2, y - thick / 2, x + thick / 2, y + thick / 2], fill=int(255 * strength))
    return np.asarray(image) / 255


def lay(picture, mask, tone):
    """Puts a color or a picture on top, where the mask is white."""
    mask = np.clip(mask, 0, 1)[..., None]
    return picture * (1 - mask) + (color(tone) if isinstance(tone, int) else tone) * mask


def fuji():
    """Red sun behind a snowy mountain, like a Japanese print."""
    paper = 0.94 + 0.06 * noise(200, 40, 3)
    picture = ramp(Y + noise(201, 3) * 0.06, (0, 0x1D2C5A), (0.30, 0xC9605A), (0.52, 0xF6C98A), (0.62, 0xFBE7C0))
    sun = np.hypot(X - 0.40, Y - 0.27)
    picture = screen(picture, np.exp(-sun * 9)[..., None] * color(0xFFB070) * 0.5)
    picture = lay(picture, step(0.128, 0.126, sun), ramp(Y, (0.14, 0xF2463A), (0.40, 0xC81E2E)))
    for k, (height, tone) in enumerate(((0.15, 0xFFF3DA), (0.34, 0xFFE0B8), (0.44, 0xFFF0D2))):
        band = np.zeros((h, w))
        random = rng(210 + k)
        for _ in range(7):
            cx, cy, long = random.uniform(0, 2 * MID), height + random.normal(0, 0.022), random.uniform(0.05, 0.15)
            d = np.hypot(np.maximum(np.abs(X - cx) - long, 0), Y - cy)
            band = np.maximum(band, step(0.0135, 0.0125, d))
        picture = lay(picture, band * 0.9, tone)
    rough = (noise(220, 10, 5)[h // 2] - 0.5) * 0.02
    slope = 0.36 + np.abs(X - 0.25) ** 0.92 * 1.05 + rough[None, :] + 0.02 * np.exp(-((X - 0.25) / 0.03) ** 2)
    mountain = step(0, 0.002, Y - slope)
    edge = 0.47 + 0.05 * np.sin(X * 95) + 0.035 * np.sin(X * 210 + 1) + (noise(230, 30, 3) - 0.5) * 0.08
    snow = step(0.004, -0.004, Y - edge)
    side = step(-0.02, 0.05, X - 0.25 + (noise(240, 16, 3) - 0.5) * 0.10)
    stone = ramp(Y, (0.36, 0x4C6796), (0.75, 0x22375F))
    picture = lay(picture, mountain, stone * (1 - 0.35 * side)[..., None])
    picture = lay(picture, mountain * snow, color(0xFFFFFF) * (1 - 0.22 * side)[..., None])
    for row in range(9):
        cy = 0.76 + row * 0.032
        size = 0.105
        shift = (row % 2) * size / 2
        cx = np.round((X - shift) / size) * size + shift
        d = np.hypot(X - cx, (Y - cy) * 1.15) / (size / 2)
        mask = step(1.0, 0.97, d)
        rings = step(0.08, 0.02, np.abs((d * 3.2) % 1 - 0.5))
        picture = lay(picture, mask, color(0x1E4A7A) * (0.75 + 0.05 * row))
        picture = lay(picture, mask * np.maximum(rings, step(0.90, 0.95, d)), 0xF2E6CC)
    return border(picture * paper[..., None], 0xE8C37A, 0.85)


def circuit():
    """Glowing conductor tracks around a chip."""
    random = rng(31)
    grid = 0.0156
    picture = ramp(Y + noise(250, 4) * 0.2, (0, 0x03110F), (0.6, 0x052420), (1, 0x031614))
    picture *= (0.9 + 0.2 * noise(251, 60, 2))[..., None]
    nx, ny = int(2 * MID / grid), int(1 / grid)
    used = np.zeros((ny + 1, nx + 1), bool)
    cx, cy = nx // 2, int(0.40 * ny)
    used[cy - 6:cy + 7, cx - 6:cx + 7] = True
    strokes, ends = [], []
    for attempt in range(420):
        if attempt < 64:
            side = attempt % 4
            k = (attempt // 4) % 11 - 5
            x, y, d = [(cx + k, cy - 7, 6), (cx + k, cy + 7, 2), (cx - 7, cy + k, 4), (cx + 7, cy + k, 0)][side]
        else:
            x, y, d = random.integers(1, nx), random.integers(1, ny), random.integers(0, 8)
        if not (0 <= x <= nx and 0 <= y <= ny) or used[y, x]:
            continue
        path = [(x, y)]
        used[y, x] = True
        for _ in range(random.integers(5, 34)):
            if random.random() < 0.20:
                d = (d + random.choice((-1, 1))) % 8
            dx, dy = ((1, 0), (1, 1), (0, 1), (-1, 1), (-1, 0), (-1, -1), (0, -1), (1, -1))[d]
            x2, y2 = path[-1][0] + dx, path[-1][1] + dy
            if not (0 <= x2 <= nx and 0 <= y2 <= ny) or used[y2, x2]:
                break
            used[y2, x2] = True
            path.append((x2, y2))
        if len(path) > 3:
            strokes.append(([(a * grid, b * grid) for a, b in path], random.uniform(0.45, 1)))
            ends += [path[0], path[-1]] if attempt >= 64 else [path[-1]]
    tracks = lines(strokes, 0.0042)
    dots = np.zeros((h, w))
    for x, y in ends:
        d = np.hypot(X - x * grid, Y - y * grid)
        dots = np.maximum(dots, step(0.0068, 0.0058, d) * step(0.0024, 0.0032, d))
    tint = ramp(Y, (0, 0x27F5C0), (0.45, 0x35D6FF), (1, 0x3B7BFF))
    light = np.maximum(tracks, dots)
    for radius, strength in ((9, 0.9), (26, 0.9)):
        picture = screen(picture, gaussian_filter(light, radius * K)[..., None] * tint * strength)
    picture = lay(picture, light * 0.95, tint * 0.85 + 0.15)
    px, py = cx * grid, cy * grid
    box = np.maximum(np.abs(X - px), np.abs(Y - py))
    picture = lay(picture, step(0.098, 0.096, box), ramp((X - px + Y - py) * 4 + 0.5, (0, 0x1B2B30), (1, 0x0A1215)))
    picture = lay(picture, step(0.098, 0.096, box) * step(0.088, 0.090, box), 0x49FFD2)
    a, b = (X - px) / 0.055, (Y - py) / 0.055
    bolt = polygon([(px + x * 0.055, py + y * 0.055) for x, y in ((0.25, -1.1), (-0.7, 0.18), (-0.05, 0.18), (-0.25, 1.1), (0.7, -0.22), (0.05, -0.22))])
    for radius in (8, 22):
        picture = screen(picture, gaussian_filter(bolt, radius * K)[..., None] * color(0x49FFD2) * 0.9)
    return border(lay(picture, bolt, 0xE8FFF8), 0x35E6D0, 0.7)


def glacier():
    """Broken ice that shines in every direction."""
    random = rng(41)
    centers = np.stack([random.random(260) * 0.74 - 0.05, random.random(260) * 1.1 - 0.05], 1)
    d1, d2, which = np.full((h, w), 9.0), np.full((h, w), 9.0), np.zeros((h, w), int)
    for k, (x, y) in enumerate(centers):
        d = np.abs(X - x) * 0.7 + np.hypot(X - x, (Y - y) * 0.72)
        closer = d < d1
        d2 = np.where(closer, d1, np.minimum(d2, d))
        which = np.where(closer, k, which)
        d1 = np.where(closer, d, d1)
    turn = random.random((260, 3)) * 2 - 1
    slope = turn[which]
    shine = np.clip(0.5 + 0.5 * (slope[..., 0] * 0.7 + slope[..., 1] * 0.5) + ((X - centers[which][..., 0]) * slope[..., 0] + (Y - centers[which][..., 1]) * slope[..., 1]) * 7, 0, 1)
    picture = ramp(np.clip(shine * 0.75 + (1 - Y) * 0.20 + noise(260, 5) * 0.1, 0, 1), (0, 0x0A2A5A), (0.35, 0x1E6FB0), (0.65, 0x74C8EE), (1, 0xF4FDFF))
    crack = d2 - d1
    picture = screen(picture, (np.exp(-crack * 150) * 0.75)[..., None] * color(0xDFF8FF))
    picture *= (1 - 0.35 * step(0.02, 0.004, crack) * step(0.0, 0.003, crack))[..., None]
    veins = np.abs(noise(270, 9, 6) - 0.5)
    picture = screen(picture, (np.exp(-veins * 90) * 0.35)[..., None])
    picture = screen(picture, (step(0.75, 1.0, noise(280, 70, 2)) * 0.25)[..., None])
    for x, y, size in ((0.14, 0.18, 0.15), (0.47, 0.34, 0.11), (0.22, 0.62, 0.13), (0.50, 0.82, 0.10)):
        picture = big_star(picture, x, y, size, 0xFFFFFF)
    return border(picture, 0xE8FAFF, 0.8)


def royal():
    """Dark velvet with golden ornaments and a crown."""
    cell = 0.1563
    u = ((X - MID) / cell + 0.5) % 1 - 0.5
    row = np.floor(Y / (cell * 1.28))
    u = np.where(row % 2 == 0, u, ((X - MID) / cell) % 1 - 0.5)
    v = (Y / (cell * 1.28)) % 1 - 0.5
    u = np.abs(u)
    r, a = np.hypot(u, v), np.arctan2(u, -v)
    shape = 0.30 * np.abs(np.cos(a * 1.5)) ** 0.7 + 0.10 * np.cos(a * 6) + 0.06
    leaf = step(0.012, -0.012, r - shape)
    inner = step(0.012, -0.012, r - shape * 0.58) * step(-0.012, 0.012, r - shape * 0.40)
    curl = step(0.02, 0.005, np.abs(np.hypot(u - 0.33, np.abs(v) - 0.30) - 0.10)) + step(0.03, 0.02, np.hypot(u - 0.33, np.abs(v) - 0.30))
    ornament = np.clip(leaf - inner + curl, 0, 1)
    velvet = ramp(Y * 0.6 + noise(290, 4) * 0.4, (0, 0x2A0A3E), (0.6, 0x1A0630), (1, 0x12031F)) * (0.8 + 0.4 * noise(291, 90, 2))[..., None]
    picture = lay(velvet, ornament * 0.55, color(0x7A3AA8) * (0.6 + 0.6 * noise(292, 60, 2))[..., None])
    # The crown in front of a shield of light
    ox, oy, s = MID, 0.36, 0.145
    picture = screen(picture, np.exp(-(((X - ox) / 0.20) ** 2 + ((Y - oy) / 0.20) ** 2))[..., None] * color(0x9A4BE0) * 0.55)
    points = [(-1, 0.62), (-1.12, -0.50), (-0.55, 0.06), (0, -0.92), (0.55, 0.06), (1.12, -0.50), (1, 0.62)]
    crown = polygon([(ox + x * s, oy + y * s) for x, y in points])
    base = polygon([(ox - s, oy + 0.70 * s), (ox + s, oy + 0.70 * s), (ox + s, oy + 0.98 * s), (ox - s, oy + 0.98 * s)])
    balls = np.zeros((h, w))
    for x, y in ((-1.12, -0.58), (0, -1.02), (1.12, -0.58)):
        balls = np.maximum(balls, step(0.019, 0.017, np.hypot(X - ox - x * s, Y - oy - y * s)))
    gold = ramp(0.5 + 0.35 * np.sin((X - ox) * 46 + 1) + (oy - Y) * 1.4, (0, 0x8A5A12), (0.45, 0xE2AE3C), (0.8, 0xFFE9A0), (1, 0xFFFFF0))
    whole = np.clip(crown + base + balls, 0, 1)
    picture = screen(picture, gaussian_filter(whole, 16 * K)[..., None] * color(0xFFC65A) * 0.55)
    picture = lay(picture, gaussian_filter(whole, 2.5 * K) * 1.2, 0x2A1404)
    picture = lay(picture, whole, gold)
    for x, tone in ((-0.66, 0xE0305A), (0, 0x3A7BFF), (0.66, 0x2FD08A)):
        d = np.hypot((X - ox - x * s) * 0.8, Y - oy - 0.36 * s)
        picture = lay(picture, step(0.0175, 0.016, d), color(tone) * (0.55 + 0.9 * step(0.016, 0.0, np.hypot(X - ox - x * s + 0.005, Y - oy - 0.36 * s + 0.005)))[..., None])
    return border(picture, 0xFFD070, 1)


def storm():
    """Lightning out of heavy clouds."""
    cloud = noise(300, 3, 7)
    heavy = step(0.30, 0.85, cloud + 0.35 * (0.62 - Y))
    picture = ramp(Y + cloud * 0.25, (0, 0x0A0E1C), (0.5, 0x1C2440), (1, 0x2C3A62))
    lit = np.clip((cloud - np.roll(cloud, (int(14 * K), int(9 * K)), (0, 1))) * 3.2 + 0.5, 0, 1)
    picture = lay(picture, heavy * 0.95, ramp(lit, (0, 0x0C101E), (0.5, 0x3A4668), (1, 0xAEC0EC)))
    random = rng(51)
    strokes, thin = [], []

    def bolt(x, y, angle, length_, power):
        points = [(x, y)]
        for _ in range(int(length_ / 0.018)):
            angle += random.normal(0, 0.42) - (angle - np.pi / 2) * 0.22
            x, y = x + np.cos(angle) * 0.018, y + np.sin(angle) * 0.018
            points.append((x, y))
            if power > 0.3 and random.random() < 0.16:
                bolt(x, y, angle + random.choice((-1, 1)) * random.uniform(0.5, 1.0), length_ * random.uniform(0.2, 0.45), power * 0.5)
        (strokes if power > 0.6 else thin).append((points, min(1, power + 0.2)))
    for x, y, long, power in ((0.24, 0.10, 0.84, 1.0), (0.50, 0.20, 0.60, 0.75), (0.07, 0.28, 0.45, 0.65)):
        bolt(x, y, np.pi / 2, long, power)
    main, fine = lines(strokes, 0.0065), lines(thin, 0.0028)
    light = np.maximum(main, fine * 0.9)
    for radius, strength, tone in ((70, 1.5, 0x5A6CFF), (24, 1.2, 0x7FA0FF), (7, 1.1, 0xBFD4FF)):
        picture = screen(picture, gaussian_filter(light, radius * K)[..., None] * color(tone) * strength)
    picture = lay(picture, light, 0xF7FAFF)
    rain = zoom(rng(52).random((h // 24 + 2, w // 2 + 2)), (24.3, 2.05), order=1)[:h, :w]
    picture = screen(picture, (step(0.93, 1.0, rain) * 0.16)[..., None] * color(0xCFE0FF))
    return border(picture, 0x9DB4FF, 0.7)


def skull():
    """A skull in dark smoke with burning eyes."""
    smoke = noise(310, 3, 7)
    curl = np.clip(noise(320, 5, 6) * 1.2 - 0.1 + (smoke - 0.5) * 0.8, 0, 1)
    picture = ramp(np.clip(curl, 0, 1), (0, 0x050407), (0.5, 0x15111C), (1, 0x3A2F4A))
    picture = screen(picture, np.exp(-(((X - MID) / 0.24) ** 2 + ((Y - 0.42) / 0.30) ** 2))[..., None] * color(0x6A1020) * 0.55)
    x, y = (X - MID) / 0.20, (Y - 0.38) / 0.20
    ax = np.abs(x)
    head = np.hypot(ax / 0.98, (y + 0.22) / 0.96) - 1
    cheek = np.maximum(np.maximum(ax - 0.66 + np.maximum(y - 0.5, 0) * 0.45, y - 0.86), -(y - 0.1)) * 1.1
    jaw = np.maximum(np.maximum(ax - 0.50 + np.maximum(y - 1.0, 0) * 0.5, y - 1.34), -(y - 0.93))
    bone = np.minimum(np.minimum(head, cheek), jaw)
    eye = np.hypot((ax - 0.41) / 0.30 + (y - 0.02) * 0.25, (y - 0.02) / 0.27) - 1
    nose = np.maximum(np.abs(ax - 0.07) * 1.6 + (0.52 - y) * 0.42 - 0.15, np.maximum(y - 0.55, 0.26 - y))
    teeth = np.maximum(np.minimum(np.abs(((ax + 0.07) % 0.14) - 0.07), 1) - 0.014, np.maximum(y - 0.90, 0.64 - y)) 
    low_teeth = np.maximum(np.abs(((ax + 0.07) % 0.14) - 0.07) - 0.013, np.maximum(y - 1.16, 0.93 - y))
    holes = np.minimum(np.minimum(eye * 0.3, nose), np.minimum(teeth, low_teeth))
    temple = np.hypot((ax - 0.96) / 0.22, (y - 0.02) / 0.40) - 1
    solid = step(0.012, -0.012, bone) * step(-0.010, 0.014, holes)
    shade = np.clip(1.02 - 0.55 * ax ** 2.2 - 0.30 * np.maximum(y - 0.1, 0) - 0.25 * (y + 0.9) ** 2 * (y < -0.6), 0.1, 1.1)
    shade = shade * (1 - 0.5 * np.exp(-np.maximum(eye, 0) * 3.2)) * (1 - 0.45 * np.exp(-np.maximum(temple, 0) * 4)) * (0.82 + 0.3 * noise(330, 24, 4))
    cracks = np.exp(-np.abs(noise(340, 6, 5) - 0.5) * 130) * step(-0.1, -0.6, y)
    tone = ramp(np.clip(shade, 0, 1), (0, 0x1E1512), (0.45, 0x8C7A66), (0.8, 0xE4D6BC), (1, 0xFFF8E8)) * (1 - 0.45 * cracks)[..., None]
    picture = lay(picture, gaussian_filter(step(0.05, -0.05, bone), 9 * K) * 0.9, 0x030203)
    picture = lay(picture, solid, tone)
    for side in (-1, 1):
        fx, fy = MID + side * 0.41 * 0.20, 0.38 + 0.03 * 0.20
        d = np.hypot(X - fx, Y - fy)
        flame = np.exp(-d * 62) * 1.5 + np.exp(-np.hypot((X - fx) * 1.7, np.where(Y < fy, (Y - fy) * 0.50, (Y - fy) * 2)) * 38) * 0.8 * (0.5 + curl)
        picture = screen(picture, flame[..., None] * color(0xFF3A1E))
        picture = screen(picture, (np.exp(-d * 190) * 1.6)[..., None] * color(0xFFE08A))
    wisps = step(0.52, 0.95, noise(350, 4, 7)) * step(0.45, 1.0, Y)
    return border(screen(picture, wisps[..., None] * color(0x54405E) * 0.9), 0xB8324A, 0.8)


def holo():
    """Foil that shimmers in all colors."""
    size = 0.0781
    a, b = X / size, (Y - X * 0.577) / (size * 1.155)
    c = (Y + X * 0.577) / (size * 1.155)
    i, j, k = np.floor(a), np.floor(b), np.floor(c)
    seeds = rng(61).random((97,))
    tone = seeds[((i * 7 + j * 13 + k * 29) % 97).astype(int)]
    wave = (X * 1.3 + Y * 0.9 + tone * 0.42 + (noise(360, 3) - 0.5) * 0.5) * 1.35
    hue = np.stack([0.5 + 0.5 * np.cos(2 * np.pi * (wave + shift)) for shift in (0.0, 0.33, 0.67)], -1)
    picture = 0.20 + 0.80 * hue
    picture = picture * 0.62 + (0.5 + 0.5 * np.sin(wave * 19 + tone * 30))[..., None] * 0.30 + 0.06
    edge = np.minimum(np.minimum(np.minimum(a % 1, 1 - a % 1), np.minimum(b % 1, 1 - b % 1)), np.minimum(c % 1, 1 - c % 1))
    picture = screen(picture, (np.exp(-edge * 42) * 0.55)[..., None])
    picture *= (0.80 + 0.35 * tone)[..., None]
    picture = screen(picture, (step(0.80, 1.0, noise(370, 120, 1)) * 0.5)[..., None])
    for x, y, s in ((0.15, 0.16, 0.16), (0.49, 0.43, 0.13), (0.20, 0.78, 0.15)):
        picture = big_star(picture, x, y, s, 0xFFFFFF)
    return border(picture, 0xFFFFFF, 0.9)


def toxic():
    """Green slime that runs down over warning stripes."""
    stripes = ((X + Y) / 0.11) % 1
    picture = lay(np.broadcast_to(color(0x17181B), (h, w, 3)).copy(), step(0.49, 0.51, stripes) * step(1.0, 0.98, stripes), 0xE8B81C)
    picture = picture * (0.55 + 0.55 * noise(380, 30, 4))[..., None] * (1 - 0.5 * step(0.62, 0.9, noise(381, 9, 5)))[..., None]
    random = rng(71)
    surface = np.full(w, 0.22) + (noise(390, 4, 3)[h // 2] - 0.5) * 0.10
    line = np.arange(w) / h
    for _ in range(13):
        x, long, wide = random.uniform(0, 2 * MID), random.uniform(0.10, 0.62), random.uniform(0.012, 0.030)
        surface = np.maximum(surface, 0.22 + long * np.exp(-np.abs((line - x) / wide) ** 2.6))
    slime = Y - surface[None, :]
    inside = step(0.002, -0.002, slime)
    height = np.clip(gaussian_filter(inside, 11 * K), 0, 1)
    gy, gx = np.gradient(height * 26 / K)
    light = np.clip(0.5 - gx * 1.1 - gy * 1.1, 0, 1)
    body = ramp(np.clip(light * 0.8 + noise(400, 5) * 0.25, 0, 1), (0, 0x0F5A12), (0.45, 0x3CC81E), (0.8, 0xA8FF3C), (1, 0xF0FFC8))
    picture = lay(picture, gaussian_filter(inside, 8 * K) * 0.7, 0x04120A)
    picture = lay(picture, inside, body)
    for _ in range(46):
        x, y, s = random.uniform(0, 2 * MID), random.uniform(0.01, 0.55), random.uniform(0.004, 0.014)
        d = np.hypot(X - x, Y - y) / s
        ring = np.exp(-((d - 0.85) / 0.16) ** 2) * inside
        picture = screen(picture, (ring * 0.5 + np.exp(-(np.hypot(X - x + s * 0.35, Y - y + s * 0.35) / s * 4) ** 2) * inside)[..., None] * color(0xE8FFB0))
    picture = screen(picture, (gaussian_filter(inside, 34 * K) * (1 - inside))[..., None] * color(0x5AFF2A) * 0.45)
    return border(picture, 0x9BFF3A, 0.75)


def phoenix():
    """A bird of fire with open wings."""
    warp = (noise(410, 5, 5) - 0.5) * 0.06
    picture = ramp(Y + noise(411, 3) * 0.3, (0, 0x12040C), (0.6, 0x2A0812), (1, 0x4A0E10))
    image = np.zeros((h, w))
    heat = np.zeros((h, w))
    ox, oy = MID, 0.40

    def feather(start, angle, length_, wide, bend, hot):
        nonlocal image, heat
        t = np.linspace(0, 1, 30)
        direction = angle + bend * t
        xs = start[0] + np.cumsum(np.cos(direction)) * length_ / 30
        ys = start[1] + np.cumsum(np.sin(direction)) * length_ / 30
        across = wide * np.sin(np.pi * np.clip(t * 0.94 + 0.06, 0, 1)) ** 0.8 * (1 - 0.35 * t)
        left = [(x - np.sin(d) * a, y + np.cos(d) * a) for x, y, d, a in zip(xs, ys, direction, across)]
        right = [(x + np.sin(d) * a, y - np.cos(d) * a) for x, y, d, a in zip(xs, ys, direction, across)]
        mask = gaussian_filter(polygon(left + right[::-1]), 0.8 * K)
        shaft = lines([(list(zip(xs, ys)), 1)], 0.0022)
        image = image * (1 - mask) + mask * (hot * (0.55 + 0.45 * np.clip(1 - np.hypot(X - start[0], Y - start[1]) / (length_ * 1.15), 0, 1)) + 0.0)
        image = np.maximum(image, shaft * mask * 1.1)
        heat = np.maximum(heat, mask)
    for side in (-1, 1):
        flip = lambda a: a if side > 0 else np.pi - a
        for layer, (count, long, wide, hot) in enumerate(((10, 0.34, 0.021, 0.62), (9, 0.24, 0.019, 0.80), (7, 0.15, 0.016, 0.98))):
            for k in range(count):
                part = k / (count - 1)
                start = (ox + side * (0.02 + 0.115 * part), oy - 0.01 - 0.10 * part ** 0.8)
                feather(start, flip(1.25 - 2.35 * part), long * (0.72 + 0.36 * part), wide, side * (-0.25 - 0.35 * part), hot)
    for k in range(9):
        part = k / 8 * 2 - 1
        feather((ox + part * 0.02, oy + 0.10), np.pi / 2 - part * 0.62, 0.40 * (1 - 0.35 * abs(part)), 0.018, part * 0.75, 0.75 + 0.2 * (1 - abs(part)))
    body = np.hypot((X - ox) / 0.040, (Y - oy - 0.03) / 0.115)
    image = np.maximum(image * step(0.95, 1.0, body), step(1.0, 0.9, body) * (1.05 - 0.25 * body))
    neck = lines([([(ox, oy - 0.06), (ox - 0.008, oy - 0.11), (ox + 0.004, oy - 0.155)], 1)], 0.030)
    head = step(0.024, 0.022, np.hypot(X - ox - 0.006, Y - oy + 0.165))
    beak = polygon([(ox + 0.022, oy - 0.178), (ox + 0.062, oy - 0.158), (ox + 0.022, oy - 0.152)])
    image = np.maximum.reduce([image, gaussian_filter(neck, K), head, beak * 1.1])
    heat = np.maximum.reduce([heat, neck, head, beak, step(1.0, 0.9, body)])
    for i in range(3):
        feather((ox - 0.004, oy - 0.182), -np.pi / 2 - 0.5 + i * 0.35, 0.075, 0.006, 0.5, 1.0)
    for radius, strength, tone in ((60, 1.1, 0xFF3A12), (20, 0.8, 0xFF7A1E)):
        picture = screen(picture, gaussian_filter(heat, radius * K)[..., None] * color(tone) * strength)
    flicker = np.clip(image + (noise(420, 12, 4) - 0.5) * 0.30 + warp, 0, 1.1)
    picture = lay(picture, heat, ramp(flicker, (0.1, 0x8E1208), (0.45, 0xF0481A), (0.72, 0xFFA62E), (1, 0xFFF4B8)))
    picture = lay(picture, step(0.0052, 0.0042, np.hypot(X - ox - 0.013, Y - oy + 0.170)), 0x2A0404)
    sparks = np.zeros((h, w))
    random = rng(81)
    for _ in range(130):
        sparks[random.integers(0, h), random.integers(0, w)] = 40 * random.random() + 15
    picture = screen(picture, ((gaussian_filter(sparks, 1.5 * K) + gaussian_filter(sparks, 5 * K) * 2) * K * K)[..., None] * color(0xFFA63C))
    return border(picture, 0xFFB648, 0.9)


CAPES = {'nova': nova, 'galaxy': galaxy, 'aurora': aurora, 'dragon': dragon, 'blossom': blossom, 'ocean': ocean, 'ember': ember, 'fuji': fuji, 'circuit': circuit, 'glacier': glacier,
         'royal': royal, 'storm': storm, 'skull': skull, 'holo': holo, 'toxic': toxic, 'phoenix': phoenix}


def sheet(art):
    """Puts the picture where the game looks for the cape and for the wings of an elytra."""
    art = Image.fromarray((cloth(art) * 255).astype(np.uint8)).resize((W, H), Image.LANCZOS).filter(ImageFilter.UnsharpMask(1.2 * SCALE / 16, 50, 2))
    result = Image.new('RGBA', (64 * SCALE, 32 * SCALE), (0, 0, 0, 0))
    edge = Image.fromarray(np.full((H, SCALE, 3), np.asarray(art).reshape(-1, 3).mean(0) * 0.55, np.uint8))

    def put(image, x, y, width, height):
        result.paste(image.resize((width * SCALE, height * SCALE), Image.LANCZOS), (x * SCALE, y * SCALE))
    put(edge, 1, 0, 20, 1)
    put(edge, 0, 1, 1, 16)
    put(edge, 11, 1, 1, 16)
    put(art, 1, 1, 10, 16)
    put(Image.eval(art, lambda v: v * 6 // 10), 12, 1, 10, 16)
    put(edge, 24, 0, 20, 2)
    put(edge, 22, 2, 2, 20)
    put(edge, 34, 2, 2, 20)
    put(art, 24, 2, 10, 20)
    put(art, 36, 2, 10, 20)
    return result


if __name__ == '__main__':
    folder = pathlib.Path(sys.argv[1])
    folder.mkdir(parents=True, exist_ok=True)
    for name, paint in CAPES.items():
        if sys.argv[2:] and name not in sys.argv[2:]:
            continue
        sheet(paint()).save(folder / (name + '.png'), optimize=True)
        print(name)
