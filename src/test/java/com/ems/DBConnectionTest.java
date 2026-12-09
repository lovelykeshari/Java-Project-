package com.ems;

import com.ems.util.DBConnection;
import com.ems.util.PasswordUtil;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DBConnectionTest {

    @Test
    void passwordHashingUsesSaltedPbkdf2() {
        String h1 = PasswordUtil.hash("DemoPass123!");
        String h2 = PasswordUtil.hash("DemoPass123!");
        assertTrue(h1.startsWith("pbkdf2$600000$"));
        assertNotEquals(h1, h2, "Salts must differ across hashes");
        assertTrue(PasswordUtil.verify("DemoPass123!", h1));
        assertFalse(PasswordUtil.verify("wrong", h1));
    }

    @Test
    void testConnectionDoesNotFakeSuccessWithoutValidCredentials() {
        String configuredUser = System.getenv("EMS_DB_USER");
        DBConnection.ConnectionStatus status = DBConnection.testConnection();
        assertNotNull(status);
        if (configuredUser == null || configuredUser.isBlank()) {
            assertFalse(status.connected(), "Must not report connected when DB credentials are not configured");
        }
    }
}
