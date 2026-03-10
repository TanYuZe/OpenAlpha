package com.openalpha;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class OpenAlphaApplicationTests {

    @Test
    void contextLoads() {
        // Verifies that the Spring application context loads without errors.
    }
}
