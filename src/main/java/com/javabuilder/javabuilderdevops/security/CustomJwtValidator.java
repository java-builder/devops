package com.javabuilder.javabuilderdevops.security;

import com.javabuilder.javabuilderdevops.common.TokenType;
import com.javabuilder.javabuilderdevops.exception.ErrorCode;
import com.javabuilder.javabuilderdevops.service.impl.JwtServiceImpl;
import org.jspecify.annotations.NonNull;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

public class CustomJwtValidator implements OAuth2TokenValidator<Jwt> {

    @Override
    @NonNull
    public OAuth2TokenValidatorResult validate(@NonNull Jwt jwt) {
        String tokenType = jwt.getClaimAsString(JwtServiceImpl.TOKEN_TYPE_CLAIM);
        if (!TokenType.ACCESS.name().equals(tokenType)) {
            ErrorCode errorCode = ErrorCode.UNAUTHORIZED;
            return OAuth2TokenValidatorResult.failure(new OAuth2Error(errorCode.name(), errorCode.getMessage(), null));
        }
        return OAuth2TokenValidatorResult.success();
    }
}
