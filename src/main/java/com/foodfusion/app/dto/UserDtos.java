package com.foodfusion.app.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class UserDtos {

    public record AddressDto(
            Long id,
            String label,
            String street,
            String landmark,
            String city,
            String pincode,
            boolean isDefault,
            String formatted
    ) {}

    public record SaveAddressRequest(
            @NotBlank String label,
            @NotBlank String street,
            String landmark,
            @NotBlank String city,
            @NotBlank String pincode,
            boolean isDefault
    ) {}

    public record UpdateProfileRequest(
            @NotBlank String name,
            String phone
    ) {}

    public record WalletTopupRequest(
            @NotNull @Min(50) @Max(10000) Double amount
    ) {}

    public record TableBookingDto(
            Long id,
            String bookingCode,
            Long restaurantId,
            String restaurantName,
            String restaurantLocality,
            String restaurantImageUrl,
            String customerName,
            LocalDate bookingDate,
            String timeSlot,
            Integer guests,
            String seatingPreference,
            String specialOccasion,
            String status,
            LocalDateTime createdAt
    ) {}

    public record CreateBookingRequest(
            @NotNull Long restaurantId,
            @NotNull LocalDate bookingDate,
            @NotBlank String timeSlot,
            @NotNull @Min(1) @Max(16) Integer guests,
            String seatingPreference,
            String specialOccasion
    ) {}

    public record AdminStatsDto(
            long totalOrders,
            long activeOrders,
            long deliveredOrders,
            double totalRevenue,
            long totalRestaurants,
            long totalMenuItems,
            long totalUsers,
            long totalBookings,
            List<OrderDtos.OrderDto> recentOrders
    ) {}
}
