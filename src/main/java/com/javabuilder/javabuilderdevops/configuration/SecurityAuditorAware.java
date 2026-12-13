package com.javabuilder.javabuilderdevops.configuration;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.AuditorAware;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

@Configuration
public class SecurityAuditorAware implements AuditorAware<String> {

    @Override
    public Optional<String> getCurrentAuditor() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if(authentication == null)
            return Optional.of("System");

        if(authentication instanceof AnonymousAuthenticationToken) {
            return Optional.of("System (AnonymousUser)");
        }
        return Optional.ofNullable(authentication.getName());
    }
}
