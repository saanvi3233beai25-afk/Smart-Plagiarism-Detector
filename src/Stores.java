
import java.io.File;
import java.sql.SQLException;

public class Stores {

    public static HistoryStore open() {
        new File("data").mkdirs();

        try {
            return new JdbcComparisonStore(
                new Database("jdbc:h2:./data/history")
            );
        } catch (SQLException e) {
            throw new RuntimeException(
                "H2 Database connection failed: " + e.getMessage(), e
            );
        }
    }
}
