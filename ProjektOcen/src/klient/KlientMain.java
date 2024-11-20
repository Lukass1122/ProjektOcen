package klient;

import javax.swing.SwingUtilities;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class KlientMain {
    private static final Logger logger = LogManager.getLogger(KlientMain.class);

    public static void main(String[] args) {
        logger.info("Aplikacja klienta została uruchomiona.");

        SwingUtilities.invokeLater(() -> {
            new LoginFrame();
        });
    }
}
