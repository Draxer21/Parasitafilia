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
        img.putpixel((x, y), c if len(c) == 4 else c + (255,))

def shade(img, x0, y0, w, h, k, border=0.78):
    """Multiplica el brillo de una región y oscurece su borde (relieve)."""
    px = img.load()
    for y in range(y0, y0 + h):
        for x in range(x0, x0 + w):
            if not (0 <= x < img.width and 0 <= y < img.height): continue
            r, g, b, a = px[x, y]
            if a == 0: continue
            f = k * (border if (x in (x0, x0 + w - 1) or y in (y0, y0 + h - 1)) and w > 2 and h > 2 else 1)
            # degradado vertical suave: más claro arriba
            f *= 1.08 - 0.16 * ((y - y0) / max(1, h - 1))
            px[x, y] = (min(255, int(r * f)), min(255, int(g * f)), min(255, int(b * f)), a)

def cube(img, u, v, w, h, d, mat, front=None, seed=0):
    """Pinta la red UV de un cubo de Minecraft con sombreado por cara; `front` dibuja detalles en la cara frontal."""
    w, h, d = int(round(w)), int(round(h)), int(round(d))
    fill(img, u + d, v, w * 2, d, mat, seed)          # arriba/abajo
    fill(img, u, v + d, 2 * (w + d), h, mat, seed + 1)  # lados
    shade(img, u + d, v, w, d, 1.18)                   # arriba (más luz)
    shade(img, u + d + w, v, w, d, 0.62)               # abajo (sombra)
    shade(img, u, v + d, d, h, 0.86)                   # lado derecho
    shade(img, u + d, v + d, w, h, 1.0)                # frente
    shade(img, u + d + w, v + d, d, h, 0.86)           # lado izquierdo
    shade(img, u + 2 * d + w, v + d, w, h, 0.74)       # espalda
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

# --- Etapa 3: nuevas formas, equipo y bloques ---
entity('nodo', (128, 64), [
    (0, 0, 16, 14, 16, 'flesh'), (64, 0, 8, 8, 8, 'sac', eyes(3, (255, 90, 60))),
    (0, 30, 3, 12, 3, 'flesh'), (12, 30, 2, 8, 2, 'flesh'), (32, 30, 5, 5, 5, 'sac'),
])
entity('alado', (64, 64), [
    (0, 0, 6, 4, 12, 'chitin'), (0, 16, 5, 4, 4, 'chitin', eyes(4)), (18, 16, 4, 1, 2, 'bone'),
    (36, 0, 3, 2, 8, 'flesh'), (36, 10, 1, 1, 5, 'bone'), (0, 30, 14, 1, 10, 'flesh'), (0, 42, 12, 1, 7, 'flesh'), (48, 16, 4, 3, 1, 'bone'),
])
entity('emboscador', (64, 64), [
    (0, 0, 14, 5, 12, 'fur'), (0, 18, 12, 2, 8, 'flesh'), (0, 28, 12, 2, 8, 'flesh'),
    (40, 18, 11, 1, 1, 'bone'), (40, 22, 8, 1, 1, 'sac'), (40, 26, 5, 1, 1, 'chitin'),
])
entity('fusionado', (128, 64), [
    (0, 0, 18, 18, 12, 'flesh'), (60, 0, 8, 8, 8, 'sac'), (0, 30, 8, 7, 8, 'skin', eyes(2, (255, 70, 40))),
    (32, 30, 6, 6, 6, 'fur', eyes(2, (255, 70, 40))), (88, 0, 6, 20, 6, 'skin'), (88, 28, 4, 14, 4, 'flesh'),
    (0, 46, 6, 10, 6, 'skin'), (24, 46, 4, 10, 4, 'flesh'),
])
entity('reina', (128, 128), [
    (0, 0, 20, 14, 26, 'flesh'), (92, 0, 14, 12, 10, 'sac'), (0, 40, 16, 18, 12, 'chitin'),
    (56, 40, 12, 10, 10, 'chitin', eyes(6, (255, 60, 200))), (100, 40, 14, 6, 2, 'bone'), (100, 48, 10, 4, 1, 'bone'),
    (56, 60, 10, 3, 8, 'flesh'), (100, 56, 2, 2, 6, 'bone'), (0, 70, 5, 22, 5, 'chitin'), (24, 70, 7, 3, 9, 'bone'),
    (56, 80, 12, 3, 3, 'chitin'), (56, 88, 3, 14, 2, 'chitin'),
])

def muestra(img):
    for y in range(3, 14):
        for x in range(6, 10):
            put(img, x, y, (200, 225, 235) if x in (6, 9) else (150, 40, 70) if y > 6 else (220, 235, 240))
    for x in range(5, 11): put(img, x, 2, (120, 100, 80))
    put(img, 7, 9, (235, 214, 70)); put(img, 8, 11, (235, 214, 70))

def lanzallamas(img):
    for x in range(2, 13): put(img, x, 8, (80, 80, 90)); put(img, x, 9, (110, 110, 120))
    for y in range(9, 14): put(img, 5, y, (70, 50, 40)); put(img, 6, y, (90, 65, 50))
    for y in range(4, 8):
        for x in range(4, 8): put(img, x, y, (200, 60, 30) if (x + y) % 3 else (230, 120, 40))
    for p, c in [((13, 7), (255, 200, 60)), ((14, 8), (255, 140, 30)), ((13, 9), (255, 200, 60)), ((15, 8), (255, 230, 120))]: put(img, *p, c)

def bomba(img):
    blob(img, 8, 9, 4.5, 4.5, 'chitin')
    for y in range(2, 5): put(img, 8, y, (150, 120, 90))
    put(img, 9, 1, (255, 180, 40)); put(img, 8, 1, (255, 230, 120))
    for p in [(6, 8), (9, 10), (7, 11)]: put(img, *p, (230, 90, 30))

def vacuna_tier(color):
    def draw(img):
        vacuna(img)
        for i in range(2, 7): put(img, 3 + i + 1, 12 - i - 1, color)
    return draw

def espada(img):
    for i in range(10):
        x, y = 4 + i, 11 - i
        put(img, x, y, noise_pick(PAL['chitin'], x, y, 2)); put(img, x + 1, y, (120, 92, 110))
    for p in [(3, 11), (4, 12), (5, 11), (3, 13), (2, 14)]: put(img, *p, (112, 28, 46))

def hacha(img):
    for i in range(10): put(img, 4 + i // 2 + (i % 2), 14 - i, (90, 65, 50))
    for y in range(2, 8):
        for x in range(8, 14 - abs(y - 5)): put(img, x, y, noise_pick(PAL['chitin'], x, y, 3))
    put(img, 12, 5, (120, 92, 110))

def armor_piece(shape):
    def draw(img):
        for y, row in enumerate(shape):
            for x, ch in enumerate(row):
                if ch == '#': put(img, x, y, noise_pick(PAL['chitin'], x, y, 8))
                elif ch == 'o': put(img, x, y, (120, 92, 110))
                elif ch == '*': put(img, x, y, (235, 214, 70))
    return draw

CASCO = ['', '', '', '    oooooooo', '   o########o', '   o##*##*##o', '   o########o', '   o##    ##o', '   oo      oo']
PETO = ['', '  oo      oo', '  o#o    o#o', '  o##oooo##o', '  o########o', '   o##**##o', '   o######o', '   o######o', '   o######o', '   o######o', '   oooooooo']
GREBAS = ['', '', '   oooooooo', '   o######o', '   o##oo##o', '   o##  ##o', '   o##  ##o', '   o##  ##o', '   o##  ##o', '   o##  ##o', '   oooo oooo']
BOTAS = ['', '', '', '', '', '', '', '', '   ooo  ooo', '   o#o  o#o', '   o#o  o#o', '  o##o  o##o', '  oooo  oooo']
item('muestra_parasitaria', muestra)
item('lanzallamas', lanzallamas)
item('bomba_incendiaria', bomba)
item('vacuna_ii', vacuna_tier((90, 160, 255)))
item('vacuna_iii', vacuna_tier((230, 120, 255)))
item('espada_quitina', espada)
item('hacha_quitina', hacha)
item('casco_quitina', armor_piece(CASCO))
item('peto_quitina', armor_piece(PETO))
item('grebas_quitina', armor_piece(GREBAS))
item('botas_quitina', armor_piece(BOTAS))

for name in ('nodo', 'alado', 'emboscador', 'fusionado', 'reina'):
    EGG[name] = {'nodo': ('flesh', (235, 214, 70)), 'alado': ('chitin', (178, 74, 82)), 'emboscador': ('fur', (230, 225, 200)),
                 'fusionado': ('skin', (112, 28, 46)), 'reina': ('chitin', (255, 60, 200))}[name]
    mat, spot = EGG[name]
    def egg2(img, mat=mat, spot=spot, name=name):
        for y in range(16):
            for x in range(16):
                ry = 6.5 if y < 9 else 5.2
                d = ((x - 7.5) / 4.8) ** 2 + ((y - 8.8) / ry) ** 2
                if d <= 1: put(img, x, y, noise_pick(PAL[mat], x, y, 3))
                elif d <= 1.3: put(img, x, y, (25, 8, 14))
        r = random.Random(name)
        for _ in range(5): put(img, r.randint(5, 10), r.randint(5, 12), spot)
    item(name + '_spawn_egg', egg2)

# Armadura puesta (equipment): capas humanoid 64x32
for layer in ('humanoid', 'humanoid_leggings'):
    img = Image.new('RGBA', (64, 32), (0, 0, 0, 0))
    fill(img, 0, 0, 64, 32, 'chitin', 21 if layer == 'humanoid' else 22)
    for y in range(32):
        for x in range(64):
            if (x + y * 3) % 11 == 0: put(img, x, y, (120, 92, 110))
    if layer == 'humanoid':
        for x in (10, 13): put(img, x, 11, (235, 214, 70))
    save(img, f'{R}/entity/equipment/{layer}/quitina.png')

# Bloques
def block(name, mat, seed, deco=None):
    img = Image.new('RGBA', (16, 16))
    fill(img, 0, 0, 16, 16, mat, seed)
    if deco: deco(img)
    save(img, f'{R}/block/{name}.png')

PAL['metal'] = [(90, 94, 100), (118, 122, 128), (140, 144, 150), (164, 168, 172), (190, 192, 196)]
PAL['wood'] = [(96, 66, 40), (118, 84, 52), (138, 100, 62), (156, 116, 74), (172, 132, 86)]
def frame(img, c=(60, 62, 66)):
    for i in range(16): put(img, i, 0, c); put(img, i, 15, c); put(img, 0, i, c); put(img, 15, i, c)
def sensor_face(on):
    def d(img):
        frame(img)
        for y in range(5, 11):
            for x in range(5, 11): put(img, x, y, (200, 32, 58) if on else (70, 20, 30))
        put(img, 7, 7, (255, 200, 200) if on else (110, 40, 50))
    return d
block('sensor_infeccion', 'metal', 31, sensor_face(False))
block('sensor_infeccion_on', 'metal', 31, sensor_face(True))
def purif(img):
    frame(img, (200, 200, 190))
    for y in range(4, 12):
        for x in range(4, 12): put(img, x, y, (140, 230, 200) if (x + y) % 2 else (200, 255, 235))
block('purificador', 'metal', 32, purif)
def lab_top(img):
    frame(img, (80, 56, 34))
    for x, y in [(4, 4), (5, 4), (4, 5), (10, 9), (11, 9), (11, 10)]: put(img, x, y, (150, 40, 70))
    for y in range(3, 8): put(img, 11, y, (200, 225, 235))
    put(img, 6, 11, (235, 214, 70))
block('laboratorio_top', 'wood', 33, lab_top)
def lab_side(img):
    frame(img, (80, 56, 34))
    for x in range(1, 15): put(img, x, 4, (70, 48, 30))
block('laboratorio_side', 'wood', 34, lab_side)
print('etapa 3 ok')

# --- Etapa 4: bloques de la colmena y defensas ---
def tendones(img):
    for x in range(16):
        for y in range(16):
            if (x + y // 3) % 4 == 0: put(img, x, y, (230, 200, 180))
            elif (x + y // 3) % 4 == 1: put(img, x, y, (190, 150, 140))
block('tendones', 'flesh', 41, tendones)
def ojo(img):
    for y in range(16):
        for x in range(16):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if d < 6: put(img, x, y, (235, 214, 70) if d > 2.2 else (20, 0, 6))
            elif d < 7: put(img, x, y, (120, 20, 40))
    put(img, 6, 6, (255, 255, 220))
block('ojo_colmena', 'flesh', 42, ojo)
def saco(img):
    for y in range(16):
        for x in range(16):
            d = ((x - 7.5) / 6.5) ** 2 + ((y - 8) / 6) ** 2
            if d < 1: put(img, x, y, noise_pick(PAL['sac'], x, y, 43))
    for p in [(5, 5), (6, 5), (10, 9)]: put(img, *p, (240, 255, 200))
block('saco_esporas', 'flesh', 44, saco)
def torreta_side(img):
    frame(img)
    for y in range(4, 12): put(img, 7, y, (60, 60, 66)); put(img, 8, y, (60, 60, 66))
    for x in range(5, 11): put(img, x, 12, (200, 80, 30))
block('torreta_side', 'metal', 45, torreta_side)
def torreta_top(img):
    frame(img)
    for y in range(5, 11):
        for x in range(5, 11): put(img, x, y, (30, 30, 34) if (x - 7.5) ** 2 + (y - 7.5) ** 2 < 6 else (90, 90, 96))
    put(img, 7, 7, (255, 140, 30)); put(img, 8, 8, (255, 200, 60))
block('torreta_top', 'metal', 46, torreta_top)
def muro(img):
    frame(img, (50, 52, 56))
    for i in range(0, 16, 5):
        for x in range(16): put(img, x, i, (70, 72, 76))
    for y in range(16):
        if y % 5: put(img, 7 + (y // 5 % 2) * 4 - 2, y, (70, 72, 76))
    for x, y in [(3, 3), (12, 8), (5, 13)]: put(img, x, y, (230, 200, 40))
block('muro_contencion', 'metal', 47, muro)
def trampa(img):
    frame(img, (60, 62, 66))
    for y in range(3, 13):
        for x in range(3, 13): put(img, x, y, (120, 220, 70) if (x * 3 + y) % 5 else (180, 250, 110))
block('trampa_acido', 'metal', 48, trampa)

# Profesión del aldeano cazador (capa sobre el aldeano 64x64)
for kind in ('villager', 'zombie_villager'):
    img = Image.new('RGBA', (64, 64), (0, 0, 0, 0))
    # Sombrero ancho (cabeza: u0 v0, 8x10x8) y mascarilla
    for x in range(0, 32):
        for y in range(0, 2): put(img, x, y + 8, (60, 44, 30))
    for x in range(8, 16):
        put(img, x, 14, (200, 205, 210)); put(img, x, 15, (180, 185, 190)); put(img, x, 16, (200, 205, 210))
    # Peto de cuero con correas (torso: u16 v20) y faldón (u0 v38)
    for y in range(20, 38):
        for x in range(16, 40):
            if (x - 16) % 6 in (0, 1) or y in (25, 30): put(img, x, y, noise_pick(PAL['fur'], x, y, 50))
    for y in range(38, 56):
        for x in range(0, 24):
            if (x + y) % 7 == 0: put(img, x, y, (60, 44, 30))
    put(img, 20, 27, (235, 214, 70)); put(img, 21, 27, (235, 214, 70))
    save(img, f'{R}/entity/{kind}/profession/cazador.png')
print('etapa 4 ok')

# --- Etapa 5: jefes, objetos y portal ---
# Cabeza y segmentos del gusano comparten textura (cubos de 32/28: misma red UV a grandes rasgos)
entity('gusano', (128, 128), [
    (0, 0, 32, 32, 28, 'chitin', head_face), (0, 60, 30, 30, 6, 'flesh'), (40, 60, 20, 20, 1, 'flesh'),
])
entity('leviatan', (128, 128), [
    (0, 0, 20, 18, 24, 'chitin'), (0, 44, 16, 14, 16, 'chitin', eyes(2, (120, 255, 200))), (64, 44, 14, 4, 15, 'flesh'),
    (64, 64, 17, 2, 2, 'sac'), (88, 0, 14, 13, 18, 'chitin'), (0, 76, 8, 8, 16, 'flesh'), (48, 76, 24, 2, 10, 'flesh'),
    (0, 100, 16, 2, 12, 'flesh'), (48, 100, 2, 10, 16, 'bone'),
])
entity('corazon_colmena', (128, 128), [
    (0, 0, 32, 36, 28, 'flesh'), (0, 64, 20, 14, 20, 'flesh'), (80, 64, 6, 16, 6, 'sac'),
    (104, 64, 4, 4, 18, 'flesh'), (104, 90, 3, 3, 14, 'flesh'),
])
EGG.update({'gusano': ('chitin', (230, 200, 120)), 'leviatan': ('chitin', (120, 255, 200)), 'corazon_colmena': ('flesh', (255, 230, 120))})
for name in ('gusano', 'leviatan', 'corazon_colmena'):
    mat, spot = EGG[name]
    def egg3(img, mat=mat, spot=spot, name=name):
        for y in range(16):
            for x in range(16):
                ry = 6.5 if y < 9 else 5.2
                d = ((x - 7.5) / 4.8) ** 2 + ((y - 8.8) / ry) ** 2
                if d <= 1: put(img, x, y, noise_pick(PAL[mat], x, y, 3))
                elif d <= 1.3: put(img, x, y, (25, 8, 14))
        r = random.Random(name)
        for _ in range(6): put(img, r.randint(5, 10), r.randint(5, 12), spot)
    item(name + '_spawn_egg', egg3)

def corazon_reina(img):
    blob(img, 8, 8.5, 5.5, 5.5, 'flesh')
    for p in [(5, 3), (6, 2), (10, 3), (11, 2)]: put(img, *p, (112, 28, 46))
    for p in [(7, 7), (8, 8), (9, 7)]: put(img, *p, (255, 80, 200))
    put(img, 6, 6, (255, 220, 240))
def bestiario(img):
    for y in range(2, 15):
        for x in range(3, 13): put(img, x, y, (90, 30, 40) if x > 3 else (60, 20, 28))
    for y in range(3, 14): put(img, 12, y, (230, 220, 200))
    for p in [(7, 6), (8, 6), (7, 7), (8, 7), (6, 9), (9, 9)]: put(img, *p, (235, 214, 70))
def mapa(img):
    for y in range(2, 14):
        for x in range(2, 14): put(img, x, y, (210, 195, 150))
    for x, y, c in [(5, 5, (200, 40, 50)), (6, 5, (200, 40, 50)), (9, 9, (140, 20, 30)), (10, 9, (140, 20, 30)), (10, 10, (140, 20, 30)), (4, 10, (230, 200, 60))]:
        put(img, x, y, c)
    for i in range(2, 14): put(img, i, 2, (150, 130, 90)); put(img, i, 13, (150, 130, 90))
def organo(img):
    blob(img, 8, 8, 5, 4, 'sac')
    for x in range(3, 13): put(img, x, 8 + (x % 2), (112, 28, 46))
    put(img, 6, 6, (240, 255, 200)); put(img, 10, 7, (255, 80, 200))
item('corazon_reina', corazon_reina)
item('bestiario', bestiario)
item('mapa_infeccion', mapa)
item('organo_simbionte', organo)
def portal(img):
    for y in range(16):
        for x in range(16):
            v = (x * 7 + y * 13) % 9
            put(img, x, y, (60 + v * 12, 4, 30 + v * 6) if (x + y) % 3 else (200, 40, 120))
block('portal_carne', 'flesh', 51, portal)
print('etapa 5 ok')

# --- Capullo de fusión ---
entity('capullo_fusion', (128, 128), [
    (0, 0, 18, 18, 18, 'flesh', eyes(5, (255, 90, 60))), (0, 36, 20, 20, 20, 'sac'), (80, 0, 2, 16, 2, 'flesh'), (88, 0, 3, 3, 8, 'skin'),
])
print('capullo ok')

# ===================== 0.6.0 =====================
entity('excavador', (64, 64), [
    (0, 0, 8, 7, 16, 'chitin'), (48, 0, 1, 4, 1, 'bone'), (0, 44, 6, 5, 6, 'metal'),
    (0, 23, 6, 6, 6, 'chitin', eyes(2, (255, 150, 40))), (24, 23, 5, 2, 6, 'bone'), (48, 6, 1, 3, 3, 'bone'),
    (24, 35, 2, 2, 7, 'bone'), (24, 44, 1, 1, 6, 'bone'), (0, 35, 3, 8, 3, 'chitin'), (12, 35, 3, 8, 3, 'bone'),
])
entity('recolector', (64, 32), [
    (0, 0, 4, 3, 3, 'fur', eyes(2, (120, 255, 160))), (14, 0, 1, 1, 3, 'bone'), (22, 0, 3, 1, 1, 'sac'),
    (0, 6, 5, 4, 4, 'sac'), (0, 14, 4, 3, 4, 'fur'), (0, 21, 3, 2, 3, 'sac'),
    (28, 6, 1, 2, 1, 'bone'), (32, 0, 4, 1, 1, 'fur'),
])
def frasco(full):
    def d(img):
        for y in range(4, 15):
            for x in range(4, 12):
                edge = x in (4, 11) or y == 14
                put(img, x, y, (170, 200, 210) if edge else ((112, 28, 46) if full and y > 8 else (210, 230, 235, 110)))
        for x in range(5, 11): put(img, x, 3, (120, 84, 52)); put(img, x, 2, (140, 100, 62))
        if full:
            for p in [(6, 10), (9, 11), (7, 12)]: put(img, *p, (235, 214, 70))
    return d
item('frasco_captura', frasco(False))
item('frasco_rastrero', frasco(True))
def neutralizador(img):
    for y in range(6, 15):
        for x in range(5, 11): put(img, x, y, (120, 210, 190) if 5 < x < 10 and 6 < y < 14 else (60, 90, 100))
    for y in range(3, 6): put(img, 7, y, (80, 110, 120)); put(img, 8, y, (80, 110, 120))
    put(img, 7, 2, (120, 84, 52)); put(img, 8, 2, (120, 84, 52)); put(img, 7, 9, (230, 255, 250))
item('neutralizador_olor', neutralizador)
def escaner(img):
    for y in range(3, 14):
        for x in range(3, 13): put(img, x, y, (60, 64, 70) if x in (3, 12) or y in (3, 13) else (40, 44, 48))
    for y in range(5, 10):
        for x in range(5, 11): put(img, x, y, (40, 200, 170) if (x + y) % 3 else (120, 255, 220))
    put(img, 6, 11, (230, 60, 60)); put(img, 9, 11, (70, 200, 70))
    for y in range(13, 16): put(img, 7, y, (90, 94, 100)); put(img, 8, y, (90, 94, 100))
item('escaner_campo', escaner)
def diario(img):
    for y in range(2, 15):
        for x in range(3, 13): put(img, x, y, (70, 50, 40) if x > 3 else (50, 34, 28))
    for y in range(3, 14): put(img, 12, y, (230, 220, 200))
    for p in [(6, 5), (7, 6), (8, 7), (7, 8), (9, 9), (8, 10), (6, 11)]: put(img, *p, (150, 20, 30))
item('diario_brote', diario)
for name, mat, spot in (('excavador', 'chitin', (255, 150, 40)), ('recolector', 'sac', (120, 255, 160))):
    def egg4(img, mat=mat, spot=spot, name=name):
        for y in range(16):
            for x in range(16):
                ry = 6.5 if y < 9 else 5.2
                d = ((x - 7.5) / 4.8) ** 2 + ((y - 8.8) / ry) ** 2
                if d <= 1: put(img, x, y, noise_pick(PAL[mat], x, y, 5))
                elif d <= 1.3: put(img, x, y, (25, 8, 14))
        r = random.Random(name)
        for _ in range(6): put(img, r.randint(5, 10), r.randint(5, 12), spot)
    item(name + '_spawn_egg', egg4)
def disp_side(img):
    frame(img)
    for y in range(3, 13):
        for x in range(6, 10): put(img, x, y, (40, 180, 200) if (y % 3) else (20, 90, 110))
def disp_top(on):
    def d(img):
        frame(img)
        for y in range(4, 12):
            for x in range(4, 12):
                r = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
                if r < 3.8: put(img, x, y, (160, 255, 245) if on else (30, 110, 120))
                elif r < 4.4: put(img, x, y, (50, 54, 58))
    return d
block('dispersor_side', 'metal', 61, disp_side)
block('dispersor_top', 'metal', 62, disp_top(False))
block('dispersor_top_on', 'metal', 62, disp_top(True))
img = Image.new('RGBA', (18, 18), (0, 0, 0, 0))
for y in range(18):
    for x in range(18):
        r = ((x - 8.5) ** 2 + (y - 8.5) ** 2) ** 0.5
        if r < 7: put(img, x, y, (120, 210, 190) if r < 5 else (50, 120, 110))
for p in [(6, 7), (9, 6), (11, 9), (7, 11)]: put(img, *p, (230, 255, 250))
save(img, f'{R}/mob_effect/sin_olor.png')
print('0.6.0 texturas ok')

# --- Carroñero (0.6.1): misma geometría que el escupidor, saco hinchado de biomasa ---
entity('carronero', (64, 64), [
    (0, 0, 12, 10, 12, 'flesh'), (48, 0, 3, 3, 3, 'sac'), (48, 6, 4, 4, 4, 'flesh'),
    (0, 22, 4, 9, 4, 'fur'), (16, 22, 6, 5, 6, 'skin', eyes(3, (255, 200, 120))), (16, 33, 5, 1, 3, 'bone'),
    (40, 22, 10, 6, 1, 'sac'), (0, 40, 2, 6, 2, 'fur'), (8, 40, 2, 8, 2, 'fur'),
])
def egg_carr(img):
    for y in range(16):
        for x in range(16):
            ry = 6.5 if y < 9 else 5.2
            d = ((x - 7.5) / 4.8) ** 2 + ((y - 8.8) / ry) ** 2
            if d <= 1: put(img, x, y, noise_pick(PAL['flesh'], x, y, 7))
            elif d <= 1.3: put(img, x, y, (25, 8, 14))
    r = random.Random('carronero')
    for _ in range(6): put(img, r.randint(5, 10), r.randint(5, 12), (255, 200, 120))
item('carronero_spawn_egg', egg_carr)
print('carroñero texturas ok')

# --- Foco subterráneo (0.7.0): núcleo latente con venas brillantes ---
def foco_deco(img):
    r = random.Random('foco')
    for _ in range(5):
        x, y = r.randint(2, 13), r.randint(2, 13)
        for _ in range(7):
            put(img, x, y, (255, 120, 90))
            x = max(0, min(15, x + r.randint(-1, 1))); y = max(0, min(15, y + r.randint(-1, 1)))
    for y in range(6, 10):
        for x in range(6, 10):
            put(img, x, y, (255, 200, 150) if (x + y) % 2 else (230, 80, 60))
block('foco_colmena', 'flesh', 71, foco_deco)
print('foco textura ok')

# --- Visor de colmena (0.7.3): correa de quitina y dos lentes rojas ---
img = Image.new('RGBA', (64, 32), (0, 0, 0, 0))
for x in range(0, 32):
    for y in (11, 12): put(img, x, y, (58, 40, 52) if x % 3 else (90, 64, 80))
for y in range(10, 14):
    for x in range(8, 16): put(img, x, y, (40, 28, 36))
for lx in (9, 13):
    for y in range(10, 13):
        for x in range(lx, lx + 2): put(img, x, y, (240, 50, 60) if y == 10 else (180, 20, 35))
for x in range(8, 16): put(img, x, 9, (90, 64, 80))
save(img, f'{R}/entity/equipment/humanoid/visor.png')
def visor_item(img):
    for x in range(2, 14):
        for y in (7, 8): put(img, x, y, (70, 50, 62))
    for cx in (5, 10):
        for y in range(5, 11):
            for x in range(cx - 2, cx + 2):
                d = ((x - cx + 0.5) ** 2 + (y - 7.5) ** 2) ** 0.5
                if d < 2.6: put(img, x, y, (40, 28, 36) if d > 1.8 else ((250, 90, 90) if y < 7 else (190, 25, 40)))
    put(img, 1, 7, (90, 64, 80)); put(img, 14, 7, (90, 64, 80))
item('visor_colmena', visor_item)
print('visor ok')

# ===================== 0.7.4: armadura de quitina rediseñada =====================
# Caparazón de insecto: placas segmentadas con bisel (borde claro arriba, sombra abajo), brillo especular,
# vetas carmesí entre placas, pústulas ámbar y espinas de hueso en hombros y casco.
CH_BASE = [(58, 26, 48), (66, 30, 55), (74, 35, 62)]
CH_HI, CH_HI2, CH_SH, CH_GAP = (140, 92, 124), (196, 150, 182), (30, 12, 24), (112, 18, 38)
AMBER, AMBER_D, BONE, BONE_D = (240, 206, 72), (190, 140, 40), (224, 210, 182), (160, 140, 112)

def plates(img, x0, y0, w, h, seg=3, seed=0, vertical=False):
    """Rellena una cara con placas segmentadas biseladas."""
    r = random.Random(seed)
    for y in range(h):
        for x in range(w):
            k = (x if vertical else y) % seg
            c = CH_BASE[(x * 7 + y * 3 + seed) % 3]
            if k == 0: c = CH_HI
            elif k == 1 and seg > 2: c = tuple(min(255, v + 18) for v in c)
            elif k == seg - 1: c = CH_SH
            put(img, x0 + x, y0 + y, c)
    # vetas carmesí entre algunas placas
    for _ in range(max(1, w * h // 40)):
        x, y = r.randrange(w), r.randrange(h)
        if ((x if vertical else y) % seg) == seg - 1: put(img, x0 + x, y0 + y, CH_GAP)
    # brillo especular
    for _ in range(max(1, w * h // 30)):
        x, y = r.randrange(w), r.randrange(h)
        if ((x if vertical else y) % seg) == 1: put(img, x0 + x, y0 + y, CH_HI2)

def frame_face(img, x0, y0, w, h):
    for x in range(w): put(img, x0 + x, y0, CH_HI); put(img, x0 + x, y0 + h - 1, CH_SH)
    for y in range(h): put(img, x0, y0 + y, CH_SH); put(img, x0 + w - 1, y0 + y, CH_SH)

def box(img, u, v, w, h, d, seg=3, seed=0):
    """Pinta las 6 caras de una caja de modelo (layout UV estándar de Minecraft)."""
    plates(img, u + d, v, w, d, seg, seed + 1, vertical=True)            # arriba
    plates(img, u + d + w, v, w, d, seg, seed + 2, vertical=True)        # abajo
    plates(img, u, v + d, d, h, seg, seed + 3)                           # derecha
    plates(img, u + d, v + d, w, h, seg, seed + 4)                       # frente
    plates(img, u + d + w, v + d, d, h, seg, seed + 5)                   # izquierda
    plates(img, u + d + w + d, v + d, w, h, seg, seed + 6)               # atrás
    for (fx, fy, fw, fh) in ((u, v + d, d, h), (u + d, v + d, w, h), (u + d + w, v + d, d, h), (u + 2 * d + w, v + d, w, h)):
        frame_face(img, fx, fy, fw, fh)

def pustules(img, pts):
    for (x, y) in pts:
        put(img, x, y, AMBER); put(img, x + 1, y, AMBER_D)

# --- Capa 1: casco, peto (cuerpo + brazos) y botas ---
L1 = Image.new('RGBA', (64, 32), (0, 0, 0, 0))
box(L1, 0, 0, 8, 8, 8, seg=3, seed=10)          # cabeza
box(L1, 16, 16, 8, 12, 4, seg=4, seed=20)       # cuerpo
box(L1, 40, 16, 4, 12, 4, seg=3, seed=30)       # brazo
box(L1, 0, 16, 4, 12, 4, seg=3, seed=40)        # pierna (botas usan la parte baja)
# Casco: frente con rendija de visión, ojos compuestos y mandíbulas
for x in range(8, 16):
    put(L1, x, 11, CH_SH); put(L1, x, 12, (20, 6, 14))
for (ex) in (9, 13):
    put(L1, ex, 12, (255, 70, 60)); put(L1, ex + 1, 12, (200, 30, 40)); put(L1, ex, 11, (120, 20, 30))
for x in (9, 14): put(L1, x, 15, BONE); put(L1, x, 14, BONE_D)       # mandíbulas
put(L1, 11, 8, BONE); put(L1, 12, 8, BONE); put(L1, 11, 9, BONE_D); put(L1, 12, 9, BONE_D)  # cresta frontal
for x in range(9, 15, 2): put(L1, x, 0, BONE); put(L1, x, 1, BONE_D)  # espinas en la coronilla (arriba)
# Peto: quilla central, placas pectorales y pústulas
for y in range(20, 32): put(L1, 23, y, CH_HI2 if y % 3 == 1 else CH_HI); put(L1, 24, y, CH_SH)
for x in range(20, 28): put(L1, x, 24, CH_GAP)
pustules(L1, [(21, 27), (26, 22), (25, 29)])
pustules(L1, [(34, 25), (37, 29)])                                     # espalda
# Hombreras con espinas de hueso (cara superior y exterior del brazo)
for x in range(44, 48, 2): put(L1, x, 16, BONE); put(L1, x, 17, BONE_D)
for y in range(20, 23): put(L1, 40, y, BONE if y < 22 else BONE_D); put(L1, 41, y + 1, BONE_D)
pustules(L1, [(45, 27)])
# Botas: refuerzo de hueso en la puntera
for x in range(4, 8): put(L1, x, 31, BONE_D); put(L1, x, 30, BONE)
save(L1, f'{R}/entity/equipment/humanoid/quitina.png')

# --- Capa 2: grebas (cintura + piernas) ---
L2 = Image.new('RGBA', (64, 32), (0, 0, 0, 0))
box(L2, 16, 16, 8, 12, 4, seg=4, seed=50)
box(L2, 0, 16, 4, 12, 4, seg=4, seed=60)
for x in range(20, 28): put(L2, x, 20, BONE_D); put(L2, x, 21, CH_GAP)  # cinturón
for y in (23, 26): put(L2, 4, y, BONE); put(L2, 7, y, BONE)             # rodilleras
pustules(L2, [(5, 28)])
save(L2, f'{R}/entity/equipment/humanoid_leggings/quitina.png')

# --- Iconos a juego ---
def icon(mask, accents):
    def d(img):
        rows = mask.strip('\n').split('\n')
        for y, row in enumerate(rows):
            for x, ch in enumerate(row):
                if ch == '.': continue
                if ch == '#': c = CH_BASE[(x + y) % 3] if (y % 3) else CH_HI
                elif ch == 'o': c = CH_SH
                elif ch == 'h': c = CH_HI2
                elif ch == 'b': c = BONE
                elif ch == 'a': c = AMBER
                elif ch == 'r': c = (230, 50, 50)
                else: continue
                put(img, x, y, c)
    return d
item('casco_quitina', icon('''
................
................
.....b....b.....
....oooooooo....
...o##h####ho...
..o##########o..
..o#h########o..
..o##########o..
..oorroooorroo..
..o#o......o#o..
..ob........bo..
................
''', None))
item('peto_quitina', icon('''
................
..oob......boo..
.o##o......o##o.
.o#h#oooooo#h#o.
.o####h##h####o.
..oo##########o.
...o###oo###o...
...o##h#a##ho...
...o####o###o...
...o###oo#a#o...
...o##h#o###o...
...o####o###o...
....oooooooo....
................
''', None))
item('grebas_quitina', icon('''
................
...oooooooooo...
...obbbbbbbbo...
...o###oo###o...
...o#h#oo#h#o...
...o###..###o...
...ob##..##bo...
...o###..###o...
...o#h#..#h#o...
...o###..###o...
...o#a#..###o...
...ooo....ooo...
................
''', None))
item('botas_quitina', icon('''
................
................
................
................
...ooo....ooo...
...o#o....o#o...
...oho....oho...
...o#o....o#o...
..o##o...o##o...
.o#h#o..o#h#o...
.obbbo..obbbo...
.ooooo..ooooo...
................
''', None))
print('quitina 0.7.4 ok')

# ===================== 0.7.5: espada y hacha de quitina a juego =====================
GRIP, GRIP_HI, VEIN = (52, 30, 26), (96, 62, 50), (150, 24, 44)
def px(img, x, y, c):
    if 0 <= x < 16 and 0 <= y < 16: put(img, x, y, c)

def espada(img):
    # Hoja ancha en diagonal (banda de 4 px): filo de hueso dentado, placas segmentadas, vena carmesí y canto en sombra
    for x in range(5, 16):
        for y in range(0, 12):
            d = (x + y) - 15          # distancia a la diagonal central
            t = x - 5                 # avance a lo largo de la hoja
            if d == -1: px(img, x, y, BONE if t % 2 == 0 else BONE_D)
            elif d == 0: px(img, x, y, CH_HI if t % 3 == 0 else (CH_HI2 if t % 3 == 1 else CH_BASE[t % 3]))
            elif d == 1: px(img, x, y, VEIN if t % 3 == 2 and 1 < t < 9 else CH_BASE[(t + 1) % 3])
            elif d == 2 and x < 15: px(img, x, y, CH_SH)
    px(img, 15, 0, BONE); px(img, 15, 1, BONE_D)                       # punta de hueso
    # Guarda: dos mandíbulas curvas y gema ámbar
    for (x, y, c) in ((2, 8, BONE), (3, 9, BONE_D), (3, 10, CH_HI), (4, 10, CH_BASE[0]), (5, 11, CH_BASE[1]),
                      (5, 12, CH_HI), (6, 12, BONE_D), (7, 13, BONE), (4, 12, CH_SH), (3, 11, CH_SH)):
        px(img, x, y, c)
    px(img, 4, 11, AMBER)
    # Empuñadura envuelta en tendón y pomo de hueso
    for (x, y) in ((3, 12), (2, 13)): px(img, x, y, GRIP)
    for (x, y) in ((2, 12), (1, 13), (3, 13)): px(img, x, y, GRIP_HI)
    px(img, 1, 14, BONE); px(img, 0, 15, BONE_D); px(img, 2, 14, CH_SH); px(img, 1, 15, BONE)

def hacha(img):
    # Mango de hueso con anillos de tendón
    for i in range(11):
        x, y = 3 + i, 14 - i
        px(img, x, y, BONE if i % 3 else GRIP_HI)
        px(img, x + 1, y, BONE_D if i % 3 else GRIP)
    px(img, 2, 15, CH_SH); px(img, 3, 15, BONE_D)
    # Cabeza: media luna de quitina segmentada con filo de hueso, colgando del extremo del mango
    head = [
        "...ooo....",
        "..o#h#o...",
        ".o##h##oo.",
        "o#h###h##o",
        "b####h###o",
        "b#h#oo###o",
        "b###o.o#o.",
        "bh#o...o..",
        ".bo.......",
    ]
    ox, oy = 4, 0
    for yy, row in enumerate(head):
        for xx, ch in enumerate(row):
            c = {'o': CH_SH, '#': CH_BASE[(xx + yy) % 3], 'h': CH_HI2 if (xx + yy) % 2 else CH_HI, 'b': BONE}.get(ch)
            if c: px(img, ox + xx, oy + yy, c)
    for (x, y) in ((6, 3), (9, 4)): px(img, x, y, VEIN)
    px(img, 8, 2, AMBER)
    # Espina trasera
    px(img, 14, 2, BONE); px(img, 15, 1, BONE_D)

item('espada_quitina', espada)
item('hacha_quitina', hacha)
print('armas de quitina ok')

# ===================== 0.8.0: modelos grotescos (misma disposición UV que tools/modelos.py) =====================
import math, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import modelos

PAL.update({
    'eye': [(220, 210, 170), (236, 226, 190), (246, 238, 210), (250, 244, 224), (255, 250, 236)],
    'cavity': [(26, 4, 10), (40, 6, 16), (58, 10, 22), (74, 16, 28), (90, 22, 34)],
    'membrane': [(96, 40, 52), (120, 52, 64), (140, 66, 76), (160, 84, 92), (176, 102, 108)],
    'egg': [(196, 186, 120), (214, 204, 140), (228, 220, 160), (238, 232, 180), (246, 242, 200)],
    'pupil': [(8, 2, 4), (14, 4, 6), (20, 6, 8), (26, 8, 10), (30, 10, 12)],
    'creeper': [(14, 90, 20), (38, 128, 36), (62, 160, 52), (86, 190, 74), (120, 214, 104)],
    'zombie': [(40, 74, 52), (52, 94, 64), (66, 112, 76), (84, 130, 92), (104, 146, 106)],
    'ender': [(8, 6, 12), (16, 12, 22), (24, 18, 32), (36, 24, 48), (60, 30, 80)],
    'blaze': [(170, 90, 10), (210, 130, 20), (240, 170, 40), (252, 210, 80), (255, 240, 150)],
    'guardian': [(150, 120, 70), (180, 150, 90), (204, 176, 110), (224, 200, 136), (240, 222, 168)],
    'slime': [(60, 120, 50), (86, 160, 70), (110, 190, 90), (140, 214, 116), (176, 234, 150)],
    'wool': [(190, 186, 176), (210, 206, 196), (224, 220, 212), (236, 234, 226), (246, 244, 238)],
    'spidereye': [(120, 0, 0), (170, 10, 10), (210, 20, 20), (240, 40, 30), (255, 90, 70)],
    'hydra': [(60, 0, 100), (90, 10, 150), (120, 20, 190), (150, 40, 220), (185, 80, 245)],
    'hydrared': [(110, 0, 10), (160, 8, 20), (205, 16, 30), (235, 40, 50), (255, 80, 80)],
    'membrane2': [(120, 0, 30), (150, 10, 60), (175, 20, 90), (200, 40, 120), (225, 70, 150)],
    'gold': [(150, 100, 0), (200, 145, 10), (235, 185, 30), (252, 215, 70), (255, 240, 150)],
})

def faces(u, v, w, h, d):
    """Rectángulos (x, y, w, h) de las caras de un cubo en su red UV: arriba, abajo, der., frente, izq., atrás."""
    return {'top': (u + d, v, w, d), 'bottom': (u + d + w, v, w, d), 'right': (u, v + d, d, h),
            'front': (u + d, v + d, w, h), 'left': (u + d + w, v + d, d, h), 'back': (u + 2 * d + w, v + d, w, h)}

def deco_veins(img, r, fx, fy, fw, fh):
    for _ in range(max(1, fw * fh // 18)):
        x, y = fx + r.randrange(max(1, fw)), fy + r.randrange(max(1, fh))
        for _ in range(r.randint(3, 8)):
            if fx <= x < fx + fw and fy <= y < fy + fh: put(img, x, y, (60, 4, 30) if r.random() < 0.7 else (150, 20, 60))
            x += r.choice((-1, 0, 1)); y += r.choice((-1, 0, 1, 1))

def deco_plates(img, r, fx, fy, fw, fh):
    for y in range(fy, fy + fh):
        if (y - fy) % 3 == 0:
            for x in range(fx, fx + fw): put(img, x, y, (150, 112, 140))
        elif (y - fy) % 3 == 2:
            for x in range(fx, fx + fw): put(img, x, y, (24, 10, 20))

def deco_pustules(img, r, fx, fy, fw, fh, n=None):
    for _ in range(n or max(1, fw * fh // 10)):
        x, y = fx + r.randrange(max(1, fw)), fy + r.randrange(max(1, fh))
        put(img, x, y, (240, 220, 80)); put(img, x + 1, y, (190, 150, 40)) if x + 1 < fx + fw else None

def deco_teeth(img, r, fx, fy, fw, fh):
    for x in range(fx, fx + fw):
        if (x - fx) % 2 == 0: put(img, x, fy + fh - 1, (238, 232, 210)); put(img, x, fy, (238, 232, 210))
        else: put(img, x, fy + fh - 1, (30, 2, 8))

def deco_eyes(n):
    def d(img, r, fx, fy, fw, fh):
        for i in range(n):
            ex = fx + (i + 1) * fw // (n + 1); ey = fy + max(0, fh // 3) + (i % 2)
            put(img, ex, ey, (255, 210, 60)); put(img, ex - 1, ey, (255, 250, 190)); put(img, ex, ey + 1, (90, 0, 10))
    return d

def deco_face(img, r, fx, fy, fw, fh):
    # cara desgarrada: media cara sin piel (músculo y hueso), ojos desparejos
    for y in range(fy, fy + fh):
        for x in range(fx + fw // 2, fx + fw):
            if r.random() < 0.85: put(img, x, y, (150, 30, 46) if (x + y) % 3 else (110, 16, 30))
    for y in range(fy + 1, fy + fh - 1):
        put(img, fx + fw // 2, y, (220, 210, 180))
    put(img, fx + fw // 4, fy + fh // 3, (255, 70, 40)); put(img, fx + fw // 4 + 1, fy + fh // 3, (255, 200, 180))
    put(img, fx + 3 * fw // 4, fy + fh // 3, (240, 236, 220)); put(img, fx + 3 * fw // 4, fy + fh // 3 + 1, (20, 0, 4))
    deco_teeth(img, r, fx + 1, fy + fh - 2, max(1, fw - 2), 2)

def deco_ribs(img, r, fx, fy, fw, fh):
    for y in range(fy, fy + fh, 2):
        for x in range(fx, fx + fw): put(img, x, y, (226, 216, 190) if (x - fx) not in (0, fw - 1) else (180, 170, 140))
        for x in range(fx, fx + fw): put(img, x, y + 1, (40, 6, 16)) if y + 1 < fy + fh else None

def deco_tendons(img, r, fx, fy, fw, fh):
    for x in range(fx, fx + fw, 2):
        for y in range(fy, fy + fh): put(img, x, y, (190, 120, 110) if (y + x) % 3 else (120, 40, 50))

def deco_holes(img, r, fx, fy, fw, fh):
    # membrana rota: agujeros transparentes de bordes oscuros
    for _ in range(max(2, fw * fh // 14)):
        cx, cy, rad = fx + r.randrange(max(1, fw)), fy + r.randrange(max(1, fh)), r.choice((1, 1, 2))
        for y in range(cy - rad - 1, cy + rad + 2):
            for x in range(cx - rad - 1, cx + rad + 2):
                if not (fx <= x < fx + fw and fy <= y < fy + fh): continue
                dd = math.hypot(x - cx, y - cy)
                if dd <= rad: put(img, x, y, (0, 0, 0, 0))
                elif dd <= rad + 1: put(img, x, y, (50, 12, 20))
    for x in range(fx, fx + fw, 3):
        for y in range(fy, fy + fh): 
            if img.getpixel((x, y))[3] != 0: put(img, x, y, (80, 26, 36))

def deco_iris(img, r, fx, fy, fw, fh):
    cx, cy = fx + fw / 2 - 0.5, fy + fh / 2 - 0.5
    for y in range(fy, fy + fh):
        for x in range(fx, fx + fw):
            dd = math.hypot(x - cx, y - cy)
            if dd < fw * 0.36: put(img, x, y, (230, 160, 30) if dd > fw * 0.18 else (255, 210, 80))
            elif r.random() < 0.25: put(img, x, y, (200, 30, 40))

def deco_infected(img, r, fx, fy, fw, fh):
    for _ in range(max(1, fw * fh // 12)):
        cx, cy = fx + r.randrange(max(1, fw)), fy + r.randrange(max(1, fh))
        for _ in range(r.randint(2, 6)):
            if fx <= cx < fx + fw and fy <= cy < fy + fh: put(img, cx, cy, (150, 26, 42) if r.random() < 0.7 else (200, 60, 70))
            cx += r.choice((-1, 0, 1)); cy += r.choice((-1, 0, 1))
    deco_pustules(img, r, fx, fy, fw, fh, n=max(1, fw * fh // 40))

def deco_creeperface(img, r, fx, fy, fw, fh):
    # la cara del creeper, rota, sobre la mandíbula superior
    deco_infected(img, r, fx, fy, fw, fh)
    cx, cy = fx + fw // 2, fy + fh // 2
    for (dx, dy) in ((-3, -3), (-2, -3), (-3, -2), (-2, -2), (2, -3), (3, -3), (2, -2), (3, -2), (-1, 0), (0, 0), (1, 0), (-1, 1), (0, 1), (1, 1), (-2, 2), (2, 2)):
        if fx <= cx + dx < fx + fw and fy <= cy + dy < fy + fh: put(img, cx + dx, cy + dy, (10, 12, 10))

DECOS = {'veins': (deco_veins, 'all'), 'plates': (deco_plates, 'all'), 'pustules': (deco_pustules, 'all'),
         'pustule': (lambda img, r, *f: deco_pustules(img, r, *f, n=2), 'all'), 'teeth': (deco_teeth, 'front'),
         'eyes4': (deco_eyes(4), 'front'), 'eyes2': (deco_eyes(2), 'front'), 'face': (deco_face, 'front'),
         'ribs': (deco_ribs, 'bottom'), 'tendons': (deco_tendons, 'all'), 'membrane': (deco_veins, 'all'),
         'holes': (deco_holes, 'topbottom'), 'iris': (deco_iris, 'front'),
         'infected': (deco_infected, 'all'), 'creeperface': (deco_creeperface, 'top')}

def paint_model(name):
    size, cubes = modelos.layout(name)
    img = Image.new('RGBA', size, (0, 0, 0, 0))
    r = random.Random(name)
    for i, (u, v, w, h, d, mat, deco) in enumerate(cubes):
        W, H, D = math.ceil(w), math.ceil(h), math.ceil(d)
        fill(img, u + D, v, W * 2, D, mat, i)
        fill(img, u, v + D, 2 * (W + D), H, mat, i + 1)
        shade(img, u + D, v, W, D, 1.18); shade(img, u + D + W, v, W, D, 0.62)
        shade(img, u, v + D, D, H, 0.86); shade(img, u + D, v + D, W, H, 1.0)
        shade(img, u + D + W, v + D, D, H, 0.86); shade(img, u + 2 * D + W, v + D, W, H, 0.74)
        if deco in DECOS:
            fn, where = DECOS[deco]
            fs = faces(u, v, W, H, D)
            keys = {'all': list(fs), 'front': ['front'], 'bottom': ['bottom'], 'top': ['top'], 'topbottom': ['top', 'bottom']}[where]
            for k in keys:
                fx, fy, fw, fh = fs[k]
                if fw > 0 and fh > 0: fn(img, r, fx, fy, fw, fh)
    save(img, f'{R}/entity/{name}.png')

for n in list(modelos.MODELS) + list(modelos.VARIANTS) + ['deformaciones']:
    paint_model(n)
print('modelos grotescos: texturas ok')

# --- 0.8.0: piel infectada más cruda (músculo expuesto, hueso, racimos de ojos) y venas que laten ---
ov = Image.new('RGBA', (64, 64), (0, 0, 0, 0))
orng = random.Random(4242)
def opix(x, y, c, a=255):
    ov.putpixel((x % 64, y % 64), c + (a,))
for _ in range(22):   # desgarros con músculo fibroso
    cx, cy, rx, ry = orng.randrange(64), orng.randrange(64), orng.randint(3, 7), orng.randint(2, 5)
    for y in range(cy - ry - 1, cy + ry + 2):
        for x in range(cx - rx - 1, cx + rx + 2):
            d = ((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2 + orng.random() * 0.25
            if d < 0.8:
                fiber = (x + 2 * y) % 3
                opix(x, y, (168, 36, 52) if fiber == 0 else ((128, 22, 38) if fiber == 1 else (196, 70, 80)))
            elif d < 1.15:
                opix(x, y, (64, 6, 18), 230)            # borde de piel desgarrada
for _ in range(10):   # astillas de hueso
    x, y = orng.randrange(64), orng.randrange(64)
    for k in range(orng.randint(2, 4)):
        opix(x + k, y, (226, 216, 186)); opix(x + k, y + 1, (170, 160, 130))
for _ in range(7):    # racimos de ojos
    x, y = orng.randrange(62), orng.randrange(62)
    for (dx, dy) in ((0, 0), (2, 1), (1, 2)):
        opix(x + dx, y + dy, (240, 232, 200)); opix(x + dx + 1, y + dy, (220, 150, 30)); opix(x + dx + 1, y + dy + 1, (20, 2, 6))
for _ in range(26):   # pústulas
    x, y = orng.randrange(64), orng.randrange(64)
    opix(x, y, (240, 218, 72)); opix(x + 1, y, (200, 160, 40)); opix(x, y + 1, (150, 110, 30), 200)
save(ov, f'{R}/entity/infeccion_overlay.png')

vn = Image.new('RGBA', (64, 64), (0, 0, 0, 0))
vrng = random.Random(777)
for _ in range(16):   # red de venas ramificadas
    x, y = vrng.randrange(64), vrng.randrange(64)
    dx, dy = vrng.choice((-1, 1)), vrng.choice((-1, 0, 1))
    for step in range(vrng.randint(10, 26)):
        vn.putpixel((x % 64, y % 64), (210, 30, 70, 255) if step % 5 else (255, 90, 120, 255))
        if vrng.random() < 0.12:   # rama
            bx, by = x, y
            for _ in range(vrng.randint(3, 7)):
                bx += vrng.choice((-1, 0, 1)); by += vrng.choice((-1, 1))
                vn.putpixel((bx % 64, by % 64), (170, 20, 60, 255))
        x += dx if vrng.random() < 0.7 else 0
        y += dy if vrng.random() < 0.6 else vrng.choice((-1, 1))
save(vn, f'{R}/entity/infeccion_venas.png')
print('piel infectada 0.8.0 ok')

# --- Restos de carne (mancha en el suelo) ---
def restos_deco(img):
    r = random.Random('restos')
    for y in range(16):
        for x in range(16):
            if r.random() < 0.18: put(img, x, y, (0, 0, 0, 0))
    for _ in range(4):
        x, y = r.randrange(14), r.randrange(15)
        for k in range(3): put(img, x + k, y, (226, 216, 186))
    for _ in range(5):
        x, y = r.randrange(16), r.randrange(16); put(img, x, y, (240, 218, 72))
block('restos', 'flesh', 81, restos_deco)
print('restos ok')

# ===================== 0.8.4 =====================
# Carne reformante: misma geometría que el capullo, más roja y llena de ojos del creeper muerto
entity('reforma', (128, 128), [
    (0, 0, 18, 18, 18, 'flesh', eyes(9, (120, 255, 90))), (0, 36, 20, 20, 20, 'flesh'), (80, 0, 2, 16, 2, 'bone'), (88, 0, 3, 3, 8, 'flesh'),
])
print('reforma ok')

# ===================== 0.8.7 =====================
# Dragón Infectado: capas que se dibujan encima de la piel vanilla (no copiamos la textura de Mojang:
# son manchas, venas y pústulas propias repartidas por toda la hoja de 256x256 del dragón)
def dragon_layers():
    import random as _r
    rnd = _r.Random(8787)
    W = H = 256
    skin = Image.new('RGBA', (W, H), (0, 0, 0, 0))
    px = skin.load()
    # manchas de biomasa
    for _ in range(170):
        cx, cy, r = rnd.randrange(W), rnd.randrange(H), rnd.randint(3, 11)
        for y in range(cy - r, cy + r + 1):
            for x in range(cx - r, cx + r + 1):
                if 0 <= x < W and 0 <= y < H:
                    d = ((x - cx) ** 2 + (y - cy) ** 2) ** 0.5 / r
                    if d < 1 - rnd.random() * 0.25:
                        shade = rnd.randint(0, 40)
                        px[x, y] = (90 + shade, 8 + shade // 3, 18 + shade // 3, 235 if d < 0.7 else 170)
    # pústulas amarillentas
    for _ in range(260):
        x, y = rnd.randrange(W - 2), rnd.randrange(H - 2)
        px[x, y] = (214, 190, 70, 255); px[x + 1, y] = (170, 150, 50, 255); px[x, y + 1] = (150, 120, 40, 255)
    # ojos sueltos
    for _ in range(40):
        x, y = rnd.randrange(1, W - 3), rnd.randrange(1, H - 3)
        for dx in range(3):
            for dy in range(2): px[x + dx, y + dy] = (230, 220, 200, 255)
        px[x + 1, y] = (200, 20, 20, 255); px[x + 1, y + 1] = (20, 0, 0, 255)
    save(skin, f'{R}/entity/dragon_infectado.png')
    veins = Image.new('RGBA', (W, H), (0, 0, 0, 0))
    pv = veins.load()
    for _ in range(90):
        x, y = rnd.uniform(0, W), rnd.uniform(0, H)
        ang = rnd.uniform(0, 6.283)
        import math as _m
        for step in range(rnd.randint(15, 45)):
            ang += rnd.uniform(-0.5, 0.5)
            x += _m.cos(ang); y += _m.sin(ang)
            if 0 <= x < W and 0 <= y < H: pv[int(x), int(y)] = (255, 40, 40, 255)
    save(veins, f'{R}/entity/dragon_infectado_venas.png')
dragon_layers()
print('dragon ok')

# ===================== 0.9.0 =====================
def esfera(img):
    for y in range(16):
        for x in range(16):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if d < 6.5:
                k = 1 - d / 6.5
                c = (int(120 + 110 * k), int(10 + 40 * k * k), int(150 + 90 * k))
                if (x * 7 + y * 3) % 11 == 0: c = (220, 20, 40)
                put(img, x, y, c)
            elif d < 7.4: put(img, x, y, (60, 0, 50))
    put(img, 6, 6, (255, 230, 140)); put(img, 7, 6, (255, 255, 220))
item('esfera_infeccion', esfera)

def hydra_capa():
    import random as _r
    rnd = _r.Random(9090)
    W = H = 256
    img = Image.new('RGBA', (W, H), (0, 0, 0, 0))
    px = img.load()
    for _ in range(80):
        cx, cy, r = rnd.randrange(W), rnd.randrange(H), rnd.randint(2, 6)
        for y in range(cy - r, cy + r + 1):
            for x in range(cx - r, cx + r + 1):
                if 0 <= x < W and 0 <= y < H and ((x - cx) ** 2 + (y - cy) ** 2) ** 0.5 < r * (0.75 + rnd.random() * 0.25):
                    s = rnd.randint(0, 40)
                    px[x, y] = (170 + s, 10, 60 + s, 220)
    for _ in range(220):
        x, y = rnd.randrange(W - 1), rnd.randrange(H - 1)
        px[x, y] = (255, 205, 60, 255); px[x + 1, y] = (230, 160, 30, 255)
    save(img, f'{R}/entity/hydra_capa.png')
hydra_capa()
print('0.9.0 texturas ok')

# ===================== 0.9.3 =====================
def gran_side(img):
    frame(img, (210, 210, 200))
    for y in range(2, 14):
        for x in range(2, 14):
            if x in (2, 13) or y in (2, 13): put(img, x, y, (120, 200, 180))
    for y in range(4, 12):
        for x in range(6, 10): put(img, x, y, (150, 240, 215) if (x + y) % 2 else (220, 255, 245))
    for x in (4, 11):
        for y in range(5, 11): put(img, x, y, (90, 170, 150))
def gran_top(img):
    frame(img, (210, 210, 200))
    for y in range(16):
        for x in range(16):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if 2.5 < d < 4.2: put(img, x, y, (120, 220, 195))
            elif d <= 2.5: put(img, x, y, (230, 255, 248))
block('gran_purificador_side', 'metal', 33, gran_side)
block('gran_purificador_top', 'metal', 34, gran_top)
print('0.9.3 texturas ok')

# ===================== 0.9.4 =====================
def regulador(img):
    for y in range(2, 14):
        for x in range(3, 13):
            edge = x in (3, 12) or y in (2, 13)
            put(img, x, y, (70, 74, 80) if edge else (150, 156, 164))
    for y in range(4, 9):
        for x in range(5, 11):
            d = ((x - 7.5) ** 2 + (y - 6.5) ** 2) ** 0.5
            if d < 2.8: put(img, x, y, (30, 34, 40))
    put(img, 7, 5, (230, 40, 60)); put(img, 8, 6, (230, 40, 60)); put(img, 8, 5, (255, 120, 120))
    for x, c in ((5, (60, 200, 120)), (8, (240, 200, 60)), (10, (220, 50, 60))):
        put(img, x, 11, c); put(img, x, 10, c)
item('regulador', regulador)
print('0.9.4 texturas ok')
