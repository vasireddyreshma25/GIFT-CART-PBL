package com.giftcart.dto;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class SmartComparisonSummary {
    private BigDecimal cartSubtotal = BigDecimal.ZERO;
    private List<CouponEvaluationResult> eligibleCoupons = new ArrayList<>();
    private List<CouponEvaluationResult> ineligibleCoupons = new ArrayList<>();
    private CouponEvaluationResult bestCoupon;
    private BigDecimal maxSavings = BigDecimal.ZERO;
    private BigDecimal finalPriceWithBest = BigDecimal.ZERO;

    public SmartComparisonSummary() {}

    public BigDecimal getCartSubtotal() { return cartSubtotal; }
    public void setCartSubtotal(BigDecimal cartSubtotal) { this.cartSubtotal = cartSubtotal; }

    public List<CouponEvaluationResult> getEligibleCoupons() { return eligibleCoupons; }
    public void setEligibleCoupons(List<CouponEvaluationResult> eligibleCoupons) { this.eligibleCoupons = eligibleCoupons; }

    public List<CouponEvaluationResult> getIneligibleCoupons() { return ineligibleCoupons; }
    public void setIneligibleCoupons(List<CouponEvaluationResult> ineligibleCoupons) { this.ineligibleCoupons = ineligibleCoupons; }

    public CouponEvaluationResult getBestCoupon() { return bestCoupon; }
    public void setBestCoupon(CouponEvaluationResult bestCoupon) { this.bestCoupon = bestCoupon; }

    public BigDecimal getMaxSavings() { return maxSavings; }
    public void setMaxSavings(BigDecimal maxSavings) { this.maxSavings = maxSavings; }

    public BigDecimal getFinalPriceWithBest() { return finalPriceWithBest; }
    public void setFinalPriceWithBest(BigDecimal finalPriceWithBest) { this.finalPriceWithBest = finalPriceWithBest; }
}
