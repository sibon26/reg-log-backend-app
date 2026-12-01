package com.auth.backend.config;

import com.auth.backend.entity.*;
import com.auth.backend.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;

/**
 * Seeds users, 10 toy categories, 850 rich toy products (in batches of 100),
 * promo coupons, sample orders, and verified buyer reviews.
 */
@Component
public class ToyDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(ToyDataSeeder.class);

    private final ToyRepository toyRepository;
    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final CouponRepository couponRepository;
    private final OrderRepository orderRepository;
    private final ReviewRepository reviewRepository;
    private final PasswordEncoder passwordEncoder;
    private final JdbcTemplate jdbcTemplate;

    public ToyDataSeeder(ToyRepository toyRepository,
                         UserRepository userRepository,
                         CategoryRepository categoryRepository,
                         CouponRepository couponRepository,
                         OrderRepository orderRepository,
                         ReviewRepository reviewRepository,
                         PasswordEncoder passwordEncoder,
                         JdbcTemplate jdbcTemplate) {
        this.toyRepository = toyRepository;
        this.userRepository = userRepository;
        this.categoryRepository = categoryRepository;
        this.couponRepository = couponRepository;
        this.orderRepository = orderRepository;
        this.reviewRepository = reviewRepository;
        this.passwordEncoder = passwordEncoder;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(String... args) {
        migrateLegacyColumns();
        seedUsers();
        seedCategories();
        seedCoupons();
        seed850ToysIfNeeded();
        seedOrders();
        seedVerifiedReviews();
    }

    private void migrateLegacyColumns() {
        try {
            jdbcTemplate.execute("ALTER TABLE payments MODIFY COLUMN payment_method VARCHAR(30) NOT NULL");
            jdbcTemplate.execute("ALTER TABLE payments MODIFY COLUMN status VARCHAR(20) NOT NULL");
        } catch (Exception ignored) {}

        try {
            jdbcTemplate.execute("ALTER TABLE toys MODIFY COLUMN category VARCHAR(50) NOT NULL");
            jdbcTemplate.execute("ALTER TABLE toys MODIFY COLUMN description TEXT");
            jdbcTemplate.execute("UPDATE toys SET age_group = REPLACE(age_group, ' yrs', ' Years') WHERE age_group LIKE '% yrs'");
        } catch (Exception ignored) {}

        try {
            jdbcTemplate.execute("ALTER TABLE reviews MODIFY COLUMN comment TEXT NOT NULL");
        } catch (Exception ignored) {}
    }

    private void seedUsers() {
        if (!userRepository.existsByEmail("admin@playwonder.com")) {
            userRepository.save(User.builder()
                    .fullName("PlayWonder Store Admin")
                    .email("admin@playwonder.com")
                    .mobileNumber("9999999999")
                    .password(passwordEncoder.encode("Admin@123"))
                    .role("ROLE_ADMIN")
                    .enabled(true)
                    .build());
            log.info("Seeded Administrator account: admin@playwonder.com");
        }

        if (!userRepository.existsByEmail("user@playwonder.com")) {
            userRepository.save(User.builder()
                    .fullName("Demo Customer")
                    .email("user@playwonder.com")
                    .mobileNumber("8888888888")
                    .password(passwordEncoder.encode("User@123"))
                    .role("ROLE_USER")
                    .enabled(true)
                    .build());
            log.info("Seeded Customer account: user@playwonder.com");
        }

        if (!userRepository.existsByEmail("ananya@playwonder.com")) {
            userRepository.save(User.builder()
                    .fullName("Ananya Sharma")
                    .email("ananya@playwonder.com")
                    .mobileNumber("9811223344")
                    .password(passwordEncoder.encode("User@123"))
                    .role("ROLE_USER")
                    .enabled(true)
                    .build());
        }

        if (!userRepository.existsByEmail("rohan@playwonder.com")) {
            userRepository.save(User.builder()
                    .fullName("Rohan Verma")
                    .email("rohan@playwonder.com")
                    .mobileNumber("9822334455")
                    .password(passwordEncoder.encode("User@123"))
                    .role("ROLE_USER")
                    .enabled(true)
                    .build());
        }
    }

    private void seedCategories() {
        List<Category> desired = Arrays.asList(
                new Category("STEM_ROBOTICS", "STEM & Robotics", "Programmable robots, circuit labs, coding kits, and hydraulic engineering models", "🤖", true),
                new Category("ACTION_FIGURES", "Action Figures & Collectibles", "Articulated superhero figures, Transformers, anime collectibles, and blasters", "🦸", true),
                new Category("PLUSH", "Plush & Soft Toys", "Hypoallergenic velvet plushies, giant teddy bears, and sensory Squishmallows", "🧸", true),
                new Category("BUILDING_BLOCKS", "Building Blocks & Construction", "LEGO Technic sets, architectural landmarks, magnetic tiles, and wooden blocks", "🧱", true),
                new Category("BOARD_GAMES", "Board Games & Puzzles", "Family strategy board games, classic word duels, chess sets, and 3D jigsaw puzzles", "🎲", true),
                new Category("RC_VEHICLES", "RC Vehicles & Die-Cast", "4WD rock crawlers, HD camera stunt drones, Hot Wheels tracks, and die-cast cars", "🏎️", true),
                new Category("ARTS_CRAFTS", "Arts & Crafts", "Washable art studios, origami kits, pottery wheels, and Play-Doh creations", "🎨", true),
                new Category("DOLLS_PRETEND", "Dolls & Pretend Play", "Modular dreamhouses, wooden kitchen playsets, doctor kits, and fashion dolls", "🏠", true),
                new Category("OUTDOOR_SPORTS", "Outdoor & Sports Toys", "Junior cricket kits, balance bikes, bubble machines, and backyard obstacle sets", "⚽", true),
                new Category("BABY_SENSORY", "Baby & Toddler Sensory", "Musical play gyms, BPA-free stacking boats, Montessori wooden sorting toys", "👶", true)
        );

        for (Category cat : desired) {
            if (!categoryRepository.existsByCodeIgnoreCase(cat.getCode())) {
                categoryRepository.save(cat);
            }
        }
        log.info("Verified 10 toy categories in database.");
    }

    private void seedCoupons() {
        if (couponRepository.count() > 0) return;

        Coupon c1 = new Coupon();
        c1.setCode("PLAY10");
        c1.setDiscountType(DiscountType.PERCENTAGE);
        c1.setDiscountValue(new BigDecimal("10.00"));
        c1.setMinOrderAmount(new BigDecimal("500.00"));
        c1.setExpiryDate(LocalDate.now().plusMonths(6));
        c1.setUsageLimit(500);
        c1.setUsedCount(18);
        c1.setActive(true);

        Coupon c2 = new Coupon();
        c2.setCode("WELCOME200");
        c2.setDiscountType(DiscountType.FIXED);
        c2.setDiscountValue(new BigDecimal("200.00"));
        c2.setMinOrderAmount(new BigDecimal("1500.00"));
        c2.setExpiryDate(LocalDate.now().plusMonths(3));
        c2.setUsageLimit(200);
        c2.setUsedCount(12);
        c2.setActive(true);

        Coupon c3 = new Coupon();
        c3.setCode("TOYFEST20");
        c3.setDiscountType(DiscountType.PERCENTAGE);
        c3.setDiscountValue(new BigDecimal("20.00"));
        c3.setMinOrderAmount(new BigDecimal("4000.00"));
        c3.setExpiryDate(LocalDate.now().plusMonths(2));
        c3.setUsageLimit(100);
        c3.setUsedCount(5);
        c3.setActive(true);

        Coupon c4 = new Coupon();
        c4.setCode("SUMMER50");
        c4.setDiscountType(DiscountType.FIXED);
        c4.setDiscountValue(new BigDecimal("500.00"));
        c4.setMinOrderAmount(new BigDecimal("3000.00"));
        c4.setExpiryDate(LocalDate.now().minusDays(10));
        c4.setUsageLimit(50);
        c4.setUsedCount(50);
        c4.setActive(false);

        couponRepository.saveAll(Arrays.asList(c1, c2, c3, c4));
        log.info("Seeded 4 promo coupons.");
    }

    private void seed850ToysIfNeeded() {
        long existingCount = toyRepository.count();
        if (existingCount >= 800) {
            log.info("Toys catalog already holds {} products (>= 800). Skipping 850-item batch seed.", existingCount);
            return;
        }

        int targetNew = (int) (850 - existingCount);
        log.info("Catalog has {} toys. Batch-inserting {} unique toy products across 10 categories (batches of 100)...",
                existingCount, targetNew);

        ToyCategory[] categories = {
                ToyCategory.STEM_ROBOTICS,
                ToyCategory.ACTION_FIGURES,
                ToyCategory.PLUSH,
                ToyCategory.BUILDING_BLOCKS,
                ToyCategory.BOARD_GAMES,
                ToyCategory.RC_VEHICLES,
                ToyCategory.ARTS_CRAFTS,
                ToyCategory.DOLLS_PRETEND,
                ToyCategory.OUTDOOR_SPORTS,
                ToyCategory.BABY_SENSORY
        };

        String[] ageGroups = {"0-2 Years", "3-5 Years", "6-8 Years", "9-12 Years", "12+ Years"};
        String[] certifications = {"BIS IS-9873", "ASTM F963", "EN71 Certified", "BIS / ASTM F963"};

        Map<ToyCategory, String[]> brandsByCat = new EnumMap<>(ToyCategory.class);
        brandsByCat.put(ToyCategory.STEM_ROBOTICS, new String[]{"Smartivity", "LEGO Mindstorms", "Makeblock", "Snap Circuits", "VTech"});
        brandsByCat.put(ToyCategory.ACTION_FIGURES, new String[]{"Hasbro", "Marvel Legends", "Bandai", "McFarlane", "Transformers"});
        brandsByCat.put(ToyCategory.PLUSH, new String[]{"Squishmallows", "Aurora", "GUND", "Ty Beanie", "Hamleys"});
        brandsByCat.put(ToyCategory.BUILDING_BLOCKS, new String[]{"LEGO", "Magna-Tiles", "Mega Bloks", "Ravensburger", "Melissa & Doug"});
        brandsByCat.put(ToyCategory.BOARD_GAMES, new String[]{"Hasbro Gaming", "Catan Studio", "Mattel", "Skillmatics", "Funskool"});
        brandsByCat.put(ToyCategory.RC_VEHICLES, new String[]{"Hot Wheels", "DJI / Ryze", "Maisto", "Traxxas", "Bburago"});
        brandsByCat.put(ToyCategory.ARTS_CRAFTS, new String[]{"Crayola", "Play-Doh", "Faber-Castell", "Kinetic Sand", "Melissa & Doug"});
        brandsByCat.put(ToyCategory.DOLLS_PRETEND, new String[]{"Barbie", "Disney", "Fisher-Price", "Sylvanian Families", "Funskool"});
        brandsByCat.put(ToyCategory.OUTDOOR_SPORTS, new String[]{"Nerf", "Decathlon Kids", "Little Tikes", "Funskool", "Simba"});
        brandsByCat.put(ToyCategory.BABY_SENSORY, new String[]{"Fisher-Price", "VTech", "Funskool Giggles", "Chicco", "Melissa & Doug"});

        Map<ToyCategory, String[]> namesByCat = new EnumMap<>(ToyCategory.class);
        namesByCat.put(ToyCategory.STEM_ROBOTICS, new String[]{
                "Solar Rover Robotics Explorer Kit", "Hydraulic Robotic Arm STEM Lab", "Programmable Coding Bot Pro",
                "Electronic Circuit Snap Discovery Board", "3-in-1 Mars Planetary Lander Kit", "AI Voice Interactive STEM Companion",
                "Optical Microscope & Bio Lab Set", "Magnetic Levitation Train Science Kit", "DIY Mechanical Pinball Workshop"
        });
        namesByCat.put(ToyCategory.ACTION_FIGURES, new String[]{
                "Articulated Galactic Guardian Action Figure", "Mecha Titan Transforming Warrior", "Avenger Nano-Armor Collectible Figure",
                "Jurassic Velociraptor Roar & Strike Dino", "Cyber Ninja Dual-Blade Hero Figure", "Super Sonic Speedster Collector Pack",
                "Dragon Strike Deluxe Battle Figurine", "Space Ranger Jetpack Command Figure", "Legend Knight Titanium Armor Set"
        });
        namesByCat.put(ToyCategory.PLUSH, new String[]{
                "Marshmallow Velvet Panda Cuddle Plush", "Giant Cozy Cloud Bear Pillow Buddy", "Starry Woodland Fox Ultra-Soft Plush",
                "Pastel Unicorn Dreamland Plush Toy", "Weighted Calm Bunny Sensory Plush", "Arctic Penguin Snuggle Companion",
                "Golden Retriever Puppy Soft Plush", "Deep Sea Octopus Reversible Plushie", "Rainbow Koala Huggable Stuffed Toy"
        });
        namesByCat.put(ToyCategory.BUILDING_BLOCKS, new String[]{
                "Technic Turbo Hypercar Construction Set", "Architectural Skyline Landmark Bricks", "Illuminated 120-Piece Magnetic Tiles",
                "Medieval Castle Fortress Brick Kit", "Sustainable Hardwood City Blocks Set", "Space Shuttle Launchpad Tower Bricks",
                "3D Night Edition Crystal Landmark Puzzle", "Creator 3-in-1 Treehouse Explorer", "Express Steam Railway Wooden Track"
        });
        namesByCat.put(ToyCategory.BOARD_GAMES, new String[]{
                "World Landmark Property Trading Board Game", "Island Resource Strategy & Trade Game", "Deluxe Rotating Word Crossword Duel",
                "Smart Logic Labyrinth Brain Teaser", "Magnetic Tournament Travel Chess Set", "Wild Card Party Fast-Play Family Deck",
                "Treasure Mystery Detective Clue Game", "Guess & Sketch Family Charades Box", "Speed Cup Stacking Reflex Challenge"
        });
        namesByCat.put(ToyCategory.RC_VEHICLES, new String[]{
                "4WD All-Terrain Rock Crawler RC Truck", "HD Camera Mini Stunt Quadcopter Drone", "Die-Cast Championship Grand Prix Loop",
                "1:18 Scale Turbo Drift Racing Car", "Motorized Mega Garage T-Rex Playset", "Amphibious Stunt Flip 360 RC Rover",
                "Remote Control Construction Excavator", "High-Speed Formula Track Starter Pack", "Monster Smasher Big-Wheel Die-Cast Truck"
        });
        namesByCat.put(ToyCategory.ARTS_CRAFTS, new String[]{
                "Ultimate Washable Super Art Studio", "Motorized Pottery Wheel & Clay Studio", "Magic Glow-in-the-Dark Scratch Art Box",
                "Rainbow Sand Sculpting Play Tray", "Swirl Ice Cream Modeling Compound Station", "3D Origami Paper Folding Master Kit",
                "Wooden Friendship Bead Loom Designer", "Solar Print Botanical Craft Workshop", "Spirograph Geometric Spiral Drawing Kit"
        });
        namesByCat.put(ToyCategory.DOLLS_PRETEND, new String[]{
                "3-Story Modular Dreamhouse Playset", "Scandinavian Wooden Chef Kitchen Set", "Deluxe Pediatric Doctor Pretend Clinic",
                "Royal Ice Palace Musical Doll Castle", "Artisan Bakery & Espresso Cafe Counter", "Woodland Cottage Bunny Family House",
                "Fashion Designer Runway Studio Kit", "Grocery Supermarket Checkout Play Store", "Travel Vet Pet Care Grooming Backpack"
        });
        namesByCat.put(ToyCategory.OUTDOOR_SPORTS, new String[]{
                "Motorized Rapid-Fire Foam Blaster", "Junior Pro Cricket Bat & Stump Kit", "LED Light-Up Scooter & Safety Deck",
                "Automatic Bubble Tornado Party Machine", "Backyard Ninja Agility Obstacle Course", "Pop-Up Dual Target Soccer Goal Set",
                "Ring Toss & Lawn Bowling Carnival Pack", "Hydro Splash Water Slide Sprayer Mat", "Balance Bike Explorer Training Rider"
        });
        namesByCat.put(ToyCategory.BABY_SENSORY, new String[]{
                "Deluxe Musical Kick & Play Piano Gym", "BPA-Free Rainbow Stacking Water Boats", "Montessori Wooden Shape & Color Sorter",
                "Soft Crinkle Safari Cloth Discovery Book", "Spinning Sensory Suction Cup Bath Set", "Pull-Along Xylophone Musical Caterpillar",
                "First Touch Peek-a-Boo Sensory Cube", "Silicone Teething Rings & Rattle Tower", "Light-Up Tummy Time Rolling Drum"
        });

        Map<ToyCategory, String> materialsByCat = new EnumMap<>(ToyCategory.class);
        materialsByCat.put(ToyCategory.STEM_ROBOTICS, "Engineered ABS & Copper Circuitry");
        materialsByCat.put(ToyCategory.ACTION_FIGURES, "Articulated PVC & Die-Cast Alloy");
        materialsByCat.put(ToyCategory.PLUSH, "Hypoallergenic Velvet Microfiber");
        materialsByCat.put(ToyCategory.BUILDING_BLOCKS, "High-Grade ABS Polymer");
        materialsByCat.put(ToyCategory.BOARD_GAMES, "Heavyweight Linen Cardstock & Wood");
        materialsByCat.put(ToyCategory.RC_VEHICLES, "Carbon-Composite & Alloy Frame");
        materialsByCat.put(ToyCategory.ARTS_CRAFTS, "Non-Toxic Washable Compound & Paper");
        materialsByCat.put(ToyCategory.DOLLS_PRETEND, "FSC Hardwood & BPA-Free Plastic");
        materialsByCat.put(ToyCategory.OUTDOOR_SPORTS, "Weatherproof Impact Polymer");
        materialsByCat.put(ToyCategory.BABY_SENSORY, "Food-Grade Silicone & Organic Cotton");

        Map<ToyCategory, String> imageByCat = new EnumMap<>(ToyCategory.class);
        imageByCat.put(ToyCategory.STEM_ROBOTICS, "https://images.unsplash.com/photo-1535378917042-10a22c95931a?auto=format&fit=crop&w=800&q=80");
        imageByCat.put(ToyCategory.ACTION_FIGURES, "https://images.unsplash.com/photo-1607604276583-eef5d076aa5f?auto=format&fit=crop&w=800&q=80");
        imageByCat.put(ToyCategory.PLUSH, "https://images.unsplash.com/photo-1559454403-b8fb88521f11?auto=format&fit=crop&w=800&q=80");
        imageByCat.put(ToyCategory.BUILDING_BLOCKS, "https://images.unsplash.com/photo-1585366119957-e9730b6d0f60?auto=format&fit=crop&w=800&q=80");
        imageByCat.put(ToyCategory.BOARD_GAMES, "https://images.unsplash.com/photo-1610890716171-6b1bb98ffd09?auto=format&fit=crop&w=800&q=80");
        imageByCat.put(ToyCategory.RC_VEHICLES, "https://images.unsplash.com/photo-1596461404969-9ae70f2830c1?auto=format&fit=crop&w=800&q=80");
        imageByCat.put(ToyCategory.ARTS_CRAFTS, "https://images.unsplash.com/photo-1513364776144-60967b0f800f?auto=format&fit=crop&w=800&q=80");
        imageByCat.put(ToyCategory.DOLLS_PRETEND, "https://images.unsplash.com/photo-1581557991964-125469da3b8a?auto=format&fit=crop&w=800&q=80");
        imageByCat.put(ToyCategory.OUTDOOR_SPORTS, "https://images.unsplash.com/photo-1566576912321-d58ddd7a6088?auto=format&fit=crop&w=800&q=80");
        imageByCat.put(ToyCategory.BABY_SENSORY, "https://images.unsplash.com/photo-1515488042361-ee00e0ddd4e4?auto=format&fit=crop&w=800&q=80");

        String[] editions = {
                "Classic Edition", "Pro Series", "Deluxe Pack", "Collector's Edition",
                "Starter Bundle", "Studio Set", "Mega Pack", "Master Kit", "Signature Edition", "Discovery Box"
        };

        Random rng = new Random(20261201L);
        List<Toy> batch = new ArrayList<>(100);
        int inserted = 0;

        for (int i = 0; i < targetNew; i++) {
            ToyCategory cat = categories[i % categories.length];
            String[] catNames = namesByCat.get(cat);
            String[] catBrands = brandsByCat.get(cat);

            String baseName = catNames[(i / categories.length) % catNames.length];
            String brand = catBrands[(i + (i / 10)) % catBrands.length];
            String edition = editions[(i / 90) % editions.length];
            int modelCode = 100 + i;

            String fullName = brand + " " + baseName + " — " + edition + " #" + modelCode;
            String ageGroup = (cat == ToyCategory.BABY_SENSORY)
                    ? "0-2 Years"
                    : ageGroups[(i + (i / 10)) % ageGroups.length];
            String cert = certifications[i % certifications.length];

            // Realistic pricing from ₹399 to ₹14,999 with ~40% discounted
            int basePriceInt = 399 + rng.nextInt(96) * 125;
            BigDecimal mrp = BigDecimal.valueOf(basePriceInt + 200 + rng.nextInt(10) * 100L).setScale(2, RoundingMode.HALF_UP);
            BigDecimal price = BigDecimal.valueOf(basePriceInt).setScale(2, RoundingMode.HALF_UP);
            BigDecimal discountPrice = (i % 5 < 2)
                    ? price.multiply(new BigDecimal("0.85")).setScale(0, RoundingMode.HALF_UP).setScale(2, RoundingMode.HALF_UP)
                    : null;

            // Varied stock: ~6% out of stock (0), ~10% low stock (1-9), rest healthy (15-180)
            int stock;
            if (i % 17 == 0) {
                stock = 0;
            } else if (i % 10 == 0) {
                stock = 1 + rng.nextInt(9);
            } else {
                stock = 15 + rng.nextInt(165);
            }

            double rating = Math.round((4.1 + rng.nextDouble() * 0.9) * 10.0) / 10.0;
            int reviews = 18 + rng.nextInt(640);

            String desc = String.format(
                    "Designed by %s for %s explorers, the %s sparks hours of imaginative, screen-free engagement. " +
                    "Crafted from %s with child-friendly smooth finishes, it encourages spatial reasoning, fine motor coordination, and creative problem solving. " +
                    "Independently tested to meet %s safety standards for worry-free everyday play at home or in classrooms.",
                    brand, ageGroup, baseName, materialsByCat.get(cat).toLowerCase(), cert
            );

            Toy toy = Toy.builder()
                    .name(fullName)
                    .brand(brand)
                    .category(cat)
                    .ageGroup(ageGroup)
                    .material(materialsByCat.get(cat))
                    .safetyCertified(true)
                    .price(discountPrice != null ? discountPrice : price)
                    .mrp(mrp)
                    .stockQuantity(stock)
                    .imageUrl(imageByCat.get(cat))
                    .description(desc)
                    .rating(rating)
                    .reviewCount(reviews)
                    .build();

            toy.setDiscountPrice(discountPrice);
            toy.setSafetyCertification(cert);
            toy.setFeatured(i < 20 || i % 35 == 0);

            batch.add(toy);

            if (batch.size() == 100) {
                toyRepository.saveAll(batch);
                inserted += batch.size();
                batch.clear();
            }
        }

        if (!batch.isEmpty()) {
            toyRepository.saveAll(batch);
            inserted += batch.size();
        }

        log.info("Successfully batch-seeded {} unique toy products! Total catalog size: {}", inserted, toyRepository.count());
    }

    private void seedOrders() {
        if (orderRepository.count() > 0) return;

        List<Toy> toys = toyRepository.findAll();
        if (toys.size() < 6) return;

        User demoUser = userRepository.findByEmail("user@playwonder.com").orElse(null);
        User ananya = userRepository.findByEmail("ananya@playwonder.com").orElse(demoUser);
        User rohan = userRepository.findByEmail("rohan@playwonder.com").orElse(demoUser);
        if (demoUser == null) return;

        Order o1 = buildSampleOrder("ORD-20261001", demoUser, "42 MG Road, Indiranagar", "Bengaluru", "560038",
                OrderStatus.DELIVERED, "PAID", "UPI", toys.get(0), 1, "PLAY10");
        Order o2 = buildSampleOrder("ORD-20261002", ananya, "18 Marine Drive", "Mumbai", "400020",
                OrderStatus.SHIPPED, "PAID", "CARD", toys.get(1), 1, null);
        Order o3 = buildSampleOrder("ORD-20261003", rohan, "7B Park Street", "Kolkata", "700016",
                OrderStatus.PACKED, "PAID", "NET_BANKING", toys.get(3), 2, "WELCOME200");
        Order o4 = buildSampleOrder("ORD-20261004", demoUser, "42 MG Road, Indiranagar", "Bengaluru", "560038",
                OrderStatus.DELIVERED, "PAID", "RAZORPAY", toys.get(4), 1, null);
        Order o5 = buildSampleOrder("ORD-20261005", ananya, "18 Marine Drive", "Mumbai", "400020",
                OrderStatus.PENDING, "PENDING", "UPI", toys.get(5), 1, null);
        Order o6 = buildSampleOrder("ORD-20261006", rohan, "7B Park Street", "Kolkata", "700016",
                OrderStatus.CANCELLED, "REFUNDED", "CARD", toys.get(2), 1, null);

        orderRepository.saveAll(Arrays.asList(o1, o2, o3, o4, o5, o6));
        log.info("Seeded 6 sample orders across statuses.");
    }

    private Order buildSampleOrder(String orderNum, User u, String addr, String city, String pin,
                                   OrderStatus status, String payStatus, String method, Toy toy, int qty, String coupon) {
        Order order = new Order();
        order.setOrderNumber(orderNum);
        order.setUserId(u.getId());
        order.setCustomerName(u.getFullName());
        order.setCustomerEmail(u.getEmail());
        order.setShippingAddress(addr);
        order.setShippingCity(city);
        order.setShippingPincode(pin);
        order.setShippingPhone(u.getMobileNumber());
        order.setStatus(status);
        order.setPaymentStatus(payStatus);
        order.setPaymentMethod(method);
        order.setCouponCode(coupon);

        OrderItem item = new OrderItem(toy.getId(), toy.getName(), toy.getBrand(), toy.getImageUrl(), qty, toy.getPrice());
        order.addItem(item);
        BigDecimal sub = item.getLineTotal();
        BigDecimal disc = "PLAY10".equals(coupon)
                ? sub.multiply(new BigDecimal("0.10"))
                : ("WELCOME200".equals(coupon) ? new BigDecimal("200.00") : BigDecimal.ZERO);
        order.setSubtotal(sub);
        order.setDiscountAmount(disc);
        order.setTotalAmount(sub.subtract(disc).max(BigDecimal.ZERO));
        return order;
    }

    private void seedVerifiedReviews() {
        if (reviewRepository.count() > 0) return;

        List<Toy> toys = toyRepository.findAll();
        User demoUser = userRepository.findByEmail("user@playwonder.com").orElse(null);
        User ananya = userRepository.findByEmail("ananya@playwonder.com").orElse(demoUser);
        User rohan = userRepository.findByEmail("rohan@playwonder.com").orElse(demoUser);
        if (toys.size() < 5 || demoUser == null) return;

        List<Review> reviews = Arrays.asList(
                new Review(toys.get(0), demoUser, 5, "Awesome quality & build!",
                        "Incredible collector build! Kept my son and me engaged all weekend. Packaging arrived in mint condition.", true),
                new Review(toys.get(1), ananya, 5, "Kids play non-stop",
                        "My child loves playing with this every evening. Very sturdy material and smooth child-safe edges.", true),
                new Review(toys.get(2), rohan, 4, "Great educational value",
                        "Really thoughtful learning toy. Colors are vibrant and assembly instructions were crystal clear.", true),
                new Review(toys.get(3), demoUser, 5, "Authentic finish & safe",
                        "Great attention to detail and BIS certified quality gives real peace of mind.", true),
                new Review(toys.get(4), ananya, 1, "Suspicious Promo",
                        "BUY FREE COINS AT spam-promo-link-example.xyz !!!", false)
        );
        reviewRepository.saveAll(reviews);
        log.info("Seeded {} toy reviews for moderation & product detail pages.", reviews.size());
    }
}
