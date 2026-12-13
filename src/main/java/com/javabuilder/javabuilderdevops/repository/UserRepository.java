package com.javabuilder.javabuilderdevops.repository;

import com.javabuilder.javabuilderdevops.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, String>, JpaSpecificationExecutor<User> {

    Optional<User> findByEmail(String email);

    @Query("SELECT u.id FROM User u")
    Page<String> findAllUserIds(Pageable pageable);

    @Query("SELECT DISTINCT u FROM User u LEFT JOIN FETCH u.userHasRoles uhr LEFT JOIN FETCH uhr.role WHERE u.id IN :ids")
    List<User> findAllByIdInIncludingRoles(List<String> ids);

    @Query("SELECT u FROM User u LEFT JOIN FETCH u.userHasRoles uhr LEFT JOIN FETCH uhr.role WHERE u.id = :id")
    Optional<User> findByIdIncludingRoles(String id);
}
