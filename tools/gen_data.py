"""Genera los JSON de recursos (modelos, idiomas, loot, recetas, spawns) de Parasitafilia.
Uso: python3 tools/gen_data.py  (desde la raíz del repo)"""
import json, os, sys
sys.path.insert(0, os.path.dirname(__file__))
from infected_names import NAMES
M = 'parasitafilia'
A = f'src/main/resources/assets/{M}'
D = f'src/main/resources/data/{M}'
V = 'src/main/resources/data/minecraft'  # etiquetas vanilla (herramientas, puestos de trabajo)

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

# ===================== Etapa 3 =====================
NEW_MOBS = ['nodo', 'alado', 'emboscador', 'fusionado', 'reina']
GEN = ['muestra_parasitaria', 'bomba_incendiaria', 'vacuna_ii', 'vacuna_iii', 'casco_quitina', 'peto_quitina',
       'grebas_quitina', 'botas_quitina'] + [m + '_spawn_egg' for m in NEW_MOBS]
HAND = ['espada_quitina', 'hacha_quitina', 'lanzallamas']
for it in GEN + HAND:
    w(f'{A}/items/{it}.json', {'model': {'type': 'minecraft:model', 'model': f'{M}:item/{it}'}})
    w(f'{A}/models/item/{it}.json', {'parent': 'minecraft:item/handheld' if it in HAND else 'minecraft:item/generated',
                                     'textures': {'layer0': f'{M}:item/{it}'}})

# Bloques
w(f'{A}/blockstates/sensor_infeccion.json', {'variants': {f'power={i}': {'model': f'{M}:block/sensor_infeccion' + ('_on' if i else '')} for i in range(16)}})
for n in ('sensor_infeccion', 'sensor_infeccion_on', 'purificador'):
    w(f'{A}/models/block/{n}.json', {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'{M}:block/{n}'}})
w(f'{A}/blockstates/purificador.json', {'variants': {'': {'model': f'{M}:block/purificador'}}})
w(f'{A}/blockstates/laboratorio.json', {'variants': {'': {'model': f'{M}:block/laboratorio'}}})
w(f'{A}/models/block/laboratorio.json', {'parent': 'minecraft:block/cube_bottom_top', 'textures': {
    'top': f'{M}:block/laboratorio_top', 'bottom': 'minecraft:block/oak_planks', 'side': f'{M}:block/laboratorio_side'}})
for n in ('sensor_infeccion', 'purificador', 'laboratorio'):
    w(f'{A}/items/{n}.json', {'model': {'type': 'minecraft:model', 'model': f'{M}:block/{n}'}})
    w(f'{D}/loot_table/blocks/{n}.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1,
        'conditions': [{'condition': 'minecraft:survives_explosion'}], 'entries': [{'type': 'minecraft:item', 'name': f'{M}:{n}'}]}]})
w(f'{V}/tags/block/mineable/pickaxe.json', {'values': [f'{M}:sensor_infeccion', f'{M}:purificador']})
w(f'{V}/tags/block/mineable/axe.json', {'values': [f'{M}:laboratorio']})
w(f'{V}/tags/block/mineable/shovel.json', {'values': [f'{M}:biomasa']})

# Equipo
w(f'{A}/equipment/quitina.json', {'layers': {'humanoid': [{'texture': f'{M}:quitina'}], 'humanoid_leggings': [{'texture': f'{M}:quitina'}]}})
w(f'{D}/tags/item/repara_quitina.json', {'values': [f'{M}:quitina']})

# Botín de las nuevas formas
LOOT3 = {
    'nodo': [drop(f'{M}:nucleo_evolutivo', 1, 2), drop(f'{M}:carne_parasitaria', 3, 6), drop(f'{M}:quitina', 1, 3)],
    'alado': [drop(f'{M}:carne_parasitaria', 0, 1), drop('minecraft:phantom_membrane', 0, 1)],
    'emboscador': [drop(f'{M}:quitina', 1, 2), drop(f'{M}:carne_parasitaria', 0, 2)],
    'fusionado': [drop(f'{M}:carne_parasitaria', 3, 6), drop(f'{M}:quitina', 2, 4), drop(f'{M}:nucleo_evolutivo', 1, 1, 0.4)],
    'reina': [drop(f'{M}:nucleo_evolutivo', 6, 10), drop(f'{M}:quitina', 12, 20), drop('minecraft:nether_star', 1, 1)],
}
for mob, pools in LOOT3.items():
    w(f'{D}/loot_table/entities/{mob}.json', {'type': 'minecraft:entity', 'pools': pools})

# Recetas
def shaped(name, pattern, key, result, count=1, cat='equipment'):
    w(f'{D}/recipe/{name}.json', {'type': 'minecraft:crafting_shaped', 'category': cat, 'pattern': pattern, 'key': key,
                                  'result': {'id': result, 'count': count}})
Q, N = f'{M}:quitina', f'{M}:nucleo_evolutivo'
shaped('casco_quitina', ['QQQ', 'Q Q'], {'Q': Q}, f'{M}:casco_quitina')
shaped('peto_quitina', ['Q Q', 'QQQ', 'QQQ'], {'Q': Q}, f'{M}:peto_quitina')
shaped('grebas_quitina', ['QQQ', 'Q Q', 'Q Q'], {'Q': Q}, f'{M}:grebas_quitina')
shaped('botas_quitina', ['Q Q', 'Q Q'], {'Q': Q}, f'{M}:botas_quitina')
shaped('espada_quitina', ['Q', 'Q', 'S'], {'Q': Q, 'S': 'minecraft:stick'}, f'{M}:espada_quitina')
shaped('hacha_quitina', ['QQ', 'QS', ' S'], {'Q': Q, 'S': 'minecraft:stick'}, f'{M}:hacha_quitina')
shaped('lanzallamas', ['IBF', ' IQ'], {'I': 'minecraft:iron_ingot', 'B': 'minecraft:blaze_rod', 'F': 'minecraft:flint_and_steel', 'Q': Q}, f'{M}:lanzallamas')
shaped('bomba_incendiaria', [' S ', 'GBG', ' G '], {'S': 'minecraft:string', 'G': f'{M}:glandula_acida', 'B': 'minecraft:blaze_powder'}, f'{M}:bomba_incendiaria', 4)
shaped('vacuna_ii', ['GNG', ' V '], {'G': f'{M}:glandula_acida', 'N': N, 'V': f'{M}:vacuna'}, f'{M}:vacuna_ii', 1, 'misc')
shaped('vacuna_iii', ['NGN', ' V '], {'G': 'minecraft:golden_apple', 'N': N, 'V': f'{M}:vacuna_ii'}, f'{M}:vacuna_iii', 1, 'misc')
shaped('sensor_infeccion', ['IRI', 'RCR', 'IRI'], {'I': 'minecraft:iron_ingot', 'R': 'minecraft:redstone', 'C': f'{M}:carne_parasitaria'}, f'{M}:sensor_infeccion', 1, 'redstone')
shaped('purificador', ['IGI', 'GNG', 'IBI'], {'I': 'minecraft:iron_ingot', 'G': 'minecraft:glass', 'N': N, 'B': 'minecraft:beacon'}, f'{M}:purificador', 1, 'misc')
shaped('purificador_barato', ['ILI', 'LNL', 'ICI'], {'I': 'minecraft:iron_block', 'L': 'minecraft:lapis_block', 'N': N, 'C': 'minecraft:campfire'}, f'{M}:purificador', 1, 'misc')
shaped('laboratorio', ['BGB', 'PPP', 'P P'], {'B': 'minecraft:glass_bottle', 'G': 'minecraft:brewing_stand', 'P': '#minecraft:planks'}, f'{M}:laboratorio', 1, 'misc')

# Idiomas
ES3 = {
    'entity.parasitafilia.nodo': 'Nodo de colmena', 'entity.parasitafilia.alado': 'Alado', 'entity.parasitafilia.emboscador': 'Emboscador',
    'entity.parasitafilia.fusionado': 'Fusionado', 'entity.parasitafilia.reina': 'La Reina', 'entity.parasitafilia.bomba': 'Bomba incendiaria',
    'item.parasitafilia.muestra_parasitaria': 'Muestra parasitaria', 'item.parasitafilia.lanzallamas': 'Lanzallamas',
    'item.parasitafilia.bomba_incendiaria': 'Bomba incendiaria', 'item.parasitafilia.vacuna_ii': 'Vacuna antiparasitaria II',
    'item.parasitafilia.vacuna_iii': 'Vacuna antiparasitaria III', 'item.parasitafilia.espada_quitina': 'Espada de quitina',
    'item.parasitafilia.hacha_quitina': 'Hacha de quitina', 'item.parasitafilia.casco_quitina': 'Casco de quitina',
    'item.parasitafilia.peto_quitina': 'Peto de quitina', 'item.parasitafilia.grebas_quitina': 'Grebas de quitina',
    'item.parasitafilia.botas_quitina': 'Botas de quitina', 'block.parasitafilia.sensor_infeccion': 'Sensor de infección',
    'block.parasitafilia.purificador': 'Purificador', 'block.parasitafilia.laboratorio': 'Laboratorio de investigación',
    'item.parasitafilia.nodo_spawn_egg': 'Huevo de nodo de colmena', 'item.parasitafilia.alado_spawn_egg': 'Huevo de alado',
    'item.parasitafilia.emboscador_spawn_egg': 'Huevo de emboscador', 'item.parasitafilia.fusionado_spawn_egg': 'Huevo de fusionado',
    'item.parasitafilia.reina_spawn_egg': 'Huevo de la Reina',
    'parasitafilia.adapt.gained': '☣ La colmena se adaptó al daño por %s (nivel %s)', 'parasitafilia.adapt.title': 'Adaptaciones de la colmena:',
    'parasitafilia.adapt.fuego': 'fuego', 'parasitafilia.adapt.proyectil': 'proyectiles', 'parasitafilia.adapt.explosion': 'explosiones',
    'parasitafilia.adapt.magia': 'magia', 'parasitafilia.adapt.cuerpo_a_cuerpo': 'cuerpo a cuerpo',
    'parasitafilia.event.spores': 'Una lluvia de esporas cae del cielo... algo se acerca.',
    'parasitafilia.whisper.0': '...únete a nosotros...', 'parasitafilia.whisper.1': '...la colmena te llama...',
    'parasitafilia.whisper.2': '...no te resistas...', 'parasitafilia.whisper.3': '...somos muchos...', 'parasitafilia.whisper.4': '...ya casi eres uno de nosotros...',
    'parasitafilia.stage.one_of_them': 'Los parásitos ya no te ven como presa... eres uno de ellos.',
    'parasitafilia.node.destroyed': '¡Un nodo de colmena fue destruido! La evolución retrocede.',
    'parasitafilia.queen.born': '☣ LA REINA HA NACIDO. La colmena tiene una voluntad.',
    'parasitafilia.queen.defeated': '¡La Reina ha caído! La colmena se desmorona.',
    'parasitafilia.research.tier': '🔬 Investigación nivel %s: %s',
    'parasitafilia.research.tier.1': '+10 % de daño contra parásitos', 'parasitafilia.research.tier.2': 'el contagio que recibes dura 40 % menos',
    'parasitafilia.research.tier.3': 'la biomasa ya no te ralentiza ni te contagia', 'parasitafilia.research.tier.4': '+25 % de daño y el contagio no pasa de la etapa III',
    'parasitafilia.research.status': 'Investigación: nivel %s — %s puntos (siguiente nivel: %s)',
    'parasitafilia.bestiary.title': 'Bestiario (%s especies abatidas):',
}
EN3 = {
    'entity.parasitafilia.nodo': 'Hive Node', 'entity.parasitafilia.alado': 'Winged', 'entity.parasitafilia.emboscador': 'Ambusher',
    'entity.parasitafilia.fusionado': 'Fused', 'entity.parasitafilia.reina': 'The Queen', 'entity.parasitafilia.bomba': 'Fire Bomb',
    'item.parasitafilia.muestra_parasitaria': 'Parasite Sample', 'item.parasitafilia.lanzallamas': 'Flamethrower',
    'item.parasitafilia.bomba_incendiaria': 'Fire Bomb', 'item.parasitafilia.vacuna_ii': 'Antiparasitic Vaccine II',
    'item.parasitafilia.vacuna_iii': 'Antiparasitic Vaccine III', 'item.parasitafilia.espada_quitina': 'Chitin Sword',
    'item.parasitafilia.hacha_quitina': 'Chitin Axe', 'item.parasitafilia.casco_quitina': 'Chitin Helmet',
    'item.parasitafilia.peto_quitina': 'Chitin Chestplate', 'item.parasitafilia.grebas_quitina': 'Chitin Leggings',
    'item.parasitafilia.botas_quitina': 'Chitin Boots', 'block.parasitafilia.sensor_infeccion': 'Infection Sensor',
    'block.parasitafilia.purificador': 'Purifier', 'block.parasitafilia.laboratorio': 'Research Lab',
    'item.parasitafilia.nodo_spawn_egg': 'Hive Node Spawn Egg', 'item.parasitafilia.alado_spawn_egg': 'Winged Spawn Egg',
    'item.parasitafilia.emboscador_spawn_egg': 'Ambusher Spawn Egg', 'item.parasitafilia.fusionado_spawn_egg': 'Fused Spawn Egg',
    'item.parasitafilia.reina_spawn_egg': 'Queen Spawn Egg',
    'parasitafilia.adapt.gained': '☣ The hive adapted to %s damage (level %s)', 'parasitafilia.adapt.title': 'Hive adaptations:',
    'parasitafilia.adapt.fuego': 'fire', 'parasitafilia.adapt.proyectil': 'projectile', 'parasitafilia.adapt.explosion': 'explosion',
    'parasitafilia.adapt.magia': 'magic', 'parasitafilia.adapt.cuerpo_a_cuerpo': 'melee',
    'parasitafilia.event.spores': 'Spores rain from the sky... something is coming.',
    'parasitafilia.whisper.0': '...join us...', 'parasitafilia.whisper.1': '...the hive calls you...', 'parasitafilia.whisper.2': '...do not resist...',
    'parasitafilia.whisper.3': '...we are many...', 'parasitafilia.whisper.4': '...you are almost one of us...',
    'parasitafilia.stage.one_of_them': 'The parasites no longer see you as prey... you are one of them.',
    'parasitafilia.node.destroyed': 'A hive node was destroyed! Evolution recedes.',
    'parasitafilia.queen.born': '☣ THE QUEEN IS BORN. The hive has a will.', 'parasitafilia.queen.defeated': 'The Queen has fallen! The hive crumbles.',
    'parasitafilia.research.tier': '🔬 Research level %s: %s',
    'parasitafilia.research.tier.1': '+10% damage against parasites', 'parasitafilia.research.tier.2': 'infection you receive lasts 40% less',
    'parasitafilia.research.tier.3': 'biomass no longer slows or infects you', 'parasitafilia.research.tier.4': '+25% damage and infection stops at stage III',
    'parasitafilia.research.status': 'Research: level %s — %s points (next level: %s)',
    'parasitafilia.bestiary.title': 'Bestiary (%s species slain):',
}
for f, extra in (('es_cl', ES3), ('es_es', ES3), ('es_mx', ES3), ('en_us', EN3)):
    path = f'{A}/lang/{f}.json'
    data = json.load(open(path, encoding='utf-8')); data.update(extra); w(path, data)

# Las nuevas formas aparecen también de forma natural (según fase)
spawns('parasitos_formas', '#minecraft:is_overworld', [('emboscador', 12, 1, 2), ('alado', 8, 1, 2), ('fusionado', 3, 1, 1)])
print('etapa 3 ok')

# ===================== Etapa 4 =====================
def simple_block(n, model=None):
    model = model or f'{M}:block/{n}'
    w(f'{A}/items/{n}.json', {'model': {'type': 'minecraft:model', 'model': model}})
    w(f'{D}/loot_table/blocks/{n}.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1,
        'conditions': [{'condition': 'minecraft:survives_explosion'}], 'entries': [{'type': 'minecraft:item', 'name': f'{M}:{n}'}]}]})
for n in ('tendones', 'ojo_colmena', 'saco_esporas', 'muro_contencion'):
    w(f'{A}/blockstates/{n}.json', {'variants': {'': {'model': f'{M}:block/{n}'}}})
    w(f'{A}/models/block/{n}.json', {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'{M}:block/{n}'}})
    simple_block(n)
w(f'{A}/blockstates/torreta.json', {'variants': {f'combustible={i}': {'model': f'{M}:block/torreta'} for i in range(16)}})
w(f'{A}/models/block/torreta.json', {'parent': 'minecraft:block/cube_column', 'textures': {'end': f'{M}:block/torreta_top', 'side': f'{M}:block/torreta_side'}})
simple_block('torreta')
w(f'{A}/blockstates/trampa_acido.json', {'variants': {'': {'model': f'{M}:block/trampa_acido'}}})
w(f'{A}/models/block/trampa_acido.json', {'parent': 'minecraft:block/thin_block', 'textures': {'particle': f'{M}:block/trampa_acido', 'texture': f'{M}:block/trampa_acido'},
    'elements': [{'from': [0, 0, 0], 'to': [16, 2, 16], 'faces': {
        'down': {'uv': [0, 0, 16, 16], 'texture': '#texture', 'cullface': 'down'}, 'up': {'uv': [0, 0, 16, 16], 'texture': '#texture'},
        'north': {'uv': [0, 14, 16, 16], 'texture': '#texture'}, 'south': {'uv': [0, 14, 16, 16], 'texture': '#texture'},
        'west': {'uv': [0, 14, 16, 16], 'texture': '#texture'}, 'east': {'uv': [0, 14, 16, 16], 'texture': '#texture'}}}]})
simple_block('trampa_acido')
# Biomasa y derivados: con pala (ya), tendones/ojo/saco con hacha o pala
w(f'{V}/tags/block/mineable/shovel.json', {'values': [f'{M}:biomasa', f'{M}:tendones', f'{M}:saco_esporas', f'{M}:ojo_colmena']})
w(f'{V}/tags/block/mineable/pickaxe.json', {'values': [f'{M}:sensor_infeccion', f'{M}:purificador', f'{M}:torreta', f'{M}:muro_contencion', f'{M}:trampa_acido']})
w(f'{V}/tags/block/needs_iron_tool.json', {'values': [f'{M}:muro_contencion', f'{M}:torreta']})

shaped('torreta', ['IBI', 'ILI', 'IRI'], {'I': 'minecraft:iron_ingot', 'B': 'minecraft:blaze_rod', 'L': f'{M}:lanzallamas', 'R': 'minecraft:redstone_block'}, f'{M}:torreta', 1, 'redstone')
shaped('muro_contencion', ['IOI', 'OQO', 'IOI'], {'I': 'minecraft:iron_ingot', 'O': 'minecraft:obsidian', 'Q': Q}, f'{M}:muro_contencion', 4, 'building')
shaped('trampa_acido', ['GGG', 'III'], {'G': f'{M}:glandula_acida', 'I': 'minecraft:iron_ingot'}, f'{M}:trampa_acido', 3, 'redstone')

# Cofres de estructuras
def item_entry(name, lo, hi, weight=10):
    return {'type': 'minecraft:item', 'name': name, 'weight': weight,
            'functions': [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': lo, 'max': hi}}]}
CHESTS = {
    'colmena': [(f'{M}:carne_parasitaria', 2, 6, 20), (f'{M}:quitina', 2, 5, 15), (f'{M}:nucleo_evolutivo', 1, 2, 6), (f'{M}:muestra_parasitaria', 2, 6, 12),
                ('minecraft:bone', 2, 6, 10), ('minecraft:iron_ingot', 1, 4, 8), ('minecraft:diamond', 1, 2, 2), (f'{M}:glandula_acida', 1, 3, 10)],
    'laboratorio': [(f'{M}:vacuna', 1, 3, 15), (f'{M}:vacuna_ii', 1, 1, 4), (f'{M}:muestra_parasitaria', 3, 8, 15), ('minecraft:glass_bottle', 2, 5, 10),
                    ('minecraft:paper', 2, 6, 10), (f'{M}:sensor_infeccion', 1, 1, 4), ('minecraft:redstone', 2, 8, 8), ('minecraft:writable_book', 1, 1, 5)],
    'puesto': [(f'{M}:bomba_incendiaria', 2, 5, 12), ('minecraft:bread', 2, 6, 15), ('minecraft:cooked_beef', 1, 4, 10), ('minecraft:iron_ingot', 2, 5, 10),
               (f'{M}:vacuna', 1, 2, 8), ('minecraft:torch', 4, 12, 10), ('minecraft:blaze_powder', 1, 4, 6), ('minecraft:arrow', 6, 16, 8)],
}
for name, items in CHESTS.items():
    w(f'{D}/loot_table/chests/{name}.json', {'type': 'minecraft:chest', 'pools': [{'rolls': {'type': 'minecraft:uniform', 'min': 4, 'max': 8},
        'entries': [item_entry(*it) for it in items]}]})

# Estructuras (features)
def feature(name, step, rarity, surface):
    w(f'{D}/worldgen/configured_feature/{name}.json', {'type': f'{M}:{name}', 'config': {}})
    placement = [{'type': 'minecraft:rarity_filter', 'chance': rarity}, {'type': 'minecraft:in_square'}]
    if surface: placement.append({'type': 'minecraft:heightmap', 'heightmap': 'WORLD_SURFACE_WG'})
    else: placement.append({'type': 'minecraft:height_range', 'height': {'type': 'minecraft:uniform',
        'min_inclusive': {'absolute': -40}, 'max_inclusive': {'absolute': 40}}})
    placement.append({'type': 'minecraft:biome'})
    w(f'{D}/worldgen/placed_feature/{name}.json', {'feature': f'{M}:{name}', 'placement': placement})
    w(f'{D}/neoforge/biome_modifier/estructura_{name}.json', {'type': 'neoforge:add_features', 'biomes': '#minecraft:is_overworld',
        'features': f'{M}:{name}', 'step': step})
feature('colmena', 'underground_structures', 90, False)
feature('laboratorio_abandonado', 'surface_structures', 260, True)
feature('puesto_cuarentena', 'surface_structures', 300, True)

# Comercios del cazador de parásitos
TRADES = {
    1: [('carne', {'id': f'{M}:carne_parasitaria', 'count': 12}, {'id': 'minecraft:emerald'}, 16, 2),
        ('vacuna', {'id': 'minecraft:emerald', 'count': 4}, {'id': f'{M}:vacuna'}, 8, 1)],
    2: [('quitina', {'id': f'{M}:quitina', 'count': 6}, {'id': 'minecraft:emerald'}, 12, 10),
        ('bomba', {'id': 'minecraft:emerald', 'count': 3}, {'id': f'{M}:bomba_incendiaria', 'count': 2}, 12, 5)],
    3: [('muestras', {'id': f'{M}:muestra_parasitaria', 'count': 4}, {'id': 'minecraft:emerald', 'count': 2}, 12, 20),
        ('sensor', {'id': 'minecraft:emerald', 'count': 8}, {'id': f'{M}:sensor_infeccion'}, 6, 10)],
    4: [('vacuna_ii', {'id': 'minecraft:emerald', 'count': 14}, {'id': f'{M}:vacuna_ii'}, 4, 15),
        ('espada', {'id': 'minecraft:emerald', 'count': 16}, {'id': f'{M}:espada_quitina'}, 3, 15)],
    5: [('nucleo', {'id': f'{M}:nucleo_evolutivo'}, {'id': 'minecraft:emerald', 'count': 12}, 6, 30),
        ('lanzallamas', {'id': 'minecraft:emerald', 'count': 30}, {'id': f'{M}:lanzallamas'}, 2, 30)],
}
for lvl, trades in TRADES.items():
    ids = []
    for name, wants, gives, uses, xp in trades:
        w(f'{D}/villager_trade/cazador/{lvl}/{name}.json', {'wants': wants, 'gives': gives, 'max_uses': float(uses),
                                                            'reputation_discount': 0.05, 'xp': float(xp)})
        ids.append(f'{M}:cazador/{lvl}/{name}')
    w(f'{D}/tags/villager_trade/cazador/level_{lvl}.json', {'values': ids})
    w(f'{D}/trade_set/cazador/level_{lvl}.json', {'amount': 2.0, 'random_sequence': f'{M}:trade_set/cazador/level_{lvl}',
                                                  'trades': f'#{M}:cazador/level_{lvl}'})
# Que los aldeanos puedan tomar el laboratorio como puesto de trabajo
w(f'{V}/tags/point_of_interest_type/acquirable_job_site.json', {'replace': False, 'values': [f'{M}:laboratorio']})

# Logros
ADV = 'advancement'
def adv(name, parent, icon, criteria, frame='task', hidden=False):
    a = {'display': {'icon': {'id': icon}, 'title': {'translate': f'advancements.parasitafilia.{name}.title'},
                     'description': {'translate': f'advancements.parasitafilia.{name}.description'}, 'frame': frame,
                     'show_toast': True, 'announce_to_chat': True, 'hidden': hidden},
         'criteria': criteria}
    if parent: a['parent'] = f'{M}:{parent}'
    else: a['display']['background'] = 'minecraft:block/black_concrete'
    w(f'{D}/{ADV}/{name}.json', a)
def killed(entity): return {'k': {'trigger': 'minecraft:player_killed_entity', 'conditions': {'entity': [{'condition': 'minecraft:entity_properties',
    'entity': 'this', 'predicate': {'minecraft:entity_type': f'{M}:{entity}'}}]}}}
def has_item(item): return {'k': {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': item}]}}}
IMPOSSIBLE = {'trigger': {'trigger': 'minecraft:impossible'}}
adv('raiz', None, f'{M}:carne_parasitaria', has_item(f'{M}:carne_parasitaria'))
adv('primer_contacto', 'raiz', f'{M}:muestra_parasitaria', has_item(f'{M}:muestra_parasitaria'))
adv('vacunado', 'primer_contacto', f'{M}:vacuna', {'k': {'trigger': 'minecraft:consume_item', 'conditions': {'item': {'items': f'{M}:vacuna'}}}})
adv('quitina', 'primer_contacto', f'{M}:peto_quitina', has_item(f'{M}:peto_quitina'))
adv('raices_arrancadas', 'primer_contacto', f'{M}:nucleo_evolutivo', killed('nodo'), 'goal')
adv('investigador', 'primer_contacto', f'{M}:laboratorio', IMPOSSIBLE, 'goal')
adv('apocalipsis', 'raiz', f'{M}:biomasa', IMPOSSIBLE, 'challenge')
adv('regicida', 'raices_arrancadas', f'{M}:reina_spawn_egg', killed('reina'), 'challenge')
adv('wither_infectado', 'raices_arrancadas', 'minecraft:nether_star', killed('infectado_wither'), 'challenge')
adv('dragon_infectado', 'raices_arrancadas', 'minecraft:dragon_head', killed('infectado_ender_dragon'), 'challenge')
adv('simbionte', 'raiz', f'{M}:nucleo_evolutivo', IMPOSSIBLE, 'challenge', True)

ADV_TEXT = {
    'raiz': ('Parasitafilia', 'Algo se mueve bajo la carne. Consigue carne parasitaria.', 'Parasitafilia', 'Something moves under the flesh. Get parasitic flesh.'),
    'primer_contacto': ('Primer contacto', 'Consigue una muestra parasitaria.', 'First Contact', 'Obtain a parasite sample.'),
    'vacunado': ('Vacunado', 'Usa una vacuna antiparasitaria.', 'Vaccinated', 'Use an antiparasitic vaccine.'),
    'quitina': ('Piel de insecto', 'Fabrica un peto de quitina.', 'Insect Skin', 'Craft a chitin chestplate.'),
    'raices_arrancadas': ('Raíces arrancadas', 'Destruye un nodo de colmena.', 'Uprooted', 'Destroy a hive node.'),
    'investigador': ('Investigador jefe', 'Alcanza el nivel 4 de investigación.', 'Lead Researcher', 'Reach research level 4.'),
    'apocalipsis': ('Apocalipsis', 'Sobrevive hasta que la colmena alcance la fase 5.', 'Apocalypse', 'Survive until the hive reaches phase 5.'),
    'regicida': ('Regicida', 'Mata a la Reina.', 'Regicide', 'Kill the Queen.'),
    'wither_infectado': ('Peste negra', 'Mata al Wither infectado.', 'Black Plague', 'Kill the Infected Wither.'),
    'dragon_infectado': ('El fin del fin', 'Mata al Dragón del End infectado.', 'The End of the End', 'Kill the Infected Ender Dragon.'),
    'simbionte': ('Uno de ellos', 'Fúndete con tu parásito.', 'One of Them', 'Fuse with your parasite.'),
}

ES4 = {
    'block.parasitafilia.tendones': 'Tendones', 'block.parasitafilia.ojo_colmena': 'Ojo de la colmena', 'block.parasitafilia.saco_esporas': 'Saco de esporas',
    'block.parasitafilia.torreta': 'Torreta lanzallamas', 'block.parasitafilia.muro_contencion': 'Muro de contención', 'block.parasitafilia.trampa_acido': 'Trampa de ácido',
    'entity.parasitafilia.villager.cazador': 'Cazador de parásitos', 'entity.minecraft.villager.parasitafilia.cazador': 'Cazador de parásitos',
    'parasitafilia.mutated_name': '%s (%s)', 'parasitafilia.node.name': '%s nivel %s',
    'parasitafilia.mutation.blindado': 'blindado', 'parasitafilia.mutation.veloz': 'veloz', 'parasitafilia.mutation.regenerador': 'regenerador',
    'parasitafilia.mutation.explosivo': 'explosivo', 'parasitafilia.mutation.venenoso': 'venenoso', 'parasitafilia.mutation.gigante': 'gigante',
    'parasitafilia.mutation.comandante': 'comandante',
    'parasitafilia.food.tainted': 'Esa comida estaba contaminada...',
    'parasitafilia.symbiosis.start': 'El parásito deja de luchar contra ti... ahora sois uno. (Simbionte)',
    'parasitafilia.symbiosis.cured': 'Tu cuerpo expulsa al simbionte. Te sientes débil, pero humano otra vez.',
    'parasitafilia.symbiosis.villager': 'El aldeano retrocede asustado.',
    'parasitafilia.guide.page1': 'PARASITAFILIA\\n\\nNotas del Dr. Draxer.\\n\\nLos parásitos evolucionan por fases (0-5). Cada víctima que matan o asimilan los hace más fuertes. Mira la fase con /parasitafilia fase.',
    'parasitafilia.guide.page2': 'CONTAGIO\\n\\nSus mordidas contagian. Si mueres contagiado te levantas como uno de ellos, y también cualquier mob.\\n\\nCúrate con la Vacuna (glándula ácida, verrugas, botella y pepita de hierro).',
    'parasitafilia.guide.page3': 'ETAPAS\\n\\nII: hambre.\\nIII: náuseas y susurros.\\nIV: fatiga y debilidad.\\nV: ya no te ven como presa.\\n\\nCon el contagio en etapa IV, un núcleo evolutivo te une a tu parásito para siempre...',
    'parasitafilia.guide.page4': 'LA COLMENA\\n\\nDesde la fase 2 crece la biomasa y aparecen nodos. Destrúyelos: hacen retroceder la evolución.\\n\\nCuidado con los ojos (alertan) y los sacos de esporas (revientan).',
    'parasitafilia.guide.page5': 'ADAPTACIÓN\\n\\nLa colmena se vuelve resistente al daño que más recibe. Alterna fuego, flechas, explosiones y espada.\\n\\n/parasitafilia adaptacion',
    'parasitafilia.guide.page6': 'DEFENSA\\n\\nQuitina: armadura y armas.\\nFuego: lanzallamas, bombas y torretas (cárgalas con polvo de blaze).\\nPurificador: limpia la biomasa.\\nSensor: señal de redstone.',
    'parasitafilia.guide.page7': 'INVESTIGACIÓN\\n\\nLleva muestras y núcleos al Laboratorio. Cuatro niveles de mejoras.\\n\\nUn aldeano con un Laboratorio se vuelve Cazador de parásitos y comercia vacunas y equipo.',
    'parasitafilia.guide.page8': 'ÚLTIMA NOTA\\n\\nEn la fase 5 un nodo maduro engendra a la Reina.\\n\\nSi la ves... corre. O prepárate muy bien.',
}
EN4 = {
    'block.parasitafilia.tendones': 'Tendons', 'block.parasitafilia.ojo_colmena': 'Hive Eye', 'block.parasitafilia.saco_esporas': 'Spore Sac',
    'block.parasitafilia.torreta': 'Flame Turret', 'block.parasitafilia.muro_contencion': 'Containment Wall', 'block.parasitafilia.trampa_acido': 'Acid Trap',
    'entity.parasitafilia.villager.cazador': 'Parasite Hunter', 'entity.minecraft.villager.parasitafilia.cazador': 'Parasite Hunter',
    'parasitafilia.mutated_name': '%s (%s)', 'parasitafilia.node.name': '%s level %s',
    'parasitafilia.mutation.blindado': 'armored', 'parasitafilia.mutation.veloz': 'swift', 'parasitafilia.mutation.regenerador': 'regenerating',
    'parasitafilia.mutation.explosivo': 'explosive', 'parasitafilia.mutation.venenoso': 'venomous', 'parasitafilia.mutation.gigante': 'giant',
    'parasitafilia.mutation.comandante': 'commander',
    'parasitafilia.food.tainted': 'That food was tainted...',
    'parasitafilia.symbiosis.start': 'The parasite stops fighting you... now you are one. (Symbiont)',
    'parasitafilia.symbiosis.cured': 'Your body expels the symbiont. You feel weak, but human again.',
    'parasitafilia.symbiosis.villager': 'The villager backs away in fear.',
    'parasitafilia.guide.page1': 'PARASITAFILIA\\n\\nNotes of Dr. Draxer.\\n\\nParasites evolve in phases (0-5). Every victim they kill or assimilate makes them stronger. Check with /parasitafilia fase.',
    'parasitafilia.guide.page2': 'INFECTION\\n\\nTheir bites infect. Die infected and you rise as one of them, like any mob.\\n\\nCure it with the Vaccine (acid gland, nether wart, bottle, iron nugget).',
    'parasitafilia.guide.page3': 'STAGES\\n\\nII: hunger.\\nIII: nausea and whispers.\\nIV: fatigue and weakness.\\nV: they no longer see you as prey.\\n\\nAt stage IV, an evolution core binds you to your parasite forever...',
    'parasitafilia.guide.page4': 'THE HIVE\\n\\nFrom phase 2 biomass grows and nodes appear. Destroy them: they set evolution back.\\n\\nBeware of eyes (they alert) and spore sacs (they burst).',
    'parasitafilia.guide.page5': 'ADAPTATION\\n\\nThe hive grows resistant to the damage it takes most. Alternate fire, arrows, explosions and swords.\\n\\n/parasitafilia adaptacion',
    'parasitafilia.guide.page6': 'DEFENSE\\n\\nChitin: armor and weapons.\\nFire: flamethrower, bombs and turrets (load them with blaze powder).\\nPurifier: cleans biomass.\\nSensor: redstone signal.',
    'parasitafilia.guide.page7': 'RESEARCH\\n\\nBring samples and cores to the Lab. Four upgrade levels.\\n\\nA villager with a Lab becomes a Parasite Hunter and trades vaccines and gear.',
    'parasitafilia.guide.page8': 'LAST NOTE\\n\\nAt phase 5 a mature node gives birth to the Queen.\\n\\nIf you see her... run. Or prepare very well.',
}
for k, (tes, des, ten, den) in ADV_TEXT.items():
    ES4[f'advancements.parasitafilia.{k}.title'] = tes; ES4[f'advancements.parasitafilia.{k}.description'] = des
    EN4[f'advancements.parasitafilia.{k}.title'] = ten; EN4[f'advancements.parasitafilia.{k}.description'] = den
for f, extra in (('es_cl', ES4), ('es_es', ES4), ('es_mx', ES4), ('en_us', EN4)):
    path = f'{A}/lang/{f}.json'
    data = json.load(open(path, encoding='utf-8'))
    data.update({k: v.replace('\\n', '\n') for k, v in extra.items()})
    w(path, data)
print('etapa 4 ok')

# ===================== Etapa 5 =====================
for it in ['corazon_reina', 'bestiario', 'mapa_infeccion', 'organo_simbionte', 'gusano_spawn_egg', 'leviatan_spawn_egg', 'corazon_colmena_spawn_egg']:
    w(f'{A}/items/{it}.json', {'model': {'type': 'minecraft:model', 'model': f'{M}:item/{it}'}})
    w(f'{A}/models/item/{it}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{M}:item/{it}'}})
w(f'{A}/blockstates/portal_carne.json', {'variants': {'': {'model': f'{M}:block/portal_carne'}}})
w(f'{A}/models/block/portal_carne.json', {'parent': 'minecraft:block/block', 'textures': {'particle': f'{M}:block/portal_carne', 't': f'{M}:block/portal_carne'},
    'elements': [{'from': [0, 0, 0], 'to': [16, 12, 16], 'faces': {f: {'texture': '#t', **({'cullface': f} if f != 'up' else {})}
        for f in ('down', 'up', 'north', 'south', 'west', 'east')}}]})
w(f'{A}/items/portal_carne.json', {'model': {'type': 'minecraft:model', 'model': f'{M}:block/portal_carne'}})

LOOT5 = {
    'gusano': [drop(f'{M}:quitina', 10, 20), drop(f'{M}:nucleo_evolutivo', 3, 6), drop('minecraft:diamond', 1, 3)],
    'leviatan': [drop(f'{M}:nucleo_evolutivo', 3, 6), drop('minecraft:heart_of_the_sea', 1, 1), drop('minecraft:prismarine_shard', 6, 14)],
    'corazon_colmena': [drop(f'{M}:nucleo_evolutivo', 10, 16), drop('minecraft:nether_star', 2, 2), drop(f'{M}:vacuna_iii', 2, 4)],
    'infectado_externo': [drop(f'{M}:carne_parasitaria', 1, 3), drop(f'{M}:nucleo_evolutivo', 1, 1, 0.05)],
    'reina': [drop(f'{M}:nucleo_evolutivo', 6, 10), drop(f'{M}:quitina', 12, 20), drop('minecraft:nether_star', 1, 1),
              {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': f'{M}:corazon_reina'}]}],
}
for mob, pools in LOOT5.items():
    w(f'{D}/loot_table/entities/{mob}.json', {'type': 'minecraft:entity', 'pools': pools})

shaped('bestiario', ['MBM'], {'M': f'{M}:muestra_parasitaria', 'B': 'minecraft:book'}, f'{M}:bestiario', 1, 'misc')
shaped('mapa_infeccion', ['CMC'], {'C': f'{M}:carne_parasitaria', 'M': 'minecraft:map'}, f'{M}:mapa_infeccion', 1, 'misc')

# Dimensión de la colmena
w(f'{D}/dimension_type/colmena.json', {
    'ambient_light': 0.15,
    'attributes': {
        'minecraft:gameplay/bed_rule': {'can_set_spawn': 'never', 'can_sleep': 'never', 'explodes': True},
        'minecraft:gameplay/respawn_anchor_works': False,
        'minecraft:gameplay/sky_light_level': 2.0,
        'minecraft:visual/ambient_light_color': '#3a0a14',
        'minecraft:visual/fog_end_distance': 72.0,
        'minecraft:visual/fog_start_distance': 6.0,
        'minecraft:visual/sky_light_color': '#a01030',
        'minecraft:visual/sky_light_factor': 0.0},
    'cardinal_light': 'nether', 'coordinate_scale': 1.0, 'has_ceiling': False, 'has_ender_dragon_fight': False,
    'has_fixed_time': True, 'has_skylight': False, 'height': 256, 'infiniburn': '#minecraft:infiniburn_overworld',
    'logical_height': 256, 'min_y': 0, 'monster_spawn_block_light_limit': 15, 'monster_spawn_light_level': 15,
    'skybox': 'none', 'timelines': '#minecraft:in_nether'})
w(f'{D}/worldgen/biome/colmena.json', {
    'attributes': {
        'minecraft:audio/ambient_sounds': {'loop': f'{M}:colmena.ambiente',
            'additions': {'sound': f'{M}:colmena.susurro', 'tick_chance': 0.004}},
        'minecraft:visual/ambient_particles': [{'particle': {'type': 'minecraft:spore_blossom_air'}, 'probability': 0.02},
                                                {'particle': {'type': 'minecraft:crimson_spore'}, 'probability': 0.02}],
        'minecraft:visual/fog_color': '#4a0a18'},
    'carvers': [], 'downfall': 0.0, 'effects': {'water_color': '#7a1f3d'},
    'features': [[] for _ in range(11)], 'has_precipitation': False, 'spawn_costs': {},
    'spawners': {'ambient': [], 'axolotls': [], 'creature': [], 'misc': [], 'underground_water_creature': [], 'water_ambient': [], 'water_creature': [],
        'monster': [{'type': f'{M}:rastrero', 'weight': 40, 'minCount': 2, 'maxCount': 4},
                    {'type': f'{M}:emboscador', 'weight': 20, 'minCount': 1, 'maxCount': 2},
                    {'type': f'{M}:escupidor', 'weight': 20, 'minCount': 1, 'maxCount': 2},
                    {'type': f'{M}:alado', 'weight': 12, 'minCount': 1, 'maxCount': 2},
                    {'type': f'{M}:fusionado', 'weight': 6, 'minCount': 1, 'maxCount': 1},
                    {'type': f'{M}:bruto', 'weight': 6, 'minCount': 1, 'maxCount': 1}]},
    'temperature': 1.5})
w(f'{D}/dimension/colmena.json', {'type': f'{M}:colmena', 'generator': {'type': 'minecraft:flat', 'settings': {
    'biome': f'{M}:colmena', 'features': False, 'lakes': False, 'structure_overrides': [],
    'layers': [{'block': 'minecraft:bedrock', 'height': 1}, {'block': f'{M}:tendones', 'height': 19}, {'block': f'{M}:biomasa', 'height': 4}]}}})

adv('corazon', 'regicida', f'{M}:corazon_reina', IMPOSSIBLE, 'challenge')
adv('leviatan', 'raices_arrancadas', 'minecraft:heart_of_the_sea', killed('leviatan'), 'goal')
adv('gusano', 'raices_arrancadas', 'minecraft:rooted_dirt', killed('gusano'), 'goal')
ADV5 = {
    'corazon': ('Cirugía mayor', 'Destruye el Corazón de la colmena.', 'Major Surgery', 'Destroy the Heart of the Hive.'),
    'leviatan': ('Cazador de leviatanes', 'Mata al Leviatán.', 'Leviathan Hunter', 'Kill the Leviathan.'),
    'gusano': ('Tierra firme', 'Mata al Gusano gigante.', 'Solid Ground', 'Kill the Giant Worm.'),
}
WEAK = {
    'rastrero': ('Frágil: cualquier arma lo mata rápido. Ojo con las monturas que controla.', 'Fragile: any weapon kills it fast. Watch for the mounts it controls.'),
    'escupidor': ('Lento de cerca. Acércate rápido y no le des distancia.', 'Slow up close. Rush it and deny distance.'),
    'bruto': ('Lento y pesado. Ataca a distancia o con fuego.', 'Slow and heavy. Use ranged attacks or fire.'),
    'nodo': ('No se mueve. Destrúyelo y la zona retrocede.', 'Cannot move. Destroy it and the zone recedes.'),
    'alado': ('Poca vida: flechas o tridente.', 'Low health: arrows or trident.'),
    'emboscador': ('Fuera de la tierra es vulnerable. Usa un sensor para descubrirlo.', 'Vulnerable once unearthed. Use a sensor to find it.'),
    'fusionado': ('Muy lento. Fuego y distancia.', 'Very slow. Fire and distance.'),
    'reina': ('Destruye los nodos y la biomasa cercana: se regenera sobre ella.', 'Destroy nearby nodes and biomass: she regenerates on it.'),
    'gusano': ('Solo es vulnerable cuando sale a la superficie.', 'Only vulnerable when it surfaces.'),
    'leviatan': ('Sácalo del agua: en tierra se vuelve lento.', 'Get it out of the water: on land it slows down.'),
    'corazon_colmena': ('Inmóvil. Mantén distancia de sus tentáculos y limpia las crías.', 'Immobile. Stay away from its tentacles and clear the brood.'),
    'infectado': ('Conserva el cuerpo y debilidades de su huésped original.', 'Keeps the body and weaknesses of its original host.'),
    'generic': ('Sin datos suficientes.', 'Not enough data.'),
}
ES5 = {
    'entity.parasitafilia.gusano': 'Gusano gigante', 'entity.parasitafilia.leviatan': 'Leviatán', 'entity.parasitafilia.corazon_colmena': 'Corazón de la colmena',
    'entity.parasitafilia.infectado_externo': 'Infectado', 'parasitafilia.infected_external': '%s infectado',
    'item.parasitafilia.gusano_spawn_egg': 'Huevo de gusano gigante', 'item.parasitafilia.leviatan_spawn_egg': 'Huevo de leviatán',
    'item.parasitafilia.corazon_colmena_spawn_egg': 'Huevo del corazón de la colmena',
    'item.parasitafilia.corazon_reina': 'Corazón de la Reina', 'item.parasitafilia.bestiario': 'Bestiario',
    'item.parasitafilia.mapa_infeccion': 'Mapa de infección', 'item.parasitafilia.organo_simbionte': 'Órgano simbionte',
    'block.parasitafilia.portal_carne': 'Portal de carne',
    'item.parasitafilia.vacuna.donated': '%s te inyectó una vacuna.', 'parasitafilia.event.refugee_saved': 'El refugiado te agradece con esmeraldas.',
    'parasitafilia.phase.reached_zone': '☣ Esta zona alcanzó la fase %s: %s (colmena de %s regiones)',
    'parasitafilia.zone.absorbed': '☣ La colmena absorbió una zona vecina. Ahora abarca %s regiones.',
    'parasitafilia.command.zone': 'Zona [%s, %s] · colmena de %s regiones %s',
    'parasitafilia.map.title': 'Mapa de infección (cada celda = %s bloques; ◉ = tú)', 'parasitafilia.map.nodes': 'Nodos cercanos:',
    'parasitafilia.zones.title': 'Colmenas en esta dimensión: %s', 'parasitafilia.zones.entry': 'Fase %s (%s) · %s regiones · centro ~%s, %s',
    'parasitafilia.admin.biomass': 'Biomasa eliminada: %s bloques', 'parasitafilia.admin.parasites': 'Parásitos eliminados: %s',
    'parasitafilia.admin.frozen': 'La colmena de esta zona quedó desactivada.', 'parasitafilia.admin.unfrozen': 'La colmena de esta zona vuelve a evolucionar.',
    'parasitafilia.team.humans': 'Humanos', 'parasitafilia.team.symbionts': 'Simbiontes',
    'parasitafilia.event.village': '¡Una aldea pide ayuda! La atacan cerca de %s, %s.',
    'parasitafilia.event.refugees': 'Una caravana de refugiados contagiados llegó cerca de %s, %s. Vacúnalos antes de que se transformen.',
    'parasitafilia.event.meteor': '¡Un meteorito de esporas cayó cerca de %s, %s!',
    'parasitafilia.worm.coming': 'La tierra tiembla bajo tus pies...', 'parasitafilia.worm.defeated': '%s ha sido abatido.',
    'parasitafilia.leviathan.born': 'Los infectados del océano se funden en algo enorme... ¡el Leviatán!', 'parasitafilia.leviathan.defeated': '%s se hunde para siempre.',
    'parasitafilia.heart.defeated': '¡El Corazón de la colmena dejó de latir! Toda la evolución parasitaria se reinicia.',
    'parasitafilia.hive.enter': 'Entras en la colmena. El suelo late.', 'parasitafilia.portal.need': 'Debe usarse sobre tejido de la colmena en una zona de fase 5.',
    'parasitafilia.symbiont.unlock': 'Nueva habilidad de simbionte: %s', 'parasitafilia.symbiont.not': 'No eres un simbionte.',
    'parasitafilia.symbiont.status': 'Simbionte nivel %s (%s puntos):', 'parasitafilia.symbiont.locked': 'Aún no dominas esa habilidad.',
    'parasitafilia.symbiont.skill.1': 'Salto potenciado', 'parasitafilia.symbiont.skill.2': 'Escupir ácido (Órgano simbionte)',
    'parasitafilia.symbiont.skill.3': 'Camuflaje (agachado sobre la colmena)', 'parasitafilia.symbiont.skill.4': 'Llamada (Órgano + agacharse: aliados)',
    'parasitafilia.bestiary.book.title': 'BESTIARIO', 'parasitafilia.bestiary.book.intro': 'Cada página es una especie que has abatido.',
    'parasitafilia.bestiary.book.kills': 'Abatidos: %s', 'parasitafilia.bestiary.book.empty': 'Aún no has abatido ningún parásito.',
}
EN5 = {
    'entity.parasitafilia.gusano': 'Giant Worm', 'entity.parasitafilia.leviatan': 'Leviathan', 'entity.parasitafilia.corazon_colmena': 'Heart of the Hive',
    'entity.parasitafilia.infectado_externo': 'Infected', 'parasitafilia.infected_external': 'Infected %s',
    'item.parasitafilia.gusano_spawn_egg': 'Giant Worm Spawn Egg', 'item.parasitafilia.leviatan_spawn_egg': 'Leviathan Spawn Egg',
    'item.parasitafilia.corazon_colmena_spawn_egg': 'Heart of the Hive Spawn Egg',
    'item.parasitafilia.corazon_reina': "Queen's Heart", 'item.parasitafilia.bestiario': 'Bestiary',
    'item.parasitafilia.mapa_infeccion': 'Infection Map', 'item.parasitafilia.organo_simbionte': 'Symbiont Organ',
    'block.parasitafilia.portal_carne': 'Flesh Portal',
    'item.parasitafilia.vacuna.donated': '%s injected you with a vaccine.', 'parasitafilia.event.refugee_saved': 'The refugee thanks you with emeralds.',
    'parasitafilia.phase.reached_zone': '☣ This zone reached phase %s: %s (hive of %s regions)',
    'parasitafilia.zone.absorbed': '☣ The hive absorbed a neighboring zone. It now spans %s regions.',
    'parasitafilia.command.zone': 'Zone [%s, %s] · hive of %s regions %s',
    'parasitafilia.map.title': 'Infection map (each cell = %s blocks; ◉ = you)', 'parasitafilia.map.nodes': 'Nearby nodes:',
    'parasitafilia.zones.title': 'Hives in this dimension: %s', 'parasitafilia.zones.entry': 'Phase %s (%s) · %s regions · center ~%s, %s',
    'parasitafilia.admin.biomass': 'Biomass removed: %s blocks', 'parasitafilia.admin.parasites': 'Parasites removed: %s',
    'parasitafilia.admin.frozen': "This zone's hive is now disabled.", 'parasitafilia.admin.unfrozen': "This zone's hive evolves again.",
    'parasitafilia.team.humans': 'Humans', 'parasitafilia.team.symbionts': 'Symbionts',
    'parasitafilia.event.village': 'A village calls for help! It is under attack near %s, %s.',
    'parasitafilia.event.refugees': 'A caravan of infected refugees arrived near %s, %s. Vaccinate them before they turn.',
    'parasitafilia.event.meteor': 'A spore meteor fell near %s, %s!',
    'parasitafilia.worm.coming': 'The ground trembles beneath your feet...', 'parasitafilia.worm.defeated': '%s has been slain.',
    'parasitafilia.leviathan.born': 'The infected of the ocean merge into something huge... the Leviathan!', 'parasitafilia.leviathan.defeated': '%s sinks forever.',
    'parasitafilia.heart.defeated': 'The Heart of the Hive stopped beating! All parasitic evolution resets.',
    'parasitafilia.hive.enter': 'You enter the hive. The ground pulses.', 'parasitafilia.portal.need': 'Must be used on hive tissue in a phase 5 zone.',
    'parasitafilia.symbiont.unlock': 'New symbiont ability: %s', 'parasitafilia.symbiont.not': 'You are not a symbiont.',
    'parasitafilia.symbiont.status': 'Symbiont level %s (%s points):', 'parasitafilia.symbiont.locked': 'You have not mastered that ability yet.',
    'parasitafilia.symbiont.skill.1': 'Empowered jump', 'parasitafilia.symbiont.skill.2': 'Acid spit (Symbiont Organ)',
    'parasitafilia.symbiont.skill.3': 'Camouflage (sneak on hive tissue)', 'parasitafilia.symbiont.skill.4': 'Call (Organ + sneak: allies)',
    'parasitafilia.bestiary.book.title': 'BESTIARY', 'parasitafilia.bestiary.book.intro': 'Each page is a species you have slain.',
    'parasitafilia.bestiary.book.kills': 'Slain: %s', 'parasitafilia.bestiary.book.empty': 'You have not slain any parasite yet.',
}
for k, (tes, des, ten, den) in ADV5.items():
    ES5[f'advancements.parasitafilia.{k}.title'] = tes; ES5[f'advancements.parasitafilia.{k}.description'] = des
    EN5[f'advancements.parasitafilia.{k}.title'] = ten; EN5[f'advancements.parasitafilia.{k}.description'] = den
for k, (es, en) in WEAK.items():
    ES5[f'parasitafilia.weakness.{k}'] = 'Debilidad: ' + es; EN5[f'parasitafilia.weakness.{k}'] = 'Weakness: ' + en
for f, extra in (('es_cl', ES5), ('es_es', ES5), ('es_mx', ES5), ('en_us', EN5)):
    path = f'{A}/lang/{f}.json'
    data = json.load(open(path, encoding='utf-8')); data.update(extra); w(path, data)
print('etapa 5 ok')

# Capullo de fusión
for f, name, forming in (('es_cl', 'Capullo de fusión', 'Los infectados del mar empiezan a fundirse en una sola masa...'),
                         ('es_es', 'Capullo de fusión', 'Los infectados del mar empiezan a fundirse en una sola masa...'),
                         ('es_mx', 'Capullo de fusión', 'Los infectados del mar empiezan a fundirse en una sola masa...'),
                         ('en_us', 'Fusion Cocoon', 'The infected of the sea begin to merge into a single mass...')):
    path = f'{A}/lang/{f}.json'
    data = json.load(open(path, encoding='utf-8'))
    data['entity.parasitafilia.capullo_fusion'] = name
    data['parasitafilia.leviathan.forming'] = forming
    w(path, data)
w(f'{D}/loot_table/entities/capullo_fusion.json', {'type': 'minecraft:entity', 'pools': [drop(f'{M}:carne_parasitaria', 2, 5), drop(f'{M}:muestra_parasitaria', 1, 2)]})
print('capullo datos ok')

# ===================== 0.6.0 =====================
NEW6 = ['frasco_captura', 'frasco_rastrero', 'neutralizador_olor', 'escaner_campo', 'diario_brote', 'excavador_spawn_egg', 'recolector_spawn_egg', 'carronero_spawn_egg']
for it in NEW6:
    w(f'{A}/items/{it}.json', {'model': {'type': 'minecraft:model', 'model': f'{M}:item/{it}'}})
    w(f'{A}/models/item/{it}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{M}:item/{it}'}})
# Dispersor atmosférico
w(f'{A}/blockstates/dispersor.json', {'variants': {f'activo={a},carga={c}': {'model': f'{M}:block/dispersor' + ('_on' if a == 'true' else '')}
    for a in ('true', 'false') for c in range(9)}})
for n, top in (('dispersor', 'dispersor_top'), ('dispersor_on', 'dispersor_top_on')):
    w(f'{A}/models/block/{n}.json', {'parent': 'minecraft:block/cube_bottom_top', 'textures': {
        'top': f'{M}:block/{top}', 'bottom': f'{M}:block/dispersor_top', 'side': f'{M}:block/dispersor_side'}})
simple_block('dispersor')
w(f'{V}/tags/block/mineable/pickaxe.json', {'values': [f'{M}:sensor_infeccion', f'{M}:purificador', f'{M}:torreta',
    f'{M}:muro_contencion', f'{M}:trampa_acido', f'{M}:dispersor']})
# Botín
w(f'{D}/loot_table/entities/excavador.json', {'type': 'minecraft:entity', 'pools': [drop(f'{M}:quitina', 2, 4), drop('minecraft:cobblestone', 1, 4), drop(f'{M}:nucleo_evolutivo', 1, 1, 0.12)]})
w(f'{D}/loot_table/entities/recolector.json', {'type': 'minecraft:entity', 'pools': [drop(f'{M}:carne_parasitaria', 0, 2), drop('minecraft:emerald', 0, 1, 0.3)]})
# Recetas
shaped('frasco_captura', [' W ', 'GQG', ' G '], {'W': '#minecraft:planks', 'G': 'minecraft:glass', 'Q': f'{M}:quitina'}, f'{M}:frasco_captura', 2, 'misc')
w(f'{D}/recipe/neutralizador_olor.json', {'type': 'minecraft:crafting_shapeless', 'category': 'misc',
    'ingredients': ['minecraft:glass_bottle', f'{M}:glandula_acida', 'minecraft:charcoal', 'minecraft:dried_kelp'],
    'result': {'id': f'{M}:neutralizador_olor', 'count': 2}})
shaped('escaner_campo', ['ICI', 'GNG', 'IRI'], {'I': 'minecraft:iron_ingot', 'C': 'minecraft:copper_ingot', 'G': 'minecraft:glass_pane',
    'N': f'{M}:nucleo_evolutivo', 'R': 'minecraft:redstone'}, f'{M}:escaner_campo', 1, 'equipment')
w(f'{D}/recipe/diario_brote.json', {'type': 'minecraft:crafting_shapeless', 'category': 'misc',
    'ingredients': ['minecraft:book', f'{M}:carne_parasitaria'], 'result': {'id': f'{M}:diario_brote'}})
shaped('dispersor', ['INI', 'IPI', 'DDD'], {'I': 'minecraft:iron_block', 'N': f'{M}:nucleo_evolutivo', 'P': f'{M}:purificador',
    'D': 'minecraft:diamond_block'}, f'{M}:dispersor', 1, 'building')
# Aparición
spawns('parasitos_06', '#minecraft:is_overworld', [('excavador', 4, 1, 1), ('recolector', 8, 1, 2), ('carronero', 5, 1, 1)])
w(f'{D}/loot_table/entities/carronero.json', {'type': 'minecraft:entity', 'pools': [drop(f'{M}:carne_parasitaria', 2, 5), drop(f'{M}:biomasa', 1, 3), drop(f'{M}:nucleo_evolutivo', 1, 1, 0.1)]})
# Bioma infectado (solo lo aplica la colmena en fase 3+ sobre chunks existentes)
w(f'{D}/worldgen/biome/infectado.json', {
    'attributes': {
        'minecraft:audio/ambient_sounds': {'additions': {'sound': f'{M}:colmena.susurro', 'tick_chance': 0.002}},
        'minecraft:visual/ambient_particles': [{'particle': {'type': 'minecraft:crimson_spore'}, 'probability': 0.006}],
        'minecraft:visual/fog_color': '#6a2a34', 'minecraft:visual/sky_color': '#8a4a58'},
    'carvers': [], 'downfall': 0.6, 'effects': {'water_color': '#7a1f3d', 'grass_color': '#6e3a3a', 'foliage_color': '#5a2a30'},
    'features': [[] for _ in range(11)], 'has_precipitation': True, 'spawn_costs': {},
    'spawners': {'ambient': [], 'axolotls': [], 'creature': [], 'misc': [], 'underground_water_creature': [], 'water_ambient': [], 'water_creature': [],
        'monster': [{'type': f'{M}:rastrero', 'weight': 40, 'minCount': 2, 'maxCount': 4},
                    {'type': f'{M}:infectado_zombie', 'weight': 30, 'minCount': 1, 'maxCount': 3},
                    {'type': f'{M}:emboscador', 'weight': 15, 'minCount': 1, 'maxCount': 2},
                    {'type': f'{M}:escupidor', 'weight': 15, 'minCount': 1, 'maxCount': 2},
                    {'type': f'{M}:recolector', 'weight': 8, 'minCount': 1, 'maxCount': 2},
                    {'type': f'{M}:excavador', 'weight': 5, 'minCount': 1, 'maxCount': 1},
                    {'type': f'{M}:carronero', 'weight': 6, 'minCount': 1, 'maxCount': 1},
                    {'type': f'{M}:bruto', 'weight': 4, 'minCount': 1, 'maxCount': 1}]},
    'temperature': 0.8})
adv('cura', 'investigador', f'{M}:dispersor', IMPOSSIBLE, 'challenge')

ES6 = {
    'entity.parasitafilia.excavador': 'Excavador', 'entity.parasitafilia.recolector': 'Recolector',
    'entity.parasitafilia.carronero': 'Carroñero', 'item.parasitafilia.carronero_spawn_egg': 'Huevo de carroñero',
    'parasitafilia.weakness.carronero': 'Debilidad: no pelea. Mátalo primero con fuego o a distancia; lleno revienta en contagio.',
    'item.parasitafilia.excavador_spawn_egg': 'Huevo de excavador', 'item.parasitafilia.recolector_spawn_egg': 'Huevo de recolector',
    'item.parasitafilia.frasco_captura': 'Frasco de captura', 'item.parasitafilia.frasco_rastrero': 'Frasco con rastrero',
    'item.parasitafilia.neutralizador_olor': 'Neutralizador de olor', 'item.parasitafilia.escaner_campo': 'Escáner de campo',
    'item.parasitafilia.diario_brote': 'Diario del brote', 'block.parasitafilia.dispersor': 'Dispersor atmosférico',
    'effect.parasitafilia.sin_olor': 'Sin olor',
    'parasitafilia.evo.0': 'Primitivo', 'parasitafilia.evo.1': 'Adaptado', 'parasitafilia.evo.2': 'Puro',
    'parasitafilia.evo_name.1': '%s adaptado', 'parasitafilia.evo_name.2': '%s puro',
    'parasitafilia.hud.phase': '☣ Fase %s', 'parasitafilia.hud.blood_moon': '☾ Luna de sangre', 'parasitafilia.hud.acid_rain': '☂ Lluvia ácida',
    'parasitafilia.zone.clean': 'Zona limpia', 'parasitafilia.zone.enter': 'Zona infectada',
    'parasitafilia.zone.enter.sub': 'Fase %s · %s · %s · %s regiones',
    'parasitafilia.trend.up': 'creciendo', 'parasitafilia.trend.down': 'retrocediendo', 'parasitafilia.trend.flat': 'estable',
    'parasitafilia.bloodmoon.title': 'Luna de sangre', 'parasitafilia.bloodmoon.sub': 'La colmena despierta. No duermas esta noche.',
    'parasitafilia.bloodmoon.end': 'La luna de sangre se desvanece...',
    'parasitafilia.acidrain.burn': 'La lluvia ácida te quema. Un casco de quitina te protegería.',
    'parasitafilia.village.fallen': '☣ Una aldea cayó ante la colmena cerca de %s, %s',
    'parasitafilia.siege.warn.title': 'Asedio inminente', 'parasitafilia.siege.warn.sub': 'La colmena va hacia tu base (%s, %s)',
    'parasitafilia.siege.start.title': '¡ASEDIO!', 'parasitafilia.siege.start.sub': 'Defiende tu base',
    'parasitafilia.siege.wave': 'Oleada %s de 3', 'parasitafilia.siege.commander': 'Comandante de asedio',
    'parasitafilia.siege.broken': '¡El comandante cayó! El asedio se rompe.', 'parasitafilia.siege.survived': 'Sobreviviste al asedio.',
    'parasitafilia.siege.missed': '☣ No estabas en tu base: la colmena la sembró de biomasa (%s, %s)',
    'parasitafilia.horde.near': '☣ Una horda migratoria pasa cerca: %s, %s', 'parasitafilia.horde.destroyed': 'La horda fue destruida.',
    'parasitafilia.jar.too_strong': 'Está demasiado sano para atraparlo: hiérelo primero.',
    'parasitafilia.jar.shakes': 'El frasco se agita... (%s parásitos cerca)',
    'parasitafilia.scanner.header': '— Escáner de campo —', 'parasitafilia.scanner.health': 'Vida: %s / %s',
    'parasitafilia.scanner.stage': 'Etapa: %s', 'parasitafilia.scanner.mutations': 'Mutaciones: %s',
    'parasitafilia.scanner.none_mut': 'ninguna', 'parasitafilia.scanner.none': 'Nada que escanear.',
    'parasitafilia.market.need': 'El aldeano quiere %s carnes parasitarias.',
    'parasitafilia.map.hordes': 'H = horda migratoria',
    'parasitafilia.dispersor.research': 'Necesitas investigación nivel 4 para cargarlo.',
    'parasitafilia.dispersor.charge': 'Carga: %s / 8 (núcleos +1, vacunas III +2)',
    'parasitafilia.dispersor.start': '☁ El dispersor atmosférico libera la vacuna. Protégelo 2 minutos.',
    'parasitafilia.dispersor.done': '✦ La vacuna se esparció: esta colmena ha sido curada.',
    'parasitafilia.diary.title': 'DIARIO DEL BROTE', 'parasitafilia.diary.empty': 'Todavía no hay nada que contar.',
    'parasitafilia.diary.day': 'Día %s:', 'parasitafilia.diary.phase': 'una colmena llegó a fase %s en %s, %s.',
    'parasitafilia.diary.bloodmoon': 'luna de sangre.', 'parasitafilia.diary.village': 'cayó la aldea de %s, %s.',
    'parasitafilia.diary.siege': 'asedio a la base de %s (%s, %s).', 'parasitafilia.diary.siege_won': '%s rompió un asedio.',
    'parasitafilia.diary.horde_arrived': 'una horda llegó a la colmena de %s, %s.', 'parasitafilia.diary.horde_destroyed': 'una horda fue destruida.',
    'parasitafilia.diary.cure': 'el dispersor curó la colmena de %s, %s.',
    'parasitafilia.intro.reina': 'La madre de la colmena', 'parasitafilia.intro.gusano': 'El que se arrastra bajo tus pies',
    'parasitafilia.intro.leviatan': 'La pesadilla de las profundidades', 'parasitafilia.intro.corazon_colmena': 'Todo late por él',
    'parasitafilia.intro.infectado_wither': 'Ni la muerte lo detuvo', 'parasitafilia.intro.infectado_ender_dragon': 'La colmena alcanzó el cielo del End',
    'parasitafilia.intro.bruto': 'Comandante de asedio',
    'subtitles.parasitafilia.musica': 'Música',
    'advancements.parasitafilia.cura.title': 'Vacuna atmosférica', 'advancements.parasitafilia.cura.description': 'Cura una colmena entera con el dispersor.',
    'parasitafilia.weakness.excavador': 'Debilidad: muros de contención y obsidiana lo frenan. Lento al cavar.',
    'parasitafilia.weakness.recolector': 'Debilidad: huye de ti. Mátalo antes de que llegue al nodo y recupera lo robado.',
}
EN6 = {
    'entity.parasitafilia.excavador': 'Digger', 'entity.parasitafilia.recolector': 'Gatherer',
    'entity.parasitafilia.carronero': 'Scavenger', 'item.parasitafilia.carronero_spawn_egg': 'Scavenger Spawn Egg',
    'parasitafilia.weakness.carronero': 'Weakness: it does not fight. Kill it first with fire or from range; when full it bursts into contagion.',
    'item.parasitafilia.excavador_spawn_egg': 'Digger Spawn Egg', 'item.parasitafilia.recolector_spawn_egg': 'Gatherer Spawn Egg',
    'item.parasitafilia.frasco_captura': 'Capture Jar', 'item.parasitafilia.frasco_rastrero': 'Jar with Crawler',
    'item.parasitafilia.neutralizador_olor': 'Scent Neutralizer', 'item.parasitafilia.escaner_campo': 'Field Scanner',
    'item.parasitafilia.diario_brote': 'Outbreak Journal', 'block.parasitafilia.dispersor': 'Atmospheric Disperser',
    'effect.parasitafilia.sin_olor': 'Scentless',
    'parasitafilia.evo.0': 'Primitive', 'parasitafilia.evo.1': 'Adapted', 'parasitafilia.evo.2': 'Pure',
    'parasitafilia.evo_name.1': 'Adapted %s', 'parasitafilia.evo_name.2': 'Pure %s',
    'parasitafilia.hud.phase': '☣ Phase %s', 'parasitafilia.hud.blood_moon': '☾ Blood Moon', 'parasitafilia.hud.acid_rain': '☂ Acid Rain',
    'parasitafilia.zone.clean': 'Clean zone', 'parasitafilia.zone.enter': 'Infected zone',
    'parasitafilia.zone.enter.sub': 'Phase %s · %s · %s · %s regions',
    'parasitafilia.trend.up': 'growing', 'parasitafilia.trend.down': 'receding', 'parasitafilia.trend.flat': 'stable',
    'parasitafilia.bloodmoon.title': 'Blood Moon', 'parasitafilia.bloodmoon.sub': 'The hive awakens. Do not sleep tonight.',
    'parasitafilia.bloodmoon.end': 'The blood moon fades...',
    'parasitafilia.acidrain.burn': 'The acid rain burns you. A chitin helmet would protect you.',
    'parasitafilia.village.fallen': '☣ A village fell to the hive near %s, %s',
    'parasitafilia.siege.warn.title': 'Siege incoming', 'parasitafilia.siege.warn.sub': 'The hive is heading for your base (%s, %s)',
    'parasitafilia.siege.start.title': 'SIEGE!', 'parasitafilia.siege.start.sub': 'Defend your base',
    'parasitafilia.siege.wave': 'Wave %s of 3', 'parasitafilia.siege.commander': 'Siege Commander',
    'parasitafilia.siege.broken': 'The commander fell! The siege breaks.', 'parasitafilia.siege.survived': 'You survived the siege.',
    'parasitafilia.siege.missed': '☣ You were away: the hive seeded your base with biomass (%s, %s)',
    'parasitafilia.horde.near': '☣ A migrating horde passes nearby: %s, %s', 'parasitafilia.horde.destroyed': 'The horde was destroyed.',
    'parasitafilia.jar.too_strong': 'It is too healthy to catch: wound it first.',
    'parasitafilia.jar.shakes': 'The jar rattles... (%s parasites nearby)',
    'parasitafilia.scanner.header': '— Field Scanner —', 'parasitafilia.scanner.health': 'Health: %s / %s',
    'parasitafilia.scanner.stage': 'Stage: %s', 'parasitafilia.scanner.mutations': 'Mutations: %s',
    'parasitafilia.scanner.none_mut': 'none', 'parasitafilia.scanner.none': 'Nothing to scan.',
    'parasitafilia.market.need': 'The villager wants %s parasitic flesh.',
    'parasitafilia.map.hordes': 'H = migrating horde',
    'parasitafilia.dispersor.research': 'You need research level 4 to charge it.',
    'parasitafilia.dispersor.charge': 'Charge: %s / 8 (cores +1, vaccines III +2)',
    'parasitafilia.dispersor.start': '☁ The atmospheric disperser releases the vaccine. Protect it for 2 minutes.',
    'parasitafilia.dispersor.done': '✦ The vaccine spread: this hive has been cured.',
    'parasitafilia.diary.title': 'OUTBREAK JOURNAL', 'parasitafilia.diary.empty': 'Nothing to tell yet.',
    'parasitafilia.diary.day': 'Day %s:', 'parasitafilia.diary.phase': 'a hive reached phase %s at %s, %s.',
    'parasitafilia.diary.bloodmoon': 'blood moon.', 'parasitafilia.diary.village': 'the village at %s, %s fell.',
    'parasitafilia.diary.siege': "siege on %s's base (%s, %s).", 'parasitafilia.diary.siege_won': '%s broke a siege.',
    'parasitafilia.diary.horde_arrived': 'a horde reached the hive at %s, %s.', 'parasitafilia.diary.horde_destroyed': 'a horde was destroyed.',
    'parasitafilia.diary.cure': 'the disperser cured the hive at %s, %s.',
    'parasitafilia.intro.reina': 'Mother of the hive', 'parasitafilia.intro.gusano': 'What crawls beneath your feet',
    'parasitafilia.intro.leviatan': 'Nightmare of the deep', 'parasitafilia.intro.corazon_colmena': 'Everything beats for it',
    'parasitafilia.intro.infectado_wither': 'Not even death stopped it', 'parasitafilia.intro.infectado_ender_dragon': 'The hive reached the sky of the End',
    'parasitafilia.intro.bruto': 'Siege Commander',
    'subtitles.parasitafilia.musica': 'Music',
    'advancements.parasitafilia.cura.title': 'Atmospheric Vaccine', 'advancements.parasitafilia.cura.description': 'Cure an entire hive with the disperser.',
    'parasitafilia.weakness.excavador': 'Weakness: containment walls and obsidian stop it. Slow while digging.',
    'parasitafilia.weakness.recolector': 'Weakness: it flees from you. Kill it before it reaches the node and recover the loot.',
}
for f, extra in (('es_cl', ES6), ('es_es', ES6), ('es_mx', ES6), ('en_us', EN6)):
    path = f'{A}/lang/{f}.json'
    data = json.load(open(path, encoding='utf-8')); data.update(extra); w(path, data)
print('0.6.0 datos ok')

# ---- 0.6.3: la colmena se retira rápido con azada (y pala) ----
HIVE_BLOCKS = [f'{M}:biomasa', f'{M}:tendones', f'{M}:saco_esporas', f'{M}:ojo_colmena']
w(f'{V}/tags/block/mineable/hoe.json', {'replace': False, 'values': HIVE_BLOCKS})
w(f'{V}/tags/block/mineable/shovel.json', {'replace': False, 'values': HIVE_BLOCKS})
for f, txt in (('es_cl', None), ('es_es', None), ('es_mx', None), ('en_us', None)):
    pass
print('0.6.3 etiquetas ok')

# ===================== 0.7.0: focos subterráneos =====================
w(f'{A}/blockstates/foco_colmena.json', {'variants': {'': {'model': f'{M}:block/foco_colmena'}}})
w(f'{A}/models/block/foco_colmena.json', {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'{M}:block/foco_colmena'}})
simple_block('foco_colmena')
w(f'{D}/loot_table/blocks/foco_colmena.json', {'type': 'minecraft:block', 'pools': [drop(f'{M}:nucleo_evolutivo', 2, 4), drop(f'{M}:carne_parasitaria', 3, 6)]})
w(f'{V}/tags/block/mineable/pickaxe.json', {'values': [f'{M}:sensor_infeccion', f'{M}:purificador', f'{M}:torreta',
    f'{M}:muro_contencion', f'{M}:trampa_acido', f'{M}:dispersor', f'{M}:foco_colmena']})
w(f'{V}/tags/block/needs_iron_tool.json', {'values': [f'{M}:muro_contencion', f'{M}:torreta', f'{M}:foco_colmena']})
adv('foco', 'investigador', f'{M}:foco_colmena', IMPOSSIBLE, 'goal')
# Mareas: el agua cerca de un foco marino pasa de rosa a rojo, a rojo oscuro y a negro
MAREAS = [('marea_1', '#b0607a', '#8a5a70'), ('marea_2', '#a8202e', '#7a3040'), ('marea_3', '#4e0a12', '#3a1a20'), ('marea_4', '#0a0204', '#120608')]
for name, water, fog in MAREAS:
    w(f'{D}/worldgen/biome/{name}.json', {
        'attributes': {'minecraft:visual/fog_color': fog,
                       'minecraft:visual/ambient_particles': [{'particle': {'type': 'minecraft:crimson_spore'}, 'probability': 0.002}]},
        'carvers': [], 'downfall': 0.5, 'effects': {'water_color': water},
        'features': [[] for _ in range(11)], 'has_precipitation': True, 'spawn_costs': {},
        'spawners': {'ambient': [], 'axolotls': [], 'creature': [], 'misc': [], 'underground_water_creature': [],
            'water_ambient': [{'type': 'minecraft:cod', 'weight': 6, 'minCount': 2, 'maxCount': 4}],
            'water_creature': [{'type': 'minecraft:squid', 'weight': 2, 'minCount': 1, 'maxCount': 2}],
            'monster': [{'type': 'minecraft:drowned', 'weight': 5, 'minCount': 1, 'maxCount': 1},
                        {'type': f'{M}:infectado_drowned', 'weight': 10, 'minCount': 1, 'maxCount': 2}]},
        'temperature': 0.5})
ES7 = {
    'block.parasitafilia.foco_colmena': 'Foco de la colmena',
    'parasitafilia.foco.heard': 'Algo late bajo tus pies...',
    'parasitafilia.foco.surfaced': '☣ La colmena se abrió paso a la superficie en %s, %s',
    'parasitafilia.foco.surfaced_ocean': '☣ La colmena se abrió paso al fondo del mar en %s, %s. El agua empieza a teñirse.',
    'parasitafilia.foco.destroyed': '✦ Destruiste un foco de la colmena. Su crecimiento se detiene.',
    'parasitafilia.diary.foco': 'algo empezó a latir bajo tierra.',
    'parasitafilia.diary.foco_surfaced': 'la colmena salió a la superficie en %s, %s.',
    'parasitafilia.diary.foco_destroyed': 'destruyeron el foco de %s, %s.',
    'parasitafilia.event.spores': 'La tierra late... la colmena se agita.',
    'advancements.parasitafilia.foco.title': 'Arrancado de raíz', 'advancements.parasitafilia.foco.description': 'Destruye un foco subterráneo de la colmena.',
    'parasitafilia.weakness.foco': 'Debilidad: si destruyes su núcleo con un pico de hierro o mejor, deja de crecer.',
}
EN7 = {
    'block.parasitafilia.foco_colmena': 'Hive Focus',
    'parasitafilia.foco.heard': 'Something is beating beneath your feet...',
    'parasitafilia.foco.surfaced': '☣ The hive broke through to the surface at %s, %s',
    'parasitafilia.foco.surfaced_ocean': '☣ The hive broke through the seabed at %s, %s. The water begins to stain.',
    'parasitafilia.foco.destroyed': '✦ You destroyed a hive focus. Its growth stops.',
    'parasitafilia.diary.foco': 'something began to beat underground.',
    'parasitafilia.diary.foco_surfaced': 'the hive surfaced at %s, %s.',
    'parasitafilia.diary.foco_destroyed': 'the focus at %s, %s was destroyed.',
    'parasitafilia.event.spores': 'The ground throbs... the hive stirs.',
    'advancements.parasitafilia.foco.title': 'Uprooted', 'advancements.parasitafilia.foco.description': 'Destroy an underground hive focus.',
    'parasitafilia.weakness.foco': 'Weakness: break its core with an iron pickaxe or better and it stops growing.',
}
for f, extra in (('es_cl', ES7), ('es_es', ES7), ('es_mx', ES7), ('en_us', EN7)):
    path = f'{A}/lang/{f}.json'
    data = json.load(open(path, encoding='utf-8')); data.update(extra); w(path, data)
print('0.7.0 datos ok')

# ===================== 0.7.3: visor de colmena y pulso del escáner =====================
w(f'{A}/equipment/visor.json', {'layers': {'humanoid': [{'texture': f'{M}:visor'}]}})
w(f'{A}/items/visor_colmena.json', {'model': {'type': 'minecraft:model', 'model': f'{M}:item/visor_colmena'}})
w(f'{A}/models/item/visor_colmena.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{M}:item/visor_colmena'}})
shaped('visor_colmena', ['QNQ', 'T T'], {'Q': f'{M}:quitina', 'N': f'{M}:nucleo_evolutivo', 'T': 'minecraft:tinted_glass'}, f'{M}:visor_colmena')
ES73 = {'item.parasitafilia.visor_colmena': 'Visor de colmena',
        'parasitafilia.scanner.pulse': 'Pulso: %s parásitos marcados durante 10 s'}
EN73 = {'item.parasitafilia.visor_colmena': 'Hive Visor',
        'parasitafilia.scanner.pulse': 'Pulse: %s parasites marked for 10 s'}
for f, extra in (('es_cl', ES73), ('es_es', ES73), ('es_mx', ES73), ('en_us', EN73)):
    path = f'{A}/lang/{f}.json'
    data = json.load(open(path, encoding='utf-8')); data.update(extra); w(path, data)
print('0.7.3 datos ok')

# ===================== 0.8.0: restos de carne =====================
w(f'{A}/blockstates/restos.json', {'variants': {'': {'model': f'{M}:block/restos'}}})
w(f'{A}/models/block/restos.json', {'parent': 'minecraft:block/carpet', 'render_type': 'minecraft:cutout', 'textures': {'wool': f'{M}:block/restos'}})
w(f'{V}/tags/block/mineable/hoe.json', {'replace': False, 'values': HIVE_BLOCKS + [f'{M}:restos']})
for f, nm in (('es_cl', 'Restos de carne'), ('es_es', 'Restos de carne'), ('es_mx', 'Restos de carne'), ('en_us', 'Flesh Remains')):
    path = f'{A}/lang/{f}.json'
    data = json.load(open(path, encoding='utf-8')); data['block.parasitafilia.restos'] = nm; w(path, data)
print('0.8.0 datos ok')

# ===================== 0.8.4 =====================
L84 = {
    'es': {'entity.parasitafilia.reforma': 'Carne reformante',
           'parasitafilia.creeper.tier1': 'Abominación', 'parasitafilia.creeper.tier2': 'Coloso de carne',
           'parasitafilia.reforma.start': 'La carne del creeper no se queda quieta... se está juntando otra vez.',
           'parasitafilia.reforma.born': 'Se reformó tras devorar %s bloques de biomasa',
           'parasitafilia.diary.reforma': 'Un creeper estalló y su carne se reformó en algo peor cerca de %s, %s'},
    'en': {'entity.parasitafilia.reforma': 'Reforming Flesh',
           'parasitafilia.creeper.tier1': 'Abomination', 'parasitafilia.creeper.tier2': 'Flesh Colossus',
           'parasitafilia.reforma.start': 'The creeper\'s flesh won\'t stay still... it is pulling itself back together.',
           'parasitafilia.reforma.born': 'It reformed after devouring %s biomass blocks',
           'parasitafilia.diary.reforma': 'A creeper burst and its flesh reformed into something worse near %s, %s'},
}
for f in ('es_cl', 'es_es', 'es_mx', 'en_us'):
    path = f'{A}/lang/{f}.json'
    data = json.load(open(path, encoding='utf-8')); data.update(L84['en' if f == 'en_us' else 'es']); w(path, data)
w(f'{D}/loot_table/entities/reforma.json', {'type': 'minecraft:entity', 'pools': [drop(f'{M}:carne_parasitaria', 3, 7), drop(f'{M}:muestra_parasitaria', 1, 3)]})
print('0.8.4 datos ok')

# ===================== 0.8.5 =====================
for f in ('es_cl', 'es_es', 'es_mx', 'en_us'):
    path = f'{A}/lang/{f}.json'
    data = json.load(open(path, encoding='utf-8'))
    if f == 'en_us':
        data['parasitafilia.creeper.tierN'] = 'Flesh Colossus · Stage %s'
        data['parasitafilia.reforma.born'] = 'It devoured %s biomass blocks · power ×%s'
    else:
        data['parasitafilia.creeper.tierN'] = 'Coloso de carne · Etapa %s'
        data['parasitafilia.reforma.born'] = 'Devoró %s bloques de biomasa · poder ×%s'
    w(path, data)
print('0.8.5 datos ok')

# ===================== 0.8.6 =====================
TRAITS_ES = ['brazos humanos', 'costillas y cráneo', 'ojos y colmillos de araña', 'brazos del End', 'cuernos y pelaje',
             'varas de blaze', 'púas de guardián', 'bolsas de baba', 'alas de membrana', 'placas de hierro']
TRAITS_EN = ['human arms', 'ribs and skull', 'spider eyes and fangs', 'End arms', 'horns and fur',
             'blaze rods', 'guardian spikes', 'slime sacs', 'membrane wings', 'iron plates']
for f in ('es_cl', 'es_es', 'es_mx', 'en_us'):
    path = f'{A}/lang/{f}.json'
    data = json.load(open(path, encoding='utf-8'))
    en = f == 'en_us'
    for i, t in enumerate(TRAITS_EN if en else TRAITS_ES): data[f'parasitafilia.trait.{i}'] = t
    data['parasitafilia.creeper.devour'] = '%s devoured %s' if en else '%s devoró a %s'
    data['parasitafilia.creeper.devour_trait'] = '%s devoured %s and grew its %s' if en else '%s devoró a %s y le salieron %s'
    w(path, data)
print('0.8.6 datos ok')

# ===================== 0.8.7 =====================
L87 = {
    'es': {'parasitafilia.end.cross': 'Un enderman infectado se desvaneció hacia el End... y se llevó la colmena con él.',
           'parasitafilia.end.dragon': 'Dragón Infectado',
           'parasitafilia.end.enraged': 'La colmena despierta dentro del dragón.',
           'parasitafilia.end.dead': 'El Dragón Infectado cae, pero la carne sigue cubriendo la isla.',
           'parasitafilia.diary.end': 'Un enderman infectado cruzó al End desde cerca de %s, %s. El dragón ya no es el mismo.'},
    'en': {'parasitafilia.end.cross': 'An infected enderman faded toward the End... and took the hive with it.',
           'parasitafilia.end.dragon': 'Infected Dragon',
           'parasitafilia.end.enraged': 'The hive awakens inside the dragon.',
           'parasitafilia.end.dead': 'The Infected Dragon falls, but the flesh still covers the island.',
           'parasitafilia.diary.end': 'An infected enderman crossed into the End from near %s, %s. The dragon is not the same anymore.'},
}
for f in ('es_cl', 'es_es', 'es_mx', 'en_us'):
    path = f'{A}/lang/{f}.json'
    data = json.load(open(path, encoding='utf-8')); data.update(L87['en' if f == 'en_us' else 'es']); w(path, data)
print('0.8.7 datos ok')

# ===================== 0.9.0 =====================
it = 'esfera_infeccion'
w(f'{A}/items/{it}.json', {'model': {'type': 'minecraft:model', 'model': f'{M}:item/{it}'}})
w(f'{A}/models/item/{it}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{M}:item/{it}'}})
ENCH = {
    'purga': {'supported_items': f'#{M}:encantable/arma', 'primary_items': '#minecraft:swords',
              'exclusive_set': '#minecraft:exclusive_set/damage', 'weight': 5, 'max_level': 5,
              'min_cost': {'base': 5, 'per_level_above_first': 8}, 'max_cost': {'base': 25, 'per_level_above_first': 8},
              'anvil_cost': 2, 'slots': ['mainhand']},
    'cauterio': {'supported_items': f'#{M}:encantable/arma', 'weight': 2, 'max_level': 2,
                 'min_cost': {'base': 10, 'per_level_above_first': 20}, 'max_cost': {'base': 60, 'per_level_above_first': 20},
                 'anvil_cost': 4, 'slots': ['mainhand']},
    'asepsia': {'supported_items': f'#{M}:encantable/armadura', 'weight': 5, 'max_level': 4,
                'min_cost': {'base': 3, 'per_level_above_first': 7}, 'max_cost': {'base': 23, 'per_level_above_first': 7},
                'anvil_cost': 2, 'slots': ['armor']},
}
# Etiquetas propias (en 26.2 no existen todas las 'enchantable/...' de vanilla; swords/axes/*_armor se definen abajo)
w(f'{D}/tags/item/encantable/arma.json', {'values': ['#minecraft:swords', '#minecraft:axes']})
w(f'{D}/tags/item/encantable/armadura.json', {'values': ['#minecraft:head_armor', '#minecraft:chest_armor', '#minecraft:leg_armor', '#minecraft:foot_armor']})
for name, e in ENCH.items():
    w(f'{D}/enchantment/{name}.json', {'description': {'translate': f'enchantment.{M}.{name}'}, **e})
TAGS = 'src/main/resources/data/minecraft/tags'
for tag in ('in_enchanting_table', 'non_treasure', 'tradeable'):
    w(f'{TAGS}/enchantment/{tag}.json', {'replace': False, 'values': [f'{M}:{n}' for n in ENCH]})
w(f'{TAGS}/enchantment/exclusive_set/damage.json', {'replace': False, 'values': [f'{M}:purga']})
# El equipo de quitina entra en las etiquetas vanilla para poder encantarse en la mesa y el yunque
for tag, items in {'swords': ['espada_quitina'], 'axes': ['hacha_quitina'], 'head_armor': ['casco_quitina', 'visor_colmena'],
                   'chest_armor': ['peto_quitina'], 'leg_armor': ['grebas_quitina'], 'foot_armor': ['botas_quitina']}.items():
    w(f'{TAGS}/item/{tag}.json', {'replace': False, 'values': [f'{M}:{i}' for i in items]})
L90 = {
    'es': {'parasitafilia.hydra.name': 'Hydra de la Colmena del End',
           'parasitafilia.hydra.cocoon': 'El dragón se envuelve en carne... algo está creciendo dentro.',
           'parasitafilia.hydra.born': 'Tres cabezas. Seis alas. Una sola colmena.',
           'parasitafilia.hydra.dead': 'La Hydra cae. Sus tres cabezas siguen chillando un buen rato.',
           'item.parasitafilia.esfera_infeccion': 'Esfera de infección', 'entity.parasitafilia.esfera_infeccion': 'Esfera de infección',
           'enchantment.parasitafilia.purga': 'Purga', 'enchantment.parasitafilia.cauterio': 'Cauterio', 'enchantment.parasitafilia.asepsia': 'Asepsia'},
    'en': {'parasitafilia.hydra.name': 'Hive Hydra of the End',
           'parasitafilia.hydra.cocoon': 'The dragon wraps itself in flesh... something is growing inside.',
           'parasitafilia.hydra.born': 'Three heads. Six wings. One hive.',
           'parasitafilia.hydra.dead': 'The Hydra falls. Its three heads keep shrieking for a while.',
           'item.parasitafilia.esfera_infeccion': 'Infection Orb', 'entity.parasitafilia.esfera_infeccion': 'Infection Orb',
           'enchantment.parasitafilia.purga': 'Purge', 'enchantment.parasitafilia.cauterio': 'Cauterize', 'enchantment.parasitafilia.asepsia': 'Asepsis'},
}
for f in ('es_cl', 'es_es', 'es_mx', 'en_us'):
    path = f'{A}/lang/{f}.json'
    data = json.load(open(path, encoding='utf-8')); data.update(L90['en' if f == 'en_us' else 'es']); w(path, data)
print('0.9.0 datos ok')

# ===================== 0.9.2 =====================
SYM = {
    'es': {
        'parasitafilia.symbiont.panel': 'Simbionte', 'parasitafilia.symbiont.points': 'Puntos libres: %s  (ganados: %s)',
        'parasitafilia.symbiont.status': 'Simbionte: %s puntos libres (%s ganados):',
        'parasitafilia.symbiont.can_unlock': 'Ya puedes desbloquear: %s (abre el Órgano simbionte)',
        'parasitafilia.symbiont.unlock': 'Nueva habilidad de simbionte: %s',
        'parasitafilia.symbiont.locked': 'Elige una habilidad activa en el panel (clic derecho con el Órgano).',
        'parasitafilia.symbiont.branch.depredador': 'Depredador', 'parasitafilia.symbiont.branch.colmena': 'Colmena', 'parasitafilia.symbiont.branch.adaptacion': 'Adaptación',
        'parasitafilia.symbiont.node.garras': 'Garras+', 'parasitafilia.symbiont.node.acido': 'Ácido', 'parasitafilia.symbiont.node.frenesi': 'Frenesí',
        'parasitafilia.symbiont.node.llamada': 'Llamada', 'parasitafilia.symbiont.node.camuflaje': 'Camuflaje', 'parasitafilia.symbiont.node.mente': 'Mente colmena',
        'parasitafilia.symbiont.node.salto': 'Salto', 'parasitafilia.symbiont.node.piel': 'Piel de quitina', 'parasitafilia.symbiont.node.regeneracion': 'Regeneración+',
        'parasitafilia.symbiont.desc.garras': 'Las garras pegan +10 en vez de +6 y cada golpe te cura 1,5.',
        'parasitafilia.symbiont.desc.acido': 'Activa: escupe ácido que daña, envenena y contagia.',
        'parasitafilia.symbiont.desc.frenesi': 'Al devorar a algo: Fuerza II y Velocidad II durante 8 s.',
        'parasitafilia.symbiont.desc.llamada': 'Activa: llama a tres Rastreros que atacan a tu último objetivo (30 s de espera).',
        'parasitafilia.symbiont.desc.camuflaje': 'Agachado sobre la colmena te vuelves invisible.',
        'parasitafilia.symbiont.desc.mente': 'Los parásitos a 16 bloques atacan lo que golpeas; ves a los parásitos al doble de distancia.',
        'parasitafilia.symbiont.desc.salto': 'Salto potenciado permanente.',
        'parasitafilia.symbiont.desc.piel': '+4 de armadura y +2 de dureza permanentes.',
        'parasitafilia.symbiont.desc.regeneracion': 'Regeneras siempre; sobre la colmena, al doble.',
        'parasitafilia.symbiont.tip.active': 'Habilidad activa: se usa con el Órgano agachado.',
        'parasitafilia.symbiont.tip.select': 'Clic para usarla con el Órgano agachado.',
        'parasitafilia.symbiont.tip.locked': 'Necesitas el nodo anterior y %s puntos.',
        'parasitafilia.symbiont.innate': 'Innatas',
        'parasitafilia.symbiont.innate.0': 'Los parásitos te ignoran', 'parasitafilia.symbiont.innate.1': 'Inmune al contagio',
        'parasitafilia.symbiont.innate.2': 'Garras: puños +6 y contagian', 'parasitafilia.symbiont.innate.3': 'Visión de la colmena; regeneras sobre biomasa',
        'parasitafilia.symbiont.innate.4': 'Los aldeanos no comercian', 'parasitafilia.symbiont.innate.5': 'Los gólems de hierro te atacan',
    },
    'en': {
        'parasitafilia.symbiont.panel': 'Symbiont', 'parasitafilia.symbiont.points': 'Free points: %s  (earned: %s)',
        'parasitafilia.symbiont.status': 'Symbiont: %s free points (%s earned):',
        'parasitafilia.symbiont.can_unlock': 'You can now unlock: %s (use the Symbiont Organ)',
        'parasitafilia.symbiont.unlock': 'New symbiont skill: %s',
        'parasitafilia.symbiont.locked': 'Pick an active skill in the panel (right-click the Organ).',
        'parasitafilia.symbiont.branch.depredador': 'Predator', 'parasitafilia.symbiont.branch.colmena': 'Hive', 'parasitafilia.symbiont.branch.adaptacion': 'Adaptation',
        'parasitafilia.symbiont.node.garras': 'Claws+', 'parasitafilia.symbiont.node.acido': 'Acid', 'parasitafilia.symbiont.node.frenesi': 'Frenzy',
        'parasitafilia.symbiont.node.llamada': 'Call', 'parasitafilia.symbiont.node.camuflaje': 'Camouflage', 'parasitafilia.symbiont.node.mente': 'Hive Mind',
        'parasitafilia.symbiont.node.salto': 'Leap', 'parasitafilia.symbiont.node.piel': 'Chitin Skin', 'parasitafilia.symbiont.node.regeneracion': 'Regeneration+',
        'parasitafilia.symbiont.desc.garras': 'Claws deal +10 instead of +6 and each hit heals 1.5.',
        'parasitafilia.symbiont.desc.acido': 'Active: spit acid that hurts, poisons and infects.',
        'parasitafilia.symbiont.desc.frenesi': 'After devouring something: Strength II and Speed II for 8 s.',
        'parasitafilia.symbiont.desc.llamada': 'Active: call three Crawlers that attack your last target (30 s cooldown).',
        'parasitafilia.symbiont.desc.camuflaje': 'Sneaking on the hive makes you invisible.',
        'parasitafilia.symbiont.desc.mente': 'Parasites within 16 blocks attack what you hit; you see parasites twice as far.',
        'parasitafilia.symbiont.desc.salto': 'Permanent jump boost.',
        'parasitafilia.symbiont.desc.piel': '+4 armor and +2 toughness, permanently.',
        'parasitafilia.symbiont.desc.regeneracion': 'You always regenerate; twice as fast on the hive.',
        'parasitafilia.symbiont.tip.active': 'Active skill: used with the Organ while sneaking.',
        'parasitafilia.symbiont.tip.select': 'Click to use it with the Organ while sneaking.',
        'parasitafilia.symbiont.tip.locked': 'Needs the previous node and %s points.',
        'parasitafilia.symbiont.innate': 'Innate',
        'parasitafilia.symbiont.innate.0': 'Parasites ignore you', 'parasitafilia.symbiont.innate.1': 'Immune to contagion',
        'parasitafilia.symbiont.innate.2': 'Claws: fists +6 and infect', 'parasitafilia.symbiont.innate.3': 'Hive vision; regenerate on biomass',
        'parasitafilia.symbiont.innate.4': 'Villagers will not trade', 'parasitafilia.symbiont.innate.5': 'Iron golems attack you',
    },
}
for f in ('es_cl', 'es_es', 'es_mx', 'en_us'):
    path = f'{A}/lang/{f}.json'
    data = json.load(open(path, encoding='utf-8')); data.update(SYM['en' if f == 'en_us' else 'es']); w(path, data)
print('0.9.2 datos ok')

# ===================== 0.9.3 =====================
n = 'gran_purificador'
w(f'{A}/blockstates/{n}.json', {'variants': {'': {'model': f'{M}:block/{n}'}}})
w(f'{A}/models/block/{n}.json', {'parent': 'minecraft:block/cube_bottom_top', 'textures': {
    'top': f'{M}:block/{n}_top', 'bottom': f'{M}:block/{n}_top', 'side': f'{M}:block/{n}_side'}})
w(f'{A}/items/{n}.json', {'model': {'type': 'minecraft:model', 'model': f'{M}:block/{n}'}})
w(f'{D}/loot_table/blocks/{n}.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1,
    'conditions': [{'condition': 'minecraft:survives_explosion'}], 'entries': [{'type': 'minecraft:item', 'name': f'{M}:{n}'}]}]})
for tag in ('mineable/pickaxe', 'needs_iron_tool'):
    path = f'{V}/tags/block/{tag}.json'
    data = json.load(open(path, encoding='utf-8'))
    if f'{M}:{n}' not in data['values']: data['values'].append(f'{M}:{n}')
    w(path, data)
shaped(n, ['NPN', 'PBP', 'NPN'], {'N': f'{M}:nucleo_evolutivo', 'P': f'{M}:purificador', 'B': 'minecraft:beacon'}, f'{M}:{n}', 1, 'misc')
L93 = {
    'es': {f'block.{M}.{n}': 'Gran purificador',
           f'{M}.gran_purificador.progress': 'Gran purificador: pasada al %s%% · %s bloques limpiados · %s pasadas completas'},
    'en': {f'block.{M}.{n}': 'Great Purifier',
           f'{M}.gran_purificador.progress': 'Great Purifier: pass at %s%% · %s blocks cleaned · %s full passes'},
}
for f in ('es_cl', 'es_es', 'es_mx', 'en_us'):
    path = f'{A}/lang/{f}.json'
    data = json.load(open(path, encoding='utf-8')); data.update(L93['en' if f == 'en_us' else 'es']); w(path, data)
print('0.9.3 datos ok')

# ===================== 0.9.4 =====================
it = 'regulador'
w(f'{A}/items/{it}.json', {'model': {'type': 'minecraft:model', 'model': f'{M}:item/{it}'}})
w(f'{A}/models/item/{it}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{M}:item/{it}'}})
w(f'{D}/recipe/{it}.json', {'type': 'minecraft:crafting_shapeless', 'category': 'misc',
    'ingredients': ['minecraft:book', 'minecraft:compass', 'minecraft:redstone', 'minecraft:rotten_flesh'], 'result': {'id': f'{M}:{it}', 'count': 1}})
R94 = {
    'es': {'item.parasitafilia.regulador': 'Regulador de la colmena',
           'parasitafilia.regulador.given': 'Recibiste el Regulador de la colmena: úsalo para ajustar cuándo empieza la infección y qué tan rápido avanza.',
           'parasitafilia.regulador.state.activa': 'Día %s · la infección está activa',
           'parasitafilia.regulador.state.gracia': 'Día %s · en gracia: la infección empieza en %s días',
           'parasitafilia.regulador.state.pausa': 'Día %s · infección en pausa',
           'parasitafilia.regulador.readonly': 'Solo el dueño de la partida o un operador puede cambiar esto.',
           'parasitafilia.regulador.pausa': 'Pausa', 'parasitafilia.regulador.gracia': 'Inicio (días de gracia)',
           'parasitafilia.regulador.expansion': 'Expansión', 'parasitafilia.regulador.evolucion': 'Evolución',
           'parasitafilia.regulador.contagio': 'Contagio', 'parasitafilia.regulador.aparicion': 'Aparición de parásitos',
           'parasitafilia.regulador.focos': 'Focos máximos', 'parasitafilia.regulador.zona_segura': 'Zona segura (spawn)',
           'parasitafilia.regulador.aldeas': 'Proteger aldeas',
           'parasitafilia.regulador.desc.pausa': 'Detiene todo: no nacen focos, no aparecen parásitos, no crece la biomasa, no sube la evolución y nadie se contagia.',
           'parasitafilia.regulador.desc.gracia': 'Días desde el inicio del mundo en que la infección está dormida (igual que la pausa).',
           'parasitafilia.regulador.desc.expansion': 'Velocidad de la biomasa y de los focos (cuevas y canal a la superficie).',
           'parasitafilia.regulador.desc.evolucion': 'Velocidad con que las zonas suben de fase.',
           'parasitafilia.regulador.desc.contagio': 'Duración del contagio que se recibe. En 0 nadie se contagia.',
           'parasitafilia.regulador.desc.aparicion': 'Probabilidad de que aparezcan parásitos de forma natural en zonas infectadas.',
           'parasitafilia.regulador.desc.focos': 'Cuántos focos pueden estar vivos a la vez.',
           'parasitafilia.regulador.desc.zona_segura': 'Radio alrededor del punto de aparición del mundo donde no nacen focos ni aparecen parásitos.',
           'parasitafilia.regulador.desc.aldeas': 'No nacen focos ni aparecen parásitos dentro de las aldeas.',
           'parasitafilia.regulador.preset.tranquila': 'Tranquila', 'parasitafilia.regulador.preset.normal': 'Normal',
           'parasitafilia.regulador.preset.apocalipsis': 'Apocalipsis'},
    'en': {'item.parasitafilia.regulador': 'Hive Regulator',
           'parasitafilia.regulador.given': 'You received the Hive Regulator: use it to set when the infection starts and how fast it spreads.',
           'parasitafilia.regulador.state.activa': 'Day %s · the infection is active',
           'parasitafilia.regulador.state.gracia': 'Day %s · grace period: the infection starts in %s days',
           'parasitafilia.regulador.state.pausa': 'Day %s · infection paused',
           'parasitafilia.regulador.readonly': 'Only the world owner or an operator can change this.',
           'parasitafilia.regulador.pausa': 'Pause', 'parasitafilia.regulador.gracia': 'Start (grace days)',
           'parasitafilia.regulador.expansion': 'Spread', 'parasitafilia.regulador.evolucion': 'Evolution',
           'parasitafilia.regulador.contagio': 'Contagion', 'parasitafilia.regulador.aparicion': 'Parasite spawning',
           'parasitafilia.regulador.focos': 'Max foci', 'parasitafilia.regulador.zona_segura': 'Safe zone (spawn)',
           'parasitafilia.regulador.aldeas': 'Protect villages',
           'parasitafilia.regulador.desc.pausa': 'Stops everything: no foci, no parasite spawns, no biomass growth, no evolution and no contagion.',
           'parasitafilia.regulador.desc.gracia': 'Days from the start of the world during which the infection sleeps (same as pause).',
           'parasitafilia.regulador.desc.expansion': 'Speed of biomass and foci (caves and the channel to the surface).',
           'parasitafilia.regulador.desc.evolucion': 'How fast zones rise in phase.',
           'parasitafilia.regulador.desc.contagio': 'Length of contagion received. At 0 nobody gets infected.',
           'parasitafilia.regulador.desc.aparicion': 'Chance for parasites to spawn naturally in infected zones.',
           'parasitafilia.regulador.desc.focos': 'How many foci can be alive at once.',
           'parasitafilia.regulador.desc.zona_segura': 'Radius around the world spawn where no foci are born and no parasites spawn.',
           'parasitafilia.regulador.desc.aldeas': 'No foci are born and no parasites spawn inside villages.',
           'parasitafilia.regulador.preset.tranquila': 'Calm', 'parasitafilia.regulador.preset.normal': 'Normal',
           'parasitafilia.regulador.preset.apocalipsis': 'Apocalypse'},
}
for f in ('es_cl', 'es_es', 'es_mx', 'en_us'):
    path = f'{A}/lang/{f}.json'
    data = json.load(open(path, encoding='utf-8')); data.update(R94['en' if f == 'en_us' else 'es']); w(path, data)
print('0.9.4 datos ok')

# ===================== 0.9.6 =====================
P96 = {
    'es': {'parasitafilia.perf.title': 'Costo de Parasitafilia (promedio de 5 s; un tick tiene 50 ms)',
           'parasitafilia.perf.parasites': 'Parásitos: %s ms (%s cargados, %s en reposo)', 'parasitafilia.perf.blocks': 'Biomasa: %s ms',
           'parasitafilia.perf.systems': 'Zonas, focos y eventos: %s ms', 'parasitafilia.perf.total': 'Total del mod: %s ms de los %s ms del tick (%s %%)'},
    'en': {'parasitafilia.perf.title': 'Parasitafilia cost (5 s average; a tick has 50 ms)',
           'parasitafilia.perf.parasites': 'Parasites: %s ms (%s loaded, %s resting)', 'parasitafilia.perf.blocks': 'Biomass: %s ms',
           'parasitafilia.perf.systems': 'Zones, foci and events: %s ms', 'parasitafilia.perf.total': 'Mod total: %s ms of the %s ms tick (%s %%)'},
}
for f in ('es_cl', 'es_es', 'es_mx', 'en_us'):
    path = f'{A}/lang/{f}.json'
    data = json.load(open(path, encoding='utf-8')); data.update(P96['en' if f == 'en_us' else 'es']); w(path, data)
print('0.9.6 datos ok')

# ===================== 0.9.7 =====================
# Armas que cortan: ampliables por datapack (p. ej. las de otros mods)
w(f'{D}/tags/item/corta.json', {'replace': False, 'values': ['#minecraft:swords']})
w(f'{D}/tags/item/corta_fuerte.json', {'replace': False, 'values': ['#minecraft:axes']})
w(f'{D}/tags/item/no_corta.json', {'replace': False, 'values': ['#minecraft:pickaxes', '#minecraft:shovels', '#minecraft:hoes', 'minecraft:mace', 'minecraft:trident']})
print('0.9.7 datos ok')
