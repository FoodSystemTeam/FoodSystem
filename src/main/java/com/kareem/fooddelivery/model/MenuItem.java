package com.kareem.fooddelivery.model;

import java.math.BigDecimal;

/** A restaurant menu entry with a fixed price and mutable availability. */
public class MenuItem implements Identifiable {
    private Long id;
    private final Long restaurantId;
    private final String name;
    private final BigDecimal price;
    private boolean available;

    /**
     * Creates a menu item.
     *
     * @param restaurantId identifier of the restaurant offering the item
     * @param name item name
     * @param price item price
     * @param available whether the item can currently be ordered
     */
    public MenuItem(Long restaurantId, String name, BigDecimal price, boolean available) {
        this.restaurantId = restaurantId;
        this.name = name;
        this.price = price;
        this.available = available;
    }

    /** Returns the repository identifier.
     * @return repository identifier
     */
    @Override public Long getId() { return id; }
    /** Assigns the repository identifier.
     * @param id repository identifier to assign
     */
    @Override public void setId(Long id) { this.id = id; }
    /** Returns the identifier of the restaurant offering the item.
     * @return restaurant identifier
     */
    public Long getRestaurantId() { return restaurantId; }
    /** Returns the item name.
     * @return item name
     */
    public String getName() { return name; }
    /** Returns the item price.
     * @return item price
     */
    public BigDecimal getPrice() { return price; }
    /** Checks whether the item is currently available for ordering.
     * @return {@code true} if the item is available
     */
    public boolean isAvailable() { return available; }
    /** Sets whether the item is available for ordering.
     * @param available whether the item should be available
     */
    public void setAvailable(boolean available) { this.available = available; }
}
