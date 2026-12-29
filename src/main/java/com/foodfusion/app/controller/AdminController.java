package com.foodfusion.app.controller;

import com.foodfusion.app.dto.OrderDtos.*;
import com.foodfusion.app.dto.RestaurantDtos.*;
import com.foodfusion.app.dto.UserDtos.AdminStatsDto;
import com.foodfusion.app.dto.UserDtos.TableBookingDto;
import com.foodfusion.app.service.BookingService;
import com.foodfusion.app.service.OrderService;
import com.foodfusion.app.service.RestaurantService;
import com.foodfusion.app.service.UserService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final UserService userService;
    private final RestaurantService restaurantService;
    private final OrderService orderService;
    private final BookingService bookingService;

    public AdminController(
            UserService userService,
            RestaurantService restaurantService,
            OrderService orderService,
            BookingService bookingService) {
        this.userService = userService;
        this.restaurantService = restaurantService;
        this.orderService = orderService;
        this.bookingService = bookingService;
    }

    @GetMapping("/stats")
    public AdminStatsDto getStats() {
        return userService.getAdminStats();
    }

    @GetMapping("/orders")
    public List<OrderDto> getAllOrders() {
        return orderService.getAllOrdersAdmin();
    }

    @PatchMapping("/orders/{id}/status")
    public OrderDto updateOrderStatus(@PathVariable Long id, @Valid @RequestBody UpdateOrderStatusRequest req) {
        return orderService.updateOrderStatusAdmin(id, req.status());
    }

    @PostMapping("/restaurants")
    public RestaurantSummaryDto createRestaurant(@Valid @RequestBody SaveRestaurantRequest req) {
        return restaurantService.createRestaurant(req);
    }

    @PutMapping("/restaurants/{id}")
    public RestaurantSummaryDto updateRestaurant(@PathVariable Long id, @Valid @RequestBody SaveRestaurantRequest req) {
        return restaurantService.updateRestaurant(id, req);
    }

    @PatchMapping("/restaurants/{id}/toggle-open")
    public RestaurantSummaryDto toggleOpen(@PathVariable Long id) {
        return restaurantService.toggleRestaurantOpen(id);
    }

    @PostMapping("/menu-items")
    public MenuItemDto saveMenuItem(@Valid @RequestBody SaveMenuItemRequest req) {
        return restaurantService.saveMenuItem(req);
    }

    @PatchMapping("/menu-items/{id}/toggle-available")
    public MenuItemDto toggleAvailable(@PathVariable Long id) {
        return restaurantService.toggleMenuItemAvailability(id);
    }

    @DeleteMapping("/menu-items/{id}")
    public Map<String, String> deleteMenuItem(@PathVariable Long id) {
        restaurantService.deleteMenuItem(id);
        return Map.of("message", "Menu item deleted");
    }

    @GetMapping("/bookings")
    public List<TableBookingDto> getAllBookings() {
        return bookingService.getAllBookingsAdmin();
    }

    @PatchMapping("/bookings/{id}/status")
    public TableBookingDto updateBookingStatus(@PathVariable Long id, @Valid @RequestBody UpdateOrderStatusRequest req) {
        return bookingService.updateBookingStatusAdmin(id, req.status());
    }
}
