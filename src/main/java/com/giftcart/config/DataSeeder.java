package com.giftcart.config;

import com.giftcart.model.*;
import com.giftcart.repository.*;
import com.giftcart.util.PasswordUtil;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Component
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final CouponRepository couponRepository;
    private final SavedCouponRepository savedCouponRepository;

    public DataSeeder(UserRepository userRepository,
                      CategoryRepository categoryRepository,
                      ProductRepository productRepository,
                      CouponRepository couponRepository,
                      SavedCouponRepository savedCouponRepository) {
        this.userRepository = userRepository;
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
        this.couponRepository = couponRepository;
        this.savedCouponRepository = savedCouponRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }

        // 1. Seed Users (Admin + Demo Customer)
        User admin = new User(
                "Admin Manager",
                "admin@giftcart.com",
                PasswordUtil.hashPassword("Admin@123"),
                "9876543210",
                "Gift Cart HQ, Bengaluru",
                Role.ADMIN
        );
        userRepository.save(admin);

        User customer = new User(
                "Aarav Sharma",
                "customer@giftcart.com",
                PasswordUtil.hashPassword("Customer@123"),
                "9123456789",
                "42 MG Road, Indiranagar, Bengaluru - 560038",
                Role.CUSTOMER
        );
        userRepository.save(customer);

        // 2. Seed Categories
        Category electronics = categoryRepository.save(new Category("Electronics", "Smartphones, headphones, gadgets & accessories", "bi-laptop"));
        Category fashion = categoryRepository.save(new Category("Fashion", "Trendy apparel, watches, sneakers & bags", "bi-bag-heart"));
        Category homeLiving = categoryRepository.save(new Category("Home & Living", "Smart lamps, coffee makers & decor", "bi-house-heart"));
        Category beauty = categoryRepository.save(new Category("Beauty & Wellness", "Skincare kits, fragrances & grooming", "bi-stars"));
        Category gifts = categoryRepository.save(new Category("Gift Hampers", "Curated celebration boxes & personalized gifts", "bi-gift"));

        // 3. Seed 12 Products across categories
        List<Product> products = List.of(
                new Product("PulsePods Pro ANC Wireless Earbuds",
                        "Active noise cancelling earbuds with 36-hour battery life, spatial audio, and USB-C fast charging.",
                        new BigDecimal("1999.00"), 45, "/images/products/electronics.svg", "SoundPulse", electronics),
                new Product("ChronoFit Smart Watch Ultra",
                        "AMOLED fitness smartwatch with heart-rate monitor, SpO2 tracking, and 10-day battery backup.",
                        new BigDecimal("2499.00"), 30, "/images/products/electronics.svg", "ChronoTech", electronics),
                new Product("AeroCharge 65W GaN Power Bank",
                        "20000mAh ultra-fast PD power bank capable of charging laptops, tablets, and phones simultaneously.",
                        new BigDecimal("1499.00"), 60, "/images/products/electronics.svg", "VoltEdge", electronics),

                new Product("Royal Lavender Silk Gift Scarf & Tote Set",
                        "Designer vegan-leather everyday tote paired with a hand-finished mulberry silk scarf.",
                        new BigDecimal("1799.00"), 25, "/images/products/fashion.svg", "VerveStudio", fashion),
                new Product("UrbanStride Knit Running Sneakers",
                        "Ultra-lightweight breathable mesh sneakers with memory-foam sole for all-day comfort.",
                        new BigDecimal("2199.00"), 40, "/images/products/fashion.svg", "UrbanStride", fashion),
                new Product("Classic Chronograph Minimalist Watch",
                        "Sapphire-coated dial with stainless steel mesh strap and water resistance up to 50m.",
                        new BigDecimal("2999.00"), 20, "/images/products/fashion.svg", "Aurelia", fashion),

                new Product("Lumiere RGB Ambient Table Lamp",
                        "Touch-controlled smart bedside lamp with warm white & 16M mood colors.",
                        new BigDecimal("1199.00"), 35, "/images/products/home.svg", "LumiereHome", homeLiving),
                new Product("Barista Brew French Press & Mug Set",
                        "Borosilicate glass coffee brewer with two insulated ceramic purple-glazed mugs.",
                        new BigDecimal("1399.00"), 50, "/images/products/home.svg", "BrewCraft", homeLiving),

                new Product("Velvet Orchid Luxury Fragrance Mist",
                        "Long-lasting floral-woody eau de parfum crafted with vanilla orchid and white musk.",
                        new BigDecimal("899.00"), 55, "/images/products/beauty.svg", "Botanica", beauty),
                new Product("GlowRitual Vitamin C Skincare Trio",
                        "Complete daily radiance kit with cleanser, 15% Vitamin C serum, and hyaluronic gel cream.",
                        new BigDecimal("1299.00"), 42, "/images/products/beauty.svg", "GlowRitual", beauty),

                new Product("Grand Celebration Royal Gift Hamper",
                        "Curated luxury hamper with artisanal chocolates, scented soy candle, insulated tumbler & greeting card.",
                        new BigDecimal("2000.00"), 30, "/images/products/gift.svg", "GiftCart Exclusive", gifts),
                new Product("Cozy Evening Self-Care Gift Box",
                        "Aromatic lavender bath salts, herbal tea sampler, plush eye mask, and keepsake box.",
                        new BigDecimal("1599.00"), 28, "/images/products/gift.svg", "GiftCart Exclusive", gifts)
        );
        productRepository.saveAll(products);

        // 4. Seed Coupons (including Module 5 example coupons!)
        LocalDate today = LocalDate.now();

        Coupon save10 = createCoupon(
                "SAVE10", "Starter 10% Instant Saver",
                "Flat 10% off on all orders above ₹500 (max discount ₹500).",
                DiscountType.PERCENTAGE, new BigDecimal("10.00"), BigDecimal.ZERO,
                new BigDecimal("500.00"), new BigDecimal("500.00"),
                null, today.minusDays(5), today.plusDays(30), CouponStatus.ACTIVE, true, 500, 18
        );

        Coupon mega20 = createCoupon(
                "MEGA20", "Mega 20% Festive Deal",
                "Get 20% off on orders of ₹1500 or more (max discount ₹800).",
                DiscountType.PERCENTAGE, new BigDecimal("20.00"), BigDecimal.ZERO,
                new BigDecimal("800.00"), new BigDecimal("1500.00"),
                null, today.minusDays(2), today.plusDays(20), CouponStatus.ACTIVE, true, 300, 12
        );

        Coupon flat300 = createCoupon(
                "FLAT300", "Flat ₹300 Cashback Off",
                "Instant ₹300 flat discount on minimum purchase of ₹1200.",
                DiscountType.FLAT, BigDecimal.ZERO, new BigDecimal("300.00"),
                new BigDecimal("300.00"), new BigDecimal("1200.00"),
                null, today.minusDays(3), today.plusDays(25), CouponStatus.ACTIVE, true, 250, 9
        );

        Coupon tech15 = createCoupon(
                "TECH15", "Electronics 15% Power Boost",
                "15% off exclusively on Electronics products (min ₹1000 in Electronics).",
                DiscountType.PERCENTAGE, new BigDecimal("15.00"), BigDecimal.ZERO,
                new BigDecimal("750.00"), new BigDecimal("1000.00"),
                electronics, today.minusDays(1), today.plusDays(45), CouponStatus.ACTIVE, true, 200, 5
        );

        Coupon fashion25 = createCoupon(
                "FASHION25", "Fashion Runway 25% Off",
                "25% off on Fashion items above ₹1500 (up to ₹900 off).",
                DiscountType.PERCENTAGE, new BigDecimal("25.00"), BigDecimal.ZERO,
                new BigDecimal("900.00"), new BigDecimal("1500.00"),
                fashion, today.minusDays(1), today.plusDays(18), CouponStatus.ACTIVE, true, 150, 3
        );

        Coupon flashExpiring = createCoupon(
                "FLASH500", "Flash ₹500 Expiring Soon!",
                "Hurry! ₹500 flat discount on ₹2500+ orders. Expiring in 2 days!",
                DiscountType.FLAT, BigDecimal.ZERO, new BigDecimal("500.00"),
                new BigDecimal("500.00"), new BigDecimal("2500.00"),
                null, today.minusDays(4), today.plusDays(2), CouponStatus.ACTIVE, true, 100, 7
        );

        Coupon expiredSample = createCoupon(
                "NEWYEAR15", "New Year Special (Expired)",
                "Seasonal 15% discount coupon that has already expired.",
                DiscountType.PERCENTAGE, new BigDecimal("15.00"), BigDecimal.ZERO,
                new BigDecimal("400.00"), new BigDecimal("800.00"),
                null, today.minusDays(40), today.minusDays(5), CouponStatus.EXPIRED, true, 100, 42
        );

        Coupon unverifiedDraft = createCoupon(
                "VIP40", "VIP 40% Exclusive (Pending Verification)",
                "High-value promotional coupon awaiting admin verification.",
                DiscountType.PERCENTAGE, new BigDecimal("40.00"), BigDecimal.ZERO,
                new BigDecimal("1500.00"), new BigDecimal("3000.00"),
                null, today, today.plusDays(15), CouponStatus.INACTIVE, false, 50, 0
        );

        couponRepository.saveAll(List.of(save10, mega20, flat300, tech15, fashion25, flashExpiring, expiredSample, unverifiedDraft));

        // Save 2 coupons for demo customer (including the expiring soon one to showcase Expiry Alerts!)
        savedCouponRepository.save(new SavedCoupon(customer, flashExpiring));
        savedCouponRepository.save(new SavedCoupon(customer, mega20));
    }

    private Coupon createCoupon(String code, String name, String desc, DiscountType type,
                                BigDecimal pct, BigDecimal flat, BigDecimal maxDisc,
                                BigDecimal minPurchase, Category category,
                                LocalDate start, LocalDate expiry, CouponStatus status,
                                boolean verified, int limit, int used) {
        Coupon c = new Coupon();
        c.setCode(code);
        c.setName(name);
        c.setDescription(desc);
        c.setDiscountType(type);
        c.setDiscountPercentage(pct);
        c.setFlatDiscountAmount(flat);
        c.setMaxDiscountAmount(maxDisc);
        c.setMinPurchaseAmount(minPurchase);
        c.setApplicableCategory(category);
        c.setStartDate(start);
        c.setExpiryDate(expiry);
        c.setStatus(status);
        c.setVerified(verified);
        c.setUsageLimit(limit);
        c.setUsedCount(used);
        return c;
    }
}
