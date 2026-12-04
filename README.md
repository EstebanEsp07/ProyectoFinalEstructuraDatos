# Corrector automático · Trie + Huffman (JavaFX)

Frontend interactivo y visual para el proyecto **"Corrector automático"** de la
materia *Estructura de Datos* (USFQ): un diccionario implementado con un **Trie**
y un compresor **Huffman**, unidos por un controlador que verifica palabras,
autocompleta prefijos, sugiere correcciones por distancia de edición y comprime
texto.

El código de los TDAs y de los modelos reproduce el diseño propuesto en
`respuestas_presentacion_tries_huffman (1).md`; la interfaz es nueva.

---

## Requisitos

| Herramienta | Versión |
|---|---|
| JDK | 17 o superior |
| JavaFX SDK | 21 (solo si compilas a mano) |
| Maven | 3.9+ (recomendado) |

## Cómo ejecutarlo

### Opción A — doble clic o PowerShell (lo más rápido)

El proyecto ya trae el **JavaFX SDK 21** en `javafx-sdk/` y detecta solo el JDK
(busca `JAVA_HOME`, `javac` en el `PATH`, `Program Files\Java` y, como último
recurso en esta máquina, el JDK que instala el launcher de Minecraft).

```powershell
.\run.ps1
```

o simplemente doble clic en **`run.bat`**. El script compila `src/main/java` en
`build/classes`, copia los recursos y abre la ventana.

Variantes:

```powershell
.\run.ps1 -Demo                                     # solo la demo por consola
.\run.ps1 -Jdk "C:\ruta\al\jdk" -JavaFx "C:\ruta\javafx-sdk-21.0.5"
```

### Opción B — Maven

```bash
mvn javafx:run
```

Maven descarga JavaFX y arranca la aplicación; no hace falta el SDK local.

### Opción C — javac/java manual

```bash
javac --module-path "javafx-sdk\lib" --add-modules javafx.controls \
      -encoding UTF-8 -d build/classes (todos los .java de src/main/java)

copy src\main\resources\app.css build\classes\app.css

java -Djava.library.path="javafx-sdk\bin" --module-path "javafx-sdk\lib" \
     --add-modules javafx.controls -cp build/classes app.Launcher
```

> `app.Launcher` no hereda de `Application`, por eso `java -cp` no falla con el
> error *"JavaFX runtime components are missing"*.
> `-Djava.library.path` apunta a las DLL nativas del SDK: sin esa propiedad la
> ventana no arranca (*"no suitable pipeline found"*).

### Demo por consola

`src/main/java/demo/Main.java` reproduce la salida esperada del documento
original (verificación, sugerencias, `544 -> 242 bits (44.5 %)`, integridad,
`abracadabra`). Sirve como prueba de regresión del modelo:

```bash
java -cp build/classes demo.Main
```

---

## Estructura

```
javafx-sdk/      SDK 21 local (jar + DLL) para ejecutar sin Maven
run.ps1          compila y ejecuta (detecta JDK y JavaFX)
run.bat          doble clic sobre run.ps1
pom.xml          proyecto Maven equivalente

src/main/java/
  TDAs/          Estructuras auxiliares del curso
                 (ProbeHashMap, AbstractHashMap, Map, Entry, TreeMap, DoublyLinkedList,
                  PriorityQueue, SortedPriorityQueue, UnsortedPriorityQueue)
  modelo/        Lógica del proyecto: Trie, CodificadorHuffman, CorrectorController, Sugerencia
  app/           Aplicación JavaFX: CorrectorApp, Contexto, Launcher
  app/ui/        Paneles y vistas: PanelDiccionario, PanelCorrector, PanelSugerencias,
                 PanelHuffman, PanelBigO, VistaTrie, VistaHuffman, Tema
  demo/          Main.java (demostración por consola)
src/main/resources/app.css   Tema oscuro
```

## Las cinco pestañas

1. **Diccionario** — tabla editable de palabras y frecuencias (agregar, quitar,
   cargar archivo, demo, vaciar). A la derecha se dibuja el **Trie** sobre un
   `Canvas`: al escribir un prefijo se ilumina la ruta animada y se marcan en
   ámbar las palabras autocompletadas. Pasar el mouse por un nodo muestra su
   prefijo y frecuencia; un clic devuelve ese prefijo al buscador.
2. **Verificar** — comprobación en vivo de `contiene(palabra)` con el costo
   `O(m)`, y autocompletado por prefijo con chips clicables y el costo
   `O(p + S)`.
3. **Sugerencias** — corrección por distancia de edición con poda del Trie:
   tabla ordenada por distancia y luego por frecuencia, barra comparativa de
   frecuencias y doble clic para llevar la palabra a *Verificar*.
4. **Huffman** — dos pasadas sobre el texto: frecuencias, árbol de Huffman
   animado (con los bits `0`/`1` en cada arista), tabla de códigos y flujo de
   bits con verificación de integridad. Al seleccionar una fila de la tabla se
   ilumina el camino que forma su código.
5. **Big-O** — tabla comparativa de costos (`Trie` vs `Huffman`: inserción,
   búsqueda, autocompletado, sugerencias, codificación, decodificación) y el
   porqué de cada estructura auxiliar.

La cabecera muestra estadísticas en vivo: palabras, caracteres `N`, nodos del
Trie, altura y porcentaje de compresión del último texto procesado.

## Atajos

| Atajo | Acción |
|---|---|
| `Ctrl+1` … `Ctrl+5` | Cambiar de pestaña |

## Notas de implementación

- **TDAs propios.** El paquete `TDAs` no venía con el documento, así que se
  reimplementó con las mismas interfaces y semántica que usa el curso:
  `ProbeHashMap` con direccionamiento abierto y factor de carga `α ≤ 0.5`,
  `TreeMap` como BST no balanceado, y `SortedPriorityQueue` como lista ordenada.
  La cota `O(d²)` de la construcción de Huffman se explica justamente por esa
  cola.
- **Accesores de solo lectura.** Los modelos se mantienen casi literales; solo
  se agregaron `getters` para dibujar (`Trie.Nodo` y `CodificadorHuffman.Nodo`
  pasaron a ser públicos con accesores, y `CorrectorController` expone
  `getDiccionario()`, `getCodec()` y `getTextoOriginal()`).
- **Diccionario de demostración.** Las frecuencias por defecto coinciden con el
  documento (`casa 900`, `casco 120`, `caso 700`, `caro 400`, `computadora 500`,
  `computación 300`, `compartir 350`, `comida 600`, `comer 650`), de modo que
  los números del ejemplo se reproducen exactamente.
- **Dibujo eficiente.** Los árboles se dibujan en un `Canvas` con
  escalado automático; si el diccionario supera los 320 nodos, la vista muestra
  las primeras capas y avisa que es parcial.
