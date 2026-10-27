package com.kareem.fooddelivery.model;

import java.math.BigDecimal;

public class MenuItem implements Identifiable {
    private Long id;
    private final Long restaurantId;
    private final String name;
    private final BigDecimal price;
    private boolean available;

    public MenuItem(Long restaurantId, String name, BigDecimal price, boolean available) {
        this.restaurantId = restaurantId;
        this.name = name;
        this.price = price;
        this.available = available;
    }

    @Override public Long getId() { return id; }
    @Override public void setId(Long id) { this.id = id; }
    public Long getRestaurantId() { return restaurantId; }
    public String getName() { return name; }
    public BigDecimal getPrice() { return price; }
    public boolean isAvailable() { return available; }
    public void setAvailable(boolean available) { this.available = available; }
}
