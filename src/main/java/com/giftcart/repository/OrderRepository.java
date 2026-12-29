package com.giftcart.repository;

import com.giftcart.model.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {
    List<Order> findByUserIdOrderByCreatedAtDesc(Long userId);
    Optional<Order> findByIdAndUserId(Long id, Long userId);
    List<Order> findTop10ByOrderByCreatedAtDesc();
    List<Order> findAllByOrderByCreatedAtDesc();

    @Query("SELECT COALESCE(SUM(o.discountAmount), 0) FROM Order o WHERE o.user.id = :userId")
    BigDecimal sumTotalDiscountByUserId(@Param("userId") Long userId);

    @Query("SELECT COALESCE(SUM(o.finalAmount), 0) FROM Order o")
    BigDecimal sumTotalRevenue();

    @Query("SELECT COALESCE(SUM(o.discountAmount), 0) FROM Order o")
    BigDecimal sumTotalDiscountAll();
}
