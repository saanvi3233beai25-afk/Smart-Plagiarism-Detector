import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/** JDBC connection settings. The URL can point to any database file. */
public class Database {
    private final String url;

    public Database(String url) {
        this.url = url;
    }

    public Connection connect() throws SQLException {
        return DriverManager.getConnection(url);
    }

    public String getUrl() {
        return url;
    }
}
