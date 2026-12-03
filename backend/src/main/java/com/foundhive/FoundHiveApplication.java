package com.foundhive;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Entry point of the FoundHive API.
 *
 * <p>{@code @SpringBootApplication} turns on component scanning for this package and
 * everything below it, so every {@code @RestController}, {@code @Service} and
 * {@code @Configuration} class in {@code com.foundhive.*} is found automatically.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class FoundHiveApplication {

    public static void main(String[] args) {
        SpringApplication.run(FoundHiveApplication.class, args);
    }
}
