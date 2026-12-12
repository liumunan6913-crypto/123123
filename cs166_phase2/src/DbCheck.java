import java.sql.*;

public class DbCheck {
    public static void main(String[] args) throws SQLException {
        String url = "jdbc:postgresql://127.0.0.1:31810/phase2_db";
        String sql = "SELECT current_database(), COUNT(*) FROM users";

        try (Connection db = DriverManager.getConnection(url, "mliu241", "");
             Statement stmt = db.createStatement();
             ResultSet rows = stmt.executeQuery(sql)) {
            rows.next();
            System.out.println("Database: " + rows.getString(1));
            System.out.println("Users: " + rows.getInt(2));
        }
    }
}
