package com.foodfusion.app.repository;

import com.foodfusion.app.model.CartItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CartItemRepository extends JpaRepository<CartItem, Long> {
    List<CartItem> findByUserIdOrderByIdAsc(Long userId);
    Optional<CartItem> findByUserIdAndMenuItemId(Long userId, Long menuItemId);
    void deleteByUserId(Long userId);
}
