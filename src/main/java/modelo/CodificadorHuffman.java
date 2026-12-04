package modelo;

import TDAs.Entry;
import TDAs.ProbeHashMap;        // tabla hash del curso (sondeo lineal), en lugar de java.util.HashMap
import TDAs.PriorityQueue;       // interfaz de cola de prioridad del curso (clave = Nodo, orden natural)
import TDAs.SortedPriorityQueue;  // implementación con lista ordenada: insert O(n), removeMin O(1)

public class CodificadorHuffman {

    // Se hace publico y se agregan accesores de solo lectura para la vista JavaFX.
    public static class Nodo implements Comparable<Nodo> {
        final char simbolo;
        final int frecuencia;
        final char menor;                // menor símbolo del subárbol (desempate determinista)
        final Nodo izq, der;

        Nodo(char s, int f, Nodo izq, Nodo der) {
            this.simbolo = s; this.frecuencia = f; this.izq = izq; this.der = der;
            this.menor = (izq == null) ? s : (char) Math.min(izq.menor, der.menor);
        }
        public boolean esHoja() { return izq == null && der == null; }

        // Primero por frecuencia; si empatan, por el menor símbolo del subárbol.
        // No depende del orden de iteración del mapa hash => mismo árbol en cada ejecución.
        @Override public int compareTo(Nodo o) {
            int c = Integer.compare(frecuencia, o.frecuencia);
            return c != 0 ? c : Character.compare(menor, o.menor);
        }

        // --- Accesores de solo lectura para la vista ---
        public char getSimbolo() { return simbolo; }
        public int getFrecuencia() { return frecuencia; }
        public char getMenor() { return menor; }
        public Nodo getIzq() { return izq; }
        public Nodo getDer() { return der; }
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

    /** Accesor de solo lectura para la visualizacion (JavaFX). */
    public Nodo getRaiz() { return raiz; }
}
