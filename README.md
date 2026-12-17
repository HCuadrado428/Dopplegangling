# Dopplegangling

Mod de Fabric para Minecraft **1.20.1** y **1.21.1**. Róbale el pelo a otro jugador, prepara una poción y conviértete en él. Pero no dejes que se te acerque.

Hay que instalarlo en el servidor y en todos los clientes, junto con [Fabric API](https://modrinth.com/mod/fabric-api).

## Cómo se juega

1. **Corta el pelo.** Ponte detrás de un jugador y haz shift + clic derecho con unas tijeras. La víctima oye el corte y le caen pelitos de su color, pero no sabe quién ha sido. El pelo guarda el día en que se cortó, así que los de días distintos no se apilan.
2. **Prepara la poción.** En un soporte para pociones, añade el pelo a una poción rara. Con redstone pasa de 3 a 8 minutos.
3. **Bébetela.** Copias la skin, el nombre sobre la cabeza, la lista de jugadores, el chat y los mensajes de muerte.
4. **Huye del original.** Si se acerca, el disfraz se distorsiona:

| Distancia | Qué pasa |
|---|---|
| Más de 16 bloques | Disfraz perfecto |
| 16 a 8 | La skin parpadea |
| 8 a 4 | Ojos hundidos, sonrisa con dientes y venas |
| 4 o menos | La skin se rasga: costillas, columna, garras y la boca abierta |

Tu nombre también se rompe: primero se cambian letras de sitio a ratos, después no hay quien lo lea. Solo pasa sobre tu cabeza, no en el chat ni en la lista de jugadores.

Convertido en monstruo por la poción, haces un 50 % más de daño al original, y solo a él.

Si dos jugadores van disfrazados el uno del otro, ninguno se distorsiona ni gasta su máscara.

Al transformarte, tu skin se derrite durante 2 segundos y descubre la otra. Cuando el disfraz termina, deja en el suelo una muda: la piel vacía de la persona copiada. Se deshace a los 2 minutos o de un golpe.

En los últimos 10 segundos de la poción la piel gotea: se deshacen los pies, las manos y la ropa, y asoma tu skin de verdad. Beber otra lo arregla.

El disfraz termina con la leche, la muerte o el tiempo. Si le cortas el pelo a un impostor, suelta su pelo **real**.

## Pistas

- **Las tijeras** se quedan con pelos del color de la última víctima. Se limpian con clic derecho en un caldero con agua o metiéndote en el agua con ellas en la mano.
- **La muda** se puede cepillar: mantén clic derecho con un cepillo. La mitad de las veces sale un pelo de quien la llevaba puesta, no de la persona copiada. La muda se deshace.

## Cuando nadie se ha disfrazado

- **El doble.** De noche al aire libre o en una cueva, puedes oír unos pasos y encontrarte a alguien quieto que te mira. Se va si te acercas o dejas de mirarlo. No es un mob, no hace nada y solo lo ves tú. Sale cada media hora de media, y más a menudo cuantas más pociones hayas bebido.
- **Detrás de ti.** A veces, al ponerte en tercera persona, hay alguien a tu espalda. En primera persona no está.
- **Al morir.** A veces se queda de pie junto a tus cosas hasta que reapareces.
- **Un paso de más.** En una cueva, a veces te paras y se oye un paso detrás.
- **Has entrado en la partida.** Muy de vez en cuando el chat anuncia que has entrado, estando ya dentro. Solo lo lees tú.
- **La puerta abierta.** Al volver de lejos puedes encontrarte abierta una puerta de madera que cerraste. Solo pasa de día, para que no entren monstruos.
- **Mudas ajenas.** Muy de vez en cuando hay en una cueva una muda que no ha dejado nadie. Dura 20 minutos, y si la cepillas puede salir un pelo de la persona que imita.
- **El diario.** Junto a una muda con tu cara puede haber un libro firmado por ti que no has escrito. Cuenta cosas ciertas de tu partida, menos la última página, que es de un día que aún no ha llegado.

La mitad de las veces llevan tu propia skin. Las demás, la de otro jugador que haya entrado en ese mundo, aunque ya no esté conectado. Jugando solo y con [Essential](https://modrinth.com/mod/essential), también la de tus amigos.

## La máscara

Un disfraz sin límite de tiempo que no se distorsiona. Se fabrica en la mesa de trabajo, en cualquier orden: **1 pelo + 4 de cuero + 1 fragmento de eco**.

- Se pone en el hueco del casco y los demás no la ven.
- El icono lleva la cara de la persona copiada, y se agrieta según se gasta.
- Aguanta **10 encuentros**. Cada vez que el original entra a menos de 8 bloques pierde uno, y no cuenta otro hasta que se aleja a más de 16. Quitársela y volver a ponérsela cerca también cuenta.
- El último encuentro la rompe: quedas como monstruo durante 5 segundos y después vuelves a tu aspecto.
- No se puede reparar, y la leche no la quita. Si además has bebido una poción, manda la máscara.

## Las caretas

Seis caretas para esconderse, no para suplantar a nadie. Se ponen en el hueco del casco, los demás las ven y no protegen ni se gastan. Todas hacen lo mismo:

- Tu nombre no aparece sobre tu cabeza.
- Los demás no te ven en Xaero's Minimap, Xaero's World Map, JourneyMap ni VoxelMap.
- Tus pasos solo se oyen a 4 bloques o menos.
- Los monstruos te ven a la mitad de distancia.
- Puedes mirar a un enderman a los ojos.

Se fabrican en la mesa de trabajo, en cualquier orden, con **1 de tablones + 1 de cuero** y además:

| Careta | Ingredientes |
|---|---|
| Payaso | Lana roja y tinte azul |
| Cerdo | Tinte rosa y chuleta de cerdo cruda |
| Bufón | Lana roja, lana amarilla y pepita de oro |
| Comedia | Tinte amarillo y tinte rojo |
| Tragedia | Tinte blanco y tinte azul |
| Comet | Tinte blanco y tinte verde |

Si matas a alguien con una careta puesta, el mensaje de muerte dice que ha sido «Alguien». La consola del servidor sí registra quién.

A la del payaso y a la del bufón se les corre la pintura bajo la lluvia o en el agua: empieza a los 5 segundos y a los 15 están empapadas. Tardan unos 30 en secarse del todo.

### El dúo

Una **comedia** y una **tragedia** se pueden vincular: con las caretas puestas y frente a frente, cada uno hace shift + clic derecho al otro con la mano vacía.

- Cada uno ve el nombre de su pareja, oye sus pasos con normalidad y la tiene en el minimapa. Para los demás siguen ocultos.
- Oye un latido cuando la hieren, más fuerte cuanta menos vida le queda.
- Si la pareja muere, la comedia se convierte en tragedia y la tragedia llora. Se les pasa al reencontrarse a 3 bloques.

El vínculo se guarda en las caretas, y solo vale si cada uno lleva la suya.

## Los marcos

Tres marcos de pared para las caretas y también para la máscara de jugador, que enseña la cara de la persona copiada.

| Marco | Receta |
|---|---|
| Placa de trofeo | 6 de tablones en forma de escudo y 1 pepita de oro en el centro. Lleva el nombre en la chapa |
| Teatrillo | 6 pepitas de oro en las filas de arriba y abajo; en medio, lana roja, tablones y lana roja |
| Clavo y cordel | 1 pepita de hierro y 1 hilo, en cualquier orden |

- **Clic derecho con una máscara en la mano:** la cuelga, o la cambia por la que había.
- **Clic derecho con la mano vacía:** te pones la colgada y cuelgas la que llevabas.
- **Shift + clic derecho con la mano vacía:** la coges con la mano.

La careta colgada gira para mirar a quien se acerca a menos de 6 bloques, salvo que lleve otra careta.

## Arrancar máscaras

Por la espalda, agachado y con la mano vacía, el clic derecho le quita a otro la careta y te la quedas. También funciona con la máscara de jugador, que no se ve: si la llevaba, queda descubierto.

## Mascotas

Los lobos gruñen y los gatos bufan cuando se les acerca alguien disfrazado de su dueño. No atacan.

## Logros

Hay 16, en su propia pestaña, y tres son secretos. Ninguno se anuncia en el chat, porque delataría a quien lo consigue.

## Combinaciones

Las caretas se pueden combinar con la poción, pero no con la máscara de jugador, porque van en el mismo hueco.

## Customizable Player Models

Compatible con [CPM](https://modrinth.com/plugin/custom-player-models), que es opcional y funciona con modelos de cualquier forma.

- El impostor toma el modelo que llevaba la víctima al cortarle el pelo o, si está conectada, el que lleva ahora, con las partes que tenga activadas. Cada uno hace sus propios gestos, y el impostor puede usar los del modelo copiado.
- Cuando el original se acerca, se deforma **ese modelo**: las piezas se descolocan, se alargan los brazos y la cabeza, y la textura se pudre.
- Al transformarse, el cuerpo entero se derrite hasta quedar en un charco y de ahí sale el nuevo. En los últimos 10 segundos de la poción se hunde y se pudre poco a poco.
- Las caretas se ajustan al tamaño de la cabeza del modelo y se separan si tiene hocico.
- La muda es el modelo vacío, los marcos enseñan su cabeza y el color del pelo sale de su textura.

Los modelos que construyen la cabeza dentro de otra pieza usan el sitio normal para las caretas. Las texturas de más de un millón de píxeles no se pudren.

Para copiar los modelos que no van dentro de la skin, CPM tiene que estar también en el servidor.

## Configuración

`config/dopplegangling.json`, en el servidor. Se aplica al reiniciar.

| Opción | Por defecto | |
|---|---|---|
| `hairCutting` | `true` | Permite cortar el pelo |
| `hairCooldownSeconds` | `300` | Espera entre cortes a la misma víctima |
| `backAngleDegrees` | `120` | Ancho del cono trasero en el que se puede cortar |
| `potionSeconds` / `longPotionSeconds` | `180` / `480` | Duración de las pociones |
| `flickerDistance` / `warpDistance` / `monsterDistance` | `16` / `8` / `4` | Distancias de cada fase |
| `monsterDamageMultiplier` | `1.5` | Daño del monstruo contra el original. Con `1` no hay extra |
| `shedSkinSeconds` | `120` | Cuánto dura la muda. Con `0` no aparece |
| `brushHairChance` | `0.5` | Probabilidad de que al cepillar una muda salga un pelo |
| `maskEncounters` | `10` | Encuentros que aguantan las máscaras nuevas |
| `maskEncounterDistance` / `maskResetDistance` | `8` / `16` | Dónde empieza un encuentro y dónde termina |
| `maskExposedSeconds` | `5` | Tiempo como monstruo al romperse |
| `hidingMaskStepDistance` | `4` | Hasta dónde se oyen los pasos de quien lleva una careta |
| `hidingMaskMobSight` | `0.5` | A qué parte de su distancia normal ven los mobs a quien lleva una careta. Con `1` no cambia |
| `maskTearing` | `true` | Permite arrancar máscaras |
| `petWarnDistance` | `8` | A qué distancia avisan las mascotas. Con `0` no avisan |
| `doubleMinutes` | `30` | Cada cuántos minutos de noche o en una cueva aparece el doble, de media. Con `0` no aparece |
| `strangeSkinMinutes` | `45` | Lo mismo para las mudas ajenas, solo en cuevas |
| `diaryChance` | `0.35` | Probabilidad de que haya un diario junto a una muda ajena con tu skin |
| `extraStepMinutes` | `12` | Cada cuántos minutos en una cueva se oye un paso de más |
| `behindMinutes` | `25` | Cada cuántos minutos se prepara alguien detrás de ti en tercera persona |
| `joinMessageMinutes` | `120` | Cada cuántos minutos sale el mensaje de que has entrado |
| `openDoorChance` | `0.1` | Probabilidad de encontrar abierta una puerta al volver |
| `deathDoubleChance` | `0.35` | Probabilidad de ver al doble al morir |
| `changeChatName` | `true` | El chat muestra el nombre falso |
| `changeTabList` | `true` | La lista de jugadores muestra el nombre y la cara falsos |

La consola del servidor registra siempre quién va disfrazado de quién y quién escribe cada mensaje.

## Compilar

Con Java 21:

```
./gradlew build
```

Los .jar quedan en `versions/1.20.1/build/libs` y `versions/1.21.1/build/libs`.

El código común está en `shared/`. Lo que cambia entre versiones de Minecraft está en `versions/`.

## Licencia

Copyright (c) 2026 DougG865. Todos los derechos reservados (All Rights Reserved). Los detalles están en [LICENSE](LICENSE).
