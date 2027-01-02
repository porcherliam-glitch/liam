"""More 3D models of the NOVA Client: hats, companions and wings. Everything is shaped here by formulas, nothing is imported.

Needs the same packages as build_models.py and uses its helpers and its file format.
Usage: python more_models.py <output folder> [model names]
"""
import pathlib
import sys

import numpy as np

from build_models import (AURA, BUBBLE, CANDY, FEATHER, FUR, GEM, GOLD, LIGHT, MEMBRANE, METAL, MOUTH, STEEL, TAU, VELVET, Model, arm_line, ball, beads, bend, ellipsoid, face,
                          faceted, feather, grid_faces, jewel, lathe, leaf, length, outwards, petal, rotate, round_cone_chain, sculpt, sheet_normals, smooth_min, smoothstep, torus, tube)

WHITE = (1, 1, 1)
CREAM = np.array((1.0, 0.95, 0.84))
ORANGE = (1.0, 0.55, 0.12)


def oval(model, center, size, color, tint=0.0, material=CANDY, turn=None, columns=20, rows=13, extra=0):
    """An ellipsoid that may be turned around the three axes."""
    points, normals, faces, uv = ball((0, 0, 0), size, columns, rows)
    for axis, angle in turn or ():
        points, normals = rotate(points, axis, angle), rotate(normals, axis, angle)
    return model.add(points + np.asarray(center, float), normals, faces, color, tint, material, uv, extra)


def pipe(model, points, radii, color, tint=0.0, material=CANDY, count=24, sides=10, extra=0):
    line = bend(points, count)
    thick = np.interp(np.linspace(0, 1, count), np.linspace(0, 1, len(radii)), radii)
    vertices, normals, faces, uv = tube(line, thick, sides)
    return model.add(vertices, normals, faces, color, tint, material, uv, extra)


def both_sides(model):
    result = Model()
    result.parts = model.parts + model.mirrored().parts
    return result


# ---------------------------------------------------------------- hats. y = 0 is the top of the head, 1 unit = half the width of the head, +z is the face

def santa_hat():
    model = Model()
    line = bend([(0, -0.12, 0), (0, 0.30, -0.02), (0.05, 0.74, -0.10), (0.24, 1.10, -0.20), (0.62, 1.24, -0.26), (1.00, 1.02, -0.26), (1.20, 0.62, -0.22)], 72)
    t = np.linspace(0, 1, 72)
    radii = 1.07 * (1 - t) ** 0.80 * (1 - 0.10 * np.sin(np.pi * np.clip(t * 1.4, 0, 1))) + 0.055
    for at, depth in ((0.44, 0.09), (0.58, 0.10), (0.72, 0.08)):
        radii = radii * (1 - depth * np.exp(-((t - at) / 0.025) ** 2)) * (1 + depth * 0.7 * np.exp(-((t - at - 0.05) / 0.032) ** 2))
    points, normals, faces, uv = tube(line, radii, 56)
    model.add(points, normals, faces, (0.84, 0.06, 0.10), 0, VELVET, uv)
    points, normals, faces, uv = torus(1.10, 0.235, 0.02, 73, 15, 0.95)
    model.add(points, normals, faces, (1.0, 0.99, 0.97), 0, FUR, uv, 0.75)
    oval(model, line[-1] + (0.02, -0.10, 0), 0.25, (1.0, 0.99, 0.97), 0, FUR, columns=26, rows=17, extra=0.95)
    # A golden star holds the fold
    oval(model, (0.70, 1.03, 0.0), (0.085, 0.085, 0.085), GOLD, 0, METAL)
    return model


def top_hat():
    model = Model()
    cloth = (0.085, 0.080, 0.115)
    crown_line = bend([(0.945, -0.02), (0.925, 0.25), (0.935, 0.70), (0.99, 1.15), (1.055, 1.42), (1.050, 1.475), (0.99, 1.500), (0.55, 1.485), (0.0, 1.480)], 60)
    points, normals, faces, uv = lathe(crown_line, 97)
    model.add(points, outwards(points, normals, 0.6), faces, cloth, 0, VELVET, uv)
    r = np.concatenate([np.linspace(0.93, 1.60, 14), 1.60 + 0.045 * np.sin(np.linspace(0, np.pi, 9)[1:-1]), np.linspace(1.60, 0.93, 14)])
    y = np.concatenate([np.full(14, 0.045), 0.045 * np.cos(np.linspace(0, np.pi, 9)[1:-1]), np.full(14, -0.045)])

    def curl(radius, height, a):
        out = smoothstep(0.95, 1.65, radius)
        return radius * (1 - 0.06 * out * np.cos(a) ** 2), height + out * (0.24 * np.cos(a) ** 2 - 0.10 * np.sin(a) ** 2)
    points, normals, faces, uv = lathe(np.stack([r, y], 1), 129, curl)
    up = np.repeat(np.concatenate([np.ones(17), np.zeros(1), -np.ones(17)]), 129)
    normals[normals[:, 1] * up < 0] *= -1
    model.add(points, normals, faces, cloth, 0, VELVET, uv)
    band = bend([(0.945, 0.05), (0.965, 0.08), (0.962, 0.24), (0.958, 0.38), (0.935, 0.41)], 12)
    points, normals, faces, uv = lathe(band, 97)
    model.add(points, outwards(points, normals, 0.2), faces, WHITE, 1, VELVET, uv)
    for height in (0.068, 0.392):
        points, normals, faces, uv = torus(0.962, 0.014, height, 97, 8)
        model.add(points, normals, faces, GOLD, 0, METAL, uv)
    jewel(model, np.pi / 2 - 0.9, 0.965, 0.23, (0.150, 0.150), WHITE, 1, 8, 0.0)
    # Two long feathers behind the stone
    plume = Model()
    feather(plume, np.array((0, 0.12, 0)), 1.25, 1.35, 0.150, -0.55, 0.20, 0.0, np.array(WHITE), 1, 0)
    feather(plume, np.array((0, 0.10, 0.03)), 1.00, 1.02, 0.130, -0.60, 0.24, 0.03, np.array(WHITE), 0.15, 1)
    for points, normals, faces, color, tint, material, uv, extra in plume.parts:
        for axis, angle in ((1, 0.95),):
            points, normals = rotate(points, axis, angle), rotate(normals, axis, angle)
        model.add(points + (0.66, 0.12, 0.72), normals, faces, color, tint, material, uv, extra)
    return model


def bunny_ears():
    rows, columns = 40, 21
    t = np.linspace(0, 1, rows)
    s = np.linspace(-1, 1, columns)

    def ear(fold):
        """A long cup along a line; fold bends its upper half forwards."""
        angle = np.cumsum(np.concatenate([[0], np.diff(t) * fold * 6.4 * np.exp(-((t[1:] - 0.52) / 0.09) ** 2)]))
        step = 2.05 / (rows - 1)
        y = np.concatenate([[0], np.cumsum(np.cos(angle[1:]) * step)])
        z = np.concatenate([[0], np.cumsum(np.sin(angle[1:]) * step)])
        half = 0.355 * np.sin(np.pi * (0.10 + 0.90 * t) ** 0.78) ** 0.62 + 0.012
        model = Model()

        def sheet(shrink, lift):
            roll = s[None] * (1.35 - 0.55 * t[:, None])
            width = half[:, None] * shrink
            x = np.sin(roll) * width / np.sin(np.minimum(1.35 - 0.55 * t[:, None], 1.5))
            forward = (1 - np.cos(roll)) * width * 1.05 + lift * np.sin(np.pi * t[:, None]) ** 0.5
            along = (t[:, None] * (1 - (1 - shrink) * 0.5)) * 0 + y[:, None]
            points = np.stack(np.broadcast_arrays(x, along - np.sin(angle)[:, None] * forward, z[:, None] + np.cos(angle)[:, None] * forward), -1).reshape(-1, 3)
            return points, sheet_normals(points, rows, columns), np.stack(np.broadcast_arrays(t[:, None], s[None]), -1).reshape(-1, 2)
        points, normals, uv = sheet(1.0, 0.0)
        ahead = np.repeat(np.stack([np.zeros(rows), -np.sin(angle), np.cos(angle)], 1), columns, 0)
        normals[(normals * ahead).sum(1) > 0] *= -1
        model.add(points, normals, grid_faces(rows, columns), WHITE, 0.55, FUR, uv, 0.9)
        outline = points.reshape(rows, columns, 3)
        edge = np.concatenate([outline[:, 0], outline[::-1, -1][1:]])
        pipe(model, edge[::3], 0.060 * np.sin(np.linspace(0.45, np.pi - 0.45, 20)) ** 0.25, WHITE, 0.55, FUR, 80, 12, 0.75)
        points, normals, uv = sheet(0.86, 0.045)
        normals[(normals * ahead).sum(1) < 0] *= -1
        rim = smoothstep(0.45, 1.0, np.abs(uv[:, 1]))[:, None]
        model.add(points, normals, grid_faces(rows, columns), (1 - rim) * np.array((0.96, 0.46, 0.58)) + rim * np.array((1.0, 0.78, 0.84)), 0, VELVET, uv)
        return model
    result = Model()
    for side, fold in ((-1, 0.0), (1, 1.0)):
        for points, normals, faces, color, tint, material, uv, extra in ear(fold).parts:
            lean = -side * 0.17
            points, normals = rotate(rotate(points, 0, -0.10), 2, lean), rotate(rotate(normals, 0, -0.10), 2, lean)
            result.add(points + (side * 0.46, -0.08, -0.05), normals, faces, color, tint, material, uv, extra)
    # A bow in the chosen color between the ears
    for side in (-1, 1):
        oval(result, (side * 0.19, 0.02, 0.50), (0.20, 0.135, 0.075), WHITE, 1, VELVET, ((2, side * 0.35),))
    oval(result, (0, 0.02, 0.53), 0.075, WHITE, 1, CANDY)
    return result


def headphones():
    model = Model()
    black, silver = (0.085, 0.085, 0.11), (0.72, 0.75, 0.82)
    a = np.linspace(0.02, np.pi - 0.02, 60)
    arc = np.stack([1.20 * np.cos(a), -0.86 + 1.10 * np.sin(a), a * 0], 1)
    points, normals, faces, uv = tube(arc, np.full(60, 0.085), 16)
    model.add(points * (1, 1, 1.9), normals / (1, 1, 1.9), faces, black, 0, CANDY, uv)
    # A line of light along the top, and a soft pad below it
    line = np.stack([1.29 * np.cos(a[6:-6]), -0.86 + 1.19 * np.sin(a[6:-6]), a[6:-6] * 0], 1)
    points, normals, faces, uv = tube(line, np.full(48, 0.020), 8)
    model.add(points, normals, faces, WHITE, 1, LIGHT, uv)
    pad = np.stack([1.11 * np.cos(a[14:-14]), -0.86 + 1.02 * np.sin(a[14:-14]), a[14:-14] * 0], 1)
    points, normals, faces, uv = tube(pad, 0.088 * np.sin(np.linspace(0.3, np.pi - 0.3, 32)) ** 0.4, 14)
    model.add(points * (1, 1, 1.9), normals / (1, 1, 1.9), faces, (0.17, 0.16, 0.20), 0, VELVET, uv)
    cup = Model()

    def turned(profile, color, tint, material, extra=0):
        points, normals, faces, uv = lathe(np.asarray(profile, float), 65)
        normals = outwards(points, normals, np.mean([p[1] for p in profile]) - 0.10)
        # The axis of the cup points sideways
        cup.add(rotate(points, 2, -np.pi / 2), rotate(normals, 2, -np.pi / 2), faces, color, tint, material, uv, extra)
    turned(bend([(0.50, 0.00), (0.52, 0.06), (0.50, 0.19), (0.42, 0.27), (0.30, 0.30)], 24), black, 0, CANDY)
    turned(bend([(0.305, 0.290), (0.30, 0.315), (0.15, 0.325), (0.0, 0.325)], 12), silver, 0, METAL)
    for radius, thick, height in ((0.375, 0.030, 0.290), (0.520, 0.016, 0.085)):
        points, normals, faces, uv = torus(radius, thick, height, 65, 10)
        cup.add(rotate(points, 2, -np.pi / 2), rotate(normals, 2, -np.pi / 2), faces, WHITE, 1, LIGHT, uv)
    points, normals, faces, uv = torus(0.345, 0.135, -0.04, 65, 14)
    cup.add(rotate(points, 2, -np.pi / 2), rotate(normals, 2, -np.pi / 2), faces, (0.20, 0.19, 0.24), 0, VELVET, uv)
    # A small lightning sign of light on the cup
    for start, end in (((0.06, 0.15), (-0.06, 0.0)), ((-0.06, 0.0), (0.06, 0.0)), ((0.06, 0.0), (-0.06, -0.15))):
        pipe(cup, [(0.335, start[1], start[0]), (0.335, (start[1] + end[1]) / 2, (start[0] + end[0]) / 2), (0.335, end[1], end[0])], [0.016, 0.016, 0.016], WHITE, 1, LIGHT, 5, 8)
    for points, normals, faces, color, tint, material, uv, extra in both_sides(cup).parts:
        side = np.sign(points[:, 0].mean())
        model.add(points + (side * 1.06, -0.98, 0), normals, faces, color, tint, material, uv, extra)
    # Microphone
    pipe(model, [(-1.22, -1.20, 0.20), (-1.20, -1.46, 0.62), (-0.96, -1.62, 1.04), (-0.62, -1.64, 1.24)], [0.030, 0.027, 0.027], black, 0, CANDY, 30, 10)
    oval(model, (-0.56, -1.64, 1.26), (0.105, 0.075, 0.075), (0.15, 0.15, 0.18), 0, VELVET)
    points, normals, faces, uv = torus(0.075, 0.012, 0, 25, 8)
    model.add(rotate(points, 2, np.pi / 2) + (-0.66, -1.64, 1.235), rotate(normals, 2, np.pi / 2), faces, WHITE, 1, LIGHT, uv)
    return model


def viking_helmet():
    model = Model()
    dome = bend([(1.150, -0.62), (1.155, -0.30), (1.08, 0.06), (0.86, 0.38), (0.50, 0.58), (0.16, 0.66), (0.0, 0.67)], 44)
    points, normals, faces, uv = lathe(dome, 97)
    model.add(points, outwards(points, normals, -0.4), faces, STEEL, 0, METAL, uv)
    band = bend([(1.160, -0.66), (1.215, -0.63), (1.225, -0.50), (1.215, -0.37), (1.165, -0.34)], 14)
    points, normals, faces, uv = lathe(band, 97)
    model.add(points, outwards(points, normals, -0.5), faces, GOLD, 0, METAL, uv)
    beads(model, 20, 1.222, -0.50, 0.042, STEEL, 0, METAL)
    # Two straps of gold that cross on the top
    for turn in (0, np.pi / 2):
        for shift in (0.0,):
            a = np.linspace(-1, 1, 60)
            line = np.stack([np.interp(np.abs(a), np.linspace(0, 1, 44), dome[::-1, 0]) * np.sign(a) * 1.015, np.interp(np.abs(a), np.linspace(0, 1, 44), dome[::-1, 1]) + 0.012, a * 0 + shift], 1)
            points, normals, faces, uv = tube(line, np.full(60, 0.040), 12)
            points, normals = points * (1, 1, 2.6), normals / (1, 1, 2.6)
            model.add(rotate(points, 1, turn), rotate(normals, 1, turn), faces, GOLD, 0, METAL, uv)
    oval(model, (0, 0.70, 0), (0.15, 0.10, 0.15), GOLD, 0, METAL)
    jewel(model, np.pi / 2, 1.215, -0.34, (0.150, 0.170), WHITE, 1, 8, 0.0)
    # Nose guard
    pipe(model, [(0, -0.60, 1.19), (0, -0.88, 1.24), (0, -1.18, 1.25)], [0.115, 0.095, 0.050], GOLD, 0, METAL, 16, 12)
    horn = Model()
    line = [(1.02, -0.06, 0), (1.42, 0.00, 0.02), (1.78, 0.24, 0.05), (1.96, 0.66, 0.09), (1.90, 1.12, 0.14)]
    pipe(horn, line, [0.255, 0.245, 0.205, 0.145, 0.082, 0.008], (0.95, 0.89, 0.76), 0, CANDY, 48, 22)
    path = bend(line, 48)
    for at, thick, size in ((6, 0.050, 1.07), (13, 0.028, 1.05), (34, 0.030, 1.08)):
        direction = path[at + 1] - path[at - 1]
        direction /= np.linalg.norm(direction)
        radius = np.interp(at / 47, np.linspace(0, 1, 6), [0.255, 0.245, 0.205, 0.145, 0.082, 0.008])
        points, normals, faces, uv = torus(radius * size, thick, 0, 41, 10)
        side = np.cross((0, 0, 1.0), direction)
        side /= np.linalg.norm(side)
        basis = np.stack([side, direction, np.cross(side, direction)], 0)
        horn.add(points @ basis + path[at], normals @ basis, faces, GOLD, 0, METAL, uv)
    model.parts += both_sides(horn).parts
    return model


def mushroom_hat():
    model = Model()
    profile = bend([(0.0, 1.16), (0.42, 1.11), (0.92, 0.88), (1.34, 0.44), (1.56, -0.02), (1.58, -0.18), (1.48, -0.27), (1.30, -0.25)], 60)
    points, normals, faces, uv = lathe(profile, 97)
    model.add(points, outwards(points, normals, 0.1), faces, WHITE, 1, CANDY, uv)
    # Gills
    gills = bend([(1.50, -0.25), (1.20, -0.16), (0.80, -0.06), (0.30, -0.02)], 16)
    waves = lambda radius, height, a: (radius, height + 0.022 * np.sin(a * 44) * smoothstep(0.3, 1.2, radius))
    points, normals, faces, uv = lathe(gills, 265, waves)
    normals[normals[:, 1] > 0] *= -1
    model.add(points, normals, faces, CREAM, 0, VELVET, uv)
    along = np.linspace(0, 1, 60)
    spots = [(0.02, 0.0, 0.30), (0.30, 0.5, 0.20), (0.33, 1.75, 0.235), (0.29, 2.9, 0.19), (0.34, 4.1, 0.23), (0.30, 5.3, 0.205), (0.55, 0.0, 0.19), (0.58, 1.1, 0.235), (0.54, 2.3, 0.185),
             (0.58, 3.45, 0.23), (0.55, 4.6, 0.19), (0.57, 5.75, 0.215), (0.74, 0.55, 0.12), (0.75, 1.75, 0.13), (0.74, 2.9, 0.125), (0.75, 4.05, 0.12), (0.74, 5.2, 0.13)]
    for at, a, size in spots:
        r, y = np.interp(at, along, profile[:, 0]), np.interp(at, along, profile[:, 1])
        dr, dy = np.interp(at + 0.02, along, profile[:, 0]) - r, np.interp(at + 0.02, along, profile[:, 1]) - y
        out = np.array((-dy * np.cos(a), dr, -dy * np.sin(a)))
        out /= np.linalg.norm(out)
        center = np.array((np.cos(a) * r, y, np.sin(a) * r))
        side = np.cross(out, (-np.sin(a), 0.0, np.cos(a)))
        side /= np.linalg.norm(side)
        basis = np.stack([side, out, np.cross(side, out)], 0)
        points, normals, faces, uv = ball((0, 0, 0), (size, size * 0.30, size), 22, 12)
        model.add(points @ basis + center, normals @ basis, faces, (1.0, 0.985, 0.96), 0, CANDY, uv)
    return model


def flower_crown():
    model = Model()
    rng = np.random.default_rng(4)
    a = np.linspace(0, TAU, 129)
    for phase, color in ((0, (0.24, 0.42, 0.18)), (TAU / 3, (0.33, 0.52, 0.22)), (2 * TAU / 3, (0.38, 0.30, 0.16))):
        twist = a * 14 + phase
        line = np.stack([np.cos(a) * (1.13 + 0.045 * np.cos(twist)), -0.10 + 0.045 * np.sin(twist), np.sin(a) * (1.13 + 0.045 * np.cos(twist))], 1)
        points, normals, faces, uv = tube(line, np.full(129, 0.036), 8)
        model.add(points, normals, faces, color, 0, CANDY, uv)

    def outside(part, angle, height, lean, spin, reach=1.17):
        """Turns something that faces +z so that it sits on the ring and looks outwards."""
        for points, normals, faces, color, tint, material, uv, extra in part.parts:
            for axis, by in ((2, spin), (0, -lean), (1, np.pi / 2 - angle)):
                points, normals = rotate(points, axis, by), rotate(normals, axis, by)
            model.add(points + (np.cos(angle) * reach, height, np.sin(angle) * reach), normals, faces, color, tint, material, uv, extra)
    for i in range(26):
        sheet = Model()
        points, normals, faces, uv = leaf([(0, 0), (0.02, 0.16), (-0.01, 0.34)], [0.012, 0.075, 0.066, 0.004], 0.30, 9, 5)
        sheet.add(points, normals, faces, np.array((0.28, 0.55, 0.24)) * rng.uniform(0.85, 1.2), 0, CANDY, uv)
        outside(sheet, i * TAU / 26 + rng.uniform(-0.05, 0.05), -0.10 + rng.uniform(-0.05, 0.05), rng.uniform(0.2, 0.9), rng.uniform(-2.6, 2.6), 1.15)
    colors = [(WHITE, 1.0), ((1.0, 0.97, 0.98), 0.0), (WHITE, 0.55), ((1.0, 0.97, 0.98), 0.25)]
    for i in range(11):
        blossom = Model()
        size = (0.285, 0.215, 0.250, 0.200)[i % 4]
        color, tint = colors[i % 4]
        part = petal(9, 7)
        for k in range(5):
            for points, normals, faces, _, _, material, uv, extra in part.parts:
                points, normals = (points + (0, 0.95, 0)) * size * 0.5, normals
                points, normals = rotate(points, 0, 0.42), rotate(normals, 0, 0.42)
                blossom.add(rotate(points, 2, k * TAU / 5), rotate(normals, 2, k * TAU / 5), faces, color, tint, material, uv, extra)
        oval(blossom, (0, 0, 0.030), (size * 0.17, size * 0.17, size * 0.12), GOLD, 0, CANDY, columns=12, rows=8)
        for k in range(7):
            oval(blossom, (np.cos(k * TAU / 7) * size * 0.24, np.sin(k * TAU / 7) * size * 0.24, 0.065), size * 0.045, (1.0, 0.84, 0.35), 0, CANDY, columns=7, rows=5)
        outside(blossom, np.pi / 2 + (i - 5) * TAU / 11.5, -0.08 + 0.03 * (-1) ** i, 0.25, rng.uniform(0, 1.2), 1.24)
    return model


# ---------------------------------------------------------------- companions. They look towards +z and fit into a cube from -1 to 1

def smile(model, center, width, color=(0.30, 0.08, 0.14)):
    a = np.linspace(-1, 1, 11)
    pipe(model, [(center[0] + x * width, center[1] + 0.35 * width * x * x, center[2] - 0.25 * width * x * x) for x in (-1, -0.5, 0, 0.5, 1)], [0.011, 0.016, 0.016, 0.011], color, 0, MOUTH, 11, 7)


def duck():
    def field(p):
        body = ellipsoid(p, (0, -0.36, -0.06), (0.54, 0.42, 0.64))
        tail = round_cone_chain(p, [(0, -0.26, -0.50), (0, -0.10, -0.74), (0, 0.06, -0.88)], [0.26, 0.14, 0.05], 0.06, 10)
        head = length(p[0], p[1] - 0.34, p[2] - 0.24) - 0.375
        tuft = round_cone_chain(p, [(0, 0.66, 0.20), (0.02, 0.80, 0.10), (0.05, 0.84, -0.02)], [0.09, 0.055, 0.018], 0.04, 8)
        d = smooth_min(smooth_min(body, tail, 0.14), smooth_min(head, tuft, 0.05), 0.13)
        for side in (-1, 1):
            wing = ellipsoid((p[0] * side, p[1], p[2]), (0.52, -0.34, -0.10), (0.11, 0.25, 0.40))
            d = smooth_min(d, wing, 0.05)
        return d * 0.9
    points, normals, faces = sculpt(field, (-0.8, -0.9, -1.0), (0.8, 1.0, 0.8), 96, 4200)
    belly = smoothstep(-0.45, -0.75, points[:, 1])[:, None]
    model = Model().add(points, normals, faces, (1 - belly) * np.array((1.0, 0.80, 0.16)) + belly * np.array((1.0, 0.90, 0.48)), 0, CANDY)
    oval(model, (0, 0.285, 0.66), (0.215, 0.070, 0.190), ORANGE)
    oval(model, (0, 0.215, 0.62), (0.165, 0.050, 0.150), (0.90, 0.40, 0.08))
    face(model, 0.185, 0.445, 0.535, (0.066, 0.090, 0.045), 0.034)
    for side in (-1, 1):
        oval(model, (side * 0.235, -0.79, 0.10), (0.135, 0.040, 0.190), ORANGE, turn=((1, side * 0.3),))
        pipe(model, [(side * 0.22, -0.66, 0.0), (side * 0.23, -0.77, 0.02)], [0.045, 0.040], ORANGE, count=4)
        oval(model, (side * 0.30, 0.285, 0.475), (0.062, 0.040, 0.022), (1.0, 0.55, 0.45), turn=((1, side * 0.6),))
    # A little bow tie in the chosen color
    for side in (-1, 1):
        oval(model, (side * 0.13, 0.015, 0.455), (0.125, 0.085, 0.050), WHITE, 1, VELVET, ((2, side * 0.30),))
    return oval(model, (0, 0.015, 0.490), 0.048, WHITE, 1, CANDY)


def bee():
    points, normals, faces, uv = ball((0, 0, -0.06), (0.56, 0.53, 0.72), 64, 44)
    # Turned so that the poles are at the nose and the sting
    points, normals = rotate(points - (0, 0, -0.06), 0, np.pi / 2), rotate(normals, 0, np.pi / 2)
    points = points * (1, 0.53 / 0.72, 0.72 / 0.53) + (0, 0, -0.06)
    normals = normals / (1, 0.53 / 0.72, 0.72 / 0.53)
    stripe = smoothstep(-0.12, 0.12, np.sin((points[:, 2] - 0.02) * 11.5)) * smoothstep(0.34, 0.26, points[:, 2])
    color = (1 - stripe[:, None]) * np.array((1.0, 0.76, 0.14)) + stripe[:, None] * np.array((0.13, 0.085, 0.075))
    model = Model().add(points, normals, faces, color, 0, FUR, uv, 0.62)
    face(model, 0.215, 0.100, 0.600, (0.092, 0.126, 0.062), 0.046)
    smile(model, (0, -0.085, 0.690), 0.085)
    for side in (-1, 1):
        pipe(model, [(side * 0.16, 0.42, 0.40), (side * 0.22, 0.66, 0.52), (side * 0.30, 0.76, 0.68)], [0.022, 0.018, 0.016], (0.13, 0.085, 0.075), count=14)
        oval(model, (side * 0.30, 0.765, 0.69), 0.058, WHITE, 1, CANDY)
        oval(model, (side * 0.345, -0.060, 0.545), (0.070, 0.045, 0.030), (1.0, 0.45, 0.45), turn=((1, side * 0.6),))
        for z in (-0.20, 0.05, 0.28):
            pipe(model, [(side * 0.20, -0.44, z), (side * 0.26, -0.60, z + 0.03), (side * 0.22, -0.72, z + 0.02)], [0.036, 0.030, 0.022], (0.13, 0.085, 0.075), count=8)
    return pipe(model, [(0, 0, -0.74), (0, 0, -0.84), (0, 0, -0.95)], [0.075, 0.045, 0.004], (0.13, 0.085, 0.075), count=8)


def bee_wing():
    """One clear wing, root at the middle, towards +x."""
    rows, columns = 20, 13
    t, s = np.linspace(0, 1, rows)[:, None], np.linspace(-1, 1, columns)[None]
    half = 0.27 * np.sin(np.pi * (0.06 + 0.94 * t) ** 0.72) ** 0.7
    points = np.stack(np.broadcast_arrays(0.95 * t, 0.06 * np.sin(np.pi * t) * (1 - s ** 2) + 0.10 * t ** 2, s * half - 0.10 * t), -1).reshape(-1, 3)
    uv = np.stack(np.broadcast_arrays(t, s), -1).reshape(-1, 2)
    normals = sheet_normals(points, rows, columns)
    normals[normals[:, 1] < 0] *= -1
    model = Model().add(points, normals, grid_faces(rows, columns), WHITE, 0.35, BUBBLE, uv)
    grid = points.reshape(rows, columns, 3)
    edge = np.concatenate([grid[:, 0], grid[::-1, -1][1:]])
    pipe(model, edge[::2], [0.012, 0.014, 0.010, 0.014, 0.012], WHITE, 0.6, LIGHT, 60, 6)
    for k in (-0.45, 0.0, 0.45):
        column = int((k + 1) / 2 * (columns - 1))
        pipe(model, grid[::4, column], [0.010, 0.007, 0.003], WHITE, 0.6, LIGHT, 18, 5)
    return model


def mini_dragon():
    spine = [(0, -0.40, 0.06), (0, -0.28, 0.02), (0, -0.08, 0.02), (0, 0.10, 0.08)]

    def field(p):
        body = round_cone_chain(p, spine, [0.40, 0.42, 0.33, 0.26], 0.06, 12)
        head = ellipsoid(p, (0, 0.40, 0.16), (0.43, 0.37, 0.40))
        snout = ellipsoid(p, (0, 0.27, 0.50), (0.235, 0.155, 0.190))
        tail = round_cone_chain(p, [(0, -0.58, -0.22), (0.06, -0.68, -0.52), (0.24, -0.66, -0.78), (0.46, -0.54, -0.88), (0.60, -0.38, -0.82)], [0.25, 0.175, 0.12, 0.080, 0.045], 0.05, 22)
        d = smooth_min(smooth_min(body, tail, 0.12), smooth_min(head, snout, 0.10), 0.09)
        for side in (-1, 1):
            q = (p[0] * side, p[1], p[2])
            leg = round_cone_chain(q, [(0.26, -0.62, 0.10), (0.30, -0.76, 0.22)], [0.19, 0.135], 0.05, 5)
            arm = round_cone_chain(q, [(0.34, -0.18, 0.18), (0.42, -0.28, 0.34), (0.34, -0.30, 0.46)], [0.10, 0.085, 0.075], 0.04, 8)
            ridge = length(q[0] - 0.19, p[1] - 0.66, p[2] - 0.40) - 0.10
            d = smooth_min(smooth_min(d, smooth_min(leg, arm, 0.03), 0.07), ridge, 0.10)
        return d * 0.88
    points, normals, faces = sculpt(field, (-0.9, -1.0, -1.05), (0.9, 0.95, 0.9), 116, 6400)
    # A light belly and throat
    front = smoothstep(0.10, 0.55, normals[:, 2] / np.maximum(np.linalg.norm(normals, axis=1), 1e-9)) * smoothstep(0.25, 0.18, np.abs(points[:, 0])) * smoothstep(0.14, 0.02, points[:, 1])
    color = (1 - front[:, None]) * np.array((1.0, 1.0, 1.0)) + front[:, None] * CREAM
    model = Model().add(points, normals, faces, color, 1 - front, CANDY)
    for k in range(5):
        y = -0.02 - k * 0.135
        pipe(model, [(x * 0.215, y - 0.02 + 0.02 * x * x, np.sqrt(max(0.44 ** 2 - (x * 0.215) ** 2 - (y + 0.32) ** 2 * 0.5, 0.05)) + 0.045 - 0.05 * (k < 1)) for x in (-1, -0.5, 0, 0.5, 1)],
             [0.006, 0.015, 0.006], (0.86, 0.72, 0.50), 0, CANDY, 11, 7)
    face(model, 0.215, 0.475, 0.455, (0.088, 0.120, 0.060), 0.046)
    for side in (-1, 1):
        oval(model, (side * 0.085, 0.335, 0.680), (0.024, 0.018, 0.016), (0.20, 0.10, 0.20), 0, MOUTH)
        oval(model, (side * 0.345, 0.315, 0.430), (0.060, 0.040, 0.030), (1.0, 0.50, 0.55), turn=((1, side * 0.7),))
        pipe(model, [(side * 0.20, 0.68, 0.04), (side * 0.30, 0.86, -0.10), (side * 0.34, 0.98, -0.30)], [0.080, 0.058, 0.004], CREAM, count=18, sides=12)
        for k in range(3):
            oval(model, (side * 0.30 + (k - 1) * 0.072, -0.845, 0.335), (0.030, 0.026, 0.050), CREAM, columns=9, rows=6)
    smile(model, (0, 0.205, 0.672), 0.085)
    # Spikes from the head down to the tail
    for x, y, z, size in ((0, 0.78, 0.02, 0.120), (0, 0.66, -0.20, 0.125), (0, 0.38, -0.28, 0.115), (0, 0.05, -0.28, 0.125), (0, -0.22, -0.40, 0.130), (0.01, -0.44, -0.50, 0.115), (0.10, -0.53, -0.68, 0.090)):
        out = np.array((x, y + 0.15, z - 0.02)) - np.array((0, -0.05, 0.25))
        out /= np.linalg.norm(out)
        pipe(model, [np.array((x, y, z)) - out * 0.06, np.array((x, y, z)) + out * size * 0.6, np.array((x, y, z)) + out * size * 1.35 + (0, 0.02, -0.03)], [size * 0.62, size * 0.38, 0.003], CREAM, count=10, sides=10)
    # Flame at the end of the tail
    return pipe(model, [(0.58, -0.40, -0.83), (0.66, -0.24, -0.79), (0.66, -0.06, -0.76), (0.60, 0.10, -0.76)], [0.055, 0.105, 0.070, 0.004], WHITE, 1, LIGHT, 20, 12)


def cat():
    def field(p):
        body = round_cone_chain(p, [(0, -0.52, -0.06), (0, -0.32, -0.02), (0, -0.06, 0.05)], [0.39, 0.36, 0.25], 0.06, 9)
        head = ellipsoid(p, (0, 0.30, 0.14), (0.46, 0.385, 0.37))
        muzzle = ellipsoid(p, (0, 0.18, 0.44), (0.20, 0.12, 0.12))
        tail = round_cone_chain(p, [(0.10, -0.74, -0.30), (0.44, -0.76, -0.40), (0.66, -0.56, -0.38), (0.66, -0.28, -0.30), (0.56, -0.08, -0.28), (0.62, 0.10, -0.30)],
                                [0.12, 0.115, 0.108, 0.100, 0.095, 0.080], 0.04, 26)
        d = smooth_min(smooth_min(body, tail, 0.06), smooth_min(head, muzzle, 0.08), 0.08)
        for side in (-1, 1):
            q = (p[0] * side, p[1], p[2])
            paw = round_cone_chain(q, [(0.15, -0.36, 0.25), (0.16, -0.64, 0.30), (0.16, -0.80, 0.36)], [0.115, 0.098, 0.108], 0.04, 9)
            foot = ellipsoid(q, (0.31, -0.80, 0.16), (0.15, 0.095, 0.22))
            ear = round_cone_chain(q, [(0.27, 0.56, 0.12), (0.33, 0.72, 0.11), (0.375, 0.87, 0.10)], [0.155, 0.085, 0.020], 0.02, 14)
            d = smooth_min(smooth_min(d, smooth_min(paw, foot, 0.03), 0.05), ear, 0.05)
        return d * 0.88
    points, normals, faces = sculpt(field, (-0.9, -1.0, -0.8), (0.95, 1.0, 0.8), 112, 6600)
    unit = normals / np.maximum(np.linalg.norm(normals, axis=1, keepdims=True), 1e-9)
    light = np.maximum(smoothstep(0.30, 0.16, length(points[:, 0], (points[:, 1] - 0.15) * 1.3)) * smoothstep(0.2, 0.5, points[:, 2]),
                       smoothstep(0.22, 0.12, np.abs(points[:, 0])) * smoothstep(0.1, 0.5, unit[:, 2]) * smoothstep(0.02, -0.12, points[:, 1]) * smoothstep(-0.72, -0.60, points[:, 1]))
    light = np.maximum(light, smoothstep(-0.74, -0.80, points[:, 1]) * smoothstep(0.05, 0.15, points[:, 2]))
    light = np.maximum(light, smoothstep(0.0, 0.08, points[:, 1]) * smoothstep(0.50, 0.56, points[:, 0]) * smoothstep(-0.15, -0.20, points[:, 2]))
    # Stripes on the back, the forehead and the tail
    stripe = smoothstep(0.35, 0.8, np.sin(points[:, 1] * 24 + 1.5 * np.sin(points[:, 0] * 7))) * np.maximum(smoothstep(0.12, -0.05, points[:, 2]), smoothstep(0.48, 0.55, points[:, 1]) * smoothstep(0.16, 0.08, np.abs(points[:, 0])))
    base = (1 - 0.42 * stripe[:, None]) * np.array((1.0, 1.0, 1.0))
    color = (1 - light[:, None]) * base + light[:, None] * np.array((1.0, 0.985, 0.96))
    model = Model().add(points, normals, faces, color, (1 - light) * 0.92, FUR, None, 0.42)
    face(model, 0.205, 0.335, 0.470, (0.085, 0.108, 0.055), 0.042)
    oval(model, (0, 0.225, 0.575), (0.040, 0.027, 0.024), (1.0, 0.50, 0.56))
    for side in (-1, 1):
        pipe(model, [(0, 0.185, 0.580), (side * 0.035, 0.155, 0.580), (side * 0.085, 0.165, 0.568)], [0.010, 0.012, 0.006], (0.30, 0.10, 0.14), 0, MOUTH, 9, 6)
        for k in range(3):
            pipe(model, [(side * 0.17, 0.20 - k * 0.035, 0.50), (side * 0.38, 0.235 - k * 0.075, 0.52), (side * 0.56, 0.235 - k * 0.11, 0.44)], [0.007, 0.006, 0.002], (1, 1, 1), 0, CANDY, 10, 5)
        # Pink inside of the ear
        oval(model, (side * 0.322, 0.665, 0.205), (0.066, 0.115, 0.020), (1.0, 0.60, 0.68), 0, VELVET, ((0, -0.15), (2, -side * 0.34)))
    # A collar with a bell
    points, normals, faces, uv = torus(0.275, 0.040, -0.035, 49, 10)
    model.add(rotate(points, 0, 0.22) + (0, 0, 0.075), rotate(normals, 0, 0.22), faces, WHITE, 1, VELVET, uv)
    return oval(model, (0, -0.145, 0.385), 0.070, GOLD, 0, METAL)


def penguin():
    def field(p):
        body = ellipsoid(p, (0, -0.24, 0), (0.50, 0.58, 0.44))
        head = ellipsoid(p, (0, 0.38, 0.03), (0.40, 0.37, 0.375))
        d = smooth_min(body, head, 0.16)
        tail = round_cone_chain(p, [(0, -0.64, -0.32), (0, -0.74, -0.52)], [0.14, 0.04], 0.04, 6)
        d = smooth_min(d, tail, 0.08)
        for side in (-1, 1):
            wing = round_cone_chain((p[0] * side, p[1], p[2] * 1.7), [(0.42, 0.04, 0), (0.60, -0.20, 0.02), (0.68, -0.48, 0.06)], [0.115, 0.125, 0.05], 0.05, 12)
            d = smooth_min(d, wing, 0.05)
        return d * 0.85
    points, normals, faces = sculpt(field, (-0.9, -1.0, -0.75), (0.9, 0.95, 0.75), 100, 5000)
    unit = normals / np.maximum(np.linalg.norm(normals, axis=1, keepdims=True), 1e-9)
    belly = smoothstep(0.37, 0.30, np.abs(points[:, 0])) * smoothstep(0.10, 0.35, unit[:, 2]) * smoothstep(0.16, 0.06, points[:, 1]) * smoothstep(-0.9, -0.8, points[:, 1])
    cheek = smoothstep(0.235, 0.19, length(np.abs(points[:, 0]) - 0.145, (points[:, 1] - 0.36) * 0.86)) * smoothstep(0.05, 0.2, unit[:, 2])
    light = np.maximum(belly, cheek)[:, None]
    model = Model().add(points, normals, faces, (1 - light) * np.array((0.115, 0.125, 0.19)) + light * np.array((1.0, 0.99, 0.97)), 0, CANDY)
    face(model, 0.155, 0.405, 0.365, (0.060, 0.084, 0.042), 0.032)
    pipe(model, [(0, 0.285, 0.36), (0, 0.270, 0.46), (0, 0.245, 0.545)], [0.088, 0.062, 0.006], ORANGE, count=14, sides=14)
    for side in (-1, 1):
        oval(model, (side * 0.21, -0.815, 0.18), (0.165, 0.050, 0.215), ORANGE, turn=((1, side * 0.25),))
        oval(model, (side * 0.265, 0.285, 0.335), (0.052, 0.034, 0.022), (1.0, 0.55, 0.58), turn=((1, side * 0.6),))
    # A scarf in the chosen color
    points, normals, faces, uv = torus(0.375, 0.085, 0.085, 65, 14, 0.9)
    model.add(points * (1, 1, 0.97), normals, faces, WHITE, 1, VELVET, uv)
    pipe(model, [(0.20, 0.06, 0.38), (0.26, -0.10, 0.50), (0.28, -0.32, 0.49)], [0.085, 0.080, 0.088], WHITE, 1, VELVET, 14, 12)
    for k in range(5):
        pipe(model, [(0.215 + k * 0.032, -0.32, 0.49), (0.208 + k * 0.036, -0.42, 0.49)], [0.016, 0.012], WHITE, 1, VELVET, 4, 6)
    return model


def axolotl():
    def field(p):
        head = ellipsoid(p, (0, 0.10, 0.34), (0.50, 0.36, 0.40))
        body = round_cone_chain(p, [(0, 0.00, 0.10), (0, -0.06, -0.18), (0, -0.06, -0.46), (0, -0.02, -0.72), (0, 0.06, -0.96)], [0.31, 0.27, 0.20, 0.125, 0.05], 0.06, 22)
        # A fin above and below the tail
        fin = np.maximum(ellipsoid((p[0], p[1], p[2]), (0, 0.03, -0.62), (0.055, 0.27, 0.42)), p[2] + 0.12)
        d = smooth_min(smooth_min(head, body, 0.14), fin, 0.06)
        for side in (-1, 1):
            q = (p[0] * side, p[1], p[2])
            for z in (0.10, -0.34):
                leg = round_cone_chain(q, [(0.20, -0.16, z), (0.33, -0.32, z + 0.06), (0.36, -0.42, z + 0.12)], [0.10, 0.070, 0.068], 0.03, 7)
                d = smooth_min(d, leg, 0.06)
        return d * 0.85
    points, normals, faces = sculpt(field, (-0.75, -0.65, -1.1), (0.75, 0.65, 0.85), 112, 5200)
    belly = smoothstep(-0.05, -0.25, points[:, 1])[:, None]
    fin = (smoothstep(0.16, 0.26, np.abs(points[:, 1])) * smoothstep(-0.25, -0.40, points[:, 2]))[:, None]
    color = np.array((1.0, 0.70, 0.79)) * (1 - belly) + np.array((1.0, 0.86, 0.89)) * belly
    model = Model().add(points, normals, faces, color * (1 - fin) + np.array((1.0, 0.50, 0.66)) * fin, 0, CANDY)
    face(model, 0.315, 0.165, 0.615, (0.062, 0.078, 0.045), 0.032)
    smile(model, (0, 0.010, 0.735), 0.115)
    for side in (-1, 1):
        oval(model, (side * 0.40, 0.045, 0.590), (0.060, 0.038, 0.024), (1.0, 0.45, 0.55), turn=((1, side * 0.75),))
        # Feathery gills in the chosen color
        for height, reach, back in ((0.34, 0.42, -0.10), (0.18, 0.48, -0.18), (0.02, 0.40, -0.14)):
            root = np.array((side * 0.42, height * 0.75 + 0.02, 0.16))
            tip = root + (side * reach, height * 0.95 - 0.06, back)
            middle = (root + tip) / 2 + (0, 0.05, 0)
            line = bend([root, middle, tip], 12)
            pipe(model, [root, middle, tip], [0.050, 0.036, 0.016], (1.0, 0.62, 0.72), 0, CANDY, 16, 10)
            for k in range(2, 12):
                for up in (-1, 1):
                    hair = line[k] + (side * 0.055, up * 0.095 * (1 - k / 16), -0.03)
                    pipe(model, [line[k], (line[k] + hair) / 2 + (0, 0.008, 0), hair], [0.016, 0.014, 0.006], WHITE, 1, CANDY, 5, 6)
    return model


def ufo():
    model = Model()
    hull = bend([(0.0, -0.30), (0.34, -0.29), (0.62, -0.20), (0.92, -0.05), (0.985, 0.00), (0.92, 0.05), (0.66, 0.13), (0.46, 0.20), (0.42, 0.22)], 56)
    points, normals, faces, uv = lathe(hull, 97)
    model.add(points, outwards(points, normals, 0), faces, (0.78, 0.81, 0.90), 0, METAL, uv)
    for radius, thick, y, color, tint, material in ((0.975, 0.030, 0.0, WHITE, 1, LIGHT), (0.44, 0.032, 0.215, GOLD, 0, METAL), (0.40, 0.035, -0.285, WHITE, 1, LIGHT), (0.70, 0.014, 0.118, WHITE, 1, LIGHT)):
        points, normals, faces, uv = torus(radius, thick, y, 97, 10)
        model.add(points, normals, faces, color, tint, material, uv)
    for i in range(10):
        a = i * TAU / 10
        oval(model, (np.cos(a) * 0.80, 0.085, np.sin(a) * 0.80), (0.052, 0.042, 0.052), WHITE, 1, LIGHT, columns=12, rows=8)
    # The pilot
    oval(model, (0, 0.40, 0.02), (0.205, 0.195, 0.180), (0.55, 0.92, 0.45), 0, CANDY, columns=26, rows=17)
    oval(model, (0, 0.20, 0), (0.15, 0.14, 0.13), (0.55, 0.92, 0.45), 0, CANDY)
    face(model, 0.088, 0.415, 0.175, (0.054, 0.072, 0.030), 0.026)
    smile(model, (0, 0.315, 0.190), 0.035)
    for side in (-1, 1):
        pipe(model, [(side * 0.07, 0.56, 0.02), (side * 0.11, 0.64, 0.02)], [0.011, 0.009], (0.45, 0.80, 0.36), count=5, sides=6)
        oval(model, (side * 0.115, 0.655, 0.02), 0.026, WHITE, 1, LIGHT, columns=10, rows=7)
    points, normals, faces, uv = ball((0, 0.22, 0), (0.43, 0.56, 0.43), 41, 27)
    keep = points[:, 1] > 0.20
    faces = faces[keep[faces].all(1)]
    return model.add(points, normals, faces, WHITE, 0.3, BUBBLE, uv)


# ---------------------------------------------------------------- wings. Root at (0,0,0), x outwards, y up, z backwards (the side others see)

def butterfly_wing():
    model = Model()

    def lobe(outline, center, depth, veins):
        outline = bend(np.append(np.asarray(outline, float), np.zeros((len(outline), 1)), 1), 60)[:, :2]
        rows, columns = 22, 60
        t = np.linspace(0, 1, rows)[:, None, None] ** 0.9
        root = np.asarray(center, float)
        flat = root + (outline[None] - root) * t
        along = np.linspace(0, 1, columns)[None]
        out = t[..., 0]
        z = depth * np.sin(np.pi * out * 0.8) * np.sin(np.pi * along) + 0.10 * out ** 2 + 0.014 * np.sin(along * np.pi * veins) * np.sin(np.pi * out)
        points = np.concatenate([flat, np.broadcast_to(z, (rows, columns))[..., None]], -1).reshape(-1, 3)
        uv = np.stack(np.broadcast_arrays(out, along * 4), -1).reshape(-1, 2)
        dark = smoothstep(0.74, 0.90, out + 0.05 * np.cos(along * np.pi * veins) ** 2).reshape(-1, 1) * 0.94
        lines = (smoothstep(0.84, 0.985, np.abs(np.cos(along * np.pi * veins / 2))) * smoothstep(0.02, 0.2, out) * 0.75).reshape(-1, 1)
        amount = np.maximum(dark, lines)
        glow = np.broadcast_to(smoothstep(0.55, 0.15, out), (rows, columns)).reshape(-1, 1) * 0.35
        color = (1 - amount) * (np.array((1.0, 1.0, 1.0)) * (0.80 + glow)) + amount * np.array((0.055, 0.035, 0.085))
        normals = sheet_normals(points, rows, columns)
        normals[normals[:, 2] < 0] *= -1
        model.add(points, normals, grid_faces(rows, columns), np.clip(color, 0, 1), 1 - 0.8 * amount[:, 0], MEMBRANE, uv)
        grid = points.reshape(rows, columns, 3)
        pipe(model, grid[-1, ::4], [0.020, 0.026, 0.026, 0.020], (0.055, 0.035, 0.085), 0, CANDY, 90, 8)
        # Points of light along the edge
        for k in range(3, columns - 2, 5):
            spot = grid[19, k]
            oval(model, spot + (0, 0, 0.016), (0.030, 0.030, 0.012), WHITE, 0.25, LIGHT, columns=10, rows=7)
        for k in range(5, columns - 4, 5):
            oval(model, grid[17, k] + (0, 0, 0.016), (0.014, 0.014, 0.008), WHITE, 0.25, LIGHT, columns=8, rows=5)
    lobe([(0.02, 0.06), (0.30, 0.62), (0.80, 1.16), (1.34, 1.30), (1.52, 1.02), (1.36, 0.56), (1.02, 0.14), (0.52, -0.06), (0.06, -0.04)], (0.02, 0.0), 0.10, 9)
    lobe([(0.05, 0.00), (0.48, -0.04), (0.94, -0.10), (1.14, -0.40), (1.02, -0.76), (0.86, -0.92), (0.80, -1.22), (0.66, -0.98), (0.42, -0.80), (0.16, -0.42), (0.03, -0.08)], (0.03, -0.03), 0.08, 9)
    # A large eye on the upper part
    for radius, color, tint, lift in ((0.155, (0.055, 0.035, 0.085), 0, 0.100), (0.115, WHITE, 1, 0.112), (0.062, (0.055, 0.035, 0.085), 0, 0.124)):
        oval(model, (0.98, 0.76, lift + 0.055), (radius, radius, 0.016), color, tint, LIGHT if tint else CANDY, columns=24, rows=7)
    return oval(model, (1.01, 0.80, 0.200), (0.022, 0.022, 0.010), WHITE, 0, LIGHT, columns=10, rows=6)


def shard(model, base, direction, reach, width, thick, color=WHITE, tint=1.0, material=GEM, waist=0.30):
    """A long cut stone that starts pointed, is widest at the waist and ends in a tip."""
    along = np.array((np.cos(direction), np.sin(direction), 0.0))
    side = np.array((-along[1], along[0], 0.0))
    up = np.array((0, 0, 1.0))
    base = np.asarray(base, float)
    low, high = base + along * reach * waist * 0.55, base + along * reach * (waist + 0.22)
    ring = lambda center, s: [center + side * width * s, center + up * thick * s + side * width * 0.25 * s, center - side * width * s, center - up * thick * s - side * width * 0.25 * s]
    corners = [base, *ring(low, 0.82), *ring(high, 1.0), base + along * reach]
    faces = []
    for i in range(4):
        j = (i + 1) % 4
        faces += [(0, 1 + i, 1 + j), (1 + i, 1 + j, 5 + j, 5 + i), (5 + i, 5 + j, 9)]
    points, normals, triangles, uv = faceted(corners, faces, 0.10)
    return model.add(points, normals, triangles, color, tint, material, uv)


def crystal_wing():
    model = Model()
    rng = np.random.default_rng(8)
    for count, inner, outer, width, layer in ((11, 0.80, 1.42, 0.110, 0.00), (9, 0.50, 0.84, 0.100, 0.055), (8, 0.28, 0.46, 0.082, 0.105)):
        for i in range(count):
            t = (i + 0.5) / count
            base = arm_line(0.06 + 0.94 * t) + (0, 0, layer)
            direction = np.radians(-96 + 104 * t ** 1.35) + rng.uniform(-0.05, 0.05)
            reach = (inner + (outer - inner) * smoothstep(0.1, 0.95, t)) * rng.uniform(0.90, 1.08)
            tone = rng.uniform(0.82, 1.0)
            shard(model, base, direction, reach, width * rng.uniform(0.85, 1.1), width * 0.42, np.array(WHITE) * tone, rng.uniform(0.70, 1.0))
    line = [arm_line(t) + (0, 0.005, 0.075) for t in np.linspace(0, 1, 9)]
    pipe(model, line, [0.050, 0.046, 0.040, 0.030, 0.008], (0.90, 0.92, 1.0), 0.2, METAL, 40, 12)
    for t, size in ((0.06, 0.075), (0.64, 0.085)):
        points, normals, faces, uv = ball(arm_line(t) + (0, 0.01, 0.105), size, 7, 5)
        model.add(points, normals, faces, WHITE, 1, GEM, np.stack([np.full(len(uv), 0.4), uv[:, 1]], 1))
    return model


def blade_wing():
    model = Model()
    dark, steel = (0.15, 0.15, 0.20), (0.74, 0.78, 0.87)
    for i in range(9):
        t = (i + 0.35) / 9
        base = arm_line(0.10 + 0.90 * t) + (0, 0, 0.012 * i)
        direction = np.radians(-100 + 112 * t ** 1.3)
        reach = 0.72 + 0.86 * smoothstep(0.05, 0.9, t)
        along = np.array((np.cos(direction), np.sin(direction), 0.0))
        side = np.array((-along[1], along[0], 0.0))
        width, thick = 0.088, 0.030
        profile = [(0.00, 0.45), (0.10, 1.0), (0.68, 0.92), (0.80, 0.70)]
        corners = []
        for share, wide in profile:
            center = base + along * reach * share
            corners += [center + side * width * wide, center + (0, 0, thick), center - side * width * wide * 0.72, center - (0, 0, thick)]
        corners.append(base + along * reach + side * width * 0.10)
        faces = [(0, 1, 2, 3)]
        for level in range(3):
            for k in range(4):
                j = (k + 1) % 4
                faces.append((level * 4 + k, level * 4 + j, level * 4 + 4 + j, level * 4 + 4 + k))
        faces += [(12 + k, 12 + (k + 1) % 4, 16) for k in range(4)]
        points, normals, triangles, uv = faceted(corners, faces, 0.05, False)
        model.add(points, normals, triangles, steel, 0, METAL, uv)
        # A channel of light in the middle
        pipe(model, [base + along * reach * share + (0, 0, thick * 1.02) for share in (0.14, 0.40, 0.70)], [0.014, 0.016, 0.004], WHITE, 1, LIGHT, 10, 7)
        pipe(model, [base - along * 0.03, base + along * 0.05, base + along * 0.13], [0.050, 0.058, 0.040], dark, 0, CANDY, 8, 10)
    line = [arm_line(t) + (0, 0.0, 0.045) for t in np.linspace(0, 1, 9)]
    pipe(model, line, [0.066, 0.060, 0.056, 0.044, 0.024], dark, 0, METAL, 44, 14)
    pipe(model, [p + (0, 0.020, 0.052) for p in line], [0.014, 0.014, 0.008], WHITE, 1, LIGHT, 44, 7)
    for t, size in ((0.03, 0.090), (0.36, 0.074), (0.66, 0.086)):
        center = arm_line(t) + (0, 0, 0.050)
        points, normals, faces, uv = torus(size, 0.022, 0, 33, 9)
        model.add(rotate(points, 0, np.pi / 2) + center + (0, 0, 0.030), rotate(normals, 0, np.pi / 2), faces, steel, 0, METAL, uv)
        oval(model, center, (size, size, 0.055), dark, 0, METAL)
        oval(model, center + (0, 0, 0.042), (size * 0.50, size * 0.50, 0.026), WHITE, 1, LIGHT, columns=16, rows=8)
    return model


MODELS = {shape.__name__: shape for shape in (santa_hat, top_hat, bunny_ears, headphones, viking_helmet, mushroom_hat, flower_crown, duck, bee, bee_wing, mini_dragon, cat, penguin,
                                             axolotl, ufo, butterfly_wing, crystal_wing, blade_wing)}
for name in ('butterfly_wing', 'crystal_wing', 'blade_wing'):
    MODELS[name + '_right'] = lambda wing=MODELS[name]: wing().mirrored()

if __name__ == '__main__':
    folder = pathlib.Path(sys.argv[1])
    folder.mkdir(parents=True, exist_ok=True)
    for name in sys.argv[2:] or MODELS:
        vertices, triangles = MODELS[name]().write(folder / (name + '.mesh'))
        print(f'{name}: {vertices} vertices, {triangles} triangles')
