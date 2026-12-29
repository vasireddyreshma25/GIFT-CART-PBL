package com.giftcart.repository;

import com.giftcart.model.Coupon;
import com.giftcart.model.CouponStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface CouponRepository extends JpaRepository<Coupon, Long> {
    Optional<Coupon> findByCodeIgnoreCase(String code);
    boolean existsByCodeIgnoreCase(String code);
    List<Coupon> findAllByOrderByCreatedAtDesc();
    List<Coupon> findByStatusOrderByExpiryDateAsc(CouponStatus status);
    List<Coupon> findByStatusAndVerifiedTrueOrderByExpiryDateAsc(CouponStatus status);
    long countByStatus(CouponStatus status);

    @Query("SELECT c FROM Coupon c WHERE c.status = 'ACTIVE' AND c.expiryDate < :today")
    List<Coupon> findActiveExpiredCoupons(@Param("today") LocalDate today);

    @Query("SELECT c FROM Coupon c WHERE c.status = 'ACTIVE' AND c.verified = true " +
           "AND c.expiryDate >= :today AND c.expiryDate <= :threshold ORDER BY c.expiryDate ASC")
    List<Coupon> findExpiringSoonCoupons(@Param("today") LocalDate today, @Param("threshold") LocalDate threshold);
}
