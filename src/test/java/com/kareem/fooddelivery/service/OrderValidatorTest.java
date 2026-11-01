package com.kareem.fooddelivery.service;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.kareem.fooddelivery.dto.OrderItemRequest;
import com.kareem.fooddelivery.exception.DeliveryPolicyException;
import com.kareem.fooddelivery.exception.InvalidOrderException;
import com.kareem.fooddelivery.model.Address;
import com.kareem.fooddelivery.model.MenuItem;
import com.kareem.fooddelivery.model.Order;
import com.kareem.fooddelivery.model.OrderItem;
import com.kareem.fooddelivery.model.Restaurant;
import com.kareem.fooddelivery.repository.MenuItemRepository;
import com.kareem.fooddelivery.util.DistanceCalculator;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class OrderValidatorTest {
    private static final Long RESTAURANT_ID = 10L;

    private MenuItemRepository menuItems;
    private OrderValidator validator;

    @BeforeEach
    void setUp() {
        menuItems = mock(MenuItemRepository.class);
        validator = new OrderValidator(menuItems);

        when(menuItems.findById(1L))
                .thenReturn(Optional.of(menuItem(1L, RESTAURANT_ID, "Shawarma", "12.50", true)));
        when(menuItems.findById(2L))
                .thenReturn(Optional.of(menuItem(2L, RESTAURANT_ID, "Falafel Plate", "8.00", true)));
        when(menuItems.findById(3L))
                .thenReturn(Optional.of(menuItem(3L, RESTAURANT_ID, "Kunafa", "15.00", false)));
        when(menuItems.findById(4L))
                .thenReturn(Optional.of(menuItem(4L, 20L, "Other restaurant item", "9.00", true)));
        when(menuItems.findById(99L)).thenReturn(Optional.empty());
    }

    @Test
    void buildsOneItemWithRequestedQuantitySubtotalAndOrderTotal() {
        List<OrderItem> items = validator.validateAndBuildItems(restaurant(), Arrays.asList(request(1L, 3)));

        assertEquals(1, items.size());
        assertEquals(3, items.get(0).getQuantity());
        assertEquals(new BigDecimal("12.50"), items.get(0).getUnitPrice());
        assertEquals(new BigDecimal("37.50"), items.get(0).getSubtotal());
        assertEquals(new BigDecimal("37.50"), new Order(1L, RESTAURANT_ID, items, address(32.0, 35.0)).getTotal());
    }

    @Test
    void buildsMultipleItemsAndSumsTheirSubtotals() {
        List<OrderItem> items = validator.validateAndBuildItems(restaurant(),
                Arrays.asList(request(1L, 2), request(2L, 3)));
        Order order = new Order(1L, RESTAURANT_ID, items, address(32.0, 35.0));

        assertEquals(2, items.size());
        assertEquals(new BigDecimal("25.00"), items.get(0).getSubtotal());
        assertEquals(new BigDecimal("24.00"), items.get(1).getSubtotal());
        assertEquals(new BigDecimal("49.00"), order.getTotal());
    }

    @Test
    void rejectsNullItemList() {
        InvalidOrderException exception = assertThrows(InvalidOrderException.class,
                () -> validator.validateAndBuildItems(restaurant(), null));

        assertEquals("Order must contain at least one item", exception.getMessage());
    }

    @Test
    void rejectsEmptyItemList() {
        InvalidOrderException exception = assertThrows(InvalidOrderException.class,
                () -> validator.validateAndBuildItems(restaurant(), Collections.<OrderItemRequest>emptyList()));

        assertEquals("Order must contain at least one item", exception.getMessage());
    }

    @Test
    void rejectsNullItemRequest() {
        InvalidOrderException exception = assertThrows(InvalidOrderException.class,
                () -> validator.validateAndBuildItems(restaurant(),
                        Collections.<OrderItemRequest>singletonList(null)));

        assertEquals("Quantity must be greater than zero", exception.getMessage());
    }

    @Test
    void rejectsZeroQuantity() {
        InvalidOrderException exception = assertThrows(InvalidOrderException.class,
                () -> validator.validateAndBuildItems(restaurant(), Arrays.asList(request(1L, 0))));

        assertEquals("Quantity must be greater than zero", exception.getMessage());
    }

    @Test
    void rejectsNegativeQuantity() {
        InvalidOrderException exception = assertThrows(InvalidOrderException.class,
                () -> validator.validateAndBuildItems(restaurant(), Arrays.asList(request(1L, -1))));

        assertEquals("Quantity must be greater than zero", exception.getMessage());
    }

    @Test
    void rejectsNonexistentMenuItem() {
        InvalidOrderException exception = assertThrows(InvalidOrderException.class,
                () -> validator.validateAndBuildItems(restaurant(), Arrays.asList(request(99L, 1))));

        assertEquals("Menu item not found in this restaurant: 99", exception.getMessage());
    }

    @Test
    void rejectsUnavailableMenuItem() {
        InvalidOrderException exception = assertThrows(InvalidOrderException.class,
                () -> validator.validateAndBuildItems(restaurant(), Arrays.asList(request(3L, 1))));

        assertEquals("Item unavailable: Kunafa", exception.getMessage());
    }

    @Test
    void rejectsMenuItemOwnedByAnotherRestaurant() {
        InvalidOrderException exception = assertThrows(InvalidOrderException.class,
                () -> validator.validateAndBuildItems(restaurant(), Arrays.asList(request(4L, 1))));

        assertEquals("Menu item not found in this restaurant: 4", exception.getMessage());
    }

    @Test
    void snapshotsMenuItemNameAndPriceWhenBuildingOrderItem() {
        MenuItem original = menuItem(1L, RESTAURANT_ID, "Shawarma", "12.50", true);
        MenuItem updated = menuItem(1L, RESTAURANT_ID, "Shawarma Special", "14.00", true);
        when(menuItems.findById(1L)).thenReturn(Optional.of(original));

        OrderItem placedItem = validator.validateAndBuildItems(restaurant(),
                Arrays.asList(request(1L, 2))).get(0);
        when(menuItems.findById(1L)).thenReturn(Optional.of(updated));
        validator.validateAndBuildItems(restaurant(), Arrays.asList(request(1L, 2)));

        assertEquals("Shawarma", placedItem.getName());
        assertEquals(new BigDecimal("12.50"), placedItem.getUnitPrice());
        assertEquals(new BigDecimal("25.00"), placedItem.getSubtotal());
    }

    @Test
    void rejectsNullAddress() {
        DeliveryPolicyException exception = assertThrows(DeliveryPolicyException.class,
                () -> validator.validateDeliveryPolicies(restaurant(), null, BigDecimal.TEN));

        assertEquals("Invalid delivery address", exception.getMessage());
    }

    @Test
    void rejectsBlankStreet() {
        Address invalid = new Address("  ", "Nablus", 32.0, 35.0);

        assertThrows(DeliveryPolicyException.class,
                () -> validator.validateDeliveryPolicies(restaurant(), invalid, BigDecimal.TEN));
    }

    @Test
    void rejectsMissingCity() {
        Address invalid = new Address("Rafidia St", null, 32.0, 35.0);

        assertThrows(DeliveryPolicyException.class,
                () -> validator.validateDeliveryPolicies(restaurant(), invalid, BigDecimal.TEN));
    }

    @Test
    void rejectsLatitudeOutsideInclusiveBounds() {
        assertAll(
                () -> assertThrows(DeliveryPolicyException.class,
                        () -> validator.validateDeliveryPolicies(restaurant(),
                                address(-90.0001, 35.0), BigDecimal.TEN)),
                () -> assertThrows(DeliveryPolicyException.class,
                        () -> validator.validateDeliveryPolicies(restaurant(),
                                address(90.0001, 35.0), BigDecimal.TEN)));
    }

    @Test
    void rejectsLongitudeOutsideInclusiveBounds() {
        assertAll(
                () -> assertThrows(DeliveryPolicyException.class,
                        () -> validator.validateDeliveryPolicies(restaurant(),
                                address(32.0, -180.0001), BigDecimal.TEN)),
                () -> assertThrows(DeliveryPolicyException.class,
                        () -> validator.validateDeliveryPolicies(restaurant(),
                                address(32.0, 180.0001), BigDecimal.TEN)));
    }

    @Test
    void acceptsLatitudeAndLongitudeAtTheirInclusiveBounds() {
        assertAll(
                () -> assertValidAddressAt(-90.0, 0.0),
                () -> assertValidAddressAt(90.0, 0.0),
                () -> assertValidAddressAt(0.0, -180.0),
                () -> assertValidAddressAt(0.0, 180.0));
    }

    @Test
    void acceptsAddressExactlyAtDeliveryRadiusBoundary() {
        Address deliveryAddress = address(32.01, 35.0);
        double exactDistance = DistanceCalculator.distanceKm(32.0, 35.0,
                deliveryAddress.getLatitude(), deliveryAddress.getLongitude());
        Restaurant restaurant = restaurant(32.0, 35.0, exactDistance, BigDecimal.ZERO);

        assertDoesNotThrow(() -> validator.validateDeliveryPolicies(
                restaurant, deliveryAddress, BigDecimal.ZERO));
    }

    @Test
    void rejectsAddressOutsideDeliveryRadius() {
        Restaurant restaurant = restaurant(32.0, 35.0, 1.0, BigDecimal.ZERO);

        DeliveryPolicyException exception = assertThrows(DeliveryPolicyException.class,
                () -> validator.validateDeliveryPolicies(restaurant, address(33.0, 35.0), BigDecimal.TEN));

        assertEquals("Address is outside the delivery zone", exception.getMessage());
    }

    @Test
    void acceptsOrderExactlyAtMinimumValue() {
        Restaurant restaurant = restaurant(32.0, 35.0, 0.0, new BigDecimal("20.00"));

        assertDoesNotThrow(() -> validator.validateDeliveryPolicies(
                restaurant, address(32.0, 35.0), new BigDecimal("20.00")));
    }

    @Test
    void rejectsOrderBelowMinimumValue() {
        Restaurant restaurant = restaurant(32.0, 35.0, 0.0, new BigDecimal("20.00"));

        DeliveryPolicyException exception = assertThrows(DeliveryPolicyException.class,
                () -> validator.validateDeliveryPolicies(
                        restaurant, address(32.0, 35.0), new BigDecimal("19.99")));

        assertEquals("Order is below the minimum order value of 20.00", exception.getMessage());
    }

    @Test
    void rejectsNaNCoordinatesAsInvalidAddresses() {
        assertAll(
                () -> assertThrows(DeliveryPolicyException.class,
                        () -> validator.validateDeliveryPolicies(restaurant(),
                                address(Double.NaN, 35.0), BigDecimal.TEN)),
                () -> assertThrows(DeliveryPolicyException.class,
                        () -> validator.validateDeliveryPolicies(restaurant(),
                                address(32.0, Double.NaN), BigDecimal.TEN)));
    }

    private void assertValidAddressAt(double latitude, double longitude) {
        Address address = address(latitude, longitude);
        Restaurant restaurant = restaurant(latitude, longitude, 0.0, BigDecimal.ZERO);

        assertDoesNotThrow(() -> validator.validateDeliveryPolicies(restaurant, address, BigDecimal.ZERO));
    }

    private static Restaurant restaurant() {
        return restaurant(32.0, 35.0, 100.0, BigDecimal.ZERO);
    }

    private static Restaurant restaurant(double latitude, double longitude,
                                         double radiusKm, BigDecimal minimumOrderValue) {
        Restaurant restaurant = new Restaurant("Test Restaurant", true, latitude, longitude,
                radiusKm, minimumOrderValue);
        restaurant.setId(RESTAURANT_ID);
        return restaurant;
    }

    private static Address address(double latitude, double longitude) {
        return new Address("Rafidia St", "Nablus", latitude, longitude);
    }

    private static OrderItemRequest request(Long menuItemId, int quantity) {
        return new OrderItemRequest(menuItemId, quantity);
    }

    private static MenuItem menuItem(Long id, Long restaurantId, String name, String price, boolean available) {
        MenuItem item = new MenuItem(restaurantId, name, new BigDecimal(price), available);
        item.setId(id);
        return item;
    }
}
