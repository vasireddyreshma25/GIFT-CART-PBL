package com.giftcart.repository;

import com.giftcart.model.SavedCoupon;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SavedCouponRepository extends JpaRepository<SavedCoupon, Long> {
    List<SavedCoupon> findByUserIdOrderBySavedAtDesc(Long userId);
    Optional<SavedCoupon> findByUserIdAndCouponId(Long userId, Long couponId);
    boolean existsByUserIdAndCouponId(Long userId, Long couponId);
    void deleteByUserIdAndCouponId(Long userId, Long couponId);
    void deleteByCouponId(Long couponId);
}
