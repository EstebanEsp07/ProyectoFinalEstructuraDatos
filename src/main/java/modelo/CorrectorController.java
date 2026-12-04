package modelo;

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

    // --- Accesores de solo lectura para la vista (JavaFX) ---
    public Trie getDiccionario() { return diccionario; }

    public CodificadorHuffman getCodec() { return codec; }

    public String getTextoOriginal() { return textoOriginal; }
}
