package app.ui;

import javafx.scene.paint.Color;
import javafx.scene.text.Font;

/** Paleta y utilidades visuales compartidas por las vistas de canvas. */
public final class Tema {

    public static final Color FONDO = Color.web("#070d18");
    public static final Color TARJETA = Color.web("#0f1a2b");
    public static final Color TARJETA_CLARA = Color.web("#142238");
    public static final Color BORDE = Color.web("#22314a");
    public static final Color ACENTO = Color.web("#38d9f5");
    public static final Color AMBAR = Color.web("#fbbf24");
    public static final Color VERDE = Color.web("#34d399");
    public static final Color ROJO = Color.web("#fb7185");
    public static final Color VIOLETA = Color.web("#a78bfa");
    public static final Color TEXTO = Color.web("#e6edf7");
    public static final Color MUTED = Color.web("#8da2bf");
    public static final Color NODO = Color.web("#111d31");

    public static final String MONO = "Consolas";
    public static final String SANS = "Segoe UI";

    private Tema() { }

    public static Color alfa(Color c, double a) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), a);
    }

    public static Font sans(double tam, boolean negrita) {
        return Font.font(SANS, negrita ? javafx.scene.text.FontWeight.BOLD
                                       : javafx.scene.text.FontWeight.NORMAL, tam);
    }

    public static Font mono(double tam, boolean negrita) {
        return Font.font(MONO, negrita ? javafx.scene.text.FontWeight.BOLD
                                       : javafx.scene.text.FontWeight.NORMAL, tam);
    }

    /** Etiqueta legible para simbolos que no se ven (espacio, salto de linea, tab). */
    public static String visible(char c) {
        return switch (c) {
            case ' ' -> "␠";
            case '\n' -> "⏎";
            case '\t' -> "⇥";
            case '\0' -> "·";
            default -> String.valueOf(c);
        };
    }

    public static String mil(int n) {
        return String.format("%,d", n).replace(',', '\u00A0');
    }
}
