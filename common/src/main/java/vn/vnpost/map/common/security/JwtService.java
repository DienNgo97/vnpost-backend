package vn.vnpost.map.common.security;

import java.time.Clock;
import java.time.Instant;
import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import javax.crypto.SecretKey;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

/** Issues and verifies HS256 access tokens for /api/** (Angular and Flutter clients). */
public class JwtService {

    private static final String ROLES_CLAIM = "roles";

    private final SecretKey key;
    private final AppSecurityProperties.Jwt props;
    private final Clock clock;

    public JwtService(AppSecurityProperties.Jwt props) {
        this(props, Clock.systemUTC());
    }

    JwtService(AppSecurityProperties.Jwt props, Clock clock) {
        if (props.getSecret() == null || props.getSecret().isBlank()) {
            throw new IllegalStateException("app.security.jwt.secret is not set (env APP_JWT_SECRET)");
        }
        this.key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(props.getSecret()));
        this.props = props;
        this.clock = clock;
    }

    public String issueAccessToken(String subject, Collection<Role> roles) {
        Instant now = clock.instant();
        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .issuer(props.getIssuer())
                .subject(subject)
                .claim(ROLES_CLAIM, roles.stream().map(Role::name).toList())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(props.getAccessTokenTtl())))
                .signWith(key)
                .compact();
    }

    /**
     * @throws JwtException when the token is malformed, expired, signed with another key
     *                      or issued by someone else
     */
    public VerifiedToken verify(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(key)
                .requireIssuer(props.getIssuer())
                .clock(() -> Date.from(clock.instant()))
                .build()
                .parseSignedClaims(token)
                .getPayload();
        List<?> raw = claims.get(ROLES_CLAIM, List.class);
        Set<Role> roles = raw == null ? Set.of()
                : raw.stream().map(String::valueOf).map(Role::valueOf).collect(java.util.stream.Collectors.toUnmodifiableSet());
        return new VerifiedToken(claims.getSubject(), roles, claims.getExpiration().toInstant());
    }

    public record VerifiedToken(String subject, Set<Role> roles, Instant expiresAt) {
    }
}
