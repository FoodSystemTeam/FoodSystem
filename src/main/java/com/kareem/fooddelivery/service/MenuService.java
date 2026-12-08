package com.kareem.fooddelivery.service;

import com.kareem.fooddelivery.exception.NotFoundException;
import com.kareem.fooddelivery.model.MenuItem;
import com.kareem.fooddelivery.repository.MenuItemRepository;
import com.kareem.fooddelivery.repository.RestaurantRepository;
import java.util.List;
import java.util.stream.Collectors;

/** US1.3 - View restaurant menu. */
public class MenuService {
    private final MenuItemRepository menuItemRepository;
    private final RestaurantRepository restaurantRepository;

    public MenuService(MenuItemRepository menuItemRepository, RestaurantRepository restaurantRepository) {
        this.menuItemRepository = menuItemRepository;
        this.restaurantRepository = restaurantRepository;
    }

    public List<MenuItem> getAvailableMenu(Long restaurantId) {
        restaurantRepository.findById(restaurantId)
                .orElseThrow(() -> new NotFoundException(ServiceMessages.RESTAURANT_NOT_FOUND + restaurantId));
        return menuItemRepository.findByRestaurantId(restaurantId).stream()
                .filter(MenuItem::isAvailable)
                .collect(Collectors.toList());
    }
}
