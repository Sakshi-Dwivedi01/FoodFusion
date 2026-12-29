package com.foodfusion.app.controller;

import com.foodfusion.app.dto.OrderDtos.*;
import com.foodfusion.app.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping("/coupons")
    public List<CouponDto> getCoupons() {
        return orderService.getActiveCoupons();
    }

    @GetMapping("/coupons/validate")
    public CouponValidationResponse validateCoupon(
            @RequestParam String code,
            @RequestParam double subtotal) {
        return orderService.validateCoupon(code, subtotal);
    }

    @PostMapping("/orders")
    public OrderDto placeOrder(@Valid @RequestBody PlaceOrderRequest req) {
        return orderService.placeOrder(req);
    }

    @GetMapping("/orders")
    public List<OrderDto> getUserOrders() {
        return orderService.getUserOrders();
    }

    @GetMapping("/orders/{id}")
    public OrderDto getOrderById(@PathVariable Long id) {
        return orderService.getOrderById(id);
    }

    @PostMapping("/orders/{id}/cancel")
    public OrderDto cancelOrder(@PathVariable Long id) {
        return orderService.cancelOrder(id);
    }

    @PostMapping("/orders/{id}/advance")
    public OrderDto advanceOrderStatus(@PathVariable Long id) {
        return orderService.advanceOrderStatus(id);
    }
}
