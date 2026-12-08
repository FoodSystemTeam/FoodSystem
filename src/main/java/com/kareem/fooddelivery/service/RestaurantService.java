package com.kareem.fooddelivery.service;

import com.kareem.fooddelivery.exception.NotFoundException;
import com.kareem.fooddelivery.model.Restaurant;
import com.kareem.fooddelivery.repository.RestaurantRepository;
import java.util.List;
import java.util.stream.Collectors;

/** US1.2 - View available restaurants. */
public class RestaurantService {
    private final RestaurantRepository restaurantRepository;

    public RestaurantService(RestaurantRepository restaurantRepository) {
        this.restaurantRepository = restaurantRepository;
    }

    public List<Restaurant> getOpenRestaurants() {
        return restaurantRepository.findAll().stream()
                .filter(Restaurant::isOpen)
                .collect(Collectors.toList());
    }

    public Restaurant getById(Long id) {
        return restaurantRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(ServiceMessages.RESTAURANT_NOT_FOUND + id));
    }
}
