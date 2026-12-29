package com.giftcart.service;

import com.giftcart.dto.CouponForm;
import com.giftcart.model.*;
import com.giftcart.repository.CategoryRepository;
import com.giftcart.repository.CouponRepository;
import com.giftcart.repository.SavedCouponRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class CouponService {

    private final CouponRepository couponRepository;
    private final CategoryRepository categoryRepository;
    private final SavedCouponRepository savedCouponRepository;

    @Value("${giftcart.coupon.expiry-alert-days:5}")
    private int expiryAlertDays;

    public CouponService(CouponRepository couponRepository,
                         CategoryRepository categoryRepository,
                         SavedCouponRepository savedCouponRepository) {
        this.couponRepository = couponRepository;
        this.categoryRepository = categoryRepository;
        this.savedCouponRepository = savedCouponRepository;
    }

    /**
     * Automatically marks expired coupons every hour and on demand.
     */
    @Scheduled(cron = "0 0 * * * *")
    @Transactional
    public int syncExpiredCoupons() {
        List<Coupon> overdue = couponRepository.findActiveExpiredCoupons(LocalDate.now());
        if (!overdue.isEmpty()) {
            for (Coupon coupon : overdue) {
                coupon.setStatus(CouponStatus.EXPIRED);
            }
            couponRepository.saveAll(overdue);
        }
        return overdue.size();
    }

    @Transactional
    public List<Coupon> getAllActiveVerifiedCoupons() {
        syncExpiredCoupons();
        return couponRepository.findByStatusAndVerifiedTrueOrderByExpiryDateAsc(CouponStatus.ACTIVE);
    }

    @Transactional
    public List<Coupon> getAllCouponsForAdmin() {
        syncExpiredCoupons();
        return couponRepository.findAllByOrderByCreatedAtDesc();
    }

    public Coupon getCouponById(Long id) {
        return couponRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Coupon not found with ID: " + id));
    }

    @Transactional
    public Coupon createOrUpdateCoupon(CouponForm form) {
        if (form.getExpiryDate().isBefore(form.getStartDate())) {
            throw new IllegalArgumentException("Expiry date cannot be earlier than start date.");
        }
        String normalizedCode = form.getCode().trim().toUpperCase();

        Coupon coupon;
        if (form.getId() != null) {
            coupon = getCouponById(form.getId());
            if (!coupon.getCode().equalsIgnoreCase(normalizedCode)
                    && couponRepository.existsByCodeIgnoreCase(normalizedCode)) {
                throw new IllegalArgumentException("Coupon code '" + normalizedCode + "' already exists.");
            }
        } else {
            if (couponRepository.existsByCodeIgnoreCase(normalizedCode)) {
                throw new IllegalArgumentException("Coupon code '" + normalizedCode + "' already exists.");
            }
            coupon = new Coupon();
        }

        if (form.getDiscountType() == DiscountType.PERCENTAGE) {
            if (form.getDiscountPercentage() == null || form.getDiscountPercentage().compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException("Please enter a valid discount percentage greater than 0.");
            }
            coupon.setDiscountPercentage(form.getDiscountPercentage());
            coupon.setFlatDiscountAmount(BigDecimal.ZERO);
        } else {
            if (form.getFlatDiscountAmount() == null || form.getFlatDiscountAmount().compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException("Please enter a valid flat discount amount greater than 0.");
            }
            coupon.setFlatDiscountAmount(form.getFlatDiscountAmount());
            coupon.setDiscountPercentage(BigDecimal.ZERO);
        }

        coupon.setCode(normalizedCode);
        coupon.setName(form.getName().trim());
        coupon.setDescription(form.getDescription() != null ? form.getDescription().trim() : null);
        coupon.setDiscountType(form.getDiscountType());
        coupon.setMaxDiscountAmount(form.getMaxDiscountAmount());
        coupon.setMinPurchaseAmount(form.getMinPurchaseAmount() != null ? form.getMinPurchaseAmount() : BigDecimal.ZERO);

        if (form.getApplicableCategoryId() != null) {
            Category cat = categoryRepository.findById(form.getApplicableCategoryId())
                    .orElseThrow(() -> new IllegalArgumentException("Category not found."));
            coupon.setApplicableCategory(cat);
        } else {
            coupon.setApplicableCategory(null);
        }

        coupon.setStartDate(form.getStartDate());
        coupon.setExpiryDate(form.getExpiryDate());
        coupon.setUsageLimit(form.getUsageLimit());
        coupon.setVerified(form.isVerified());

        if (form.getExpiryDate().isBefore(LocalDate.now())) {
            coupon.setStatus(CouponStatus.EXPIRED);
        } else {
            coupon.setStatus(form.getStatus() != null ? form.getStatus() : CouponStatus.ACTIVE);
        }

        return couponRepository.save(coupon);
    }

    @Transactional
    public void verifyCoupon(Long id) {
        Coupon coupon = getCouponById(id);
        coupon.setVerified(true);
        if (!coupon.isExpiredByDate() && coupon.getStatus() == CouponStatus.INACTIVE) {
            coupon.setStatus(CouponStatus.ACTIVE);
        }
        couponRepository.save(coupon);
    }

    @Transactional
    public void toggleCouponStatus(Long id) {
        Coupon coupon = getCouponById(id);
        if (coupon.isExpiredByDate()) {
            coupon.setStatus(CouponStatus.EXPIRED);
        } else if (coupon.getStatus() == CouponStatus.ACTIVE) {
            coupon.setStatus(CouponStatus.INACTIVE);
        } else {
            coupon.setStatus(CouponStatus.ACTIVE);
        }
        couponRepository.save(coupon);
    }

    @Transactional
    public void deleteCoupon(Long id) {
        Coupon coupon = getCouponById(id);
        savedCouponRepository.deleteByCouponId(coupon.getId());
        couponRepository.delete(coupon);
    }

    @Transactional
    public int deleteAllExpiredCoupons() {
        syncExpiredCoupons();
        List<Coupon> expired = couponRepository.findByStatusOrderByExpiryDateAsc(CouponStatus.EXPIRED);
        int deleted = 0;
        for (Coupon c : expired) {
            try {
                savedCouponRepository.deleteByCouponId(c.getId());
                couponRepository.delete(c);
                deleted++;
            } catch (Exception ignored) {
                // Keep coupons referenced by past order/redemption history if FK restricts
            }
        }
        return deleted;
    }

    @Transactional
    public void saveCouponForUser(User user, Long couponId) {
        Coupon coupon = getCouponById(couponId);
        if (!savedCouponRepository.existsByUserIdAndCouponId(user.getId(), coupon.getId())) {
            savedCouponRepository.save(new SavedCoupon(user, coupon));
        }
    }

    @Transactional
    public void unsaveCouponForUser(Long userId, Long couponId) {
        savedCouponRepository.deleteByUserIdAndCouponId(userId, couponId);
    }

    @Transactional
    public List<SavedCoupon> getSavedCoupons(Long userId) {
        syncExpiredCoupons();
        return savedCouponRepository.findByUserIdOrderBySavedAtDesc(userId);
    }

    public Set<Long> getSavedCouponIds(Long userId) {
        return savedCouponRepository.findByUserIdOrderBySavedAtDesc(userId).stream()
                .map(sc -> sc.getCoupon().getId())
                .collect(Collectors.toSet());
    }

    @Transactional
    public List<SavedCoupon> getExpiringSoonSavedCoupons(Long userId) {
        return getSavedCoupons(userId).stream()
                .filter(sc -> sc.getCoupon().getStatus() == CouponStatus.ACTIVE
                        && sc.getCoupon().isExpiringSoon(expiryAlertDays))
                .collect(Collectors.toList());
    }

    @Transactional
    public List<Coupon> getExpiringSoonPublicCoupons() {
        syncExpiredCoupons();
        LocalDate today = LocalDate.now();
        return couponRepository.findExpiringSoonCoupons(today, today.plusDays(expiryAlertDays));
    }

    public int getExpiryAlertDays() {
        return expiryAlertDays;
    }
}
