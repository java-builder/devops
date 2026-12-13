package com.javabuilder.javabuilderdevops.repository;

import com.javabuilder.javabuilderdevops.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RoleRepository extends JpaRepository<Role, String> {

    Optional<Role> findByName(String name);

    List<Role> findAllByNameIn(List<String> names);

    @Query("SELECT r FROM Role r LEFT JOIN FETCH r.roleHasPermissions rhp LEFT JOIN FETCH rhp.permission p")
    List<Role> findAllIncludingPermissions();

    @Query("SELECT r FROM Role r " +
            "LEFT JOIN FETCH r.roleHasPermissions rhp " +
            "LEFT JOIN FETCH rhp.permission p WHERE r.name IN :roleNames")
    List<Role> findPermissionByRoleNames(List<String> roleNames);

}
