package com.giftcart.controller;

import com.giftcart.config.AuthInterceptor;
import com.giftcart.dto.CouponEvaluationResult;
import com.giftcart.dto.SmartComparisonSummary;
import com.giftcart.model.Cart;
import com.giftcart.model.User;
import com.giftcart.service.CartService;
import com.giftcart.service.CouponEngineService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/cart")
public class CartController {

    private final CartService cartService;
    private final CouponEngineService couponEngineService;

    public CartController(CartService cartService, CouponEngineService couponEngineService) {
        this.cartService = cartService;
        this.couponEngineService = couponEngineService;
    }

    @GetMapping
    public String viewCart(HttpSession session, Model model) {
        User user = (User) session.getAttribute(AuthInterceptor.SESSION_USER);
        Cart cart = cartService.getOrCreateCart(user);
        CouponEvaluationResult appliedEval = cartService.evaluateAppliedCoupon(cart);
        SmartComparisonSummary comparison = couponEngineService.compareAllForCart(cart);

        model.addAttribute("cart", cart);
        model.addAttribute("appliedEval", appliedEval);
        model.addAttribute("finalTotal", cartService.getCartFinalTotal(cart, appliedEval));
        model.addAttribute("comparison", comparison);
        return "cart/cart";
    }

    @PostMapping("/add")
    public String addToCart(@RequestParam Long productId,
                            @RequestParam(defaultValue = "1") int quantity,
                            @RequestParam(value = "redirect", defaultValue = "/cart") String redirect,
                            HttpSession session,
                            RedirectAttributes redirectAttributes) {
        User user = (User) session.getAttribute(AuthInterceptor.SESSION_USER);
        try {
            cartService.addToCart(user, productId, quantity);
            redirectAttributes.addFlashAttribute("successMessage", "Product added to your shopping cart!");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:" + redirect;
    }

    @PostMapping("/update")
    public String updateQuantity(@RequestParam Long itemId,
                                 @RequestParam int quantity,
                                 HttpSession session,
                                 RedirectAttributes redirectAttributes) {
        User user = (User) session.getAttribute(AuthInterceptor.SESSION_USER);
        try {
            cartService.updateItemQuantity(user, itemId, quantity);
            redirectAttributes.addFlashAttribute("successMessage", "Cart updated.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/cart";
    }

    @PostMapping("/remove")
    public String removeItem(@RequestParam Long itemId,
                             HttpSession session,
                             RedirectAttributes redirectAttributes) {
        User user = (User) session.getAttribute(AuthInterceptor.SESSION_USER);
        try {
            cartService.removeItem(user, itemId);
            redirectAttributes.addFlashAttribute("successMessage", "Item removed from cart.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/cart";
    }

    @PostMapping("/apply-coupon")
    public String applyCoupon(@RequestParam String couponCode,
                              @RequestParam(value = "redirect", defaultValue = "/cart") String redirect,
                              HttpSession session,
                              RedirectAttributes redirectAttributes) {
        User user = (User) session.getAttribute(AuthInterceptor.SESSION_USER);
        CouponEvaluationResult result = cartService.applyCouponToCart(user, couponCode);
        if (result.isValid()) {
            redirectAttributes.addFlashAttribute("successMessage",
                    "Coupon '" + result.getCoupon().getCode() + "' applied! " + result.getMessage());
        } else {
            redirectAttributes.addFlashAttribute("errorMessage", result.getMessage());
        }
        return "redirect:" + redirect;
    }

    @PostMapping("/remove-coupon")
    public String removeCoupon(@RequestParam(value = "redirect", defaultValue = "/cart") String redirect,
                               HttpSession session,
                               RedirectAttributes redirectAttributes) {
        User user = (User) session.getAttribute(AuthInterceptor.SESSION_USER);
        cartService.removeAppliedCoupon(user);
        redirectAttributes.addFlashAttribute("successMessage", "Coupon removed from cart.");
        return "redirect:" + redirect;
    }
}
