package com.auth.backend.repository;

import com.auth.backend.entity.Order;
import com.auth.backend.entity.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {
    Optional<Order> findByOrderNumber(String orderNumber);
    Page<Order> findAllByOrderByCreatedAtDesc(Pageable pageable);
    Page<Order> findByStatusOrderByCreatedAtDesc(OrderStatus status, Pageable pageable);
    List<Order> findTop5ByOrderByCreatedAtDesc();
    List<Order> findByUserIdOrderByCreatedAtDesc(Long userId);

    @Query("SELECT COUNT(o) > 0 FROM Order o JOIN o.items i " +
           "WHERE o.userId = :userId AND i.toyId = :toyId " +
           "AND o.status <> com.auth.backend.entity.OrderStatus.CANCELLED " +
           "AND o.status <> com.auth.backend.entity.OrderStatus.REFUNDED " +
           "AND (o.paymentStatus = 'PAID' OR o.status = com.auth.backend.entity.OrderStatus.DELIVERED)")
    boolean hasVerifiedPurchase(@Param("userId") Long userId, @Param("toyId") Long toyId);
}
