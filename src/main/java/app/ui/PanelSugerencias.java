package app.ui;

import java.util.function.Consumer;

import app.Contexto;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import modelo.Sugerencia;

/** Pestaña "Sugerencias": corrección por distancia de edición con poda del Trie. */
public final class PanelSugerencias extends VBox {

    private final Contexto ctx;
    private final Consumer<String> irAVerificar;

    private final TextField campo = new TextField("cazo");
    private final Spinner<Integer> distancia = new Spinner<>(0, 4, 1);
    private final Spinner<Integer> maximo = new Spinner<>(1, 30, 5);
    private final TableView<Sugerencia> tabla = new TableView<>();
    private final ObservableList<Sugerencia> filas = FXCollections.observableArrayList();
    private final Label resumen = new Label();
    private int maxFrecuencia = 1;

    public PanelSugerencias(Contexto ctx, Consumer<String> irAVerificar) {
        this.ctx = ctx;
        this.irAVerificar = irAVerificar;
        getStyleClass().add("panel");
        setPadding(new Insets(16));
        setSpacing(14);

        getChildren().addAll(cardControles(), cardResultados());
        VBox.setVgrow(getChildren().get(1), Priority.ALWAYS);

        ctx.escuchar(this::actualizar);
        actualizar();
    }

    private Region cardControles() {
        Label titulo = new Label("Sugerencias por distancia de edición");
        titulo.getStyleClass().add("h2");
        Label sub = new Label("El Trie comparte los prefijos y poda las ramas cuya fila de programación "
                + "dinámica ya supera la distancia máxima.");
        sub.getStyleClass().add("muted");
        sub.setWrapText(true);

        campo.setPromptText("palabra mal escrita…");
        campo.getStyleClass().add("campo-grande");
        campo.setPrefWidth(320);
        campo.setMaxWidth(520);
        HBox.setHgrow(campo, Priority.ALWAYS);
        campo.setOnAction(e -> sugerir());

        distancia.setEditable(true);
        distancia.getStyleClass().add("spinner");
        distancia.setPrefWidth(96);

        maximo.setEditable(true);
        maximo.getStyleClass().add("spinner");
        maximo.setPrefWidth(96);

        Button boton = new Button("Sugerir");
        boton.getStyleClass().add("btn-primario");
        boton.setOnAction(e -> sugerir());

        HBox fila = new HBox(10,
                campo,
                etiquetado("distancia máx.", distancia),
                etiquetado("resultados", maximo),
                boton);
        fila.setAlignment(Pos.BOTTOM_LEFT);

        HBox ejemplos = new HBox(8);
        ejemplos.setAlignment(Pos.CENTER_LEFT);
        Label pista = new Label("Prueba:");
        pista.getStyleClass().add("muted");
        ejemplos.getChildren().add(pista);
        for (String ejemplo : new String[]{"cazo", "comptadora", "casaa", "comid"}) {
            Button b = new Button(ejemplo);
            b.getStyleClass().add("chip-palabra");
            b.setOnAction(e -> { campo.setText(ejemplo); sugerir(); });
            ejemplos.getChildren().add(b);
        }

        VBox card = new VBox(10, titulo, sub, fila, ejemplos);
        card.getStyleClass().add("card");
        card.setPadding(new Insets(18));
        return card;
    }

    private VBox etiquetado(String texto, Spinner<Integer> spinner) {
        Label l = new Label(texto);
        l.getStyleClass().add("etiqueta-campo");
        return new VBox(4, l, spinner);
    }

    private Region cardResultados() {
        Label titulo = new Label("Candidatas");
        titulo.getStyleClass().add("h2");
        resumen.getStyleClass().add("pill");
        HBox cabecera = new HBox(8, titulo, new Region(), resumen);
        HBox.setHgrow(cabecera.getChildren().get(1), Priority.ALWAYS);
        cabecera.setAlignment(Pos.CENTER_LEFT);

        tabla.getStyleClass().add("tabla");
        tabla.setItems(filas);
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tabla.setPlaceholder(new Label("Sin coincidencias: prueba con otra palabra o sube la distancia."));
        tabla.setRowFactory(tv -> {
            javafx.scene.control.TableRow<Sugerencia> fila = new javafx.scene.control.TableRow<>();
            fila.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && fila.getItem() != null)
                    irAVerificar.accept(fila.getItem().texto());
            });
            return fila;
        });

        TableColumn<Sugerencia, Integer> colN = new TableColumn<>("#");
        colN.setPrefWidth(48);
        colN.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(0));
        colN.setCellFactory(c -> new TableCell<>() {
            @Override protected void updateItem(Integer item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : String.valueOf(getIndex() + 1));
                setAlignment(Pos.CENTER);
            }
        });

        TableColumn<Sugerencia, String> colPalabra = new TableColumn<>("Palabra");
        colPalabra.setPrefWidth(230);
        colPalabra.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().texto()));
        colPalabra.setCellFactory(c -> new TableCell<>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item);
                setStyle(empty ? "" : "-fx-font-family: Consolas; -fx-font-size: 14px;");
            }
        });

        TableColumn<Sugerencia, Integer> colDistancia = new TableColumn<>("Distancia");
        colDistancia.setPrefWidth(120);
        colDistancia.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().distancia()));
        colDistancia.setCellFactory(c -> new TableCell<>() {
            @Override protected void updateItem(Integer item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setGraphic(null); setText(null); return; }
                Label l = new Label(String.valueOf(item));
                l.getStyleClass().add(item == 0 ? "badge-ok" : item == 1 ? "badge-1" : "badge-n");
                setGraphic(l);
                setText(null);
                setAlignment(Pos.CENTER);
            }
        });

        TableColumn<Sugerencia, Integer> colFrecuencia = new TableColumn<>("Frecuencia");
        colFrecuencia.setPrefWidth(250);
        colFrecuencia.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().frecuencia()));
        colFrecuencia.setCellFactory(c -> new TableCell<>() {
            private final ProgressBar barra = new ProgressBar(0);
            private final Label valor = new Label();
            private final HBox caja = new HBox(10, barra, valor);

            {
                barra.setPrefWidth(130);
                barra.getStyleClass().add("barra-frecuencia");
                caja.setAlignment(Pos.CENTER_LEFT);
                valor.setStyle("-fx-font-family: Consolas; -fx-text-fill: #8da2bf;");
            }

            @Override protected void updateItem(Integer item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setGraphic(null); return; }
                barra.setProgress(maxFrecuencia <= 0 ? 0 : item / (double) maxFrecuencia);
                valor.setText(String.valueOf(item));
                setGraphic(caja);
            }
        });

        tabla.getColumns().addAll(colN, colPalabra, colDistancia, colFrecuencia);
        VBox.setVgrow(tabla, Priority.ALWAYS);

        Label nota = new Label("Orden: menor distancia primero; a igual distancia, mayor frecuencia. "
                + "Doble clic en una fila para llevarla a «Verificar».");
        nota.getStyleClass().add("muted");

        VBox card = new VBox(10, cabecera, tabla, nota);
        card.getStyleClass().add("card");
        card.setPadding(new Insets(18));
        VBox.setVgrow(card, Priority.ALWAYS);
        VBox.setVgrow(tabla, Priority.ALWAYS);
        return card;
    }

    private void actualizar() {
        if (campo.getText().isBlank()) {
            filas.clear();
            resumen.setText("0 candidatas");
            return;
        }
        sugerir();
    }

    private void sugerir() {
        String palabra = campo.getText() == null ? "" : campo.getText().trim().toLowerCase();
        if (palabra.isEmpty()) return;
        filas.clear();
        int maxF = 1;
        for (Sugerencia s : ctx.getCorrector().corregir(palabra, valor(distancia), valor(maximo))) {
            filas.add(s);
            maxF = Math.max(maxF, s.frecuencia());
        }
        maxFrecuencia = maxF;
        tabla.refresh();
        resumen.setText(filas.size() + (filas.size() == 1 ? " candidata" : " candidatas"));
    }

    /** Lee el valor del spinner aunque el usuario lo haya escrito sin confirmar. */
    private int valor(Spinner<Integer> spinner) {
        try {
            SpinnerValueFactory.IntegerSpinnerValueFactory f =
                    (SpinnerValueFactory.IntegerSpinnerValueFactory) spinner.getValueFactory();
            int v = Integer.parseInt(spinner.getEditor().getText().trim());
            v = Math.max(f.getMin(), Math.min(f.getMax(), v));
            f.setValue(v);
            return v;
        } catch (NumberFormatException ex) {
            return spinner.getValue();
        }
    }

    /** Precarga una palabra desde otra pestaña. */
    public void enfocar(String palabra) {
        campo.setText(palabra);
        campo.requestFocus();
        campo.positionCaret(palabra.length());
        sugerir();
    }
}
