package klient;

import javax.swing.SwingUtilities;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Klasa główna aplikacji klienta.
 */
public class KlientMain {
    private static final Logger logger = LogManager.getLogger(KlientMain.class);

    // Punkt wejścia aplikacji klienckiej
    public static void main(String[] args) {
        logger.info("Aplikacja klienta została uruchomiona.");

        // Uruchom GUI logowania na oddzielnym wątku
        SwingUtilities.invokeLater(() -> {
            new LoginFrame(); // Inicjalizacja GUI logowania
        });
    }
}
