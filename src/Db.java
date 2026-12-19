import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class Db {
    // Connect to the PostgreSQL server installed on this computer.
    public static Connection connect(String database, int port,
                                     String username, String password)
            throws SQLException {
        String url = "jdbc:postgresql://localhost:" + port + "/" + database;
        return DriverManager.getConnection(url, username, password);
    }
}
