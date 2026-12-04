package app;

/**
 * Lanzador sin "extends Application": permite arrancar la app con
 * `java -cp ... app.Launcher` sin el error "JavaFX runtime components are missing".
 */
public final class Launcher {
    public static void main(String[] args) {
        CorrectorApp.main(args);
    }
}
