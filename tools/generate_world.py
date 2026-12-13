"""Build the native NBT structure templates and world-generation registries."""

from dataclasses import dataclass
import gzip
import math
import random
import struct

from generate_resources import DATA, NS, loc, write_json
from structure_art import apply_art


@dataclass(frozen=True)
class Sequence:
    element_type: int
    values: list


@dataclass(frozen=True)
class Byte:
    value: int


@dataclass(frozen=True)
class Short:
    value: int


def nbt_type(value):
    return {Byte: 1, Short: 2, int: 3, float: 6, str: 8, Sequence: 9, dict: 10}[type(value)]


def nbt_text(text):
    data = text.encode("utf-8")
    return struct.pack(">H", len(data)) + data


def nbt_payload(value):
    tag_type = nbt_type(value)
    if tag_type == 1:
        return struct.pack(">b", value.value)
    if tag_type == 2:
        return struct.pack(">h", value.value)
    if tag_type == 3:
        return struct.pack(">i", value)
    if tag_type == 6:
        return struct.pack(">d", value)
    if tag_type == 8:
        return nbt_text(value)
    if tag_type == 9:
        return struct.pack(">Bi", value.element_type, len(value.values)) + b"".join(nbt_payload(entry) for entry in value.values)
    return b"".join(bytes([nbt_type(entry)]) + nbt_text(key) + nbt_payload(entry) for key, entry in value.items()) + b"\0"


class Template:
    def __init__(self, width, height, depth):
        self.size = [width, height, depth]
        self.blocks = {}
        self.entities = []

    def set(self, x, y, z, name, props=None, tag=None):
        assert 0 <= x < self.size[0] and 0 <= y < self.size[1] and 0 <= z < self.size[2], (self.size, x, y, z, name)
        self.blocks[x, y, z] = (loc(name), tuple(sorted((props or {}).items()))), tag

    def fill(self, start, end, block, props=None):
        for y in range(start[1], end[1] + 1):
            for z in range(start[2], end[2] + 1):
                for x in range(start[0], end[0] + 1):
                    self.set(x, y, z, block, props)

    def walls(self, x0, y0, z0, x1, y1, z1, material):
        self.fill((x0, y0, z0), (x1, y1, z0), material)
        self.fill((x0, y0, z1), (x1, y1, z1), material)
        self.fill((x0, y0, z0 + 1), (x0, y1, z1 - 1), material)
        self.fill((x1, y0, z0 + 1), (x1, y1, z1 - 1), material)

    def chest(self, x, y, z, table):
        self.set(x, y, z, "chest", {"facing": "south", "type": "single", "waterlogged": "false"},
                 {"id": "minecraft:chest", "LootTable": NS + "chests/" + table})

    def mob(self, x, y, z, name):
        self.entities.append({"pos": Sequence(6, [x + .5, float(y), z + .5]), "blockPos": Sequence(3, [x, y, z]),
                              "nbt": {"id": loc(name), "PersistenceRequired": Byte(1)}})

    def spawner(self, x, y, z, name):
        self.set(x, y, z, "spawner", tag={"id": "minecraft:mob_spawner", "Delay": Short(75), "MinSpawnDelay": Short(160), "MaxSpawnDelay": Short(440),
                 "SpawnCount": Short(2), "MaxNearbyEntities": Short(8), "RequiredPlayerRange": Short(14), "SpawnRange": Short(5),
                 "SpawnData": {"entity": {"id": loc(name)}}})

    def stairs(self, x, y, z, name, facing):
        self.set(x, y, z, name, {"facing": facing, "half": "bottom", "shape": "straight", "waterlogged": "false"})

    def save(self, name):
        palette = {}
        blocks = []
        for position, (state, data) in sorted(self.blocks.items(), key=lambda item: (item[0][1], item[0][0], item[0][2])):
            index = palette.setdefault(state, len(palette))
            block = {"pos": Sequence(3, list(position)), "state": index}
            if data:
                block["nbt"] = data
            blocks.append(block)
        states = [{"Name": name, **({"Properties": dict(props)} if props else {})} for name, props in palette]
        template = {"DataVersion": 3955, "size": Sequence(3, self.size), "palette": Sequence(10, states),
                    "blocks": Sequence(10, blocks), "entities": Sequence(10, self.entities)}
        target = DATA / f"structure/{name}.nbt"
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_bytes(gzip.compress(b"\x0a\0\0" + nbt_payload(template), mtime=0))


def altar():
    t = Template(17, 12, 19)
    t.fill((1, 0, 1), (15, 0, 17), "polished_blackstone_bricks")
    t.fill((5, 1, 4), (11, 1, 14), "chiseled_polished_blackstone")
    t.fill((6, 2, 9), (10, 2, 14), "polished_blackstone")
    t.set(8, 3, 12, NS + "darkin_altar")
    for x in (3, 13):
        for z in (4, 9, 14):
            t.fill((x, 1, z), (x, 7, z), "polished_basalt", {"axis": "y"})
            t.set(x, 8, z, "redstone_block")
            t.set(x, 9, z, "nether_brick_wall")
    t.fill((3, 7, 13), (13, 7, 14), "nether_bricks")
    t.fill((4, 8, 13), (12, 8, 14), "red_nether_bricks")
    for x in (6, 10):
        t.set(x, 2, 6, "red_candle", {"candles": "4", "lit": "true", "waterlogged": "false"})
        t.chest(x, 3, 14, "altar")
    t.stairs(8, 1, 3, "polished_blackstone_brick_stairs", "south")
    t.mob(8, 1, 2, NS + "darkin_hunter")
    t.mob(6, 2, 10, NS + "cultist")
    t.mob(10, 2, 10, NS + "cultist")
    return t


def port():
    t = Template(34, 17, 34)
    t.fill((2, 2, 3), (8, 3, 31), "spruce_planks")
    t.fill((8, 2, 13), (31, 3, 16), "spruce_planks")
    for x in (3, 7, 16, 22, 29):
        for z in ((4, 12, 22, 30) if x < 8 else (13, 16)):
            t.fill((x, 0, z), (x, 4, z), "stripped_spruce_log", {"axis": "y"})
            if x % 2 == 1:
                t.set(x, 5, z, "lantern")
    for x, anchor, sail in [(17, 3, "red_wool"), (26, 19, "light_gray_wool")]:
        z0 = anchor
        for y, half in [(0, 2), (1, 3), (2, 3), (3, 3)]:
            for z in range(z0, z0 + 12):
                span = max(0, half - (2 if z in (z0, z0 + 11) else 1 if z in (z0 + 1, z0 + 10) else 0))
                t.fill((x - span, y, z), (x + span, y, z), "dark_oak_planks" if y < 3 else "spruce_planks")
        for side in (-3, 3):
            t.fill((x + side, 4, z0 + 2), (x + side, 4, z0 + 9), "dark_oak_fence")
        t.fill((x, 4, z0 + 6), (x, 14, z0 + 6), "stripped_dark_oak_log", {"axis": "y"})
        t.fill((x - 3, 12, z0 + 6), (x + 3, 12, z0 + 6), "dark_oak_planks")
        t.fill((x - 2, 8, z0 + 6), (x + 2, 11, z0 + 6), sail)
        t.fill((x - 3, 9, z0 + 5), (x + 3, 10, z0 + 5), sail)
        for n in range(3):
            t.chest(x + n - 1, 4, z0 + 8, "port")
        t.mob(x - 1, 4, z0 + 3, NS + "pirate")
        t.mob(x + 1, 4, z0 + 8, NS + "pirate")
    t.walls(2, 4, 24, 8, 7, 31, "spruce_planks")
    t.fill((1, 8, 23), (9, 8, 32), "dark_oak_planks")
    t.fill((4, 4, 24), (5, 6, 24), "air")
    for x, z in [(3, 28), (7, 28), (3, 30), (7, 30), (4, 9)]:
        t.chest(x, 4, z, "port")
    t.mob(5, 4, 29, NS + "gold_merchant")
    for x, z in [(5, 10), (5, 18), (13, 14), (24, 14)]:
        t.mob(x, 4, z, NS + "raider")
    return t


def mausoleum():
    t = Template(25, 12, 28)
    t.fill((1, 1, 1), (23, 8, 26), "air")
    t.fill((1, 0, 1), (23, 0, 26), "deepslate_bricks")
    t.walls(1, 1, 1, 23, 6, 26, "stone_bricks")
    t.fill((1, 7, 1), (23, 7, 26), "deepslate_tiles")
    t.fill((3, 8, 4), (21, 8, 23), "polished_deepslate")
    t.fill((7, 9, 8), (17, 9, 19), "deepslate_tiles")
    t.fill((10, 10, 12), (14, 10, 16), "chiseled_deepslate")
    t.fill((11, 1, 1), (13, 4, 1), "air")
    t.fill((11, 0, 2), (13, 0, 24), "cracked_deepslate_bricks")
    for x in (4, 20):
        for z in (4, 9, 14, 19, 24):
            t.fill((x, 1, z), (x, 6, z), "polished_deepslate")
            t.set(x + (1 if x == 4 else -1), 1, z, "soul_lantern")
            t.set(x + (2 if x == 4 else -2), 0, z, "soul_sand")
            if z % 3 == 0:
                t.mob(x + (3 if x == 4 else -3), 1, z, NS + "soul_eater")
            if z in (9, 19, 24):
                t.chest(x + (2 if x == 4 else -2), 1, z + 1, "mausoleum")
    t.mob(12, 1, 24, NS + "soul_eater")
    t.mob(12, 1, 13, NS + "soul_eater")
    for x in (9, 15):
        t.spawner(x, 1, 21, NS + "soul_eater")
    t.chest(12, 1, 25, "mausoleum")
    return t


def void_rift():
    t = Template(35, 45, 35)
    rng = random.Random(713)
    center = [(17, 17), (12, 17), (17, 22), (22, 16), (17, 15)]
    floors = [1, 10, 19, 28, 37]
    for i, ((cx, cz), base) in enumerate(zip(center, floors)):
        rx, rz = (11 - i, 9 - i // 2)
        for x in range(cx - rx, cx + rx + 1):
            for z in range(cz - rz, cz + rz + 1):
                d = ((x-cx)/rx)**2 + ((z-cz)/rz)**2
                if d > 1.18:
                    continue
                t.set(x, base, z, "deepslate_tiles" if d < .3 else "blackstone")
                if rng.random() < .025 + (4-i)*.026:
                    t.set(x, base, z, NS + "void_ore")
                for dy in range(1, 8):
                    if d < 1.05 - abs(dy - 4)*.055:
                        t.set(x, base + dy, z, "air")
                    elif d < 1.15 and rng.random() < .14 + (4-i) * .035:
                        t.set(x, base + dy, z, NS + "void_ore" if rng.random() < .25 else "smooth_basalt")
        for dx, dz in [(-4, -3), (4, 3), (-3, 4), (3, -4)]:
            t.set(cx + dx, base + 1, cz + dz, "amethyst_cluster", {"facing": "up", "waterlogged": "false"})
        for n in range(3 + (4-i)*2):
            x, z = cx + rng.randint(-4, 4), cz + rng.randint(-3, 3)
            t.mob(x, base + 1, z, NS + "enderfish")
        if i < 3:
            t.spawner(cx - 4, base + 1, cz + 3, NS + "enderfish")
            t.chest(cx + 5, base + 1, cz, "rift")
    # An open spiral joins every chamber. Landings connect back to the galleries.
    ring = [(x, 15) for x in range(11, 24)] + [(23, z) for z in range(16, 26)]
    ring += [(x, 25) for x in range(22, 10, -1)] + [(11, z) for z in range(24, 15, -1)]
    for level in range(1, 44):
        x, z = ring[(level - 1) % len(ring)]
        nx, nz = ring[level % len(ring)]
        edge = "east" if nx > x else "west" if nx < x else "south" if nz > z else "north"
        t.stairs(x, level, z, "polished_blackstone_brick_stairs", edge)
        for dy in (1, 2):
            if level + dy < 45:
                t.set(x, level + dy, z, "air")
        if level in floors:
            cx, cz = center[floors.index(level)]
            t.fill((min(x, cx), level, z), (max(x, cx), level, z), "polished_blackstone")
            t.fill((cx, level, min(z, cz)), (cx, level, max(z, cz)), "polished_blackstone")
    t.mob(17, 2, 17, NS + "jax")
    return t


def spirit_tree(pure):
    t = Template(25, 23, 25)
    rng = random.Random(37)
    for x in range(1, 24):
        for z in range(1, 24):
            distance = math.hypot(x - 12, z - 12)
            if distance < 10:
                t.set(x, 0, z, rng.choice(["moss_block", "grass_block", "podzol"]))
                if 5.1 < distance < 9 and rng.random() < .12:
                    t.set(x, 1, z, rng.choice(["pink_petals", "poppy", "lily_of_the_valley"]))
    for y in range(1, 17):
        radius = 2 if y < 6 else 1
        for x in range(12-radius, 13+radius):
            for z in range(12-radius, 13+radius):
                if abs(x - 12) + abs(z - 12) <= radius + 1:
                    t.set(x, y, z, NS + "spirit_wood")
    t.set(12, 2, 10, NS + "spirit_source" if pure else "crying_obsidian")
    for dx, dz in [(1, 0), (-1, 0), (0, 1), (0, -1), (1, 1), (-1, -1)]:
        for step in range(2, 7):
            t.set(12 + dx * step, 7 + step, 12 + dz * step, NS + "spirit_wood")
            if step < 5:
                t.set(12 + dx * step, 1, 12 + dz * step, NS + "spirit_wood")
    for cx, cy, cz, radius in [(12, 16, 12, 7), (7, 13, 12, 4), (17, 13, 12, 4), (12, 13, 7, 4), (12, 13, 17, 4)]:
        for x in range(cx-radius, cx+radius+1):
            for z in range(cz-radius, cz+radius+1):
                for y in range(cy-3, cy+4):
                    if ((x-cx)/radius)**2 + ((z-cz)/radius)**2 + ((y-cy)/3.5)**2 < rng.uniform(.78, 1.12) and (x,y,z) not in t.blocks:
                        t.set(x, y, z, "cherry_leaves" if pure else "azalea_leaves", {"persistent": "true", "distance": "1", "waterlogged": "false"})
    t.chest(9, 1, 7, "tree")
    t.chest(15, 1, 8, "tree")
    for x, z in [(8, 8), (16, 8), (8, 16), (16, 16)]:
        t.set(x, 1, z, "lantern" if pure else "soul_lantern")
    t.mob(12, 1, 4, NS + "spirit_guardian")
    return t


def factory():
    t = Template(29, 14, 29)
    t.fill((1, 1, 1), (27, 9, 27), "air")
    t.fill((1, 0, 1), (27, 0, 27), "deepslate_tiles")
    t.walls(1, 1, 1, 27, 7, 27, "mud_bricks")
    t.fill((1, 8, 1), (27, 8, 27), "oxidized_copper_grate")
    t.fill((12, 1, 1), (16, 4, 1), "air")
    for x in (4, 24):
        t.fill((x, 5, 1), (x + 1, 6, 1), "lime_stained_glass")
        t.fill((x, 4, 4), (x, 4, 23), "oxidized_cut_copper")
    for x, z, shade in [(4, 4, "green"), (17, 4, "violet"), (4, 16, "amber"), (17, 16, "green")]:
        t.fill((x, 0, z), (x+7, 0, z+7), NS + "chemical_" + shade)
        t.walls(x, 1, z, x+7, 1, z+7, "waxed_oxidized_cut_copper")
        t.fill((x+3, 1, z), (x+4, 1, z), "air")
        t.set(x+6, 1, z+6, NS + "chemical_stand")
        t.set(x+5, 1, z+6, "brewing_stand")
        t.chest(x+2, 1, z+5, "factory")
        t.chest(x+1, 1, z+5, "factory")
        t.mob(x+2, 1, z+3, NS + "infected")
        t.mob(x+5, 1, z+2, NS + "infected")
    for x in (4, 23):
        for z in (5, 23):
            t.fill((x, 8, z), (x+1, 12, z+1), "exposed_copper")
            t.fill((x, 13, z), (x+1, 13, z+1), "copper_grate")
    t.spawner(14, 1, 21, NS + "infected")
    t.mob(15, 1, 4, NS + "transporter")
    return t


def workshop():
    t = Template(26, 13, 27)
    t.fill((1, 1, 1), (24, 9, 25), "air")
    t.fill((1, 0, 1), (24, 0, 25), "polished_andesite")
    t.walls(1, 1, 1, 24, 6, 25, "deepslate_bricks")
    t.fill((1, 7, 1), (24, 7, 25), "weathered_copper_grate")
    t.fill((11, 1, 1), (15, 4, 1), "air")
    t.walls(3, 1, 16, 10, 4, 23, "stripped_oak_log")
    t.fill((6, 2, 16), (8, 3, 16), "glass_pane")
    t.fill((10, 1, 19), (10, 2, 20), "air")
    t.fill((3, 5, 16), (10, 5, 23), "spruce_planks")
    t.set(4, 1, 20, "cyan_bed", {"part": "foot", "facing": "south", "occupied": "false"})
    t.set(4, 1, 21, "cyan_bed", {"part": "head", "facing": "south", "occupied": "false"})
    t.set(4, 0, 20, "iron_block")
    t.set(4, 0, 21, "iron_block")
    for x, z in [(4, 5), (5, 5), (6, 5), (20, 19), (21, 19), (9, 19), (16, 24)]:
        t.chest(x, 1, z, "workshop")
    for x in (4, 17, 21):
        t.fill((x, 4, 5), (x, 4, 22), "cut_copper")
        t.set(x, 3, 13, "lantern", {"hanging": "true", "waterlogged": "false"})
    for x, z in [(19, 7), (20, 8), (21, 9), (21, 12)]:
        t.set(x, 0, z, "iron_block")
    t.set(19, 1, 7, NS + "hex_cache")
    t.set(22, 1, 7, NS + "hex_cache")
    t.set(11, 1, 22, "smithing_table")
    t.set(12, 1, 22, "anvil")
    t.mob(7, 1, 20, NS + "mechanic")
    t.mob(14, 2, 8, NS + "drone")
    t.mob(7, 2, 15, NS + "drone")
    t.mob(19, 1, 10, NS + "item_spider")
    t.mob(21, 1, 22, NS + "hex_hound")
    t.mob(5, 1, 8, NS + "hacker")
    t.mob(19, 1, 15, NS + "hacker")
    t.set(23, 1, 21, "dropper", {"facing": "up", "triggered": "false"})
    t.set(23, 0, 21, "redstone_block")
    return t


def arena():
    t = Template(37, 14, 37)
    for x in range(1, 36):
        for z in range(1, 36):
            d = math.hypot(x-18, z-18)
            if d > 17.8:
                continue
            t.set(x, 0, z, "red_sandstone" if d < 12 else "polished_blackstone_bricks")
            if 11 < d <= 17.8:
                y = 1 + int(d - 11)
                t.fill((x, 1, z), (x, y, z), "blackstone" if y % 2 else "polished_blackstone")
                if 16 < d and (x + z) % 3 == 0:
                    t.set(x, min(12, y+1), z, "nether_brick_fence")
            elif d < 11:
                t.fill((x, 1, z), (x, 6, z), "air")
    t.fill((16, 1, 1), (20, 9, 12), "air")
    t.fill((16, 0, 1), (20, 0, 12), "red_nether_bricks")
    for x, z in [(10, 12), (26, 12), (10, 24), (26, 24)]:
        t.fill((x, 1, z), (x, 5, z), "red_nether_bricks")
        t.set(x, 6, z, NS + "noxian_banner")
        t.chest(x, 1, z+1, "arena")
    for x, z in [(14, 23), (23, 23)]:
        t.spawner(x, 1, z, "minecraft:vindicator")
    t.mob(18, 1, 19, NS + "sentinel")
    t.mob(14, 1, 14, "minecraft:vindicator")
    t.mob(22, 1, 15, "minecraft:pillager")
    t.mob(18, 1, 24, "minecraft:ravager")
    return t


def mushroom_village():
    t = Template(35, 16, 35)
    t.fill((3, 0, 16), (31, 0, 19), "rooted_dirt")
    t.fill((16, 0, 2), (19, 0, 32), "coarse_dirt")
    for cx, cz, cap in [(8, 8, "red_mushroom_block"), (26, 8, "brown_mushroom_block"), (8, 26, "brown_mushroom_block"), (26, 26, "red_mushroom_block"), (17, 18, "red_mushroom_block")]:
        t.fill((cx-3, 0, cz-3), (cx+3, 0, cz+3), "birch_planks")
        t.walls(cx-3, 1, cz-3, cx+3, 5, cz+3, "mushroom_stem")
        t.fill((cx, 1, cz-3), (cx+1, 2, cz-3), "air")
        t.set(cx-3, 3, cz, "orange_stained_glass")
        t.set(cx+3, 3, cz, "lime_stained_glass")
        for y, radius in [(5, 5), (6, 5), (7, 4), (8, 3)]:
            for x in range(cx-radius, cx+radius+1):
                for z in range(cz-radius, cz+radius+1):
                    if math.hypot(x-cx, z-cz) <= radius+.35:
                        t.set(x, y, z, cap)
        t.set(cx-1, 1, cz+1, "lantern")
        t.chest(cx+2, 1, cz+1, "mushroom")
        t.mob(cx+1, 1, cz-2, NS + "squirrel")
        t.mob(cx-1, 1, cz, "minecraft:villager")
        t.set(cx-2, 1, cz+1, "orange_bed", {"part": "foot", "facing": "south", "occupied": "false"})
        t.set(cx-2, 1, cz+2, "orange_bed", {"part": "head", "facing": "south", "occupied": "false"})
    for x in range(15, 20):
        for z in range(25, 31):
            t.set(x, 0, z, NS + "fertile_soil", {"moisture": "7"})
            t.set(x, 1, z, "carrots", {"age": str((x+z) % 8)})
    t.mob(31, 1, 17, NS + "foot")
    return t


def igloo():
    t = Template(16, 10, 19)
    t.fill((4, 0, 3), (12, 0, 16), "packed_ice")
    t.fill((5, 1, 6), (11, 5, 14), "air")
    for y, radius in [(1, 5), (2, 5), (3, 4), (4, 3), (5, 2)]:
        for x in range(8-radius, 9+radius):
            for z in range(11-radius, 12+radius):
                if radius-1 < math.hypot(x-8, z-11) <= radius+.3 or y == 5 and math.hypot(x-8, z-11) <= radius:
                    t.set(x, y, z, "snow_block")
    t.walls(6, 1, 3, 10, 2, 7, "snow_block")
    t.fill((6, 3, 3), (10, 3, 7), "snow_block")
    t.fill((7, 1, 3), (9, 2, 9), "air")
    t.set(6, 1, 12, "light_blue_bed", {"part": "foot", "facing": "south", "occupied": "false"})
    t.set(6, 1, 13, "light_blue_bed", {"part": "head", "facing": "south", "occupied": "false"})
    t.set(9, 1, 13, "soul_lantern")
    t.chest(10, 1, 12, "igloo")
    t.mob(8, 1, 10, NS + "poro")
    t.mob(9, 1, 10, NS + "poro")
    t.mob(13, 1, 12, NS + "frost_beast")
    return t


def generate():
    templates = {
        "darkin_altar": (altar(), "hills", 35, 8, 0, "surface"),
        "pirate_port": (port(), "coastal", 27, 6, -2, "surface"),
        "soul_mausoleum": (mausoleum(), "woods", 37, 8, 0, "surface"),
        "void_rift": (void_rift(), "overworld", 36, 8, -54, "underground"),
        "spirit_tree": (spirit_tree(True), "woods", 33, 7, 0, "surface"),
        "chemical_plant": (factory(), "industries", 41, 9, 0, "surface"),
        "robot_workshop": (workshop(), "industries", 31, 7, 0, "surface"),
        "noxian_arena": (arena(), "hills", 43, 9, 0, "surface"),
        "mushroom_village": (mushroom_village(), "mushrooms", 35, 8, 0, "surface"),
        "glacial_igloo": (igloo(), "cold", 26, 6, 0, "surface"),
    }
    for name, variant in {"spirit_tree_corrupted": spirit_tree(False), "pirate_port_lateen": port(), "glacial_igloo_aurora": igloo()}.items():
        apply_art(name, variant)
        variant.save(name)
    for index, (name, (template, biome, spacing, separation, start, placement)) in enumerate(templates.items()):
        apply_art(name, template)
        template.save(name)
        structure = {"type": "minecraft:jigsaw", "biomes": f"#{NS}{biome}", "max_distance_from_center": 80,
                     "size": 1, "spawn_overrides": {}, "start_height": {"absolute": start}, "start_pool": NS + name,
                     "step": placement + "_structures", "terrain_adaptation": "beard_thin" if placement == "surface" and name != "pirate_port" else "none",
                     "use_expansion_hack": False}
        if placement == "surface":
            structure["project_start_to_heightmap"] = "WORLD_SURFACE_WG"
        write_json(DATA / f"worldgen/structure/{name}.json", structure)
        variants = {"spirit_tree": ("spirit_tree_corrupted", 9), "pirate_port": ("pirate_port_lateen", 3),
                    "glacial_igloo": ("glacial_igloo_aurora", 3)}
        variant = variants.get(name)
        elements = [(name, variant[1] if variant else 1)]
        if variant:
            elements.append((variant[0], 1))
        write_json(DATA / f"worldgen/template_pool/{name}.json", {"fallback": "minecraft:empty", "elements": [
            {"weight": weight, "element": {"element_type": "minecraft:single_pool_element", "location": NS + piece,
             "processors": "minecraft:empty", "projection": "rigid"}} for piece, weight in elements]})
        write_json(DATA / f"worldgen/structure_set/{name}.json", {"structures": [{"structure": NS + name, "weight": 1}],
            "placement": {"type": "minecraft:random_spread", "spacing": spacing, "separation": separation, "salt": 10862349 + index * 34927}})
    for name, biomes in {
        "overworld": ["#minecraft:is_overworld"], "coastal": ["#minecraft:is_beach", "#minecraft:is_ocean"],
        "hills": ["#minecraft:is_mountain", "minecraft:windswept_hills", "minecraft:plains", "minecraft:savanna", "minecraft:desert", "minecraft:badlands"],
        "woods": ["#minecraft:is_forest", "minecraft:cherry_grove", "minecraft:meadow", "minecraft:dark_forest"],
        "industries": ["minecraft:plains", "minecraft:savanna", "minecraft:desert", "minecraft:badlands", "minecraft:stony_shore", "minecraft:windswept_gravelly_hills", "minecraft:sunflower_plains"],
        "mushrooms": ["minecraft:mushroom_fields", "minecraft:dark_forest", "minecraft:old_growth_pine_taiga", "minecraft:flower_forest"],
        "cold": ["minecraft:snowy_plains", "minecraft:snowy_taiga", "minecraft:ice_spikes", "minecraft:grove"],
    }.items():
        write_json(DATA / f"tags/worldgen/biome/{name}.json", {"values": biomes})
    for name, structures in {
        "villages": ["#minecraft:village", NS + "mushroom_village"],
        "igloos": [NS + "glacial_igloo", "minecraft:igloo"],
        "pirate_ships": ["minecraft:shipwreck", "minecraft:shipwreck_beached"],
        "pirate_harbors": [NS + "pirate_port"],
    }.items():
        write_json(DATA / f"tags/worldgen/structure/{name}.json", {"values": structures})


if __name__ == "__main__":
    generate()
