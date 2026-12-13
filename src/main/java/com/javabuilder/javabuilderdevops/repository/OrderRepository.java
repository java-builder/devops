package com.javabuilder.javabuilderdevops.repository;

import com.javabuilder.javabuilderdevops.entity.Order;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Order, String> {

    @Query("SELECT o.id FROM Order o")
    Page<String> findAllOrderIds(Pageable pageable);

    @Query("SELECT o.id FROM Order o WHERE o.user.id = :userId")
    Page<String> findOrderIdsByUserId(String userId, Pageable pageable);

    @Query("SELECT DISTINCT o FROM Order o " +
            "LEFT JOIN FETCH o.orderItems oi " +
            "LEFT JOIN FETCH oi.product " +
            "LEFT JOIN FETCH o.user " +
            "WHERE o.id IN :ids")
    List<Order> findAllByIdInIncludingItems(List<String> ids);

    @Query("SELECT o FROM Order o " +
            "LEFT JOIN FETCH o.orderItems oi " +
            "LEFT JOIN FETCH oi.product " +
            "LEFT JOIN FETCH o.user " +
            "WHERE o.id = :id")
    Optional<Order> findByIdIncludingItems(String id);

    @Query("SELECT o FROM Order o " +
            "LEFT JOIN FETCH o.orderItems oi " +
            "LEFT JOIN FETCH oi.product " +
            "LEFT JOIN FETCH o.user " +
            "WHERE o.orderCode = :orderCode")
    Optional<Order> findByOrderCodeIncludingItems(String orderCode);
}
