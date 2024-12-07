package serwer;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class SerwerMain {
    private static final Logger logger = LogManager.getLogger(SerwerMain.class);
    private static final int PORT = 12345;

    public static void main(String[] args) {
        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            logger.info("Serwer nasłuchuje na porcie " + PORT);
            while (true) {
                Socket clientSocket = serverSocket.accept();
                logger.info("Połączono z klientem: " + clientSocket.getInetAddress());
                ClientHandler handler = new ClientHandler(clientSocket);
                new Thread(handler).start();
            }
        } catch (IOException e) {
            logger.error("Błąd serwera: ", e);
        }
    }
}
