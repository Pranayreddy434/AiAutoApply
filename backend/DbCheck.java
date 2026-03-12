import java.sql.*;
import java.io.File;

public class DbCheck {
    public static void main(String[] args) {
        String dbPath = "C:/Users/yuva/Desktop/AutoJobApply/backend/autoapply.db";
        File dbFile = new File(dbPath);
        if (!dbFile.exists()) {
            System.out.println("DB not found at " + dbPath);
            return;
        }

        try (Connection conn = DriverManager.getConnection("jdbc:sqlite:" + dbPath)) {
            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery("SELECT id, source, job_url FROM job ORDER BY id DESC LIMIT 10");
            System.out.println("ID | SOURCE | URL");
            while (rs.next()) {
                System.out
                        .println(rs.getString("id") + " | " + rs.getString("source") + " | " + rs.getString("job_url"));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
