#!/bin/bash
# Imprime en el log de CI rutas de clases y firmas de métodos de Minecraft para ajustar el código a 26.2.
JAR=$(find build/moddev ~/.gradle/caches -name '*.jar' 2>/dev/null | grep -iE 'minecraft|neoforge' | xargs -r ls -S 2>/dev/null | head -1)
echo "JAR: $JAR"
find build/moddev -name '*.jar' 2>/dev/null | head
[ -z "$JAR" ] && exit 0
unzip -Z1 "$JAR" > /tmp/all.txt
while IFS='|' read -r cls filter; do
  [ -z "$cls" ] && continue
  echo "=== $cls ($filter)"
  for path in $(grep -E "/${cls}\.class$" /tmp/all.txt | head -3); do
    c=${path%.class}; c=${c//\//.}
    echo "-- $c"
    if [ -n "$filter" ]; then javap -cp "$JAR" -public "$c" | grep -iE "$filter" | head -25; fi
  done
done < tools/diag.txt
