package com.giftcart.controller;

import com.giftcart.config.AuthInterceptor;
import com.giftcart.dto.SmartComparisonSummary;
import com.giftcart.model.Cart;
import com.giftcart.model.Order;
import com.giftcart.model.SavedCoupon;
import com.giftcart.model.User;
import com.giftcart.service.*;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.List;

@Controller
@RequestMapping("/customer")
public class CustomerController {

    private final CartService cartService;
    private final CouponService couponService;
    private final CouponEngineService couponEngineService;
    private final OrderService orderService;
    private final AuthService authService;

    public CustomerController(CartService cartService,
                              CouponService couponService,
                              CouponEngineService couponEngineService,
                              OrderService orderService,
                              AuthService authService) {
        this.cartService = cartService;
        this.couponService = couponService;
        this.couponEngineService = couponEngineService;
        this.orderService = orderService;
        this.authService = authService;
    }

    @GetMapping("/dashboard")
    public String dashboard(HttpSession session, Model model) {
        User sessionUser = (User) session.getAttribute(AuthInterceptor.SESSION_USER);
        User user = authService.findById(sessionUser.getId()).orElse(sessionUser);

        Cart cart = cartService.getOrCreateCart(user);
        List<Order> orders = orderService.getOrdersForUser(user.getId());
        List<SavedCoupon> savedCoupons = couponService.getSavedCoupons(user.getId());
        List<SavedCoupon> expiringSoon = couponService.getExpiringSoonSavedCoupons(user.getId());
        BigDecimal totalSavings = orderService.getTotalSavingsForUser(user.getId());
        SmartComparisonSummary comparison = couponEngineService.compareAllForCart(cart);

        model.addAttribute("user", user);
        model.addAttribute("cart", cart);
        model.addAttribute("recentOrders", orders.size() > 5 ? orders.subList(0, 5) : orders);
        model.addAttribute("totalOrdersCount", orders.size());
        model.addAttribute("savedCoupons", savedCoupons);
        model.addAttribute("expiringSoonCoupons", expiringSoon);
        model.addAttribute("totalSavings", totalSavings);
        model.addAttribute("comparison", comparison);
        return "customer/dashboard";
    }

    @PostMapping("/profile")
    public String updateProfile(@RequestParam String fullName,
                                @RequestParam(required = false) String phone,
                                @RequestParam(required = false) String address,
                                HttpSession session,
                                RedirectAttributes redirectAttributes) {
        User sessionUser = (User) session.getAttribute(AuthInterceptor.SESSION_USER);
        User updated = authService.updateProfile(sessionUser.getId(), fullName, phone, address);
        session.setAttribute(AuthInterceptor.SESSION_USER, updated);
        redirectAttributes.addFlashAttribute("successMessage", "Profile updated successfully!");
        return "redirect:/customer/dashboard";
    }
}
