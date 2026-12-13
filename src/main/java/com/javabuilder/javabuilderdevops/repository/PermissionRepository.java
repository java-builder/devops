package com.javabuilder.javabuilderdevops.repository;

import com.javabuilder.javabuilderdevops.entity.Permission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PermissionRepository extends JpaRepository<Permission, String> {

    List<Permission> findAllByCodeIn(List<String> permissionCodes);
}
