package com.giftcart.service;

import com.giftcart.dto.CouponEvaluationResult;
import com.giftcart.model.*;
import com.giftcart.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final CouponRepository couponRepository;
    private final CouponRedemptionRepository redemptionRepository;
    private final CouponEngineService couponEngineService;

    public OrderService(OrderRepository orderRepository,
                        CartRepository cartRepository,
                        CartItemRepository cartItemRepository,
                        ProductRepository productRepository,
                        CouponRepository couponRepository,
                        CouponRedemptionRepository redemptionRepository,
                        CouponEngineService couponEngineService) {
        this.orderRepository = orderRepository;
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.productRepository = productRepository;
        this.couponRepository = couponRepository;
        this.redemptionRepository = redemptionRepository;
        this.couponEngineService = couponEngineService;
    }

    @Transactional
    public Order placeOrder(User user, String shippingAddress, String paymentMethod) {
        Cart cart = cartRepository.findByUserId(user.getId())
                .orElseThrow(() -> new IllegalArgumentException("Your cart is empty."));

        if (cart.getItems() == null || cart.getItems().isEmpty()) {
            throw new IllegalArgumentException("Cannot place order with an empty cart.");
        }
        if (shippingAddress == null || shippingAddress.trim().isEmpty()) {
            throw new IllegalArgumentException("Shipping address is required.");
        }

        BigDecimal subtotal = cart.getSubtotal();
        BigDecimal discountAmount = BigDecimal.ZERO;
        Coupon validCoupon = null;

        if (cart.getAppliedCoupon() != null) {
            CouponEvaluationResult eval = couponEngineService.evaluateCouponForCart(cart.getAppliedCoupon(), cart);
            if (!eval.isValid()) {
                cart.setAppliedCoupon(null);
                cartRepository.save(cart);
                throw new IllegalArgumentException("Applied coupon is no longer valid: " + eval.getMessage());
            }
            validCoupon = eval.getCoupon();
            discountAmount = eval.getDiscountAmount();
        }

        BigDecimal finalAmount = subtotal.subtract(discountAmount).max(BigDecimal.ZERO);

        Order order = new Order();
        order.setOrderNumber(generateOrderNumber());
        order.setUser(user);
        order.setSubtotalAmount(subtotal);
        order.setDiscountAmount(discountAmount);
        order.setFinalAmount(finalAmount);
        order.setShippingAddress(shippingAddress.trim());
        order.setPaymentMethod(paymentMethod != null && !paymentMethod.isBlank() ? paymentMethod.trim() : "UPI / Card");
        order.setStatus(OrderStatus.CONFIRMED);

        if (validCoupon != null) {
            order.setAppliedCoupon(validCoupon);
            order.setAppliedCouponCode(validCoupon.getCode());
        }

        for (CartItem cartItem : cart.getItems()) {
            Product product = cartItem.getProduct();
            if (product.getStockQuantity() < cartItem.getQuantity()) {
                throw new IllegalArgumentException("Insufficient stock for " + product.getName());
            }
            product.setStockQuantity(product.getStockQuantity() - cartItem.getQuantity());
            productRepository.save(product);

            OrderItem orderItem = new OrderItem(
                    order,
                    product,
                    product.getName(),
                    product.getPrice(),
                    cartItem.getQuantity(),
                    cartItem.getLineTotal()
            );
            order.getItems().add(orderItem);
        }

        Order savedOrder = orderRepository.save(order);

        if (validCoupon != null) {
            validCoupon.setUsedCount(validCoupon.getUsedCount() + 1);
            couponRepository.save(validCoupon);

            CouponRedemption redemption = new CouponRedemption(validCoupon, user, savedOrder, discountAmount);
            redemptionRepository.save(redemption);
        }

        // Clear cart
        cart.setAppliedCoupon(null);
        cart.getItems().clear();
        cartItemRepository.deleteByCartId(cart.getId());
        cartRepository.save(cart);

        return savedOrder;
    }

    public List<Order> getOrdersForUser(Long userId) {
        return orderRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    public Order getOrderForUser(Long orderId, Long userId) {
        return orderRepository.findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found."));
    }

    public BigDecimal getTotalSavingsForUser(Long userId) {
        BigDecimal total = orderRepository.sumTotalDiscountByUserId(userId);
        return total != null ? total : BigDecimal.ZERO;
    }

    private String generateOrderNumber() {
        String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String shortUuid = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        return "GC-" + ts + "-" + shortUuid;
    }
}
