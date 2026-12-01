# Parasitafilia (NeoForge 26.2)

Mod de parásitos que infectan, asimilan y evolucionan. Inspirado en el género de *Scape and Run: Parasites*,
con criaturas, nombres, modelos, texturas y sonidos propios.

## Evolución
- **Por zonas** (por defecto): el mundo se divide en zonas de 16×16 chunks (256×256 bloques, configurable), cada una
  con sus puntos y su fase (0 Latencia → 1 Brote → 2 Propagación → 3 Mutación → 4 Colmena → 5 Apocalipsis).
  - Los parásitos ganan puntos en su zona al matar y asimilar; matarlos resta un poco (una zona nunca baja de fase).
  - Una zona de mayor nivel **presiona** a sus vecinas infectadas de menor nivel hasta llevarlas a su fase; al igualarla,
    **se fusionan en una sola colmena** con fase común. Colmenas vecinas de la misma fase también se fusionan.
  - Desde la fase 2, cada colmena **busca la colmena más cercana de nivel parecido** (hasta 8 zonas) y tiende un puente
    de infección para unirse y crecer más y más. Solo una colmena en fase 5 invade tierra sana, y despacio.
- **Global** (`evolucion.por_zonas = false`): una sola fase para todo el mundo.
- Fase 3+: aparecen también de día. Fase 4/5: +25 % / +50 % de vida y daño. Fase 4+: mente colmena.
- **Adaptación**: la colmena se vuelve resistente (hasta −60 %) al tipo de daño que más le hacen los jugadores
  (fuego, proyectiles, explosiones, magia, cuerpo a cuerpo).
- **Al subir de fase**: lluvia de esporas que contagia a los mobs al aire libre y una oleada.

## Contagio
- Los golpes de parásito contagian. Quien muere contagiado se levanta infectado:
  - los **90 mobs vanilla** tienen su propia versión infectada (mismo cuerpo y animaciones, cubiertos de carne y crecimientos),
    incluidos el **Wither** y el **Dragón del End** como jefes;
  - los **mobs de otros mods** se levantan con su propio cuerpo infectado;
  - los jugadores, como **Asimilado** con tu nombre... y con tu equipo puesto (mátalo para recuperarlo).
- Etapas en el jugador: II hambre · III náuseas, susurros y daño · IV fatiga y debilidad · V "uno de ellos" (te ignoran).
- Comida contaminada, aldeas que se contagian entre sí, cultivos que se pudren junto a la biomasa.
- Multijugador: los jugadores contagiados contagian a otros; bandos **Humanos ✚** y **Simbiontes ☣**; vacunas donables.

## Parásitos
- **Rastrero** (fase 0; desde la 2 monta caballos, arañas, cerdos... y los controla), **Asimilado**, **Emboscador** (1),
  **Escupidor**, **Alado** (2), **Bruto**, **Fusionado** (3).
- **Mutaciones individuales**: blindado, veloz, regenerador, explosivo, venenoso, gigante y **comandante**.
- **Fusión animada**: 3–5 infectados juntos (fase 3+) se detienen, tiemblan y son arrastrados por hilos de carne hacia
  un **capullo** que late cada vez más rápido; al eclosionar, el **Fusionado** emerge creciendo y ruge (hereda vida y mutaciones).
  Mata el capullo antes de que eclosione para frustrar la fusión. El **Leviatán** nace igual, de 6+ infectados marinos.
- **Nodos de colmena**: echan raíces sobre la biomasa (fase 2+), crecen, generan parásitos y dan evolución. Destrúyelos.
- **Jefes**: la **Reina** (nace de un nodo maduro en fase 5), el **Leviatán** (fusión de infectados marinos, fase 4+),
  el **Gusano gigante** (excava bajo los jugadores, fase 4+), el Wither y el Dragón infectados, y el **Corazón de la colmena**.

## Mundo
- La biomasa se extiende (fase 2+), cubre paredes y techos de piedra (fase 3+) y hace crecer tendones,
  **ojos** (alertan a los parásitos) y **sacos de esporas** (revientan con contagio y larvas).
- Zonas infectadas: niebla teñida, esporas y zumbido. Estructuras: colmenas subterráneas, laboratorios abandonados, puestos de cuarentena.
- **Eventos aleatorios**: aldeas pidiendo ayuda, caravanas de refugiados contagiados y meteoritos de esporas.
- **Dimensión de la colmena**: el **Corazón de la Reina** abre un portal de carne sobre tejido de la colmena en una zona de fase 5.
  Allí espera el **Corazón de la colmena**: al destruirlo, toda la evolución del mundo se reinicia.

## El jugador
- **Equipo de quitina** (set completo: inmune a la biomasa y contagio a la mitad; armas +35 % contra parásitos).
- **Lanzallamas**, **bombas incendiarias**, **torreta lanzallamas** (carga con blaze), **muro de contención**, **trampa de ácido**,
  **sensor de infección** (redstone) y **purificador** (limpia y protege 10 bloques).
- **Vacunas I, II y III**.
- **Investigación**: lleva muestras y núcleos al **Laboratorio** (4 niveles de mejoras). **Bestiario** y **Mapa de infección**.
- **Cazador de parásitos**: profesión de aldeano (su puesto es el Laboratorio).
- **Simbiosis**: con el contagio en etapa IV, un núcleo evolutivo te une a tu parásito. Árbol de habilidades:
  salto (5), escupir ácido con el **Órgano simbionte** (15), camuflaje (35), llamada de aliados (70). Se cura con la Vacuna III.
- **Libro guía** al entrar y **14 logros**.

## Comandos
- `/parasitafilia fase` — fase, puntos y colmena de tu zona · `fase <0-5>` (op, tu zona) · `fase global <0-5>` (op)
- `/parasitafilia puntos <n>` (op) · `mapa` · `zonas` · `adaptacion [reiniciar]` · `investigacion` · `bestiario` · `simbionte` · `guia`
- Administración (op): `limpiar biomasa <radio>`, `limpiar parasitos <radio>`, `colmena desactivar|activar`

## Configuración
`config/parasitafilia-common.toml`: evolución (por zonas, tamaño de zona, presión entre zonas, velocidad), aparición
(probabilidad, máximo cercano), biomasa, nodos, adaptación, fusión, mutaciones, eventos de fase y aleatorios, estructuras,
etapas del jugador, contagio entre jugadores, mobs no infectables y dimensiones bloqueadas.

## Compilar y probar
GitHub Actions compila en cada push (Java 25) y arranca un servidor de prueba que: hace aparecer los 90 infectados y
las formas propias, prueba la presión entre zonas, abre la dimensión de la colmena con su Corazón y comprueba la conversión
de una vaca contagiada. El JAR queda como artefacto del build.
Texturas, datos y sonidos se regeneran con `tools/gen_textures.py`, `tools/gen_data.py` y `tools/gen_sounds.py`.
