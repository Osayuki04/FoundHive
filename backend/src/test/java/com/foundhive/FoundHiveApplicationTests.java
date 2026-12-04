package com.foundhive;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class FoundHiveApplicationTests {

    @Test
    void applicationStarts() {
        // Passes if Spring can build every bean, Flyway can run every migration,
        // and Hibernate agrees that the tables match the entity classes.
    }
}
