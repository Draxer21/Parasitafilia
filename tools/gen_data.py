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
w(f'{D}/tags/block/mineable/pickaxe.json', {'values': [f'{M}:sensor_infeccion', f'{M}:purificador']})
w(f'{D}/tags/block/mineable/axe.json', {'values': [f'{M}:laboratorio']})
w(f'{D}/tags/block/mineable/shovel.json', {'values': [f'{M}:biomasa']})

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
