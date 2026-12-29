package com.giftcart.service;

import com.giftcart.dto.CouponEvaluationResult;
import com.giftcart.model.*;
import com.giftcart.repository.CartItemRepository;
import com.giftcart.repository.CartRepository;
import com.giftcart.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Optional;

@Service
public class CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final CouponEngineService couponEngineService;

    public CartService(CartRepository cartRepository,
                       CartItemRepository cartItemRepository,
                       ProductRepository productRepository,
                       CouponEngineService couponEngineService) {
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.productRepository = productRepository;
        this.couponEngineService = couponEngineService;
    }

    @Transactional
    public Cart getOrCreateCart(User user) {
        return cartRepository.findByUserId(user.getId())
                .orElseGet(() -> cartRepository.save(new Cart(user)));
    }

    @Transactional
    public void addToCart(User user, Long productId, int quantity) {
        if (quantity < 1) quantity = 1;
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found."));
        if (!product.isActive()) {
            throw new IllegalArgumentException("This product is currently unavailable.");
        }
        if (product.getStockQuantity() <= 0) {
            throw new IllegalArgumentException("This product is out of stock.");
        }

        Cart cart = getOrCreateCart(user);
        Optional<CartItem> existing = cartItemRepository.findByCartIdAndProductId(cart.getId(), productId);
        if (existing.isPresent()) {
            CartItem item = existing.get();
            int newQty = Math.min(item.getQuantity() + quantity, product.getStockQuantity());
            item.setQuantity(newQty);
            cartItemRepository.save(item);
        } else {
            int safeQty = Math.min(quantity, product.getStockQuantity());
            CartItem item = new CartItem(cart, product, safeQty);
            cart.getItems().add(item);
            cartRepository.save(cart);
        }
    }

    @Transactional
    public void updateItemQuantity(User user, Long itemId, int quantity) {
        Cart cart = getOrCreateCart(user);
        CartItem item = cartItemRepository.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Cart item not found."));
        if (!item.getCart().getId().equals(cart.getId())) {
            throw new IllegalArgumentException("Unauthorized cart modification.");
        }
        if (quantity <= 0) {
            cart.getItems().remove(item);
            cartItemRepository.delete(item);
        } else {
            int maxStock = item.getProduct().getStockQuantity();
            item.setQuantity(Math.min(quantity, Math.max(1, maxStock)));
            cartItemRepository.save(item);
        }
        revalidateAppliedCoupon(cart);
    }

    @Transactional
    public void removeItem(User user, Long itemId) {
        Cart cart = getOrCreateCart(user);
        CartItem item = cartItemRepository.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Cart item not found."));
        if (!item.getCart().getId().equals(cart.getId())) {
            throw new IllegalArgumentException("Unauthorized cart modification.");
        }
        cart.getItems().remove(item);
        cartItemRepository.delete(item);
        cartRepository.flush();
        revalidateAppliedCoupon(cart);
    }

    @Transactional
    public CouponEvaluationResult applyCouponToCart(User user, String code) {
        Cart cart = getOrCreateCart(user);
        CouponEvaluationResult result = couponEngineService.validateCouponCode(code, cart);
        if (result.isValid()) {
            cart.setAppliedCoupon(result.getCoupon());
            cartRepository.save(cart);
        }
        return result;
    }

    @Transactional
    public void removeAppliedCoupon(User user) {
        Cart cart = getOrCreateCart(user);
        cart.setAppliedCoupon(null);
        cartRepository.save(cart);
    }

    @Transactional
    public CouponEvaluationResult evaluateAppliedCoupon(Cart cart) {
        if (cart == null || cart.getAppliedCoupon() == null) {
            return null;
        }
        CouponEvaluationResult res = couponEngineService.evaluateCouponForCart(cart.getAppliedCoupon(), cart);
        if (!res.isValid()) {
            cart.setAppliedCoupon(null);
            cartRepository.save(cart);
        }
        return res;
    }

    private void revalidateAppliedCoupon(Cart cart) {
        if (cart.getAppliedCoupon() != null) {
            CouponEvaluationResult res = couponEngineService.evaluateCouponForCart(cart.getAppliedCoupon(), cart);
            if (!res.isValid()) {
                cart.setAppliedCoupon(null);
                cartRepository.save(cart);
            }
        }
    }

    public BigDecimal getCartFinalTotal(Cart cart, CouponEvaluationResult appliedEval) {
        BigDecimal subtotal = cart.getSubtotal();
        if (appliedEval != null && appliedEval.isValid()) {
            return appliedEval.getFinalAmount();
        }
        return subtotal;
    }
}
