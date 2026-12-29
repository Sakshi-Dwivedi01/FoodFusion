package com.foodfusion.app.controller;

import com.foodfusion.app.dto.OrderDtos.*;
import com.foodfusion.app.service.CartService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/cart")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping
    public CartResponseDto getCart() {
        return cartService.getCart();
    }

    @PostMapping("/mutate")
    public CartResponseDto mutateCart(@Valid @RequestBody CartMutationRequest req) {
        return cartService.mutateCart(req);
    }

    @PostMapping("/sync")
    public CartResponseDto syncCart(@RequestBody CartSyncRequest req) {
        return cartService.syncGuestCart(req);
    }

    @DeleteMapping
    public Map<String, String> clearCart() {
        cartService.clearCart();
        return Map.of("message", "Cart cleared");
    }
}
