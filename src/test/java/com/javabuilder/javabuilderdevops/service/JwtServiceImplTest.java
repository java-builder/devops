package com.javabuilder.javabuilderdevops.service;

import com.javabuilder.javabuilderdevops.common.TokenType;
import com.javabuilder.javabuilderdevops.exception.AppException;
import com.javabuilder.javabuilderdevops.exception.ErrorCode;
import com.javabuilder.javabuilderdevops.service.impl.JwtServiceImpl;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceImplTest {

    private static final String SECRET = "test-secret-key-must-be-at-least-32-bytes-long-for-hs256";
    private JwtServiceImpl jwtService;

    @BeforeEach
    void setUp() {
        jwtService = new JwtServiceImpl();
        ReflectionTestUtils.setField(jwtService, "secretKey", SECRET);
        ReflectionTestUtils.setField(jwtService, "issuer", "javabuilder-devops-test");
        ReflectionTestUtils.setField(jwtService, "audience", "http://localhost:8080");
    }

    @Test
    @DisplayName("generateAccessToken and validateToken return valid claims with roles")
    void generateAndValidateAccessToken_success() throws Exception {
        String token = jwtService.generateAccessToken("user-123", Set.of("USER", "STAFF"));

        JWTClaimsSet claims = jwtService.validateToken(token, TokenType.ACCESS);

        assertThat(claims.getSubject()).isEqualTo("user-123");
        assertThat(claims.getIssuer()).isEqualTo("javabuilder-devops-test");
        assertThat(claims.getStringClaim(JwtServiceImpl.TOKEN_TYPE_CLAIM)).isEqualTo(TokenType.ACCESS.name());
        assertThat(claims.getStringListClaim("roles")).containsExactlyInAnyOrder("USER", "STAFF");
        assertThat(claims.getJWTID()).isNotBlank();
    }

    @Test
    @DisplayName("generateRefreshToken and validateToken succeed for REFRESH type")
    void generateAndValidateRefreshToken_success() throws Exception {
        String refreshToken = jwtService.generateRefreshToken("user-456");

        JWTClaimsSet claims = jwtService.validateToken(refreshToken, TokenType.REFRESH);

        assertThat(claims.getSubject()).isEqualTo("user-456");
        assertThat(claims.getStringClaim(JwtServiceImpl.TOKEN_TYPE_CLAIM)).isEqualTo(TokenType.REFRESH.name());
    }

    @Test
    @DisplayName("validateToken throws UNAUTHORIZED when token type does not match")
    void validateToken_wrongType_throwsUnauthorized() {
        String accessToken = jwtService.generateAccessToken("user-123", Set.of("USER"));

        assertThatThrownBy(() -> jwtService.validateToken(accessToken, TokenType.REFRESH))
                .isInstanceOf(AppException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.UNAUTHORIZED);
    }

    @Test
    @DisplayName("validateToken throws UNAUTHORIZED when signed with a different secret")
    void validateToken_invalidSignature_throwsUnauthorized() throws Exception {
        String wrongSecret = "another-secret-key-at-least-32-bytes-long-for-hs256-test";
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .subject("user-123")
                .claim(JwtServiceImpl.TOKEN_TYPE_CLAIM, TokenType.ACCESS.name())
                .expirationTime(Date.from(Instant.now().plus(1, ChronoUnit.HOURS)))
                .jwtID(UUID.randomUUID().toString())
                .build();
        SignedJWT signedJWT = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
        signedJWT.sign(new MACSigner(wrongSecret));

        assertThatThrownBy(() -> jwtService.validateToken(signedJWT.serialize(), TokenType.ACCESS))
                .isInstanceOf(AppException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.UNAUTHORIZED);
    }

    @Test
    @DisplayName("validateToken throws TOKEN_EXPIRED when token is expired")
    void validateToken_expired_throwsTokenExpired() throws Exception {
        JWTClaimsSet expiredClaims = new JWTClaimsSet.Builder()
                .subject("user-123")
                .claim(JwtServiceImpl.TOKEN_TYPE_CLAIM, TokenType.ACCESS.name())
                .issueTime(Date.from(Instant.now().minus(2, ChronoUnit.HOURS)))
                .expirationTime(Date.from(Instant.now().minus(1, ChronoUnit.HOURS)))
                .jwtID(UUID.randomUUID().toString())
                .build();
        SignedJWT signedJWT = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), expiredClaims);
        signedJWT.sign(new MACSigner(SECRET));

        assertThatThrownBy(() -> jwtService.validateToken(signedJWT.serialize(), TokenType.ACCESS))
                .isInstanceOf(AppException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.TOKEN_EXPIRED);
    }
}
