package com.giftcart.controller;

import com.giftcart.config.AuthInterceptor;
import com.giftcart.dto.CouponForm;
import com.giftcart.dto.ProductForm;
import com.giftcart.model.Coupon;
import com.giftcart.model.Product;
import com.giftcart.model.User;
import com.giftcart.service.AdminService;
import com.giftcart.service.CouponService;
import com.giftcart.service.ProductService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final AdminService adminService;
    private final CouponService couponService;
    private final ProductService productService;

    public AdminController(AdminService adminService,
                           CouponService couponService,
                           ProductService productService) {
        this.adminService = adminService;
        this.couponService = couponService;
        this.productService = productService;
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("stats", adminService.getDashboardStats());
        model.addAttribute("recentOrders", adminService.getRecentTransactions());
        model.addAttribute("expiringCoupons", couponService.getExpiringSoonPublicCoupons());
        return "admin/dashboard";
    }

    @GetMapping("/coupons")
    public String manageCoupons(Model model) {
        model.addAttribute("coupons", couponService.getAllCouponsForAdmin());
        return "admin/manage-coupons";
    }

    @GetMapping("/coupons/new")
    public String addCouponPage(Model model) {
        CouponForm form = new CouponForm();
        form.setStartDate(LocalDate.now());
        form.setExpiryDate(LocalDate.now().plusDays(30));
        model.addAttribute("couponForm", form);
        model.addAttribute("categories", productService.getAllCategories());
        model.addAttribute("isEdit", false);
        return "admin/add-coupon";
    }

    @GetMapping("/coupons/edit/{id}")
    public String editCouponPage(@PathVariable Long id, Model model) {
        Coupon c = couponService.getCouponById(id);
        CouponForm form = new CouponForm();
        form.setId(c.getId());
        form.setCode(c.getCode());
        form.setName(c.getName());
        form.setDescription(c.getDescription());
        form.setDiscountType(c.getDiscountType());
        form.setDiscountPercentage(c.getDiscountPercentage());
        form.setFlatDiscountAmount(c.getFlatDiscountAmount());
        form.setMaxDiscountAmount(c.getMaxDiscountAmount());
        form.setMinPurchaseAmount(c.getMinPurchaseAmount());
        form.setApplicableCategoryId(c.getApplicableCategory() != null ? c.getApplicableCategory().getId() : null);
        form.setStartDate(c.getStartDate());
        form.setExpiryDate(c.getExpiryDate());
        form.setStatus(c.getStatus());
        form.setVerified(c.isVerified());
        form.setUsageLimit(c.getUsageLimit());

        model.addAttribute("couponForm", form);
        model.addAttribute("categories", productService.getAllCategories());
        model.addAttribute("isEdit", true);
        return "admin/add-coupon";
    }

    @PostMapping("/coupons/save")
    public String saveCoupon(@Valid @ModelAttribute("couponForm") CouponForm form,
                             BindingResult bindingResult,
                             Model model,
                             RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("categories", productService.getAllCategories());
            model.addAttribute("isEdit", form.getId() != null);
            return "admin/add-coupon";
        }
        try {
            Coupon saved = couponService.createOrUpdateCoupon(form);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Coupon '" + saved.getCode() + "' saved successfully!");
            return "redirect:/admin/coupons";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("categories", productService.getAllCategories());
            model.addAttribute("isEdit", form.getId() != null);
            return "admin/add-coupon";
        }
    }

    @PostMapping("/coupons/verify/{id}")
    public String verifyCoupon(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        couponService.verifyCoupon(id);
        redirectAttributes.addFlashAttribute("successMessage", "Coupon verified and activated.");
        return "redirect:/admin/coupons";
    }

    @PostMapping("/coupons/toggle/{id}")
    public String toggleCoupon(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        couponService.toggleCouponStatus(id);
        redirectAttributes.addFlashAttribute("successMessage", "Coupon status updated.");
        return "redirect:/admin/coupons";
    }

    @PostMapping("/coupons/delete/{id}")
    public String deleteCoupon(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            couponService.deleteCoupon(id);
            redirectAttributes.addFlashAttribute("successMessage", "Coupon deleted.");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "Cannot delete coupon because it is linked to existing orders. You can deactivate it instead.");
        }
        return "redirect:/admin/coupons";
    }

    @PostMapping("/coupons/delete-expired")
    public String deleteExpiredCoupons(RedirectAttributes redirectAttributes) {
        int count = couponService.deleteAllExpiredCoupons();
        redirectAttributes.addFlashAttribute("successMessage",
                count + " expired coupon(s) deleted.");
        return "redirect:/admin/coupons";
    }

    @GetMapping("/redemptions")
    public String viewRedemptions(Model model) {
        model.addAttribute("redemptions", adminService.getAllRedemptions());
        return "admin/redemptions";
    }

    @GetMapping("/products")
    public String manageProducts(@RequestParam(value = "editId", required = false) Long editId, Model model) {
        ProductForm form = new ProductForm();
        if (editId != null) {
            Product p = productService.getProductById(editId);
            form.setId(p.getId());
            form.setName(p.getName());
            form.setDescription(p.getDescription());
            form.setPrice(p.getPrice());
            form.setStockQuantity(p.getStockQuantity());
            form.setImageUrl(p.getImageUrl());
            form.setBrand(p.getBrand());
            form.setCategoryId(p.getCategory().getId());
            form.setActive(p.isActive());
        }
        model.addAttribute("productForm", form);
        model.addAttribute("products", productService.getAllProductsForAdmin());
        model.addAttribute("categories", productService.getAllCategories());
        return "admin/manage-products";
    }

    @PostMapping("/products/save")
    public String saveProduct(@Valid @ModelAttribute("productForm") ProductForm form,
                              BindingResult bindingResult,
                              Model model,
                              RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("products", productService.getAllProductsForAdmin());
            model.addAttribute("categories", productService.getAllCategories());
            return "admin/manage-products";
        }
        productService.saveProduct(form);
        redirectAttributes.addFlashAttribute("successMessage", "Product saved successfully!");
        return "redirect:/admin/products";
    }

    @PostMapping("/products/delete/{id}")
    public String deactivateProduct(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        productService.deleteProduct(id);
        redirectAttributes.addFlashAttribute("successMessage", "Product marked as inactive.");
        return "redirect:/admin/products";
    }

    @GetMapping("/users")
    public String manageUsers(Model model) {
        model.addAttribute("users", adminService.getAllUsers());
        return "admin/manage-users";
    }

    @PostMapping("/users/toggle/{id}")
    public String toggleUser(@PathVariable Long id, HttpSession session, RedirectAttributes redirectAttributes) {
        User currentAdmin = (User) session.getAttribute(AuthInterceptor.SESSION_USER);
        try {
            adminService.toggleUserStatus(id, currentAdmin.getId());
            redirectAttributes.addFlashAttribute("successMessage", "User account status updated.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/users";
    }
}
