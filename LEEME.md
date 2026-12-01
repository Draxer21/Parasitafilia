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

## Etapa 2 (v0.2.0): infectados vanilla
- **Los 90 mobs vanilla de 26.2 tienen su versión infectada** (`parasitafilia:infectado_<mob>`), incluidos
  el **Wither** y el **Dragón del End**. Quien muere contagiado (o a manos de un parásito) se levanta como
  su propia versión infectada. Los jugadores siguen volviéndose Asimilados y los mobs de otros mods usan las formas genéricas.
- Aspecto: el cuerpo y las animaciones del mob original, cubiertos de carne parasitaria y con tentáculos y pústulas en el lomo.
- Comportamiento por arquetipo: voladores, acuáticos/anfibios, tiradores de ácido, tanques con golpe de área,
  creeper que estalla en nube de contagio y larvas, teletransportadores (enderman, endermite, shulker), slimes que se
  parten en Rastreros y humanoides que pueden mutar en Bruto.
- **Wither infectado**: 450 de vida, barra de jefe, ráfagas de ácido, invoca Rastreros; bajo 50 % se acoraza y embiste.
- **Dragón infectado**: 600 de vida, vuela en círculos, embiste en picada, deja charcos de aliento contagioso.
- Botín: el del mob original + carne parasitaria, quitina y núcleos evolutivos (los jefes sueltan muchos).
- Aparición natural (según la fase): infectados comunes en el Overworld, el océano, el Nether y el End.
- Huevos de aparición para los 90 en la pestaña de huevos.


- `/parasitafilia fase` — fase y puntos actuales
- `/parasitafilia fase <0-5>` — fijar fase (op)
- `/parasitafilia puntos <n>` — sumar/restar puntos (op)
- `/parasitafilia adaptacion [reiniciar]` — ver o reiniciar las adaptaciones
- `/parasitafilia investigacion`, `/parasitafilia bestiario`

## Compilar
GitHub Actions compila en cada push (Java 25), arranca un servidor de prueba que hace aparecer los 90 infectados,
los simula 10 s y comprueba la conversión de una vaca contagiada, y sube el JAR como artefacto.
Texturas y JSON se regeneran con `python3 tools/gen_textures.py` y `python3 tools/gen_data.py`.
