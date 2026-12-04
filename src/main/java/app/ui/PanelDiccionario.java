package app.ui;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import app.Contexto;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.stage.FileChooser;
import modelo.Palabra;
import TDAs.DoublyLinkedList;

/**
 * Pestaña "Diccionario": carga y edición de palabras + visualización animada
 * del Trie.
 */
public final class PanelDiccionario extends BorderPane {

    private static final int MAX_ARCHIVO = 20_000;

    private final Contexto ctx;
    private final VistaTrie vista = new VistaTrie();
    private final TextField campoPrefijo = new TextField();
    private final Label infoPrefijo = new Label();
    private final Label contador = new Label();
    private final TableView<Palabra> tabla = new TableView<>();
    private final TextField campoPalabra = new TextField();
    private final Spinner<Integer> campoFrecuencia = new Spinner<>(1, 1_000_000, 500);

    public PanelDiccionario(Contexto ctx) {
        this.ctx = ctx;
        getStyleClass().add("panel");
        setPadding(new Insets(16));
        setLeft(crearLateral());
        setCenter(crearCentro());
        ctx.escuchar(this::refrescar);
        refrescar();
    }

    // ------------------------------------------------------------------ lateral

    private Region crearLateral() {
        VBox lateral = new VBox(12);
        lateral.getStyleClass().add("card");
        lateral.setPadding(new Insets(16));
        lateral.setPrefWidth(346);
        lateral.setMinWidth(310);
        BorderPane.setMargin(lateral, new Insets(0, 14, 0, 0));

        Label titulo = new Label("Diccionario");
        titulo.getStyleClass().add("h2");
        contador.getStyleClass().add("pill");
        HBox cabecera = new HBox(8, titulo, new Region(), contador);
        HBox.setHgrow(cabecera.getChildren().get(1), Priority.ALWAYS);
        cabecera.setAlignment(Pos.CENTER_LEFT);

        campoPalabra.setPromptText("nueva palabra…");
        campoPalabra.getStyleClass().add("field");
        campoPalabra.setMinWidth(90);
        HBox.setHgrow(campoPalabra, Priority.ALWAYS);
        campoPalabra.setOnAction(e -> agregar());

        campoFrecuencia.setEditable(true);
        campoFrecuencia.getStyleClass().add("spinner");
        campoFrecuencia.setPrefWidth(92);
        campoFrecuencia.setMinWidth(86);

        Button agregar = new Button("Agregar");
        agregar.getStyleClass().add("btn-primario");
        agregar.setMinWidth(Region.USE_PREF_SIZE);
        agregar.setOnAction(e -> agregar());

        HBox filaAlta = new HBox(8, campoPalabra, campoFrecuencia, agregar);
        filaAlta.setAlignment(Pos.CENTER_LEFT);

        Button demo = new Button("Demo");
        demo.getStyleClass().add("btn-secundario");
        demo.setOnAction(e -> ctx.cargarDemo());

        Button archivo = new Button("Cargar archivo…");
        archivo.getStyleClass().add("btn-secundario");
        archivo.setOnAction(e -> cargarArchivo());

        Button vaciar = new Button("Vaciar");
        vaciar.getStyleClass().add("btn-peligro");
        vaciar.setOnAction(e -> {
            Alert a = new Alert(Alert.AlertType.CONFIRMATION,
                    "¿Vaciar el diccionario y el trie?", ButtonType.OK, ButtonType.CANCEL);
            a.setHeaderText(null);
            a.setTitle("Vaciar");
            if (a.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) ctx.vaciar();
        });

        HBox filaAcciones = new HBox(8, demo, archivo, vaciar);

        tabla.getStyleClass().add("tabla");
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tabla.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);
        tabla.setPlaceholder(new Label("Sin palabras. Usa Demo o agrega una."));
        tabla.setItems(ctx.getPalabras());

        TableColumn<Palabra, String> colPalabra = new TableColumn<>("Palabra");
        colPalabra.setCellValueFactory(new PropertyValueFactory<>("texto"));
        colPalabra.setPrefWidth(200);

        TableColumn<Palabra, Integer> colFrecuencia = new TableColumn<>("Frecuencia");
        colFrecuencia.setCellValueFactory(new PropertyValueFactory<>("frecuencia"));
        colFrecuencia.setPrefWidth(110);
        colFrecuencia.setStyle("-fx-alignment: CENTER-RIGHT;");

        tabla.getColumns().addAll(colPalabra, colFrecuencia);
        VBox.setVgrow(tabla, Priority.ALWAYS);

        tabla.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> {
            if (b != null) campoPrefijo.setText(b.getTexto());
        });

        Button quitar = new Button("Quitar seleccionada");
        quitar.getStyleClass().add("btn-secundario");
        quitar.disableProperty().bind(tabla.getSelectionModel().selectedItemProperty().isNull());
        quitar.setOnAction(e -> {
            Palabra p = tabla.getSelectionModel().getSelectedItem();
            if (p != null) ctx.eliminar(p);
        });

        Label pista = new Label("Las frecuencias simulan el uso en el idioma.");
        pista.getStyleClass().add("muted");
        pista.setWrapText(true);

        lateral.getChildren().addAll(cabecera, filaAlta, filaAcciones, tabla, quitar, pista);
        return lateral;
    }

    // ------------------------------------------------------------------- centro

    private Region crearCentro() {
        VBox centro = new VBox(10);
        centro.getStyleClass().add("card");
        centro.setPadding(new Insets(16));

        Label titulo = new Label("Árbol de prefijos (Trie)");
        titulo.getStyleClass().add("h2");
        Label sub = new Label("Cada arista es un carácter; los nodos marcados cierran una palabra.");
        sub.getStyleClass().add("muted");

        campoPrefijo.setPromptText("resaltar un prefijo…");
        campoPrefijo.getStyleClass().add("field");
        campoPrefijo.setPrefWidth(250);
        campoPrefijo.textProperty().addListener((o, a, b) -> actualizarVista());

        Button limpiar = new Button("Limpiar");
        limpiar.getStyleClass().add("btn-secundario");
        limpiar.setOnAction(e -> campoPrefijo.clear());

        HBox fila = new HBox(10, new VBox(2, titulo, sub), new Region(), campoPrefijo, limpiar);
        HBox.setHgrow(fila.getChildren().get(1), Priority.ALWAYS);
        fila.setAlignment(Pos.CENTER_LEFT);

        vista.setAlSeleccionar(p -> campoPrefijo.setText(p));
        VBox.setVgrow(vista, Priority.ALWAYS);

        infoPrefijo.getStyleClass().add("info-linea");
        HBox pie = new HBox(10, infoPrefijo, new Region(), leyenda());
        HBox.setHgrow(pie.getChildren().get(1), Priority.ALWAYS);
        pie.setAlignment(Pos.CENTER_LEFT);

        centro.getChildren().addAll(fila, vista, pie);
        return centro;
    }

    private HBox leyenda() {
        HBox h = new HBox(14);
        h.setAlignment(Pos.CENTER_RIGHT);
        h.getChildren().addAll(
                leyendaItem(new Circle(5), "fin de palabra", "leyenda-fin"),
                leyendaItem(new Circle(5), "nodo interno", "leyenda-interno"),
                leyendaItem(new Circle(5), "autocompletado", "leyenda-ambar"));
        return h;
    }

    private HBox leyendaItem(Circle c, String texto, String clase) {
        c.getStyleClass().add(clase);
        Label l = new Label(texto);
        l.getStyleClass().add("muted");
        HBox h = new HBox(5, c, l);
        h.setAlignment(Pos.CENTER_LEFT);
        return h;
    }

    // ------------------------------------------------------------------ acciones

    private void agregar() {
        String texto = campoPalabra.getText().trim();
        if (texto.isEmpty()) {
            campoPalabra.requestFocus();
            return;
        }
        if (!texto.matches("[\\p{L}\\p{M}]+")) {
            Alert a = new Alert(Alert.AlertType.WARNING,
                    "Usa solo letras (sin espacios ni signos).", ButtonType.OK);
            a.setHeaderText(null);
            a.showAndWait();
            return;
        }
        try {
            ctx.agregar(new Palabra(texto, frecuenciaElegida()));
            campoPalabra.clear();
            campoPalabra.requestFocus();
        } catch (IllegalArgumentException ex) {
            Alert a = new Alert(Alert.AlertType.ERROR, ex.getMessage(), ButtonType.OK);
            a.setHeaderText(null);
            a.showAndWait();
        }
    }

    /** Lee la frecuencia del spinner aunque se haya escrito sin confirmar con Enter. */
    private int frecuenciaElegida() {
        try {
            int v = Integer.parseInt(campoFrecuencia.getEditor().getText().trim());
            v = Math.max(1, Math.min(1_000_000, v));
            campoFrecuencia.getValueFactory().setValue(v);
            return v;
        } catch (NumberFormatException ex) {
            return campoFrecuencia.getValue();
        }
    }

    private void cargarArchivo() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Cargar diccionario");
        fc.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Texto", "*.txt", "*.dic", "*.csv", "*.md"),
                new FileChooser.ExtensionFilter("Todos", "*.*"));
        File f = fc.showOpenDialog(getScene() == null ? null : getScene().getWindow());
        if (f == null) return;
        try {
            String contenido = Files.readString(f.toPath(), StandardCharsets.UTF_8);
            Map<String, Integer> cuenta = new LinkedHashMap<>();
            for (String t : contenido.toLowerCase().split("[^\\p{L}\\p{M}]+")) {
                if (t.isEmpty()) continue;
                if (t.length() > 40) continue;
                cuenta.merge(t, 1, Integer::sum);
                if (cuenta.size() >= MAX_ARCHIVO) break;
            }
            List<Palabra> palabras = new ArrayList<>();
            for (Map.Entry<String, Integer> e : cuenta.entrySet()) {
                palabras.add(new Palabra(e.getKey(), e.getValue()));
            }
            if (palabras.isEmpty()) {
                new Alert(Alert.AlertType.INFORMATION, "El archivo no contiene palabras.",
                        ButtonType.OK).showAndWait();
                return;
            }
            ctx.cargar(palabras);
            Alert a = new Alert(Alert.AlertType.INFORMATION,
                    "Se cargaron " + Tema.mil(palabras.size()) + " palabras desde " + f.getName() + ".",
                    ButtonType.OK);
            a.setHeaderText(null);
            a.showAndWait();
        } catch (Exception ex) {
            Alert a = new Alert(Alert.AlertType.ERROR,
                    "No se pudo leer el archivo: " + ex.getMessage(), ButtonType.OK);
            a.setHeaderText(null);
            a.showAndWait();
        }
    }

    private void refrescar() {
        Contexto.Estadisticas est = ctx.estadisticas();
        contador.setText(Tema.mil(est.palabras()) + " palabras");
        actualizarVista();
    }

    private void actualizarVista() {
        String prefijo = campoPrefijo.getText().trim().toLowerCase();
        List<String> lista = new ArrayList<>();
        if (!prefijo.isEmpty()) {
            DoublyLinkedList<String> completas = ctx.getCorrector().autocompletar(prefijo, 40);
            for (String s : completas) lista.add(s);
        }
        vista.mostrar(ctx.getCorrector().getDiccionario(), prefijo, lista);

        Contexto.Estadisticas est = ctx.estadisticas();
        if (prefijo.isEmpty()) {
            infoPrefijo.setText("n = " + Tema.mil(est.palabras())
                    + " palabras   ·   N = " + Tema.mil(est.caracteres()) + " caracteres"
                    + "   ·   nodos = " + Tema.mil(est.nodos())
                    + "   ·   altura = " + est.altura());
        } else {
            infoPrefijo.setText("prefijo «" + prefijo + "»   ·   " + ctx.palabrasConPrefijo(prefijo)
                    + " palabra(s) en el subárbol   ·   ruta resaltada");
        }
    }

    /** Usado por la cabecera ("ver en el trie"). */
    public void resaltar(String prefijo) {
        campoPrefijo.setText(prefijo);
        campoPrefijo.requestFocus();
        actualizarVista();
    }
}
