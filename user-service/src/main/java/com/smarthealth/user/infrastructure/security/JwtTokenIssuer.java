package com.smarthealth.user.infrastructure.security;

import com.smarthealth.user.application.port.TokenIssuer;
import com.smarthealth.user.domain.entity.User;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.Date;

/** Emite tokens HS256 validados pelo API Gateway. O subject é o id do usuário. */
public class JwtTokenIssuer implements TokenIssuer {

    private final SecretKey key;
    private final JwtProperties properties;
    private final Clock clock;

    public JwtTokenIssuer(JwtProperties properties, Clock clock) {
        this.key = Keys.hmacShaKeyFor(properties.secret().getBytes(StandardCharsets.UTF_8));
        this.properties = properties;
        this.clock = clock;
    }

    @Override
    public IssuedToken issue(User user) {
        Instant now = clock.instant();
        String token = Jwts.builder()
                .subject(user.id().toString())
                .issuer(properties.issuer())
                .claim("name", user.name())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(properties.expirationSeconds())))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
        return new IssuedToken(token, properties.expirationSeconds());
    }
}
