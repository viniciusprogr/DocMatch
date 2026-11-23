package com.smarthealth.user.infrastructure.config;

import com.smarthealth.user.application.port.HistoryRepository;
import com.smarthealth.user.application.port.PasswordHasher;
import com.smarthealth.user.application.port.PreferencesRepository;
import com.smarthealth.user.application.port.TokenIssuer;
import com.smarthealth.user.application.port.UserRepository;
import com.smarthealth.user.application.usecase.AuthUseCases;
import com.smarthealth.user.application.usecase.ProfileUseCases;
import com.smarthealth.user.infrastructure.security.BCryptPasswordHasher;
import com.smarthealth.user.infrastructure.security.JwtProperties;
import com.smarthealth.user.infrastructure.security.JwtTokenIssuer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
@EnableConfigurationProperties(JwtProperties.class)
public class UserConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    public PasswordHasher passwordHasher(@Value("${security.password.bcrypt-strength:12}") int strength) {
        return new BCryptPasswordHasher(strength);
    }

    @Bean
    public TokenIssuer tokenIssuer(JwtProperties properties, Clock clock) {
        return new JwtTokenIssuer(properties, clock);
    }

    @Bean
    public ProfileUseCases profileUseCases(UserRepository users, PreferencesRepository preferences,
                                           HistoryRepository history) {
        return new ProfileUseCases(users, preferences, history);
    }

    @Bean
    public AuthUseCases authUseCases(UserRepository users, PasswordHasher passwordHasher, TokenIssuer tokenIssuer) {
        return new AuthUseCases(users, passwordHasher, tokenIssuer);
    }
}
