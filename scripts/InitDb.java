import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;

public class InitDb {
    public static void main(String[] args) throws Exception {
        Class.forName("org.h2.Driver");
        String dbPath = "c:/Users/hwff/Desktop/web实训项目/petclinic/petclinic-server/data/petclinic_db";
        String url = "jdbc:h2:file:" + dbPath + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE;CASE_INSENSITIVE_IDENTIFIERS=TRUE";
        try (Connection conn = DriverManager.getConnection(url, "sa", "")) {
            File f = new File("c:/Users/hwff/Desktop/web实训项目/petclinic/petclinic-server/src/main/resources/db/schema-h2.sql");
            String sql = Files.readString(f.toPath(), StandardCharsets.UTF_8);
            String[] stmts = sql.split(";");
            try (Statement st = conn.createStatement()) {
                int total = 0;
                int ok = 0;
                for (String s : stmts) {
                    s = s.trim();
                    if (!s.isEmpty()) {
                        total++;
                        try {
                            st.execute(s);
                            ok++;
                        } catch (Exception e) {
                            System.err.println("FAILED (" + e.getClass().getSimpleName() + "): " + e.getMessage());
                            System.err.println("SQL: " + s.substring(0, Math.min(120, s.length())));
                        }
                    }
                }
                System.out.println("DONE! Total: " + total + ", OK: " + ok);
            }
        }
    }
}
