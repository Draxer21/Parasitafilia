"""Genera los JSON de recursos (modelos, idiomas, loot, recetas, spawns) de Parasitafilia.
Uso: python3 tools/gen_data.py  (desde la raíz del repo)"""
import json, os, sys
sys.path.insert(0, os.path.dirname(__file__))
from infected_names import NAMES
M = 'parasitafilia'
A = f'src/main/resources/assets/{M}'
D = f'src/main/resources/data/{M}'

def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8') as f:
        json.dump(obj, f, indent=2, ensure_ascii=False); f.write('\n')

NO_VANILLA_EGG = {'giant', 'illusioner'}
MOBS = ['rastrero', 'asimilado_humano', 'asimilado_bestia', 'escupidor', 'bruto']
ITEMS = ['carne_parasitaria', 'glandula_acida', 'quitina', 'nucleo_evolutivo', 'vacuna'] + [m + '_spawn_egg' for m in MOBS]

for it in ITEMS:
    w(f'{A}/items/{it}.json', {'model': {'type': 'minecraft:model', 'model': f'{M}:item/{it}'}})
    w(f'{A}/models/item/{it}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{M}:item/{it}'}})
for mob in NAMES:
    it = f'infectado_{mob}_spawn_egg'
    w(f'{A}/items/{it}.json', {'model': {'type': 'minecraft:model', 'model': f'{M}:item/{it}'}})
    base = f'minecraft:item/{mob}_spawn_egg' if mob not in NO_VANILLA_EGG else f'{M}:item/huevo_infectado_base'
    w(f'{A}/models/item/{it}.json', {'parent': 'minecraft:item/generated',
        'textures': {'layer0': base, 'layer1': f'{M}:item/infeccion_huevo'}})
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
TANKS = {'camel', 'camel_husk', 'polar_bear', 'sniffer', 'iron_golem', 'ravager', 'warden', 'hoglin', 'zoglin', 'giant', 'creaking', 'piglin_brute', 'elder_guardian'}
for mob in NAMES:
    pools = [{'rolls': 1, 'entries': [{'type': 'minecraft:loot_table', 'value': f'minecraft:entities/{mob}'}]},
             drop(f'{M}:carne_parasitaria', 0, 2)]
    if mob in ('wither', 'ender_dragon'):
        pools.append({'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': f'{M}:nucleo_evolutivo',
            'functions': [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': 3, 'max': 6}}]}]})
        pools.append({'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': f'{M}:quitina',
            'functions': [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': 8, 'max': 16}}]}]})
        if mob == 'ender_dragon':
            pools.append({'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'minecraft:dragon_breath',
                'functions': [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': 2, 'max': 5}}]}]})
    elif mob in TANKS:
        pools += [drop(f'{M}:quitina', 1, 3), drop(f'{M}:nucleo_evolutivo', 1, 1, 0.2)]
    else:
        pools += [drop(f'{M}:nucleo_evolutivo', 1, 1, 0.03)]
    w(f'{D}/loot_table/entities/infectado_{mob}.json', {'type': 'minecraft:entity', 'pools': pools})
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
def spawns(name, biomes, entries):
    w(f'{D}/neoforge/biome_modifier/{name}.json', {'type': 'neoforge:add_spawns', 'biomes': biomes, 'spawners': [
        {'type': f'{M}:{t}', 'weight': wt, 'minCount': lo, 'maxCount': hi} for t, wt, lo, hi in entries]})
spawns('parasitos', '#minecraft:is_overworld', [
    ('rastrero', 40, 1, 3), ('escupidor', 15, 1, 1), ('bruto', 5, 1, 1),
    ('infectado_zombie', 20, 1, 3), ('infectado_skeleton', 10, 1, 2), ('infectado_spider', 10, 1, 2),
    ('infectado_creeper', 8, 1, 1), ('infectado_cow', 8, 1, 2), ('infectado_pig', 6, 1, 2), ('infectado_sheep', 6, 1, 2),
    ('infectado_chicken', 5, 1, 3), ('infectado_wolf', 5, 1, 3), ('infectado_villager', 5, 1, 2), ('infectado_horse', 3, 1, 1),
    ('infectado_enderman', 3, 1, 1), ('infectado_witch', 3, 1, 1), ('infectado_pillager', 3, 1, 2), ('infectado_iron_golem', 2, 1, 1)])
spawns('parasitos_oceano', '#minecraft:is_ocean', [
    ('infectado_drowned', 15, 1, 2), ('infectado_squid', 10, 1, 3), ('infectado_cod', 10, 2, 4),
    ('infectado_salmon', 6, 2, 3), ('infectado_dolphin', 3, 1, 2), ('infectado_guardian', 3, 1, 1)])
spawns('parasitos_nether', '#minecraft:is_nether', [
    ('infectado_zombified_piglin', 15, 1, 3), ('infectado_piglin', 10, 1, 2), ('infectado_hoglin', 6, 1, 2),
    ('infectado_magma_cube', 6, 1, 2), ('infectado_wither_skeleton', 4, 1, 1), ('infectado_strider', 4, 1, 1)])
spawns('parasitos_end', '#minecraft:is_end', [('infectado_enderman', 20, 1, 3), ('infectado_endermite', 10, 1, 3)])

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
for mob, (es, g, en) in NAMES.items():
    adj = 'infectada' if g == 'f' else 'infectado'
    ES[f'entity.parasitafilia.infectado_{mob}'] = f'{es} {adj}'
    EN[f'entity.parasitafilia.infectado_{mob}'] = f'Infected {en}'
    ES[f'item.parasitafilia.infectado_{mob}_spawn_egg'] = f'Huevo de {es[0].lower() + es[1:] if es.split()[0].lower() in ("vaca","oveja","gallina","abeja","araña","rana","cabra","llama","mula","tortuga","bruja","lepisma","champiñaca") else es} {adj}'
    EN[f'item.parasitafilia.infectado_{mob}_spawn_egg'] = f'Infected {en} Spawn Egg'
ES.update({'parasitafilia.boss.risen': '☣ ¡%s se levanta infectado por los parásitos!', 'parasitafilia.boss.defeated': '%s ha caído. La colmena retrocede.'})
EN.update({'parasitafilia.boss.risen': '☣ %s rises again, infested by parasites!', 'parasitafilia.boss.defeated': '%s has fallen. The hive recoils.'})
for mob in MOBS:
    ES[f'item.parasitafilia.{mob}_spawn_egg'] = 'Huevo de ' + ES[f'entity.parasitafilia.{mob}'].lower()
    EN[f'item.parasitafilia.{mob}_spawn_egg'] = EN[f'entity.parasitafilia.{mob}'] + ' Spawn Egg'
w(f'{A}/lang/es_cl.json', ES); w(f'{A}/lang/es_es.json', ES); w(f'{A}/lang/es_mx.json', ES); w(f'{A}/lang/en_us.json', EN)
print('ok')
