package com.giftcart.controller;

import com.giftcart.config.AuthInterceptor;
import com.giftcart.dto.CouponEvaluationResult;
import com.giftcart.dto.SmartComparisonSummary;
import com.giftcart.model.Cart;
import com.giftcart.model.Order;
import com.giftcart.model.User;
import com.giftcart.service.AuthService;
import com.giftcart.service.CartService;
import com.giftcart.service.CouponEngineService;
import com.giftcart.service.OrderService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.List;

@Controller
public class OrderController {

    private final CartService cartService;
    private final OrderService orderService;
    private final CouponEngineService couponEngineService;
    private final AuthService authService;

    public OrderController(CartService cartService,
                           OrderService orderService,
                           CouponEngineService couponEngineService,
                           AuthService authService) {
        this.cartService = cartService;
        this.orderService = orderService;
        this.couponEngineService = couponEngineService;
        this.authService = authService;
    }

    @GetMapping("/checkout")
    public String checkoutPage(HttpSession session, Model model, RedirectAttributes redirectAttributes) {
        User sessionUser = (User) session.getAttribute(AuthInterceptor.SESSION_USER);
        User user = authService.findById(sessionUser.getId()).orElse(sessionUser);
        Cart cart = cartService.getOrCreateCart(user);

        if (cart.getItems().isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Your shopping cart is empty. Add items before checking out.");
            return "redirect:/products";
        }

        CouponEvaluationResult appliedEval = cartService.evaluateAppliedCoupon(cart);
        SmartComparisonSummary comparison = couponEngineService.compareAllForCart(cart);

        model.addAttribute("user", user);
        model.addAttribute("cart", cart);
        model.addAttribute("appliedEval", appliedEval);
        model.addAttribute("finalTotal", cartService.getCartFinalTotal(cart, appliedEval));
        model.addAttribute("comparison", comparison);
        return "orders/checkout";
    }

    @PostMapping("/checkout/confirm")
    public String confirmOrder(@RequestParam String shippingAddress,
                               @RequestParam(defaultValue = "UPI") String paymentMethod,
                               HttpSession session,
                               RedirectAttributes redirectAttributes) {
        User user = (User) session.getAttribute(AuthInterceptor.SESSION_USER);
        try {
            Order order = orderService.placeOrder(user, shippingAddress, paymentMethod);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Order " + order.getOrderNumber() + " confirmed! You saved ₹"
                            + order.getDiscountAmount().stripTrailingZeros().toPlainString() + ".");
            return "redirect:/orders/" + order.getId();
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/checkout";
        }
    }

    @GetMapping("/orders")
    public String orderHistory(HttpSession session, Model model) {
        User user = (User) session.getAttribute(AuthInterceptor.SESSION_USER);
        List<Order> orders = orderService.getOrdersForUser(user.getId());
        BigDecimal totalSavings = orderService.getTotalSavingsForUser(user.getId());
        model.addAttribute("orders", orders);
        model.addAttribute("totalSavings", totalSavings);
        return "orders/history";
    }

    @GetMapping("/orders/{id}")
    public String orderDetails(@PathVariable Long id, HttpSession session, Model model) {
        User user = (User) session.getAttribute(AuthInterceptor.SESSION_USER);
        Order order = orderService.getOrderForUser(id, user.getId());
        model.addAttribute("order", order);
        return "orders/details";
    }
}
