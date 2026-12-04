package demo;

import TDAs.DoublyLinkedList;
import modelo.CodificadorHuffman;
import modelo.CorrectorController;
import modelo.Palabra;
import modelo.Sugerencia;

/**
 * Demo de consola equivalente a la del documento (seccion 4.6).
 * Sirve para comprobar que la logica produce la salida esperada.
 */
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
