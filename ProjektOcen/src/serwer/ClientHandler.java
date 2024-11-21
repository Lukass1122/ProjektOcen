package serwer;

import java.io.*;
import java.net.Socket;
import java.sql.*;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class ClientHandler implements Runnable {
    private static final Logger logger = LogManager.getLogger(ClientHandler.class);

    private Socket clientSocket;

    public ClientHandler(Socket socket) {
        this.clientSocket = socket;
    }

    @Override
    public void run() {
        try (
                ObjectInputStream in = new ObjectInputStream(clientSocket.getInputStream());
                ObjectOutputStream out = new ObjectOutputStream(clientSocket.getOutputStream());
        ) {
            logger.info("Rozpoczęto obsługę klienta: " + clientSocket.getInetAddress());

            // Implementacja obsługi żądań klienta
            handleClient(in, out);

        } catch (IOException e) {
            logger.error("Błąd komunikacji z klientem: ", e);
        } finally {
            try {
                clientSocket.close();
                logger.info("Zakończono połączenie z klientem: " + clientSocket.getInetAddress());
            } catch (IOException e) {
                logger.error("Nie udało się zamknąć połączenia: ", e);
            }
        }
    }

    private void handleClient(ObjectInputStream in, ObjectOutputStream out) {
        try {
            while (true) {
                String action = (String) in.readObject();
                if ("login".equals(action)) {
                    String username = (String) in.readObject();
                    String password = (String) in.readObject();
                    User user = authenticateUser(username, password);
                    out.writeObject(user != null);
                } else if ("getGrades".equals(action)) {
                    String username = (String) in.readObject();
                    Object[][] grades = getGrades(username);
                    out.writeObject(grades);
                } else {
                    logger.warn("Otrzymano nieznane żądanie: " + action);
                }
            }
        } catch (IOException | ClassNotFoundException e) {
            logger.error("Błąd podczas obsługi klienta: ", e);
        }
    }

    private User authenticateUser(String username, String password) {
        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT * FROM uzytkownicy WHERE login = ? AND haslo = ?";
            PreparedStatement stmt = conn.prepareStatement(query);
            stmt.setString(1, username);
            stmt.setString(2, password); // Pamiętaj o hashowaniu haseł w przyszłości
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                User user = new User(rs.getInt("id"), rs.getString("login"), rs.getString("typ_uzytkownika"));
                logger.info("Użytkownik " + username + " został pomyślnie uwierzytelniony.");
                return user;
            } else {
                logger.warn("Nieudane logowanie dla użytkownika " + username);
                return null;
            }
        } catch (SQLException e) {
            logger.error("Błąd bazy danych podczas uwierzytelniania: ", e);
            return null;
        }
    }

    private Object[][] getGrades(String username) {
        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT p.nazwa_przedmiotu, o.ocena FROM oceny o JOIN przedmioty p ON o.id_przedmiotu = p.id JOIN uzytkownicy u ON o.id_studenta = u.id WHERE u.login = 'student1'";
            PreparedStatement stmt = conn.prepareStatement(query);
//            stmt.setString(1, username);
            ResultSet rs = stmt.executeQuery();

            // Konwersja wyników do tablicy
            rs.last();
            int rowCount = rs.getRow();
            rs.beforeFirst();

            Object[][] data = new Object[rowCount][2];
            int i = 0;
            while (rs.next()) {
                data[i][0] = rs.getString("nazwa_przedmiotu");
                data[i][1] = rs.getDouble("ocena");
                i++;
            }
            logger.info("Pobrano oceny dla użytkownika: " + username);
            return data;
        } catch (SQLException e) {
            logger.error("Błąd bazy danych podczas pobierania ocen: ", e);
            return new Object[0][0];
        }
    }
}
