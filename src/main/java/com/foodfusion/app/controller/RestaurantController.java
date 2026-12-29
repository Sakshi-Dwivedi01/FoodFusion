package com.foodfusion.app.controller;

import com.foodfusion.app.dto.RestaurantDtos.*;
import com.foodfusion.app.service.RestaurantService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/restaurants")
public class RestaurantController {

    private final RestaurantService restaurantService;

    public RestaurantController(RestaurantService restaurantService) {
        this.restaurantService = restaurantService;
    }

    @GetMapping
    public List<RestaurantSummaryDto> listRestaurants(
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String cuisine,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Boolean pureVeg,
            @RequestParam(required = false) Double minRating,
            @RequestParam(required = false) Boolean hasOffer,
            @RequestParam(required = false) Integer maxDeliveryMins,
            @RequestParam(required = false, defaultValue = "relevance") String sortBy) {
        return restaurantService.listRestaurants(city, cuisine, search, pureVeg, minRating, hasOffer, maxDeliveryMins, sortBy);
    }

    @GetMapping("/cities")
    public List<String> getCities() {
        return restaurantService.getCities();
    }

    @GetMapping("/categories")
    public List<CategorySummaryDto> getCategories() {
        return restaurantService.getCategories();
    }

    @GetMapping("/search")
    public SearchResultDto globalSearch(@RequestParam(defaultValue = "") String q) {
        return restaurantService.globalSearch(q);
    }

    @GetMapping("/{id}")
    public RestaurantDetailDto getRestaurantDetail(@PathVariable Long id) {
        return restaurantService.getRestaurantDetail(id);
    }

    @PostMapping("/{id}/reviews")
    public ReviewDto addReview(@PathVariable Long id, @Valid @RequestBody CreateReviewRequest req) {
        return restaurantService.addReview(id, req);
    }
}
