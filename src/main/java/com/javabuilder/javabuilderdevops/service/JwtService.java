package com.javabuilder.javabuilderdevops.service;

import com.javabuilder.javabuilderdevops.common.TokenType;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jwt.JWTClaimsSet;

import java.text.ParseException;
import java.util.List;
import java.util.Set;

public interface JwtService {

    String generateAccessToken(String userId, Set<String> roles);

    String generateRefreshToken(String userId);

    JWTClaimsSet validateToken(String token, TokenType tokenType) throws ParseException, JOSEException;
}
