package serwer;

import org.junit.jupiter.api.Test;
import java.sql.Connection;
import java.sql.SQLException;
import static org.junit.jupiter.api.Assertions.*;

public class DatabaseConnectionTest {

    @Test
    public void testGetConnection() {
        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();

            assertNotNull(conn, "Połaczenie powinno byc nie null");

            assertFalse(conn.isClosed(), "Połączenie powinno być otwarte");

            System.out.println("Połączenie zostało nawiązane pomyślnie");
        } catch (SQLException e) {
            fail("Wystąpił wyjątek podczas łączenia z baza danych: " + e.getMessage());
        } finally {
            if (conn != null) {
                try {
                    conn.close();
                } catch (SQLException e) {
                    System.err.println("Nie udało się zamknąć połączenia: " + e.getMessage());
                }
            }
        }
    }
}
