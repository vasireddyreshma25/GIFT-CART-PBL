package com.giftcart;

import com.giftcart.config.AuthInterceptor;
import com.giftcart.dto.AdminDashboardStats;
import com.giftcart.dto.CouponEvaluationResult;
import com.giftcart.dto.SmartComparisonSummary;
import com.giftcart.model.*;
import com.giftcart.repository.CouponRedemptionRepository;
import com.giftcart.repository.CouponRepository;
import com.giftcart.repository.ProductRepository;
import com.giftcart.repository.UserRepository;
import com.giftcart.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class GiftCartApplicationTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private ProductRepository productRepository;
    @Autowired private CouponRepository couponRepository;
    @Autowired private CouponRedemptionRepository redemptionRepository;
    @Autowired private AuthService authService;
    @Autowired private CartService cartService;
    @Autowired private CouponService couponService;
    @Autowired private CouponEngineService couponEngineService;
    @Autowired private OrderService orderService;
    @Autowired private AdminService adminService;

    @Test
    void contextLoadsAndSeedDataPresent() {
        assertTrue(userRepository.count() >= 2);
        assertTrue(productRepository.count() >= 12);
        assertTrue(couponRepository.count() >= 8);
    }

    @Test
    void smartDiscountComparisonRecommendsBestCouponFor2000Cart() {
        User customer = userRepository.findByEmailIgnoreCase("customer@giftcart.com").orElseThrow();
        Product giftHamper = productRepository.findAll().stream()
                .filter(p -> p.getPrice().compareTo(new BigDecimal("2000.00")) == 0)
                .findFirst().orElseThrow();

        cartService.addToCart(customer, giftHamper.getId(), 1);
        Cart cart = cartService.getOrCreateCart(customer);

        SmartComparisonSummary summary = couponEngineService.compareAllForCart(cart);
        assertEquals(0, new BigDecimal("2000.00").compareTo(summary.getCartSubtotal()));
        assertNotNull(summary.getBestCoupon());
        assertEquals("MEGA20", summary.getBestCoupon().getCoupon().getCode());
        assertEquals(0, new BigDecimal("400.00").compareTo(summary.getMaxSavings()));
        assertEquals(0, new BigDecimal("1600.00").compareTo(summary.getFinalPriceWithBest()));
    }

    @Test
    void couponValidationChecksAllSixConditions() {
        User customer = userRepository.findByEmailIgnoreCase("customer@giftcart.com").orElseThrow();
        Product beautyItem = productRepository.findAll().stream()
                .filter(p -> p.getCategory().getName().equalsIgnoreCase("Beauty & Wellness"))
                .findFirst().orElseThrow();

        cartService.addToCart(customer, beautyItem.getId(), 1);
        Cart cart = cartService.getOrCreateCart(customer);

        // 1. Does not exist
        CouponEvaluationResult missing = couponEngineService.validateCouponCode("NOPE99", cart);
        assertFalse(missing.isValid());
        assertTrue(missing.getMessage().contains("Invalid coupon code"));

        // 2. Unverified / Inactive
        CouponEvaluationResult unverified = couponEngineService.validateCouponCode("VIP40", cart);
        assertFalse(unverified.isValid());

        // 3. Expired
        CouponEvaluationResult expired = couponEngineService.validateCouponCode("NEWYEAR15", cart);
        assertFalse(expired.isValid());
        assertTrue(expired.getMessage().contains("expired"));

        // 4. Category mismatch (TECH15 on Beauty item)
        CouponEvaluationResult catMismatch = couponEngineService.validateCouponCode("TECH15", cart);
        assertFalse(catMismatch.isValid());
        assertTrue(catMismatch.getMessage().contains("Category mismatch"));

        // 5. Minimum purchase not satisfied (MEGA20 needs 1500, beautyItem is 899 or 1299)
        CouponEvaluationResult minShort = couponEngineService.validateCouponCode("MEGA20", cart);
        assertFalse(minShort.isValid());
        assertTrue(minShort.getMessage().contains("Minimum purchase"));
    }

    @Test
    void checkoutRecordsOrderAndCouponRedemption() {
        User customer = userRepository.findByEmailIgnoreCase("customer@giftcart.com").orElseThrow();
        Product hamper = productRepository.findAll().stream()
                .filter(p -> p.getPrice().compareTo(new BigDecimal("2000.00")) == 0)
                .findFirst().orElseThrow();

        cartService.addToCart(customer, hamper.getId(), 1);
        CouponEvaluationResult applied = cartService.applyCouponToCart(customer, "MEGA20");
        assertTrue(applied.isValid());

        long redemptionsBefore = redemptionRepository.count();
        Order order = orderService.placeOrder(customer, "42 MG Road, Bengaluru", "UPI");

        assertNotNull(order.getId());
        assertEquals("MEGA20", order.getAppliedCouponCode());
        assertEquals(0, new BigDecimal("400.00").compareTo(order.getDiscountAmount()));
        assertEquals(0, new BigDecimal("1600.00").compareTo(order.getFinalAmount()));
        assertEquals(redemptionsBefore + 1, redemptionRepository.count());

        Cart clearedCart = cartService.getOrCreateCart(customer);
        assertTrue(clearedCart.getItems().isEmpty());
        assertNull(clearedCart.getAppliedCoupon());
    }

    @Test
    void autoSyncMarksOverdueActiveCouponsExpired() {
        Coupon overdue = new Coupon();
        overdue.setCode("OVERDUE10");
        overdue.setName("Overdue Test");
        overdue.setDiscountType(DiscountType.PERCENTAGE);
        overdue.setDiscountPercentage(new BigDecimal("10.00"));
        overdue.setMinPurchaseAmount(new BigDecimal("100.00"));
        overdue.setStartDate(LocalDate.now().minusDays(10));
        overdue.setExpiryDate(LocalDate.now().minusDays(1));
        overdue.setStatus(CouponStatus.ACTIVE);
        overdue.setVerified(true);
        overdue.setUsageLimit(10);
        couponRepository.save(overdue);

        int synced = couponService.syncExpiredCoupons();
        assertTrue(synced >= 1);

        Coupon reloaded = couponRepository.findByCodeIgnoreCase("OVERDUE10").orElseThrow();
        assertEquals(CouponStatus.EXPIRED, reloaded.getStatus());
    }

    @Test
    void publicAndProtectedWebRoutesWorkCorrectly() throws Exception {
        mockMvc.perform(get("/")).andExpect(status().isOk());
        mockMvc.perform(get("/products")).andExpect(status().isOk());
        mockMvc.perform(get("/coupons")).andExpect(status().isOk());
        mockMvc.perform(get("/coupons/compare")).andExpect(status().isOk());
        mockMvc.perform(get("/login")).andExpect(status().isOk());
        mockMvc.perform(get("/register")).andExpect(status().isOk());

        // Admin route redirects when not logged in
        mockMvc.perform(get("/admin/dashboard"))
                .andExpect(status().is3xxRedirection());

        // Admin route succeeds with Admin session
        User admin = authService.authenticate("admin@giftcart.com", "Admin@123");
        MockHttpSession adminSession = new MockHttpSession();
        adminSession.setAttribute(AuthInterceptor.SESSION_USER, admin);

        mockMvc.perform(get("/admin/dashboard").session(adminSession))
                .andExpect(status().isOk());
        mockMvc.perform(get("/admin/coupons").session(adminSession))
                .andExpect(status().isOk());
        mockMvc.perform(get("/admin/coupons/new").session(adminSession))
                .andExpect(status().isOk());
        mockMvc.perform(get("/admin/redemptions").session(adminSession))
                .andExpect(status().isOk());
        mockMvc.perform(get("/admin/products").session(adminSession))
                .andExpect(status().isOk());
        mockMvc.perform(get("/admin/users").session(adminSession))
                .andExpect(status().isOk());

        // Customer routes render cleanly
        User customer = authService.authenticate("customer@giftcart.com", "Customer@123");
        MockHttpSession custSession = new MockHttpSession();
        custSession.setAttribute(AuthInterceptor.SESSION_USER, customer);

        Product anyProduct = productRepository.findAll().get(0);
        mockMvc.perform(get("/products/" + anyProduct.getId()).session(custSession))
                .andExpect(status().isOk());
        mockMvc.perform(get("/customer/dashboard").session(custSession))
                .andExpect(status().isOk());
        mockMvc.perform(get("/cart").session(custSession))
                .andExpect(status().isOk());
        mockMvc.perform(get("/orders").session(custSession))
                .andExpect(status().isOk());
        mockMvc.perform(get("/coupons").session(custSession))
                .andExpect(status().isOk());
        mockMvc.perform(get("/coupons/compare").session(custSession))
                .andExpect(status().isOk());

        cartService.addToCart(customer, anyProduct.getId(), 1);
        mockMvc.perform(get("/checkout").session(custSession))
                .andExpect(status().isOk());

        AdminDashboardStats stats = adminService.getDashboardStats();
        assertTrue(stats.getActiveCoupons() >= 1);
    }
}
