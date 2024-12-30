package serwer;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

/**
 * Klasa SerwerMain uruchamia serwer i nasłuchuje na wybranym porcie.
 */
public class SerwerMain {
    private static final Logger logger = LogManager.getLogger(SerwerMain.class);

    // Wybierz port, na którym serwer będzie nasłuchiwał
    private static final int PORT = 12345;

    public static void main(String[] args) {
        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            logger.info("Serwer uruchomiony i nasłuchuje na porcie " + PORT);

            while (true) {
                Socket clientSocket = serverSocket.accept();
                logger.info("Nowe połączenie od: " + clientSocket.getInetAddress());

                // Inicjalizacja nowego wątku dla klienta
                ClientHandler handler = new ClientHandler(clientSocket);
                Thread thread = new Thread(handler);
                thread.start();
            }
        } catch (IOException e) {
            logger.error("Błąd serwera: ", e);
        }
    }
}
