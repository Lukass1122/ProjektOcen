package serwer;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

// Klasa główna serwera - uruchamia serwer i nasłuchuje połączeń klientów
public class SerwerMain {
    private static final Logger logger = LogManager.getLogger(SerwerMain.class);

    public static void main(String[] args) {
        int port = 12345; // Port, na którym serwer będzie nasłuchiwał połączeń

        try (ServerSocket serverSocket = new ServerSocket(port)) { // Tworzenie ServerSocket do nasłuchiwania na danym porcie
            logger.info("Serwer uruchomiony na porcie " + port); // Logowanie uruchomienia serwera

            while (true) {
                // Akceptacja nowego połączenia od klienta
                Socket clientSocket = serverSocket.accept();
                logger.info("Nowe połączenie od " + clientSocket.getInetAddress()); // Logowanie nowego połączenia

                // Tworzenie nowego wątku do obsługi klienta
                ClientHandler clientHandler = new ClientHandler(clientSocket);
                new Thread(clientHandler).start(); // Uruchomienie wątku do obsługi klienta
            }
        } catch (IOException e) {
            logger.error("Błąd serwera: ", e); // Logowanie błędu, jeśli wystąpił problem z uruchomieniem serwera
        }
    }
}
