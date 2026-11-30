package com.dineflow.config;

import com.dineflow.entity.*;
import com.dineflow.enums.*;
import com.dineflow.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.security.SecureRandom;
import java.util.*;

/** Seeds demo accounts, menu and coupons on first run (only when tables are empty). */
@Component
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements CommandLineRunner {
    private final UserRepository users;
    private final CategoryRepository categories;
    private final FoodRepository foods;
    private final CouponRepository coupons;
    private final InventoryRepository inventory;
    private final PasswordEncoder encoder;

    @Value("${app.seed.admin-email:admin@dineflow.com}")
    private String adminEmail;
    @Value("${app.seed.admin-password:}")
    private String adminPassword;
    @Value("${app.seed.superadmin-email:superadmin@dineflow.com}")
    private String superAdminEmail;
    @Value("${app.seed.superadmin-password:}")
    private String superAdminPassword;

    @Override
    public void run(String... args) {
        account("Super Admin", superAdminEmail, superAdminPassword, Role.SUPER_ADMIN);
        account("Restaurant Admin", adminEmail, adminPassword, Role.ADMIN);

        if (categories.count() == 0) {
            Map<String, Category> c = new LinkedHashMap<>();
            for (String n : List.of("Starters", "Biryani", "Main Course", "Breads", "Desserts", "Beverages")) {
                Category cat = new Category();
                cat.setName(n);
                c.put(n, categories.save(cat));
            }
            food(c.get("Starters"), "Paneer Tikka", "Char-grilled cottage cheese with peppers and mint chutney", "249", true, 15);
            food(c.get("Starters"), "Chicken 65", "Spicy, crispy Hyderabadi-style fried chicken", "229", false, 15);
            food(c.get("Starters"), "Gobi Manchurian", "Crispy cauliflower tossed in a tangy Indo-Chinese sauce", "189", true, 12);
            food(c.get("Biryani"), "Hyderabadi Chicken Biryani", "Dum-cooked basmati with tender chicken and saffron", "299", false, 25);
            food(c.get("Biryani"), "Veg Dum Biryani", "Aromatic basmati layered with seasonal vegetables", "249", true, 25);
            food(c.get("Biryani"), "Mutton Biryani", "Slow-cooked mutton and fragrant rice, served with raita", "399", false, 30);
            food(c.get("Main Course"), "Butter Chicken", "Creamy tomato gravy with smoky tandoori chicken", "329", false, 20);
            food(c.get("Main Course"), "Paneer Butter Masala", "Soft paneer cubes in a rich buttery gravy", "279", true, 18);
            food(c.get("Main Course"), "Dal Tadka", "Yellow lentils tempered with ghee, garlic and cumin", "169", true, 15);
            food(c.get("Breads"), "Butter Naan", "Soft tandoor-baked bread brushed with butter", "49", true, 8);
            food(c.get("Desserts"), "Gulab Jamun", "Warm milk dumplings in cardamom sugar syrup (2 pcs)", "99", true, 5);
            food(c.get("Desserts"), "Double Ka Meetha", "Hyderabadi bread pudding with dry fruits", "129", true, 8);
            food(c.get("Beverages"), "Masala Chai", "Indian spiced tea", "39", true, 5);
            food(c.get("Beverages"), "Mango Lassi", "Thick chilled yoghurt and mango drink", "89", true, 5);
        }

        if (coupons.count() == 0) {
            coupon("WELCOME50", "Flat ₹50 off on orders above ₹299", DiscountType.FIXED, "50", "299", null, false);
            coupon("FIRSTORDER", "20% off your first order (up to ₹120)", DiscountType.PERCENT, "20", "0", "120", true);
            coupon("BIRYANI10", "10% off, up to ₹100", DiscountType.PERCENT, "10", "0", "100", false);
            coupon("WEEKEND25", "25% off above ₹499 (up to ₹150)", DiscountType.PERCENT, "25", "499", "150", false);
        }
        if (inventory.count() == 0) {
            stock("Basmati rice", "kg", "50", "10");
            stock("Chicken", "kg", "20", "5");
            stock("Paneer", "kg", "10", "3");
            stock("Cooking oil", "litre", "25", "8");
            stock("Tomatoes", "kg", "4", "5"); // intentionally low, to show the low-stock alert
        }
    }

    private void account(String name, String email, String password, Role role) {
        User existing = users.findByEmail(email).orElse(null);
        if (existing != null) {
            if (!existing.isEmailVerified()) {
                existing.setEmailVerified(true);
                users.save(existing);
            }
            return;
        }
        String chosen = password;
        if (chosen == null || chosen.isBlank()) {
            chosen = randomPassword();
            log.warn("\n*** First-run account created: {} ({}) with GENERATED password: {}\n*** Shown only once - log in and change it, or set SEED_*_PASSWORD in your .env file before the first start.", email, role, chosen);
        }
        User u = new User();
        u.setName(name);
        u.setEmail(email);
        u.setPassword(encoder.encode(chosen));
        u.setRole(role);
        u.setEmailVerified(true);
        users.save(u);
    }

    private static String randomPassword() {
        String chars = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789";
        SecureRandom random = new SecureRandom();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 16; i++) sb.append(chars.charAt(random.nextInt(chars.length())));
        return sb.toString();
    }

    private void food(Category c, String name, String desc, String price, boolean veg, int prep) {
        Food f = new Food();
        f.setCategory(c);
        f.setName(name);
        f.setDescription(desc);
        f.setPrice(new BigDecimal(price));
        f.setVeg(veg);
        f.setPrepTimeMinutes(prep);
        foods.save(f);
    }

    private void coupon(String code, String desc, DiscountType type, String value, String min, String max, boolean firstOnly) {
        Coupon c = new Coupon();
        c.setCode(code);
        c.setDescription(desc);
        c.setDiscountType(type);
        c.setDiscountValue(new BigDecimal(value));
        c.setMinOrder(new BigDecimal(min));
        c.setMaxDiscount(max == null ? null : new BigDecimal(max));
        c.setExpiresAt(LocalDate.now().plusYears(1));
        c.setFirstOrderOnly(firstOnly);
        coupons.save(c);
    }

    private void stock(String name, String unit, String qty, String threshold) {
        InventoryItem i = new InventoryItem();
        i.setName(name);
        i.setUnit(unit);
        i.setQuantity(new BigDecimal(qty));
        i.setLowStockThreshold(new BigDecimal(threshold));
        inventory.save(i);
    }
}
