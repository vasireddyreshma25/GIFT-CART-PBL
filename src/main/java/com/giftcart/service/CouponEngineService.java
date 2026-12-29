package com.giftcart.service;

import com.giftcart.dto.CouponEvaluationResult;
import com.giftcart.dto.SmartComparisonSummary;
import com.giftcart.model.*;
import com.giftcart.repository.CouponRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Core engine for:
 *  - MODULE 4: 6-Step Coupon Eligibility Validation
 *  - MODULE 5: Smart Discount Comparison & Best Coupon Recommendation
 */
@Service
public class CouponEngineService {

    private final CouponRepository couponRepository;
    private final CouponService couponService;

    public CouponEngineService(CouponRepository couponRepository, CouponService couponService) {
        this.couponRepository = couponRepository;
        this.couponService = couponService;
    }

    @Transactional
    public CouponEvaluationResult validateCouponCode(String code, Cart cart) {
        BigDecimal cartSubtotal = (cart != null) ? cart.getSubtotal() : BigDecimal.ZERO;
        if (code == null || code.trim().isEmpty()) {
            return CouponEvaluationResult.invalid(null, code, "Please enter a coupon code.", cartSubtotal);
        }

        couponService.syncExpiredCoupons();
        Optional<Coupon> couponOpt = couponRepository.findByCodeIgnoreCase(code.trim());

        // Check 1: Does the coupon exist?
        if (couponOpt.isEmpty()) {
            return CouponEvaluationResult.invalid(null, code.trim().toUpperCase(),
                    "Invalid coupon code '" + code.trim().toUpperCase() + "'. No matching coupon found.", cartSubtotal);
        }

        return evaluateCouponForCart(couponOpt.get(), cart);
    }

    public CouponEvaluationResult evaluateCouponForCart(Coupon coupon, Cart cart) {
        BigDecimal cartSubtotal = (cart != null) ? cart.getSubtotal() : BigDecimal.ZERO;
        if (cart == null || cart.getItems() == null || cart.getItems().isEmpty()) {
            return CouponEvaluationResult.invalid(coupon, coupon.getCode(),
                    "Your shopping cart is empty. Add products before applying a coupon.", cartSubtotal);
        }

        // Check 2: Is the coupon active and verified?
        if (!coupon.isVerified()) {
            return CouponEvaluationResult.invalid(coupon, coupon.getCode(),
                    "Coupon '" + coupon.getCode() + "' is awaiting admin verification.", cartSubtotal);
        }
        if (coupon.getStatus() == CouponStatus.INACTIVE) {
            return CouponEvaluationResult.invalid(coupon, coupon.getCode(),
                    "Coupon '" + coupon.getCode() + "' is currently inactive.", cartSubtotal);
        }

        // Check 3: Is the coupon expired or not yet active?
        LocalDate today = LocalDate.now();
        if (coupon.getStatus() == CouponStatus.EXPIRED || coupon.getExpiryDate().isBefore(today)) {
            return CouponEvaluationResult.invalid(coupon, coupon.getCode(),
                    "Coupon '" + coupon.getCode() + "' expired on " + coupon.getExpiryDate() + ".", cartSubtotal);
        }
        if (coupon.getStartDate().isAfter(today)) {
            return CouponEvaluationResult.invalid(coupon, coupon.getCode(),
                    "Coupon '" + coupon.getCode() + "' is not active yet (starts " + coupon.getStartDate() + ").", cartSubtotal);
        }

        // Check 4: Has the coupon reached its usage limit?
        if (coupon.getUsedCount() >= coupon.getUsageLimit()) {
            return CouponEvaluationResult.invalid(coupon, coupon.getCode(),
                    "Coupon '" + coupon.getCode() + "' has reached its maximum usage limit.", cartSubtotal);
        }

        // Check 5: Does the product category match?
        BigDecimal applicableSubtotal;
        if (coupon.getApplicableCategory() != null) {
            Long reqCatId = coupon.getApplicableCategory().getId();
            applicableSubtotal = cart.getItems().stream()
                    .filter(item -> item.getProduct() != null
                            && item.getProduct().getCategory() != null
                            && item.getProduct().getCategory().getId().equals(reqCatId))
                    .map(CartItem::getLineTotal)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            if (applicableSubtotal.compareTo(BigDecimal.ZERO) <= 0) {
                return CouponEvaluationResult.invalid(coupon, coupon.getCode(),
                        "Category mismatch: Valid only for '" + coupon.getApplicableCategory().getName() + "' products.",
                        cartSubtotal);
            }
        } else {
            applicableSubtotal = cartSubtotal;
        }

        // Check 6: Is the minimum purchase amount satisfied?
        if (applicableSubtotal.compareTo(coupon.getMinPurchaseAmount()) < 0) {
            BigDecimal diff = coupon.getMinPurchaseAmount().subtract(applicableSubtotal);
            String scope = coupon.getApplicableCategory() != null
                    ? " in " + coupon.getApplicableCategory().getName()
                    : "";
            return CouponEvaluationResult.invalid(coupon, coupon.getCode(),
                    "Minimum purchase of ₹" + formatAmount(coupon.getMinPurchaseAmount()) + scope
                            + " is required. Add ₹" + formatAmount(diff) + " more.",
                    cartSubtotal);
        }

        BigDecimal discount = calculateDiscount(coupon, applicableSubtotal);
        BigDecimal finalAmount = cartSubtotal.subtract(discount).max(BigDecimal.ZERO);

        return CouponEvaluationResult.valid(coupon, cartSubtotal, applicableSubtotal, discount, finalAmount);
    }

    /**
     * Evaluates a coupon against a simulated subtotal & optional category (for Smart Comparison simulator).
     */
    public CouponEvaluationResult evaluateCouponForSimulation(Coupon coupon, BigDecimal simulatedTotal, Long categoryId) {
        if (simulatedTotal == null || simulatedTotal.compareTo(BigDecimal.ZERO) <= 0) {
            return CouponEvaluationResult.invalid(coupon, coupon.getCode(), "Enter a positive cart total.", BigDecimal.ZERO);
        }
        if (!coupon.isVerified() || coupon.getStatus() != CouponStatus.ACTIVE) {
            return CouponEvaluationResult.invalid(coupon, coupon.getCode(), "Coupon is inactive or unverified.", simulatedTotal);
        }
        LocalDate today = LocalDate.now();
        if (coupon.getExpiryDate().isBefore(today)) {
            return CouponEvaluationResult.invalid(coupon, coupon.getCode(), "Coupon expired on " + coupon.getExpiryDate() + ".", simulatedTotal);
        }
        if (coupon.getStartDate().isAfter(today)) {
            return CouponEvaluationResult.invalid(coupon, coupon.getCode(), "Coupon starts on " + coupon.getStartDate() + ".", simulatedTotal);
        }
        if (coupon.getUsedCount() >= coupon.getUsageLimit()) {
            return CouponEvaluationResult.invalid(coupon, coupon.getCode(), "Usage limit reached.", simulatedTotal);
        }
        if (coupon.getApplicableCategory() != null) {
            if (categoryId == null || !coupon.getApplicableCategory().getId().equals(categoryId)) {
                return CouponEvaluationResult.invalid(coupon, coupon.getCode(),
                        "Valid only for " + coupon.getApplicableCategory().getName() + " category.", simulatedTotal);
            }
        }
        if (simulatedTotal.compareTo(coupon.getMinPurchaseAmount()) < 0) {
            BigDecimal diff = coupon.getMinPurchaseAmount().subtract(simulatedTotal);
            return CouponEvaluationResult.invalid(coupon, coupon.getCode(),
                    "Requires min purchase ₹" + formatAmount(coupon.getMinPurchaseAmount())
                            + " (₹" + formatAmount(diff) + " short).",
                    simulatedTotal);
        }

        BigDecimal discount = calculateDiscount(coupon, simulatedTotal);
        BigDecimal finalAmount = simulatedTotal.subtract(discount).max(BigDecimal.ZERO);
        return CouponEvaluationResult.valid(coupon, simulatedTotal, simulatedTotal, discount, finalAmount);
    }

    @Transactional
    public SmartComparisonSummary compareAllForCart(Cart cart) {
        couponService.syncExpiredCoupons();
        List<Coupon> allCoupons = couponRepository.findByStatusAndVerifiedTrueOrderByExpiryDateAsc(CouponStatus.ACTIVE);
        BigDecimal subtotal = (cart != null) ? cart.getSubtotal() : BigDecimal.ZERO;

        List<CouponEvaluationResult> evaluations = new ArrayList<>();
        for (Coupon coupon : allCoupons) {
            evaluations.add(evaluateCouponForCart(coupon, cart));
        }
        return buildSummary(subtotal, evaluations);
    }

    @Transactional
    public SmartComparisonSummary compareAllForSimulation(BigDecimal simulatedTotal, Long categoryId) {
        couponService.syncExpiredCoupons();
        List<Coupon> allCoupons = couponRepository.findByStatusAndVerifiedTrueOrderByExpiryDateAsc(CouponStatus.ACTIVE);

        List<CouponEvaluationResult> evaluations = new ArrayList<>();
        for (Coupon coupon : allCoupons) {
            evaluations.add(evaluateCouponForSimulation(coupon, simulatedTotal, categoryId));
        }
        return buildSummary(simulatedTotal, evaluations);
    }

    private SmartComparisonSummary buildSummary(BigDecimal subtotal, List<CouponEvaluationResult> evaluations) {
        SmartComparisonSummary summary = new SmartComparisonSummary();
        summary.setCartSubtotal(subtotal);

        List<CouponEvaluationResult> eligible = new ArrayList<>();
        List<CouponEvaluationResult> ineligible = new ArrayList<>();

        for (CouponEvaluationResult res : evaluations) {
            if (res.isValid() && res.getDiscountAmount().compareTo(BigDecimal.ZERO) > 0) {
                eligible.add(res);
            } else {
                ineligible.add(res);
            }
        }

        eligible.sort(Comparator.comparing(CouponEvaluationResult::getDiscountAmount).reversed());

        if (!eligible.isEmpty()) {
            CouponEvaluationResult best = eligible.get(0);
            best.setBestRecommended(true);
            summary.setBestCoupon(best);
            summary.setMaxSavings(best.getDiscountAmount());
            summary.setFinalPriceWithBest(best.getFinalAmount());
        } else {
            summary.setMaxSavings(BigDecimal.ZERO);
            summary.setFinalPriceWithBest(subtotal);
        }

        summary.setEligibleCoupons(eligible);
        summary.setIneligibleCoupons(ineligible);
        return summary;
    }

    public BigDecimal calculateDiscount(Coupon coupon, BigDecimal applicableSubtotal) {
        if (applicableSubtotal == null || applicableSubtotal.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal discount;
        if (coupon.getDiscountType() == DiscountType.FLAT) {
            discount = coupon.getFlatDiscountAmount() != null ? coupon.getFlatDiscountAmount() : BigDecimal.ZERO;
        } else {
            BigDecimal pct = coupon.getDiscountPercentage() != null ? coupon.getDiscountPercentage() : BigDecimal.ZERO;
            discount = applicableSubtotal.multiply(pct)
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            if (coupon.getMaxDiscountAmount() != null
                    && coupon.getMaxDiscountAmount().compareTo(BigDecimal.ZERO) > 0
                    && discount.compareTo(coupon.getMaxDiscountAmount()) > 0) {
                discount = coupon.getMaxDiscountAmount();
            }
        }
        if (discount.compareTo(applicableSubtotal) > 0) {
            discount = applicableSubtotal;
        }
        return discount.setScale(2, RoundingMode.HALF_UP);
    }

    private String formatAmount(BigDecimal amount) {
        return amount.stripTrailingZeros().toPlainString();
    }
}
