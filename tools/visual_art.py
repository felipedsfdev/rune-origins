"""Pixel art for the mod's items, materials, creatures and origin cards."""

import math
import random
import struct
import zlib


def color(rgb):
    return ((rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255, 255)


def shade(rgba, offset):
    return tuple(max(0, min(255, channel + offset)) for channel in rgba[:3]) + (rgba[3],)


def mix(first, second, amount):
    return tuple(round(a + (b - a) * amount) for a, b in zip(first, second))


class Sprite:
    def __init__(self, width, height):
        self.width, self.height = width, height
        self.pixels = [[(0, 0, 0, 0) for _ in range(width)] for _ in range(height)]

    def point(self, x, y, rgba):
        if 0 <= x < self.width and 0 <= y < self.height:
            self.pixels[y][x] = rgba

    def rect(self, x0, y0, x1, y1, rgba):
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                self.point(x, y, rgba)

    def line(self, x0, y0, x1, y1, rgba, size=0):
        steps = max(abs(x0 - x1), abs(y0 - y1), 1)
        for point in range(steps + 1):
            x = round(x0 + (x1 - x0) * point / steps)
            y = round(y0 + (y1 - y0) * point / steps)
            self.rect(x - size, y - size, x + size, y + size, rgba)

    def poly(self, vertices, rgba):
        edges = list(zip(vertices, vertices[1:] + vertices[:1]))
        for y in range(min(y for _, y in vertices), max(y for _, y in vertices) + 1):
            crossings = sorted(x0 + (y + .5 - y0) * (x1 - x0) / (y1 - y0)
                               for (x0, y0), (x1, y1) in edges if min(y0, y1) <= y + .5 < max(y0, y1))
            for left, right in zip(crossings[::2], crossings[1::2]):
                self.rect(math.ceil(left - .5), y, math.floor(right - .5), y, rgba)
        for first, second in edges:
            self.line(*first, *second, rgba)

    def ellipse(self, cx, cy, rx, ry, rgba):
        for y in range(cy - ry, cy + ry + 1):
            span = int(rx * math.sqrt(max(0, 1 - ((y - cy) / ry) ** 2)))
            self.rect(cx - span, y, cx + span, y, rgba)

    def outline(self, rgba):
        original = [row[:] for row in self.pixels]
        for y, row in enumerate(original):
            for x, pixel in enumerate(row):
                if pixel[3] == 0 and any(0 <= xx < self.width and 0 <= yy < self.height and original[yy][xx][3]
                                          for xx, yy in ((x - 1, y), (x + 1, y), (x, y - 1), (x, y + 1))):
                    self.point(x, y, rgba)

    def save(self, destination):
        destination.parent.mkdir(parents=True, exist_ok=True)

        def chunk(kind, data):
            return struct.pack('>I', len(data)) + kind + data + struct.pack('>I', zlib.crc32(kind + data))

        rows = b''.join(b'\0' + bytes(channel for pixel in row for channel in pixel) for row in self.pixels)
        png = b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', self.width, self.height, 8, 6, 0, 0, 0))
        destination.write_bytes(png + chunk(b'IDAT', zlib.compress(rows, 9)) + chunk(b'IEND', b''))


ORIGIN_COLORS = {
    'darkin': (0x4d2638, 0xef7169), 'pirate': (0x32454c, 0xf2bc6d),
    'undead': (0x263d46, 0x8ad7c7), 'void': (0x39294a, 0xc59afa),
    'ninja': (0x3d3e58, 0xb0b5e0), 'hex': (0x28465d, 0x75dbec),
    'zaun': (0x343e37, 0xb7de80), 'robot': (0x3d4050, 0xf1aa6b),
    'noxus': (0x532e39, 0xf29c88), 'ice': (0x354b65, 0xa5e4ff),
    'yordle': (0x574136, 0xffd28a), 'vastaya': (0x304946, 0xe9a4bd),
}


def sigil(pic, name, cx, cy, scale, base, light):
    marks = {
        'darkin': [[(-7, -6), (-4, 0), (0, 7), (4, 0), (7, -6)], [(-4, 1), (0, -5), (4, 1)]],
        'pirate': [[(-7, 1), (-4, 5), (0, 6), (4, 5), (7, 1)], [(0, -7), (0, 6)], [(-4, -4), (4, -4)]],
        'undead': [[(-5, 6), (-6, 1), (-3, -4), (3, -7), (2, -2), (6, 1), (4, 6)], [(-1, 5), (-2, 2), (1, -1)]],
        'void': [[(0, -7), (6, 0), (0, 7), (-6, 0), (0, -7)], [(-3, 0), (0, -2), (3, 0), (0, 2), (-3, 0)]],
        'ninja': [[(0, -7), (2, -2), (7, 0), (2, 2), (0, 7), (-2, 2), (-7, 0), (-2, -2), (0, -7)]],
        'hex': [[(-6, -3), (0, -7), (6, -3), (6, 3), (0, 7), (-6, 3), (-6, -3)], [(2, -4), (-2, 0), (2, 0), (-2, 4)]],
        'zaun': [[(-3, -7), (3, -7)], [(-2, -6), (-2, -2), (-6, 5), (-4, 7), (4, 7), (6, 5), (2, -2), (2, -6)], [(-3, 3), (3, 3)]],
        'robot': [[(-7, -2), (-5, -6), (5, -6), (7, -2), (7, 4), (3, 7), (-3, 7), (-7, 4), (-7, -2)], [(-4, -1), (4, -1)], [(-2, 3), (2, 3)]],
        'noxus': [[(-7, 5), (-4, -5), (0, 2), (4, -5), (7, 5)], [(-3, 6), (0, 4), (3, 6)]],
        'ice': [[(0, -7), (0, 7)], [(-6, -4), (6, 4)], [(-6, 4), (6, -4)], [(-3, -5), (0, -3), (3, -5)], [(-3, 5), (0, 3), (3, 5)]],
        'yordle': [[(-7, 0), (-5, -4), (0, -6), (5, -4), (7, 0), (-7, 0)], [(-2, 1), (-2, 6), (2, 6), (2, 1)]],
        'vastaya': [[(-6, 5), (-4, -2), (0, -5), (6, -7), (5, 0), (1, 3), (-3, 4)], [(-5, 6), (2, -2)]],
    }
    for thickness, paint in ((1, base), (0, light)):
        for path in marks[name]:
            for (x0, y0), (x1, y1) in zip(path, path[1:]):
                pic.line(cx + x0 * scale, cy + y0 * scale, cx + x1 * scale, cy + y1 * scale, paint, thickness)


def item_art(name, kind, base, accent):
    pic = Sprite(32, 32)
    dark = shade(base, -34)
    metal = mix(base, accent, .45)
    light = mix(accent, color(0xfff9e9), .38)
    gold = color(0xc89256)

    def gem(vertices, center):
        pic.poly(vertices, base)
        for index, vertex in enumerate(vertices):
            tone = (accent, light, metal, dark, base)[index % 5]
            pic.poly([center, vertex, vertices[(index + 1) % len(vertices)]], tone)
        pic.line(*vertices[0], *center, light)

    if kind in {'blade', 'axe', 'spear'}:
        pic.line(4, 27, 19, 12, shade(base, -42), 2)
        pic.line(5, 26, 19, 12, base, 1)
        for offset in range(5):
            x, y = 5 + offset * 2, 25 - offset * 2
            pic.line(x - 1, y, x + 1, y + 2, gold)
        shapes = {
            'frost_sword': [(10, 18), (14, 11), (20, 7), (29, 2), (26, 12), (21, 15), (18, 22), (15, 23)],
            'frost_axe': [(12, 12), (16, 5), (24, 3), (28, 8), (26, 15), (23, 19), (21, 15), (16, 15)],
            'frost_spear': [(13, 16), (17, 10), (21, 10), (24, 5), (30, 2), (28, 8), (24, 12), (23, 16), (17, 18)],
            'soul_fang': [(10, 20), (15, 11), (18, 8), (25, 7), (29, 9), (23, 10), (21, 14), (24, 14), (17, 21)],
            'soul_branch': [(13, 16), (12, 10), (12, 6), (16, 4), (16, 9), (20, 8), (24, 3), (28, 4), (27, 9), (23, 13), (20, 17)],
            'ruin_blade': [(9, 18), (13, 13), (15, 7), (24, 3), (29, 2), (27, 8), (24, 13), (20, 13), (18, 20), (14, 23)],
            'night_claw': [(12, 19), (15, 11), (13, 7), (19, 8), (23, 3), (29, 2), (25, 7), (25, 11), (29, 10), (26, 15), (19, 20)],
        }
        gem(shapes[name], (20, 12))
        pic.line(9, 16, 17, 24, dark, 1)
        pic.line(9, 16, 17, 24, metal)
        pic.rect(3, 26, 6, 28, accent)
    elif kind == 'gem':
        if name == 'pirate_trinket':
            pic.ellipse(16, 18, 9, 10, dark)
            pic.ellipse(16, 18, 7, 8, gold)
            pic.line(16, 8, 22, 3, gold, 1)
            pic.line(22, 3, 26, 7, light, 1)
            gem([(16, 12), (21, 16), (19, 23), (12, 23), (11, 17)], (15, 17))
        else:
            vertices = ([(16, 2), (23, 8), (25, 18), (20, 26), (12, 28), (7, 19), (9, 11)] if name == 'void_crystal'
                        else [(14, 4), (22, 6), (27, 13), (25, 23), (17, 28), (8, 23), (5, 14), (8, 8)])
            gem(vertices, (15, 14))
            if name == 'void_crystal':
                pic.line(6, 23, 10, 28, accent, 1)
                pic.line(26, 19, 28, 23, metal)
            else:
                pic.line(9, 7, 22, 6, gold)
                pic.line(5, 14, 8, 23, gold)
                pic.line(25, 23, 17, 28, gold)
    elif kind == 'orb':
        pic.ellipse(15, 16, 11, 11, metal)
        pic.ellipse(15, 16, 8, 8, base)
        sigil(pic, 'ice', 15, 16, 1, dark, light)
        if name == 'ice_wall':
            gem([(5, 10), (8, 4), (11, 9), (9, 14)], (8, 9))
            gem([(21, 19), (27, 15), (28, 22), (24, 27)], (25, 22))
        else:
            pic.poly([(10, 24), (21, 24), (23, 28), (8, 28)], dark)
            pic.line(10, 25, 21, 25, accent)
    elif kind == 'star':
        pic.poly([(16, 2), (18, 10), (29, 13), (24, 17), (20, 18), (15, 30), (12, 22), (2, 18), (7, 13), (12, 12)], base)
        sigil(pic, 'ninja', 15, 16, 1, metal, light)
        pic.ellipse(15, 16, 2, 2, dark)
        pic.point(15, 16, (0, 0, 0, 0))
    elif kind == 'petal':
        for points in [[(15, 18), (7, 15), (4, 7), (11, 8), (16, 13)], [(14, 20), (13, 9), (20, 3), (24, 6), (24, 13)],
                       [(17, 21), (22, 11), (29, 9), (26, 20), (20, 23)]]:
            gem(points, points[0])
        pic.line(8, 27, 22, 10, shade(accent, -48), 1)
        pic.line(11, 23, 18, 17, light)
    elif kind == 'bottle':
        if name == 'oil':
            pic.poly([(8, 7), (22, 7), (25, 12), (25, 26), (22, 28), (7, 28), (5, 23), (5, 12)], dark)
            pic.rect(8, 12, 22, 24, base)
            pic.line(18, 8, 26, 3, metal, 1)
            pic.line(9, 24, 22, 24, gold)
        else:
            pic.poly([(12, 6), (19, 6), (20, 12), (26, 18), (25, 25), (21, 29), (10, 29), (6, 24), (7, 17), (12, 12)], base)
            pic.poly([(8, 20), (13, 18), (18, 21), (24, 18), (24, 24), (20, 27), (10, 27)], metal)
            pic.line(9, 16, 8, 23, light)
            pic.line(12, 10, 18, 10, accent)
        pic.rect(12, 4, 20, 6, gold if name != 'spirit_tonic' else accent)
        pic.rect(12, 16, 19, 23, light)
        pic.line(14, 20, 17, 18, dark)
        pic.point(17, 21, metal)
    elif kind in {'book', 'scroll'}:
        cover = [(6, 7), (24, 4), (27, 7), (27, 23), (22, 27), (6, 29)]
        pic.poly(cover, dark)
        pic.poly([(8, 7), (24, 5), (26, 8), (26, 22), (9, 25)], base)
        pic.poly([(8, 24), (26, 21), (26, 24), (8, 28)], light)
        pic.line(7, 8, 7, 25, metal, 1)
        if kind == 'book':
            sigil(pic, 'hex' if name == 'tech_book' else 'zaun', 17, 15, 1, dark, accent)
            pic.point(24, 8, light)
        else:
            pic.line(12, 12, 23, 10, light)
            pic.line(12, 15, 21, 13, light)
            pic.line(12, 18, 20, 16, light)
            pic.ellipse(21, 21, 4, 4, accent)
            pic.point(20, 20, light)
    elif kind in {'satchel', 'part', 'glove'}:
        shapes = {
            'satchel': [(6, 12), (10, 8), (23, 8), (27, 12), (27, 24), (23, 28), (8, 27), (5, 24)],
            'part': [(6, 22), (7, 16), (13, 14), (14, 8), (18, 5), (24, 5), (26, 10), (23, 15), (19, 16), (17, 23), (12, 27), (6, 26)],
            'glove': [(5, 13), (7, 5), (11, 5), (11, 11), (13, 3), (16, 3), (16, 10), (19, 5), (22, 5), (21, 13), (26, 11), (27, 15), (23, 24), (19, 28), (10, 26)],
        }
        pic.poly(shapes[kind], base)
        pic.poly([(7, 14), (13, 12), (21, 11), (24, 16), (20, 20), (13, 21), (7, 19)], metal)
        pic.line(9, 24, 22, 25, dark)
        pic.line(10, 9, 13, 5, gold, 1)
        pic.line(13, 5, 20, 5, gold, 1)
        if kind == 'satchel':
            pic.rect(14, 17, 18, 22, gold)
            pic.rect(15, 18, 17, 21, dark)
            if name == 'repair_kit':
                pic.line(10, 15, 22, 22, light)
                pic.line(20, 12, 12, 23, accent)
        else:
            pic.ellipse(16, 17, 4, 4, accent)
            pic.line(14, 17, 17, 15, light)
    elif kind == 'umbrella':
        pic.poly([(2, 15), (5, 9), (11, 5), (16, 3), (23, 5), (29, 11), (30, 15), (24, 14), (21, 17), (15, 15), (10, 17)], base)
        for x in (4, 10, 21, 28):
            pic.line(16, 4, x, 14, accent)
        pic.line(16, 15, 16, 26, gold, 1)
        pic.line(16, 26, 13, 28, gold, 1)
        pic.line(13, 28, 10, 26, gold, 1)
    else:
        plates = {
            'helmet': [(5, 20), (5, 13), (7, 7), (13, 4), (21, 4), (27, 9), (27, 21), (22, 26), (10, 26)],
            'chest': [(4, 8), (9, 5), (12, 5), (14, 10), (18, 10), (20, 5), (23, 5), (28, 8), (27, 18), (23, 17), (22, 26), (9, 26), (8, 17), (4, 18)],
            'legs': [(7, 5), (24, 5), (26, 10), (24, 27), (18, 27), (16, 18), (14, 27), (7, 27), (6, 9)],
            'boots': [(5, 8), (12, 8), (13, 23), (15, 26), (2, 26), (2, 22), (5, 20)],
        }
        pic.poly(plates[kind], base)
        if kind == 'boots':
            pic.poly([(x + 15, y) for x, y in plates[kind]], base)
        pic.line(8, 9, 12, 7, light)
        pic.line(21, 8, 24, 10, metal)
        if kind == 'helmet':
            pic.poly([(7, 13), (23, 13), (25, 18), (21, 22), (11, 22), (7, 18)], dark)
            for x in (11, 21):
                pic.ellipse(x, 17, 3, 3, accent)
                pic.point(x - 1, 16, light)
            if name == 'dive_helmet':
                pic.rect(5, 17, 7, 21, gold)
                pic.rect(25, 17, 27, 21, gold)
            if name == 'night_goggles':
                pic.line(3, 11, 28, 11, dark, 1)
        elif kind == 'chest':
            pic.poly([(10, 12), (15, 14), (16, 11), (18, 14), (22, 12), (21, 20), (16, 23), (10, 20)], metal)
            sigil(pic, 'hex' if name == 'reflect_chest' else 'robot', 16, 16, 1, dark, light)
            if name == 'missile_chest':
                for x in (6, 25):
                    pic.rect(x - 2, 7, x + 2, 16, dark)
                    pic.rect(x - 1, 8, x + 1, 12, accent)
        else:
            for x in (8, 21):
                pic.rect(x - 1, 12, x + 2, 17, shade(base, -18))
                pic.line(x, 13, x + 1, 16, accent)
                pic.line(x - 3, 24, x + 4, 24, metal)
                if name == 'gravity_legs':
                    pic.line(x + 2, 17, x - 1, 23, light)
                    pic.point(x - 1, 28, accent)
                    pic.point(x + 2, 29, metal)
                elif name == 'quench_boots':
                    pic.line(x - 5, 22, x + 4, 22, gold)
                    pic.line(x - 4, 25, x + 4, 25, light)
                else:
                    pic.line(x - 1, 10, x + 3, 10, gold)
                    pic.point(x + 2, 18, light)
    pic.outline(shade(base, -48))
    return pic


def block_art(name, base, accent):
    pic = Sprite(32, 32)
    rng = random.Random(name)
    for y in range(32):
        for x in range(32):
            grain = rng.choice((-6, -3, 0, 0, 0, 3, 6))
            pic.point(x, y, shade(base, grain + (8 if y < 5 else -8 if y > 26 else 0)))
    if name in {'void_ore', 'fertile_soil'}:
        for y in (8, 16, 24):
            for x in range(-8, 32, 13):
                x0 = x + (y // 8 % 2) * 6
                pic.line(x0, y, x0 + 9, y - 1, shade(base, -17))
        for x, y, size in [(4, 7, 3), (22, 5, 3), (14, 15, 4), (25, 20, 4), (6, 25, 3), (18, 28, 2)]:
            pic.poly([(x - size, y), (x, y - size), (x + size, y - 1), (x + 1, y + size)], shade(accent, -40))
            pic.line(x - size + 1, y, x + 1, y - size, accent)
            pic.point(x, y - size, shade(accent, 35))
    elif name.startswith('spirit_wood'):
        if name.endswith('_top'):
            for radius in (14, 11, 7, 3):
                pic.ellipse(15, 15, radius, radius, shade(base, 32 - radius * 3))
                pic.ellipse(15, 15, radius - 1, radius - 1, shade(base, 55 - radius * 2))
            pic.line(15, 15, 24, 7, shade(base, -25))
        else:
            for x in (2, 8, 15, 23, 29):
                pic.line(x, 0, x - 2, 14, shade(base, -24), 1)
                pic.line(x - 2, 14, x + 1, 31, shade(base, -24))
                pic.line(x + 1, 4, x - 1, 27, shade(accent, -19))
    elif name == 'noxian_banner':
        for x in (2, 28):
            pic.line(x, 2, x, 28, shade(accent, -23), 1)
        pic.line(2, 29, 28, 29, accent, 1)
        sigil(pic, 'noxus', 15, 14, 1, shade(base, -35), accent)
    else:
        frame = shade(base, -30)
        for side in (0, 1, 30, 31):
            pic.line(0, side, 31, side, frame)
            pic.line(side, 0, side, 31, frame)
        pic.line(2, 2, 29, 2, shade(base, 36))
        pic.line(2, 2, 2, 29, shade(base, 19))
        for x in (4, 26):
            for y in (4, 26):
                pic.rect(x, y, x + 1, y + 1, accent)
        if name.startswith('chemical_') and name != 'chemical_stand':
            pic.rect(5, 7, 26, 24, frame)
            for x in range(7, 26, 4):
                pic.line(x, 8, x, 23, accent, 1)
                pic.line(x, 9, x, 20, shade(accent, 34))
        else:
            sigils = {'darkin_altar': 'darkin', 'spirit_source': 'vastaya', 'hex_cache': 'robot', 'hex_gate_a': 'hex',
                      'hex_gate_b': 'void', 'turret_kit': 'robot', 'chemical_stand': 'zaun', 'dummy_kit': 'yordle', 'fallen_limb': 'robot'}
            pic.poly([(15, 5), (25, 10), (26, 21), (15, 27), (5, 21), (5, 10)], shade(base, -22))
            sigil(pic, sigils[name], 15, 15, 1, frame, accent)
    return pic


def paint_box(pic, u, v, width, height, depth, base, detail, seed):
    rng = random.Random(seed)
    faces = [(u, depth, -17), (u + depth, width, 8), (u + depth + width, depth, -7),
             (u + 2 * depth + width, width, -22)]
    for x0, span, shadow in faces:
        for y in range(v + depth, v + depth + height):
            for x in range(x0, x0 + span):
                edge = -15 if x == x0 or y == v + depth + height - 1 else 7 if y == v + depth else 0
                pic.point(x, y, shade(base, shadow + edge + rng.choice((-4, -2, 0, 0, 0, 3))))
    pic.rect(u + depth, v, u + depth + width - 1, v + depth - 1, shade(base, 17))
    pic.rect(u + depth + width, v, u + depth + width * 2 - 1, v + depth - 1, shade(base, -30))
    pic.line(u + depth + 1, v + depth + height - 2, u + depth + width - 2, v + depth + height - 2, detail)
    return u + depth, v + depth


MECHANICAL = {'hex_golem', 'item_spider', 'blast_bot', 'hex_hound', 'drone', 'limb', 'heal_tower'}
BEASTS = {'item_spider', 'squirrel', 'poro', 'frost_beast', 'hex_hound'}
SMALL_BODIES = {'drone', 'blast_bot', 'heal_tower', 'limb'}


def entity_art(name, base, accent):
    pic = Sprite(128, 112)
    rng = random.Random(name)
    ink = shade(base, -33)
    silver = mix(base, accent, .44)
    light = mix(accent, color(0xe8f8ff), .35)
    for y in range(112):
        for x in range(128):
            band = (y % 12 == 0 or x % 16 == 0)
            pic.point(x, y, shade(base, rng.randint(-4, 4) - (19 if band else 0)))
    # Shared secondary UV tiles for caps, tails, paws, armour and moving mechanical parts.
    for u in range(0, 112, 16):
        for v in (56, 76, 96):
            pic.rect(u, v, u + 11, v + 2, silver)
            pic.rect(u + 1, v + 3, u + 10, v + 6, shade(base, 18))
            pic.line(u + 2, v + 5, u + 9, v + 5, accent)
            pic.point(u + 10, v + 4, light)

    if name in BEASTS:
        body = paint_box(pic, 0, 0, 10, 8, 12, base, silver, name + 'body')
        head = paint_box(pic, 50, 0, 8, 7, 8, base, ink, name + 'head')
        for side, u in enumerate((0, 16, 32, 48)):
            paint_box(pic, u, 30, 3, 6, 4, base, silver, name + str(side))
    elif name in SMALL_BODIES:
        body = paint_box(pic, 0, 0, 8, 8, 8, base, silver, name + 'body')
        head = paint_box(pic, 50, 0, 6, 6, 6, base, ink, name + 'head')
    elif name == 'enderfish':
        body = paint_box(pic, 0, 0, 8, 6, 12, base, silver, name + 'body')
        head = paint_box(pic, 50, 0, 7, 5, 5, base, accent, name + 'head')
    elif name == 'foot':
        body = paint_box(pic, 0, 0, 16, 6, 21, base, silver, name + 'body')
        head = paint_box(pic, 74, 0, 10, 10, 10, base, ink, name + 'ankle')
    else:
        face_material = mix(base, color(0xbd8c72), .58) if name in {'pirate', 'raider', 'gold_merchant', 'darkin_hunter', 'transporter', 'mechanic'} else base
        head = paint_box(pic, 0, 0, 8, 8, 8, face_material, ink, name + 'face')
        body = paint_box(pic, 32, 0, 10, 11, 6, base, silver, name + 'chest')
        for side, u in enumerate((0, 17)):
            paint_box(pic, u, 24, 4, 11, 4, base, silver, name + 'arm' + str(side))
        for side, u in enumerate((34, 54)):
            paint_box(pic, u, 24, 4, 10, 5, shade(base, -14), silver, name + 'leg' + str(side))
        pic.line(body[0], body[1] + 8, body[0] + 9, body[1] + 8, ink, 1)
        pic.rect(body[0] + 4, body[1] + 7, body[0] + 5, body[1] + 8, accent)

    x, y = head
    if name in {'pirate', 'raider', 'gold_merchant', 'darkin_hunter', 'transporter', 'mechanic'}:
        skin = mix(base, color(0xd8ab86), .67)
        pic.rect(x + 1, y + 2, x + 6, y + 6, skin)
        pic.line(x + 1, y + 6, x + 6, y + 6, shade(skin, -25))
        pic.point(x + 3, y + 4, shade(skin, 23))
        if name == 'raider':
            pic.line(x, y + 2, x + 7, y + 2, accent)
        elif name == 'gold_merchant':
            pic.point(x + 6, y + 4, accent)
            pic.line(x + 2, y + 6, x + 5, y + 6, shade(base, -24))
    elif name == 'infected':
        pic.poly([(x, y + 1), (x + 3, y + 2), (x + 5, y + 6), (x + 1, y + 6)], silver)
    if name in MECHANICAL or name in {'hacker', 'jax', 'sentinel'}:
        pic.rect(x + 1, y + 2, x + 4, y + 3, ink)
        pic.line(x + 1, y + 2, x + 4, y + 2, accent)
        pic.point(x + 2, y + 2, light)
    elif name != 'foot':
        eye = ink if name in {'poro', 'squirrel', 'pirate', 'mechanic', 'gold_merchant'} else light
        pic.point(x + 2, y + 3, eye)
        pic.point(x + 5, y + 3, eye)
        pic.point(x + 3, y + 4, silver)
        if name == 'pirate':
            pic.line(x + 4, y + 3, x + 7, y + 1, ink)
        if name == 'poro':
            pic.rect(x + 3, y + 5, x + 4, y + 6, accent)
        if name == 'enderfish':
            pic.point(x + 4, y + 2, light)

    x, y = body
    if name in MECHANICAL or name in {'hacker', 'sentinel'}:
        pic.rect(x + 2, y + 2, x + 5, y + 5, ink)
        pic.line(x + 2, y + 4, x + 5, y + 2, accent)
        pic.point(x + 4, y + 2, light)
    elif name in {'cultist', 'soul_eater', 'infected', 'spirit_guardian', 'frost_beast', 'enderfish'}:
        pic.line(x + 2, y + 1, x + 5, y + 4, accent)
        pic.line(x + 5, y + 4, x + 2, y + 6, silver)
    elif name == 'pirate':
        pic.line(x + 2, y + 1, x + 8, y + 8, silver, 1)
        pic.line(x + 2, y + 1, x + 7, y + 7, accent)
    elif name == 'raider':
        for dx in (1, 4, 7):
            pic.line(x + dx, y + 1, x + dx, y + 7, shade(accent, -47))
        pic.line(x + 1, y + 7, x + 8, y + 7, accent)
    elif name == 'gold_merchant':
        for side in (1, 8):
            pic.line(x + side, y, x + side, y + 9, accent)
        pic.line(x + 2, y + 3, x + 7, y + 3, light)
    elif name == 'dummy':
        for yy in (y + 2, y + 5):
            pic.line(x + 1, yy, x + 8, yy, ink)
        pic.poly([(x + 4, y + 1), (x + 7, y + 4), (x + 4, y + 7), (x + 2, y + 4)], accent)
        pic.point(x + 4, y + 4, color(0x9f5443))
    return pic


def armor_art(material, layer):
    pic = Sprite(64, 32)
    base, accent = map(color, ((0x3c5b74, 0x8ceaf1) if material == 'hextech' else (0x645166, 0xd8a56b)))
    for u, v, width, height, depth in ((0, 0, 8, 8, 8), (16, 16, 8, 12, 4), (40, 16, 4, 12, 4), (0, 16, 4, 12, 4)):
        x, y = paint_box(pic, u, v, width, height, depth, base, shade(accent, -15), material + str(u) + str(v) + str(layer))
        if width >= 8:
            if v == 0:
                pic.line(x + 1, y + 3, x + 6, y + 3, shade(base, -33))
                pic.point(x + 1, y + 3, accent)
                pic.point(x + 6, y + 3, accent)
            else:
                pic.poly([(x + 4, y + 2), (x + 6, y + 5), (x + 4, y + 8), (x + 2, y + 5)], accent)
                pic.point(x + 4, y + 4, shade(accent, 33))
        else:
            pic.line(x, y + 2, x + 3, y + 2, accent)
            pic.line(x, y + 8, x + 3, y + 8, shade(base, -24))
    return pic


def origin_art(name):
    base, accent = map(color, ORIGIN_COLORS[name])
    icon = Sprite(24, 24)
    icon.poly([(11, 0), (20, 4), (23, 11), (20, 20), (11, 23), (3, 20), (0, 11), (3, 4)], shade(accent, -75))
    icon.poly([(11, 2), (19, 5), (21, 11), (19, 18), (11, 21), (5, 18), (2, 11), (5, 5)], shade(base, -10))
    sigil(icon, name, 11, 11, 1, shade(base, -22), accent)

    pic = Sprite(128, 64)
    rng = random.Random(name)
    sky = shade(base, -19)
    haze = mix(base, accent, .40)
    dark = shade(base, -28)
    for y in range(64):
        pic.rect(0, y, 127, y, mix(sky, haze, min(1, y / 51)))
    for _ in range(52):
        x, y = rng.randrange(4, 124), rng.randrange(3, 42)
        pic.point(x, y, mix(sky, accent, rng.uniform(.35, .7)))
    pic.ellipse(94, 22, 14, 14, shade(haze, 18))
    pic.ellipse(94, 22, 11, 11, mix(haze, accent, .55))
    for y, tone in ((44, base), (49, shade(base, -12)), (56, dark)):
        ridge = [(x, y - rng.randrange(2, 12)) for x in range(0, 128, 8)]
        pic.poly([*ridge, (127, y - 3), (127, 63), (0, 63)], tone)
    if name == 'pirate':
        pic.poly([(49, 48), (60, 54), (105, 54), (116, 44), (90, 48)], dark)
        for x, y, size in ((78, 18, 17), (101, 25, 11)):
            pic.line(x, y, x, 49, dark, 1)
            pic.poly([(x - 1, y + 1), (x - size, y + 19), (x - 1, y + 21)], haze)
            pic.line(x, y + 1, x + 8, y + 4, accent)
        for x, y in ((28, 50), (15, 55), (86, 58), (103, 60)):
            pic.line(x, y, x + 14, y, haze)
    elif name == 'ninja':
        for x in (79, 102):
            pic.rect(x - 2, 33, x + 2, 56, dark)
            pic.line(x - 2, 35, x - 2, 51, haze)
        pic.poly([(68, 30), (80, 32), (101, 32), (113, 28), (111, 36), (72, 38)], dark)
        pic.line(70, 31, 111, 31, haze)
        pic.line(79, 42, 103, 42, dark, 1)
        for x, y in ((28, 35), (40, 28), (55, 41), (66, 18)):
            pic.line(x, y, x + 10, y - 2, haze)
    elif name in {'vastaya', 'yordle'}:
        if name == 'yordle':
            for x, height in ((62, 10), (88, 17), (110, 13)):
                pic.rect(x - 2, 51 - height, x + 2, 53, dark)
                pic.ellipse(x, 50 - height, height // 2 + 4, height // 3 + 3, dark)
                pic.line(x - 4, 49 - height, x + 4, 47 - height, haze)
        else:
            pic.line(86, 56, 79, 24, dark, 3)
            for side, top in ((-1, 23), (1, 14), (-1, 13), (1, 29)):
                x = 81 + side * (12 + top % 10)
                pic.line(82, 37, x, top, dark, 1)
                pic.ellipse(x, top, 11, 4, dark)
                pic.line(x - 5, top + 3, x + 5, top + 4, haze)
            for x in (66, 75, 97, 108):
                pic.line(x, 26, x, 40, base)
                pic.point(x, 42, accent)
    elif name in {'hex', 'zaun', 'robot'}:
        for x, y, width in ((55, 38, 14), (71, 22, 15), (91, 30, 22), (116, 40, 10)):
            pic.rect(x, y, x + width, 59, dark)
            pic.rect(x + 3, y - 4, x + width - 4, y, dark)
            for row in range(y + 6, 56, 6):
                for col in range(x + 3, x + width - 1, 4):
                    pic.point(col, row, rng.choice((base, accent, haze)))
        pic.line(49, 54, 111, 47, base, 1)
        pic.line(75, 24, 75, 10, dark, 1)
        pic.point(75, 8, accent)
        if name == 'hex':
            pic.poly([(81, 20), (94, 7), (107, 20), (94, 33)], base)
            sigil(pic, 'hex', 94, 20, 1, dark, accent)
        elif name == 'zaun':
            for x, y in ((61, 28), (75, 17), (104, 24)):
                pic.line(x, y + 10, x, y, dark, 1)
                for step in range(3):
                    pic.ellipse(x + 3 * step, y - step * 4, 3 + step, 2, shade(haze, -step * 5))
            pic.line(65, 42, 103, 42, accent)
        else:
            pic.line(112, 54, 112, 16, dark, 2)
            pic.line(93, 17, 119, 17, dark, 1)
            pic.line(96, 18, 96, 34, haze)
            pic.rect(89, 33, 103, 39, base)
            pic.line(91, 39, 99, 39, accent)
    elif name in {'void', 'ice'}:
        for x, y, width in ((57, 25, 8), (71, 14, 12), (91, 28, 10), (109, 19, 11)):
            pic.poly([(x - width, 56), (x - width + 2, y + 14), (x + 4, y), (x + width, 44), (x + width, 58)], base)
            pic.poly([(x - width, 56), (x + 4, y), (x + 1, 58)], haze)
            pic.line(x + 4, y, x - width + 2, y + 14, accent)
        if name == 'ice':
            for x in (56, 77, 100, 116):
                pic.line(x, 43, x + 6, 35, mix(haze, accent, .42))
        else:
            for x, y, scale in ((57, 26, 1), (95, 23, 2), (115, 31, 1)):
                pic.poly([(x - 4 * scale, y), (x + scale, y - 6 * scale), (x + 4 * scale, y + scale), (x, y + 4 * scale)], dark)
                pic.line(x - 4 * scale, y, x + scale, y - 6 * scale, accent)
                pic.point(x + 6 * scale, y + 3, haze)
    elif name == 'undead':
        for level in range(4):
            x = 61 + level * 7
            y = 48 - level * 5
            pic.rect(x, y, 119 - level * 6, y + 7, dark)
            pic.line(x, y, 119 - level * 6, y, haze)
        pic.rect(85, 34, 95, 56, dark)
        for x, y in ((64, 45), (74, 40), (101, 40), (112, 45), (92, 29)):
            pic.ellipse(x, y, 1, 2, accent)
    elif name == 'noxus':
        for level in range(3):
            y = 32 + level * 7
            pic.poly([(56 - level * 4, y + 5), (70, y), (108, y), (124, y + 6), (123, y + 12), (58, y + 12)], dark)
            pic.line(69, y + 1, 111, y + 1, haze)
        for x in (64, 76, 89, 102, 114):
            pic.rect(x - 1, 29, x + 1, 53, base)
            pic.line(x, 26, x, 33, accent)
    else:
        for x, height in ((57, 25), (72, 37), (101, 36), (118, 25)):
            top = 52 - height
            pic.rect(x - 3, top, x + 3, 54, dark)
            pic.line(x - 2, top, x - 2, 54, haze)
            pic.rect(x - 5, top - 2, x + 5, top + 1, dark)
        pic.poly([(71, 23), (74, 12), (86, 7), (98, 12), (104, 25), (98, 25), (94, 17), (86, 13), (78, 17), (76, 25)], dark)
        pic.line(74, 13, 86, 8, haze)
        for x in (60, 111):
            pic.line(x, 37, x, 45, accent)
            pic.point(x, 36, shade(accent, 28))
    return icon, pic
