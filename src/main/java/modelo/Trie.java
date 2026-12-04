package modelo;

import TDAs.DoublyLinkedList;
import TDAs.Entry;
import TDAs.TreeMap;            // TreeMap del paquete TDAs (no java.util)
import java.util.ArrayList;
import java.util.Comparator;

public class Trie {

    // Se hace publico (antes private) y se agregan accesores de solo lectura
    // para que la vista JavaFX pueda dibujar el arbol. La logica no cambia.
    public static class Nodo {
        // Hijos ordenados por carácter => el recorrido sale en orden alfabético.
        // TreeMap del curso: O(h) con h <= σ (no se autobalancea, pero un nodo
        // tiene como máximo σ hijos, así que h está acotada por σ).
        final TreeMap<Character, Nodo> hijos = new TreeMap<>();
        boolean esFinal;
        int frecuencia;

        public TreeMap<Character, Nodo> getHijos() { return hijos; }

        public boolean isEsFinal() { return esFinal; }

        public int getFrecuencia() { return frecuencia; }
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

    /** Accesor de solo lectura para la visualizacion (JavaFX). */
    public Nodo getRaiz() { return raiz; }
}
