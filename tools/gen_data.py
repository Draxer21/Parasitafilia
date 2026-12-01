"""Genera los JSON de recursos (modelos, idiomas, loot, recetas, spawns) de Parasitafilia.
Uso: python3 tools/gen_data.py  (desde la raíz del repo)"""
import json, os
M = 'parasitafilia'
A = f'src/main/resources/assets/{M}'
D = f'src/main/resources/data/{M}'

def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8') as f:
        json.dump(obj, f, indent=2, ensure_ascii=False); f.write('\n')

MOBS = ['rastrero', 'asimilado_humano', 'asimilado_bestia', 'escupidor', 'bruto']
ITEMS = ['carne_parasitaria', 'glandula_acida', 'quitina', 'nucleo_evolutivo', 'vacuna'] + [m + '_spawn_egg' for m in MOBS]

for it in ITEMS:
    w(f'{A}/items/{it}.json', {'model': {'type': 'minecraft:model', 'model': f'{M}:item/{it}'}})
    w(f'{A}/models/item/{it}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{M}:item/{it}'}})
w(f'{A}/items/biomasa.json', {'model': {'type': 'minecraft:model', 'model': f'{M}:block/biomasa'}})
w(f'{A}/blockstates/biomasa.json', {'variants': {'': {'model': f'{M}:block/biomasa'}}})
w(f'{A}/models/block/biomasa.json', {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'{M}:block/biomasa'}})

# --- Loot ---
def drop(name, lo, hi, chance=None, looting=True):
    e = {'type': 'minecraft:item', 'name': name, 'functions': [
        {'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': lo, 'max': hi}}]}
    if looting:
        e['functions'].append({'function': 'minecraft:enchanted_count_increase', 'enchantment': 'minecraft:looting',
                               'count': {'type': 'minecraft:uniform', 'min': 0, 'max': 1}})
    pool = {'rolls': 1, 'entries': [e]}
    if chance is not None:
        pool['conditions'] = [{'condition': 'minecraft:killed_by_player'},
                              {'condition': 'minecraft:random_chance', 'chance': chance}]
    return pool

LOOT = {
    'rastrero': [drop(f'{M}:carne_parasitaria', 0, 1), drop(f'{M}:quitina', 0, 1)],
    'asimilado_humano': [drop(f'{M}:carne_parasitaria', 1, 2), drop('minecraft:rotten_flesh', 0, 2), drop(f'{M}:nucleo_evolutivo', 1, 1, 0.04)],
    'asimilado_bestia': [drop(f'{M}:carne_parasitaria', 1, 3), drop('minecraft:bone', 0, 2), drop(f'{M}:nucleo_evolutivo', 1, 1, 0.04)],
    'escupidor': [drop(f'{M}:glandula_acida', 1, 2), drop(f'{M}:carne_parasitaria', 0, 1), drop(f'{M}:nucleo_evolutivo', 1, 1, 0.08)],
    'bruto': [drop(f'{M}:quitina', 2, 5), drop(f'{M}:carne_parasitaria', 2, 4), drop(f'{M}:nucleo_evolutivo', 1, 1, 0.35)],
}
for mob, pools in LOOT.items():
    w(f'{D}/loot_table/entities/{mob}.json', {'type': 'minecraft:entity', 'pools': pools})
w(f'{D}/loot_table/blocks/biomasa.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1,
    'conditions': [{'condition': 'minecraft:survives_explosion'}],
    'entries': [{'type': 'minecraft:alternatives', 'children': [
        {'type': 'minecraft:item', 'name': f'{M}:biomasa', 'conditions': [{'condition': 'minecraft:match_tool', 'predicate': {
            'predicates': {'minecraft:enchantments': [{'enchantments': 'minecraft:silk_touch', 'levels': {'min': 1}}]}}}]},
        {'type': 'minecraft:item', 'name': f'{M}:carne_parasitaria', 'conditions': [{'condition': 'minecraft:random_chance', 'chance': 0.3}]}]}]}]})

# --- Recetas ---
w(f'{D}/recipe/vacuna.json', {'type': 'minecraft:crafting_shaped', 'category': 'misc',
    'pattern': [' G ', 'NBN', ' I '],
    'key': {'G': f'{M}:glandula_acida', 'N': 'minecraft:nether_wart', 'B': 'minecraft:glass_bottle', 'I': 'minecraft:iron_nugget'},
    'result': {'id': f'{M}:vacuna', 'count': 2}})
w(f'{D}/recipe/quitina_a_cuero.json', {'type': 'minecraft:crafting_shapeless', 'category': 'misc',
    'ingredients': [f'{M}:quitina', f'{M}:quitina', f'{M}:carne_parasitaria'], 'result': {'id': 'minecraft:leather'}})
w(f'{D}/recipe/carne_cocinada.json', {'type': 'minecraft:smelting', 'category': 'food',
    'ingredient': f'{M}:carne_parasitaria', 'result': {'id': 'minecraft:rotten_flesh'}, 'experience': 0.1, 'cookingtime': 200})

# --- Aparición natural (las fases controlan qué aparece en realidad) ---
w(f'{D}/neoforge/biome_modifier/parasitos.json', {'type': 'neoforge:add_spawns', 'biomes': '#minecraft:is_overworld', 'spawners': [
    {'type': f'{M}:rastrero', 'weight': 45, 'minCount': 1, 'maxCount': 3},
    {'type': f'{M}:asimilado_humano', 'weight': 25, 'minCount': 1, 'maxCount': 2},
    {'type': f'{M}:asimilado_bestia', 'weight': 20, 'minCount': 1, 'maxCount': 2},
    {'type': f'{M}:escupidor', 'weight': 18, 'minCount': 1, 'maxCount': 1},
    {'type': f'{M}:bruto', 'weight': 6, 'minCount': 1, 'maxCount': 1}]})

# --- Idiomas ---
ES = {
    'entity.parasitafilia.rastrero': 'Rastrero', 'entity.parasitafilia.asimilado_humano': 'Asimilado',
    'entity.parasitafilia.asimilado_bestia': 'Bestia asimilada', 'entity.parasitafilia.escupidor': 'Escupidor',
    'entity.parasitafilia.bruto': 'Bruto', 'entity.parasitafilia.acido': 'Ácido parasitario',
    'entity.parasitafilia.asimilado_de': 'Asimilado (%s)',
    'item.parasitafilia.carne_parasitaria': 'Carne parasitaria', 'item.parasitafilia.glandula_acida': 'Glándula ácida',
    'item.parasitafilia.quitina': 'Placa de quitina', 'item.parasitafilia.nucleo_evolutivo': 'Núcleo evolutivo',
    'item.parasitafilia.vacuna': 'Vacuna antiparasitaria',
    'item.parasitafilia.vacuna.cured': 'El contagio retrocede...', 'item.parasitafilia.vacuna.used': 'Te sientes protegido contra el contagio',
    'block.parasitafilia.biomasa': 'Biomasa parasitaria', 'effect.parasitafilia.contagio': 'Contagio',
    'parasitafilia.phase.reached': '☣ Los parásitos alcanzaron la fase %s: %s',
    'parasitafilia.phase.0': 'Latencia', 'parasitafilia.phase.1': 'Brote', 'parasitafilia.phase.2': 'Propagación',
    'parasitafilia.phase.3': 'Mutación', 'parasitafilia.phase.4': 'Colmena', 'parasitafilia.phase.5': 'Apocalipsis',
    'parasitafilia.command.status': 'Fase %s (%s) — %s / %s puntos de evolución',
    'parasitafilia.command.points': 'Puntos de evolución: %s',
}
EN = {
    'entity.parasitafilia.rastrero': 'Crawler', 'entity.parasitafilia.asimilado_humano': 'Assimilated',
    'entity.parasitafilia.asimilado_bestia': 'Assimilated Beast', 'entity.parasitafilia.escupidor': 'Spitter',
    'entity.parasitafilia.bruto': 'Brute', 'entity.parasitafilia.acido': 'Parasitic Acid',
    'entity.parasitafilia.asimilado_de': 'Assimilated (%s)',
    'item.parasitafilia.carne_parasitaria': 'Parasitic Flesh', 'item.parasitafilia.glandula_acida': 'Acid Gland',
    'item.parasitafilia.quitina': 'Chitin Plate', 'item.parasitafilia.nucleo_evolutivo': 'Evolution Core',
    'item.parasitafilia.vacuna': 'Antiparasitic Vaccine',
    'item.parasitafilia.vacuna.cured': 'The infection recedes...', 'item.parasitafilia.vacuna.used': 'You feel protected from infection',
    'block.parasitafilia.biomasa': 'Parasitic Biomass', 'effect.parasitafilia.contagio': 'Infection',
    'parasitafilia.phase.reached': '☣ The parasites reached phase %s: %s',
    'parasitafilia.phase.0': 'Dormancy', 'parasitafilia.phase.1': 'Outbreak', 'parasitafilia.phase.2': 'Spread',
    'parasitafilia.phase.3': 'Mutation', 'parasitafilia.phase.4': 'Hive', 'parasitafilia.phase.5': 'Apocalypse',
    'parasitafilia.command.status': 'Phase %s (%s) — %s / %s evolution points',
    'parasitafilia.command.points': 'Evolution points: %s',
}
for mob in MOBS:
    ES[f'item.parasitafilia.{mob}_spawn_egg'] = 'Huevo de ' + ES[f'entity.parasitafilia.{mob}'].lower()
    EN[f'item.parasitafilia.{mob}_spawn_egg'] = EN[f'entity.parasitafilia.{mob}'] + ' Spawn Egg'
w(f'{A}/lang/es_cl.json', ES); w(f'{A}/lang/es_es.json', ES); w(f'{A}/lang/es_mx.json', ES); w(f'{A}/lang/en_us.json', EN)
print('ok')
