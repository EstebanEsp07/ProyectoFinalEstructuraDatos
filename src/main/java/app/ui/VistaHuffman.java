package app.ui;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javafx.animation.AnimationTimer;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Label;
import javafx.scene.layout.Pane;
import javafx.scene.text.TextAlignment;
import modelo.CodificadorHuffman;
import modelo.CodificadorHuffman.Nodo;

/**
 * Dibujo interactivo del arbol de Huffman. Al resaltar un simbolo (por ejemplo,
 * al seleccionarlo en la tabla de codigos) se ilumina el camino raiz -> hoja,
 * que es exactamente su codigo binario.
 */
public final class VistaHuffman extends Pane {

    private static final double GAP_X = 62;
    private static final double GAP_Y = 78;

    private record Hit(Nodo nodo, double x, double y, double r) { }

    private final Canvas canvas = new Canvas();
    private final Label tooltip = new Label();
    private final Label leyenda = new Label();

    private final Map<Nodo, double[]> pos = new IdentityHashMap<>();
    private final List<Hit> hits = new ArrayList<>();
    private final Set<Nodo> enCamino = Collections.newSetFromMap(new IdentityHashMap<>());

    private CodificadorHuffman codec;
    private Nodo raiz;
    private List<Nodo> camino = List.of();
    private Nodo hover;
    private double cursorX;
    private double maxX;
    private double maxProf;
    private double escala = 1;
    private double offX;
    private double offY;
    private double progreso = 1;
    private AnimationTimer animacion;

    public VistaHuffman() {
        getStyleClass().add("vista-huffman");
        canvas.setManaged(false);
        tooltip.setManaged(false);
        tooltip.setVisible(false);
        tooltip.getStyleClass().add("tooltip-nodo");
        leyenda.setManaged(false);
        leyenda.getStyleClass().add("aviso-canvas");

        getChildren().addAll(canvas, leyenda, tooltip);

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
    }

    /** Reconstruye el dibujo a partir de un codificador ya construido. */
    public void mostrar(CodificadorHuffman codec) {
        this.codec = codec;
        this.raiz = codec == null ? null : codec.getRaiz();
        pos.clear();
        hits.clear();
        camino = List.of();
        enCamino.clear();
        progreso = 1;
        cursorX = 0;
        maxX = 0;
        maxProf = 0;
        if (raiz != null) medir(raiz, 0);
        leyenda.setText(raiz == null ? "" : "2d − 1 = " + nodos(raiz) + " nodos");
        leyenda.autosize();
        leyenda.relocate(14, 12);
        redibujar();
    }

    /** Ilumina el camino que corresponde al codigo del simbolo. */
    public void resaltar(char simbolo) {
        if (codec == null || raiz == null) return;
        camino = new ArrayList<>();
        Nodo actual = raiz;
        camino.add(actual);
        if (!raiz.esHoja()) {
            String codigo = codec.getCodigo(simbolo);
            if (codigo != null) {
                for (char b : codigo.toCharArray()) {
                    actual = (b == '0') ? actual.getIzq() : actual.getDer();
                    if (actual == null) break;
                    camino.add(actual);
                }
            }
        }
        enCamino.clear();
        enCamino.addAll(camino);
        progreso = 0;
        animar();
        redibujar();
    }

    public void limpiarResaltado() {
        camino = List.of();
        enCamino.clear();
        progreso = 1;
        redibujar();
    }

    private void animar() {
        if (animacion != null) animacion.stop();
        if (camino.size() <= 1) { progreso = 1; return; }
        long inicio = System.nanoTime();
        double duracion = Math.min(700_000_000.0, 80_000_000.0 * camino.size());
        animacion = new AnimationTimer() {
            @Override public void handle(long ahora) {
                progreso = Math.min(1, (ahora - inicio) / duracion);
                redibujar();
                if (progreso >= 1) stop();
            }
        };
        animacion.start();
    }

    private int nodos(Nodo n) {
        if (n == null) return 0;
        return 1 + nodos(n.getIzq()) + nodos(n.getDer());
    }

    private void medir(Nodo n, int nivel) {
        maxProf = Math.max(maxProf, nivel);
        if (n.esHoja()) {
            pos.put(n, new double[]{cursorX, nivel * GAP_Y});
            cursorX += GAP_X;
        } else {
            medir(n.getIzq(), nivel + 1);
            medir(n.getDer(), nivel + 1);
            double xi = pos.get(n.getIzq())[0];
            double xd = pos.get(n.getDer())[0];
            pos.put(n, new double[]{(xi + xd) / 2, nivel * GAP_Y});
        }
        maxX = Math.max(maxX, pos.get(n)[0]);
    }

    private void redibujar() {
        double w = getWidth();
        double h = getHeight();
        if (w < 10 || h < 10) return;

        GraphicsContext g = canvas.getGraphicsContext2D();
        g.clearRect(0, 0, w, h);
        hits.clear();

        if (raiz == null) {
            g.setFill(Tema.MUTED);
            g.setFont(Tema.sans(15, false));
            g.setTextAlign(TextAlignment.CENTER);
            g.fillText("Comprime un texto para ver el árbol", w / 2, h / 2);
            g.setTextAlign(TextAlignment.LEFT);
            return;
        }

        double anchoMundo = Math.max(1, maxX);
        double altoMundo = Math.max(1, maxProf * GAP_Y);
        escala = Math.min((w - 70) / (anchoMundo + 50), (h - 70) / (altoMundo + 45));
        escala = Math.max(0.24, Math.min(escala, 1.45));
        offX = (w - anchoMundo * escala) / 2;
        offY = Math.max(44, (h - altoMundo * escala) / 2);

        int visibles = (int) Math.floor(progreso * camino.size() + 0.0001);
        Set<Nodo> activos = Collections.newSetFromMap(new IdentityHashMap<>());
        for (int i = 0; i < Math.min(visibles, camino.size()); i++) activos.add(camino.get(i));
        boolean resaltando = !camino.isEmpty() && progreso > 0;

        for (Nodo n : pos.keySet()) {
            if (n.esHoja()) continue;
            for (Nodo hijo : new Nodo[]{n.getIzq(), n.getDer()}) {
                double[] p = pos.get(n);
                double[] q = pos.get(hijo);
                if (q == null) continue;
                boolean iluminada = resaltando && activos.contains(n) && activos.contains(hijo);
                g.setStroke(iluminada ? Tema.AMBAR
                                      : (resaltando ? Tema.alfa(Tema.BORDE, 0.35) : Tema.BORDE));
                g.setLineWidth(iluminada ? 3.2 : 1.4);
                g.strokeLine(sx(p[0]), sy(p[1]), sx(q[0]), sy(q[1]));

                boolean bit1 = hijo == n.getDer();
                double mx = (sx(p[0]) + sx(q[0])) / 2;
                double my = (sy(p[1]) + sy(q[1])) / 2;
                g.setFill(iluminada ? Tema.AMBAR : Tema.alfa(Tema.MUTED, 0.85));
                g.setFont(Tema.mono(Math.max(8, 12 * escala), true));
                g.setTextAlign(TextAlignment.CENTER);
                g.fillText(bit1 ? "1" : "0", mx + (bit1 ? 7 : -7), my + 4);
            }
        }

        for (Nodo n : pos.keySet()) {
            double[] p = pos.get(n);
            double cx = sx(p[0]);
            double cy = sy(p[1]);
            double r = Math.max(11, 23 * escala);
            boolean hoja = n.esHoja();
            boolean activo = activos.contains(n);
            boolean todo = resaltando && !activo;

            g.setGlobalAlpha(todo ? 0.3 : 1);
            if (activo) {
                g.setFill(hoja ? Tema.AMBAR : Tema.alfa(Tema.AMBAR, 0.22));
                g.fillOval(cx - r, cy - r, 2 * r, 2 * r);
                g.setStroke(Tema.AMBAR);
                g.setLineWidth(2.4);
                g.strokeOval(cx - r, cy - r, 2 * r, 2 * r);
            } else if (hoja) {
                g.setFill(Tema.alfa(Tema.AMBAR, 0.14));
                g.fillOval(cx - r, cy - r, 2 * r, 2 * r);
                g.setStroke(Tema.alfa(Tema.AMBAR, 0.8));
                g.setLineWidth(1.5);
                g.strokeOval(cx - r, cy - r, 2 * r, 2 * r);
            } else {
                g.setFill(Tema.NODO);
                g.fillOval(cx - r, cy - r, 2 * r, 2 * r);
                g.setStroke(Tema.BORDE);
                g.setLineWidth(1.4);
                g.strokeOval(cx - r, cy - r, 2 * r, 2 * r);
            }

            if (hoja) {
                g.setFill(activo ? Tema.FONDO : Tema.AMBAR);
                g.setFont(Tema.mono(Math.max(8, 14 * escala), true));
                g.setTextAlign(TextAlignment.CENTER);
                g.fillText(Tema.visible(n.getSimbolo()), cx, cy + Math.max(2, 4 * escala));
                g.setFill(activo ? Tema.alfa(Tema.FONDO, 0.75) : Tema.alfa(Tema.MUTED, 0.95));
                g.setFont(Tema.sans(Math.max(6.5, 8.5 * escala), false));
                g.fillText(String.valueOf(n.getFrecuencia()), cx, cy + r + Math.max(8, 11 * escala));
            } else {
                g.setFill(Tema.TEXTO);
                g.setFont(Tema.mono(Math.max(7, 10.5 * escala), false));
                g.setTextAlign(TextAlignment.CENTER);
                g.fillText(String.valueOf(n.getFrecuencia()), cx, cy + Math.max(3, 4 * escala));
            }

            g.setTextAlign(TextAlignment.LEFT);
            g.setGlobalAlpha(1);
            hits.add(new Hit(n, cx, cy, Math.max(14, r + 4)));
        }

        if (hover != null) {
            double[] p = pos.get(hover);
            if (p != null) {
                double r = Math.max(10, 23 * escala) + 5;
                g.setStroke(Tema.ACENTO);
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
            if (d <= h.r && d < mejorDist) { mejor = h; mejorDist = d; }
        }
        return mejor;
    }

    private String info(Nodo n) {
        if (n.esHoja()) {
            String codigo = (codec == null) ? null : codec.getCodigo(n.getSimbolo());
            return "«" + Tema.visible(n.getSimbolo()) + "»  ·  frecuencia " + n.getFrecuencia()
                    + (codigo == null ? "" : "  ·  código " + codigo);
        }
        return "nodo interno  ·  frecuencia " + n.getFrecuencia();
    }
}
