"""Sintetiza los sonidos propios de Parasitafilia (.ogg) con numpy + ffmpeg.
Uso: python3 tools/gen_sounds.py (desde la raíz del repo)"""
import json, os, subprocess, tempfile, wave
import numpy as np

SR = 22050
OUT = 'src/main/resources/assets/parasitafilia/sounds'
rng = np.random.default_rng(7)

def t(sec): return np.linspace(0, sec, int(SR * sec), endpoint=False)
def env(n, a=0.02, r=0.3):
    e = np.ones(n); na, nr = int(SR * a), int(SR * r)
    e[:na] = np.linspace(0, 1, na); e[-nr:] *= np.linspace(1, 0, nr); return e
def lowpass(x, k): return np.convolve(x, np.ones(k) / k, mode='same')
def norm(x, peak=0.8): return x / (np.max(np.abs(x)) + 1e-9) * peak

def chirrido(v):
    tt = t(0.45); f = 2400 + 900 * np.sin(2 * np.pi * (14 + v * 3) * tt)
    clicks = (rng.random(len(tt)) < 0.02) * rng.normal(0, 1, len(tt))
    x = np.sin(2 * np.pi * np.cumsum(f) / SR) * (0.5 + 0.5 * np.sin(2 * np.pi * 30 * tt)) + clicks
    return x * env(len(tt), 0.01, 0.15)

def grunido(v):
    tt = t(0.9 + v * 0.2); f0 = 70 + v * 12
    x = sum(np.sin(2 * np.pi * f0 * k * tt + rng.random()) / k for k in range(1, 7))
    x *= 1 + 0.6 * np.sin(2 * np.pi * (6 + v) * tt)
    x += lowpass(rng.normal(0, 0.6, len(tt)), 8)
    return np.tanh(2.5 * x) * env(len(tt), 0.08, 0.4)

def dolor(v):
    tt = t(0.35); f = 420 - 300 * tt / 0.35 + v * 40
    x = np.sign(np.sin(2 * np.pi * np.cumsum(f) / SR)) * 0.5 + lowpass(rng.normal(0, 0.5, len(tt)), 4)
    return x * env(len(tt), 0.005, 0.2)

def muerte(v):
    tt = t(1.4); f = 220 * np.exp(-tt * 1.6) + 40
    x = np.sin(2 * np.pi * np.cumsum(f) / SR) + lowpass(rng.normal(0, 0.8, len(tt)), 20) * np.exp(-tt)
    gurgle = np.sin(2 * np.pi * 9 * tt) > 0.3
    return np.tanh(2 * x) * (0.6 + 0.4 * gurgle) * env(len(tt), 0.01, 0.6)

def escupitajo(v):
    tt = t(0.4); noise = rng.normal(0, 1, len(tt))
    x = lowpass(noise, 3 + v) * np.exp(-tt * 9) + np.sin(2 * np.pi * (300 - 500 * tt) * tt) * np.exp(-tt * 12) * 0.6
    return x * env(len(tt), 0.003, 0.1)

def estallido(v):
    tt = t(1.0); noise = rng.normal(0, 1, len(tt))
    boom = np.sin(2 * np.pi * 55 * tt) * np.exp(-tt * 5)
    splat = lowpass(noise, 12) * np.exp(-tt * 3)
    drips = (rng.random(len(tt)) < 0.003) * np.exp(-tt * 2) * 3
    return np.tanh(2 * (boom + splat + drips)) * env(len(tt), 0.002, 0.4)

def latido(v):
    tt = t(1.2); x = np.zeros(len(tt))
    for start in (0.0, 0.28):
        i = int(start * SR); seg = t(0.25)
        beat = np.sin(2 * np.pi * (48 + v * 4) * seg) * np.exp(-seg * 14)
        x[i:i + len(seg)] += beat[:len(x) - i]
    x += lowpass(rng.normal(0, 0.15, len(tt)), 40) * 0.5
    return np.tanh(3 * x)

def susurro(v):
    tt = t(2.2); noise = rng.normal(0, 1, len(tt))
    formant = sum(np.sin(2 * np.pi * f * tt) for f in (700 + v * 60, 1150, 2400))
    syll = (np.sin(2 * np.pi * (3.5 + v * 0.4) * tt) > -0.1).astype(float)
    x = lowpass(noise, 3) * (0.4 + 0.6 * np.abs(formant) / 3) * lowpass(syll, 400)
    return x * env(len(tt), 0.3, 0.8)

def ambiente(v):
    tt = t(8.0)
    drone = sum(np.sin(2 * np.pi * f * tt + rng.random() * 6) for f in (41, 61.5, 82.3, 123))
    drone *= 0.6 + 0.4 * np.sin(2 * np.pi * 0.15 * tt)
    wet = lowpass(rng.normal(0, 1, len(tt)), 60) * 2
    clicks = (rng.random(len(tt)) < 0.0006) * rng.normal(0, 4, len(tt))
    return (drone * 0.5 + wet + lowpass(clicks, 2)) * env(len(tt), 1.5, 2.0)

def rugido(v):
    tt = t(2.6); f0 = 52 + 8 * np.sin(2 * np.pi * 0.8 * tt)
    x = sum(np.sin(2 * np.pi * f0 * k * tt) / k ** 0.7 for k in range(1, 12))
    x += lowpass(rng.normal(0, 1.5, len(tt)), 5) * (0.5 + 0.5 * np.sin(2 * np.pi * 11 * tt))
    shriek = np.sin(2 * np.pi * np.cumsum(900 + 400 * np.sin(2 * np.pi * 2 * tt)) / SR) * 0.4 * (tt > 0.6)
    return np.tanh(1.8 * (x + shriek)) * env(len(tt), 0.15, 0.9)

SOUNDS = {
    'parasito.chirrido': (chirrido, 3), 'parasito.grunido': (grunido, 3), 'parasito.dolor': (dolor, 2),
    'parasito.muerte': (muerte, 2), 'parasito.escupitajo': (escupitajo, 2), 'parasito.estallido': (estallido, 1),
    'colmena.latido': (latido, 2), 'colmena.susurro': (susurro, 3), 'colmena.ambiente': (ambiente, 2), 'reina.rugido': (rugido, 2),
}
SUBTITLES = {
    'parasito.chirrido': 'Parásito chirría', 'parasito.grunido': 'Parásito gruñe', 'parasito.dolor': 'Parásito herido',
    'parasito.muerte': 'Parásito muere', 'parasito.escupitajo': 'Escupitajo de ácido', 'parasito.estallido': 'Estallido de carne',
    'colmena.latido': 'Latido de la colmena', 'colmena.susurro': 'Susurros de la colmena', 'colmena.ambiente': 'Zumbido de la colmena',
    'reina.rugido': 'La Reina ruge',
}

os.makedirs(OUT, exist_ok=True)
index = {}
for name, (fn, variants) in SOUNDS.items():
    files = []
    for v in range(variants):
        x = norm(fn(v)).astype(np.float32)
        pcm = (x * 32767).astype(np.int16)
        fname = f'{name.replace(".", "_")}_{v + 1}'
        with tempfile.NamedTemporaryFile(suffix='.wav', delete=False) as tmp:
            with wave.open(tmp.name, 'wb') as wf:
                wf.setnchannels(1); wf.setsampwidth(2); wf.setframerate(SR); wf.writeframes(pcm.tobytes())
            subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-i', tmp.name, '-c:a', 'libvorbis', '-q:a', '4', f'{OUT}/{fname}.ogg'], check=True)
            os.unlink(tmp.name)
        files.append(f'parasitafilia:{fname}')
    index[name] = {'sounds': files, 'subtitle': f'subtitles.parasitafilia.{name}'}
with open('src/main/resources/assets/parasitafilia/sounds.json', 'w', encoding='utf-8') as f:
    json.dump(index, f, indent=2, ensure_ascii=False)
for lang in ('es_cl', 'es_es', 'es_mx', 'en_us'):
    path = f'src/main/resources/assets/parasitafilia/lang/{lang}.json'
    data = json.load(open(path, encoding='utf-8'))
    for k, v in SUBTITLES.items(): data[f'subtitles.parasitafilia.{k}'] = v
    json.dump(data, open(path, 'w', encoding='utf-8'), indent=2, ensure_ascii=False)
print('sonidos ok', sum(v for _, v in SOUNDS.values()))
