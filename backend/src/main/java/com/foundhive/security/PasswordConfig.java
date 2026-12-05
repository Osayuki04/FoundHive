package com.foundhive.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * The one password hasher the whole app uses.
 */
@Configuration
public class PasswordConfig {

    /**
     * BCrypt with strength 12: each hash takes a few hundred milliseconds on purpose. That's
     * nothing for one login, but makes guessing millions of passwords far too slow.
     * (The tests use a lower strength, so they don't spend minutes hashing.)
     */
    @Bean
    public PasswordEncoder passwordEncoder(@Value("${foundhive.security.bcrypt-strength:12}") int strength) {
        return new BCryptPasswordEncoder(strength);
    }
}
