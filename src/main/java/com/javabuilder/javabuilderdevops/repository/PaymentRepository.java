package com.javabuilder.javabuilderdevops.repository;

import com.javabuilder.javabuilderdevops.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, String> {

    Optional<Payment> findByGatewayTransactionId(String gatewayTransactionId);

    List<Payment> findAllByOrderId(String orderId);
}
