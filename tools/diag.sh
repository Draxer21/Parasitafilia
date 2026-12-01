#!/bin/bash
# Imprime en el log de CI rutas de clases y firmas de métodos de Minecraft para ajustar el código a 26.2.
JAR=""
for j in $(find build/moddev ~/.gradle/caches/neoformruntime ~/.gradle/caches/modules-2 -name '*.jar' 2>/dev/null | grep -iE 'minecraft|neoforge|neoform'); do
  echo "candidato: $j"
  if unzip -Z1 "$j" 2>/dev/null | grep -q '^net/minecraft/world/entity/Entity.class$'; then JAR="$j"; break; fi
done
echo "JAR: $JAR"
[ -z "$JAR" ] && exit 0
NFJAR=""
for j in $(find ~/.gradle/caches build/moddev -name '*.jar' 2>/dev/null | grep -i neoforge | grep -v sources); do
  if unzip -Z1 "$j" 2>/dev/null | grep -q 'net/neoforged/neoforge/client/event/RegisterGuiLayersEvent.class'; then NFJAR="$j"; break; fi
done
echo "NFJAR: $NFJAR"
CP="$JAR:$NFJAR"
unzip -Z1 "$JAR" > /tmp/all.txt
[ -n "$NFJAR" ] && unzip -Z1 "$NFJAR" >> /tmp/all.txt
while IFS='|' read -r cls filter; do
  [ -z "$cls" ] && continue
  echo "=== $cls ($filter)"
  for path in $(grep -E "/${cls}\.class$" /tmp/all.txt | head -3); do
    c=${path%.class}; c=${c//\//.}
    echo "-- $c"
    if [ -n "$filter" ]; then javap -cp "$CP" -protected "$c" | grep -iE "$filter" | head -300; fi
  done
done < tools/diag.txt
echo "=== Huevos vanilla en el jar"
for j in $(find build/moddev ~/.gradle/caches/neoformruntime -name '*.jar' 2>/dev/null); do unzip -Z1 "$j" 2>/dev/null | grep -E 'textures/item/[a-z_]+_spawn_egg\.png$'; done | sort -u | sed 's|.*/||' | tr '\n' ' '
echo

echo "=== Datos de comercio vanilla"
unzip -Z1 "$JAR" | grep -E '^data/minecraft/(trade_set|villager_trade)/' | head -20
for f in $(unzip -Z1 "$JAR" | grep -E '^data/minecraft/trade_set/cleric' | head -2) $(unzip -Z1 "$JAR" | grep -E '^data/minecraft/villager_trade/cleric' | head -3); do echo "## $f"; unzip -p "$JAR" "$f" | head -c 1500; echo; done

echo "=== Ejemplo de logro vanilla"
for f in data/minecraft/advancement/adventure/kill_a_mob.json data/minecraft/advancement/nether/uneasy_alliance.json; do unzip -p "$JAR" "$f" | head -c 1400; echo; done
