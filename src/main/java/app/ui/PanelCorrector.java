package app.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import app.Contexto;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;

/** Pestaña "Verificar": comprobación en vivo y autocompletado por prefijo. */
public final class PanelCorrector extends VBox {

    private final Contexto ctx;
    private final Consumer<String> irASugerencias;

    private final TextField campo = new TextField("comp");
    private final Circle icono = new Circle(17);
    private final Label simbolo = new Label("?");
    private final Label estado = new Label("Escribe una palabra para verificarla");
    private final Label detalle = new Label();
    private final Label contador = new Label();
    private final FlowPane completaciones = new FlowPane(8, 8);
    private final Label infoCompletar = new Label();
    private final Button sugerir = new Button("Buscar sugerencias");

    public PanelCorrector(Contexto ctx, Consumer<String> irASugerencias) {
        this.ctx = ctx;
        this.irASugerencias = irASugerencias;
        getStyleClass().add("panel");
        setPadding(new Insets(16));
        setSpacing(14);

        getChildren().addAll(cardEntrada(), cardCompletar());
        VBox.setVgrow(getChildren().get(1), Priority.ALWAYS);

        campo.textProperty().addListener((o, a, b) -> actualizar());
        ctx.escuchar(this::actualizar);
        actualizar();
    }

    private Region cardEntrada() {
        Label titulo = new Label("Verificar una palabra");
        titulo.getStyleClass().add("h2");
        Label sub = new Label("contiene(palabra) recorre a lo sumo m nodos: cuesta O(m), no depende de n.");
        sub.getStyleClass().add("muted");

        campo.setPromptText("escribe una palabra…");
        campo.getStyleClass().add("campo-grande");
        HBox.setHgrow(campo, Priority.ALWAYS);
        campo.setOnAction(e -> {
            if (!campo.getText().isBlank() && !ctx.getCorrector().esCorrecta(campo.getText().trim()))
                irASugerencias.accept(campo.getText().trim());
        });

        Button ver = new Button("Ver en el trie");
        ver.getStyleClass().add("btn-secundario");
        ver.setOnAction(e -> {
            if (!campo.getText().isBlank()) ctx.verEnTrie(campo.getText().trim());
        });

        HBox fila = new HBox(10, campo, ver);
        fila.setAlignment(Pos.CENTER_LEFT);

        StackPane circulo = new StackPane(icono, simbolo);
        circulo.setMinSize(42, 42);
        circulo.setMaxSize(42, 42);
        simbolo.setStyle("-fx-font-size: 19px; -fx-font-weight: bold;");

        estado.getStyleClass().add("estado-titulo");
        detalle.getStyleClass().add("muted");

        VBox textos = new VBox(2, estado, detalle);
        HBox.setHgrow(textos, Priority.ALWAYS);

        sugerir.getStyleClass().add("btn-secundario");
        sugerir.setOnAction(e -> irASugerencias.accept(campo.getText().trim()));
        sugerir.setVisible(false);
        sugerir.setManaged(false);

        HBox resultado = new HBox(12, circulo, textos, sugerir);
        resultado.setAlignment(Pos.CENTER_LEFT);
        resultado.getStyleClass().add("resultado");
        resultado.setPadding(new Insets(14, 16, 14, 16));

        VBox card = new VBox(8, titulo, sub, fila, resultado);
        card.getStyleClass().add("card");
        card.setPadding(new Insets(18));
        return card;
    }

    private Region cardCompletar() {
        Label titulo = new Label("Autocompletado");
        titulo.getStyleClass().add("h2");
        contador.getStyleClass().add("pill");
        HBox cabecera = new HBox(8, titulo, new Region(), contador);
        HBox.setHgrow(cabecera.getChildren().get(1), Priority.ALWAYS);
        cabecera.setAlignment(Pos.CENTER_LEFT);

        Label sub = new Label("Recorrido en preorden con los hijos ordenados: las completaciones salen ya en orden alfabético.");
        sub.getStyleClass().add("muted");

        completaciones.setPrefWrapLength(600);
        completaciones.setAlignment(Pos.TOP_LEFT);

        infoCompletar.getStyleClass().add("info-linea");

        VBox card = new VBox(10, cabecera, sub, completaciones, infoCompletar);
        card.getStyleClass().add("card");
        card.setPadding(new Insets(18));
        VBox.setVgrow(card, Priority.ALWAYS);
        card.setFillWidth(true);
        return card;
    }

    private void actualizar() {
        String texto = campo.getText() == null ? "" : campo.getText().trim().toLowerCase();
        completaciones.getChildren().clear();

        if (texto.isEmpty()) {
            icono.setFill(javafx.scene.paint.Color.web("#22314a"));
            icono.setStroke(javafx.scene.paint.Color.web("#2f425f"));
            simbolo.setText("?");
            simbolo.setStyle("-fx-text-fill: #8da2bf; -fx-font-size: 19px; -fx-font-weight: bold;");
            estado.setText("Escribe una palabra para verificarla");
            detalle.setText("Prueba con «caso», «cazo» o «comp».");
            sugerir.setVisible(false);
            sugerir.setManaged(false);
            contador.setText("0");
            infoCompletar.setText("");
            return;
        }

        boolean existe = ctx.getCorrector().esCorrecta(texto);
        Integer frecuencia = ctx.frecuenciaDe(texto);

        if (existe) {
            icono.setFill(javafx.scene.paint.Color.web("#0f3b2e"));
            icono.setStroke(Tema.VERDE);
            simbolo.setText("✓");
            simbolo.setStyle("-fx-text-fill: #34d399; -fx-font-size: 19px; -fx-font-weight: bold;");
            estado.setText("«" + texto + "» está en el diccionario");
            detalle.setText("Longitud " + texto.length() + " · " + texto.length()
                    + " nodos recorridos · frecuencia " + (frecuencia == null ? "—" : frecuencia));
            sugerir.setVisible(false);
            sugerir.setManaged(false);
        } else {
            icono.setFill(javafx.scene.paint.Color.web("#3b1420"));
            icono.setStroke(Tema.ROJO);
            simbolo.setText("✗");
            simbolo.setStyle("-fx-text-fill: #fb7185; -fx-font-size: 19px; -fx-font-weight: bold;");
            estado.setText("«" + texto + "» no está en el diccionario");
            detalle.setText("Puedes buscar palabras parecidas con distancia de edición.");
            sugerir.setVisible(true);
            sugerir.setManaged(true);
        }

        List<String> lista = new ArrayList<>();
        for (String s : ctx.getCorrector().autocompletar(texto, 12)) lista.add(s);

        for (String palabra : lista) {
            Button chip = new Button(palabra);
            chip.getStyleClass().add("chip-palabra");
            Integer f = ctx.frecuenciaDe(palabra);
            chip.setTooltip(new Tooltip("frecuencia " + (f == null ? "—" : f) + " · clic para usar"));
            chip.setOnAction(e -> {
                campo.setText(palabra);
                campo.positionCaret(palabra.length());
            });
            completaciones.getChildren().add(chip);
        }

        if (lista.isEmpty()) {
            Label vacio = new Label("Sin completaciones para «" + texto + "».");
            vacio.getStyleClass().add("muted");
            completaciones.getChildren().add(vacio);
        }

        contador.setText(String.valueOf(lista.size()));
        if (lista.isEmpty()) {
            infoCompletar.setText("O(p) para bajar al prefijo · subárbol sin palabras");
        } else {
            infoCompletar.setText("O(p + S) con p = " + texto.length()
                    + " y S = " + ctx.palabrasConPrefijo(texto) + " palabras bajo el prefijo");
        }
    }

    /** Permite que otra pestaña precargue una palabra. */
    public void enfocar(String palabra) {
        campo.setText(palabra);
        campo.requestFocus();
        campo.positionCaret(palabra.length());
    }
}
