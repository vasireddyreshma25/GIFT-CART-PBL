package com.giftcart.dto;

import com.giftcart.model.Coupon;
import java.math.BigDecimal;

public class CouponEvaluationResult {
    private Coupon coupon;
    private String enteredCode;
    private boolean valid;
    private String message;
    private BigDecimal cartSubtotal = BigDecimal.ZERO;
    private BigDecimal applicableSubtotal = BigDecimal.ZERO;
    private BigDecimal discountAmount = BigDecimal.ZERO;
    private BigDecimal finalAmount = BigDecimal.ZERO;
    private boolean bestRecommended;

    public CouponEvaluationResult() {}

    public static CouponEvaluationResult invalid(Coupon coupon, String enteredCode, String message, BigDecimal cartSubtotal) {
        CouponEvaluationResult res = new CouponEvaluationResult();
        res.setCoupon(coupon);
        res.setEnteredCode(enteredCode);
        res.setValid(false);
        res.setMessage(message);
        res.setCartSubtotal(cartSubtotal);
        res.setDiscountAmount(BigDecimal.ZERO);
        res.setFinalAmount(cartSubtotal);
        return res;
    }

    public static CouponEvaluationResult valid(Coupon coupon, BigDecimal cartSubtotal,
                                               BigDecimal applicableSubtotal, BigDecimal discountAmount,
                                               BigDecimal finalAmount) {
        CouponEvaluationResult res = new CouponEvaluationResult();
        res.setCoupon(coupon);
        res.setEnteredCode(coupon.getCode());
        res.setValid(true);
        res.setMessage("Eligible! You save ₹" + discountAmount.stripTrailingZeros().toPlainString());
        res.setCartSubtotal(cartSubtotal);
        res.setApplicableSubtotal(applicableSubtotal);
        res.setDiscountAmount(discountAmount);
        res.setFinalAmount(finalAmount);
        return res;
    }

    public Coupon getCoupon() { return coupon; }
    public void setCoupon(Coupon coupon) { this.coupon = coupon; }

    public String getEnteredCode() { return enteredCode; }
    public void setEnteredCode(String enteredCode) { this.enteredCode = enteredCode; }

    public boolean isValid() { return valid; }
    public void setValid(boolean valid) { this.valid = valid; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public BigDecimal getCartSubtotal() { return cartSubtotal; }
    public void setCartSubtotal(BigDecimal cartSubtotal) { this.cartSubtotal = cartSubtotal; }

    public BigDecimal getApplicableSubtotal() { return applicableSubtotal; }
    public void setApplicableSubtotal(BigDecimal applicableSubtotal) { this.applicableSubtotal = applicableSubtotal; }

    public BigDecimal getDiscountAmount() { return discountAmount; }
    public void setDiscountAmount(BigDecimal discountAmount) { this.discountAmount = discountAmount; }

    public BigDecimal getFinalAmount() { return finalAmount; }
    public void setFinalAmount(BigDecimal finalAmount) { this.finalAmount = finalAmount; }

    public boolean isBestRecommended() { return bestRecommended; }
    public void setBestRecommended(boolean bestRecommended) { this.bestRecommended = bestRecommended; }
}
