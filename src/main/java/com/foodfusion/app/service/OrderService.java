package com.foodfusion.app.service;

import com.foodfusion.app.dto.OrderDtos.*;
import com.foodfusion.app.model.*;
import com.foodfusion.app.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Random;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final CartItemRepository cartItemRepository;
    private final AddressRepository addressRepository;
    private final CouponRepository couponRepository;
    private final UserRepository userRepository;
    private final AuthService authService;

    private static final List<String[]> DELIVERY_PARTNERS = List.of(
            new String[]{"Ramesh Kumar", "+91 98450 11223"},
            new String[]{"Vikram Singh", "+91 98201 55443"},
            new String[]{"Kiran Gowda", "+91 99001 77889"},
            new String[]{"Arjun Nair", "+91 97400 33221"}
    );

    public OrderService(
            OrderRepository orderRepository,
            CartItemRepository cartItemRepository,
            AddressRepository addressRepository,
            CouponRepository couponRepository,
            UserRepository userRepository,
            AuthService authService) {
        this.orderRepository = orderRepository;
        this.cartItemRepository = cartItemRepository;
        this.addressRepository = addressRepository;
        this.couponRepository = couponRepository;
        this.userRepository = userRepository;
        this.authService = authService;
    }

    public List<CouponDto> getActiveCoupons() {
        return couponRepository.findByActiveTrueOrderByIdAsc().stream()
                .map(c -> new CouponDto(
                        c.getCode(),
                        c.getDescription(),
                        c.getDiscountType().name(),
                        c.getDiscountValue(),
                        c.getMaxDiscount(),
                        c.getMinOrderAmount()
                ))
                .toList();
    }

    public CouponValidationResponse validateCoupon(String code, double subtotal) {
        if (code == null || code.isBlank()) {
            return new CouponValidationResponse(false, "", "Please enter a promo code.", 0.0, "");
        }
        var opt = couponRepository.findByCodeIgnoreCaseAndActiveTrue(code.trim());
        if (opt.isEmpty()) {
            return new CouponValidationResponse(false, code.toUpperCase(), "Invalid or expired promo code.", 0.0, "");
        }
        Coupon c = opt.get();
        if (subtotal < c.getMinOrderAmount()) {
            return new CouponValidationResponse(
                    false,
                    c.getCode(),
                    "Add items worth ₹" + Math.round(c.getMinOrderAmount() - subtotal) + " more to unlock " + c.getCode(),
                    0.0,
                    c.getDescription()
            );
        }

        double discount = calculateDiscount(c, subtotal);
        return new CouponValidationResponse(
                true,
                c.getCode(),
                "Coupon " + c.getCode() + " applied! You save ₹" + Math.round(discount),
                discount,
                c.getDescription()
        );
    }

    @Transactional
    public OrderDto placeOrder(PlaceOrderRequest req) {
        User user = authService.requireCurrentUser();
        List<CartItem> cartItems = cartItemRepository.findByUserIdOrderByIdAsc(user.getId());
        if (cartItems.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Your cart is empty.");
        }

        String addressText = resolveAddress(user, req);
        Restaurant restaurant = cartItems.get(0).getMenuItem().getRestaurant();

        double subtotal = round2(cartItems.stream()
                .mapToDouble(ci -> ci.getMenuItem().getPrice() * ci.getQuantity())
                .sum());
        double deliveryFee = (user.isGoldMember() || subtotal >= 299.0) ? 0.0 : 35.0;
        double platformFee = 8.0;
        double taxAmount = round2(subtotal * 0.05);
        double tipAmount = req.tipAmount() != null && req.tipAmount() > 0 ? round2(req.tipAmount()) : 0.0;

        double discountAmount = 0.0;
        String appliedCoupon = null;
        if (req.couponCode() != null && !req.couponCode().isBlank()) {
            CouponValidationResponse validation = validateCoupon(req.couponCode(), subtotal);
            if (!validation.valid()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, validation.message());
            }
            discountAmount = validation.discountAmount();
            appliedCoupon = validation.code();
        }
        if (user.isGoldMember() && restaurant.isGoldPartner() && subtotal >= 299.0) {
            discountAmount = round2(Math.min(subtotal, discountAmount + 40.0));
        }

        double totalAmount = round2(Math.max(0.0, subtotal + deliveryFee + platformFee + taxAmount + tipAmount - discountAmount));

        String paymentMethod = req.paymentMethod().trim().toUpperCase();
        String paymentStatus = "COD".equals(paymentMethod) ? "PENDING_COD" : "PAID";

        if ("WALLET".equals(paymentMethod)) {
            if (user.getWalletBalance() < totalAmount) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Insufficient FoodFusion Wallet balance (₹" + Math.round(user.getWalletBalance()) + "). Please choose UPI/Card/COD."
                );
            }
            user.setWalletBalance(round2(user.getWalletBalance() - totalAmount));
            userRepository.save(user);
        }

        Order order = new Order();
        order.setOrderNumber("FF-" + (100000 + new Random().nextInt(900000)));
        order.setUser(user);
        order.setRestaurant(restaurant);
        order.setStatus(Order.OrderStatus.PLACED);
        order.setSubtotal(subtotal);
        order.setDeliveryFee(deliveryFee);
        order.setPlatformFee(platformFee);
        order.setTaxAmount(taxAmount);
        order.setDiscountAmount(discountAmount);
        order.setTipAmount(tipAmount);
        order.setTotalAmount(totalAmount);
        order.setCouponCode(appliedCoupon);
        order.setPaymentMethod(paymentMethod);
        order.setPaymentStatus(paymentStatus);
        order.setDeliveryAddressText(addressText);
        order.setCookingInstructions(req.cookingInstructions() != null ? req.cookingInstructions().trim() : null);

        String[] partner = DELIVERY_PARTNERS.get(new Random().nextInt(DELIVERY_PARTNERS.size()));
        order.setDeliveryPartnerName(partner[0]);
        order.setDeliveryPartnerPhone(partner[1]);
        order.setEstimatedDeliveryMins(restaurant.getDeliveryTimeMins());
        order.setCreatedAt(LocalDateTime.now());
        order.setUpdatedAt(LocalDateTime.now());

        List<OrderItem> orderItems = cartItems.stream().map(ci -> {
            OrderItem oi = new OrderItem();
            oi.setOrder(order);
            oi.setMenuItemId(ci.getMenuItem().getId());
            oi.setItemName(ci.getMenuItem().getName());
            oi.setItemPrice(ci.getMenuItem().getPrice());
            oi.setQuantity(ci.getQuantity());
            oi.setVeg(ci.getMenuItem().isVeg());
            oi.setImageUrl(ci.getMenuItem().getImageUrl());
            return oi;
        }).toList();
        order.setItems(orderItems);

        Order saved = orderRepository.save(order);
        cartItemRepository.deleteByUserId(user.getId());

        return toOrderDto(saved);
    }

    @Transactional(readOnly = true)
    public List<OrderDto> getUserOrders() {
        User user = authService.requireCurrentUser();
        return orderRepository.findByUserIdOrderByCreatedAtDesc(user.getId())
                .stream().map(this::toOrderDto).toList();
    }

    @Transactional(readOnly = true)
    public OrderDto getOrderById(Long id) {
        User user = authService.requireCurrentUser();
        Order order = user.getRole() == User.Role.ADMIN
                ? orderRepository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"))
                : orderRepository.findByIdAndUserId(id, user.getId()).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
        return toOrderDto(order);
    }

    @Transactional
    public OrderDto cancelOrder(Long id) {
        User user = authService.requireCurrentUser();
        Order order = orderRepository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));

        if (order.getStatus() != Order.OrderStatus.PLACED && order.getStatus() != Order.OrderStatus.CONFIRMED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Order cannot be cancelled once preparation has started.");
        }

        order.setStatus(Order.OrderStatus.CANCELLED);
        order.setUpdatedAt(LocalDateTime.now());
        if ("PAID".equals(order.getPaymentStatus())) {
            order.setPaymentStatus("REFUNDED_TO_WALLET");
            user.setWalletBalance(round2(user.getWalletBalance() + order.getTotalAmount()));
            userRepository.save(user);
        }
        return toOrderDto(orderRepository.save(order));
    }

    @Transactional
    public OrderDto advanceOrderStatus(Long id) {
        User user = authService.requireCurrentUser();
        Order order = user.getRole() == User.Role.ADMIN
                ? orderRepository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"))
                : orderRepository.findByIdAndUserId(id, user.getId()).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));

        Order.OrderStatus next = switch (order.getStatus()) {
            case PLACED -> Order.OrderStatus.CONFIRMED;
            case CONFIRMED -> Order.OrderStatus.PREPARING;
            case PREPARING -> Order.OrderStatus.OUT_FOR_DELIVERY;
            case OUT_FOR_DELIVERY -> Order.OrderStatus.DELIVERED;
            case DELIVERED, CANCELLED -> order.getStatus();
        };

        order.setStatus(next);
        order.setUpdatedAt(LocalDateTime.now());
        if (next == Order.OrderStatus.DELIVERED && "PENDING_COD".equals(order.getPaymentStatus())) {
            order.setPaymentStatus("PAID");
        }
        return toOrderDto(orderRepository.save(order));
    }

    @Transactional
    public OrderDto updateOrderStatusAdmin(Long id, String statusStr) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
        try {
            Order.OrderStatus next = Order.OrderStatus.valueOf(statusStr.trim().toUpperCase());
            order.setStatus(next);
            order.setUpdatedAt(LocalDateTime.now());
            if (next == Order.OrderStatus.DELIVERED && "PENDING_COD".equals(order.getPaymentStatus())) {
                order.setPaymentStatus("PAID");
            }
            return toOrderDto(orderRepository.save(order));
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid order status: " + statusStr);
        }
    }

    @Transactional(readOnly = true)
    public List<OrderDto> getAllOrdersAdmin() {
        return orderRepository.findAllByOrderByCreatedAtDesc().stream().map(this::toOrderDto).toList();
    }

    private String resolveAddress(User user, PlaceOrderRequest req) {
        if (req.addressId() != null) {
            Address addr = addressRepository.findById(req.addressId())
                    .filter(a -> a.getUser().getId().equals(user.getId()))
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Selected address not found."));
            return addr.formatted();
        }
        if (req.deliveryAddressText() != null && !req.deliveryAddressText().isBlank()) {
            return req.deliveryAddressText().trim();
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please select or enter a delivery address.");
    }

    private double calculateDiscount(Coupon c, double subtotal) {
        double raw = c.getDiscountType() == Coupon.DiscountType.PERCENT
                ? subtotal * (c.getDiscountValue() / 100.0)
                : c.getDiscountValue();
        return round2(Math.min(raw, Math.min(c.getMaxDiscount(), subtotal)));
    }

    public OrderDto toOrderDto(Order o) {
        List<OrderItemDto> items = o.getItems().stream()
                .map(i -> new OrderItemDto(i.getMenuItemId(), i.getItemName(), i.getItemPrice(), i.getQuantity(), i.isVeg(), i.getImageUrl()))
                .toList();
        return new OrderDto(
                o.getId(),
                o.getOrderNumber(),
                o.getRestaurant().getId(),
                o.getRestaurant().getName(),
                o.getRestaurant().getImageUrl(),
                o.getRestaurant().getLocality(),
                o.getUser().getName(),
                o.getStatus().name(),
                o.getSubtotal(),
                o.getDeliveryFee(),
                o.getPlatformFee(),
                o.getTaxAmount(),
                o.getDiscountAmount(),
                o.getTipAmount(),
                o.getTotalAmount(),
                o.getCouponCode(),
                o.getPaymentMethod(),
                o.getPaymentStatus(),
                o.getDeliveryAddressText(),
                o.getCookingInstructions(),
                o.getDeliveryPartnerName(),
                o.getDeliveryPartnerPhone(),
                o.getEstimatedDeliveryMins(),
                o.getCreatedAt(),
                o.getUpdatedAt(),
                items
        );
    }

    private double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
