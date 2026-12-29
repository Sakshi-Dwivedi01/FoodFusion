package com.foodfusion.app.controller;

import com.foodfusion.app.dto.UserDtos.*;
import com.foodfusion.app.service.BookingService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @GetMapping
    public List<TableBookingDto> getUserBookings() {
        return bookingService.getUserBookings();
    }

    @PostMapping
    public TableBookingDto createBooking(@Valid @RequestBody CreateBookingRequest req) {
        return bookingService.createBooking(req);
    }

    @PostMapping("/{id}/cancel")
    public TableBookingDto cancelBooking(@PathVariable Long id) {
        return bookingService.cancelBooking(id);
    }
}
