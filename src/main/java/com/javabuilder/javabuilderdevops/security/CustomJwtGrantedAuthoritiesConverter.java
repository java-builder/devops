package com.javabuilder.javabuilderdevops.security;

import com.javabuilder.javabuilderdevops.dto.response.RoleDetailResponse;
import com.javabuilder.javabuilderdevops.service.RoleService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j(topic = "JWT-AUTHORITIES")
public class CustomJwtGrantedAuthoritiesConverter implements Converter<Jwt, Collection<GrantedAuthority>> {

    private final RoleService roleService;

    @Override
    public Collection<GrantedAuthority> convert(@NonNull Jwt source) {
        String userId = source.getSubject();
        List<String> roles = extractRoles(source.getClaim("roles")); // USER, ADMIN

        List<RoleDetailResponse> permissionByRoleNames = roleService.getPermissionByRoleNames(roles);

        List<GrantedAuthority> grantedAuthorities = new ArrayList<>();

        permissionByRoleNames.forEach(role -> {
            grantedAuthorities.add(new SimpleGrantedAuthority("ROLE_" + role.getName()));
            if (role.getPermissions() != null && !role.getPermissions().isEmpty()) {
                role.getPermissions().forEach(permission -> grantedAuthorities
                        .add(new SimpleGrantedAuthority(permission)));
            }
        });

        log.info("Resolved authorities for userId={} | roles={} | authorities={}",
                userId,
                roles,
                grantedAuthorities.stream().map(GrantedAuthority::getAuthority).toList());

        return grantedAuthorities;
    }

    private List<String> extractRoles(Object rolesClaim) {
        if (rolesClaim instanceof List<?> list) {
            return list.stream().map(String::valueOf).toList();
        }
        return List.of();
    }
}
