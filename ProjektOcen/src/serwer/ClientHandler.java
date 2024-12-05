package serwer;

import java.io.*;
import java.net.Socket;
import java.sql.*;
import java.util.ArrayList;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class ClientHandler implements Runnable {
    private static final Logger logger = LogManager.getLogger(ClientHandler.class);

    private Socket clientSocket;

    // Konstruktor ClientHandler, inicjuje gniazdo klienta
    public ClientHandler(Socket socket) {
        this.clientSocket = socket; // Przypisuje przekazane gniazdo (socket) do lokalnej zmiennej
    }

    @Override
    public void run() {
        try (
                // Tworzenie strumieni do komunikacji z klientem: in do odbierania danych, out do wysyłania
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
                clientSocket.close(); // Zamknięcie połączenia z klientem po zakończeniu komunikacji
                logger.info("Zakończono połączenie z klientem: " + clientSocket.getInetAddress());
            } catch (IOException e) {
                logger.error("Nie udało się zamknąć połączenia: ", e);
            }
        }
    }

    // Metoda do obsługi żądań klienta
    private void handleClient(ObjectInputStream in, ObjectOutputStream out) {
        try {
            while (true) { // Pętla do obsługi wielokrotnych żądań klienta
                String action = (String) in.readObject(); // Odczytanie typu akcji od klienta
                if ("login".equals(action)) {
                    // Obsługa logowania użytkownika
                    String username = (String) in.readObject(); // Odczytanie nazwy użytkownika
                    String password = (String) in.readObject(); // Odczytanie hasła użytkownika
                    User user = authenticateUser(username, password); // Próba uwierzytelnienia użytkownika
                    out.writeObject(user != null); // Zwraca true, jeśli użytkownik istnieje, false w przeciwnym razie
                } else if ("getGrades".equals(action)) {
                    // Obsługa pobierania ocen dla studenta
                    String username = (String) in.readObject(); // Odczytanie nazwy użytkownika
                    Object[][] grades = getGrades(username); // Pobranie ocen użytkownika
                    out.writeObject(grades); // Wysłanie ocen do klienta
                } else {
                    logger.warn("Otrzymano nieznane żądanie: " + action); // Ostrzeżenie dla nieznanej akcji
                }
            }
        } catch (IOException | ClassNotFoundException e) {
            logger.error("Błąd podczas obsługi klienta: ", e); // Logowanie błędów
        }
    }

    // Metoda do uwierzytelniania użytkownika - sprawdza login i hasło w bazie danych
    private User authenticateUser(String username, String password) {
        try (Connection conn = DatabaseConnection.getConnection()) { // Pobranie połączenia do bazy danych
            String query = "SELECT * FROM uzytkownicy WHERE login = ? AND haslo = ?"; // Zapytanie do bazy danych
            PreparedStatement stmt = conn.prepareStatement(query); // Przygotowanie zapytania SQL
            stmt.setString(1, username); // Ustawienie pierwszego parametru - login
            stmt.setString(2, password); // Ustawienie drugiego parametru - hasło (Pamiętaj o późniejszym hashowaniu!)
            ResultSet rs = stmt.executeQuery(); // Wykonanie zapytania

            if (rs.next()) { // Jeśli istnieje wynik
                User user = new User(rs.getInt("id"), rs.getString("login"), rs.getString("typ_uzytkownika")); // Utworzenie obiektu użytkownika
                logger.info("Użytkownik " + username + " został pomyślnie uwierzytelniony.");
                return user; // Zwrócenie obiektu użytkownika
            } else {
                logger.warn("Nieudane logowanie dla użytkownika " + username); // Ostrzeżenie o nieudanej próbie logowania
                return null; // Brak uwierzytelnienia
            }
        } catch (SQLException e) {
            logger.error("Błąd bazy danych podczas uwierzytelniania: ", e); // Logowanie błędu bazy danych
            return null; // Zwrócenie null w przypadku błędu
        }
    }

    // Metoda do pobierania ocen studenta - zwraca listę ocen dla zalogowanego studenta
    private Object[][] getGrades(String username) {
        try (Connection conn = DatabaseConnection.getConnection()) { // Połączenie do bazy danych
            String query = "SELECT p.nazwa_przedmiotu, o.ocena FROM oceny o JOIN przedmioty p ON o.id_przedmiotu = p.id JOIN uzytkownicy u ON o.id_studenta = u.id WHERE u.login = ?";
            PreparedStatement stmt = conn.prepareStatement(query); // Przygotowanie zapytania SQL
            stmt.setString(1, username); // Ustawienie parametru zapytania (login studenta)
            ResultSet rs = stmt.executeQuery(); // Wykonanie zapytania

            // Zamiast używać rs.last(), używamy ArrayList do przechowywania wyników dynamicznie
            ArrayList<Object[]> resultList = new ArrayList<>(); // Lista do przechowywania wyników zapytania

            while (rs.next()) { // Przechodzenie przez wyniki zapytania
                String subjectName = rs.getString("nazwa_przedmiotu"); // Pobranie nazwy przedmiotu
                double grade = rs.getDouble("ocena"); // Pobranie oceny
                resultList.add(new Object[]{subjectName, grade}); // Dodanie do listy wyników
            }

            // Konwersja ArrayList do Object[][] - format wymagany przez JTable
            Object[][] data = new Object[resultList.size()][2];
            for (int i = 0; i < resultList.size(); i++) {
                data[i] = resultList.get(i); // Przepisanie wyników do tablicy dwuwymiarowej
            }

            if (data.length == 0) { // Jeśli brak wyników
                logger.warn("Brak ocen do pobrania dla użytkownika: " + username); // Ostrzeżenie o braku ocen
            } else {
                logger.info("Pobrano " + data.length + " ocen dla użytkownika: " + username); // Logowanie liczby pobranych ocen
            }

            return data; // Zwrócenie danych do klienta
        } catch (SQLException e) {
            logger.error("Błąd bazy danych podczas pobierania ocen: ", e); // Logowanie błędu bazy danych
            return new Object[0][0]; // Zwrócenie pustej tablicy w przypadku błędu
        }
    }
}
