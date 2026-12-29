package com.foodfusion.app.service;

import com.foodfusion.app.dto.OrderDtos.*;
import com.foodfusion.app.model.CartItem;
import com.foodfusion.app.model.MenuItem;
import com.foodfusion.app.model.Restaurant;
import com.foodfusion.app.model.User;
import com.foodfusion.app.repository.CartItemRepository;
import com.foodfusion.app.repository.MenuItemRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

@Service
public class CartService {

    private final CartItemRepository cartItemRepository;
    private final MenuItemRepository menuItemRepository;
    private final AuthService authService;

    public CartService(
            CartItemRepository cartItemRepository,
            MenuItemRepository menuItemRepository,
            AuthService authService) {
        this.cartItemRepository = cartItemRepository;
        this.menuItemRepository = menuItemRepository;
        this.authService = authService;
    }

    @Transactional(readOnly = true)
    public CartResponseDto getCart() {
        User user = authService.requireCurrentUser();
        return buildCartResponse(user);
    }

    @Transactional
    public CartResponseDto mutateCart(CartMutationRequest req) {
        User user = authService.requireCurrentUser();
        MenuItem menuItem = menuItemRepository.findById(req.menuItemId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Menu item not found"));

        if (!menuItem.isAvailable() && req.quantity() > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This item is currently out of stock.");
        }
        if (!menuItem.getRestaurant().isOpen() && req.quantity() > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This restaurant is currently closed.");
        }

        List<CartItem> existing = cartItemRepository.findByUserIdOrderByIdAsc(user.getId());
        if (!existing.isEmpty() && req.quantity() > 0) {
            Long currentRestaurantId = existing.get(0).getMenuItem().getRestaurant().getId();
            if (!currentRestaurantId.equals(menuItem.getRestaurant().getId())) {
                if (!req.replaceExistingRestaurant()) {
                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Your cart contains items from " + existing.get(0).getMenuItem().getRestaurant().getName()
                                    + ". Clear cart to order from " + menuItem.getRestaurant().getName() + "?"
                    );
                }
                cartItemRepository.deleteByUserId(user.getId());
                cartItemRepository.flush();
            }
        }

        Optional<CartItem> existingItemOpt = cartItemRepository.findByUserIdAndMenuItemId(user.getId(), menuItem.getId());
        if (req.quantity() <= 0) {
            existingItemOpt.ifPresent(cartItemRepository::delete);
        } else {
            CartItem item = existingItemOpt.orElseGet(() -> {
                CartItem ci = new CartItem();
                ci.setUser(user);
                ci.setMenuItem(menuItem);
                return ci;
            });
            item.setQuantity(req.quantity());
            cartItemRepository.save(item);
        }

        return buildCartResponse(user);
    }

    @Transactional
    public CartResponseDto syncGuestCart(CartSyncRequest req) {
        User user = authService.requireCurrentUser();
        if (req != null && req.items() != null && !req.items().isEmpty()) {
            List<CartItem> existing = cartItemRepository.findByUserIdOrderByIdAsc(user.getId());
            if (existing.isEmpty()) {
                Long targetRestaurantId = null;
                for (CartSyncItem syncItem : req.items()) {
                    Optional<MenuItem> miOpt = menuItemRepository.findById(syncItem.menuItemId());
                    if (miOpt.isEmpty()) continue;
                    MenuItem mi = miOpt.get();
                    if (targetRestaurantId == null) {
                        targetRestaurantId = mi.getRestaurant().getId();
                    }
                    if (!mi.getRestaurant().getId().equals(targetRestaurantId)) continue;
                    CartItem ci = new CartItem();
                    ci.setUser(user);
                    ci.setMenuItem(mi);
                    ci.setQuantity(syncItem.quantity());
                    cartItemRepository.save(ci);
                }
            }
        }
        return buildCartResponse(user);
    }

    @Transactional
    public void clearCart() {
        User user = authService.requireCurrentUser();
        cartItemRepository.deleteByUserId(user.getId());
    }

    public CartResponseDto buildCartResponse(User user) {
        List<CartItem> cartItems = cartItemRepository.findByUserIdOrderByIdAsc(user.getId());
        if (cartItems.isEmpty()) {
            return new CartResponseDto(null, null, null, null, List.of(), 0.0, 0.0, 0.0, 0.0, 0.0, 0);
        }

        Restaurant restaurant = cartItems.get(0).getMenuItem().getRestaurant();
        List<CartItemDto> itemDtos = cartItems.stream().map(ci -> {
            MenuItem mi = ci.getMenuItem();
            return new CartItemDto(
                    ci.getId(),
                    mi.getId(),
                    mi.getName(),
                    mi.getPrice(),
                    ci.getQuantity(),
                    mi.isVeg(),
                    mi.getImageUrl(),
                    restaurant.getId(),
                    restaurant.getName()
            );
        }).toList();

        double subtotal = cartItems.stream()
                .mapToDouble(ci -> ci.getMenuItem().getPrice() * ci.getQuantity())
                .sum();
        subtotal = round2(subtotal);

        double deliveryFee = (user.isGoldMember() || subtotal >= 299.0) ? 0.0 : 35.0;
        double platformFee = 8.0;
        double taxAmount = round2(subtotal * 0.05);
        double grandTotal = round2(subtotal + deliveryFee + platformFee + taxAmount);
        int totalQty = cartItems.stream().mapToInt(CartItem::getQuantity).sum();

        return new CartResponseDto(
                restaurant.getId(),
                restaurant.getName(),
                restaurant.getLocality(),
                restaurant.getDeliveryTimeMins(),
                itemDtos,
                subtotal,
                deliveryFee,
                platformFee,
                taxAmount,
                grandTotal,
                totalQty
        );
    }

    private double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
