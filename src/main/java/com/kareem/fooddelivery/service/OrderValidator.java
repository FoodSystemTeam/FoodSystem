package com.kareem.fooddelivery.service;

import com.kareem.fooddelivery.dto.OrderItemRequest;
import com.kareem.fooddelivery.exception.DeliveryPolicyException;
import com.kareem.fooddelivery.exception.InvalidOrderException;
import com.kareem.fooddelivery.model.Address;
import com.kareem.fooddelivery.model.MenuItem;
import com.kareem.fooddelivery.model.OrderItem;
import com.kareem.fooddelivery.model.Restaurant;
import com.kareem.fooddelivery.repository.MenuItemRepository;
import com.kareem.fooddelivery.util.DistanceCalculator;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** US2.2 (invalid orders) + US2.3 (delivery policies). */
public class OrderValidator {
    private final MenuItemRepository menuItemRepository;

    /**
     * Creates a validator backed by the menu-item repository.
     *
     * @param menuItemRepository repository used to find requested menu items
     */
    public OrderValidator(MenuItemRepository menuItemRepository) {
        this.menuItemRepository = menuItemRepository;
    }

    /** Validates requested lines and converts them to price-snapshot OrderItems. */
    public List<OrderItem> validateAndBuildItems(Restaurant restaurant, List<OrderItemRequest> requests) {
        if (requests == null || requests.isEmpty()) {
            throw new InvalidOrderException("Order must contain at least one item");
        }
        List<OrderItem> items = new ArrayList<>();
        for (OrderItemRequest req : requests) {
            if (req == null || req.getQuantity() <= 0) {
                throw new InvalidOrderException("Quantity must be greater than zero");
            }
            MenuItem menuItem = menuItemRepository.findById(req.getMenuItemId())
                    .filter(m -> m.getRestaurantId().equals(restaurant.getId()))
                    .orElseThrow(() -> new InvalidOrderException(
                            "Menu item not found in this restaurant: " + req.getMenuItemId()));
            if (!menuItem.isAvailable()) {
                throw new InvalidOrderException("Item unavailable: " + menuItem.getName());
            }
            items.add(new OrderItem(menuItem.getId(), menuItem.getName(), menuItem.getPrice(), req.getQuantity()));
        }
        return items;
    }

    /**
     * Checks the destination and enforces the restaurant's delivery radius and minimum order value.
     *
     * @param restaurant restaurant fulfilling the order
     * @param address delivery destination
     * @param itemsTotal subtotal of the requested items
     * @throws DeliveryPolicyException if the address is invalid, outside the delivery zone,
     *         or the subtotal is below the restaurant minimum
     */
    public void validateDeliveryPolicies(Restaurant restaurant, Address address, BigDecimal itemsTotal) {
        validateAddress(address);
        double distance = DistanceCalculator.distanceKm(
                restaurant.getLatitude(), restaurant.getLongitude(),
                address.getLatitude(), address.getLongitude());
        if (distance > restaurant.getDeliveryRadiusKm()) {
            throw new DeliveryPolicyException("Address is outside the delivery zone");
        }
        if (itemsTotal.compareTo(restaurant.getMinOrderValue()) < 0) {
            throw new DeliveryPolicyException("Order is below the minimum order value of "
                    + restaurant.getMinOrderValue());
        }
    }

    private void validateAddress(Address a) {
        if (a == null
                || a.getStreet() == null || a.getStreet().trim().isEmpty()
                || a.getCity() == null || a.getCity().trim().isEmpty()
                || !Double.isFinite(a.getLatitude()) || !Double.isFinite(a.getLongitude())
                || a.getLatitude() < -90 || a.getLatitude() > 90
                || a.getLongitude() < -180 || a.getLongitude() > 180) {
            throw new DeliveryPolicyException("Invalid delivery address");
        }
    }
}
