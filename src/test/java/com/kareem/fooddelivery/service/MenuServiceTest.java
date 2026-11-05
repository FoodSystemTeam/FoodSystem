package com.kareem.fooddelivery.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.kareem.fooddelivery.exception.NotFoundException;
import com.kareem.fooddelivery.model.MenuItem;
import com.kareem.fooddelivery.model.Restaurant;
import com.kareem.fooddelivery.repository.MenuItemRepository;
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
class MenuServiceTest {
    private static final Long RESTAURANT_ID = 10L;

    @Mock
    private MenuItemRepository menuItemRepository;

    @Mock
    private RestaurantRepository restaurantRepository;

    private MenuService menuService;

    @BeforeEach
    void setUp() {
        menuService = new MenuService(menuItemRepository, restaurantRepository);
    }

    @Test
    void getAvailableMenu_returnsAvailableItemsAndExcludesUnavailableItems() {
        Restaurant restaurant = restaurant(RESTAURANT_ID, "Test Restaurant", true);
        MenuItem available = menuItem(1L, RESTAURANT_ID, "Available", "12.50", true);
        MenuItem unavailable = menuItem(2L, RESTAURANT_ID, "Unavailable", "8.00", false);
        when(restaurantRepository.findById(RESTAURANT_ID)).thenReturn(Optional.of(restaurant));
        when(menuItemRepository.findByRestaurantId(RESTAURANT_ID))
                .thenReturn(Arrays.asList(available, unavailable));

        List<MenuItem> result = menuService.getAvailableMenu(RESTAURANT_ID);

        assertEquals(1, result.size());
        assertSame(available, result.get(0));
        assertEquals(1L, result.get(0).getId());
        assertEquals(RESTAURANT_ID, result.get(0).getRestaurantId());
        assertEquals("Available", result.get(0).getName());
        assertEquals(true, result.get(0).isAvailable());
        assertEquals(0, new BigDecimal("12.50").compareTo(result.get(0).getPrice()));
        verify(restaurantRepository).findById(RESTAURANT_ID);
        verify(menuItemRepository).findByRestaurantId(RESTAURANT_ID);
    }

    @Test
    void getAvailableMenu_returnsEmptyListWhenMenuIsEmpty() {
        when(restaurantRepository.findById(RESTAURANT_ID))
                .thenReturn(Optional.of(restaurant(RESTAURANT_ID, "Test Restaurant", true)));
        when(menuItemRepository.findByRestaurantId(RESTAURANT_ID))
                .thenReturn(Collections.emptyList());

        List<MenuItem> result = menuService.getAvailableMenu(RESTAURANT_ID);

        assertEquals(Collections.emptyList(), result);
        verify(menuItemRepository).findByRestaurantId(RESTAURANT_ID);
    }

    @Test
    void getAvailableMenu_returnsEmptyListWhenAllItemsAreUnavailable() {
        MenuItem firstUnavailable = menuItem(1L, RESTAURANT_ID, "First", "4.00", false);
        MenuItem secondUnavailable = menuItem(2L, RESTAURANT_ID, "Second", "5.00", false);
        when(restaurantRepository.findById(RESTAURANT_ID))
                .thenReturn(Optional.of(restaurant(RESTAURANT_ID, "Test Restaurant", true)));
        when(menuItemRepository.findByRestaurantId(RESTAURANT_ID))
                .thenReturn(Arrays.asList(firstUnavailable, secondUnavailable));

        List<MenuItem> result = menuService.getAvailableMenu(RESTAURANT_ID);

        assertEquals(Collections.emptyList(), result);
        verify(menuItemRepository).findByRestaurantId(RESTAURANT_ID);
    }

    @Test
    void getAvailableMenu_requestsOnlyTheSelectedRestaurantsItems() {
        Long otherRestaurantId = 20L;
        MenuItem requestedItem = menuItem(1L, RESTAURANT_ID, "Requested", "9.50", true);
        MenuItem otherRestaurantItem = menuItem(2L, otherRestaurantId, "Other", "3.00", true);
        when(restaurantRepository.findById(RESTAURANT_ID))
                .thenReturn(Optional.of(restaurant(RESTAURANT_ID, "Requested Restaurant", true)));
        when(menuItemRepository.findByRestaurantId(RESTAURANT_ID))
                .thenReturn(Collections.singletonList(requestedItem));

        List<MenuItem> result = menuService.getAvailableMenu(RESTAURANT_ID);

        assertEquals(1, result.size());
        assertSame(requestedItem, result.get(0));
        assertEquals(RESTAURANT_ID, result.get(0).getRestaurantId());
        assertEquals(false, result.contains(otherRestaurantItem));
        verify(menuItemRepository).findByRestaurantId(RESTAURANT_ID);
    }

    @Test
    void getAvailableMenu_preservesDecimalPrices() {
        MenuItem oneCent = menuItem(1L, RESTAURANT_ID, "One Cent", "0.01", true);
        MenuItem twelveFifty = menuItem(2L, RESTAURANT_ID, "Twelve Fifty", "12.50", true);
        MenuItem ninetyNineNinetyNine = menuItem(3L, RESTAURANT_ID, "Ninety-Nine", "99.99", true);
        when(restaurantRepository.findById(RESTAURANT_ID))
                .thenReturn(Optional.of(restaurant(RESTAURANT_ID, "Test Restaurant", true)));
        when(menuItemRepository.findByRestaurantId(RESTAURANT_ID))
                .thenReturn(Arrays.asList(oneCent, twelveFifty, ninetyNineNinetyNine));

        List<MenuItem> result = menuService.getAvailableMenu(RESTAURANT_ID);

        assertEquals(3, result.size());
        assertEquals(Arrays.asList(1L, 2L, 3L), Arrays.asList(
                result.get(0).getId(), result.get(1).getId(), result.get(2).getId()));
        assertEquals(Arrays.asList(RESTAURANT_ID, RESTAURANT_ID, RESTAURANT_ID), Arrays.asList(
                result.get(0).getRestaurantId(), result.get(1).getRestaurantId(),
                result.get(2).getRestaurantId()));
        assertEquals(0, new BigDecimal("0.01").compareTo(result.get(0).getPrice()));
        assertEquals(0, new BigDecimal("12.50").compareTo(result.get(1).getPrice()));
        assertEquals(0, new BigDecimal("99.99").compareTo(result.get(2).getPrice()));
        assertEquals(Arrays.asList(true, true, true), Arrays.asList(
                result.get(0).isAvailable(), result.get(1).isAvailable(),
                result.get(2).isAvailable()));
    }

    @Test
    void getAvailableMenu_throwsNotFoundExceptionAndSkipsMenuLookupForMissingRestaurant() {
        when(restaurantRepository.findById(RESTAURANT_ID)).thenReturn(Optional.empty());

        NotFoundException exception = assertThrows(NotFoundException.class,
                () -> menuService.getAvailableMenu(RESTAURANT_ID));

        assertEquals("Restaurant not found: " + RESTAURANT_ID, exception.getMessage());
        verify(restaurantRepository).findById(RESTAURANT_ID);
        verifyNoInteractions(menuItemRepository);
    }

    @Test
    void getAvailableMenu_returnsAvailableItemsForClosedRestaurant() {
        Restaurant closedRestaurant = restaurant(RESTAURANT_ID, "Closed Restaurant", false);
        MenuItem availableItem = menuItem(1L, RESTAURANT_ID, "Available Item", "6.25", true);
        when(restaurantRepository.findById(RESTAURANT_ID)).thenReturn(Optional.of(closedRestaurant));
        when(menuItemRepository.findByRestaurantId(RESTAURANT_ID))
                .thenReturn(Collections.singletonList(availableItem));

        List<MenuItem> result = menuService.getAvailableMenu(RESTAURANT_ID);

        assertEquals(1, result.size());
        assertSame(availableItem, result.get(0));
        assertEquals(RESTAURANT_ID, result.get(0).getRestaurantId());
        assertEquals(true, result.get(0).isAvailable());
        assertEquals(0, new BigDecimal("6.25").compareTo(result.get(0).getPrice()));
    }

    private static MenuItem menuItem(Long id, Long restaurantId, String name,
                                     String price, boolean available) {
        MenuItem item = new MenuItem(restaurantId, name, new BigDecimal(price), available);
        item.setId(id);
        return item;
    }

    private static Restaurant restaurant(Long id, String name, boolean open) {
        Restaurant restaurant = new Restaurant(name, open, 0.0, 0.0, 5.0,
                new BigDecimal("0.00"));
        restaurant.setId(id);
        return restaurant;
    }
}
