package serwer;

import org.junit.Assert;
import org.junit.Test;
import java.sql.Connection;

public class DatabaseConnectionTest {

    @Test
    public void testGetConnection() {
        Connection conn = DatabaseConnection.getConnection();
        Assert.assertNotNull("Połączenie z bazą danych powinno być nie-null", conn);
    }
}
