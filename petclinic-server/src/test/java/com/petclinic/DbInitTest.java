package com.petclinic;

import org.junit.jupiter.api.Test;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;

public class DbInitTest {
    @Test
    public void testInit() throws Exception {
        Class.forName("org.h2.Driver");
        try (Connection conn = DriverManager.getConnection("jdbc:h2:file:./data/petclinic_db;MODE=MySQL;DATABASE_TO_LOWER=TRUE;CASE_INSENSITIVE_IDENTIFIERS=TRUE", "sa", "")) {
            InputStream in = getClass().getResourceAsStream("/db/schema-h2.sql");
            if (in == null) {
                System.err.println("schema-h2.sql not found in classpath!");
                return;
            }
            String sql = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            String[] stmts = sql.split(";");
            try (Statement st = conn.createStatement()) {
                int count = 0;
                int success = 0;
                for (String s : stmts) {
                    s = s.trim();
                    if (!s.isEmpty()) {
                        count++;
                        try {
                            st.execute(s);
                            success++;
                        } catch (Exception e) {
                            System.err.println("FAILED SQL: " + s.substring(0, Math.min(80, s.length())));
                            System.err.println("ERROR: " + e.getMessage());
                        }
                    }
                }
                System.out.println("EXECUTED " + count + " STATEMENTS, SUCCESS: " + success);
            }
        }
    }
}
