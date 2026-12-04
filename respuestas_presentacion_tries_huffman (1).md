# Tema X: Tries y Codificación de Huffman
**Ejemplo de aplicación:** Corrector automático (verificación, autocompletado, sugerencias y diccionario comprimido)
**Curso:** Estructura de Datos, USFQ, 202610

> Notación usada en todo el documento:
> *m* = longitud de una palabra, *n* = número de palabras del diccionario, *N* = total de caracteres del diccionario, *σ* = tamaño del alfabeto, *L* = longitud del texto a comprimir, *d* = número de símbolos distintos del texto, *h* = altura de un árbol (en aristas: una hoja tiene altura 0), *α* = factor de carga de una tabla hash (entradas / capacidad).
>
> Convenciones del curso: las estructuras auxiliares son las del paquete `TDAs` (`ProbeHashMap`, `TreeMap`, `DoublyLinkedList`). El O(1) de una tabla hash es **esperado**, no garantizado: su peor caso es O(*n*).

---

## 1. ¿En qué consisten?

### 1.1 Trie (árbol de prefijos)

**Conceptos generales a los que pertenece**

| Concepto general | Por qué pertenece |
|---|---|
| Árbol general ordenado (raíz, hijos, hojas, altura) | Es un árbol con raíz y un número variable de hijos por nodo (hasta σ). En el curso corresponde a `LinkedTree` (cantidad variable de hijos), no a `LinkedBinaryTree` (dos hijos con rol). |
| TDA Mapa / Diccionario | Asocia claves (cadenas) con valores (frecuencia, definición, etc.) como la interfaz `Map` del curso (`get`, `put`, `remove`). Además, cada nodo usa internamente un mapa carácter → hijo. |
| Estructura para cadenas | Descompone la clave en caracteres y los usa como "camino" de búsqueda. |
| Árbol digital (*digital search tree*) | La decisión de ramificación depende de los símbolos de la clave, no de comparar claves completas. |

**Características exclusivas (lo que lo distingue de otros árboles y mapas)**

1. **El camino raíz → nodo es el prefijo.** La clave no se guarda completa en ningún nodo; se *reconstruye* recorriendo el camino. Un BST o un `TreeMap` guardan la clave entera en cada nodo.
2. **Las palabras que comparten prefijo comparten nodos.** "casa", "casco" y "caso" comparten el camino `c → a → s`.
3. **Cada arista representa un carácter**, y los hijos están indexados por ese carácter.
4. **Marca de fin de palabra** (`esFinal`). Un nodo interno también puede ser una palabra completa ("casa" es prefijo de "casas").
5. **El costo no depende de *n*, solo de *m*.** Buscar una palabra recorre a lo sumo *m* nodos, sin importar cuántas palabras haya (con σ constante; el costo por nodo depende de la estructura de los hijos, ver 3.1).
6. **Sin colisiones y sin comparar claves completas** (a diferencia de una tabla hash o un BST).
7. **Recorrido en preorden con hijos ordenados = orden lexicográfico.** Entrega las palabras ya ordenadas sin ordenar nada. Para eso los hijos deben vivir en un mapa **ordenado** (`TreeMap`, `SortedTableMap`); con un mapa hash (`ProbeHashMap`) ese orden se pierde.
8. **Soporta de forma nativa búsquedas por prefijo**, algo que ni un mapa hash (`ProbeHashMap`, `ChainHashMap`) ni un `UnsortedTableMap` pueden hacer eficientemente: una tabla hash intercambia orden por velocidad (no tiene `floorEntry` ni `subMap`).
9. **Altura (en aristas) = longitud de la palabra más larga** (no depende de *n*, no se desbalancea y no necesita rotaciones).

```
            (raíz)
              │
              c
              │
              a
            ╱   ╲
           s     r
         ╱ │ ╲    ╲
       a*  c  o*    o*
            │
            o*        (* = esFinal: casa, casco, caso, caro)
```

### 1.2 Codificación de Huffman

**Conceptos generales a los que pertenece**

| Concepto general | Por qué pertenece |
|---|---|
| Compresión de datos **sin pérdida** (*lossless*) | El texto original se recupera exactamente. |
| Codificación de **longitud variable** | Cada símbolo recibe una cantidad distinta de bits. |
| **Códigos prefijo** (*prefix-free codes*) | Ningún código es prefijo de otro. |
| **Algoritmos voraces** (*greedy*) | En cada paso fusiona los dos árboles de menor frecuencia. |
| Árbol binario **propio** (cada nodo interno tiene 2 hijos) | Tiene *d* hojas y *d − 1* nodos internos (*e = i + 1*, *n = 2e − 1*), es decir, 2*d* − 1 nodos. Se puede representar con `LinkedBinaryTree`. |
| TDA **Cola de Prioridad** | Se usa para extraer repetidamente los dos nodos de menor frecuencia (`removeMin`). La `PriorityQueue` del curso es una lista ordenada: `insert` O(*n*), `removeMin` O(1). |
| TDA **Mapa** (tabla hash) | Hay dos mapas de clave única: símbolo → frecuencia y símbolo → código. Se usa `ProbeHashMap`. |

**Características exclusivas**

1. **Los símbolos están solo en las hojas.** El código de un símbolo es el camino de la raíz a su hoja (0 = izquierda, 1 = derecha).
2. **Símbolos más frecuentes ⇒ códigos más cortos**; los raros ⇒ códigos largos.
3. **Propiedad de prefijo:** como los símbolos son hojas, ningún código es prefijo de otro, lo que hace la decodificación **sin ambigüedad** y sin separadores.
4. **Es óptimo** entre todos los códigos prefijo que codifican símbolo por símbolo (minimiza la longitud total en bits).
5. **El árbol depende de las frecuencias del texto**, por lo que el árbol (o la tabla de frecuencias) debe guardarse junto con el texto comprimido.
6. **Se construye de abajo hacia arriba** (de las hojas a la raíz), a diferencia de un BST o un Trie.
7. **Decodificar = recorrer el árbol bit a bit**; al llegar a una hoja se emite el símbolo y se vuelve a la raíz.
8. **Con empates hay varios árboles óptimos.** Cambian los códigos, pero no la longitud total. Conviene un desempate determinista para que el árbol sea el mismo en cada ejecución y se pueda reconstruir desde la tabla de frecuencias (ver 4.4).

```
Texto: "abracadabra"  → a:5, b:2, r:2, c:1, d:1      (0 = izquierda, 1 = derecha)

                (11)
               /    \
           a(5)      (6)
                    /   \
                r(2)     (4)
                        /   \
                    b(2)     (2)
                            /   \
                        c(1)     d(1)

   a=0   r=10   b=110   c=1110   d=1111   →  23 bits (frente a 88 con 8 bits por carácter)
```

> Con otro desempate saldría otro árbol (por ejemplo `a=0, c=100, d=101, b=110, r=111`), igual de óptimo: también 23 bits.

### 1.3 ¿Cómo se relacionan en el corrector?

Son estructuras **distintas con objetivos distintos**, y se complementan:

| | Trie | Huffman |
|---|---|---|
| Objetivo | **Buscar** rápido (por palabra y por prefijo) | **Almacenar** menos bits |
| Recurso que optimiza | Tiempo de consulta | Espacio de almacenamiento |
| Rol en el corrector | Diccionario en memoria: verificar, autocompletar, sugerir | Diccionario en disco / transmisión comprimido |
| TDAs del curso en que se apoya | Árbol general (`LinkedTree`) + un mapa ordenado por nodo (`TreeMap`) | Árbol binario propio (`LinkedBinaryTree`) + `PriorityQueue` + mapa hash (`ProbeHashMap`) |

> En el código se usan nodos propios (`Nodo`) por simplicidad; la estructura es la misma que con `LinkedTree` / `LinkedBinaryTree`.

---

## 2. ¿En qué tipo de problemas se emplean?

### Trie
- **Autocompletado** (buscadores, teclados, IDEs).
- **Corrector ortográfico** (verificar existencia y generar candidatos).
- **Diccionarios** y juegos de palabras (Scrabble, Boggle, Wordle solvers).
- **Enrutamiento IP** (*longest prefix match*, con trie binario).
- **Búsqueda por prefijo** en agendas de contactos y catálogos.
- **Filtros de palabras** y detección de palabras prohibidas (Aho-Corasick usa un trie).
- Variantes: *trie comprimido* (Patricia/radix) y *suffix trie* para búsqueda de patrones en texto (Goodrich, cap. 13).

### Huffman
- **Compresión de archivos** (parte de DEFLATE en ZIP/gzip/PNG).
- **Compresión de imágenes y audio** (JPEG y MP3 usan Huffman en su etapa final).
- **Transmisión de datos** con ancho de banda limitado.
- **Almacenamiento** de textos con distribución de símbolos muy desigual (idiomas naturales, logs, código fuente).

### En nuestro corrector automático
| Subproblema | Estructura |
|---|---|
| ¿La palabra está en el diccionario? | Trie |
| Autocompletar al escribir "comp..." | Trie (búsqueda por prefijo) |
| Sugerir correcciones para "compuatdora" | Trie + distancia de edición con poda |
| Guardar el diccionario ocupando menos espacio | Huffman |
| Contar frecuencias de símbolos y guardar la tabla símbolo → código | `ProbeHashMap` (mapa hash del curso) |

---

## 3. Ventajas y desventajas (por criterios)

### 3.1 Trie

| Criterio | Ventaja | Desventaja |
|---|---|---|
| **Tiempo de búsqueda** | O(*m*), independiente de *n*. Sin colisiones ni peor caso degenerado. | Un mapa hash del curso (`ProbeHashMap`/`ChainHashMap`) también resuelve `get` en O(*m*) **esperado** (el código hash de una cadena es un polinomio evaluado con la regla de Horner, O(*m*), y cada `equals` cuesta O(*m*)); su peor caso es O(*n*·*m*) si todo colisiona. La ventaja real del Trie no es la velocidad de la búsqueda exacta, sino que no tiene peor caso por colisiones. |
| **Funcionalidad** | Búsqueda por prefijo, autocompletado y orden lexicográfico "gratis". Un mapa hash (`ProbeHashMap`, `ChainHashMap`) no los ofrece. | Solo sirve para claves que se puedan descomponer en símbolos (cadenas, números como dígitos, IPs). |
| **Uso de memoria** | Comparte prefijos: palabras similares no repiten sus caracteres. | Cada nodo guarda referencias a hijos (arreglo de σ o mapa). En el peor caso O(*N*·σ). Con arreglos, la mayoría de las posiciones quedan en `null`. |
| **Estabilidad / balanceo** | Altura = longitud de la palabra más larga; no se desbalancea y no necesita rotaciones. | Si las palabras no comparten prefijos, no hay ahorro y la memoria es mayor que la de un arreglo ordenado. |
| **Localidad de caché** | — | Muchos nodos dispersos en memoria ⇒ más fallos de caché que un arreglo contiguo. |
| **Complejidad de implementación** | Insertar y buscar son simples (un bucle sobre los caracteres). | Eliminar es más delicado (hay que podar nodos que quedan sin hijos y sin `esFinal`). Las variantes comprimidas son más complejas. |
| **Dependencia del alfabeto** | Con alfabeto pequeño (a–z) es muy eficiente. | Con alfabetos grandes (Unicode) el arreglo por nodo es inviable; hay que usar un mapa por nodo (ver la tabla de abajo). Con `TreeMap` el costo por nivel pasa de O(1) a O(log σ) en promedio y O(σ) en el peor caso, porque el `TreeMap` del curso no se autobalancea. |
| **Escalabilidad** | El tiempo por consulta no crece al agregar palabras. | La memoria sí crece con *N*; para diccionarios enormes se necesita un trie comprimido. |

**Alternativas descartadas para el diccionario del corrector**

| Alternativa | Razón por la que se descarta |
|---|---|
| Mapa hash (`ProbeHashMap`/`ChainHashMap`) / `UnsortedTableMap` | Una tabla hash intercambia orden por velocidad: no tiene `floorEntry` ni `subMap`, y autocompletar obligaría a recorrer todo el diccionario, O(*n*·*m*). `UnsortedTableMap` además busca linealmente: `get` en O(*n*·*m*). |
| `SortedTableMap` / arreglo ordenado | `get` en O(*m* log *n*) (búsqueda binaria; cada comparación de cadenas cuesta O(*m*)); `put` y `remove` en O(*n*) por desplazamiento. El prefijo se resuelve con `subMap(prefijo, prefijo + '\uffff')` (recuerda que `subMap` es `[from, to)`), pero no hay poda para la distancia de edición. |
| `TreeMap` / BST | Cada nivel compara cadenas completas: O(*m*·*h*) con *h* hasta *n*, porque no se autobalancea (para balancear hay que usar `ArbolBalanceable`, O(*n*)). El prefijo se puede resolver con `subMap`, pero las sugerencias por distancia de edición no se pueden podar. |

**Estructura para los hijos de cada nodo (decisión de diseño)**

Regla de elección: clave única + operación por clave ⇒ mapa; como aquí además se necesita **orden alfabético**, el mapa debe ser ordenado.

| Estructura | Acceso a un hijo | Orden alfabético | Veredicto |
|---|---|---|---|
| Arreglo de σ referencias | O(1) | Sí (por índice) | Solo con alfabeto pequeño y fijo; casi todas las posiciones quedan en `null`. |
| `ProbeHashMap<Character, Nodo>` | O(1) esperado, O(σ) peor caso | **No**: `entrySet()` sale en el orden de la tabla | Descartada: autocompletar tendría que ordenar los hijos de cada nodo. |
| `SortedTableMap` | O(log σ) | Sí | `put` cuesta O(σ) por desplazamiento; válida si el Trie se carga una vez y luego solo se consulta. |
| **`TreeMap` (elegida)** | O(*h*) con *h* ≤ σ | Sí | Orden "gratis" y altas/bajas de palabras frecuentes (diccionario del usuario). Como un nodo tiene a lo sumo σ hijos, su falta de autobalanceo está acotada por σ. |

### 3.2 Huffman

| Criterio | Ventaja | Desventaja |
|---|---|---|
| **Tasa de compresión** | Óptimo entre los códigos prefijo símbolo a símbolo; muy buena compresión cuando las frecuencias son desiguales (texto en español). | Si todos los símbolos son casi equiprobables, casi no comprime (se acerca a longitud fija). |
| **Corrección (pérdida)** | Sin pérdida: se recupera el original exacto. | — |
| **Decodificación** | Sin ambigüedad ni separadores gracias a la propiedad de prefijo. Simple: recorrer el árbol. | Decodificación bit a bit; no hay acceso aleatorio (para leer el símbolo *k* hay que decodificar desde el inicio). |
| **Tiempo de construcción** | O(*L* + *d* log *d*) con cola de prioridad tipo heap (O(*L* + *d*²) con la `PriorityQueue` del curso, que es una lista ordenada); el árbol es pequeño (*d* hojas), así que en la práctica domina O(*L*). | Requiere **dos pasadas** sobre el texto (contar frecuencias y luego codificar), por lo que no sirve tal cual para flujos en tiempo real. |
| **Espacio extra** | El árbol solo tiene 2*d* − 1 nodos. | Hay que **guardar el árbol o la tabla de frecuencias** junto al archivo; en textos muy cortos ese costo puede superar lo ahorrado. |
| **Uso de contexto** | — | Ignora las repeticiones y el contexto ("qu" casi siempre seguido de vocal); algoritmos como LZ77/LZW comprimen mejor al explotar patrones repetidos. |
| **Granularidad** | — | Cada símbolo ocupa un número **entero** de bits; no puede asignar 1.3 bits a un símbolo muy probable (la codificación aritmética sí). |
| **Adaptabilidad** | Fácil de implementar con las estructuras del curso (árbol binario propio + cola de prioridad + mapa hash). | Es estático: si cambian las frecuencias hay que reconstruir el árbol (existe Huffman adaptativo, pero es más complejo). |

**Mapa símbolo → frecuencia / símbolo → código: ¿por qué `ProbeHashMap`?**

Son mapas de clave única, solo se usan `get` y `put` (nunca `remove`, así que no aparece el objeto `DEFUNCT`), no necesitan orden y tienen pocas claves (*d*). Si el enunciado no nombra la estrategia de colisiones, el curso usa sondeo lineal. Con α ≤ 0.5 (`AbstractHashMap` redimensiona al superar ese valor) se esperan unos 2 sondeos por inserción (fórmula 1/(1 − α) de las diapositivas).

| Alternativa | Razón por la que se descarta |
|---|---|
| `ChainHashMap` | Funciona igual (O(1) esperado), pero crea un `UnsortedTableMap` por celda: más memoria sin beneficio con tan pocas claves. |
| `DoubleHashMap` | Exige capacidad prima y `d(k) = q − (k mod q)`; reduce el *clustering*, que con α ≤ 0.5 y pocas claves es irrelevante. |
| `TreeMap` / `SortedTableMap` | Aportan orden, que Huffman no necesita, a un costo de O(*h*) / O(log *d*) en lugar de O(1) esperado. |
| `UnsortedTableMap` | `get` en O(*d*) por símbolo: codificar costaría O(*L*·*d*). |

---

## 4. Implementación en Java

> El código de esta sección se compiló y ejecutó contra las clases reales del paquete `TDAs` del curso (`ProbeHashMap`, `DoublyLinkedList`, `TreeMap`, `LinkedBinaryTree`, interfaz `PriorityQueue`).

### 4.1 Diseño orientado a objetos (entidades y controlador)

| Clase | Tipo | Responsabilidad |
|---|---|---|
| `Palabra` | Entidad | `texto`, `frecuencia` (uso en el idioma). `equals`/`hashCode` por `texto`. Sin lógica de búsqueda. |
| `Sugerencia` | Entidad | `texto`, `distancia`, `frecuencia`. Resultado de una corrección. |
| `Trie` (+ `Nodo` interno) | Estructura de datos | `insertar`, `contiene`, `autocompletar`, `sugerir`. Los hijos de cada nodo van en un `TreeMap` del paquete `TDAs`. |
| `CodificadorHuffman` (+ `Nodo` interno) | Estructura / algoritmo | `codificar`, `decodificar`, `tasaCompresion`. Frecuencias y tabla de códigos en `ProbeHashMap`. |
| `CorrectorController` | Controladora | Coordina Trie y Huffman; expone las operaciones del corrector. **No imprime**: devuelve datos (`boolean`, `double`, `DoublyLinkedList`). |
| `Main` | Vista / demo | Arma las listas, llama al controlador, **recorre con for-each** e imprime resultados. |

```
Main ──► CorrectorController ──► Trie ──► Palabra / Sugerencia
                            └──► CodificadorHuffman
```

**Convenciones del curso que sigue el código**
- Entidad = datos puros, atributos privados y `equals`/`hashCode` por el campo clave (inmutable). El controlador no imprime; las colecciones que devuelve son `DoublyLinkedList` (`addLast` es O(1)). `ArrayList` solo como estructura de trabajo interna (en `Trie.sugerir`, para ordenar).
- Se usan `ProbeHashMap`, `TreeMap` y `DoublyLinkedList` del paquete `TDAs`, no `java.util.HashMap`, `TreeMap` ni `List`.
- No importes `java.util.*` junto con `TDAs.*`: `Map`, `Entry` y `TreeMap` existen en ambos paquetes y el compilador marca ambigüedad. Usa imports explícitos.
- La cola de prioridad es la interfaz `TDAs.PriorityQueue` (ver nota en 4.4).
- Las precondiciones inválidas lanzan `IllegalArgumentException`.

### 4.2 Entidades

```java
public class Palabra {
    private final String texto;
    private final int frecuencia;

    public Palabra(String texto, int frecuencia) {
        if (texto == null || texto.isEmpty() || frecuencia < 0)
            throw new IllegalArgumentException("Palabra o frecuencia inválida");
        this.texto = texto.toLowerCase();
        this.frecuencia = frecuencia;
    }
    public String getTexto() { return texto; }
    public int getFrecuencia() { return frecuencia; }

    // Dos palabras son la misma si tienen el mismo texto (campo clave, inmutable).
    @Override public boolean equals(Object o) {
        return o instanceof Palabra p && texto.equals(p.texto);
    }
    @Override public int hashCode() { return texto.hashCode(); }
}
```

```java
public record Sugerencia(String texto, int distancia, int frecuencia) { } // Java 16+
```

### 4.3 Trie

```java
import TDAs.DoublyLinkedList;
import TDAs.Entry;
import TDAs.TreeMap;            // TreeMap del paquete TDAs (no java.util)
import java.util.ArrayList;
import java.util.Comparator;

public class Trie {

    private static class Nodo {
        // Hijos ordenados por carácter => el recorrido sale en orden alfabético.
        // TreeMap del curso: O(h) con h <= σ (no se autobalancea, pero un nodo
        // tiene como máximo σ hijos, así que h está acotada por σ).
        final TreeMap<Character, Nodo> hijos = new TreeMap<>();
        boolean esFinal;
        int frecuencia;
    }

    private final Nodo raiz = new Nodo();
    private int totalPalabras;

    /** O(m·h) con h <= σ por nivel: promedio O(m log σ), peor caso O(m·σ); σ constante => O(m). */
    public void insertar(String palabra, int frecuencia) {
        Nodo actual = raiz;
        for (char c : palabra.toCharArray()) {
            Nodo hijo = actual.hijos.get(c);
            if (hijo == null) {
                hijo = new Nodo();
                actual.hijos.put(c, hijo);
            }
            actual = hijo;
        }
        if (!actual.esFinal) totalPalabras++;
        actual.esFinal = true;
        actual.frecuencia = frecuencia;
    }

    /** O(m) para σ constante. */
    public boolean contiene(String palabra) {
        Nodo n = buscarNodo(palabra);
        return n != null && n.esFinal;
    }

    private Nodo buscarNodo(String prefijo) {
        Nodo actual = raiz;
        for (char c : prefijo.toCharArray()) {
            actual = actual.hijos.get(c);       // null si no existe el hijo
            if (actual == null) return null;
        }
        return actual;
    }

    /** O(p + S): p = largo del prefijo, S = tamaño del subárbol explorado. */
    public DoublyLinkedList<String> autocompletar(String prefijo, int max) {
        DoublyLinkedList<String> resultado = new DoublyLinkedList<>();
        Nodo inicio = buscarNodo(prefijo);
        if (inicio == null) return resultado;
        recolectar(inicio, new StringBuilder(prefijo), resultado, max);
        return resultado;
    }

    private void recolectar(Nodo nodo, StringBuilder acumulado, DoublyLinkedList<String> out, int max) {
        if (out.size() >= max) return;
        if (nodo.esFinal) out.addLast(acumulado.toString());           // addLast: O(1)
        for (Entry<Character, Nodo> e : nodo.hijos.entrySet()) {       // orden alfabético
            acumulado.append(e.getKey());
            recolectar(e.getValue(), acumulado, out, max);
            acumulado.deleteCharAt(acumulado.length() - 1);            // deshacer (backtracking)
        }
    }

    /**
     * Sugerencias por distancia de edición (Levenshtein) recorriendo el trie.
     * Se mantiene una fila de la matriz de programación dinámica por nodo y se
     * PODA la rama si el mínimo de la fila ya supera maxDist.
     * Peor caso O(N·m); en la práctica mucho menor por la poda.
     */
    public DoublyLinkedList<Sugerencia> sugerir(String objetivo, int maxDist) {
        ArrayList<Sugerencia> temp = new ArrayList<>();      // solo estructura de trabajo (se ordena)
        int[] fila = new int[objetivo.length() + 1];
        for (int i = 0; i < fila.length; i++) fila[i] = i;

        for (Entry<Character, Nodo> e : raiz.hijos.entrySet()) {
            explorar(e.getValue(), e.getKey(), new StringBuilder(), fila, objetivo, maxDist, temp);
        }
        // menor distancia primero; a igual distancia, más frecuente primero
        temp.sort(Comparator.comparingInt(Sugerencia::distancia)
                            .thenComparing(Comparator.comparingInt(Sugerencia::frecuencia).reversed()));

        DoublyLinkedList<Sugerencia> res = new DoublyLinkedList<>();   // lo que se devuelve
        for (Sugerencia s : temp) res.addLast(s);
        return res;
    }

    private void explorar(Nodo nodo, char c, StringBuilder prefijo, int[] filaPrev,
                          String objetivo, int maxDist, ArrayList<Sugerencia> res) {
        int m = objetivo.length();
        int[] fila = new int[m + 1];
        fila[0] = filaPrev[0] + 1;
        int minFila = fila[0];
        for (int j = 1; j <= m; j++) {
            int costo = (objetivo.charAt(j - 1) == c) ? 0 : 1;
            fila[j] = Math.min(Math.min(fila[j - 1] + 1,        // inserción
                                        filaPrev[j] + 1),       // eliminación
                               filaPrev[j - 1] + costo);        // sustitución
            minFila = Math.min(minFila, fila[j]);
        }
        prefijo.append(c);
        if (nodo.esFinal && fila[m] <= maxDist) {
            res.add(new Sugerencia(prefijo.toString(), fila[m], nodo.frecuencia));
        }
        if (minFila <= maxDist) {                               // poda
            for (Entry<Character, Nodo> e : nodo.hijos.entrySet()) {
                explorar(e.getValue(), e.getKey(), prefijo, fila, objetivo, maxDist, res);
            }
        }
        prefijo.deleteCharAt(prefijo.length() - 1);
    }

    public int getTotalPalabras() { return totalPalabras; }
}
```

### 4.4 Codificación de Huffman

```java
import TDAs.Entry;
import TDAs.ProbeHashMap;        // tabla hash del curso (sondeo lineal), en lugar de java.util.HashMap
import TDAs.PriorityQueue;       // interfaz de cola de prioridad del curso (clave = Nodo, orden natural)
import TDAs.SortedPriorityQueue;  // implementación con lista ordenada: insert O(n), removeMin O(1)

public class CodificadorHuffman {

    private static class Nodo implements Comparable<Nodo> {
        final char simbolo;
        final int frecuencia;
        final char menor;                // menor símbolo del subárbol (desempate determinista)
        final Nodo izq, der;

        Nodo(char s, int f, Nodo izq, Nodo der) {
            this.simbolo = s; this.frecuencia = f; this.izq = izq; this.der = der;
            this.menor = (izq == null) ? s : (char) Math.min(izq.menor, der.menor);
        }
        boolean esHoja() { return izq == null && der == null; }

        // Primero por frecuencia; si empatan, por el menor símbolo del subárbol.
        // No depende del orden de iteración del mapa hash => mismo árbol en cada ejecución.
        @Override public int compareTo(Nodo o) {
            int c = Integer.compare(frecuencia, o.frecuencia);
            return c != 0 ? c : Character.compare(menor, o.menor);
        }
    }

    private Nodo raiz;
    private final ProbeHashMap<Character, String> tabla = new ProbeHashMap<>();   // símbolo -> código

    /** Construye el árbol a partir del texto. O(L + d²) con la PriorityQueue del curso (lista ordenada). */
    public CodificadorHuffman(String texto) {
        if (texto == null || texto.isEmpty())
            throw new IllegalArgumentException("El texto no puede estar vacío");

        // 1) Frecuencias: O(L) esperado (cada get/put en ProbeHashMap es O(1) esperado)
        ProbeHashMap<Character, Integer> frec = new ProbeHashMap<>();
        for (char c : texto.toCharArray()) {
            Integer previo = frec.get(c);                 // null si es la primera vez
            frec.put(c, previo == null ? 1 : previo + 1);
        }

        // 2) Cola de prioridad con una hoja por símbolo
        PriorityQueue<Nodo, Nodo> pq = new SortedPriorityQueue<>();   // orden natural de las claves (compareTo)
        for (Entry<Character, Integer> e : frec.entrySet()) {
            Nodo hoja = new Nodo(e.getKey(), e.getValue(), null, null);
            pq.insert(hoja, hoja);                                  // la clave se ordena con compareTo
        }

        // 3) Fusionar los dos menores hasta quedar uno: d-1 iteraciones
        while (pq.size() > 1) {
            Nodo a = pq.removeMin().getValue();
            Nodo b = pq.removeMin().getValue();
            Nodo padre = new Nodo('\0', a.frecuencia + b.frecuencia, a, b);
            pq.insert(padre, padre);
        }
        raiz = pq.removeMin().getValue();

        // 4) Tabla de códigos: O(d)
        generarCodigos(raiz, "");
    }

    private void generarCodigos(Nodo n, String codigo) {
        if (n.esHoja()) {
            tabla.put(n.simbolo, codigo.isEmpty() ? "0" : codigo); // caso de un solo símbolo
            return;
        }
        generarCodigos(n.izq, codigo + "0");
        generarCodigos(n.der, codigo + "1");
    }

    /** O(L) esperado (un get en la tabla por símbolo); peor caso O(L·d) si todo colisiona. */
    public String codificar(String texto) {
        StringBuilder sb = new StringBuilder();
        for (char c : texto.toCharArray()) {
            String cod = tabla.get(c);
            if (cod == null) throw new IllegalArgumentException("Símbolo fuera del árbol: " + c);
            sb.append(cod);
        }
        return sb.toString();
    }

    /** O(B), con B = cantidad de bits. */
    public String decodificar(String bits) {
        StringBuilder sb = new StringBuilder();
        if (raiz.esHoja()) {                       // texto de un solo símbolo
            for (int i = 0; i < bits.length(); i++) sb.append(raiz.simbolo);
            return sb.toString();
        }
        Nodo actual = raiz;
        for (char b : bits.toCharArray()) {
            actual = (b == '0') ? actual.izq : actual.der;
            if (actual.esHoja()) {
                sb.append(actual.simbolo);
                actual = raiz;
            }
        }
        return sb.toString();
    }

    /** Fracción del tamaño original (8 bits por carácter) que ocupa el texto comprimido. */
    public double tasaCompresion(String original, String bits) {
        return (double) bits.length() / (original.length() * 8.0);
    }

    public String getCodigo(char simbolo) { return tabla.get(simbolo); }          // null si no existe
    public Iterable<Entry<Character, String>> getTabla() { return tabla.entrySet(); }
}
```

**Notas de diseño**

1. **`ProbeHashMap` en lugar de `HashMap`.** Ver la justificación en 3.2. Recuerda que `get`/`put` son O(1) **esperado**, no garantizado (peor caso O(*d*)).
2. **Desempate determinista.** El orden de `entrySet()` de un `ProbeHashMap` sigue la tabla, no el orden de inserción, y `AbstractHashMap` usa `scale` y `shift` aleatorios, así que puede cambiar entre ejecuciones. Por eso los empates se resuelven con el menor símbolo del subárbol (`menor`) y no con un contador según el orden de iteración: el árbol sale igual en cada ejecución y se puede reconstruir desde la tabla de frecuencias guardada.
3. **Cola de prioridad: `SortedPriorityQueue`.** Se usa la implementación del curso con lista ordenada (`insert(key, value)`, `min()`, `removeMin()`, que devuelven `Entry`). La clave y el valor son el mismo `Nodo`, y las claves se ordenan con su orden natural (`compareTo`; también acepta un `Comparator`). Sus costos son `insert` O(*n*) y `removeMin` O(1), así que la construcción es O(*d*²) (ver 5.2). Se descarta `UnsortedPriorityQueue` (`insert` O(1) pero `removeMin` O(*n*)): también daría O(*d*²) y no gana nada. Si dos nodos empatan en `compareTo`, `SortedPriorityQueue` inserta el nuevo después del existente, pero el desempate por `menor` ya hace que no haya empates.

### 4.5 Controladora

```java
import TDAs.DoublyLinkedList;

public class CorrectorController {

    private final Trie diccionario = new Trie();
    private CodificadorHuffman codec;
    private String diccionarioComprimido;      // bits
    private String textoOriginal;

    /** Carga las palabras en el Trie: O(N) (para σ constante). */
    public void cargarDiccionario(DoublyLinkedList<Palabra> palabras) {
        for (Palabra p : palabras) diccionario.insertar(p.getTexto(), p.getFrecuencia());
    }

    public boolean esCorrecta(String palabra) {
        return diccionario.contiene(palabra.toLowerCase());
    }

    /** Devuelve las completaciones en orden alfabético (máximo max). */
    public DoublyLinkedList<String> autocompletar(String prefijo, int max) {
        return diccionario.autocompletar(prefijo.toLowerCase(), max);
    }

    /** Devuelve hasta maxResultados sugerencias, ordenadas por distancia y luego por frecuencia. */
    public DoublyLinkedList<Sugerencia> corregir(String palabra, int maxDist, int maxResultados) {
        DoublyLinkedList<Sugerencia> todas = diccionario.sugerir(palabra.toLowerCase(), maxDist);
        DoublyLinkedList<Sugerencia> resultado = new DoublyLinkedList<>();
        int i = 0;
        for (Sugerencia s : todas) {
            if (i++ >= maxResultados) break;
            resultado.addLast(s);
        }
        return resultado;
    }

    /** Comprime el diccionario completo (una palabra por línea) con Huffman.
     *  Precondición: la lista no puede estar vacía (el codificador lanza IllegalArgumentException). */
    public double comprimirDiccionario(DoublyLinkedList<Palabra> palabras) {
        StringBuilder sb = new StringBuilder();
        for (Palabra p : palabras) sb.append(p.getTexto()).append('\n');
        textoOriginal = sb.toString();
        codec = new CodificadorHuffman(textoOriginal);
        diccionarioComprimido = codec.codificar(textoOriginal);
        return codec.tasaCompresion(textoOriginal, diccionarioComprimido);
    }

    /** Verifica que descomprimir devuelve exactamente el original (false si aún no se comprimió). */
    public boolean verificarIntegridad() {
        return codec != null && codec.decodificar(diccionarioComprimido).equals(textoOriginal);
    }

    public int bitsOriginales()  { return textoOriginal.length() * 8; }
    public int bitsComprimidos() { return diccionarioComprimido.length(); }
}
```

### 4.6 `Main` (demo)

```java
import TDAs.DoublyLinkedList;

public class Main {
    public static void main(String[] args) {
        String[] textos = {"casa", "casco", "caso", "caro", "computadora",
                           "computación", "compartir", "comida", "comer"};
        int[] frecuencias = {900, 120, 700, 400, 500, 300, 350, 600, 650};

        DoublyLinkedList<Palabra> palabras = new DoublyLinkedList<>();
        for (int i = 0; i < textos.length; i++)
            palabras.addLast(new Palabra(textos[i], frecuencias[i]));

        CorrectorController corrector = new CorrectorController();
        corrector.cargarDiccionario(palabras);

        System.out.println("¿'caso' existe?        " + corrector.esCorrecta("caso"));
        System.out.println("¿'cazo' existe?        " + corrector.esCorrecta("cazo"));

        System.out.print("Autocompletar 'com':   ");
        for (String s : corrector.autocompletar("com", 5)) System.out.print(s + " ");
        System.out.println();

        System.out.print("Sugerencias 'cazo':    ");
        for (Sugerencia s : corrector.corregir("cazo", 1, 3)) System.out.print(s + " ");
        System.out.println();

        System.out.print("Sugerencias 'comptadora': ");
        for (Sugerencia s : corrector.corregir("comptadora", 2, 3)) System.out.print(s + " ");
        System.out.println();

        double tasa = corrector.comprimirDiccionario(palabras);
        System.out.printf("Diccionario comprimido: %d -> %d bits (%.1f%% del original)%n",
                corrector.bitsOriginales(), corrector.bitsComprimidos(), tasa * 100);
        System.out.println("Integridad correcta:   " + corrector.verificarIntegridad());

        // Ejemplo del árbol de Huffman de la presentación
        CodificadorHuffman h = new CodificadorHuffman("abracadabra");
        String bits = h.codificar("abracadabra");
        System.out.println("abracadabra -> " + bits + " (" + bits.length() + " bits)");
        for (char c : "arbcd".toCharArray()) System.out.println("  " + c + " = " + h.getCodigo(c));
        System.out.println("decodificado: " + h.decodificar(bits));
    }
}
```

Salida esperada:

```
¿'caso' existe?        true
¿'cazo' existe?        false
Autocompletar 'com':   comer comida compartir computación computadora
Sugerencias 'cazo':    Sugerencia[texto=caso, distancia=1, frecuencia=700] Sugerencia[texto=caro, distancia=1, frecuencia=400]
Sugerencias 'comptadora': Sugerencia[texto=computadora, distancia=1, frecuencia=500]
Diccionario comprimido: 544 -> 242 bits (44.5% del original)
Integridad correcta:   true
abracadabra -> 01101001110011110110100 (23 bits)
  a = 0
  r = 10
  b = 110
  c = 1110
  d = 1111
decodificado: abracadabra
```

> En un diccionario tan pequeño, el 44.5 % **no cuenta** el costo de guardar el árbol de Huffman (o la tabla de frecuencias), que no se amortiza. Conviene mostrar la compresión con un diccionario de miles de palabras (por ejemplo, un archivo de texto con palabras en español) y mencionar este costo adicional en la discusión.

---

## 5. Análisis de desempeño Big(O)

### 5.1 Trie

| Operación | Tiempo | Explicación |
|---|---|---|
| `insertar(palabra)` | O(*m*) con σ constante | Un `get`/`put` en el `TreeMap` del nodo por carácter, cada uno O(*h*) con *h* ≤ σ: promedio O(*m* log σ), peor caso O(*m*·σ) (el `TreeMap` del curso no se autobalancea). |
| `contiene(palabra)` | O(*m*) | Se recorre a lo sumo *m* nodos. **No depende de *n*.** |
| `autocompletar(prefijo)` | O(*p* + *S*) | *p* = bajar hasta el prefijo; *S* = nodos del subárbol que se recorren (acotado por `max`). Con σ constante. |
| `sugerir(objetivo, k)` (distancia de edición con poda) | Peor caso O(*N*·*m*); en la práctica mucho menor | Cada nodo visitado calcula una fila de *m* + 1 celdas; la poda evita bajar por ramas ya inviables. |
| Altura | *m* máxima (en aristas) | Igual a la longitud de la palabra más larga; no depende de *n*. |
| Espacio | O(*N*) nodos en el peor caso; O(*N*·σ) referencias con arreglos | En el mejor caso (muchos prefijos compartidos) es bastante menos. |

**Comparación para el diccionario del corrector**

| Estructura | `contiene` | Prefijo / autocompletar | `put` |
|---|---|---|---|
| **Trie** | O(*m*) | O(*p* + *S*) | O(*m*) |
| Mapa hash (`ProbeHashMap`) | O(*m*) **esperado**; O(*n*·*m*) peor caso | O(*n*·*m*) (recorrer todo con `entrySet`) | O(*m*) esperado (amortizado: redimensiona al superar α = 0.5, con un costo O(*n*) ocasional) |
| `UnsortedTableMap` | O(*n*·*m*) | O(*n*·*m*) | O(1) según las diapositivas (inserta sin buscar); O(*n*·*m*) en la implementación del paquete, que verifica la clave |
| `SortedTableMap` | O(*m* log *n*) | O(*m* log *n* + *S*) | O(*n*) por desplazamiento |
| `TreeMap` (BST sin autobalanceo) | O(*m*·*h*), con *h* hasta *n* | `subMap`: O(*m*·*h* + *S*) | O(*m*·*h*) |

### 5.2 Huffman

| Fase | Tiempo | Explicación |
|---|---|---|
| Contar frecuencias | O(*L*) esperado | Un recorrido del texto, con un `get` y un `put` de `ProbeHashMap` por carácter (O(1) esperado; peor caso O(*L*·*d*)). |
| Crear hojas e insertarlas en la cola de prioridad | O(*d* log *d*) con heap; O(*d*²) con la `PriorityQueue` del curso | *d* inserciones. En una lista ordenada cada `insert` cuesta O(*d*). |
| Construir el árbol | O(*d* log *d*) con heap; O(*d*²) con la `PriorityQueue` del curso | *d* − 1 fusiones, cada una con 2 `removeMin` y 1 `insert`. En la lista ordenada: `removeMin` O(1) e `insert` O(*d*). |
| Generar la tabla de códigos | O(*d*) nodos recorridos (2*d* − 1) | Más el costo de armar cada código como `String`: O(Σ longitudes de código), que es O(*d* log *d*) en árboles equilibrados y O(*d*²) en el peor caso. Cada `put` es O(1) esperado. |
| Codificar | O(*L*) esperado | Un `get` en la tabla por símbolo (peor caso O(*L*·*d*) si todo colisiona). |
| Decodificar | O(*B*) | *B* = bits del texto comprimido; un paso por bit. |
| **Total (compresión)** | **O(*L* + *d*²)** con la `PriorityQueue` del curso; O(*L* + *d* log *d*) con heap y árbol no degenerado | Como *d* ≤ σ es constante para un alfabeto fijo, en la práctica es **O(*L*)**. |
| Espacio | O(*d*) | Árbol (2*d* − 1 nodos) y `ProbeHashMap` (capacidad proporcional a *d* porque α ≤ 0.5); el texto codificado ocupa *B* bits. |

**Longitud del texto comprimido:** la suma de (frecuencia × longitud del código) de cada símbolo, la mínima posible para un código prefijo símbolo a símbolo.

---

## 6. Aplicación y discusión sobre la problemática escogida: Corrector automático

### 6.1 Problema
Un editor de texto necesita: (1) detectar palabras mal escritas, (2) sugerir correcciones, (3) autocompletar mientras se escribe y (4) distribuir un diccionario grande sin ocupar demasiado espacio.

### 6.2 Flujo de la solución

```
          Diccionario (archivo)
                 │
      ┌──────────┴───────────┐
      ▼                      ▼
   Trie (RAM)          Huffman (disco)
      │                      │
 ┌────┼─────────┐      diccionario.huff
 ▼    ▼         ▼
contiene autocompletar sugerir (distancia de edición + poda)
```

1. **Al instalar / distribuir:** el diccionario se guarda **comprimido con Huffman** (menos bits en disco o en descarga).
2. **Al iniciar el programa:** se **decodifica** y se **carga en el Trie**.
3. **Al escribir:** `contiene` valida cada palabra en O(*m*); `autocompletar` ofrece completaciones con cada tecla.
4. **Si la palabra no existe:** `sugerir` recorre el Trie con la fila de DP y poda las ramas lejanas; se ordenan por distancia y luego por frecuencia.

### 6.3 Discusión
- **¿Por qué Trie y no un mapa hash (`ProbeHashMap`)?** Verificar existencia sería igual de rápido (O(*m*) esperado), pero el autocompletado y las sugerencias necesitan **prefijos**, **orden** y **poda**, que una tabla hash no ofrece: intercambia orden por velocidad.
- **¿Por qué la distancia de edición dentro del Trie?** Calcular la distancia contra las *n* palabras cuesta O(*n*·*m*²). Recorriendo el Trie, los prefijos compartidos se calculan **una sola vez** y se **descartan ramas enteras** cuando la fila ya supera el umbral.
- **¿Por qué `ProbeHashMap` dentro de Huffman y `TreeMap` dentro del Trie?** Huffman solo necesita buscar por símbolo, sin orden: tabla hash. El Trie necesita los hijos en orden alfabético: mapa ordenado.
- **¿Por qué Huffman?** Las letras del español tienen frecuencias muy desiguales (la "e" y la "a" aparecen mucho más que la "w" o la "k"), que es el escenario donde Huffman logra buena compresión.
- **Limitaciones:** el costo de las tablas hash es O(1) **esperado**, no garantizado; el `TreeMap` del curso no se autobalancea (aunque aquí su altura está acotada por σ); la `PriorityQueue` del curso (lista ordenada) vuelve la construcción de Huffman O(*d*²); el Trie consume más memoria que un arreglo ordenado; Huffman no aprovecha repeticiones de sílabas o prefijos (para eso el propio Trie o LZ funcionan mejor); y el corrector no entiende contexto ("casa" vs. "caza" son ambas válidas).
- **Mejoras posibles:** trie comprimido (radix/Patricia) para reducir memoria, ponderar las sugerencias con la frecuencia de uso, y modelos de contexto (n-gramas).

---

## 7. Conclusiones

1. **Trie y Huffman resuelven problemas distintos:** el Trie optimiza el **tiempo de consulta** sobre cadenas y el Huffman optimiza el **espacio** de almacenamiento. Combinados cubren las dos necesidades de un corrector.
2. **La fortaleza del Trie no es la búsqueda exacta, sino el prefijo:** para `contiene` un mapa hash (`ProbeHashMap`) es comparable (O(*m*) esperado); para autocompletar y sugerir, el Trie es claramente superior.
3. **Su costo depende de *m*, no de *n*:** agregar palabras al diccionario no hace más lenta la búsqueda de una palabra.
4. **El costo del Trie es la memoria**, que se mitiga con trie comprimido o con mapas por nodo en lugar de arreglos.
5. **Huffman es un ejemplo claro de algoritmo voraz** que usa una cola de prioridad y un árbol binario propio, y garantiza un código óptimo símbolo a símbolo.
6. **Huffman rinde cuando las frecuencias son desiguales** y debe guardarse el árbol junto con los datos; en textos pequeños o muy uniformes puede no valer la pena.
7. **Elegir la estructura según la operación dominante** (búsqueda por prefijo ⇒ Trie; minimizar bits ⇒ Huffman) es la lección central del curso.
8. **Cada TDA auxiliar se justifica y se declara su costo:** `ProbeHashMap` para el índice símbolo → código (O(1) esperado, no garantizado), `TreeMap` para hijos ordenados (O(*h*), sin autobalanceo), `PriorityQueue` del curso (lista ordenada) para Huffman (O(*d*²)) y `DoublyLinkedList` para devolver resultados.

---

## 8. Propuesta de distribución de la presentación (10 min)

| Tiempo | Diapositiva / bloque | Contenido |
|---|---|---|
| 0:00–0:50 | 1. Problema y contexto | Corrector automático; qué necesita (verificar, sugerir, autocompletar, comprimir). |
| 0:50–1:50 | 2. Trie: en qué consiste | Características exclusivas + dibujo del árbol. |
| 1:50–2:50 | 3. Huffman: en qué consiste | Características exclusivas + árbol de ejemplo ("abracadabra"). |
| 2:50–3:40 | 4. Tipos de problemas | Tabla de aplicaciones. |
| 3:40–4:40 | 5. Ventajas y desventajas | Tabla por criterios (resumida). |
| 4:40–5:30 | 6. Big(O) | Tabla de costos de ambos (aclarar *esperado* frente a peor caso en las tablas hash). |
| 5:30–6:00 | 7. Conclusiones | 3 ideas clave. |
| 6:00–10:00 | **Demo** | Código (clases entidad/controladora) + ejecución (grabación en OFF): `esCorrecta`, `autocompletar`, `corregir`, compresión e integridad. |

---

## 9. Declaración de uso de IA generativa (obligatoria según el enunciado)

Si usas este documento como base, recuerda informar en tu entrega:
- **En qué partes** se usó IA (por ejemplo: borrador de las respuestas, estructura del código).
- **Qué herramienta** se empleó (Claude, de Anthropic).
- **Los prompts** realizados.
- Si usas esta versión actualizada, indica también que se contrastó con las guías del curso (paquete `TDAs`: tablas hash, mapas, árboles y colas de prioridad).

Además, el enunciado exige que todos los integrantes puedan **defender y justificar** cada decisión de diseño y cada afirmación de Big(O); conviene probar el código y entender por qué cada complejidad es la que se indica.
