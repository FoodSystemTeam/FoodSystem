package com.kareem.fooddelivery.notification;

import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.logging.Level;
import java.util.logging.Logger;
import com.kareem.fooddelivery.repository.RestaurantRepository;

/** Thread-safe subject; subscribers are invoked in registration order. */
public class OrderEventPublisher {
    private static final Logger LOGGER = Logger.getLogger(OrderEventPublisher.class.getName());
    private final CopyOnWriteArrayList<OrderObserver> observers = new CopyOnWriteArrayList<>();

    public OrderEventPublisher() {
    }

    /** Registers customer, restaurant, and driver notifications on one shared subject. */
    public OrderEventPublisher(NotificationService notifications, RestaurantRepository restaurants) {
        Objects.requireNonNull(restaurants, "restaurants");
        subscribe(new CustomerNotificationObserver(notifications));
        subscribe(new RestaurantNotificationObserver(notifications, restaurants));
        subscribe(new DriverNotificationObserver(notifications));
    }

    public void subscribe(OrderObserver observer) {
        observers.addIfAbsent(Objects.requireNonNull(observer, "observer"));
    }

    public void unsubscribe(OrderObserver observer) {
        observers.remove(observer);
    }

    public void notifyObservers(OrderEvent event) {
        Objects.requireNonNull(event, "event");
        for (OrderObserver observer : observers) {
            try {
                observer.onOrderEvent(event);
            } catch (RuntimeException e) {
                LOGGER.log(Level.WARNING, "Order observer " + observer.getClass().getName()
                        + " failed for " + event.getType() + " on order #" + event.getOrder().getId(), e);
            }
        }
    }
}
