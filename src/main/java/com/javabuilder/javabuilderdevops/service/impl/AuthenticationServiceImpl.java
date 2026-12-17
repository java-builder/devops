package com.javabuilder.javabuilderdevops.service.impl;

import com.javabuilder.javabuilderdevops.common.TokenType;
import com.javabuilder.javabuilderdevops.dto.request.AuthenticationRequest;
import com.javabuilder.javabuilderdevops.dto.response.AuthenticationResponse;
import com.javabuilder.javabuilderdevops.entity.RedisToken;
import com.javabuilder.javabuilderdevops.entity.User;
import com.javabuilder.javabuilderdevops.exception.AppException;
import com.javabuilder.javabuilderdevops.exception.ErrorCode;
import com.javabuilder.javabuilderdevops.repository.RedisTokenRepository;
import com.javabuilder.javabuilderdevops.repository.UserRepository;
import com.javabuilder.javabuilderdevops.service.AuthenticationService;
import com.javabuilder.javabuilderdevops.service.JwtService;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jwt.JWTClaimsSet;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;
import java.text.ParseException;
import java.util.Date;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j(topic = "AUTH-SERVICE")
public class AuthenticationServiceImpl implements AuthenticationService {

    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final RedisTokenRepository redisTokenRepository;
    private final UserRepository userRepository;

    @Override
    public AuthenticationResponse authenticate(AuthenticationRequest request) {
        log.info("Login attempt for email={}", request.email());
        UsernamePasswordAuthenticationToken authenticationToken =
                new UsernamePasswordAuthenticationToken(request.email(), request.password());

        Authentication authenticate = authenticationManager.authenticate(authenticationToken);
        User user = (User) authenticate.getPrincipal();

        Set<String> authorities = user.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());

        String accessToken = jwtService.generateAccessToken(user.getId(), authorities);
        String refreshToken = jwtService.generateRefreshToken(user.getId());

        log.info("Login successful: userId={}, email={}, roles={}", user.getId(), user.getEmail(), authorities);
        return AuthenticationResponse.builder()
                .userId(user.getId())
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .roles(authorities)
                .build();
    }

    @Override
    public AuthenticationResponse refreshToken(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            log.warn("Refresh token rejected: token is blank");
            throw new AppException(ErrorCode.REFRESH_TOKEN_IS_BLANK);
        }
        try {
            JWTClaimsSet claimsSet = jwtService.validateToken(refreshToken, TokenType.REFRESH);
            String jti = claimsSet.getJWTID();
            if (redisTokenRepository.existsById(jti)) {
                log.warn("Refresh token rejected: token already revoked, jti={}", jti);
                throw new AppException(ErrorCode.UNAUTHORIZED);
            }

            String userId = claimsSet.getSubject();
            User user = userRepository.findByIdIncludingRoles(userId)
                    .orElseThrow(() -> {
                        log.warn("Refresh token failed: user not found, userId={}", userId);
                        return new AppException(ErrorCode.USER_NOT_EXISTED);
                    });

            if (!user.isEnabled()) {
                log.warn("Refresh token rejected: user is disabled, userId={}", userId);
                throw new AppException(ErrorCode.UNAUTHORIZED);
            }

            Set<String> roles = user.getAuthorities().stream()
                    .map(GrantedAuthority::getAuthority)
                    .collect(Collectors.toSet());

            String accessToken = jwtService.generateAccessToken(userId, roles);

            log.info("Refreshed access token for userId={}, roles={}", userId, roles);
            return AuthenticationResponse.builder()
                    .userId(userId)
                    .accessToken(accessToken)
                    .refreshToken(refreshToken)
                    .roles(roles)
                    .build();

        } catch (ParseException | JOSEException e) {
            log.warn("Refresh token validation failed: {}", e.getMessage());
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
    }

    @Override
    public void logout(String refreshToken) throws ParseException, JOSEException {
        if (refreshToken == null || refreshToken.isBlank()) {
            return;
        }

        JWTClaimsSet claimsSet = jwtService.validateToken(refreshToken, TokenType.REFRESH);
        String userId = claimsSet.getSubject();
        String jti = claimsSet.getJWTID();

        Date now = new Date();
        Date expirationTime = claimsSet.getExpirationTime();

        long ttl = (expirationTime.getTime() - now.getTime()) / 1000;
        if (ttl <= 0) {
            return;
        }

        RedisToken token = RedisToken.builder()
                .jti(jti)
                .userId(userId)
                .ttl(ttl)
                .build();

        redisTokenRepository.save(token);
        log.info("Logged out user: {} (revoked refresh token jti: {})", userId, jti);
    }
}
