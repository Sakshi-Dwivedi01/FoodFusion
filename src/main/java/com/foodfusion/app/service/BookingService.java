package com.foodfusion.app.service;

import com.foodfusion.app.dto.UserDtos.*;
import com.foodfusion.app.model.Restaurant;
import com.foodfusion.app.model.TableBooking;
import com.foodfusion.app.model.User;
import com.foodfusion.app.repository.RestaurantRepository;
import com.foodfusion.app.repository.TableBookingRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Random;

@Service
public class BookingService {

    private final TableBookingRepository bookingRepository;
    private final RestaurantRepository restaurantRepository;
    private final AuthService authService;

    public BookingService(
            TableBookingRepository bookingRepository,
            RestaurantRepository restaurantRepository,
            AuthService authService) {
        this.bookingRepository = bookingRepository;
        this.restaurantRepository = restaurantRepository;
        this.authService = authService;
    }

    @Transactional
    public TableBookingDto createBooking(CreateBookingRequest req) {
        User user = authService.requireCurrentUser();
        Restaurant restaurant = restaurantRepository.findById(req.restaurantId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Restaurant not found"));

        if (!restaurant.isDiningAvailable()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Table booking is not enabled for this kitchen.");
        }
        if (req.bookingDate().isBefore(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Booking date cannot be in the past.");
        }

        TableBooking tb = new TableBooking();
        tb.setBookingCode("TBL-" + (10000 + new Random().nextInt(90000)));
        tb.setUser(user);
        tb.setRestaurant(restaurant);
        tb.setBookingDate(req.bookingDate());
        tb.setTimeSlot(req.timeSlot().trim());
        tb.setGuests(req.guests());
        tb.setSeatingPreference(req.seatingPreference() != null && !req.seatingPreference().isBlank() ? req.seatingPreference().trim() : "Indoor");
        tb.setSpecialOccasion(req.specialOccasion() != null ? req.specialOccasion().trim() : "");
        tb.setStatus(TableBooking.BookingStatus.CONFIRMED);

        return toDto(bookingRepository.save(tb));
    }

    @Transactional(readOnly = true)
    public List<TableBookingDto> getUserBookings() {
        User user = authService.requireCurrentUser();
        return bookingRepository.findByUserIdOrderByBookingDateDescIdDesc(user.getId())
                .stream().map(this::toDto).toList();
    }

    @Transactional
    public TableBookingDto cancelBooking(Long id) {
        User user = authService.requireCurrentUser();
        TableBooking tb = bookingRepository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found"));
        if (tb.getStatus() == TableBooking.BookingStatus.COMPLETED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Completed bookings cannot be cancelled.");
        }
        tb.setStatus(TableBooking.BookingStatus.CANCELLED);
        return toDto(bookingRepository.save(tb));
    }

    @Transactional(readOnly = true)
    public List<TableBookingDto> getAllBookingsAdmin() {
        return bookingRepository.findAllByOrderByBookingDateDescIdDesc().stream().map(this::toDto).toList();
    }

    @Transactional
    public TableBookingDto updateBookingStatusAdmin(Long id, String statusStr) {
        TableBooking tb = bookingRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found"));
        try {
            tb.setStatus(TableBooking.BookingStatus.valueOf(statusStr.trim().toUpperCase()));
            return toDto(bookingRepository.save(tb));
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid booking status");
        }
    }

    private TableBookingDto toDto(TableBooking b) {
        return new TableBookingDto(
                b.getId(),
                b.getBookingCode(),
                b.getRestaurant().getId(),
                b.getRestaurant().getName(),
                b.getRestaurant().getLocality(),
                b.getRestaurant().getImageUrl(),
                b.getUser().getName(),
                b.getBookingDate(),
                b.getTimeSlot(),
                b.getGuests(),
                b.getSeatingPreference(),
                b.getSpecialOccasion(),
                b.getStatus().name(),
                b.getCreatedAt()
        );
    }
}
