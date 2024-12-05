package serwer;

import org.junit.jupiter.api.Test;
import java.sql.Connection;

import static org.junit.jupiter.api.Assertions.*;

// Klasa testowa do testowania połączenia z bazą danych
public class DatabaseConnectionTest {

    // Test sprawdzający, czy połączenie z bazą danych zostało prawidłowo ustanowione
    @Test
    public void testGetConnection() {
        Connection connection = DatabaseConnection.getConnection(); // Uzyskanie połączenia z bazy danych
        assertNotNull(connection, "Połączenie nie powinno być null"); // Sprawdzenie, czy połączenie nie jest nullem

        try {
            if (connection != null) {
                connection.close(); // Zamknięcie połączenia po teście
            }
        } catch (Exception e) {
            fail("Błąd podczas zamykania połączenia: " + e.getMessage()); // W przypadku błędu podczas zamykania, test powinien nie powieść się
        }
    }
}
