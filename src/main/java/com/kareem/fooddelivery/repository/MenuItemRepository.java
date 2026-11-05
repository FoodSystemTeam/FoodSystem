package com.kareem.fooddelivery.repository;

import com.kareem.fooddelivery.model.MenuItem;
import java.util.List;

public interface MenuItemRepository extends Repository<MenuItem> {
    List<MenuItem> findByRestaurantId(Long restaurantId);
}
