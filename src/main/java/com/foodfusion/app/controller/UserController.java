package com.foodfusion.app.controller;

import com.foodfusion.app.dto.AuthDtos.UserProfileDto;
import com.foodfusion.app.dto.RestaurantDtos.RestaurantSummaryDto;
import com.foodfusion.app.dto.UserDtos.*;
import com.foodfusion.app.service.UserService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/user")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PutMapping("/profile")
    public UserProfileDto updateProfile(@Valid @RequestBody UpdateProfileRequest req) {
        return userService.updateProfile(req);
    }

    @PostMapping("/wallet/topup")
    public UserProfileDto topUpWallet(@Valid @RequestBody WalletTopupRequest req) {
        return userService.topUpWallet(req);
    }

    @PostMapping("/gold/subscribe")
    public UserProfileDto subscribeGold() {
        return userService.subscribeGold();
    }

    @GetMapping("/addresses")
    public List<AddressDto> getAddresses() {
        return userService.getAddresses();
    }

    @PostMapping("/addresses")
    public AddressDto addAddress(@Valid @RequestBody SaveAddressRequest req) {
        return userService.addAddress(req);
    }

    @DeleteMapping("/addresses/{id}")
    public Map<String, String> deleteAddress(@PathVariable Long id) {
        userService.deleteAddress(id);
        return Map.of("message", "Address removed");
    }

    @GetMapping("/favorites")
    public List<RestaurantSummaryDto> getFavorites() {
        return userService.getFavorites();
    }

    @PostMapping("/favorites/{restaurantId}")
    public Map<String, Object> toggleFavorite(@PathVariable Long restaurantId) {
        return userService.toggleFavorite(restaurantId);
    }
}
