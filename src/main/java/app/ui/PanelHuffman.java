package app.ui;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import app.Contexto;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import modelo.CodificadorHuffman;
import TDAs.Entry;
import TDAs.ProbeHashMap;

/** Pestaña "Huffman": compresión, árbol, tabla de códigos y verificación. */
public final class PanelHuffman extends VBox {

    private record FilaCodigo(char simbolo, int frecuencia, String codigo) { }

    private final Contexto ctx;
    private final TextArea entrada = new TextArea("abracadabra");
    private final VistaHuffman vista = new VistaHuffman();
    private final TableView<FilaCodigo> tabla = new TableView<>();
    private final ObservableList<FilaCodigo> filas = FXCollections.observableArrayList();
    private final TextArea bitsArea = new TextArea();
    private final TextArea decodificadoArea = new TextArea();
    private final Label bitsOriginales = new Label("—");
    private final Label bitsComprimidos = new Label("—");
    private final Label tasa = new Label("—");
    private final Label integridad = new Label("—");
    private final Label ahorro = new Label();
    private final Label simbolos = new Label();
    private final ProgressBar barra = new ProgressBar(0);

    private CodificadorHuffman codec;

    public PanelHuffman(Contexto ctx) {
        this.ctx = ctx;
        getStyleClass().add("panel");
        setPadding(new Insets(16));
        setSpacing(14);

        getChildren().addAll(cardEntrada(), cuerpo());
        VBox.setVgrow(getChildren().get(1), Priority.ALWAYS);

        comprimir();
    }

    // ------------------------------------------------------------------ entrada

    private Region cardEntrada() {
        Label titulo = new Label("Comprimir con Huffman");
        titulo.getStyleClass().add("h2");
        Label sub = new Label("Dos pasadas sobre el texto: contar frecuencias y codificar. "
                + "Los símbolos menos frecuentes reciben códigos más largos.");
        sub.getStyleClass().add("muted");
        sub.setWrapText(true);

        entrada.getStyleClass().add("area");
        entrada.setPrefRowCount(2);
        entrada.setWrapText(true);
        entrada.setPromptText("texto a comprimir…");
        HBox.setHgrow(entrada, Priority.ALWAYS);

        Button comprimir = new Button("Comprimir");
        comprimir.getStyleClass().add("btn-primario");
        comprimir.setOnAction(e -> comprimir());

        Button ejemplo = new Button("abracadabra");
        ejemplo.getStyleClass().add("btn-secundario");
        ejemplo.setOnAction(e -> { entrada.setText("abracadabra"); comprimir(); });

        Button diccionario = new Button("Usar diccionario");
        diccionario.getStyleClass().add("btn-secundario");
        diccionario.setOnAction(e -> {
            String texto = ctx.textoDiccionario();
            if (texto.isEmpty()) {
                new Alert(Alert.AlertType.INFORMATION, "El diccionario está vacío.", ButtonType.OK)
                        .showAndWait();
                return;
            }
            entrada.setText(texto);
            comprimir();
        });

        HBox botones = new HBox(8, comprimir, ejemplo, diccionario);
        botones.setAlignment(Pos.CENTER_LEFT);

        VBox izquierda = new VBox(8, titulo, sub, entrada, botones);
        HBox.setHgrow(izquierda, Priority.ALWAYS);

        HBox stats = new HBox(10,
                metrica("bits originales", bitsOriginales, "metric"),
                metrica("bits comprimidos", bitsComprimidos, "metric-ambar"),
                metrica("tasa", tasa, "metric"),
                metrica("integridad", integridad, "metric-verde"));
        stats.setAlignment(Pos.CENTER_LEFT);

        ahorro.getStyleClass().add("muted");
        barra.setMaxWidth(Double.MAX_VALUE);
        barra.getStyleClass().add("barra-ahorro");

        VBox barraCaja = new VBox(6, ahorro, barra);
        barraCaja.setMinWidth(200);
        HBox.setHgrow(barraCaja, Priority.ALWAYS);

        HBox pie = new HBox(24, stats, barraCaja);
        pie.setAlignment(Pos.CENTER_LEFT);

        VBox card = new VBox(12, izquierda, pie);
        card.getStyleClass().add("card");
        card.setPadding(new Insets(18));
        return card;
    }

    private VBox metrica(String etiqueta, Label valor, String clase) {
        valor.getStyleClass().add(clase);
        Label l = new Label(etiqueta);
        l.getStyleClass().add("muted");
        VBox v = new VBox(1, valor, l);
        v.setMinWidth(88);
        return v;
    }

    // ------------------------------------------------------------------- cuerpo

    private Region cuerpo() {
        HBox h = new HBox(14);

        VBox arbol = new VBox(8);
        arbol.getStyleClass().add("card");
        arbol.setPadding(new Insets(16));
        Label t = new Label("Árbol de Huffman");
        t.getStyleClass().add("h2");
        Label s = new Label("Los símbolos viven en las hojas; su código es el camino desde la raíz. "
                + "Selecciona una fila de la tabla para iluminarlo.");
        s.getStyleClass().add("muted");
        s.setWrapText(true);
        simbolos.getStyleClass().add("pill");
        HBox cab = new HBox(8, t, new Region(), simbolos);
        HBox.setHgrow(cab.getChildren().get(1), Priority.ALWAYS);
        cab.setAlignment(Pos.CENTER_LEFT);
        VBox.setVgrow(vista, Priority.ALWAYS);
        arbol.getChildren().addAll(cab, s, vista);
        HBox.setHgrow(arbol, Priority.ALWAYS);

        VBox lateral = new VBox(14);
        lateral.setPrefWidth(430);
        lateral.setMinWidth(360);
        VBox.setVgrow(lateral, Priority.ALWAYS);

        lateral.getChildren().addAll(cardCodigos(), cardBits());
        VBox.setVgrow(lateral.getChildren().get(0), Priority.ALWAYS);

        h.getChildren().addAll(arbol, lateral);
        return h;
    }

    private Region cardCodigos() {
        Label titulo = new Label("Tabla de códigos");
        titulo.getStyleClass().add("h2");
        Label sub = new Label("symbolo → código (ProbeHashMap)");
        sub.getStyleClass().add("muted");

        tabla.getStyleClass().add("tabla");
        tabla.setItems(filas);
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tabla.setPlaceholder(new Label("Sin datos."));

        TableColumn<FilaCodigo, String> colSimbolo = new TableColumn<>("Símbolo");
        colSimbolo.setPrefWidth(90);
        colSimbolo.setCellValueFactory(c -> new javafx.beans.property.ReadOnlyObjectWrapper<>(
                Tema.visible(c.getValue().simbolo())));
        colSimbolo.setCellFactory(c -> new javafx.scene.control.TableCell<>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : item);
                setStyle(empty ? "" : "-fx-font-family: Consolas; -fx-font-size: 15px; -fx-alignment: CENTER;");
            }
        });

        TableColumn<FilaCodigo, Integer> colFrecuencia = new TableColumn<>("Frec.");
        colFrecuencia.setPrefWidth(80);
        colFrecuencia.setCellValueFactory(c -> new javafx.beans.property.ReadOnlyObjectWrapper<>(
                c.getValue().frecuencia()));
        colFrecuencia.setStyle("-fx-alignment: CENTER-RIGHT;");

        TableColumn<FilaCodigo, String> colCodigo = new TableColumn<>("Código");
        colCodigo.setPrefWidth(190);
        colCodigo.setCellValueFactory(c -> new javafx.beans.property.ReadOnlyObjectWrapper<>(
                c.getValue().codigo()));
        colCodigo.setCellFactory(c -> new javafx.scene.control.TableCell<>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : item);
                setStyle(empty ? "" : "-fx-font-family: Consolas; -fx-text-fill: #fbbf24;");
            }
        });

        tabla.getColumns().addAll(colSimbolo, colFrecuencia, colCodigo);
        VBox.setVgrow(tabla, Priority.ALWAYS);

        tabla.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> {
            if (b == null) vista.limpiarResaltado();
            else vista.resaltar(b.simbolo());
        });

        Label pie = new Label("Cada fila es una hoja del árbol: el código es único y ningún código es prefijo de otro.");
        pie.getStyleClass().add("muted");
        pie.setWrapText(true);

        VBox card = new VBox(6, titulo, sub, tabla, pie);
        card.getStyleClass().add("card");
        card.setPadding(new Insets(16));
        VBox.setVgrow(tabla, Priority.ALWAYS);
        return card;
    }

    private Region cardBits() {
        Label titulo = new Label("Flujo de bits");
        titulo.getStyleClass().add("h2");

        bitsArea.getStyleClass().add("area-mono");
        bitsArea.setEditable(false);
        bitsArea.setWrapText(true);
        bitsArea.setPrefRowCount(3);
        bitsArea.setPromptText("—");

        Label decoTitulo = new Label("Decodificado");
        decoTitulo.getStyleClass().add("etiqueta-campo");

        decodificadoArea.getStyleClass().add("area-mono");
        decodificadoArea.setEditable(false);
        decodificadoArea.setWrapText(true);
        decodificadoArea.setPrefRowCount(2);
        decodificadoArea.setPromptText("—");

        VBox card = new VBox(6, titulo, bitsArea, decoTitulo, decodificadoArea);
        card.getStyleClass().add("card");
        card.setPadding(new Insets(16));
        return card;
    }

    // ------------------------------------------------------------------ logica

    private void comprimir() {
        String texto = entrada.getText();
        if (texto == null || texto.isEmpty()) {
            new Alert(Alert.AlertType.INFORMATION, "Escribe algún texto para comprimir.", ButtonType.OK)
                    .showAndWait();
            return;
        }
        try {
            codec = new CodificadorHuffman(texto);
            String bits = codec.codificar(texto);
            String vuelta = codec.decodificar(bits);
            boolean ok = vuelta.equals(texto);

            bitsOriginales.setText(Tema.mil(texto.length() * 8));
            bitsComprimidos.setText(Tema.mil(bits.length()));
            double t = (double) bits.length() / (texto.length() * 8.0);
            tasa.setText(String.format("%.1f %%", t * 100));
            integridad.setText(ok ? "✓ exacta" : "✗ error");
            integridad.setStyle(ok
                    ? "-fx-text-fill: #34d399;"
                    : "-fx-text-fill: #fb7185;");
            ahorro.setText("Ahorro " + String.format("%.1f %%", (1 - t) * 100)
                    + "  ·  " + texto.length() + " caracteres  ·  " + Tema.mil(bits.length()) + " bits");
            barra.setProgress(Math.max(0, 1 - t));

            bitsArea.setText(recortar(bits, 1800));
            decodificadoArea.setText(recortar(vuelta, 400));

            filas.setAll(tablaDeCodigos(texto));
            simbolos.setText(filas.size() + " símbolos");
            vista.mostrar(codec);
        } catch (IllegalArgumentException ex) {
            new Alert(Alert.AlertType.ERROR, ex.getMessage(), ButtonType.OK).showAndWait();
        }
    }

    private List<FilaCodigo> tablaDeCodigos(String texto) {
        ProbeHashMap<Character, Integer> frecuencia = new ProbeHashMap<>();
        for (char c : texto.toCharArray()) {
            Integer previo = frecuencia.get(c);
            frecuencia.put(c, previo == null ? 1 : previo + 1);
        }
        List<FilaCodigo> lista = new ArrayList<>();
        for (Entry<Character, Integer> e : frecuencia.entrySet()) {
            String codigo = codec.getCodigo(e.getKey());
            lista.add(new FilaCodigo(e.getKey(), e.getValue(), codigo == null ? "—" : codigo));
        }
        lista.sort(Comparator.comparingInt(FilaCodigo::frecuencia).reversed()
                .thenComparingInt(f -> f.simbolo()));
        return lista;
    }

    private String recortar(String s, int max) {
        if (s == null) return "";
        if (s.length() <= max) return s;
        return s.substring(0, max) + "…  (+" + Tema.mil(s.length() - max) + " caracteres)";
    }
}
