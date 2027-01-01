"""Photographs the 3D models for the totem pictures, with the same shader the game uses.

Needs: pip install numpy pillow moderngl, and a screen (or xvfb-run)
Usage: python render_icons.py <folder assets/novaclient>
"""
import json
import math
import pathlib
import struct
import sys

import moderngl
import numpy as np
from PIL import Image

ROOT = pathlib.Path(sys.argv[1])
SIZE, SMOOTH = 64, 6
# name: models, turn around x, y and z, size, color, time
ICONS = {
    'ghost': (('ghost',), 0.10, -0.42, 0.0, 0.96, 0xA98BFF, 1.3),
    'flame': (('flame',), 0.08, -0.35, 0.0, 0.98, 0xFF8A2A, 1.1),
    'crystal': (('crystal',), 0.25, 0.30, -0.32, 0.98, 0x9565FF, 1.3),
    'heart': (('heart',), 0.22, -0.38, 0.0, 0.94, 0xFF4D78, 1.3),
    'star': (('star',), 0.15, -0.35, 0.0, 0.96, 0xFFC04D, 1.3),
    'planet': (('planet', 'planet_ring'), 0.42, 0.2, 0.38, 0.86, 0x3FC8B8, 1.3),
}

context = moderngl.create_standalone_context(libgl='libGL.so.1', libx11='libX11.so.6')
shaders = ROOT / 'shaders' / 'core'
program = context.program(vertex_shader=(shaders / 'fx_mesh.vsh').read_text(), fragment_shader=(shaders / 'fx_mesh.fsh').read_text())
program['DynamicTransforms'].binding = 0
program['Projection'].binding = 1


def turn(axis, angle):
    matrix = np.eye(4)
    i, j = [(1, 2), (2, 0), (0, 1)][axis]
    matrix[i, i] = matrix[j, j] = math.cos(angle)
    matrix[i, j], matrix[j, i] = -math.sin(angle), math.sin(angle)
    return matrix


def load(name):
    data = (ROOT / 'models3d' / (name + '.mesh')).read_bytes()
    count, solid, fur, glass, scale, uv_scale = struct.unpack('>iiiiff', data[:24])
    offset = 24

    def block(kind, columns):
        nonlocal offset
        values = np.frombuffer(data, kind, count * columns, offset).reshape(count, columns)
        offset += values.nbytes
        return values
    position, color, uv, material, extra, normal = block('>i2', 3), block('u1', 4), block('>i2', 2), block('i1', 1), block('>i2', 1), block('i1', 3)
    index = np.frombuffer(data, '>u2', solid + fur + glass, offset).astype('i4')
    vertices = np.zeros(count, [('p', 'f4', 3), ('c', 'f4', 4), ('uv', 'f4', 2), ('n', 'f4', 3), ('m', 'i4', 2)])
    vertices['p'], vertices['c'], vertices['uv'], vertices['n'] = position * scale, color / 255, uv * uv_scale, normal / 127
    vertices['m'] = np.concatenate([material, extra], 1)
    return context.vertex_array(program, [(context.buffer(vertices.tobytes()), '3f 4f 2f 3f 2i', 'Position', 'Color', 'UV0', 'Normal', 'UV1')],
                                context.buffer(index.tobytes()), skip_errors=True)


for icon, (models, rx, ry, rz, scale, color, time) in ICONS.items():
    pixels = SIZE * SMOOTH
    texture, depth = context.texture((pixels, pixels), 4), context.depth_texture((pixels, pixels))
    screen = context.framebuffer([texture], depth)
    screen.use()
    context.clear(0, 0, 0, 0, depth=1)
    context.enable(moderngl.DEPTH_TEST | moderngl.BLEND)
    context.blend_func = moderngl.ONE, moderngl.ONE_MINUS_SRC_ALPHA
    f, near, far = 1 / math.tan(math.radians(26) / 2), 0.1, 50
    projection = np.array([[f, 0, 0, 0], [0, f, 0, 0], [0, 0, (far + near) / (near - far), 2 * far * near / (near - far)], [0, 0, -1, 0]])
    context.buffer(projection.T.astype('f4').tobytes()).bind_to_uniform_block(1)
    place = turn(0, rx) @ turn(1, ry) @ turn(2, rz)
    view = np.eye(4)
    view[2, 3] = -4.7
    size = np.diag([scale, scale, scale, 1])
    rgb = [(color >> shift & 255) / 255 for shift in (16, 8, 0)]
    free = place.T.copy()
    free[3] = (0, 0, 0, 1)
    block = b''.join(np.asarray(part, 'f4').tobytes() for part in ((view @ place @ size).T, rgb + [1], (time, 1, 0, 0), free))
    context.buffer(block).bind_to_uniform_block(0)
    for model in models:
        load(model).render()
    image = np.frombuffer(texture.read(), 'u1').reshape(pixels, pixels, 4)[::-1].astype(float) / 255
    small = image.reshape(SIZE, SMOOTH, SIZE, SMOOTH, 4).mean((1, 3))
    alpha = small[..., 3:]
    small[..., :3] = np.where(alpha > 0.01, small[..., :3] / np.maximum(alpha, 0.01), 0)
    # Items have hard edges in the game.
    small[..., 3:] = alpha > 0.45
    for folder, name, text in (('items', f'totem_{icon}.json', {'model': {'type': 'minecraft:model', 'model': f'novaclient:item/totem_{icon}'}}),
                               ('models/item', f'totem_{icon}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'novaclient:item/totem_{icon}'}})):
        (ROOT / folder).mkdir(parents=True, exist_ok=True)
        (ROOT / folder / name).write_text(json.dumps(text, indent=2) + '\n')
    (ROOT / 'textures' / 'item').mkdir(parents=True, exist_ok=True)
    Image.fromarray((np.clip(small, 0, 1) * 255).round().astype('u1'), 'RGBA').save(ROOT / 'textures' / 'item' / f'totem_{icon}.png')
    print(icon)
