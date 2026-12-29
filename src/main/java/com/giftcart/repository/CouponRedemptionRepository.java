package com.giftcart.repository;

import com.giftcart.model.CouponRedemption;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CouponRedemptionRepository extends JpaRepository<CouponRedemption, Long> {
    List<CouponRedemption> findAllByOrderByRedeemedAtDesc();
    List<CouponRedemption> findByCouponIdOrderByRedeemedAtDesc(Long couponId);
    List<CouponRedemption> findByUserIdOrderByRedeemedAtDesc(Long userId);
    long countByCouponId(Long couponId);
    long countByCouponIdAndUserId(Long couponId, Long userId);
}
