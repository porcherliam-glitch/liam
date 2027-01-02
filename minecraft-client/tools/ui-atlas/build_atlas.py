"""Builds the texture and metrics file behind all text and icons of the NOVA Client menu.

Every glyph is stored as a distance field, so it stays sharp at any size.
Needs: pip install fonttools brotli uharfbuzz numpy scipy pillow resvg_py
Usage: python build_atlas.py <folder with the Geist woff2 files> <output folder>
"""
import io
import json
import pathlib
import sys

import numpy as np
import resvg_py
import uharfbuzz as hb
from fontTools.ttLib import TTFont
from PIL import Image, ImageDraw, ImageFont
from scipy.ndimage import distance_transform_edt

EM = 42            # glyph size in the texture
SPREAD = 6         # distance range on each side, in texture pixels
OVERSAMPLE = 8
ICON = 60          # size of a 24 unit icon in the texture
WIDTH = 2048
HERE = pathlib.Path(__file__).parent
WEIGHTS = {"medium": 500, "semibold": 600}
SUBSETS = ["latin", "latin-ext", "cyrillic"]
# The font has no arrows, so they come from the icons: letter, icon, width of the letter.
DRAWN = {"←": "arrow-left", "↑": "arrow-up", "→": "arrow-right", "↓": "arrow-down", "∞": "infinity"}
EXTRA = "–—‘’“”„‚…•·€™←↑→↓×÷−∞≤≥"


def wanted(code):
    return 0x20 <= code < 0x7F or 0xA0 < code < 0x180 or 0x400 <= code < 0x460 or chr(code) in EXTRA


def distance_field(mask):
    """mask: oversampled boolean array -> small uint8 array, 128 = edge."""
    distance = np.where(mask, distance_transform_edt(mask) - 0.5, 0.5 - distance_transform_edt(~mask))
    height, width = (size // OVERSAMPLE for size in mask.shape)
    small = distance.reshape(height, OVERSAMPLE, width, OVERSAMPLE).mean(axis=(1, 3)) / OVERSAMPLE
    return np.clip(127.5 + small / SPREAD * 127.5, 0, 255).round().astype(np.uint8)


class Packer:
    def __init__(self):
        self.x = self.y = self.row = 0
        self.cells = []

    def add(self, image):
        height, width = image.shape
        if self.x + width > WIDTH:
            self.x, self.y, self.row = 0, self.y + self.row + 1, 0
        position = (self.x, self.y)
        self.cells.append((position, image))
        self.x += width + 1
        self.row = max(self.row, height)
        return position

    def image(self):
        height = self.y + self.row
        sheet = np.zeros(((height + 3) // 4 * 4, WIDTH), np.uint8)
        for (x, y), cell in self.cells:
            sheet[y:y + cell.shape[0], x:x + cell.shape[1]] = cell
        return Image.fromarray(sheet)


def load_font(folder, weight):
    parts = []
    for subset in SUBSETS:
        font = TTFont(folder / f"geist-{subset}-{weight}-normal.woff2")
        font.flavor = None
        buffer = io.BytesIO()
        font.save(buffer)
        parts.append((font, buffer.getvalue()))
    return parts


def build_font(parts, packer):
    big = EM * OVERSAMPLE
    glyphs, seen = [], set()
    for font, data in parts:
        pil = ImageFont.truetype(io.BytesIO(data), big)
        units = font["head"].unitsPerEm
        for code, name in sorted(font.getBestCmap().items()):
            if code in seen or not wanted(code):
                continue
            seen.add(code)
            advance = font["hmtx"][name][0] / units
            left, top, right, bottom = pil.getbbox(chr(code), anchor="ls")
            if right <= left or bottom <= top:
                glyphs.append([code, round(advance, 4)])
                continue
            # Cell in texture pixels around the glyph, aligned to the pixel grid.
            x0 = int(np.floor(left / OVERSAMPLE)) - SPREAD
            y0 = int(np.floor(top / OVERSAMPLE)) - SPREAD
            x1 = int(np.ceil(right / OVERSAMPLE)) + SPREAD
            y1 = int(np.ceil(bottom / OVERSAMPLE)) + SPREAD
            canvas = Image.new("L", ((x1 - x0) * OVERSAMPLE, (y1 - y0) * OVERSAMPLE))
            ImageDraw.Draw(canvas).text((-x0 * OVERSAMPLE, -y0 * OVERSAMPLE), chr(code), font=pil, fill=255, anchor="ls")
            x, y = packer.add(distance_field(np.asarray(canvas) > 127))
            glyphs.append([code, round(advance, 4), x0, y0, x, y, x1 - x0, y1 - y0])
    for letter, icon in DRAWN.items():
        if ord(letter) not in seen:
            svg = icon_svg(next(line.split("|", 1)[1].strip() for line in icon_lines() if line.split("|", 1)[0].strip() == icon))
            size = round(EM * 0.86)
            x, y = packer.add(distance_field(np.pad(render_svg(svg, size * OVERSAMPLE), SPREAD * OVERSAMPLE) > 127))
            glyphs.append([ord(letter), 0.88, -SPREAD, -round(EM * 0.78) - SPREAD + 1, x, y, size + 2 * SPREAD, size + 2 * SPREAD])
    font, data = parts[0]
    units = font["head"].unitsPerEm
    face = hb.Font(hb.Face(data))
    ascii_codes = [code for code in range(0x21, 0x7F)] + [ord(c) for c in "ÄÖÜäöüß"]
    single = {}

    def width(text):
        buffer = hb.Buffer()
        buffer.add_str(text)
        buffer.guess_segment_properties()
        hb.shape(face, buffer, {"kern": True, "liga": False, "calt": False})
        return sum(position.x_advance for position in buffer.glyph_positions)

    for code in ascii_codes:
        single[code] = width(chr(code))
    kerning = []
    for a in ascii_codes:
        for b in ascii_codes:
            value = width(chr(a) + chr(b)) - single[a] - single[b]
            if abs(value) >= units * 0.004:
                kerning.append([a, b, round(value / units, 4)])
    return {"cap": round(font["OS/2"].sCapHeight / units, 4), "glyphs": glyphs, "kerning": kerning}


def render_svg(svg, size):
    png = bytes(resvg_py.svg_to_bytes(svg_string=svg, width=size, height=size))
    return np.asarray(Image.open(io.BytesIO(png)).convert("RGBA"))[:, :, 3]


def icon_lines():
    lines = (HERE / "icons.txt").read_text().splitlines() + (HERE / "lucide.txt").read_text().splitlines()
    return [line for line in lines if "|" in line and not line.startswith("#")]


def icon_svg(content):
    svg = ('<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24"><g fill="none" stroke="#fff" stroke-width="1.8" '
           'stroke-linecap="round" stroke-linejoin="round">' + content + "</g></svg>")
    return svg.replace('class="f"', 'fill="#fff" stroke="none"').replace('class="b"', 'fill="#fff"')


def build_icon(svg, size, packer):
    alpha = render_svg(svg, size * OVERSAMPLE)
    padding = SPREAD * OVERSAMPLE
    x, y = packer.add(distance_field(np.pad(alpha, padding) > 127))
    # Texture position and size of the drawing area without the padding.
    return [x + SPREAD, y + SPREAD, size]


def main():
    folder, output = pathlib.Path(sys.argv[1]), pathlib.Path(sys.argv[2])
    packer = Packer()
    fonts = {name: build_font(load_font(folder, weight), packer) for name, weight in WEIGHTS.items()}
    icons = {}
    for line in icon_lines():
        name, content = (part.strip() for part in line.split("|", 1))
        svg = icon_svg(content)
        icons[name] = build_icon(svg, ICON, packer)
    icons["empty"] = build_icon((HERE / "empty.svg").read_text(), 220, packer)
    modules = {}
    for line in (HERE / "modules.txt").read_text().splitlines():
        if not line.startswith("#"):
            modules.update(pair.split("=") for pair in line.split())
    unknown = set(modules.values()) - set(icons)
    if unknown:
        sys.exit(f"No such icons: {sorted(unknown)}")
    image = packer.image()
    output.mkdir(parents=True, exist_ok=True)
    image.save(output / "atlas.png", optimize=True)
    metrics = {"em": EM, "spread": SPREAD, "width": image.width, "height": image.height, "fonts": fonts, "icons": icons, "modules": modules}
    (output / "atlas.json").write_text(json.dumps(metrics, separators=(",", ":")))
    print(image.size, {name: len(font["glyphs"]) for name, font in fonts.items()}, len(icons), "icons")


main()
