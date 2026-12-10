package com.foundhive;

import com.foundhive.support.RecordingEmailSender;
import com.foundhive.support.RecordingPushSender;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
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
     * Lesson 9: a real SeaweedFS for photos. There's no ready-made @ServiceConnection for it, so we
     * start a plain ("generic") container and hand its address to Spring ourselves.
     */
    @Bean
    GenericContainer<?> seaweedfsContainer() {
        return new GenericContainer<>(DockerImageName.parse("chrislusf/seaweedfs:4.54"))
                .withCommand("server", "-s3", "-dir=/data", "-master.telemetry=false")
                .withEnv("AWS_ACCESS_KEY_ID", "test-access")
                .withEnv("AWS_SECRET_ACCESS_KEY", "test-secret-key")
                .withExposedPorts(8333)
                // Ready once it answers web requests at all (403 "who are you?" counts).
                .waitingFor(Wait.forHttp("/").forPort(8333).forStatusCodeMatching(code -> code < 500));
    }

    @Bean
    DynamicPropertyRegistrar storageProperties(@Qualifier("seaweedfsContainer") GenericContainer<?> seaweedfsContainer) {
        return registry -> {
            registry.add("foundhive.storage.endpoint",
                    () -> "http://" + seaweedfsContainer.getHost() + ":" + seaweedfsContainer.getMappedPort(8333));
            registry.add("foundhive.storage.access-key", () -> "test-access");
            registry.add("foundhive.storage.secret-key", () -> "test-secret-key");
        };
    }

    /** Lesson 13: a real Redis for the rate limits. */
    @Bean
    GenericContainer<?> redisContainer() {
        return new GenericContainer<>(DockerImageName.parse("redis:8.2-alpine")).withExposedPorts(6379);
    }

    @Bean
    DynamicPropertyRegistrar redisProperties(@Qualifier("redisContainer") GenericContainer<?> redisContainer) {
        return registry -> registry.add("foundhive.rate-limits.redis-url",
                () -> "redis://" + redisContainer.getHost() + ":" + redisContainer.getMappedPort(6379));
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

    /** Lesson 18: notifications go nowhere in tests. The pretend sender just remembers them. */
    @Bean
    @Primary
    RecordingPushSender recordingPushSender() {
        return new RecordingPushSender();
    }
}
