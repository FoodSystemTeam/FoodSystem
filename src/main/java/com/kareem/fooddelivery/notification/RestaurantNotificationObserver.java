package com.kareem.fooddelivery.notification;

import com.kareem.fooddelivery.model.Order;
import com.kareem.fooddelivery.model.Restaurant;
import com.kareem.fooddelivery.repository.RestaurantRepository;
import java.util.Objects;

/** Notifies the restaurant manager when one is configured. */
public class RestaurantNotificationObserver implements OrderObserver {
    private final NotificationService notifications;
    private final RestaurantRepository restaurants;

    public RestaurantNotificationObserver(NotificationService notifications) {
        this(notifications, null);
    }

    public RestaurantNotificationObserver(NotificationService notifications, RestaurantRepository restaurants) {
        this.notifications = Objects.requireNonNull(notifications, "notifications");
        this.restaurants = restaurants;
    }

    @Override
    public void onOrderEvent(OrderEvent event) {
        Order order = event.getOrder();
        Restaurant restaurant = event.getRestaurant();
        if (restaurant == null && restaurants != null) {
            restaurant = restaurants.findById(order.getRestaurantId()).orElse(null);
        }
        if (restaurant == null || restaurant.getManagerId() == null) {
            return;
        }
        String ref = "Order #" + order.getId();
        if (event.getType() == OrderEventType.ORDER_PLACED) {
            notifications.send(restaurant.getManagerId(), ref + " has been placed");
        } else if (event.getType() == OrderEventType.STATUS_CHANGED) {
            notifications.send(restaurant.getManagerId(), ref + " status changed to " + event.getNewStatus());
        } else if (event.getType() == OrderEventType.DRIVER_ASSIGNED && event.getDriver() != null) {
            notifications.send(restaurant.getManagerId(), "Driver " + event.getDriver().getName()
                    + " has been assigned to " + ref);
        }
    }
}
