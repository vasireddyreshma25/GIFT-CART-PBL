package com.giftcart.controller;

import com.giftcart.config.AuthInterceptor;
import com.giftcart.dto.CouponEvaluationResult;
import com.giftcart.dto.SmartComparisonSummary;
import com.giftcart.model.Cart;
import com.giftcart.model.Coupon;
import com.giftcart.model.SavedCoupon;
import com.giftcart.model.User;
import com.giftcart.service.CartService;
import com.giftcart.service.CouponEngineService;
import com.giftcart.service.CouponService;
import com.giftcart.service.ProductService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.*;

@Controller
public class CouponController {

    private final CouponService couponService;
    private final CouponEngineService couponEngineService;
    private final CartService cartService;
    private final ProductService productService;

    public CouponController(CouponService couponService,
                            CouponEngineService couponEngineService,
                            CartService cartService,
                            ProductService productService) {
        this.couponService = couponService;
        this.couponEngineService = couponEngineService;
        this.cartService = cartService;
        this.productService = productService;
    }

    @GetMapping("/coupons")
    public String availableCoupons(@RequestParam(value = "categoryId", required = false) Long categoryId,
                                   @RequestParam(value = "q", required = false) String query,
                                   HttpSession session,
                                   Model model) {
        List<Coupon> coupons = couponService.getAllActiveVerifiedCoupons();
        if (categoryId != null) {
            coupons = coupons.stream()
                    .filter(c -> c.getApplicableCategory() == null || c.getApplicableCategory().getId().equals(categoryId))
                    .toList();
        }
        if (query != null && !query.trim().isEmpty()) {
            String q = query.trim().toLowerCase();
            coupons = coupons.stream()
                    .filter(c -> c.getCode().toLowerCase().contains(q)
                            || c.getName().toLowerCase().contains(q)
                            || (c.getDescription() != null && c.getDescription().toLowerCase().contains(q)))
                    .toList();
        }

        User user = (User) session.getAttribute(AuthInterceptor.SESSION_USER);
        Set<Long> savedIds = Collections.emptySet();
        List<SavedCoupon> savedCoupons = Collections.emptyList();
        if (user != null) {
            savedIds = couponService.getSavedCouponIds(user.getId());
            savedCoupons = couponService.getSavedCoupons(user.getId());
        }

        model.addAttribute("coupons", coupons);
        model.addAttribute("categories", productService.getAllCategories());
        model.addAttribute("selectedCategoryId", categoryId);
        model.addAttribute("keyword", query);
        model.addAttribute("savedCouponIds", savedIds);
        model.addAttribute("savedCoupons", savedCoupons);
        model.addAttribute("expiringSoonPublic", couponService.getExpiringSoonPublicCoupons());
        return "coupons/list";
    }

    @GetMapping("/coupons/compare")
    public String compareCoupons(@RequestParam(value = "simTotal", required = false) BigDecimal simTotal,
                                 @RequestParam(value = "simCategoryId", required = false) Long simCategoryId,
                                 HttpSession session,
                                 Model model) {
        User user = (User) session.getAttribute(AuthInterceptor.SESSION_USER);
        Cart cart = (user != null) ? cartService.getOrCreateCart(user) : null;
        boolean usingCart = (simTotal == null && cart != null && !cart.getItems().isEmpty());

        SmartComparisonSummary summary;
        if (usingCart) {
            summary = couponEngineService.compareAllForCart(cart);
        } else {
            BigDecimal effectiveTotal = (simTotal != null && simTotal.compareTo(BigDecimal.ZERO) > 0)
                    ? simTotal
                    : new BigDecimal("2000.00");
            summary = couponEngineService.compareAllForSimulation(effectiveTotal, simCategoryId);
        }

        model.addAttribute("summary", summary);
        model.addAttribute("usingCart", usingCart);
        model.addAttribute("cart", cart);
        model.addAttribute("simTotal", summary.getCartSubtotal());
        model.addAttribute("simCategoryId", simCategoryId);
        model.addAttribute("categories", productService.getAllCategories());
        return "coupons/compare";
    }

    @PostMapping("/coupons/save/{id}")
    public String saveCoupon(@PathVariable Long id,
                             @RequestParam(value = "redirect", defaultValue = "/coupons") String redirect,
                             HttpSession session,
                             RedirectAttributes redirectAttributes) {
        User user = (User) session.getAttribute(AuthInterceptor.SESSION_USER);
        couponService.saveCouponForUser(user, id);
        redirectAttributes.addFlashAttribute("successMessage", "Coupon saved to your favorites!");
        return "redirect:" + redirect;
    }

    @PostMapping("/coupons/unsave/{id}")
    public String unsaveCoupon(@PathVariable Long id,
                               @RequestParam(value = "redirect", defaultValue = "/coupons") String redirect,
                               HttpSession session,
                               RedirectAttributes redirectAttributes) {
        User user = (User) session.getAttribute(AuthInterceptor.SESSION_USER);
        couponService.unsaveCouponForUser(user.getId(), id);
        redirectAttributes.addFlashAttribute("successMessage", "Coupon removed from saved favorites.");
        return "redirect:" + redirect;
    }

    @GetMapping("/api/coupons/validate")
    @ResponseBody
    public Map<String, Object> validateAjax(@RequestParam String code, HttpSession session) {
        User user = (User) session.getAttribute(AuthInterceptor.SESSION_USER);
        Map<String, Object> resp = new LinkedHashMap<>();
        if (user == null) {
            resp.put("valid", false);
            resp.put("message", "Please log in to validate coupons against your cart.");
            return resp;
        }
        Cart cart = cartService.getOrCreateCart(user);
        CouponEvaluationResult result = couponEngineService.validateCouponCode(code, cart);
        resp.put("valid", result.isValid());
        resp.put("message", result.getMessage());
        resp.put("discountAmount", result.getDiscountAmount());
        resp.put("finalAmount", result.getFinalAmount());
        resp.put("cartSubtotal", result.getCartSubtotal());
        return resp;
    }
}
