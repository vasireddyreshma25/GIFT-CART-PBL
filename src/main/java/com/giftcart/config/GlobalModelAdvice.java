package com.giftcart.config;

import com.giftcart.model.Cart;
import com.giftcart.model.Role;
import com.giftcart.model.SavedCoupon;
import com.giftcart.model.User;
import com.giftcart.service.CartService;
import com.giftcart.service.CouponService;
import jakarta.servlet.http.HttpSession;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.List;

@ControllerAdvice
public class GlobalModelAdvice {

    private final CartService cartService;
    private final CouponService couponService;

    public GlobalModelAdvice(CartService cartService, CouponService couponService) {
        this.cartService = cartService;
        this.couponService = couponService;
    }

    @ModelAttribute
    public void populateGlobalAttributes(HttpSession session, Model model) {
        User user = (User) session.getAttribute(AuthInterceptor.SESSION_USER);
        model.addAttribute("currentUser", user);

        if (user != null && user.getRole() == Role.CUSTOMER) {
            Cart cart = cartService.getOrCreateCart(user);
            model.addAttribute("cartItemCount", cart.getTotalItemCount());
            List<SavedCoupon> expiring = couponService.getExpiringSoonSavedCoupons(user.getId());
            model.addAttribute("expiringAlerts", expiring);
            model.addAttribute("expiringAlertCount", expiring.size());
        } else {
            model.addAttribute("cartItemCount", 0);
            model.addAttribute("expiringAlerts", List.of());
            model.addAttribute("expiringAlertCount", 0);
        }
    }
}
