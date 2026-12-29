package com.foodfusion.app.service;

import com.foodfusion.app.dto.RestaurantDtos.*;
import com.foodfusion.app.model.MenuItem;
import com.foodfusion.app.model.Restaurant;
import com.foodfusion.app.model.Review;
import com.foodfusion.app.model.User;
import com.foodfusion.app.repository.FavoriteRepository;
import com.foodfusion.app.repository.MenuItemRepository;
import com.foodfusion.app.repository.RestaurantRepository;
import com.foodfusion.app.repository.ReviewRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class RestaurantService {

    private final RestaurantRepository restaurantRepository;
    private final MenuItemRepository menuItemRepository;
    private final ReviewRepository reviewRepository;
    private final FavoriteRepository favoriteRepository;
    private final AuthService authService;

    private static final List<CategorySummaryDto> CATEGORIES = List.of(
            new CategorySummaryDto("Biryani", "https://images.unsplash.com/photo-1563379091339-03b21ab4a4f8?auto=format&fit=crop&w=300&q=80", 12),
            new CategorySummaryDto("Pizza", "https://images.unsplash.com/photo-1513104890138-7c749659a591?auto=format&fit=crop&w=300&q=80", 8),
            new CategorySummaryDto("Burger", "https://images.unsplash.com/photo-1568901346375-23c9450c58cd?auto=format&fit=crop&w=300&q=80", 9),
            new CategorySummaryDto("North Indian", "https://images.unsplash.com/photo-1585937421612-70a008356fbe?auto=format&fit=crop&w=300&q=80", 14),
            new CategorySummaryDto("South Indian", "https://images.unsplash.com/photo-1668236543090-82eba5ee5976?auto=format&fit=crop&w=300&q=80", 10),
            new CategorySummaryDto("Chinese", "https://images.unsplash.com/photo-1585032226651-759b368d7246?auto=format&fit=crop&w=300&q=80", 7),
            new CategorySummaryDto("Rolls", "https://images.unsplash.com/photo-1626700051175-6818013e1d4f?auto=format&fit=crop&w=300&q=80", 6),
            new CategorySummaryDto("Thali", "https://images.unsplash.com/photo-1546833999-b9f581a1996d?auto=format&fit=crop&w=300&q=80", 5),
            new CategorySummaryDto("Healthy", "https://images.unsplash.com/photo-1546069901-ba9599a7e63c?auto=format&fit=crop&w=300&q=80", 6),
            new CategorySummaryDto("Desserts", "https://images.unsplash.com/photo-1578985545062-69928b1d9587?auto=format&fit=crop&w=300&q=80", 11)
    );

    public RestaurantService(
            RestaurantRepository restaurantRepository,
            MenuItemRepository menuItemRepository,
            ReviewRepository reviewRepository,
            FavoriteRepository favoriteRepository,
            AuthService authService) {
        this.restaurantRepository = restaurantRepository;
        this.menuItemRepository = menuItemRepository;
        this.reviewRepository = reviewRepository;
        this.favoriteRepository = favoriteRepository;
        this.authService = authService;
    }

    @Transactional(readOnly = true)
    public List<RestaurantSummaryDto> listRestaurants(
            String city,
            String cuisine,
            String search,
            Boolean pureVeg,
            Double minRating,
            Boolean hasOffer,
            Integer maxDeliveryMins,
            String sortBy) {

        User currentUser = authService.getCurrentUserOrNull();
        Set<Long> favIds = currentUser == null
                ? Set.of()
                : favoriteRepository.findByUserIdOrderByCreatedAtDesc(currentUser.getId())
                    .stream().map(f -> f.getRestaurant().getId()).collect(Collectors.toSet());

        List<Restaurant> all = restaurantRepository.findAll();
        String q = search != null ? search.trim().toLowerCase() : "";
        String cFilter = cuisine != null ? cuisine.trim().toLowerCase() : "";
        String cityFilter = city != null ? city.trim().toLowerCase() : "";

        Comparator<Restaurant> comparator = switch (sortBy != null ? sortBy : "relevance") {
            case "rating" -> Comparator.comparing(Restaurant::getRating).reversed();
            case "deliveryTime" -> Comparator.comparing(Restaurant::getDeliveryTimeMins);
            case "costLow" -> Comparator.comparing(Restaurant::getCostForTwo);
            case "costHigh" -> Comparator.comparing(Restaurant::getCostForTwo).reversed();
            default -> Comparator.comparing(Restaurant::isFeatured).reversed()
                    .thenComparing(Comparator.comparing(Restaurant::getRating).reversed());
        };

        return all.stream()
                .filter(r -> cityFilter.isEmpty() || cityFilter.equals("all") || r.getCity().equalsIgnoreCase(cityFilter))
                .filter(r -> cFilter.isEmpty() || r.getCuisines().toLowerCase().contains(cFilter))
                .filter(r -> pureVeg == null || !pureVeg || r.isPureVeg())
                .filter(r -> minRating == null || r.getRating() >= minRating)
                .filter(r -> hasOffer == null || !hasOffer || (r.getOfferText() != null && !r.getOfferText().isBlank()))
                .filter(r -> maxDeliveryMins == null || r.getDeliveryTimeMins() <= maxDeliveryMins)
                .filter(r -> q.isEmpty() || matchesSearch(r, q))
                .sorted(comparator)
                .map(r -> toSummaryDto(r, favIds.contains(r.getId())))
                .toList();
    }

    private boolean matchesSearch(Restaurant r, String q) {
        if (r.getName().toLowerCase().contains(q)
                || r.getCuisines().toLowerCase().contains(q)
                || r.getLocality().toLowerCase().contains(q)
                || r.getCity().toLowerCase().contains(q)
                || (r.getTagline() != null && r.getTagline().toLowerCase().contains(q))) {
            return true;
        }
        return r.getMenuItems().stream()
                .anyMatch(m -> m.getName().toLowerCase().contains(q)
                        || m.getCategory().toLowerCase().contains(q));
    }

    @Transactional(readOnly = true)
    public SearchResultDto globalSearch(String query) {
        String q = query != null ? query.trim().toLowerCase() : "";
        if (q.isEmpty()) {
            return new SearchResultDto(List.of(), List.of());
        }
        List<RestaurantSummaryDto> restaurants = listRestaurants(null, null, q, null, null, null, null, "rating")
                .stream().limit(6).toList();
        List<MenuItemDto> dishes = menuItemRepository
                .findByNameContainingIgnoreCaseOrDescriptionContainingIgnoreCase(q, q)
                .stream()
                .filter(MenuItem::isAvailable)
                .limit(8)
                .map(this::toMenuItemDto)
                .toList();
        return new SearchResultDto(restaurants, dishes);
    }

    @Transactional(readOnly = true)
    public RestaurantDetailDto getRestaurantDetail(Long id) {
        Restaurant r = restaurantRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Restaurant not found"));
        User currentUser = authService.getCurrentUserOrNull();
        boolean fav = currentUser != null && favoriteRepository.existsByUserIdAndRestaurantId(currentUser.getId(), id);

        List<MenuItemDto> menu = menuItemRepository
                .findByRestaurantIdOrderByBestsellerDescCategoryAscNameAsc(id)
                .stream()
                .map(this::toMenuItemDto)
                .toList();

        List<ReviewDto> reviews = reviewRepository
                .findByRestaurantIdOrderByCreatedAtDesc(id)
                .stream()
                .map(this::toReviewDto)
                .toList();

        return new RestaurantDetailDto(toSummaryDto(r, fav), menu, reviews);
    }

    @Transactional
    public ReviewDto addReview(Long restaurantId, CreateReviewRequest req) {
        User user = authService.requireCurrentUser();
        Restaurant r = restaurantRepository.findById(restaurantId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Restaurant not found"));

        Review review = new Review();
        review.setUser(user);
        review.setRestaurant(r);
        review.setRating(req.rating());
        review.setComment(req.comment().trim());
        review.setOrderType(req.orderType() != null && !req.orderType().isBlank() ? req.orderType().toUpperCase() : "DELIVERY");
        review = reviewRepository.save(review);

        // Update restaurant average rating smoothly
        int oldCount = r.getRatingCount();
        double newAvg = ((r.getRating() * oldCount) + req.rating()) / (oldCount + 1);
        r.setRating(Math.round(newAvg * 10.0) / 10.0);
        r.setRatingCount(oldCount + 1);
        restaurantRepository.save(r);

        return toReviewDto(review);
    }

    public List<String> getCities() {
        return restaurantRepository.findDistinctCities();
    }

    public List<CategorySummaryDto> getCategories() {
        return CATEGORIES;
    }

    // --- Admin Management ---
    @Transactional
    public RestaurantSummaryDto createRestaurant(SaveRestaurantRequest req) {
        Restaurant r = new Restaurant();
        applyRestaurantFields(r, req);
        r.setSlug(generateUniqueSlug(req.name()));
        r.setRating(4.3);
        r.setRatingCount(1);
        r.setDistanceKm(2.0);
        r = restaurantRepository.save(r);
        return toSummaryDto(r, false);
    }

    @Transactional
    public RestaurantSummaryDto updateRestaurant(Long id, SaveRestaurantRequest req) {
        Restaurant r = restaurantRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Restaurant not found"));
        applyRestaurantFields(r, req);
        r = restaurantRepository.save(r);
        return toSummaryDto(r, false);
    }

    @Transactional
    public RestaurantSummaryDto toggleRestaurantOpen(Long id) {
        Restaurant r = restaurantRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Restaurant not found"));
        r.setOpen(!r.isOpen());
        r = restaurantRepository.save(r);
        return toSummaryDto(r, false);
    }

    @Transactional
    public MenuItemDto saveMenuItem(SaveMenuItemRequest req) {
        Restaurant r = restaurantRepository.findById(req.restaurantId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Restaurant not found"));
        MenuItem item = new MenuItem();
        item.setRestaurant(r);
        item.setName(req.name().trim());
        item.setDescription(req.description() != null ? req.description().trim() : "");
        item.setCategory(req.category().trim());
        item.setPrice(req.price());
        item.setOriginalPrice(req.originalPrice());
        item.setVeg(req.veg());
        item.setBestseller(req.bestseller());
        item.setAvailable(req.available());
        item.setImageUrl(req.imageUrl() != null && !req.imageUrl().isBlank()
                ? req.imageUrl().trim()
                : r.getImageUrl());
        item.setSpiceLevel(req.spiceLevel() != null ? req.spiceLevel() : "Medium");
        item = menuItemRepository.save(item);
        return toMenuItemDto(item);
    }

    @Transactional
    public MenuItemDto toggleMenuItemAvailability(Long id) {
        MenuItem item = menuItemRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Menu item not found"));
        item.setAvailable(!item.isAvailable());
        return toMenuItemDto(menuItemRepository.save(item));
    }

    @Transactional
    public void deleteMenuItem(Long id) {
        if (!menuItemRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Menu item not found");
        }
        menuItemRepository.deleteById(id);
    }

    private void applyRestaurantFields(Restaurant r, SaveRestaurantRequest req) {
        r.setName(req.name().trim());
        r.setTagline(req.tagline() != null ? req.tagline().trim() : "");
        r.setCuisines(req.cuisines().trim());
        r.setCity(req.city().trim());
        r.setLocality(req.locality().trim());
        r.setAddress(req.address().trim());
        r.setDeliveryTimeMins(req.deliveryTimeMins());
        r.setCostForTwo(req.costForTwo());
        r.setImageUrl(req.imageUrl().trim());
        r.setBannerUrl(req.imageUrl().trim());
        r.setPureVeg(req.pureVeg());
        r.setOpen(req.open());
        r.setOfferText(req.offerText());
        r.setFeatured(req.featured());
        if (req.openHours() != null && !req.openHours().isBlank()) {
            r.setOpenHours(req.openHours().trim());
        }
    }

    private String generateUniqueSlug(String name) {
        String base = name.toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
        String slug = base;
        int idx = 1;
        while (restaurantRepository.findBySlug(slug).isPresent()) {
            slug = base + "-" + (++idx);
        }
        return slug;
    }

    public RestaurantSummaryDto toSummaryDto(Restaurant r, boolean favorite) {
        return new RestaurantSummaryDto(
                r.getId(),
                r.getName(),
                r.getSlug(),
                r.getTagline(),
                r.getCuisines(),
                r.getCity(),
                r.getLocality(),
                r.getAddress(),
                r.getRating(),
                r.getRatingCount(),
                r.getDeliveryTimeMins(),
                r.getCostForTwo(),
                r.getImageUrl(),
                r.getBannerUrl(),
                r.isPureVeg(),
                r.isOpen(),
                r.getOfferText(),
                r.isFeatured(),
                r.isPromoted(),
                r.getDistanceKm(),
                r.getOpenHours(),
                favorite,
                r.isDiningAvailable(),
                r.isGoldPartner()
        );
    }

    public MenuItemDto toMenuItemDto(MenuItem m) {
        return new MenuItemDto(
                m.getId(),
                m.getRestaurant().getId(),
                m.getRestaurant().getName(),
                m.getName(),
                m.getDescription(),
                m.getCategory(),
                m.getPrice(),
                m.getOriginalPrice(),
                m.isVeg(),
                m.isBestseller(),
                m.isAvailable(),
                m.getRating(),
                m.getImageUrl(),
                m.getSpiceLevel()
        );
    }

    public ReviewDto toReviewDto(Review rev) {
        return new ReviewDto(
                rev.getId(),
                rev.getUser().getName(),
                rev.getRating(),
                rev.getComment(),
                rev.getOrderType(),
                rev.getCreatedAt()
        );
    }
}
