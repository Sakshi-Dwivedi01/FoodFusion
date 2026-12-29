package com.foodfusion.app.repository;

import com.foodfusion.app.model.Restaurant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface RestaurantRepository extends JpaRepository<Restaurant, Long> {
    Optional<Restaurant> findBySlug(String slug);

    @Query("SELECT DISTINCT r.city FROM Restaurant r ORDER BY r.city ASC")
    List<String> findDistinctCities();
}
