# GIFT CART – Smart Coupon Management for Online Shopping

A complete **Java Full-Stack Web Application** built with **Spring Boot 3, Spring MVC, Spring Data JPA, Hibernate, MySQL, Thymeleaf, and Bootstrap 5**.

---

## Key Features & Modules

1. **User Authentication & Role Management**
   - Customer registration with password strength validation & salted `PBKDF2WithHmacSHA256` hashing.
   - Session-based login/logout and role-protected routes for `CUSTOMER` and `ADMIN`.
2. **Product Catalog & Search**
   - Browse products with local SVG illustrations, search by name/brand/keyword, filter by category, and sort by price.
   - Detailed product pages showing category-eligible coupons.
3. **Coupon Management (Admin)**
   - Create, edit, verify, activate/deactivate, and delete coupons (including bulk **Delete Expired Coupons**).
   - Supports both **Percentage (%)** (with optional Max Discount cap) and **Flat (₹)** coupons, minimum purchase rules, category restrictions, start/expiry dates, and usage limits.
4. **6-Step Coupon Eligibility Validation Engine**
   - Validates existence, verification/active status, start & expiry dates, usage limit, category match, and minimum purchase requirement—returning clear, actionable error messages.
5. **Smart Discount Comparison Engine**
   - Evaluates all eligible coupons against the live shopping cart (or an interactive simulator), computes exact savings, ranks offers, and automatically recommends the **Best Coupon** with one-click apply.
6. **Shopping Cart & Order Checkout**
   - Add/update/remove items, live subtotal, coupon validation, discount breakdown, order confirmation, stock updates, and redemption logging.
7. **Coupon Expiry Alerts**
   - Automatically marks overdue coupons as `EXPIRED` via `@Scheduled` job + on-demand sync.
   - Displays navbar bell alerts and dashboard warning banners for saved coupons expiring within 5 days.
8. **Admin Dashboard & Analytics**
   - Live KPIs: Total Customers, Total Products, Active Coupons, Expired Coupons, Total Redemptions, Total Revenue, and Recent Transactions.

---

## Database Design (10 MySQL Tables)

1. `users`
2. `categories`
3. `products`
4. `coupons`
5. `cart`
6. `cart_items`
7. `orders`
8. `order_items`
9. `saved_coupons`
10. `coupon_redemptions`

Full DDL script is located at: `src/main/resources/sql/schema.sql`.

---

## How to Run Locally

### Option A: With MySQL (Recommended / Default)
1. Open **MySQL Workbench** or MySQL CLI and verify your MySQL server is running on port `3306`.
2. (Optional) Execute `src/main/resources/sql/schema.sql` to pre-create the `gift_cart` database and tables (Hibernate `ddl-auto=update` also initializes tables automatically if `gift_cart` exists or `createDatabaseIfNotExist=true` is enabled).
3. Update your MySQL password in `src/main/resources/application.properties` (or pass `-DDB_PASSWORD=your_mysql_password`).
4. Run the application from IntelliJ IDEA / Eclipse or terminal:
   ```bash
   mvn spring-boot:run
   ```
5. Open `http://localhost:8080` in your browser.

### Option B: Quick Preview with Embedded H2 (No MySQL Password Needed)
```bash
mvn spring-boot:run -Dspring-boot.run.profiles=h2
```

---

## Pre-Seeded Demo Accounts

| Role | Email | Password |
| :--- | :--- | :--- |
| **Customer** | `customer@giftcart.com` | `Customer@123` |
| **Admin** | `admin@giftcart.com` | `Admin@123` |

### Sample Coupons to Test Smart Comparison
- Add **Grand Celebration Royal Gift Hamper (₹2,000)** to cart and compare:
  - `SAVE10` → 10% off = **₹200**
  - `FLAT300` → Flat off = **₹300**
  - `MEGA20` → 20% off = **₹400 (Best Recommended!)**
- Try `TECH15` on non-electronics to verify **Category Mismatch** validation.
- Try `NEWYEAR15` to verify **Expired Coupon** rejection.
- Log in as Admin to verify `VIP40` or clean up expired coupons!
