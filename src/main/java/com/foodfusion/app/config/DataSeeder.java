package com.foodfusion.app.config;

import com.foodfusion.app.model.*;
import com.foodfusion.app.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final AddressRepository addressRepository;
    private final RestaurantRepository restaurantRepository;
    private final MenuItemRepository menuItemRepository;
    private final CouponRepository couponRepository;
    private final ReviewRepository reviewRepository;
    private final OrderRepository orderRepository;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(
            UserRepository userRepository,
            AddressRepository addressRepository,
            RestaurantRepository restaurantRepository,
            MenuItemRepository menuItemRepository,
            CouponRepository couponRepository,
            ReviewRepository reviewRepository,
            OrderRepository orderRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.addressRepository = addressRepository;
        this.restaurantRepository = restaurantRepository;
        this.menuItemRepository = menuItemRepository;
        this.couponRepository = couponRepository;
        this.reviewRepository = reviewRepository;
        this.orderRepository = orderRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (restaurantRepository.count() > 0) {
            return;
        }

        // 1. Seed Demo Users
        User customer = new User();
        customer.setName("Sakshi Dwivedi");
        customer.setEmail("user@foodfusion.com");
        customer.setPasswordHash(passwordEncoder.encode("user123"));
        customer.setPhone("+91 98765 43210");
        customer.setRole(User.Role.USER);
        customer.setWalletBalance(1250.0);
        customer = userRepository.save(customer);

        User admin = new User();
        admin.setName("FoodFusion Partner Admin");
        admin.setEmail("admin@foodfusion.com");
        admin.setPasswordHash(passwordEncoder.encode("admin123"));
        admin.setPhone("+91 99999 00000");
        admin.setRole(User.Role.ADMIN);
        admin.setWalletBalance(5000.0);
        admin = userRepository.save(admin);

        User foodie = new User();
        foodie.setName("Aarav Sharma");
        foodie.setEmail("aarav@foodfusion.com");
        foodie.setPasswordHash(passwordEncoder.encode("user123"));
        foodie.setPhone("+91 98111 22334");
        foodie.setRole(User.Role.USER);
        foodie = userRepository.save(foodie);

        // 2. Seed Addresses
        Address addr1 = new Address();
        addr1.setUser(customer);
        addr1.setLabel("Home");
        addr1.setStreet("402, Emerald Residency, 12th Main Road, Indiranagar");
        addr1.setLandmark("Indiranagar Metro Station");
        addr1.setCity("Bengaluru");
        addr1.setPincode("560038");
        addr1.setDefault(true);
        addressRepository.save(addr1);

        Address addr2 = new Address();
        addr2.setUser(customer);
        addr2.setLabel("Work");
        addr2.setStreet("Tower B, 5th Floor, Embassy TechVillage, Outer Ring Road");
        addr2.setLandmark("Bellandur Gate");
        addr2.setCity("Bengaluru");
        addr2.setPincode("560103");
        addr2.setDefault(false);
        addressRepository.save(addr2);

        // 3. Seed Coupons
        seedCoupon("FUSION50", "50% OFF up to ₹150 on orders above ₹249", Coupon.DiscountType.PERCENT, 50.0, 150.0, 249.0);
        seedCoupon("WELCOME100", "Flat ₹100 OFF on orders above ₹399", Coupon.DiscountType.FLAT, 100.0, 100.0, 399.0);
        seedCoupon("FEAST20", "20% OFF up to ₹200 on party orders above ₹699", Coupon.DiscountType.PERCENT, 20.0, 200.0, 699.0);
        seedCoupon("FREEDEL", "Flat ₹40 OFF covering delivery on orders above ₹199", Coupon.DiscountType.FLAT, 40.0, 40.0, 199.0);

        // 4. Seed Restaurants & Menus
        Restaurant r1 = seedRestaurant(
                "Royal Biryani Darbar", "royal-biryani-darbar",
                "Slow-cooked Hyderabadi & Lucknowi Dum Biryanis",
                "Biryani, North Indian, Mughlai, Kebabs",
                "Bengaluru", "Indiranagar", "100 Feet Road, Indiranagar, Bengaluru",
                4.6, 4280, 28, 600,
                "https://images.unsplash.com/photo-1563379091339-03b21ab4a4f8?auto=format&fit=crop&w=900&q=80",
                "https://images.unsplash.com/photo-1633945274405-b6c8069047b0?auto=format&fit=crop&w=1400&q=80",
                false, true, "50% OFF up to ₹150", true, true, 1.8
        );
        addMenu(r1, "Hyderabadi Chicken Dum Biryani", "Aromatic long-grain basmati rice layered with saffron, mint, and tender marinated chicken.", "Biryani & Rice", 349.0, 399.0, false, true, 4.7, "Medium", "https://images.unsplash.com/photo-1563379091339-03b21ab4a4f8?auto=format&fit=crop&w=500&q=80");
        addMenu(r1, "Subz Nizami Veg Biryani", "Char-grilled seasonal vegetables & paneer cooked on dum with rose water and whole spices.", "Biryani & Rice", 279.0, 320.0, true, true, 4.5, "Medium", "https://images.unsplash.com/photo-1589302168068-964664d93dc0?auto=format&fit=crop&w=500&q=80");
        addMenu(r1, "Mutton Galouti Kebab (4 Pcs)", "Melt-in-mouth Lucknowi minced lamb kebabs served with ulte tawe ka paratha.", "Starters", 389.0, null, false, true, 4.8, "Medium", "https://images.unsplash.com/photo-1599487488170-d11ec9c172f0?auto=format&fit=crop&w=500&q=80");
        addMenu(r1, "Paneer Tikka Angara", "Smoky cottage cheese cubes marinated in hung curd, Kashmiri chili, and carom seeds.", "Starters", 269.0, null, true, false, 4.4, "Spicy", "https://images.unsplash.com/photo-1567188040759-fb8a883dc6d8?auto=format&fit=crop&w=500&q=80");
        addMenu(r1, "Butter Chicken Masala", "Tandoori chicken simmered in velvety tomato-cashew makhani gravy.", "Main Course", 339.0, null, false, false, 4.6, "Mild", "https://images.unsplash.com/photo-1603894584373-5ac82b2ae398?auto=format&fit=crop&w=500&q=80");
        addMenu(r1, "Butter Garlic Naan", "Tandoor-baked flatbread brushed with roasted garlic and salted butter.", "Breads", 69.0, null, true, false, 4.5, "Mild", "https://images.unsplash.com/photo-1626074353765-517a681e40be?auto=format&fit=crop&w=500&q=80");
        addMenu(r1, "Shahi Gulab Jamun (2 Pcs)", "Warm khoya dumplings soaked in cardamom-saffron sugar syrup.", "Desserts", 119.0, null, true, true, 4.7, "Mild", "https://images.unsplash.com/photo-1666190092159-3171cf0fbb12?auto=format&fit=crop&w=500&q=80");

        Restaurant r2 = seedRestaurant(
                "Crust & Fire Woodfired Pizza", "crust-and-fire-pizza",
                "72-hour fermented Neapolitan sourdough pizzas",
                "Pizza, Italian, Pasta, Desserts",
                "Bengaluru", "Koramangala", "80 Feet Road, 4th Block, Koramangala, Bengaluru",
                4.5, 3150, 25, 700,
                "https://images.unsplash.com/photo-1513104890138-7c749659a591?auto=format&fit=crop&w=900&q=80",
                "https://images.unsplash.com/photo-1574071318508-1cdbab80d002?auto=format&fit=crop&w=1400&q=80",
                false, true, "₹125 OFF above ₹499", true, false, 2.5
        );
        addMenu(r2, "Classic Margherita Burrata", "San Marzano tomato sauce, fresh basil, EVOO, and creamy artisanal burrata.", "Recommended", 399.0, 449.0, true, true, 4.7, "Mild", "https://images.unsplash.com/photo-1574071318508-1cdbab80d002?auto=format&fit=crop&w=500&q=80");
        addMenu(r2, "Smoked Pepperoni & Hot Honey", "Crispy pork pepperoni, fior di latte mozzarella, drizzled with chili-infused honey.", "Recommended", 489.0, null, false, true, 4.8, "Medium", "https://images.unsplash.com/photo-1628840042765-356cda07504e?auto=format&fit=crop&w=500&q=80");
        addMenu(r2, "Truffle Mushroom Arrabbiata Pasta", "Penne tossed in roasted garlic tomato chili sauce with wild mushrooms and truffle oil.", "Main Course", 349.0, null, true, false, 4.4, "Medium", "https://images.unsplash.com/photo-1621996346565-e3dbc646d9a9?auto=format&fit=crop&w=500&q=80");
        addMenu(r2, "Cheesy Garlic Pull-Apart Bread", "Warm herb-buttered focaccia stuffed with mozzarella & cheddar.", "Starters", 199.0, null, true, true, 4.6, "Mild", "https://images.unsplash.com/photo-1573140247632-f8fd74997d5c?auto=format&fit=crop&w=500&q=80");
        addMenu(r2, "Classic Italian Tiramisu", "Espresso-soaked savoiardi layered with whipped mascarpone and Dutch cocoa.", "Desserts", 249.0, null, true, true, 4.8, "Mild", "https://images.unsplash.com/photo-1571877227200-a0d98ea607e9?auto=format&fit=crop&w=500&q=80");

        Restaurant r3 = seedRestaurant(
                "SmashCraft Burgers", "smashcraft-burgers",
                "Double-smashed crispy edge burgers & loaded shakes",
                "Burger, American, Fast Food, Beverages",
                "Bengaluru", "HSR Layout", "27th Main Road, Sector 1, HSR Layout, Bengaluru",
                4.4, 2890, 22, 450,
                "https://images.unsplash.com/photo-1568901346375-23c9450c58cd?auto=format&fit=crop&w=900&q=80",
                "https://images.unsplash.com/photo-1550547660-d9450f859349?auto=format&fit=crop&w=1400&q=80",
                false, true, "Flat 40% OFF", true, true, 3.1
        );
        addMenu(r3, "Double Truffle Smash Burger", "Two seared buff patties, aged cheddar, caramelized onions, and truffle aioli on brioche.", "Recommended", 319.0, 359.0, false, true, 4.6, "Mild", "https://images.unsplash.com/photo-1568901346375-23c9450c58cd?auto=format&fit=crop&w=500&q=80");
        addMenu(r3, "Crispy Peri-Peri Paneer Burger", "Panko-crusted spiced cottage cheese fillet, pickled jalapenos, and chipotle slaw.", "Recommended", 249.0, null, true, true, 4.5, "Spicy", "https://images.unsplash.com/photo-1550547660-d9450f859349?auto=format&fit=crop&w=500&q=80");
        addMenu(r3, "Loaded Cajun Fries", "Crispy skin-on fries topped with cheddar cheese sauce and Cajun dust.", "Starters", 169.0, null, true, false, 4.3, "Medium", "https://images.unsplash.com/photo-1573080496219-bb080dd4f877?auto=format&fit=crop&w=500&q=80");
        addMenu(r3, "Belgian Dark Chocolate Shake", "Thick hand-spun milkshake blended with 54% Belgian couverture chocolate.", "Beverages", 189.0, null, true, true, 4.7, "Mild", "https://images.unsplash.com/photo-1572490122747-3968b75cc699?auto=format&fit=crop&w=500&q=80");

        Restaurant r4 = seedRestaurant(
                "Udupi Sattva Kitchen", "udupi-sattva-kitchen",
                "100% Pure Veg South Indian filter coffee & dosas",
                "South Indian, Thali, Healthy, Beverages",
                "Bengaluru", "Jayanagar", "4th Block, 11th Main, Jayanagar, Bengaluru",
                4.7, 5120, 20, 300,
                "https://images.unsplash.com/photo-1668236543090-82eba5ee5976?auto=format&fit=crop&w=900&q=80",
                "https://images.unsplash.com/photo-1589301760014-d929f3979dbc?auto=format&fit=crop&w=1400&q=80",
                true, true, "20% OFF up to ₹80", true, false, 2.2
        );
        addMenu(r4, "Ghee Roast Masala Dosa", "Crisp golden dosa roasted in pure A2 cow ghee with spiced potato palya and 3 chutneys.", "Recommended", 149.0, null, true, true, 4.8, "Mild", "https://images.unsplash.com/photo-1668236543090-82eba5ee5976?auto=format&fit=crop&w=500&q=80");
        addMenu(r4, "Thatte Idli & Vada Combo", "Steamed plate idli paired with crispy medu vada, sambar, and coconut chutney.", "Starters", 119.0, null, true, true, 4.6, "Mild", "https://images.unsplash.com/photo-1589301760014-d929f3979dbc?auto=format&fit=crop&w=500&q=80");
        addMenu(r4, "South Indian Mini Meals Thali", "Rice, sambar, rasam, 2 poriyals, curd, papad, and Mysore pak.", "Main Course", 229.0, 259.0, true, false, 4.6, "Mild", "https://images.unsplash.com/photo-1546833999-b9f581a1996d?auto=format&fit=crop&w=500&q=80");
        addMenu(r4, "Kumbakonam Filter Coffee", "Traditional brass-degara decoction coffee frothed with farm-fresh milk.", "Beverages", 65.0, null, true, true, 4.9, "Mild", "https://images.unsplash.com/photo-1514432324607-a09d9b4aefdd?auto=format&fit=crop&w=500&q=80");

        Restaurant r5 = seedRestaurant(
                "Wok & Bamboo Asian Bistro", "wok-and-bamboo",
                "High-flame Pan-Asian dimsums, ramen & stir-fries",
                "Chinese, Asian, Rolls, Desserts",
                "Bengaluru", "MG Road", "Church Street, Shanthala Nagar, Bengaluru",
                4.3, 1940, 34, 650,
                "https://images.unsplash.com/photo-1585032226651-759b368d7246?auto=format&fit=crop&w=900&q=80",
                "https://images.unsplash.com/photo-1569718212165-3a8278d5f624?auto=format&fit=crop&w=1400&q=80",
                false, true, "Free Spring Roll above ₹499", false, false, 3.6
        );
        addMenu(r5, "Chili Garlic Hakka Noodles", "Wok-tossed noodles with crisp bok choy, bell peppers, and house chili oil.", "Main Course", 259.0, null, true, true, 4.4, "Spicy", "https://images.unsplash.com/photo-1585032226651-759b368d7246?auto=format&fit=crop&w=500&q=80");
        addMenu(r5, "Crystal Veg Dimsum Basket (6 Pcs)", "Steamed translucent dumplings stuffed with water chestnut, shiitake, and edamame.", "Starters", 279.0, null, true, true, 4.5, "Mild", "https://images.unsplash.com/photo-1563245372-f21724e3856d?auto=format&fit=crop&w=500&q=80");
        addMenu(r5, "Spicy Chicken Ramen Bowl", "12-hour slow-simmered broth, grilled chashu chicken, soft egg, and nori.", "Main Course", 399.0, 449.0, false, true, 4.7, "Spicy", "https://images.unsplash.com/photo-1569718212165-3a8278d5f624?auto=format&fit=crop&w=500&q=80");
        addMenu(r5, "Crispy Honey Chili Lotus Stem", "Crunchy lotus stem tossed in caramelized chili honey & toasted sesame.", "Starters", 269.0, null, true, false, 4.4, "Medium", "https://images.unsplash.com/photo-1541696432-82c6da8ce7bf?auto=format&fit=crop&w=500&q=80");

        Restaurant r6 = seedRestaurant(
                "Green Bowl & Co.", "green-bowl-co",
                "Chef-crafted protein bowls, cold-pressed juices & wraps",
                "Healthy, Rolls, Beverages, Desserts",
                "Bengaluru", "Indiranagar", "12th Main, HAL 2nd Stage, Indiranagar, Bengaluru",
                4.5, 1430, 24, 500,
                "https://images.unsplash.com/photo-1546069901-ba9599a7e63c?auto=format&fit=crop&w=900&q=80",
                "https://images.unsplash.com/photo-1512621776951-a57141f2eefd?auto=format&fit=crop&w=1400&q=80",
                true, true, "25% OFF on Healthy Bowls", false, false, 1.5
        );
        addMenu(r6, "Peri-Peri Paneer Quinoa Bowl", "Herb quinoa, roasted sweet potato, avocado, charred paneer, and tahini dressing.", "Recommended", 299.0, 349.0, true, true, 4.6, "Medium", "https://images.unsplash.com/photo-1546069901-ba9599a7e63c?auto=format&fit=crop&w=500&q=80");
        addMenu(r6, "Mediterranean Falafel Wrap", "Whole-wheat tortilla loaded with baked falafel, hummus, pickled turnips, and feta.", "Starters", 239.0, null, true, false, 4.4, "Mild", "https://images.unsplash.com/photo-1626700051175-6818013e1d4f?auto=format&fit=crop&w=500&q=80");
        addMenu(r6, "Berry Chia Smoothie Bowl", "Acai-strawberry blend topped with toasted granola, kiwi, and pumpkin seeds.", "Desserts", 259.0, null, true, true, 4.7, "Mild", "https://images.unsplash.com/photo-1590301157890-4810ed352733?auto=format&fit=crop&w=500&q=80");

        Restaurant r7 = seedRestaurant(
                "Bombay Roll & Kebab Factory", "bombay-roll-kebab",
                "Flaky rumali kathi rolls & charcoal tikkas till 3 AM",
                "Rolls, North Indian, Fast Food, Biryani",
                "Mumbai", "Bandra West", "16th Road, Pali Hill, Bandra West, Mumbai",
                4.5, 3670, 26, 400,
                "https://images.unsplash.com/photo-1626700051175-6818013e1d4f?auto=format&fit=crop&w=900&q=80",
                "https://images.unsplash.com/photo-1599487488170-d11ec9c172f0?auto=format&fit=crop&w=1400&q=80",
                false, true, "50% OFF up to ₹100", true, false, 2.0
        );
        addMenu(r7, "Double Chicken Tikka Kathi Roll", "Char-grilled chicken tikka, egg-lined flaky paratha, mint chutney, and pickled onions.", "Recommended", 229.0, null, false, true, 4.7, "Medium", "https://images.unsplash.com/photo-1626700051175-6818013e1d4f?auto=format&fit=crop&w=500&q=80");
        addMenu(r7, "Paneer Makhani Roll", "Smoky paneer cubes tossed in makhani sauce wrapped in Malabar paratha.", "Recommended", 199.0, null, true, true, 4.5, "Mild", "https://images.unsplash.com/photo-1567188040759-fb8a883dc6d8?auto=format&fit=crop&w=500&q=80");
        addMenu(r7, "Masala Chaas", "Chilled spiced buttermilk with roasted cumin and fresh coriander.", "Beverages", 79.0, null, true, false, 4.4, "Mild", "https://images.unsplash.com/photo-1551024709-8f23befc6f87?auto=format&fit=crop&w=500&q=80");

        Restaurant r8 = seedRestaurant(
                "Old Delhi Thali & Chaat", "old-delhi-thali",
                "Rich Chandni Chowk curries, stuffed parathas & royal thalis",
                "North Indian, Thali, Desserts",
                "Delhi NCR", "Connaught Place", "Outer Circle, Block M, Connaught Place, New Delhi",
                4.6, 4890, 30, 550,
                "https://images.unsplash.com/photo-1585937421612-70a008356fbe?auto=format&fit=crop&w=900&q=80",
                "https://images.unsplash.com/photo-1546833999-b9f581a1996d?auto=format&fit=crop&w=1400&q=80",
                true, true, "Flat ₹100 OFF above ₹399", true, false, 2.8
        );
        addMenu(r8, "Maharaja Pure Veg Deluxe Thali", "Dal Makhani, Paneer Lababdar, Chole, Jeera Rice, 2 Butter Naan, Raita & Gulab Jamun.", "Main Course", 349.0, 399.0, true, true, 4.7, "Medium", "https://images.unsplash.com/photo-1546833999-b9f581a1996d?auto=format&fit=crop&w=500&q=80");
        addMenu(r8, "Amritsari Chole Bhature", "Fluffy golden bhaturas served with slow-simmered Pindi chole & spiced aloo.", "Recommended", 199.0, null, true, true, 4.8, "Medium", "https://images.unsplash.com/photo-1626132647523-66f5bf380027?auto=format&fit=crop&w=500&q=80");
        addMenu(r8, "Kesar Mango Lassi", "Thick churned yogurt blended with Alphonso mango pulp & saffron.", "Beverages", 129.0, null, true, false, 4.6, "Mild", "https://images.unsplash.com/photo-1527661591475-527312dd65f5?auto=format&fit=crop&w=500&q=80");

        Restaurant r9 = seedRestaurant(
                "Sugar & Crumb Patisserie", "sugar-and-crumb",
                "Belgian waffles, molten cheesecakes & artisanal pastries",
                "Desserts, Beverages",
                "Hyderabad", "Jubilee Hills", "Road No. 36, Jubilee Hills, Hyderabad",
                4.8, 2240, 22, 400,
                "https://images.unsplash.com/photo-1578985545062-69928b1d9587?auto=format&fit=crop&w=900&q=80",
                "https://images.unsplash.com/photo-1551024601-bec78aea704b?auto=format&fit=crop&w=1400&q=80",
                true, true, "Buy 1 Get 1 on Brownies", true, false, 1.9
        );
        addMenu(r9, "Belgian Triple Chocolate Waffle", "Crisp Liege waffle drenched in dark, milk, and white chocolate ganache.", "Desserts", 229.0, null, true, true, 4.9, "Mild", "https://images.unsplash.com/photo-1562376552-0d160a2f238d?auto=format&fit=crop&w=500&q=80");
        addMenu(r9, "Biscoff Baked Cheesecake Slice", "Creamy New York cheesecake topped with Lotus Biscoff spread & crumble.", "Desserts", 279.0, null, true, true, 4.8, "Mild", "https://images.unsplash.com/photo-1533134242443-d4fd215305ad?auto=format&fit=crop&w=500&q=80");
        addMenu(r9, "Hazelnut Iced Cold Brew", "18-hour cold-brewed Arabica poured over roasted hazelnut cream.", "Beverages", 179.0, null, true, false, 4.6, "Mild", "https://images.unsplash.com/photo-1461023058943-07fcbe16d735?auto=format&fit=crop&w=500&q=80");

        Restaurant r10 = seedRestaurant(
                "Deccan Spice Heritage", "deccan-spice-heritage",
                "Fiery Andhra meals, Guntur chicken & Nizami biryanis",
                "Biryani, South Indian, North Indian",
                "Pune", "Koregaon Park", "Lane 7, Koregaon Park, Pune",
                4.4, 1780, 32, 550,
                "https://images.unsplash.com/photo-1631515243349-e0cb75fb8d3a?auto=format&fit=crop&w=900&q=80",
                "https://images.unsplash.com/photo-1563379091339-03b21ab4a4f8?auto=format&fit=crop&w=1400&q=80",
                false, true, "30% OFF up to ₹120", false, false, 2.7
        );
        addMenu(r10, "Boneless Chicken 65 Biryani", "Spicy curry-leaf tossed Chicken 65 layered over aromatic saffron biryani rice.", "Biryani & Rice", 339.0, null, false, true, 4.6, "Spicy", "https://images.unsplash.com/photo-1631515243349-e0cb75fb8d3a?auto=format&fit=crop&w=500&q=80");
        addMenu(r10, "Guntur Chili Paneer Fry", "Wok-tossed cottage cheese with crushed Guntur red chilies and curry leaves.", "Starters", 259.0, null, true, false, 4.4, "Spicy", "https://images.unsplash.com/photo-1567188040759-fb8a883dc6d8?auto=format&fit=crop&w=500&q=80");
        addMenu(r10, "Malabar Parotta & Veg Kurma", "Two flaky layered parottas served with coconut-cashew vegetable kurma.", "Main Course", 219.0, null, true, false, 4.5, "Medium", "https://images.unsplash.com/photo-1626074353765-517a681e40be?auto=format&fit=crop&w=500&q=80");

        // 5. Seed Reviews
        seedReview(r1, customer, 5, "The Hyderabadi Dum Biryani still arrived piping hot! Fragrant rice and super generous portion.", "DELIVERY");
        seedReview(r1, foodie, 4, "Galouti kebabs literally melted in my mouth. Slight delay on weekend evening, otherwise amazing.", "DELIVERY");
        seedReview(r2, customer, 5, "Best burrata margherita in town! Crust has authentic woodfired char.", "DELIVERY");
        seedReview(r3, foodie, 4, "Double smash patty has real crispy edges and the chocolate shake is super thick.", "DELIVERY");
        seedReview(r4, customer, 5, "Crispy ghee roast dosa and authentic filter coffee. Comfort breakfast perfection!", "DINING");

        // 6. Seed Sample Order History for Demo Customer
        Order sampleOrder = new Order();
        sampleOrder.setOrderNumber("FF-2026-1042");
        sampleOrder.setUser(customer);
        sampleOrder.setRestaurant(r1);
        sampleOrder.setStatus(Order.OrderStatus.DELIVERED);
        sampleOrder.setSubtotal(418.0);
        sampleOrder.setDeliveryFee(0.0);
        sampleOrder.setPlatformFee(8.0);
        sampleOrder.setTaxAmount(20.9);
        sampleOrder.setDiscountAmount(150.0);
        sampleOrder.setTipAmount(20.0);
        sampleOrder.setTotalAmount(316.9);
        sampleOrder.setCouponCode("FUSION50");
        sampleOrder.setPaymentMethod("UPI");
        sampleOrder.setPaymentStatus("PAID");
        sampleOrder.setDeliveryAddressText(addr1.formatted());
        sampleOrder.setCookingInstructions("Extra raita please");
        sampleOrder.setDeliveryPartnerName("Ramesh Kumar");
        sampleOrder.setDeliveryPartnerPhone("+91 98450 11223");
        sampleOrder.setEstimatedDeliveryMins(28);
        sampleOrder.setCreatedAt(LocalDateTime.now().minusDays(2));
        sampleOrder.setUpdatedAt(LocalDateTime.now().minusDays(2).plusMinutes(26));

        OrderItem oi1 = new OrderItem();
        oi1.setOrder(sampleOrder);
        oi1.setMenuItemId(1L);
        oi1.setItemName("Hyderabadi Chicken Dum Biryani");
        oi1.setItemPrice(349.0);
        oi1.setQuantity(1);
        oi1.setVeg(false);
        oi1.setImageUrl("https://images.unsplash.com/photo-1563379091339-03b21ab4a4f8?auto=format&fit=crop&w=500&q=80");

        OrderItem oi2 = new OrderItem();
        oi2.setOrder(sampleOrder);
        oi2.setMenuItemId(6L);
        oi2.setItemName("Butter Garlic Naan");
        oi2.setItemPrice(69.0);
        oi2.setQuantity(1);
        oi2.setVeg(true);
        oi2.setImageUrl("https://images.unsplash.com/photo-1626074353765-517a681e40be?auto=format&fit=crop&w=500&q=80");

        sampleOrder.setItems(List.of(oi1, oi2));
        orderRepository.save(sampleOrder);
    }

    private void seedCoupon(String code, String desc, Coupon.DiscountType type, double value, double maxDisc, double minOrder) {
        Coupon c = new Coupon();
        c.setCode(code);
        c.setDescription(desc);
        c.setDiscountType(type);
        c.setDiscountValue(value);
        c.setMaxDiscount(maxDisc);
        c.setMinOrderAmount(minOrder);
        c.setActive(true);
        couponRepository.save(c);
    }

    private Restaurant seedRestaurant(
            String name, String slug, String tagline, String cuisines,
            String city, String locality, String address,
            double rating, int ratingCount, int deliveryTimeMins, int costForTwo,
            String imageUrl, String bannerUrl, boolean pureVeg, boolean open,
            String offerText, boolean featured, boolean promoted, double distanceKm) {
        Restaurant r = new Restaurant();
        r.setName(name);
        r.setSlug(slug);
        r.setTagline(tagline);
        r.setCuisines(cuisines);
        r.setCity(city);
        r.setLocality(locality);
        r.setAddress(address);
        r.setRating(rating);
        r.setRatingCount(ratingCount);
        r.setDeliveryTimeMins(deliveryTimeMins);
        r.setCostForTwo(costForTwo);
        r.setImageUrl(imageUrl);
        r.setBannerUrl(bannerUrl);
        r.setPureVeg(pureVeg);
        r.setOpen(open);
        r.setOfferText(offerText);
        r.setFeatured(featured);
        r.setPromoted(promoted);
        r.setDistanceKm(distanceKm);
        return restaurantRepository.save(r);
    }

    private void addMenu(Restaurant restaurant, String name, String desc, String category,
                         double price, Double originalPrice, boolean veg, boolean bestseller,
                         double rating, String spiceLevel, String imageUrl) {
        MenuItem item = new MenuItem();
        item.setRestaurant(restaurant);
        item.setName(name);
        item.setDescription(desc);
        item.setCategory(category);
        item.setPrice(price);
        item.setOriginalPrice(originalPrice);
        item.setVeg(veg);
        item.setBestseller(bestseller);
        item.setAvailable(true);
        item.setRating(rating);
        item.setSpiceLevel(spiceLevel);
        item.setImageUrl(imageUrl);
        menuItemRepository.save(item);
    }

    private void seedReview(Restaurant restaurant, User user, int rating, String comment, String orderType) {
        Review rev = new Review();
        rev.setRestaurant(restaurant);
        rev.setUser(user);
        rev.setRating(rating);
        rev.setComment(comment);
        rev.setOrderType(orderType);
        reviewRepository.save(rev);
    }
}
