"""Genera las texturas originales de Parasitafilia (entidades, ítems, bloque).
Uso: python3 tools/gen_textures.py  (desde la raíz del repo)"""
import random, os
from PIL import Image

R = 'src/main/resources/assets/parasitafilia/textures'
rnd = random.Random(1337)

PAL = {
    'flesh': [(70, 14, 30), (112, 28, 46), (146, 44, 60), (178, 74, 82), (200, 110, 110)],
    'chitin': [(28, 20, 30), (48, 32, 48), (66, 44, 64), (88, 62, 84), (120, 92, 110)],
    'bone': [(150, 140, 112), (186, 176, 146), (210, 200, 170), (228, 220, 196), (240, 236, 220)],
    'sac': [(74, 92, 26), (112, 136, 40), (150, 172, 60), (186, 204, 92), (218, 230, 140)],
    'skin': [(84, 80, 70), (110, 104, 92), (132, 124, 108), (152, 144, 124), (170, 160, 140)],
    'fur': [(52, 40, 34), (72, 56, 46), (92, 72, 58), (112, 90, 72), (130, 108, 88)],
}

def noise_pick(pal, x, y, seed):
    r = random.Random(hash((x // 2, y // 2, seed)) & 0xffffffff)
    v = r.random() * 0.6 + rnd.random() * 0.4
    return pal[min(len(pal) - 1, int(v * len(pal)))]

def fill(img, x0, y0, w, h, mat, seed=0):
    px = img.load()
    pal = PAL[mat]
    for y in range(y0, y0 + h):
        for x in range(x0, x0 + w):
            if 0 <= x < img.width and 0 <= y < img.height:
                px[x, y] = noise_pick(pal, x, y, seed) + (255,)
    # venas / pústulas
    if mat in ('flesh', 'skin', 'fur', 'sac') and w * h > 6:
        for _ in range(max(1, w * h // 40)):
            x, y = x0 + rnd.randrange(max(1, w)), y0 + rnd.randrange(max(1, h))
            if mat == 'sac' or rnd.random() < 0.3:
                put(img, x, y, (230, 210, 70))
            else:
                for _ in range(rnd.randint(2, 6)):
                    put(img, x, y, (90, 10, 40))
                    x += rnd.choice((-1, 0, 1)); y += rnd.choice((-1, 0, 1))
                    if not (x0 <= x < x0 + w and y0 <= y < y0 + h): break

def put(img, x, y, c):
    if 0 <= x < img.width and 0 <= y < img.height:
        img.putpixel((x, y), c + (255,))

def cube(img, u, v, w, h, d, mat, front=None, seed=0):
    """Pinta la red UV de un cubo de Minecraft; `front` dibuja detalles en la cara frontal."""
    w, h, d = int(round(w)), int(round(h)), int(round(d))
    fill(img, u + d, v, w * 2, d, mat, seed)          # arriba/abajo
    fill(img, u, v + d, 2 * (w + d), h, mat, seed + 1)  # lados
    if front:
        front(img, u + d, v + d, w, h)

def eyes(n=2, color=(250, 226, 70)):
    def draw(img, x, y, w, h):
        for i in range(n):
            ex = x + (i + 1) * w // (n + 1)
            ey = y + max(0, h // 3)
            put(img, ex, ey, color)
            put(img, ex - 1, ey, (255, 255, 180))
            if h > 3: put(img, ex, ey + 1, (40, 0, 10))
    return draw

def mouth(img, x, y, w, h):
    for i in range(x + 1, x + w - 1):
        put(img, i, y + h - 2, (30, 0, 8))
        if (i - x) % 2 == 0: put(img, i, y + h - 3, (230, 225, 200))

def save(img, path):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)

def entity(name, size, cubes):
    img = Image.new('RGBA', size, (0, 0, 0, 0))
    for i, c in enumerate(cubes):
        cube(img, *c[:6], front=c[6] if len(c) > 6 else None, seed=i)
    save(img, f'{R}/entity/{name}.png')

def head_face(img, x, y, w, h):
    eyes(3)(img, x, y, w, h); mouth(img, x, y, w, h)

entity('rastrero', (64, 32), [
    (0, 0, 4, 3, 3, 'chitin', eyes(4)), (14, 0, 1, 1, 3, 'bone'), (22, 0, 3, 1, 1, 'flesh'),
    (0, 6, 5, 4, 4, 'flesh'), (0, 14, 4, 3, 4, 'flesh'), (0, 21, 3, 2, 3, 'flesh'),
    (28, 6, 1, 2, 1, 'bone'), (32, 0, 4, 1, 1, 'chitin'),
])
entity('asimilado_humano', (64, 64), [
    (0, 0, 8, 6, 8, 'skin', eyes(2, (255, 70, 40))), (0, 14, 8, 2, 8, 'flesh'), (32, 0, 6, 1, 1, 'bone'),
    (32, 14, 4, 4, 4, 'sac'), (16, 24, 8, 12, 4, 'skin'), (40, 24, 5, 5, 5, 'flesh'), (40, 36, 7, 5, 1, 'bone'),
    (0, 50, 2, 2, 6, 'flesh'), (16, 50, 2, 2, 6, 'flesh'), (32, 50, 1, 1, 5, 'flesh'),
    (40, 44, 4, 12, 4, 'skin'), (48, 0, 4, 14, 4, 'flesh'), (56, 18, 1, 4, 1, 'bone'), (0, 24, 4, 12, 4, 'skin'),
])
entity('asimilado_bestia', (64, 64), [
    (0, 0, 8, 7, 16, 'fur'), (48, 0, 1, 4, 1, 'bone'), (0, 44, 6, 5, 6, 'flesh'),
    (0, 23, 6, 6, 6, 'fur', eyes(4, (255, 70, 40))), (24, 23, 5, 2, 6, 'flesh'), (48, 6, 1, 3, 3, 'bone'),
    (24, 35, 2, 2, 7, 'flesh'), (24, 44, 1, 1, 6, 'flesh'), (0, 35, 3, 8, 3, 'fur'), (12, 35, 3, 8, 3, 'flesh'),
])
entity('escupidor', (64, 64), [
    (0, 0, 12, 10, 12, 'sac'), (48, 0, 3, 3, 3, 'sac'), (48, 6, 4, 4, 4, 'sac'),
    (0, 22, 4, 9, 4, 'flesh'), (16, 22, 6, 5, 6, 'chitin', eyes(2)), (16, 33, 5, 1, 3, 'bone'),
    (40, 22, 10, 6, 1, 'flesh'), (0, 40, 2, 6, 2, 'chitin'), (8, 40, 2, 8, 2, 'chitin'),
])
entity('bruto', (128, 64), [
    (0, 0, 14, 14, 9, 'flesh'), (46, 0, 10, 7, 7, 'sac'), (80, 0, 6, 6, 6, 'flesh'), (80, 12, 8, 5, 1, 'bone'),
    (0, 23, 7, 6, 6, 'chitin', head_face), (26, 23, 6, 2, 6, 'flesh'), (26, 31, 5, 1, 1, 'bone'),
    (0, 35, 6, 16, 6, 'flesh'), (24, 35, 7, 6, 7, 'chitin'), (52, 35, 5, 12, 5, 'flesh'),
])

# --- Ítems (16x16) ---
def item(name, draw):
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    draw(img)
    save(img, f'{R}/item/{name}.png')

def blob(img, cx, cy, rx, ry, mat, outline=(40, 6, 18)):
    for y in range(16):
        for x in range(16):
            d = ((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2
            if d <= 1: put(img, x, y, noise_pick(PAL[mat], x, y, 7))
            elif d <= 1.35 and outline: put(img, x, y, outline)

def carne(img):
    blob(img, 7.5, 8.5, 6, 4.5, 'flesh')
    for p in [(5, 7), (9, 9), (7, 10)]: put(img, *p, (230, 210, 70))
    for x in range(3, 12): put(img, x, 8 + (x % 3 == 0), (90, 10, 40))

def glandula(img):
    blob(img, 8, 9, 4.5, 5, 'sac')
    for y in range(2, 5): put(img, 8, y, (112, 28, 46))
    put(img, 6, 8, (240, 255, 170)); put(img, 7, 7, (240, 255, 170))

def quitina(img):
    for i, (x0, y0) in enumerate([(2, 3), (7, 6), (4, 10)]):
        for y in range(y0, y0 + 4):
            for x in range(x0 + (y - y0) // 2, x0 + 7 - (y - y0) // 2):
                put(img, x, y, noise_pick(PAL['chitin'], x, y, i))
        for x in range(x0, x0 + 7): put(img, x, y0, (120, 92, 110))

def nucleo(img):
    blob(img, 8, 8, 5, 5, 'flesh')
    blob(img, 8, 8, 2.5, 2.5, 'sac', outline=None)
    put(img, 8, 8, (255, 250, 200)); put(img, 7, 7, (255, 240, 120))
    for x, y in [(2, 3), (13, 4), (3, 13), (13, 12)]: put(img, x, y, (200, 60, 80))

def vacuna(img):
    for i in range(9):
        x, y = 3 + i, 12 - i
        put(img, x, y, (200, 220, 230)); put(img, x + 1, y, (170, 200, 215)); put(img, x, y - 1, (230, 240, 245))
        if 2 <= i <= 6: put(img, x + 1, y - 1, (110, 230, 150))
    for p in [(12, 3), (13, 2), (14, 1)]: put(img, *p, (180, 180, 190))
    for p in [(2, 11), (4, 13), (3, 12)]: put(img, *p, (90, 90, 100))

item('carne_parasitaria', carne)
item('glandula_acida', glandula)
item('quitina', quitina)
item('nucleo_evolutivo', nucleo)
item('vacuna', vacuna)

EGG = {'rastrero': ('chitin', (230, 210, 70)), 'asimilado_humano': ('skin', (200, 50, 60)),
       'asimilado_bestia': ('fur', (200, 50, 60)), 'escupidor': ('sac', (112, 28, 46)), 'bruto': ('flesh', (60, 40, 55))}
for name, (mat, spot) in EGG.items():
    def egg(img, mat=mat, spot=spot):
        for y in range(16):
            for x in range(16):
                ry = 6.5 if y < 9 else 5.2
                d = ((x - 7.5) / 4.8) ** 2 + ((y - 8.8) / ry) ** 2
                if d <= 1: put(img, x, y, noise_pick(PAL[mat], x, y, 3))
                elif d <= 1.3: put(img, x, y, (25, 8, 14))
        r = random.Random(name)
        for _ in range(5): put(img, r.randint(5, 10), r.randint(5, 12), spot)
    item(name + '_spawn_egg', egg)

# --- Bloque ---
img = Image.new('RGBA', (16, 16))
fill(img, 0, 0, 16, 16, 'flesh', 11)
for _ in range(5):
    x, y = rnd.randrange(16), rnd.randrange(16)
    put(img, x, y, (230, 210, 70)); put(img, (x + 1) % 16, y, (200, 170, 50))
save(img, f'{R}/block/biomasa.png')
print('ok')

# --- Infección sobre mobs vanilla ---
# Capa translúcida que se mapea sobre las UV del modelo original: manchas de carne, venas y pústulas.
ov = Image.new('RGBA', (64, 64), (0, 0, 0, 0))
orng = random.Random(99)
for _ in range(26):
    cx, cy, rad = orng.randrange(64), orng.randrange(64), orng.randint(3, 8)
    for y in range(cy - rad, cy + rad + 1):
        for x in range(cx - rad, cx + rad + 1):
            d = ((x - cx) ** 2 + (y - cy) ** 2) ** 0.5 + orng.random() * 2
            if d < rad:
                c = noise_pick(PAL['flesh'], x % 64, y % 64, 5)
                ov.putpixel((x % 64, y % 64), c + (235 if d < rad - 1.5 else 150,))
for _ in range(40):
    x, y = orng.randrange(64), orng.randrange(64)
    for _ in range(orng.randint(4, 12)):
        ov.putpixel((x % 64, y % 64), (95, 12, 42, 220))
        x += orng.choice((-1, 0, 1)); y += orng.choice((-1, 0, 1))
for _ in range(30):
    x, y = orng.randrange(64), orng.randrange(64)
    ov.putpixel((x, y), (235, 214, 70, 255)); ov.putpixel(((x + 1) % 64, y), (200, 170, 50, 255))
save(ov, f'{R}/entity/infeccion_overlay.png')

gr = Image.new('RGBA', (32, 32), (0, 0, 0, 0))
cube(gr, 0, 0, 6, 4, 5, 'flesh')
cube(gr, 0, 10, 3, 3, 3, 'sac')
cube(gr, 12, 10, 5, 1, 4, 'chitin')
cube(gr, 0, 16, 2, 6, 2, 'flesh')
cube(gr, 8, 16, 1, 5, 1, 'flesh')
save(gr, f'{R}/entity/crecimientos.png')

# Huevos de infectados: manchas sobre el huevo vanilla (capa 1) y huevo base para mobs sin huevo vanilla.
eg = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
for x, y in [(6, 5), (7, 5), (9, 8), (10, 8), (5, 10), (6, 11), (8, 12), (10, 5), (7, 9)]:
    eg.putpixel((x, y), (130, 30, 55, 255))
for x, y in [(6, 6), (9, 9), (6, 10)]:
    eg.putpixel((x, y), (235, 214, 70, 255))
save(eg, f'{R}/item/infeccion_huevo.png')
def base_egg(img):
    for y in range(16):
        for x in range(16):
            ry = 6.5 if y < 9 else 5.2
            d = ((x - 7.5) / 4.8) ** 2 + ((y - 8.8) / ry) ** 2
            if d <= 1: put(img, x, y, noise_pick(PAL['skin'], x, y, 4))
            elif d <= 1.3: put(img, x, y, (25, 8, 14))
item('huevo_infectado_base', base_egg)
print('infección ok')
