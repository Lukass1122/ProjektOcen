package serwer;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class DatabaseConnection {
    private static final Logger logger = LogManager.getLogger(DatabaseConnection.class);

    // Stałe do łączenia się z bazą danych
    private static final String URL = "jdbc:mysql://localhost:3306/system_ocen"; // Adres URL do bazy danych MySQL
    private static final String USER = "app_user"; // Nazwa użytkownika bazy danych
    private static final String PASSWORD = "baza_danych_sql1"; // Hasło do bazy danych

    // Metoda do uzyskiwania połączenia z bazą danych
    public static Connection getConnection() {
        try {
            // Próba połączenia z bazą danych
            Connection connection = DriverManager.getConnection(URL, USER, PASSWORD);
            logger.info("Połączenie z bazą danych zostało ustanowione."); // Logowanie sukcesu połączenia
            return connection; // Zwrócenie obiektu Connection
        } catch (SQLException e) {
            logger.error("Błąd podczas łączenia z bazą danych: ", e); // Logowanie błędu w przypadku nieudanego połączenia
            return null; // Zwrócenie null, gdy nie uda się połączyć z bazą danych
        }
    }
}
