package com.giftcart.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "saved_coupons",
       uniqueConstraints = @UniqueConstraint(name = "uk_saved_user_coupon", columnNames = {"user_id", "coupon_id"}))
public class SavedCoupon {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "coupon_id", nullable = false)
    private Coupon coupon;

    @Column(name = "saved_at", nullable = false, columnDefinition = "DATETIME")
    private LocalDateTime savedAt;

    @PrePersist
    protected void onSave() {
        if (savedAt == null) {
            savedAt = LocalDateTime.now();
        }
    }

    public SavedCoupon() {}

    public SavedCoupon(User user, Coupon coupon) {
        this.user = user;
        this.coupon = coupon;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public Coupon getCoupon() { return coupon; }
    public void setCoupon(Coupon coupon) { this.coupon = coupon; }

    public LocalDateTime getSavedAt() { return savedAt; }
    public void setSavedAt(LocalDateTime savedAt) { this.savedAt = savedAt; }
}
