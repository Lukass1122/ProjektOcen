package serwer;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class SerwerMain {
    private static final Logger logger = LogManager.getLogger(SerwerMain.class);

    public static void main(String[] args) {
        int port = 12345; // Możesz wybrać inny port, jeśli ten jest zajęty
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            logger.info("Serwer uruchomiony na porcie " + port);

            while (true) {
                Socket clientSocket = serverSocket.accept();
                logger.info("Nowe połączenie od " + clientSocket.getInetAddress());

                // Obsługa klienta w osobnym wątku
                new Thread(new ClientHandler(clientSocket)).start();
            }
        } catch (IOException e) {
            logger.error("Błąd serwera: ", e);
        }
    }
}
