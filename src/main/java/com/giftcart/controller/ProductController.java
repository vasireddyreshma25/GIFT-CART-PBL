package com.giftcart.controller;

import com.giftcart.model.Product;
import com.giftcart.service.CouponService;
import com.giftcart.service.ProductService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@Controller
public class ProductController {

    private final ProductService productService;
    private final CouponService couponService;

    public ProductController(ProductService productService, CouponService couponService) {
        this.productService = productService;
        this.couponService = couponService;
    }

    @GetMapping("/products")
    public String listProducts(@RequestParam(value = "q", required = false) String keyword,
                               @RequestParam(value = "categoryId", required = false) Long categoryId,
                               @RequestParam(value = "sort", required = false) String sortBy,
                               Model model) {
        List<Product> products = productService.searchProducts(keyword, categoryId, sortBy);
        model.addAttribute("products", products);
        model.addAttribute("categories", productService.getAllCategories());
        model.addAttribute("keyword", keyword);
        model.addAttribute("selectedCategoryId", categoryId);
        model.addAttribute("sort", sortBy);
        return "products/list";
    }

    @GetMapping("/products/{id}")
    public String productDetails(@PathVariable Long id, Model model) {
        Product product = productService.getProductById(id);
        model.addAttribute("product", product);
        model.addAttribute("applicableCoupons", couponService.getAllActiveVerifiedCoupons().stream()
                .filter(c -> c.getApplicableCategory() == null
                        || c.getApplicableCategory().getId().equals(product.getCategory().getId()))
                .toList());
        return "products/details";
    }
}
