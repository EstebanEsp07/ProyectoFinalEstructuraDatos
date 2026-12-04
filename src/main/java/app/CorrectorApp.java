package app;

import java.util.Objects;

import app.ui.PanelBigO;
import app.ui.PanelCorrector;
import app.ui.PanelDiccionario;
import app.ui.PanelHuffman;
import app.ui.PanelSugerencias;
import app.ui.Tema;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Screen;
import javafx.stage.Stage;

/** Ventana principal de la demo interactiva de Trie + Huffman. */
public final class CorrectorApp extends Application {

    private Contexto ctx;

    private TabPane pestanas;
    private Tab tabDiccionario;
    private Tab tabVerificar;
    private Tab tabSugerencias;
    private PanelDiccionario panelDiccionario;
    private PanelCorrector panelCorrector;
    private PanelSugerencias panelSugerencias;
    private PanelHuffman panelHuffman;

    private final Label chipPalabras = new Label("—");
    private final Label chipCaracteres = new Label("—");
    private final Label chipNodos = new Label("—");
    private final Label chipAltura = new Label("—");
    private final Label chipTasa = new Label("—");

    @Override
    public void start(Stage stage) {
        ctx = new Contexto(this::verEnTrie);

        panelDiccionario = new PanelDiccionario(ctx);
        panelCorrector = new PanelCorrector(ctx, this::irASugerencias);
        panelSugerencias = new PanelSugerencias(ctx, this::irAVerificar);
        panelHuffman = new PanelHuffman(ctx);

        BorderPane raiz = new BorderPane();
        raiz.getStyleClass().add("raiz");
        raiz.setTop(cabecera());
        raiz.setCenter(pestanas());
        raiz.setBottom(barraInferior());

        Rectangle2D pantalla = Screen.getPrimary().getVisualBounds();
        double ancho = Math.min(1480, Math.max(1000, pantalla.getWidth() * 0.94));
        double alto = Math.min(940, Math.max(600, pantalla.getHeight() * 0.92));

        Scene escena = new Scene(raiz, ancho, alto);
        escena.getStylesheets().add(Objects.requireNonNull(
                getClass().getResource("/app.css")).toExternalForm());
        atajos(escena);

        ctx.escuchar(this::actualizarCabecera);
        actualizarCabecera();

        stage.setTitle("Trie + Huffman · Corrector automático");
        stage.setScene(escena);
        stage.setMinWidth(1000);
        stage.setMinHeight(620);
        stage.centerOnScreen();
        stage.show();
    }

    // ------------------------------------------------------------------ cabecera

    private Region cabecera() {
        HBox h = new HBox(18);
        h.getStyleClass().add("cabecera");
        h.setAlignment(Pos.CENTER_LEFT);
        h.setPadding(new Insets(12, 22, 12, 22));

        Label trie = new Label("Trie");
        trie.getStyleClass().add("titulo-trie");
        Label mas = new Label("+");
        mas.getStyleClass().add("titulo-mas");
        Label huffman = new Label("Huffman");
        huffman.getStyleClass().add("titulo-huffman");
        HBox titulo = new HBox(8, trie, mas, huffman);
        titulo.setAlignment(Pos.CENTER_LEFT);

        Label sub = new Label("Corrector automático  ·  Estructura de Datos  ·  USFQ 202610");
        sub.getStyleClass().add("subtitulo");

        VBox izquierda = new VBox(2, titulo, sub);

        HBox chips = new HBox(10,
                chip(chipPalabras, "palabras", "chip-valor"),
                chip(chipCaracteres, "caracteres N", "chip-valor"),
                chip(chipNodos, "nodos del trie", "chip-valor"),
                chip(chipAltura, "altura", "chip-valor"),
                chip(chipTasa, "tamaño comprimido", "chip-valor-ambar"));
        chips.setAlignment(Pos.CENTER_RIGHT);

        h.getChildren().addAll(izquierda, new Region(), chips);
        HBox.setHgrow(h.getChildren().get(1), Priority.ALWAYS);
        return h;
    }

    private Region chip(Label valor, String etiqueta, String clase) {
        valor.getStyleClass().add(clase);
        Label l = new Label(etiqueta);
        l.getStyleClass().add("chip-etiqueta");
        VBox v = new VBox(0, valor, l);
        v.getStyleClass().add("chip");
        v.setAlignment(Pos.CENTER_LEFT);
        v.setMinWidth(112);
        return v;
    }

    private void actualizarCabecera() {
        Contexto.Estadisticas e = ctx.estadisticas();
        chipPalabras.setText(Tema.mil(e.palabras()));
        chipCaracteres.setText(Tema.mil(e.caracteres()));
        chipNodos.setText(Tema.mil(e.nodos()));
        chipAltura.setText(String.valueOf(e.altura()));
        chipTasa.setText(ctx.getBitsOriginales() == 0 ? "—"
                : String.format("%.1f %%", ctx.getTasa() * 100));
    }

    // -------------------------------------------------------------------- tabs

    private Region pestanas() {
        pestanas = new TabPane();
        pestanas.getStyleClass().add("pestanas");
        pestanas.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        tabDiccionario = new Tab("Diccionario", panelDiccionario);
        tabVerificar = new Tab("Verificar", panelCorrector);
        tabSugerencias = new Tab("Sugerencias", panelSugerencias);
        Tab huffman = new Tab("Huffman", panelHuffman);
        Tab bigO = new Tab("Big-O", new PanelBigO());

        pestanas.getTabs().addAll(tabDiccionario, tabVerificar, tabSugerencias, huffman, bigO);
        return pestanas;
    }

    private Region barraInferior() {
        Label izq = new Label("Ctrl+1 … Ctrl+5 cambia de pestaña  ·  pasa el mouse sobre un nodo para ver su prefijo  ·  "
                + "clic en un nodo del trie para resaltar ese prefijo");
        izq.getStyleClass().add("muted");
        Label der = new Label("Trie O(m) para buscar  ·  Huffman O(L + d²) para comprimir");
        der.getStyleClass().add("muted");
        HBox h = new HBox(10, izq, new Region(), der);
        HBox.setHgrow(h.getChildren().get(1), Priority.ALWAYS);
        h.setAlignment(Pos.CENTER_LEFT);
        h.getStyleClass().add("barra-inferior");
        return h;
    }

    private void atajos(Scene escena) {
        for (int i = 0; i < 5; i++) {
            final int indice = i;
            escena.getAccelerators().put(
                    new KeyCodeCombination(KeyCode.valueOf("DIGIT" + (i + 1)), KeyCombination.CONTROL_DOWN),
                    () -> pestanas.getSelectionModel().select(indice));
        }
    }

    // ----------------------------------------------------------------- acciones

    private void verEnTrie(String prefijo) {
        pestanas.getSelectionModel().select(tabDiccionario);
        panelDiccionario.resaltar(prefijo);
    }

    private void irASugerencias(String palabra) {
        pestanas.getSelectionModel().select(tabSugerencias);
        panelSugerencias.enfocar(palabra);
    }

    private void irAVerificar(String palabra) {
        pestanas.getSelectionModel().select(tabVerificar);
        panelCorrector.enfocar(palabra);
    }

    public static void main(String[] args) {
        launch(args);
    }
}
