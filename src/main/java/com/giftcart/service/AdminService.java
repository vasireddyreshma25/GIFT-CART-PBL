package com.giftcart.service;

import com.giftcart.dto.AdminDashboardStats;
import com.giftcart.model.*;
import com.giftcart.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final CouponRepository couponRepository;
    private final CouponRedemptionRepository redemptionRepository;
    private final OrderRepository orderRepository;
    private final CouponService couponService;

    public AdminService(UserRepository userRepository,
                        ProductRepository productRepository,
                        CouponRepository couponRepository,
                        CouponRedemptionRepository redemptionRepository,
                        OrderRepository orderRepository,
                        CouponService couponService) {
        this.userRepository = userRepository;
        this.productRepository = productRepository;
        this.couponRepository = couponRepository;
        this.redemptionRepository = redemptionRepository;
        this.orderRepository = orderRepository;
        this.couponService = couponService;
    }

    @Transactional
    public AdminDashboardStats getDashboardStats() {
        couponService.syncExpiredCoupons();
        AdminDashboardStats stats = new AdminDashboardStats();
        stats.setTotalCustomers(userRepository.countByRole(Role.CUSTOMER));
        stats.setTotalProducts(productRepository.countByActiveTrue());
        stats.setActiveCoupons(couponRepository.countByStatus(CouponStatus.ACTIVE));
        stats.setExpiredCoupons(couponRepository.countByStatus(CouponStatus.EXPIRED));
        stats.setTotalRedemptions(redemptionRepository.count());
        stats.setTotalOrders(orderRepository.count());

        BigDecimal revenue = orderRepository.sumTotalRevenue();
        BigDecimal discounts = orderRepository.sumTotalDiscountAll();
        stats.setTotalRevenue(revenue != null ? revenue : BigDecimal.ZERO);
        stats.setTotalDiscountsGiven(discounts != null ? discounts : BigDecimal.ZERO);
        return stats;
    }

    public List<Order> getRecentTransactions() {
        return orderRepository.findTop10ByOrderByCreatedAtDesc();
    }

    public List<CouponRedemption> getAllRedemptions() {
        return redemptionRepository.findAllByOrderByRedeemedAtDesc();
    }

    public List<User> getAllUsers() {
        return userRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional
    public void toggleUserStatus(Long userId, Long currentAdminId) {
        if (userId.equals(currentAdminId)) {
            throw new IllegalArgumentException("You cannot deactivate your own admin account.");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found."));
        user.setActive(!user.isActive());
        userRepository.save(user);
    }
}
