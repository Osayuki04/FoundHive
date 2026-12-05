package com.foundhive;

import com.foundhive.support.RecordingEmailSender;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Starts a real PostgreSQL 17 in Docker for the tests, and points Spring at it.
 * {@code @ServiceConnection} means we never write the test database's URL or password:
 * Spring reads them from the running container.
 *
 * <p>Also swaps the real email sender for {@link RecordingEmailSender}.
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgresContainer() {
        return new PostgreSQLContainer(DockerImageName.parse("postgres:17"));
    }

    /**
     * Lesson 5: in tests, emails go to a pretend sender we can read, instead of a real mail server.
     * {@code @Primary} means "use this one instead of the real one".
     */
    @Bean
    @Primary
    RecordingEmailSender recordingEmailSender() {
        return new RecordingEmailSender();
    }
}
