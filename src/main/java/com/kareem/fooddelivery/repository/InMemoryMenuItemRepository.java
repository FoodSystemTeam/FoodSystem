package com.kareem.fooddelivery.repository;

import com.kareem.fooddelivery.model.MenuItem;
import java.util.List;
import java.util.stream.Collectors;

public class InMemoryMenuItemRepository extends InMemoryRepository<MenuItem>
        implements MenuItemRepository {
    @Override
    public List<MenuItem> findByRestaurantId(Long restaurantId) {
        return findAll().stream()
                .filter(m -> m.getRestaurantId().equals(restaurantId))
                .collect(Collectors.toList());
    }
}
