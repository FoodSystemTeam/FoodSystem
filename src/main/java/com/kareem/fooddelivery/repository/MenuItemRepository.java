package com.kareem.fooddelivery.repository;

import com.kareem.fooddelivery.model.MenuItem;
import java.util.List;

/** Persistence operations specific to restaurant menu items. */
public interface MenuItemRepository extends Repository<MenuItem> {
    /**
     * Finds menu items belonging to a restaurant.
     *
     * @param restaurantId identifier of the restaurant
     * @return menu items associated with that restaurant
     */
    List<MenuItem> findByRestaurantId(Long restaurantId);
}
