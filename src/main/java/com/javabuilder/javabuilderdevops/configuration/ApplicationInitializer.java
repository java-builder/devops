package com.javabuilder.javabuilderdevops.configuration;

import com.javabuilder.javabuilderdevops.common.PermissionCode;
import com.javabuilder.javabuilderdevops.common.ProductStatus;
import com.javabuilder.javabuilderdevops.common.RoleName;
import com.javabuilder.javabuilderdevops.common.UserStatus;
import com.javabuilder.javabuilderdevops.entity.Category;
import com.javabuilder.javabuilderdevops.entity.Permission;
import com.javabuilder.javabuilderdevops.entity.Product;
import com.javabuilder.javabuilderdevops.entity.Role;
import com.javabuilder.javabuilderdevops.entity.RoleHasPermission;
import com.javabuilder.javabuilderdevops.entity.User;
import com.javabuilder.javabuilderdevops.repository.CategoryRepository;
import com.javabuilder.javabuilderdevops.repository.PermissionRepository;
import com.javabuilder.javabuilderdevops.repository.ProductRepository;
import com.javabuilder.javabuilderdevops.repository.RoleRepository;
import com.javabuilder.javabuilderdevops.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
@Slf4j(topic = "APP-INITIALIZER")
public class ApplicationInitializer implements ApplicationRunner {

    private static final Set<String> USER_DEFAULT_PERMISSIONS = Set.of(
            PermissionCode.Constants.USER_READ_PROFILE,
            PermissionCode.Constants.ORDER_CREATE,
            PermissionCode.Constants.ORDER_READ_OWN,
            PermissionCode.Constants.ORDER_CANCEL_OWN
    );

    private static final Set<String> STAFF_DEFAULT_PERMISSIONS = Set.of(
            PermissionCode.Constants.USER_READ_PROFILE,
            PermissionCode.Constants.PRODUCT_CREATE,
            PermissionCode.Constants.PRODUCT_UPDATE,
            PermissionCode.Constants.CATEGORY_CREATE,
            PermissionCode.Constants.ORDER_CREATE,
            PermissionCode.Constants.ORDER_READ_OWN,
            PermissionCode.Constants.ORDER_CANCEL_OWN,
            PermissionCode.Constants.ORDER_READ,
            PermissionCode.Constants.ORDER_CONFIRM,
            PermissionCode.Constants.ORDER_CANCEL
    );

    private final PermissionRepository permissionRepository;
    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.email}")
    private String adminEmail;

    @Value("${app.admin.password}")
    private String adminPassword;

    @Value("${app.admin.display-name:System Admin}")
    private String adminDisplayName;

    @Override
    @Transactional
    public void run(@NonNull ApplicationArguments args) {
        log.info("Starting RBAC & default user initialization...");

        List<Permission> allPermissions = seedPermissions();
        Map<RoleName, Role> roles = seedRoles(allPermissions);
        seedDefaultUsers(roles);
        Map<String, Category> categories = seedDefaultCategories();
        seedDefaultProducts(categories);

        log.info("RBAC, users & catalog initialization completed.");
    }

    private List<Permission> seedPermissions() {
        List<Permission> existingPermissions = permissionRepository.findAll();
        Set<String> existingCodes = existingPermissions.stream()
                .map(Permission::getCode)
                .collect(Collectors.toSet());

        List<Permission> newPermissions = new ArrayList<>();
        for (PermissionCode permissionCode : PermissionCode.values()) {
            if (!existingCodes.contains(permissionCode.getCode())) {
                newPermissions.add(Permission.builder()
                        .code(permissionCode.getCode())
                        .description(permissionCode.getDescription())
                        .build());
            }
        }

        if (!newPermissions.isEmpty()) {
            permissionRepository.saveAll(newPermissions);
            existingPermissions.addAll(newPermissions);
            log.info("Seeded {} new permissions.", newPermissions.size());
        }

        return existingPermissions;
    }

    private Map<RoleName, Role> seedRoles(List<Permission> allPermissions) {
        Map<RoleName, Role> roleMap = new EnumMap<>(RoleName.class);

        for (RoleName roleName : RoleName.values()) {
            Role role = roleRepository.findByName(roleName.name())
                    .orElseGet(() -> {
                        Role newRole = Role.builder()
                                .name(roleName.name())
                                .description("Default " + roleName.name() + " role")
                                .build();
                        log.info("Seeded role: {}", roleName.name());
                        return roleRepository.save(newRole);
                    });

            if (roleName == RoleName.ADMIN) {
                role = assignMissingPermissions(role, allPermissions);
            } else if (roleName == RoleName.STAFF) {
                List<Permission> staffPermissions = allPermissions.stream()
                        .filter(p -> STAFF_DEFAULT_PERMISSIONS.contains(p.getCode()))
                        .toList();
                role = assignMissingPermissions(role, staffPermissions);
            } else if (roleName == RoleName.USER) {
                List<Permission> userPermissions = allPermissions.stream()
                        .filter(p -> USER_DEFAULT_PERMISSIONS.contains(p.getCode()))
                        .toList();
                role = assignMissingPermissions(role, userPermissions);
            }

            roleMap.put(roleName, role);
        }

        return roleMap;
    }

    private Role assignMissingPermissions(Role role, List<Permission> targetPermissions) {
        Set<String> existingCodes = role.getRoleHasPermissions().stream()
                .map(RoleHasPermission::getPermission)
                .map(Permission::getCode)
                .collect(Collectors.toSet());

        boolean updated = false;
        for (Permission permission : targetPermissions) {
            if (!existingCodes.contains(permission.getCode())) {
                role.addPermission(permission);
                updated = true;
            }
        }

        if (updated) {
            role = roleRepository.save(role);
            log.info("Updated {} role with {} permissions.", role.getName(), targetPermissions.size());
        }

        return role;
    }

    private void seedDefaultUsers(Map<RoleName, Role> roles) {
        // Admin
        seedUserIfAbsent(adminEmail, adminPassword, adminDisplayName, roles.get(RoleName.ADMIN));

        // 3 Staff accounts
        seedUserIfAbsent("staff1@lazamart.com", "123456", "Nguyễn Minh Khôi", roles.get(RoleName.STAFF));
        seedUserIfAbsent("staff2@lazamart.com", "123456", "Trần Thu Hà", roles.get(RoleName.STAFF));
        seedUserIfAbsent("staff3@lazamart.com", "123456", "Đặng Quốc Bảo", roles.get(RoleName.STAFF));

        // 10 Customer (USER) accounts
        seedUserIfAbsent("user1@lazamart.com", "123456", "Lê Hoàng Nam", roles.get(RoleName.USER));
        seedUserIfAbsent("user2@lazamart.com", "123456", "Phạm Ngọc Anh", roles.get(RoleName.USER));
        seedUserIfAbsent("user3@lazamart.com", "123456", "Vũ Thanh Tùng", roles.get(RoleName.USER));
        seedUserIfAbsent("user4@lazamart.com", "123456", "Hoàng Mai Linh", roles.get(RoleName.USER));
        seedUserIfAbsent("user5@lazamart.com", "123456", "Bùi Đức Mạnh", roles.get(RoleName.USER));
        seedUserIfAbsent("user6@lazamart.com", "123456", "Đỗ Khánh Vy", roles.get(RoleName.USER));
        seedUserIfAbsent("user7@lazamart.com", "123456", "Ngô Gia Huy", roles.get(RoleName.USER));
        seedUserIfAbsent("user8@lazamart.com", "123456", "Dương Thảo Nhi", roles.get(RoleName.USER));
        seedUserIfAbsent("user9@lazamart.com", "123456", "Phan Tuấn Kiệt", roles.get(RoleName.USER));
        seedUserIfAbsent("user10@lazamart.com", "123456", "Lý Bảo Trâm", roles.get(RoleName.USER));
    }

    private void seedUserIfAbsent(String email, String rawPassword, String displayName, Role role) {
        if (userRepository.findByEmail(email).isPresent()) {
            return;
        }

        User user = User.builder()
                .email(email)
                .password(passwordEncoder.encode(rawPassword))
                .displayName(displayName)
                .status(UserStatus.ACTIVE)
                .build();

        user.addRole(role);
        userRepository.save(user);

        log.info("Seeded default {} account: {}", role.getName(), email);
    }

    private Map<String, Category> seedDefaultCategories() {
        Map<String, Category> categoryMap = new HashMap<>();
        categoryMap.put("electronics", seedCategoryIfAbsent("electronics", "Điện tử & Laptop", "Laptop, màn hình và thiết bị văn phòng chính hãng"));
        categoryMap.put("gaming", seedCategoryIfAbsent("gaming-accessories", "Phụ kiện & Gaming", "Bàn phím cơ, chuột không dây, tai nghe chống ồn"));
        categoryMap.put("smart", seedCategoryIfAbsent("smart-devices", "Thiết bị thông minh", "Đồng hồ thông minh, loa và phụ kiện sạc nhanh"));
        categoryMap.put("books", seedCategoryIfAbsent("books-learning", "Sách & Công nghệ", "Sách lập trình, kiến trúc hệ thống và kỹ năng"));
        return categoryMap;
    }

    private Category seedCategoryIfAbsent(String slug, String name, String description) {
        return categoryRepository.findBySlug(slug)
                .orElseGet(() -> {
                    Category category = Category.builder()
                            .slug(slug)
                            .name(name)
                            .description(description)
                            .build();
                    log.info("Seeded category: {}", name);
                    return categoryRepository.save(category);
                });
    }

    private void seedDefaultProducts(Map<String, Category> categories) {
        Category electronics = categories.get("electronics");
        Category gaming = categories.get("gaming");
        Category smart = categories.get("smart");
        Category books = categories.get("books");

        seedProductIfAbsent("LAP-001", "MacBook Pro M4 14 inch 16GB/512GB", "Chip Apple M4 hiệu năng cao, màn hình Liquid Retina XDR", "https://images.unsplash.com/photo-1517336714731-489689fd1ca8?auto=format&fit=crop&w=600&q=80", "1599.00", 12, electronics);
        seedProductIfAbsent("LAP-002", "ThinkPad X1 Carbon Gen 12", "Siêu mỏng nhẹ 1.09kg, bàn phím chuẩn doanh nhân", "https://images.unsplash.com/photo-1496181133206-80ce9b88a853?auto=format&fit=crop&w=600&q=80", "1420.00", 8, electronics);
        seedProductIfAbsent("LAP-003", "Màn hình Dell UltraSharp 27 inch 4K", "Tấm nền IPS chuẩn màu 99% sRGB, cổng USB-C 90W", "https://images.unsplash.com/photo-1527443224154-c4a3942d3acf?auto=format&fit=crop&w=600&q=80", "549.00", 15, electronics);

        seedProductIfAbsent("GAM-001", "Bàn phím cơ Keychron Q1 Pro Wireless", "Khung nhôm CNC nguyên khối, hỗ trợ QMK/VIA, hot-swap", "https://images.unsplash.com/photo-1595225476474-87563907a212?auto=format&fit=crop&w=600&q=80", "189.00", 25, gaming);
        seedProductIfAbsent("GAM-002", "Chuột không dây Logitech MX Master 3S", "Cảm biến 8000 DPI, click siêu êm, cuộn MagSpeed", "https://images.unsplash.com/photo-1527864550417-7fd91fc51a46?auto=format&fit=crop&w=600&q=80", "99.00", 30, gaming);
        seedProductIfAbsent("GAM-003", "Tai nghe chống ồn Sony WH-1000XM5", "Chống ồn chủ động hàng đầu, pin 30 giờ, âm thanh Hi-Res", "https://images.unsplash.com/photo-1505740420928-5e560c06d30e?auto=format&fit=crop&w=600&q=80", "329.00", 4, gaming);
        seedProductIfAbsent("GAM-004", "Ghế công thái học Ergonomic Pro", "Tựa lưng lưới thoáng khí, ngả 135 độ, kê tay 4D", "https://images.unsplash.com/photo-1580480055273-228ff5388ef8?auto=format&fit=crop&w=600&q=80", "299.00", 0, gaming);

        seedProductIfAbsent("SMT-001", "Apple Watch Series 10 GPS 42mm", "Màn hình OLED góc nhìn rộng, đo nhịp tim và giấc ngủ", "https://images.unsplash.com/photo-1546868871-7041f2a55e12?auto=format&fit=crop&w=600&q=80", "399.00", 18, smart);
        seedProductIfAbsent("SMT-002", "Loa thông minh HomePod Mini", "Âm thanh 360 độ sống động, điều khiển nhà thông minh", "https://images.unsplash.com/photo-1589003077984-894e133dabab?auto=format&fit=crop&w=600&q=80", "95.00", 22, smart);
        seedProductIfAbsent("SMT-003", "Pin sạc dự phòng Anker 20000mAh 65W", "Sạc nhanh PD cho laptop và điện thoại, màn hình LED", "https://images.unsplash.com/photo-1609091839311-d5365f9ff1c5?auto=format&fit=crop&w=600&q=80", "69.00", 40, smart);

        seedProductIfAbsent("BOK-001", "Clean Architecture — Robert C. Martin", "Hướng dẫn thực hành thiết kế kiến trúc phần mềm bền vững", "https://images.unsplash.com/photo-1544716278-ca5e3f4abd8c?auto=format&fit=crop&w=600&q=80", "38.00", 50, books);
        seedProductIfAbsent("BOK-002", "Designing Data-Intensive Applications", "Kinh thánh về hệ thống phân tán, cơ sở dữ liệu và scale", "https://images.unsplash.com/photo-1532012197267-da84d127e765?auto=format&fit=crop&w=600&q=80", "49.00", 3, books);
    }

    private void seedProductIfAbsent(String sku, String name, String description, String thumbnail, String price, int stockQuantity, Category category) {
        var existing = productRepository.findBySku(sku);
        if (existing.isPresent()) {
            Product product = existing.get();
            if (product.getThumbnail() == null || product.getThumbnail().isBlank()) {
                product.setThumbnail(thumbnail);
                productRepository.save(product);
            }
            return;
        }

        Product product = Product.builder()
                .sku(sku)
                .name(name)
                .description(description)
                .thumbnail(thumbnail)
                .price(new BigDecimal(price))
                .stockQuantity(stockQuantity)
                .status(stockQuantity > 0 ? ProductStatus.ACTIVE : ProductStatus.OUT_OF_STOCK)
                .category(category)
                .build();

        productRepository.save(product);
        log.info("Seeded product: {} - {}", sku, name);
    }
}
