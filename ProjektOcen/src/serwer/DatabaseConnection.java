package serwer;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class DatabaseConnection {
    private static final Logger logger = LogManager.getLogger(DatabaseConnection.class);

    private static final String URL = "jdbc:mysql://localhost:3306/system_ocen?useSSL=false&serverTimezone=UTC";
    private static final String USER = "root"; // Zmień na swoją nazwę użytkownika bazy danych
    private static final String PASSWORD = "baza_danych_mysql1"; // Zmień na swoje hasło do bazy danych

    public static Connection getConnection() {
        try {
            return DriverManager.getConnection(URL, USER, PASSWORD);
        } catch (SQLException e) {
            logger.error("Nie udało się połączyć z bazą danych: ", e);
            return null;
        }
    }
}
