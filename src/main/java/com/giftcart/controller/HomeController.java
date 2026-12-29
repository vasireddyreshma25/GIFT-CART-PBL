package com.giftcart.controller;

import com.giftcart.service.CouponService;
import com.giftcart.service.ProductService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    private final ProductService productService;
    private final CouponService couponService;

    public HomeController(ProductService productService, CouponService couponService) {
        this.productService = productService;
        this.couponService = couponService;
    }

    @GetMapping({"/", "/home"})
    public String home(Model model) {
        model.addAttribute("categories", productService.getAllCategories());
        model.addAttribute("featuredProducts", productService.getFeaturedProducts(8));
        model.addAttribute("topCoupons", couponService.getAllActiveVerifiedCoupons());
        return "home";
    }
}
