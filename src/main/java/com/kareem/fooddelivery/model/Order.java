package com.kareem.fooddelivery.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Base order with standard delivery rules. Specialized orders override the type hooks.
 * Item prices are captured in the supplied order items; the bill is attached later.
 */
public class Order implements Identifiable {
    /** Repository-assigned order identifier. */
    private Long id;
    /** Customer who placed the order. */
    private final Long customerId;
    /** Restaurant fulfilling the order. */
    private final Long restaurantId;
    /** Immutable list of ordered item snapshots. */
    private final List<OrderItem> items;
    /** Customer's delivery destination. */
    private final Address deliveryAddress;
    /** Current lifecycle state. */
    private OrderStatus status;
    /** Local time at which this order was created. */
    private final LocalDateTime createdAt;
    /** Assigned driver identifier, if any. */
    private Long driverId;
    /** Most recently calculated bill, if any. */
    private Bill bill;

    /**
     * Creates a pending standard order.
     *
     * @param customerId customer identifier
     * @param restaurantId restaurant identifier
     * @param items ordered item snapshots
     * @param deliveryAddress delivery destination
     * @throws NullPointerException if {@code items} is null
     */
    public Order(Long customerId, Long restaurantId, List<OrderItem> items, Address deliveryAddress) {
        this.customerId = customerId;
        this.restaurantId = restaurantId;
        this.items = Collections.unmodifiableList(new ArrayList<>(items));
        this.deliveryAddress = deliveryAddress;
        this.status = OrderStatus.PENDING;
        this.createdAt = LocalDateTime.now();
    }

    /**
     * Totals the item subtotals without fees or discounts.
     *
     * @return item subtotal
     */
    public BigDecimal getTotal() {
        return items.stream()
                .map(OrderItem::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** @return total number of ordered units */
    public int getTotalQuantity() {
        return items.stream().mapToInt(OrderItem::getQuantity).sum();
    }

    /** @return extra delivery fee required by this order type */
    public BigDecimal getAdditionalDeliveryFee() {
        return BigDecimal.ZERO;
    }

    /** @return the order type */
    public OrderType getType() {
        return OrderType.STANDARD;
    }

    /**
     * Validates type-specific rules before saving. Standard orders have no extra rules.
     *
     * @throws com.kareem.fooddelivery.exception.InvalidOrderException if an overriding type rejects the order
     */
    public void validateTypeRules() {
        // standard orders have no extra rules
    }

    /** @return repository identifier, or null before saving */
    @Override public Long getId() { return id; }
    /** @param id repository identifier to assign */
    @Override public void setId(Long id) { this.id = id; }
    /** @return customer identifier */
    public Long getCustomerId() { return customerId; }
    /** @return restaurant identifier */
    public Long getRestaurantId() { return restaurantId; }
    /** @return unmodifiable ordered item snapshots */
    public List<OrderItem> getItems() { return items; }
    /** @return delivery destination */
    public Address getDeliveryAddress() { return deliveryAddress; }
    /** @return current lifecycle status */
    public OrderStatus getStatus() { return status; }
    /** @param status lifecycle status to assign */
    public void setStatus(OrderStatus status) { this.status = status; }
    /** @return local creation time */
    public LocalDateTime getCreatedAt() { return createdAt; }
    /** @return assigned driver identifier, or null */
    public Long getDriverId() { return driverId; }
    /** @param driverId assigned driver identifier, or null to clear it */
    public void setDriverId(Long driverId) { this.driverId = driverId; }
    /** @return latest bill, or null before billing */
    public Bill getBill() { return bill; }
    /** @param bill latest calculated bill */
    public void setBill(Bill bill) { this.bill = bill; }
}
