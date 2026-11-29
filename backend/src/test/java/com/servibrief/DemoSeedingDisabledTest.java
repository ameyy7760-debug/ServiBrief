package com.servibrief;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:servibrief-no-demo;DB_CLOSE_DELAY=-1")
class DemoSeedingDisabledTest {
    @Autowired UserRepository users;

    @Test
    void doesNotCreateDefaultOwnerWithoutExplicitDemoProfile() {
        assertTrue(users.findByEmailIgnoreCase("admin@servibrief.com").isEmpty());
    }
}
