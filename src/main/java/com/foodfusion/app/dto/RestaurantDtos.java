package com.foodfusion.app.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import java.util.List;

public class RestaurantDtos {

    public record RestaurantSummaryDto(
            Long id,
            String name,
            String slug,
            String tagline,
            String cuisines,
            String city,
            String locality,
            String address,
            Double rating,
            Integer ratingCount,
            Integer deliveryTimeMins,
            Integer costForTwo,
            String imageUrl,
            String bannerUrl,
            boolean pureVeg,
            boolean open,
            String offerText,
            boolean featured,
            boolean promoted,
            Double distanceKm,
            String openHours,
            boolean favorite,
            boolean diningAvailable,
            boolean goldPartner
    ) {}

    public record MenuItemDto(
            Long id,
            Long restaurantId,
            String restaurantName,
            String name,
            String description,
            String category,
            Double price,
            Double originalPrice,
            boolean veg,
            boolean bestseller,
            boolean available,
            Double rating,
            String imageUrl,
            String spiceLevel
    ) {}

    public record ReviewDto(
            Long id,
            String userName,
            Integer rating,
            String comment,
            String orderType,
            LocalDateTime createdAt
    ) {}

    public record RestaurantDetailDto(
            RestaurantSummaryDto restaurant,
            List<MenuItemDto> menuItems,
            List<ReviewDto> reviews
    ) {}

    public record CreateReviewRequest(
            @NotNull @Min(1) @Max(5) Integer rating,
            @NotBlank String comment,
            String orderType
    ) {}

    public record SearchResultDto(
            List<RestaurantSummaryDto> restaurants,
            List<MenuItemDto> dishes
    ) {}

    public record CategorySummaryDto(
            String name,
            String imageUrl,
            int count
    ) {}

    public record SaveRestaurantRequest(
            @NotBlank String name,
            String tagline,
            @NotBlank String cuisines,
            @NotBlank String city,
            @NotBlank String locality,
            @NotBlank String address,
            @NotNull Integer deliveryTimeMins,
            @NotNull Integer costForTwo,
            @NotBlank String imageUrl,
            boolean pureVeg,
            boolean open,
            String offerText,
            boolean featured,
            String openHours
    ) {}

    public record SaveMenuItemRequest(
            @NotNull Long restaurantId,
            @NotBlank String name,
            String description,
            @NotBlank String category,
            @NotNull Double price,
            Double originalPrice,
            boolean veg,
            boolean bestseller,
            boolean available,
            String imageUrl,
            String spiceLevel
    ) {}
}
