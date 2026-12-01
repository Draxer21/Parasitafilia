# Parasitafilia (NeoForge 26.2)

Mod de parásitos que infectan, asimilan y evolucionan por fases. Inspirado en el género de
*Scape and Run: Parasites*, con criaturas, nombres, modelos y texturas propios.

## Etapa 1 (v0.1.0)
- **Evolución por fases** (0 Latencia → 5 Apocalipsis), global para el mundo. Los parásitos ganan
  puntos al matar y asimilar; matar parásitos resta un poco (nunca baja de fase).
- **Contagio**: los golpes de parásito lo aplican. Quien muere contagiado se levanta como Asimilado
  (humanoides → Asimilado, animales → Bestia asimilada, el resto → Rastreros).
- **Parásitos**: Rastrero (fase 0), Asimilado y Bestia asimilada (fase 1), Escupidor (fase 2),
  Bruto (fase 3; un Asimilado que devora 3 víctimas puede mutar en Bruto).
- **Biomasa**: aparece desde la fase 2 y se extiende; cura parásitos, ralentiza al resto, incuba Rastreros en fase 3+.
- **Vacuna antiparasitaria**: cura el contagio y da 2 minutos de inmunidad.
- Fase 3+: aparecen también de día. Fase 4/5: +25 % / +50 % vida y daño.

## Comandos
- `/parasitafilia fase` — fase y puntos actuales
- `/parasitafilia fase <0-5>` — fijar fase (op)
- `/parasitafilia puntos <n>` — sumar/restar puntos (op)

## Compilar
GitHub Actions compila en cada push (Java 25) y sube el JAR como artefacto.
Texturas y JSON se regeneran con `python3 tools/gen_textures.py` y `python3 tools/gen_data.py`.
