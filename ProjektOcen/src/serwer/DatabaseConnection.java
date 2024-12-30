package serwer;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Klasa DatabaseConnection zarządza połączeniem z bazą danych.
 */
public class DatabaseConnection {
    private static final Logger logger = LogManager.getLogger(DatabaseConnection.class);

    private static final String URL = "jdbc:mysql://localhost:3306/system_ocen?useSSL=false&serverTimezone=UTC"; // Zmień na swoją bazę danych
    private static final String USER = "app_user"; // Twoje użytkownik
    private static final String PASSWORD = "baza_danych_mysql1"; // Twoje hasło

    static {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver"); // Dla MySQL 8+
            // Class.forName("com.mysql.jdbc.Driver"); // Dla MySQL starsze wersje
            logger.info("Sterownik JDBC załadowany pomyślnie.");
        } catch (ClassNotFoundException e) {
            logger.error("Nie znaleziono sterownika JDBC:", e);
        }
    }

    /**
     * Metoda zwraca połączenie z bazą danych.
     *
     * @return Obiekt Connection.
     * @throws SQLException
     */
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}
