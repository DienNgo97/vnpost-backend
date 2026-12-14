package vn.vnpost.map.common.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.security.SignatureException;

class JwtServiceTest {

    private static AppSecurityProperties.Jwt props(byte fill) {
        AppSecurityProperties.Jwt jwt = new AppSecurityProperties.Jwt();
        byte[] key = new byte[32];
        java.util.Arrays.fill(key, fill);
        jwt.setSecret(Base64.getEncoder().encodeToString(key));
        return jwt;
    }

    @Test
    void issuedTokenVerifiesWithSubjectAndRoles() {
        JwtService service = new JwtService(props((byte) 1));
        String token = service.issueAccessToken("user-42", List.of(Role.REVIEWER, Role.QA));

        JwtService.VerifiedToken verified = service.verify(token);

        assertThat(verified.subject()).isEqualTo("user-42");
        assertThat(verified.roles()).isEqualTo(Set.of(Role.REVIEWER, Role.QA));
    }

    @Test
    void tokenSignedWithAnotherKeyIsRejected() {
        String token = new JwtService(props((byte) 1)).issueAccessToken("u", List.of(Role.USER));

        assertThatThrownBy(() -> new JwtService(props((byte) 2)).verify(token))
                .isInstanceOf(SignatureException.class);
    }

    @Test
    void expiredTokenIsRejected() {
        Instant issued = Instant.parse("2026-01-01T00:00:00Z");
        AppSecurityProperties.Jwt p = props((byte) 1);
        String token = new JwtService(p, Clock.fixed(issued, ZoneOffset.UTC)).issueAccessToken("u", List.of());

        JwtService later = new JwtService(p, Clock.fixed(issued.plus(Duration.ofMinutes(16)), ZoneOffset.UTC));

        assertThatThrownBy(() -> later.verify(token)).isInstanceOf(ExpiredJwtException.class);
    }

    @Test
    void missingSecretFailsFast() {
        assertThatThrownBy(() -> new JwtService(new AppSecurityProperties.Jwt()))
                .isInstanceOf(IllegalStateException.class);
    }
}
