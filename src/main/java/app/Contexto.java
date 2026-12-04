package app;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import javafx.beans.property.ReadOnlyIntegerProperty;
import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import modelo.CorrectorController;
import modelo.Palabra;
import modelo.Trie;
import TDAs.DoublyLinkedList;
import TDAs.Entry;

/**
 * Estado compartido de la aplicacion: el diccionario visible, el controlador
 * (Trie + Huffman) y los numeros que alimentan la cabecera.
 */
public final class Contexto {

    public record Estadisticas(int palabras, int caracteres, int nodos, int altura) { }

    private static final int LIMITE_PALABRAS = 20_000;

    private final ObservableList<Palabra> palabras = FXCollections.observableArrayList();
    private final List<Runnable> oyentes = new ArrayList<>();
    private final Consumer<String> verEnTrie;

    private final ReadOnlyIntegerWrapper version = new ReadOnlyIntegerWrapper();

    private CorrectorController corrector = new CorrectorController();
    private int bitsOriginales;
    private int bitsComprimidos;
    private double tasa;
    private boolean integridadOk;

    public Contexto(Consumer<String> verEnTrie) {
        this.verEnTrie = verEnTrie;
        cargarDemo();
    }

    // ------------------------------------------------------------------ estado

    public ObservableList<Palabra> getPalabras() { return palabras; }

    public CorrectorController getCorrector() { return corrector; }

    public int getBitsOriginales() { return bitsOriginales; }

    public int getBitsComprimidos() { return bitsComprimidos; }

    public double getTasa() { return tasa; }

    public boolean isIntegridadOk() { return integridadOk; }

    public ReadOnlyIntegerProperty versionProperty() { return version.getReadOnlyProperty(); }

    public void escuchar(Runnable oyente) { oyentes.add(oyente); }

    public void verEnTrie(String palabra) { verEnTrie.accept(palabra); }

    // --------------------------------------------------------------- comandos

    public void agregar(Palabra p) {
        int i = palabras.indexOf(p);          // equals por texto
        if (i >= 0) palabras.set(i, p);       // actualiza la frecuencia
        else palabras.add(p);
        reconstruir();
    }

    public void eliminar(Palabra p) {
        if (palabras.remove(p)) reconstruir();
    }

    public void cargarDemo() {
        Object[][] demo = {
            {"casa", 900}, {"casco", 120}, {"caso", 700}, {"caro", 400},
            {"computadora", 500}, {"computación", 300}, {"compartir", 350},
            {"comida", 600}, {"comer", 650}
        };
        palabras.setAll(demoDe(demo));
        reconstruir();
    }

    public void cargar(List<Palabra> nuevas) {
        if (nuevas.size() > LIMITE_PALABRAS) {
            nuevas = nuevas.subList(0, LIMITE_PALABRAS);
        }
        palabras.setAll(nuevas);
        reconstruir();
    }

    public void vaciar() {
        palabras.clear();
        reconstruir();
    }

    public String textoDiccionario() {
        StringBuilder sb = new StringBuilder();
        for (Palabra p : palabras) sb.append(p.getTexto()).append('\n');
        return sb.toString();
    }

    /** Busca la frecuencia de una palabra ya insertada (o null). */
    public Integer frecuenciaDe(String palabra) {
        Trie.Nodo actual = corrector.getDiccionario().getRaiz();
        for (char c : palabra.toLowerCase().toCharArray()) {
            actual = actual.getHijos().get(c);
            if (actual == null) return null;
        }
        return actual.isEsFinal() ? actual.getFrecuencia() : null;
    }

    /** Cuenta cuantas palabras del diccionario empiezan con el prefijo. */
    public int palabrasConPrefijo(String prefijo) {
        Trie.Nodo inicio = corrector.getDiccionario().getRaiz();
        for (char c : prefijo.toLowerCase().toCharArray()) {
            inicio = inicio.getHijos().get(c);
            if (inicio == null) return 0;
        }
        return contarFinales(inicio);
    }

    private int contarFinales(Trie.Nodo n) {
        int total = n.isEsFinal() ? 1 : 0;
        for (Entry<Character, Trie.Nodo> e : n.getHijos().entrySet()) total += contarFinales(e.getValue());
        return total;
    }

    // --------------------------------------------------------------- internos

    private void reconstruir() {
        CorrectorController nuevo = new CorrectorController();
        DoublyLinkedList<Palabra> lista = new DoublyLinkedList<>();
        for (Palabra p : palabras) lista.addLast(p);
        nuevo.cargarDiccionario(lista);

        bitsOriginales = 0;
        bitsComprimidos = 0;
        tasa = 0;
        integridadOk = false;
        if (!palabras.isEmpty()) {
            tasa = nuevo.comprimirDiccionario(lista);
            bitsOriginales = nuevo.bitsOriginales();
            bitsComprimidos = nuevo.bitsComprimidos();
            integridadOk = nuevo.verificarIntegridad();
        }
        corrector = nuevo;
        version.set(version.get() + 1);
        for (Runnable r : oyentes) r.run();
    }

    private List<Palabra> demoDe(Object[][] datos) {
        List<Palabra> lista = new ArrayList<>();
        for (Object[] fila : datos) lista.add(new Palabra((String) fila[0], (Integer) fila[1]));
        return lista;
    }

    // ------------------------------------------------------------ estadisticas

    public Estadisticas estadisticas() {
        Trie.Nodo raiz = corrector.getDiccionario().getRaiz();
        int[] contador = new int[1];
        int altura = altura(raiz, contador);
        int caracteres = 0;
        for (Palabra p : palabras) caracteres += p.getTexto().length();
        return new Estadisticas(palabras.size(), caracteres, contador[0], Math.max(0, altura - 1));
    }

    private int altura(Trie.Nodo n, int[] contador) {
        contador[0]++;
        int h = 0;
        for (Entry<Character, Trie.Nodo> e : n.getHijos().entrySet()) {
            h = Math.max(h, altura(e.getValue(), contador));
        }
        return h + 1;
    }
}
