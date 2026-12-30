package org.escapekind;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/** Start the full Spring context with the in-memory test database. */
@SpringBootTest
@ActiveProfiles("test")
class EscapekindApplicationTests {

    @Test
    void contextLoads() {
        // Spring starts the application before invoking this method.
    }
}
