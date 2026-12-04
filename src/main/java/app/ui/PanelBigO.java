package app.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/** Pestaña "Big-O": resumen de costos y de las decisiones de diseño. */
public final class PanelBigO extends ScrollPane {

    public PanelBigO() {
        getStyleClass().add("panel-scroll");
        setFitToWidth(true);
        setHbarPolicy(ScrollBarPolicy.NEVER);

        VBox raiz = new VBox(14);
        raiz.setPadding(new Insets(16));

        raiz.getChildren().addAll(
                regla(),
                new HBox(14, cardTrie(), cardHuffman()),
                decisiones());

        HBox.setHgrow(raiz.getChildren().get(1), Priority.ALWAYS);
        setContent(raiz);
    }

    // ------------------------------------------------------------------- regla

    private Region regla() {
        HBox h = new HBox(14);
        h.getChildren().addAll(
                decision("¿La palabra existe?", "Trie.contiene", "O(m) · no depende de n", Tema.ACENTO),
                decision("¿Qué empieza con «com»?", "Trie.autocompletar", "O(p + S) en orden", Tema.ACENTO),
                decision("¿Cuántos bits ocupa?", "Huffman", "O(L + d²) ≈ O(L)", Tema.AMBAR));
        for (javafx.scene.Node n : h.getChildren()) HBox.setHgrow(n, Priority.ALWAYS);
        return h;
    }

    private Region decision(String pregunta, String operacion, String costo, javafx.scene.paint.Color color) {
        Label p = new Label(pregunta);
        p.getStyleClass().add("muted");
        Label o = new Label(operacion);
        o.getStyleClass().add("decision");
        o.setStyle("-fx-text-fill: " + toHex(color) + ";");
        Label c = new Label(costo);
        c.getStyleClass().add("mono-pequeno");

        VBox v = new VBox(4, p, o, c);
        v.getStyleClass().add("card");
        v.setPadding(new Insets(16));
        v.setMaxWidth(Double.MAX_VALUE);
        return v;
    }

    // ------------------------------------------------------------------ tablas

    private Region cardTrie() {
        VBox v = card("Trie",
                "El costo depende de m, no de n: agregar palabras no hace más lenta una consulta.");
        v.getChildren().add(tabla(new String[][]{
                {"insertar(palabra)", "O(m)", "σ constante; TreeMap del nodo O(h), h ≤ σ"},
                {"contiene(palabra)", "O(m)", "recorre a lo sumo m nodos"},
                {"autocompletar(prefijo)", "O(p + S)", "p = prefijo, S = subárbol recorrido"},
                {"sugerir(palabra, k)", "O(N·m) peor", "la poda por fila de DP lo reduce en la práctica"},
                {"altura", "≤ m máxima", "no se desbalancea, no usa rotaciones"},
                {"espacio", "O(N·σ) refs.", "O(N) nodos; los prefijos se comparten"}
        }));
        HBox.setHgrow(v, Priority.ALWAYS);
        return v;
    }

    private Region cardHuffman() {
        VBox v = card("Huffman",
                "Óptimo entre los códigos prefijo símbolo a símbolo; requiere guardar el árbol o las frecuencias.");
        v.getChildren().add(tabla(new String[][]{
                {"contar frecuencias", "O(L) esp.", "un get y un put por carácter"},
                {"crear hojas / fusionar", "O(d²)", "SortedPriorityQueue: insert O(n)"},
                {"generar códigos", "O(d + Σ long.)", "2d − 1 nodos recorridos"},
                {"codificar", "O(L) esp.", "un get en la tabla por símbolo"},
                {"decodificar", "O(B)", "B = bits del texto comprimido"},
                {"total", "O(L + d²)", "con heap sería O(L + d log d)"}
        }));
        HBox.setHgrow(v, Priority.ALWAYS);
        return v;
    }

    private VBox card(String titulo, String sub) {
        Label t = new Label(titulo);
        t.getStyleClass().add("h2");
        Label s = new Label(sub);
        s.getStyleClass().add("muted");
        s.setWrapText(true);
        VBox v = new VBox(10, t, s);
        v.getStyleClass().add("card");
        v.setPadding(new Insets(18));
        v.setMaxWidth(Double.MAX_VALUE);
        return v;
    }

    private GridPane tabla(String[][] filas) {
        GridPane g = new GridPane();
        g.setHgap(14);
        g.setVgap(0);
        g.setMaxWidth(Double.MAX_VALUE);

        String[] cabecera = {"Operación", "Costo", "Por qué"};
        for (int c = 0; c < 3; c++) {
            Label l = new Label(cabecera[c]);
            l.getStyleClass().add("tabla-cabecera");
            l.setMaxWidth(Double.MAX_VALUE);
            l.setPadding(new Insets(5, 6, 5, 6));
            g.add(l, c, 0);
        }
        for (int f = 0; f < filas.length; f++) {
            for (int c = 0; c < 3; c++) {
                Label l = new Label(filas[f][c]);
                l.getStyleClass().add(c == 1 ? "tabla-costo" : c == 2 ? "tabla-nota" : "tabla-op");
                l.setWrapText(c == 2);
                l.setMaxWidth(Double.MAX_VALUE);
                l.setPadding(new Insets(6));
                if (f % 2 == 0) l.getStyleClass().add("tabla-alterna");
                g.add(l, c, f + 1);
            }
        }
        javafx.scene.layout.ColumnConstraints c0 = new javafx.scene.layout.ColumnConstraints();
        c0.setPercentWidth(34);
        javafx.scene.layout.ColumnConstraints c1 = new javafx.scene.layout.ColumnConstraints();
        c1.setPercentWidth(18);
        javafx.scene.layout.ColumnConstraints c2 = new javafx.scene.layout.ColumnConstraints();
        c2.setPercentWidth(48);
        g.getColumnConstraints().addAll(c0, c1, c2);
        return g;
    }

    // -------------------------------------------------------------- decisiones

    private Region decisiones() {
        VBox card = new VBox(10);
        card.getStyleClass().add("card");
        card.setPadding(new Insets(18));

        Label t = new Label("Por qué estas estructuras auxiliares");
        t.getStyleClass().add("h2");

        HBox columnas = new HBox(20);
        columnas.getChildren().addAll(
                lista("Trie: hijos en TreeMap",
                        "El autocompletado necesita los hijos en orden alfabético. Con ProbeHashMap habría que ordenarlos en cada nodo; con un arreglo de σ, casi todas las posiciones quedan en null.",
                        "El TreeMap del curso no se autobalancea, pero un nodo tiene a lo sumo σ hijos."),
                lista("Huffman: símbolos en ProbeHashMap",
                        "Solo se necesita buscar por símbolo, sin orden: dos mapas de clave única (frecuencia y código). α ≤ 0.5 ⇒ unos 2 sondeos esperados.",
                        "El O(1) de la tabla hash es esperado, no garantizado: el peor caso es O(d)."),
                lista("Cola de prioridad y desempate",
                        "SortedPriorityQueue (lista ordenada) hace la construcción O(d²); con un heap sería O(d log d). d ≤ σ, así que en la práctica domina O(L).",
                        "Los empates se resuelven por el menor símbolo del subárbol: el árbol es idéntico en cada ejecución."));
        for (javafx.scene.Node n : columnas.getChildren()) HBox.setHgrow(n, Priority.ALWAYS);

        card.getChildren().addAll(t, columnas);
        return card;
    }

    private VBox lista(String titulo, String texto, String nota) {
        Label t = new Label(titulo);
        t.getStyleClass().add("subtitulo-card");
        Label d = new Label(texto);
        d.getStyleClass().add("muted");
        d.setWrapText(true);
        d.setMaxWidth(400);
        Label n = new Label(nota);
        n.getStyleClass().add("mono-pequeno");
        n.setWrapText(true);
        n.setMaxWidth(400);
        VBox v = new VBox(5, t, d, n);
        v.setMaxWidth(Double.MAX_VALUE);
        return v;
    }

    private String toHex(javafx.scene.paint.Color c) {
        return String.format("#%02x%02x%02x",
                (int) Math.round(c.getRed() * 255),
                (int) Math.round(c.getGreen() * 255),
                (int) Math.round(c.getBlue() * 255));
    }
}
