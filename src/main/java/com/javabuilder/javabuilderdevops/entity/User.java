package com.javabuilder.javabuilderdevops.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.javabuilder.javabuilderdevops.common.UserStatus;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@NamedQuery(
        name = User.FIND_BY_EMAIL,
        query = "SELECT u FROM User u WHERE u.email = ?1")
public class User extends AbstractEntity implements UserDetails {

    public static final String FIND_BY_EMAIL =  "User.getByEmail";

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(unique = true, nullable = false)
    private String email;

    @JsonIgnore
    private String password;

    @Column(nullable = false)
    private String displayName;

    @Enumerated(EnumType.STRING)
    private UserStatus status;

    private String avatar;

    private LocalDateTime lastChangedPasswordAt;

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @Builder.Default
    private List<UserHasRole> userHasRoles = new ArrayList<>();

    public void addRole(Role role) {
        UserHasRole userHasRole = UserHasRole.builder()
                .user(this)
                .role(role)
                .build();
        this.userHasRoles.add(userHasRole);
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        List<Role> listRole = this.userHasRoles.stream().map(UserHasRole::getRole).toList();
        List<String> listRoleName = listRole.stream().map(Role::getName).toList();

        return listRoleName.stream().map(SimpleGrantedAuthority::new).toList();
    }

    @Override
    public String getUsername() {
        return this.email;
    }

    @Override
    public boolean isAccountNonExpired() {
        return UserDetails.super.isAccountNonExpired();
    }

    @Override
    public boolean isAccountNonLocked() {
        return UserDetails.super.isAccountNonLocked();
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return UserDetails.super.isCredentialsNonExpired();
    }

    @Override
    public boolean isEnabled() {
        return this.status == UserStatus.ACTIVE;
    }

}
