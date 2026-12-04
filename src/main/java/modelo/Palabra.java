package modelo;

/**
 * Entidad: una palabra del diccionario y su frecuencia de uso en el idioma.
 * Los datos son puros: no hay logica de busqueda aqui.
 */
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

    @Override public String toString() { return texto + " (" + frecuencia + ")"; }
}
