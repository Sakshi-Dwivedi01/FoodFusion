package com.foodfusion.app.service;

import com.foodfusion.app.dto.AuthDtos.UserProfileDto;
import com.foodfusion.app.dto.OrderDtos.OrderDto;
import com.foodfusion.app.dto.RestaurantDtos.RestaurantSummaryDto;
import com.foodfusion.app.dto.UserDtos.*;
import com.foodfusion.app.model.*;
import com.foodfusion.app.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final AddressRepository addressRepository;
    private final FavoriteRepository favoriteRepository;
    private final RestaurantRepository restaurantRepository;
    private final MenuItemRepository menuItemRepository;
    private final OrderRepository orderRepository;
    private final TableBookingRepository tableBookingRepository;
    private final AuthService authService;
    private final RestaurantService restaurantService;
    private final OrderService orderService;

    public UserService(
            UserRepository userRepository,
            AddressRepository addressRepository,
            FavoriteRepository favoriteRepository,
            RestaurantRepository restaurantRepository,
            MenuItemRepository menuItemRepository,
            OrderRepository orderRepository,
            TableBookingRepository tableBookingRepository,
            AuthService authService,
            RestaurantService restaurantService,
            OrderService orderService) {
        this.userRepository = userRepository;
        this.addressRepository = addressRepository;
        this.favoriteRepository = favoriteRepository;
        this.restaurantRepository = restaurantRepository;
        this.menuItemRepository = menuItemRepository;
        this.orderRepository = orderRepository;
        this.tableBookingRepository = tableBookingRepository;
        this.authService = authService;
        this.restaurantService = restaurantService;
        this.orderService = orderService;
    }

    @Transactional
    public UserProfileDto updateProfile(UpdateProfileRequest req) {
        User user = authService.requireCurrentUser();
        user.setName(req.name().trim());
        user.setPhone(req.phone() != null ? req.phone().trim() : "");
        return authService.toProfileDto(userRepository.save(user));
    }

    @Transactional
    public UserProfileDto topUpWallet(WalletTopupRequest req) {
        User user = authService.requireCurrentUser();
        user.setWalletBalance(Math.round((user.getWalletBalance() + req.amount()) * 100.0) / 100.0);
        return authService.toProfileDto(userRepository.save(user));
    }

    @Transactional
    public UserProfileDto subscribeGold() {
        User user = authService.requireCurrentUser();
        if (user.isGoldMember()) {
            return authService.toProfileDto(user);
        }
        double fee = 199.0;
        if (user.getWalletBalance() < fee) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Need ₹199 in FoodFusion Wallet to activate FoodFusion Gold. Please top up your wallet first.");
        }
        user.setWalletBalance(Math.round((user.getWalletBalance() - fee) * 100.0) / 100.0);
        user.setGoldMember(true);
        user.setGoldExpiresAt(LocalDateTime.now().plusMonths(3));
        return authService.toProfileDto(userRepository.save(user));
    }

    @Transactional(readOnly = true)
    public List<AddressDto> getAddresses() {
        User user = authService.requireCurrentUser();
        return addressRepository.findByUserIdOrderByIsDefaultDescIdDesc(user.getId())
                .stream().map(this::toAddressDto).toList();
    }

    @Transactional
    public AddressDto addAddress(SaveAddressRequest req) {
        User user = authService.requireCurrentUser();
        List<Address> existing = addressRepository.findByUserIdOrderByIsDefaultDescIdDesc(user.getId());

        boolean makeDefault = req.isDefault() || existing.isEmpty();
        if (makeDefault) {
            existing.forEach(a -> a.setDefault(false));
            addressRepository.saveAll(existing);
        }

        Address addr = new Address();
        addr.setUser(user);
        addr.setLabel(req.label().trim());
        addr.setStreet(req.street().trim());
        addr.setLandmark(req.landmark() != null ? req.landmark().trim() : "");
        addr.setCity(req.city().trim());
        addr.setPincode(req.pincode().trim());
        addr.setDefault(makeDefault);
        return toAddressDto(addressRepository.save(addr));
    }

    @Transactional
    public void deleteAddress(Long id) {
        User user = authService.requireCurrentUser();
        Address addr = addressRepository.findById(id)
                .filter(a -> a.getUser().getId().equals(user.getId()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Address not found"));
        addressRepository.delete(addr);
    }

    @Transactional(readOnly = true)
    public List<RestaurantSummaryDto> getFavorites() {
        User user = authService.requireCurrentUser();
        return favoriteRepository.findByUserIdOrderByCreatedAtDesc(user.getId())
                .stream()
                .map(f -> restaurantService.toSummaryDto(f.getRestaurant(), true))
                .toList();
    }

    @Transactional
    public Map<String, Object> toggleFavorite(Long restaurantId) {
        User user = authService.requireCurrentUser();
        Restaurant r = restaurantRepository.findById(restaurantId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Restaurant not found"));

        var existing = favoriteRepository.findByUserIdAndRestaurantId(user.getId(), restaurantId);
        boolean favorite;
        if (existing.isPresent()) {
            favoriteRepository.delete(existing.get());
            favorite = false;
        } else {
            Favorite f = new Favorite();
            f.setUser(user);
            f.setRestaurant(r);
            favoriteRepository.save(f);
            favorite = true;
        }
        return Map.of("restaurantId", restaurantId, "favorite", favorite);
    }

    @Transactional(readOnly = true)
    public AdminStatsDto getAdminStats() {
        List<Order> allOrders = orderRepository.findAllByOrderByCreatedAtDesc();
        long totalOrders = allOrders.size();
        long activeOrders = allOrders.stream()
                .filter(o -> o.getStatus() != Order.OrderStatus.DELIVERED && o.getStatus() != Order.OrderStatus.CANCELLED)
                .count();
        long deliveredOrders = allOrders.stream()
                .filter(o -> o.getStatus() == Order.OrderStatus.DELIVERED)
                .count();
        double totalRevenue = Math.round(allOrders.stream()
                .filter(o -> o.getStatus() != Order.OrderStatus.CANCELLED)
                .mapToDouble(Order::getTotalAmount)
                .sum() * 100.0) / 100.0;

        List<OrderDto> recent = allOrders.stream().limit(15).map(orderService::toOrderDto).toList();

        return new AdminStatsDto(
                totalOrders,
                activeOrders,
                deliveredOrders,
                totalRevenue,
                restaurantRepository.count(),
                menuItemRepository.count(),
                userRepository.count(),
                tableBookingRepository.count(),
                recent
        );
    }

    private AddressDto toAddressDto(Address a) {
        return new AddressDto(
                a.getId(),
                a.getLabel(),
                a.getStreet(),
                a.getLandmark(),
                a.getCity(),
                a.getPincode(),
                a.isDefault(),
                a.formatted()
        );
    }
}
