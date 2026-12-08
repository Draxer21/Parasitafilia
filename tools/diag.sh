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
for j in $(find ~/.gradle/caches build/moddev build -name '*.jar' 2>/dev/null | grep -v sources); do
  if unzip -Z1 "$j" 2>/dev/null | grep -q 'net/neoforged/neoforge/network/PacketDistributor.class'; then NFJAR="$j"; echo "NeoForge en: $j"; break; fi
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
echo "=== JSON vanilla"
for f in data/minecraft/enchantment/smite.json data/minecraft/enchantment/fire_aspect.json data/minecraft/tags/item/enchantable/sharp_weapon.json data/minecraft/tags/item/enchantable/fire_aspect.json data/minecraft/tags/item/enchantable/armor.json; do echo "## $f"; unzip -p "$JAR" "$f" | head -c 2500; echo; done
