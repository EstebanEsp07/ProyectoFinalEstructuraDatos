package app.ui;

import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

import javafx.animation.AnimationTimer;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Label;
import javafx.scene.layout.Pane;
import javafx.scene.text.TextAlignment;
import modelo.Trie;
import TDAs.Entry;

/**
 * Dibujo interactivo del Trie sobre un Canvas.
 *
 * - La ruta del prefijo buscado se ilumina de forma animada.
 * - Las palabras autocompletadas se marcan con un anillo ámbar.
 * - Al pasar el mouse por un nodo se muestra su prefijo y su frecuencia.
 * - Un clic selecciona ese prefijo (lo devuelve al panel para seguir buscando).
 */
public final class VistaTrie extends Pane {

    private static final int LIMITE_NODOS = 320;
    private static final double GAP_X = 56;
    private static final double GAP_Y = 54;

    private record Hit(Trie.Nodo nodo, double x, double y, double r) { }

    private final Canvas canvas = new Canvas();
    private final Label tooltip = new Label();
    private final Label aviso = new Label();

    private final Set<Trie.Nodo> incluidos = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Map<Trie.Nodo, double[]> pos = new IdentityHashMap<>();
    private final Map<Trie.Nodo, Character> etiqueta = new IdentityHashMap<>();
    private final Map<Trie.Nodo, String> prefijoDe = new IdentityHashMap<>();
    private final List<Hit> hits = new ArrayList<>();

    private Trie.Nodo raiz;
    private boolean truncado;
    private int totalNodos;
    private double cursorX;
    private double maxX;
    private double maxProf;
    private double escala = 1;
    private double offX;
    private double offY;

    private List<Trie.Nodo> camino = List.of();
    private List<String> completacionesPalabra = List.of();
    private Trie.Nodo hover;
    private double progreso = 1;
    private AnimationTimer animacion;
    private Consumer<String> alSeleccionar = p -> { };

    public VistaTrie() {
        getStyleClass().add("vista-trie");
        canvas.setManaged(false);
        tooltip.setManaged(false);
        tooltip.setVisible(false);
        tooltip.getStyleClass().add("tooltip-nodo");
        aviso.setManaged(false);
        aviso.getStyleClass().add("aviso-canvas");

        getChildren().addAll(canvas, aviso, tooltip);

        canvas.widthProperty().bind(widthProperty());
        canvas.heightProperty().bind(heightProperty());
        canvas.widthProperty().addListener(o -> redibujar());
        canvas.heightProperty().addListener(o -> redibujar());

        setOnMouseMoved(e -> {
            Hit h = buscarHit(e.getX(), e.getY());
            if (h == null) {
                if (hover != null) { hover = null; tooltip.setVisible(false); redibujar(); }
                return;
            }
            hover = h.nodo();
            tooltip.setText(info(h.nodo()));
            tooltip.applyCss();
            tooltip.autosize();
            double tx = Math.min(e.getX() + 16, getWidth() - tooltip.getWidth() - 8);
            double ty = Math.min(e.getY() + 18, getHeight() - tooltip.getHeight() - 8);
            tooltip.relocate(Math.max(8, tx), Math.max(8, ty));
            tooltip.setVisible(true);
            redibujar();
        });
        setOnMouseExited(e -> {
            hover = null;
            tooltip.setVisible(false);
            redibujar();
        });
        setOnMouseClicked(e -> {
            Hit h = buscarHit(e.getX(), e.getY());
            if (h != null) alSeleccionar.accept(prefijoDe.getOrDefault(h.nodo(), ""));
        });
    }

    public void setAlSeleccionar(Consumer<String> accion) {
        this.alSeleccionar = accion;
    }

    /** Recalcula el arbol visible, la ruta del prefijo y las completaciones. */
    public void mostrar(Trie trie, String prefijo, List<String> completaciones) {
        this.completacionesPalabra = completaciones == null ? List.of() : completaciones;
        this.raiz = trie == null ? null : trie.getRaiz();
        construir();
        camino = calcularCamino(prefijo == null ? "" : prefijo.toLowerCase());
        progreso = 0;
        animar();
        redibujar();
    }

    // --------------------------------------------------------------- geometria

    private void construir() {
        incluidos.clear();
        pos.clear();
        etiqueta.clear();
        prefijoDe.clear();
        hits.clear();
        maxX = 0;
        maxProf = 0;
        cursorX = 0;
        totalNodos = 0;
        truncado = false;

        if (raiz == null) return;

        // Recorrido en anchura: las primeras capas (los prefijos comunes) entran siempre.
        Deque<Trie.Nodo> cola = new ArrayDeque<>();
        Deque<String> prefijos = new ArrayDeque<>();
        Deque<Integer> niveles = new ArrayDeque<>();
        cola.add(raiz);
        prefijos.add("");
        niveles.add(0);
        while (!cola.isEmpty()) {
            if (incluidos.size() >= LIMITE_NODOS) { truncado = true; break; }
            Trie.Nodo n = cola.removeFirst();
            String p = prefijos.removeFirst();
            int nivel = niveles.removeFirst();
            incluidos.add(n);
            prefijoDe.put(n, p);
            maxProf = Math.max(maxProf, nivel);
            if (n != raiz) etiqueta.put(n, p.charAt(p.length() - 1));
            for (Entry<Character, Trie.Nodo> e : n.getHijos().entrySet()) {
                cola.addLast(e.getValue());
                prefijos.addLast(p + e.getKey());
                niveles.addLast(nivel + 1);
            }
        }
        totalNodos = contarNodos(raiz);
        if (totalNodos > incluidos.size()) truncado = true;

        medir(raiz, 0);
        aviso.setText(truncado
                ? "Vista parcial: " + incluidos.size() + " de " + Tema.mil(totalNodos) + " nodos"
                : "");
        aviso.setVisible(!aviso.getText().isEmpty());
        aviso.autosize();
        aviso.relocate(14, 12);
    }

    private int contarNodos(Trie.Nodo n) {
        int total = 1;
        for (Entry<Character, Trie.Nodo> e : n.getHijos().entrySet()) total += contarNodos(e.getValue());
        return total;
    }

    private void medir(Trie.Nodo n, int nivel) {
        List<Trie.Nodo> hijos = hijosIncluidos(n);
        maxProf = Math.max(maxProf, nivel);
        if (hijos.isEmpty()) {
            pos.put(n, new double[]{cursorX, nivel * GAP_Y});
            cursorX += GAP_X;
        } else {
            double primera = Double.MAX_VALUE;
            double ultima = -Double.MAX_VALUE;
            for (Trie.Nodo h : hijos) {
                medir(h, nivel + 1);
                primera = Math.min(primera, pos.get(h)[0]);
                ultima = Math.max(ultima, pos.get(h)[0]);
            }
            double x = (primera + ultima) / 2;
            pos.put(n, new double[]{x, nivel * GAP_Y});
            maxX = Math.max(maxX, x);
        }
        maxX = Math.max(maxX, pos.get(n)[0]);
    }

    private List<Trie.Nodo> hijosIncluidos(Trie.Nodo n) {
        List<Trie.Nodo> hijos = new ArrayList<>(n.getHijos().size());
        for (Entry<Character, Trie.Nodo> e : n.getHijos().entrySet()) {
            if (incluidos.contains(e.getValue())) hijos.add(e.getValue());
        }
        return hijos;
    }

    private List<Trie.Nodo> calcularCamino(String prefijo) {
        List<Trie.Nodo> ruta = new ArrayList<>();
        if (raiz == null || prefijo.isEmpty()) return ruta;
        ruta.add(raiz);
        Trie.Nodo actual = raiz;
        for (char c : prefijo.toCharArray()) {
            actual = actual.getHijos().get(c);
            if (actual == null || !incluidos.contains(actual)) break;
            ruta.add(actual);
        }
        return ruta;
    }

    // ------------------------------------------------------------------ dibujo

    private void animar() {
        if (animacion != null) animacion.stop();
        if (camino.size() <= 1) { progreso = 1; return; }
        long inicio = System.nanoTime();
        double duracion = Math.min(900_000_000.0, 48_000_000.0 * camino.size());
        animacion = new AnimationTimer() {
            @Override public void handle(long ahora) {
                progreso = Math.min(1, (ahora - inicio) / duracion);
                redibujar();
                if (progreso >= 1) stop();
            }
        };
        animacion.start();
    }

    private void redibujar() {
        double w = getWidth();
        double h = getHeight();
        if (w < 10 || h < 10) return;

        GraphicsContext g = canvas.getGraphicsContext2D();
        g.clearRect(0, 0, w, h);
        hits.clear();

        if (raiz == null || incluidos.isEmpty() || raiz.getHijos().isEmpty()) {
            g.setFill(Tema.MUTED);
            g.setFont(Tema.sans(15, false));
            g.setTextAlign(TextAlignment.CENTER);
            g.fillText("El diccionario está vacío", w / 2, h / 2);
            g.setTextAlign(TextAlignment.LEFT);
            return;
        }

        double anchoMundo = Math.max(1, maxX);
        double altoMundo = Math.max(1, maxProf * GAP_Y);
        escala = Math.min((w - 70) / (anchoMundo + 40), (h - 70) / (altoMundo + 50));
        escala = Math.max(0.22, Math.min(escala, 1.45));
        offX = (w - anchoMundo * escala) / 2;
        offY = Math.max(46, (h - altoMundo * escala) / 2);

        boolean resaltando = camino.size() > 1 && progreso > 0;
        int visibles = (int) Math.floor(progreso * camino.size() + 0.0001);
        Set<Trie.Nodo> enCamino = Collections.newSetFromMap(new IdentityHashMap<>());
        for (int i = 0; i < Math.min(visibles, camino.size()); i++) enCamino.add(camino.get(i));

        Set<Trie.Nodo> completadas = Collections.newSetFromMap(new IdentityHashMap<>());
        for (String palabra : completacionesPalabra) {
            Trie.Nodo n = raiz;
            boolean ok = true;
            for (char c : palabra.toCharArray()) {
                n = n.getHijos().get(c);
                if (n == null || !incluidos.contains(n)) { ok = false; break; }
            }
            if (ok) completadas.add(n);
        }

        // aristas
        for (Trie.Nodo n : incluidos) {
            double[] p = pos.get(n);
            if (p == null) continue;
            for (Trie.Nodo hijo : hijosIncluidos(n)) {
                double[] q = pos.get(hijo);
                boolean iluminada = resaltando && enCamino.contains(n) && enCamino.contains(hijo);
                g.setStroke(iluminada ? Tema.ACENTO
                                      : (resaltando ? Tema.alfa(Tema.BORDE, 0.35) : Tema.BORDE));
                g.setLineWidth(iluminada ? 3.2 * escala + 0.6 : 1.4);
                g.strokeLine(sx(p[0]), sy(p[1]), sx(q[0]), sy(q[1]));
            }
        }

        // nodos
        for (Trie.Nodo n : incluidos) {
            double[] p = pos.get(n);
            if (p == null) continue;
            double cx = sx(p[0]);
            double cy = sy(p[1]);
            double r = Math.max(6.5, 16 * escala);

            boolean esRaiz = n == raiz;
            boolean esFin = n.isEsFinal();
            boolean enRuta = enCamino.contains(n);
            boolean completada = completadas.contains(n);
            double alfa = (resaltando && !enRuta) ? 0.32 : 1.0;

            g.setGlobalAlpha(alfa);
            if (enRuta) {
                g.setFill(esFin ? Tema.ACENTO : Tema.alfa(Tema.ACENTO, 0.18));
                g.fillOval(cx - r, cy - r, 2 * r, 2 * r);
                g.setStroke(Tema.ACENTO);
                g.setLineWidth(2.2);
                g.strokeOval(cx - r, cy - r, 2 * r, 2 * r);
            } else if (esFin) {
                g.setFill(Tema.alfa(Tema.ACENTO, 0.16));
                g.fillOval(cx - r, cy - r, 2 * r, 2 * r);
                g.setStroke(Tema.alfa(Tema.ACENTO, 0.85));
                g.setLineWidth(1.6);
                g.strokeOval(cx - r, cy - r, 2 * r, 2 * r);
            } else {
                g.setFill(Tema.NODO);
                g.fillOval(cx - r, cy - r, 2 * r, 2 * r);
                g.setStroke(Tema.BORDE);
                g.setLineWidth(1.4);
                g.strokeOval(cx - r, cy - r, 2 * r, 2 * r);
            }

            if (completada && !enRuta) {
                g.setStroke(Tema.AMBAR);
                g.setLineWidth(1.8);
                g.strokeOval(cx - r - 4, cy - r - 4, 2 * r + 8, 2 * r + 8);
            }

            char c = esRaiz ? '\0' : etiqueta.getOrDefault(n, '?');
            String texto = esRaiz ? "·" : Tema.visible(c);
            g.setFill(enRuta && esFin ? Tema.FONDO : (esFin ? Tema.ACENTO : Tema.TEXTO));
            g.setFont(Tema.mono(Math.max(7.5, 13 * escala), esFin));
            g.setTextAlign(TextAlignment.CENTER);
            g.fillText(texto, cx, cy + Math.max(3.5, 4.6 * escala));

            if (esFin && escala > 0.5) {
                g.setFill(Tema.alfa(Tema.MUTED, 0.9));
                g.setFont(Tema.sans(Math.max(7, 9 * escala), false));
                g.fillText(String.valueOf(n.getFrecuencia()), cx, cy + r + Math.max(9, 12 * escala));
            }
            g.setTextAlign(TextAlignment.LEFT);
            g.setGlobalAlpha(1);

            hits.add(new Hit(n, cx, cy, Math.max(14, r + 4)));
        }

        if (hover != null) {
            double[] p = pos.get(hover);
            if (p != null) {
                double r = Math.max(6.5, 16 * escala) + 5;
                g.setStroke(Tema.VIOLETA);
                g.setLineWidth(2);
                g.strokeOval(sx(p[0]) - r, sy(p[1]) - r, 2 * r, 2 * r);
            }
        }
    }

    private double sx(double x) { return offX + x * escala; }

    private double sy(double y) { return offY + y * escala; }

    private Hit buscarHit(double x, double y) {
        Hit mejor = null;
        double mejorDist = Double.MAX_VALUE;
        for (Hit h : hits) {
            double d = Math.hypot(x - h.x, y - h.y);
            if (d <= h.r && d < mejorDist) {
                mejor = h;
                mejorDist = d;
            }
        }
        return mejor;
    }

    private String info(Trie.Nodo n) {
        String p = prefijoDe.getOrDefault(n, "");
        String texto = p.isEmpty() ? "raíz" : "«" + p + "»";
        if (n.isEsFinal()) return texto + "  ·  frecuencia " + n.getFrecuencia();
        return texto + "  ·  prefijo (" + n.getHijos().size() + " hijos)";
    }
}
