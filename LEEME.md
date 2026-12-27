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

## Novedades 0.9.6: rendimiento
- **`/parasitafilia rendimiento`** (op): muestra cuántos ms por tick cuesta el mod (parásitos, biomasa, sistemas) y qué parte del tick es suya. Sirve para saber si la lentitud viene de aquí o de otro mod.
- **Reposo real:** los parásitos sin jugadores a 64 bloques, sin objetivo y quietos dejan de pensar y de moverse. Despiertan al acercarse alguien, al recibir daño o al tener un objetivo. Los jefes y el Recolector no reposan.
- **Trozos de carne solo visuales:** los crea cada cliente (máximo 150 a la vez); el servidor ya no simula objetos por cada muerte.
- **Arreglo importante: nodos enterrados.** Los nodos de las colmenas generadas ponían crías en la superficie sin límite, sin jugadores cerca y también en pausa o en días de gracia. Ahora nacen junto al nodo, con tope, solo con un jugador a 96 bloques y con la infección activa.
- Banco de pruebas en CI (`./gradlew runServer -PpfBench`): compara 100 parásitos con 100 zombis vanilla, entre otros.

## Novedades 0.9.5: la infección solo existe donde debe
- La infección (parásitos, contagio, biomasa, evolución, hordas) solo existe en:
  - el mundo normal;
  - la dimensión de la colmena;
  - el End, solo después de que un enderman infectado lo cruce.
- En cualquier otra dimensión (el Nether o las de otros mods, como la de las Red Ants del port de OreSpawn) los parásitos no aparecen. Los que ya estaban ahí guardados desaparecen al cargarse, y nadie se contagia.
- Si quieres la infección en otra dimensión, agrégala en la config: `dimensiones.extra_permitidas`.

## Novedades 0.9.4: Regulador de la colmena
- **Regulador de la colmena:** ítem con un panel para ajustar la infección de **este mundo** mientras juegas.
  - El dueño de la partida (o un operador) lo recibe al entrar por primera vez. También se fabrica con libro, brújula, redstone y carne podrida.
  - Solo el dueño de la partida individual, un operador o alguien en creativo puede cambiar los ajustes; el resto solo los ve.

| Ajuste | Qué hace | Por defecto |
|---|---|---|
| Pausa | Detiene todo: focos, apariciones, biomasa, evolución y contagio | No |
| Inicio (días de gracia) | Días desde el inicio del mundo en que la infección duerme | 3 |
| Expansión | Velocidad de la biomasa y de los focos | ×1 (0–3) |
| Evolución | Velocidad con que suben las fases | ×1 (0–3) |
| Contagio | Duración del contagio recibido; en 0 nadie se contagia | ×1 (0–2) |
| Aparición de parásitos | Probabilidad de apariciones naturales | 100 % |
| Focos máximos | Focos vivos a la vez | 3 |
| Zona segura (spawn) | Radio sin focos ni apariciones alrededor del punto de aparición del mundo | 128 bloques |
| Proteger aldeas | Sin focos ni apariciones dentro de las aldeas | Sí |

- Tres preajustes: **Tranquila** (10 días de gracia, todo a la mitad, 1 foco, zona segura de 256), **Normal** y **Apocalipsis** (sin gracia, todo al doble, 6 focos, sin protección).
- Se combina con la config del mod: sus velocidades se multiplican.

## Novedades 0.9.3: Gran purificador
- **Gran purificador:** limpia y protege un cuadrado de **256×256 bloques** centrado en él, **a toda altura** (de la roca madre al cielo).
  - Recorre uno a uno los 256 chunks del área (los que estén cargados) y devuelve cada bloque de la colmena a lo que debería haber ahí: pasto en la superficie, tierra justo debajo, piedra o pizarra profunda más abajo, piedra del End o netherrack en esas dimensiones.
  - Dentro del área la biomasa no crece, los focos no avanzan y las cicatrices no se reinfectan.
  - Al colocarlo y en cada pasada completa, mata los focos del área. Cada 2 segundos daña a los parásitos del área (no a reinas ni jefes).
  - Clic derecho muestra el avance de la pasada.
  - Receta: 4 purificadores, 4 núcleos evolutivos y un faro en el centro. Necesita pico de hierro.
  - No baja la fase de la zona (eso lo sigue haciendo el Dispersor).
- **Purificador normal:** ahora limpia toda su esfera de 10 bloques (antes solo 4 bloques arriba y abajo).
- **Arreglo:** las cicatrices dentro del área de cualquier purificador ya no se reinfectan.

## Novedades 0.9.2: árbol de habilidades del simbionte
- El **Órgano simbionte** abre con clic derecho el panel del simbionte. **Agachado + clic derecho** usa la habilidad activa que elijas en el panel (Ácido o Llamada).
- Los puntos se siguen ganando igual: +2 por devorar (matar algo que no sea un parásito) y +1 cada 30 s descansando sobre la colmena. Ahora **se gastan** en tres ramas, y cada nodo pide el anterior de su rama:

| Rama | Nodo 1 | Nodo 2 | Nodo 3 |
|---|---|---|---|
| Depredador | Garras+ (5): garras +10 y te curan 1,5 por golpe | Ácido (10, activa) | Frenesí (20): al devorar, Fuerza II y Velocidad II 8 s |
| Colmena | Llamada (8, activa): tres Rastreros | Camuflaje (15): invisible agachado sobre la colmena | Mente colmena (25): los parásitos a 16 bloques atacan lo que golpeas; visión al doble |
| Adaptación | Salto (4) | Piel de quitina (12): +4 armadura y +2 dureza | Regeneración+ (22): regeneras siempre, al doble sobre la colmena |

- El panel también muestra las ventajas y costes innatos de la simbiosis. Al curarte (Vacuna III) el árbol se reinicia, pero los puntos ganados se conservan.
- Antes las habilidades se desbloqueaban solas por puntos. Ahora hay que comprarlas, pero conservas todos tus puntos.

## Novedades 0.9.1
- Hydra: las tres cabezas salen juntas del pecho. Al frente del torso hay una masa de carne que late, y de ella nacen los dos cuellos nuevos, a cada lado del cuello original y con un collar de carne. Las cabezas nuevas tienen el mismo tamaño que la central.

## Novedades 0.9.0: la Hydra de la Colmena del End y encantamientos contra la colmena
### Hydra de la Colmena del End
- **Cuándo muta:**
  - A media pelea, cuando el Dragón Infectado baja del 50 % de vida, se envuelve en carne durante 6 segundos. En ese tiempo late, frena y recibe la mitad del daño. Después revienta convertido en la Hydra.
  - Si nadie llega al End antes de 3 días de juego (1 hora real) desde que llegó la colmena, el dragón ya está mutado cuando llegas.
  - Desde que muta una vez, todo dragón que se invoque sale como Hydra.
- **Aspecto:**
  - Morado y rojo intensos, con ojos dorados. La piel vanilla se recolorea al cargar el juego.
  - Dos cabezas más con cuernos y ojos dorados, en cuellos que ondulan.
  - Dos pares de alas más, que aletean con las originales.
  - Barra de jefe morada.
- **Fuerza:** 800 de vida (renace con el 70 %) y +6 de armadura más. Al morir suelta 32 núcleos evolutivos.
- **Las cabezas atacan por turnos:**
  - **Central, rayo:** se carga 1,5 s (la boca chisporrotea y suena la carga del warden) y dispara hacia donde estabas medio segundo antes. Hace 16 de daño, rompe bloques donde impacta y deja biomasa quemada. Se esquiva moviéndose durante la carga.
  - **Izquierda, fuego:** tres bolas de fuego explosivas, de las que se pueden devolver de un golpe.
  - **Derecha, infección:** dos esferas lentas que persiguen. Al reventar dejan una nube de Contagio y dos Rastreros. Si las derribas antes (golpe o flecha), revientan en pequeño y sin crías.
  - Bajo el 25 % de vida, las tres atacan juntas.
- **Además:** la Hydra deja el ácido y espacia las esporas y las crías.

### Encantamientos
Se consiguen en la mesa de encantamientos, con aldeanos y en el yunque. El equipo de quitina ahora también se puede encantar, con estos y con los vanilla.
- **Purga (I–V), espadas y hachas:** daño extra contra parásitos, infectados y el dragón infectado o la Hydra: +3 en el I y +2,5 por nivel (V = +13). No se combina con Filo, Golpeo ni Perdición de los artrópodos.
- **Cauterio (I–II), espadas y hachas:** prende fuego a los parásitos que golpeas (3 s por nivel). Un creeper que estalla mientras arde no se reforma.
- **Asepsia (I–IV), armaduras:** cada nivel, sumado entre todas las piezas, da un 7 % de resistir el contagio (máx. 75 %) y acorta un 5 % el que entra.

## Novedades 0.8.7: la colmena llega al End
- **El enderman infectado se va al End en cuanto puede:** unos 20 segundos después de infectarse se desvanece en partículas de portal y lleva la colmena al End. Todos los jugadores reciben un aviso (y queda en el diario). Los endermen infectados que crucen después también se van, y aparecen en la isla cuando alguien llega.
- **Desde ese momento el Dragón del End está infectado** (también los que se invoquen de nuevo):
  - Su barra de jefe se vuelve roja con el nombre "Dragón Infectado", oscurece el cielo y trae niebla.
  - Su piel se cubre de biomasa, pústulas, ojos sueltos y venas rojas que laten (también se aplica al jefe Dragón del End infectado que ya existía).
  - Tiene 2,5 veces más vida, +8 de armadura y se regenera poco a poco.
  - Contagia todo lo que golpea.
  - Deja caer lluvias de esporas (nubes de Contagio) sobre el jugador y escupe ráfagas de ácido.
  - Suelta Rastreros y endermites infectadas cerca del jugador.
  - **Fase de furia** bajo el 40 % de vida: llama a cuatro endermen infectados, se cura más y ataca el doble de seguido.
  - Al morir suelta 16 núcleos evolutivos. La pelea termina como siempre (portal, huevo, portales de enlace).
- **La isla central se infecta:** mientras haya jugadores en el End, la piedra del End de la superficie (110 bloques alrededor del centro) se va volviendo biomasa. No toca obsidiana, bedrock ni portales. Los cristales del End sueltan Rastreros cada tanto, y la isla cuenta como zona infectada (el creeper se reforma allí).

## Novedades 0.8.6: el creeper devora a los suyos y toma sus rasgos
- Desde la Abominación (etapa 1), el creeper **caza a otros infectados y asimilados** a 24 bloques. Si hay un jugador al que atacar, lo prefiere; si no, va por ellos.
- Los ensarta con las patas-lanza o los muerde con la boca-flor. Si mueren, **se los come**: suma masa (su poder sube al momento, como con la biomasa), se cura y le sale el rasgo de lo que devoró.
- Se puede comer a otro creeper reformado de etapa menor y hereda todos sus rasgos y su masa. Los rasgos también se conservan al reformarse.

| Devora a... | Le sale... | Y gana... |
|---|---|---|
| Zombis, aldeanos, illagers, piglins, asimilados | Cuatro brazos humanos que manotean desde los flancos | +30 % de daño |
| Esqueletos | Costillas que rompen los flancos y un cráneo en el lomo | Ráfagas de esquirlas de hueso a distancia |
| Arañas | Racimo de 8 ojos rojos y quelíceros | Veneno al golpear y +25 % de velocidad |
| Endermen, shulkers | Dos brazos negros larguísimos | Se teletransporta hacia ti y al recibir daño; a veces te teletransporta a ti |
| Animales | Cuernos y matas de pelo y lana | Se regenera un 1 % por segundo y +25 % de velocidad |
| Blazes, cubos de magma, ghasts | Varas de blaze girando alrededor | Inmune al fuego; prende fuego al golpear |
| Guardianes, peces, ahogados | Púas de guardián que salen y entran, y agallas | Espinas contra golpes cuerpo a cuerpo; no se ahoga |
| Slimes | Bolsas de baba que tiemblan bajo el vientre | Sin daño por caída; ralentiza al golpear |
| Murciélagos, phantoms, abejas, gallinas | Alas de membrana que aletean | Saltos enormes sobre la presa; sin daño por caída |
| Gólems, devastadores, warden | Placas de hierro remachadas | +12 de armadura y −25 % de daño recibido |

## Novedades 0.8.5: evolución sin límite y la biomasa se recupera
- **Sin tope de etapas:** cada vez que el creeper estalla dentro de la infección, se reforma una etapa más arriba. Después del Coloso vienen "Coloso de carne · Etapa 3", 4, 5...
- **Poder multiplicativo:** vida y daño se multiplican por 1,6 en cada etapa, y cada bloque de biomasa que su carne devoró en toda su historia suma un 10 % más. Ejemplo: etapa 5 con 20 bloques comidos ≈ ×31.
  - Minecraft no deja pasar de 1024 de vida; lo que sobra se convierte en resistencia, así que el daño que recibe se divide en la misma proporción.
  - El tamaño crece ×1,2 por etapa hasta 4 veces el original, y la explosión y el alcance de las patas-lanza dejan de crecer en la etapa 5–6, para que el mundo y el servidor aguanten.
- **Cicatrices:** la tierra que deja la carne al comer queda marcada. Si queda biomasa tocándola, la colmena la vuelve a infectar en una ola rápida (una capa cada cuarto de segundo) y además avanza un bloque sobre el terreno de alrededor. Si no queda biomasa cerca, la marca dura un día de juego.

## Novedades 0.8.4: la carne del creeper se reforma
- Si un creeper infectado estalla **dentro de la infección** (cerca de un foco o en zona infectada), no muere del todo: revienta en **Carne reformante**, una masa que late y se arrastra hacia la biomasa que tenga a 14 bloques o menos.
- Cada bloque de biomasa que se come lo convierte en tierra (y algo de la biomasa vecina también) y la hace crecer. Cuanta más come, más tarda en reformarse, pero el creeper que sale es más grande y fuerte (hasta 10 bloques).
- Al terminar se reforma en la etapa siguiente:
  - **Abominación:** tiene las 12 patas extra, una segunda boca de cuatro mandíbulas en la grupa y púas de hueso en el lomo.
  - **Coloso de carne:** suma bocas que se abren en los flancos y tumores que laten en el lomo.
  - Cada etapa tiene más vida, daño, armadura y tamaño, explosiones más grandes y patas-lanza con más alcance. Conserva la etapa evolutiva que tenía.
- Para impedirlo, mata la carne antes de que termine: el fuego le hace el doble de daño y suelta núcleos evolutivos.
- Fuera de la infección, el creeper estalla como antes.

## Novedades 0.8.1

- **El creeper infectado es ahora un monstruo propio:** las patas se estiran hasta superar los 5 bloques de alto, el torso queda horizontal además de sus 4 patas, del torso le salen entre 2 y 6 patas más por lado (cada individuo tiene una cantidad distinta): zancos de araña que suben y bajan hasta el suelo.
- **Patas-lanza (0.8.3):** si te tiene a 2,5–7 bloques, levanta una de sus patas extra del lado donde estás, la sostiene temblando un momento (es tu aviso para apartarte) y la clava como una lanza: atraviesa todo lo que haya en la línea, hace bastante daño, empuja y contagia. La cabeza se parte en cuatro mandíbulas con dientes que se abren como una flor y dejan ver una garganta con lenguas-tentáculo. Está entreabierta en reposo, se abre al cazar y queda abierta de par en par justo antes de estallar.

## Novedades 0.8.0: modelos grotescos

- **Infectados vanilla deformados según su especie:** a los aldeanos e illagers se les abre la cabeza en una flor de carne con tentáculos, a los creepers también; los esqueletos tienen la caja torácica rellena de carne que late; las arañas, patas extra de hueso; vacas, cerdos, ovejas y caballos, una boca dentada en el vientre; las gallinas, un cuello estirado con ojos; los lobos y zorros, la mandíbula desencajada.
- **Extremidades tomadas:** uno de cada tres infectados tiene un brazo o una pata cubierta por una vaina de carne de la que sale un tentáculo.
- **Deformación según la evolución:** primitivo (uno o dos tumores), adaptado (ojos que te siguen, más protuberancias, púas) y puro (irreconocible: tentáculos, púas, bocas).
- **Piel cruda y venas que laten:** desgarros con músculo fibroso, astillas de hueso, racimos de ojos y una red de venas que se ilumina con el pulso.
- **Animación:** los tumores se inflan, los tentáculos se retuercen, las bocas se abren y los pétalos respiran. Además hay tirones bruscos, la cabeza que gira de golpe 180° y un andar a trompicones.
- **Muerte con restos:** al morir revientan en trozos de carne que saltan y desaparecen en unos segundos, y dejan manchas de restos en el suelo que se pudren solas.
- **Formas rediseñadas:** el Rastrero es ahora un ciempiés de 6 segmentos con patas en ola, mandíbulas y antenas (el Recolector usa el mismo cuerpo); el Bruto tiene una garra gigante, un brazo atrofiado, la cabeza hundida en el pecho y las costillas al aire; el Escupidor hincha el saco antes de escupir y se le rasgan las mejillas; el Alado tiene alas de membrana rotas y vísceras colgando; la Reina tiene un saco de huevos que late, tres cabezas y larvas que reptan por el abdomen; y el Nodo es un corazón con raíces y un ojo que te sigue y parpadea. Al Asimilado se le ve media cara arrancada, las costillas y el brazo convertido en tentáculo.

## Novedades 0.7.3

- **Visor de colmena** (casco: quitina, núcleo evolutivo y vidrio tintado): mientras lo llevas puesto ves a los parásitos a 40 bloques con **contorno rojo a través de las paredes**. Solo lo ves tú, y se gasta poco a poco mientras hay parásitos cerca.
- **Pulso del escáner de campo:** agachado y con clic derecho marca con brillo a todos los parásitos a 32 bloques durante 10 s (lo ve todo el equipo). Tiene 30 s de espera.
- Arreglo (0.7.2): los infectados ya no salen con un contorno blanco brillante.

## Novedades 0.7.0: la infección nace bajo tierra

- **Ya no hay meteoritos ni lluvias de esporas.** La infección nace en **focos subterráneos**: desde el día 2, cerca de un jugador (a 48–128 bloques) aparece un foco en una cueva, o en roca maciza si no hay cuevas.
- **Crece por las cuevas:** convierte en biomasa la piedra, la pizarra profunda, la tierra, la grava, la arena, la arcilla y la terracota, prefiriendo las paredes de las cuevas y subiendo. **Nunca toca las menas**, cofres ni bloques duros. Si estás a menos de 64 bloques oirás latidos bajo tus pies.
- **Canal a la superficie:** a los ~10 minutos el foco empieza a abrir un canal vertical. Primero convierte la roca en biomasa y luego se la come, en un hueco de 1×1. Al llegar arriba avisa a los jugadores cercanos, y cada ~15 minutos el canal se ensancha (hasta 17 bloques de ancho por defecto) hasta partir la montaña. Las paredes del canal quedan forradas de carne, y desde la boca la infección sigue por la superficie.
- **Bajo el océano:** el agua se tiñe por distancia y por tiempo: rosa al principio, después roja, rojo oscuro y, tras unos 6 días, **negra** junto al foco. Bajo el agua la niebla toma el mismo color.
- **Cómo pararlo:** rompe el **Foco de la colmena** (el bloque latente en el fondo de la cámara) con un pico de hierro o mejor. El dispersor atmosférico también mata los focos a 64 bloques y limpia el agua.
- **Los parásitos solo surgen de la infección (0.7.1):** ya no aparecen naturalmente en tierra limpia. Solo lo hacen en zonas en fase 1 o más, en biomas infectados o teñidos, en la dimensión colmena o a menos de 96 bloques de un foco. El propio foco pare parásitos en su cámara y, cuando sale, en la boca del canal (si hay un jugador a menos de 128 bloques).
- Configuración en `focos.*` (activados, primer día, máximo, velocidad, radio máximo del canal). Comandos de op: `/parasitafilia focos` y `/parasitafilia focos crear`.

## Novedades 0.6.0

- **Asedios a la base:** si construyes una base (80+ bloques en un chunk), la colmena puede asediarla en luna de sangre o en fase 4+. Te avisa 10 minutos antes; llegan 3 oleadas con Excavadores, Alados y un Comandante de asedio. Matar al comandante rompe el asedio. Si no estás, siembra biomasa en tu base.
- **Luna de sangre** (cada 8 noches): doble evolución, más aparición, mente colmena en cualquier fase y niebla roja.
- **Lluvia ácida** en zonas de fase 3+: daña sin casco de quitina, desgasta armadura y pudre cultivos.
- **Biomas infectados:** en fase 3+ la colmena cambia el bioma real (hierba y agua rojizas) y levanta agujas de carne. El dispersor los restaura.
- **Hordas migratorias** entre colmenas cercanas (salen como "H" en el mapa).
- **Aldeas colmena:** una aldea con 3+ aldeanos infectados y ninguno sano cae y crece un nodo. Un simbionte puede comerciar en el mercado oscuro: 4 carnes parasitarias a un aldeano infectado a cambio de algo robado.
- **Evolución por especie:** cada parásito pasa de primitivo a adaptado y a puro con el tiempo y comiendo; los puros tienen una habilidad propia.
- **Conversión visible:** el cadáver infectado se levanta del suelo en ~3,5 s; si lo quemas antes, no se levanta.
- **Contagio visible:** los otros jugadores ven el tejido extenderse sobre tu skin según la etapa (violeta si eres simbionte).
- **Rastro de sangre y sigilo:** con 40 % de vida o menos te huelen a 48 bloques; agachado solo te notan a 7, y con el neutralizador de olor a 5.
- **Nuevos parásitos:** Excavador (rompe bloques blandos para llegar a ti) y Recolector (roba de tus cofres y lo lleva al nodo).
- **Ítems:** frasco de captura (atrapa un Rastrero herido, vibra cerca de parásitos y da 20 de investigación), escáner de campo, diario del brote y neutralizador de olor.
- **Dispersor atmosférico (cura global):** requiere investigación 4. Se carga con núcleos (+1) y vacunas III (+2) hasta 8 y se activa con la mano vacía. Durante 2 minutos libera vacuna y después disuelve la colmena entera de esa zona.
- **Presentación de jefes**, **aviso al cambiar de zona**, **HUD de fase y tendencia**, **música dinámica** (calma, tensión, combate y luna de sangre) y **rendimiento** (los parásitos lejos de jugadores quedan en reposo).

## Novedades 0.6.1

- **Alimentarse de la colmena:** cualquier parásito o infectado (no los jefes) con 40 % de vida o menos y sin jugadores a 8 bloques corre a la biomasa más cercana (12 bloques), la absorbe en 2 s y recupera el 30 % de su vida. El bloque queda como tierra. Remata a los que huyen o quema la biomasa.
- **Carroñero** (fase 2+): no ataca y huye de ti. Come biomasa para engordar (hasta 8 de masa) y la gasta curando a los parásitos heridos cercanos (se ve un hilo de fluido entre ambos). Si muere con 4+ de masa, revienta en una nube de contagio: mátalo primero, con fuego o a distancia.

## Novedades 0.6.3

- **La azada limpia la colmena:** rompe biomasa, tendones, ojos y sacos casi al instante, y con clic derecho raspa la biomasa en 3×3 y la deja como tierra (gasta durabilidad por cada bloque extra). La pala también sirve como herramienta correcta.
- Arreglo: las etiquetas de herramientas estaban mal ubicadas, así que ningún bloque del mod usaba su herramienta. Ahora el pico sirve para sensor, purificador, torreta, muro, trampa y dispersor, el hacha para el laboratorio, y los aldeanos ya pueden tomar el laboratorio como puesto de trabajo.

## Novedades 0.9.7

- **Desmembramiento:** un tajo de espada o hacha puede arrancar la cabeza, un brazo o una pierna a zombis, esqueletos y aldeanos (y sus variantes), sanos o infectados. Se corta la parte a la que apuntas.
- **Probabilidad:** al matar, 85 % con hacha y 55 % con espada. En vida es menor y sube con el daño y los golpes críticos; un mob sano solo pierde un miembro si el golpe quita un 25 % o más de su vida.
- **Consecuencias:** cada brazo −25 % de daño, sin el derecho suelta el arma (casi siempre rota), cada pierna −40 % de velocidad. Los sanos se desangran 8 s. Solo un infectado sigue peleando sin cabeza, casi a ciegas. Un cuerpo mutilado que se infecta conserva sus cortes.
- **Armas de otros mods:** etiquetas de ítem `parasitafilia:corta`, `corta_fuerte` y `no_corta`. Un arma con durabilidad sin etiqueta corta como espada si el atacante hace 7 o más de daño.
- **Servidores:** los miembros que vuelan existen solo en el cliente (máximo 40, 20 s); el servidor guarda un número por mob.
- **Config:** sección `desmembramiento` (`activado`, `mobs_normales`, `probabilidad`).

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
