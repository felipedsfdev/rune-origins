"""Generate checked-in 1.21.1 item, block, recipe and loot resources."""

from pathlib import Path
import json
import random
import struct
import zlib


ROOT = Path(__file__).resolve().parents[1] / "src/main/resources"
ASSETS = ROOT / "assets/runeorigins"
DATA = ROOT / "data/runeorigins"
NS = "runeorigins:"


def write_json(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


def color(number):
    return ((number >> 16) & 255, (number >> 8) & 255, number & 255, 255)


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
        for n in range(steps + 1):
            x = round(x0 + (x1 - x0) * n / steps)
            y = round(y0 + (y1 - y0) * n / steps)
            self.rect(x-size, y-size, x+size, y+size, rgba)

    def shape(self, lines, palette):
        for y, row in enumerate(lines):
            for x, token in enumerate(row):
                if token in palette:
                    self.point(x, y, palette[token])

    def save(self, destination):
        destination.parent.mkdir(parents=True, exist_ok=True)
        def chunk(kind, data):
            return struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data))
        rows = b"".join(b"\0" + bytes(n for pixel in row for n in pixel) for row in self.pixels)
        png = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", self.width, self.height, 8, 6, 0, 0, 0))
        destination.write_bytes(png + chunk(b"IDAT", zlib.compress(rows, 9)) + chunk(b"IEND", b""))


ITEMS = {
    "pirate_trinket": ("Bugiganga do cais", "Dock Trinket", "gem", 0x7c4a26, 0xe8b75f),
    "pirate_rum": ("Rum dos Corsários", "Corsair Rum", "bottle", 0x764433, 0xf1a349),
    "certificate": ("Certificado de boa conduta", "Good Conduct Certificate", "scroll", 0xd5ac76, 0x8b3044),
    "satchel": ("Saco do corsário", "Corsair Satchel", "satchel", 0x89463d, 0xf5c479),
    "umbrella": ("Guarda-chuva", "Umbrella", "umbrella", 0x4b456f, 0xc0a5df),
    "void_crystal": ("Cristal do Vazio", "Void Crystal", "gem", 0x6c359c, 0xe9a0ff),
    "spirit_petal": ("Pétala espiritual", "Spirit Petal", "petal", 0x935c96, 0xf2b8e5),
    "spirit_tonic": ("Tônico espiritual", "Spirit Tonic", "bottle", 0x496e60, 0x9ff0b3),
    "shuriken": ("Shuriken", "Shuriken", "star", 0x5a637f, 0xe4edf6),
    "tech_book": ("Manual de projetos hextec", "Hextech Design Manual", "book", 0x25617e, 0x5aebfa),
    "chem_book": ("Receituário químico", "Chemical Recipes", "book", 0x526342, 0xb7ec72),
    "piltover_pass": ("Acesso a Piltover", "Piltover Pass", "scroll", 0x937954, 0x4af2ca),
    "oil": ("Óleo de manutenção", "Maintenance Oil", "bottle", 0x342f33, 0xffac67),
    "robot_part": ("Membro do Robô", "Robot Limb", "part", 0x566f79, 0xe7a251),
    "hex_gem": ("Gema hextec", "Hextech Gem", "gem", 0x255d83, 0xa9fcff),
    "cooling_orb": ("Esfera glacial", "Glacial Orb", "orb", 0x4c82b2, 0xc5f7ff),
    "ice_wall": ("Núcleo de muralha glacial", "Glacial Wall Core", "orb", 0x4c979f, 0x9ffdfa),
    "repair_kit": ("Kit de reparo yordle", "Yordle Repair Kit", "satchel", 0x807b4d, 0xfcde75),
    "torch_glove": ("Luva luminosa", "Torch Glove", "glove", 0x987057, 0xffbd64),
    "frost_sword": ("Espada de neve", "Snow Sword", "blade", 0x5699ce, 0xe1ffff),
    "frost_axe": ("Machado de neve", "Snow Axe", "axe", 0x629cc4, 0xe6fcff),
    "frost_spear": ("Lança de neve", "Snow Spear", "spear", 0x588ab5, 0xc6f0ff),
    "soul_fang": ("Presa da Tecelã", "Weaver's Fang", "blade", 0x9a4268, 0xeca4bf),
    "soul_branch": ("Galho do Carcereiro", "Warden's Branch", "axe", 0x577055, 0xbeea9e),
    "ruin_blade": ("Lâmina da Ruína", "Blade of Ruin", "blade", 0x357d6d, 0xaafad9),
    "night_claw": ("Garra do Pesadelo", "Nightmare Claw", "spear", 0x584585, 0xde9dea),
    "night_goggles": ("Óculos noturnos", "Night Goggles", "helmet", 0x355964, 0x94ec87),
    "dive_helmet": ("Capacete de mergulho", "Diving Helmet", "helmet", 0x8a643e, 0x81e8f8),
    "gravity_legs": ("Calças antigravidade", "Antigravity Leggings", "legs", 0x43748c, 0xd7aaff),
    "reflect_chest": ("Peitoral refletor", "Reflector Chestplate", "chest", 0x4a7c91, 0xb3ecff),
    "missile_chest": ("Peitoral lançador", "Missile Chestplate", "chest", 0x66718b, 0xff875e),
    "quench_boots": ("Botas de têmpera", "Quenching Boots", "boots", 0x624a63, 0xf8ad7d),
    "retract_helmet": ("Elmo retrátil", "Retractable Helmet", "helmet", 0x6c516b, 0xf6cb88),
    "retract_chest": ("Peitoral retrátil", "Retractable Chestplate", "chest", 0x6c516b, 0xf6cb88),
    "retract_legs": ("Calças retráteis", "Retractable Leggings", "legs", 0x6c516b, 0xf6cb88),
    "retract_boots": ("Botas retráteis", "Retractable Boots", "boots", 0x6c516b, 0xf6cb88),
}

BLOCKS = {
    "darkin_altar": ("Altar Darkin", "Darkin Altar", 0x391f2d, 0xcc3b58),
    "spirit_source": ("Fonte espiritual", "Spirit Spring", 0x315b4d, 0x9bfbc5),
    "spirit_wood": ("Madeira espiritual", "Spiritwood", 0x594158, 0xb487a5),
    "void_ore": ("Minério do Vazio", "Void Ore", 0x292634, 0xa35ad7),
    "hex_cache": ("Baú hextec", "Hextech Cache", 0x3d566e, 0x93e5ff),
    "hex_gate_a": ("Portal hextec A", "Hextech Gate A", 0x2b536d, 0x78ecff),
    "hex_gate_b": ("Portal hextec B", "Hextech Gate B", 0x60496e, 0xefafee),
    "turret_kit": ("Kit de torreta", "Turret Kit", 0x656975, 0xdd8960),
    "chemical_stand": ("Bancada química", "Chemical Stand", 0x3f5142, 0xb9f27d),
    "chemical_green": ("Piso de gás verde", "Green Gas Tile", 0x344b35, 0x87c84f),
    "chemical_violet": ("Piso de gás violeta", "Violet Gas Tile", 0x4e3451, 0xbe79e5),
    "chemical_amber": ("Piso de gás âmbar", "Amber Gas Tile", 0x634433, 0xeeb45f),
    "noxian_banner": ("Bandeira noxiana", "Noxian Banner", 0x832d40, 0xe2a961),
    "fertile_soil": ("Terra fértil", "Fertile Soil", 0x5f432e, 0xa99555),
    "dummy_kit": ("Kit do boneco de treino", "Training Dummy Kit", 0x796140, 0xe9bf75),
    "fallen_limb": ("Membro caído", "Fallen Limb", 0x53676f, 0xd58d61),
    "robot_light": ("Luz do Robô", "Robot Light", 0xffffff, 0xffffff),
}

MOBS = {
    "darkin_hunter": ("Caçador de Darkin", "Darkin Hunter", 0x725554, 0xf7d691),
    "cultist": ("Cultista corrompido", "Corrupted Cultist", 0x392126, 0xde3558),
    "pirate": ("Pirata do porto", "Harbor Pirate", 0x483024, 0xf0ab45),
    "raider": ("Saqueador do cais", "Dock Raider", 0x4d3630, 0xf0763a),
    "gold_merchant": ("Mercante do ouro", "Gold Merchant", 0x653758, 0xffd97e),
    "soul_eater": ("Devorador de almas", "Soul Eater", 0x1d3b44, 0x64ffe4),
    "enderfish": ("Enderfish", "Enderfish", 0x301547, 0xd257f3),
    "jax": ("Guardião Jax", "Guardian Jax", 0x3e234a, 0xf5b85e),
    "spirit_guardian": ("Guardião espiritual", "Spirit Guardian", 0x41514a, 0x9ef2b6),
    "hex_golem": ("Golem hextec", "Hextech Golem", 0x374357, 0x3ce2fa),
    "item_spider": ("Aranha coletora", "Collector Spider", 0x33435b, 0x5ae6e4),
    "blast_bot": ("Robô de escavação", "Excavation Bot", 0x4a4c47, 0xe88a60),
    "hex_hound": ("Cão de ensaio", "Test Hound", 0x38404c, 0x4bc3f5),
    "transporter": ("Transportador", "Transporter", 0x2c4a3b, 0xa5f470),
    "infected": ("Zumbi infectado", "Infected Zombie", 0x3e4d2c, 0xc4f85a),
    "mechanic": ("Mecânico", "Mechanic", 0x4b4234, 0xecc05e),
    "hacker": ("Hacker", "Hacker", 0x283e49, 0x77efdf),
    "drone": ("Drone de oficina", "Workshop Drone", 0x435670, 0x7af4eb),
    "sentinel": ("Sentinela demaciano", "Demacian Sentinel", 0x83898a, 0xf7cf81),
    "poro": ("Poro", "Poro", 0xe4dfe9, 0xfd9db9),
    "frost_beast": ("Fera glacial", "Glacial Beast", 0x546e90, 0xb1f0ff),
    "squirrel": ("Esquilo", "Squirrel", 0x986144, 0xfde2aa),
    "foot": ("Pé gigante", "Giant Foot", 0x795a4b, 0xcb9d80),
    "dummy": ("Boneco de treino", "Training Dummy", 0x9d743d, 0xe9d094),
    "heal_tower": ("Torre de cura", "Healing Tower", 0x5d4f87, 0xffc8e5),
    "limb": ("Membro caído", "Fallen Limb", 0x465966, 0xc26745),
}


def shade(rgba, offset):
    return tuple(min(255, max(0, p + offset)) for p in rgba[:3]) + (255,)


def item_art(kind, base, accent):
    darkest, edge = shade(base, -45), shade(base, -23)
    light = shade(accent, 30)
    pic = Sprite(16, 16)
    palette = dict(O=darkest, B=base, A=accent, L=light, E=edge)
    if kind in {"gem", "orb", "star", "petal"}:
        for y in range(1, 15):
            for x in range(1, 15):
                dx, dy = x - 7.5, y - 7.5
                distance = (dx/5.3)**2 + (dy/5.7)**2 if kind == "orb" else abs(dx)/4.7 + abs(dy)/6.8
                if kind == "star":
                    distance = min(abs(dx)/6.7 + abs(dy)/1.85, abs(dx)/1.85 + abs(dy)/6.7)
                if kind == "petal":
                    distance = min(((dx+2)/4)**2 + ((dy-1)/5)**2, ((dx-1)/4)**2 + ((dy+2)/5)**2)
                if distance < 1.22:
                    pic.point(x, y, darkest if distance > .92 else base if dx + dy > 2.2 else accent if dx - dy < 2 else edge)
        pic.line(6, 4, 4, 7, light)
        pic.point(5, 8, accent)
        if kind == "star":
            pic.rect(7, 7, 8, 8, (0, 0, 0, 0))
    elif kind in {"blade", "axe", "spear"}:
        pic.line(2, 13, 13, 2, darkest, 1)
        pic.line(3, 12, 13, 2, base)
        pic.line(6, 9, 13, 2, accent)
        pic.line(7, 7, 12, 2, light)
        pic.line(4, 8, 8, 12, edge, 1)
        pic.line(4, 8, 8, 12, accent)
        pic.point(2, 13, light)
        if kind == "axe":
            pic.line(7, 4, 11, 2, darkest, 2)
            pic.line(7, 4, 11, 2, base, 1)
            pic.line(6, 4, 9, 2, accent)
        if kind == "spear":
            pic.line(10, 3, 13, 2, accent)
            pic.line(12, 5, 13, 2, accent)
    else:
        art = {
            "bottle": ["......OOO.......", ".....OAAAO......", "......OBO.......", "......OBO.......", ".....OALBO......", "....OABBBBO.....", "...OBALBBBBO....", "...OBBBBBBBO....", "...OAAABAABO....", "...OAAAABABO....", "...OBAAAAABO....", "....OOOOOOO....."],
            "scroll": ["...OOOOOOOOO....", "..OALLLLLLLAO...", "..OLLLLLLLLAO...", "..OLBBLBBALAO...", "..OLLLBLLALAO...", "..OLBLLLLAAAO...", "..OLLLLLAAAOO...", "..OAAAAAAAOO....", "...OOOOOOOO....."],
            "book": ["...OOOOOOOOO....", "..OEBBBBBBLAO...", "..OEBBAABBLAO...", "..OEBALABBLBO...", "..OEBBABBBLBO...", "..OEBBBBBBLBO...", "..OEEEEEEEAAO...", "..OLLAAAAAAO....", "...OOOOOOOO....."],
            "satchel": [".....OOOOOO.....", "....OABBBBAO....", "...OEBBBBBBEO...", "...OBAAAAAABO...", "...OBBLBEBBBO...", "..OEBBLABBBBEO..", "..OEBBBAABBBEO..", "..OEBBBBBBBBEO..", "...OOOOOOOOOO..."],
            "umbrella": [".......O........", "....OOOBOOO.....", "...OAAABAABO....", "..OBBBBBBBBBO...", ".OBAABABAAABBO..", ".OOOOOOOOOOOOO..", ".......EO.......", ".......EO.......", ".......EO.......", ".....O.EO.......", ".....OAAO.......", "......OO........"],
            "helmet": ["....OOOOOOOO....", "...OBBBAABBBO...", "..OBABBBBBABBO..", "..OABLAAALBAAO..", "..OABOAOAOBAAO..", "..OBEBBABBEBBO..", "...OEOOOOEOO....", "....OO..OO......"],
            "chest": ["..OOOO..OOOO....", ".OBBBBOOBBBBO...", ".OABBBBBBBBAO...", ".OOEBALAABEOO...", "...OBALABBO.....", "...OBBAABBO.....", "...OBBBBBBO.....", "...OAAAAAAO.....", "...OOOOOOOO....."],
            "legs": ["...OOOOOOOOO....", "...OBBBBAABO....", "...OAAAABAAO....", "...OBBOOBBBO....", "...OBBO.OBBO....", "...OBBO.OBAO....", "...OAAO.OBBO....", "...OOOO.OOOO...."],
            "boots": ["..OOOO.OOOO.....", "..OBBO.OBBO.....", "..OBBO.OBAO.....", "..OBBO.OBAO.....", ".OBBBOOBBBOO....", ".OAAABOAAABO....", ".OOOOOOOOOOO...."],
            "part": [".....OOOOO......", "....OBABBO......", "...OBAAABO......", "...OBBOOOO......", "...OABOOO.......", "...OBAABOO......", "....OBBBAOO.....", ".....OOOOOO....."],
            "glove": ["..OO.OO.OO......", "..OBOOBOOBO.....", "..OBBBBABBO.....", "..OBBLAABBO.....", "..OBAABBBBO.....", "...OBBBBBO......", "....OABBO.......", "....OOOOO......."],
        }[kind]
        pic.shape([""] * ((16 - len(art)) // 2) + art, palette)
    return pic


def block_art(name, base, accent):
    pic = Sprite(16, 16)
    rng = random.Random(name)
    for y in range(16):
        for x in range(16):
            pic.point(x, y, shade(base, rng.randint(-13, 13)))
    if name in {"void_ore", "fertile_soil"}:
        for x, y in [(2, 4), (10, 2), (11, 10), (5, 12), (3, 8)]:
            pic.line(x - 1, y + 2, x + 2, y - 1, shade(accent, -30), 1)
            pic.line(x - 1, y + 1, x + 1, y - 1, accent)
            pic.point(x, y - 1, shade(accent, 45))
    elif name == "spirit_wood":
        for x in (1, 5, 8, 12):
            pic.line(x, 0, x - 2, 7, shade(base, -22))
            pic.line(x - 2, 7, x + 1, 15, accent)
    else:
        for side in [0, 15]:
            pic.line(0, side, 15, side, shade(base, -34))
            pic.line(side, 0, side, 15, shade(base, -34))
        for x in (2, 13):
            for y in (2, 13):
                pic.point(x, y, accent)
        for x0, y0, x1, y1 in [(7, 3, 12, 7), (12, 7, 8, 12), (8, 12, 3, 8), (3, 8, 7, 3)]:
            pic.line(x0, y0, x1, y1, accent)
        pic.rect(6, 6, 9, 9, shade(base, -35))
        pic.line(6, 9, 9, 6, shade(accent, 45))
        if name.startswith("chemical_"):
            for x in range(2, 16, 4):
                pic.point(x, 12, accent)
                pic.point(x + 1, 4, accent)
    return pic


def entity_art(name, base, accent):
    pic = Sprite(96, 80)
    rng = random.Random(name)
    for y in range(80):
        for x in range(96):
            joints = y in (24, 43, 56) or x in (2, 26, 58)
            pic.point(x, y, shade(base, rng.randint(-14, 14) + (-22 if joints else 0)))
    pic.line(2, 17, 25, 17, shade(base, -32), 1)
    pic.line(2, 18, 25, 18, accent)
    pic.line(13, 8, 18, 16, shade(accent, -20))
    for x in (7, 16, 25, 34):
        pic.point(x, 32, accent)
        pic.point(x + 1, 33, shade(accent, 30))
    for dims in (4, 6, 8, 10, 11, 12):
        x, y = 32 + dims, dims + dims // 2
        pic.point(x + 1, y, accent)
        pic.point(x + dims - 2, y, accent)
        pic.point(x + 1, y - 1, shade(accent, 45))
        pic.point(x + dims - 2, y - 1, shade(accent, 45))
    for x in range(2, 35, 3):
        pic.point(x, 53, accent)
    return pic


def art_and_names():
    pt = {"itemGroup.runeorigins.origins": "Origens Rúnicas", "key.categories.runeorigins": "Origens Rúnicas", "key.runeorigins.menu": "Abrir origens"}
    en = {"itemGroup.runeorigins.origins": "Rune Origins", "key.categories.runeorigins": "Rune Origins", "key.runeorigins.menu": "Open origins"}
    for index in range(1, 5):
        pt[f"key.runeorigins.ability{index}"] = f"Habilidade {index}"
        en[f"key.runeorigins.ability{index}"] = f"Ability {index}"
    for name, (title, english, kind, base, accent) in ITEMS.items():
        item_art(kind, color(base), color(accent)).save(ASSETS / f"textures/item/{name}.png")
        write_json(ASSETS / f"models/item/{name}.json", {"parent": "minecraft:item/handheld" if kind in {"blade", "axe", "spear"} else "minecraft:item/generated", "textures": {"layer0": f"{NS}item/{name}"}})
        pt[f"item.runeorigins.{name}"], en[f"item.runeorigins.{name}"] = title, english
    for name, (title, english, base, accent) in BLOCKS.items():
        texture = f"{NS}block/{name}"
        if name == "robot_light":
            model = {"textures": {"particle": "minecraft:block/glass"}, "elements": []}
        else:
            block_art(name, color(base), color(accent)).save(ASSETS / f"textures/block/{name}.png")
            model = {"parent": "minecraft:block/cube_all", "textures": {"all": texture}}
            if name in {"fertile_soil", "noxian_banner", "chemical_stand"}:
                boxes = {
                    "fertile_soil": [([0, 0, 0], [16, 15, 16])],
                    "noxian_banner": [([1, 0, 6], [15, 2, 10]), ([7, 2, 7], [9, 16, 9]), ([2, 3, 7.5], [14, 14, 8.5])],
                    "chemical_stand": [([1, 0, 1], [15, 3, 15]), ([7, 3, 7], [9, 15, 9]), ([3, 8, 3], [13, 11, 13])],
                }[name]
                model = {"textures": {"particle": texture, "pattern": texture}, "elements": [{"from": start, "to": end,
                    "faces": {face: {"texture": "#pattern"} for face in ("north", "south", "east", "west", "up", "down")}} for start, end in boxes]}
        write_json(ASSETS / f"models/block/{name}.json", model)
        write_json(ASSETS / f"blockstates/{name}.json", {"variants": {"": {"model": f"{NS}block/{name}"}}})
        if name != "robot_light":
            write_json(ASSETS / f"models/item/{name}.json", {"parent": f"{NS}block/{name}"})
        pt[f"block.runeorigins.{name}"], en[f"block.runeorigins.{name}"] = title, english
    for name, (title, english, base, accent) in MOBS.items():
        entity_art(name, color(base), color(accent)).save(ASSETS / f"textures/entity/{name}.png")
        pt[f"entity.runeorigins.{name}"], en[f"entity.runeorigins.{name}"] = title, english
        if name not in {"heal_tower", "dummy", "limb"}:
            egg = name + "_spawn_egg"
            write_json(ASSETS / f"models/item/{egg}.json", {"parent": "minecraft:item/template_spawn_egg"})
            pt[f"item.runeorigins.{egg}"], en[f"item.runeorigins.{egg}"] = "Ovo de " + title, english + " Spawn Egg"
    for name, base, accent in [("hextech", 0x315575, 0x62e0ee), ("retractable", 0x624962, 0xedaa63)]:
        for layer in (1, 2):
            armor = Sprite(64, 32)
            plate, bolt = color(base), color(accent)
            for x, y, w, h in [(0, 0, 32, 16), (16, 16, 24, 16), (40, 16, 16, 16), (0, 16, 16, 16)]:
                armor.rect(x, y, x+w-1, y+h-1, plate)
                for yy in range(y, y+h, 4):
                    armor.line(x, yy, x+w-1, yy, shade(plate, -24))
                for xx in range(x+2, x+w, 6):
                    armor.point(xx, y+h//2, bolt)
                    armor.point(xx, y+h//2-1, shade(bolt, 30))
            armor.save(ASSETS / f"textures/models/armor/{name}_layer_{layer}.png")
    for key, portuguese, english in [("levitation", "Levitação", "Levitation"), ("haste", "Pressa", "Haste"), ("absorption", "Absorção", "Absorption")]:
        for form, pt_label, en_label in [("potion", "Poção de", "Potion of"), ("splash_potion", "Poção arremessável de", "Splash Potion of"), ("lingering_potion", "Poção prolongada de", "Lingering Potion of"), ("tipped_arrow", "Flecha de", "Arrow of")]:
            pt[f"item.minecraft.{form}.effect.{key}"] = f"{pt_label} {portuguese}"
            en[f"item.minecraft.{form}.effect.{key}"] = f"{en_label} {english}"
    write_json(ASSETS / "lang/pt_br.json", pt)
    write_json(ASSETS / "lang/en_us.json", en)


def loc(name):
    return name if ":" in name else "minecraft:" + name


def ingredient(name):
    return {"tag": loc(name[1:])} if name.startswith("#") else {"item": loc(name)}


def shaped(key, result, count, pattern, inputs):
    write_json(DATA / f"recipe/{key}.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": pattern,
        "key": {symbol: ingredient(item) for symbol, item in inputs.items()}, "result": {"id": loc(result), "count": count}})


def shapeless(key, result, count, *inputs):
    write_json(DATA / f"recipe/{key}.json", {"type": "minecraft:crafting_shapeless", "category": "misc",
        "ingredients": [ingredient(item) for item in inputs], "result": {"id": loc(result), "count": count}})


def recipes():
    shapeless("pirate/tnt", "tnt", 2, "sand", "sand", "gunpowder", "gunpowder", "gunpowder")
    shapeless("pirate/rum", NS + "pirate_rum", 2, "sugar_cane", "sugar", "glass_bottle", "glass_bottle", "wheat")
    shaped("pirate/satchel", NS + "satchel", 1, ["SLS", "L L", "LLL"], {"S": "string", "L": "leather"})
    shapeless("undead/soul_sand", "soul_sand", 3, "sand", "sand", "sand", "gunpowder")
    for food in ["cooked_beef", "cooked_porkchop", "cooked_chicken", "cooked_mutton", "cooked_rabbit", "cooked_cod", "cooked_salmon"]:
        write_json(DATA / f"recipe/undead/{food}.json", {"type": "minecraft:smelting", "category": "food", "ingredient": ingredient(food),
            "result": {"id": "minecraft:rotten_flesh"}, "experience": 0.05, "cookingtime": 100})
    shapeless("void/eye", "ender_eye", 1, "ender_pearl", "amethyst_shard", "charcoal")
    shaped("umbrella", NS + "umbrella", 1, ["WWW", " S ", " S "], {"W": "#wool", "S": "stick"})
    shapeless("ninja/spirit_tonic", NS + "spirit_tonic", 2, NS + "spirit_petal", "honey_bottle", "glass_bottle")
    shaped("ninja/shuriken", NS + "shuriken", 6, [" I ", "INI", " I "], {"I": "iron_nugget", "N": "flint"})
    shapeless("hex/redstone", "redstone", 3, "copper_ingot", "charcoal", "glow_ink_sac")
    shapeless("hex/gem", NS + "hex_gem", 1, "amethyst_shard", "diamond", "redstone")
    shaped("hex/gate_a", NS + "hex_gate_a", 1, ["CRC", "RGR", "CRC"], {"C": "copper_ingot", "R": "redstone", "G": NS + "hex_gem"})
    shaped("hex/gate_b", NS + "hex_gate_b", 1, ["CRC", "RGR", "CRC"], {"C": "iron_ingot", "R": "redstone", "G": NS + "hex_gem"})
    shapeless("hex/turret", NS + "turret_kit", 1, "dispenser", "observer", "observer", "redstone")
    shaped("hex/cache", NS + "hex_cache", 1, ["CGC", "RBR", "CGC"], {"C": "copper_ingot", "G": "gold_ingot", "R": "redstone", "B": "chest"})
    for result, material, component in [
        ("night_goggles", "glass_pane", "golden_carrot"), ("dive_helmet", "copper_ingot", "heart_of_the_sea"),
        ("gravity_legs", "iron_ingot", "phantom_membrane"), ("reflect_chest", "iron_ingot", "amethyst_block"),
        ("missile_chest", "iron_ingot", "fire_charge"), ("torch_glove", "leather", "torch"), ("quench_boots", "copper_ingot", "magma_cream"),
        ("retract_helmet", "iron_ingot", "chainmail_helmet"), ("retract_chest", "iron_ingot", "chainmail_chestplate"),
        ("retract_legs", "iron_ingot", "chainmail_leggings"), ("retract_boots", "iron_ingot", "chainmail_boots"),
    ]:
        shaped("hex/gear_" + result, NS + result, 1, ["MRM", "GCG", "MRM"], {"M": material, "R": "redstone", "G": NS + "hex_gem", "C": component})
    shapeless("zaun/blaze_powder", "blaze_powder", 2, "magma_cream", "charcoal", "glowstone_dust")
    shaped("zaun/brewing_stand", "brewing_stand", 1, [" C ", "SSS"], {"C": "copper_ingot", "S": "cobblestone"})
    shapeless("zaun/chem_book", NS + "chem_book", 1, "book", "glass_bottle", "fermented_spider_eye")
    shaped("zaun/chemical_stand", NS + "chemical_stand", 1, ["GPG", " B ", "CRC"], {"G": "glass", "P": "blaze_powder", "B": "brewing_stand", "C": "copper_ingot", "R": "redstone"})
    shapeless("robot/oil", NS + "oil", 1, "glass_bottle", "slime_ball", "coal", "copper_ingot")
    shaped("robot/part", NS + "robot_part", 1, ["III", "CRC", " I "], {"I": "iron_ingot", "C": "copper_ingot", "R": "redstone"})
    shaped("noxus/banner", NS + "noxian_banner", 1, ["GGG", "WRW", " S "], {"G": "gold_nugget", "W": "red_wool", "R": "red_dye", "S": "stick"})
    shaped("ice/sword", NS + "frost_sword", 1, [" S ", " S ", " I "], {"S": "snow_block", "I": "stick"})
    shaped("ice/axe", NS + "frost_axe", 1, ["SS", "SI", " I"], {"S": "snow_block", "I": "stick"})
    shaped("ice/spear", NS + "frost_spear", 1, ["  S", " I ", "I  "], {"S": "packed_ice", "I": "stick"})
    shapeless("ice/wall", NS + "ice_wall", 2, "packed_ice", "snowball", "snowball", "quartz")
    shaped("ice/orb", NS + "cooling_orb", 1, [" I ", "AGA", " I "], {"I": "ice", "G": "glass", "A": "amethyst_shard"})
    shaped("yordle/dummy", NS + "dummy_kit", 1, [" H ", "SHS", " S "], {"H": "hay_block", "S": "stick"})
    shapeless("yordle/fertile", NS + "fertile_soil", 4, "dirt", "dirt", "dirt", "dirt", "bone_meal", "rotten_flesh")
    shapeless("yordle/repair", NS + "repair_kit", 1, "copper_ingot", "iron_nugget", "paper", "string")


def entry(name, weight=1, low=1, high=1):
    value = {"type": "minecraft:item", "name": loc(name), "weight": weight}
    if low != 1 or high != 1:
        value["functions"] = [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": low, "max": high}}]
    return value


def loot(kind, name, entries, min_rolls=1, max_rolls=1):
    write_json(DATA / f"loot_table/{kind}/{name}.json", {"type": "minecraft:" + {"blocks": "block", "entities": "entity", "chests": "chest"}[kind],
        "pools": [{"rolls": {"type": "minecraft:uniform", "min": min_rolls, "max": max_rolls}, "entries": entries}]})


def loot_tables():
    for name in BLOCKS:
        if name in {"spirit_source", "robot_light", "hex_cache", "fallen_limb"}:
            continue
        item = "void_crystal" if name == "void_ore" else name
        drop = entry(NS + item)
        conditions = [{"condition": "minecraft:survives_explosion"}]
        write_json(DATA / f"loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [drop], "conditions": conditions}]})
    for name, drops in {
        "darkin_hunter": [entry("iron_ingot", 9, 1, 3), entry("golden_apple")], "cultist": [entry("redstone", 8, 1, 3), entry("nether_wart")],
        "pirate": [entry("gold_nugget", 5, 1, 6), entry(NS + "pirate_trinket", 4), entry(NS + "pirate_rum", 2)],
        "raider": [entry(NS + "pirate_trinket", 4, 1, 2), entry("gold_ingot")], "soul_eater": [entry("soul_sand", 7, 1, 5), entry("echo_shard", 2)],
        "enderfish": [entry("chorus_fruit", 8), entry("ender_pearl", 2)], "jax": [entry(NS + "void_crystal", 7, 2, 5), entry("diamond", 4, 2, 3)],
        "spirit_guardian": [entry(NS + "spirit_petal", 9, 2, 5), entry(NS + "spirit_tonic", 5), entry("honey_bottle", 6, 1, 2)],
        "hex_golem": [entry("iron_ingot", 10, 4, 8), entry(NS + "hex_gem")], "hex_hound": [entry("copper_ingot", 4, 1, 5), entry("redstone", 5, 1, 4)],
        "infected": [entry("rotten_flesh", 9, 1, 3), entry("fermented_spider_eye", 2)], "hacker": [entry("redstone", 8, 2, 6), entry(NS + "oil", 2)],
        "sentinel": [entry("iron_chestplate", 5), entry("diamond_axe", 2), entry("iron_helmet", 4), entry("diamond_pickaxe")],
        "frost_beast": [entry("packed_ice", 6, 1, 4), entry("snowball", 5, 2, 6)], "foot": [entry("leather", 10, 2, 6), entry("rabbit_foot", 3)],
    }.items():
        loot("entities", name, drops, 1, 2)
    relics = [entry(NS + key, 4) for key in ("soul_fang", "soul_branch", "ruin_blade", "night_claw")]
    pools = {
        "altar": [entry("gold_ingot", 6, 1, 4), entry("redstone", 7, 3, 9), entry("golden_apple", 2), entry("obsidian", 4, 1, 3)],
        "port": [entry("gold_ingot", 9, 1, 7), entry(NS + "pirate_trinket", 12, 2, 7), entry("diamond", 2, 1, 3), entry(NS + "pirate_rum", 8, 1, 4), entry("tnt", 6, 1, 3), entry(NS + "satchel", 3), entry("emerald", 5, 1, 5)],
        "mausoleum": relics + [entry("rotten_flesh", 13, 2, 8), entry("bone", 10, 3, 9), entry(NS + "umbrella", 4), entry("soul_sand", 6, 2, 5)],
        "rift": [entry(NS + "void_crystal", 10, 1, 4), entry("ender_pearl", 8, 1, 4), entry("diamond", 3, 1, 2), entry("obsidian", 8, 1, 5)],
        "tree": [entry(NS + "spirit_petal", 13, 1, 5), entry("honey_bottle", 12, 1, 3), entry(NS + "shuriken", 8, 2, 12), entry(NS + "spirit_tonic", 3)],
        "factory": [entry("blaze_powder", 9, 1, 4), entry("ghast_tear", 3), entry("nether_wart", 8, 2, 6), entry(NS + "chem_book", 4), entry(NS + "piltover_pass", 4), entry("glass_bottle", 9, 2, 8), entry("fermented_spider_eye", 6, 1, 3)],
        "workshop": [entry("iron_ingot", 12, 3, 11), entry("copper_ingot", 10, 4, 12), entry(NS + "oil", 9, 1, 4), entry(NS + "robot_part", 7, 1, 3), entry(NS + "hex_gem", 4), entry(NS + "tech_book", 5), entry("redstone", 11, 3, 12), entry(NS + "umbrella", 4)],
        "arena": [entry("iron_axe", 5), entry("golden_apple", 3), entry("gold_ingot", 8, 2, 6), entry(NS + "noxian_banner", 4), entry("cooked_beef", 8, 2, 6)],
        "mushroom": [entry(NS + "repair_kit", 6, 1, 3), entry(NS + "fertile_soil", 5, 1, 4), entry("bread", 8, 2, 6), entry("sweet_berries", 8, 2, 8), entry("mushroom_stew", 5)],
        "igloo": [entry(NS + "cooling_orb", 4), entry(NS + "ice_wall", 8, 1, 4), entry("cookie", 10, 2, 9), entry("packed_ice", 10, 2, 6)],
    }
    for name, entries in pools.items():
        if name == "factory":
            for potion in ["fire_resistance", "strong_healing", "strong_swiftness", "long_poison"]:
                bottle = entry("potion", 8)
                bottle["functions"] = [{"function": "minecraft:set_potion", "id": "minecraft:" + potion}]
                entries.append(bottle)
        loot("chests", name, entries, 4 if name in {"port", "workshop"} else 3, 8)
    write_json(ROOT / "data/minecraft/tags/block/mineable/pickaxe.json", {"replace": False, "values": [NS + name for name in BLOCKS if name not in {"fertile_soil", "spirit_wood", "noxian_banner", "robot_light"}]})
    write_json(ROOT / "data/minecraft/tags/block/needs_iron_tool.json", {"replace": False, "values": [NS + "void_ore"]})
    write_json(ROOT / "data/minecraft/tags/block/mineable/axe.json", {"replace": False, "values": [NS + "spirit_wood", NS + "noxian_banner", NS + "dummy_kit"]})
    write_json(ROOT / "data/minecraft/tags/block/mineable/shovel.json", {"replace": False, "values": [NS + "fertile_soil"]})
    write_json(ROOT / "data/minecraft/tags/block/dirt.json", {"replace": False, "values": [NS + "fertile_soil"]})


if __name__ == "__main__":
    art_and_names()
    recipes()
    loot_tables()
