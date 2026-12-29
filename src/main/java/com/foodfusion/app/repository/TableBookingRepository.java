package com.foodfusion.app.repository;

import com.foodfusion.app.model.TableBooking;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TableBookingRepository extends JpaRepository<TableBooking, Long> {
    List<TableBooking> findByUserIdOrderByBookingDateDescIdDesc(Long userId);
    List<TableBooking> findAllByOrderByBookingDateDescIdDesc();
    Optional<TableBooking> findByIdAndUserId(Long id, Long userId);
}
