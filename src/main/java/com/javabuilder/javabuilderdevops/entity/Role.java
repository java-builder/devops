package com.javabuilder.javabuilderdevops.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "roles")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Role extends AbstractEntity{

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(unique = true, nullable = false)
    private String name;

    private String description;

    @OneToMany(mappedBy = "role", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @Builder.Default
    private List<RoleHasPermission> roleHasPermissions = new ArrayList<>();

    public void addPermission(Permission permission) {
        RoleHasPermission roleHasPermission = RoleHasPermission.builder()
                .role(this)
                .permission(permission)
                .build();
        this.roleHasPermissions.add(roleHasPermission);
    }

}
