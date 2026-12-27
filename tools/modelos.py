"""
Modelos grotescos de Parasitafilia (0.8.0).

Cada modelo se define una sola vez aquí: piezas, jerarquía, poses, cubos y material de cada cubo.
- `java()` genera client/MeshesG.java con la geometría (texOffs empaquetados automáticamente).
- `paint(name, cube_fn, ...)` pinta la textura con la MISMA disposición UV.
Así la geometría y la textura nunca se desalinean.

Coordenadas de Minecraft: y crece hacia abajo, el suelo está en y=24, el frente es -z.
"""
import math

# Pieza: (nombre, padre, (ox, oy, oz), (rx, ry, rz), [cubos])
# Cubo: (x, y, z, w, h, d, material, deco, grow)
def C(x, y, z, w, h, d, mat, deco=None, grow=0.0):
    return (x, y, z, w, h, d, mat, deco, grow)

def P(name, parent, off=(0, 0, 0), rot=(0, 0, 0), cubes=()):
    return (name, parent, off, rot, list(cubes))


# ---------------------------------------------------------------- Rastrero: ciempiés segmentado
def rastrero():
    parts = [
        P('head', None, (0, 20.5, -7), (0, 0, 0), [C(-2.5, -2, -4, 5, 3, 4, 'chitin', 'eyes4')]),
        P('eyes', 'head', (0, 0, 0), (0, 0, 0), [C(-2, -2.6, -4.4, 4, 1, 1, 'eye')]),
        P('mandible_l', 'head', (-1.8, 0.4, -3.6), (0, 0, 0), [C(-0.6, -0.5, -3.5, 1.2, 1, 3.5, 'bone', 'teeth')]),
        P('mandible_r', 'head', (1.8, 0.4, -3.6), (0, 0, 0), [C(-0.6, -0.5, -3.5, 1.2, 1, 3.5, 'bone', 'teeth')]),
        P('antenna_l', 'head', (-1.5, -2, -3.5), (-0.6, -0.4, 0), [C(-0.25, -0.25, -6, 0.5, 0.5, 6, 'chitin')]),
        P('antenna_r', 'head', (1.5, -2, -3.5), (-0.6, 0.4, 0), [C(-0.25, -0.25, -6, 0.5, 0.5, 6, 'chitin')]),
    ]
    parent = None
    sizes = [5, 5, 4.6, 4.2, 3.6, 3.0]
    for i, w in enumerate(sizes):
        name = f'seg{i}'
        off = (0, 20.5, -3.5) if i == 0 else (0, 0.1, 3.2)
        parts.append(P(name, parent, off, (0, 0, 0), [C(-w / 2, -2.2, 0, w, 3.2, 3.4, 'chitin' if i % 2 == 0 else 'flesh', 'plates')]))
        parts.append(P(f'spine{i}', name, (0, -2.2, 1.6), (-0.45, 0, 0), [C(-0.4, -2.2, -0.4, 0.8, 2.2, 0.8, 'bone')]))
        for side, sx in (('l', -1), ('r', 1)):
            leg = f'leg_{side}{i}'
            parts.append(P(leg, name, (sx * (w / 2 - 0.2), 0.6, 1.7), (0, 0, sx * 0.45),
                           [C(-4 if sx < 0 else 0, -0.4, -0.4, 4, 0.8, 0.8, 'chitin')]))
            parts.append(P(f'foot_{side}{i}', leg, (sx * 4, 0, 0), (0, 0, -sx * 0.9),
                           [C(-0.35, 0, -0.35, 0.7, 3.4, 0.7, 'bone')]))
        if i in (1, 3):
            parts.append(P(f'pustule{i}', name, ((1.2 if i == 1 else -1.0), -2.4, 1.2), (0, 0, 0),
                           [C(-1, -1, -1, 2, 1.6, 2, 'sac', 'pustule')]))
        parent = name
    parts.append(P('pincer_l', 'seg5', (-1, -0.6, 3.2), (0, -0.4, 0), [C(-0.4, -0.4, 0, 0.8, 0.8, 3.5, 'bone')]))
    parts.append(P('pincer_r', 'seg5', (1, -0.6, 3.2), (0, 0.4, 0), [C(-0.4, -0.4, 0, 0.8, 0.8, 3.5, 'bone')]))
    return parts


# ---------------------------------------------------------------- Bruto: asimétrico, cabeza hundida en el pecho, costillas
def bruto():
    parts = [
        P('body', None, (0, 10, 0), (0.3, 0, 0), [C(-7, -14, -5, 14, 14, 10, 'flesh', 'veins')]),
        P('cavity', 'body', (0, 0, 0), (0, 0, 0), [C(-4.5, -11.5, -5.4, 9, 7.5, 0.6, 'cavity')]),
        P('sternum', 'body', (0, 0, 0), (0, 0, 0), [C(-0.5, -11.5, -6.2, 1, 7.5, 1, 'bone')]),
    ]
    for i in range(4):
        parts.append(P(f'rib{i}', 'body', (0, -10.8 + i * 1.9, -5.9), (0, 0, 0), [C(-5, -0.4, -0.4, 10, 0.8, 0.8, 'bone')]))
    parts += [
        P('head', 'body', (0, -2.5, -5.4), (0, 0, 0), [C(-3, -3, -3, 6, 4.5, 3.5, 'skin', 'face')]),
        P('jaw', 'head', (0, 1.5, -0.6), (0, 0, 0), [C(-2.6, 0, -2.6, 5.2, 2, 3, 'flesh', 'teeth')]),
        P('stump', 'body', (0, -14, -1), (0, 0, 0), [C(-2, -2.5, -2, 4, 2.5, 4, 'cavity')]),
        P('hump', 'body', (0, -15, 2), (-0.3, 0, 0), [C(-6, -5, -2, 12, 6, 8, 'sac', 'pustules')]),
    ]
    for i in range(4):
        parts.append(P(f'spike{i}', 'hump', (-3 + i * 2, -4.5, 1 + (i % 2) * 2), (-0.5 + (i % 2) * 0.2, 0, (i - 1.5) * 0.25),
                       [C(-0.5, -4 - (i % 2), -0.5, 1, 4 + (i % 2), 1, 'bone')]))
    # brazo derecho gigante con garra
    parts += [
        P('arm_r', None, (-8.5, 0, -1), (0, 0, 0), [C(-8, -2, -4, 8, 13, 8, 'flesh', 'veins')]),
        P('forearm', 'arm_r', (-4, 11, 0), (0, 0, 0), [C(-4.5, 0, -4.5, 9, 9, 9, 'chitin', 'plates')]),
    ]
    for i in range(3):
        parts.append(P(f'claw{i}', 'forearm', (-3 + i * 3, 8.5, -2.5), (-0.35, 0, (i - 1) * 0.15),
                       [C(-0.8, 0, -0.8, 1.6, 7, 1.6, 'bone')]))
    parts += [
        P('arm_l', None, (7.5, 1, -1), (0, 0, 0), [C(0, -1, -1.5, 3, 11, 3, 'skin')]),
        P('hand_l', 'arm_l', (1.5, 10.5, 0), (0, 0, 0), [C(-1.2, 0, -1.2, 2.4, 3, 2.4, 'bone')]),
        P('leg_r', None, (-3.5, 12, 1), (0, 0, 0), [C(-3, 0, -3, 6, 12, 6, 'flesh')]),
        P('leg_l', None, (3.5, 12, 1), (0, 0, 0), [C(-3, 0, -3, 6, 12, 6, 'flesh')]),
        P('tumor_leg', 'leg_l', (2.5, 4, -1), (0, 0, 0), [C(-2, -2, -2, 4, 4, 4, 'sac', 'pustule')]),
    ]
    return parts


# ---------------------------------------------------------------- Escupidor: saco que se hincha, mejillas rasgadas
def escupidor():
    parts = [
        P('sac', None, (0, 14, 2), (0, 0, 0), [C(-6, -10, -6, 12, 10, 12, 'sac', 'veins')]),
        P('pustule1', 'sac', (-5, -8, 3), (0, 0, 0), [C(-1.5, -1.5, -1.5, 3, 3, 3, 'sac', 'pustule')]),
        P('pustule2', 'sac', (4.5, -6, 5), (0, 0, 0), [C(-1.5, -1.5, -1.5, 3, 3, 3, 'sac', 'pustule')]),
        P('pustule3', 'sac', (1, -10, 0), (0, 0, 0), [C(-2, -2, -2, 4, 4, 4, 'sac', 'pustule')]),
        P('neck', None, (0, 8, -3), (0.35, 0, 0), [C(-2, -9, -2, 4, 9, 4, 'flesh', 'veins')]),
        P('head', 'neck', (0, -9, 0), (0, 0, 0), [C(-3, -4, -5, 6, 5, 6, 'chitin', 'eyes2')]),
        P('lip_top', 'head', (0, -0.5, -5), (0, 0, 0), [C(-2.5, -1, -3, 5, 1, 3, 'flesh', 'teeth')]),
        P('lip_bottom', 'head', (0, 0.5, -5), (0, 0, 0), [C(-2.5, 0, -3, 5, 1, 3, 'flesh', 'teeth')]),
        P('cheek_l', 'head', (-3, -1.5, -4.5), (0, 0, 0), [C(-0.6, -1.5, -3.2, 1, 3, 3.5, 'cavity', 'tendons')]),
        P('cheek_r', 'head', (3, -1.5, -4.5), (0, 0, 0), [C(-0.4, -1.5, -3.2, 1, 3, 3.5, 'cavity', 'tendons')]),
        P('frill', 'head', (0, -2, 0.5), (-0.3, 0, 0), [C(-5, -3, 0, 10, 6, 1, 'flesh', 'membrane')]),
    ]
    legs = [(-4, -2), (4, -2), (-4, 6), (4, 6)]
    for i, (lx, lz) in enumerate(legs):
        parts.append(P(f'leg{i}', None, (lx, 12, lz), (0, 0, 0.6 if lx < 0 else -0.6), [C(-1, 0, -1, 2, 6, 2, 'chitin')]))
        parts.append(P(f'lower{i}', f'leg{i}', (0, 6, 0), (0, 0, -0.75 if lx < 0 else 0.75), [C(-1, 0, -1, 2, 8, 2, 'bone')]))
    return parts


# ---------------------------------------------------------------- Alado: alas de membrana rotas, vísceras colgando
def alado():
    parts = [
        P('body', None, (0, 16, 0), (0, 0, 0), [C(-3, -2, -6, 6, 4, 12, 'flesh', 'ribs')]),
        P('head', 'body', (0, 0, -6), (0, 0, 0), [C(-2.5, -2, -5, 5, 4, 5, 'chitin', 'eyes4')]),
        P('jaw', 'head', (0, 1.5, -0.5), (0, 0, 0), [C(-2, 0, -4.5, 4, 1.5, 4.5, 'bone', 'teeth')]),
        P('tail', 'body', (0, 0, 6), (0, 0, 0), [C(-1.5, -1, 0, 3, 2, 8, 'flesh')]),
        P('stinger', 'tail', (0, 0, 8), (0.4, 0, 0), [C(-0.5, -0.5, 0, 1, 1, 5, 'bone')]),
    ]
    for side, sx in (('l', -1), ('r', 1)):
        arm = f'wing_{side}'
        parts.append(P(arm, 'body', (sx * 3, -1, -2), (0, 0, 0), [
            C(-12 if sx < 0 else 0, -0.5, -0.5, 12, 1, 1, 'bone'),
            C(-12 if sx < 0 else 0, 0, 0, 12, 0.3, 9, 'membrane', 'holes')]))
        parts.append(P(f'tip_{side}', arm, (sx * 12, 0, 0), (0, 0, 0), [
            C(-10 if sx < 0 else 0, -0.5, -0.5, 10, 1, 1, 'bone'),
            C(-10 if sx < 0 else 0, 0, 0, 10, 0.3, 7, 'membrane', 'holes')]))
        parts.append(P(f'finger_{side}', arm, (sx * 6, 0, 0), (0, sx * 0.5, 0), [C(-0.3, -0.3, 0, 0.6, 0.6, 8, 'bone')]))
    for g in range(2):
        prev = 'body'
        for k in range(3):
            name = f'gut{g}_{k}'
            off = ((-1.2 if g == 0 else 1.4), 2, (0 if g == 0 else 2.5)) if k == 0 else (0, 3.5, 0)
            parts.append(P(name, prev, off, (0, 0, 0), [C(-0.6, 0, -0.6, 1.2, 3.5, 1.2, 'flesh' if k < 2 else 'cavity', 'veins')]))
            prev = name
    return parts


# ---------------------------------------------------------------- Reina: saco de huevos, tres cabezas, larvas
def reina():
    parts = [
        P('abdomen', None, (0, 12, 2), (0, 0, 0), [C(-10, -10, 0, 20, 14, 26, 'sac', 'veins')]),
        P('sac', 'abdomen', (0, 0, 24), (0, 0, 0), [C(-7, -7, 0, 14, 12, 10, 'sac', 'pustules')]),
    ]
    eggs = [(-6, -10.2, 4), (3, -10.4, 7), (-2, -10.3, 12), (6, -10.1, 15), (-7, -10.2, 19), (1, -10.3, 21), (-9.6, -4, 9), (9.6, -5, 14)]
    for i, (ex, ey, ez) in enumerate(eggs):
        parts.append(P(f'egg{i}', 'abdomen', (ex, ey, ez), (0, 0, 0), [C(-1.5, -1.5, -1.5, 3, 2.5, 3, 'egg')]))
    for i in range(4):
        parts.append(P(f'larva{i}', 'abdomen', (0, -10.6, 4 + i * 5), (0, 0, 0), [C(-0.8, -0.8, -2, 1.6, 1.2, 4, 'flesh', 'plates')]))
    parts += [
        P('thorax', None, (0, 10, 0), (-0.25, 0, 0), [C(-8, -16, -6, 16, 18, 12, 'chitin', 'plates')]),
        P('head', 'thorax', (0, -16, -2), (0, 0, 0), [C(-6, -10, -8, 12, 10, 10, 'chitin', 'face')]),
        P('crown', 'head', (0, -9, 0), (-0.3, 0, 0), [C(-7, -6, -2, 14, 6, 2, 'bone'), C(-5, -10, -1, 10, 4, 1, 'bone')]),
        P('jaw', 'head', (0, 0, 0), (0, 0, 0), [C(-5, 0, -8, 10, 3, 8, 'flesh', 'teeth')]),
        P('mandible_l', 'head', (-5, 0, -8), (0, 0.4, 0), [C(-1, 0, -6, 2, 2, 6, 'bone')]),
        P('mandible_r', 'head', (5, 0, -8), (0, -0.4, 0), [C(-1, 0, -6, 2, 2, 6, 'bone')]),
        P('head_l', 'thorax', (-11.5, -13, -4), (0, 0.5, -0.3), [C(-3.5, -5, -5, 7, 5, 6, 'skin', 'face')]),
        P('jaw_l', 'head_l', (0, 0, -0.5), (0, 0, 0), [C(-3, 0, -4.5, 6, 2, 5, 'flesh', 'teeth')]),
        P('head_r', 'thorax', (11.5, -13, -4), (0, -0.5, 0.3), [C(-3.5, -5, -5, 7, 5, 6, 'skin', 'face')]),
        P('jaw_r', 'head_r', (0, 0, -0.5), (0, 0, 0), [C(-3, 0, -4.5, 6, 2, 5, 'flesh', 'teeth')]),
        P('arm_l', 'thorax', (-10, -12, -2), (-0.4, 0, 0.2), [C(-3, -2, -3, 5, 22, 5, 'flesh'), C(-4, 18, -8, 7, 3, 9, 'bone')]),
        P('arm_r', 'thorax', (10, -12, -2), (-0.4, 0, -0.2), [C(-2, -2, -3, 5, 22, 5, 'flesh'), C(-3, 18, -8, 7, 3, 9, 'bone')]),
    ]
    for i in range(3):
        z = -2 + i * 9
        parts.append(P(f'leg_l{i}', None, (-10, 13, z), (0, 0, -0.35), [C(-12, -1.5, -1.5, 12, 3, 3, 'chitin'), C(-14, -1, -1, 3, 14, 2, 'bone')]))
        parts.append(P(f'leg_r{i}', None, (10, 13, z), (0, 0, 0.35), [C(0, -1.5, -1.5, 12, 3, 3, 'chitin'), C(11, -1, -1, 3, 14, 2, 'bone')]))
    return parts


# ---------------------------------------------------------------- Nodo: corazón con raíces y un ojo que te sigue
def nodo():
    parts = [
        P('core', None, (0, 24, 0), (0, 0, 0), [C(-8, -10, -8, 16, 10, 16, 'flesh', 'veins')]),
        P('heart', 'core', (0, -15, 0), (0, 0, 0), [C(-5, -5, -5, 10, 10, 10, 'sac', 'veins')]),
        P('eye', 'heart', (0, -0.5, 0), (0, 0, 0), [C(-3, -3, -6.2, 6, 6, 2, 'eye', 'iris')]),
        P('pupil', 'eye', (0, 0, -6.3), (0, 0, 0), [C(-1, -1.5, -0.4, 2, 3, 0.5, 'pupil')]),
    ]
    for i in range(3):
        parts.append(P(f'artery{i}', 'heart', (-3 + i * 3, -4.5, 1 - i), ((i - 1) * 0.3, 0, (1 - i) * 0.25),
                       [C(-1.2, -5, -1.2, 2.4, 5, 2.4, 'flesh', 'veins')]))
    for i in range(8):
        a = i * math.pi / 4
        parts.append(P(f'root{i}', 'core', (math.cos(a) * 7, -1.5, math.sin(a) * 7), (0.25, -a + math.pi / 2, 0),
                       [C(-1.5, -1.5, 0, 3, 3, 9, 'flesh', 'veins')]))
        parts.append(P(f'roottip{i}', f'root{i}', (0, 0, 9), (0.5, 0, 0), [C(-1, -1, 0, 2, 2, 7, 'cavity')]))
    for i in range(6):
        a = i * math.pi / 3 + 0.3
        parts.append(P(f'tendril{i}', 'core', (math.cos(a) * 6, -9, math.sin(a) * 6),
                       (math.sin(a) * 0.5, 0, -math.cos(a) * 0.5), [C(-1.2, -10, -1.2, 2.4, 10, 2.4, 'flesh')]))
        parts.append(P(f'tip{i}', f'tendril{i}', (0, -10, 0), (0.3, 0, 0), [C(-0.8, -7, -0.8, 1.6, 7, 1.6, 'bone')]))
    return parts


# ---------------------------------------------------------------- Creeper infectado: zancudo de 5 bloques con 30 patas y una boca gigante
def creeper_monstruo():
    parts = [
        P('body', None, (0, -57, 0), (0, 0, 0), [C(-6, -4, -9, 12, 8, 18, 'creeper', 'infected')]),
        P('spine', 'body', (0, -4, 0), (0, 0, 0), [C(-1, -2, -8, 2, 2, 16, 'bone', 'plates')]),
        P('head', 'body', (0, 0, -9), (0, 0, 0), [C(-4, -4, -6, 8, 8, 6, 'cavity', 'veins')]),
        # La cabeza de creeper partida en cuatro mandíbulas que se abren como una flor
        P('jaw_top', 'head', (0, -6, 0), (0, 0, 0), [C(-6, 0, -12, 12, 1.5, 12, 'creeper', 'creeperface')]),
        P('jaw_bottom', 'head', (0, 6, 0), (0, 0, 0), [C(-6, -1.5, -12, 12, 1.5, 12, 'creeper', 'infected')]),
        P('jaw_l', 'head', (-6, 0, 0), (0, 0, 0), [C(0, -4.5, -12, 1.5, 9, 12, 'creeper', 'infected')]),
        P('jaw_r', 'head', (6, 0, 0), (0, 0, 0), [C(-1.5, -4.5, -12, 1.5, 9, 12, 'creeper', 'infected')]),
    ]
    for i in range(5):
        x = -4.8 + i * 2.4
        parts.append(P(f'tooth_t{i}', 'jaw_top', (x, 1.5, -11 + (i % 2) * 2.5), (0, 0, 0), [C(-0.5, 0, -0.5, 1, 3, 1, 'bone')]))
        parts.append(P(f'tooth_b{i}', 'jaw_bottom', (x, -1.5, -11 + ((i + 1) % 2) * 2.5), (0, 0, 0), [C(-0.5, -3, -0.5, 1, 3, 1, 'bone')]))
    for i in range(4):
        y = -3 + i * 2
        parts.append(P(f'tooth_l{i}', 'jaw_l', (1.5, y, -10.5 + (i % 2) * 3), (0, 0, 0), [C(0, -0.5, -0.5, 2.5, 1, 1, 'bone')]))
        parts.append(P(f'tooth_r{i}', 'jaw_r', (-1.5, y, -10.5 + ((i + 1) % 2) * 3), (0, 0, 0), [C(-2.5, -0.5, -0.5, 2.5, 1, 1, 'bone')]))
    for i in range(3):
        parts.append(P(f'tongue{i}', 'head', (-1.6 + i * 1.6, 1 - (i % 2), -5), (0, 0, 0), [C(-0.6, -0.6, -9, 1.2, 1.2, 9, 'flesh', 'veins')]))
        parts.append(P(f'tonguetip{i}', f'tongue{i}', (0, 0, -9), (0, 0, 0), [C(-0.4, -0.4, -5, 0.8, 0.8, 5, 'cavity')]))
    # Cuatro patas larguísimas (las del creeper, estiradas)
    for i, (sx, sz) in enumerate(((-1, -1), (1, -1), (-1, 1), (1, 1))):
        parts.append(P(f'leg{i}', 'body', (sx * 5, 3.5, sz * 7), (sz * 0.2, 0, -sx * 0.35), [C(-1.5, 0, -1.5, 3, 32, 3, 'creeper', 'infected')]))
        parts.append(P(f'shin{i}', f'leg{i}', (0, 32, 0), (-sz * 0.25, 0, sx * 0.5), [C(-1.2, 0, -1.2, 2.4, 46, 2.4, 'creeper', 'veins')]))
        parts.append(P(f'foot{i}', f'shin{i}', (0, 46, 0), (0, 0, -sx * 0.15), [C(-2, 0, -3, 4, 2.5, 5, 'creeper')]))
    # Etapa 1 (Abominación): una segunda boca en la grupa y púas dorsales
    parts.append(P('head2', 'body', (0, 0, 9), (0, math.pi, 0), [C(-4, -4, -6, 8, 8, 6, 'cavity', 'veins')]))
    parts.append(P('jaw2_top', 'head2', (0, -6, 0), (0, 0, 0), [C(-6, 0, -12, 12, 1.5, 12, 'creeper', 'infected')]))
    parts.append(P('jaw2_bottom', 'head2', (0, 6, 0), (0, 0, 0), [C(-6, -1.5, -12, 12, 1.5, 12, 'creeper', 'infected')]))
    parts.append(P('jaw2_l', 'head2', (-6, 0, 0), (0, 0, 0), [C(0, -4.5, -12, 1.5, 9, 12, 'creeper', 'infected')]))
    parts.append(P('jaw2_r', 'head2', (6, 0, 0), (0, 0, 0), [C(-1.5, -4.5, -12, 1.5, 9, 12, 'creeper', 'infected')]))
    for i in range(5):
        x = -4.8 + i * 2.4
        parts.append(P(f'tooth2_t{i}', 'jaw2_top', (x, 1.5, -11 + (i % 2) * 2.5), (0, 0, 0), [C(-0.5, 0, -0.5, 1, 3, 1, 'bone')]))
        parts.append(P(f'tooth2_b{i}', 'jaw2_bottom', (x, -1.5, -11 + ((i + 1) % 2) * 2.5), (0, 0, 0), [C(-0.5, -3, -0.5, 1, 3, 1, 'bone')]))
    for i in range(6):
        parts.append(P(f'dspike{i}', 'body', ((i % 2) * 2 - 1, -4, -7.5 + i * 3), (-0.3 + (i % 3) * 0.15, 0, ((i % 2) * 2 - 1) * 0.25),
                       [C(-0.8, -7 - (i % 3) * 2, -0.8, 1.6, 7 + (i % 3) * 2, 1.6, 'bone')]))
    # Etapa 2 (Coloso): bocas en los flancos y tumores enormes en el lomo
    for side, sx in (('l', -1), ('r', 1)):
        parts.append(P(f'fmouth_{side}', 'body', (sx * 6, 0, 0), (0, -sx * math.pi / 2, 0), [C(-3, -3, -1, 6, 6, 1, 'cavity', 'veins')]))
        parts.append(P(f'fjaw_{side}_t', f'fmouth_{side}', (0, -3, 0), (0, 0, 0), [C(-3.5, 0, -6, 7, 1, 6, 'flesh', 'teeth')]))
        parts.append(P(f'fjaw_{side}_b', f'fmouth_{side}', (0, 3, 0), (0, 0, 0), [C(-3.5, -1, -6, 7, 1, 6, 'flesh', 'teeth')]))
    for i in range(3):
        parts.append(P(f'tumor{i}', 'body', (-3 + i * 3, -4.5, -4 + i * 4), (0, 0, 0), [C(-2.5, -4, -2.5, 5, 5, 5, 'sac', 'pustules')]))
    # ---- Rasgos de lo que ha devorado (se muestran según la máscara de rasgos) ----
    # Humano: cuatro brazos de infectado que salen de los flancos y manotean
    for side, sx in (('l', -1), ('r', 1)):
        for j in range(2):
            n = f'harm_{side}{j}'
            parts.append(P(n, 'body', (sx * 6, 1, -5 + j * 7), (-0.5, 0, -sx * 0.9), [C(-1.2, 0, -1.2, 2.4, 9, 2.4, 'zombie', 'veins')]))
            parts.append(P(n + 'f', n, (0, 9, 0), (-0.9, 0, sx * 0.3), [C(-1, 0, -1, 2, 8, 2, 'zombie')]))
            parts.append(P(n + 'h', n + 'f', (0, 8, 0), (0, 0, 0), [C(-1.5, 0, -1.2, 3, 2.5, 2.4, 'zombie'), C(-1.5, 2.5, -1.2, 0.8, 2, 0.8, 'zombie'),
                                                                   C(0.7, 2.5, -1.2, 0.8, 2, 0.8, 'zombie')]))
    # Hueso: costillas que rompen los flancos y un cráneo incrustado en el lomo
    for side, sx in (('l', -1), ('r', 1)):
        for k in range(4):
            n = f'rib_{side}{k}'
            parts.append(P(n, 'body', (sx * 5.5, -3, -6 + k * 3.8), (0, 0, -sx * 1.9), [C(-0.5, 0, -0.5, 1, 7, 1, 'bone')]))
            parts.append(P(n + 'b', n, (0, 7, 0), (0, 0, sx * 1.6), [C(-0.45, 0, -0.45, 0.9, 7, 0.9, 'bone')]))
    parts.append(P('skull', 'body', (0, -4, 4), (0.3, 0, 0.15), [C(-3, -6, -3, 6, 6, 6, 'bone', 'face')]))
    # Araña: racimo de ojos rojos sobre la mandíbula superior y quelíceros
    for k, (ex, ez) in enumerate(((-3, -3), (3, -3), (-1.5, -5), (1.5, -5), (-4, -7), (4, -7), (-2, -9), (2, -9))):
        parts.append(P(f'seye{k}', 'jaw_top', (ex, -0.5, ez), (0, 0, 0), [C(-0.9, -1.2, -0.9, 1.8, 1.2, 1.8, 'spidereye')]))
    for side, sx in (('l', -1), ('r', 1)):
        parts.append(P(f'fang_{side}', 'head', (sx * 2.5, 4, -5), (0.4, 0, sx * 0.2), [C(-0.9, 0, -0.9, 1.8, 6, 1.8, 'chitin')]))
        parts.append(P(f'fang_{side}t', f'fang_{side}', (0, 6, 0), (-0.9, 0, 0), [C(-0.6, 0, -0.6, 1.2, 4, 1.2, 'bone')]))
    # Ender: dos brazos negros larguísimos que cuelgan del pecho
    for side, sx in (('l', -1), ('r', 1)):
        parts.append(P(f'earm_{side}', 'body', (sx * 3.5, 4, -6), (0.15, 0, sx * 0.1), [C(-0.9, 0, -0.9, 1.8, 26, 1.8, 'ender')]))
        parts.append(P(f'earm_{side}f', f'earm_{side}', (0, 26, 0), (0.2, 0, 0), [C(-0.8, 0, -0.8, 1.6, 22, 1.6, 'ender')]))
    # Bestia: cuernos en la mandíbula y matas de pelo/lana en el lomo
    for side, sx in (('l', -1), ('r', 1)):
        parts.append(P(f'horn_{side}', 'jaw_top', (sx * 5, 0, -2), (0.3, 0, sx * 0.7), [C(-1.2, -6, -1.2, 2.4, 6, 2.4, 'bone')]))
        parts.append(P(f'horn_{side}t', f'horn_{side}', (0, -6, 0), (-0.6, 0, -sx * 0.5), [C(-0.8, -5, -0.8, 1.6, 5, 1.6, 'bone')]))
    for k in range(3):
        parts.append(P(f'furp{k}', 'body', ((k - 1) * 3.5, -4.2, -6 + k * 5), (0, k * 0.4, 0), [C(-3, -1.5, -3, 6, 1.5, 6, 'fur' if k != 1 else 'wool')]))
    # Fuego: varas de blaze que giran alrededor del cuerpo
    for k in range(6):
        parts.append(P(f'brod{k}', 'body', (0, 0, 0), (0, 0, 0), [C(-0.8, -5, -0.8, 1.6, 10, 1.6, 'blaze')]))
    # Acuático: púas de guardián que salen y entran, y agallas
    for k in range(8):
        ang = k * math.pi / 4
        parts.append(P(f'gspike{k}', 'body', (math.cos(ang) * 6, -2 + (k % 2) * 3, math.sin(ang) * 9), (0, 0, 0),
                       [C(-0.6, -6, -0.6, 1.2, 6, 1.2, 'guardian')]))
    for side, sx in (('l', -1), ('r', 1)):
        for k in range(3):
            parts.append(P(f'gill_{side}{k}', 'body', (sx * 6.1, -1 + k * 1.6, 4), (0, 0, 0), [C(-0.2, -0.3, -2.5, 0.4, 0.6, 5, 'cavity')]))
    # Gelatina: bolsas de baba colgando del vientre
    for k in range(3):
        parts.append(P(f'goo{k}', 'body', ((k - 1) * 4, 4, -4 + k * 4), (0, 0, 0), [C(-2.5, 0, -2.5, 5, 4 + k, 5, 'slime')]))
    # Volador: alas de membrana en el lomo
    for side, sx in (('l', -1), ('r', 1)):
        parts.append(P(f'wing_{side}', 'body', (sx * 5, -4, -1), (0, 0, 0),
                       [C(-24 if sx < 0 else 0, -0.25, -7, 24, 0.5, 14, 'membrane', 'veins'), C(-24 if sx < 0 else 0, -0.8, -7.5, 24, 1.6, 1.6, 'bone')]))
    # Gólem: placas de hierro remachadas sobre el lomo y los flancos
    parts.append(P('iplate0', 'body', (0, -4.3, -4), (0, 0, 0), [C(-6.5, -1.2, -4, 13, 1.2, 8, 'metal', 'plates')]))
    parts.append(P('iplate1', 'body', (0, -4.3, 5), (0, 0, 0), [C(-6.5, -1.2, -3.5, 13, 1.2, 7, 'metal', 'plates')]))
    for side, sx in (('l', -1), ('r', 1)):
        parts.append(P(f'iplate_{side}', 'body', (sx * 6.2, 0, 0), (0, 0, 0), [C(-0.6, -3.5, -7, 1.2, 7, 14, 'metal', 'plates')]))
    # Hasta 6 patas extra por lado (cada individuo muestra de 2 a 6): zancos de araña que suben y bajan hasta el suelo
    body_y, attach_y = -57, 1
    for i in range(12):
        sx = -1 if i % 2 == 0 else 1
        k = i // 2
        z = -7 + k * 2.8
        knee = (16 + (k % 2) * 3, -12 - (k % 3) * 2)          # (hacia fuera, hacia arriba) desde el torso
        foot_out = 30 + (k % 2) * 4
        drop = 24 - (body_y + attach_y)                        # distancia vertical hasta el suelo
        tv = (sx * knee[0], knee[1])
        sv = (sx * (foot_out - knee[0]), drop - knee[1])
        t_len = math.hypot(*tv); s_len = math.hypot(*sv)
        t_ang = math.atan2(-tv[0], tv[1]); s_ang = math.atan2(-sv[0], sv[1])
        fan = (k - 2.5) * 0.12
        parts.append(P(f'xleg{i}', 'body', (sx * 5.8, attach_y, z), (0, fan, t_ang), [C(-0.9, 0, -0.9, 1.8, t_len, 1.8, 'creeper', 'infected')]))
        parts.append(P(f'xshin{i}', f'xleg{i}', (0, t_len, 0), (0, 0, s_ang - t_ang), [C(-0.7, 0, -0.7, 1.4, s_len, 1.4, 'flesh', 'veins')]))
    return parts


def hydra():
    """Partes extra de la Hydra de la Colmena del End, en el espacio del modelo vanilla del dragón (cabeza hacia -z).
    Un pecho de carne al frente del torso del que salen, junto al cuello original, dos cuellos más con cabezas
    del mismo tamaño que la vanilla; y dos pares de alas más, detrás de las originales."""
    parts = []
    # Pecho: masa de carne que une los tres cuellos al frente del torso
    parts.append(P('chest', '', (0, 16, -9), (0, 0, 0), [C(-17, -9, -5, 34, 16, 8, 'hydra', 'veins'), C(-12, -11, -3, 24, 3, 5, 'hydrared', 'veins')]))
    for side, sx in (('l', 1), ('r', -1)):
        parts.append(P(f'collar_{side}', 'chest', (sx * 11, 0, -5), (0, 0, 0), [C(-6.5, -6.5, -3, 13, 13, 4, 'hydrared', 'veins')]))
        prev = f'neck_{side}0'
        parts.append(P(prev, f'collar_{side}', (0, 0, -2), (-0.45, -sx * 0.5, 0), [C(-5, -5, -10, 10, 10, 10, 'hydra', 'veins'), C(-1, -8, -7, 2, 3, 5, 'bone')]))
        for i in range(1, 5):
            n = f'neck_{side}{i}'
            parts.append(P(n, prev, (0, 0, -10), (0.05, sx * 0.07, 0), [C(-5, -5, -10, 10, 10, 10, 'hydra' if i % 2 else 'hydrared', 'veins'), C(-1, -8, -7, 2, 3, 5, 'bone')]))
            prev = n
        h = f'head_{side}'
        parts.append(P(h, prev, (0, 0, -10), (0.3, sx * 0.12, 0), [C(-8, -8, -16, 16, 14, 16, 'hydra', 'veins'), C(-6, -3, -32, 12, 5, 16, 'hydrared')]))
        parts.append(P(f'jaw_{side}', h, (0, 6, -16), (0.15, 0, 0), [C(-6, 0, -16, 12, 4, 16, 'hydrared', 'teeth')]))
        for ex in (-1, 1):
            parts.append(P(f'eye_{side}{"a" if ex < 0 else "b"}', h, (ex * 8, -3, -12), (0, 0, 0), [C(-0.6 if ex < 0 else -0.4, -1.5, -2, 1, 3, 4, 'gold')]))
            parts.append(P(f'horn_{side}{"a" if ex < 0 else "b"}', h, (ex * 5, -8, -2), (0.5, 0, ex * 0.3), [C(-1.2, -9, -1.2, 2.4, 9, 2.4, 'gold')]))
    # Dos pares de alas más, un poco más chicas, a lo largo del lomo
    for k, (z, length, depth) in enumerate(((22, 46, 42), (38, 36, 32))):
        for side, sx in (('l', 1), ('r', -1)):
            x0 = 0 if sx > 0 else -length
            parts.append(P(f'wing{k}_{side}', '', (sx * 12, 8, z), (0, 0, 0),
                           [C(x0, -3, -3, length, 6, 6, 'hydrared'), C(x0, 0, 2, length, 0.5, depth, 'membrane2', 'veins')]))
    return parts


MODELS = {
    'rastrero': (rastrero, (128, 64)),
    'bruto': (bruto, (128, 128)),
    'escupidor': (escupidor, (128, 64)),
    'alado': (alado, (128, 64)),
    'reina': (reina, (256, 256)),
    'nodo': (nodo, (128, 128)),
    'creeper_monstruo': (creeper_monstruo, (256, 512)),
    'hydra': (hydra, (256, 512)),
}

# Modelos que reusan la geometría de otro con otra paleta
VARIANTS = {
    'recolector': ('rastrero', {'chitin': 'fur', 'flesh': 'sac', 'bone': 'bone', 'eye': 'eye'}),
    'carronero': ('escupidor', {'sac': 'flesh', 'chitin': 'skin', 'flesh': 'fur'}),
}


# Piezas sueltas para deformar a los infectados vanilla (una por ModelPart, con el pivote en la base).
PIECES = {
    'tent_a': C(-1, -6, -1, 2, 6, 2, 'flesh', 'veins'),
    'tent_b': C(-0.75, -5, -0.75, 1.5, 5, 1.5, 'flesh', 'veins'),
    'tent_c': C(-0.5, -4, -0.5, 1, 4, 1, 'cavity'),
    'tumor': C(-2, -2, -2, 4, 4, 4, 'sac', 'pustules'),
    'tumor_s': C(-1.5, -1.5, -1.5, 3, 3, 3, 'flesh', 'pustule'),
    'jaw': C(-2, 0, -3, 4, 1, 3, 'flesh', 'teeth'),
    'tooth': C(-0.3, 0, -0.3, 0.6, 1.4, 0.6, 'bone'),
    'eye': C(-1, -1, -2, 2, 2, 2, 'eye', 'iris'),
    'spike': C(-0.5, -4, -0.5, 1, 4, 1, 'bone'),
    'rib': C(-3, -0.4, -0.4, 6, 0.8, 0.8, 'bone'),
    'petal': C(-2, -6, -0.3, 4, 6, 0.6, 'flesh', 'tendons'),
    'bone_leg': C(-0.4, 0, -0.4, 0.8, 7, 0.8, 'bone'),
    'neck': C(-1, -6, -1, 2, 6, 2, 'skin', 'veins'),
    'sheath': C(-2.3, 0, -2.3, 4.6, 6, 4.6, 'flesh', 'veins'),
    'fill': C(-3, -4, -1.5, 6, 7, 3, 'flesh', 'veins'),
    'belly': C(-3, -1, -0.5, 6, 2, 1, 'cavity', 'teeth'),
    'cavity': C(-2, -2, -0.2, 4, 4, 0.4, 'cavity', 'veins'),
    'munon': C(-2, -0.6, -2, 4, 2.2, 4, 'cavity', 'veins'),
    'hueso': C(-0.7, -0.5, -0.7, 1.4, 3.6, 1.4, 'bone'),
}
PIECES_SIZE = (64, 64)


def net(c):
    x, y, z, w, h, d = c[:6]
    W, H, D = math.ceil(w), math.ceil(h), math.ceil(d)
    return 2 * (W + D), D + H


def pack(parts, size):
    """Empaqueta las redes UV de todos los cubos en estantes. Devuelve {(parte, índice): (u, v)}."""
    items = []
    for p in parts:
        for i, c in enumerate(p[4]):
            nw, nh = net(c)
            items.append((nh, nw, p[0], i))
    items.sort(key=lambda t: (-t[0], -t[1]))
    W, H = size
    x = y = shelf = 0
    out = {}
    for nh, nw, name, i in items:
        if x + nw > W:
            x, y, shelf = 0, y + shelf, 0
        if y + nh > H or nw > W:
            raise SystemExit(f'No caben los cubos del modelo en {size} (pieza {name})')
        out[(name, i)] = (x, y)
        x += nw
        shelf = max(shelf, nh)
    return out


def fmt(v):
    s = f'{v:.4f}'.rstrip('0').rstrip('.')
    return (s if s not in ('-0', '') else '0') + 'f'


def java():
    lines = ['package com.draxer.parasitafilia.client;', '',
             'import net.minecraft.client.model.geom.ModelPart;',
             'import net.minecraft.client.model.geom.PartPose;',
             'import net.minecraft.client.model.geom.builders.CubeDeformation;',
             'import net.minecraft.client.model.geom.builders.CubeListBuilder;',
             'import net.minecraft.client.model.geom.builders.LayerDefinition;',
             'import net.minecraft.client.model.geom.builders.MeshDefinition;',
             'import net.minecraft.client.model.geom.builders.PartDefinition;', '',
             '/** Generado por tools/modelos.py: no editar a mano. Geometría de los modelos grotescos (0.8.0). */',
             'final class MeshesG {']
    for name, (fn, size) in MODELS.items():
        parts = fn()
        uv = pack(parts, size)
        lines.append(f'    static ModelPart {name}() {{')
        lines.append('        var mesh = new MeshDefinition();')
        lines.append('        java.util.Map<String, PartDefinition> p = new java.util.HashMap<>();')
        lines.append('        p.put("", mesh.getRoot());')
        for (pn, parent, off, rot, cubes) in parts:
            b = 'CubeListBuilder.create()'
            for i, c in enumerate(cubes):
                u, v = uv[(pn, i)]
                x, y, z, w, h, d, mat, deco, grow = c
                b += f'.texOffs({u}, {v}).addBox({fmt(x)}, {fmt(y)}, {fmt(z)}, {fmt(w)}, {fmt(h)}, {fmt(d)}, new CubeDeformation({fmt(grow)}))'
            pose = f'PartPose.offsetAndRotation({fmt(off[0])}, {fmt(off[1])}, {fmt(off[2])}, {fmt(rot[0])}, {fmt(rot[1])}, {fmt(rot[2])})'
            lines.append(f'        p.put("{pn}", p.get("{parent or ""}").addOrReplaceChild("{pn}", {b}, {pose}));')
        lines.append(f'        return LayerDefinition.create(mesh, {size[0]}, {size[1]}).bakeRoot();')
        lines.append('    }')
        lines.append('')
    parts = [P(k, None, (0, 0, 0), (0, 0, 0), [c]) for k, c in PIECES.items()]
    uv = pack(parts, PIECES_SIZE)
    lines.append('    /** Pieza suelta (un cubo) para las deformaciones de los infectados vanilla. */')
    lines.append('    static ModelPart piece(String name) {')
    lines.append('        var mesh = new MeshDefinition();')
    lines.append('        var b = switch (name) {')
    for k, c in PIECES.items():
        u, v = uv[(k, 0)]
        x, y, z, w, h, d, mat, deco, grow = c
        lines.append(f'            case "{k}" -> CubeListBuilder.create().texOffs({u}, {v}).addBox({fmt(x)}, {fmt(y)}, {fmt(z)}, {fmt(w)}, {fmt(h)}, {fmt(d)});')
    lines.append('            default -> throw new IllegalArgumentException(name);')
    lines.append('        };')
    lines.append('        mesh.getRoot().addOrReplaceChild("p", b, PartPose.ZERO);')
    lines.append(f'        return LayerDefinition.create(mesh, {PIECES_SIZE[0]}, {PIECES_SIZE[1]}).bakeRoot().getChild("p");')
    lines.append('    }')
    lines.append('')
    lines.append('    private MeshesG() {}')
    lines.append('}')
    return '\n'.join(lines) + '\n'


def pieces_layout():
    parts = [P(k, None, (0, 0, 0), (0, 0, 0), [c]) for k, c in PIECES.items()]
    uv = pack(parts, PIECES_SIZE)
    return PIECES_SIZE, [(uv[(k, 0)][0], uv[(k, 0)][1], c[3], c[4], c[5], c[6], c[7]) for k, c in PIECES.items()]


def layout(name):
    """[(u, v, w, h, d, material, deco)] para pintar la textura del modelo `name` (incluye variantes)."""
    if name == 'deformaciones': return pieces_layout()
    remap = {}
    base = name
    if name in VARIANTS:
        base, remap = VARIANTS[name]
    fn, size = MODELS[base]
    parts = fn()
    uv = pack(parts, size)
    out = []
    for (pn, parent, off, rot, cubes) in parts:
        for i, c in enumerate(cubes):
            u, v = uv[(pn, i)]
            x, y, z, w, h, d, mat, deco, grow = c
            out.append((u, v, w, h, d, remap.get(mat, mat), deco))
    return size, out


if __name__ == '__main__':
    import sys
    path = 'src/main/java/com/draxer/parasitafilia/client/MeshesG.java'
    open(path, 'w', encoding='utf-8').write(java())
    print('MeshesG.java generado:', ', '.join(MODELS))
