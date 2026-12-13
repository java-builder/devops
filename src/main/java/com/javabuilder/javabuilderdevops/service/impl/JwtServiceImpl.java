package com.javabuilder.javabuilderdevops.service.impl;

import com.javabuilder.javabuilderdevops.common.TokenType;
import com.javabuilder.javabuilderdevops.exception.AppException;
import com.javabuilder.javabuilderdevops.exception.ErrorCode;
import com.javabuilder.javabuilderdevops.service.JwtService;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.text.ParseException;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class JwtServiceImpl implements JwtService {

    public static final String TOKEN_TYPE_CLAIM = "token_type";

    @Value("${jwt.secret-key}")
    private String secretKey;

    @Value("${jwt.audience}")
    private String audience;

    @Value("${jwt.issuer}")
    private String issuer;

    @Override
    public String generateAccessToken(String userId, Set<String> roles) {
        JWSHeader header = new JWSHeader(JWSAlgorithm.HS256);

        Date issueTime = new Date();
        Date expirationTime = Date.from(issueTime.toInstant().plus(1, ChronoUnit.HOURS));

        JWTClaimsSet jwtClaimsSet = new JWTClaimsSet.Builder()
                .subject(userId)
                .audience(audience)
                .issuer(issuer)
                .issueTime(issueTime)
                .expirationTime(expirationTime)
                .claim("roles", roles)
                .claim(TOKEN_TYPE_CLAIM, TokenType.ACCESS.name())
                .jwtID(UUID.randomUUID().toString())
                .build();

        SignedJWT signedJWT = new SignedJWT(header, jwtClaimsSet);
        try {
            signedJWT.sign(new MACSigner(secretKey));
            return signedJWT.serialize();
        } catch (JOSEException _) {
            throw new AppException(ErrorCode.GENERATE_TOKEN_FAILED);
        }
    }

    @Override
    public String generateRefreshToken(String userId) {
        JWSHeader header = new JWSHeader(JWSAlgorithm.HS256);

        Date issueTime = new Date();
        Date expirationTime = Date.from(issueTime.toInstant().plus(14, ChronoUnit.DAYS));

        JWTClaimsSet jwtClaimsSet = new JWTClaimsSet.Builder()
                .subject(userId)
                .issuer(issuer)
                .issueTime(issueTime)
                .expirationTime(expirationTime)
                .claim(TOKEN_TYPE_CLAIM, TokenType.REFRESH.name())
                .jwtID(UUID.randomUUID().toString())
                .build();

        SignedJWT signedJWT = new SignedJWT(header, jwtClaimsSet);
        try {
            signedJWT.sign(new MACSigner(secretKey));
            return signedJWT.serialize();
        } catch (JOSEException _) {
            throw new AppException(ErrorCode.GENERATE_TOKEN_FAILED);
        }
    }

    @Override
    public JWTClaimsSet validateToken(String token, TokenType tokenType) throws ParseException, JOSEException {
        SignedJWT signedJWT = SignedJWT.parse(token);

        boolean isValid = signedJWT.verify(new MACVerifier(secretKey));
        if (!isValid) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }

        JWTClaimsSet claimsSet = signedJWT.getJWTClaimsSet();
        String claimTokenType = claimsSet.getStringClaim(TOKEN_TYPE_CLAIM);
        if (!tokenType.name().equals(claimTokenType)) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }

        Date expiredTime = claimsSet.getExpirationTime();
        if (expiredTime.before(new Date())) {
            throw new AppException(ErrorCode.TOKEN_EXPIRED);
        }

        return claimsSet;
    }
}
