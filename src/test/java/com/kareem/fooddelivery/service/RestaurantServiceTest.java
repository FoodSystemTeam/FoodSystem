package com.kareem.fooddelivery.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kareem.fooddelivery.exception.NotFoundException;
import com.kareem.fooddelivery.model.Restaurant;
import com.kareem.fooddelivery.repository.RestaurantRepository;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RestaurantServiceTest {
    @Mock
    private RestaurantRepository restaurantRepository;

    private RestaurantService restaurantService;

    @BeforeEach
    void setUp() {
        restaurantService = new RestaurantService(restaurantRepository);
    }

    @Test
    void getOpenRestaurants_returnsOpenRestaurantsAndExcludesClosedInOriginalOrder() {
        Restaurant firstOpen = restaurant(1L, "First Open", true);
        Restaurant closed = restaurant(2L, "Closed", false);
        Restaurant secondOpen = restaurant(3L, "Second Open", true);
        when(restaurantRepository.findAll())
                .thenReturn(Arrays.asList(firstOpen, closed, secondOpen));

        List<Restaurant> result = restaurantService.getOpenRestaurants();

        assertEquals(2, result.size());
        assertSame(firstOpen, result.get(0));
        assertSame(secondOpen, result.get(1));
        assertEquals(Arrays.asList(1L, 3L), Arrays.asList(
                result.get(0).getId(), result.get(1).getId()));
        assertEquals(Arrays.asList("First Open", "Second Open"), Arrays.asList(
                result.get(0).getName(), result.get(1).getName()));
        assertEquals(Arrays.asList(true, true), Arrays.asList(
                result.get(0).isOpen(), result.get(1).isOpen()));
        verify(restaurantRepository).findAll();
    }

    @Test
    void getOpenRestaurants_returnsEveryRestaurantWhenAllAreOpen() {
        Restaurant first = restaurant(1L, "First", true);
        Restaurant second = restaurant(2L, "Second", true);
        when(restaurantRepository.findAll()).thenReturn(Arrays.asList(first, second));

        List<Restaurant> result = restaurantService.getOpenRestaurants();

        assertEquals(2, result.size());
        assertSame(first, result.get(0));
        assertSame(second, result.get(1));
        assertEquals(Arrays.asList(1L, 2L), Arrays.asList(
                result.get(0).getId(), result.get(1).getId()));
        assertEquals(Arrays.asList("First", "Second"), Arrays.asList(
                result.get(0).getName(), result.get(1).getName()));
        assertEquals(Arrays.asList(true, true), Arrays.asList(
                result.get(0).isOpen(), result.get(1).isOpen()));
    }

    @Test
    void getOpenRestaurants_returnsEmptyListWhenAllRestaurantsAreClosed() {
        when(restaurantRepository.findAll()).thenReturn(Arrays.asList(
                restaurant(1L, "First Closed", false),
                restaurant(2L, "Second Closed", false)));

        List<Restaurant> result = restaurantService.getOpenRestaurants();

        assertEquals(Collections.emptyList(), result);
    }

    @Test
    void getOpenRestaurants_returnsEmptyListWhenRepositoryIsEmpty() {
        when(restaurantRepository.findAll()).thenReturn(Collections.emptyList());

        List<Restaurant> result = restaurantService.getOpenRestaurants();

        assertEquals(Collections.emptyList(), result);
    }

    @Test
    void getById_returnsRestaurantWhenIdExists() {
        Restaurant expected = restaurant(7L, "Existing Restaurant", true);
        when(restaurantRepository.findById(7L)).thenReturn(Optional.of(expected));

        Restaurant result = restaurantService.getById(7L);

        assertSame(expected, result);
        assertEquals(7L, result.getId());
        assertEquals("Existing Restaurant", result.getName());
        assertEquals(true, result.isOpen());
        verify(restaurantRepository).findById(7L);
    }

    @Test
    void getById_throwsNotFoundExceptionWhenIdDoesNotExist() {
        when(restaurantRepository.findById(99L)).thenReturn(Optional.empty());

        NotFoundException exception = assertThrows(NotFoundException.class,
                () -> restaurantService.getById(99L));

        assertEquals("Restaurant not found: 99", exception.getMessage());
        verify(restaurantRepository).findById(99L);
    }

    private static Restaurant restaurant(Long id, String name, boolean open) {
        Restaurant restaurant = new Restaurant(name, open, 0.0, 0.0, 5.0,
                new BigDecimal("0.00"));
        restaurant.setId(id);
        return restaurant;
    }
}
