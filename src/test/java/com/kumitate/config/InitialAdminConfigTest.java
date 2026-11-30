package com.kumitate.config;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class InitialAdminConfigTest {
    @Test void requiresEightCharactersAndLimitsUtf8Bytes() {
        String value = UUID.randomUUID().toString();
        assertFalse(InitialAdminConfig.validPassword(value.substring(0, 7)));
        assertTrue(InitialAdminConfig.validPassword(value.substring(0, 8)));
        assertTrue(InitialAdminConfig.validPassword("界".repeat(24)));
        assertFalse(InitialAdminConfig.validPassword("界".repeat(25)));
    }
}
