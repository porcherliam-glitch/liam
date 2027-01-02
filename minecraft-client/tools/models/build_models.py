"""Builds the 3D models of the NOVA Client effects. Everything is shaped here by formulas, nothing is imported.

Round shapes are described as distance fields (negative inside), turned into triangles and smoothed.
Needs: pip install numpy scipy scikit-image fast-simplification
Usage: python build_models.py <output folder> [model names]

File format (big endian), every block for all vertices before the next one:
  int vertices, int indices of solid parts, int indices of fur, int indices of glass and light
  float scale of the positions, float scale of the texture positions
  short x y z (scaled), byte r g b tint, short u v (scaled), byte material, short extra * 1000, byte nx ny nz
  then the indices as unsigned shorts. "tint" says how much the color chosen in the menu replaces the color of the model.
"""
import pathlib
import struct
import sys

import fast_simplification
import numpy as np
from scipy.interpolate import PchipInterpolator
from skimage.measure import marching_cubes

# Numbers of the materials in fx_mesh.fsh
CANDY, GEM, ICE, PETAL, BUBBLE, FLAME, GHOST, EYE, PLANET, RING, FEATHER, METAL, LIGHT, HORN, FUR, MEMBRANE, STRAW, SHINE, MOUTH, AURA, PEARL, VELVET, HAIR, ROPE, BLADE, LAVA, WRAP, SCALES, PLASMA, DRAGON_EYE = range(30)
TAU = 2 * np.pi


# ---------------------------------------------------------------- helpers

def length(*parts):
    return np.sqrt(sum(part * part for part in parts))


def smooth_min(a, b, k):
    h = np.clip(0.5 + 0.5 * (b - a) / k, 0, 1)
    return b * (1 - h) + a * h - k * h * (1 - h)


def smooth_max(a, b, k):
    return -smooth_min(-a, -b, k)


def smoothstep(a, b, x):
    t = np.clip((x - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


def round_cone_chain(p, centers, radii, k, count=0):
    """Balls melted together along a smooth line."""
    if count:
        t = np.linspace(0, 1, len(centers))
        fine = np.linspace(0, 1, count)
        centers = np.stack([PchipInterpolator(t, np.asarray(centers, float)[:, i])(fine) for i in range(3)], 1)
        radii = PchipInterpolator(t, radii)(fine)
    d = None
    for center, radius in zip(centers, radii):
        ball = length(p[0] - center[0], p[1] - center[1], p[2] - center[2]) - radius
        d = ball if d is None else smooth_min(d, ball, k)
    return d


def ellipsoid(p, center, size):
    q = [(p[i] - center[i]) / size[i] for i in range(3)]
    k0 = length(*q)
    k1 = length(*[q[i] / size[i] for i in range(3)])
    return k0 * (k0 - 1) / np.maximum(k1, 1e-6)


def rotate(points, axis, angle):
    points = np.asarray(points, float)
    c, s = np.cos(angle), np.sin(angle)
    a, b = [(1, 2), (2, 0), (0, 1)][axis]
    result = points.copy()
    result[..., a] = points[..., a] * c - points[..., b] * s
    result[..., b] = points[..., a] * s + points[..., b] * c
    return result


class Model:
    def __init__(self):
        self.parts = []

    def add(self, points, normals, faces, color, tint, material, uv=None, extra=0):
        points, normals, faces = np.asarray(points, float), np.asarray(normals, float), np.array(faces, int)
        # The corners of every triangle run counterclockwise when seen from the side the normals point to
        a, b, c = (points[faces[:, i]] for i in range(3))
        flip = (np.cross(b - a, c - a) * normals[faces].sum(1)).sum(1) < 0
        faces[flip] = faces[flip][:, ::-1]
        faces = faces[np.linalg.norm(np.cross(b - a, c - a), axis=1) > 1e-12]
        count = len(points)
        color = np.broadcast_to(np.asarray(color, float), (count, 3))
        tint = np.broadcast_to(np.asarray(tint, float), (count,))
        uv = np.zeros((count, 2)) if uv is None else uv
        extra = np.broadcast_to(np.asarray(extra, float), (count,))
        self.parts.append((points, normals, faces, color, tint, material, uv, extra))
        return self

    def mirrored(self):
        """The same for the other side of the body."""
        result = Model()
        for points, normals, faces, color, tint, material, uv, extra in self.parts:
            result.add(points * (-1, 1, 1), normals * (-1, 1, 1), faces, color, tint, material, uv, extra)
        return result

    def arrays(self):
        offset = 0
        columns = [[] for _ in range(8)]
        for points, normals, faces, color, tint, material, uv, extra in self.parts:
            normals = normals / np.maximum(np.linalg.norm(normals, axis=1, keepdims=True), 1e-9)
            for column, values in zip(columns, (points, normals, faces + offset, color, tint, np.full(len(points), material), uv, extra)):
                column.append(values)
            offset += len(points)
        return [np.concatenate(column) for column in columns]

    def write(self, path):
        points, normals, faces, color, tint, material, uv, extra = self.arrays()
        if len(points) > 65535:
            raise ValueError(f'{path}: too many vertices')
        kind = material[faces[:, 0]]
        fur = kind == FUR
        glass = np.isin(kind, (BUBBLE, AURA, RING))
        groups = [faces[~fur & ~glass], faces[fur], faces[glass]]
        scale, uv_scale = np.abs(points).max() / 32767, max(np.abs(uv).max(), 1e-6) / 32767
        rgba = np.concatenate([color, tint[:, None]], 1)
        blocks = [(points / scale).round().astype('>i2'), np.clip(rgba * 255, 0, 255).round().astype('u1'), (uv / uv_scale).round().astype('>i2'),
                  material.astype('i1'), np.clip(extra * 1000, -32000, 32000).round().astype('>i2'), np.clip(normals * 127, -127, 127).round().astype('i1')]
        header = struct.pack('>iiiiff', len(points), *(group.size for group in groups), scale, uv_scale)
        pathlib.Path(path).write_bytes(header + b''.join(block.tobytes() for block in blocks) + np.concatenate(groups).astype('>u2').tobytes())
        return len(points), len(faces)


def sculpt(field, low, high, resolution, triangles):
    """Triangles of a distance field, with smooth normals taken from the field itself."""
    low, high = np.asarray(low, float), np.asarray(high, float)
    step = (high - low).max() / resolution
    axes = [np.arange(low[i], high[i] + step, step) for i in range(3)]
    grid = np.meshgrid(*axes, indexing='ij')
    points, faces, _, _ = marching_cubes(field(grid).astype(np.float32), 0, spacing=(step,) * 3)
    points += low
    if len(faces) > triangles:
        points, faces = fast_simplification.simplify(points.astype(np.float32), faces.astype(np.int32), target_count=triangles)
    points = points.astype(float)

    def gradient(at, e):
        result = np.zeros_like(at)
        for axis in range(3):
            shift = np.zeros(3)
            shift[axis] = e
            result[:, axis] = field(list((at + shift).T)) - field(list((at - shift).T))
        return result / (2 * e)

    # Back onto the exact surface after simplifying
    for _ in range(3):
        g = gradient(points, step * 0.5)
        points -= g * (field(list(points.T)) / np.maximum((g * g).sum(1), 1e-4))[:, None]
    normals = gradient(points, step * 0.6)
    # Same winding everywhere: outwards
    a, b, c = (points[faces[:, i]] for i in range(3))
    flat = np.cross(b - a, c - a)
    flip = (flat * (normals[faces[:, 0]] + normals[faces[:, 1]] + normals[faces[:, 2]])).sum(1) < 0
    faces[flip] = faces[flip][:, ::-1]
    return points, normals, faces


def grid_faces(rows, columns):
    """Triangles of a sheet with rows * columns points."""
    i, j = np.meshgrid(np.arange(rows - 1), np.arange(columns - 1), indexing='ij')
    a = (i * columns + j).ravel()
    return np.concatenate([np.stack([a, a + 1, a + columns + 1], 1), np.stack([a, a + columns + 1, a + columns], 1)])


def sheet_normals(points, rows, columns):
    p = points.reshape(rows, columns, 3)
    return np.cross(np.gradient(p, axis=1), np.gradient(p, axis=0)).reshape(-1, 3)


def ball(center, size, columns=24, rows=14):
    """An ellipsoid with even triangles."""
    theta = np.linspace(0, np.pi, rows)[:, None]
    phi = np.linspace(0, TAU, columns)[None, :]
    unit = np.stack(np.broadcast_arrays(np.sin(theta) * np.cos(phi), np.cos(theta), np.sin(theta) * np.sin(phi)), -1).reshape(-1, 3)
    size = np.broadcast_to(np.asarray(size, float), 3)
    uv = np.stack(np.broadcast_arrays(phi / TAU, theta / np.pi), -1).reshape(-1, 2)
    return unit * size + np.asarray(center), unit / size, grid_faces(rows, columns), uv


def faceted(corners, faces, bevel=0.0, center_points=True):
    """Flat faces with hard edges; every face gets its own corners. Faces are lists of corner numbers.

    With center_points the texture position tells how close a pixel is to an edge, which cut stones need.
    """
    corners = np.asarray(corners, float)
    middle = corners.mean(0)
    points, normals, triangles, uv = [], [], [], []
    for face in faces:
        polygon = corners[list(face)]
        normal = np.cross(polygon[1] - polygon[0], polygon[2] - polygon[0])
        if normal @ (polygon.mean(0) - middle) < 0:
            polygon = polygon[::-1]
            normal = -normal
        normal /= np.linalg.norm(normal)
        start = len(points)
        if center_points:
            points.append(polygon.mean(0))
            normals.append(normal)
            uv.append((0, 0))
        for corner in polygon:
            points.append(corner)
            # Slightly rounded towards the edges: catches the light like a polished stone.
            outward = corner - middle
            normals.append(normal + bevel * outward / np.linalg.norm(outward))
            uv.append((1, 0))
        n = len(polygon)
        if center_points:
            triangles += [(start, start + 1 + i, start + 1 + (i + 1) % n) for i in range(n)]
        else:
            triangles += [(start, start + i, start + i + 1) for i in range(1, n - 1)]
    return np.array(points), np.array(normals), np.array(triangles), np.array(uv, float)


def tube(centers, radii, sides=12):
    """A bent cone along a line of points."""
    centers = np.asarray(centers, float)
    radii = np.asarray(radii, float)
    tangent = np.gradient(centers, axis=0)
    tangent /= np.linalg.norm(tangent, axis=1, keepdims=True)
    side = np.cross(tangent[0], (0.0, 0.0, 1.0) if abs(tangent[0][2]) < 0.9 else (1.0, 0.0, 0.0))
    points, normals = [], []
    angles = np.linspace(0, TAU, sides + 1)
    slope = np.gradient(radii) / np.maximum(np.linalg.norm(np.gradient(centers, axis=0), axis=1), 1e-9)
    for i, center in enumerate(centers):
        side = side - tangent[i] * (side @ tangent[i])
        side /= np.linalg.norm(side)
        up = np.cross(tangent[i], side)
        around = np.cos(angles)[:, None] * side + np.sin(angles)[:, None] * up
        points.append(center + around * radii[i])
        normals.append(around - tangent[i] * slope[i])
    along = np.repeat(np.linspace(0, 1, len(centers)), sides + 1)
    uv = np.stack([along, np.tile(angles / TAU, len(centers))], 1)
    return np.concatenate(points), np.concatenate(normals), grid_faces(len(centers), sides + 1), uv


# ---------------------------------------------------------------- particles

def pillow(outline, rings, height, roundness, center):
    """An outline blown up like a balloon; outline is a closed line of points around the center."""
    outline = np.asarray(outline, float)
    columns = len(outline)
    # Dense near the rim, where the surface turns around
    t = np.sin(np.linspace(0, np.pi / 2, rings))[:, None]
    flat = np.asarray(center) + t[..., None] * (outline[None] - np.asarray(center))
    lift = height(t, flat) * (1 - t ** roundness) ** (1 / roundness)
    model = []
    for side in (1, -1):
        points = np.concatenate([flat, side * np.broadcast_to(lift, flat.shape[:2])[..., None]], -1)
        dt = np.gradient(points, axis=0)
        da = (np.roll(points[:, :-1], -1, 1) - np.roll(points[:, :-1], 1, 1))
        da = np.concatenate([da, da[:, :1]], 1)
        normals = np.cross(dt, da)
        normals *= np.sign((normals[..., 2] * side).sum())
        normals[0] = (0, 0, side)
        # At the rim both halves meet with the same normal
        rim = normals[-1]
        rim[:, 2] = 0
        model.append((points.reshape(-1, 3), normals.reshape(-1, 3), grid_faces(rings, columns)))
    return model


def heart(columns=73, rings=12):
    a = np.linspace(0, TAU, columns)
    x = 16 * np.sin(a) ** 3
    y = 13 * np.cos(a) - 5 * np.cos(2 * a) - 2 * np.cos(3 * a) - np.cos(4 * a)
    outline = np.stack([x, y + 1.2], 1) / 15.6
    # A softer valley and tip than the pure curve
    kernel = np.array([1, 3, 4, 3, 1]) / 12
    for _ in range(2 if columns > 40 else 1):
        closed = np.concatenate([outline[-3:-1], outline, outline[1:3]])
        outline = np.stack([np.convolve(closed[:, i], kernel, 'valid') for i in range(2)], 1)
    model = Model()
    swell = lambda t, flat: 0.58 - 0.16 * np.exp(-(flat[..., 0] / 0.16) ** 2) * smoothstep(0.0, 0.65, flat[..., 1])
    for points, normals, faces in pillow(outline, rings, swell, 2.1, (0, 0.02)):
        model.add(points, normals, faces, (1, 1, 1), 1, CANDY)
    return model


def star(steps=12, rings=12):
    corners = np.array([((1.04 if i % 2 == 0 else 0.50) * np.sin(i * TAU / 10), (1.04 if i % 2 == 0 else 0.50) * np.cos(i * TAU / 10)) for i in range(10)])
    # Straight edges with round tips and dents
    line = np.concatenate([np.linspace(corners[i], corners[(i + 1) % 10], steps, endpoint=False) for i in range(10)])
    for _ in range(5 if steps > 6 else 1):
        line = (np.roll(line, 1, 0) + 2 * line + np.roll(line, -1, 0)) / 4
    outline = np.concatenate([line, line[:1]])
    a = np.arctan2(outline[:, 0], outline[:, 1])
    saw = np.abs(np.mod(a / (TAU / 5) + 0.5, 1) - 0.5) * 2
    model = Model()
    ridge = (1 - saw) ** 2
    height = lambda t, flat: 0.33 + 0.07 * ridge[None, :] * np.sin(np.pi * t) ** 1.5
    for points, normals, faces in pillow(outline, rings, height, 1.75, (0, 0)):
        model.add(points, normals, faces, (1, 1, 1), 1, CANDY)
    return model


def gem_shape(sides, radius, top, waist_top, waist_bottom, bottom, twist, cap):
    """Corners and faces of a long cut stone with a small flat top."""
    rng = np.random.default_rng(7)
    a = np.arange(sides) / sides * TAU + twist
    wobble = 1 + rng.uniform(-0.10, 0.10, sides)
    ring = lambda y, r, shift: np.stack([np.cos(a + shift) * r * wobble, np.full(sides, y), np.sin(a + shift) * r * wobble], 1)
    corners = np.concatenate([ring(top, radius * cap, 0), ring(waist_top, radius, 0), ring(waist_bottom, radius * 0.94, 0), [(0.03, bottom, -0.02)]])
    faces = [tuple(range(sides))]
    for i in range(sides):
        j = (i + 1) % sides
        faces.append((i, j, sides + j, sides + i))
        faces.append((sides + i, sides + j, 2 * sides + j, 2 * sides + i))
        faces.append((2 * sides + i, 2 * sides + j, 3 * sides))
    return corners, faces


def crystal():
    corners, faces = gem_shape(6, 0.46, 1.0, 0.44, -0.22, -1.0, 0.2, 0.30)
    points, normals, triangles, uv = faceted(corners, faces, 0.16)
    return Model().add(points, normals, triangles, (1, 1, 1), 1, GEM, uv)


def ice_bar(a, b, width, height, taper):
    """A bar with a ridge on both sides and pointed ends, like a real ice needle."""
    a, b = np.append(np.asarray(a, float), 0), np.append(np.asarray(b, float), 0)
    along = (b - a) / np.linalg.norm(b - a)
    side = np.array((-along[1], along[0], 0))
    up = np.array((0, 0, 1.0))
    near, far = a + along * width * 0.9, b - along * width * 1.3
    corners = [a, near + side * width, near + up * height, near - side * width, near - up * height,
               far + side * width * taper, far + up * height * taper, far - side * width * taper, far - up * height * taper, b]
    faces = []
    for i in range(4):
        j = (i + 1) % 4
        faces += [(0, 1 + i, 1 + j), (1 + i, 1 + j, 5 + j, 5 + i), (5 + i, 5 + j, 9)]
    return faceted(corners, faces, 0.10, False)


def snowflake(simple=False):
    model = Model()
    bars = [((0, 0), (0.80, 0), 0.062, 0.062, 0.8), ((0.30, 0), (0.47, 0.21), 0.046, 0.045, 0.75), ((0.50, 0), (0.72, 0.29), 0.048, 0.046, 0.7),
            ((0.68, 0), (0.83, 0.18), 0.040, 0.038, 0.7)]
    if simple:
        bars = [((0, 0), (1.0, 0), 0.075, 0.07, 0.6), ((0.38, 0), (0.62, 0.29), 0.058, 0.05, 0.7)]
    for arm in range(6):
        for start, end, width, height, taper in bars:
            for mirror in ((1, -1) if start != (0, 0) else (1,)):
                points, normals, faces, uv = ice_bar((start[0], start[1] * mirror), (end[0], end[1] * mirror), width, height, taper)
                model.add(rotate(points, 2, arm * TAU / 6), rotate(normals, 2, arm * TAU / 6), faces, (1, 1, 1), 1, ICE, uv)
        if simple:
            continue
        # A cut diamond at the tip
        tip = np.array([(0.74, 0, 0), (0.86, 0.085, 0), (0.86, 0, 0.07), (0.86, -0.085, 0), (0.86, 0, -0.07), (1.02, 0, 0)])
        faces = [(0, 1 + i, 1 + (i + 1) % 4) for i in range(4)] + [(5, 1 + i, 1 + (i + 1) % 4) for i in range(4)]
        points, normals, triangles, uv = faceted(tip, faces, 0.10, False)
        model.add(rotate(points, 2, arm * TAU / 6), rotate(normals, 2, arm * TAU / 6), triangles, (1, 1, 1), 1, ICE, uv)
    # Six-sided plate in the middle
    a = np.arange(6) * TAU / 6 + TAU / 12
    rim = np.stack([np.cos(a) * 0.25, np.sin(a) * 0.25, a * 0], 1)
    top = np.stack([np.cos(a) * 0.14, np.sin(a) * 0.14, a * 0 + 0.085], 1)
    corners = np.concatenate([rim, top, top * (1, 1, -1)])
    faces = [tuple(range(6, 12)), tuple(range(12, 18))]
    for i in range(6):
        j = (i + 1) % 6
        faces += [(i, j, 6 + j, 6 + i), (i, j, 12 + j, 12 + i)]
    points, normals, triangles, uv = faceted(corners, faces, 0.10, False)
    return model.add(points, normals, triangles, (1, 1, 1), 1, ICE, uv)


def petal(rows=24, columns=17):
    t = np.sin(np.linspace(0, np.pi / 2, rows))[:, None]
    s = np.linspace(-1, 1, columns)[None, :]
    # Narrow at the stem, wide and round at the end, with the small notch of a cherry blossom
    width = 0.80 * np.sqrt(np.clip(1 - (2 * np.clip(t, 0, 1) ** 1.25 - 1) ** 2, 0, 1)) ** 0.9 * (0.55 + 0.45 * smoothstep(0, 0.55, t)) + 0.035
    notch = 0.24 * np.exp(-np.abs(s / 0.20) ** 1.4) * smoothstep(0.62, 1, t)
    x = s * width
    y = (t * 2 - 1) * 0.95 - notch
    z = 0.30 * s ** 2 * np.sin(np.pi * t ** 0.8) + 0.42 * (t - 0.45) ** 2 - 0.12 * np.sin(np.pi * t) + 0.035 * np.sin(s * 7 + 1) * t ** 2
    points = np.stack(np.broadcast_arrays(x, y, z), -1).reshape(-1, 3)
    uv = np.stack(np.broadcast_arrays(t, s), -1).reshape(-1, 2)
    return Model().add(points, sheet_normals(points, rows, columns), grid_faces(rows, columns), (1, 1, 1), 1, PETAL, uv)


def bubble(columns=33, rows=19):
    points, normals, faces, uv = ball((0, 0, 0), 1, columns, rows)
    return Model().add(points, normals, faces, (1, 1, 1), 1, BUBBLE, uv)


def cube(triangles=500):
    def field(p):
        q = [np.abs(part) - 0.52 for part in p]
        outside = length(*[np.maximum(part, 0) for part in q])
        return outside + np.minimum(np.maximum(np.maximum(q[0], q[1]), q[2]), 0) - 0.16
    points, normals, faces = sculpt(field, (-0.8,) * 3, (0.8,) * 3, 30, triangles)
    return Model().add(points, normals, faces, (1, 1, 1), 1, CANDY)


# ---------------------------------------------------------------- companions

def ghost(triangles=3600):
    """A round friend with a swinging tail. Faces z."""
    spine = [(0, 0.34, 0), (0, 0.16, 0), (0, -0.04, -0.01), (0.01, -0.24, -0.04), (0.04, -0.42, -0.09), (0.10, -0.58, -0.15), (0.18, -0.70, -0.20),
             (0.27, -0.78, -0.23), (0.36, -0.82, -0.24)]
    radii = [0.56, 0.55, 0.50, 0.42, 0.33, 0.24, 0.165, 0.105, 0.06]

    def field(p):
        d = round_cone_chain(p, spine, radii, 0.10)
        for side in (-1, 1):
            arm = round_cone_chain((p[0] * side, p[1], p[2]), [(0.46, 0.00, 0.10), (0.60, -0.05, 0.19), (0.70, 0.02, 0.27)], [0.14, 0.120, 0.098], 0.05, 9)
            d = smooth_min(d, arm, 0.10)
        return d * 0.9
    points, normals, faces = sculpt(field, (-0.95, -1.0, -0.8), (0.95, 1.0, 0.8), 92, triangles)
    model = Model().add(points, normals, faces, (1, 1, 1), 1, GHOST)
    face(model, 0.205, 0.33, 0.485, (0.088, 0.128, 0.060), 0.045)
    mouth, mouth_normals, mouth_faces, uv = ball((0, 0.145, 0.545), (0.056, 0.068, 0.040), 16, 10)
    return model.add(mouth, mouth_normals, mouth_faces, (0.20, 0.07, 0.16), 0, MOUTH, uv)


def face(model, apart, height, depth, size, shine):
    """Two big wet eyes with points of light."""
    for side in (-1, 1):
        center = np.array((side * apart, height, depth))
        points, normals, faces, uv = ball(center, size, 20, 13)
        model.add(points, normals, faces, (0.050, 0.035, 0.095), 0, EYE, uv)
        for dx, dy, scale in ((-0.35, 0.42, 1.0), (0.32, -0.40, 0.50)):
            spot = center + np.array((dx * size[0], dy * size[1], size[2] * 0.86))
            points, normals, faces, uv = ball(spot, (shine * scale * 0.72, shine * scale * 0.72, shine * scale * 0.35), 10, 7)
            model.add(points, normals, faces, (1, 1, 1), 0, SHINE, uv)


def flame():
    def field(p):
        x, y, z = p
        main = round_cone_chain(p, [(0, -0.42, 0), (0, -0.20, 0), (0.03, 0.04, 0), (0.06, 0.28, 0.01), (0.03, 0.50, 0.02), (-0.05, 0.70, 0.02), (-0.09, 0.86, 0.01)],
                                [0.46, 0.44, 0.35, 0.25, 0.165, 0.10, 0.045], 0.07, 20)
        left = round_cone_chain(p, [(-0.24, -0.22, 0.05), (-0.37, 0.00, 0.06), (-0.42, 0.20, 0.06), (-0.38, 0.38, 0.05)], [0.25, 0.165, 0.10, 0.045], 0.05, 12)
        right = round_cone_chain(p, [(0.24, -0.26, -0.04), (0.38, -0.08, -0.05), (0.45, 0.08, -0.05), (0.43, 0.24, -0.04)], [0.25, 0.16, 0.10, 0.045], 0.05, 12)
        back = round_cone_chain(p, [(0.02, -0.15, -0.24), (0.00, 0.10, -0.32), (-0.05, 0.30, -0.33), (-0.06, 0.46, -0.30)], [0.24, 0.15, 0.09, 0.045], 0.05, 12)
        return smooth_min(smooth_min(main, left, 0.07), smooth_min(right, back, 0.07), 0.07) * 0.85
    points, normals, faces = sculpt(field, (-0.75, -0.95, -0.7), (0.75, 1.0, 0.7), 100, 3400)
    model = Model().add(points, normals, faces, (1, 1, 1), 1, FLAME)
    face(model, 0.165, -0.36, 0.425, (0.066, 0.094, 0.045), 0.036)
    mouth, mouth_normals, mouth_faces, uv = ball((0, -0.475, 0.452), (0.058, 0.030, 0.022), 14, 8)
    return model.add(mouth, mouth_normals, mouth_faces, (0.42, 0.10, 0.10), 0, MOUTH, uv)


def fire():
    """Flames without a face: one tall tongue and five smaller ones around it."""
    tongues = [([(0, -0.45, 0), (0.02, -0.18, 0.02), (0.07, 0.12, 0.03), (0.04, 0.44, 0.02), (-0.06, 0.74, 0), (-0.13, 1.02, -0.02)], [0.36, 0.33, 0.25, 0.170, 0.095, 0.042])]
    for i, (high, lean) in enumerate(((0.62, 0.20), (0.40, 0.30), (0.70, 0.16), (0.34, 0.32), (0.54, 0.24))):
        a = i * TAU / 5 + 0.5
        c, d = np.cos(a), np.sin(a)
        tongues.append(([(c * 0.20, -0.48, d * 0.20), (c * 0.36, -0.24, d * 0.36), (c * (0.38 + lean * 0.5), high * 0.35 - 0.1, d * (0.38 + lean * 0.5)),
                         (c * (0.32 + lean * 0.4) - d * 0.08, high * 0.8, d * (0.32 + lean * 0.4) + c * 0.08)], [0.22, 0.180, 0.110, 0.042]))

    def field(p):
        result = None
        for path, radii in tongues:
            part = round_cone_chain(p, path, radii, 0.05, 16)
            result = part if result is None else smooth_min(result, part, 0.055)
        return result * 0.85
    points, normals, faces = sculpt(field, (-0.9, -0.95, -0.9), (0.9, 1.2, 0.9), 130, 6000)
    return Model().add(points, normals, faces, (1, 1, 1), 1, FLAME)


def planet():
    points, normals, faces, uv = ball((0, 0, 0), 0.56, 57, 33)
    return Model().add(points, normals, faces, (1, 1, 1), 1, PLANET, uv)


def planet_ring():
    a = np.linspace(0, TAU, 97)
    r = np.linspace(0, 1, 5)
    radius = 0.72 + 0.46 * r[None, :]
    points = np.stack(np.broadcast_arrays(np.cos(a)[:, None] * radius, 0.0, np.sin(a)[:, None] * radius), -1).reshape(-1, 3)
    uv = np.stack(np.broadcast_arrays(r[None, :], a[:, None] / TAU), -1).reshape(-1, 2)
    return Model().add(points, np.broadcast_to((0.0, 1.0, 0.0), points.shape), grid_faces(97, 5), (1, 1, 1), 1, RING, uv)


# ---------------------------------------------------------------- wings. Root at (0,0,0), x outwards, y up, z backwards (the side others see)

def feather(model, base, direction, length_, width, bend, droop, layer, color, tint, number):
    """One curved feather. bend curves it inside the wing, droop away from it."""
    rows, columns = 11, 5
    t = np.linspace(0, 1, rows)[:, None]
    s = np.linspace(-1, 1, columns)[None, :]
    turn = direction + bend * t
    step = length_ / (rows - 1)
    path_x = np.concatenate([[[0]], np.cumsum(np.cos(turn[1:]) * step, 0)])
    path_y = np.concatenate([[[0]], np.cumsum(np.sin(turn[1:]) * step, 0)])
    shape = (0.30 + 0.70 * smoothstep(0, 0.30, t)) * np.clip(1 - np.clip((t - 0.72) / 0.28, 0, 1) ** 2.4, 0, 1) ** 0.5
    half = width * shape
    # One side of a flight feather is wider than the other
    across = s * half * np.where(s > 0, 1.12, 0.88)
    x = base[0] + path_x - np.sin(turn) * across
    y = base[1] + path_y + np.cos(turn) * across
    z = base[2] + layer + droop * t ** 2 + 0.30 * half * (1 - s ** 2) + 0.05 * s * width
    points = np.stack(np.broadcast_arrays(x, y, z), -1).reshape(-1, 3)
    uv = np.stack(np.broadcast_arrays(t, s), -1).reshape(-1, 2)
    normals = sheet_normals(points, rows, columns)
    normals[normals[:, 2] < 0] *= -1
    reach = np.clip(np.hypot(points[:, 0], points[:, 1]) / 1.6, 0, 1)
    model.add(points, normals, grid_faces(rows, columns), color, tint, FEATHER, uv, reach)


def arm_line(t):
    """Front edge of the wing: shoulder, wrist, tip."""
    x = 0.02 + 0.92 * t ** 0.92
    y = 0.66 * np.sin(np.clip(t / 0.66, 0, 1) * np.pi * 0.5) ** 1.15 - 0.10 * np.clip((t - 0.60) / 0.40, 0, 1) ** 1.5
    return np.array((x, y, -0.06 * np.sin(t * np.pi)))


def feather_wing():
    model = Model()
    rng = np.random.default_rng(3)
    number = 0
    # Long flight feathers, then shorter and shorter rows on top of them
    rows = [(20, 0.98, 1.36, 0.100, 0.000, 0.96), (18, 0.66, 0.84, 0.095, 0.030, 0.98), (17, 0.43, 0.52, 0.084, 0.056, 0.99), (16, 0.27, 0.31, 0.070, 0.080, 1.00),
            (14, 0.17, 0.18, 0.056, 0.100, 1.00)]
    for count, inner, outer, width, layer, tone in rows:
        for i in range(count):
            t = (i + 0.5) / count
            base = arm_line(0.04 + 0.96 * t)
            # From straight down at the body to outwards at the tip
            direction = np.radians(-98 + 100 * t ** 1.45) + rng.uniform(-0.02, 0.02)
            reach = (inner + (outer - inner) * smoothstep(0.15, 0.95, t)) * (0.62 + 0.38 * smoothstep(0.0, 0.35, t)) * rng.uniform(0.97, 1.03)
            tint = 0.20 + 0.60 * smoothstep(0.4, 1.0, reach / 1.3)
            feather(model, base, direction, reach, width, -0.16 - 0.24 * t, 0.10, layer + 0.0025 * i, np.array((1, 1, 1.0)) * tone, tint, number)
            number += 1
    # The arm itself: a soft ridge that hides the quills
    line = np.array([arm_line(t) for t in np.linspace(0, 1.0, 24)]) + (0, 0.005, 0.085)
    thick = 0.070 * np.sin(np.linspace(0.45, np.pi * 0.98, 24)) ** 0.7 + 0.006
    points, normals, faces, uv = tube(line, thick, 10)
    return model.add(points, normals, faces, (1.0, 1.0, 1.0), 0.15, HAIR, uv, 0)


def dragon_wing():
    model = Model()
    bones = (0.17, 0.13, 0.17)
    wrist = np.array((0.52, 0.56, 0.02))
    elbow = np.array((0.30, 0.10, 0.06))

    arm = bend([(0, 0, 0), elbow * 0.6 + (0, -0.02, 0), elbow + (0.03, 0.02, 0), (0.44, 0.36, 0.05), wrist], 22)
    tips = [(1.62, 0.62, 0.20), (1.50, -0.06, 0.26), (1.14, -0.58, 0.28), (0.66, -0.80, 0.22)]
    middles = [(1.10, 0.82, 0.03), (1.10, 0.40, 0.10), (0.88, 0.00, 0.14), (0.62, -0.18, 0.13)]
    fingers = [bend([wrist, np.array(m), np.array(t)], 20) for m, t in zip(middles, tips)]
    body = bend([(0, 0, 0), (0.10, -0.28, 0.06), (0.16, -0.62, 0.12)], 20)
    # Skin between the bones, hanging in a curve, with a scalloped edge
    edges = fingers + [body]
    for k in range(len(edges) - 1):
        a, b = edges[k], edges[k + 1]
        rows, columns = 20, 11
        s = np.linspace(0, 1, columns)[None, :, None]
        t = np.linspace(0, 1, rows)[:, None, None]
        skin = a[:, None] * (1 - s) + b[:, None] * s
        hang = np.sin(np.pi * s)
        center = (wrist if k < len(edges) - 2 else wrist * 0.6)[None, None]
        skin = skin + (center - skin) * hang * 0.30 * t ** 3
        skin = skin + np.array((0, 0, 0.085)) * hang * np.sin(np.pi * np.clip(t * 0.8 + 0.1, 0, 1))
        points = skin.reshape(-1, 3)
        normals = sheet_normals(points, rows, columns)
        normals[normals[:, 2] < 0] *= -1
        uv = np.stack(np.broadcast_arrays(t[..., 0], s[..., 0] + k), -1).reshape(-1, 2)
        model.add(points, normals, grid_faces(rows, columns), (0.56, 0.52, 0.60), 1, MEMBRANE, uv, 0)
    bone = (0.20, 0.17, 0.24)
    points, normals, faces, uv = tube(arm, np.linspace(0.062, 0.050, 22) + 0.012 * np.cos(np.linspace(0, TAU, 22)), 12)
    model.add(points, normals, faces, bone, 0.35, CANDY, uv, 0)
    for finger in fingers:
        t = np.linspace(0, 1, 20)
        points, normals, faces, uv = tube(finger, 0.034 * (1 - t) ** 0.8 + 0.006 + 0.008 * np.exp(-((t - 0.5) / 0.06) ** 2), 10)
        model.add(points, normals, faces, bone, 0.35, CANDY, uv, 0)
    for center, radius in ((wrist, 0.062), (elbow + (0.03, 0.02, 0), 0.064)):
        points, normals, faces, uv = ball(center, radius, 16, 10)
        model.add(points, normals, faces, bone, 0.35, CANDY, uv, 0)
    claw = bend([wrist, wrist + (0.02, 0.11, -0.03), wrist + (0.10, 0.20, -0.05)], 12)
    points, normals, faces, uv = tube(claw, 0.040 * (1 - np.linspace(0, 1, 12)) ** 0.8 + 0.002, 10)
    return model.add(points, normals, faces, (0.90, 0.86, 0.78), 0, HORN, uv, 0)


# ---------------------------------------------------------------- hats. y = 0 is the top of the head, 1 unit = half the width of the head

GOLD = (1.0, 0.76, 0.32)


def bend(points, count):
    """A smooth line through the points."""
    points = np.asarray(points, float)
    t = np.linspace(0, 1, len(points))
    fine = np.linspace(0, 1, count)
    return np.stack([PchipInterpolator(t, points[:, i])(fine) for i in range(points.shape[1])], 1)


def lathe(profile, columns=97, wave=None):
    """Turns a line of (radius, height) around the middle, like a vase. wave changes the radius along the angle."""
    profile = np.asarray(profile, float)
    a = np.linspace(0, TAU, columns)[None, :]
    radius = np.broadcast_to(profile[:, :1], (len(profile), columns)).copy()
    height = np.broadcast_to(profile[:, 1:], radius.shape).copy()
    if wave is not None:
        radius, height = wave(radius, height, a)
    points = np.stack(np.broadcast_arrays(np.cos(a) * radius, height, np.sin(a) * radius), -1).reshape(-1, 3)
    grid = points.reshape(len(profile), columns, 3)
    along = np.gradient(grid, axis=0)
    around = np.concatenate([grid[:, 1:2] - grid[:, -2:-1], grid[:, 2:] - grid[:, :-2], grid[:, 1:2] - grid[:, -2:-1]], 1)
    normals = np.cross(around, along)
    weak = np.linalg.norm(normals, axis=-1) < 1e-9
    normals[weak] = (0, 1, 0)
    uv = np.stack(np.broadcast_arrays(np.linspace(0, 1, len(profile))[:, None], a / TAU), -1).reshape(-1, 2)
    return points, normals.reshape(-1, 3), grid_faces(len(profile), columns), uv


def outwards(points, normals, y=0.0, x=0.0, z=0.0):
    """Turns all normals away from the middle axis, or up if there is none."""
    away = points - np.array((x, y, z))
    flip = (normals * away).sum(1) < 0
    normals = normals.copy()
    normals[flip] *= -1
    return normals


def torus(radius, thick, y, columns=97, sides=13, flatten=1.0):
    a = np.linspace(0, TAU, columns)
    b = np.linspace(0, TAU, sides)
    around = np.stack([np.cos(a), a * 0, np.sin(a)], 1)
    n = np.cos(b)[None, :, None] * around[:, None] + np.sin(b)[None, :, None] * np.array((0, 1.0, 0))
    offset = np.cos(b)[None, :, None] * around[:, None] * thick + np.sin(b)[None, :, None] * np.array((0, thick * flatten, 0))
    uv = np.stack(np.broadcast_arrays(b[None, :] / TAU, a[:, None] / TAU), -1).reshape(-1, 2)
    return (around[:, None] * radius + np.array((0, y, 0)) + offset).reshape(-1, 3), n.reshape(-1, 3), grid_faces(columns, sides), uv


def beads(model, count, radius, y, size, color, tint, material, shift=0.0, columns=10, rows=7):
    for i in range(count):
        a = (i + shift) * TAU / count
        points, normals, faces, uv = ball((np.cos(a) * radius, y, np.sin(a) * radius), size, columns, rows)
        model.add(points, normals, faces, color, tint, material, uv)


def around(points, angle, radius, y):
    """Puts something that was built facing +z onto the outside of a cylinder."""
    turned = rotate(points, 1, np.pi / 2 - angle)
    return turned + np.array((np.cos(angle) * radius, y, np.sin(angle) * radius))


def jewel(model, angle, radius, y, size, color, tint, sides=8, tilt=0.0):
    """A cut stone in a gold setting."""
    w, h = size
    t = np.arange(sides) * TAU / sides + TAU / sides / 2
    ring = lambda s, z: [(np.cos(v) * w * s, np.sin(v) * h * s, z) for v in t]
    corners = np.array(ring(0.52, w * 0.62) + ring(0.82, w * 0.46) + ring(1.0, w * 0.10))
    polygons = [tuple(range(sides))]
    for level in range(2):
        for k in range(sides):
            j = (k + 1) % sides
            low, high = level * sides, (level + 1) * sides
            polygons.append((low + k, low + j, high + j, high + k))
    stone, normals, faces, uv = faceted(np.concatenate([corners, [(0, 0, -w)]]), polygons, 0.12)
    lean = lambda v: rotate(v, 0, -tilt)
    turn = lambda v: rotate(lean(v), 1, np.pi / 2 - angle)
    model.add(around(lean(stone), angle, radius, y), turn(normals), faces, color, tint, GEM, uv)
    # Setting: a gold rim with four claws
    a = np.linspace(0, TAU, 33)
    line = np.stack([np.cos(a) * w * 1.07, np.sin(a) * h * 1.07, a * 0 + w * 0.14], 1)
    points, normals, faces, uv = tube(line, np.full(33, w * 0.16), 8)
    model.add(around(lean(points), angle, radius, y), turn(normals), faces, GOLD, 0, METAL, uv)
    for v in (np.pi / 4, 3 * np.pi / 4, 5 * np.pi / 4, 7 * np.pi / 4):
        points, normals, faces, uv = ball((np.cos(v) * w * 0.92, np.sin(v) * h * 0.92, w * 0.34), w * 0.15, 9, 6)
        model.add(around(lean(points), angle, radius, y), turn(normals), faces, GOLD, 0, METAL, uv)


def leaf(line, widths, thick, rows=18, columns=9):
    """A swollen leaf along a line in the xy plane, facing +z."""
    line = bend(np.append(np.asarray(line, float), np.zeros((len(line), 1)), 1) if len(line[0]) == 2 else line, rows)
    half = PchipInterpolator(np.linspace(0, 1, len(widths)), widths)(np.linspace(0, 1, rows))
    tangent = np.gradient(line, axis=0)
    tangent /= np.linalg.norm(tangent, axis=1, keepdims=True)
    side = np.stack([-tangent[:, 1], tangent[:, 0], tangent[:, 2] * 0], 1)
    angles = np.linspace(0, TAU, columns * 2 + 1)
    shape = half[:, None, None] * np.cos(angles)[None, :, None] * side[:, None]
    lift = np.minimum(half, 1)[:, None] * thick * np.sin(angles)[None, :]
    points = line[:, None] + shape
    points[..., 2] += lift
    normals = np.cos(angles)[None, :, None] * side[:, None] * thick + np.sin(angles)[None, :, None] * np.array((0, 0, 1.0))
    uv = np.stack(np.broadcast_arrays(np.linspace(0, 1, rows)[:, None], angles[None] / TAU), -1).reshape(-1, 2)
    return points.reshape(-1, 3), np.broadcast_to(normals, points.shape).reshape(-1, 3), grid_faces(rows, columns * 2 + 1), uv


def crown():
    model = Model()
    # Soft velvet, swollen between the arches
    t = np.linspace(0, np.pi / 2, 20)
    profile = np.stack([np.cos(t) ** 0.72 * 1.00, 0.20 + np.sin(t) ** 1.10 * 0.80], 1)
    profile[-1, 0] = 0

    def puff(r, y, a):
        fold = np.abs(np.sin(a * 2)) ** 0.55
        bulge = np.sin(np.pi * np.clip((y - 0.20) / 0.80, 0, 1))
        return r * (1 + 0.15 * bulge * fold - 0.06 * bulge), y + 0.05 * bulge * fold + 0.012 * np.sin(a * 22 + y * 9) * bulge
    points, normals, faces, uv = lathe(profile, 129, puff)
    model.add(points, outwards(points, normals), faces, (0.62, 0.62, 0.62), 1, VELVET, uv)
    # Band with rolled edges
    roll = lambda y, r, out: [(1.055 + out + r * np.cos(v), y + r * np.sin(v)) for v in np.linspace(-np.pi / 2, np.pi / 2, 9)]
    band = [(1.0, 0.03)] + roll(0.075, 0.045, 0.02) + [(1.065, 0.135), (1.070, 0.20), (1.070, 0.27), (1.066, 0.335)] + roll(0.39, 0.040, 0.02) + [(1.0, 0.435)]
    points, normals, faces, uv = lathe(band, 145)
    uv[:, 0] = points[:, 1]
    model.add(points, outwards(points, normals, 0.22), faces, GOLD, 0, METAL, uv, 1)
    beads(model, 60, 1.115, 0.135, 0.024, (1.0, 0.97, 0.93), 0, PEARL)
    beads(model, 60, 1.115, 0.335, 0.024, (1.0, 0.97, 0.93), 0, PEARL, 0.5)
    for i in range(8):
        big = i % 2 == 0
        jewel(model, i * TAU / 8, 1.075, 0.235, (0.100, 0.078) if big else (0.062, 0.062), (1, 1, 1) if big else (0.62, 0.96, 1.0), 1 if big else 0)
    # Eight ornaments on the band: lilies with a stone, and small ones with a pearl between them
    for i in range(8):
        a = i * TAU / 8
        big = i % 2 == 0
        k = 1.0 if big else 0.66
        parts = [leaf([(0, 0.00), (0, 0.20), (0, 0.44)], [0.050, 0.125, 0.001], 0.50), leaf([(0, 0.05), (-0.10, 0.20), (-0.215, 0.235), (-0.255, 0.150)], [0.035, 0.068, 0.062, 0.028], 0.60),
                 leaf([(0, 0.05), (0.10, 0.20), (0.215, 0.235), (0.255, 0.150)], [0.035, 0.068, 0.062, 0.028], 0.60), leaf([(-0.135, 0.062), (0, 0.052), (0.135, 0.062)], [0.030, 0.045, 0.030], 0.9)]
        for points, normals, faces, uv in parts:
            model.add(around(points * k, a, 1.075, 0.42), rotate(normals, 1, np.pi / 2 - a), faces, GOLD, 0, METAL, uv, 0)
        for x, y in ((-0.245, 0.128), (0.245, 0.128)):
            points, normals, faces, uv = ball((x * k, y * k, 0.0), 0.036 * k, 10, 7)
            model.add(around(points, a, 1.075, 0.42), rotate(normals, 1, np.pi / 2 - a), faces, GOLD, 0, METAL, uv)
        if big:
            jewel(model, a, 1.135, 0.60, (0.050, 0.068), (0.62, 0.96, 1.0), 0)
        points, normals, faces, uv = ball((np.cos(a) * 1.075, 0.42 + 0.455 * k, np.sin(a) * 1.075), 0.040 * (1.15 if big else 0.9), 14, 9)
        model.add(points, normals, faces, (1.0, 0.97, 0.93), 0, PEARL, uv)
    # Four arches with pearls that meet on top
    for i in range(4):
        a = i * TAU / 4 + TAU / 8
        arch = bend([(1.03, 0.42), (1.20, 0.74), (1.02, 1.05), (0.58, 1.16), (0.16, 1.08)], 30)
        line = np.stack([arch[:, 0], arch[:, 1], arch[:, 0] * 0], 1)
        points, normals, faces, uv = tube(line, 0.046 + 0.010 * np.sin(np.linspace(0, np.pi, 30)), 12)
        model.add(rotate(points, 1, -a), rotate(normals, 1, -a), faces, GOLD, 0, METAL, uv)
        for j in range(2, 28, 2):
            radius, height = arch[j]
            tangent = arch[min(j + 1, 29)] - arch[j - 1]
            out = np.array((tangent[1], -tangent[0])) / np.hypot(*tangent)
            center = np.array((radius + out[0] * 0.048, height + out[1] * 0.048, 0))
            points, normals, faces, uv = ball(center, 0.034, 10, 7)
            model.add(rotate(points, 1, -a), rotate(normals, 1, -a), faces, (1.0, 0.97, 0.93), 0, PEARL, uv)
    # Golden ball with a cut stone as the highest point
    points, normals, faces, uv = ball((0, 1.16, 0), 0.125, 24, 15)
    model.add(points, normals, faces, GOLD, 0, METAL, uv, 0)
    points, normals, faces, uv = torus(0.125, 0.018, 1.16, 33, 9)
    model.add(points, normals, faces, GOLD, 0, METAL, uv)
    corners, polygons = gem_shape(6, 0.085, 0.16, 0.06, 0.0, -0.11, 0.2, 0.35)
    points, normals, faces, uv = faceted(corners, polygons, 0.12)
    model.add(points + (0, 1.38, 0), normals, faces, (1, 1, 1), 1, GEM, uv)
    # Ermine around the head
    points, normals, faces, uv = torus(1.085, 0.095, 0.015, 145, 15, 0.95)
    spots = np.zeros(len(points))
    angle = np.arctan2(points[:, 2], points[:, 0])
    for i in range(20):
        a = i * TAU / 20
        y = 0.045 if i % 2 else -0.025
        d = np.hypot(np.mod(angle - a + np.pi, TAU) - np.pi, (points[:, 1] - y) * 0.9)
        spots = np.maximum(spots, smoothstep(0.052, 0.022, d) * (normals[:, 0] * np.cos(a) + normals[:, 2] * np.sin(a) > 0.1))
    color = (1 - spots)[:, None] * np.array((0.97, 0.95, 0.93)) + spots[:, None] * np.array((0.05, 0.04, 0.06))
    return model.add(points, normals, faces, color, 0, FUR, uv, 1)


def horns():
    model = Model()
    line = bend([(0.52, -0.16, 0.06), (0.74, 0.00, 0.06), (1.00, 0.24, 0.00), (1.14, 0.62, -0.10), (1.06, 1.02, -0.16), (0.88, 1.34, -0.10), (0.78, 1.58, 0.02)], 76)
    t = np.linspace(0, 1, 76)
    # Rings that sit close at the root and disappear towards the smooth tip
    ring = np.mod(t ** 0.85 * 15, 1)
    ridges = (0.072 * (1 - ring) ** 1.6 * smoothstep(0.74, 0.45, t)) * smoothstep(0.02, 0.10, t)
    radii = 0.235 * (1 - t) ** 0.74 * (1 + ridges * 1.5) + 0.004
    points, normals, faces, uv = tube(line, radii, 24)
    # Not round but with a soft edge at the back, like a real horn
    model.add(points, normals, faces, (0.17, 0.14, 0.20), 0.15, HORN, uv, np.repeat(ridges / 0.072, 25))
    direction = line[9] - line[7]
    direction /= np.linalg.norm(direction)
    for at, thick, size in ((6, 0.040, 1.18), (10, 0.026, 1.12)):
        points, normals, faces, uv = torus(radii[at] * size, thick, 0, 41, 11)
        side = np.cross((0, 0, 1.0), direction)
        side /= np.linalg.norm(side)
        basis = np.stack([side, direction, np.cross(side, direction)], 0)
        model.add(points @ basis + line[at], normals @ basis, faces, GOLD, 0, METAL, uv)
        if at == 6:
            for i in range(10):
                a = i * TAU / 10
                corner = np.array((np.cos(a), 0, np.sin(a))) * radii[at] * size * 1.13
                points, normals, faces, uv = ball((0, 0, 0), 0.034, 10, 7)
                model.add(points + corner @ basis + line[at], normals, faces, (1, 1, 1), 1, GEM, np.full((len(points), 2), 0.3))
    # Two small horns in front
    small = bend([(0.34, -0.10, 0.62), (0.42, 0.08, 0.72), (0.46, 0.28, 0.74), (0.43, 0.46, 0.68)], 30)
    s = np.linspace(0, 1, 30)
    points, normals, faces, uv = tube(small, 0.100 * (1 - s) ** 0.8 + 0.003, 16)
    model.add(points, normals, faces, (0.17, 0.14, 0.20), 0.15, HORN, uv, 0)
    points, normals, faces, uv = tube(small[3:8:4] * 1.0, np.full(2, 0.108), 16)
    both = Model()
    both.parts = model.parts + model.mirrored().parts
    return both


def cat_ears():
    model = Model()
    rows, columns = 30, 27
    t = np.linspace(0, 1, rows)[:, None]
    s = np.linspace(-1, 1, columns)[None, :]
    rng = np.random.default_rng(5)

    def sheet(shrink, lift):
        """An ear is a leaf, rolled at its edges like a cup."""
        width = (0.50 * (1 - t) ** 0.66 * (1 - 0.18 * t) + 0.012) * shrink
        roll = s * 1.18 * (1 - 0.35 * t)
        x = np.sin(roll) * width / np.sin(1.18) + 0.15 * t ** 2.2
        z = (1 - np.cos(roll)) * width * 1.15 - 0.20 * t ** 1.6 + lift * (1 - t ** 3)
        y = 1.12 * t * (1 - 0.10 * (1 - np.cos(roll))) * (1 - (1 - shrink) * 0.9) + 0.10 * s ** 2 * (1 - t) * 0.3
        points = np.stack(np.broadcast_arrays(x, y, z), -1).reshape(-1, 3)
        normals = sheet_normals(points, rows, columns)
        return points, normals, np.stack(np.broadcast_arrays(t, s), -1).reshape(-1, 2)
    points, normals, uv = sheet(1.0, 0.0)
    normals *= -np.sign(normals[:, 2].sum())
    model.add(points, normals, grid_faces(rows, columns), (1, 1, 1), 1, FUR, uv, 1.0)
    # Plush edge: a soft roll along the whole outline
    outline = points.reshape(rows, columns, 3)
    edge = np.concatenate([outline[:, 0], outline[::-1, -1][1:]])
    edge = bend(edge[::2], 70)
    thick = 0.072 * np.sin(np.linspace(0.35, np.pi - 0.35, 70)) ** 0.25
    points, normals, faces, uv = tube(edge + (0, 0, 0.015), thick, 14)
    model.add(points, normals, faces, (1, 1, 1), 1, FUR, uv, 0.85)
    points, normals, uv = sheet(0.90, 0.035)
    normals *= np.sign(normals[:, 2].sum())
    rim = smoothstep(0.55, 1.0, np.abs(uv[:, 1]))[:, None] * 0.55 + smoothstep(0.5, 1.0, uv[:, 0])[:, None] * 0.45
    color = (1 - rim) * np.array((0.93, 0.40, 0.52)) + rim * np.array((1.0, 0.74, 0.80))
    model.add(points, normals, grid_faces(rows, columns), color, 0, VELVET, uv)
    # Long soft hairs growing out of the ear, in tufts
    for side in (-1, 1):
        for i in range(85):
            along = rng.uniform(0.0, 1.0) ** 1.3
            start = np.array((side * (0.40 - 0.28 * along) + 0.10 * along ** 2, 0.03 + 0.62 * along, 0.16 - 0.16 * along + rng.normal(0, 0.012)))
            reach = rng.uniform(0.24, 0.46) * (1 - 0.45 * along)
            way = np.array((-side * rng.uniform(0.25, 0.80), rng.uniform(0.55, 1.05), rng.uniform(0.10, 0.45)))
            way /= np.linalg.norm(way)
            curve = bend([start, start + way * reach * 0.5 + (-side * 0.02, -0.01, 0.045), start + way * reach + (0, 0.07, 0.01)], 8)
            points, normals, faces, uv = tube(curve, 0.0125 * (1 - np.linspace(0, 1, 8)) ** 0.6 + 0.0008, 5)
            tone = rng.uniform(0.0, 1.0)
            model.add(points, normals * 0.4 + np.array((0, 0.5, 0.8)), faces, (1.0, 0.90 + 0.08 * tone, 0.92 + 0.06 * tone), 0, HAIR, uv)
    # Golden ring through the edge
    points, normals, faces, uv = torus(0.085, 0.017, 0, 33, 9)
    points, normals = rotate(points, 0, np.pi / 2), rotate(normals, 0, np.pi / 2)
    model.add(rotate(points, 1, 0.7) + (0.455, 0.235, 0.20), rotate(normals, 1, 0.7), faces, GOLD, 0, METAL, uv)
    place = Model()
    for points, normals, faces, color, tint, material, uv, extra in model.parts:
        points = rotate(rotate(points, 0, -0.10), 2, -0.26) + (0.62, -0.10, -0.04)
        place.add(points, rotate(rotate(normals, 0, -0.10), 2, -0.26), faces, color, tint, material, uv, extra)
    both = Model()
    both.parts = place.parts + place.mirrored().parts
    return both


def halo():
    """Rings of light with rays and floating stones."""
    model = Model()
    for radius, thick, y in ((0.84, 0.034, 0.0), (0.66, 0.013, 0.015)):
        points, normals, faces, uv = torus(radius, thick, y, 97, 11)
        model.add(points, normals, faces, (1, 1, 1), 1, LIGHT, uv)
    points, normals, faces, uv = torus(0.84, 0.150, 0.0, 97, 17)
    model.add(points, normals, faces, (1, 1, 1), 1, AURA, uv)
    for i in range(12):
        a = i * TAU / 12
        long_ = i % 3 == 0
        start, end, width = 0.93, 1.34 if long_ else 1.12, 0.046 if long_ else 0.032
        points, normals, faces, uv = ice_bar((start, 0), (end, 0), width, width * 0.8, 0.45)
        points, normals = rotate(points, 0, np.pi / 2), rotate(normals, 0, np.pi / 2)
        model.add(rotate(points, 1, a), rotate(normals, 1, a), faces, (1, 1, 1), 1, LIGHT, uv)
        if long_:
            middle = np.array((1.12, 0, 0))
            points, normals, faces, uv = ball(middle, (0.30, 0.10, 0.13), 20, 12)
            model.add(rotate(points, 1, a), rotate(normals, 1, a), faces, (1, 1, 1), 1, AURA, uv)
    # Four arcs further out
    for i in range(4):
        b = np.linspace(-0.52, 0.52, 25) + i * TAU / 4 + TAU / 8
        line = np.stack([np.cos(b) * 1.17, b * 0, np.sin(b) * 1.17], 1)
        points, normals, faces, uv = tube(line, 0.017 * np.cos(np.linspace(-1.45, 1.45, 25)) ** 0.6 + 0.001, 8)
        model.add(points, normals, faces, (1, 1, 1), 1, LIGHT, uv)
    return model


def straw_hat():
    model = Model()
    # Gently curved cone; the rim turns up a little
    t = np.linspace(0, 1, 40)
    radius = 2.08 * t
    height = 0.96 * (1 - t) ** 1.22 + 0.035 * np.cos(t * np.pi) + 0.05 * smoothstep(0.86, 1, t)
    wobble = lambda r, y, a: (r * (1 + 0.006 * np.sin(a * 9)), y + 0.020 * np.sin(a * 5 + 1) * smoothstep(0.9, 2.1, r))
    points, normals, faces, uv = lathe(np.stack([radius, height], 1), 145, wobble)
    normals[normals[:, 1] < 0] *= -1
    straw = (0.93, 0.76, 0.46)
    model.add(points, normals, faces, straw, 0, STRAW, uv)
    # Bamboo hoops sewn onto the outside
    for share, thick in ((0.36, 0.016), (0.62, 0.018), (0.84, 0.020)):
        r = 2.08 * share
        y = np.interp(share, t, height)
        points, normals, faces, uv = torus(r, thick, y + 0.014, 97, 9)
        model.add(points, normals, faces, (0.62, 0.42, 0.20), 0, CANDY, uv)
    for i in range(16):
        a = i * TAU / 16
        line = np.stack([radius[2:], height[2:] + 0.006, radius[2:] * 0], 1)
        points, normals, faces, uv = tube(line, np.full(38, 0.0095), 7)
        model.add(rotate(points, 1, a), rotate(normals, 1, a), faces, (0.72, 0.52, 0.27), 0, CANDY, uv)
    # Thick bound edge
    points, normals, faces, uv = torus(2.08, 0.045, height[-1], 129, 11)
    uv = np.stack([uv[:, 0], uv[:, 1]], 1)
    model.add(points, normals, faces, (0.80, 0.60, 0.32), 0, ROPE, uv)
    # Ribbon in the chosen color
    share = np.linspace(0.400, 0.500, 7)
    ribbon = np.stack([2.08 * share, np.interp(share, t, height) + 0.030 + 0.012 * np.sin(np.linspace(0, np.pi, 7))], 1)
    points, normals, faces, uv = lathe(ribbon, 97)
    normals[normals[:, 1] < 0] *= -1
    model.add(points, normals, faces, (0.95, 0.95, 0.95), 1, VELVET, uv)
    # Cap on the tip with a knob
    cap = [(0.0, 1.055), (0.05, 1.050), (0.12, 1.00), (0.19, 0.925), (0.20, 0.905)]
    points, normals, faces, uv = lathe(bend(cap, 14), 41)
    normals[normals[:, 1] < 0] *= -1
    model.add(points, normals, faces, GOLD, 0, METAL, uv, 0)
    points, normals, faces, uv = ball((0, 1.085, 0), 0.052, 18, 12)
    model.add(points, normals, faces, GOLD, 0, METAL, uv)
    # Cords with beads and tassels on both sides
    for side in (-1, 1):
        cord = bend([(side * 1.02, 0.30, 0.10), (side * 1.10, 0.10, 0.12), (side * 1.13, -0.30, 0.14), (side * 1.12, -0.74, 0.12)], 30)
        points, normals, faces, uv = tube(cord, np.full(30, 0.021), 8)
        model.add(points, normals, faces, (0.95, 0.95, 0.95), 1, ROPE, uv)
        for y, size in ((-0.50, 0.055), (-0.62, 0.042), (-0.74, 0.060)):
            points, normals, faces, uv = ball((side * 1.125, y, 0.13), size, 16, 11)
            model.add(points, normals, faces, GOLD if size != 0.042 else (1, 1, 1), 0 if size != 0.042 else 1, METAL if size != 0.042 else CANDY, uv)
        for i in range(16):
            a = i * TAU / 16
            line = bend([(side * 1.12, -0.77, 0.12), (side * 1.12 + np.cos(a) * 0.050, -0.90, 0.12 + np.sin(a) * 0.050),
                         (side * 1.12 + np.cos(a) * 0.066, -1.16 - 0.02 * (i % 3), 0.12 + np.sin(a) * 0.066)], 7)
            points, normals, faces, uv = tube(line, np.full(7, 0.013), 5)
            model.add(points, normals, faces, (0.95, 0.95, 0.95), 1, HAIR, uv)
    return model


def wizard_hat():
    model = Model()
    line = bend([(0, -0.02, 0), (0, 0.34, 0.00), (0.03, 0.78, -0.05), (0.14, 1.20, -0.16), (0.36, 1.56, -0.28), (0.68, 1.72, -0.38), (0.93, 1.62, -0.44)], 64)
    t = np.linspace(0, 1, 64)
    radii = 1.04 * (1 - t) ** 0.92 * (1 - 0.18 * np.sin(np.pi * np.clip(t * 1.3, 0, 1))) + 0.035
    # Folds where the cloth bends
    for at, depth in ((0.40, 0.085), (0.53, 0.075), (0.66, 0.06), (0.77, 0.04)):
        radii = radii * (1 - depth * np.exp(-((t - at) / 0.022) ** 2)) * (1 + depth * 0.7 * np.exp(-((t - at - 0.045) / 0.030) ** 2))
    points, normals, faces, uv = tube(line, radii, 64)
    model.add(points, normals, faces, (0.58, 0.58, 0.62), 1, VELVET, uv, 1)
    points, normals, faces, uv = ball(line[-1], 0.085, 20, 13)
    model.add(points, normals, faces, GOLD, 0, METAL, uv)
    # Wavy brim with thickness
    r = np.concatenate([np.linspace(0.98, 1.98, 16), 1.98 + 0.030 * np.sin(np.linspace(0, np.pi, 7)[1:-1]), np.linspace(1.98, 0.98, 16)])
    y = np.concatenate([np.full(16, 0.030), 0.030 * np.cos(np.linspace(0, np.pi, 7)[1:-1]), np.full(16, -0.030)])

    def waves(radius, height, a):
        out = smoothstep(0.95, 2.0, radius)
        return radius * (1 + 0.035 * out * np.sin(a * 3 + 0.6)), height + out * (0.13 * np.sin(a * 2 + 0.5) + 0.06 * np.sin(a * 5) - 0.05)
    points, normals, faces, uv = lathe(np.stack([r, y], 1), 129, waves)
    up = np.repeat(np.concatenate([np.ones(18), np.zeros(1), -np.ones(18)]), 129)
    flip = normals[:, 1] * up < 0
    normals[flip] *= -1
    model.add(points, normals, faces, (0.58, 0.58, 0.62), 1, VELVET, uv, 0)
    # Leather band with a golden buckle around a stone
    band = [(1.000, 0.045), (1.035, 0.060), (1.030, 0.150), (1.005, 0.240), (0.985, 0.250)]
    points, normals, faces, uv = lathe(bend(band, 14), 97)
    model.add(points, outwards(points, normals, 0.15), faces, (0.30, 0.17, 0.10), 0, CANDY, uv)
    for y in (0.062, 0.240):
        points, normals, faces, uv = torus(1.030 - (y - 0.06) * 0.14, 0.017, y, 97, 9)
        model.add(points, normals, faces, GOLD, 0, METAL, uv)
    jewel(model, np.pi / 2, 1.045, 0.155, (0.135, 0.120), (1, 1, 1), 1, 8, 0.10)
    # Golden stars and a moon sewn onto the cloth
    rng = np.random.default_rng(11)
    corners = np.array([((1.0 if i % 2 == 0 else 0.45) * np.sin(i * TAU / 10), (1.0 if i % 2 == 0 else 0.45) * np.cos(i * TAU / 10)) for i in range(10)])
    spots = [(0.17, 0.55, 0.105), (0.24, 1.75, 0.120), (0.19, 2.95, 0.085), (0.33, 1.15, 0.070), (0.36, 2.45, 0.080), (0.16, 4.1, 0.110), (0.27, 5.0, 0.085), (0.22, 5.9, 0.095), (0.36, 3.9, 0.075)]
    for at, a, size in spots:
        i = int(at * 63)
        tangent = line[i + 1] - line[i - 1]
        tangent /= np.linalg.norm(tangent)
        out = np.array((np.cos(a), 0, np.sin(a)))
        out -= tangent * (out @ tangent)
        out /= np.linalg.norm(out)
        side = np.cross(tangent, out)
        spin = rng.uniform(-0.3, 0.3)
        flat = np.stack([corners[:, 0] * np.cos(spin) - corners[:, 1] * np.sin(spin), corners[:, 0] * np.sin(spin) + corners[:, 1] * np.cos(spin)], 1) * size
        # A flat star with a raised middle that follows the round cloth
        local = np.concatenate([np.append(flat, np.zeros((10, 1)), 1), [(0, 0, size * 0.34)]])
        sink = radii[i] - np.sqrt(np.maximum(radii[i] ** 2 - local[:, 0] ** 2, 0))
        world = line[i] + side * local[:, :1] + tangent * local[:, 1:2] + out * (radii[i] + 0.012 + local[:, 2:] - sink[:, None])
        points, normals, faces, uv = faceted(world, [(10, k, (k + 1) % 10) for k in range(10)], 0.0)
        normals[(normals * out).sum(1) < 0] *= -1
        model.add(points, normals, faces, GOLD, 0, METAL, uv)
    return model


# ---------------------------------------------------------------- swords. The grip ends at y = 0, the blade points up, 1.4 is a normal length

STEEL = (0.80, 0.84, 0.90)
DARK = (0.13, 0.12, 0.16)


def strip(model, left, right, normal_hint, color, tint, material, uv_left, uv_right, extra=0):
    """A band between two lines with a flat cross section."""
    rows = len(left)
    points = np.stack([left, right], 1).reshape(-1, 3)
    normals = sheet_normals(points, rows, 2)
    normals[(normals * normal_hint).sum(1) < 0] *= -1
    along = np.linspace(0, 1, rows)
    uv = np.stack([np.tile([uv_left, uv_right], rows), np.repeat(along, 2)], 1)
    model.add(points, normals, grid_faces(rows, 2), color, tint, material, uv, extra)


def blade(model, line, half_left, half_right, thick, bevel, color, tint, material, edge_color=None, edge_material=None, extra=0):
    """A ground blade: a sharp bevel along both edges and a flat or hollow middle on each side.

    line: middle of the blade (x, y), half widths to both sides and the thickness at every point of the line.
    uv.x is 0 at the edge and 1 in the middle, uv.y runs from the guard to the tip.
    """
    line = np.asarray(line, float)
    rows = len(line)
    tangent = np.gradient(line, axis=0)
    tangent /= np.linalg.norm(tangent, axis=1, keepdims=True)
    side = np.stack([tangent[:, 1], -tangent[:, 0]], 1)
    half_left, half_right, thick = (np.broadcast_to(np.asarray(v, float), (rows,)) for v in (half_left, half_right, thick))

    def at(offset, z):
        flat = line + side * offset[:, None]
        return np.stack([flat[:, 0], flat[:, 1], np.broadcast_to(z, (rows,))], 1)
    zero = np.zeros(rows)
    for front in (1, -1):
        hint = np.array((0, 0, front))
        for half, sign in ((half_left, -1), (half_right, 1)):
            outer, step = at(sign * half, zero), at(sign * half * (1 - bevel), thick * front * 0.5)
            strip(model, outer, step, hint, edge_color if edge_color is not None else color, tint, edge_material if edge_material is not None else material, 0.0, 0.5, extra)
            strip(model, step, at(zero, thick * front * 0.5 * 0.80), hint, color, tint, material, 0.5, 1.0, extra)


def add_turned(model, part, turn=None, shift=(0, 0, 0)):
    points, normals, faces, uv = part[:4]
    if turn is not None:
        points, normals = turn(points), turn(normals)
    return points + np.asarray(shift, float), normals, faces, uv


def grip(model, start, end, thick, color, tint, material, sides=18, oval=0.72, rows=26, swell=0.10):
    """The handle: an oval rod that is a little thicker in the middle."""
    y = np.linspace(start, end, rows)
    radii = thick * (1 + swell * np.sin(np.linspace(0, np.pi, rows)))
    points, normals, faces, uv = tube(np.stack([y * 0, y, y * 0], 1), radii, sides)
    model.add(points * (1, 1, oval), normals * (oval, 1, 1), faces, color, tint, material, uv)


def turned(model, profile, color, tint, material, squash=1.0, columns=41, smooth=0, extra=0):
    """A part from the lathe around the handle."""
    profile = bend(profile, smooth) if smooth else np.asarray(profile, float)
    points, normals, faces, uv = lathe(profile, columns)
    middle = (profile[:, 1].min() + profile[:, 1].max()) / 2
    model.add(points * (1, 1, squash), outwards(points, normals, middle) * (squash, 1, 1), faces, color, tint, material, uv, extra)


def gem_ball(model, center, size, color, tint, sides=8, squash=1.0):
    """A round cut stone."""
    rings = [(0.0, 1.0), (0.62, 0.72), (1.0, 0.12), (0.80, -0.55), (0.0, -1.0)]
    corners, index = [], []
    for level, (radius, y) in enumerate(rings):
        if radius == 0:
            index.append([len(corners)] * sides)
            corners.append((0, y * size, 0))
        else:
            index.append(list(range(len(corners), len(corners) + sides)))
            corners += [(np.cos(a) * radius * size, y * size, np.sin(a) * radius * size * squash) for a in np.arange(sides) * TAU / sides + level * np.pi / sides]
    faces = []
    for level in range(len(rings) - 1):
        for k in range(sides):
            j = (k + 1) % sides
            polygon = [index[level][k], index[level][j], index[level + 1][j], index[level + 1][k]]
            faces.append(tuple(dict.fromkeys(polygon)))
    points, normals, triangles, uv = faceted(corners, faces, 0.14)
    model.add(points + np.asarray(center, float), normals, triangles, color, tint, GEM, uv)


def coin():
    """A gold coin with a thick rim, a grooved edge and the N of NOVA on both sides."""
    model = Model()
    turned(model, [(0.0, -0.085), (0.73, -0.085), (0.73, 0.085), (0.0, 0.085)], GOLD, 0.25, METAL, 1, 97)
    profile = [(0.72, -0.085), (0.76, -0.105), (0.785, -0.160), (0.80, -0.168), (0.94, -0.168), (1.0, -0.125), (1.0, 0.125), (0.94, 0.168), (0.80, 0.168), (0.785, 0.160),
               (0.76, 0.105), (0.72, 0.085)]
    points, normals, faces, uv = lathe(np.asarray(profile, float), 97)
    # The edge must point away from the middle; then everything else is right as well.
    edge = np.argmax(np.hypot(points[:, 0], points[:, 2]))
    if (points[edge] * normals[edge] * (1, 0, 1)).sum() < 0:
        normals = -normals
    model.add(points, normals, faces, GOLD, 0.25, METAL, uv)
    for i in range(72):
        a = i * TAU / 72
        points, normals, faces, uv = ball((np.cos(a) * 1.0, 0, np.sin(a) * 1.0), (0.030, 0.118, 0.030), 8, 7)
        model.add(points, normals, faces, GOLD, 0.25, METAL, uv)
    for side in (1, -1):
        for line in ([(-0.34, 0.42), (-0.34, -0.42)], [(-0.34, -0.42), (0.34, 0.42)], [(0.34, 0.42), (0.34, -0.42)]):
            (x0, z0), (x1, z1) = line
            path = np.stack([np.linspace(x0, x1, 14) * side, np.full(14, 0.100 * side), np.linspace(z0, z1, 14)], 1)
            points, normals, faces, uv = tube(path, np.full(14, 0.080), 14)
            model.add(points, normals, faces, (1, 1, 1), 1, LIGHT, uv)
        for i in range(16):
            a = i * TAU / 16
            points, normals, faces, uv = ball((np.cos(a) * 0.66, 0.092 * side, np.sin(a) * 0.66), (0.034, 0.022, 0.034), 10, 7)
            model.add(points, normals, faces, GOLD, 0.25, METAL, uv)
    return model


def orbit_ring():
    """A flat golden band with stones and a line of light, for the crystals."""
    model = Model()
    turned(model, [(0.955, -0.045), (1.030, -0.040), (1.045, 0.0), (1.030, 0.040), (0.955, 0.045), (0.940, 0.0), (0.955, -0.045)], GOLD, 0.35, METAL, 1, 97)
    for y in (-0.052, 0.052):
        points, normals, faces, uv = torus(0.995, 0.012, y, 97, 7)
        model.add(points, normals, faces, (1, 1, 1), 1, LIGHT, uv)
    for i in range(6):
        a = i * TAU / 6
        gem_ball(model, (np.cos(a) * 1.045, 0, np.sin(a) * 1.045), 0.070 if i % 2 == 0 else 0.048, (1, 1, 1), 1, 7)
    return model


def smooth_line(points, count):
    return bend(points, count)


def katana():
    model = Model()
    t = np.linspace(0, 1, 46)
    line = np.stack([0.155 * t ** 2.1, 0.405 + 1.06 * t], 1)
    # The back stays thick, only the front side is sharp; the tip is cut at an angle.
    tip = np.clip((t - 0.93) / 0.07, 0, 1)
    edge = 0.046 * (1 - 0.18 * t) * (1 - tip ** 1.8)
    back = 0.030 * (1 - 0.18 * t) * (1 - tip ** 3 * 0.9)
    blade(model, line, back, edge + 0.001, 0.021 * (1 - 0.35 * t) * (1 - tip ** 2 * 0.8), 0.52, STEEL, 0, BLADE, extra=1)
    # Collar, guard with openings, handle with crossed silk, end cap
    turned(model, [(0.046, 0.372), (0.050, 0.378), (0.050, 0.425), (0.044, 0.432)], GOLD, 0, METAL, 0.42)
    a = np.linspace(0, TAU, 73)
    lobes = 0.128 + 0.010 * np.cos(4 * a)
    for y, r in ((0.3565, lobes), (0.3565, lobes * 0.80)):
        points, normals, faces, uv = tube(np.stack([np.cos(a) * r, a * 0 + y, np.sin(a) * r * 0.92], 1), np.full(73, 0.0125 if r is lobes else 0.005), 9)
        model.add(points, normals, faces, GOLD if r is lobes else DARK, 0, METAL, uv)
    turned(model, [(0.0, 0.347), (0.105, 0.348), (0.112, 0.356), (0.105, 0.365), (0.0, 0.366)], DARK, 0.12, METAL, 0.92, 65)
    for i in range(8):
        angle = i * TAU / 8 + TAU / 16
        points, normals, faces, uv = ball((np.cos(angle) * 0.078, 0.366, np.sin(angle) * 0.072), (0.014, 0.006, 0.014), 12, 7)
        model.add(points, normals, faces, GOLD, 0, METAL, uv)
    turned(model, [(0.040, 0.330), (0.047, 0.334), (0.047, 0.346), (0.040, 0.350)], GOLD, 0, METAL, 0.74)
    grip(model, 0.035, 0.335, 0.0385, (0.95, 0.95, 0.97), 1, WRAP)
    turned(model, [(0.0, -0.004), (0.030, 0.0), (0.043, 0.012), (0.044, 0.040), (0.040, 0.046)], GOLD, 0, METAL, 0.74, smooth=14)
    # Cord with a bead and two ends
    for shift, sway in ((0.0, 1.0), (0.018, 0.72)):
        cord = smooth_line([(0.044, 0.030, shift), (0.085, -0.005, shift), (0.100 + 0.03 * sway, -0.090, shift * 2), (0.085 + 0.02 * sway, -0.200 - 0.03 * sway, shift * 2)], 22)
        points, normals, faces, uv = tube(cord, 0.0075 * np.ones(22), 8)
        model.add(points, normals, faces, (0.95, 0.95, 0.95), 1, ROPE, uv)
        points, normals, faces, uv = ball(cord[-1], (0.013, 0.020, 0.013), 12, 9)
        model.add(points, normals, faces, GOLD, 0, METAL, uv)
    return model


def royal_sword():
    model = Model()
    t = np.linspace(0, 1, 40)
    half = 0.066 * (1 - 0.22 * t) * np.sqrt(1 - np.clip((t - 0.86) / 0.14, 0, 1) ** 1.6)
    blade(model, np.stack([t * 0, 0.395 + 1.02 * t], 1), half, half, 0.034 * (1 - 0.5 * t), 0.46, STEEL, 0, BLADE, extra=2)
    # Golden inlay in the lower part of the blade, with a stone
    for front in (1, -1):
        for points, normals, faces, uv in (leaf([(0, 0.40), (0, 0.54), (0, 0.78)], [0.030, 0.026, 0.002], 0.30),):
            model.add(points * (1, 1, 1) + (0, 0, front * 0.014), normals * (1, 1, front), faces, GOLD, 0, METAL, uv)
    # Guard: two arms that end in lilies
    for side in (-1, 1):
        arm = smooth_line([(0, 0.365, 0), (side * 0.10, 0.350, 0), (side * 0.20, 0.372, 0), (side * 0.262, 0.430, 0)], 26)
        points, normals, faces, uv = tube(arm, 0.027 * (1 - 0.35 * np.linspace(0, 1, 26)) + 0.006 * np.cos(np.linspace(0, 7 * np.pi, 26)) ** 2, 14)
        model.add(points, normals, faces, GOLD, 0, METAL, uv)
        points, normals, faces, uv = ball((side * 0.266, 0.440, 0), 0.032, 18, 12)
        model.add(points, normals, faces, (1.0, 0.97, 0.93), 0, PEARL, uv)
        for curl in (-1, 1):
            points, normals, faces, uv = leaf([(side * 0.235, 0.395), (side * (0.235 + 0.045 * curl), 0.400 + 0.02 * curl), (side * (0.235 + 0.060 * curl), 0.365)], [0.010, 0.016, 0.004], 0.9)
            model.add(points, normals, faces, GOLD, 0, METAL, uv)
    turned(model, [(0.0, 0.318), (0.040, 0.322), (0.062, 0.345), (0.066, 0.370), (0.050, 0.398), (0.0, 0.404)], GOLD, 0, METAL, 0.72, 49, 22)
    for front in (1, -1):
        gem_ball(model, (0, 0.362, front * 0.040), 0.040, (1, 1, 1), 1)
        points, normals, faces, uv = torus(0.042, 0.007, 0, 33, 9)
        turn = lambda v: rotate(v, 0, np.pi / 2)
        model.add(turn(points) + (0, 0.362, front * 0.042), turn(normals), faces, GOLD, 0, METAL, uv)
    grip(model, 0.075, 0.325, 0.0330, (0.90, 0.90, 0.95), 1, VELVET)
    # Gold wire around the handle
    spiral = np.linspace(0, 1, 150)
    for shift in (0, np.pi):
        a = spiral * TAU * 4.5 + shift
        r = 0.0340 * (1 + 0.10 * np.sin(spiral * np.pi))
        points, normals, faces, uv = tube(np.stack([np.cos(a) * r, 0.08 + spiral * 0.235, np.sin(a) * r * 0.72], 1), np.full(150, 0.0042), 6)
        model.add(points, normals, faces, GOLD, 0, METAL, uv)
    turned(model, [(0.0, 0.0), (0.030, 0.006), (0.052, 0.034), (0.046, 0.062), (0.030, 0.076), (0.034, 0.088)], GOLD, 0, METAL, 0.80, 41, 20)
    gem_ball(model, (0, -0.018, 0), 0.034, (1, 1, 1), 1)
    return model


def nova_blade():
    """A floating crystal blade held together by light."""
    model = Model()
    rng = np.random.default_rng(4)
    # The blade is made of three long cut stones with gaps of light between them
    for x, y0, y1, w, lean in ((0.0, 0.430, 1.46, 0.062, 0.0), (-0.078, 0.470, 1.06, 0.034, 0.030), (0.078, 0.470, 0.96, 0.034, -0.030)):
        height = y1 - y0
        ring = lambda y, r, z: [(-r, y, 0), (-r * 0.35, y, z), (r * 0.35, y, z), (r, y, 0), (r * 0.35, y, -z), (-r * 0.35, y, -z)]
        corners = [(0, y0, 0)] + ring(y0 + height * 0.10, w, w * 0.42) + ring(y0 + height * 0.74, w * 0.86, w * 0.36) + [(w * 0.12, y1, 0)]
        faces = []
        for k in range(6):
            j = (k + 1) % 6
            faces += [(0, 1 + k, 1 + j), (1 + k, 1 + j, 7 + j, 7 + k), (7 + k, 7 + j, 13)]
        points, normals, triangles, uv = faceted(corners, faces, 0.10)
        points[:, 0] += x + (points[:, 1] - y0) * lean
        model.add(points, normals, triangles, (1, 1, 1), 1, GEM, uv)
    for x, y0, y1 in ((-0.040, 0.50, 1.02), (0.040, 0.50, 0.95)):
        t = np.linspace(0, 1, 20)
        points, normals, faces, uv = tube(np.stack([x + t * 0.0, y0 + (y1 - y0) * t, t * 0], 1), 0.0065 * np.sin(np.pi * t) ** 0.5 + 0.001, 8)
        model.add(points, normals, faces, (1, 1, 1), 1, LIGHT, uv)
    t = np.linspace(0, 1, 30)
    points, normals, faces, uv = tube(np.stack([t * 0, 0.42 + 1.06 * t, t * 0], 1), 0.145 * np.sin(np.pi * np.clip(t * 0.94 + 0.03, 0, 1)) ** 0.7, 18)
    model.add(points * (1, 1, 0.55), normals, faces, (1, 1, 1), 1, AURA, uv)
    # Guard: a dark ring with an orbiting one of light, wings of metal
    for side in (-1, 1):
        for reach, lift, width in ((0.245, 0.150, 0.040), (0.185, 0.070, 0.030), (0.150, -0.030, 0.022)):
            points, normals, faces, uv = leaf([(side * 0.045, 0.385), (side * reach * 0.62, 0.385 + lift * 0.25), (side * reach, 0.385 + lift)], [width * 0.7, width, 0.002], 0.55)
            model.add(points, normals, faces, (0.24, 0.22, 0.32), 0.30, METAL, uv)
    turned(model, [(0.0, 0.325), (0.036, 0.330), (0.060, 0.362), (0.060, 0.392), (0.036, 0.422), (0.0, 0.428)], (0.24, 0.22, 0.32), 0.30, METAL, 0.78, 49, 22)
    points, normals, faces, uv = torus(0.098, 0.0075, 0, 61, 9)
    turn = lambda v: rotate(rotate(v, 2, 0.42), 0, 0.30)
    model.add(turn(points) + (0, 0.378, 0), turn(normals), faces, (1, 1, 1), 1, LIGHT, uv)
    for front in (1, -1):
        gem_ball(model, (0, 0.377, front * 0.040), 0.036, (1, 1, 1), 1)
    grip(model, 0.065, 0.335, 0.0315, (0.17, 0.16, 0.23), 0.25, CANDY)
    for y in np.linspace(0.095, 0.305, 7):
        points, normals, faces, uv = torus(0.0335, 0.0045, y, 33, 7)
        model.add(points * (1, 1, 0.76), normals, faces, (1, 1, 1), 1, LIGHT, uv)
    turned(model, [(0.022, 0.078), (0.040, 0.066), (0.044, 0.050), (0.030, 0.034), (0.0, 0.030)], (0.24, 0.22, 0.32), 0.30, METAL, 0.82, 41, 16)
    gem_ball(model, (0, -0.004, 0), 0.042, (1, 1, 1), 1, 7)
    return model


def dragon_sword():
    model = Model()
    t = np.linspace(0, 1, 90)
    # Teeth on one side, a smooth belly on the other
    tooth = np.mod(t * 7.2, 1)
    saw = 0.030 * (1 - tooth) ** 1.3 * smoothstep(0.02, 0.10, t) * smoothstep(0.93, 0.80, t)
    shape = np.where(t < 0.74, 1, 1 - np.clip((t - 0.74) / 0.26, 0, 1) ** 1.5)
    line = np.stack([0.060 * np.sin(t * np.pi * 1.1) * t, 0.405 + 1.07 * t], 1)
    blade(model, line, 0.080 * shape + saw + 0.001, 0.084 * shape * (1 + 0.10 * np.sin(t * 9)) + 0.001, 0.040 * (1 - 0.55 * t), 0.36, (0.12, 0.10, 0.13), 0.10, LAVA,
          (0.62, 0.60, 0.66), BLADE)
    # Guard: two small wings of the dragon, its eye in the middle
    wing_model = dragon_wing()
    for part in (wing_model, wing_model.mirrored()):
        for points, normals, faces, color, tint, material, uv, extra in part.parts:
            color = color * 0.62 if material == MEMBRANE else color
            points = points * 0.215 * (1, 1, 0.5)
            shift = (0.035 if points[:, 0].mean() > 0 else -0.035, 0.352, 0)
            model.add(points + shift, normals, faces, color, tint, material, uv, extra)
    turned(model, [(0.0, 0.300), (0.045, 0.308), (0.070, 0.350), (0.064, 0.400), (0.036, 0.432), (0.0, 0.438)], (0.20, 0.17, 0.22), 0.10, METAL, 0.74, 49, 22)
    for front in (1, -1):
        points, normals, faces, uv = ball((0, 0.368, front * 0.038), (0.036, 0.040, 0.022), 24, 15)
        model.add(points, normals, faces, (1, 1, 1), 1, DRAGON_EYE, np.stack([points[:, 0] / 0.036, (points[:, 1] - 0.368) / 0.040], 1))
        a = np.linspace(0, TAU, 41)
        line = np.stack([np.cos(a) * 0.043, 0.368 + np.sin(a) * 0.047, a * 0 + front * 0.040], 1)
        points, normals, faces, uv = tube(line, np.full(41, 0.0080), 8)
        model.add(points, normals, faces, (0.20, 0.17, 0.22), 0.10, METAL, uv)
    grip(model, 0.060, 0.315, 0.0360, (0.22, 0.17, 0.20), 0.25, SCALES)
    # Claw holding a glowing stone
    for i in range(4):
        a = i * TAU / 4 + TAU / 8
        out = np.array((np.cos(a), 0, np.sin(a)))
        line = smooth_line([out * 0.020 + (0, 0.075, 0), out * 0.050 + (0, 0.040, 0), out * 0.050 + (0, -0.010, 0), out * 0.016 + (0, -0.050, 0)], 16)
        points, normals, faces, uv = tube(line, 0.0135 * (1 - np.linspace(0, 1, 16)) ** 0.6 + 0.001, 9)
        model.add(points, normals, faces, (0.24, 0.20, 0.26), 0.10, METAL, uv)
    gem_ball(model, (0, 0.006, 0), 0.036, (1, 1, 1), 1, 7)
    return model


def ice_sword():
    model = Model()
    rng = np.random.default_rng(8)

    def spike(base, tip, width, sides=6):
        base, tip = np.asarray(base, float), np.asarray(tip, float)
        along = tip - base
        reach = np.linalg.norm(along)
        along = along / reach
        side = np.cross(along, (0, 0, 1.0))
        side /= np.linalg.norm(side)
        front = np.cross(side, along)
        ring = lambda share, size: [tuple(base + along * reach * share + (side * np.cos(v) + front * np.sin(v) * 0.50) * width * size) for v in np.arange(sides) * TAU / sides]
        corners = [tuple(base)] + ring(0.10, 1.0) + ring(0.66, 0.82) + [tuple(tip)]
        faces = []
        for k in range(sides):
            j = (k + 1) % sides
            faces += [(0, 1 + k, 1 + j), (1 + k, 1 + j, 1 + sides + j, 1 + sides + k), (1 + sides + k, 1 + sides + j, 1 + 2 * sides)]
        points, normals, triangles, uv = faceted(corners, faces, 0.08, False)
        model.add(points, normals, triangles, (1, 1, 1), 1, ICE, uv)
    spike((0, 0.36, 0), (0.0, 1.47, 0), 0.074)
    for side in (-1, 1):
        for y, reach, rise, width in ((0.42, 0.105, 0.44, 0.036), (0.62, 0.110, 0.40, 0.032), (0.84, 0.095, 0.32, 0.026), (1.02, 0.070, 0.24, 0.020)):
            jitter = rng.uniform(-0.02, 0.02)
            spike((side * 0.020, y + jitter, 0), (side * reach, y + rise + jitter, 0), width)
        # Guard of splinters
        for reach, lift, width in ((0.285, 0.085, 0.034), (0.215, 0.010, 0.028), (0.165, -0.065, 0.022), (0.150, 0.150, 0.022)):
            spike((side * 0.02, 0.355, 0), (side * reach, 0.355 + lift, 0), width)
    for front in (1, -1):
        spike((0, 0.355, front * 0.01), (0.0, 0.47, front * 0.085), 0.030)
        spike((0, 0.355, front * 0.01), (0.03, 0.27, front * 0.075), 0.022)
    gem_ball(model, (0, 0.362, 0), 0.060, (0.80, 0.94, 1.0), 0.6, 7, 0.9)
    grip(model, 0.070, 0.320, 0.0315, (0.25, 0.32, 0.44), 0.20, CANDY)
    spiral = np.linspace(0, 1, 120)
    a = spiral * TAU * 5
    points, normals, faces, uv = tube(np.stack([np.cos(a) * 0.0335, 0.08 + spiral * 0.225, np.sin(a) * 0.0335 * 0.72], 1), np.full(120, 0.0058), 7)
    model.add(points, normals, faces, (0.86, 0.90, 0.96), 0, METAL, uv)
    for i in range(5):
        a = i * TAU / 5
        spike((0, 0.062, 0), (np.cos(a) * 0.050, 0.010, np.sin(a) * 0.050), 0.016, 5)
    spike((0, 0.085, 0), (0, -0.055, 0), 0.026)
    return model


def laser_sword():
    model = Model()
    t = np.concatenate([np.linspace(0, 0.97, 30), 0.97 + 0.03 * np.sin(np.linspace(0, np.pi / 2, 12))[1:]])
    radius = 0.0285 * np.where(t > 0.97, np.sqrt(np.clip(1 - ((t - 0.97) / 0.03) ** 2, 0, 1)), 1)
    points, normals, faces, uv = tube(np.stack([t * 0, 0.395 + 1.08 * t, t * 0], 1), radius + 0.0002, 18)
    model.add(points, normals, faces, (1, 1, 1), 1, PLASMA, uv)
    for size in (0.085, 0.150):
        glow = size * np.sqrt(np.clip(1 - np.clip((t - 0.90) / 0.10, 0, 1) ** 2, 0, 1)) * (0.45 + 0.55 * smoothstep(0, 0.06, t))
        points, normals, faces, uv = tube(np.stack([t * 0, 0.375 + 1.14 * t, t * 0], 1), glow + 0.001, 18)
        model.add(points, normals, faces, (1, 1, 1), 1, AURA, uv)
    chrome, black = (0.78, 0.80, 0.86), (0.10, 0.10, 0.12)
    # Turned metal handle with grooves, a collar like an open flower and glowing rings
    turned(model, [(0.0, 0.0), (0.040, 0.002), (0.046, 0.010), (0.046, 0.034), (0.040, 0.040), (0.036, 0.044)], chrome, 0, METAL)
    turned(model, [(0.0365, 0.044), (0.0365, 0.165)], black, 0, CANDY)
    for i in range(7):
        points, normals, faces, uv = torus(0.0375, 0.0055, 0.056 + i * 0.0165, 41, 9)
        model.add(points, normals, faces, (0.17, 0.17, 0.20), 0, CANDY, uv)
    turned(model, [(0.036, 0.166), (0.043, 0.170), (0.043, 0.250), (0.036, 0.256)], chrome, 0, METAL)
    turned(model, [(0.0335, 0.256), (0.0335, 0.286)], black, 0, CANDY)
    turned(model, [(0.034, 0.286), (0.046, 0.292), (0.050, 0.330), (0.040, 0.350), (0.036, 0.372), (0.0, 0.374)], chrome, 0, METAL, 1, 41, 24)
    for y, r in ((0.271, 0.0350), (0.160, 0.0440)):
        points, normals, faces, uv = torus(r, 0.0042, y, 49, 8)
        model.add(points, normals, faces, (1, 1, 1), 1, LIGHT, uv)
    for i in range(6):
        a = i * TAU / 6
        line = smooth_line([(np.cos(a) * 0.046, 0.325, np.sin(a) * 0.046), (np.cos(a) * 0.056, 0.365, np.sin(a) * 0.056), (np.cos(a) * 0.047, 0.412, np.sin(a) * 0.047)], 12)
        points, normals, faces, uv = tube(line, 0.0088 * (1 - 0.6 * np.linspace(0, 1, 12)), 8)
        model.add(points, normals, faces, chrome, 0, METAL, uv)
    # Switch and lens
    points, normals, faces, uv = ball((0, 0.222, 0.044), (0.015, 0.015, 0.008), 18, 11)
    model.add(points, normals, faces, (0.95, 0.16, 0.20), 0, GEM, uv * 0)
    points, normals, faces, uv = ball((0, 0.190, 0.043), (0.009, 0.009, 0.006), 14, 9)
    model.add(points, normals, faces, (1, 1, 1), 1, LIGHT, uv)
    return model


def scythe():
    """The scythe of a collector of souls."""
    model = Model()
    line = smooth_line([(0.02, -0.02, 0), (-0.015, 0.35, 0), (0.02, 0.80, 0), (-0.005, 1.20, 0)], 50)
    points, normals, faces, uv = tube(line, 0.0255 * (1 + 0.10 * np.sin(np.linspace(0, 9 * np.pi, 50))), 14)
    model.add(points, normals, faces, (0.20, 0.17, 0.21), 0.12, CANDY, uv)
    spiral = np.linspace(0, 1, 170)
    along = np.stack([np.interp(spiral, np.linspace(0, 1, 50), line[:, i]) for i in range(3)], 1)
    a = spiral * TAU * 7
    points, normals, faces, uv = tube(along + np.stack([np.cos(a) * 0.029, a * 0, np.sin(a) * 0.029], 1), np.full(170, 0.0042), 6)
    model.add(points, normals, faces, (1, 1, 1), 1, LIGHT, uv)
    # The big curved blade
    t = np.linspace(0, 1, 60)
    sweep = smooth_line([(-0.03, 1.165), (0.16, 1.315), (0.40, 1.335), (0.62, 1.190), (0.765, 0.930), (0.800, 0.690)], 60)
    half = 0.105 * np.sin(np.pi * np.clip(0.30 + 0.62 * t, 0, 1)) ** 0.9 * np.clip(1 - t ** 5, 0, 1)
    # The sharp side is the inner one
    blade(model, sweep, half * 0.45 + 0.001, half * 1.10 + 0.001, 0.032 * (1 - 0.7 * t), 0.42, (0.15, 0.13, 0.18), 0.12, LAVA, (0.72, 0.72, 0.80), BLADE)
    points, normals, faces, uv = tube(np.stack([sweep[:, 0], sweep[:, 1] - 0.02, t * 0], 1), 0.150 * np.sin(np.pi * np.clip(t, 0.03, 0.97)) ** 0.6, 14)
    model.add(points * (1, 1, 0.5), normals, faces, (1, 1, 1), 1, AURA, uv)
    # Head with a skull-like stone setting and spikes
    turned(model, [(0.0, 1.095), (0.046, 1.105), (0.062, 1.150), (0.056, 1.205), (0.030, 1.240), (0.0, 1.245)], (0.26, 0.22, 0.28), 0.10, METAL, 0.9, 41, 22)
    for front in (1, -1):
        gem_ball(model, (-0.002, 1.168, front * 0.044), 0.036, (1, 1, 1), 1)
    for x, y, z in ((-0.17, 1.13, 0), (-0.13, 1.27, 0), (-0.02, 1.40, 0)):
        horn = smooth_line([(0, 1.18, 0), (x * 0.55, (y + 1.18) / 2 + 0.02, 0), (x, y, 0)], 14)
        points, normals, faces, uv = tube(horn, 0.021 * (1 - np.linspace(0, 1, 14)) ** 0.8 + 0.001, 9)
        model.add(points, normals, faces, (0.26, 0.22, 0.28), 0.10, METAL, uv)
    grip(model, 0.16, 0.42, 0.0345, (0.95, 0.95, 0.97), 1, WRAP, 14, 1.0)
    turned(model, [(0.0, -0.075), (0.012, -0.050), (0.034, -0.020), (0.030, 0.010), (0.022, 0.024)], (0.26, 0.22, 0.28), 0.10, METAL, 1, 33, 16)
    return model


def blossom_sword():
    model = Model()
    rng = np.random.default_rng(12)
    t = np.linspace(0, 1, 46)
    tip = np.clip((t - 0.84) / 0.16, 0, 1)
    half = 0.058 * (1 - 0.15 * t) * np.sqrt(np.clip(1 - tip ** 1.7, 0, 1))
    blade(model, np.stack([0.045 * np.sin(t * np.pi), 0.405 + 1.03 * t], 1), half, half, 0.026 * (1 - 0.5 * t), 0.44, (1.0, 0.86, 0.92), 0.25, BLADE, (1.0, 0.62, 0.78), None, 3)
    # A branch winds around the handle and up the blade
    spiral = np.linspace(0, 1, 120)
    a = spiral * TAU * 2.6 + 0.6
    reach = 0.040 + 0.030 * smoothstep(0.35, 0.6, spiral) * (1 - 0.35 * spiral)
    branch = np.stack([np.cos(a) * reach + 0.045 * np.sin(np.clip((spiral - 0.38) / 0.62, 0, 1) * np.pi * 0.6), 0.03 + 1.00 * spiral, np.sin(a) * np.minimum(reach, 0.046)], 1)
    points, normals, faces, uv = tube(branch, 0.0115 * (1 - 0.65 * spiral), 9)
    model.add(points, normals, faces, (0.36, 0.21, 0.20), 0, CANDY, uv)

    def flower(center, out, size, turn_by):
        out = np.asarray(out, float) / np.linalg.norm(out)
        side = np.cross(out, (0.1, 1.0, 0.2))
        side /= np.linalg.norm(side)
        up = np.cross(side, out)
        for i in range(5):
            angle = turn_by + i * TAU / 5
            part = petal(9, 7).parts[0]
            points, normals, faces, uv = part[0], part[1], part[2], part[6]
            # Petals start in the middle and lean outwards
            local = np.stack([points[:, 0] * 0.62, (points[:, 1] + 1) * 0.55 + 0.06, points[:, 2] * 0.5 + (points[:, 1] + 1) * 0.16], 1) * size
            spin = lambda v: np.stack([v[:, 0] * np.cos(angle) - v[:, 1] * np.sin(angle), v[:, 0] * np.sin(angle) + v[:, 1] * np.cos(angle), v[:, 2]], 1)
            basis = np.stack([side, up, out], 0)
            model.add(spin(local) @ basis + center, spin(normals) @ basis, faces, (1.0, 0.80, 0.88), 0.55, PETAL, uv)
        for i in range(6):
            angle = turn_by + i * TAU / 6
            tip_ = center + (side * np.cos(angle) + up * np.sin(angle)) * size * 0.26 + out * size * 0.34
            points, normals, faces, uv = ball(tip_, size * 0.055, 7, 5)
            model.add(points, normals, faces, (1.0, 0.82, 0.36), 0, CANDY, uv)
    spots = [(0.36, 0.130), (0.325, 0.105), (0.42, 0.100), (0.50, 0.085), (0.59, 0.078), (0.69, 0.068), (0.80, 0.058), (0.91, 0.046), (0.09, 0.064)]
    for k, (at, size) in enumerate(spots):
        i = int(at * 119)
        out = np.array((branch[i, 0], 0.15, branch[i, 2] * 1.6))
        flower(branch[i] + out / np.linalg.norm(out) * 0.010, out, size, k * 1.3)
        if k < 4:
            flower(branch[i] * (-1, 1, -1) + (0, 0.015, 0), -out * (1, -1, 1), size * 0.9, k * 0.7)
    turned(model, [(0.030, 0.330), (0.060, 0.345), (0.074, 0.366), (0.060, 0.390), (0.030, 0.404)], GOLD, 0, METAL, 0.62, 49, 18)
    grip(model, 0.055, 0.335, 0.0325, (1.0, 0.96, 0.98), 0.75, WRAP)
    turned(model, [(0.0, 0.002), (0.030, 0.008), (0.040, 0.030), (0.036, 0.056), (0.030, 0.062)], GOLD, 0, METAL, 0.78, 41, 16)
    gem_ball(model, (0, -0.016, 0), 0.026, (1, 1, 1), 1)
    return model


def tube_of(model, points, radii, color, tint, material, sides=9):
    """A tube through some points; the radius runs along with it."""
    line = smooth_line(points, 24)
    radii = np.interp(np.linspace(0, 1, 24), np.linspace(0, 1, len(radii)), radii)
    points, normals, faces, uv = tube(line, radii, sides)
    model.add(points, normals, faces, color, tint, material, uv)


def slab(model, outline, thick, color, tint, material, bevel=0.14, edge_color=None, center=None):
    """A flat plate with a ground edge; the outline runs around it and must be seen whole from the center."""
    outline = np.asarray(outline, float)
    center = outline.mean(0) if center is None else np.asarray(center, float)
    count = len(outline)
    inner = outline + (center - outline) * bevel
    for front in (1, -1):
        z = thick * front * 0.5
        ring = np.arange(count)
        after = np.roll(ring, -1)
        rim = np.concatenate([np.column_stack([outline, np.zeros(count)]), np.column_stack([inner, np.full(count, z)])])
        faces = np.concatenate([np.stack([ring, after, after + count], 1), np.stack([ring, after + count, ring + count], 1)])
        points = rim[faces].reshape(-1, 3)
        normals = np.cross(points[1::3] - points[0::3], points[2::3] - points[0::3])
        normals *= np.sign(normals[:, 2] * front)[:, None] + (normals[:, 2:3] == 0)
        across = np.where(faces.ravel() < count, 0.0, 0.5)
        uv = np.stack([across, (points[:, 1] - outline[:, 1].min()) / max(np.ptp(outline[:, 1]), 1e-6)], 1)
        model.add(points, np.repeat(normals, 3, 0), np.arange(len(points)).reshape(-1, 3), edge_color if edge_color is not None else color, tint, BLADE, uv)
        middle = np.concatenate([np.column_stack([inner, np.full(count, z)]), [[center[0], center[1], z]]])
        faces = np.stack([ring, after, np.full(count, count)], 1)
        uv = np.concatenate([np.full((count, 1), 0.55), (inner[:, 1:2] - outline[:, 1].min()) / max(np.ptp(outline[:, 1]), 1e-6)], 1)
        uv = np.concatenate([uv, [[1.0, (center[1] - outline[:, 1].min()) / max(np.ptp(outline[:, 1]), 1e-6)]]])
        model.add(middle, np.tile([0.0, 0.0, front], (count + 1, 1)), faces, color, tint, material, uv)


def demon_sword():
    """A black blade full of thorns, with embers under the surface and an eye that never closes."""
    model = Model()
    black, bone = (0.11, 0.08, 0.10), (0.60, 0.56, 0.58)
    t = np.linspace(0, 1, 120)
    shape = np.where(t < 0.80, 1 - 0.10 * t, (1 - 0.08) * (1 - np.clip((t - 0.80) / 0.20, 0, 1) ** 1.4))
    thorn = lambda shift: 0.052 * np.clip(1 - np.mod(t * 5.0 + shift, 1) * 1.9, 0, 1) ** 1.5 * smoothstep(0.03, 0.10, t) * smoothstep(0.86, 0.74, t)
    line = np.stack([0.020 * np.sin(t * np.pi * 2), 0.43 + 1.08 * t], 1)
    blade(model, line, 0.076 * shape + thorn(0.0) + 0.001, 0.076 * shape + thorn(0.5) + 0.001, 0.044 * (1 - 0.5 * t), 0.40, black, 0.10, LAVA, bone, BLADE)
    points, normals, faces, uv = tube(np.stack([t[::4] * 0, 0.42 + 1.12 * t[::4], t[::4] * 0], 1), 0.165 * np.sin(np.pi * np.clip(t[::4], 0.03, 0.97)) ** 0.6, 16)
    model.add(points * (1, 1, 0.5), normals, faces, (1, 1, 1), 1, AURA, uv)
    # Guard: two big horns and smaller ones below
    for side in (-1, 1):
        tube_of(model, [(side * 0.03, 0.375, 0), (side * 0.15, 0.335, 0), (side * 0.255, 0.400, 0), (side * 0.275, 0.540, 0)], (0.042, 0.038, 0.024, 0.002), (0.26, 0.20, 0.22), 0.06, SCALES, 12)
        tube_of(model, [(side * 0.03, 0.350, 0), (side * 0.10, 0.285, 0), (side * 0.165, 0.290, 0)], (0.026, 0.018, 0.002), bone, 0, METAL)
        for lean, high in ((0.060, 0.17), (0.105, 0.12)):
            tube_of(model, [(side * lean, 0.385, 0), (side * (lean + 0.012), 0.385 + high * 0.6, 0.012), (side * (lean - 0.006), 0.385 + high, 0)], (0.018, 0.013, 0.001), bone, 0, METAL, 8)
    turned(model, [(0.0, 0.305), (0.045, 0.312), (0.078, 0.360), (0.070, 0.415), (0.040, 0.450), (0.0, 0.456)], (0.20, 0.14, 0.17), 0.10, METAL, 0.72, 49, 22)
    for front in (1, -1):
        points, normals, faces, uv = ball((0, 0.378, front * 0.040), (0.046, 0.036, 0.024), 26, 15)
        model.add(points, normals, faces, (1, 1, 1), 1, DRAGON_EYE, np.stack([points[:, 0] / 0.046, (points[:, 1] - 0.378) / 0.036], 1))
        for lid, bow in ((1, 0.040), (-1, -0.036)):
            tube_of(model, [(-0.058, 0.378, front * 0.036), (0, 0.378 + bow, front * 0.056), (0.058, 0.378, front * 0.036)], (0.004, 0.014, 0.004), (0.20, 0.14, 0.17), 0.05, METAL)
    grip(model, 0.060, 0.320, 0.0375, (0.24, 0.13, 0.15), 0.20, SCALES)
    for i in range(6):
        a = i * TAU / 6
        out = np.array((np.cos(a), 0, np.sin(a)))
        tube_of(model, [out * 0.030 + (0, 0.070, 0), out * 0.062 + (0, 0.030, 0), out * 0.045 + (0, -0.035, 0), out * 0.004 + (0, -0.075, 0)], (0.014, 0.014, 0.010, 0.001), bone, 0, METAL, 8)
    gem_ball(model, (0, 0.006, 0), 0.040, (1, 1, 1), 1, 7)
    return model


def buster_sword():
    """A blade as wide as a door, with runes of light and a bandaged handle."""
    model = Model()
    iron, dark = (0.66, 0.70, 0.78), (0.16, 0.16, 0.20)
    outline = [(-0.125, 0.42), (-0.135, 0.52), (-0.135, 1.34), (-0.130, 1.40), (0.135, 1.56), (0.145, 1.48), (0.145, 0.52), (0.135, 0.42)]
    dense = []
    for a, b in zip(outline, outline[1:] + outline[:1]):
        dense += [tuple(np.asarray(a) + (np.asarray(b) - a) * k) for k in np.linspace(0, 1, 7)[:-1]]
    slab(model, dense, 0.046, iron, 0, BLADE, 0.16, (0.92, 0.95, 1.0), (0.0, 0.96))
    # A dark plate on both sides with bolts, and letters of light
    for front in (1, -1):
        z = front * 0.027
        for x, y0, y1, width in ((0.0, 0.46, 0.66, 0.070), (0.0, 1.14, 1.22, 0.055)):
            corners = [(x - width, y0, z), (x + width, y0, z), (x + width, y1, z), (x - width, y1, z)]
            model.add(corners, [(0, 0, front)] * 4, [(0, 1, 2), (0, 2, 3)], dark, 0.15, METAL, np.array([(0, 0), (1, 0), (1, 1), (0, 1)], float))
            for bx in (-0.8, 0.8):
                for by in (0.12, 0.88):
                    points, normals, faces, uv = ball((x + bx * width, y0 + (y1 - y0) * by, z), (0.0095, 0.0095, 0.007), 12, 8)
                    model.add(points, normals, faces, GOLD, 0, METAL, uv)
        signs = [[(-0.03, 0.72), (0.03, 0.76), (-0.03, 0.80)], [(0.03, 0.84), (-0.03, 0.84), (0.0, 0.90), (0.03, 0.84)], [(-0.03, 0.94), (0.0, 1.00), (0.03, 0.94)], [(0.0, 0.97), (0.0, 1.07)], [(-0.03, 1.04), (0.03, 1.04)]]
        for sign in signs:
            line = np.array([np.asarray(a) + (np.asarray(b) - a) * k for a, b in zip(sign, sign[1:]) for k in np.linspace(0, 1, 6)])
            points, normals, faces, uv = tube(np.column_stack([line, np.full(len(line), front * 0.026)]), np.full(len(line), 0.0062), 8)
            model.add(points, normals, faces, (1, 1, 1), 1, LIGHT, uv)
    # Guard: a heavy bar with caps
    for side in (-1, 1):
        points, normals, faces, uv = tube(np.array([(side * x, 0.385, 0) for x in np.linspace(0, 0.20, 8)]), np.full(8, 0.034), 6)
        model.add(points * (1, 1, 1), normals, faces, dark, 0.15, METAL, uv)
        points, normals, faces, uv = ball((side * 0.205, 0.385, 0), (0.030, 0.045, 0.045), 20, 13)
        model.add(points, normals, faces, GOLD, 0, METAL, uv)
    turned(model, [(0.0, 0.330), (0.050, 0.336), (0.062, 0.360), (0.062, 0.412), (0.050, 0.436), (0.0, 0.440)], dark, 0.15, METAL, 0.8, 49, 18)
    for front in (1, -1):
        gem_ball(model, (0, 0.386, front * 0.046), 0.030, (1, 1, 1), 1)
    grip(model, 0.030, 0.340, 0.0400, (0.93, 0.90, 0.86), 0, WRAP)
    # Loose ends of the bandage
    for shift, far in ((0.01, 0.13), (-0.012, 0.09)):
        line = smooth_line([(0.038, 0.060, shift), (0.075, 0.020, shift * 2), (0.070 + far * 0.3, -0.060, shift * 3), (0.060 + far, -0.150, shift * 5)], 22)
        left, right = line + (0, 0, 0.014), line - (0, 0, 0.014)
        for hint in (1, -1):
            strip(model, left, right, np.array((hint, hint * 0.3, 0.0)), (0.93, 0.90, 0.86), 0, ROPE, 0.0, 1.0)
    turned(model, [(0.0, -0.030), (0.034, -0.026), (0.050, -0.004), (0.048, 0.024), (0.036, 0.036)], GOLD, 0, METAL, 0.9, 6)
    return model


def angel_sword():
    """A bright blade between two wings, with a ring of light around it."""
    model = Model()
    t = np.linspace(0, 1, 60)
    # Slim at the guard, wider in the upper third, a long tip
    half = (0.044 + 0.026 * np.exp(-((t - 0.62) / 0.20) ** 2)) * np.sqrt(np.clip(1 - np.clip((t - 0.66) / 0.34, 0, 1) ** 1.7, 0, 1))
    blade(model, np.stack([t * 0, 0.45 + 1.06 * t], 1), half + 0.0005, half + 0.0005, 0.030 * (1 - 0.5 * t), 0.44, (0.97, 0.97, 1.0), 0.06, BLADE, (1.0, 0.95, 0.82), None, 2)
    for front in (1, -1):
        points, normals, faces, uv = tube(np.stack([t * 0, 0.46 + 0.80 * t, np.full(60, front * 0.0125)], 1), 0.0075 * np.sin(np.pi * np.clip(t, 0.02, 0.98)) ** 0.5, 8)
        model.add(points, normals, faces, (1, 1, 1), 1, LIGHT, uv)
    points, normals, faces, uv = tube(np.stack([t * 0, 0.42 + 1.14 * t, t * 0], 1), 0.135 * np.sin(np.pi * np.clip(t, 0.03, 0.97)) ** 0.6, 16)
    model.add(points * (1, 1, 0.5), normals, faces, (1, 1, 1), 1, AURA, uv)
    # Wings as the guard
    wing = feather_wing()
    for part, side in ((wing, 1), (wing.mirrored(), -1)):
        for points, normals, faces, color, tint, material, uv, extra in part.parts:
            points = points * (0.245, 0.245, 0.14)
            spin = lambda v: rotate(v, 2, side * 0.18)
            model.add(spin(points) + (side * 0.020, 0.375, 0), spin(normals), faces, np.clip(color * 1.05, 0, 1), tint * 0.25, material, uv, extra)
    # Halo around the blade
    points, normals, faces, uv = torus(0.120, 0.0085, 0, 73, 10)
    turn = lambda v: rotate(rotate(v, 0, 0.30), 2, 0.12)
    model.add(turn(points) + (0, 0.620, 0), turn(normals), faces, (1.0, 0.94, 0.70), 0.45, LIGHT, uv)
    turned(model, [(0.0, 0.318), (0.036, 0.324), (0.058, 0.352), (0.060, 0.392), (0.044, 0.436), (0.022, 0.470), (0.0, 0.474)], GOLD, 0, METAL, 0.72, 49, 26)
    for front in (1, -1):
        gem_ball(model, (0, 0.376, front * 0.038), 0.034, (1, 1, 1), 1)
        points, normals, faces, uv = torus(0.038, 0.0062, 0, 33, 9)
        flat = lambda v: rotate(v, 0, np.pi / 2)
        model.add(flat(points) + (0, 0.376, front * 0.040), flat(normals), faces, GOLD, 0, METAL, uv)
    grip(model, 0.070, 0.325, 0.0320, (0.98, 0.97, 0.95), 0.10, VELVET)
    spiral = np.linspace(0, 1, 120)
    a = spiral * TAU * 5
    points, normals, faces, uv = tube(np.stack([np.cos(a) * 0.0345, 0.078 + spiral * 0.235, np.sin(a) * 0.0345 * 0.72], 1), np.full(120, 0.0042), 6)
    model.add(points, normals, faces, GOLD, 0, METAL, uv)
    turned(model, [(0.0, 0.010), (0.026, 0.014), (0.040, 0.036), (0.036, 0.062), (0.030, 0.076)], GOLD, 0, METAL, 0.85, 41, 18)
    points, normals, faces, uv = ball((0, -0.012, 0), 0.034, 24, 16)
    model.add(points, normals, faces, (1.0, 0.97, 0.94), 0, PEARL, uv)
    return model


def storm_blade():
    """A bolt of lightning held by broken plates."""
    model = Model()
    bolt = [(0.0, 0.42), (-0.055, 0.66), (0.030, 0.68), (-0.030, 0.96), (0.062, 0.97), (0.0, 1.22), (0.060, 1.24), (0.045, 1.54)]
    # The bolt itself is a zigzag with sharp corners: every piece has its own straight line
    for a, b in zip(bolt, bolt[1:]):
        line = np.linspace(np.asarray(a), np.asarray(b), 8)
        share = (line[:, 1] - 0.42) / 1.12
        points, normals, faces, uv = tube(np.column_stack([line, line[:, 0] * 0]), 0.030 * (1 - 0.70 * share), 10)
        model.add(points, normals, faces, (1, 1, 1), 1, PLASMA, uv)
    rng = np.random.default_rng(21)
    for i in range(7):
        y = 0.52 + i * 0.14
        x = np.interp(y, [q[1] for q in bolt], [q[0] for q in bolt])
        side = 1 if i % 2 else -1
        line = [(x, y)]
        for k in range(3):
            line.append((line[-1][0] + side * rng.uniform(0.018, 0.045), line[-1][1] + rng.uniform(0.01, 0.055)))
        line = np.array([np.asarray(a) + (np.asarray(b) - a) * k for a, b in zip(line, line[1:]) for k in np.linspace(0, 1, 5)])
        points, normals, faces, uv = tube(np.column_stack([line, np.linspace(0, rng.uniform(-0.05, 0.05), len(line))]), np.linspace(0.0085, 0.0010, len(line)), 7)
        model.add(points, normals, faces, (1, 1, 1), 1, LIGHT, uv)
    t = np.linspace(0, 1, 30)
    points, normals, faces, uv = tube(np.stack([0.02 * np.sin(t * 9), 0.40 + 1.18 * t, t * 0], 1), 0.155 * np.sin(np.pi * np.clip(t, 0.03, 0.97)) ** 0.6, 16)
    model.add(points * (1, 1, 0.55), normals, faces, (1, 1, 1), 1, AURA, uv)
    # Plates of dark metal float on both sides of it
    steel = (0.30, 0.34, 0.44)
    for side in (-1, 1):
        for y, height, far, width in ((0.50, 0.24, 0.088, 0.034), (0.78, 0.22, 0.086, 0.031), (1.04, 0.18, 0.082, 0.026), (1.25, 0.13, 0.078, 0.020)):
            x = side * far
            slab(model, [(x - side * width * 0.7, y), (x + side * width * 0.8, y + height * 0.22), (x + side * width, y + height * 0.62), (x - side * width * 0.1, y + height), (x - side * width * 0.9, y + height * 0.60)],
                 0.028, steel, 0.12, METAL, 0.24, (0.72, 0.78, 0.90))
    # Guard: a claw that holds the bolt
    for side in (-1, 1):
        tube_of(model, [(side * 0.02, 0.350, 0), (side * 0.11, 0.330, 0), (side * 0.175, 0.385, 0), (side * 0.150, 0.480, 0)], (0.030, 0.027, 0.019, 0.002), steel, 0.12, METAL, 10)
        tube_of(model, [(side * 0.02, 0.345, 0), (side * 0.13, 0.270, 0), (side * 0.215, 0.290, 0)], (0.022, 0.016, 0.001), steel, 0.12, METAL, 9)
    for front in (1, -1):
        tube_of(model, [(0, 0.350, front * 0.02), (0, 0.370, front * 0.070), (0, 0.450, front * 0.055)], (0.022, 0.018, 0.001), steel, 0.12, METAL, 9)
    turned(model, [(0.0, 0.308), (0.040, 0.314), (0.060, 0.345), (0.055, 0.384), (0.032, 0.408), (0.0, 0.412)], steel, 0.12, METAL, 0.8, 49, 20)
    for y in (0.325, 0.398):
        points, normals, faces, uv = torus(0.050 if y < 0.35 else 0.042, 0.0048, y, 41, 8)
        model.add(points * (1, 1, 0.8), normals, faces, (1, 1, 1), 1, LIGHT, uv)
    grip(model, 0.060, 0.320, 0.0330, (0.15, 0.17, 0.24), 0.15, CANDY)
    for y in np.linspace(0.085, 0.295, 6):
        points, normals, faces, uv = torus(0.0345, 0.0062, y, 33, 8)
        model.add(points * (1, 1, 0.76), normals, faces, steel, 0.12, METAL, uv)
    turned(model, [(0.024, 0.066), (0.040, 0.050), (0.040, 0.030), (0.020, 0.014), (0.0, 0.010)], steel, 0.12, METAL, 0.85, 41, 14)
    gem_ball(model, (0, -0.014, 0), 0.034, (1, 1, 1), 1, 6)
    return model


def war_axe():
    """A double axe with burning edges."""
    model = Model()
    line = smooth_line([(0.0, -0.06, 0), (0.008, 0.40, 0), (-0.006, 0.85, 0), (0.0, 1.40, 0)], 46)
    points, normals, faces, uv = tube(line, 0.0285 * (1 + 0.07 * np.sin(np.linspace(0, 8 * np.pi, 46))), 14)
    model.add(points, normals, faces, (0.34, 0.22, 0.16), 0, CANDY, uv)
    metal, edge = (0.28, 0.27, 0.33), (0.90, 0.93, 1.0)
    for side in (-1, 1):
        # One half of the head: narrow at the shaft, a wide bow outside
        a = np.linspace(-1.0, 1.0, 26)
        bow = np.stack([side * (0.110 + 0.235 * np.cos(a * 0.92)), 1.16 + 0.315 * np.sin(a * 1.15)], 1)
        top = np.array([(side * 0.150, 1.300), (side * 0.085, 1.235), (side * 0.030, 1.225)])
        low = np.array([(side * 0.030, 1.085), (side * 0.085, 1.075), (side * 0.150, 1.015)])
        slab(model, np.concatenate([bow, top, low]), 0.058, metal, 0.10, METAL, 0.17, edge, (side * 0.155, 1.16))
        for front in (1, -1):
            inner = np.stack([side * (0.085 + 0.190 * np.cos(a * 0.92)), 1.16 + 0.235 * np.sin(a * 1.15), np.full(26, front * 0.030)], 1)
            points, normals, faces, uv = tube(inner, 0.0062 * np.ones(26), 7)
            model.add(points, normals, faces, (1, 1, 1), 1, LIGHT, uv)
            gem_ball(model, (side * 0.125, 1.16, front * 0.026), 0.024, (1, 1, 1), 1)
            for k in (-1, 1):
                tube_of(model, [(side * 0.150, 1.16 + k * 0.030, front * 0.030), (side * 0.200, 1.16 + k * 0.075, front * 0.030), (side * 0.185, 1.16 + k * 0.130, front * 0.029)], (0.007, 0.006, 0.001), GOLD, 0, METAL, 7)
    turned(model, [(0.0, 1.030), (0.040, 1.036), (0.052, 1.070), (0.046, 1.160), (0.052, 1.250), (0.040, 1.284), (0.0, 1.290)], metal, 0.10, METAL, 1, 49, 24)
    for y in (1.055, 1.265, 0.475, 0.075):
        points, normals, faces, uv = torus(0.050 if y > 1 else 0.034, 0.0085, y, 41, 9)
        model.add(points, normals, faces, GOLD, 0, METAL, uv)
    tube_of(model, [(0, 1.27, 0), (0, 1.42, 0), (0, 1.56, 0)], (0.032, 0.022, 0.001), edge, 0, METAL, 6)
    grip(model, 0.090, 0.460, 0.0350, (0.40, 0.16, 0.14), 0.15, WRAP, 16, 1.0)
    turned(model, [(0.0, -0.105), (0.020, -0.095), (0.042, -0.065), (0.040, -0.030), (0.028, -0.014)], metal, 0.10, METAL, 1, 41, 16)
    gem_ball(model, (0, -0.110, 0), 0.026, (1, 1, 1), 1)
    return model


def twin_blade():
    """Two curved blades on one handle."""
    model = Model()
    t = np.linspace(0, 1, 50)
    tip = np.clip((t - 0.90) / 0.10, 0, 1)
    edge, back = 0.056 * (1 - 0.15 * t + 0.30 * t ** 3) * (1 - tip ** 1.6), 0.028 * (1 - 0.2 * t) * (1 - tip ** 2.4 * 0.95)
    for way in (1, -1):
        part = Model()
        blade(part, np.stack([0.190 * t ** 2, 0.345 + 0.80 * t], 1), back + 0.001, edge + 0.001, 0.024 * (1 - 0.4 * t), 0.46, (0.20, 0.20, 0.26), 0.10, LAVA, STEEL, BLADE, 1)
        turned(part, [(0.0, 0.265), (0.040, 0.272), (0.056, 0.300), (0.050, 0.345), (0.030, 0.372), (0.0, 0.376)], GOLD, 0, METAL, 0.66, 49, 20)
        for front in (1, -1):
            gem_ball(part, (0, 0.316, front * 0.032), 0.028, (1, 1, 1), 1)
        for side in (-1, 1):
            tube_of(part, [(side * 0.03, 0.305, 0), (side * 0.095, 0.300, 0), (side * 0.140, 0.345 + 0.03 * side, 0), (side * 0.130, 0.420, 0)], (0.020, 0.018, 0.012, 0.001), GOLD, 0, METAL, 9)
        spin = (lambda v: v) if way == 1 else (lambda v: v * (-1, -1, 1))
        for points, normals, faces, color, tint, material, uv, extra in part.parts:
            # The middle of the handle is where the hand holds it.
            model.add(spin(points) + (0, 0.215, 0), spin(normals), faces, color, tint, material, uv, extra)
    grip(model, -0.060, 0.490, 0.0340, (0.15, 0.14, 0.19), 0.20, WRAP)
    for y in (0.085, 0.345):
        points, normals, faces, uv = torus(0.0385, 0.0060, y, 37, 8)
        model.add(points * (1, 1, 0.76), normals, faces, (1, 1, 1), 1, LIGHT, uv)
    return model


MODELS = {shape.__name__: shape for shape in (heart, star, crystal, snowflake, petal, bubble, cube, ghost, flame, planet, planet_ring, feather_wing, dragon_wing,
                                             crown, horns, cat_ears, halo, straw_hat, wizard_hat,
                                             katana, royal_sword, nova_blade, dragon_sword, ice_sword, laser_sword, scythe, blossom_sword,
                                             demon_sword, buster_sword, angel_sword, storm_blade, war_axe, twin_blade, orbit_ring, coin, fire)}
MODELS['heart_small'] = lambda: heart(29, 6)
MODELS['star_small'] = lambda: star(3, 6)
MODELS['bubble_small'] = lambda: bubble(17, 10)
MODELS['snowflake_small'] = lambda: snowflake(True)
MODELS['petal_small'] = lambda: petal(11, 9)
MODELS['cube_small'] = lambda: cube(160)
MODELS['ghost_small'] = lambda: ghost(900)
MODELS['feather_wing_right'] = lambda: feather_wing().mirrored()
MODELS['dragon_wing_right'] = lambda: dragon_wing().mirrored()

if __name__ == '__main__':
    folder = pathlib.Path(sys.argv[1])
    folder.mkdir(parents=True, exist_ok=True)
    for name in sys.argv[2:] or MODELS:
        vertices, triangles = MODELS[name]().write(folder / (name + '.mesh'))
        print(f'{name}: {vertices} vertices, {triangles} triangles')
