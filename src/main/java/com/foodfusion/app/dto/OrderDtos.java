package com.foodfusion.app.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import java.util.List;

public class OrderDtos {

    public record CartItemDto(
            Long id,
            Long menuItemId,
            String name,
            Double price,
            Integer quantity,
            boolean veg,
            String imageUrl,
            Long restaurantId,
            String restaurantName
    ) {}

    public record CartResponseDto(
            Long restaurantId,
            String restaurantName,
            String restaurantLocality,
            Integer deliveryTimeMins,
            List<CartItemDto> items,
            Double subtotal,
            Double deliveryFee,
            Double platformFee,
            Double taxAmount,
            Double grandTotal,
            int totalQuantity
    ) {}

    public record CartMutationRequest(
            @NotNull Long menuItemId,
            @NotNull @Min(0) Integer quantity,
            boolean replaceExistingRestaurant
    ) {}

    public record CartSyncItem(
            @NotNull Long menuItemId,
            @NotNull @Min(1) Integer quantity
    ) {}

    public record CartSyncRequest(
            List<CartSyncItem> items
    ) {}

    public record PlaceOrderRequest(
            Long addressId,
            String deliveryAddressText,
            @NotBlank String paymentMethod,
            String couponCode,
            Double tipAmount,
            String cookingInstructions
    ) {}

    public record OrderItemDto(
            Long menuItemId,
            String itemName,
            Double itemPrice,
            Integer quantity,
            boolean veg,
            String imageUrl
    ) {}

    public record OrderDto(
            Long id,
            String orderNumber,
            Long restaurantId,
            String restaurantName,
            String restaurantImageUrl,
            String restaurantLocality,
            String customerName,
            String status,
            Double subtotal,
            Double deliveryFee,
            Double platformFee,
            Double taxAmount,
            Double discountAmount,
            Double tipAmount,
            Double totalAmount,
            String couponCode,
            String paymentMethod,
            String paymentStatus,
            String deliveryAddressText,
            String cookingInstructions,
            String deliveryPartnerName,
            String deliveryPartnerPhone,
            Integer estimatedDeliveryMins,
            LocalDateTime createdAt,
            LocalDateTime updatedAt,
            List<OrderItemDto> items
    ) {}

    public record CouponValidationResponse(
            boolean valid,
            String code,
            String message,
            Double discountAmount,
            String description
    ) {}

    public record CouponDto(
            String code,
            String description,
            String discountType,
            Double discountValue,
            Double maxDiscount,
            Double minOrderAmount
    ) {}

    public record UpdateOrderStatusRequest(
            @NotBlank String status
    ) {}
}
