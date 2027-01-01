"""Paints the capes of the NOVA Client. Every picture is calculated, nothing is imported.

Needs: pip install numpy scipy pillow
Usage: python build_capes.py <output folder>
"""
import pathlib
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFilter
from scipy.ndimage import gaussian_filter, zoom

SCALE = 16                       # pixels per pixel of a normal cape
W, H = 10 * SCALE, 16 * SCALE    # visible side of the cape
BIG = 3                          # everything is painted larger and then reduced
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
    glow = gaussian_filter(layer, 1.15) * 1.1 + gaussian_filter(layer, 4) * 1.2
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
        picture = screen(picture, gaussian_filter(logo, radius)[..., None] * color(0x8F6BFF) * strength)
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
            ImageDraw.Draw(image).line([(x * h, y * h), tip], fill=(214, 70, 120, 255), width=2)
            ImageDraw.Draw(image).ellipse([tip[0] - 3, tip[1] - 3, tip[0] + 3, tip[1] + 3], fill=(255, 214, 110, 255))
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
    picture = screen(picture, (gaussian_filter(sparks, 1.6) + gaussian_filter(sparks, 6) * 2)[..., None] * color(0xFFB04A))
    return border(picture, 0xFF8A3C, 0.7)


CAPES = {'nova': nova, 'galaxy': galaxy, 'aurora': aurora, 'dragon': dragon, 'blossom': blossom, 'ocean': ocean, 'ember': ember}


def sheet(art):
    """Puts the picture where the game looks for the cape and for the wings of an elytra."""
    art = Image.fromarray((cloth(art) * 255).astype(np.uint8)).resize((W, H), Image.LANCZOS).filter(ImageFilter.UnsharpMask(1.2, 60, 2))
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
        sheet(paint()).save(folder / (name + '.png'), optimize=True)
        print(name)
