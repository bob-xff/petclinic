package com.petclinic;

import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.*;

public class DbInitTest {

    @Test
    public void testInit() throws Exception {
        Class.forName("org.h2.Driver");
        try (Connection conn = DriverManager.getConnection(
                "jdbc:h2:mem:petclinic_init_test;MODE=MySQL;DATABASE_TO_LOWER=TRUE;CASE_INSENSITIVE_IDENTIFIERS=TRUE",
                "sa", "")) {
            InputStream in = getClass().getResourceAsStream("/db/schema-h2.sql");
            assertNotNull(in, "schema-h2.sql must exist in classpath");

            String sql = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            String[] stmts = sql.split(";");
            int count = 0;
            int success = 0;

            try (Statement st = conn.createStatement()) {
                for (String s : stmts) {
                    s = s.trim();
                    if (!s.isEmpty()) {
                        count++;
                        st.execute(s);
                        success++;
                    }
                }
                assertTrue(count > 20, "Should execute at least 20 DDL/DML statements");
                assertEquals(count, success, "All schema-h2.sql statements must succeed");

                try (ResultSet rsUsers = st.executeQuery("SELECT COUNT(*) FROM sys_user")) {
                    assertTrue(rsUsers.next());
                    assertTrue(rsUsers.getInt(1) >= 6, "Should seed at least 6 sys_user rows");
                }
                try (ResultSet rsDepts = st.executeQuery("SELECT COUNT(*) FROM clinic_dept")) {
                    assertTrue(rsDepts.next());
                    assertTrue(rsDepts.getInt(1) >= 3, "Should seed at least 3 clinic_dept rows");
                }
            }
        }
    }
}
