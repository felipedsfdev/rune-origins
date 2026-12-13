"""Architectural passes for the existing structure templates in 1.21.1."""

import math


INTERACTIVE = {"chest", "spawner", "brewing_stand", "dropper", "redstone_block", "iron_block", "anvil", "smithing_table", "carrots"}
Y_AXIS = {"axis": "y"}
LANTERN = {"hanging": "true", "waterlogged": "false"}
SLAB = {"type": "bottom", "waterlogged": "false"}


def trim(t, x, y, z, block, props=None, *, replace=None):
    present = t.blocks.get((x, y, z))
    if present:
        (name, _), data = present
        short = name.removeprefix("minecraft:")
        if data or name.startswith("runeorigins:") or short in INTERACTIVE or short.endswith("_bed"):
            return
        if short != "air" and (replace is None or short not in replace):
            return
    if any(x == ex and z == ez and ey <= y < ey + 3 for e in t.entities for ex, ey, ez in [e["blockPos"].values]):
        return
    t.set(x, y, z, block, props)


def strip(t, x, y0, y1, z, block, *, replace=None):
    for y in range(y0, y1 + 1):
        trim(t, x, y, z, block, replace=replace)


def arch(t, center, y, z, half, pillar, trim_block):
    for x in (center - half, center + half):
        strip(t, x, y, y + 4, z, pillar)
        trim(t, x, y, z - 1, trim_block)
        trim(t, x, y + 4, z - 1, trim_block)
    for offset in range(-half, half + 1):
        height = y + (6 if abs(offset) < half - 1 else 5)
        trim(t, center + offset, height, z, trim_block)
        if abs(offset) in (half - 1, half - 2):
            trim(t, center + offset, height - 1, z, pillar)


def altar(t):
    for z in range(2, 18):
        for x in (6, 7, 8, 9, 10):
            if z < 9 or x in (6, 10):
                palette = "red_nether_bricks" if x in (6, 10) else "gilded_blackstone" if z % 3 == 0 and x == 8 else "polished_blackstone"
                trim(t, x, 0, z, palette, replace={"polished_blackstone_bricks"})
    for x in (2, 14):
        for z in (2, 4, 7, 12, 15, 17):
            strip(t, x, 1, 4 if z % 3 else 3, z, "blackstone_wall")
            trim(t, x, 4 if z % 3 else 3, z, "lantern", replace={"blackstone_wall"})
    for z in (5, 10, 16):
        arch(t, 8, 2, z, 4, "polished_blackstone_bricks", "red_nether_bricks")
        trim(t, 8, 9, z, "polished_basalt", Y_AXIS)
        trim(t, 8, 10, z, "red_stained_glass")
    for x in (4, 12):
        for z in (11, 12, 13, 14, 15, 16):
            trim(t, x, 1, z, "red_nether_brick_slab", SLAB)
        for y, offset in ((2, 0), (3, 0), (4, 1), (5, 1)):
            trim(t, x + (offset if x == 4 else -offset), y, 16, "blackstone")
    for x in range(5, 12):
        trim(t, x, 5, 17, "red_stained_glass" if x % 2 else "nether_brick_fence")


def port(t, lateen=False):
    for z in range(4, 32):
        for x in (2, 8):
            if z not in range(12, 17) and z < 23:
                trim(t, x, 4, z, "spruce_fence" if z % 5 else "stripped_spruce_wood")
        trim(t, 5, 3, z, "stripped_spruce_wood" if z % 5 == 0 else "dark_oak_planks", replace={"spruce_planks"})
    for x, z0 in ((17, 3), (26, 19)):
        sail = "cyan_wool" if lateen else "red_wool" if x == 17 else "light_gray_wool"
        edge = "white_wool" if lateen else "yellow_wool" if x == 17 else "brown_wool"
        if lateen:
            for y in range(8, 12):
                for side in range(-3, 4):
                    for z in (z0 + 5, z0 + 6):
                        trim(t, x + side, y, z, "air", replace={"red_wool", "light_gray_wool"})
        for y in range(8, 13):
            span = (y - 7 if lateen else 2 + y % 2)
            for side in range(-3, 4):
                z = z0 + (5 if abs(side) < 2 else 6)
                if abs(side) <= span:
                    paint = edge if (abs(side) == span or y == 10 and side in (-1, 1)) else sail
                    trim(t, x + side, y, z, paint, replace={"red_wool", "light_gray_wool", "dark_oak_planks"})
        for offset in (-3, 3):
            for z in (z0 + 2, z0 + 9):
                trim(t, x + offset, 5, z, "lantern")
        for z in range(z0 + 3, z0 + 9):
            trim(t, x, 3, z, "stripped_dark_oak_wood", replace={"spruce_planks"})
        trim(t, x + 1, 14, z0 + 6, sail)
        trim(t, x + 2, 14, z0 + 6, edge)
    for z in range(23, 33):
        for x in range(1, 10):
            offset = min(x - 1, 9 - x)
            trim(t, x, 8 + offset // 2, z, "dark_oak_planks" if (x + z) % 3 else "spruce_planks")
    for x, z in ((2, 25), (8, 25), (2, 29), (8, 29)):
        for y in (5, 6):
            trim(t, x, y, z, "orange_stained_glass", replace={"spruce_planks"})
    for x, z in ((11, 15), (20, 13), (28, 15)):
        strip(t, x, 4, 8, z, "stripped_dark_oak_wood")
        for dx in range(1, 4):
            trim(t, x + dx, 8, z, "dark_oak_planks")
        trim(t, x + 3, 7, z, "chain", Y_AXIS)
        trim(t, x + 3, 6, z, "lantern", LANTERN)


def mausoleum(t):
    for z in range(2, 26):
        for x in (8, 9, 11, 12, 13, 15, 16):
            palette = "polished_deepslate" if x in (8, 16) else "deepslate_tiles" if (x + z) % 2 else "chiseled_deepslate"
            trim(t, x, 0, z, palette, replace={"deepslate_bricks", "cracked_deepslate_bricks"})
    for z in (4, 9, 14, 19, 24):
        arch(t, 12, 0, z, 4, "polished_deepslate", "deepslate_tile_slab")
        for x in (2, 22):
            strip(t, x, 1, 6, z, "polished_basalt")
            trim(t, x + (1 if x == 2 else -1), 4, z, "soul_lantern")
    for x in (4, 7, 17, 20):
        for y in (3, 4, 5):
            trim(t, x, y, 1, "cyan_stained_glass", replace={"stone_bricks"})
            trim(t, x, y, 26, "cyan_stained_glass", replace={"stone_bricks"})
    for x in range(6, 19):
        trim(t, x, 7, 2, "deepslate_tile_wall", replace={"deepslate_tiles"})
    for x in (5, 19):
        for z in (6, 12, 17, 23):
            trim(t, x, 8, z, "chiseled_deepslate", replace={"polished_deepslate"})
            trim(t, x, 9, z, "soul_lantern")


def rift(t):
    for cx, base, cz in ((17, 1, 17), (12, 10, 17), (17, 19, 22), (22, 28, 16), (17, 37, 15)):
        for angle in range(0, 360, 30):
            dx = round(6 * math.cos(math.radians(angle)))
            dz = round(5 * math.sin(math.radians(angle)))
            x, z = cx + dx, cz + dz
            trim(t, x, base, z, "polished_blackstone" if angle % 60 else "purpur_block",
                 replace={"blackstone", "deepslate_tiles"})
            if angle % 90 == 0:
                for dy in (1, 2, 3):
                    previous = t.blocks.get((x, base + dy, z))
                    if previous:
                        trim(t, x, base + dy, z, "crying_obsidian" if dy == 2 else "smooth_basalt",
                             replace={"smooth_basalt"})
        for dx, dz in ((-5, -2), (2, -5), (5, 2), (-2, 5)):
            x, z = cx + dx, cz + dz
            floor = t.blocks.get((x, base, z))
            if floor and floor[0][0] != "minecraft:air":
                trim(t, x, base + 1, z, "small_amethyst_bud", {"facing": "up", "waterlogged": "false"})
    for y in (4, 8, 13, 17, 22, 26, 31, 35, 40, 44):
        for x, z in ((7, 15), (26, 19), (17, 8), (20, 29)):
            if (x, y, z) not in t.blocks:
                trim(t, x, y, z, "purpur_pillar", Y_AXIS)
                trim(t, x, y - 1, z, "amethyst_block")


def spirit_tree(t, pure):
    floor, rim = ("moss_block", "mossy_stone_bricks") if pure else ("podzol", "polished_blackstone_bricks")
    for x in range(2, 23):
        for z in range(2, 23):
            distance = math.hypot(x - 12, z - 12)
            if 8.4 <= distance <= 9.6:
                trim(t, x, 0, z, rim if (x + z) % 4 else floor, replace={"grass_block", "moss_block", "podzol"})
            if abs(x - 12) <= 1 and 2 <= z <= 8:
                trim(t, x, 0, z, "calcite" if pure else "smooth_basalt", replace={"grass_block", "moss_block", "podzol"})
    for x, z in ((7, 9), (17, 9), (7, 15), (17, 15), (9, 18), (15, 18)):
        for y in (10, 11, 12):
            trim(t, x, y, z, "chain", Y_AXIS)
        trim(t, x, 9, z, "lantern" if pure else "soul_lantern", LANTERN)
    for x, z in ((5, 8), (19, 8), (5, 16), (19, 16), (8, 19), (16, 19)):
        trim(t, x, 1, z, "mossy_cobblestone_wall" if pure else "polished_blackstone_wall")
        trim(t, x, 2, z, "lantern" if pure else "soul_lantern")


def factory(t):
    for x in (2, 7, 11, 17, 22, 26):
        for z in (1, 27):
            strip(t, x, 1, 9, z, "waxed_exposed_cut_copper", replace={"mud_bricks", "oxidized_copper_grate"})
    for x in range(3, 26):
        if not 12 <= x <= 16:
            for y in (5, 6):
                trim(t, x, y, 1, "lime_stained_glass" if x % 3 else "oxidized_cut_copper", replace={"mud_bricks"})
    for x in (5, 10, 18, 23):
        for z in range(3, 26):
            trim(t, x, 6, z, "waxed_oxidized_cut_copper" if z % 5 else "oxidized_copper_grate")
            if z % 5 == 0:
                trim(t, x, 5, z, "lantern", LANTERN)
    for x in range(3, 26):
        for z in (7, 15, 22):
            trim(t, x, 9, z, "oxidized_cut_copper_slab", SLAB)
    for x in (4, 23):
        for z in (5, 23):
            for yy in (9, 12):
                for dx, dz in ((-1, 0), (2, 0), (0, -1), (0, 2)):
                    trim(t, x + dx, yy, z + dz, "weathered_cut_copper_slab", SLAB)


def workshop(t):
    arch(t, 13, 0, 2, 3, "polished_andesite", "waxed_cut_copper")
    for x in (3, 7, 19, 23):
        strip(t, x, 1, 7, 1, "polished_andesite", replace={"deepslate_bricks", "weathered_copper_grate"})
        trim(t, x, 5, 0, "lantern")
    for x in range(3, 24):
        if x not in range(10, 17):
            for y in (3, 4, 5):
                trim(t, x, y, 1, "cyan_stained_glass" if x % 4 else "weathered_cut_copper", replace={"deepslate_bricks"})
    for x in range(3, 23):
        for peak in (5, 12, 19):
            for z in range(peak, peak + 5):
                raised = 4 - (z - peak)
                trim(t, x, 7 + raised, z, "cyan_stained_glass" if z == peak else "weathered_cut_copper")
            trim(t, x, 7, peak, "air", replace={"weathered_copper_grate"})
    for z in (3, 7, 11, 15, 19, 23):
        for x in (11, 15):
            trim(t, x, 0, z, "waxed_exposed_cut_copper", replace={"polished_andesite"})
            trim(t, x, 6, z, "chain", Y_AXIS)
            trim(t, x, 5, z, "lantern", LANTERN)


def arena(t):
    for x in range(8, 29):
        for z in range(8, 29):
            d = math.hypot(x - 18, z - 18)
            if 8.5 <= d <= 9.4 or abs(x - 18) + abs(z - 18) in (3, 6):
                trim(t, x, 0, z, "cut_red_sandstone" if (x + z) % 2 else "red_nether_bricks", replace={"red_sandstone"})
    arch(t, 18, 3, 4, 4, "red_nether_bricks", "chiseled_red_sandstone")
    for degrees in (20, 45, 70, 95, 120, 145, 170, 195, 220, 320, 345):
        phi = math.radians(degrees)
        x, z = round(18 + 16.5 * math.cos(phi)), round(18 + 16.5 * math.sin(phi))
        strip(t, x, 6, 10, z, "polished_blackstone_bricks", replace={"nether_brick_fence"})
        trim(t, x, 11, z, "chiseled_red_sandstone")
        if degrees % 2 == 0:
            trim(t, x, 12, z, "lantern")
    for x, z in ((11, 18), (25, 18), (18, 10), (18, 27)):
        trim(t, x, 0, z, "chiseled_red_sandstone", replace={"red_sandstone"})


def village(t):
    for cx, cz, red in ((8, 8, True), (26, 8, False), (8, 26, False), (26, 26, True), (17, 18, True)):
        cap = "red_mushroom_block" if red else "brown_mushroom_block"
        for dx, dz in ((0, 4), (3, 3), (-3, 3), (4, 0), (-4, 0), (2, -4), (-2, -4)):
            trim(t, cx + dx, 6, cz + dz, "smooth_sandstone" if (dx + dz) % 2 else "mushroom_stem", replace={cap})
        for dx in range(-5, 6):
            for dz in range(-5, 6):
                if 18 <= dx * dx + dz * dz <= 28 and (dx + dz) % 3 != 0:
                    trim(t, cx + dx, 4, cz + dz, cap)
        for dx, dz in ((-5, 1), (5, -1)):
            trim(t, cx + dx, 5, cz + dz, "chain", Y_AXIS, replace={cap})
            trim(t, cx + dx, 4, cz + dz, "lantern", LANTERN)
        for x in (cx - 2, cx + 2):
            trim(t, x, 0, cz - 4, "stripped_birch_wood")
            trim(t, x, 1, cz - 4, "azalea")
        for x, z in ((cx - 3, cz + 2), (cx + 3, cz - 2)):
            trim(t, x, 3, z, "pink_stained_glass" if red else "yellow_stained_glass", replace={"mushroom_stem"})
    for x in range(13, 23):
        for z in range(12, 24):
            if 5.5 <= math.hypot(x - 17, z - 17) <= 6.4:
                trim(t, x, 0, z, "packed_mud", replace={"coarse_dirt", "rooted_dirt"})
    for x, z in ((12, 17), (22, 18), (17, 11), (17, 24)):
        strip(t, x, 1, 3, z, "birch_fence")
        trim(t, x, 4, z, "lantern")


def igloo(t, aurora=False):
    glass = "purple_stained_glass" if aurora else "light_blue_stained_glass"
    for y in range(1, 6):
        for x in range(3, 14):
            for z in range(6, 16):
                distance = math.hypot(x - 8, z - 11)
                if z >= 8 and (x + z + 2 * y) % (4 if aurora else 6) == 0 and distance >= 2:
                    trim(t, x, y, z, "blue_ice" if y in (1, 4) else glass, replace={"snow_block"})
    for y, radius in ((6, 2), (7, 1)):
        for x in range(8 - radius, 9 + radius):
            for z in range(11 - radius, 12 + radius):
                trim(t, x, y, z, "snow_block" if (x + z) % 2 else "packed_ice")
    for z in range(2, 13):
        for x in (7, 9):
            trim(t, x, 0, z, "polished_diorite", replace={"packed_ice"})
    for x in (5, 11):
        strip(t, x, 0, 1, 4, "packed_ice")
        trim(t, x, 2, 4, "soul_lantern")
    for x in (7, 9):
        trim(t, x, 3, 8, "soul_lantern", LANTERN)
    trim(t, 8, 8, 11, glass)


def apply_art(name, template):
    decorators = {"darkin_altar": altar, "pirate_port": port, "soul_mausoleum": mausoleum, "void_rift": rift,
                  "chemical_plant": factory, "robot_workshop": workshop, "noxian_arena": arena,
                  "mushroom_village": village, "glacial_igloo": igloo}
    if name == "spirit_tree":
        spirit_tree(template, True)
    elif name == "spirit_tree_corrupted":
        spirit_tree(template, False)
    elif name == "pirate_port_lateen":
        port(template, lateen=True)
    elif name == "glacial_igloo_aurora":
        igloo(template, aurora=True)
    else:
        decorators[name](template)
