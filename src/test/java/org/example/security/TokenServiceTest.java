package org.example.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import javax.crypto.SecretKey;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TokenServiceTest {

    @Test
    void issuesAndDecodesJwtWithRolesClaim() {
        JwtProperties props = new JwtProperties("test-signing-secret-0123456789abcdef", 900);
        JwtConfig config = new JwtConfig();
        SecretKey key = config.jwtSigningKey(props);
        TokenService service = new TokenService(config.jwtEncoder(key), props);

        var auth = new UsernamePasswordAuthenticationToken(
                "alice", "pw", List.of(new SimpleGrantedAuthority("ROLE_USER"))
        );
        TokenService.IssuedToken issued = service.issue(auth);

        Jwt decoded = config.jwtDecoder(key).decode(issued.value());
        assertEquals("alice", decoded.getSubject());
        assertEquals(List.of("USER"), decoded.getClaimAsStringList("roles"));
        assertEquals(900, issued.expiresInSeconds());
    }
}
