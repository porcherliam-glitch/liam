"""Draws the pictures for maps with the sky shader of the client.

Needs: pip install numpy pillow moderngl, and a screen (or xvfb-run)
Usage: python build_maps.py <folder assets/novaclient>
"""
import math
import pathlib
import sys

import moderngl
import numpy as np
from PIL import Image, ImageDraw

ROOT = pathlib.Path(sys.argv[1])
SIZE = 128
# name: number of the sky, colors above, at the horizon and of the accent, turn, tilt, angle of view, time
PICTURES = {
    'galaxy': (0, 0x0B0620, 0x241248, 0xB45CFF, 20, -38, 62, 40),
    'aurora': (1, 0x030818, 0x0A2230, 0x3BFFB0, 0, -24, 80, 40),
    'sunset': (3, 0x1A0838, 0xFF5A8A, 0xFFC04D, 0, -10, 44, 40),
    'hole': (4, 0x010104, 0x120A08, 0xFF9A3C, 14, -25, 46, 40),
}
context = moderngl.create_standalone_context(libgl='libGL.so.1', libx11='libX11.so.6')
shaders = ROOT / 'shaders' / 'core'


def rgb(color):
    return [(color >> shift & 255) / 255 for shift in (16, 8, 0)]


def picture(style, top, horizon, accent, yaw, pitch, fov, time):
    source = (shaders / 'fx_sky.fsh').read_text().replace('#version 330\n', f'#version 330\n#define SKY_STYLE {style}\n', 1)
    program = context.program(vertex_shader=(shaders / 'fx_sky.vsh').read_text(), fragment_shader=source)
    t, near, far = 1 / math.tan(math.radians(fov) / 2), 0.05, 1000
    projection = np.array([[t, 0, 0, 0], [0, t, 0, 0], [0, 0, (far + near) / (near - far), 2 * far * near / (near - far)], [0, 0, -1, 0]])
    y, p = math.radians(yaw), math.radians(pitch)
    turn = np.array([[math.cos(y), 0, math.sin(y)], [0, 1, 0], [-math.sin(y), 0, math.cos(y)]])
    tilt = np.array([[1, 0, 0], [0, math.cos(p), -math.sin(p)], [0, math.sin(p), math.cos(p)]])
    view = np.eye(4)
    view[:3, :3] = tilt @ turn
    block = np.zeros((16, 4), 'f4')
    block[0:4] = np.linalg.inv(projection @ view).T
    block[4], block[5], block[6], block[7] = rgb(top) + [time], rgb(horizon) + [1], rgb(accent) + [5], [1, 0, 0, 0]
    program['NovaFx'].binding = 0
    context.buffer(block.tobytes()).bind_to_uniform_block(0)
    texture = context.texture((SIZE * 6, SIZE * 6), 4)
    context.framebuffer([texture]).use()
    context.vertex_array(program, []).render(moderngl.TRIANGLES, 3)
    image = Image.frombytes('RGBA', texture.size, texture.read()).convert('RGB').transpose(Image.FLIP_TOP_BOTTOM)
    return image.resize((SIZE, SIZE), Image.LANCZOS)


folder = ROOT / 'textures' / 'map'
folder.mkdir(parents=True, exist_ok=True)
for name, settings in PICTURES.items():
    picture(*settings).convert('RGBA').save(folder / f'{name}.png')
# The sign of the client in front of stars
base = picture(0, 0x0B0620, 0x1A1038, 0x9565FF, 130, -30, 70, 12).resize((SIZE * 4, SIZE * 4), Image.LANCZOS).convert('RGBA')
draw = ImageDraw.Draw(base)
unit = SIZE * 4
for width, color in ((74, (20, 12, 48, 255)), (52, (149, 101, 255, 255)), (30, (236, 228, 255, 255))):
    points = [(0.30, 0.72), (0.30, 0.28), (0.70, 0.72), (0.70, 0.28)]
    line = [(x * unit, y * unit) for x, y in points]
    draw.line(line, fill=color, width=width, joint='curve')
    for x, y in line:
        draw.ellipse((x - width / 2, y - width / 2, x + width / 2, y + width / 2), fill=color)
base.resize((SIZE, SIZE), Image.LANCZOS).save(folder / 'nova.png')
