package com.intellihire.security;

import com.intellihire.config.JwtProperties;
import com.intellihire.user.entity.AccountStatus;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class JwtTokenProviderTest {

    private static final String TEST_SECRET =
            "dGVzdC1vbmx5LWludGVsbGloaXJlLTI1Ni1iaXQtc2VjcmV0LWtleS1mb3ItdW5pdC10ZXN0cw==";

    @Test
    void generatesAndValidatesAccessToken() {
        JwtProperties props = new JwtProperties(TEST_SECRET, 900_000L, 604_800_000L, "intellihire-test");
        JwtTokenProvider provider = new JwtTokenProvider(props);

        UserPrincipal principal = new UserPrincipal(
                42L,
                "candidate@example.com",
                "hashed",
                "Aarav Kumar",
                AccountStatus.ACTIVE,
                List.of(new SimpleGrantedAuthority("ROLE_CANDIDATE"))
        );

        String token = provider.generateAccessToken(principal);

        assertThat(provider.isTokenValid(token)).isTrue();
        assertThat(provider.extractEmail(token)).isEqualTo("candidate@example.com");
    }

    @Test
    void rejectsTamperedOrExpiredTokens() {
        JwtProperties validProps = new JwtProperties(TEST_SECRET, 900_000L, 604_800_000L, "intellihire-test");
        JwtTokenProvider provider = new JwtTokenProvider(validProps);

        UserPrincipal principal = new UserPrincipal(
                1L,
                "user@example.com",
                "hashed",
                "User",
                AccountStatus.ACTIVE,
                List.of(new SimpleGrantedAuthority("ROLE_CANDIDATE"))
        );

        String validToken = provider.generateAccessToken(principal);
        assertThat(provider.isTokenValid(validToken + "tampered")).isFalse();

        JwtProperties expiredProps = new JwtProperties(TEST_SECRET, -10_000L, 604_800_000L, "intellihire-test");
        JwtTokenProvider expiredProvider = new JwtTokenProvider(expiredProps);
        String expiredToken = expiredProvider.generateAccessToken(principal);

        assertThat(provider.isTokenValid(expiredToken)).isFalse();
    }
}
