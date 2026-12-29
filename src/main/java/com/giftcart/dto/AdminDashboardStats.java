package com.giftcart.dto;

import java.math.BigDecimal;

public class AdminDashboardStats {
    private long totalCustomers;
    private long totalProducts;
    private long activeCoupons;
    private long expiredCoupons;
    private long totalRedemptions;
    private long totalOrders;
    private BigDecimal totalRevenue = BigDecimal.ZERO;
    private BigDecimal totalDiscountsGiven = BigDecimal.ZERO;

    public long getTotalCustomers() { return totalCustomers; }
    public void setTotalCustomers(long totalCustomers) { this.totalCustomers = totalCustomers; }

    public long getTotalProducts() { return totalProducts; }
    public void setTotalProducts(long totalProducts) { this.totalProducts = totalProducts; }

    public long getActiveCoupons() { return activeCoupons; }
    public void setActiveCoupons(long activeCoupons) { this.activeCoupons = activeCoupons; }

    public long getExpiredCoupons() { return expiredCoupons; }
    public void setExpiredCoupons(long expiredCoupons) { this.expiredCoupons = expiredCoupons; }

    public long getTotalRedemptions() { return totalRedemptions; }
    public void setTotalRedemptions(long totalRedemptions) { this.totalRedemptions = totalRedemptions; }

    public long getTotalOrders() { return totalOrders; }
    public void setTotalOrders(long totalOrders) { this.totalOrders = totalOrders; }

    public BigDecimal getTotalRevenue() { return totalRevenue; }
    public void setTotalRevenue(BigDecimal totalRevenue) { this.totalRevenue = totalRevenue; }

    public BigDecimal getTotalDiscountsGiven() { return totalDiscountsGiven; }
    public void setTotalDiscountsGiven(BigDecimal totalDiscountsGiven) { this.totalDiscountsGiven = totalDiscountsGiven; }
}
